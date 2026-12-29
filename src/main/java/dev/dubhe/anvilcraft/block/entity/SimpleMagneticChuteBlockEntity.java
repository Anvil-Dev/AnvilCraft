package dev.dubhe.anvilcraft.block.entity;

import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.api.block.entity.IConvertableBlockEntity;
import dev.dubhe.anvilcraft.api.itemhandler.ItemHandlerUtil;
import dev.dubhe.anvilcraft.api.itemhandler.SingleStackResourceHandler;
import dev.dubhe.anvilcraft.block.logistics.chute.SimpleMagneticChuteBlock;
import dev.dubhe.anvilcraft.init.block.ModBlockEntities;
import lombok.Getter;
import lombok.Setter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundTeleportEntityPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.PositionMoveRotation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.TransferPreconditions;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.Set;

@Getter
public class SimpleMagneticChuteBlockEntity extends PlatedChuteBlockEntity implements IConvertableBlockEntity<MagneticChuteBlockEntity> {
    private static final int EJECTED_ITEM_TRACK_TICKS = 20;
    private final SingleStackResourceHandler itemHandler = new SingleStackResourceHandler() {
        @Override
        public int insert(int index, ItemResource resource, int amount, TransactionContext transaction) {
            Objects.checkIndex(index, this.size());
            TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
            if (!this.getStack().isEmpty()) return 0;
            return super.insert(index, resource, amount, transaction);
        }

        @Override
        protected void onContentChanged(ItemStack stack) {
            SimpleMagneticChuteBlockEntity.this.setChanged();
        }
    };
    @Setter
    private int cooldown = 0;
    private long tickedGameTime;
    private final List<TrackedEjectedItem> trackedEjectedItems = new ArrayList<>();

    private static final class TrackedEjectedItem {
        private final ItemEntity item;
        private boolean wasOnGround;
        private int ticksLeft;

        private TrackedEjectedItem(ItemEntity item) {
            this.item = item;
            this.wasOnGround = item.onGround();
            this.ticksLeft = SimpleMagneticChuteBlockEntity.EJECTED_ITEM_TRACK_TICKS;
        }
    }

