package dev.dubhe.anvilcraft.block.entity;

import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.api.power.IPowerConsumer;
import dev.dubhe.anvilcraft.api.power.PowerComponentType;
import dev.dubhe.anvilcraft.block.power.generator.ChargerBlock;
import dev.dubhe.anvilcraft.recipe.ChargerChargingRecipe;
import lombok.Getter;
import lombok.Setter;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.jspecify.annotations.Nullable;

public class ChargerBlockEntity extends AbstractEnergyMachineBlockEntity implements IPowerConsumer {
    @Getter
    @Setter
    private boolean isFeCharging;
    private boolean isFeCharged;
    private int feCooldown;

    public ChargerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState blockState) {
        super(type, pos, blockState);
    }

    @Override
    protected boolean acceptsPower(int power) {
        return power < 0;
    }

    @Override
    protected boolean acceptsEnergy(EnergyHandler storage) {
        return storage.getAmountAsInt() < storage.getCapacityAsInt();
    }

    @Override
    protected boolean transferringEnergy() {
        return this.isFeCharging;
    }

    @Override
    protected ItemStack startProcessing(ItemResource input) {
        return this.startCharging(input) ? input.toStack() : ItemStack.EMPTY;
    }

    private boolean startCharging(ItemResource input) {
        @Nullable ChargerChargingRecipe recipe = this.getItemRecipe(input);
        if (recipe != null && this.acceptsPower(recipe.power())) {
            this.isFeCharging = false;
            this.startRecipe(recipe);
            return true;
        }
        @Nullable EnergyHandler storage = energy(input.toStack());
        if (storage == null || !this.acceptsEnergy(storage)) {
            return false;
        }
        this.isFeCharging = true;
        this.feCooldown = 0;
        this.timeTotalCache = storage.getCapacityAsInt();
        this.timeLeft = this.timeTotalCache - storage.getAmountAsInt();
        this.powerValue = 0;
        return true;
    }

    /** 蓝图必须按加工槽实际提供的原料计算功耗，只有创造模式可保留配方进度。 */
    public void restoreBlueprintCharging(boolean preserveProgress) {
        final int remaining = this.timeLeft;
        this.stopProcessing();
        ItemResource input = this.itemHandler.getResource(PROCESSING);
        if (input.isEmpty()) {
            return;
        }
        if (!this.startCharging(input)) {
            this.isFeCharged = true;
            return;
        }
        if (preserveProgress && !this.isFeCharging) {
            this.timeLeft = Math.clamp(remaining, 0, this.timeLeft);
            if (this.timeLeft == 0) {
                this.powerValue = 0;
            }
        }
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (!(this.level instanceof ServerLevel) || this.timeLeft <= 0 || this.isFeCharging || this.powerValue != 0) {
            return;
        }
        // 已开始的配方若只保存了进度，必须按加工槽原料恢复耗电。
        ItemResource input = this.itemHandler.getResource(PROCESSING);
        if (input.isEmpty()) {
            return;
        }
        @Nullable ChargerChargingRecipe recipe = this.getItemRecipe(input);
        if (recipe != null && this.acceptsPower(recipe.power())) {
            this.powerValue = recipe.power();
            this.setChanged();
        }
    }

    @Override
    protected void advance() {
        if (!this.isGridWorking()) {
            return;
        }
        if (!this.isFeCharging) {
            this.timeLeft--;
            return;
        }
        @Nullable EnergyHandler storage = energy(this.itemHandler.getStacks().get(PROCESSING));
        int power = this.getInputPower();
        if (storage == null || power <= 0) {
            return;
        }
        int remaining = storage.getCapacityAsInt() - storage.getAmountAsInt();
        if (remaining <= 0) {
            this.isFeCharging = false;
            this.isFeCharged = true;
            this.timeLeft = 0;
            this.timeTotalCache = 0;
            return;
        }
        if (this.feCooldown <= 0) {
            int interval = AnvilCraft.CONFIG.machines.powerConverter.workInterval;
            this.feCooldown = interval;
            int rate = power * AnvilCraft.CONFIG.machines.powerConverter.efficiency;
            try (var transaction = Transaction.openRoot()) {
                storage.insert(rate * interval, transaction);
                transaction.commit();
            }
        } else {
            this.feCooldown--;
        }
        this.timeLeft = remaining;
        this.timeTotalCache = storage.getCapacityAsInt();
    }

    @Override
    protected void finish(ItemResource resource) {
        if (this.isFeCharging || this.isFeCharged) {
            this.itemHandler.set(OUTPUT, resource, 1);
        } else {
            @Nullable ChargerChargingRecipe recipe = this.getItemRecipe(resource);
            if (recipe == null || !this.acceptsPower(recipe.power())) {
                // 非配方物品直接移回输入槽
                // 如果下一件原料已入槽，改从已确认空闲的输出槽退回。
                int destination = this.itemHandler.getResource(0).isEmpty() ? 0 : 2;
                this.itemHandler.set(destination, resource, 1);
            } else {
                ItemStack transformed = recipe.assemble(new SingleRecipeInput(resource.toStack()));
                this.itemHandler.set(OUTPUT, ItemResource.of(transformed), transformed.getCount());
            }
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("PowerValue", this.powerValue);
        output.putBoolean("FeCharging", this.isFeCharging);
        output.putBoolean("FeCharged", this.isFeCharged);
        output.putInt("FeCooldown", this.feCooldown);
    }

    @Override
    public void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.powerValue = input.getIntOr("PowerValue", 0);
        this.isFeCharging = input.getBooleanOr("FeCharging", false);
        this.isFeCharged = input.getBooleanOr("FeCharged", false);
        this.feCooldown = input.getIntOr("FeCooldown", 0);
    }

    @Override
    public int getInputPower() {
        if (this.getBlockState().getValue(ChargerBlock.POWERED)) {
            return 0;
        }
        return -this.powerValue;
    }

    /** 按电网统一分配的余量更新装备充电负载，避免重复占用其他设备的功率。 */
    public int refreshGridDemand(long available) {
        if (!this.isFeCharging) {
            return this.getInputPower();
        }
        int power = 0;
        if (this.timeLeft > 0 && !this.getBlockState().getValue(ChargerBlock.POWERED)) {
            if (available >= 512) {
                power = 512;
            } else if (available >= 256) {
                power = 256;
            } else if (available >= 128) {
                power = 128;
            } else if (available >= 64) {
                power = 64;
            }
        }
        this.powerValue = -power;
        return power;
    }

    @Override
    public PowerComponentType getComponentType() {
        return PowerComponentType.CONSUMER;
    }

    @Override
    public void stopProcessing() {
        this.timeLeft = 0;
        this.timeTotalCache = 0;
        this.isFeCharging = false;
        this.isFeCharged = false;
        this.feCooldown = 0;
        this.powerValue = 0;
    }

    public int getOutputPower() {
        return 0;
    }

    @Override
    public double getProgress() {
        if (this.timeTotalCache == 0) {
            return 0;
        }
        return Math.max(0, Math.min(1, 1 - (double) this.timeLeft / this.timeTotalCache));
    }

    @Override
    public Boolean getState() {
        return Boolean.TRUE;
    }
}
