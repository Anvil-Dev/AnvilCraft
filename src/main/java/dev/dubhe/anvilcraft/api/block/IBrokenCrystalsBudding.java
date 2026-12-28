package dev.dubhe.anvilcraft.api.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BuddingAmethystBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.Fluids;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

/// 撼地时对母岩方块催熟晶芽、破坏晶簇的扩展接口。
public interface IBrokenCrystalsBudding {
    void anvilcraft$tryGrowBuds(Level level, BlockPos pos, BlockState state);

    /// 在给定方向中随机挑选一个位置，把该处的晶芽推进到下一阶段；相邻的空气或水源会生成小型晶芽。
    ///
    /// 晶芽按 `smallBud`、`mediumBud`、`largeBud`、`cluster` 的顺序依次推进。
    static void anvilcraft$tryGrowBuds(
        Level level,
        BlockPos pos,
        Direction[] dirs,
        EnumProperty<Direction> facingProp,
        Block smallBud,
        Block mediumBud,
        Block largeBud,
        Block cluster
    ) {
        List<Direction> budDirs = new ArrayList<>();
        for (Direction dir : dirs) {
            BlockPos neighborPos = pos.relative(dir);
            BlockState neighborState = level.getBlockState(neighborPos);
            boolean validBud = (neighborState.is(smallBud) || neighborState.is(mediumBud) || neighborState.is(largeBud))
                               && neighborState.getValue(facingProp) == dir;
            if (BuddingAmethystBlock.canClusterGrowAtState(neighborState) || validBud) {
                budDirs.add(dir);
            }
        }
        if (budDirs.isEmpty()) {
            return;
        }
        RandomSource random = level.getRandom();
        Direction chosen = budDirs.get(random.nextInt(budDirs.size()));
        BlockPos budPos = pos.relative(chosen);
        BlockState budState = level.getBlockState(budPos);

        Block advancedBud = null;
        if (budState.is(smallBud)) {
            advancedBud = mediumBud;
        } else if (budState.is(mediumBud)) {
            advancedBud = largeBud;
        } else if (budState.is(largeBud)) {
            advancedBud = cluster;
        } else if (BuddingAmethystBlock.canClusterGrowAtState(budState)) {
            advancedBud = smallBud;
        }
        if (advancedBud == null) {
            return;
        }
        level.setBlockAndUpdate(
            budPos,
            advancedBud.defaultBlockState()
                .setValue(facingProp, chosen)
                .trySetValue(
                    BlockStateProperties.WATERLOGGED,
                    budState.getFluidState().isSourceOfType(Fluids.WATER)
                )
        );
    }

    void anvilcraft$tryBreakClusters(Level level, BlockPos pos, BlockState state, BiConsumer<BlockPos, BlockState> breaker);

    /// 对给定方向上以该母岩为依附面的指定晶簇执行破坏回调。
    static void anvilcraft$tryBreakClusters(
        Level level,
        BlockPos pos,
        BiConsumer<BlockPos, BlockState> breaker,
        Direction[] dirs,
        EnumProperty<Direction> facingProp,
        Block cluster
    ) {
        for (Direction dir : dirs) {
            BlockPos neighborPos = pos.relative(dir);
            BlockState neighborState = level.getBlockState(neighborPos);
            if (
                neighborState.is(cluster)
                && neighborState.getValue(facingProp) == dir
            ) {
                breaker.accept(neighborPos, neighborState);
            }
        }
    }
}
