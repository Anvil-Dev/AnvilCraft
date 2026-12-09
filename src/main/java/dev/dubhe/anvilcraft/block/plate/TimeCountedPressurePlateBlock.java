package dev.dubhe.anvilcraft.block.plate;

import dev.dubhe.anvilcraft.block.entity.plate.TimeCountedPressurePlateBlockEntity;
import dev.dubhe.anvilcraft.init.block.ModBlockEntities;
import dev.dubhe.anvilcraft.util.registrater.PropertiesProviderUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import org.jspecify.annotations.Nullable;

import java.util.Optional;

public class TimeCountedPressurePlateBlock extends PressurePlateBlock implements EntityBlock {
    public final int needTick;
    public static final IntegerProperty POWER = BlockStateProperties.POWER;

    public TimeCountedPressurePlateBlock(BlockSetType type, Properties properties, int needTick) {
        super(type, properties);
        this.needTick = needTick;
        this.registerDefaultState(
            this.stateDefinition.any()
                .setValue(TimeCountedPressurePlateBlock.POWER, 0)
                .setValue(BlockStateProperties.POWERED, false)
        );
    }

    @Override
    public Optional<ResourceKey<BlockSoundSet>> getSounds(BlockState state, LevelReader level, BlockPos pos, @Nullable Entity entity) {
        return PropertiesProviderUtil.metalSound(this.blockSoundSet);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(TimeCountedPressurePlateBlock.POWER);
    }

    @Override
    protected int getSignalStrength(Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof TimeCountedPressurePlateBlockEntity blockEntity ? blockEntity.getSignalStrength() : 0;
    }

    @Override
    protected int getSignalForState(BlockState state) {
        return state.getValue(TimeCountedPressurePlateBlock.POWER);
    }

    @Override
    protected BlockState setSignalForState(BlockState state, int signal) {
        return state.setValue(TimeCountedPressurePlateBlock.POWER, Math.clamp(signal, 0, 15))
            .setValue(BlockStateProperties.POWERED, signal > 0);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TimeCountedPressurePlateBlockEntity(pos, state, this.needTick);
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) return null;
        if (!(type == ModBlockEntities.TIME_COUNTED_PRESSURE_PLATE.get())) return null;
        return (level1, pos, state1, be) -> ((TimeCountedPressurePlateBlockEntity) be).tick(level1, pos);
    }

    protected int getPressedTime() {
        return 1;
    }
}
