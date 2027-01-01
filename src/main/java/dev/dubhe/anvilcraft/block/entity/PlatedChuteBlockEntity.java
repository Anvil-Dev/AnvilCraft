package dev.dubhe.anvilcraft.block.entity;

import dev.dubhe.anvilcraft.AnvilCraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** 简易溜槽只向客户端同步盖板，物流库存单独保存。 */
public abstract class PlatedChuteBlockEntity extends BlockEntity implements ChutePlates.Holder {
    private final ChutePlates chutePlates = new ChutePlates(this);
    private int cooldown = 0;
    private long cooldownSetGameTime = Long.MIN_VALUE;

    protected PlatedChuteBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public int getCooldown() {
        return this.cooldown;
    }

    /// 设置溜槽冷却，并记录设置时的游戏刻以避免同刻重复递减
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

    @Override
    public ChutePlates getChutePlates() {
        return this.chutePlates;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("Cooldown", this.cooldown);
        this.chutePlates.save(output);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.cooldown = input.getIntOr("Cooldown", 0);
        this.cooldownSetGameTime = Long.MIN_VALUE;
        this.chutePlates.load(input);
    }

    @Override
    public void handleUpdateTag(ValueInput input) {
        this.chutePlates.load(input);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
        this.chutePlates.save(output);
        return output.buildResult();
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(Connection connection, ValueInput input) {
        this.handleUpdateTag(input);
    }
}
