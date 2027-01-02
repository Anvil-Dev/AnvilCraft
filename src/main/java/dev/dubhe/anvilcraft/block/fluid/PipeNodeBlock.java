package dev.dubhe.anvilcraft.block.fluid;

import dev.dubhe.anvilcraft.api.fluid.network.FluidNetworkManager;
import dev.dubhe.anvilcraft.init.item.ModItemTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.Tags;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReferenceArray;

/**
 * 管道节点（多向连接器），最多支持六个方向的连接。
 *
 * <p>每个方向独立记录连接状态（{@link PipeBlock.NodePipe}）：
 * <ul>
 *   <li>{@link PipeBlock.NodePipe#PIPE PIPE} — 无端头，连接至同类管道</li>
 *   <li>{@link PipeBlock.NodePipe#END END}   — 有端头，连接至异类管道或 IFluidHandler</li>
 *   <li>{@link PipeBlock.NodePipe#NONE NONE} — 无臂，该方向无连接</li>
 * </ul>
 *
 * <p>节点支持<b>自动退化</b>：当总连接数 ≤ 2 时自动简化为
 * {@link PipeStraightBlock}（对向）或 {@link PipeCornerBlock}（垂直）。
 *
 * <p>支持<b>扳手断开</b>：用扳手右键点击节点的臂可断开
 * 节点↔节点 或 节点↔IFluidHandler 的连接。
 */
public class PipeNodeBlock extends PipeBlock {

    private static final int NODE_PIPE_COUNT = NodePipe.values().length;
    /** 节点形状缓存：六个方向各三种连接状态，共 729 种组合。 */
    private static final AtomicReferenceArray<VoxelShape> SHAPES =
        new AtomicReferenceArray<>((int) Math.pow(NODE_PIPE_COUNT, DIRECTIONS.length));

    /**
     * 节点默认全方向无臂
     */
    public PipeNodeBlock(Properties properties) {
        super(properties);
        this.registerDefaultState();
    }

    public PipeNodeBlock(Properties properties, boolean glassPipe) {
        super(properties, glassPipe);
        this.registerDefaultState();
    }

    private void registerDefaultState() {
        this.registerDefaultState(this.getStateDefinition()
            .any()
            .setValue(DOWN, NodePipe.NONE)
            .setValue(UP, NodePipe.NONE)
            .setValue(NORTH, NodePipe.NONE)
            .setValue(SOUTH, NodePipe.NONE)
            .setValue(WEST, NodePipe.NONE)
            .setValue(EAST, NodePipe.NONE)
            .setValue(HAS_CHECK_VALVE, false)
            .setValue(WATERLOGGED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(DOWN).add(UP).add(NORTH).add(SOUTH).add(WEST).add(EAST);
    }

    /** 节点的臂包含 PIPE（连管）与 END（连容器）——止逆阀两种臂上都可安装。 */
    @Override
    protected boolean hasArmToward(BlockState state, Direction dir) {
        return state.getValue(getPropertyForDirection(dir)) != NodePipe.NONE;
    }

    /**
     * 碰撞箱：中心体 + 每个非 NONE 方向按状态拼接 arm（PIPE→noEnd, END→end）。
     */
    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return cachedShape(SHAPES, shapeKey(state), () -> buildShape(state));
    }

    /** 把六个方向的连接状态压成缓存下标。 */
    private static int shapeKey(BlockState state) {
        int key = 0;
        for (Direction dir : DIRECTIONS) {
            key = key * NODE_PIPE_COUNT + state.getValue(getPropertyForDirection(dir)).ordinal();
        }
        return key;
    }

    private static VoxelShape buildShape(BlockState state) {
        VoxelShape shape = NODE_CENTER;
        for (Direction dir : DIRECTIONS) {
            NodePipe value = state.getValue(getPropertyForDirection(dir));
            if (value == NodePipe.PIPE) {
                shape = Shapes.or(shape, makeNoEnd(dir));
            } else if (value == NodePipe.END) {
                shape = Shapes.or(shape, makeEnd(dir));
            }
        }
        return shape;
    }

    /**
     * 放置或从其他管型转换而来时，扫描全部六个方向并尝试退化。
     * 仅在方块类型发生变化（非同类替换）时执行。
     */
    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (state.is(oldState.getBlock())) {
            return;
        }
        BlockState updated = scanAllDirections(state, level, pos);
        updated = trySimplify(updated);
        if (updated != state) {
            setBlockPreservingValve(level, pos, state, updated);
        }
    }

