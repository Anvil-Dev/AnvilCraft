package dev.dubhe.anvilcraft.block.entity;

import com.google.common.collect.ImmutableList;
import dev.anvilcraft.lib.v2.recipe.cache.IItemHandlerCache;
import dev.anvilcraft.lib.v2.recipe.util.ItemBatchPlan;
import dev.anvilcraft.lib.v2.util.MathUtil;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.api.event.FishTankEvent;
import dev.dubhe.anvilcraft.api.fluid.FluidHandlerWrapper;
import dev.dubhe.anvilcraft.api.fluid.IFluidHandlerHolder;
import dev.dubhe.anvilcraft.api.fluid.network.FluidNetworkManager;
import dev.dubhe.anvilcraft.api.itemhandler.IItemHandlerHolder;
import dev.dubhe.anvilcraft.api.itemhandler.ItemHandlerUtil;
import dev.dubhe.anvilcraft.api.itemhandler.PollableItemHandler;
import dev.dubhe.anvilcraft.block.FishTankBlock;
import dev.dubhe.anvilcraft.init.block.ModBlocks;
import dev.dubhe.anvilcraft.init.block.ModFluidTags;
import dev.dubhe.anvilcraft.init.block.ModFluids;
import dev.dubhe.anvilcraft.init.item.ModItemTags;
import dev.dubhe.anvilcraft.recipe.anvil.util.RecipeOutputTracker;
import dev.dubhe.anvilcraft.util.AnvilUtil;
import dev.dubhe.anvilcraft.util.ExperienceMending;
import dev.dubhe.anvilcraft.util.FireReforgingUtil;
import lombok.AccessLevel;
import lombok.Getter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MobBucketItem;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.common.world.AuxiliaryLightManager;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Unmodifiable;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;

@Getter
public class FishTankBlockEntity extends BlockEntity implements IItemHandlerHolder, IItemHandlerCache, IFluidHandlerHolder {
    private static final double EPSILON = 1.0 / 1024.0;
    public static final int CAPACITY = FluidType.BUCKET_VOLUME;
    private static final IItemHandler EMPTY_RECIPE_OUTPUT = new ItemStackHandler(0);

    private static final Vec3 FLUID_CONTENT_AREA_MIN = new Vec3(0.0625, 0.0625, 0.0625);
    private static final Vec3 FLUID_CONTENT_AREA_MAX = new Vec3(0.9375, 0.9375, 0.9375);
    private static final double FLUID_CONTENT_AREA_HEIGHT = 7.0 / 8;
    private static final String TAG_TROPICAL_FISH_DATA = "TropicalFishData";

    private final List<CompoundTag> tropicalFishData = new ArrayList<>() {
        @Override
        public boolean add(CompoundTag tag) {
            if (this.size() >= AnvilCraft.CONFIG.machines.fishTankMaxTropicalFish) return false;
            FishTankBlockEntity.this.setChanged();
            FishTankBlockEntity.this.sendUpdate();
            return super.add(tag);
        }

        @Override
        public CompoundTag removeLast() {
            FishTankBlockEntity.this.setChanged();
            FishTankBlockEntity.this.sendUpdate();
            return super.removeLast();
        }

        @Override
        public void clear() {
            FishTankBlockEntity.this.setChanged();
            FishTankBlockEntity.this.sendUpdate();
            super.clear();
        }
    };
    private AABB fluidContentArea = new AABB(FishTankBlockEntity.FLUID_CONTENT_AREA_MIN, FishTankBlockEntity.FLUID_CONTENT_AREA_MAX);
    private final FluidTank fluidHandler = new FluidTank(FishTankBlockEntity.CAPACITY) {
        @Override
        protected void onContentsChanged() {
            if (FishTankBlockEntity.this.applyingRecipePlan) {
                return;
            }
            FishTankBlockEntity.this.setChanged();
            FishTankBlockEntity.this.refreshIgnited();
            FishTankBlockEntity.this.sendUpdate();
            FishTankBlockEntity.this.sendNeighbourUpdate();
            FishTankBlockEntity.this.updateLightLevel();
            this.updateContentArea();

            if (this.getFluid().is(Fluids.WATER)) return;
            FishTankBlockEntity.this.dropFish();
            FishTankBlockEntity.this.updateFishState();
        }

        @Override
        public void setFluid(FluidStack fluid) {
            super.setFluid(fluid);
            this.onContentsChanged();
        }

        @Override
        public FluidTank readFromNBT(HolderLookup.Provider lookupProvider, CompoundTag nbt) {
            FluidTank tank = super.readFromNBT(lookupProvider, nbt);
            this.onContentsChanged();
            return tank;
        }

        private void updateContentArea() {
            double diffY = FishTankBlockEntity.FLUID_CONTENT_AREA_HEIGHT * (1.0 - (double) this.getFluidAmount() / this.getCapacity());
            Vec3 pos = FishTankBlockEntity.this.getBlockPos().getBottomCenter().subtract(0.5, 0, 0.5);
            FishTankBlockEntity.this.fluidContentArea = new AABB(
                FishTankBlockEntity.FLUID_CONTENT_AREA_MIN.add(pos),
                FishTankBlockEntity.FLUID_CONTENT_AREA_MAX.subtract(0, diffY, 0).add(pos)
            );
        }
    };

