package dev.dubhe.anvilcraft.block;

import dev.dubhe.anvilcraft.api.hammer.IHammerRemovable;
import lombok.Getter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.GrindstoneBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReferenceArray;
import java.util.function.UnaryOperator;

/**
 * 可附着在任意方块表面的无衰减红石导线。
 *
 * <p>四个方向属性描述的是附着面内的局部方向，而不是固定的世界水平面方向。相邻导线通过几何端点组成网络，只有断口才会与外部红石元件交换信号。</p>
 */
public class RedstoneWireBlock extends Block implements IHammerRemovable {
    /** 附着面内四个局部方向的连接外观。 */
    public static final EnumProperty<ConnectionType> NORTH = EnumProperty.create("north", ConnectionType.class);
    public static final EnumProperty<ConnectionType> EAST = EnumProperty.create("east", ConnectionType.class);
    public static final EnumProperty<ConnectionType> SOUTH = EnumProperty.create("south", ConnectionType.class);
    public static final EnumProperty<ConnectionType> WEST = EnumProperty.create("west", ConnectionType.class);
    public static final List<EnumProperty<ConnectionType>> CONNECTION_PROPERTIES = List.of(
        RedstoneWireBlock.NORTH,
        RedstoneWireBlock.EAST,
        RedstoneWireBlock.SOUTH,
        RedstoneWireBlock.WEST
    );
    /** 从导线位置指向其支撑方块的方向。 */
    public static final EnumProperty<Direction> ATTACHMENT = EnumProperty.create("attachment", Direction.class);
    /** 是否在中心绘制接线点。 */
    public static final BooleanProperty DOT = BooleanProperty.create("dot");

    private static final Map<Direction, VoxelShape> DOT_SHAPES = new EnumMap<>(Direction.class);
    private static final Map<Direction, List<VoxelShape>> SIDE_SHAPES = new EnumMap<>(Direction.class);
    private static final Map<Direction, List<VoxelShape>> CORNER_SHAPES = new EnumMap<>(Direction.class);
    private static final Map<Direction, List<VoxelShape>> CORNER_SP_SHAPES = new EnumMap<>(Direction.class);
    private static final Map<Direction, List<VoxelShape>> CORNER_WRAP_SHAPES = new EnumMap<>(Direction.class);
    private static final Map<Direction, List<VoxelShape>> UP_SHAPES = new EnumMap<>(Direction.class);
    private static final Map<Direction, List<VoxelShape>> SUPPORT_SHAPES = new EnumMap<>(Direction.class);
    private static final Map<BlockState, Integer> SUPPORT_CACHE = new ConcurrentHashMap<>();

    /** 连接类型数量；{@code values()} 每次调用都会克隆数组，键计算在热路径上只读这个常量。 */
    private static final int CONNECTION_TYPE_COUNT = ConnectionType.values().length;
    /** 影响形状的状态组合数：附着面 x 四个方向的连接类型 x 中心接点。 */
    private static final int SHAPE_STATE_COUNT =
        Direction.values().length * RedstoneWireBlock.CONNECTION_TYPE_COUNT * RedstoneWireBlock.CONNECTION_TYPE_COUNT
        * RedstoneWireBlock.CONNECTION_TYPE_COUNT * RedstoneWireBlock.CONNECTION_TYPE_COUNT * 2;
    /**
     * 按状态索引缓存合并后的形状。
     *
     * <p>形状只由方块状态决定，但带实体上下文的碰撞查询会绕过原版的 per-state 缓存，
     * 每次都重新调用 {@code getShape}；如果在这里现算 {@link Shapes#or}，导线附近每个实体
     * 每 tick 都会产生大量形状合并与分配。实际只会用到部分组合，因此惰性填充。</p>
     */
    private static final AtomicReferenceArray<@Nullable VoxelShape> SHAPE_CACHE =
        new AtomicReferenceArray<>(RedstoneWireBlock.SHAPE_STATE_COUNT);

    static {
        // 碰撞/选取形状只由附着方向和连接类型决定，预计算可避免每次光线检测都重复坐标变换与形状合并。
        for (Direction attachment : Direction.values()) {
            Direction north = RedstoneWireBlock.getLocalDirection(attachment, 0);
            // 检查中心 2×2 像素，或导线宽度内任意一组相对边的 1 像素支撑带。
            RedstoneWireBlock.SUPPORT_SHAPES.put(attachment, List.of(
                RedstoneWireBlock.transformedBox(attachment, north, 7, 0, 7, 9, 16, 9),
                Shapes.or(
                    RedstoneWireBlock.transformedBox(attachment, north, 5, 0, 0, 11, 16, 1),
                    RedstoneWireBlock.transformedBox(attachment, north, 5, 0, 15, 11, 16, 16)
                ),
                Shapes.or(
                    RedstoneWireBlock.transformedBox(attachment, north, 0, 0, 5, 1, 16, 11),
                    RedstoneWireBlock.transformedBox(attachment, north, 15, 0, 5, 16, 16, 11)
                )
            ));
            RedstoneWireBlock.DOT_SHAPES.put(
                attachment,
                Shapes.or(
                    RedstoneWireBlock.transformedBox(attachment, north, 4, -0.5, 4, 12, 1.5, 12),
                    RedstoneWireBlock.transformedBox(attachment, north, 5, 1.5, 5, 11, 2.5, 11)
                )
            );
            List<VoxelShape> sides = new ArrayList<>(4);
            List<VoxelShape> corners = new ArrayList<>(4);
            List<VoxelShape> specialCorners = new ArrayList<>(4);
            List<VoxelShape> wrappedCorners = new ArrayList<>(4);
            List<VoxelShape> ups = new ArrayList<>(4);
            for (int index = 0; index < 4; index++) {
                Direction tangent = RedstoneWireBlock.getLocalDirection(attachment, index);
                VoxelShape base = RedstoneWireBlock.transformedBox(attachment, tangent, 5, 0, 0, 11, 1, 8);
                VoxelShape side = Shapes.or(base, RedstoneWireBlock.transformedBox(attachment, tangent, 6, 1, 0, 10, 2, 8));
                sides.add(side);
                corners.add(attachment.getAxis().isHorizontal() ? Shapes.or(
                    RedstoneWireBlock.transformedBox(attachment, tangent, 5, 0, -1, 11, 1, 8),
                    RedstoneWireBlock.transformedBox(attachment, tangent, 6, 0, -2, 10, 2, 8)
                ) : Shapes.empty());
                VoxelShape specialCorner = Shapes.or(
                    base, RedstoneWireBlock.transformedBox(attachment, tangent, 6, 0.01, -1, 10, 2, 8)
                );
                specialCorners.add(specialCorner);
                wrappedCorners.add(Shapes.or(specialCorner,
                    RedstoneWireBlock.transformedBox(attachment, tangent, 6, -1, -1, 10, 0.01, 0)));
                ups.add(Shapes.or(
                    side,
                    RedstoneWireBlock.transformedBox(attachment, tangent, 5, 1, -0.1, 11, 17, 1),
                    RedstoneWireBlock.transformedBox(attachment, tangent, 6, 2, 0, 10, 18, 2)
                ));
            }
            RedstoneWireBlock.SIDE_SHAPES.put(attachment, List.copyOf(sides));
            RedstoneWireBlock.CORNER_SHAPES.put(attachment, List.copyOf(corners));
            RedstoneWireBlock.CORNER_SP_SHAPES.put(attachment, List.copyOf(specialCorners));
            RedstoneWireBlock.CORNER_WRAP_SHAPES.put(attachment, List.copyOf(wrappedCorners));
            RedstoneWireBlock.UP_SHAPES.put(attachment, List.copyOf(ups));
        }
    }

