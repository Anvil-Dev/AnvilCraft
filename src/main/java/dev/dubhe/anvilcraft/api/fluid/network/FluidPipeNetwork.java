package dev.dubhe.anvilcraft.api.fluid.network;

import dev.anvilcraft.lib.v2.fluid.FlowValve;
import dev.anvilcraft.lib.v2.fluid.FluidTransfers;
import dev.anvilcraft.lib.v2.fluid.GasPressureSolver;
import dev.anvilcraft.lib.v2.fluid.PipeEndpoint;
import dev.anvilcraft.lib.v2.fluid.PipeNetwork;
import dev.anvilcraft.lib.v2.fluid.PipeTopology;
import dev.anvilcraft.lib.v2.fluid.PipeTopology.Reachability;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.api.fluid.GasDisplayFillProvider;
import dev.dubhe.anvilcraft.api.fluidtank.CreativeFluidHandler;
import dev.dubhe.anvilcraft.block.entity.fluid.AbstractPipeBlockEntity;
import dev.dubhe.anvilcraft.block.entity.fluid.GlassPipeBlockEntity;
import dev.dubhe.anvilcraft.block.fluid.PipeBlock;
import dev.dubhe.anvilcraft.block.fluid.PumpBlock;
import dev.dubhe.anvilcraft.util.TriggerUtil;
import lombok.Getter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 为砧库管网提供泵、容器连接、玻璃管显示和进度触发规则。 */
public class FluidPipeNetwork extends PipeNetwork {
    public static final int MAX_CONFIGURABLE_FLOW_RATE = 100_000;

    /** 每格高度差提供的流速（mB/tick）。 */
    public static int heightRate() {
        return AnvilCraft.CONFIG.machines.pipeFlowPerHeight;
    }

    /** 高度差达到 {@link #fullSpeedHeight()} 格时的流速上限（mB/tick）。 */
    public static int maxSpeed() {
        return AnvilCraft.CONFIG.machines.pipeMaxFlowRate;
    }

    /** 达到流速上限所需的高度差（格）。 */
    public static int fullSpeedHeight() {
        return Math.max(1, maxSpeed() / heightRate());
    }

    public static int speedForHeightDiff(int heightDiff) {
        return PipeNetwork.flowForHeight(heightDiff, heightRate(), maxSpeed());
    }

    @Override
    protected int maxFlowRate() {
        return maxSpeed();
    }

    @Override
    protected int flowPerHeight() {
        return heightRate();
    }

    @Override
    protected boolean isActivePump(BlockPos pos) {
        return this.level.getBlockState(pos).getBlock() instanceof PumpBlock
            && FluidNetworkScanner.isPumpWorking(this.level, pos);
    }

    private final Level level;
    private final Map<BlockPos, List<BlockPos>> adjacency;
    private final Map<BlockPos, ValveState> valves;
    private final Map<BlockPos, Map<Direction, Direction>> faceFlow;
    private final Set<BlockPos> glassPipePositions;
    private final Set<BlockPos> activeGlassPipes = new HashSet<>();
    @Getter
    private final List<FluidEndpoint> endpoints;
    private final List<FluidEndpoint> cauldronEndpoints = new ArrayList<>();
    private final Map<BlockPos, Block> cauldronBlocks = new HashMap<>();
    private final List<FluidEndpoint> entityEndpoints = new ArrayList<>();
    private final Set<PipeEndpoint> disconnectedEntityEndpoints = new HashSet<>();
    private final Set<BlockPos> triggeredSources = new HashSet<>();
    private long triggerGameTime = Long.MIN_VALUE;

