package dev.dubhe.anvilcraft.api.storage;

import dev.dubhe.anvilcraft.api.IStoragePort;
import dev.dubhe.anvilcraft.api.StoragePortManager;
import dev.dubhe.anvilcraft.block.container.storage.HyperdimensionStorageStationBlock;
import dev.dubhe.anvilcraft.block.container.storage.ShulkerContainerBlock;
import dev.dubhe.anvilcraft.block.entity.StorageFluidPortBlockEntity;
import dev.dubhe.anvilcraft.block.entity.StoragePortBlockEntity;
import dev.dubhe.anvilcraft.block.entity.StoragePortConsolidatorBlockEntity;
import dev.dubhe.anvilcraft.block.entity.storage.StorageBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;

/**
 * 仓储端口连通组件快照。连接判定同步扫描当前已加载世界；缓存只用于同一 tick 内共享结果。
 */
public final class StoragePortTopologies {
    /** 维度 -> 当前 tick 的位置快照。 */
    private static final Map<ResourceKey<Level>, TickCache> CACHE = new HashMap<>();
    /** 维度 -> 拓扑版本号（仅在实际放置/破坏端口或核心时递增，不在区块加载时清空缓存）。 */
    private static final Map<ResourceKey<Level>, Long> VERSIONS = new HashMap<>();

    private record TickCache(long tick, long version, Map<BlockPos, ComponentSnapshot> snapshots) {
    }

    /** 快照中的端口类型，只记录类型不保留方块实体。 */
    public enum PortKind {
        ITEM_PORT,
        FLUID_PORT,
        CONSOLIDATOR
    }

    public record ComponentSnapshot(
        @Nullable UUID storageId,
        @Nullable BlockPos corePos,
        Set<BlockPos> ports,
        Map<PortKind, Set<BlockPos>> portsByKind,
        long tick,
        long version
    ) {
        public ComponentSnapshot {
            ports = Set.copyOf(ports);
            Map<PortKind, Set<BlockPos>> kinds = new LinkedHashMap<>();
            for (Map.Entry<PortKind, Set<BlockPos>> entry : portsByKind.entrySet()) {
                kinds.put(entry.getKey(), Set.copyOf(entry.getValue()));
            }
            portsByKind = Collections.unmodifiableMap(kinds);
        }
    }

    private StoragePortTopologies() {
    }

