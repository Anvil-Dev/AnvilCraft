package dev.dubhe.anvilcraft.event.giantanvil.shock;

import dev.anvilcraft.lib.v2.util.Util;
import dev.dubhe.anvilcraft.api.block.IBrokenCrystalsBudding;
import dev.dubhe.anvilcraft.api.block.IBrokenCrystalsCluster;
import dev.dubhe.anvilcraft.init.block.ModBlockTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CaveVinesPlantBlock;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.PitcherCropBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

import java.util.ArrayList;
import java.util.List;

public abstract class DestroyType {
    public static final DestroyType FELLING = new DestroyType() {
        @Override
        public void accept(ShockContext context, List<BlockPos> list, DestroyMode mode) {
            Level level = context.level();
            for (BlockPos destroyLayer : list) {
                BlockState blockState = level.getBlockState(destroyLayer);
                if (blockState.isAir()) continue;
                if (this.isFellingApplicableBlock(blockState)) {
                    BlockPos.breadthFirstTraversal(
                        destroyLayer,
                        DestroyType.TRAVERSE_DEPTH,
                        DestroyType.VISIT_LIMIT,
                        Util::acceptDirections,
                        it -> {
                            if (it.getY() < destroyLayer.getY()) return BlockPos.TraversalNodeStatus.SKIP;
                            BlockState state = level.getBlockState(it);
                            if (this.isFellingApplicableBlock(state)) {
                                List<ItemStack> itemStack = mode.apply(state, it, context);
                                level.setBlockAndUpdate(it, Blocks.AIR.defaultBlockState());
                                mode.dropItems(itemStack, it, context);
                                return BlockPos.TraversalNodeStatus.ACCEPT;
                            }
                            return BlockPos.TraversalNodeStatus.SKIP;
                        }
                    );
                }
            }
        }

        private boolean isFellingApplicableBlock(BlockState blockState) {
            return (blockState.is(BlockTags.LEAVES) && !blockState.getValue(LeavesBlock.PERSISTENT))
                || blockState.is(ModBlockTags.FELLING_APPLICABLE);
        }
    };
    public static final DestroyType HARVESTING = new DestroyType() {
        @Override
        public void accept(ShockContext context, List<BlockPos> list, DestroyMode mode) {
            Level level = context.level();
            for (BlockPos pos : list) {
                BlockPos.MutableBlockPos destroyLayer = pos.mutable();
                BlockState state = level.getBlockState(destroyLayer);
                if (state.isAir()) continue;
                if (state.getBlock() instanceof CropBlock cropBlock && cropBlock.isMaxAge(state)) {
                    List<ItemStack> itemStack = mode.apply(state, pos, context);
                    mode.dropItems(itemStack, pos, context);
                    level.setBlockAndUpdate(destroyLayer, cropBlock.getStateForAge(0));
                    continue;
                }
                if (state.is(Blocks.NETHER_WART) && state.getValue(NetherWartBlock.AGE) == 3) {
                    mode.dropItems(mode.apply(state, destroyLayer, context), destroyLayer, context);
                    level.setBlockAndUpdate(destroyLayer, state.setValue(NetherWartBlock.AGE, 0));
                    continue;
                }
                if (state.is(Blocks.SWEET_BERRY_BUSH) && state.getValue(SweetBerryBushBlock.AGE) >= 2) {
                    mode.dropItems(mode.apply(state, destroyLayer, context), destroyLayer, context);
                    level.setBlockAndUpdate(destroyLayer, state.setValue(SweetBerryBushBlock.AGE, 1));
                    continue;
                }
                if (state.is(Blocks.COCOA) || state.is(BlockTags.JUNGLE_LOGS)) {
                    BlockPos.breadthFirstTraversal(
                        destroyLayer,
                        DestroyType.TRAVERSE_DEPTH,
                        DestroyType.VISIT_LIMIT,
                        Util::acceptDirections,
                        it -> {
                            if (it.getY() < destroyLayer.getY()) return BlockPos.TraversalNodeStatus.SKIP;
                            BlockState blockState = level.getBlockState(it);
                            if (blockState.is(Blocks.COCOA) && blockState.getValue(CocoaBlock.AGE) == 2) {
                                List<ItemStack> itemStack = mode.apply(blockState, it, context);
                                level.setBlockAndUpdate(it, blockState.setValue(CocoaBlock.AGE, 0));
                                mode.dropItems(itemStack, it, context);
                                return BlockPos.TraversalNodeStatus.ACCEPT;
                            }
                            return blockState.is(BlockTags.JUNGLE_LOGS)
                                   ? BlockPos.TraversalNodeStatus.ACCEPT
                                   : BlockPos.TraversalNodeStatus.SKIP;
                        }
                    );
                }
                if (state.is(Blocks.MELON) || state.is(Blocks.PUMPKIN)) {
                    List<ItemStack> itemStack = mode.apply(state, pos, context);
                    mode.dropItems(itemStack, pos, context);
                    level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                }
                if (state.is(Blocks.PITCHER_CROP) && state.getValue(PitcherCropBlock.AGE) == 4) {
                    List<ItemStack> itemStack = new ArrayList<>();
                    if (state.getValue(PitcherCropBlock.HALF) == DoubleBlockHalf.UPPER) {
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS, 0);
                        level.setBlock(pos.below(), Blocks.PITCHER_CROP.defaultBlockState(), Block.UPDATE_CLIENTS, 0);
                        itemStack = mode.apply(
                            state.setValue(PitcherCropBlock.HALF, DoubleBlockHalf.LOWER),
                            pos.below(),
                            context
                        );
                    }
                    if (state.getValue(PitcherCropBlock.HALF) == DoubleBlockHalf.LOWER) {
                        level.setBlock(pos.above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS, 0);
                        level.setBlock(pos, Blocks.PITCHER_CROP.defaultBlockState(), Block.UPDATE_CLIENTS, 0);
                        itemStack = mode.apply(
                            state.setValue(PitcherCropBlock.HALF, DoubleBlockHalf.LOWER),
                            pos,
                            context
                        );
                    }
                    mode.dropItems(itemStack, pos, context);
                }
                if (state.is(Blocks.TORCHFLOWER)) {
                    List<ItemStack> itemStack = mode.apply(state, pos.below(), context);
                    level.setBlockAndUpdate(pos, Blocks.TORCHFLOWER_CROP.defaultBlockState());
                    mode.dropItems(itemStack, pos, context);
                }
                boolean found = false;
                for (int i = 0; i < 2; i++) {
                    if (state.is(Blocks.CAVE_VINES) || state.is(Blocks.CAVE_VINES_PLANT)) {
                        found = true;
                        break;
                    }
                    destroyLayer.move(Direction.DOWN);
                    state = level.getBlockState(destroyLayer);
                }
                if (found) {
                    BlockPos.breadthFirstTraversal(
                        destroyLayer,
                        DestroyType.TRAVERSE_DEPTH,
                        DestroyType.VISIT_LIMIT,
                        (it, c) -> c.accept(it.below()),
                        it -> {
                            if (it.getY() > pos.getY()) return BlockPos.TraversalNodeStatus.SKIP;
                            BlockState blockState = level.getBlockState(it);
                            if (blockState.is(Blocks.CAVE_VINES) || blockState.is(Blocks.CAVE_VINES_PLANT)) {
                                List<ItemStack> itemStack = mode.apply(blockState, it, context);
                                if (blockState.hasProperty(CaveVinesPlantBlock.BERRIES)) {
                                    level.setBlockAndUpdate(it, blockState.setValue(CaveVinesPlantBlock.BERRIES, false));
                                    mode.dropItems(itemStack, it, context);
                                }
                                return BlockPos.TraversalNodeStatus.ACCEPT;
                            }
                            return BlockPos.TraversalNodeStatus.SKIP;
                        }
                    );
                }
            }

        }
    };
    public static final DestroyType CLEANING = new DestroyType() {
        public final ItemStack tool = Items.SHEARS.getDefaultInstance();

        @Override
        public void accept(ShockContext context, List<BlockPos> list, DestroyMode mode) {
            Level level = context.level();
            for (BlockPos pos : list) {
                BlockState state = level.getBlockState(pos);
                if (state.isAir()) continue;
                if (state.getBlock() instanceof CropBlock || state.is(ModBlockTags.CLEANING_APPLICABLE)) {
                    List<ItemStack> drops;
                    if (state.is(Blocks.SNOW)) {
                        drops = mode.apply(state, pos, context);
                    } else {
                        drops = mode.apply(state, pos, context, this.tool);
                    }

                    mode.dropItems(drops, pos, context);
                    level.destroyBlock(pos, false);
                }
            }
        }
    };
    public static final DestroyType GENERAL = new DestroyType() {
        @Override
        public void accept(ShockContext context, List<BlockPos> list, DestroyMode mode) {
            Level level = context.level();
            for (BlockPos pos : list) {
                BlockState state = level.getBlockState(pos);
                if (state.isAir()) continue;
                if (pos.distSqr(context.centerPos().above()) <= 2) continue;
                if (state.getBlock().defaultDestroyTime() < 0) continue;
                List<ItemStack> drops = mode.apply(state, pos, context);
                mode.dropItems(drops, pos, context);
                level.destroyBlock(pos, false);
            }
        }
    };
    public static final DestroyType BROKEN_CRYSTALS = new DestroyType() {
        @Override
        public void accept(ShockContext context, List<BlockPos> list, DestroyMode mode) {
            Level level = context.level();
            RandomSource random = level.getRandom();
            for (BlockPos pos : list) {
                BlockState state = level.getBlockState(pos);
                if (state.isAir()) continue;
                // Only destroy fully grown amethyst clusters
                if (
                    state.is(ModBlockTags.BROKEN_CRYSTALS_CLUSTERS)
                    || state.getBlock() instanceof IBrokenCrystalsCluster cluster
                       && cluster.isFullyGrown(level, pos, state)
                ) {
                    level.destroyBlock(pos, false);
                    List<ItemStack> dropItems = mode.apply(state, pos, context);
                    mode.dropItems(dropItems, pos, context);
                    continue;
                }

                // 25% chance for budding amethyst to advance one attached bud by one growth stage or grow a new bud
                if (state.getBlock() instanceof IBrokenCrystalsBudding budding) {
                    if (random.nextFloat() < 0.25f) {
                        budding.anvilcraft$tryGrowBuds(level, pos, state);
                    }
                    budding.anvilcraft$tryBreakClusters(level, pos, state, (clusterPos, clusterState) -> {
                        level.destroyBlock(clusterPos, false);
                        List<ItemStack> dropItems = mode.apply(clusterState, clusterPos, context);
                        mode.dropItems(dropItems, clusterPos, context);
                    });
                }
            }
        }
    };

    public static final int TRAVERSE_DEPTH = 64;
    public static final int VISIT_LIMIT = 1024;

    public abstract void accept(ShockContext context, List<BlockPos> list, DestroyMode mode);
}
