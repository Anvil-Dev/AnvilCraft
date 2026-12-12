package dev.dubhe.anvilcraft.block.entity;

import dev.dubhe.anvilcraft.api.IHasDisplayItem;
import dev.dubhe.anvilcraft.api.itemhandler.FilteredItemStackHandler;
import dev.dubhe.anvilcraft.api.itemhandler.IItemResourceHandlerHolder;
import dev.dubhe.anvilcraft.api.power.IPowerComponent;
import dev.dubhe.anvilcraft.api.power.PowerGrid;
import dev.dubhe.anvilcraft.block.power.generator.ChargerBlock;
import dev.dubhe.anvilcraft.init.recipe.ModRecipeTypes;
import dev.dubhe.anvilcraft.network.ChargerSyncPacket;
import dev.dubhe.anvilcraft.network.UpdateDisplayItemPacket;
import dev.dubhe.anvilcraft.recipe.ChargerChargingRecipe;
import dev.dubhe.anvilcraft.util.IStateListener;
import lombok.Getter;
import lombok.Setter;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import org.jspecify.annotations.Nullable;

/** 充放电器共用的三槽物品流转、进度保存和比较器同步逻辑。 */
public abstract class AbstractEnergyMachineBlockEntity extends BlockEntity
    implements IPowerComponent, IFilterBlockEntity, IStateListener<Boolean>, IItemResourceHandlerHolder, IHasDisplayItem {
    protected static final int INPUT = 0;
    protected static final int PROCESSING = 1;
    protected static final int OUTPUT = 2;

    @Getter
    @Setter
    protected int timeLeft;
    @Getter
    @Setter
    protected int timeTotalCache;
    protected int powerValue;
    private int signalCache;

    protected final FilteredItemStackHandler itemHandler = new FilteredItemStackHandler(3) {
        @Override
        public boolean isValid(int index, ItemResource resource) {
            return index == INPUT && super.isValid(index, resource);
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        protected int getCapacity(int index, ItemResource resource) {
            return this.getSlotLimit(index);
        }

        @Override
        public int extract(int index, ItemResource resource, int maxExtract, TransactionContext transaction) {
            return index == OUTPUT ? super.extract(index, resource, maxExtract, transaction) : 0;
        }

        @Override
        protected void onContentsChanged(int index, ItemStack previousContents) {
            super.onContentsChanged(index, previousContents);
            AbstractEnergyMachineBlockEntity.this.contentsChanged();
        }
    };

    @Getter
    private ItemStack displayItemStack = ItemStack.EMPTY;
    @Getter
    @Setter
    protected @Nullable PowerGrid grid;

    protected AbstractEnergyMachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    protected abstract boolean acceptsPower(int power);

    protected abstract boolean acceptsEnergy(EnergyHandler storage);

    protected abstract boolean transferringEnergy();

    protected abstract ItemStack startProcessing(ItemResource input);

    protected abstract void advance();

    protected abstract void finish(ItemResource processed);

    public abstract double getProgress();

    public abstract void stopProcessing();

    public boolean containsValidItem(ItemResource resource) {
        if (resource.isEmpty() || !(this.level instanceof ServerLevel)) {
            return false;
        }
        @Nullable ChargerChargingRecipe recipe = this.getItemRecipe(resource);
        if (recipe != null) {
            return this.acceptsPower(recipe.power());
        }
        @Nullable EnergyHandler storage = energy(resource.toStack());
        return storage != null && this.acceptsEnergy(storage);
    }

    protected static @Nullable EnergyHandler energy(ItemStack stack) {
        return stack.isEmpty() ? null : stack.getCapability(Capabilities.Energy.ITEM, ItemAccess.forStack(stack));
    }

    protected @Nullable ChargerChargingRecipe getItemRecipe(ItemResource resource) {
        if (!(this.level instanceof ServerLevel server)) {
            return null;
        }
        return server.recipeAccess().getRecipeFor(
            ModRecipeTypes.CHARGER_CHARGING.get(), new SingleRecipeInput(resource.toStack()), server
        ).map(RecipeHolder::value).orElse(null);
    }

    protected void startRecipe(ChargerChargingRecipe recipe) {
        // 开始加工的同一刻也会递减剩余时间。
        this.timeLeft = recipe.time() + 1;
        this.timeTotalCache = recipe.time();
        this.powerValue = recipe.power();
    }

    private void begin() {
        ItemResource input = this.itemHandler.getResource(INPUT);
        if (input.isEmpty() || !this.itemHandler.getResource(PROCESSING).isEmpty()) {
            return;
        }
        ItemStack processing = this.startProcessing(input);
        if (!processing.isEmpty()) {
            this.itemHandler.set(INPUT, ItemResource.EMPTY, 0);
            this.itemHandler.set(PROCESSING, ItemResource.of(processing), processing.getCount());
            this.syncProgress();
        }
    }

    private void moveResult() {
        ItemResource processed = this.itemHandler.getResource(PROCESSING);
        if (processed.isEmpty()) {
            return;
        }
        this.powerValue = 0;
        if (!this.itemHandler.getResource(OUTPUT).isEmpty()) {
            return;
        }
        this.finish(processed);
        this.itemHandler.set(PROCESSING, ItemResource.EMPTY, 0);
        this.stopProcessing();
    }

    public void tick(Level level, BlockPos pos) {
        this.flushState(level, pos);
        if (this.grid == null || level.getBlockState(pos).getValue(ChargerBlock.POWERED)) {
            return;
        }
        if (this.timeLeft == 0) {
            this.begin();
        }
        if (this.timeLeft > 0) {
            this.advance();
        }
        if (this.timeLeft == 0) {
            this.moveResult();
        }
        int signal = this.getAnalogRedstoneSignal();
        if (this.signalCache != signal) {
            this.signalCache = signal;
            level.updateNeighborsAt(pos, this.getBlockState().getBlock());
        }
        if (level.getGameTime() % 10 == 0) {
            this.syncProgress();
        }
    }

    private void syncProgress() {
        if (this.level instanceof ServerLevel server) {
            PacketDistributor.sendToPlayersTrackingChunk(
                server, server.getChunk(this.getBlockPos()).getPos(),
                new ChargerSyncPacket(this.getPos(), this.timeLeft, this.timeTotalCache, this.transferringEnergy())
            );
        }
    }

    private void contentsChanged() {
        if (!(this.level instanceof ServerLevel server)) {
            return;
        }
        this.setChanged();
        ItemStack display = this.getDisplayItemStackForRender();
        if (!ItemStack.matches(this.displayItemStack, display)) {
            this.displayItemStack = display.copy();
            PacketDistributor.sendToPlayersTrackingChunk(server, server.getChunk(this.getBlockPos()).getPos(),
                new UpdateDisplayItemPacket(this.displayItemStack, this.getPos()));
        }
        server.sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), Block.UPDATE_ALL);
    }

    private ItemStack getDisplayItemStackForRender() {
        for (int i = OUTPUT; i >= INPUT; i--) {
            if (!this.itemHandler.getResource(i).isEmpty()) {
                return this.itemHandler.getResource(i).toStack(this.itemHandler.getAmountAsInt(i));
            }
        }
        return ItemStack.EMPTY;
    }

    @Override
    public void updateDisplayItem(ItemStack stack) {
        this.displayItemStack = stack;
    }

    @Override
    public BlockPos getPos() {
        return this.getBlockPos();
    }

    @Override
    public @Nullable Level getCurrentLevel() {
        return this.getLevel();
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("TimeLeft", this.timeLeft);
        output.putInt("TimeTotalCache", this.timeTotalCache);
        this.itemHandler.serialize(output.child("Depository"));
    }

    @Override
    public void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.timeLeft = input.getIntOr("TimeLeft", 0);
        this.timeTotalCache = input.getIntOr("TimeTotalCache", 0);
        this.itemHandler.deserialize(input.childOrEmpty("Depository"));
    }

    public @Nullable ItemStack tryExtractItemFromSlot1() {
        ItemStack stack = this.itemHandler.getStacks().get(PROCESSING).copy();
        if (stack.isEmpty()) {
            return null;
        }
        this.itemHandler.set(PROCESSING, ItemResource.EMPTY, 0);
        this.stopProcessing();
        this.setChanged();
        return stack;
    }

    public int getAnalogRedstoneSignal() {
        if (this.itemHandler.getResource(INPUT).isEmpty() && this.itemHandler.getResource(PROCESSING).isEmpty()) {
            return 0;
        }
        return (int) Math.round(this.getProgress() * 15);
    }

    @Override
    public FilteredItemStackHandler getFilteredItemStackHandler() {
        return this.itemHandler;
    }

    @Override
    public ResourceHandler<ItemResource> getItemHandler() {
        return this.itemHandler;
    }

    @Override
    public boolean isFilterEnabled() {
        return true;
    }

    @Override
    public boolean isSlotDisabled(int slot) {
        return this.timeLeft > 0;
    }

    @Override
    public void notifyStateChanged(Boolean newState) {
        for (int slot = INPUT; slot <= OUTPUT; slot++) {
            ItemStack stack = this.itemHandler.getStacks().get(slot).copy();
            if (!stack.isEmpty() && this.level != null) {
                BlockPos pos = this.getBlockPos();
                Containers.dropItemStack(this.level, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, stack);
            }
            this.itemHandler.set(slot, ItemResource.EMPTY, 0);
        }
        this.stopProcessing();
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (this.level != null) {
            Containers.dropContents(this.level, pos, this.itemHandler.getStacks());
        }
    }
}