    public FluidPipeNetwork(
        Level level,
        Set<BlockPos> parts,
        Map<BlockPos, List<BlockPos>> adjacency,
        Map<BlockPos, ValveState> valves,
        Map<BlockPos, Direction> diodes,
        Map<BlockPos, Map<Direction, Direction>> faceFlow,
        Set<BlockPos> glassPipePositions,
        List<FluidEndpoint> endpoints
    ) {
        super(parts, adjacency, valves, diodes, faceFlow, endpoints);
        this.level = level;
        this.adjacency = adjacency;
        this.valves = valves;
        this.faceFlow = faceFlow;
        this.glassPipePositions = glassPipePositions;
        this.endpoints = endpoints;
        for (FluidEndpoint endpoint : endpoints) {
            if (endpoint.cauldron()) {
                this.cauldronEndpoints.add(endpoint);
                if (endpoint.entity() == null) {
                    this.cauldronBlocks.put(endpoint.containerPos(), level.getBlockState(endpoint.containerPos()).getBlock());
                }
            }
            if (endpoint.entity() != null) {
                this.entityEndpoints.add(endpoint);
            }
        }
    }

    @Override
    protected List<? extends PipeEndpoint.Entry> connectedEntries(PipeEndpoint endpoint) {
        if (!(endpoint instanceof FluidEndpoint mobile) || mobile.entity() == null) {
            return endpoint.entries();
        }
        return mobile.entries().stream().filter(entry -> entry.sideToPipe() != null
            && FluidContainerLookup.isEntityConnectedToPipe(this.level,
                entry.fromPipePos().relative(entry.sideToPipe().getOpposite()), entry.sideToPipe(), mobile.entity())).toList();
    }

    public boolean canReach(FluidEndpoint source, FluidEndpoint target, FluidStack fluid) {
        return this.topology.canReach(source, target, fluid);
    }

    /** 外部容器从指定接入口向下游分配流体。 */
    public void pushFromExternalSource(
        ResourceHandler<FluidResource> srcHandler, BlockPos srcPos, BlockPos entryPipePos, int sourceEffectiveHeight
    ) {
        this.pushExternal(new FluidEndpoint(
            srcPos,
            new FluidEndpoint.Entry(entryPipePos, PipeTopology.directionBetween(srcPos, entryPipePos), sourceEffectiveHeight),
            srcHandler,
            false,
            null
        ));
    }

    /**
     * 持有气体的端点沿允许输出的方向点亮玻璃管道；不要求存在压力差或第二个端点。
     */
    @Override
    protected void updateGasDisplay() {
        if (this.level.isClientSide() || this.glassPipePositions.isEmpty()) {
            return;
        }
        Map<BlockPos, FluidStack> gasPipes = new HashMap<>();
        Map<BlockPos, Float> pipeAlphas = new HashMap<>();
        for (FluidStack gasType : this.gases.collectNetworkGasTypes()) {
            Set<BlockPos> diffusionPipes = this.diffusionPipeSet(gasType);
            if (diffusionPipes.isEmpty()) {
                continue;
            }
            float alphaFill = avgGasAlphaFill(this.gases.gasCandidates(gasType), gasType);
            for (BlockPos pos : diffusionPipes) {
                gasPipes.put(pos, gasType);
                pipeAlphas.put(pos, alphaFill);
            }
        }
        for (BlockPos pos : this.glassPipePositions) {
            if (!(this.level.getBlockEntity(pos) instanceof GlassPipeBlockEntity pipe)) {
                continue;
            }
            FluidStack gas = gasPipes.get(pos);
            if (gas == null) {
                pipe.clearGasDisplay();
                continue;
            }
            BlockState state = this.level.getBlockState(pos);
            EnumSet<Direction> directions = EnumSet.noneOf(Direction.class);
            for (Direction dir : Direction.values()) {
                if (PipeBlock.hasConnectionToward(state, dir)) {
                    directions.add(dir);
                }
            }
            pipe.setGasDisplay(gas, directions, pipeAlphas.getOrDefault(pos, 1.0f));
        }
    }