    /**
     * 邻居更新：仅计算变化来源方向的新状态并更新，更新后尝试退化。
     */
    @Override
    protected void neighborChanged(
        BlockState state, Level level, BlockPos pos, Block neighborBlock, @Nullable Orientation orientation, boolean movedByPiston
    ) {
        for (Direction direction : Direction.values()) {
            BlockState current = level.getBlockState(pos);
            if (!current.is(this)) return;
            this.neighborChangedAt(current, level, pos, neighborBlock, pos.relative(direction), movedByPiston);
        }
    }

    private void neighborChangedAt(
        BlockState state,
        Level level,
        BlockPos pos,
        Block neighborBlock,
        BlockPos neighborPos,
        boolean movedByPiston
    ) {
        if (level.isClientSide()) {
            return;
        }
        FluidNetworkManager.INSTANCE.addAdjacentContainers(level, pos);

        // 红石信号变化 → 更新本节点止逆阀反向状态
        updateCheckValvePower(state, level, pos);

        // 查找邻居相对于本方块的方向
        Direction neighborDir = null;
        for (Direction dir : Direction.values()) {
            if (pos.relative(dir).equals(neighborPos)) {
                neighborDir = dir;
                break;
            }
        }
        if (neighborDir == null) {
            return;
        }

        EnumProperty<NodePipe> prop = getPropertyForDirection(neighborDir);
        NodePipe newValue = evaluateNeighbor(level, pos, state, neighborDir);
        if (state.getValue(prop) == newValue) {
            return;
        }

        BlockState newState = state.setValue(prop, newValue);
        BlockState simplified = trySimplify(newState);
        setBlockPreservingValve(level, pos, state, simplified);
    }

    /// 评估指定方向邻居的连接状态。
    ///
    /// - 邻居是同类管道且对准本节点 -> [NodePipe#PIPE]
    /// - 邻居是异类管道，或连接面正对节点的泵/控制阀 -> [NodePipe#END]
    /// - 已有容器连接且邻居仍是有效流体处理器 -> 保持 [NodePipe#END]
    /// - 其他（含当前为 [NodePipe#NONE] 时相邻的普通流体容器） -> [NodePipe#NONE]
    ///
    /// @param level 世界
    /// @param pos   本节点位置
    /// @param dir   评估方向
    /// @return 该方向应设置的连接状态
    public static NodePipe evaluateNeighbor(Level level, BlockPos pos, Direction dir) {
        return evaluateNeighbor(level, pos, level.getBlockState(pos), dir);
    }

    /// 基于给定方块状态评估指定方向邻居的连接状态。
    ///
    /// 普通流体容器不会从 [NodePipe#NONE] 自动建立连接；仅当 `state` 在该方向已建立连接时才保留 [NodePipe#END]。
    ///
    /// @param level 世界
    /// @param pos   本节点位置
    /// @param state 当前或待转换的管道方块状态
    /// @param dir   评估方向
    /// @return 该方向应设置的连接状态
    public static NodePipe evaluateNeighbor(Level level, BlockPos pos, BlockState state, Direction dir) {
        BlockPos neighborPos = pos.relative(dir);
        BlockState neighborState = level.getBlockState(neighborPos);
        if (neighborState.getBlock() instanceof PipeBlock neighborPipe
            && hasConnectionToward(neighborState, dir.getOpposite())) {
            if (state.getBlock() instanceof PipeBlock pipe && pipe.isGlassPipe() == neighborPipe.isGlassPipe()) {
                return NodePipe.PIPE;
            }
            return NodePipe.END;
        }
        if (neighborState.getBlock() instanceof PumpBlock) {
            // 泵仅在其连接面（朝向轴两端）正对节点时才形成端头连接
            return PumpBlock.isConnectableFace(neighborState, dir.getOpposite()) ? NodePipe.END : NodePipe.NONE;
        }
        if (neighborState.getBlock() instanceof ControlValveBlock) {
            // 控制阀仅在其连接面（朝向轴两端）正对节点时才形成端头连接
            return ControlValveBlock.isConnectableFace(neighborState, dir.getOpposite()) ? NodePipe.END : NodePipe.NONE;
        }
        if (shouldKeepContainerConnection(state, dir)
            && isFluidHandlerOrConnectablePump(level, neighborPos, dir.getOpposite())) {
            return NodePipe.END;
        }
        return NodePipe.NONE;
    }

