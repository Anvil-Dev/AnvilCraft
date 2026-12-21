package dev.dubhe.anvilcraft.block.entity;

import dev.anvilcraft.lib.v2.recipe.cache.IItemHandlerCache;
import dev.dubhe.anvilcraft.api.itemhandler.IItemHandlerHolder;
import dev.dubhe.anvilcraft.api.itemhandler.ItemHandlerUtil;
import lombok.Getter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

import java.util.ArrayList;
import java.util.List;

/**
 * 加工台方块实体公共父类：冲压台、粉碎台、过筛台、拆包台的原料存储与交互逻辑。
 */
@Getter
public abstract class ProcessingTableBlockEntity extends BlockEntity implements IItemHandlerHolder, IItemHandlerCache {
    public static final int INPUT_SLOTS = 8;

    private final ItemStackHandler input = new ItemStackHandler(INPUT_SLOTS) {
        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            int sameItemCount = 0;
            for (int index = 0; index < INPUT_SLOTS; index++) {
                ItemStack existing = this.getStackInSlot(index);
                if (!existing.isEmpty() && ItemStack.isSameItem(existing, stack)) {
                    sameItemCount += existing.getCount();
                }
            }
            int acceptableCount = Math.min(
                stack.getMaxStackSize() - sameItemCount,
                stack.getCount()
            );
            if (acceptableCount <= 0) return stack;

            ItemStack acceptable = stack.copyWithCount(acceptableCount);
            ItemStack remaining = super.insertItem(slot, acceptable, simulate);
            if (simulate) {
                int rejectedCount = remaining.getCount() + stack.getCount() - acceptable.getCount();
                return rejectedCount == 0 ? ItemStack.EMPTY : stack.copyWithCount(rejectedCount);
            }
            if (remaining.isEmpty()) {
                return stack.copyWithCount(stack.getCount() - acceptable.getCount());
            }
            remaining.grow(stack.getCount() - acceptable.getCount());
            return remaining;
        }