    public SimpleMagneticChuteBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState blockState) {
        super(type, pos, blockState);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("Cooldown", this.cooldown);
        this.itemHandler.serialize(output.child("Inventory"));
    }

    @Override
    public void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.cooldown = input.getIntOr("Cooldown", 0);
        this.itemHandler.deserialize(input.childOrEmpty("Inventory"));
    }

    protected Direction getDirection() {
        if (this.level == null) return Direction.UP;
        BlockState state = this.level.getBlockState(this.getBlockPos());
        if (state.getBlock() instanceof SimpleMagneticChuteBlock) {
            return state.getValue(SimpleMagneticChuteBlock.FACING);
        }
        return Direction.UP;
    }

    /// tick
    public void tick() {
        this.getChutePlates().clearPortPlates();
        if (this.level == null || this.isRemoved()) {
            return;
        }
        this.tickEjectedItemTracking();
        if (this.cooldown > 0) this.cooldown--;
        this.tickedGameTime = this.level.getGameTime();
        Direction facing = this.getDirection();
        boolean resetCD = false;
        if (this.cooldown <= 0) {
            // 面向方向输出物品
            BlockPos targetPos = this.getBlockPos().relative(facing);
            List<ResourceHandler<ItemResource>> targetList = ItemHandlerUtil.getTargetItemHandlerList(
                targetPos,
                facing.getOpposite(),
                this.level
            );
            if (targetList != null && !targetList.isEmpty()) {
                for (ResourceHandler<ItemResource> target : targetList) {
                    BlockEntity targetBE = this.level.getBlockEntity(targetPos);
                    boolean setChuteCD = targetBE != null && this.isTargetEmpty(targetBE);
                    boolean success = ItemHandlerUtil.exportToTarget(this.getItemHandler(), 64, (_, _) -> true, target);
                    if (success) {
                        if (setChuteCD) this.setChuteCD(targetBE);
                        resetCD = true;
                        break;
                    }
                }
            } else {
                Vec3 center = Vec3.atCenterOf(this.getBlockPos().relative(facing));
                AABB aabb = new AABB(
                    center.add(-0.125, -0.125, -0.125),
                    center.add(0.125, 0.125, 0.125)
                );
                if (Objects.requireNonNull(this.getLevel()).noCollision(aabb)) {
                    ItemStack stack = this.itemHandler.getStack();
                    if (!stack.isEmpty()) {
                        List<ItemEntity> itemEntities = this.getLevel()
                            .getEntitiesOfClass(
                                ItemEntity.class,
                                new AABB(this.getBlockPos().relative(facing)).expandTowards(0, -0.5, 0),
                                itemEntity -> !itemEntity.getItem().isEmpty()
                            );
                        int sameItemCount = 0;
                        for (ItemEntity entity : itemEntities) {
                            if (entity.getItem().getItem() == stack.getItem()) {
                                sameItemCount += entity.getItem().getCount();
                            }
                        }
                        if (sameItemCount < stack.getMaxStackSize()) {
                            int droppedItemCount =
                                Math.min(stack.getCount(), stack.getMaxStackSize() - sameItemCount);
                            ItemStack droppedItemStack = stack.copyWithCount(droppedItemCount);
                            ItemEntity itemEntity = new ItemEntity(
                                this.getLevel(), center.x, center.y, center.z, droppedItemStack, 0, 0, 0
                            );
                            itemEntity.setDeltaMovement(MagneticChuteBlockEntity.getOutputSpeed(facing));
                            itemEntity.setDefaultPickUpDelay();
                            this.getLevel().addFreshEntity(itemEntity);
                            this.trackEjectedItem(itemEntity);
                            this.itemHandler.setStack(stack.copyWithCount(stack.getCount() - droppedItemCount));
                            resetCD = true;
                        }
                    }
                }
            }
        }
        this.level.updateNeighbourForOutputSignal(this.getBlockPos(), this.getBlockState().getBlock());
        if (resetCD) this.cooldown = AnvilCraft.CONFIG.machines.chuteMaxCooldown;
    }

    private boolean isTargetEmpty(BlockEntity blockEntity) {
        return switch (blockEntity) {
            case SimpleChuteBlockEntity chute -> chute.isEmpty();
            case BaseChuteBlockEntity chute -> chute.isEmpty();
            case SimpleMagneticChuteBlockEntity chute -> chute.isEmpty();
            default -> false;
        };
    }

    private void setChuteCD(BlockEntity targetBE) {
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
        if (targetBE instanceof SimpleMagneticChuteBlockEntity chute) {
            int k = 0;
            if (chute.getTickedGameTime() >= this.tickedGameTime) k++;
            chute.setCooldown(AnvilCraft.CONFIG.machines.chuteMaxCooldown - k);
        }
    }

    public int getRedstoneSignal() {
        return this.itemHandler.getStack().isEmpty() ? 0 : 1;
    }

    private void trackEjectedItem(ItemEntity itemEntity) {
        if (this.level == null || this.level.isClientSide()) return;
        if (itemEntity.getDeltaMovement().horizontalDistanceSqr() < 1.0E-7) return;
        this.trackedEjectedItems.add(new TrackedEjectedItem(itemEntity));
    }

    private void tickEjectedItemTracking() {
        if (!(this.level instanceof ServerLevel serverLevel) || this.trackedEjectedItems.isEmpty()) return;
        Iterator<TrackedEjectedItem> iterator = this.trackedEjectedItems.iterator();
        while (iterator.hasNext()) {
            TrackedEjectedItem tracked = iterator.next();
            ItemEntity item = tracked.item;
            if (!item.isAlive()) {
                iterator.remove();
                continue;
            }
            boolean onGround = item.onGround();
            if (onGround && !tracked.wasOnGround) {
                serverLevel.getChunkSource().sendToTrackingPlayersAndSelf(
                    item,
                    ClientboundTeleportEntityPacket.teleport(
                        item.getId(), PositionMoveRotation.of(item), Set.of(), item.onGround()
                    )
                );
                serverLevel.getChunkSource().sendToTrackingPlayersAndSelf(
                    item,
                    new ClientboundSetEntityMotionPacket(item)
                );
                iterator.remove();
                continue;
            }
            tracked.wasOnGround = onGround;
            if (--tracked.ticksLeft <= 0) {
                iterator.remove();
            }
        }
    }

    public boolean isEmpty() {
        return this.itemHandler.getStack().isEmpty();
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        Vec3 center = Vec3.atCenterOf(pos);
        var level = this.level;
        if (level != null) {
            Containers.dropItemStack(level, center.x, center.y, center.z, this.itemHandler.getStack());
        }
    }

    @Override
    public Holder<BlockEntityType<?>> targetTypeHolder() {
        return ModBlockEntities.MAGNETIC_CHUTE;
    }

    @Override
    public void convertTo(MagneticChuteBlockEntity target) {
        this.getChutePlates().transferTo(target);
        ItemHandlerUtil.exportToTarget(this.itemHandler, 64, (_, _) -> true, target.getItemHandler());
    }
}