    /**
     * 0-7 为输出产物，<br>
     * 8-15 为输入原料
     */
    private final ItemStackHandler proxy = new ItemStackHandler(16) {
        @Override
        public ItemStack getStackInSlot(int slot) {
            if (slot < 8) {
                return FishTankBlockEntity.this.output.getStackInSlot(slot);
            } else {
                return FishTankBlockEntity.this.input.getStackInSlot(slot - 8);
            }
        }

        @Override
        public int getSlotLimit(int slot) {
            if (slot < 8) {
                return FishTankBlockEntity.this.output.getSlotLimit(slot);
            } else {
                return FishTankBlockEntity.this.input.getSlotLimit(slot - 8);
            }
        }

        @Override
        protected int getStackLimit(int slot, ItemStack stack) {
            if (slot < 8) {
                return this.getSlotLimit(slot);
            }
            return Math.min(this.getSlotLimit(slot), stack.getMaxStackSize());
        }

        @Override
        public void setSize(int size) {
        }

        @Override
        public void setStackInSlot(int slot, ItemStack stack) {
            if (slot < 8) {
                FishTankBlockEntity.this.output.setStackInSlot(slot, stack);
            } else {
                FishTankBlockEntity.this.input.setStackInSlot(slot - 8, stack);
            }
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot >= 8 && FishTankBlockEntity.this.input.isItemValid(slot - 8, stack);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (stack.isEmpty()) return ItemStack.EMPTY;
            if (!this.isItemValid(slot, stack)) return stack;
            this.validateSlotIndex(slot);

            ItemStack existing = this.getStackInSlot(slot);
            int limit = this.getStackLimit(slot, stack);

            if (!existing.isEmpty()) {
                if (!ItemStack.isSameItemSameComponents(stack, existing)) return stack;

                limit -= existing.getCount();
            }

            if (limit <= 0) return stack;

            boolean reachedLimit = stack.getCount() > limit;
            if (!simulate) {
                if (existing.isEmpty()) {
                    this.setStackInSlot(slot, reachedLimit ? stack.copyWithCount(limit) : stack);
                } else {
                    existing.grow(reachedLimit ? limit : stack.getCount());
                }
                this.onContentsChanged(slot);
            }
            return reachedLimit ? stack.copyWithCount(stack.getCount() - limit) : ItemStack.EMPTY;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (amount == 0) return ItemStack.EMPTY;
            this.validateSlotIndex(slot);

            ItemStack existing = this.getStackInSlot(slot);
            if (existing.isEmpty()) return ItemStack.EMPTY;

            int toExtract = Math.min(amount, existing.getMaxStackSize());
            if (existing.getCount() <= toExtract) {
                if (!simulate) {
                    this.setStackInSlot(slot, ItemStack.EMPTY);
                    this.onContentsChanged(slot);
                    return existing;
                } else {
                    return existing.copy();
                }
            } else {
                if (!simulate) {
                    this.setStackInSlot(slot, existing.copyWithCount(existing.getCount() - toExtract));
                    this.onContentsChanged(slot);
                }

                return existing.copyWithCount(toExtract);
            }
        }
    };
    private final PollableItemHandler input = new PollableItemHandler(8) {
        @Override
        public int getSlotLimit(int slot) {
            return Item.DEFAULT_MAX_STACK_SIZE;
        }

        @Override
        protected int getStackLimit(int slot, ItemStack stack) {
            return Math.min(this.getSlotLimit(slot), stack.getMaxStackSize());
        }

        @Override
        protected int getEmptyOrSmallerSlot(ItemStack stack) {
            int emptySlot = -1;
            for (int i = 7; i >= 0; i--) {
                ItemStack stackInSlot = this.getStackInSlot(i);
                if (stackInSlot.isEmpty()) {
                    if (emptySlot == -1) emptySlot = i;
                    continue;
                }
                if (ItemStack.isSameItemSameComponents(stackInSlot, stack)) {
                    // 同种原料只占一格，满组后也不能改用空格继续输入。
                    return i;
                }
            }
            return emptySlot;
        }

        @Override
        protected void onContentsChanged(int slot) {
            if (FishTankBlockEntity.this.applyingRecipePlan) {
                return;
            }
            FishTankBlockEntity.this.setChanged();
            if (
                FishTankBlockEntity.this.level == null
                || FishTankBlockEntity.this.level.getBlockEntity(FishTankBlockEntity.this.worldPosition) != FishTankBlockEntity.this
            ) {
                return;
            }
            FishTankBlockEntity.this.refreshIgnited();
            FishTankBlockEntity.this.sendUpdate();
        }
    };
    private final ItemStackHandler output = new ItemStackHandler(8) {
        private boolean autoOutputting = false;

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            ItemStack stackInSlot = this.getStackInSlot(slot);
            return stackInSlot.isEmpty() || ItemStack.isSameItemSameComponents(stackInSlot, stack);
        }

        @Override
        public int getSlotLimit(int slot) {
            return Item.DEFAULT_MAX_STACK_SIZE;
        }

        @Override
        protected int getStackLimit(int slot, ItemStack stack) {
            return Math.min(this.getSlotLimit(slot), stack.getMaxStackSize());
        }

        @Override
        protected void onContentsChanged(int slot) {
            if (FishTankBlockEntity.this.applyingRecipePlan) {
                return;
            }
            if (
                this.autoOutputting
                || FishTankBlockEntity.this.level == null
                || FishTankBlockEntity.this.level.getBlockEntity(FishTankBlockEntity.this.worldPosition) != FishTankBlockEntity.this
            ) {
                return;
            }
            this.checkAutoOutput(slot);
            FishTankBlockEntity.this.setChanged();
            FishTankBlockEntity.this.refreshIgnited();
            FishTankBlockEntity.this.sendUpdate();
        }

