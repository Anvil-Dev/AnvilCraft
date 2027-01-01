package dev.dubhe.anvilcraft.block.entity;

import dev.dubhe.anvilcraft.AnvilCraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** 简易溜槽只向客户端同步盖板，物流库存单独保存。 */
public abstract class PlatedChuteBlockEntity extends BlockEntity implements ChutePlates.Holder {
    private final ChutePlates chutePlates = new ChutePlates(this);
    private int cooldown = 0;
    private long cooldownSetGameTime = Long.MIN_VALUE;
    protected boolean hasItems = false;

    protected PlatedChuteBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public int getCooldown() {
        return this.cooldown;
    }

    /**
     * 设置溜槽冷却，并记录设置时的游戏刻以避免同刻重复递减。
     *
     * @param cooldown 冷却刻数
     */
    public void setCooldown(int cooldown) {
        this.cooldown = cooldown;
        this.cooldownSetGameTime = this.level != null ? this.level.getGameTime() : Long.MIN_VALUE;
    }

    protected void resetCooldown() {
        this.setCooldown(AnvilCraft.CONFIG.machines.chuteMaxCooldown);
    }

    protected void tickCooldown() {
        if (this.level != null && this.cooldown > 0 && this.cooldownSetGameTime != this.level.getGameTime()) {
            this.cooldown--;
        }
    }

    protected void onInventoryChanged(boolean nowHasItems) {
        if (this.level == null || this.level.isClientSide) return;
        boolean becameNonEmpty = !this.hasItems && nowHasItems;
        this.hasItems = nowHasItems;
        if (becameNonEmpty) {
            this.resetCooldown();
        }
        this.setChanged();
    }

    @Override
    public ChutePlates getChutePlates() {
        return this.chutePlates;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Cooldown", this.cooldown);
        this.chutePlates.save(tag);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.cooldown = tag.getInt("Cooldown");
        this.cooldownSetGameTime = Long.MIN_VALUE;
        this.chutePlates.load(tag);
    }

    @Override
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
        this.chutePlates.load(tag);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        this.chutePlates.save(tag);
        return tag;
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(Connection connection, ClientboundBlockEntityDataPacket packet, HolderLookup.Provider registries) {
        this.handleUpdateTag(packet.getTag(), registries);
    }
}