    /**
     * 计算气体扩散系内参与端点的平均填充率（0..1），
     * 使玻璃管道内气体的透明度与扩散系内储罐的气体透明度保持一致。
     */
    private static float avgGasAlphaFill(List<PipeEndpoint> candidates, FluidStack gasType) {
        double totalRatio = 0;
        int counted = 0;
        for (PipeEndpoint endpoint : candidates) {
            ResourceHandler<FluidResource> handler = endpoint.handler();
            GasPressureSolver.GasStorage storage = GasPressureSolver.gasStorage(handler, gasType);
            if (storage.stored() <= 0) {
                continue;
            }
            double ratio;
            if (handler instanceof GasDisplayFillProvider provider) {
                ratio = Math.clamp(provider.gasDisplayFill(gasType), 0.0F, 1.0F);
            } else {
                long totalCapacity = 0;
                for (int i = 0; i < handler.size(); i++) {
                    totalCapacity += handler.getCapacityAsLong(i, FluidResource.of(gasType));
                }
                if (totalCapacity <= 0) {
                    continue;
                }
                ratio = (double) storage.stored() / totalCapacity;
            }
            totalRatio += ratio;
            counted++;
        }
        if (counted == 0) {
            return 1.0f;
        }
        return (float) Math.min(1.0, totalRatio / counted);
    }

    /**
     * 从实际持有气体的端点出发，复用分配过程的阀门与泵方向约束。
     */
    private Set<BlockPos> diffusionPipeSet(FluidStack gasType) {
        Set<BlockPos> result = new HashSet<>();
        for (PipeEndpoint source : this.ports) {
            if (this.isDisconnected(source) || GasPressureSolver.gasStorage(source.handler(), gasType).stored() <= 0) {
                continue;
            }
            for (PipeEndpoint.Entry entry : this.connectedEntries(source)) {
                if (!this.topology.canDrainFromEntry(entry)) {
                    continue;
                }
                Reachability reach = this.topology.computeReachableCached(entry.fromPipePos(), gasType);
                for (BlockPos pos : reach.pathValves().keySet()) {
                    if (this.glassPipePositions.contains(pos)) result.add(pos);
                }
            }
        }
        return result;
    }

    /**
     * 创造流体储罐（InfinityFluidTank）且当前搭载该气体时视为无限气体源：
     * 存量无限，压力设为最大，持续向网络外扩散气体。
     */
    @Override
    protected boolean isInfiniteGasSource(ResourceHandler<FluidResource> handler, FluidStack fluidType) {
        if (!(handler instanceof CreativeFluidHandler endless) || endless.getResource(0).isEmpty()) {
            return false;
        }
        return FluidStack.isSameFluidSameComponents(FluidTransfers.fluidInTank(endless, 0), fluidType);
    }

    /**
     * 无穷大气压源：处理器实现 {@link InfiniteGasPressureSource} 且当前生效，并且它确实存有该气体时，
     * 视为气压无穷大的源。储量仍然有限——被抽空后与普通端点无异。
     */
    @Override
    protected boolean isInfiniteGasPressureSource(PipeEndpoint endpoint, FluidStack fluidType) {
        return endpoint.handler() instanceof InfiniteGasPressureSource source
            && source.isSupplyingInfiniteGasPressure()
            && !FluidTransfers.matchingFluid(endpoint.handler(), fluidType).isEmpty();
    }

    /**
     * 空创造流体储罐（InfinityFluidTank 且未搭载任何流体）视为无限气体汇：
     * 压力无穷小，任意相连的源都会把气体扩散进去并被销毁。
     */
    @Override
    protected boolean isInfiniteGasSink(ResourceHandler<FluidResource> handler) {
        return handler instanceof CreativeFluidHandler endless && endless.getResource(0).isEmpty();
    }