    public RedstoneWireBlock(Properties properties) {
        super(properties);
        // 默认保留一条南北向直线，使孤立导线刚放下时也有可见且可重新定向的形状。
        this.registerDefaultState(this.stateDefinition.any()
            .setValue(RedstoneWireBlock.NORTH, ConnectionType.SIDE)
            .setValue(RedstoneWireBlock.EAST, ConnectionType.NONE)
            .setValue(RedstoneWireBlock.SOUTH, ConnectionType.SIDE)
            .setValue(RedstoneWireBlock.WEST, ConnectionType.NONE)
            .setValue(RedstoneWireBlock.ATTACHMENT, Direction.DOWN)
            .setValue(RedstoneWireBlock.DOT, false));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction attachment = context.getClickedFace().getOpposite();
        BlockState state = RedstoneWireBlock.emptyState(this.defaultBlockState().setValue(RedstoneWireBlock.ATTACHMENT, attachment));
        Direction preferred = RedstoneWireBlock.getLocalDirection(attachment, 0);
        // 用玩家视线在附着面上的主要方向决定孤立导线朝向，避免墙面导线总沿固定世界轴放置。
        for (Direction direction : context.getNearestLookingDirections()) {
            if (direction.getAxis() != attachment.getAxis()) {
                preferred = direction;
                break;
            }
        }
        int index = RedstoneWireBlock.getLocalIndex(attachment, preferred);
        // 先生成一条直线，再让 connectionState 根据真实邻居扩展为拐角、分叉或爬升形态。
        state = state.setValue(RedstoneWireBlock.CONNECTION_PROPERTIES.get(index), ConnectionType.SIDE)
            .setValue(RedstoneWireBlock.CONNECTION_PROPERTIES.get((index + 2) % 4), ConnectionType.SIDE);
        return this.connectionState(context.getLevel(), context.getClickedPos(), state);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction attachment = state.getValue(RedstoneWireBlock.ATTACHMENT);
        BlockPos supportPos = pos.relative(attachment);
        BlockState support = level.getBlockState(supportPos);
        if (support.isFaceSturdy(level, supportPos, attachment.getOpposite())
            || attachment == Direction.DOWN && support.is(Blocks.HOPPER)) {
            return true;
        }
        if (support.is(Blocks.GRINDSTONE)) {
            // 支脚所在面随砂轮的安装方式旋转，不能固定为世界坐标的底面。
            Direction awayFromFeet = switch (support.getValue(GrindstoneBlock.FACE)) {
                case FLOOR -> Direction.UP;
                case CEILING -> Direction.DOWN;
                case WALL -> support.getValue(GrindstoneBlock.FACING);
            };
            if (attachment == awayFromFeet) {
                return true;
            }
        }
        if (support.getBlock().hasDynamicShape()) {
            return RedstoneWireBlock.hasPartialSupport(support.getBlockSupportShape(level, supportPos), attachment);
        }
        Integer mask = RedstoneWireBlock.SUPPORT_CACHE.get(support);
        if (mask == null) {
            VoxelShape shape = support.getBlockSupportShape(level, supportPos);
            mask = 0;
            for (Direction direction : Direction.values()) {
                if (RedstoneWireBlock.hasPartialSupport(shape, direction)) {
                    mask |= 1 << direction.ordinal();
                }
            }
            // 静态形状只由方块状态决定；按六面缓存，邻居更新时无需重复做形状布尔运算。
            RedstoneWireBlock.SUPPORT_CACHE.putIfAbsent(support, mask);
        }
        return (mask & 1 << attachment.ordinal()) != 0;
    }

    private static boolean hasPartialSupport(VoxelShape shape, Direction attachment) {
        VoxelShape face = shape.getFaceShape(attachment.getOpposite());
        for (VoxelShape required : RedstoneWireBlock.SUPPORT_SHAPES.get(attachment)) {
            if (!Shapes.joinIsNotEmpty(face, required, BooleanOp.ONLY_SECOND)) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        int key = RedstoneWireBlock.shapeKey(state);
        VoxelShape cached = RedstoneWireBlock.SHAPE_CACHE.get(key);
        if (cached != null) {
            return cached;
        }
        VoxelShape shape = RedstoneWireBlock.buildShape(state);
        // 同一状态在多线程下算出的形状等价，先写入者胜出即可，不需要额外同步。
        RedstoneWireBlock.SHAPE_CACHE.compareAndSet(key, null, shape);
        return shape;
    }

    /** 把影响形状的状态属性压成缓存下标。 */
    private static int shapeKey(BlockState state) {
        int key = state.getValue(RedstoneWireBlock.ATTACHMENT).ordinal();
        for (int index = 0; index < 4; index++) {
            var side = state.getValue(RedstoneWireBlock.CONNECTION_PROPERTIES.get(index));
            key = key * RedstoneWireBlock.CONNECTION_TYPE_COUNT
                  + (side == ConnectionType.CORNER_PINNED ? ConnectionType.CORNER_SP : side).ordinal();
        }
        return key * 2 + (state.getValue(RedstoneWireBlock.DOT) ? 1 : 0);
    }

    private static VoxelShape buildShape(BlockState state) {
        Direction attachment = state.getValue(RedstoneWireBlock.ATTACHMENT);
        VoxelShape shape = state.getValue(RedstoneWireBlock.DOT) ? RedstoneWireBlock.DOT_SHAPES.get(attachment) : Shapes.empty();
        for (int index = 0; index < 4; index++) {
            ConnectionType side = state.getValue(RedstoneWireBlock.CONNECTION_PROPERTIES.get(index));
            VoxelShape segment = switch (side) {
                case NONE -> Shapes.empty();
                case SIDE -> RedstoneWireBlock.SIDE_SHAPES.get(attachment).get(index);
                case CORNER -> RedstoneWireBlock.CORNER_SHAPES.get(attachment).get(index);
                case CORNER_SP, CORNER_PINNED -> RedstoneWireBlock.CORNER_SP_SHAPES.get(attachment).get(index);
                case CORNER_WRAP -> RedstoneWireBlock.CORNER_WRAP_SHAPES.get(attachment).get(index);
                case UP -> RedstoneWireBlock.UP_SHAPES.get(attachment).get(index);
            };
            shape = Shapes.or(shape, segment);
        }
        return shape;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (!oldState.is(this)) {
            // 外观状态的内部改写不改变网络成员，只有真正新增导线时才使拓扑缓存失效。
            RedstoneWireNetworkManager.topologyChanged(level, pos);
            RedstoneWireBlock.notifyCornerTargets(level, pos, state);
        }
    }

    @Override
    protected void affectNeighborsAfterRemoval(
        BlockState state,
        ServerLevel level,
        BlockPos pos,
        boolean movedByPiston
    ) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        // 先完成方块替换再重建，连接搜索才能看到移除后的真实世界状态。
        RedstoneWireNetworkManager.wireRemoved(level, pos);
        RedstoneWireNetworkManager.topologyChanged(level, pos);
        RedstoneWireBlock.notifyCornerTargets(level, pos, state);
    }

    static void notifyCornerTargets(Level level, BlockPos pos, BlockState state) {
        if (level.isClientSide()) {
            return;
        }
        Direction attachment = state.getValue(RedstoneWireBlock.ATTACHMENT);
        BlockPos supportPos = pos.relative(attachment);
        for (int index = 0; index < 4; index++) {
            Direction tangent = RedstoneWireBlock.getLocalDirection(attachment, index);
            BlockPos targetPos = supportPos.relative(tangent);
            BlockState target = level.getBlockState(targetPos);
            if (target.is(Blocks.REDSTONE_WIRE) && tangent == Direction.UP) {
                Direction direction = attachment.getOpposite();
                BlockPos neighborPos = targetPos.relative(direction);
                level.neighborShapeChanged(
                    direction, targetPos, neighborPos, level.getBlockState(neighborPos), Block.UPDATE_ALL, 0
                );
                level.neighborChanged(targetPos, state.getBlock(), null);
            } else if (state.getValue(CONNECTION_PROPERTIES.get(index)).isExtended()
                || RedstoneWireBlock.canAttachTo(level, targetPos, target, attachment)) {
                level.neighborChanged(targetPos, state.getBlock(), null);
            }
        }
    }

