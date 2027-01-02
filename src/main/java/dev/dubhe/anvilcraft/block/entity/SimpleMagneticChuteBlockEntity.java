package dev.dubhe.anvilcraft.block.entity;

import dev.dubhe.anvilcraft.api.itemhandler.ItemHandlerUtil;
import dev.dubhe.anvilcraft.block.SimpleMagneticChuteBlock;
import lombok.Getter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundTeleportEntityPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;

import static dev.dubhe.anvilcraft.api.itemhandler.ItemHandlerUtil.getTargetItemHandlerList;

@Getter
public class SimpleMagneticChuteBlockEntity extends PlatedChuteBlockEntity {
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
            SimpleMagneticChuteBlockEntity.this.onInventoryChanged(!SimpleMagneticChuteBlockEntity.this.isEmpty());
        }
    };
    private static final int EJECTED_ITEM_TRACK_TICKS = 20;
    private final List<TrackedEjectedItem> anvilcraft$trackedEjectedItems = new ArrayList<>();

    private static final class TrackedEjectedItem {
        private final ItemEntity item;
        private boolean wasOnGround;
        private int ticksLeft;

        private TrackedEjectedItem(ItemEntity item) {
            this.item = item;
            this.wasOnGround = item.onGround();
            this.ticksLeft = EJECTED_ITEM_TRACK_TICKS;
        }
    }

    public SimpleMagneticChuteBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState blockState) {
        super(type, pos, blockState);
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
    protected Direction getDirection() {
        if (level == null) return Direction.UP;
        BlockState state = level.getBlockState(getBlockPos());
        if (state.getBlock() instanceof SimpleMagneticChuteBlock) {
            return state.getValue(SimpleMagneticChuteBlock.FACING);
        }
        return Direction.UP;
    }

    @SuppressWarnings("DuplicatedCode")
    public void tick() {
        this.getChutePlates().clearPortPlates();
        if (level == null || this.isRemoved()) {
            return;
        }
        this.anvilcraft$tickEjectedItemTracking();
        this.tickCooldown();
        Direction facing = this.getDirection();
        if (this.getCooldown() <= 0) {
            // 面向方向输出物品
            BlockPos targetPos = getBlockPos().relative(facing);
            List<IItemHandler> targetList = getTargetItemHandlerList(
                targetPos,
                facing.getOpposite(),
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
                Vec3 center = getBlockPos().relative(facing).getCenter();
                AABB aabb = new AABB(
                    center.add(-0.125, -0.125, -0.125),
                    center.add(0.125, 0.125, 0.125)
                );
                if (Objects.requireNonNull(getLevel()).noCollision(aabb)) {
                    for (int i = 0; i < this.itemHandler.getSlots(); i++) {
                        ItemStack stack = this.itemHandler.getStackInSlot(i);
                        if (stack.isEmpty()) continue;
                        List<ItemEntity> itemEntities = getLevel()
                            .getEntitiesOfClass(
                                ItemEntity.class,
                                new AABB(getBlockPos().relative(facing)).expandTowards(0, -0.5, 0),
                                itemEntity -> !itemEntity.getItem().isEmpty()
                            );
                        int sameItemCount = 0;
                        for (ItemEntity entity : itemEntities) {
                            if (entity.getItem().getItem() == stack.getItem()) {
                                sameItemCount += entity.getItem().getCount();
                            }
                        }
                        if (sameItemCount < stack.getMaxStackSize()) {
                            ItemStack droppedItemStack = stack.copy();
                            int droppedItemCount =
                                Math.min(stack.getCount(), stack.getMaxStackSize() - sameItemCount);
                            droppedItemStack.setCount(droppedItemCount);
                            stack.setCount(stack.getCount() - droppedItemCount);
                            if (stack.getCount() == 0) stack = ItemStack.EMPTY;
                            ItemEntity itemEntity = new ItemEntity(
                                getLevel(), center.x, center.y, center.z, droppedItemStack, 0, 0, 0
                            );
                            itemEntity.setDeltaMovement(MagneticChuteBlockEntity.getOutputSpeed(facing));
                            itemEntity.setDefaultPickUpDelay();
                            getLevel().addFreshEntity(itemEntity);
                            this.anvilcraft$trackEjectedItem(itemEntity);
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

    public int getRedstoneSignal() {
        int i = 0;
        for (int j = 0; j < this.itemHandler.getSlots(); ++j) {
            ItemStack itemStack = this.itemHandler.getStackInSlot(j);
            if (itemStack.isEmpty()) continue;
            ++i;
        }
        return i;
    }

    public boolean isEmpty() {
        for (int i = 0; i < this.itemHandler.getSlots(); i++) {
            if (!this.itemHandler.getStackInSlot(i).isEmpty()) return false;
        }
        return true;
    }

    private void anvilcraft$trackEjectedItem(ItemEntity itemEntity) {
        if (level == null || level.isClientSide) return;
        if (itemEntity.getDeltaMovement().horizontalDistanceSqr() < 1.0E-7) return;
        this.anvilcraft$trackedEjectedItems.add(new TrackedEjectedItem(itemEntity));
    }

    private void anvilcraft$tickEjectedItemTracking() {
        if (level == null || level.isClientSide || this.anvilcraft$trackedEjectedItems.isEmpty()) return;
        Iterator<TrackedEjectedItem> iterator = this.anvilcraft$trackedEjectedItems.iterator();
        while (iterator.hasNext()) {
            TrackedEjectedItem tracked = iterator.next();
            ItemEntity item = tracked.item;
            if (!item.isAlive()) {
                iterator.remove();
                continue;
            }
            boolean onGround = item.onGround();
            if (onGround && !tracked.wasOnGround) {
                if (level instanceof ServerLevel serverLevel) {
                    serverLevel.getChunkSource()
                        .broadcastAndSend(item, new ClientboundTeleportEntityPacket(item));
                    serverLevel.getChunkSource()
                        .broadcastAndSend(item, new ClientboundSetEntityMotionPacket(item));
                }
                iterator.remove();
                continue;
            }
            tracked.wasOnGround = onGround;
            if (--tracked.ticksLeft <= 0) {
                iterator.remove();
            }
        }
    }

}