    @Override
    protected boolean hasInvalidEndpoints() {
        this.disconnectedEntityEndpoints.clear();
        for (FluidEndpoint endpoint : this.entityEndpoints) {
            boolean connected = !this.connectedEntries(endpoint).isEmpty();
            if (!connected) {
                this.disconnectedEntityEndpoints.add(endpoint);
            }
        }
        for (FluidEndpoint endpoint : this.cauldronEndpoints) {
            if (endpoint.entity() != null) {
                continue;
            }
            if (!this.level.isLoaded(endpoint.containerPos())) {
                return true;
            }
            if (!this.level.getBlockState(endpoint.containerPos()).is(this.cauldronBlocks.get(endpoint.containerPos()))) {
                FluidNetworkManager.INSTANCE.markDirty(this.level);
                return true;
            }
            FluidContainerLookup.@Nullable Result container = endpoint.entries().stream()
                .map(entry -> FluidContainerLookup.find(
                    this.level,
                    endpoint.containerPos(),
                    entry.sideToPipe()
                ))
                .filter(result -> result != null && result.cauldron())
                .findFirst()
                .orElse(null);
            if (container == null || !container.cauldron()) {
                FluidNetworkManager.INSTANCE.markDirty(this.level);
                return true;
            }
        }
        return false;
    }

    @Override
    protected boolean isDisconnected(PipeEndpoint endpoint) {
        return this.disconnectedEntityEndpoints.contains(endpoint);
    }

    @Override
    protected void onTransferred(PipeEndpoint source) {
        if (!this.level.isClientSide()) {
            long gameTime = this.level.getGameTime();
            if (this.triggerGameTime != gameTime) {
                this.triggerGameTime = gameTime;
                this.triggeredSources.clear();
            }
            if (!this.triggeredSources.add(source.containerPos())) {
                return;
            }
            TriggerUtil.connectFluidContainers(this.level, source.containerPos());
        }
    }

    /**
     * 在指定玻璃管道上显示流体并登记为"活跃显示"。
     * 活跃集合供 {@link #expireDisplays} 每 tick 过期检测，避免遍历整网络全部玻璃管道。
     */
    private void showFluidOnPipe(
        GlassPipeBlockEntity pipe, BlockPos pos, FluidStack fluid, Set<Direction> directions
    ) {
        pipe.showFluid(fluid, directions);
        this.activeGlassPipes.add(pos);
    }

    /** 清除已过期（流动停止超时）的玻璃管道显示；管道已被破坏的同步从活跃集合移除。 */
    @Override
    protected void expireDisplays() {
        if (this.activeGlassPipes.isEmpty()) {
            return;
        }
        Iterator<BlockPos> iterator = this.activeGlassPipes.iterator();
        while (iterator.hasNext()) {
            BlockPos pos = iterator.next();
            @Nullable BlockEntity blockEntity = this.level.getBlockEntity(pos);
            if (!(blockEntity instanceof GlassPipeBlockEntity pipe) || pipe.checkDisplayExpiry()) {
                iterator.remove();
            }
        }
    }

    /** 当前显示中的玻璃管道位置快照（供管理器网络重建时迁移活跃状态）。 */
    public Set<BlockPos> activeDisplayPositions() {
        return new HashSet<>(this.activeGlassPipes);
    }

    /** 网络重建后，重新登记仍属于本网络的活跃显示管道，以继续由其过期检测负责清理。 */
    public void reacquireActiveDisplay(BlockPos pos) {
        this.activeGlassPipes.add(pos);
    }