    /** 将元件的邻居更新传给同一支撑方块其他表面的导线。 */
    public static void neighborChangedAroundSupport(Level level, BlockPos targetPos, Block changedBlock) {
        // 每个对角位置可能对应两个支撑面，只读取一次，再匹配导线的实际附着方向。
        for (Direction first : Direction.values()) {
            for (int index = 0; index < 4; index++) {
                Direction second = RedstoneWireBlock.getLocalDirection(first, index);
                if (first.getAxis().ordinal() >= second.getAxis().ordinal()) {
                    continue;
                }
                BlockPos wirePos = targetPos.relative(first).relative(second);
                if (!level.hasChunkAt(wirePos)) {
                    continue;
                }
                BlockState wire = level.getBlockState(wirePos);
                if (!(wire.getBlock() instanceof RedstoneWireBlock)) {
                    continue;
                }
                Direction attachment = wire.getValue(RedstoneWireBlock.ATTACHMENT);
                if (attachment == first.getOpposite() || attachment == second.getOpposite()) {
                    level.neighborChanged(wirePos, changedBlock, null);
                }
            }
        }
    }

    @Override
    protected void neighborChanged(
        BlockState state,
        Level level,
        BlockPos pos,
        Block neighborBlock,
        @Nullable Orientation orientation,
        boolean movedByPiston
    ) {
        if (level.isClientSide()) {
            return;
        }
        if (!state.canSurvive(level, pos)) {
            Block.dropResources(state, level, pos);
            level.removeBlock(pos, false);
        } else {
            // Orientation 仅在实验性红石模式下携带传播方向；普通模式由管理器扫描相邻方块。
            BlockPos neighborPos = orientation == null
                ? null
                : pos.relative(orientation.getFront().getOpposite());
            RedstoneWireNetworkManager.neighborChanged(level, pos, neighborBlock, neighborPos);
        }
    }

    @Override
    protected boolean isSignalSource(BlockState state) {
        // 网络采样外部输入时临时关闭自身输出，否则上一轮功率会被重新读作输入并造成自激锁存。
        return !RedstoneWireNetworkManager.isSuppressingSignal();
    }

    @Override
    protected boolean shouldRedstoneWireConnectTo(
        BlockState state, BlockGetter level, BlockPos pos, @Nullable Direction direction
    ) {
        Direction terminalDirection;
        if (direction == null) {
            // 原版红石粉检查斜向下方的方块时不带方向；此时只暴露侧面导线的向上开放断口。
            terminalDirection = Direction.UP;
        } else if (!direction.getAxis().isHorizontal()) {
            return false;
        } else {
            terminalDirection = direction.getOpposite();
        }
        int index = RedstoneWireBlock.getLocalIndex(state.getValue(RedstoneWireBlock.ATTACHMENT), terminalDirection);
        if (index < 0 || !state.getValue(RedstoneWireBlock.CONNECTION_PROPERTIES.get(index)).isConnected()
            || direction == null && !RedstoneWireBlock.acceptsCornerTarget(level, pos, state, index)) {
            return false;
        }
        // 内部接线端只负责连通网络；仅开放端点应被外部元件视为红石接口。
        return this.isOpenTerminal(level, pos, state, index);
    }