    /// 判断已有方块状态在指定方向上是否已存在可保留的容器连接。
    private static boolean shouldKeepContainerConnection(BlockState state, Direction dir) {
        if (state.getBlock() instanceof PipeNodeBlock) {
            return state.getValue(getPropertyForDirection(dir)) == NodePipe.END;
        }
        return hasConnectionToward(state, dir);
    }

    /**
     * 尝试将节点简化为更简单的管型。
     * <ul>
     *   <li>总连接数 &gt; 2 或 0 → 保持节点</li>
     *   <li>2 连接同轴 → {@link PipeStraightBlock}</li>
     *   <li>2 连接异轴 → {@link PipeCornerBlock}</li>
     *   <li>1 连接 → {@link PipeStraightBlock}（管端无端头/非管端有端头）</li>
     * </ul>
     *
     * @param state 当前节点状态
     * @return 简化后的方块状态（可能仍是节点）
     */
    private static BlockState trySimplify(BlockState state) {
        // 统计 PIPE 和 END 方向
        List<Direction> pipeDirs = new ArrayList<>();
        List<Direction> endDirs = new ArrayList<>();
        for (Direction dir : Direction.values()) {
            NodePipe value = state.getValue(getPropertyForDirection(dir));
            if (value == NodePipe.PIPE) {
                pipeDirs.add(dir);
            } else if (value == NodePipe.END) {
                endDirs.add(dir);
            }
        }

        int total = pipeDirs.size() + endDirs.size();
        if (total > 2) {
            return state; // 3+ 连接 → 保持节点
        }
        if (total == 0) {
            return state; // 无连接 → 保持节点
        }

        if (total == 2) {
            // 两个连接 → 直管或弯管
            List<Direction> all = new ArrayList<>();
            all.addAll(pipeDirs);
            all.addAll(endDirs);
            Direction pipe1 = all.get(0);
            Direction pipe2 = all.get(1);
            boolean pipe1IsPipe = pipeDirs.contains(pipe1);
            boolean pipe2IsPipe = pipeDirs.contains(pipe2);

            if (pipe1.getAxis() == pipe2.getAxis()) {
                // 同轴 → 直管
                Direction.Axis ax = pipe1.getAxis();
                Direction neg = getDirectionFromAxis(ax, Direction.AxisDirection.NEGATIVE);
                return PipeBlock.straightVariant(state)
                    .setValue(AXIS, ax)
                    .setValue(HAS_END_START, neg == pipe1 ? !pipe1IsPipe : !pipe2IsPipe)
                    .setValue(HAS_END_END, neg == pipe1 ? !pipe2IsPipe : !pipe1IsPipe)
                    .setValue(WATERLOGGED, state.getValue(WATERLOGGED));
            } else {
                // 异轴 → 弯管
                CornerEnded corner = CornerEnded.fromDirections(pipe1, pipe2);
                boolean firstIsA = corner.getFirstDirection() == pipe1;
                return PipeBlock.cornerVariant(state)
                    .setValue(CORNER_ENDED, corner)
                    .setValue(HAS_END_START, firstIsA ? !pipe1IsPipe : !pipe2IsPipe)
                    .setValue(HAS_END_END, firstIsA ? !pipe2IsPipe : !pipe1IsPipe)
                    .setValue(WATERLOGGED, state.getValue(WATERLOGGED));
            }
        }

        // total == 1：单连接 → 直管（管端无端头，另一端有端头）
        Direction only = !pipeDirs.isEmpty() ? pipeDirs.getFirst() : endDirs.getFirst();
        boolean onlyIsPipe = !pipeDirs.isEmpty();
        Direction.Axis ax = only.getAxis();
        Direction neg = getDirectionFromAxis(ax, Direction.AxisDirection.NEGATIVE);
        return PipeBlock.straightVariant(state)
            .setValue(AXIS, ax)
            .setValue(HAS_END_START, neg != only || !onlyIsPipe)
            .setValue(HAS_END_END, neg == only || !onlyIsPipe)
            .setValue(WATERLOGGED, state.getValue(WATERLOGGED));
    }

