package dev.dubhe.anvilcraft.fluid;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.WaterFluid;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import org.jspecify.annotations.Nullable;

import java.util.function.Supplier;

public class WaterMovementFlowingFluid extends BaseFlowingFluid {
    private final int tickDelay;
    private final int slopeFindDistance;
    private final int dropOff;
    private final double flowScale;

    public WaterMovementFlowingFluid(Fluid.Properties properties, @Nullable Supplier<? extends LiquidBlock> block) {
        this(properties, block, DEFAULT_TICK_DELAY, DEFAULT_SLOPE_FIND_DISTANCE, DEFAULT_DROP_OFF, WaterFluid.FLOW_SCALE);
    }

    public WaterMovementFlowingFluid(
        Fluid.Properties properties,
        @Nullable Supplier<? extends LiquidBlock> block,
        int tickDelay,
        int slopeFindDistance,
        int dropOff,
        double flowScale
    ) {
        super(properties, block);
        this.tickDelay = tickDelay;
        this.slopeFindDistance = slopeFindDistance;
        this.dropOff = dropOff;
        this.flowScale = flowScale;
    }

    @Override
    public int getTickDelay(LevelReader level) {
        return this.tickDelay;
    }

    @Override
    protected int getSlopeFindDistance(LevelReader level) {
        return this.slopeFindDistance;
    }

    @Override
    protected int getDropOff(LevelReader level) {
        return this.dropOff;
    }

    @Override
    public double getFlowScale(Level level) {
        return this.flowScale;
    }
}