    @Override
    protected void showFluidAlongPipePath(
        FluidStack fluid, PipeEndpoint source, PipeEndpoint target,
        PipeEndpoint.Entry sourceEntry, PipeEndpoint.Entry targetEntry, @Nullable Reachability reach
    ) {
        if (this.level.isClientSide() || this.glassPipePositions.isEmpty()) {
            return;
        }
        BlockPos sourcePipe = sourceEntry.fromPipePos();
        BlockPos targetPipe = targetEntry.fromPipePos();
        List<BlockPos> path = reach == null
            ? this.undirectedPipePath(sourcePipe, targetPipe)
            : this.directionalPipePath(sourcePipe, targetPipe, reach);
        List<BlockPos> glassPath = new ArrayList<>();
        for (BlockPos pos : path) {
            if (this.glassPipePositions.contains(pos)) {
                glassPath.add(pos);
            }
        }
        if (glassPath.isEmpty()) {
            return;
        }
        Map<BlockPos, EnumSet<Direction>> displayDirections = this.displayDirectionsByPipe(path, source, target);
        for (BlockPos pos : glassPath) {
            if (this.level.getBlockEntity(pos) instanceof GlassPipeBlockEntity pipe) {
                this.showFluidOnPipe(pipe, pos, fluid, displayDirections.getOrDefault(pos, EnumSet.noneOf(Direction.class)));
            }
        }
    }

    @Override
    protected void showFluidBlockedAtSource(PipeEndpoint source) {
        if (this.level.isClientSide() || this.glassPipePositions.isEmpty()) {
            return;
        }
        ResourceHandler<FluidResource> handler = source.handler();
        for (int tankIdx = 0; tankIdx < handler.size(); tankIdx++) {
            FluidStack stored = FluidTransfers.fluidInTank(handler, tankIdx);
            if (stored.isEmpty()) {
                continue;
            }
            for (PipeEndpoint.Entry entry : this.connectedEntries(source)) {
                if (entry.sideToPipe() == null) {
                    continue;
                }
                BlockPos pipe = entry.fromPipePos();
                Direction toContainer = entry.sideToPipe().getOpposite();
                @Nullable Map<Direction, Direction> faces = this.faceFlow.get(pipe);
                Direction allowed = faces == null ? null : faces.get(toContainer);
                if (allowed != null && allowed == toContainer && this.glassPipePositions.contains(pipe)
                    && this.level.getBlockEntity(pipe) instanceof GlassPipeBlockEntity glassPipe) {
                    this.showFluidOnPipe(glassPipe, pipe, stored, Set.of(toContainer));
                }
            }
            return;
        }
    }

    @Override
    protected void showFluidToBlockedPart(FluidStack fluid, PipeEndpoint source, FluidStack fluidType) {
        if (this.level.isClientSide() || this.glassPipePositions.isEmpty() || (this.faceFlow.isEmpty() && this.valves.isEmpty())) {
            return;
        }
        BlockedPath blockedPath = this.findBlockedPartPath(source, fluidType, fluid);
        if (blockedPath == null) {
            return;
        }
        this.showFluidAlongBlockedPath(fluid, source, blockedPath);
    }

