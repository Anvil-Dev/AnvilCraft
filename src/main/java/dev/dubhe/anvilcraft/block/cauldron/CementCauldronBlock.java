package dev.dubhe.anvilcraft.block.cauldron;

import dev.dubhe.anvilcraft.api.hammer.IHammerRemovable;
import dev.dubhe.anvilcraft.block.state.Color;
import dev.dubhe.anvilcraft.util.ModInteractionMap;
import lombok.Getter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

@Getter
public class CementCauldronBlock extends BaseCauldronBlock implements IHammerRemovable {

    private final Color color;

    public CementCauldronBlock(Properties properties, Color color) {
        super(properties, ModInteractionMap.CEMENT);
        this.color = color;
    }

    @Override
    protected double getContentHeight(BlockState state) {
        return 0.9375;
    }

    @Override
    public boolean isFull(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
        return 3;
    }
}
