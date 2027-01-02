package dev.dubhe.anvilcraft.block.entity;

import dev.dubhe.anvilcraft.api.itemhandler.ItemHandlerUtil;
import dev.dubhe.anvilcraft.block.SimpleChuteBlock;
import lombok.Getter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

import java.util.List;
import java.util.Objects;

import static dev.dubhe.anvilcraft.api.itemhandler.ItemHandlerUtil.getTargetItemHandlerList;

@Getter
public class SimpleChuteBlockEntity extends PlatedChuteBlockEntity {
    private final ItemStackHandler itemHandler = new ItemStackHandler(9) {
        /**
         * 简易溜槽内部不合并物品：槽内已有物品时拒绝输入，等它先传递出去。
         *
         * <p>否则后续输入会与槽内同类物品合并成一组，使简易溜槽变成合流缓冲。</p>
         */
        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (!this.getStackInSlot(0).isEmpty()) return stack;
            return super.insertItem(0, stack, simulate);
        }

        @Override
        public void onContentsChanged(int slot) {
            SimpleChuteBlockEntity.this.onInventoryChanged(!SimpleChuteBlockEntity.this.isEmpty());
        }
    };

    public SimpleChuteBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState blockState) {
        super(type, pos, blockState);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (this.level != null && !this.level.isClientSide()) {
            BlockState state = this.getBlockState();
            BlockState updated = SimpleChuteBlock.withInletModel(state, this.level, this.worldPosition);
            if (updated != state) {
                this.level.setBlockAndUpdate(this.worldPosition, updated);
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.saveAdditional(tag, provider);
        tag.put("Inventory", this.itemHandler.serializeNBT(provider));
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.loadAdditional(tag, provider);
        this.itemHandler.deserializeNBT(provider, tag.getCompound("Inventory"));
        this.hasItems = !this.isEmpty();
    }

    /**
     * tick
     */
    @SuppressWarnings({"UnreachableCode", "DuplicatedCode"})
    public void tick() {
        this.getChutePlates().clearPortPlates();
        if (level == null || this.isRemoved()) {
            return;
        }
        this.tickCooldown();
        if (this.getCooldown() <= 0 && !this.isEmpty()) {
            BlockPos targetPos = getBlockPos().relative(this.getOutputDirection());
            // 尝试向朝向容器输出
            List<IItemHandler> targetList = getTargetItemHandlerList(
                targetPos,
                this.getOutputDirection().getOpposite(),
                level
            );
            if (targetList != null && !targetList.isEmpty()) {
                for (IItemHandler target : targetList) {
                    boolean success = ItemHandlerUtil.exportToTarget(getItemHandler(), 64, stack -> true, target);
                    if (success) {
                        this.resetCooldown();
                        break;
                    }
                }
            } else {
                Vec3 center = getBlockPos().relative(this.getDirection()).getCenter();
                List<ItemEntity> itemEntities = Objects.requireNonNull(getLevel())
                    .getEntitiesOfClass(
                        ItemEntity.class,
                        new AABB(getBlockPos().relative(this.getDirection())).expandTowards(0, -0.5, 0),
                        itemEntity -> !itemEntity.getItem().isEmpty()
                    );
                AABB aabb = new AABB(
                    center.add(-0.125, -0.125, -0.125),
                    center.add(0.125, 0.125, 0.125)
                );
                if (getLevel().noCollision(aabb)) {
                    for (int i = 0; i < this.itemHandler.getSlots(); i++) {
                        ItemStack stack = this.itemHandler.getStackInSlot(i);
                        if (stack.isEmpty()) {
                            continue;
                        }
                        int sameItemCount = 0;
                        for (ItemEntity entity : itemEntities) {
                            if (entity.getItem().getItem() == stack.getItem()) {
                                sameItemCount += entity.getItem().getCount();
                            }
                        }
                        if (sameItemCount < stack.getItem().getMaxStackSize(stack)) {
                            ItemStack droppedItemStack = stack.copy();
                            int droppedItemCount =
                                Math.min(stack.getCount(), stack.getMaxStackSize() - sameItemCount);
                            droppedItemStack.setCount(droppedItemCount);
                            stack.setCount(stack.getCount() - droppedItemCount);
                            if (stack.getCount() == 0) stack = ItemStack.EMPTY;
                            ItemEntity itemEntity = new ItemEntity(
                                getLevel(), center.x, center.y, center.z, droppedItemStack, 0, 0, 0);
                            itemEntity.setDefaultPickUpDelay();
                            getLevel().addFreshEntity(itemEntity);
                            this.itemHandler.setStackInSlot(i, stack);
                            this.resetCooldown();
                            break;
                        }

                    }
                }
            }
        }
        level.updateNeighbourForOutputSignal(getBlockPos(), getBlockState().getBlock());
    }

    private Direction getDirection() {
        if (getLevel() == null) return Direction.DOWN;
        BlockState state = getLevel().getBlockState(getBlockPos());
        if (state.getBlock() instanceof SimpleChuteBlock) {
            return state.getValue(SimpleChuteBlock.FACING);
        }
        return Direction.DOWN;
    }

    public int getRedstoneSignal() {
        int i = 0;
        for (int j = 0; j < this.itemHandler.getSlots(); ++j) {
            ItemStack itemStack = this.itemHandler.getStackInSlot(j);
            if (itemStack.isEmpty()) {
                continue;
            }
            ++i;
        }
        return i;
    }

    protected Direction getOutputDirection() {
        return this.getDirection();
    }

    public boolean isEmpty() {
        for (int i = 0; i < this.itemHandler.getSlots(); i++) {
            if (!this.itemHandler.getStackInSlot(i).isEmpty()) return false;
        }
        return true;
    }
}