    @Nullable
    private BlockedPath findBlockedPartPath(PipeEndpoint source, FluidStack fluidType, FluidStack fluid) {
        PipeEndpoint.Entry sourceEntry = this.liquids.sourceEntry(source, fluid);
        if (this.topology.valvesAt(sourceEntry.fromPipePos(), fluid, List.of()) == null) {
            return null;
        }
        List<PipeEndpoint> targets = this.lowerFillableTargetsIgnoringReachability(source, fluidType, fluid);
        if (targets.isEmpty()) {
            return null;
        }
        Set<BlockPos> targetPipes = new HashSet<>();
        for (PipeEndpoint target : targets) {
            this.connectedEntries(target).forEach(entry -> targetPipes.add(entry.fromPipePos()));
        }
        Set<BlockPos> visitedOpen = new HashSet<>();
        Set<BlockPos> visitedBlocked = new HashSet<>();
        Deque<BlockedSearchState> queue = new ArrayDeque<>();
        BlockPos start = sourceEntry.fromPipePos();
        visitedOpen.add(start);
        queue.add(new BlockedSearchState(List.of(start), null, null));
        while (!queue.isEmpty()) {
            BlockedSearchState state = queue.poll();
            List<BlockPos> path = state.path();
            BlockPos current = path.getLast();
            BlockPos previous = path.size() < 2 ? null : path.get(path.size() - 2);
            @Nullable BlockedPath blockedEndpoint = this.blockedEndpointPath(path, targets, current);
            if (blockedEndpoint != null) {
                return blockedEndpoint;
            }
            for (BlockPos next : this.adjacency.getOrDefault(current, List.of())) {
                BlockedFaceValve blocked = this.topology.blocksFaceFlow(current, next)
                    ? this.blockedFaceValve(current, next)
                    : null;
                if (blocked == null) {
                    blocked = this.blockedControlValve(current, next, fluid);
                }
                if (this.topology.blocksDiodeFlow(current, previous, next)) {
                    continue;
                }
                if (blocked == null && this.topology.valvesAt(next, fluid, List.of()) == null) {
                    continue;
                }
                BlockPos blockedPos = state.blockedPos();
                Direction blockedFace = state.blockedFace();
                if (blocked != null && blockedPos == null) {
                    blockedPos = blocked.pos();
                    blockedFace = blocked.face();
                }
                boolean hasBlocked = blockedPos != null;
                Set<BlockPos> visited = hasBlocked ? visitedBlocked : visitedOpen;
                if (!visited.add(next)) {
                    continue;
                }
                List<BlockPos> nextPath = new ArrayList<>(path);
                nextPath.add(next);
                if (hasBlocked && targetPipes.contains(next)) {
                    return new BlockedPath(trimPathToBlockedPos(nextPath, blockedPos), blockedPos, blockedFace);
                }
                queue.add(new BlockedSearchState(nextPath, blockedPos, blockedFace));
            }
        }
        return null;
    }

    private List<PipeEndpoint> lowerFillableTargetsIgnoringReachability(
        PipeEndpoint source, FluidStack fluidType, FluidStack stored
    ) {
        List<PipeEndpoint> targets = new ArrayList<>();
        for (PipeEndpoint endpoint : this.ports) {
            if (this.canTargetIgnoringReachability(source, fluidType, endpoint, stored)) {
                targets.add(endpoint);
            }
        }
        return targets;
    }

    private boolean canTargetIgnoringReachability(
        PipeEndpoint source, FluidStack fluidType, PipeEndpoint target, FluidStack stored
    ) {
        if (this.isDisconnected(source)
            || this.isDisconnected(target)
            || target == source
            || target.effectiveHeight() >= source.effectiveHeight()) {
            return false;
        }
        if (target.handler().equals(source.handler())) {
            return false;
        }
        if (source.requiresFullTransfer() || target.requiresFullTransfer()) {
            return this.liquids.fullTransferAmount(source, fluidType, target, stored) > 0;
        }
        return FluidTransfers.simulateFill(target.handler(), stored.copyWithAmount(1)) > 0;
    }

    @Nullable
    private BlockedPath blockedEndpointPath(List<BlockPos> path, List<PipeEndpoint> targets, BlockPos pipe) {
        @Nullable Map<Direction, Direction> faces = this.faceFlow.get(pipe);
        if (faces == null) {
            return null;
        }
        for (PipeEndpoint target : targets) {
            for (PipeEndpoint.Entry entry : this.connectedEntries(target)) {
                if (!entry.fromPipePos().equals(pipe) || entry.sideToPipe() == null) {
                    continue;
                }
                Direction toContainer = entry.sideToPipe().getOpposite();
                @Nullable Direction allowed = faces.get(toContainer);
                if (allowed != null && allowed != toContainer) {
                    return new BlockedPath(path, pipe, toContainer);
                }
            }
        }
        return null;
    }

    private static List<BlockPos> trimPathToBlockedPos(List<BlockPos> path, BlockPos blockedPos) {
        int blockedIndex = path.indexOf(blockedPos);
        if (blockedIndex < 0) {
            return path;
        }
        return new ArrayList<>(path.subList(0, blockedIndex + 1));
    }