    /// 遍历全部六个方向，基于传入状态用 [evaluateNeighbor] 计算每个方向的状态，避免丢失显式建立的容器连接。
    private static BlockState scanAllDirections(BlockState state, Level level, BlockPos pos) {
        BlockState updated = state;
        for (Direction dir : Direction.values()) {
            updated = updated.setValue(getPropertyForDirection(dir), evaluateNeighbor(level, pos, state, dir));
        }
        return updated;
    }

    /**
     * 扳手交互：右键节点的臂可断开连接。
     * <ul>
     *   <li>节点 ↔ 节点（PIPE）→ 断开</li>
     *   <li>节点 ↔ IFluidHandler（END）→ 断开</li>
     *   <li>节点 ↔ 直管/弯管（PIPE）→ 不断开（放行默认交互）</li>
     * </ul>
     * 断开后自动尝试退化。
     */
    @Override
    protected InteractionResult useItemOn(
        ItemStack stack,
        BlockState state,
        Level level,
        BlockPos pos,
        Player player,
        InteractionHand hand,
        BlockHitResult hitResult
    ) {
        // 先处理止逆阀物品的加阀或拆阀；空主手拆阀交由 useWithoutItem 处理
        InteractionResult valveResult = handleCheckValveInteraction(stack, state, level, pos, player, hitResult);
        if (valveResult != InteractionResult.TRY_WITH_EMPTY_HAND) {
            return valveResult;
        }
        // 非扳手 → 放行默认交互
        boolean isWrench = stack.is(Tags.Items.TOOLS_WRENCH);
        boolean isAnvilHammerOnGlassPipe = stack.is(ModItemTags.ANVIL_HAMMER)
            && state.getBlock() instanceof PipeBlock pipe
            && pipe.isGlassPipe();
        if (!isWrench && !isAnvilHammerOnGlassPipe) {
            return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
        }
        // 客户端直接返回成功，服务端处理实际逻辑
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        // 根据精确点击位置确定被命中的臂方向
        Direction armDir = getArmDirection(pos, hitResult);
        if (armDir == null) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }

        EnumProperty<NodePipe> prop = getPropertyForDirection(armDir);
        NodePipe current = state.getValue(prop);
        if (current == NodePipe.NONE) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }

        // PIPE 时仅断开与另一节点的连接，直管/弯管不断开
        if (current == NodePipe.PIPE) {
            BlockPos neighborPos = pos.relative(armDir);
            BlockState neighborState = level.getBlockState(neighborPos);
            if (!(neighborState.getBlock() instanceof PipeNodeBlock) && !isAnvilHammerOnGlassPipe) {
                return InteractionResult.TRY_WITH_EMPTY_HAND;
            }
        }

        // 断开连接 + 退化（保留其余面上的止逆阀）
        BlockState disconnected = state.setValue(prop, NodePipe.NONE);
        BlockState newState = trySimplify(disconnected);
        setBlockPreservingValve(level, pos, state, newState);
        return InteractionResult.CONSUME;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        BlockState result = state;
        for (Direction direction : Direction.values()) {
            Direction rotatedDirection = rotation.rotate(direction);
            result = result.setValue(
                getPropertyForDirection(rotatedDirection),
                state.getValue(getPropertyForDirection(direction))
            );
        }
        return result;
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        BlockState result = state;
        for (Direction direction : Direction.values()) {
            Direction mirroredDirection = mirror.mirror(direction);
            result = result.setValue(
                getPropertyForDirection(mirroredDirection),
                state.getValue(getPropertyForDirection(direction))
            );
        }
        return result;
    }
}
