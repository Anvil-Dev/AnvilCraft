package dev.dubhe.anvilcraft.block.entity;

import com.mojang.serialization.MapCodec;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.api.event.TeslaStrikeEvent;
import dev.dubhe.anvilcraft.api.item.IDiskCloneable;
import dev.dubhe.anvilcraft.api.power.IPowerConsumer;
import dev.dubhe.anvilcraft.api.power.PowerComponentType;
import dev.dubhe.anvilcraft.api.power.PowerGrid;
import dev.dubhe.anvilcraft.api.teslatower.HasCustomNameFilter;
import dev.dubhe.anvilcraft.api.teslatower.IsEntityIdFilter;
import dev.dubhe.anvilcraft.api.teslatower.IsFriendlyFilter;
import dev.dubhe.anvilcraft.api.teslatower.IsOnVehicleFilter;
import dev.dubhe.anvilcraft.api.teslatower.IsPetFilter;
import dev.dubhe.anvilcraft.api.teslatower.IsPlayerFilter;
import dev.dubhe.anvilcraft.api.teslatower.IsPlayerIdFilter;
import dev.dubhe.anvilcraft.api.teslatower.TeslaFilter;
import dev.dubhe.anvilcraft.block.power.consumer.TeslaTowerBlock;
import dev.dubhe.anvilcraft.block.state.Vertical4PartHalf;
import dev.dubhe.anvilcraft.entity.WeaponBeamEntity;
import dev.dubhe.anvilcraft.init.ModMenuTypes;
import dev.dubhe.anvilcraft.init.ModSoundEvents;
import dev.dubhe.anvilcraft.init.block.ModBlockEntities;
import dev.dubhe.anvilcraft.init.block.ModBlocks;
import dev.dubhe.anvilcraft.inventory.TeslaTowerMenu;
import dev.dubhe.anvilcraft.network.TeslaFilterSyncPacket;
import dev.dubhe.anvilcraft.util.DistanceComparator;
import it.unimi.dsi.fastutil.Pair;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LightningRodBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.EventHooks;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Slf4j
public class TeslaTowerBlockEntity extends BlockEntity
    implements IPowerConsumer, MenuProvider, IDiskCloneable {
    private final ArrayList<Pair<TeslaFilter, String>> allowList = new ArrayList<>();
    private int tickCount = AnvilCraft.CONFIG.machines.teslaTowerStrikeCooldown;
    private int flashTimer = 0;
    @Getter
    private long lastStrikeTime = 0;
    @Setter
    @Getter
    private @Nullable PowerGrid grid;
    private @Nullable LivingEntity targetEntity;
    @Getter
    private @Nullable UUID targetEntityUUID;
    @Getter
    private @Nullable BlockPos targetLightningRod;

    public TeslaTowerBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlockEntities.TESLA_TOWER.get(), pos, blockState);
    }

    private TeslaTowerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState blockState) {
        super(type, pos, blockState);
    }

    public static TeslaTowerBlockEntity createBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState blockState) {
        return new TeslaTowerBlockEntity(type, pos, blockState);
    }

    @Override
    public PowerComponentType getComponentType() {
        if (this.getLevel() == null) return PowerComponentType.INVALID;
        if (!this.getBlockState().is(ModBlocks.TESLA_TOWER.get())) return PowerComponentType.INVALID;
        if (this.getBlockState().getValue(TeslaTowerBlock.HALF) != Vertical4PartHalf.BOTTOM) return PowerComponentType.INVALID;
        return PowerComponentType.CONSUMER;
    }

    @Override
    public int getInputPower() {
        if (this.level == null) return 0;
        BlockState state = this.level.getBlockState(this.getBlockPos());
        return state.getValue(TeslaTowerBlock.HALF) == Vertical4PartHalf.BOTTOM
            && state.getValue(TeslaTowerBlock.SWITCH) == Switch.ON ? 128 : 0;
    }

    @Override
    public @Nullable Level getCurrentLevel() {
        return this.level;
    }

    @Override
    public BlockPos getPos() {
        return this.getBlockPos();
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (this.targetEntityUUID != null) output.store("TargetEntityUUID", UUIDUtil.CODEC, this.targetEntityUUID);
        if (this.targetLightningRod != null) {
            output.putIntArray(
                "TargetLightningRod",
                new int[]{
                    this.targetLightningRod.getX(),
                    this.targetLightningRod.getY(),
                    this.targetLightningRod.getZ()
                }
            );
        }
        output.putLong("LastStrikeTime", this.lastStrikeTime);
        output.putInt("WhiteListSize", this.allowList.size());
        for (int i = 0; i < this.allowList.size(); i++) {
            Pair<TeslaFilter, String> entry = this.allowList.get(i);
            output.putString("WhiteListId" + i, entry.first().getId());
            output.putString("WhiteListArg" + i, entry.second());
        }
    }

    @Override
    public void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.targetEntityUUID = input.read("TargetEntityUUID", UUIDUtil.CODEC).orElse(null);
        if (input.getIntArray("TargetLightningRod").isPresent()) {
            int[] arr = input.getIntArray("TargetLightningRod").orElse(new int[0]);
            this.targetLightningRod = new BlockPos(arr[0], arr[1], arr[2]);
        } else {
            this.targetLightningRod = null;
        }
        this.lastStrikeTime = input.getLongOr("LastStrikeTime", 0);
        this.allowList.clear();
        var savedSize = input.getInt("WhiteListSize");
        if (savedSize.isPresent()) {
            for (int i = 0; i < savedSize.get(); i++) {
                String id = input.getStringOr("WhiteListId" + i, "");
                String arg = input.getStringOr("WhiteListArg" + i, "");
                this.allowList.add(Pair.of(TeslaFilter.getFilter(id), arg));
            }
        } else {
            CompoundTag legacy = input.read(MapCodec.assumeMapUnsafe(CompoundTag.CODEC)).orElseGet(CompoundTag::new);
            for (String key : legacy.keySet()) {
                String[] parts = key.split("_-_");
                if (parts.length != 2) continue;
                this.allowList.add(Pair.of(TeslaFilter.getFilter(parts[0]), legacy.getStringOr(key, "")));
            }
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        tag.putLong("LastStrikeTime", this.lastStrikeTime);
        if (this.targetEntityUUID != null) {
            tag.store("TargetEntityUUID", UUIDUtil.CODEC, this.targetEntityUUID);
        }
        if (this.targetLightningRod != null) {
            tag.putIntArray("TargetLightningRod", new int[]{
                this.targetLightningRod.getX(),
                this.targetLightningRod.getY(),
                this.targetLightningRod.getZ()
            });
        }
        tag.putInt("WhiteListSize", this.allowList.size());
        for (int i = 0; i < this.allowList.size(); i++) {
            Pair<TeslaFilter, String> entry = this.allowList.get(i);
            tag.putString("WhiteListId" + i, entry.first().getId());
            tag.putString("WhiteListArg" + i, entry.second());
        }
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(Connection connection, ValueInput input) {
        this.loadAdditional(input);
    }

    public void tick() {
        if (this.level == null) return;
        BlockState state = this.level.getBlockState(this.getBlockPos());
        if (!state.is(ModBlocks.TESLA_TOWER.get())) return;
        if (state.getValue(TeslaTowerBlock.HALF) != Vertical4PartHalf.BOTTOM) return;
        if (this.getGrid() == null) {
            PowerGrid.addComponent(this);
        }
        if (this.getComponentType() == PowerComponentType.INVALID) {
            this.targetEntity = null;
            this.targetEntityUUID = null;
            this.targetLightningRod = null;
        }
        this.flushState(this.level, this.getBlockPos());
        this.flushState(this.level, this.getBlockPos().above(1));
        this.flushState(this.level, this.getBlockPos().above(2));
        this.flushState(this.level, this.getBlockPos().above(3));
        if (this.level.isClientSide()) return;
        if (this.flashTimer > 0) {
            this.flashTimer--;
            if (this.flashTimer == 0) {
                this.targetEntity = null;
                this.targetEntityUUID = null;
                this.targetLightningRod = null;
                this.level.sendBlockUpdated(this.getBlockPos(), state, state, 2);
            }
        }
        if (!this.isGridWorking() || state.getValue(TeslaTowerBlock.SWITCH) == Switch.OFF) {
            this.tickCount = AnvilCraft.CONFIG.machines.teslaTowerStrikeCooldown;
            final boolean hasChanged = this.targetEntity != null || this.targetEntityUUID != null || this.targetLightningRod != null;
            this.targetEntity = null;
            this.targetEntityUUID = null;
            this.targetLightningRod = null;
            this.flashTimer = 0;
            if (hasChanged) {
                this.setChanged();
                this.level.sendBlockUpdated(this.getBlockPos(), state, state, 2);
            }
            return;
        }
        if (this.tickCount > 0) {
            this.tickCount--;
            return;
        }
        this.tickCount = AnvilCraft.CONFIG.machines.teslaTowerStrikeCooldown;
        this.tickCount--;
        AABB aabb = new AABB(this.getBlockPos().above(3)).expandTowards(8, 8, 8).expandTowards(-8, -8, -8);
        if (this.targetEntity != null) {
            if (!this.targetEntity.isAlive()) {
                this.clearTargetEntity(state);
            } else {
                AABB boundingBox = this.targetEntity.getBoundingBox();
                if (!aabb.intersects(boundingBox)) {
                    this.clearTargetEntity(state);
                }
            }
        }
        Optional<LivingEntity> target = this.level.getEntitiesOfClass(LivingEntity.class, aabb)
            .stream()
            .filter(LivingEntity::isAlive)
            .filter(it -> this.allowList.stream().noneMatch(it2 -> it2.left().match(it, it2.right())))
            .min((e1, e2) -> new DistanceComparator(Vec3.atCenterOf(this.getBlockPos())).compare(e1.position(), e2.position()));
        if (target.isPresent()) {
            LivingEntity targetEntity = target.get();
            if (NeoForge.EVENT_BUS.post(new TeslaStrikeEvent.TargetEntity(this.level, this, targetEntity)).isCanceled()) {
                this.clearTargetEntity(state);
                return;
            }
            this.targetEntity = targetEntity;
            this.targetEntityUUID = targetEntity.getUUID();
            this.lastStrikeTime = this.level.getGameTime();
            this.level.sendBlockUpdated(this.getBlockPos(), state, state, 2);
            if (this.level instanceof ServerLevel serverLevel) {
                this.strikeChain(serverLevel, state, targetEntity);
            }
            this.flashTimer = 5;
            this.level.playSound(null, this.getBlockPos(), ModSoundEvents.TESLA_TOWER_STRIKE.get(), SoundSource.BLOCKS, 1.0f, 1.0f);
        } else {
            ArrayList<BlockPos> lightningRods = new ArrayList<>();
            BlockPos.betweenClosedStream(aabb)
                .forEach(it -> {
                    BlockState blockState = this.level.getBlockState(it);
                    if (blockState.getBlock() instanceof LightningRodBlock) {
                        lightningRods.add(it.immutable());
                    }
                });
            Optional<BlockPos> targetBlock = lightningRods.stream()
                .min((b1, b2) -> new DistanceComparator(Vec3.atCenterOf(this.getBlockPos()))
                    .compare(Vec3.atCenterOf(b1), Vec3.atCenterOf(b2)));
            if (targetBlock.isEmpty()) return;
            BlockPos targetLightningRod = targetBlock.get();
            if (NeoForge.EVENT_BUS.post(new TeslaStrikeEvent.TargetBlock(this.level, this, targetLightningRod)).isCanceled()) {
                this.targetLightningRod = null;
                this.level.sendBlockUpdated(this.getBlockPos(), state, state, 2);
                return;
            }
            this.targetLightningRod = targetLightningRod;
            this.lastStrikeTime = this.level.getGameTime();
            this.level.sendBlockUpdated(this.getBlockPos(), state, state, 2);
            BlockState targetState = this.level.getBlockState(targetLightningRod);
            if (targetState.getBlock() instanceof LightningRodBlock rodBlock) {
                rodBlock.onLightningStrike(targetState, this.level, targetLightningRod);
            }
            this.flashTimer = 5;
            this.level.playSound(null, this.getBlockPos(), ModSoundEvents.TESLA_TOWER_STRIKE.get(), SoundSource.BLOCKS, 1.0f, 1.0f);
        }
    }

    private void strikeChain(ServerLevel level, BlockState state, LivingEntity first) {
        Set<Integer> struck = new HashSet<>();
        LivingEntity target = first;
        Vec3 start = first.getEyePosition();
        for (int jump = 0; jump < 4 && target != null; jump++) {
            if (jump > 0 && NeoForge.EVENT_BUS.post(new TeslaStrikeEvent.TargetEntity(level, this, target)).isCanceled()) {
                break;
            }
            struck.add(target.getId());
            Vec3 hitPos = target.getEyePosition();
            LivingEntity origin = this.thunderHit(level, target, 40.0F - jump * 10.0F);
            if (origin == null) break;
            struck.add(origin.getId());
            if (jump == 0) {
                this.targetEntity = origin;
                this.targetEntityUUID = origin.getUUID();
                level.sendBlockUpdated(this.getBlockPos(), state, state, 2);
            } else {
                level.addFreshEntity(WeaponBeamEntity.create(level, start, hitPos, WeaponBeamEntity.TESLA));
            }
            if (jump == 3) break;
            start = origin.getEyePosition();
            target = level.getEntitiesOfClass(LivingEntity.class, origin.getBoundingBox().inflate(4.0), candidate ->
                candidate.isAlive() && !struck.contains(candidate.getId())
                    && this.allowList.stream().noneMatch(filter -> filter.left().match(candidate, filter.right()))
            ).stream().min(Comparator.comparingDouble(candidate -> candidate.distanceToSqr(origin))).orElse(null);
        }
    }

    @Nullable
    private LivingEntity thunderHit(ServerLevel level, LivingEntity target, float damage) {
        LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
        if (bolt == null) return null;
        bolt.setPos(target.position());
        bolt.setDamage(0.0F);
        if (EventHooks.onEntityStruckByLightning(target, bolt)) return null;
        AABB area = new AABB(target.position(), target.position()).inflate(1.5);
        List<LivingEntity> nearby = level.getEntitiesOfClass(LivingEntity.class, area);
        target.thunderHit(level, bolt);
        LivingEntity result = target;
        if (target.isRemoved()) {
            result = level.getEntitiesOfClass(LivingEntity.class, area, candidate ->
                candidate.isAlive() && !nearby.contains(candidate)
            ).stream().min(Comparator.comparingDouble(candidate -> candidate.distanceToSqr(target))).orElse(target);
        }
        result.hurtServer(level, level.damageSources().lightningBolt(), damage);
        return result;
    }

    private void clearTargetEntity(BlockState state) {
        this.targetEntity = null;
        this.targetEntityUUID = null;
        this.level.sendBlockUpdated(this.getBlockPos(), state, state, 2);
    }

    public void initAllowList(Player player) {
        this.allowList.add(Pair.of(new IsPlayerFilter(), ""));
        this.allowList.add(Pair.of(new IsPlayerIdFilter(), player.getName().getString()));
        this.allowList.add(Pair.of(new IsPetFilter(), ""));
        this.allowList.add(Pair.of(new HasCustomNameFilter(), ""));
        this.allowList.add(Pair.of(new IsEntityIdFilter(), "minecraft:villager"));
        this.allowList.add(Pair.of(new IsEntityIdFilter(), "minecraft:wandering_trader"));
        this.allowList.add(Pair.of(new IsFriendlyFilter(), ""));
        this.allowList.add(Pair.of(new IsOnVehicleFilter(), ""));
    }

    public void addFilter(String id, String arg) {
        if (this.level == null) return;
        BlockState blockState = this.level.getBlockState(this.getBlockPos());
        int offsetY = blockState.getValue(TeslaTowerBlock.HALF).getOffsetY();
        if (this.level.getBlockEntity(this.getBlockPos().above(-offsetY)) instanceof TeslaTowerBlockEntity teslaTowerBlockEntity) {
            teslaTowerBlockEntity.allowList.add(Pair.of(TeslaFilter.getFilter(id), arg));
            teslaTowerBlockEntity.setChanged();
        }
    }

    public void removeFilter(String id, String arg) {
        if (this.level == null) return;
        BlockState blockState = this.level.getBlockState(this.getBlockPos());
        int offsetY = blockState.getValue(TeslaTowerBlock.HALF).getOffsetY();
        if (this.level.getBlockEntity(this.getBlockPos().above(-offsetY)) instanceof TeslaTowerBlockEntity teslaTowerBlockEntity) {
            teslaTowerBlockEntity.allowList.removeIf(pair -> pair.first().getId().equals(id) && pair.second().equals(arg));
            teslaTowerBlockEntity.setChanged();
        }
    }

    public void handleSync(List<Pair<TeslaFilter, String>> filters) {
        if (this.level == null) return;
        BlockState blockState = this.level.getBlockState(this.getBlockPos());
        int offsetY = blockState.getValue(TeslaTowerBlock.HALF).getOffsetY();
        if (this.level.getBlockEntity(this.getBlockPos().above(-offsetY)) instanceof TeslaTowerBlockEntity teslaTowerBlockEntity) {
            teslaTowerBlockEntity.allowList.clear();
            teslaTowerBlockEntity.allowList.addAll(filters);
            teslaTowerBlockEntity.setChanged();
        }
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.anvilcraft.tesla_tower");
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int i, Inventory inventory, Player player) {
        if (this.level == null) {
            return null;
        }
        BlockState blockState = this.level.getBlockState(this.getBlockPos());
        int offsetY = blockState.getValue(TeslaTowerBlock.HALF).getOffsetY();
        if (this.level.getBlockEntity(this.getBlockPos().above(-offsetY)) instanceof TeslaTowerBlockEntity teslaTowerBlockEntity) {
            return new TeslaTowerMenu(ModMenuTypes.TESLA_TOWER.get(), i, inventory, teslaTowerBlockEntity);
        }
        return null;
    }

    public List<Pair<TeslaFilter, String>> getAllowList() {
        if (this.level == null) return List.of();
        BlockState blockState = this.level.getBlockState(this.getBlockPos());
        int offsetY = blockState.getValue(TeslaTowerBlock.HALF).getOffsetY();
        if (this.level.getBlockEntity(this.getBlockPos().above(-offsetY)) instanceof TeslaTowerBlockEntity teslaTowerBlockEntity) {
            return teslaTowerBlockEntity.allowList;
        }
        return List.of();
    }

    @Override
    public void storeDiskData(ValueOutput output) {
        ValueOutput.ValueOutputList filters = output.childrenList("filters");
        for (var entry : this.allowList) {
            ValueOutput entryTag = filters.addChild();
            entryTag.putString("id", entry.first().getId());
            entryTag.putString("arg", entry.right());
        }
    }

    @Override
    public void applyDiskData(ValueInput input) {
        ValueInput.ValueInputList valueInputs = input.childrenListOrEmpty("filters");
        ArrayList<Pair<TeslaFilter, String>> filters = new ArrayList<>();
        valueInputs.forEach(it -> {
            Optional<String> id = it.getString("id");
            Optional<String> arg = it.getString("arg");
            if (id.isEmpty() || arg.isEmpty()) return;
            filters.add(Pair.of(TeslaFilter.getFilter(id.get()), arg.get()));
        });
        this.handleSync(filters);
    }

    @Override
    public void writeClientSideData(AbstractContainerMenu menu, RegistryFriendlyByteBuf buffer) {
        buffer.writeBlockPos(this.getBlockPos());
        TeslaFilterSyncPacket.STREAM_CODEC.encode(buffer, TeslaFilterSyncPacket.create(this.getAllowList()));
    }
}