        @Override
        protected void onContentsChanged(int slot) {
            ProcessingTableBlockEntity.this.setChanged();
            ProcessingTableBlockEntity.this.sendUpdate();
        }
    };

    /**
     * 物品处理器统一视图：仅暴露原料槽；自动化只能向原料槽插入物品。
     */
    private final ItemStackHandler proxy = new ItemStackHandler(INPUT_SLOTS) {
        @Override
        public ItemStack getStackInSlot(int slot) {
            return ProcessingTableBlockEntity.this.input.getStackInSlot(slot);
        }

        @Override
        public int getSlotLimit(int slot) {
            return ProcessingTableBlockEntity.this.input.getSlotLimit(slot);
        }

        @Override
        protected int getStackLimit(int slot, ItemStack stack) {
            return Math.min(this.getSlotLimit(slot), stack.getMaxStackSize());
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return ProcessingTableBlockEntity.this.input.isItemValid(slot, stack);
        }

        @Override
        public void setSize(int size) {
        }

        @Override
        public void setStackInSlot(int slot, ItemStack stack) {
            ProcessingTableBlockEntity.this.input.setStackInSlot(slot, stack);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return ProcessingTableBlockEntity.this.input.insertItem(slot, stack, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return ItemStack.EMPTY;
        }
    };

    private long doorStartTick;
    private int doorDurationTick;

    protected ProcessingTableBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public IItemHandler getItemHandler() {
        return this.proxy;
    }

    @Override
    public IItemHandler getInput() {
        return this.input;
    }

    @Override
    public IItemHandler getOutput() {
        return EMPTY_OUTPUT;
    }

    protected void sendUpdate() {
        if (this.level == null || this.level.isClientSide() || this.level.getBlockEntity(this.worldPosition) != this) {
            return;
        }
        this.level.sendBlockUpdated(
            this.getBlockPos(),
            this.getBlockState(),
            this.getBlockState(),
            Block.UPDATE_CLIENTS
        );
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        tag.put("Inputs", this.input.serializeNBT(registries));
        tag.putLong("DoorStartTick", this.doorStartTick);
        tag.putInt("DoorDurationTick", this.doorDurationTick);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /**
     * 手持物品时将手中物品插入原料槽，空手时取出全部内容物。
     *
     * @return 是否完成了交互
     */
    public boolean tryInteractItems(Player player, InteractionHand hand) {
        if (this.level == null || hand != InteractionHand.MAIN_HAND) return false;
        ItemStack inHand = player.getItemInHand(hand);
        if (inHand.isEmpty()) {
            List<ItemStack> stacks = new ArrayList<>();
            this.extractAllItems(stacks);
            if (stacks.isEmpty()) return false;
            if (this.level.isClientSide()) return true;
            Inventory inventory = player.getInventory();
            for (ItemStack stack : stacks) {
                inventory.placeItemBackInInventory(stack);
            }
            return true;
        }
        if (this.level.isClientSide()) return true;
        ItemStack remaining = ItemHandlerUtil.insertItem(this.input, inHand.copy(), false);
        int count = inHand.getCount();
        inHand.setCount(remaining.getCount());
        return remaining.getCount() != count;
    }

    private void extractAllItems(List<ItemStack> stacks) {
        for (int slot = 0; slot < this.input.getSlots(); slot++) {
            ItemStack stack;
            while (!(stack = this.input.extractItem(slot, Integer.MAX_VALUE, false)).isEmpty()) {
                stacks.add(stack);
            }
        }
    }

    public void dropAllContent(Level level, BlockPos pos) {
        List<ItemStack> stacks = new ArrayList<>();
        this.extractAllItems(stacks);
        for (ItemStack stack : stacks) {
            Block.popResource(level, pos, stack);
        }
    }

    /**
     * 加工台执行配方后激活底部双开门动画。
     *
     * @param durationTick 动画持续时长，单位 tick
     */
    public void onRecipeExecuted(int durationTick) {
        Level level = this.getLevel();
        if (level == null) return;
        this.doorStartTick = level.getGameTime();
        this.doorDurationTick = durationTick;
        this.setChanged();
        this.sendUpdate();
    }

    /**
     * 获取开门动画进度，用于渲染配方执行时底部双开门的开合程度。
     *
     * @param partialTick 部分进度
     * @return 开门进度，范围 [0,1]
     */
    public float getDoorOpenProgress(float partialTick) {
        Level level = this.getLevel();
        if (level == null || this.doorDurationTick <= 0) return 0;
        long elapsed = level.getGameTime() - this.doorStartTick;
        if (elapsed >= this.doorDurationTick) return 0;
        float progress = Math.max(0, (elapsed + partialTick) / this.doorDurationTick);
        return 1 - Math.abs(2 * progress - 1);
    }

    /**
     * 获取磨轮旋转进度，用于渲染动画。
     *
     * @param partialTick 部分进度
     * @return 旋转进度，范围 [0,1]，1 表示已停止
     */
    public float getSpinProgress(float partialTick) {
        Level level = this.getLevel();
        if (level == null || this.doorDurationTick <= 0) return 1;
        long elapsed = level.getGameTime() - this.doorStartTick;
        if (elapsed >= this.doorDurationTick) return 1;
        return (elapsed + partialTick) / this.doorDurationTick;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Inputs", this.input.serializeNBT(registries));
        tag.putLong("DoorStartTick", this.doorStartTick);
        tag.putInt("DoorDurationTick", this.doorDurationTick);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.input.deserializeNBT(registries, tag.getCompound("Inputs"));
        this.doorStartTick = tag.getLong("DoorStartTick");
        this.doorDurationTick = tag.getInt("DoorDurationTick");
        if (this.input.getSlots() != INPUT_SLOTS) {
            List<ItemStack> items = ItemHandlerUtil.getNonEmptyItemsFromHandler(this.input);
            this.input.setSize(INPUT_SLOTS);
            for (ItemStack item : items) this.input.insertItem(0, item, false);
        }
    }

    private static final ItemStackHandler EMPTY_OUTPUT = new ItemStackHandler(0);
}