    /**
     * 返回起点所在组件的当前快照。未命中时同步完成一次完整扫描，并把结果写入所有成员位置。
     *
     * <p>连接判定对应原始同步扫描规则，视觉 TYPE 由各端口在自身重校验时刷新。</p>
     */
    public static ComponentSnapshot snapshot(Level level, BlockPos start) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return empty();
        }
        BlockPos key = start.immutable();
        long tick = level.getGameTime();
        ResourceKey<Level> dimension = level.dimension();
        long version = VERSIONS.getOrDefault(dimension, 0L);
        TickCache tickCache = CACHE.get(dimension);
        if (tickCache == null || tickCache.tick() != tick || tickCache.version() != version) {
            tickCache = new TickCache(tick, version, new HashMap<>());
            CACHE.put(dimension, tickCache);
        }
        Map<BlockPos, ComponentSnapshot> cache = tickCache.snapshots();
        ComponentSnapshot cached = cache.get(key);
        if (cached != null) {
            return cached;
        }
        ComponentSnapshot snapshot = scan(serverLevel, tick, version, key);
        for (BlockPos member : snapshot.ports()) {
            cache.put(member, snapshot);
        }
        cache.put(key, snapshot);
        return snapshot;
    }

    /**
     * 同步解析当前相连端口，供整合器标记变化这类需要即时结果的事件使用。
     */
    public static List<IStoragePort> liveLinkedPorts(Level level, BlockPos start) {
        if (level.isClientSide) {
            return List.of();
        }
        Set<BlockPos> visited = new HashSet<>();
        Deque<BlockPos> frontier = new ArrayDeque<>();
        List<IStoragePort> ports = new ArrayList<>();
        BlockPos seed = start.immutable();
        visited.add(seed);
        frontier.addLast(seed);
        while (!frontier.isEmpty()) {
            BlockPos pos = frontier.removeFirst();
            if (!(level.getBlockEntity(pos) instanceof IStoragePort)) {
                continue;
            }
            for (Direction direction : Direction.values()) {
                BlockPos neighbour = pos.relative(direction);
                if (visited.contains(neighbour) || !level.isLoaded(neighbour)) {
                    continue;
                }
                if (level.getBlockEntity(neighbour) instanceof IStoragePort port) {
                    BlockPos key = neighbour.immutable();
                    visited.add(key);
                    frontier.addLast(key);
                    ports.add(port);
                }
            }
        }
        return List.copyOf(ports);
    }

    /**
     * 返回起点所在组件的已解析端口实体，排除起点自身。
     */
    public static StoragePortManager.LinkedPorts linkedPorts(Level level, BlockPos start) {
        ComponentSnapshot snapshot = snapshot(level, start);
        List<IStoragePort> ports = new ArrayList<>();
        for (BlockPos pos : snapshot.ports()) {
            if (pos.equals(start.immutable()) || !level.isLoaded(pos)) {
                continue;
            }
            if (level.getBlockEntity(pos) instanceof IStoragePort port) {
                ports.add(port);
            }
        }
        return new StoragePortManager.LinkedPorts(snapshot.corePos(), List.copyOf(ports));
    }

    /**
     * 在端口或核心方块被实际放置/破坏时失效当前维度的快照缓存并递增版本号。
     * 不在区块加载（onLoad）时调用，避免大端口网在区块加载风暴中退化为 O(N²) 扫描。
     */
    public static void invalidate(Level level) {
        if (!(level instanceof ServerLevel)) {
            return;
        }
        ResourceKey<Level> dimension = level.dimension();
        CACHE.remove(dimension);
        VERSIONS.put(dimension, VERSIONS.getOrDefault(dimension, 0L) + 1L);
    }

    private static ComponentSnapshot scan(ServerLevel level, long tick, long version, BlockPos start) {
        Set<BlockPos> visited = new HashSet<>();
        Deque<BlockPos> frontier = new ArrayDeque<>();
        LinkedHashSet<BlockPos> cores = new LinkedHashSet<>();
        Map<BlockPos, UUID> coreIds = new HashMap<>();
        LinkedHashSet<BlockPos> ports = new LinkedHashSet<>();
        BlockPos seed = start.immutable();
        visited.add(seed);
        frontier.addLast(seed);
        while (!frontier.isEmpty()) {
            BlockPos pos = frontier.removeFirst();
            ports.add(pos);
            for (Direction direction : Direction.values()) {
                BlockPos neighbour = pos.relative(direction);
                if (visited.contains(neighbour) || !level.isLoaded(neighbour)) {
                    continue;
                }
                BlockState state = level.getBlockState(neighbour);
                BlockPos coreMain = null;
                if (state.getBlock() instanceof ShulkerContainerBlock shulker) {
                    coreMain = shulker.getMainPartPos(neighbour, state);
                } else if (state.getBlock() instanceof HyperdimensionStorageStationBlock station) {
                    coreMain = station.getMainPartPos(neighbour, state);
                }
                if (coreMain != null && level.getBlockEntity(coreMain) instanceof StorageBlockEntity storage
                    && storage.getId() != null) {
                    BlockPos coreKey = coreMain.immutable();
                    if (visited.add(coreKey)) {
                        cores.add(coreKey);
                        coreIds.put(coreKey, storage.getId());
                    }
                    continue;
                }
                if (level.getBlockEntity(neighbour) instanceof IStoragePort) {
                    BlockPos key = neighbour.immutable();
                    if (visited.add(key)) {
                        frontier.addLast(key);
                    }
                }
            }
        }

        BlockPos core = cores.size() == 1 ? cores.getFirst() : null;
        UUID id = core == null ? null : coreIds.get(core);
        Map<PortKind, Set<BlockPos>> portsByKind = new EnumMap<>(PortKind.class);
        for (BlockPos pos : ports) {
            if (pos.equals(seed)) {
                continue;
            }
            PortKind kind = portKindOf(level.getBlockEntity(pos));
            if (kind != null) {
                portsByKind.computeIfAbsent(kind, ignored -> new LinkedHashSet<>()).add(pos);
            }
        }
        return new ComponentSnapshot(id, core, ports, portsByKind, tick, version);
    }

    @Nullable
    private static PortKind portKindOf(@Nullable BlockEntity entity) {
        if (entity instanceof StoragePortBlockEntity) {
            return PortKind.ITEM_PORT;
        }
        if (entity instanceof StorageFluidPortBlockEntity) {
            return PortKind.FLUID_PORT;
        }
        if (entity instanceof StoragePortConsolidatorBlockEntity) {
            return PortKind.CONSOLIDATOR;
        }
        return null;
    }

    public static void onServerStopped() {
        CACHE.clear();
        VERSIONS.clear();
    }

    private static ComponentSnapshot empty() {
        return new ComponentSnapshot(null, null, Set.of(), Map.of(), -1L, -1L);
    }
}
