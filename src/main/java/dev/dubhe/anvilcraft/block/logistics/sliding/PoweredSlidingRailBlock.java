package dev.dubhe.anvilcraft.block.logistics.sliding;

import dev.dubhe.anvilcraft.api.hammer.IHammerChangeable;
import dev.dubhe.anvilcraft.entity.MagnetizedNodeEntity;
import dev.dubhe.anvilcraft.entity.SlidingBlockEntity;
import dev.dubhe.anvilcraft.init.block.ModBlockTags;
import dev.dubhe.anvilcraft.util.PistonMoveGuard;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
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
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.stream.Stream;

public class PoweredSlidingRailBlock extends BaseSlidingRailBlock implements IHammerChangeable {
    public static final List<Direction> SIGNAL_SOURCE_SIDES = List.of(
        Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST);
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
    private static final int[] UPDATE_POS = {-1, 1};
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

    public PoweredSlidingRailBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.getStateDefinition().any().setValue(PoweredSlidingRailBlock.FACING, Direction.NORTH).setValue(
            PoweredSlidingRailBlock.POWERED, false));
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection();
        if (context.getPlayer() != null && context.getPlayer().isShiftKeyDown()) {
            facing = facing.getOpposite();
        }
        return this.defaultBlockState()
            .setValue(PoweredSlidingRailBlock.FACING, facing)
            .setValue(PoweredSlidingRailBlock.POWERED, this.isPowered(context.getLevel(), context.getClickedPos(), facing));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PoweredSlidingRailBlock.FACING, PoweredSlidingRailBlock.POWERED);
    }

    protected boolean findPoweredSlidingRailSignal(Level level, BlockPos pos, Direction facing, boolean searchForward) {
        int x = pos.getX();
        int y = pos.getY();
        int z = pos.getZ();
        switch (facing) {
            case NORTH -> z -= searchForward ? 1 : -1;
            case SOUTH -> z += searchForward ? 1 : -1;
            case EAST -> x += searchForward ? 1 : -1;
            case WEST -> x -= searchForward ? 1 : -1;
            default -> {
            }
        }

        return this.isSameRailWithPower(level, new BlockPos(x, y, z), searchForward, 0, facing);
    }

    protected boolean findPoweredSlidingRailSignal(Level level, BlockPos pos, BlockState state, boolean searchForward, int searchDepth) {
        if (searchDepth >= 8) return false;
        int x = pos.getX();
        int y = pos.getY();
        int z = pos.getZ();
        if (!state.hasProperty(PoweredSlidingRailBlock.FACING)) return false;
        Direction facing = state.getValue(PoweredSlidingRailBlock.FACING);
        switch (facing) {
            case NORTH -> z -= searchForward ? 1 : -1;
            case SOUTH -> z += searchForward ? 1 : -1;
            case EAST -> x += searchForward ? 1 : -1;
            case WEST -> x -= searchForward ? 1 : -1;
            default -> {
            }
        }

        return this.isSameRailWithPower(level, new BlockPos(x, y, z), searchForward, searchDepth, facing);
    }

    protected boolean isSameRailWithPower(Level level, BlockPos pos, boolean searchForward, int recursionCount, Direction facing) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof PoweredSlidingRailBlock other)) return false;
        Direction otherFacing = state.getValue(PoweredSlidingRailBlock.FACING);
        if (facing != otherFacing) return false;
        boolean hasSideSignal = false;
        for (Direction d : PoweredSlidingRailBlock.SIGNAL_SOURCE_SIDES) {
            if (level.hasSignal(pos.relative(d), d)) {
                hasSideSignal = true;
                break;
            }
        }
        return hasSideSignal
               || other.findPoweredSlidingRailSignal(level, pos, state, searchForward, recursionCount + 1);
    }

    @Override
    protected boolean useShapeForLightOcclusion(BlockState state) {
        return true;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return switch (state.getValue(PoweredSlidingRailBlock.FACING).getAxis()) {
            case X -> PoweredSlidingRailBlock.AABB_X;
            case Z -> PoweredSlidingRailBlock.AABB_Z;
            default -> super.getShape(state, level, pos, ctx);
        };
    }

    @Override
    public void onNeighborChange(BlockState state, LevelReader level, BlockPos pos, BlockPos neighbor) {
        if (!state.getValue(PoweredSlidingRailBlock.POWERED)) return;
        super.onNeighborChange(state, level, pos, neighbor);
    }

    protected boolean updatePower(Level level, BlockPos pos, BlockState state) {
        boolean powered = state.getValue(PoweredSlidingRailBlock.POWERED);
        boolean shouldPower = this.isPowered(level, pos);
        if (powered != shouldPower) {
            powered = shouldPower;
            level.setBlockAndUpdate(pos, state.setValue(PoweredSlidingRailBlock.POWERED, shouldPower));
        }
        return powered;
    }

    @Override
    public boolean getWeakChanges(BlockState state, LevelReader level, BlockPos pos) {
        return true;
    }

    @Override
    protected void neighborChanged(
        BlockState state,
        Level level,
        BlockPos pos,
        Block block,
        @Nullable Orientation orientation,
        boolean movedByPiston
    ) {
        if (!this.updateRail(level, pos, state) || level.isClientSide()) return;
        Direction.Axis axis = state.getValue(FACING).getAxis();
        for (int step : UPDATE_POS) {
            BlockPos neighbor = pos.relative(axis, step);
            while (level.hasChunkAt(neighbor)) {
                BlockState neighborState = level.getBlockState(neighbor);
                if (!(neighborState.getBlock() instanceof PoweredSlidingRailBlock rail)
                    || neighborState.getValue(FACING).getAxis() != axis) break;
                if (!rail.updateRail(level, neighbor, neighborState)) break;
                neighbor = neighbor.relative(axis, step);
            }
        }
    }

    private boolean updateRail(Level level, BlockPos pos, BlockState state) {
        boolean wasPowered = state.getValue(PoweredSlidingRailBlock.POWERED);
        boolean powered = this.updatePower(level, pos, state);

        if (!wasPowered && powered) {
            Direction facing = state.getValue(PoweredSlidingRailBlock.FACING);
            BlockPos behindPos = pos.relative(facing.getOpposite());
            BlockState behindState = level.getBlockState(behindPos);
            if (behindState.is(ModBlockTags.SLIDING_RAIL_STOP_LIKE)) {
                BlockPos aboveStopPos = behindPos.above();
                if (!level.isEmptyBlock(aboveStopPos)) {
                    BlockState aboveStopState = level.getBlockState(aboveStopPos);
                    if (PistonBaseBlock.isPushable(aboveStopState, level, aboveStopPos, null, true, null)) {
                        try (PistonMoveGuard.Scope ignored = level.isClientSide() ? null : PistonMoveGuard.begin(level)) {
                            SlidingRailStopBlock.moveBlocksAbove(level, behindPos, facing);
                        }
                    }
                }
            }
        }

        BlockPos above = pos.above();
        if (powered && !level.isEmptyBlock(above)) {
            PistonPushInfo ppi = new PistonPushInfo(above, state.getValue(PoweredSlidingRailBlock.FACING));
            ppi.extending = true;
            if (ISlidingRail.MOVING_PISTON_MAP.containsKey(pos)) {
                PistonPushInfo info = ISlidingRail.MOVING_PISTON_MAP.get(pos);
                info.fromPos = above;
                info.direction = state.getValue(PoweredSlidingRailBlock.FACING);
                info.extending = true;
                info.isSourcePiston = false;
            } else ISlidingRail.MOVING_PISTON_MAP.put(pos, ppi);
        }
        if (level.isClientSide()) return powered;
        if (!powered) return false;
        if (!ISlidingRail.MOVING_PISTON_MAP.containsKey(pos)) return true;
        BlockPos checkPos = ISlidingRail.MOVING_PISTON_MAP.get(pos) instanceof PistonPushInfo info ? info.fromPos : above;
        BlockState blockState = level.getBlockState(checkPos);
        if (blockState.is(Blocks.MOVING_PISTON) || blockState.isAir()) return true;
        level.scheduleTick(pos, this, 2);
        return true;
    }

    private boolean isPowered(Level level, BlockPos pos, Direction facing) {
        for (Direction side : PoweredSlidingRailBlock.SIGNAL_SOURCE_SIDES) {
            if (level.getSignal(pos.relative(side), side) > 0) return true;
        }
        return this.findPoweredSlidingRailSignal(level, pos, facing, true)
               || this.findPoweredSlidingRailSignal(level, pos, facing, false);
    }

    private boolean isPowered(Level level, BlockPos pos) {
        for (Direction side : PoweredSlidingRailBlock.SIGNAL_SOURCE_SIDES) {
            if (level.getSignal(pos.relative(side), side) > 0) return true;
        }
        BlockState state = level.getBlockState(pos);
        return this.findPoweredSlidingRailSignal(level, pos, state, true, 0)
               || this.findPoweredSlidingRailSignal(level, pos, state, false, 0);
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        boolean magnetizedNodeExist = !level.getEntitiesOfClass(MagnetizedNodeEntity.class, new AABB(pos)).isEmpty();
        if (entity.getType() == EntityTypes.ITEM && magnetizedNodeExist) return;
        if (entity.getType() != EntityTypes.ITEM && !(entity instanceof LivingEntity)) return;
        boolean isSneakPlayer = entity instanceof Player player && player.isShiftKeyDown();
        if (!state.getValue(PoweredSlidingRailBlock.POWERED)) {
            if (!isSneakPlayer) {
                Vec3 blockPos = Vec3.atCenterOf(pos);
                Vec3 entityPos = entity.position();
                Vector3f acceleration = blockPos.toVector3f()
                    .sub(entityPos.toVector3f())
                    .mul(0.15F)
                    .div(0.98F)
                    .mul(new Vector3f(1, 0, 1));
                entity.setDeltaMovement(entity.getDeltaMovement().multiply(0.8F, 0.8F, 0.8F).add(new Vec3(acceleration)));
            }
        } else {
            if (!isSneakPlayer) {
                entity.setDeltaMovement(Vec3.ZERO.relative(state.getValue(PoweredSlidingRailBlock.FACING), 0.35));
            }
        }
    }

    @Override
    public boolean change(Player player, BlockPos blockPos, Level level, ItemStack anvilHammer) {
        BlockState bs = level.getBlockState(blockPos);
        level.setBlockAndUpdate(blockPos, bs.cycle(PoweredSlidingRailBlock.FACING));
        return true;
    }

    @Override
    public @Nullable Property<?> getChangeableProperty(BlockState blockState) {
        return PoweredSlidingRailBlock.FACING;
    }

    @Override
    public void onSlidingAbove(Level level, BlockPos pos, BlockState state, SlidingBlockEntity entity) {
        if (!state.getValue(PoweredSlidingRailBlock.POWERED)) {
            ISlidingRail.stopSlidingBlock(entity);
            return;
        }
        Vec3 entityPos = entity.position();
        Direction facing = state.getValue(PoweredSlidingRailBlock.FACING);
        Direction.Axis horizontalAnother = facing.getClockWise().getAxis();
        double single = entityPos.get(horizontalAnother);
        double should = Math.ceil(single) - 0.5;
        if (Math.abs(should - single) > 0.25) return;
        entity.setMoveDirection(facing);
    }

    @Override
    public boolean canMoveBlockToTop(LevelReader level, BlockPos pos, BlockState state, BlockState top, Direction side) {
        return state.getValue(PoweredSlidingRailBlock.POWERED) && state.getValue(PoweredSlidingRailBlock.FACING) == side.getOpposite();
    }

    @Override
    public boolean canMoveSlidingToTop(LevelReader level, BlockPos pos, BlockState state, Direction side) {
        return state.getValue(PoweredSlidingRailBlock.POWERED) && state.getValue(PoweredSlidingRailBlock.FACING) == side.getOpposite();
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(PoweredSlidingRailBlock.FACING, rotation.rotate(state.getValue(PoweredSlidingRailBlock.FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(PoweredSlidingRailBlock.FACING, mirror.mirror(state.getValue(PoweredSlidingRailBlock.FACING)));
    }
}