    @Override
    protected int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        // 原版比较器通过直接信号读取侧输入。
        if (level.getBlockState(pos.relative(direction.getOpposite())).is(Blocks.COMPARATOR)) {
            return this.getSignal(state, level, pos, direction);
        }
        return 0;
    }

    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        if (RedstoneWireNetworkManager.isSuppressingSignal()) {
            // 与 isSignalSource 同时兜底，确保不同红石查询路径在采样阶段都读不到导线自身。
            return 0;
        }
        Direction outputDirection = direction.getOpposite();
        int index = RedstoneWireBlock.getLocalIndex(state.getValue(RedstoneWireBlock.ATTACHMENT), outputDirection);
        if (index < 0
            || !state.getValue(RedstoneWireBlock.CONNECTION_PROPERTIES.get(index)).isConnected()
            || !this.isOpenTerminal(level, pos, state, index)) {
            return 0;
        }
        BlockState receiver = level.getBlockState(pos.relative(outputDirection));
        int power = RedstoneWireNetworkManager.getPower(level, pos);
        if (receiver.is(Blocks.REDSTONE_WIRE)) {
            // 不把来自原版红石粉的输入再输出给红石粉，使导线整体像一个完整方块，
            // 且避免无衰减网络与粉线组成正反馈回路。
            return RedstoneWireNetworkManager.getNonDustPower(level, pos, power);
        }
        return power;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return RedstoneWireBlock.transformDirections(state, rotation::rotate);
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return RedstoneWireBlock.transformDirections(state, mirror::mirror);
    }

    private static BlockState transformDirections(BlockState state, UnaryOperator<Direction> transform) {
        Direction attachment = state.getValue(RedstoneWireBlock.ATTACHMENT);
        Direction transformedAttachment = transform.apply(attachment);
        BlockState result = state.setValue(RedstoneWireBlock.ATTACHMENT, transformedAttachment);
        // 属性名对应附着面内的局部方向，先变换世界方向，再映射到新的附着面。
        for (int index = 0; index < RedstoneWireBlock.CONNECTION_PROPERTIES.size(); index++) {
            Direction tangent = transform.apply(RedstoneWireBlock.getLocalDirection(attachment, index));
            int transformedIndex = RedstoneWireBlock.getLocalIndex(transformedAttachment, tangent);
            result = result.setValue(RedstoneWireBlock.CONNECTION_PROPERTIES.get(transformedIndex),
                state.getValue(RedstoneWireBlock.CONNECTION_PROPERTIES.get(index)));
        }
        return result;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(
            RedstoneWireBlock.NORTH,
            RedstoneWireBlock.EAST,
            RedstoneWireBlock.SOUTH,
            RedstoneWireBlock.WEST,
            RedstoneWireBlock.ATTACHMENT,
            RedstoneWireBlock.DOT
        );
    }

    private boolean isOpenTerminal(BlockGetter level, BlockPos pos, BlockState state, int index) {
        var cached = RedstoneWireNetworkManager.getConnections(level, pos);
        return (cached == null ? RedstoneWireBlock.findConnection(level, pos, state, index) : cached[index]) == null
            && !RedstoneWireBlock.isPortHidden(level, pos, index);
    }

    /** 供原版红石粉采样斜下方导线的非粉线信号，避免该特殊连接只改变外观。 */
    public static int getUpwardDustSignal(BlockGetter level, BlockPos dustPos) {
        int power = 0;
        for (Direction towardWire : Direction.Plane.HORIZONTAL) {
            BlockPos wirePos = dustPos.relative(towardWire).below();
            BlockState wireState = level.getBlockState(wirePos);
            if (!(wireState.getBlock() instanceof RedstoneWireBlock wire)) {
                continue;
            }
            Direction attachment = towardWire.getOpposite();
            if (wireState.getValue(RedstoneWireBlock.ATTACHMENT) != attachment) {
                continue;
            }
            int index = RedstoneWireBlock.getLocalIndex(attachment, Direction.UP);
            if (index < 0
                || !wireState.getValue(RedstoneWireBlock.CONNECTION_PROPERTIES.get(index)).isExtended()
                || !RedstoneWireBlock.hasCornerConnection(level, wirePos, wireState, index)
                || !wire.isOpenTerminal(level, wirePos, wireState, index)) {
                continue;
            }
            int totalPower = RedstoneWireNetworkManager.getPower(level, wirePos);
            power = Math.max(power, RedstoneWireNetworkManager.getNonDustPower(level, wirePos, totalPower));
        }
        return power;
    }

    /** 将绕过支撑方块边缘的开放端点信号提供给元件对应面的输入查询。 */
    public static int getCornerSignal(BlockGetter level, BlockPos cornerPos, Direction direction) {
        if (RedstoneWireNetworkManager.isSuppressingSignal()
            || level instanceof ServerLevel serverLevel && !RedstoneWireNetworkManager.mayHaveCornerWire(serverLevel, cornerPos)
            || level.getBlockState(cornerPos).isRedstoneConductor(level, cornerPos)) {
            return 0;
        }
        Direction attachment = direction.getOpposite();
        BlockPos targetPos = cornerPos.relative(attachment);
        BlockState target = level.getBlockState(targetPos);
        // 红石灯等方块在放置前就查询当前位置的输入，此时目标格仍可能是空气。
        if (target.getBlock() instanceof RedstoneWireBlock) {
            return 0;
        }
        boolean acceptsWrap = RedstoneWireBlock.canAttachTo(level, targetPos, target, attachment);
        int power = 0;
        for (int index = 0; index < 4; index++) {
            Direction tangent = RedstoneWireBlock.getLocalDirection(attachment, index);
            BlockPos wirePos = cornerPos.relative(tangent.getOpposite());
            int first = RedstoneWireBlock.cornerPower(level, wirePos, attachment, tangent, ConnectionType.CORNER_SP, target);
            power = Math.max(power, first);
            if (acceptsWrap) {
                // 绕过第二道边缘时，目标就是导线的支撑方块，查询方向沿原断口的切向。
                BlockPos wrappedWire = targetPos.relative(tangent.getOpposite());
                int second = RedstoneWireBlock.cornerPower(level, wrappedWire, tangent, direction, ConnectionType.CORNER_WRAP, target);
                power = Math.max(power, second);
            }
            if (power == 15) {
                break;
            }
        }
        return power;
    }

    private static int cornerPower(
        BlockGetter level, BlockPos pos, Direction attachment, Direction tangent, ConnectionType corner, BlockState target
    ) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof RedstoneWireBlock wire) || state.getValue(ATTACHMENT) != attachment) {
            return 0;
        }
        int index = RedstoneWireBlock.getLocalIndex(attachment, tangent);
        ConnectionType side = state.getValue(CONNECTION_PROPERTIES.get(index));
        boolean reachesTarget = corner == ConnectionType.CORNER_WRAP ? side == ConnectionType.CORNER_WRAP : side.isExtended();
        if (!reachesTarget || !wire.isOpenTerminal(level, pos, state, index)) {
            return 0;
        }
        int power = RedstoneWireNetworkManager.getPower(level, pos);
        return target.is(Blocks.REDSTONE_WIRE) ? RedstoneWireNetworkManager.getNonDustPower(level, pos, power) : power;
    }

    /** 根据当前世界重新计算指定导线的四向外观状态。 */
    BlockState connectionState(BlockGetter level, BlockPos pos, BlockState oldState) {
        return this.connectionState(level, pos, oldState, RedstoneWireBlock.findConnections(level, pos, oldState));
    }

    /** 使用已经求出的连接关系生成方块状态，供网络重建时避免重复搜索。 */
    BlockState connectionState(
        BlockGetter level, BlockPos pos, BlockState oldState, @Nullable Connection[] connections
    ) {
        // 从空状态开始可以清除已经断开的旧方向，同时保留附着面。
        BlockState result = RedstoneWireBlock.emptyState(this.defaultBlockState()
            .setValue(RedstoneWireBlock.ATTACHMENT, oldState.getValue(RedstoneWireBlock.ATTACHMENT)));
        int forcedTerminalMask = RedstoneWireNetworkManager.getForcedTerminalMask(level, pos);
        int hiddenTerminalMask = RedstoneWireNetworkManager.getHiddenConnectionMask(level, pos);
        int extendedMask = RedstoneWireNetworkManager.getExtendedMask(level, pos);
        int retractedMask = RedstoneWireNetworkManager.getRetractedMask(level, pos);
        for (int index = 0; index < 4; index++) {
            int bit = 1 << index;
            if ((hiddenTerminalMask & bit) != 0) {
                continue;
            }
            var connection = connections[index];
            EnumProperty<ConnectionType> property = RedstoneWireBlock.CONNECTION_PROPERTIES.get(index);
            if (connection == null && (retractedMask & bit) != 0) {
                result = result.setValue(property, ConnectionType.SIDE);
                continue;
            }
            ConnectionType side = connection != null ? connection.side() : RedstoneWireBlock.getTerminalType(
                level, pos, result, index, (forcedTerminalMask & bit) != 0, (extendedMask & bit) != 0);
            result = result.setValue(property, side);
        }

        int visibleMask = RedstoneWireBlock.connectedMask(result);
        int connectionCount = Integer.bitCount(visibleMask);
        if (connectionCount == 0) {
            // 孤立导线保留旧直线轴，即使两端均被手动断开也不能退化为空形态。
            int fallbackMask = RedstoneWireBlock.fallbackMask(oldState);
            for (int index = 0; index < 4; index++) {
                if ((fallbackMask & (1 << index)) != 0) {
                    result = result.setValue(RedstoneWireBlock.CONNECTION_PROPERTIES.get(index), ConnectionType.SIDE);
                }
            }
        } else if (connectionCount == 1) {
            // 以最后剩下的方向为轴补齐反向，保证导线最少始终是一条直线。
            int first = Integer.numberOfTrailingZeros(visibleMask);
            result = result.setValue(RedstoneWireBlock.CONNECTION_PROPERTIES.get((first + 2) % 4), ConnectionType.SIDE);
        }

        visibleMask = RedstoneWireBlock.connectedMask(result);
        connectionCount = Integer.bitCount(visibleMask);
        int first = connectionCount == 0 ? -1 : Integer.numberOfTrailingZeros(visibleMask);
        int secondMask = first < 0 ? 0 : visibleMask & ~(1 << first);
        int second = secondMask == 0 ? -1 : Integer.numberOfTrailingZeros(secondMask);
        // 直线不需要中心贴图；拐角或三岔以上需要中心点遮住各段模型的接缝。
        boolean dot = connectionCount >= 3
            || connectionCount == 2 && second != (first + 2) % 4;
        return result.setValue(RedstoneWireBlock.DOT, dot);
    }

    private static int connectedMask(BlockState state) {
        int mask = 0;
        for (int index = 0; index < 4; index++) {
            if (state.getValue(RedstoneWireBlock.CONNECTION_PROPERTIES.get(index)).isConnected()) {
                mask |= 1 << index;
            }
        }
        return mask;
    }

    private static int fallbackMask(BlockState oldState) {
        boolean eastWest = oldState.getValue(RedstoneWireBlock.EAST).isConnected()
                           || oldState.getValue(RedstoneWireBlock.WEST).isConnected();
        return eastWest ? 0b1010 : 0b0101;
    }

    private static BlockState emptyState(BlockState state) {
        for (EnumProperty<ConnectionType> property : RedstoneWireBlock.CONNECTION_PROPERTIES) {
            state = state.setValue(property, ConnectionType.NONE);
        }
        return state.setValue(RedstoneWireBlock.DOT, false);
    }

    private static ConnectionType getTerminalType(
        BlockGetter level,
        BlockPos pos,
        BlockState state,
        int index,
        boolean forcedTerminal,
        boolean extended
    ) {
        Direction attachment = state.getValue(RedstoneWireBlock.ATTACHMENT);
        Direction tangent = RedstoneWireBlock.getLocalDirection(attachment, index);
        BlockPos adjacentPos = pos.relative(tangent);
        if (extended && !RedstoneWireBlock.isCornerBlocked(level, pos, tangent)) {
            // 伸出部分的断口朝向原附着面，可以再绕一次边缘，接到支撑方块的侧面。
            return RedstoneWireBlock.hasCornerConnection(level, adjacentPos, tangent.getOpposite(), attachment)
                ? ConnectionType.CORNER_WRAP : ConnectionType.CORNER_PINNED;
        }
        if (RedstoneWireBlock.hasCornerConnection(level, pos, attachment, tangent)) {
            return ConnectionType.CORNER_SP;
        }
        if (forcedTerminal || RedstoneWireBlock.hasDustConnection(level, pos, state, index)) {
            return ConnectionType.SIDE;
        }
        BlockState adjacent = level.getBlockState(adjacentPos);
        return RedstoneWireBlock.canAttachTo(level, adjacentPos, adjacent, tangent) ? ConnectionType.SIDE : ConnectionType.NONE;
    }

    private static boolean canAttachTo(BlockGetter level, BlockPos pos, BlockState state, Direction direction) {
        if (state.is(Blocks.REDSTONE_WIRE) || state.getBlock() instanceof RedstoneWireBlock) {
            // 两类导线都有专门的信号反馈规则，不能再把彼此误判为普通开放端设备。
            return false;
        }
        // 标靶和红石火把的 NeoForge 通用连接判定不覆盖所有方向，因此与原版粉线规则保持显式兼容。
        return state.shouldRedstoneWireConnectTo(level, pos, direction)
            || state.is(Blocks.TARGET)
            || state.is(Blocks.REDSTONE_TORCH)
            || state.is(Blocks.REDSTONE_WALL_TORCH);
    }

    private static boolean acceptsCornerTarget(BlockGetter level, BlockPos pos, BlockState state, int index) {
        if (level instanceof ServerLevel) {
            // 红石粉放置时先查询连接，再触发导线重建，因此服务端需要检查实际邻居。
            return (RedstoneWireNetworkManager.getRetractedMask(level, pos) & (1 << index)) == 0
                && RedstoneWireBlock.hasCornerConnection(level, pos, state, index);
        }
        return state.getValue(CONNECTION_PROPERTIES.get(index)).isExtended();
    }

    /** 检查支撑方块相邻表面的元件是否接受来自导线的拐角连接。 */
    static boolean hasCornerConnection(BlockGetter level, BlockPos pos, BlockState state, int index) {
        Direction attachment = state.getValue(RedstoneWireBlock.ATTACHMENT);
        Direction tangent = RedstoneWireBlock.getLocalDirection(attachment, index);
        return RedstoneWireBlock.hasCornerConnection(level, pos, attachment, tangent);
    }

    private static boolean hasCornerConnection(BlockGetter level, BlockPos pos, Direction attachment, Direction tangent) {
        if (RedstoneWireBlock.isCornerBlocked(level, pos, tangent)) {
            return false;
        }
        BlockPos targetPos = pos.relative(attachment).relative(tangent);
        BlockState target = level.getBlockState(targetPos);
        return target.is(Blocks.REDSTONE_WIRE) && tangent == Direction.UP
            || RedstoneWireBlock.canAttachTo(level, targetPos, target, attachment);
    }

    /** 同平面的原版红石粉必须朝导线伸出连线才算真实接入。 */
    private static boolean hasDustConnection(BlockGetter level, BlockPos pos, BlockState state, int index) {
        Direction attachment = state.getValue(RedstoneWireBlock.ATTACHMENT);
        Direction tangent = RedstoneWireBlock.getLocalDirection(attachment, index);
        if (attachment != Direction.DOWN || !tangent.getAxis().isHorizontal()) {
            return false;
        }
        BlockState dust = level.getBlockState(pos.relative(tangent));
        var property = net.minecraft.world.level.block.RedstoneWireBlock.PROPERTY_BY_DIRECTION
            .get(tangent.getOpposite());
        return dust.is(Blocks.REDSTONE_WIRE) && dust.getValue(property).isConnected();
    }

    /** 检查端口是否实际接入自定义导线、原版粉线或普通红石元件。 */
    static boolean hasConnectionTarget(BlockGetter level, BlockPos pos, BlockState state, int index) {
        if (state.getValue(RedstoneWireBlock.CONNECTION_PROPERTIES.get(index)).isExtended()
            || RedstoneWireBlock.findConnection(level, pos, state, index) != null
            || RedstoneWireBlock.acceptsCornerTarget(level, pos, state, index)
            || RedstoneWireBlock.hasDustConnection(level, pos, state, index)) {
            return true;
        }
        Direction tangent = RedstoneWireBlock.getLocalDirection(state.getValue(RedstoneWireBlock.ATTACHMENT), index);
        BlockPos adjacentPos = pos.relative(tangent);
        return RedstoneWireBlock.canAttachTo(level, adjacentPos, level.getBlockState(adjacentPos), tangent);
    }

    /**
     * 查找指定局部方向上与当前端点重合或可爬升相连的自定义导线。
     *
     * @return 连接到的方块位置及其显示类型；开放端点返回 {@code null}
     */
    @Nullable
    static Connection findConnection(BlockGetter level, BlockPos pos, BlockState state, int index) {
        Connection geometric = RedstoneWireBlock.findGeometricConnection(level, pos, state, index);
        if (geometric == null || RedstoneWireBlock.isPortHidden(level, pos, index)) {
            return null;
        }

        int connectedCount = 0;
        for (long neighbor : geometric.positions()) {
            if (!RedstoneWireBlock.isNeighborPortHidden(level, pos, BlockPos.of(neighbor))) {
                connectedCount++;
            }
        }
        if (connectedCount == 0) {
            return null;
        }
        if (connectedCount == geometric.positions().length) {
            return geometric;
        }
        long[] connectedNeighbors = new long[connectedCount];
        int targetIndex = 0;
        for (long neighbor : geometric.positions()) {
            if (!RedstoneWireBlock.isNeighborPortHidden(level, pos, BlockPos.of(neighbor))) {
                connectedNeighbors[targetIndex++] = neighbor;
            }
        }
        return new Connection(connectedNeighbors, geometric.side());
    }

    /** 返回忽略玩家手动断开标记的原始几何连接。 */
    @Nullable
    static Connection findGeometricConnection(BlockGetter level, BlockPos pos, BlockState state, int index) {
        Direction attachment = state.getValue(RedstoneWireBlock.ATTACHMENT);
        Direction tangent = RedstoneWireBlock.getLocalDirection(attachment, index);
        BlockPos endpoint = RedstoneWireBlock.endpoint(pos, attachment, tangent);
        BlockPos raisedEndpoint = endpoint.relative(attachment.getOpposite(), 2);
        BlockPos supportPos = pos.relative(attachment);
        long[] directNeighbors = new long[8];
        int directCount = 0;
        long[] climbingNeighbors = new long[8];
        int climbingCount = 0;
        ConnectionType directSide = ConnectionType.SIDE;
        ConnectionType climbingSide = ConnectionType.SIDE;

        // 端点用二倍整数坐标表示，枚举 6 个附着面 x 4 个切向即可精确反解所有可能与其重合的导线。
        for (Direction candidateAttachment : Direction.values()) {
            for (int candidateIndex = 0; candidateIndex < 4; candidateIndex++) {
                Direction candidateTangent = RedstoneWireBlock.getLocalDirection(candidateAttachment, candidateIndex);
                BlockPos candidatePos = RedstoneWireBlock.positionForEndpoint(endpoint, candidateAttachment, candidateTangent);
                if (candidatePos == null || candidatePos.equals(pos)) {
                    continue;
                }
                BlockState candidate = level.getBlockState(candidatePos);
                if (!(candidate.getBlock() instanceof RedstoneWireBlock)
                    || candidate.getValue(RedstoneWireBlock.ATTACHMENT) != candidateAttachment
                    || !RedstoneWireBlock.canConnectDirectly(
                        level, pos, attachment, tangent, supportPos, candidatePos, candidateAttachment
                    )) {
                    continue;
                }
                directCount = RedstoneWireBlock.addUnique(directNeighbors, directCount, candidatePos.asLong());
                boolean crossesSurface = candidateAttachment != attachment;
                if (attachment.getAxis().isHorizontal() && crossesSurface) {
                    // 墙面导线绕支撑方块边缘转向时需要向负局部坐标延伸，用专门模型覆盖拐角。
                    directSide = ConnectionType.CORNER;
                }
            }
        }
        if (directCount > 0) {
            // 共享同一物理端点的直接连接优先，避免同时把附近可爬升导线错误并入网络。
            return new Connection(RedstoneWireBlock.copyOf(directNeighbors, directCount), directSide);
        }

        boolean canClimbFromCurrent = RedstoneWireBlock.canClimb(level, pos, attachment, tangent);
        // 没有直接连接时才检查隔着一格高度的上下坡关系，复现红石粉沿完整碰撞面爬升的行为。
        for (Direction candidateAttachment : Direction.values()) {
            if (!RedstoneWireBlock.canShareClimbingEdge(attachment, candidateAttachment)) {
                continue;
            }
            for (int candidateIndex = 0; candidateIndex < 4; candidateIndex++) {
                Direction candidateTangent = RedstoneWireBlock.getLocalDirection(candidateAttachment, candidateIndex);
                BlockPos candidatePos = RedstoneWireBlock.positionForEndpoint(
                    raisedEndpoint, candidateAttachment, candidateTangent
                );
                if (RedstoneWireBlock.isNearby(pos, candidatePos)) {
                    BlockState candidate = level.getBlockState(candidatePos);
                    if (candidate.getBlock() instanceof RedstoneWireBlock
                        && candidate.getValue(RedstoneWireBlock.ATTACHMENT) == candidateAttachment
                        && canClimbFromCurrent
                        && !RedstoneWireBlock.hasDirectConnectionAtEndpoint(level, candidatePos, candidate, candidateIndex)) {
                        climbingCount = RedstoneWireBlock.addUnique(climbingNeighbors, climbingCount, candidatePos.asLong());
                        // 从当前导线向外爬升时，当前这一段需要额外绘制竖直模型。
                        climbingSide = ConnectionType.UP;
                    }
                }

                BlockPos lowerEndpoint = endpoint.relative(candidateAttachment, 2);
                candidatePos = RedstoneWireBlock.positionForEndpoint(lowerEndpoint, candidateAttachment, candidateTangent);
                if (RedstoneWireBlock.isNearby(pos, candidatePos)) {
                    BlockState candidate = level.getBlockState(candidatePos);
                    if (candidate.getBlock() instanceof RedstoneWireBlock
                        && candidate.getValue(RedstoneWireBlock.ATTACHMENT) == candidateAttachment
                        && RedstoneWireBlock.canClimb(level, candidatePos, candidateAttachment, candidateTangent)
                        && !RedstoneWireBlock.hasDirectConnectionAtEndpoint(level, candidatePos, candidate, candidateIndex)) {
                        climbingCount = RedstoneWireBlock.addUnique(climbingNeighbors, climbingCount, candidatePos.asLong());
                    }
                }
            }
        }
        if (climbingCount > 0) {
            return new Connection(RedstoneWireBlock.copyOf(climbingNeighbors, climbingCount), climbingSide);
        }
        return null;
    }

    /** 查找另一根导线中几何上连接到目标位置的局部端口。 */
    static int findGeometricConnectionIndex(
        BlockGetter level, BlockPos pos, BlockState state, BlockPos targetPos
    ) {
        long target = targetPos.asLong();
        for (int index = 0; index < 4; index++) {
            Connection connection = RedstoneWireBlock.findGeometricConnection(level, pos, state, index);
            if (connection == null) {
                continue;
            }
            for (long neighbor : connection.positions()) {
                if (neighbor == target) {
                    return index;
                }
            }
        }
        return -1;
    }

    /** 外部元件读取当前端口的开关，邻线的端口开关只参与两根导线之间的连接判定。 */
    static boolean isPortHidden(BlockGetter level, BlockPos pos, int index) {
        return (RedstoneWireNetworkManager.getHiddenConnectionMask(level, pos) & (1 << index)) != 0;
    }

    private static boolean isNeighborPortHidden(BlockGetter level, BlockPos pos, BlockPos neighborPos) {
        int hiddenMask = RedstoneWireNetworkManager.getHiddenConnectionMask(level, neighborPos);
        if (hiddenMask == 0) {
            return false;
        }
        BlockState neighborState = level.getBlockState(neighborPos);
        if (!(neighborState.getBlock() instanceof RedstoneWireBlock)) {
            return false;
        }
        int neighborIndex = RedstoneWireBlock.findGeometricConnectionIndex(level, neighborPos, neighborState, pos);
        return neighborIndex >= 0 && (hiddenMask & (1 << neighborIndex)) != 0;
    }

    private static boolean hasDirectConnectionAtEndpoint(
        BlockGetter level, BlockPos pos, BlockState state, int index
    ) {
        Direction attachment = state.getValue(RedstoneWireBlock.ATTACHMENT);
        Direction tangent = RedstoneWireBlock.getLocalDirection(attachment, index);
        BlockPos endpoint = RedstoneWireBlock.endpoint(pos, attachment, tangent);
        BlockPos supportPos = pos.relative(attachment);

        // 一个端点最多只有 24 种朝向表示（6 个附着面 x 4 个切向），枚举比维护额外空间索引更便宜。
        for (Direction candidateAttachment : Direction.values()) {
            for (int candidateIndex = 0; candidateIndex < 4; candidateIndex++) {
                Direction candidateTangent = RedstoneWireBlock.getLocalDirection(candidateAttachment, candidateIndex);
                BlockPos candidatePos = RedstoneWireBlock.positionForEndpoint(endpoint, candidateAttachment, candidateTangent);
                if (candidatePos == null || candidatePos.equals(pos)) {
                    continue;
                }
                BlockState candidate = level.getBlockState(candidatePos);
                if (!(candidate.getBlock() instanceof RedstoneWireBlock)
                    || candidate.getValue(RedstoneWireBlock.ATTACHMENT) != candidateAttachment) {
                    continue;
                }
                if (RedstoneWireBlock.canConnectDirectly(
                    level, pos, attachment, tangent, supportPos, candidatePos, candidateAttachment
                )) {
                    return true;
                }
            }
        }
        return false;
    }

    /** 将二倍坐标中的几何端点反解为指定朝向的方块坐标。 */
    @Nullable
    private static BlockPos positionForEndpoint(
        BlockPos endpoint, Direction attachment, Direction tangent
    ) {
        int x = endpoint.getX() - 1 - attachment.getStepX() - tangent.getStepX();
        int y = endpoint.getY() - 1 - attachment.getStepY() - tangent.getStepY();
        int z = endpoint.getZ() - 1 - attachment.getStepZ() - tangent.getStepZ();
        if ((x & 1) != 0 || (y & 1) != 0 || (z & 1) != 0) {
            // 出现奇数说明该朝向的方块中心不落在整数格点上，不可能存在对应导线。
            return null;
        }
        return new BlockPos(x / 2, y / 2, z / 2);
    }

    private static int addUnique(long[] values, int size, long value) {
        // 候选只来自相邻 3x3x3 范围，固定小数组可避开热路径上的 HashSet 分配。
        for (int index = 0; index < size; index++) {
            if (values[index] == value) {
                return size;
            }
        }
        values[size] = value;
        return size + 1;
    }

    private static long[] copyOf(long[] values, int size) {
        long[] result = new long[size];
        System.arraycopy(values, 0, result, 0, size);
        return result;
    }

    private static boolean canShareClimbingEdge(Direction attachment, Direction candidateAttachment) {
        // 同轴且相反的附着面隔着整个方块，几何上不可能共享同一条爬升边。
        return candidateAttachment == attachment
            || candidateAttachment.getAxis() != attachment.getAxis();
    }

    private static boolean isNearby(BlockPos origin, @Nullable BlockPos candidate) {
        return candidate != null
            && !candidate.equals(origin)
            && Math.abs(candidate.getX() - origin.getX()) <= 1
            && Math.abs(candidate.getY() - origin.getY()) <= 1
            && Math.abs(candidate.getZ() - origin.getZ()) <= 1;
    }

    private static boolean canConnectDirectly(
        BlockGetter level,
        BlockPos pos,
        Direction attachment,
        Direction tangent,
        BlockPos supportPos,
        BlockPos candidatePos,
        Direction candidateAttachment
    ) {
        if (candidateAttachment == attachment) {
            return true;
        }
        // 跨面连接必须共同依附于同一个支撑方块，且拐角空间不能被实体导体占据。
        return candidatePos.relative(candidateAttachment).equals(supportPos)
            && !RedstoneWireBlock.isCornerBlocked(level, pos, tangent);
    }

    static boolean isCornerBlocked(BlockGetter level, BlockPos pos, Direction tangent) {
        BlockPos diagonalPos = pos.relative(tangent);
        return level.getBlockState(diagonalPos).isRedstoneConductor(level, diagonalPos);
    }

    /** 按局部北、东、南、西顺序计算一根导线的全部内部连接。 */
    static @Nullable Connection[] findConnections(BlockGetter level, BlockPos pos, BlockState state) {
        // 数组索引与 CONNECTION_PROPERTIES 共享同一局部方向约定，Manager 可以直接缓存并复用。
        @Nullable Connection[] connections = new Connection[4];
        for (int index = 0; index < connections.length; index++) {
            connections[index] = RedstoneWireBlock.findConnection(level, pos, state, index);
        }
        return connections;
    }

    /** 可爬墙逻辑，判断导线前上方是不是同侧平面的导线或上方是不是贴墙斜面上的导线 */
    private static boolean canClimb(BlockGetter level, BlockPos pos, Direction attachment, Direction tangent) {
        Direction outward = attachment.getOpposite();
        BlockPos bridgePos = pos.relative(tangent);
        BlockState bridge = level.getBlockState(bridgePos);
        return !level.getBlockState(pos.relative(outward)).isRedstoneConductor(level, pos.relative(outward))
               && RedstoneWireBlock.hasFullCollisionFace(level, bridgePos, bridge, tangent.getOpposite());
    }

    /** 只有朝向导线的碰撞面完整时才允许爬升，与支撑方块的具体类型无关。 */
    private static boolean hasFullCollisionFace(
        BlockGetter level, BlockPos pos, BlockState state, Direction side
    ) {
        return Block.isFaceFull(state.getCollisionShape(level, pos), side);
    }

    /**
     * 返回某一导线端点的二倍整数坐标。
     *
     * <p>使用整数保存半格端点，既避免浮点误差，也让不同附着面的同一物理端点可以直接比较。</p>
     */
    private static BlockPos endpoint(BlockPos pos, Direction attachment, Direction tangent) {
        return new BlockPos(
            pos.getX() * 2 + 1 + attachment.getStepX() + tangent.getStepX(),
            pos.getY() * 2 + 1 + attachment.getStepY() + tangent.getStepY(),
            pos.getZ() * 2 + 1 + attachment.getStepZ() + tangent.getStepZ()
        );
    }

    /** 不消耗物品，将已有导线改挂到玩家新点击的支撑面。 */
    public boolean reattach(Level level, BlockPos pos, BlockState state) {
        final BlockState previous = level.getBlockState(pos);
        if (!state.is(this) || !state.canSurvive(level, pos) || !level.setBlock(pos, state, Block.UPDATE_ALL)) {
            return false;
        }
        RedstoneWireNetworkManager.clearConnectionOverrides(level, pos);
        // 位置没有变化，但附着面会改变几何端点，所以必须按拓扑变化而不是普通状态变化处理。
        RedstoneWireNetworkManager.topologyChanged(level, pos);
        if (previous.is(this)
            && previous.getValue(RedstoneWireBlock.ATTACHMENT) != state.getValue(RedstoneWireBlock.ATTACHMENT)) {
            RedstoneWireBlock.notifyCornerTargets(level, pos, previous);
        }
        RedstoneWireBlock.notifyCornerTargets(level, pos, state);
        return true;
    }

    /** 在断口上切换短拐角，在外表面或支撑面的空白处调整走线。 */
    public boolean editConnection(
        Level level, BlockPos pos, BlockState state, Vec3 hitLocation, @Nullable Direction hitFace
    ) {
        ClickedPort clicked = RedstoneWireBlock.getClickedPort(pos, state, hitLocation, hitFace != null);
        Direction attachment = state.getValue(RedstoneWireBlock.ATTACHMENT);
        if (hitFace != null && hitFace != attachment.getOpposite()) {
            int index = clicked.index();
            Direction tangent = RedstoneWireBlock.getLocalDirection(attachment, index);
            Vec3 offset = hitLocation.subtract(Vec3.atCenterOf(pos));
            double along = offset.dot(tangent.getUnitVec3());
            if (!clicked.onConnectionSegment() || along < 0.5 - 1.0E-6) {
                return false;
            }
            ConnectionType side = state.getValue(RedstoneWireBlock.CONNECTION_PROPERTIES.get(index));
            boolean tip = hitFace == tangent && (side == ConnectionType.SIDE || side.isExtended());
            boolean back = side.isExtended() && hitFace == attachment && along > 0.5;
            boolean wrappedTip = side == ConnectionType.CORNER_WRAP && hitFace == tangent.getOpposite()
                && offset.dot(attachment.getUnitVec3()) > 0.5;
            return (tip || back || wrappedTip) && RedstoneWireNetworkManager.toggleCorner(level, pos, state, index);
        }
        return RedstoneWireNetworkManager.editConnection(
            level, pos, state, clicked.index(), clicked.onConnectionSegment(), clicked.turnIndex()
        );
    }

    /** 将点击投影到附着面，并区分实际线段区域和该方向上的空白区域。 */
    private static ClickedPort getClickedPort(
        BlockPos pos, BlockState state, Vec3 hitLocation, boolean directHit
    ) {
        double dx = hitLocation.x - pos.getX() - 0.5;
        double dy = hitLocation.y - pos.getY() - 0.5;
        double dz = hitLocation.z - pos.getZ() - 0.5;
        Direction attachment = state.getValue(RedstoneWireBlock.ATTACHMENT);
        int result = directHit ? RedstoneWireBlock.getHitConnectionIndex(state, attachment, dx, dy, dz) : -1;
        boolean onConnectionSegment = result >= 0;
        if (result < 0) {
            result = RedstoneWireBlock.getClosestConnectionIndex(attachment, dx, dy, dz);
        }
        Direction perpendicular = RedstoneWireBlock.getLocalDirection(attachment, (result + 1) % 4);
        double transverse = dx * perpendicular.getStepX()
            + dy * perpendicular.getStepY()
            + dz * perpendicular.getStepZ();
        int turnIndex = transverse >= 0.0 ? (result + 1) % 4 : (result + 3) % 4;
        return new ClickedPort(result, onConnectionSegment, turnIndex);
    }

    /** 直接命中模型时，只从命中点覆盖到的可见线段中选择端口。 */
    private static int getHitConnectionIndex(
        BlockState state, Direction attachment, double dx, double dy, double dz
    ) {
        int result = -1;
        double bestProjection = Double.NEGATIVE_INFINITY;
        for (int index = 0; index < 4; index++) {
            if (!state.getValue(RedstoneWireBlock.CONNECTION_PROPERTIES.get(index)).isConnected()) {
                continue;
            }
            Direction tangent = RedstoneWireBlock.getLocalDirection(attachment, index);
            double projection = dx * tangent.getStepX() + dy * tangent.getStepY() + dz * tangent.getStepZ();
            Direction perpendicular = RedstoneWireBlock.getLocalDirection(attachment, (index + 1) % 4);
            double transverse = dx * perpendicular.getStepX()
                + dy * perpendicular.getStepY()
                + dz * perpendicular.getStepZ();
            if (projection >= -1.0E-6
                && Math.abs(transverse) <= 4.0 / 16.0 + 1.0E-6
                && projection > bestProjection) {
                bestProjection = projection;
                result = index;
            }
        }
        return result;
    }

    /** 点击支撑面空白或中心接点时，按附着面内投影选择最近方向。 */
    private static int getClosestConnectionIndex(Direction attachment, double dx, double dy, double dz) {
        int result = 0;
        double bestProjection = Double.NEGATIVE_INFINITY;
        for (int index = 0; index < 4; index++) {
            Direction tangent = RedstoneWireBlock.getLocalDirection(attachment, index);
            double projection = dx * tangent.getStepX() + dy * tangent.getStepY() + dz * tangent.getStepZ();
            if (projection > bestProjection) {
                bestProjection = projection;
                result = index;
            }
        }
        return result;
    }

    private record ClickedPort(int index, boolean onConnectionSegment, int turnIndex) {
    }

    /** 将附着面内的方向索引转换为世界方向。 */
    public static Direction getLocalDirection(Direction attachment, int index) {
        // 为每个附着面构造稳定的局部北向：地面沿世界北，天花板反向，墙面统一朝世界上方。
        Direction north = attachment == Direction.DOWN
            ? Direction.NORTH
            : attachment == Direction.UP ? Direction.SOUTH : Direction.UP;
        Direction outward = attachment.getOpposite();
        // 叉积得到局部东向，保证四个方向在从导线外侧观察时始终保持一致的环绕顺序。
        Direction east = RedstoneWireBlock.cross(north, outward);
        return switch (index) {
            case 0 -> north;
            case 1 -> east;
            case 2 -> north.getOpposite();
            case 3 -> east.getOpposite();
            default -> throw new IllegalArgumentException("Invalid local direction index: " + index);
        };
    }

    /** 将世界方向转换为附着面内的方向索引；方向不在该平面内时返回 -1。 */
    static int getLocalIndex(Direction attachment, Direction worldDirection) {
        // 方向只有四个，线性查找比维护 6x6 的静态映射更直观，且只发生在局部连接计算中。
        for (int index = 0; index < 4; index++) {
            if (RedstoneWireBlock.getLocalDirection(attachment, index) == worldDirection) {
                return index;
            }
        }
        return -1;
    }

    private static Direction cross(Direction first, Direction second) {
        int x = first.getStepY() * second.getStepZ() - first.getStepZ() * second.getStepY();
        int y = first.getStepZ() * second.getStepX() - first.getStepX() * second.getStepZ();
        int z = first.getStepX() * second.getStepY() - first.getStepY() * second.getStepX();
        // 两个输入始终互相垂直，叉积必然落在六个方块方向之一；null 表示调用约束被破坏。
        return Objects.requireNonNull(Direction.getNearest(x, y, z, null));
    }

    /**
     * 将附着面局部坐标中的轴对齐盒转换为世界方块坐标中的包围盒。
     *
     * @return 依次为最小 XYZ 和最大 XYZ 的六元素数组
     */
    public static float[] transformBox(
        Direction attachment,
        Direction tangent,
        double minX,
        double minY,
        double minZ,
        double maxX,
        double maxY,
        double maxZ
    ) {
        Direction outward = attachment.getOpposite();
        Direction right = RedstoneWireBlock.cross(tangent, outward);
        double[] bounds = {Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY,
            Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY};
        // 变换后的轴可能交换或反向，因此遍历八个角点重新求 min/max，不能只转换两个对角点。
        for (double x : new double[]{minX, maxX}) {
            for (double y : new double[]{minY, maxY}) {
                for (double z : new double[]{minZ, maxZ}) {
                    double localX = x - 8.0;
                    double localY = y - 8.0;
                    double localZ = z - 8.0;
                    double worldX = 8.0 + right.getStepX() * localX + outward.getStepX() * localY
                        - tangent.getStepX() * localZ;
                    double worldY = 8.0 + right.getStepY() * localX + outward.getStepY() * localY
                        - tangent.getStepY() * localZ;
                    double worldZ = 8.0 + right.getStepZ() * localX + outward.getStepZ() * localY
                        - tangent.getStepZ() * localZ;
                    bounds[0] = Math.min(bounds[0], worldX);
                    bounds[1] = Math.min(bounds[1], worldY);
                    bounds[2] = Math.min(bounds[2], worldZ);
                    bounds[3] = Math.max(bounds[3], worldX);
                    bounds[4] = Math.max(bounds[4], worldY);
                    bounds[5] = Math.max(bounds[5], worldZ);
                }
            }
        }
        return new float[]{(float) bounds[0], (float) bounds[1], (float) bounds[2],
            (float) bounds[3], (float) bounds[4], (float) bounds[5]};
    }

    /** 将附着面局部方向转换为世界方向。 */
    public static Direction transformDirection(
        Direction attachment, Direction tangent, Direction localDirection
    ) {
        Direction outward = attachment.getOpposite();
        Direction right = RedstoneWireBlock.cross(tangent, outward);
        // 与 transformBox 使用完全相同的局部基，确保模型面、剔除方向和碰撞盒不会互相错位。
        int x = right.getStepX() * localDirection.getStepX()
            + outward.getStepX() * localDirection.getStepY()
            - tangent.getStepX() * localDirection.getStepZ();
        int y = right.getStepY() * localDirection.getStepX()
            + outward.getStepY() * localDirection.getStepY()
            - tangent.getStepY() * localDirection.getStepZ();
        int z = right.getStepZ() * localDirection.getStepX()
            + outward.getStepZ() * localDirection.getStepY()
            - tangent.getStepZ() * localDirection.getStepZ();
        return Objects.requireNonNull(Direction.getNearest(x, y, z, null));
    }

    private static VoxelShape transformedBox(
        Direction attachment,
        Direction tangent,
        double minX,
        double minY,
        double minZ,
        double maxX,
        double maxY,
        double maxZ
    ) {
        float[] box = RedstoneWireBlock.transformBox(attachment, tangent, minX, minY, minZ, maxX, maxY, maxZ);
        return Block.box(box[0], box[1], box[2], box[3], box[4], box[5]);
    }

    /** 导线某一局部方向的连接外观与连通状态。 */
    public enum ConnectionType implements StringRepresentable {
        /** 没有内部导线或外部红石接口。 */
        NONE("none", false),
        /** 沿当前附着面延伸。 */
        SIDE("side", true),
        /** 沿前方方块的完整碰撞面向上爬升。 */
        UP("up", true),
        /** 绕同一支撑方块的边缘连接到另一个附着面的导线。 */
        CORNER("corner", true),
        /** 自动吸附斜角元件的短拐角。 */
        CORNER_SP("corner_sp", true),
        /** 手动伸出的断口再次绕过边缘，接到支撑方块侧面。 */
        CORNER_WRAP("corner_wrap", true),
        /** 与自动短拐角共用模型，手动固定的端口在斜角元件移除后仍会伸出。 */
        CORNER_PINNED("corner_pinned", true);

        private final String name;
        @Getter
        private final boolean connected;

        ConnectionType(String name, boolean connected) {
            this.name = name;
            this.connected = connected;
        }

        @Override
        public String getSerializedName() {
            return this.name;
        }

        boolean isPinned() {
            return this == CORNER_PINNED || this == CORNER_WRAP;
        }

        boolean isExtended() {
            return this == CORNER_SP || this.isPinned();
        }
    }

    /** 一端连接到的导线位置，以及当前端应采用的显示形态。 */
    record Connection(long[] positions, ConnectionType side) {
    }
}
