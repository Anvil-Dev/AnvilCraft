package dev.dubhe.anvilcraft.entity;

import dev.dubhe.anvilcraft.api.itemhandler.ItemHandlerUtil;
import dev.dubhe.anvilcraft.block.entity.ChutePlates;
import dev.dubhe.anvilcraft.init.entity.ModEntities;
import dev.dubhe.anvilcraft.util.AnvilUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.piston.PistonMovingBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import org.jspecify.annotations.Nullable;

import java.util.List;

public class CauldronOutletEntity extends Entity {
    private static final EntityDataAccessor<BlockPos> DATA_CAULDRON_POS = SynchedEntityData.defineId(
        CauldronOutletEntity.class,
        EntityDataSerializers.BLOCK_POS
    );
    private static final EntityDataAccessor<Direction> DATA_ATTACHED_DIRECTION = SynchedEntityData.defineId(
        CauldronOutletEntity.class,
        EntityDataSerializers.DIRECTION
    );
    private static final EntityDataAccessor<BlockState> DATA_CAULDRON_STATE = SynchedEntityData.defineId(
        CauldronOutletEntity.class,
        EntityDataSerializers.BLOCK_STATE
    );

    // 标记是否处于活塞推动状态
    private boolean wasMoving = false;
    // 目标位置
    private @Nullable BlockPos targetPos = null;

    public CauldronOutletEntity(EntityType<?> entityType, Level level) {
        super(entityType, level);
        this.noPhysics = true;
        this.setPermanentlyInvulnerable(true);
    }

    public CauldronOutletEntity(Level level, Vec3 pos, BlockPos cauldronPos, Direction attachedDirection) {
        super(ModEntities.CAULDRON_OUTLET.get(), level);
        this.setPos(pos);
        this.xo = pos.x;
        this.yo = pos.y;
        this.zo = pos.z;
        this.noPhysics = true;
        this.setPermanentlyInvulnerable(true);
        this.setCauldronPos(cauldronPos);
        this.setAttachedDirection(attachedDirection);
        this.setCauldronState(level.getBlockState(cauldronPos));
    }

    @Override
    public void tick() {
        super.tick();
        if (!(this.level() instanceof ServerLevel server)) {
            return;
        }
        if (this.awaitDestination(server)) {
            return;
        }
        BlockPos origin = this.getCauldronPos();
        BlockState state = server.getBlockState(origin);
        if (state.is(Blocks.MOVING_PISTON)) {
            this.followPiston(server, origin);
            return;
        }
        if (this.followPull(server, origin)) {
            return;
        }
        if (!state.is(BlockTags.CAULDRONS)) {
            if (!this.wasMoving) {
                this.discard();
            }
            return;
        }
        this.wasMoving = false;
        if (state != this.getCauldronState()) {
            this.setCauldronState(state);
        }
        this.outputItems(server, origin);
    }

    private boolean awaitDestination(ServerLevel server) {
        if (this.targetPos == null) {
            return false;
        }
        BlockState target = server.getBlockState(this.targetPos);
        if (target.is(BlockTags.CAULDRONS)) {
            // 连续推动时同一刻只能跟随一格，落地后下一刻再处理物品。
            this.moveToBlock(this.targetPos, target);
            return true;
        }
        if (target.is(Blocks.MOVING_PISTON)) {
            this.wasMoving = true;
            return true;
        }
        this.targetPos = null;
        this.wasMoving = false;
        return false;
    }

    private void followPiston(ServerLevel server, BlockPos origin) {
        this.wasMoving = true;
        if (!(server.getBlockEntity(origin) instanceof PistonMovingBlockEntity piston)) {
            return;
        }
        Direction direction = this.getMovementDirection(piston);
        BlockPos next = origin.relative(direction);
        if (piston.isSourcePiston() || server.getBlockState(next).is(Blocks.MOVING_PISTON)
            && server.getBlockEntity(next) instanceof PistonMovingBlockEntity moving
            && !moving.isSourcePiston() && moving.getMovedState().is(BlockTags.CAULDRONS)
            && this.getMovementDirection(moving) == direction) {
            this.manualMove(next);
        }
    }

    private boolean followPull(ServerLevel server, BlockPos origin) {
        for (Direction direction : Direction.values()) {
            BlockPos neighbor = origin.relative(direction);
            if (server.getBlockState(neighbor).is(Blocks.MOVING_PISTON)
                && server.getBlockEntity(neighbor) instanceof PistonMovingBlockEntity piston
                && !piston.isSourcePiston() && this.getMovementDirection(piston) == direction) {
                this.manualMove(neighbor);
                return true;
            }
        }
        return false;
    }

    private void outputItems(ServerLevel server, BlockPos origin) {
        Direction direction = this.getAttachedDirection();
        BlockPos target = origin.relative(direction);
        if (ChutePlates.hasPlate(server, target, direction.getOpposite())) {
            return;
        }
        @Nullable ResourceHandler<ItemResource> container = findContainer(server, target, direction.getOpposite());
        if (container == null && AnvilUtil.isOutletBlocked(server, target, this.position(), direction)) {
            return;
        }
        AABB bounds = new AABB(origin).inflate(0.01);
        for (ItemEntity entity : server.getEntities(EntityTypes.ITEM, bounds, item -> !item.anvilcraft$isAdsorbable())) {
            ItemStack stack = entity.getItem();
            if (container != null) {
                stack = ItemHandlerUtil.insertItem(container, stack, false);
            }
            entity.discard();
            if (!stack.isEmpty()) {
                this.eject(server, direction, stack);
            }
        }
    }

