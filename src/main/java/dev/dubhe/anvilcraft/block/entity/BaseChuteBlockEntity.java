package dev.dubhe.anvilcraft.block.entity;

import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.api.block.IItemSuctionContainer;
import dev.dubhe.anvilcraft.api.item.IDiskCloneable;
import dev.dubhe.anvilcraft.api.itemhandler.FilteredItemStackHandler;
import dev.dubhe.anvilcraft.api.itemhandler.IItemHandlerHolder;
import dev.dubhe.anvilcraft.api.itemhandler.ItemHandlerUtil;
import lombok.Getter;
import lombok.Setter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundTeleportEntityPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;

@Getter
public abstract class BaseChuteBlockEntity
    extends BaseMachineBlockEntity
    implements IFilterBlockEntity, IDiskCloneable, IItemHandlerHolder {

    /** 普通溜槽的槽位数 */
    protected static final int DEFAULT_SLOT_COUNT = 9;

    private final FilteredItemStackHandler itemHandler;
    @Setter
    private int cooldown = 0;
    private long tickedGameTime;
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

    protected BaseChuteBlockEntity(BlockEntityType<? extends BlockEntity> type, BlockPos pos, BlockState blockState) {
        this(type, pos, blockState, DEFAULT_SLOT_COUNT);
    }

    protected BaseChuteBlockEntity(
        BlockEntityType<? extends BlockEntity> type,
        BlockPos pos,
        BlockState blockState,
        int slotCount
    ) {
        super(type, pos, blockState);
        this.itemHandler = new FilteredItemStackHandler(slotCount) {
            @Override
            public void onContentsChanged(int slot) {
                assert level != null;
                if (level.isClientSide) return;
                setChanged();
            }
        };
    }

    @Override
    public Direction getDirection() {
        if (this.level == null) return Direction.UP;
        BlockState state = this.level.getBlockState(this.getBlockPos());
        if (this.validateBlockState(state)) return state.getValue(this.getFacingProperty());
        return Direction.UP;
    }

    @Override
    public void setDirection(Direction direction) {
        if (this.shouldSkipDirection(direction)) return;
        BlockPos pos = this.getBlockPos();
        Level level = this.getLevel();
        if (null == level) return;
        BlockState state = level.getBlockState(pos);
        if (!this.validateBlockState(state)) return;
        level.setBlockAndUpdate(pos, state.setValue(this.getFacingProperty(), direction));
    }

    protected abstract boolean shouldSkipDirection(Direction direction);

    protected abstract boolean validateBlockState(BlockState state);

    protected abstract DirectionProperty getFacingProperty();

    protected abstract Direction getOutputDirection();

    protected abstract Direction getInputDirection();

    protected abstract boolean isEnabled();

    @Override
    public FilteredItemStackHandler getFilteredItemStackHandler() {
        return this.itemHandler;
    }

    @Override
    public abstract Component getDisplayName();

    @Nullable
    @Override
    public abstract AbstractContainerMenu createMenu(int i, Inventory inventory, Player player);

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.saveAdditional(tag, provider);
        tag.putInt("Cooldown", this.cooldown);
        tag.put("Inventory", this.itemHandler.serializeNBT(provider));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.loadAdditional(tag, provider);
        this.cooldown = tag.getInt("Cooldown");
        this.itemHandler.deserializeNBT(provider, tag.getCompound("Inventory"));
    }

    /**
     * 溜槽 tick
     */
    public void tick() {
        if (level == null) return;
        this.anvilcraft$tickEjectedItemTracking();
        if (this.cooldown > 0) this.cooldown--;
        this.tickedGameTime = level.getGameTime();
        boolean resetCD = false;
        if (this.cooldown <= 0) {
            if (this.isEnabled()) {
                BlockPos targetPos = getBlockPos().relative(this.getOutputDirection());
                // 尝试向朝向容器输出
                List<IItemHandler> targetList = ItemHandlerUtil.getTargetItemHandlerList(
                    targetPos,
                    this.getOutputDirection().getOpposite(),
                    level
                );
                if (targetList != null && !targetList.isEmpty()) {
                    for (IItemHandler target : targetList) {
                        BlockEntity targetBE = level.getBlockEntity(targetPos);
                        boolean setChuteCD = targetBE != null && this.isTargetEmpty(targetBE);
                        boolean success = ItemHandlerUtil.exportToTarget(getItemHandler(), 64, stack -> true, target);
                        if (success) {
                            // 特判溜槽cd7gt
                            if (setChuteCD) this.setChuteCD(targetBE);
                            resetCD = true;
                            break;
                        }
                    }
                } else {
                    Vec3 center = getBlockPos().relative(this.getOutputDirection()).getCenter();
                    AABB aabb = new AABB(center.add(-0.125, -0.125, -0.125), center.add(0.125, 0.125, 0.125));
                    if (Objects.requireNonNull(getLevel()).noCollision(aabb)) {
                        List<ItemEntity> itemEntities = getLevel()
                            .getEntitiesOfClass(
                                ItemEntity.class,
                                new AABB(getBlockPos().relative(this.getOutputDirection()))
                                    .inflate(0.01)
                                    .expandTowards(0, -0.5, 0),
                                itemEntity -> !itemEntity.getItem().isEmpty());
                        for (int i = 0; i < this.itemHandler.getSlots(); i++) {
                            ItemStack stack = this.itemHandler.getStackInSlot(i);
                            if (!stack.isEmpty()) {
                                int slotLimit = Math.min(this.itemHandler.getSlotLimit(i), stack.getMaxStackSize());
                                int sameItemCount = 0;
                                for (ItemEntity entity : itemEntities) {
                                    if (entity.getItem().getItem() == stack.getItem()) {
                                        sameItemCount += entity.getItem().getCount();
                                    }
                                }
                                if (sameItemCount < slotLimit) {
                                    ItemStack droppedItemStack = stack.copy();
                                    int droppedItemCount =
                                        Math.min(stack.getCount(), slotLimit - sameItemCount);
                                    droppedItemStack.setCount(droppedItemCount);
                                    stack.setCount(stack.getCount() - droppedItemCount);
                                    if (stack.getCount() == 0) stack = ItemStack.EMPTY;
                                    ItemEntity itemEntity = new ItemEntity(
                                        getLevel(),
                                        center.x,
                                        center.y,
                                        center.z,
                                        droppedItemStack,
                                        0,
                                        0,
                                        0
                                    );
                                    this.applySpeed(itemEntity, this.getOutputDirection());
                                    itemEntity.setDefaultPickUpDelay();
                                    getLevel().addFreshEntity(itemEntity);
                                    this.anvilcraft$trackEjectedItem(itemEntity);
                                    this.itemHandler.setStackInSlot(i, stack);
                                    resetCD = true;
                                    break;
                                }
                            }
                        }
                    }

                }
            }
            // 主出口可能只接收一部分物品，剩余物品要在补货前尝试溢流。
            if (this.tryOverflowOutput()) {
                resetCD = true;
            }
            // 尝试从上方容器输入
            if (this.isInputEnabled()) {
                if (!this.inventoryFull()) {
                    BlockPos inputPos = getBlockPos().relative(this.getInputDirection());
                    IItemHandler source = ItemHandlerUtil.getSourceItemHandler(
                        inputPos,
                        this.getInputDirection().getOpposite(),
                        level
                    );
                    boolean imported = source != null
                        && ItemHandlerUtil.importFromTarget(getItemHandler(), 64, stack -> true, source);
                    if (imported) {
                        resetCD = true;
                    } else if (this.canSuctionItemEntities(inputPos, source != null)) {
                        List<ItemEntity> itemEntities = Objects.requireNonNull(getLevel())
                            .getEntitiesOfClass(
                                ItemEntity.class,
                                new AABB(inputPos),
                                itemEntity -> !itemEntity.getItem().isEmpty());
                        for (ItemEntity itemEntity : itemEntities) {
                            ItemStack itemStack = itemEntity.getItem();
                            ItemStack remaining =
                                ItemHandlerHelper.insertItem(this.itemHandler, itemStack, true);
                            if (remaining.getCount() == itemStack.getCount()) continue;
                            ItemHandlerHelper.insertItem(this.itemHandler, itemEntity.getItem(), false);
                            itemEntity.setItem(remaining);
                            resetCD = true;
                        }
                    }
                }

            }

        }
        level.updateNeighbourForOutputSignal(getBlockPos(), getBlockState().getBlock());
        if (resetCD) this.cooldown = AnvilCraft.CONFIG.machines.chuteMaxCooldown;
    }

    /**
     * 是否允许从输入方向吸取物品，默认跟随 {@link #isEnabled()}。
     *
     * <p>红石只关闭主输出、仍然需要继续吸取物品的溜槽可以单独覆写。</p>
     */
    protected boolean isInputEnabled() {
        return this.isEnabled();
    }

    /**
     * 主出口处理后，尝试通过溢流口送出剩余物品。
     *
     * <p>红石只关闭主出口，溢流口不受 {@link #isEnabled()} 影响。</p>
     *
     * @return 是否成功输出（成功则重置冷却）
     */
    protected boolean tryOverflowOutput() {
        return false;
    }

    protected boolean isTargetEmpty(BlockEntity blockEntity) {
        if (blockEntity instanceof SimpleChuteBlockEntity chute) {
            return chute.isEmpty();
        }
        if (blockEntity instanceof BaseChuteBlockEntity chute) {
            return chute.isEmpty();
        }
        return false;
    }

    protected void setChuteCD(BlockEntity targetBE) {
        if (targetBE instanceof BaseChuteBlockEntity chute) {
            int k = 0;
            if (chute.getTickedGameTime() >= this.tickedGameTime) k++;
            chute.setCooldown(AnvilCraft.CONFIG.machines.chuteMaxCooldown - k);
        }
        if (targetBE instanceof SimpleChuteBlockEntity chute) {
            int k = 0;
            if (chute.getTickedGameTime() >= this.tickedGameTime) k++;
            chute.setCooldown(AnvilCraft.CONFIG.machines.chuteMaxCooldown - k);
        }
    }

    /**
     * 获取红石信号强度
     *
     * @return 红石信号强度
     */
    public int getRedstoneSignal() {
        int strength = 0;
        for (int index = 0; index < this.itemHandler.getSlots(); index++) {
            ItemStack itemStack = this.itemHandler.getStackInSlot(index);
            // 槽位为未设置过滤的已禁用槽位
            if (this.itemHandler.isSlotDisabled(index) && !this.itemHandler.isFilterEnabled()) {
                strength++;
                continue;
            }
            // 槽位上没有物品
            if (itemStack.isEmpty()) {
                continue;
            }
            strength++;
        }
        return strength;
    }

    protected void applySpeed(ItemEntity itemEntity, Direction direction) {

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
            if (item.onGround() && !tracked.wasOnGround) {
                if (level instanceof ServerLevel serverLevel) {
                    serverLevel.getChunkSource()
                        .broadcastAndSend(item, new ClientboundTeleportEntityPacket(item));
                    serverLevel.getChunkSource()
                        .broadcastAndSend(item, new ClientboundSetEntityMotionPacket(item));
                }
                iterator.remove();
                continue;
            }
            tracked.wasOnGround = item.onGround();
            if (--tracked.ticksLeft <= 0) {
                iterator.remove();
            }
        }
    }

    protected boolean canSuctionItemEntities(BlockPos inputPos, boolean hasHandler) {
        if (level == null) return false;
        return !hasHandler || IItemSuctionContainer.allowsSuction(level, inputPos);
    }

    @Override
    public void storeDiskData(CompoundTag tag) {
        tag.put("Filtering", this.itemHandler.serializeFiltering());
    }

    @Override
    public void applyDiskData(CompoundTag data) {
        this.itemHandler.deserializeFiltering(data.getCompound("Filtering"));
        this.setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    public List<String> getDiskCompatibleGroups() {
        return List.of("anvilcraft:has_filter");
    }

    public boolean isEmpty() {
        for (int i = 0; i < this.itemHandler.getSlots(); i++) {
            if (!this.itemHandler.getStackInSlot(i).isEmpty()) return false;
        }
        return true;
    }

    private boolean inventoryFull() {
        for (int i = 0; i < this.itemHandler.getSlots(); i++) {
            ItemStack itemstack = this.itemHandler.getStackInSlot(i);
            if (itemstack.isEmpty() || itemstack.getCount() != itemstack.getMaxStackSize()) return false;
        }
        return true;
    }

    /**
     * 获取更新标签 (由服务端调用，决定发给客户端什么数据)
     */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider provider) {
        CompoundTag tag = new CompoundTag();
        this.saveAdditional(tag, provider);
        return tag;
    }

    /**
     * 获取更新数据包 (区块加载时调用)
     */
    @Nullable
    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /**
     * 客户端接收数据包 (由客户端调用)
     * 收到包 -> 读取NBT -> 覆盖本地数据
     */
    @Override
    public void onDataPacket(net.minecraft.network.Connection net,
        ClientboundBlockEntityDataPacket pkt,
        HolderLookup.Provider lookupProvider
    ) {
        CompoundTag tag = pkt.getTag();
        this.loadAdditional(tag, lookupProvider);
    }
}
