package dev.dubhe.anvilcraft.block;

import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.network.RedstoneWirePowerSyncPacket;
import it.unimi.dsi.fastutil.booleans.BooleanArrayList;
import it.unimi.dsi.fastutil.bytes.ByteArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.Long2ByteOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ObserverBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * 按维度维护无衰减红石导线的连通网络、连接拓扑和信号缓存。
 *
 * <p>每个 {@link Network} 代表当前已加载区块中的一个连通分量。Manager 只在拓扑改变时重新搜索导线，
 * 普通信号变化则复用缓存的开放端点采样最大输入，再把同一强度同步到客户端。</p>
 *
 * <p>网络和功率数据都是可由世界状态重建的运行时缓存；只有玩家手动编辑的少量端口覆盖单独写入存档。</p>
 */
public final class RedstoneWireNetworkManager {
    /** 单张网络允许缓存的最大导线数，防止恶意或异常拓扑耗尽服务器时间和内存。 */
    private static final int MAX_NETWORK_SIZE = 65536;
    /** 单次调用允许处理的最大级联轮数，剩余脏数据留到 tick 继续收敛。 */
    private static final int MAX_SETTLING_PASSES = 16;
    /** 超大网络警告的最小间隔，单位为游戏刻。 */
    private static final long OVERFLOW_WARNING_INTERVAL = 1200;
    /** ServerLevel 没有稳定值语义，按对象身份隔离不同维度实例的运行时缓存。 */
    private static final Map<ServerLevel, LevelNetworks> LEVELS = new IdentityHashMap<>();
    /** 标记当前线程正在采样外部输入，使导线在采样期间不返回自己上一轮的输出。 */
    private static final ThreadLocal<Boolean> SUPPRESS_SIGNAL = ThreadLocal.withInitial(() -> false);

    private RedstoneWireNetworkManager() {
    }

    /** 标记某个位置附近的导线连接关系已经变化。 */
    public static void topologyChanged(Level level, BlockPos pos) {
        if (level instanceof ServerLevel serverLevel) {
            // 客户端只消费同步后的方块状态，拓扑的权威计算必须集中在服务端。
            RedstoneWireNetworkManager.state(serverLevel).requestTopologyUpdate(pos.asLong());
        }
    }

    /** 蓝图批量恢复端口和功率缓存，初始化期间不改写外观、不通知红石元件。 */
    public static void restoreBlueprint(ServerLevel level, Map<BlockPos, BlockState> wires) {
        if (wires.isEmpty()) return;
        LevelNetworks networks = RedstoneWireNetworkManager.state(level);
        boolean previous = networks.restoringBlueprint;
        networks.restoringBlueprint = true;
        try {
            for (Map.Entry<BlockPos, BlockState> entry : wires.entrySet()) {
                BlockPos pos = entry.getKey();
                BlockState blueprint = entry.getValue();
                if (!(blueprint.getBlock() instanceof RedstoneWireBlock) || !level.getBlockState(pos).equals(blueprint)) continue;
                long packed = pos.asLong();
                int visible = 0;
                for (int index = 0; index < RedstoneWireBlock.CONNECTION_PROPERTIES.size(); index++) {
                    var side = blueprint.getValue(RedstoneWireBlock.CONNECTION_PROPERTIES.get(index));
                    boolean connected = side.isConnected();
                    if (connected) visible |= 1 << index;
                    networks.connectionOverrides.setHidden(packed, index, !connected);
                    // 平面端口旁已有斜角目标时，恢复蓝图外观需要保留手动收回状态。
                    var corner = side == RedstoneWireBlock.ConnectionType.SIDE
                        && !RedstoneWireBlock.hasCornerConnection(level, pos, blueprint, index)
                        ? RedstoneWireBlock.ConnectionType.NONE : side;
                    networks.connectionOverrides.setCorner(packed, index, corner);
                }
                networks.connectionOverrides.setForcedMask(packed, visible);
                networks.rememberAdjacentObservers(pos);
                networks.topologySeeds.add(packed);
            }
            networks.runUpdates();
        } finally {
            networks.restoringBlueprint = previous;
        }
    }

    /** 根据邻居变化的类型，为该位置安排拓扑重建或信号重算。 */
    public static void neighborChanged(
        Level level,
        BlockPos pos,
        Block neighborBlock,
        @Nullable BlockPos neighborPos
    ) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        LevelNetworks state = RedstoneWireNetworkManager.state(serverLevel);
        if (state.applyingTopology && neighborBlock instanceof RedstoneWireBlock) {
            // connectionState 写回外观会触发导线间邻居通知；此时拓扑已由当前重建过程掌握，继续响应会递归重建。
            return;
        }
        long packedPos = pos.asLong();
        Network network = state.networkAt(packedPos);
        if (network == null || !network.valid) {
            // 新加载、刚放置或已经失效的位置没有可信缓存，只能从该点重新发现连通分量。
            if (neighborPos == null) {
                state.rememberAdjacentObservers(pos);
            } else if (RedstoneWireNetworkManager.hasChunk(serverLevel, neighborPos)
                       && level.getBlockState(neighborPos).is(Blocks.OBSERVER)) {
                // 先记录侦测器区块，确保本轮首次建网不会跳过其邻居扫描。
                state.rememberObserver(neighborPos);
            }
            state.requestTopologyUpdate(packedPos);
            return;
        }
        Node node = network.nodeAt(packedPos);
        BlockState blockState = level.getBlockState(pos);
        if (node == null || !(blockState.getBlock() instanceof RedstoneWireBlock block)) {
            state.requestTopologyUpdate(packedPos);
            return;
        }

        if (neighborPos == null) {
            state.refreshAdjacentObservers(network, pos);
        } else {
            BlockState neighborState = level.getBlockState(neighborPos);
            if (neighborBlock == Blocks.OBSERVER
                || network.observers != null && network.observers.contains(neighborPos.asLong())
                || neighborState.is(Blocks.OBSERVER)) {
                // 侦测器不参与导线拓扑；只维护单个索引项，避免为放置、旋转或移除侦测器重建整网。
                state.refreshObserver(network, neighborPos, neighborState);
            }
        }

        if (block.connectionState(level, pos, blockState, node.connections) != blockState) {
            // 方块外观与缓存连接不一致，说明期间发生了未被捕获的几何变化。
            state.requestTopologyUpdate(packedPos);
            return;
        }
        if (neighborPos == null) {
            var current = RedstoneWireBlock.findConnections(level, pos, blockState);
            if (!RedstoneWireNetworkManager.connectionsEqual(node.connections, current)) {
                state.requestTopologyUpdate(packedPos);
            } else if (!network.overflow) {
                state.requestSignalUpdate(network);
            }
            return;
        }
        if (!RedstoneWireNetworkManager.mayAffectWireTopology(pos, neighborPos, blockState, node.connections)) {
            if (!network.overflow) {
                // 与任何内部连接无关的邻居只能改变端点输入，复用拓扑直接重算信号即可。
                state.requestSignalUpdate(network);
            }
            return;
        }

