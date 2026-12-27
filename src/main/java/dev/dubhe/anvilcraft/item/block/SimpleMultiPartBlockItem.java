package dev.dubhe.anvilcraft.item.block;

import dev.dubhe.anvilcraft.block.multipart.SimpleMultiPartBlock;
import dev.dubhe.anvilcraft.block.state.ISimpleMultiPartBlockState;
import dev.dubhe.anvilcraft.client.event.LargeBlockPlacePreviewEventListener;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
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
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

import java.util.List;

public class SimpleMultiPartBlockItem<P extends Enum<P> & ISimpleMultiPartBlockState<P>> extends BlockItem {
    private final SimpleMultiPartBlock<P> block;

    public SimpleMultiPartBlockItem(SimpleMultiPartBlock<P> block, Properties properties) {
        super(block, properties);
        this.block = block;
    }

    @Override
    protected boolean placeBlock(BlockPlaceContext context, BlockState state) {
        BlockPos pos = context.getClickedPos();
        Level level = context.getLevel();
        for (P part : this.block.getParts()) {
            BlockPos offset = pos.offset(part.getOffset());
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

    public int getMaxOffsetDistance(Direction clickedFace) {
        Vec3i normal = clickedFace.getOpposite().getUnitVec3i();
        int i = 0;
        for (P part : this.block.getParts()) {
            int x = part.getOffsetX() * normal.getX()
                + part.getOffsetY() * normal.getY()
                + part.getOffsetZ() * normal.getZ();
            i = Math.max(x, i);
        }
        return ++i;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        InteractionResult result = super.useOn(context);
        Direction clickedFace = context.getClickedFace();
        if (result == InteractionResult.FAIL) {
            InteractionResult interactionResult = super.useOn(new UseOnContext(
                context.getLevel(),
                context.getPlayer(),
                context.getHand(),
                context.getItemInHand(),
                new BlockHitResult(
                    context.getClickLocation().relative(clickedFace, this.getMaxOffsetDistance(clickedFace)),
                    clickedFace,
                    context.getClickedPos().relative(clickedFace, this.getMaxOffsetDistance(clickedFace)),
                    false)));
            if (interactionResult == InteractionResult.FAIL && context.getLevel().isClientSide()) {
                Level level = context.getLevel();
                BlockPos pos = context.getClickedPos().relative(clickedFace, this.getMaxOffsetDistance(clickedFace));
                List<BlockPos> errorPosList = new ObjectArrayList<>();
                for (P part : this.block.getParts()) {
                    BlockPos offset = pos.offset(part.getOffset());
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
}
