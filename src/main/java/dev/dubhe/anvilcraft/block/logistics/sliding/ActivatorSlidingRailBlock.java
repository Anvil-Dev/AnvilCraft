package dev.dubhe.anvilcraft.block.logistics.sliding;

import dev.anvilcraft.lib.v2.piston.IMoveableEntityBlock;
import dev.dubhe.anvilcraft.api.hammer.IHammerChangeable;
import dev.dubhe.anvilcraft.block.entity.ActivatorSlidingRailBlockEntity;
import dev.dubhe.anvilcraft.entity.SlidingBlockEntity;
import dev.dubhe.anvilcraft.init.block.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.TriState;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.piston.PistonMovingBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

public class ActivatorSlidingRailBlock extends BaseSlidingRailBlock implements IHammerChangeable, IMoveableEntityBlock {
    public static final List<Direction> SIGNAL_SOURCE_SIDES = List.of(
        Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST);
    public static final List<Direction> UPDATE_SIDES = List.of(
        Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST);
    public static final VoxelShape AABB_X = Stream.of(
        Block.box(0, 0, 0, 16, 6, 16),
        Block.box(0, 6, 11, 16, 16, 16),
        Block.box(0, 6, 0, 16, 16, 5)
    ).reduce((v1, v2) -> Shapes.join(v1, v2, BooleanOp.OR)).get();
    public static final VoxelShape AABB_Z =
        Stream.of(
            Block.box(0, 0, 0, 16, 6, 16),
            Block.box(11, 6, 0, 16, 16, 16),
            Block.box(0, 6, 0, 5, 16, 16)
        ).reduce((v1, v2) -> Shapes.join(v1, v2, BooleanOp.OR)).get();
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

