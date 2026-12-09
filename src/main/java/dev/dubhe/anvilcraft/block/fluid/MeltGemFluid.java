package dev.dubhe.anvilcraft.block.fluid;

import dev.dubhe.anvilcraft.fluid.WaterMovementFlowingFluid;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.event.EventHooks;
import org.jspecify.annotations.Nullable;

import java.util.function.Supplier;

public class MeltGemFluid extends WaterMovementFlowingFluid {
    public MeltGemFluid(Properties properties, @Nullable Supplier<? extends LiquidBlock> block) {
        super(properties, block, 20, DEFAULT_SLOPE_FIND_DISTANCE, DEFAULT_DROP_OFF, 0.0);
    }

    private void fizz(LevelAccessor level, BlockPos pos) {
        level.levelEvent(1501, pos, 0);
    }

    @Override
    protected void spreadTo(LevelAccessor level, BlockPos pos, BlockState blockState, Direction direction, FluidState fluidState) {
        if (direction == Direction.DOWN) {
            FluidState existingFluid = level.getFluidState(pos);
            if (existingFluid.is(FluidTags.WATER)) {
                if (blockState.getBlock() instanceof LiquidBlock) {
                    level.setBlock(pos, EventHooks.fireFluidPlaceBlockEvent(level, pos, pos, Blocks.TERRACOTTA.defaultBlockState()), 3);
                }

                this.fizz(level, pos);
                return;
            }
        }

        super.spreadTo(level, pos, blockState, direction, fluidState);
    }

    @Override
    protected boolean canBeReplacedWith(FluidState state, BlockGetter level, BlockPos pos, FluidState other, Direction direction) {
        if (other.is(FluidTags.LAVA)) {
            return true;
        }
        return super.canBeReplacedWith(state, level, pos, other, direction);
    }
}
