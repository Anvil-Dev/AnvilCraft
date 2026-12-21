package dev.dubhe.anvilcraft.block;

import dev.dubhe.anvilcraft.block.entity.SiftingTableBlockEntity;
import dev.dubhe.anvilcraft.init.block.ModBlocks;
import dev.dubhe.anvilcraft.item.AnvilHammerItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;

/**
 * 方块交互改装所需的材料与加工台系列方块之间的转化逻辑。
 *
 * <p>上表面用于放入/取出物品；其余面使用转化道具会把冲压平台改装为对应加工台并消耗道具，
 * 手持铁砧锤右键侧面会把三种加工台还原为冲压平台。
 */
public final class UseItemOnBlock {
    private UseItemOnBlock() {
    }

    /**
     * 非上表面右击时处理转化。
     *
     * @return 是否处理了这次交互
     */
    public static ItemInteractionResult tryConvert(
        Level level,
        Player player,
        InteractionHand hand,
        BlockState state,
        BlockPos pos,
        BlockHitResult hitResult
    ) {
        if (hitResult.getDirection() == Direction.UP) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        ItemStack stack = player.getItemInHand(hand);
        boolean hammer = stack.getItem() instanceof AnvilHammerItem;
        Block target;
        if (hammer) {
            target = ModBlocks.STAMPING_PLATFORM.get();
        } else if (stack.is(Items.IRON_TRAPDOOR)) {
            target = ModBlocks.UNPACKING_TABLE.get();
        } else if (SiftingTableBlockEntity.isSieve(stack)) {
            target = ModBlocks.SIFTING_TABLE.get();
        } else if (stack.is(Items.GRINDSTONE)) {
            target = ModBlocks.CRUSHING_TABLE.get();
        } else {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        ItemStack material;
        if (state.is(ModBlocks.SIFTING_TABLE.get())) {
            if (!(level.getBlockEntity(pos) instanceof SiftingTableBlockEntity table)) {
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }
            material = table.copySieve();
            if (ItemStack.isSameItemSameComponents(material, stack)) {
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }
        } else {
            if (state.is(target)) {
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }
            material = materialFor(state);
        }
        if (!level.isClientSide()) {
            // 只更换筛时保留台面上的原料。
            if (!state.is(target)) {
                BlockState newState = target.defaultBlockState().setValue(
                    BlockStateProperties.WATERLOGGED,
                    state.getValue(BlockStateProperties.WATERLOGGED)
                );
                if (!level.setBlock(pos, newState, Block.UPDATE_ALL)) {
                    return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
                }
            }
            if (target == ModBlocks.SIFTING_TABLE.get()) {
                if (!(level.getBlockEntity(pos) instanceof SiftingTableBlockEntity table)) {
                    return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
                }
                table.setSieve(stack);
            }
            if (!hammer) {
                stack.shrink(1);
            }
            if (!material.isEmpty()) {
                player.getInventory().placeItemBackInInventory(material);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    /** 仅有方块状态时使用默认材料；拆卸过筛台时需从方块实体取出实际安装的筛。 */
    public static ItemStack materialFor(BlockState state) {
        if (state.getBlock() instanceof LensBlock) return LensBlock.getGlassItem(state.getValue(LensBlock.TYPE));
        if (state.is(ModBlocks.CRUSHING_TABLE.get())) return new ItemStack(Items.GRINDSTONE);
        if (state.is(ModBlocks.SIFTING_TABLE.get())) {
            return new ItemStack(Items.SCAFFOLDING);
        }
        if (state.is(ModBlocks.UNPACKING_TABLE.get())) return new ItemStack(Items.IRON_TRAPDOOR);
        return ItemStack.EMPTY;
    }
}
