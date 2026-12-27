package dev.dubhe.anvilcraft.item.block;

import dev.dubhe.anvilcraft.block.multipart.FlexibleMultiPartBlock;
import dev.dubhe.anvilcraft.block.state.IFlexibleMultiPartBlockState;
import dev.dubhe.anvilcraft.client.event.LargeBlockPlacePreviewEventListener;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import lombok.Getter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

import java.util.List;

public class FlexibleMultiPartBlockItem<
    P extends Enum<P> & IFlexibleMultiPartBlockState<P, E>,
    T extends Property<E>,
    E extends Comparable<E>
    > extends BlockItem {
    @Getter
    private final FlexibleMultiPartBlock<P, T, E> block;

    public FlexibleMultiPartBlockItem(FlexibleMultiPartBlock<P, T, E> block, Properties properties) {
        super(block, properties);
        this.block = block;
    }

    @Override
    protected boolean placeBlock(BlockPlaceContext context, BlockState state) {
        BlockPos pos = context.getClickedPos();
        Level level = context.getLevel();
        for (P part : this.block.getParts()) {
            BlockPos offset = pos.offset(part.getOffset(state.getValue(this.block.getAdditionalProperty())));
            BlockState blockState = level.getFluidState(offset).isSourceOfType(Fluids.WATER)
                ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState();
            level.setBlock(offset, blockState, 27);
        }
        return super.placeBlock(context, state);
    }

    @Override
    public void onBlockPlacedBy(
        BlockPlaceContext context,
        Level level,
        BlockPos pos,
        BlockState state,
        @Nullable Player player,
        ItemStack stack
    ) {
        BlockPos mainPos = this.block.getMainPartPos(pos, state);
        if (!mainPos.equals(pos)) {
            if (!level.isClientSide()) {
                BlockItem.updateCustomBlockEntityTag(level, player, mainPos, stack);
            }
            BlockEntity entity = level.getBlockEntity(mainPos);
            if (entity != null) {
                entity.applyComponentsFromItemStack(stack);
                entity.setChanged();
            }
        }
        super.onBlockPlacedBy(context, level, pos, state, player, stack);
    }

    public int getMaxOffsetDistance(BlockState state, Direction clickedFace) {
        Vec3i normal = clickedFace.getOpposite().getUnitVec3i();
        int i = 0;
        for (P part : this.block.getParts()) {
            int x = part.getOffsetX(state.getValue(this.block.getAdditionalProperty())) * normal.getX()
                + part.getOffsetY(state.getValue(this.block.getAdditionalProperty())) * normal.getY()
                + part.getOffsetZ(state.getValue(this.block.getAdditionalProperty())) * normal.getZ();
            i = Math.max(x, i);
        }
        return ++i;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        InteractionResult result = super.useOn(context);
        Direction clickedFace = context.getClickedFace();
        BlockState state = this.block.getPlacementState(new BlockPlaceContext(context));
        if (state == null) return InteractionResult.FAIL;
        if (result == InteractionResult.FAIL) {
            InteractionResult interactionResult = super.useOn(new UseOnContext(
                context.getLevel(),
                context.getPlayer(),
                context.getHand(),
                context.getItemInHand(),
                new BlockHitResult(
                    context.getClickLocation().relative(clickedFace, this.getMaxOffsetDistance(state, clickedFace)),
                    clickedFace,
                    context.getClickedPos().relative(clickedFace, this.getMaxOffsetDistance(state, clickedFace)),
                    false)));
            if (interactionResult == InteractionResult.FAIL && context.getLevel().isClientSide()) {
                Level level = context.getLevel();
                BlockPos pos = context.getClickedPos().relative(clickedFace, this.getMaxOffsetDistance(state, clickedFace));
                List<BlockPos> errorPosList = new ObjectArrayList<>();
                for (P part : this.block.getParts()) {
                    BlockPos offset = pos.offset(part.getOffset(state.getValue(this.block.getAdditionalProperty())));
                    if (!level.getBlockState(offset).canBeReplaced() || level.isOutsideBuildHeight(offset)) {
                        errorPosList.add(offset);
                    }
                }
                LargeBlockPlacePreviewEventListener.startFailBoundCooldown();
                LargeBlockPlacePreviewEventListener.startFailBoundErrorCooldown(errorPosList);
            }
            return interactionResult;
        }
        return result;
    }

    @Override
    public boolean canPlace(BlockPlaceContext context, BlockState state) {
        if (!this.block.hasEnoughSpace(state, context.getClickedPos(), context.getLevel())) return false;
        return super.canPlace(context, state);
    }
}
