package dev.dubhe.anvilcraft.block.entity;

import dev.anvilcraft.lib.v2.rendering.cachedber.pipeline.CachedBlockEntityRenderingPipeline;
import dev.dubhe.anvilcraft.block.cfa.CelestialForgingAnvilBlock;
import dev.dubhe.anvilcraft.block.cfa.CelestialForgingAnvilPortalBlock;
import dev.dubhe.anvilcraft.block.entity.celestial.CelestialTravelData;
import dev.dubhe.anvilcraft.block.entity.celestial.CelestialTravelManager;
import dev.dubhe.anvilcraft.block.entity.celestial.SpecialCelestialBodyData;
import dev.dubhe.anvilcraft.block.state.Cube323PartHalf;
import dev.dubhe.anvilcraft.block.state.DirectionGate331PartHalf;
import dev.dubhe.anvilcraft.network.LaserEmitPacket;
import dev.dubhe.anvilcraft.saved.WormholeNetwork;
import lombok.Getter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/// 锻星砧传送门方块实体。
/// 仅底层中心（BOTTOM_CENTER，核心控制器）与正中心（MID_CENTER）两格拥有方块实体；
/// 底层中心独占传送与 touchingEntities，两格各自按自身高度向对侧相同高度格同步激光与含水。
public class CelestialForgingAnvilPortalBlockEntity extends BaseLaserBlockEntity {

    /// 当前接触此传送门的实体 UUID 集合。用于跟踪进入/离开，使传送每接触一次仅触发一次，并在实体离开时重置。
    private final Set<UUID> touchingEntities = new HashSet<>();

    /// 上一次已知的含水状态，用于检测变化并同步到连接的传送门。
    private boolean lastWaterlogged = false;

    /// 刚放置在水中且尚未完成首次同步时为 true。
    /// 用于在双向同步中保护刚放置的含水传送门不被对侧不含水状态覆盖。
    boolean isJustPlacedWaterlogged() {
        return !this.lastWaterlogged && getBlockState().getValue(BlockStateProperties.WATERLOGGED);
    }

    /// 从外部激光源照射到此传送门前表面所接收的激光等级和类型。
    private int incomingLaserLevel = 0;
    private boolean incomingLaserGamma = false;

    /// 要发射的激光等级和类型，由连接的传送门通过虫洞同步设置。
    private int wormholeLaserLevel = 0;
    private boolean wormholeLaserGamma = false;

    /// 客户端伽马激光束颜色渲染状态。
    private boolean emittingGamma = false;
    private int gammaLevel = 0;

    public CelestialForgingAnvilPortalBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState blockState) {
        super(type, pos, blockState);
    }

    /// 此方块实体是否位于核心控制器（底层中心）。控制器负责开启状态与传送，
    /// 正中心格仅负责自身高度的激光与含水同步。
    private boolean isAnchor() {
        BlockState state = getBlockState();
        return state.hasProperty(CelestialForgingAnvilPortalBlock.HALF)
            && state.getValue(CelestialForgingAnvilPortalBlock.HALF) == DirectionGate331PartHalf.BOTTOM_CENTER;
    }

    /// 核心控制器（底层中心）的世界坐标。底层中心即自身；正中心则为下方一格。
    private BlockPos getAnchorPos() {
        return this.isAnchor() ? worldPosition : worldPosition.below();
    }

    // ==================== 激光基础行为 ====================

    @Override
    public Direction getFacing() {
        BlockState state = getBlockState();
        if (state.hasProperty(CelestialForgingAnvilPortalBlock.FACING)) {
            return state.getValue(CelestialForgingAnvilPortalBlock.FACING);
        }
        return Direction.NORTH;
    }

    @Override
    protected boolean canPassThrough(Direction direction, BlockPos blockPos) {
        if (this.level == null) return false;
        BlockState blockState = level.getBlockState(blockPos);
        /// 传送门方块（含开口格）始终视为非穿透——外部激光必须停在此处方能触发 onIrradiated 实现接收，不能因为碰撞箱变化导致激光穿透传送门。
        if (blockState.getBlock() instanceof CelestialForgingAnvilPortalBlock) return false;
        return super.canPassThrough(direction, blockPos);
    }

    @Override
    public Set<Direction> getIgnoreFace() {
        // 仅从正面接受激光（即 FACING 的反方向）
        EnumSet<Direction> ignore = EnumSet.allOf(Direction.class);
        ignore.remove(this.getFacing().getOpposite());
        return ignore;
    }

    @Override
    protected int getBaseLaserLevel() {
        return Math.max(this.wormholeLaserLevel, 0);
    }

    @Override
    protected int getGammaLaserLevel() {
        return this.gammaLevel;
    }

    /// 发光面在本格正面，不使用柔性多方块的起点偏移。
    @Override
    protected boolean isLaserOriginOffset() {
        return false;
    }

    @Override
    public void onIrradiated(BaseLaserBlockEntity source) {
        this.incomingLaserLevel = source.getLaserLevel();
        this.incomingLaserGamma = source.isEmittingGamma();
    }

    @Override
    public void onCancelingIrradiation(BaseLaserBlockEntity source) {
        this.incomingLaserLevel = 0;
        this.incomingLaserGamma = false;
    }

    /// 设置来自已连接传送门的虫洞激光输出。由已连接传送门的 tick 通过虫洞同步调用。
    public void setWormholeLaser(int level, boolean gamma) {
        this.wormholeLaserLevel = level;
        this.wormholeLaserGamma = gamma;
        this.setChanged();
    }

    @Override
    public boolean isEmittingGamma() {
        return this.emittingGamma;
    }

    @Override
    protected boolean isGammaLaserConfigured() {
        return this.emittingGamma;
    }

    /// 传送门上伽马激光渲染的客户端更新。
    public void clientUpdateGamma(@Nullable BlockPos irradiateBlockPos, int laserLevel) {
        this.emittingGamma = true;
        this.gammaLevel = laserLevel;
        this.irradiateBlockPos = irradiateBlockPos;
        this.laserLevel = laserLevel;
        Objects.requireNonNull(CachedBlockEntityRenderingPipeline.getInstance()).update(this, true);
    }

    @Override
    public void clientUpdate(@Nullable BlockPos irradiateBlockPos, int laserLevel) {
        this.emittingGamma = false;
        this.gammaLevel = 0;
        super.clientUpdate(irradiateBlockPos, laserLevel);
    }

    /// 查找此传送门所附属的父 CFA 方块实体。
    @Nullable
    public CelestialForgingAnvilBlockEntity findParentCfa() {
        if (level == null) return null;
        BlockState state = getBlockState();
        if (!(state.getBlock() instanceof CelestialForgingAnvilPortalBlock)) return null;

        // FACING 指向远离 CFA 的方向；反方向查找 CFA（以核心控制器位置为基准）
        Direction towardsCfa = state.getValue(CelestialForgingAnvilPortalBlock.FACING).getOpposite();
        BlockPos cfaPos = this.getAnchorPos().relative(towardsCfa);
        BlockState cfaState = level.getBlockState(cfaPos);
        if (cfaState.getBlock() instanceof CelestialForgingAnvilBlock) {
            Cube323PartHalf half = cfaState.getValue(CelestialForgingAnvilBlock.HALF);
            BlockPos controllerPos = cfaPos.offset(half.getOffset().multiply(-1));
            if (level.getBlockEntity(controllerPos) instanceof CelestialForgingAnvilBlockEntity cfaBe) {
                return cfaBe;
            }
        }
        return null;
    }

    /**
     * 服务端每刻更新传送门连接、含水状态、虫洞激光和实体传送。
     */
    public void tick() {
        if (!(this.level instanceof ServerLevel server)) {
            return;
        }
        BlockState state = this.getBlockState();
        if (!(state.getBlock() instanceof CelestialForgingAnvilPortalBlock)) {
            return;
        }
        @Nullable CelestialForgingAnvilBlockEntity parent = this.findParentCfa();
        if (parent == null) {
            server.destroyBlock(this.getAnchorPos(), true);
            return;
        }
        if (!parent.isAmplifierPresent()) {
            this.closePortal(server, state);
            return;
        }
        if (this.getLandingData(parent) != null) {
            this.syncPortalState(server, state, true);
            this.clearWormholeLaser(server);
            this.handleEntityTeleport(server);
            this.sendLaserPackets();
            return;
        }
        @Nullable Cube323PartHalf side = this.findSideFromParent(parent);
        @Nullable UUID hash = parent.getWormholeParamsHash();
        if (side == null || hash == null) {
            this.closePortal(server, state);
            return;
        }
        this.tickWormhole(server, state, parent, side, hash);
    }

    private void closePortal(ServerLevel server, BlockState state) {
        this.syncPortalState(server, state, false);
        if (this.wormholeLaserLevel > 0 || this.emittingGamma || this.irradiateBlockPos != null || this.getLaserLevel() > 0) {
            this.clearWormholeLaser(server);
            this.setChanged();
            this.sendLaserPackets();
        }
    }

    private void syncPortalState(ServerLevel server, BlockState state, boolean open) {
        if (state.getValue(CelestialForgingAnvilPortalBlock.OPEN) != open) {
            server.setBlock(this.worldPosition, state.setValue(CelestialForgingAnvilPortalBlock.OPEN, open), Block.UPDATE_ALL);
        }
        if (!open) {
            this.touchingEntities.clear();
        }
    }

    private void tickWormhole(
        ServerLevel server, BlockState state, CelestialForgingAnvilBlockEntity parent, Cube323PartHalf side, UUID hash
    ) {
        WormholeNetwork network = WormholeNetwork.get();
        if (this.isAnchor() && !network.hasPortalAt(server.dimension(), parent.getBlockPos(), side)) {
            parent.addPortal(side, this.getAnchorPos());
        }
        WormholeNetwork.@Nullable Entry endpoint = findEndpoint(network, hash, server, parent.getBlockPos(), side);
        boolean open = endpoint != null;
        boolean justOpened = open && !state.getValue(CelestialForgingAnvilPortalBlock.OPEN);
        this.syncPortalState(server, state, open);
        @Nullable CelestialForgingAnvilPortalBlockEntity remote =
            endpoint == null ? null : this.findConnectedPortal(server, endpoint, side);
        if (remote != null) {
            this.syncWater(server, state, remote, justOpened);
            remote.setWormholeLaser(this.incomingLaserLevel, this.incomingLaserGamma);
        }
        if (remote != null && this.wormholeLaserLevel > 0) {
            this.emitWormholeLaser();
        } else {
            this.clearWormholeLaser(server);
        }
        this.tickCount++;
        this.sendLaserPackets();
        if (open) {
            this.handleEntityTeleport(server);
        }
    }

    private void syncWater(
        ServerLevel server, BlockState state, CelestialForgingAnvilPortalBlockEntity remote, boolean justOpened
    ) {
        boolean waterlogged = state.getValue(BlockStateProperties.WATERLOGGED);
        boolean changed = waterlogged != this.lastWaterlogged;
        if ((!changed && !justOpened) || !(remote.getLevel() instanceof ServerLevel destination)) {
            return;
        }
        BlockPos target = remote.getBlockPos();
        BlockState other = destination.getBlockState(target);
        if (!(other.getBlock() instanceof CelestialForgingAnvilPortalBlock)) {
            return;
        }
        this.lastWaterlogged = waterlogged;
        if (waterlogged == other.getValue(BlockStateProperties.WATERLOGGED)) {
            return;
        }
        // 建立连接或首次同步时优先保留水，之后从任意一端舀水均可让两端排空。
        if (!waterlogged && (justOpened || remote.isJustPlacedWaterlogged())) {
            setWaterlogged(server, this.worldPosition, this.getBlockState(), true);
            this.lastWaterlogged = true;
        } else {
            setWaterlogged(destination, target, other, waterlogged);
        }
    }

    private static void setWaterlogged(ServerLevel server, BlockPos pos, BlockState state, boolean waterlogged) {
        server.setBlock(pos, state.setValue(BlockStateProperties.WATERLOGGED, waterlogged), Block.UPDATE_ALL);
        if (waterlogged) {
            server.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(server));
        }
    }

    private void emitWormholeLaser() {
        this.setGammaOutputState(this.wormholeLaserGamma, this.wormholeLaserLevel);
        if (!this.irradiateSelfLaserBlockSet.isEmpty()) {
            return;
        }
        if (this.wormholeLaserGamma) {
            this.emitGammaLaserBeam(this.getFacing());
        } else {
            this.emitLaser(this.getFacing());
        }
    }

    private void clearWormholeLaser(ServerLevel server) {
        this.wormholeLaserLevel = 0;
        this.wormholeLaserGamma = false;
        if (this.irradiateBlockPos != null) {
            if (server.getBlockEntity(this.irradiateBlockPos) instanceof BaseLaserBlockEntity target) {
                target.onCancelingIrradiation(this);
            }
            this.updateIrradiateBlockPos(null);
        }
        this.clearIrradiateSelfLaserBlockSet();
        this.updateLaserLevel(0);
        this.setGammaOutputState(false, 0);
        this.resetLaserComponentState();
    }

    private void handleEntityTeleport(ServerLevel server) {
        if (!this.isAnchor()) {
            return;
        }
        AABB opening = new AABB(this.worldPosition).expandTowards(0, 1, 0);
        for (Entity entity : server.getEntitiesOfClass(Entity.class, opening)) {
            this.tryTouchTeleport(entity);
        }
        if (!this.touchingEntities.isEmpty()) {
            // 传送会改变实体所属的维度或所在位置，须在传送后重新检查两格开口。
            Set<UUID> present = server.getEntitiesOfClass(Entity.class, opening).stream()
                .map(Entity::getUUID).collect(Collectors.toSet());
            this.touchingEntities.retainAll(present);
        }
    }

    @Nullable
    private CelestialTravelData getLandingData(CelestialForgingAnvilBlockEntity parent) {
        if (parent.getCelestialBodyData() instanceof SpecialCelestialBodyData special) {
            return special.landing();
        }
        return null;
    }

    private void setGammaOutputState(boolean emitting, int level) {
        int normalizedLevel = emitting ? Math.max(0, level) : 0;
        if (this.emittingGamma != emitting || this.gammaLevel != normalizedLevel) {
            this.markChanged();
        }
        this.emittingGamma = emitting;
        this.gammaLevel = normalizedLevel;
    }

    /// 当实体进入开口格时调用（由方块的 entityInside 在每移动步触发）。
    /// 用 touchingEntities 去重：实体仍在格内时后续触发被跳过；离开后 tick 清理记录，
    /// 使其再次进入时能再次传送。
    public void tryTouchTeleport(Entity entity) {
        UUID uuid = entity.getUUID();
        if (this.touchingEntities.contains(uuid) || !(this.level instanceof ServerLevel server)) {
            return;
        }
        @Nullable CelestialForgingAnvilBlockEntity parent = this.findParentCfa();
        if (parent == null) {
            return;
        }
        @Nullable CelestialTravelData landing = this.getLandingData(parent);
        if (landing != null) {
            if (CelestialTravelManager.tryLand(entity, server, this.getAnchorPos(), this.getFacing(), landing)) {
                this.touchingEntities.add(uuid);
            }
            return;
        }
        @Nullable Cube323PartHalf side = this.findSideFromParent(parent);
        @Nullable UUID hash = parent.getWormholeParamsHash();
        WormholeNetwork network = WormholeNetwork.get();
        if (side == null || hash == null || !network.hasPortalAt(server.dimension(), parent.getBlockPos(), side)) {
            return;
        }
        WormholeNetwork.@Nullable Entry target = findEndpoint(network, hash, server, parent.getBlockPos(), side);
        if (target == null) {
            return;
        }
        @Nullable ServerLevel destination = server.getServer().getLevel(target.dimension());
        if (destination != null) {
            this.teleportThrough(entity, server, destination, target.pos(), side);
            this.touchingEntities.add(uuid);
        }
    }

    private static WormholeNetwork.@Nullable Entry findEndpoint(
        WormholeNetwork network, UUID hash, ServerLevel server, BlockPos origin, Cube323PartHalf side
    ) {
        // 只有一个同侧对端时才能建立连接，多于一个时整组关闭。
        WormholeNetwork.@Nullable Entry match = null;
        for (WormholeNetwork.Entry entry : network.getConnected(hash, server.dimension(), origin)) {
            if (!network.hasPortalAt(entry.dimension(), entry.pos(), side)) {
                continue;
            }
            if (match != null) {
                return null;
            }
            match = entry;
        }
        return match;
    }

    private void teleportThrough(Entity entity, ServerLevel server, ServerLevel destination, BlockPos center, Cube323PartHalf side) {
        Direction outward = CelestialForgingAnvilPortalBlock.getFacingFromSide(side);
        BlockPos exit = center.offset(side.getOffset()).relative(outward, 2);
        // 保留矿车相对铁轨的高度与水平偏移，物品和投掷物从出口上方生成。
        Vec3 arrival = entity.position().add(Vec3.atLowerCornerOf(exit.subtract(this.worldPosition)));
        if (entity instanceof ItemEntity || entity instanceof Projectile) {
            arrival = arrival.add(0, 1, 0);
        }
        Vec3 velocity = entity.getDeltaMovement();
        Vec3 momentum = outward.getAxis() == Direction.Axis.Z
            ? new Vec3(velocity.x, velocity.y, -velocity.z)
            : new Vec3(-velocity.x, velocity.y, velocity.z);
        CelestialTravelManager.teleportEntity(entity, server, destination, arrival, momentum);
    }

    /// 查找虫洞另一侧已连接传送门中与本格相同高度的方块实体。
    /// 本格为底层中心则返回对侧底层中心，本格为正中心则返回对侧正中心。
    /// 如果未连接或目标传送门未找到则返回 null。
    @Nullable
    private CelestialForgingAnvilPortalBlockEntity findConnectedPortal(
        ServerLevel server, WormholeNetwork.Entry target, Cube323PartHalf side
    ) {
        @Nullable ServerLevel targetLevel = server.getServer().getLevel(target.dimension());
        if (targetLevel == null) {
            return null;
        }
        Direction outwardFacing = CelestialForgingAnvilPortalBlock.getFacingFromSide(side);
        BlockPos anchor = target.pos().offset(side.getOffset()).relative(outwardFacing);
        int height = this.worldPosition.getY() - this.getAnchorPos().getY();
        if (targetLevel.getBlockEntity(anchor.above(height)) instanceof CelestialForgingAnvilPortalBlockEntity portal) {
            return portal;
        }
        return null;
    }

    @Nullable
    private Cube323PartHalf findSideFromParent(CelestialForgingAnvilBlockEntity parent) {
        BlockPos anchorPos = this.getAnchorPos();
        for (var entry : parent.getPortals().entrySet()) {
            if (entry.getValue().equals(anchorPos)) {
                return entry.getKey();
            }
        }
        // 传送门核心控制器放置在 CFA 侧面中心旁，因此其相对于 CFA 控制器的偏移
        // 是侧面中心偏移的两倍（±2 而不是 ±1）。
        BlockPos cfaPos = parent.getBlockPos();
        int dx = anchorPos.getX() - cfaPos.getX();
        int dz = anchorPos.getZ() - cfaPos.getZ();
        if (dx == -2 && dz == 0) return Cube323PartHalf.BOTTOM_W;
        if (dx == 2 && dz == 0) return Cube323PartHalf.BOTTOM_E;
        if (dx == 0 && dz == -2) return Cube323PartHalf.BOTTOM_N;
        if (dx == 0 && dz == 2) return Cube323PartHalf.BOTTOM_S;
        return null;
    }

    /// 向追踪此区块的客户端发送激光渲染数据包。
    private void sendLaserPackets() {
        if (level instanceof ServerLevel serverLevel && changed) {
            PacketDistributor.sendToPlayersTrackingChunk(
                serverLevel,
                level.getChunkAt(getBlockPos()).getPos(),
                new LaserEmitPacket(getLaserLevel(), getBlockPos(), this.irradiateBlockPos, this.emittingGamma)
            );
            resetState();
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (this.level != null && level.isClientSide()) {
            Objects.requireNonNull(CachedBlockEntityRenderingPipeline.getInstance()).update(this, true);
        }
    }

    /// 将掉落物生成在破坏的矿石位置而非传送门后方
    @Override
    public void deliverItem(List<ItemStack> drops, Direction direction, BlockPos sourceBlockPos) {
        if (this.level == null) return;
        for (ItemStack itemStack : drops) {
            this.level.addFreshEntity(new ItemEntity(
                this.level,
                sourceBlockPos.getX() + 0.5,
                sourceBlockPos.getY() + 1.5,
                sourceBlockPos.getZ() + 0.5,
                itemStack
            ));
        }
    }

    // === NBT 持久化（26.1：磁盘用 ValueOutput/ValueInput）===

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putBoolean("emittingGamma", this.emittingGamma);
        output.putInt("gammaLevel", this.gammaLevel);
        output.putBoolean("lastWaterlogged", this.lastWaterlogged);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.emittingGamma = input.getBooleanOr("emittingGamma", false);
        this.gammaLevel = input.getIntOr("gammaLevel", 0);
        this.lastWaterlogged = input.getBooleanOr("lastWaterlogged", false);
    }

    // === 网络同步（26.1：getUpdateTag 仍基于 CompoundTag）===

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        tag.putBoolean("emittingGamma", this.emittingGamma);
        tag.putInt("gammaLevel", this.gammaLevel);
        return tag;
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
