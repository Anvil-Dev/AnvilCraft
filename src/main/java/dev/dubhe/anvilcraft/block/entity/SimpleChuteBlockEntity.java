package dev.dubhe.anvilcraft.block.entity;

import dev.dubhe.anvilcraft.api.block.entity.IConvertableBlockEntity;
import dev.dubhe.anvilcraft.api.itemhandler.ItemHandlerUtil;
import dev.dubhe.anvilcraft.api.itemhandler.SingleStackResourceHandler;
import dev.dubhe.anvilcraft.block.logistics.chute.SimpleChuteBlock;
import dev.dubhe.anvilcraft.init.block.ModBlockEntities;
import lombok.Getter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.TransferPreconditions;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

import java.util.List;
import java.util.Objects;

@Getter
public class SimpleChuteBlockEntity extends PlatedChuteBlockEntity
    implements IConvertableBlockEntity<ChuteBlockEntity> {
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
            SimpleChuteBlockEntity.this.setChanged();
            Level level = SimpleChuteBlockEntity.this.level;
            if (level == null) return;
            level.sendBlockUpdated(
                SimpleChuteBlockEntity.this.getBlockPos(),
                SimpleChuteBlockEntity.this.getBlockState(),
                SimpleChuteBlockEntity.this.getBlockState(),
                Block.UPDATE_ALL
            );
        }

        @Override
        protected void onRootCommit(ItemStack originalState) {
            if (SimpleChuteBlockEntity.this.level == null || SimpleChuteBlockEntity.this.level.isClientSide()) return;
            if (originalState.isEmpty() && !this.getStack().isEmpty()) {
                SimpleChuteBlockEntity.this.resetCooldown();
            }
        }
    };

    public SimpleChuteBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (this.level != null && !this.level.isClientSide()) {
            BlockState state = this.getBlockState();
            BlockState updated = SimpleChuteBlock.withInletModel(state, this.level, this.worldPosition);
            if (updated != state) {
                this.level.setBlock(this.worldPosition, updated, Block.UPDATE_CLIENTS);
            }
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        this.itemHandler.serialize(output.child("Inventory"));
    }

    @Override
    public void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.itemHandler.deserialize(input.childOrEmpty("Inventory"));
    }

    /// tick
    public void tick() {
        this.getChutePlates().clearPortPlates();
        if (this.level == null || this.isRemoved()) {
            return;
        }
        this.tickCooldown();
        if (this.getCooldown() <= 0 && !this.isEmpty()) {
            BlockPos targetPos = this.getBlockPos().relative(this.getOutputDirection());
            // 尝试向朝向容器输出
            List<ResourceHandler<ItemResource>> targetList = ItemHandlerUtil.getTargetItemHandlerList(
                targetPos,
                this.getOutputDirection().getOpposite(),
                this.level
            );
            if (targetList != null && !targetList.isEmpty()) {
                for (ResourceHandler<ItemResource> target : targetList) {
                    boolean success = ItemHandlerUtil.exportToTarget(this.getItemHandler(), 64, (_, _) -> true, target);
                    if (success) {
                        this.resetCooldown();
                        break;
                    }
                }
            } else {
                Vec3 center = Vec3.atCenterOf(this.getBlockPos().relative(this.getDirection()));
                AABB aabb = new AABB(
                    center.add(-0.125, -0.125, -0.125),
                    center.add(0.125, 0.125, 0.125)
                );
                if (Objects.requireNonNull(this.getLevel()).noCollision(aabb)) {
                    ItemStack stack = this.itemHandler.getStack();
                    if (!stack.isEmpty()) {
                        List<ItemEntity> itemEntities = this.getLevel().getEntitiesOfClass(
                            ItemEntity.class,
                            new AABB(this.getBlockPos().relative(this.getDirection())).expandTowards(0, -0.5, 0),
                            itemEntity -> !itemEntity.getItem().isEmpty()
                        );
                        int sameItemCount = 0;
                        for (ItemEntity entity : itemEntities) {
                            if (entity.getItem().getItem() == stack.getItem()) {
                                sameItemCount += entity.getItem().getCount();
                            }
                        }
                        if (sameItemCount < stack.getMaxStackSize()) {
                            int dropping = Math.min(stack.getCount(), stack.getMaxStackSize() - sameItemCount);
                            ItemStack remaining = stack.copyWithCount(dropping);
                            if (remaining.getCount() == 0) remaining = ItemStack.EMPTY;
                            ItemEntity itemEntity = new ItemEntity(
                                this.getLevel(),
                                center.x,
                                center.y,
                                center.z,
                                remaining,
                                0,
                                0,
                                0
                            );
                            itemEntity.setDefaultPickUpDelay();
                            this.getLevel().addFreshEntity(itemEntity);
                            this.itemHandler.setStack(stack.copyWithCount(stack.getCount() - dropping));
                            this.resetCooldown();
                        }
                    }
                }
            }
        }
        this.level.updateNeighbourForOutputSignal(this.getBlockPos(), this.getBlockState().getBlock());
    }

    private Direction getDirection() {
        if (this.getLevel() == null) return Direction.DOWN;
        BlockState state = this.getLevel().getBlockState(this.getBlockPos());
        if (state.getBlock() instanceof SimpleChuteBlock) {
            return state.getValue(SimpleChuteBlock.FACING);
        }
        return Direction.DOWN;
    }

    public int getRedstoneSignal() {
        return this.itemHandler.getStack().isEmpty() ? 0 : 1;
    }

    protected Direction getOutputDirection() {
        return this.getDirection();
    }

    public boolean isEmpty() {
        return this.itemHandler.getStack().isEmpty();
    }

    @Override
    public Holder<BlockEntityType<?>> targetTypeHolder() {
        return ModBlockEntities.CHUTE;
    }

    @Override
    public void convertTo(ChuteBlockEntity newBe) {
        this.getChutePlates().transferTo(newBe);
        SingleStackResourceHandler handler = this.getItemHandler();
        ItemResource resource = handler.getResource(0);
        if (resource.isEmpty()) return;
        try (Transaction transaction = Transaction.openRoot()) {
            int inserted = newBe.getItemHandler().insert(resource, handler.getAmountAsInt(0), transaction);
            if (handler.extract(0, resource, inserted, transaction) != inserted) return;
            transaction.commit();
        }
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        Vec3 center = Vec3.atCenterOf(pos);
        Level level = this.level;
        if (level != null) {
            Containers.dropItemStack(level, center.x, center.y, center.z, this.itemHandler.getStack());
        }
    }
}
