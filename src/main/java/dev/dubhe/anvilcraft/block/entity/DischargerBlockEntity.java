package dev.dubhe.anvilcraft.block.entity;

import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.api.power.IPowerProducer;
import dev.dubhe.anvilcraft.api.power.PowerComponentType;
import dev.dubhe.anvilcraft.block.power.generator.ChargerBlock;
import dev.dubhe.anvilcraft.recipe.ChargerChargingRecipe;
import lombok.Getter;
import lombok.Setter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.jspecify.annotations.Nullable;

public class DischargerBlockEntity extends AbstractEnergyMachineBlockEntity implements IPowerProducer {
    @Getter
    @Setter
    private boolean isFeDischarging;
    private boolean isFeDischarged;

    public DischargerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState blockState) {
        super(type, pos, blockState);
    }

    @Override
    protected boolean acceptsPower(int power) {
        return power > 0;
    }

    @Override
    protected boolean acceptsEnergy(EnergyHandler storage) {
        return storage.getAmountAsInt() > 0;
    }

    @Override
    protected boolean transferringEnergy() {
        return this.isFeDischarging;
    }

    @Override
    protected ItemStack startProcessing(ItemResource input) {
        @Nullable ChargerChargingRecipe recipe = this.getItemRecipe(input);
        if (recipe != null && this.acceptsPower(recipe.power())) {
            this.isFeDischarging = false;
            this.startRecipe(recipe);
            return recipe.result().create();
        }
        ItemStack stack = input.toStack();
        @Nullable EnergyHandler storage = energy(stack);
        if (storage == null || !this.acceptsEnergy(storage)) {
            return ItemStack.EMPTY;
        }
        this.isFeDischarging = true;
        this.timeLeft = storage.getAmountAsInt();
        this.timeTotalCache = storage.getCapacityAsInt();
        this.powerValue = 64;
        return stack;
    }

    @Override
    protected void advance() {
        if (this.isFeDischarging) {
            this.dischargeEnergy();
        } else {
            this.timeLeft--;
        }
        if (this.timeLeft == 0) {
            this.timeTotalCache = 0;
        }
    }

    private void dischargeEnergy() {
        @Nullable EnergyHandler storage = energy(this.itemHandler.getStacks().get(PROCESSING));
        if (storage == null) {
            this.powerValue = 0;
            return;
        }
        int current = storage.getAmountAsInt();
        if (current <= 0) {
            this.isFeDischarging = false;
            this.isFeDischarged = true;
            this.timeLeft = 0;
            return;
        }
        try (var transaction = Transaction.openRoot()) {
            int extracted = storage.extract(Math.min(AnvilCraft.CONFIG.machines.dischargerFePerTick, current), transaction);
            transaction.commit();
            this.powerValue = (int) (extracted * (1 - AnvilCraft.CONFIG.machines.powerConverter.loss)
                / AnvilCraft.CONFIG.machines.powerConverter.efficiency);
            this.timeLeft = current - extracted;
            this.timeTotalCache = storage.getCapacityAsInt();
        }
    }

    @Override
    protected void finish(ItemResource processed) {
        this.itemHandler.set(OUTPUT, processed, 1);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        // 配方在开始时就把原料换成产物，重载时无法从加工槽反推发电功率。
        if (this.timeLeft > 0 && !this.isFeDischarging) {
            output.putInt("PowerValue", this.powerValue);
        }
        output.putBoolean("FeDischarging", this.isFeDischarging);
        output.putBoolean("FeDischarged", this.isFeDischarged);
    }

    @Override
    public void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.isFeDischarging = input.getBooleanOr("FeDischarging", false);
        this.isFeDischarged = input.getBooleanOr("FeDischarged", false);
        this.powerValue = this.timeLeft > 0 && !this.isFeDischarging && !this.itemHandler.getResource(PROCESSING).isEmpty()
            ? Math.max(0, input.getIntOr("PowerValue", 0)) : 0;
    }

    @Override
    public int getOutputPower() {
        return !this.getBlockState().getValue(ChargerBlock.POWERED) ? this.powerValue : 0;
    }

    @Override
    public PowerComponentType getComponentType() {
        return PowerComponentType.PRODUCER;
    }

    @Override
    public void stopProcessing() {
        this.timeLeft = 0;
        this.timeTotalCache = 0;
        this.isFeDischarging = false;
        this.isFeDischarged = false;
        this.powerValue = 0;
    }

    @Override
    public double getProgress() {
        if (this.timeTotalCache == 0) {
            return 0;
        }
        // 放电器：进度从满衰减到空 (remaining / total)
        return Math.max(0, Math.min(1, (double) this.timeLeft / this.timeTotalCache));
    }

    @Override
    public Boolean getState() {
        return Boolean.FALSE;
    }
}