    private static @Nullable ResourceHandler<ItemResource> findContainer(ServerLevel server, BlockPos target, Direction side) {
        @Nullable List<ResourceHandler<ItemResource>> handlers = ItemHandlerUtil.getOutletTargetItemHandlerList(target, side, server);
        if (handlers != null) {
            for (ResourceHandler<ItemResource> handler : handlers) {
                if (handler != null) {
                    return handler;
                }
            }
        }
        return null;
    }

    private void eject(ServerLevel server, Direction direction, ItemStack stack) {
        // 使用新的物品实体，避免客户端在原位置与出口之间插值。
        Vec3 position = this.position().relative(direction, 0.25);
        Vec3 motion = Vec3.ZERO.relative(direction, 0.1);
        ItemEntity ejected = new ItemEntity(
            server, position.x, position.y, position.z, stack.copy(), motion.x, motion.y, motion.z
        );
        ejected.anvilcraft$setIsAdsorbable(true);
        server.addFreshEntity(ejected);
    }

    private void manualMove(BlockPos destPos) {
        // 更新物理位置
        this.moveToBlock(destPos, this.level().getBlockState(destPos));
        // 设置状态
        this.wasMoving = true;
        // 锁定目标
        this.targetPos = destPos;
    }

    /// 获取活塞移动方块的真实移动方向。
    /// 推出时(Extending)：方向为活塞朝向。
    /// 拉回时(!Extending)：方向为活塞朝向的反方向。
    private Direction getMovementDirection(PistonMovingBlockEntity be) {
        return be.isExtending() ? be.getDirection() : be.getDirection().getOpposite();
    }

    private void moveToBlock(BlockPos pos, BlockState state) {
        // 计算偏移量，保持实体相对于方块的位置不变
        Vec3 offset = this.position().subtract(Vec3.atLowerCornerOf(this.getCauldronPos()));
        this.setCauldronPos(pos);
        this.setCauldronState(state);
        this.setPos(Vec3.atLowerCornerOf(pos).add(offset));
        // 重置状态
        this.wasMoving = false;
        this.targetPos = null;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return false;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(CauldronOutletEntity.DATA_CAULDRON_POS, BlockPos.ZERO)
            .define(CauldronOutletEntity.DATA_ATTACHED_DIRECTION, Direction.UP)
            .define(CauldronOutletEntity.DATA_CAULDRON_STATE, Blocks.AIR.defaultBlockState());
    }

    public BlockPos getCauldronPos() {
        return this.entityData.get(CauldronOutletEntity.DATA_CAULDRON_POS);
    }

    public void setCauldronPos(BlockPos pos) {
        this.entityData.set(CauldronOutletEntity.DATA_CAULDRON_POS, pos);
    }

    public Direction getAttachedDirection() {
        return this.entityData.get(CauldronOutletEntity.DATA_ATTACHED_DIRECTION);
    }

    public void setAttachedDirection(Direction direction) {
        this.entityData.set(CauldronOutletEntity.DATA_ATTACHED_DIRECTION, direction);
    }

    public BlockState getCauldronState() {
        return this.entityData.get(CauldronOutletEntity.DATA_CAULDRON_STATE);
    }

    public void setCauldronState(BlockState state) {
        this.entityData.set(CauldronOutletEntity.DATA_CAULDRON_STATE, state);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput compoundTag) {
        this.setCauldronPos(compoundTag.read("cauldron_pos", BlockPos.CODEC)
            .or(() -> compoundTag.read("CauldronPos", BlockPos.CODEC)).orElse(BlockPos.ZERO));
        this.setAttachedDirection(Direction.from3DDataValue(
            compoundTag.getIntOr("attached_direction", compoundTag.getIntOr("AttachedDirection", 0))));
        this.setCauldronState(compoundTag.read("cauldron_state", BlockState.CODEC)
            .or(() -> compoundTag.read("CauldronState", BlockState.CODEC)).orElse(Blocks.AIR.defaultBlockState()));
        this.wasMoving = compoundTag.getBooleanOr("WasMoving", false);
        this.targetPos = compoundTag.read("TargetPos", BlockPos.CODEC).orElse(null);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput compoundTag) {
        compoundTag.putBoolean("WasMoving", this.wasMoving);
        if (this.targetPos != null) compoundTag.store("TargetPos", BlockPos.CODEC, this.targetPos);
        compoundTag.store("cauldron_state", BlockState.CODEC, this.getCauldronState());
        compoundTag.store("cauldron_pos", BlockPos.CODEC, this.getCauldronPos());
        compoundTag.putInt("attached_direction", this.getAttachedDirection().get3DDataValue());
    }

    @Override
    protected AABB makeBoundingBox(Vec3 position) {
        return EntityDimensions.scalable(0.375F, 0.375F).makeBoundingBox(position);
    }

    @Override
    public PushReaction getPistonPushReaction() {
        return PushReaction.IGNORE_ENTITY;
    }

}