    /**
     * 控制阀阻断判定：沿 {@code cur → next} 移动时，只要<b>任一端的控制阀</b>不放行
     * （白名单拒绝 / 红石锁定或本 tick 预算耗尽 → {@code remaining() == 0}），流体就无法
     * 穿过这段边，阻断位置记为 {@code cur}。
     *
     * <p>必须同时检查 {@code cur} 端：当源接管口本身就是控制阀（控制阀紧贴容器）时，
     * 搜索从阀上出发，若只检查 {@code next} 端，会先穿进输出侧管道、之后折返才发现阻断，
     * 导致阻断路径错误地包含输出侧管道（流体渲染到阀门另一侧）。
     */
    @Nullable
    private BlockedFaceValve blockedControlValve(BlockPos cur, BlockPos next, FluidStack fluid) {
        @Nullable FlowValve nextValve = this.valves.get(next);
        if (nextValve != null && blocksFlow(nextValve, fluid)) {
            return valveBlockedAt(cur, next);
        }
        @Nullable FlowValve curValve = this.valves.get(cur);
        if (curValve != null && blocksFlow(curValve, fluid)) {
            return valveBlockedAt(cur, next);
        }
        return null;
    }

    /** 阀门是否放行 {@code fluid}：白名单允许且本 tick 剩余预算 > 0。 */
    private static boolean blocksFlow(FlowValve valve, FluidStack fluid) {
        return !valve.allows(FluidResource.of(fluid)) || valve.remaining() <= 0;
    }

    @Nullable
    private static BlockedFaceValve valveBlockedAt(BlockPos cur, BlockPos next) {
        @Nullable Direction direction = PipeTopology.directionBetween(cur, next);
        return direction == null ? null : new BlockedFaceValve(cur, direction);
    }

    @Nullable
    private BlockedFaceValve blockedFaceValve(BlockPos cur, BlockPos next) {
        @Nullable Direction direction = PipeTopology.directionBetween(cur, next);
        if (direction == null) {
            return null;
        }
        @Nullable Map<Direction, Direction> curFaces = this.faceFlow.get(cur);
        if (curFaces != null) {
            @Nullable Direction allowed = curFaces.get(direction);
            if (allowed != null && allowed != direction) {
                return new BlockedFaceValve(cur, direction);
            }
        }
        @Nullable Map<Direction, Direction> nextFaces = this.faceFlow.get(next);
        if (nextFaces != null) {
            @Nullable Direction allowed = nextFaces.get(direction.getOpposite());
            if (allowed != null && allowed != direction) {
                return new BlockedFaceValve(cur, direction);
            }
        }
        return null;
    }

    /**
     * 流动被阀门/控制阀阻断时，流体停留在源容器中，玻璃管道内显示流体淤积到阻断位置
     * （阀体所在的那段臂）：把阻断位置的方向加入该管道的显示方向，使流体"渲染到止逆阀位置"。
     *
     * <p>若阻断位置的止逆阀已被红石反转（{@code powered}），流体应截止到翻转后的阀体位置——
     * 即清除该阀所在管道的流体渲染；其余管道仍渲染流体直到阀前。
     */
    private void showFluidAlongBlockedPath(FluidStack fluid, PipeEndpoint source, BlockedPath blockedPath) {
        List<BlockPos> path = blockedPath.path();
        BlockPos blockedPos = blockedPath.blockedPos();
        boolean clearBlockedPipe = blockedPos != null
            && this.level.getBlockEntity(blockedPos) instanceof AbstractPipeBlockEntity valveBe
            && valveBe.isPowered();
        Map<BlockPos, EnumSet<Direction>> displayDirections = this.displayDirectionsByPipe(path, source, null);
        if (!clearBlockedPipe) {
            displayDirections.computeIfAbsent(blockedPos, key -> EnumSet.noneOf(Direction.class))
                .add(blockedPath.blockedFace());
        }
        for (BlockPos pos : path) {
            if (!this.glassPipePositions.contains(pos)) {
                continue;
            }
            if (this.level.getBlockEntity(pos) instanceof GlassPipeBlockEntity pipe) {
                if (clearBlockedPipe && pos.equals(blockedPos)) {
                    pipe.clearDisplay();
                    this.activeGlassPipes.remove(pos);
                } else {
                    this.showFluidOnPipe(pipe, pos, fluid,
                        displayDirections.getOrDefault(pos, EnumSet.noneOf(Direction.class)));
                }
            }
        }
    }