        void checkAutoOutput(int slot) {
            if (FishTankBlockEntity.this.processingRecipe) return;
            Level level = FishTankBlockEntity.this.level;
            if (level == null || level.isClientSide()) return;
            BlockState state = FishTankBlockEntity.this.getBlockState();
            if (!state.getValue(FishTankBlock.OUTLET)) return;
            Direction outletDir = state.getValue(FishTankBlock.FACING);
            BlockPos pos = FishTankBlockEntity.this.getBlockPos();
            List<IItemHandler> targets = FishTankBlockEntity.outletTargets(level, pos, outletDir);

            this.autoOutputting = true;
            try {
                while (true) {
                    ItemStack stack = this.getStackInSlot(slot);
                    if (stack.isEmpty()) break;

                    int outputAmount = Math.min(stack.getCount(), stack.getMaxStackSize());
                    if (targets == null || targets.isEmpty()) {
                        if (FishTankBlockEntity.isOutletBlocked(level, pos, outletDir)) break;
                        ItemStack toOutput = this.extractItem(slot, outputAmount, false);
                        FishTankBlockEntity.popResourceFromFace(level, pos, outletDir, toOutput);
                        continue;
                    }

                    int remaining = outputAmount;
                    ItemStack toOutput = stack.copyWithCount(outputAmount);
                    for (IItemHandler target : targets) {
                        ItemStack remainingCache = toOutput.copyWithCount(remaining);
                        if (ItemHandlerUtil.insertItem(target, remainingCache, true).getCount() == remaining) continue;
                        remaining = ItemHandlerUtil.insertItem(target, remainingCache, false).getCount();
                        if (remaining == 0) break;
                    }

                    int extracted = outputAmount - remaining;
                    if (extracted <= 0) break; // 目标容器已满，停止输出
                    this.extractItem(slot, extracted, false);
                }
            } finally {
                this.autoOutputting = false;
            }
            FishTankBlockEntity.this.setChanged();
            FishTankBlockEntity.this.refreshIgnited();
            FishTankBlockEntity.this.sendUpdate();
        }
    };
    // 配方的不同产物缓存会重复同步同一输出槽，全部提交前不能让输出口清空槽位。
    private boolean applyingRecipePlan;
    private boolean processingRecipe;
    private boolean processingOutput;
    private long lastRecipeProcessingGameTime = Long.MIN_VALUE;
    private boolean ignited = false;
    @Getter(AccessLevel.NONE)
    private @Nullable FishTankPreviews.Cache recipePreview;
    /**
     * 本次铁砧加工开始前的输入槽快照；{@code null} 表示当前不在加工中。
     * 用于把催化类配方（产物与底物相同）的产物归还输入槽。
     *
     * <p>该快照仅存于内存、不随 NBT 持久化：加工由铁砧落地事件驱动，
     * {@code beginRecipeProcessing} 与 {@code finishRecipeProcessing} 在
     * {@code AnvilEventListener.handleNeoAnvilRecipe} 中同步包围整个配方处理
     * （含产物实体生成与回收），因此快照生命周期不会跨越存档重载或方块卸载。</p>
     */
    private @Nullable ItemStack[] processingInputSnapshot;

    public FishTankBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState ignored, FishTankBlockEntity entity) {
        if (level instanceof ServerLevel serverLevel) {
            NeoForge.EVENT_BUS.post(new FishTankEvent.ServerTick(serverLevel, pos, entity));
            entity.mendItems(serverLevel);
        }
        if (!entity.fluidHandler.getFluid().is(Fluids.LAVA)) return;
        boolean changed = false;
        for (int slot = 0; slot < entity.input.getSlots(); slot++) {
            changed |= FireReforgingUtil.repair(
                entity.input.getStackInSlot(slot),
                AnvilCraft.CONFIG.equipment.fireReforgingRepairPerTick,
                level,
                pos
            );
        }
        if (!changed) return;
        entity.setChanged();
        entity.sendUpdate();
    }

    private void mendItems(ServerLevel level) {
        if (!this.fluidHandler.getFluid().is(ModFluids.EXP_FLUID)) {
            return;
        }
        for (int slot = 0; slot < this.input.getSlots(); slot++) {
            ItemStack stack = this.input.getStackInSlot(slot).copy();
            if (this.mendItem(stack, level)) {
                this.input.setStackInSlot(slot, stack);
            }
        }
    }

    private boolean mendItem(ItemStack stack, ServerLevel level) {
        if (!this.fluidHandler.getFluid().is(ModFluids.EXP_FLUID)) {
            return false;
        }
        return ExperienceMending.repair(stack, level, this.fluidHandler.getFluidAmount(),
            amount -> this.fluidHandler.drain(amount, IFluidHandler.FluidAction.EXECUTE).getAmount());
    }

    @Override
    public void onLoad() {
        super.onLoad();
        this.updateFishState();
        if (this.level != null && !this.level.isClientSide()) {
            FluidNetworkManager.INSTANCE.addContainer(this.level, this.getBlockPos());
        }
    }

    @Override
    public void setRemoved() {
        if (this.level != null && !this.level.isClientSide()) {
            FluidNetworkManager.INSTANCE.removeContainer(this.level, this.getBlockPos());
        }
        super.setRemoved();
    }

    /** 返回下一次落砧时鱼缸中参与加工的物品槽和流体。 */
    public List<LargeCauldronBlockEntity.RecipePreview> getRecipePreviews() {
        Level level = this.level;
        if (level == null) {
            return List.of();
        }
        boolean allowOutputs = this.lastRecipeProcessingGameTime != level.getGameTime();
        this.recipePreview = FishTankPreviews.get(this, level, this.recipePreview, allowOutputs);
        return this.recipePreview.results();
    }

    private void sendUpdate() {
        this.recipePreview = null;
        if (this.level == null || this.level.getBlockEntity(this.worldPosition) != this) return;
        this.level.sendBlockUpdated(
            this.getBlockPos(),
            this.getBlockState(),
            this.getBlockState(),
            Block.UPDATE_CLIENTS
        );
    }

    private void sendNeighbourUpdate() {
        if (this.level == null) return;
        this.level.updateNeighborsAt(this.getBlockPos(), this.getBlockState().getBlock());
    }

    private void updateLightLevel() {
        if (this.level == null) {
            return;
        }
        if (this.ignited) {
            return;
        }

        BlockPos pos = this.getBlockPos();
        AuxiliaryLightManager manager = this.level.getAuxLightManager(pos);
        if (manager == null) {
            return;
        }
        manager.setLightAt(pos, this.computeLightLevel());
    }

    private int computeLightLevel() {
        FluidStack stack = this.fluidHandler.getFluid();
        float fill = (float) this.fluidHandler.getFluidAmount() / this.fluidHandler.getCapacity();
        return (int) Math.ceil(stack.getFluidType().getLightLevel(stack) * fill);
    }

    @Override
    public ItemStackHandler getItemHandler() {
        return this.proxy;
    }

    @Override
    public IItemHandler getInput() {
        return this.processingOutput ? this.output : this.input;
    }

    @Override
    public IItemHandler getOutput() {
        return this.processingOutput ? FishTankBlockEntity.EMPTY_RECIPE_OUTPUT : this.output;
    }

    public PollableItemHandler getInputHandler() {
        return this.input;
    }

    public ItemStackHandler getOutputHandler() {
        return this.output;
    }

    /** 配方规划使用无世界引用的副本，避免匹配和流体转换提前修改真实鱼缸。 */
    public FishTankBlockEntity copyForRecipe() {
        FishTankBlockEntity snapshot = new FishTankBlockEntity(this.getType(), this.worldPosition, this.getBlockState());
        snapshot.applyingRecipePlan = true;
        snapshot.processingRecipe = true;
        snapshot.processingOutput = this.processingOutput;
        for (int slot = 0; slot < this.input.getSlots(); slot++) {
            snapshot.input.setStackInSlot(slot, this.input.getStackInSlot(slot).copy());
            snapshot.output.setStackInSlot(slot, this.output.getStackInSlot(slot).copy());
        }
        snapshot.fluidHandler.setFluid(this.fluidHandler.getFluid().copy());
        snapshot.ignited = this.ignited;
        return snapshot;
    }

    /** 输入、输出和流体采用同一批次前缀，完成后统一同步方块数据。 */
    public void applyRecipePlan(ItemBatchPlan plan, FluidStack fluid, boolean ignited) {
        List<ItemStack> inputs = plan.inputs();
        List<ItemStack> outputs = plan.outputs();
        this.applyingRecipePlan = true;
        try {
            for (int slot = 0; slot < this.input.getSlots(); slot++) {
                if (!this.processingOutput) {
                    this.input.setStackInSlot(slot, inputs.get(slot));
                }
                this.output.setStackInSlot(slot, outputs.get(slot));
            }
            this.ignited = ignited;
        } finally {
            this.applyingRecipePlan = false;
        }
        this.fluidHandler.setFluid(fluid.copy());
    }

    public void beginRecipeProcessing() {
        this.processingRecipe = true;
        boolean hasInput = !FishTankBlockEntity.isEmpty(this.input);
        long gameTime = this.level == null ? Long.MIN_VALUE + 1 : this.level.getGameTime();
        this.processingOutput = !hasInput
            && !FishTankBlockEntity.isEmpty(this.output)
            && gameTime != this.lastRecipeProcessingGameTime;
        if ((hasInput || this.processingOutput) && gameTime != this.lastRecipeProcessingGameTime) {
            this.lastRecipeProcessingGameTime = gameTime;
            if (this.processingOutput) {
                this.sendUpdate();
            }
        }
        if (hasInput) {
            // 快照本次加工前的输入槽，用于把“催化”类配方（产物与底物相同）
            // 生成的产物归还输入槽，实现底物不消耗（见 #4700）。
            ItemStack[] snapshot = new ItemStack[this.input.getSlots()];
            for (int slot = 0; slot < this.input.getSlots(); slot++) {
                ItemStack stack = this.input.getStackInSlot(slot);
                snapshot[slot] = stack.isEmpty() ? ItemStack.EMPTY : stack.copy();
            }
            this.processingInputSnapshot = snapshot;
        }
    }

    public void finishRecipeProcessing() {
        this.processingOutput = false;
        this.processingInputSnapshot = null;
        this.processingRecipe = false;
        if (this.getBlockState().getValue(FishTankBlock.OUTLET)) this.tryAutoOutputResults();
    }

    /**
     * 接收配方产物。若本次加工消耗的输入与产物为同一物品（催化类配方），
     * 把产物归还输入槽而不是送入产物槽，使底物净消耗为零且不会被主动输出排出。
     *
     * @return 无法收纳的剩余物品
     */
    public ItemStack insertRecipeOutputReturningCatalyst(ItemStack stack) {
        ItemStack[] snapshot = this.processingInputSnapshot;
        if (snapshot == null) {
            return this.insertRecipeOutput(stack);
        }
        ItemStack remaining = stack.copy();
        for (int slot = 0; slot < this.input.getSlots() && !remaining.isEmpty(); slot++) {
            ItemStack before = snapshot[slot];
            if (before.isEmpty()) continue;
            ItemStack after = this.input.getStackInSlot(slot);
            int consumed = before.getCount() - after.getCount();
            if (consumed <= 0 || !ItemStack.isSameItemSameComponents(before, remaining)) continue;
            int refund = Math.min(consumed, remaining.getCount());
            ItemStack toRefund = remaining.copyWithCount(refund);
            ItemStack left = ItemHandlerUtil.insertItem(this.input, toRefund, false);
            int accepted = refund - left.getCount();
            if (accepted > 0) {
                snapshot[slot].shrink(accepted);
                remaining.shrink(accepted);
            }
        }
        if (remaining.isEmpty()) {
            return ItemStack.EMPTY;
        }
        return this.insertRecipeOutput(remaining);
    }

    public ItemStack insertRecipeOutput(ItemStack stack) {
        return ItemHandlerUtil.insertItem(this.output, stack, false);
    }

    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    private static boolean isEmpty(IItemHandler handler) {
        for (int slot = 0; slot < handler.getSlots(); slot++) {
            if (!handler.getStackInSlot(slot).isEmpty()) return false;
        }
        return true;
    }

    // region 持久化
    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        CompoundTag tankNbt = this.fluidHandler.writeToNBT(registries, new CompoundTag());
        if (!tankNbt.isEmpty()) {
            tag.put("Fluid", tankNbt);
        }
        CompoundTag inputNbt = this.input.serializeNBT(registries);
        if (!inputNbt.isEmpty()) {
            tag.put("Inputs", inputNbt);
        }
        CompoundTag outputNbt = this.output.serializeNBT(registries);
        if (!outputNbt.isEmpty()) {
            tag.put("Outputs", outputNbt);
        }
        tag.putBoolean("ignited", this.ignited);
        tag.putLong("LastRecipeProcessingTick", this.lastRecipeProcessingGameTime);

        if (!this.tropicalFishData.isEmpty()) {
            ListTag list = new ListTag();
            for (CompoundTag fishTag : this.tropicalFishData) {
                list.add(fishTag.copy());
            }
            tag.put(FishTankBlockEntity.TAG_TROPICAL_FISH_DATA, list);
        }
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.fluidHandler.readFromNBT(registries, tag.getCompound("Fluid"));
        // TODO: 兼容性支持后删除以下判断
        if (tag.contains("Items")) {
            CompoundTag full = tag.getCompound("Items");
            ListTag items = full.getList("Items", Tag.TAG_COMPOUND);

            ListTag inputItems = new ListTag();
            for (int i = 0; i < 8; i++) {
                inputItems.add(items.getCompound(i));
            }
            CompoundTag input = full.copy();
            input.put("Items", inputItems);
            this.input.deserializeNBT(registries, input);

            ListTag outputItems = new ListTag();
            for (int i = 8; i < 16; i++) {
                CompoundTag item = items.getCompound(i);
                item.putInt("Slot", item.getInt("Slot") - 8);
                outputItems.add(item);
            }
            CompoundTag output = full.copy();
            output.put("Items", outputItems);
            this.output.deserializeNBT(registries, input);
        }
        this.input.deserializeNBT(registries, tag.getCompound("Inputs"));
        this.output.deserializeNBT(registries, tag.getCompound("Outputs"));
        this.recipePreview = null;
        if (tag.contains("LastRecipeProcessingTick", Tag.TAG_LONG)) {
            this.lastRecipeProcessingGameTime = tag.getLong("LastRecipeProcessingTick");
        }
        this.setIgnited(tag.getBoolean("ignited") && FishTankBlockEntity.canIgnite(this.fluidHandler.getFluid()));

        this.tropicalFishData.clear();
        if (tag.contains(FishTankBlockEntity.TAG_TROPICAL_FISH_DATA, Tag.TAG_LIST)) {
            ListTag list = tag.getList(FishTankBlockEntity.TAG_TROPICAL_FISH_DATA, Tag.TAG_COMPOUND);
            for (int i = 0; i < Math.min(AnvilCraft.CONFIG.machines.fishTankMaxTropicalFish, list.size()); i++) {
                this.tropicalFishData.add(list.getCompound(i).copy());
            }
        }
    }
    // endregion

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        CompoundTag tankNbt = this.fluidHandler.writeToNBT(registries, new CompoundTag());
        if (!tankNbt.isEmpty()) {
            tag.put("Fluid", tankNbt);
        }
        CompoundTag inputNbt = this.input.serializeNBT(registries);
        if (!inputNbt.isEmpty()) {
            tag.put("Inputs", inputNbt);
        }
        CompoundTag outputNbt = this.output.serializeNBT(registries);
        if (!outputNbt.isEmpty()) {
            tag.put("Outputs", outputNbt);
        }
        tag.putBoolean("ignited", this.ignited);
        tag.putLong("LastRecipeProcessingTick", this.lastRecipeProcessingGameTime);

        if (!this.tropicalFishData.isEmpty()) {
            ListTag list = new ListTag();
            for (CompoundTag fishTag : this.tropicalFishData) {
                list.add(fishTag.copy());
            }
            tag.put(FishTankBlockEntity.TAG_TROPICAL_FISH_DATA, list);
        }
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    public int getSignal() {
        return Math.round(15F * ((float) this.fluidHandler.getFluidAmount() / this.fluidHandler.getCapacity()));
    }

    // region 玩家交互
    public boolean tryInteractWithTank(Player player, InteractionHand hand, BlockHitResult hitResult) {
        if (this.level == null) return false;
        ItemStack inHand = player.getItemInHand(hand);
        if (hand == InteractionHand.MAIN_HAND
            && this.interactWithFish(this.level, player, hand, inHand, hitResult)) return true;
        if (this.interactWithFluid(player, hand)) return true;
        if (hand != InteractionHand.MAIN_HAND) return false;
        return this.interactWithItems(this.level, player, hand, inHand, hitResult.getLocation());
    }

    // region 物品交互
    private boolean interactWithItems(Level level, Player player, InteractionHand hand, ItemStack inHand, Vec3 hitLoc) {
        return inHand.isEmpty()
               ? this.tryExtractAllItemsFromTank(level, player, hand)
               : this.tryInsertHandItemToTank(level, inHand, hitLoc);
    }

    private boolean tryExtractAllItemsFromTank(Level level, Player player, InteractionHand hand) {
        List<ItemStack> stacks = FishTankBlockEntity.extractAllFromTank(this.proxy, TriState.TRUE);
        if (stacks.isEmpty()) return false;
        if (level.isClientSide()) return true;

        Inventory inventory = player.getInventory();
        ItemStack first = stacks.getFirst();
        // 使误放入的工具类物品能回到手上
        if (first.getMaxStackSize() == 1) {
            player.setItemInHand(hand, first);
            for (int i = 1; i < stacks.size(); i++) {
                inventory.placeItemBackInInventory(stacks.get(i));
            }
            return true;
        }

        // 物品栏内没有相同物品，拿到手上
        int slot = inventory.getSlotWithRemainingSpace(first);
        if (slot == -1) {
            player.setItemInHand(hand, first);
            for (int i = 1; i < stacks.size(); i++) {
                inventory.placeItemBackInInventory(stacks.get(i));
            }
            return true;
        }

        for (ItemStack stack : stacks) {
            inventory.placeItemBackInInventory(stack);
        }
        return true;
    }

    private boolean tryInsertHandItemToTank(Level level, ItemStack inHand, Vec3 hitLoc) {
        if (!this.isValidInsertPos(hitLoc)) return false;
        if (inHand.is(ModItemTags.DISALLOW_HAND_INSERT_INTO_TANK)) return false;
        if (level.isClientSide()) return true;
        ItemStack remaining = FishTankBlockEntity.insertItemToTank(this.input, inHand.copy());
        int count = inHand.getCount();
        inHand.setCount(remaining.getCount());
        return remaining.getCount() != count;
    }

    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    private boolean isValidInsertPos(Vec3 hitLoc) {
        double x = hitLoc.x - this.getBlockPos().getX();
        double y = hitLoc.y - this.getBlockPos().getY();
        double z = hitLoc.z - this.getBlockPos().getZ();

        // 内外壁
        if (Math.abs(x - 0) < FishTankBlockEntity.EPSILON || Math.abs(x - 1) < FishTankBlockEntity.EPSILON) {
            return MathUtil.isInRange(y, 0.624, 1.001);
        }
        if (Math.abs(z - 0) < FishTankBlockEntity.EPSILON || Math.abs(z - 1) < FishTankBlockEntity.EPSILON) {
            return MathUtil.isInRange(y, 0.624, 1.001);
        }
        if (Math.abs(x - 0.0625) < FishTankBlockEntity.EPSILON || Math.abs(x - 0.9375) < FishTankBlockEntity.EPSILON) {
            return MathUtil.isInRange(z, y, 0.0624, 0.0624, 0.9376, 1.001);
        }
        if (Math.abs(y - 0.0625) < FishTankBlockEntity.EPSILON) {
            return MathUtil.isInRange(x, z, 0.0624, 0.0624, 0.9376, 0.9376);
        }
        if (Math.abs(z - 0.0625) < FishTankBlockEntity.EPSILON || Math.abs(z - 0.9375) < FishTankBlockEntity.EPSILON) {
            return MathUtil.isInRange(x, y, 0.0624, 0.0624, 0.9376, 1.001);
        }

        // 缸口
        if (Math.abs(x - 0.125) < FishTankBlockEntity.EPSILON || Math.abs(x - 0.875) < FishTankBlockEntity.EPSILON) {
            return MathUtil.isInRange(z, y, 0.124, 0.874, 0.876, 1.001);
        }
        if (Math.abs(y - 0.875) < FishTankBlockEntity.EPSILON) {
            return MathUtil.isInRange(x, z, 0.0624, 0.0624, 0.9376, 0.9376)
                   && !MathUtil.isInRange(x, z, 0.124, 0.124, 0.876, 0.876);
        }
        if (Math.abs(y - 1) < FishTankBlockEntity.EPSILON) {
            return !MathUtil.isInRange(x, z, 0.124, 0.124, 0.876, 0.876);
        }
        if (Math.abs(z - 0.125) < FishTankBlockEntity.EPSILON || Math.abs(z - 0.875) < FishTankBlockEntity.EPSILON) {
            return MathUtil.isInRange(x, y, 0.124, 0.874, 0.876, 1.001);
        }
        return false;
    }

    /**
     * 向鱼缸中放入物品
     *
     * @param handler 鱼缸物品处理器
     * @param entity  要放入的物品实体
     */
    public static void insertItemToTank(@Nullable IItemHandler handler, ItemEntity entity) {
        if (entity.isRemoved() || !entity.anvilcraft$isAdsorbable() && !RecipeOutputTracker.isProcessingTableOutput(entity)) {
            return;
        }
        ItemStack stack = entity.getItem();
        ItemStack remaining = FishTankBlockEntity.insertItemToTank(handler, stack.copy());
        if (remaining.isEmpty()) {
            entity.discard();
        } else {
            entity.setItem(remaining);
        }
    }

    /**
     * 向鱼缸中放入物品
     *
     * @param handler 鱼缸物品处理器
     * @param stack   要放入的物品
     * @return 剩余物品
     */
    public static ItemStack insertItemToTank(@Nullable IItemHandler handler, ItemStack stack) {
        if (handler == null) {
            return stack;
        }
        return ItemHandlerUtil.insertItem(handler, stack, false);
    }

    private static @Nullable List<IItemHandler> outletTargets(Level level, BlockPos pos, Direction direction) {
        BlockPos target = pos.relative(direction);
        // 可装盖板的溜槽需要区分进料面，其余容器沿用鱼缸的无方向输出。
        Direction side = level.getBlockEntity(target) instanceof ChutePlates.Holder ? direction.getOpposite() : null;
        return ItemHandlerUtil.getOutletTargetItemHandlerList(target, side, level);
    }

    public void tryAutoOutputResults() {
        if (this.processingRecipe) return;
        Level level = this.level;
        if (level == null || level.isClientSide()) return;
        BlockPos pos = this.getBlockPos();
        Direction outletDir = this.getBlockState().getValue(FishTankBlock.FACING);
        List<IItemHandler> targets = FishTankBlockEntity.outletTargets(level, pos, outletDir);
        if (targets == null || targets.isEmpty()) {
            // 开口被有碰撞的方块堵住时不输出，物品留在输出槽等待下次重试
            if (FishTankBlockEntity.isOutletBlocked(level, pos, outletDir)) return;
            for (int i = 0; i < 8; i++) {
                ItemStack stack = this.output.extractItem(i, Integer.MAX_VALUE, false);
                if (!stack.isEmpty()) FishTankBlockEntity.popResourceFromFace(level, pos, outletDir, stack);
            }
            this.setChanged();
            this.refreshIgnited();
            this.sendUpdate();
            return;
        }
        for (IItemHandler target : targets) {
            for (int i = 0; i < 8; i++) {
                ItemStack extracted = this.output.extractItem(i, Integer.MAX_VALUE, true);
                if (extracted.isEmpty()) continue;
                ItemStack remaining = ItemHandlerUtil.insertItem(target, extracted, true);
                if (remaining.getCount() == extracted.getCount()) continue;
                remaining = ItemHandlerUtil.insertItem(
                    target,
                    this.output.extractItem(i, Integer.MAX_VALUE, false),
                    false
                );
                if (remaining.isEmpty()) continue;
                ItemHandlerUtil.insertItem(this.output, remaining, false);
            }
        }
        this.setChanged();
        this.refreshIgnited();
        this.sendUpdate();
    }

    /**
     * 从鱼缸中提取出所有物品
     *
     * @param handler            鱼缸物品处理器
     * @param containsIngredient 是否同时提取原料；<br>
     *                           {@link TriState#DEFAULT DEFAULT}为始终提取，<br>
     *                           {@link TriState#TRUE TRUE}为仅在产物为空时提取，<br>
     *                           {@link TriState#FALSE FALSE}为不提取
     * @return 提取出的所有物品
     */
    public static @Unmodifiable List<ItemStack> extractAllFromTank(IItemHandler handler, TriState containsIngredient) {
        List<ItemStack> result = new ArrayList<>();
        FishTankBlockEntity.extractSlots(handler, 0, 8, result);
        if (!containsIngredient.isFalse() && (containsIngredient.isDefault() || result.isEmpty())) {
            FishTankBlockEntity.extractSlots(handler, 8, 16, result);
        }
        return ImmutableList.copyOf(result);
    }

    private static void extractSlots(IItemHandler handler, int from, int to, List<ItemStack> result) {
        for (int slot = from; slot < to; slot++) {
            ItemStack extracted;
            while (!(extracted = handler.extractItem(slot, Integer.MAX_VALUE, false)).isEmpty()) {
                result.add(extracted);
            }
        }
    }

    /**
     * 判断输出口开口处是否被前方方块的碰撞形状堵住。
     *
     * @param level     世界
     * @param pos       鱼缸坐标
     * @param direction 输出口朝向
     * @return 被堵返回 true
     */
    private static boolean isOutletBlocked(Level level, BlockPos pos, Direction direction) {
        // 开口中心紧贴鱼缸与前方方块的交界面
        Vec3 openingCenter = new Vec3(
            pos.getX() + 0.5 + direction.getStepX() * 0.5,
            pos.getY() + 0.5 + direction.getStepY() * 0.5,
            pos.getZ() + 0.5 + direction.getStepZ() * 0.5
        );
        return AnvilUtil.isOutletBlocked(level, pos.relative(direction), openingCenter, direction);
    }

    private static void popResourceFromFace(Level level, BlockPos pos, Direction direction, ItemStack stack) {
        int stepX = direction.getStepX();
        int stepY = direction.getStepY();
        int stepZ = direction.getStepZ();
        // 在方块交界面再向外 0.25（与炼药锅输出口一致），避免物品中心落在紧贴的炼药锅壁内导致卡住乱飞
        double outward = 0.5 + 0.25;
        double posX = (double) pos.getX() + 0.5 + stepX * outward;
        // 视觉上输出位置偏高，下降 3px
        double posY = (double) pos.getY() + 0.5 + stepY * outward - 3.0 / 16.0;
        double posZ = (double) pos.getZ() + 0.5 + stepZ * outward;
        Vec3 delta = new Vec3(stepX, stepY, stepZ).multiply(0.1, 0.1, 0.1);
        ItemEntity entity = new ItemEntity(level, posX, posY, posZ, stack, delta.x, delta.y, delta.z);
        // 标记为可吸附，使其与炼药锅输出口一致：掉入其它鱼缸时能被吸入容器，而不是一直保持掉落物状态
        entity.anvilcraft$setIsAdsorbable(true);
        level.addFreshEntity(entity);
    }
    // endregion

    // region 流体交互
    private boolean interactWithFluid(Player player, InteractionHand hand) {
        if (this.level != null
            && FluidHandlerWrapper.tryInteractWithBottle(player, hand, this.fluidHandler, this.level, this.getBlockPos())) {
            return true;
        }
        ItemStack inHand = player.getItemInHand(hand);
        boolean fillTank = FishTankBlockEntity.canDrainFluidFromItem(inHand);
        boolean interacted = FluidUtil.interactWithFluidHandler(player, hand, this.fluidHandler);
        if (interacted && this.level != null && !this.level.isClientSide()) {
            player.awardStat(fillTank ? Stats.FILL_CAULDRON : Stats.USE_CAULDRON);
            player.awardStat(Stats.ITEM_USED.get(inHand.getItem()));
        }
        return interacted || FishTankBlockEntity.canDrainFluidFromItem(inHand);
    }

    private static boolean canDrainFluidFromItem(ItemStack stack) {
        IFluidHandlerItem itemHandler = FluidUtil.getFluidHandler(stack).orElse(null);
        if (itemHandler == null) return false;
        return !itemHandler.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.SIMULATE).isEmpty();
    }

    public void entityInsideFluidContent(Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide()) return;
        if (!this.fluidContentArea.intersects(entity.getBoundingBox())) return;
        if (entity instanceof ItemEntity item) {
            ItemStack itemStack = item.getItem().copy();
            if (this.mendItem(itemStack, (ServerLevel) level)) {
                item.setItem(itemStack);
            }
            return;
        }

        FluidStack stack = this.fluidHandler.getFluid();
        if (this.isIgnited()) {
            if (!entity.fireImmune()) {
                entity.setRemainingFireTicks(entity.getRemainingFireTicks() + 1);
                if (entity.getRemainingFireTicks() == 0) {
                    entity.igniteForSeconds(8.0F);
                }
            }
            entity.hurt(
                level.damageSources().inFire(),
                NeoForge.EVENT_BUS.post(new FishTankEvent.FluidDamage(
                    level,
                    pos,
                    this,
                    stack,
                    4.0F
                )).getDamage()
            );
        } else if (stack.is(Fluids.LAVA)) {
            entity.lavaHurt();
        } else if (entity.canFluidExtinguish(stack.getFluidType()) && entity.isOnFire()) {
            entity.clearFire();
            boolean creativePlayer = entity instanceof Player player && player.isCreative();
            if (!creativePlayer && entity.mayInteract(level, pos)) {
                this.fluidHandler.drain(250, IFluidHandler.FluidAction.EXECUTE);
            }
            if (stack.is(ModFluids.POWDER_SNOW)) {
                this.fluidHandler.setFluid(new FluidStack(ModFluids.POWDER_SNOW, this.fluidHandler.getFluidAmount()));
            }
        } else if (stack.is(ModFluids.EXP_FLUID) && this.fluidHandler.getFluidAmount() == this.fluidHandler.getCapacity()) {
            if (!(entity instanceof Player player)) return;
            int capacity = this.fluidHandler.getCapacity();
            FluidStack drained = this.fluidHandler.drain(capacity, IFluidHandler.FluidAction.SIMULATE);
            if (drained.getAmount() != capacity) return;
            player.giveExperiencePoints(AnvilCraft.CONFIG.world.expFluidXpPerBlock);
            this.fluidHandler.drain(capacity, IFluidHandler.FluidAction.EXECUTE);
        }
    }
    // endregion

    // region 热带鱼交互
    public boolean interactWithFish(Level level, Player player, InteractionHand hand, ItemStack inHand, BlockHitResult hitResult) {
        if (hitResult.getLocation().y - hitResult.getBlockPos().getY() > 5 / 8F) return false;
        if (inHand.is(Items.TROPICAL_FISH_BUCKET)) {
            if (!this.fluidHandler.isEmpty() && !this.fluidHandler.getFluid().is(Fluids.WATER)) return false;
            if (this.isFullOfFish()) return false;
            if (level.isClientSide()) return true;

            player.awardStat(Stats.USE_CAULDRON);
            player.awardStat(Stats.ITEM_USED.get(inHand.getItem()));
            this.tropicalFishData.add(FishTankBlockEntity.bucket2fishData(inHand));
            level.playSound(player, this.getBlockPos(), SoundEvents.BUCKET_FILL_FISH, SoundSource.BLOCKS, 1.0F, 1.0F);
            player.setItemInHand(hand, Items.WATER_BUCKET.getDefaultInstance());
            FluidUtil.interactWithFluidHandler(player, hand, this.fluidHandler);
            if (player.hasInfiniteMaterials()) {
                player.setItemInHand(hand, inHand);
            }
            this.updateFishState();
            return true;
        } else if (inHand.is(Items.WATER_BUCKET)) {
            if (this.isEmptyOfFish()) return false;
            if (level.isClientSide()) return true;

            player.awardStat(Stats.USE_CAULDRON);
            player.awardStat(Stats.ITEM_USED.get(inHand.getItem()));
            CompoundTag fishData = this.tropicalFishData.removeLast();
            level.playSound(player, this.getBlockPos(), SoundEvents.BUCKET_FILL_FISH, SoundSource.BLOCKS, 1.0F, 1.0F);
            player.setItemInHand(hand, FishTankBlockEntity.fishData2bucket(fishData));
            this.updateFishState();
            return true;
        } else if (inHand.is(Items.BUCKET)) {
            if (this.isEmptyOfFish()) return false;
            if (this.fluidHandler.getFluidAmount() < this.fluidHandler.getCapacity()) return false;
            if (level.isClientSide()) return true;

            player.awardStat(Stats.USE_CAULDRON);
            player.awardStat(Stats.ITEM_USED.get(inHand.getItem()));
            CompoundTag fishData = this.tropicalFishData.removeLast();
            FluidUtil.interactWithFluidHandler(player, hand, this.fluidHandler);
            level.playSound(player, this.getBlockPos(), SoundEvents.BUCKET_FILL_FISH, SoundSource.BLOCKS, 1.0F, 1.0F);
            player.setItemInHand(hand, FishTankBlockEntity.fishData2bucket(fishData));
            return true;
        }
        return false;
    }

    public void updateFishState() {
        if (this.level == null) return;

        if (this.isEmptyOfFish() && this.getBlockState().getValue(FishTankBlock.TROPICAL)) {
            this.level.setBlock(
                this.getBlockPos(),
                this.getBlockState().setValue(FishTankBlock.TROPICAL, false),
                Block.UPDATE_CLIENTS + Block.UPDATE_KNOWN_SHAPE
            );
        } else if (!this.isEmptyOfFish() && !this.getBlockState().getValue(FishTankBlock.TROPICAL)) {
            this.level.setBlock(
                this.getBlockPos(),
                this.getBlockState().setValue(FishTankBlock.TROPICAL, true),
                Block.UPDATE_CLIENTS + Block.UPDATE_KNOWN_SHAPE
            );
        }
    }

    public void dropFish() {
        if (this.level == null) return;
        for (CompoundTag data : this.tropicalFishData) {
            ItemStack bucket = FishTankBlockEntity.fishData2bucket(data);
            if (bucket.getItem() instanceof MobBucketItem mobBucket) {
                mobBucket.checkExtraContent(null, this.level, bucket, this.getBlockPos());
            }
        }
        this.tropicalFishData.clear();
    }

    public static CompoundTag bucket2fishData(ItemStack stack) {
        CustomData data = stack.get(DataComponents.BUCKET_ENTITY_DATA);
        if (data == null) return FishTankBlockEntity.createTropicalFishData(0);
        CompoundTag tag = data.copyTag();
        return tag.copy();
    }

    public static ItemStack fishData2bucket(CompoundTag fishData) {
        ItemStack stack = new ItemStack(Items.TROPICAL_FISH_BUCKET);
        stack.set(DataComponents.BUCKET_ENTITY_DATA, CustomData.of(fishData.copy()));
        return stack;
    }

    public static CompoundTag createTropicalFishData(int variant) {
        CompoundTag entityData = new CompoundTag();
        entityData.putString("id", "minecraft:tropical_fish");
        entityData.putInt("BucketVariantTag", variant);
        return entityData;
    }

    public boolean isFullOfFish() {
        return this.tropicalFishData.size() >= AnvilCraft.CONFIG.machines.fishTankMaxTropicalFish;
    }

    public boolean isEmptyOfFish() {
        return this.tropicalFishData.isEmpty();
    }
    // endregion

    // region 燃烧相关
    public static boolean canIgnite(FluidStack cur) {
        return cur.is(ModFluidTags.IGNITABLE);
    }

    public void setIgnited(boolean ignited) {
        if (this.ignited == ignited) {
            return;
        }
        this.ignited = ignited;
        this.setChanged();
        this.sendUpdate();

        if (this.level == null) {
            return;
        }
        BlockPos pos = this.getBlockPos();
        AuxiliaryLightManager manager = this.level.getAuxLightManager(pos);
        if (manager == null) {
            return;
        }
        manager.setLightAt(pos, ignited ? 15 : this.computeLightLevel());
    }

    public void refreshIgnited() {
        if (!FishTankBlockEntity.canIgnite(this.fluidHandler.getFluid())) {
            this.setIgnited(false);
            return;
        }
        if (this.isIgnited()) {
            Level level = this.getLevel();
            if (level != null && this.isIgnited() && level.getBlockState(this.getBlockPos().below()).is(ModBlocks.HEATER)) {
                level.scheduleTick(this.getBlockPos(), this.getBlockState().getBlock(), 2);
            }
            return;
        }
        for (int i = 0; i < this.proxy.getSlots(); i++) {
            ItemStack stack = this.proxy.getStackInSlot(i);
            if (stack.is(ModItemTags.FIRE_STARTER)) {
                stack.shrink(1);
                this.setIgnited(true);
                break;
            } else if (stack.is(ModItemTags.UNBROKEN_FIRE_STARTER)) {
                this.setIgnited(true);
                break;
            }
        }
        Level level = this.getLevel();
        if (level != null && this.isIgnited() && level.getBlockState(this.getBlockPos().below()).is(ModBlocks.HEATER)) {
            level.scheduleTick(this.getBlockPos(), this.getBlockState().getBlock(), 2);
        }
    }
    // endregion
    // endregion
}