    public ActivatorSlidingRailBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.getStateDefinition().any().setValue(ActivatorSlidingRailBlock.FACING, Direction.NORTH).setValue(
            ActivatorSlidingRailBlock.POWERED, false));
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection();
        if (context.getPlayer() != null && context.getPlayer().isShiftKeyDown()) {
            facing = facing.getOpposite();
        }
        return this.defaultBlockState()
            .setValue(ActivatorSlidingRailBlock.FACING, facing)
            .setValue(ActivatorSlidingRailBlock.POWERED, this.isPowered(context.getLevel(), context.getClickedPos(), facing));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ActivatorSlidingRailBlock.FACING, ActivatorSlidingRailBlock.POWERED);
    }

    protected boolean findActivatorSlidingRailSignal(Level level, BlockPos pos, Direction facing, boolean searchForward) {
        int x = pos.getX();
        int y = pos.getY();
        int z = pos.getZ();
        switch (facing.getAxis()) {
            case X -> x += searchForward ? 1 : -1;
            case Z -> z += searchForward ? 1 : -1;
            default -> throw new IllegalStateException("Unexpected value: " + facing.getAxis());
        }

        return this.isSameRailWithPower(level, new BlockPos(x, y, z), searchForward, 0, facing);
    }

    protected boolean findActivatorSlidingRailSignal(
        Level level, BlockPos pos, BlockState state, boolean searchForward, int recursionCount
    ) {
        if (recursionCount >= 8) return false;
        int x = pos.getX();
        int y = pos.getY();
        int z = pos.getZ();
        if (!state.hasProperty(ActivatorSlidingRailBlock.FACING)) return false;
        Direction facing = state.getValue(ActivatorSlidingRailBlock.FACING);
        switch (facing.getAxis()) {
            case X -> x += searchForward ? 1 : -1;
            case Z -> z += searchForward ? 1 : -1;
            default -> throw new IllegalStateException("Unexpected value: " + facing.getAxis());
        }

        return this.isSameRailWithPower(level, new BlockPos(x, y, z), searchForward, recursionCount, facing);
    }

    protected boolean isSameRailWithPower(Level level, BlockPos pos, boolean searchForward, int recursionCount, Direction facing) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof ActivatorSlidingRailBlock other)) return false;
        Direction otherFacing = state.getValue(ActivatorSlidingRailBlock.FACING);
        if (facing.getAxis() != otherFacing.getAxis()) return false;
        boolean hasSideSignal = false;
        for (Direction d : ActivatorSlidingRailBlock.SIGNAL_SOURCE_SIDES) {
            if (level.hasSignal(pos.relative(d), d)) {
                hasSideSignal = true;
                break;
            }
        }
        return hasSideSignal
               || other.findActivatorSlidingRailSignal(level, pos, state, searchForward, recursionCount + 1);
    }

    @Override
    protected boolean useShapeForLightOcclusion(BlockState state) {
        return true;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return switch (state.getValue(ActivatorSlidingRailBlock.FACING).getAxis()) {
            case X -> ActivatorSlidingRailBlock.AABB_X;
            case Z -> ActivatorSlidingRailBlock.AABB_Z;
            default -> super.getShape(state, level, pos, ctx);
        };
    }

    private static final int[] UPDATE_POS = new int[] {-1, 1};

    protected void updatePower(Level level, BlockPos pos, BlockState state) {
        boolean powered = state.getValue(ActivatorSlidingRailBlock.POWERED);
        boolean shouldPower = this.isPowered(level, pos);
        if (powered != shouldPower) {
            level.setBlockAndUpdate(pos, state.setValue(ActivatorSlidingRailBlock.POWERED, shouldPower));
            this.updateAbove(level, pos);
        }
    }

    @Override
    protected void neighborChanged(
        BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean movedByPiston
    ) {
        this.updatePower(level, pos, state);
        Direction.Axis axis = state.getValue(FACING).getAxis();
        for (int step : UPDATE_POS) {
            for (int distance = 1; distance <= 8; distance++) {
                BlockPos neighbor = pos.relative(axis, step * distance);
                if (!level.hasChunkAt(neighbor)) break;
                BlockState neighborState = level.getBlockState(neighbor);
                if (!(neighborState.getBlock() instanceof ActivatorSlidingRailBlock rail)
                    || neighborState.getValue(FACING).getAxis() != axis) break;
                rail.updatePower(level, neighbor, neighborState);
            }
        }
        super.neighborChanged(state, level, pos, block, orientation, movedByPiston);
    }

    @Override
    public void onNeighborChange(BlockState state, LevelReader level, BlockPos pos, BlockPos neighbor) {
        if (!neighbor.equals(pos.above())) {
            return;
        }
        BlockState moving = level.getBlockState(neighbor);
        if (!moving.is(Blocks.MOVING_PISTON)) {
            return;
        }
        Direction dir = moving.getValue(BlockStateProperties.FACING);
        if (dir.getAxis() == Direction.Axis.Y
            || level.getBlockEntity(pos.above(), BlockEntityType.PISTON).map(PistonMovingBlockEntity::isSourcePiston).orElse(true)
        ) {
            ISlidingRail.MOVING_PISTON_MAP.remove(pos);
            return;
        }
        PistonPushInfo ppi = new PistonPushInfo(neighbor, dir);
        if (ISlidingRail.MOVING_PISTON_MAP.containsKey(pos)) {
            ISlidingRail.MOVING_PISTON_MAP.get(pos).fromPos = neighbor;
        } else ISlidingRail.MOVING_PISTON_MAP.put(pos, ppi);

        if (level instanceof Level world) {
            this.updatePower(world, pos, state);
            Optional<ActivatorSlidingRailBlockEntity> beOp = world.getBlockEntity(pos, ModBlockEntities.ACTIVATOR_SLIDING_RAIL.get());
            if (
                state.getValue(ActivatorSlidingRailBlock.POWERED)
                    && !beOp.map(ActivatorSlidingRailBlockEntity::shouldPower).orElse(false)
                    && !world.getBlockTicks().hasScheduledTick(pos, this)
                    && !ISlidingRail.MOVING_PISTON_MAP.containsKey(neighbor)
                    && level.getBlockState(pos).getBlock().equals(Blocks.MOVING_PISTON)
                    && !level.getBlockEntity(pos.above(), BlockEntityType.PISTON).map(PistonMovingBlockEntity::isSourcePiston).orElse(true)
            ) {
                beOp.ifPresent(ActivatorSlidingRailBlockEntity::startPulse);
                world.scheduleTick(pos, this, 3);
                this.updateAbove(world, pos);
                return;
            }
        }
        super.onNeighborChange(state, level, pos, neighbor);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        Optional<ActivatorSlidingRailBlockEntity> beOp = level.getBlockEntity(pos, ModBlockEntities.ACTIVATOR_SLIDING_RAIL.get());
        TriState shouldPower = beOp.map(ActivatorSlidingRailBlockEntity::getShouldPower).orElse(TriState.DEFAULT);
        switch (shouldPower) {
            case TRUE -> {
                beOp.ifPresent(ActivatorSlidingRailBlockEntity::stopPulse);
                level.scheduleTick(pos, this, 5);
                this.updateAbove(level, pos);
                return;
            }
            case FALSE -> {
                beOp.ifPresent(ActivatorSlidingRailBlockEntity::backToDefault);
                if (!state.getValue(ActivatorSlidingRailBlock.POWERED)) return;
                BlockPos fromPos = pos.above();
                if (level.isEmptyBlock(fromPos)) return;
                PistonPushInfo ppi = new PistonPushInfo(fromPos, state.getValue(ActivatorSlidingRailBlock.FACING));
                ppi.extending = true;
                ISlidingRail.MOVING_PISTON_MAP.put(pos, ppi);
            }
            case DEFAULT -> {
            }
            default -> throw new IllegalStateException("Unexpected value: " + shouldPower);
        }
        super.tick(state, level, pos, random);
    }

    private boolean isPowered(Level level, BlockPos pos, Direction facing) {
        for (Direction side : ActivatorSlidingRailBlock.SIGNAL_SOURCE_SIDES) {
            if (level.getSignal(pos.relative(side), side) > 0) return true;
        }
        return this.findActivatorSlidingRailSignal(level, pos, facing, true)
               || this.findActivatorSlidingRailSignal(level, pos, facing, false);
    }

    private boolean isPowered(Level level, BlockPos pos) {
        for (Direction side : ActivatorSlidingRailBlock.SIGNAL_SOURCE_SIDES) {
            if (level.getSignal(pos.relative(side), side) > 0) return true;
        }
        BlockState state = level.getBlockState(pos);
        return this.findActivatorSlidingRailSignal(level, pos, state, true, 0)
               || this.findActivatorSlidingRailSignal(level, pos, state, false, 0);
    }

    @Override
    protected boolean isSignalSource(BlockState state) {
        return true;
    }

    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        if (!state.getValue(ActivatorSlidingRailBlock.POWERED)) return 0;
        if (
            !level.getBlockEntity(pos, ModBlockEntities.ACTIVATOR_SLIDING_RAIL.get())
            .map(ActivatorSlidingRailBlockEntity::shouldPower)
            .orElse(false)
        ) {
            return 0;
        }
        return direction == Direction.DOWN ? 15 : 0;
    }

    @Override
    protected int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return this.getSignal(state, level, pos, direction);
    }

    @Override
    public boolean change(Player player, BlockPos blockPos, Level level, ItemStack anvilHammer) {
        BlockState bs = level.getBlockState(blockPos);
        level.setBlockAndUpdate(blockPos, bs.cycle(ActivatorSlidingRailBlock.FACING));
        return true;
    }

    @Override
    public @Nullable Property<?> getChangeableProperty(BlockState blockState) {
        return ActivatorSlidingRailBlock.FACING;
    }

    @Override
    public void onSlidingAbove(Level level, BlockPos pos, BlockState state, SlidingBlockEntity entity) {
        if (entity.getStartPos().equals(pos.above()) && entity.tickCount <= 2) {
            return;
        }
        level.setBlockAndUpdate(pos, state.setValue(ActivatorSlidingRailBlock.FACING, entity.getMoveDirection()));
        if (!state.getValue(ActivatorSlidingRailBlock.POWERED)) return;
        level.getBlockEntity(pos, ModBlockEntities.ACTIVATOR_SLIDING_RAIL.get()).ifPresent(ActivatorSlidingRailBlockEntity::startPulse);
        ISlidingRail.stopSlidingBlock(entity);
        if (level.getBlockTicks().hasScheduledTick(pos, this)) return;
        level.scheduleTick(pos, this, 3);
    }

    private void updateAbove(Level level, BlockPos pos) {
        BlockPos abovePos = pos.above();
        BlockState aboveState = level.getBlockState(abovePos);
        aboveState.onNeighborChange(level, abovePos, pos);
        level.neighborChanged(aboveState, abovePos, this, Orientation.random(level.getRandom()), false);
        if (!aboveState.isRedstoneConductor(level, abovePos)) return;
        for (Direction dir : ActivatorSlidingRailBlock.UPDATE_SIDES) {
            BlockPos neighborPos = abovePos.relative(dir);
            BlockState neighborState = level.getBlockState(neighborPos);
            level.neighborChanged(neighborState, neighborPos, aboveState.getBlock(), Orientation.random(level.getRandom()), false);
        }
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return ModBlockEntities.ACTIVATOR_SLIDING_RAIL.create(pos, state);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(ActivatorSlidingRailBlock.FACING, rotation.rotate(state.getValue(ActivatorSlidingRailBlock.FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(ActivatorSlidingRailBlock.FACING, mirror.mirror(state.getValue(ActivatorSlidingRailBlock.FACING)));
    }
}