    private Map<BlockPos, EnumSet<Direction>> displayDirectionsByPipe(
        List<BlockPos> path, PipeEndpoint source, @Nullable PipeEndpoint target
    ) {
        Map<BlockPos, EnumSet<Direction>> directions = new HashMap<>();
        for (BlockPos pos : path) {
            directions.put(pos, EnumSet.noneOf(Direction.class));
        }
        for (int i = 1; i < path.size(); i++) {
            addPipePathDirections(directions, path.get(i - 1), path.get(i));
        }
        this.addEndpointDirection(directions, source);
        if (target != null) {
            this.addEndpointDirection(directions, target);
        }
        return directions;
    }

    private static void addPipePathDirections(
        Map<BlockPos, EnumSet<Direction>> directions, BlockPos first, BlockPos second
    ) {
        @Nullable Direction direction = PipeTopology.directionBetween(first, second);
        if (direction == null) {
            return;
        }
        directions.computeIfAbsent(first, key -> EnumSet.noneOf(Direction.class)).add(direction);
        directions.computeIfAbsent(second, key -> EnumSet.noneOf(Direction.class)).add(direction.getOpposite());
    }

    private void addEndpointDirection(
        Map<BlockPos, EnumSet<Direction>> directions, PipeEndpoint endpoint
    ) {
        for (PipeEndpoint.Entry entry : this.connectedEntries(endpoint)) {
            if (entry.sideToPipe() == null) {
                continue;
            }
            EnumSet<Direction> pipeDirections = directions.get(entry.fromPipePos());
            if (pipeDirections != null) {
                pipeDirections.add(entry.sideToPipe().getOpposite());
            }
        }
    }

    private List<BlockPos> directionalPipePath(BlockPos sourcePipe, BlockPos targetPipe, Reachability reach) {
        if (!reach.pathValves().containsKey(targetPipe)) {
            return List.of();
        }
        Set<BlockPos> seen = new HashSet<>();
        Deque<BlockPos> path = new ArrayDeque<>();
        BlockPos current = targetPipe;
        while (current != null && seen.add(current)) {
            path.addFirst(current);
            if (current.equals(sourcePipe)) {
                return new ArrayList<>(path);
            }
            current = reach.cameFrom().get(current);
        }
        return List.of();
    }

    private List<BlockPos> undirectedPipePath(BlockPos start, BlockPos target) {
        final Set<BlockPos> visited = new HashSet<>();
        final Deque<List<BlockPos>> queue = new ArrayDeque<>();
        visited.add(start);
        queue.add(List.of(start));
        while (!queue.isEmpty()) {
            List<BlockPos> path = queue.poll();
            BlockPos current = path.getLast();
            if (current.equals(target)) {
                return path;
            }
            for (BlockPos next : this.adjacency.getOrDefault(current, List.of())) {
                if (!visited.add(next)) {
                    continue;
                }
                List<BlockPos> nextPath = new ArrayList<>(path);
                nextPath.add(next);
                queue.add(nextPath);
            }
        }
        return start.equals(target) ? List.of(start) : List.of(start, target);
    }

    private record BlockedPath(List<BlockPos> path, BlockPos blockedPos, Direction blockedFace) {
    }

    private record BlockedFaceValve(BlockPos pos, Direction face) {
    }

    private record BlockedSearchState(
        List<BlockPos> path, @Nullable BlockPos blockedPos, @Nullable Direction blockedFace
    ) {
    }
}