        var current = RedstoneWireBlock.findConnections(level, pos, blockState);
        if (!RedstoneWireNetworkManager.connectionsEqual(node.connections, current)) {
            state.requestTopologyUpdate(packedPos);
        } else if (!network.overflow) {
            // 邻居位于潜在连接方向，但实际连接数组没有变化，最终仍只需刷新输入值。
            state.requestSignalUpdate(network);
        }
    }

    /** 在服务端 tick 末尾继续处理上一轮因收敛上限而留下的更新。 */
    public static void tick() {
        for (LevelNetworks state : RedstoneWireNetworkManager.LEVELS.values()) {
            state.tick();
        }
    }

    /** 世界卸载时释放该维度的全部派生缓存。 */
    public static void clear(ServerLevel level) {
        RedstoneWireNetworkManager.LEVELS.remove(level);
    }

    /** 将指定区块中当前已求值的导线功率发送给刚开始观察该区块的玩家。 */
    public static void syncChunk(ServerPlayer player, ServerLevel level, ChunkAccess chunk) {
        LevelNetworks state = RedstoneWireNetworkManager.state(level);
        state.runUpdates();
        for (RedstoneWirePowerSyncPacket packet : state.createChunkSync(chunk.getPos())) {
            PacketDistributor.sendToPlayer(player, packet);
        }
    }

    /** 清除已移除导线的持久化端口覆盖和客户端功率缓存。 */
    public static void wireRemoved(Level level, BlockPos pos) {
        if (level instanceof ServerLevel serverLevel) {
            RedstoneWireNetworkManager.state(serverLevel).connectionOverrides.clear(pos.asLong());
            PacketDistributor.sendToPlayersTrackingChunk(
                serverLevel,
                ChunkPos.containing(pos),
                new RedstoneWirePowerSyncPacket(
                    ChunkPos.containing(pos).pack(),
                    false,
                    List.of(new RedstoneWirePowerSyncPacket.PowerGroup(0, new int[]{RedstoneWirePowerSyncPacket.pack(pos)}))
                )
            );
        }
    }

    /** 扫描新加载区块中的导线，并将它们作为待建网种子。 */
    public static void chunkLoaded(ServerLevel level, ChunkAccess chunk) {
        LevelNetworks state = RedstoneWireNetworkManager.state(level);
        // 只扫描区块自己的方块，避免加载事件为了找网络而同步加载相邻区块。
        chunk.findBlocks(
            blockState -> blockState.getBlock() instanceof RedstoneWireBlock || blockState.is(Blocks.OBSERVER),
            (pos, blockState) -> {
                if (blockState.getBlock() instanceof RedstoneWireBlock) {
                    state.topologySeeds.add(pos.asLong());
                } else {
                    // 观察者所在区块可能独立于导线区块卸载、重载；已有网络无需因此重建。
                    state.indexObserver(pos, blockState);
                }
            }
        );
    }

    /** 区块卸载时移除其中节点，并重建仍处于加载状态的网络部分。 */
    public static void chunkUnloaded(ServerLevel level, ChunkPos chunkPos) {
        LevelNetworks state = RedstoneWireNetworkManager.LEVELS.get(level);
        if (state != null) {
            state.chunkUnloaded(chunkPos.pack());
        }
    }

    /** 返回当前线程是否正在屏蔽自定义导线的信号输出。 */
    public static boolean isSuppressingSignal() {
        return RedstoneWireNetworkManager.SUPPRESS_SIGNAL.get();
    }

    static boolean mayHaveCornerWire(ServerLevel level, BlockPos cornerPos) {
        LevelNetworks networks = RedstoneWireNetworkManager.LEVELS.get(level);
        if (networks == null) {
            return false;
        }
        // 刚加载的种子和正在重建的网络可能尚未登记区块，此时仍按实际方块查询。
        if (networks.applyingTopology || !networks.topologySeeds.isEmpty()) {
            return true;
        }
        if (networks.byChunk.isEmpty()) {
            return false;
        }
        int minX = SectionPos.blockToSectionCoord(cornerPos.getX() - 1);
        int maxX = SectionPos.blockToSectionCoord(cornerPos.getX() + 1);
        int minZ = SectionPos.blockToSectionCoord(cornerPos.getZ() - 1);
        int maxZ = SectionPos.blockToSectionCoord(cornerPos.getZ() + 1);
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                if (networks.byChunk.containsKey(ChunkPos.pack(x, z))) {
                    return true;
                }
            }
        }
        return false;
    }

    /** 获取已缓存的四向连接；客户端、溢出网络或尚未建网时返回 {@code null}。 */
    static RedstoneWireBlock.@Nullable Connection @Nullable [] getConnections(BlockGetter level, BlockPos pos) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return null;
        }
        LevelNetworks state = RedstoneWireNetworkManager.LEVELS.get(serverLevel);
        if (state == null) {
            return null;
        }
        Network network = state.networkAt(pos.asLong());
        // 溢出网络的节点集合不完整，使用其连接缓存会把截断边界误判为开放端点。
        Node node = network == null || !network.valid || network.overflow ? null : network.nodeAt(pos.asLong());
        return node == null ? null : node.connections;
    }

    /** 返回玩家为指定导线强制保留的开放端口掩码。 */
    static int getForcedTerminalMask(BlockGetter level, BlockPos pos) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return 0;
        }
        return RedstoneWireNetworkManager.state(serverLevel).connectionOverrides.forcedMask(pos.asLong());
    }

    /** 返回玩家为指定导线强制隐藏并断开的端口掩码。 */
    static int getHiddenConnectionMask(BlockGetter level, BlockPos pos) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return 0;
        }
        return RedstoneWireNetworkManager.state(serverLevel).connectionOverrides.hiddenMask(pos.asLong());
    }

    static int getExtendedMask(BlockGetter level, BlockPos pos) {
        return level instanceof ServerLevel serverLevel
            ? RedstoneWireNetworkManager.state(serverLevel).connectionOverrides.extendedMask(pos.asLong()) : 0;
    }

    static int getRetractedMask(BlockGetter level, BlockPos pos) {
        return level instanceof ServerLevel serverLevel
            ? RedstoneWireNetworkManager.state(serverLevel).connectionOverrides.retractedMask(pos.asLong()) : 0;
    }

    static boolean toggleCorner(Level level, BlockPos pos, BlockState state, int index) {
        var type = state.getValue(RedstoneWireBlock.CONNECTION_PROPERTIES.get(index));
        if (type != RedstoneWireBlock.ConnectionType.SIDE && !type.isExtended()) {
            return false;
        }
        if (!(level instanceof ServerLevel serverLevel)) {
            return level.isClientSide();
        }
        LevelNetworks networks = RedstoneWireNetworkManager.state(serverLevel);
        long packed = pos.asLong();
        Direction tangent = RedstoneWireBlock.getLocalDirection(state.getValue(RedstoneWireBlock.ATTACHMENT), index);
        if (!type.isExtended() && (RedstoneWireBlock.isCornerBlocked(level, pos, tangent)
            || RedstoneWireBlock.isPortHidden(level, pos, index)
            || RedstoneWireBlock.findConnection(level, pos, state, index) != null)) {
            return false;
        }
        var corner = RedstoneWireBlock.ConnectionType.CORNER_PINNED;
        if (type.isExtended()) {
            corner = RedstoneWireBlock.hasCornerConnection(level, pos, state, index)
                ? RedstoneWireBlock.ConnectionType.SIDE : RedstoneWireBlock.ConnectionType.NONE;
        }
        networks.connectionOverrides.setCorner(packed, index, corner);
        networks.requestTopologyUpdate(packed);
        return true;
    }

    /** 按点击方向切换开放端口或导线间连接；客户端只进行成功预测。 */
    static boolean editConnection(
        Level level,
        BlockPos pos,
        BlockState blockState,
        int index,
        boolean onConnectionSegment,
        int turnIndex
    ) {
        if (level.isClientSide()) {
            // 客户端没有持久化覆盖数据，只按当前可见形状预测交互是否命中了线段或空侧。
            return !blockState.getValue(RedstoneWireBlock.CONNECTION_PROPERTIES.get(index)).isConnected()
                || onConnectionSegment;
        }
        if (!(level instanceof ServerLevel serverLevel)) {
            return false;
        }
        return RedstoneWireNetworkManager.state(serverLevel).editConnection(pos, blockState, index, onConnectionSegment, turnIndex);
    }

    /** 改挂面等操作会改变局部方向定义，因此必须清除旧端口覆盖。 */
    static void clearConnectionOverrides(Level level, BlockPos pos) {
        if (level instanceof ServerLevel serverLevel) {
            RedstoneWireNetworkManager.state(serverLevel).connectionOverrides.clear(pos.asLong());
        }
    }

    /**
     * 返回网络可以安全输出给原版红石粉的信号强度。
     *
     * <p>服务端使用网络缓存；客户端使用已同步的总功率作为显示期回退值。</p>
     */
    static int getNonDustPower(BlockGetter level, BlockPos pos, int clientFallback) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return clientFallback;
        }
        Network network = RedstoneWireNetworkManager.state(serverLevel).getOrBuildNetwork(pos.asLong());
        return network == null || !network.valid || network.overflow ? 0 : network.nonDustPower;
    }

    /** 为服务端提示查询返回非红石粉输入强度，必要时同步建立当前位置的网络。 */
    public static int getNonDustPower(ServerLevel level, BlockPos pos) {
        LevelNetworks state = RedstoneWireNetworkManager.state(level);
        Network network = state.getOrBuildNetwork(pos.asLong());
        return network == null || !network.valid || network.overflow ? 0 : network.nonDustPower;
    }

    /**
     * 返回服务端网络或客户端同步缓存中的当前总功率。
     *
     * <p>服务端返回权威网络值，客户端返回最近一次从服务端收到的值；附属模组可以使用同一个查询，
     * 不再读取已经移除的方块状态属性。</p>
     */
    public static int getPower(BlockGetter level, BlockPos pos) {
        if (level instanceof ServerLevel serverLevel) {
            return RedstoneWireNetworkManager.getPower(serverLevel, pos);
        }
        if (level instanceof Level clientLevel && clientLevel.isClientSide()) {
            return RedstoneWireClientPowerCache.get(clientLevel, pos);
        }
        return 0;
    }

    /** 为服务端红石查询返回总输入强度，必要时同步建立当前位置的网络。 */
    public static int getPower(ServerLevel level, BlockPos pos) {
        Network network = RedstoneWireNetworkManager.state(level).getOrBuildNetwork(pos.asLong());
        return network == null || !network.valid ? 0 : network.totalPower;
    }

    /** 首次求值完成前的缓存零值不代表断电，边沿检测应等待端点更新后再读取。 */
    public static boolean isPowerReady(Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel serverLevel)) return false;
        Network network = RedstoneWireNetworkManager.state(serverLevel).getOrBuildNetwork(pos.asLong());
        return network != null && network.valid && !network.needsPowerSync;
    }

    private static LevelNetworks state(ServerLevel level) {
        // 网络缓存无需持久化；LevelNetworks 首次访问时同时惰性取得该维度的稀疏端口覆盖数据。
        return RedstoneWireNetworkManager.LEVELS.computeIfAbsent(level, LevelNetworks::new);
    }

    private static boolean hasChunk(ServerLevel level, BlockPos pos) {
        return level.hasChunk(
            SectionPos.blockToSectionCoord(pos.getX()),
            SectionPos.blockToSectionCoord(pos.getZ())
        );
    }

    /** 比较两组连接是否指向相同节点并采用相同显示形态。 */
    private static boolean connectionsEqual(
        RedstoneWireBlock.@Nullable Connection[] first,
        RedstoneWireBlock.@Nullable Connection[] second
    ) {
        for (int index = 0; index < first.length; index++) {
            var a = first[index];
            var b = second[index];
            if (a == b) {
                continue;
            }
            // 连接搜索使用固定方向枚举顺序，positions 数组顺序稳定，可以直接逐项比较而无需构造集合。
            if (a == null || b == null || a.side() != b.side() || !Arrays.equals(a.positions(), b.positions())) {
                return false;
            }
        }
        return true;
    }

    /** 快速判断一次邻居通知是否可能改变内部导线连接。 */
    private static boolean mayAffectWireTopology(
        BlockPos pos,
        BlockPos neighborPos,
        BlockState state,
        RedstoneWireBlock.@Nullable Connection[] connections
    ) {
        int dx = neighborPos.getX() - pos.getX();
        int dy = neighborPos.getY() - pos.getY();
        int dz = neighborPos.getZ() - pos.getZ();
        if (Math.abs(dx) + Math.abs(dy) + Math.abs(dz) != 1) {
            // 非直接邻居通知不满足常规假设，保守地允许完整连接复查。
            return true;
        }
        Direction neighborDirection = Direction.getNearest(dx, dy, dz, null);
        if (neighborDirection == null) {
            return true;
        }
        Direction attachment = state.getValue(RedstoneWireBlock.ATTACHMENT);
        if (neighborDirection.getAxis() == attachment.getAxis()) {
            // 支撑面和外侧空间会影响存活或爬升条件，即使它们不属于四个切向端点。
            return true;
        }
        int index = RedstoneWireBlock.getLocalIndex(attachment, neighborDirection);
        // 已有内部连接的方向可能因邻居变化断开；开放且无连接的其他方向只可能改变外部输入。
        return index < 0 || connections[index] != null;
    }

    /** 单个服务端维度中的全部导线网络状态。 */
    private static final class LevelNetworks {
        private final ServerLevel level;
        private final RedstoneWireConnectionOverrides connectionOverrides;
        /** 从导线位置直接定位所属网络，避免每次信号查询重新遍历连通分量。 */
        private final Long2ObjectOpenHashMap<Network> byWire = new Long2ObjectOpenHashMap<>();
        /** 反向记录每个区块涉及的网络，用于区块卸载时精确失效。 */
        private final Long2ObjectOpenHashMap<ObjectOpenHashSet<Network>> byChunk = new Long2ObjectOpenHashMap<>();
        /** 需要重新发现拓扑的位置种子。 */
        private final LongOpenHashSet topologySeeds = new LongOpenHashSet();
        /** 拓扑仍有效、只需重新采样输入的网络。 */
        private final ObjectOpenHashSet<Network> dirtySignals = new ObjectOpenHashSet<>();
        /** 当前已加载且曾扫描到原版侦测器的区块，用于跳过绝大多数无关邻居查询。 */
        private final LongOpenHashSet observerChunks = new LongOpenHashSet();
        /** 防止写回连接外观产生的导线邻居通知再次触发拓扑重建。 */
        private boolean applyingTopology;

        /** 防止邻居通知重入更新循环；重入请求只加入集合，由外层循环合并处理。 */
        private boolean processingUpdates;
        private boolean restoringBlueprint;
        private long lastOverflowWarning = Long.MIN_VALUE;

        private LevelNetworks(ServerLevel level) {
            this.level = level;
            this.connectionOverrides = RedstoneWireConnectionOverrides.get(level);
        }

        private @Nullable Network networkAt(long packedPos) {
            if (!this.byWire.containsKey(packedPos)) {
                return null;
            }
            return this.byWire.get(packedPos);
        }

        private @Nullable ObjectOpenHashSet<Network> networksInChunk(long chunkPos) {
            if (!this.byChunk.containsKey(chunkPos)) {
                return null;
            }
            return this.byChunk.get(chunkPos);
        }

        private @Nullable ObjectOpenHashSet<Network> removeNetworksInChunk(long chunkPos) {
            if (!this.byChunk.containsKey(chunkPos)) {
                return null;
            }
            return this.byChunk.remove(chunkPos);
        }

        private void requestTopologyUpdate(long pos) {
            this.topologySeeds.add(pos);
            // 通常立即求值以保持红石同步语义；处理过程中产生的重复种子会由集合去重。
            this.runUpdates();
        }

        private void requestSignalUpdate(Network network) {
            this.dirtySignals.add(network);
            // 不延迟到下一 tick，避免观察者等元件在当前邻居更新链中读到旧信号。
            this.runUpdates();
        }

        private void tick() {
            this.runUpdates();
        }

        /** 切换一个端口的手动覆盖，并让原有拓扑更新队列重建受影响的连通分量。 */
        private boolean editConnection(
            BlockPos pos, BlockState blockState, int index, boolean onConnectionSegment, int turnIndex
        ) {
            long packedPos = pos.asLong();
            int bit = 1 << index;
            int forcedMask = this.connectionOverrides.forcedMask(packedPos);
            int hiddenMask = this.connectionOverrides.hiddenMask(packedPos);
            RedstoneWireBlock.Connection geometric = RedstoneWireBlock.findGeometricConnection(
                this.level, pos, blockState, index
            );
            boolean sideVisible = blockState.getValue(
                RedstoneWireBlock.CONNECTION_PROPERTIES.get(index)
            ).isConnected();
            boolean changed;
            if (sideVisible) {
                if (!onConnectionSegment) {
                    return false;
                }
                boolean hasTarget = geometric != null
                    || RedstoneWireBlock.hasConnectionTarget(this.level, pos, blockState, index);
                if ((forcedMask & bit) != 0 && !hasTarget) {
                    int visibleMask = LevelNetworks.connectionMask(blockState);
                    int newForcedMask = forcedMask & ~bit;
                    if (LevelNetworks.isCorner(visibleMask)) {
                        // 拐角上移除一侧时，把另一侧及其对向固定为完整直线，后续空侧点击才能继续累加分叉。
                        int remaining = visibleMask & ~bit;
                        int remainingIndex = Integer.numberOfTrailingZeros(remaining);
                        newForcedMask |= remaining | 1 << ((remainingIndex + 2) % 4);
                    }
                    changed = this.connectionOverrides.setForcedMask(packedPos, newForcedMask);
                    if (LevelNetworks.isStraight(visibleMask) || (this.connectionOverrides.retractedMask(packedPos) & bit) != 0) {
                        // 直线补齐和已收回的斜角都可能恢复这一端，隐藏端口才能保持断开。
                        changed |= this.connectionOverrides.setHidden(packedPos, index, true);
                    }
                } else {
                    // 自动端口、外部红石端口和真实导线连接都可被关闭；真实导线同步关闭另一端。
                    changed = this.connectionOverrides.setForcedMask(packedPos, forcedMask & ~bit);
                    changed |= this.connectionOverrides.setHidden(packedPos, index, true);
                    changed |= this.setNeighborPortsHidden(pos, geometric, true);
                }
            } else {
                if ((hiddenMask & bit) != 0) {
                    // 点击被关闭后的空侧恢复端口；若没有真实邻线，则保留为开放断口。
                    changed = this.connectionOverrides.setHidden(packedPos, index, false);
                    changed |= this.setNeighborPortsHidden(pos, geometric, false);
                    if (geometric == null) {
                        changed |= this.connectionOverrides.setForcedMask(packedPos, forcedMask | bit);
                    }
                } else {
                    int targetMask = 0;
                    for (int direction = 0; direction < 4; direction++) {
                        if (RedstoneWireBlock.hasConnectionTarget(this.level, pos, blockState, direction)) {
                            targetMask |= 1 << direction;
                        }
                    }
                    int visibleMask = LevelNetworks.connectionMask(blockState);
                    int newForcedMask;
                    if (forcedMask == 0
                        && hiddenMask == 0
                        && Integer.bitCount(targetMask) <= 1
                        && LevelNetworks.isStraight(visibleMask)) {
                        // 未编辑直线第一次点击侧面时形成拐角：优先保留真实接入端，否则保留靠近点击点的一端。
                        int anchor = targetMask == 0 ? turnIndex : Integer.numberOfTrailingZeros(targetMask);
                        newForcedMask = bit | 1 << anchor;
                    } else {
                        // 固定当前可见方向，避免自动补出的半边在新增第三个端口时被替换掉。
                        newForcedMask = forcedMask | visibleMask | bit;
                    }
                    changed = this.connectionOverrides.setForcedMask(packedPos, newForcedMask);
                }
            }
            var connections = RedstoneWireBlock.findConnections(
                this.level, pos, blockState
            );
            changed |= this.ensureMinimumConnections(pos, blockState, connections, index, turnIndex);
            if (changed) {
                this.requestTopologyUpdate(packedPos);
            }
            return changed;
        }

        /** 将一条几何连接另一端的端口同步隐藏或恢复。 */
        private boolean setNeighborPortsHidden(
            BlockPos pos, RedstoneWireBlock.@Nullable Connection geometric, boolean hidden
        ) {
            if (geometric == null) {
                return false;
            }
            boolean changed = false;
            for (long neighbor : geometric.positions()) {
                BlockPos neighborPos = BlockPos.of(neighbor);
                BlockState neighborState = this.level.getBlockState(neighborPos);
                if (!(neighborState.getBlock() instanceof RedstoneWireBlock)) {
                    continue;
                }
                int neighborIndex = RedstoneWireBlock.findGeometricConnectionIndex(
                    this.level, neighborPos, neighborState, pos
                );
                if (neighborIndex < 0) {
                    continue;
                }
                if (hidden) {
                    int neighborForcedMask = this.connectionOverrides.forcedMask(neighbor);
                    changed |= this.connectionOverrides.setForcedMask(
                        neighbor, neighborForcedMask & ~(1 << neighborIndex)
                    );
                }
                changed |= this.connectionOverrides.setHidden(neighbor, neighborIndex, hidden);
            }
            return changed;
        }

        /** 补齐真实开放端口，保证断开点击方向后仍至少有两个方向参与连接和端点收发。 */
        private boolean ensureMinimumConnections(
            BlockPos pos,
            BlockState blockState,
            RedstoneWireBlock.@Nullable Connection[] connections,
            int disconnectedIndex,
            int turnIndex
        ) {
            if (this.connectionOverrides.hiddenMask(pos.asLong()) == 0) {
                return false;
            }
            RedstoneWireBlock block = (RedstoneWireBlock) blockState.getBlock();
            BlockState connectedState = block.connectionState(this.level, pos, blockState, connections);
            int visibleMask = LevelNetworks.connectionMask(connectedState);
            int activeMask = visibleMask;
            for (int index = 0; index < 4; index++) {
                if (RedstoneWireBlock.isPortHidden(this.level, pos, index)) {
                    activeMask &= ~(1 << index);
                }
            }
            if (Integer.bitCount(activeMask) >= 2) {
                return false;
            }

            int requiredMask;
            if (activeMask != 0) {
                int remaining = Integer.numberOfTrailingZeros(activeMask);
                int added = (remaining + 2) % 4;
                if (added == disconnectedIndex) {
                    // 两向直线删除一端时不能把原端接回，改按点击位置向左或向右形成拐角。
                    added = turnIndex;
                }
                requiredMask = (1 << remaining) | (1 << added);
            } else if (disconnectedIndex >= 0) {
                // 兼容已经退化为单端的旧状态：沿点击侧向恢复一条直线，并避开刚断开的方向。
                requiredMask = (1 << turnIndex) | (1 << ((turnIndex + 2) % 4));
            } else {
                // 旧存档可能已经没有真实方向；此时沿最后可见的轴恢复，完全空时回退到南北轴。
                requiredMask = (visibleMask & 0b1010) != 0 ? 0b1010 : 0b0101;
            }

            long packedPos = pos.asLong();
            int forcedMask = this.connectionOverrides.forcedMask(packedPos);
            boolean changed = this.connectionOverrides.setForcedMask(packedPos, forcedMask | requiredMask);
            for (int index = 0; index < 4; index++) {
                if ((requiredMask & (1 << index)) == 0) {
                    continue;
                }
                changed |= this.connectionOverrides.setHidden(packedPos, index, false);
                RedstoneWireBlock.Connection geometric = RedstoneWireBlock.findGeometricConnection(
                    this.level, pos, connectedState, index
                );
                changed |= this.setNeighborPortsHidden(pos, geometric, false);
            }
            return changed;
        }

        /** 求连接前修复旧覆盖数据，使迁移后的首轮建网也遵守最少两向约束。 */
        private RedstoneWireBlock.@Nullable Connection[] findNormalizedConnections(
            BlockPos pos, BlockState blockState
        ) {
            var connections = RedstoneWireBlock.findConnections(
                this.level, pos, blockState
            );
            if (this.ensureMinimumConnections(pos, blockState, connections, -1, -1)) {
                connections = RedstoneWireBlock.findConnections(this.level, pos, blockState);
            }
            return connections;
        }

        private static int connectionMask(BlockState state) {
            int mask = 0;
            for (int index = 0; index < 4; index++) {
                if (state.getValue(RedstoneWireBlock.CONNECTION_PROPERTIES.get(index)).isConnected()) {
                    mask |= 1 << index;
                }
            }
            return mask;
        }

        private static boolean isStraight(int mask) {
            return mask == 0b0101 || mask == 0b1010;
        }

        private static boolean isCorner(int mask) {
            if (Integer.bitCount(mask) != 2) {
                return false;
            }
            int first = Integer.numberOfTrailingZeros(mask);
            return (mask & (1 << ((first + 2) % 4))) == 0;
        }

        /** 记录一个当前确实为侦测器的相邻位置，不会为普通邻居变化分配额外状态。 */
        private void rememberObserver(BlockPos observerPos) {
            this.observerChunks.add(ChunkPos.pack(observerPos.getX() >> 4, observerPos.getZ() >> 4));
        }

        /** 记录当前导线六个相邻位置中的侦测器，供尚未建成的网络首次索引。 */
        private void rememberAdjacentObservers(BlockPos wirePos) {
            for (Direction direction : Direction.values()) {
                BlockPos observerPos = wirePos.relative(direction);
                if (RedstoneWireNetworkManager.hasChunk(this.level, observerPos)
                    && this.level.getBlockState(observerPos).is(Blocks.OBSERVER)) {
                    this.rememberObserver(observerPos);
                }
            }
        }

        /** 在来源位置未知时刷新当前导线周围的全部侦测器索引。 */
        private void refreshAdjacentObservers(Network network, BlockPos wirePos) {
            for (Direction direction : Direction.values()) {
                BlockPos observerPos = wirePos.relative(direction);
                if (!RedstoneWireNetworkManager.hasChunk(this.level, observerPos)) {
                    continue;
                }
                this.refreshObserver(network, observerPos, this.level.getBlockState(observerPos));
            }
        }

        /** 更新一个可能的侦测器位置与当前网络的对应关系。 */
        private void refreshObserver(Network network, BlockPos observerPos, BlockState observerState) {
            long packedObserverPos = observerPos.asLong();
            this.removeObserver(network, packedObserverPos);
            this.indexObserver(network, observerPos, observerState);
        }

        /** 将区块加载时发现的侦测器加入它正在观察的已有导线网络。 */
        private void indexObserver(BlockPos observerPos, BlockState observerState) {
            this.observerChunks.add(ChunkPos.pack(observerPos.getX() >> 4, observerPos.getZ() >> 4));
            Direction facing = observerState.getValue(ObserverBlock.FACING);
            Network network = this.networkAt(observerPos.relative(facing).asLong());
            if (network != null && network.valid && !network.overflow) {
                this.addObserver(network, observerPos.asLong());
            }
        }

        /** 仅当侦测器的检测面正对这张网络中的导线时才登记。 */
        private void indexObserver(Network network, BlockPos observerPos, BlockState observerState) {
            if (!observerState.is(Blocks.OBSERVER)) {
                return;
            }
            Direction facing = observerState.getValue(ObserverBlock.FACING);
            if (network.nodes.containsKey(observerPos.relative(facing).asLong())) {
                this.observerChunks.add(ChunkPos.pack(observerPos.getX() >> 4, observerPos.getZ() >> 4));
                this.addObserver(network, observerPos.asLong());
            }
        }

        /** 建网时一次性建立观察者索引，后续功率变化无需扫描所有导线的六个相邻方块。 */
        private void indexObservers(Network network) {
            if (this.observerChunks.isEmpty()) {
                return;
            }
            for (LongIterator iterator = network.nodes.keySet().iterator(); iterator.hasNext();) {
                BlockPos wirePos = BlockPos.of(iterator.nextLong());
                for (Direction direction : Direction.values()) {
                    BlockPos observerPos = wirePos.relative(direction);
                    long observerChunk = ChunkPos.pack(observerPos.getX() >> 4, observerPos.getZ() >> 4);
                    if (!this.observerChunks.contains(observerChunk)
                        || !RedstoneWireNetworkManager.hasChunk(this.level, observerPos)) {
                        continue;
                    }
                    BlockState observerState = this.level.getBlockState(observerPos);
                    if (observerState.is(Blocks.OBSERVER)
                        && observerState.getValue(ObserverBlock.FACING) == direction.getOpposite()) {
                        this.addObserver(network, observerPos.asLong());
                    }
                }
            }
        }

        private void addObserver(Network network, long observerPos) {
            if (network.observers == null) {
                network.observers = new LongOpenHashSet();
            }
            network.observers.add(observerPos);
        }

        private void removeObserver(Network network, long observerPos) {
            if (network.observers == null) {
                return;
            }
            network.observers.remove(observerPos);
            if (network.observers.isEmpty()) {
                network.observers = null;
            }
        }

        /** 按需取得位置所属网络，供红石查询和客户端同步请求使用。 */
        @Nullable
        private Network getOrBuildNetwork(long packedPos) {
            Network network = this.networkAt(packedPos);
            if (network == null && this.level.getBlockState(BlockPos.of(packedPos)).getBlock() instanceof RedstoneWireBlock) {
                this.requestTopologyUpdate(packedPos);
                network = this.networkAt(packedPos);
            }
            return network;
        }

        /** 生成一个区块的完整客户端功率快照；零功率位置无需写入分组。 */
        private List<RedstoneWirePowerSyncPacket> createChunkSync(ChunkPos chunkPos) {
            var positionsByPower = new @Nullable IntArrayList[16];
            ObjectOpenHashSet<Network> networks = this.networksInChunk(chunkPos.pack());
            if (networks != null) {
                for (Network network : networks) {
                    if (!network.valid) {
                        continue;
                    }
                    for (LongIterator iterator = network.nodes.keySet().iterator(); iterator.hasNext();) {
                        long packedPos = iterator.nextLong();
                        if (ChunkPos.pack(BlockPos.getX(packedPos) >> 4, BlockPos.getZ(packedPos) >> 4)
                            != chunkPos.pack()) {
                            continue;
                        }
                        int power = Math.clamp(network.totalPower, 0, 15);
                        if (power == 0) {
                            continue;
                        }
                        if (positionsByPower[power] == null) {
                            positionsByPower[power] = new IntArrayList();
                        }
                        positionsByPower[power].add(RedstoneWirePowerSyncPacket.pack(BlockPos.of(packedPos)));
                    }
                }
            }
            return LevelNetworks.chunkSyncPackets(chunkPos.pack(), positionsByPower);
        }

        /** 将一张网络的新功率按区块批量发送给正在观察这些区块的玩家。 */
        private void syncNetworkPower(Network network) {
            Long2ObjectOpenHashMap<IntArrayList> positionsByChunk = new Long2ObjectOpenHashMap<>();
            for (LongIterator iterator = network.nodes.keySet().iterator(); iterator.hasNext();) {
                long packedPos = iterator.nextLong();
                long chunkPos = ChunkPos.pack(BlockPos.getX(packedPos) >> 4, BlockPos.getZ(packedPos) >> 4);
                positionsByChunk.computeIfAbsent(chunkPos, ignored -> new IntArrayList())
                    .add(RedstoneWirePowerSyncPacket.pack(BlockPos.of(packedPos)));
            }
            int power = Math.clamp(network.totalPower, 0, 15);
            for (var entry : positionsByChunk.long2ObjectEntrySet()) {
                ChunkPos chunkPos = ChunkPos.unpack(entry.getLongKey());
                PacketDistributor.sendToPlayersTrackingChunk(
                    this.level,
                    chunkPos,
                    new RedstoneWirePowerSyncPacket(
                        entry.getLongKey(),
                        false,
                        List.of(new RedstoneWirePowerSyncPacket.PowerGroup(power, entry.getValue().toIntArray()))
                    )
                );
            }
        }

        private static List<RedstoneWirePowerSyncPacket> chunkSyncPackets(
            long chunkPos, @Nullable IntArrayList[] positionsByPower
        ) {
            List<RedstoneWirePowerSyncPacket> packets = new ArrayList<>();
            List<RedstoneWirePowerSyncPacket.PowerGroup> groups = new ArrayList<>();
            int packetPositions = 0;
            for (int power = 0; power < positionsByPower.length; power++) {
                var positions = positionsByPower[power];
                if (positions == null || positions.isEmpty()) {
                    continue;
                }
                int[] values = positions.toIntArray();
                for (int offset = 0; offset < values.length;) {
                    int count = Math.min(values.length - offset, RedstoneWireNetworkManager.MAX_NETWORK_SIZE - packetPositions);
                    groups.add(new RedstoneWirePowerSyncPacket.PowerGroup(
                        power, Arrays.copyOfRange(values, offset, offset + count)
                    ));
                    offset += count;
                    packetPositions += count;
                    if (packetPositions == RedstoneWireNetworkManager.MAX_NETWORK_SIZE) {
                        packets.add(new RedstoneWirePowerSyncPacket(
                            chunkPos, packets.isEmpty(), List.copyOf(groups)
                        ));
                        groups.clear();
                        packetPositions = 0;
                    }
                }
            }
            if (!groups.isEmpty() || packets.isEmpty()) {
                packets.add(new RedstoneWirePowerSyncPacket(chunkPos, packets.isEmpty(), List.copyOf(groups)));
            }
            return List.copyOf(packets);
        }

        /** 交替处理拓扑和信号脏集合，直到稳定或达到单次收敛上限。 */
        private void runUpdates() {
            if (this.processingUpdates) {
                // 当前更新引发的回调会把工作加入集合，外层 while 会在下一轮统一消费。
                return;
            }
            this.processingUpdates = true;
            try {
                int pass = 0;
                while ((!this.topologySeeds.isEmpty() || !this.dirtySignals.isEmpty())
                    && pass++ < RedstoneWireNetworkManager.MAX_SETTLING_PASSES) {
                    if (!this.topologySeeds.isEmpty()) {
                        // 先快照再清空，使重建期间新增的种子自然进入下一轮，而不是干扰当前迭代器。
                        LongOpenHashSet seeds = new LongOpenHashSet(this.topologySeeds);
                        this.topologySeeds.clear();
                        this.rebuildFromSeeds(seeds);
                    }
                    if (!this.dirtySignals.isEmpty()) {
                        // 拓扑优先于信号，确保后续采样使用刚刚建立的端点列表。
                        ObjectOpenHashSet<Network> dirtyNetworks = new ObjectOpenHashSet<>(this.dirtySignals);
                        this.dirtySignals.clear();
                        for (Network network : dirtyNetworks) {
                            if (network.valid && !network.overflow) {
                                this.recompute(network);
                            }
                        }
                    }
                }
            } finally {
                // 即使模组兼容代码在红石查询中抛出异常，也必须解除重入保护，避免该维度永久停止更新。
                this.processingUpdates = false;
            }
        }

        /** 使种子涉及的旧网络失效，并从所有仍加载的旧节点重新构建连通分量。 */
        private void rebuildFromSeeds(LongOpenHashSet changedPositions) {
            ObjectOpenHashSet<Network> affected = new ObjectOpenHashSet<>();
            LongOpenHashSet rebuildSeeds = new LongOpenHashSet(changedPositions);
            Long2ByteOpenHashMap inheritedPowers = new Long2ByteOpenHashMap();
            for (LongIterator iterator = changedPositions.iterator(); iterator.hasNext();) {
                long packedPos = iterator.nextLong();
                Network oldNetwork = this.networkAt(packedPos);
                if (oldNetwork != null) {
                    affected.add(oldNetwork);
                }
                BlockPos pos = BlockPos.of(packedPos);
                BlockState state = this.level.getBlockState(pos);
                if (!(state.getBlock() instanceof RedstoneWireBlock) || this.byWire.isEmpty()) {
                    continue;
                }
                // 新放置的导线可能把多个既有网络桥接起来，因此还要收集它当前连接到的所有邻居网络。
                var connections = this.findNormalizedConnections(pos, state);
                for (var connection : connections) {
                    if (connection == null) {
                        continue;
                    }
                    for (long neighbor : connection.positions()) {
                        Network neighborNetwork = this.networkAt(neighbor);
                        if (neighborNetwork != null) {
                            affected.add(neighborNetwork);
                        }
                    }
                }
            }

            for (Network network : affected) {
                for (LongIterator iterator = network.nodes.keySet().iterator(); iterator.hasNext();) {
                    inheritedPowers.put(iterator.nextLong(), (byte) network.totalPower);
                }
                // 连通分量增删一个节点都可能发生拆分或合并，局部修补容易留下错误归属，因此整体失效后重建。
                this.invalidate(network, rebuildSeeds, Long.MIN_VALUE);
            }

            this.applyingTopology = true;
            try {
                for (LongIterator iterator = rebuildSeeds.iterator(); iterator.hasNext();) {
                    long seed = iterator.nextLong();
                    if (this.byWire.containsKey(seed)) {
                        // 先处理的种子已经遍历并覆盖同一连通分量，后续种子无需重复 BFS。
                        continue;
                    }
                    BlockPos pos = BlockPos.of(seed);
                    if (this.level.getBlockState(pos).getBlock() instanceof RedstoneWireBlock) {
                        this.buildNetwork(seed, inheritedPowers);
                    }
                }
            } finally {
                this.applyingTopology = false;
            }
        }

        /** 从一个导线种子广度优先构建完整连通分量及其四向连接缓存。 */
        private void buildNetwork(long seed, Long2ByteOpenHashMap inheritedPowers) {
            Long2ObjectLinkedOpenHashMap<Node> nodes = new Long2ObjectLinkedOpenHashMap<>();
            LongArrayFIFOQueue queue = new LongArrayFIFOQueue();
            LongOpenHashSet queued = new LongOpenHashSet();
            int inheritedPower = 0;
            queue.enqueue(seed);
            queued.add(seed);
            boolean overflow = false;

            while (!queue.isEmpty()) {
                long packedPos = queue.dequeueLong();
                BlockPos pos = BlockPos.of(packedPos);
                BlockState state = this.level.getBlockState(pos);
                if (!(state.getBlock() instanceof RedstoneWireBlock)) {
                    continue;
                }
                if (inheritedPowers.containsKey(packedPos)) {
                    inheritedPower = Math.max(inheritedPower, Byte.toUnsignedInt(inheritedPowers.get(packedPos)));
                }
                var connections = this.findNormalizedConnections(pos, state);
                nodes.put(packedPos, new Node(connections));
                if (nodes.size() >= RedstoneWireNetworkManager.MAX_NETWORK_SIZE) {
                    // 恰好等于上限且没有更多邻居仍是完整网络；只有真正被截断时才标记 overflow。
                    overflow = !queue.isEmpty() || LevelNetworks.hasUnqueuedConnection(connections, queued);
                    if (overflow) {
                        break;
                    }
                }
                for (var connection : connections) {
                    if (connection == null) {
                        continue;
                    }
                    for (long neighbor : connection.positions()) {
                        if (queued.add(neighbor)) {
                            // 入队时去重而不是出队时去重，限制环形网络中的队列长度和临时内存。
                            queue.enqueue(neighbor);
                        }
                    }
                }
            }

            Network network = new Network(nodes, overflow, inheritedPower);
            for (LongIterator iterator = nodes.keySet().iterator(); iterator.hasNext();) {
                long nodePos = iterator.nextLong();
                this.byWire.put(nodePos, network);
                long chunkPos = ChunkPos.pack(BlockPos.getX(nodePos) >> 4, BlockPos.getZ(nodePos) >> 4);
                if (network.chunks.add(chunkPos)) {
                    // 一个网络在同一区块可能有大量节点，反向索引只登记一次网络对象。
                    this.byChunk.computeIfAbsent(chunkPos, ignored -> new ObjectOpenHashSet<>()).add(network);
                }
            }
            if (overflow) {
                // 节点集合不完整时无法可靠识别端点或统一信号；保留继承功率，直到网络重新完整建成。
                this.warnOverflow(seed);
                return;
            }

            this.indexObservers(network);

            Long2ObjectMap<BlockState> topologyChanged = new Long2ObjectOpenHashMap<>();
            // BFS 完成后统一写回外观，避免搜索过程被自己尚未完成的状态修改影响。
            for (Long2ObjectMap.Entry<Node> entry : nodes.long2ObjectEntrySet()) {
                BlockPos pos = BlockPos.of(entry.getLongKey());
                BlockState state = this.level.getBlockState(pos);
                RedstoneWireBlock block = (RedstoneWireBlock) state.getBlock();
                BlockState connected = this.restoringBlueprint
                    ? state : block.connectionState(this.level, pos, state, entry.getValue().connections);
                if (connected != state) {
                    this.level.setBlock(pos, connected, Block.UPDATE_CLIENTS);
                    topologyChanged.put(entry.getLongKey(), state);
                    state = connected;
                }
                Direction attachment = state.getValue(RedstoneWireBlock.ATTACHMENT);
                for (int index = 0; index < 4; index++) {
                    var side = state.getValue(RedstoneWireBlock.CONNECTION_PROPERTIES.get(index));
                    if (side.isConnected()
                        && entry.getValue().connections[index] == null
                        && !RedstoneWireBlock.isPortHidden(this.level, pos, index)) {
                        Direction tangent = RedstoneWireBlock.getLocalDirection(attachment, index);
                        BlockPos adjacent = pos.relative(tangent);
                        if (side.isExtended()) {
                            network.addOutputOnlyTerminal(entry.getLongKey(), adjacent, tangent);
                            network.addTerminal(entry.getLongKey(), adjacent.relative(attachment), attachment);
                            if (side == RedstoneWireBlock.ConnectionType.CORNER_WRAP) {
                                network.addTerminal(entry.getLongKey(), pos.relative(attachment), tangent.getOpposite());
                            }
                        } else {
                            network.addTerminal(entry.getLongKey(), adjacent, tangent);
                        }
                    }
                }
            }
            // 先完成整网状态写回，再通知外部方块，避免它们观察到半更新的连接外观。
            this.notifyTopologyChanges(topologyChanged);
            this.dirtySignals.add(network);
        }

        /** 从全部开放端点采样输入，并把最大强度同步到整个无衰减网络。 */
        private void recompute(Network network) {
            if (!network.valid || network.overflow) {
                return;
            }
            int totalPower = 0;
            int nonDustPower = 0;
            boolean wasSuppressingSignal = RedstoneWireNetworkManager.SUPPRESS_SIGNAL.get();
            RedstoneWireNetworkManager.SUPPRESS_SIGNAL.set(true);
            try {
                // 只遍历预计算的端点，不扫描内部节点；长导线的信号采样成本由端子数而非总长度决定。
                for (int index = 0; index < network.terminalTargets.size(); index++) {
                    if (!network.terminalSamplesInput.getBoolean(index)) {
                        continue;
                    }
                    BlockPos inputPos = BlockPos.of(network.terminalTargets.getLong(index));
                    BlockState inputState = this.level.getBlockState(inputPos);
                    Direction inputDirection = Direction.values()[network.terminalDirections.getByte(index)];
                    if (inputState.is(Blocks.REDSTONE_WIRE) && inputDirection.getAxis().isHorizontal()
                        && !inputState.getValue(
                            net.minecraft.world.level.block.RedstoneWireBlock.PROPERTY_BY_DIRECTION.get(inputDirection.getOpposite())
                        ).isConnected()) {
                        continue;
                    }
                    int inputPower = this.level.getSignal(inputPos, inputDirection);
                    totalPower = Math.max(totalPower, inputPower);
                    if (!inputState.is(Blocks.REDSTONE_WIRE)) {
                        // 单独保留非粉线输入，向原版红石粉输出时用它切断粉线经无衰减网络反馈给自身的回路。
                        nonDustPower = Math.max(nonDustPower, inputPower);
                    }
                }
            } finally {
                // 恢复进入前的值，嵌套求值不能提前解除外层网络的防自激保护。
                RedstoneWireNetworkManager.SUPPRESS_SIGNAL.set(wasSuppressingSignal);
            }

            boolean totalChanged = network.totalPower != totalPower;
            boolean nonDustChanged = network.nonDustPower != nonDustPower;
            boolean updateTerminals = totalChanged || nonDustChanged || network.needsTerminalUpdate;
            if (!updateTerminals && !network.needsPowerSync) {
                // 输入和拓扑均未变化时不发送同步，也不制造多余的邻居更新。
                return;
            }
            network.totalPower = totalPower;
            network.nonDustPower = nonDustPower;
            if (totalChanged || network.needsPowerSync) {
                // 功率是网络派生数据，按区块同步给客户端而不是写入每个方块状态。
                this.syncNetworkPower(network);
                network.needsPowerSync = false;
            }
            if (totalChanged) {
                this.notifyObservers(network);
            }
            network.needsTerminalUpdate = false;
            if (updateTerminals) {
                // 等客户端同步和网络值更新后再通知端点，外部元件不会观察到混合强度。
                this.notifyTerminalChanges(network);
            }
        }

        /**
         * 让正在观察导线的原版侦测器按原版 updateShape 语义产生脉冲。
         *
         * <p>索引中只保存侦测器位置，因此功率变化的额外成本与侦测器数量相关，而与网络长度无关。</p>
         */
        private void notifyObservers(Network network) {
            if (this.restoringBlueprint) return;
            LongOpenHashSet observers = network.observers;
            if (observers == null) {
                return;
            }
            for (LongIterator iterator = observers.iterator(); iterator.hasNext();) {
                BlockPos observerPos = BlockPos.of(iterator.nextLong());
                if (!RedstoneWireNetworkManager.hasChunk(this.level, observerPos)) {
                    iterator.remove();
                    continue;
                }
                BlockState observerState = this.level.getBlockState(observerPos);
                if (!observerState.is(Blocks.OBSERVER)) {
                    iterator.remove();
                    continue;
                }
                Direction facing = observerState.getValue(ObserverBlock.FACING);
                if (!network.nodes.containsKey(observerPos.relative(facing).asLong())) {
                    iterator.remove();
                    continue;
                }
                if (!observerState.getValue(ObserverBlock.POWERED)
                    && !this.level.getBlockTicks().hasScheduledTick(observerPos, Blocks.OBSERVER)) {
                    // ObserverBlock.startSignal 的原版延迟与去重规则；无需制造虚假的导线 BlockState 更新。
                    this.level.scheduleTick(observerPos, Blocks.OBSERVER, 2);
                }
            }
            if (observers.isEmpty()) {
                network.observers = null;
            }
        }

        /** 合并指向同一外部方块的端点通知，并避开通知来源所在的面。 */
        private void notifyTerminalChanges(Network network) {
            if (this.restoringBlueprint) return;
            Long2ByteOpenHashMap excludedFaces = new Long2ByteOpenHashMap();
            Long2LongOpenHashMap sources = new Long2LongOpenHashMap();
            for (int index = 0; index < network.terminalWires.size(); index++) {
                long source = network.terminalWires.getLong(index);
                Direction direction = Direction.values()[network.terminalDirections.getByte(index)];
                long target = network.terminalTargets.getLong(index);
                byte mask = (byte) (excludedFaces.get(target) | 1 << direction.getOpposite().ordinal());
                excludedFaces.put(target, mask);
                // 多个端点指向同一方块时只需任选一个真实导线作为邻居变化来源。
                sources.putIfAbsent(target, source);
            }
            for (Long2ByteOpenHashMap.Entry entry : excludedFaces.long2ByteEntrySet()) {
                BlockPos target = BlockPos.of(entry.getLongKey());
                BlockPos source = BlockPos.of(sources.get(entry.getLongKey()));
                Block sourceBlock = this.level.getBlockState(source).getBlock();
                this.level.neighborChanged(target, sourceBlock, null);
                int mask = Byte.toUnsignedInt(entry.getByteValue());
                if (Integer.bitCount(mask) == 1) {
                    // 单端接入时排除回指导线的一面，避免立即把通知反射回刚完成求值的网络。
                    this.level.updateNeighborsAtExceptFromFacing(
                        target,
                        sourceBlock,
                        Direction.values()[Integer.numberOfTrailingZeros(mask)],
                        null
                    );
                } else {
                    // 多面同时接入无法用一次 except 调用排除所有来源，退回完整邻居通知以保证兼容性。
                    this.level.updateNeighborsAt(target, sourceBlock);
                }
            }
        }

        /** 通知连接外观发生变化的导线周围方块重新检查邻居。 */
        private void notifyTopologyChanges(Long2ObjectMap<BlockState> changed) {
            if (this.restoringBlueprint) return;
            for (Long2ObjectMap.Entry<BlockState> entry : changed.long2ObjectEntrySet()) {
                BlockPos pos = BlockPos.of(entry.getLongKey());
                BlockState previous = entry.getValue();
                this.level.updateNeighborsAt(pos, previous.getBlock());
                // 新端点在功率求值后收到通知，已收回的端点也需要重新检查输入。
                RedstoneWireBlock.notifyCornerTargets(this.level, pos, previous);
            }
        }

        /** 以限频日志报告因规模上限而跳过求值的网络。 */
        private void warnOverflow(long seed) {
            long gameTime = this.level.getGameTime();
            if (this.lastOverflowWarning != Long.MIN_VALUE
                && gameTime - this.lastOverflowWarning < RedstoneWireNetworkManager.OVERFLOW_WARNING_INTERVAL) {
                // 同一维度的大型网络可能连续触发重建，限频可避免日志本身进一步放大性能问题。
                return;
            }
            this.lastOverflowWarning = gameTime;
            AnvilCraft.LOGGER.warn(
                "Redstone wire network at {} exceeds {} nodes; update was skipped to preserve its previous power",
                BlockPos.of(seed),
                RedstoneWireNetworkManager.MAX_NETWORK_SIZE
            );
        }

        /** 从索引中移除卸载区块涉及的网络，并安排剩余已加载节点重建。 */
        private void chunkUnloaded(long chunkPos) {
            // 卸载区块中的待处理位置已经不可访问，不能保留为下一 tick 的建网种子。
            LevelNetworks.removeChunkPositions(this.topologySeeds, chunkPos);
            this.observerChunks.remove(chunkPos);
            ObjectOpenHashSet<Network> affected = this.removeNetworksInChunk(chunkPos);
            if (affected == null) {
                return;
            }
            LongOpenHashSet rebuildSeeds = new LongOpenHashSet();
            for (Network network : affected) {
                // 跨区块网络必须整体失效；否则剩余节点仍会引用已经卸载的端点与连接。
                this.invalidate(network, rebuildSeeds, chunkPos);
            }
            this.topologySeeds.addAll(rebuildSeeds);
        }

        /** 删除位置集合中属于指定区块的所有元素。 */
        private static void removeChunkPositions(LongOpenHashSet positions, long chunkPos) {
            for (LongIterator iterator = positions.iterator(); iterator.hasNext();) {
                long pos = iterator.nextLong();
                if (ChunkPos.pack(BlockPos.getX(pos) >> 4, BlockPos.getZ(pos) >> 4) == chunkPos) {
                    iterator.remove();
                }
            }
        }

        /** 从所有正向和反向索引删除网络，并收集可用于重建的仍加载节点。 */
        private void invalidate(Network network, LongOpenHashSet rebuildSeeds, long excludedChunk) {
            if (!network.valid) {
                return;
            }
            network.valid = false;
            // 先从区块反向索引移除，防止后续区块卸载再次处理同一个失效网络。
            for (LongIterator iterator = network.chunks.iterator(); iterator.hasNext();) {
                long chunkPos = iterator.nextLong();
                ObjectOpenHashSet<Network> networks = this.networksInChunk(chunkPos);
                if (networks != null) {
                    networks.remove(network);
                    if (networks.isEmpty()) {
                        this.byChunk.remove(chunkPos);
                    }
                }
            }
            for (LongIterator iterator = network.nodes.keySet().iterator(); iterator.hasNext();) {
                long nodePos = iterator.nextLong();
                if (this.byWire.get(nodePos) == network) {
                    // 身份检查避免误删已经被其他重建过程重新归属的新网络映射。
                    this.byWire.remove(nodePos);
                }
                long nodeChunk = ChunkPos.pack(BlockPos.getX(nodePos) >> 4, BlockPos.getZ(nodePos) >> 4);
                if (nodeChunk != excludedChunk) {
                    // 排除正在卸载的区块，只从仍可访问的旧节点恢复剩余连通分量。
                    rebuildSeeds.add(nodePos);
                }
            }
        }

        /** 判断达到节点上限时是否仍存在尚未入队的连接，用于区分完整网络和截断网络。 */
        private static boolean hasUnqueuedConnection(
            RedstoneWireBlock.@Nullable Connection[] connections, LongOpenHashSet queued
        ) {
            for (var connection : connections) {
                if (connection == null) {
                    continue;
                }
                for (long neighbor : connection.positions()) {
                    if (!queued.contains(neighbor)) {
                        return true;
                    }
                }
            }
            return false;
        }
    }

    /** 一张已加载导线连通分量的拓扑、端点、区块归属和信号缓存。 */
    private static final class Network {
        private final Long2ObjectLinkedOpenHashMap<Node> nodes;
        private final boolean overflow;
        /** 开放端点所在的导线位置，与 terminalDirections 按索引对应。 */
        private final LongArrayList terminalWires = new LongArrayList();
        private final LongArrayList terminalTargets = new LongArrayList();
        /** 从端点接触面指向目标方块的世界方向。 */
        private final ByteArrayList terminalDirections = new ByteArrayList();
        /** 标记该端点是否参与输入采样；断口延伸段的直连格仅需要接收输出方块更新。 */
        private final BooleanArrayList terminalSamplesInput = new BooleanArrayList();
        /** 网络跨越的已加载区块，用于快速响应卸载。 */
        private final LongOpenHashSet chunks = new LongOpenHashSet();
        /** 检测面正对网络中任意导线的原版侦测器位置；没有侦测器的网络不分配集合。 */
        @Nullable
        private LongOpenHashSet observers;
        private boolean valid = true;
        /** 新网络继承旧网络功率，仅用于过渡，首次求值必须同步所有节点。 */
        private boolean needsPowerSync = true;
        // 重建不会继承旧网络的 nonDustPower，因此首次采样即使总功率相同也必须通知全部端点。
        private boolean needsTerminalUpdate = true;
        /** 所有外部输入（包括原版红石粉）的最大强度。 */
        private int totalPower;
        /** 排除原版红石粉输入后的最大强度，专供向粉线输出时防反馈。 */
        private int nonDustPower;

        private Network(Long2ObjectLinkedOpenHashMap<Node> nodes, boolean overflow, int totalPower) {
            this.nodes = nodes;
            this.overflow = overflow;
            this.totalPower = totalPower;
        }

        private void addTerminal(long wire, BlockPos target, Direction direction) {
            this.addTerminal(wire, target, direction, true);
        }

        private void addTerminal(long wire, BlockPos target, Direction direction, boolean samplesInput) {
            this.terminalWires.add(wire);
            this.terminalTargets.add(target.asLong());
            this.terminalDirections.add((byte) direction.ordinal());
            this.terminalSamplesInput.add(samplesInput);
        }

        private void addOutputOnlyTerminal(long wire, BlockPos target, Direction direction) {
            this.addTerminal(wire, target, direction, false);
        }

        private @Nullable Node nodeAt(long packedPos) {
            if (!this.nodes.containsKey(packedPos)) {
                return null;
            }
            return this.nodes.get(packedPos);
        }
    }

    /** 单根导线缓存的四向内部连接。 */
    private record Node(RedstoneWireBlock.@Nullable Connection[] connections) {
    }
}
