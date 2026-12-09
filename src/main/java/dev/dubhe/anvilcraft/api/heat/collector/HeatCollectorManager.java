package dev.dubhe.anvilcraft.api.heat.collector;

import dev.anvilcraft.lib.v2.util.Util;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.api.power.PowerGrid;
import dev.dubhe.anvilcraft.block.entity.HeatCollectorBlockEntity;
import dev.dubhe.anvilcraft.block.entity.InfiniteCollectorBlockEntity;
import dev.dubhe.anvilcraft.block.entity.VoidEnergyCollectorBlockEntity;
import dev.dubhe.anvilcraft.init.block.ModBlockTags;
import dev.dubhe.anvilcraft.init.block.ModBlocks;
import dev.dubhe.anvilcraft.util.TriggerUtil;
import it.unimi.dsi.fastutil.doubles.Double2ObjectAVLTreeMap;
import it.unimi.dsi.fastutil.doubles.Double2ObjectMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3i;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;

public class HeatCollectorManager {
    private static final Map<Level, HeatCollectorManager> INSTANCES = new WeakHashMap<>();
    private static final List<HeatSourceEntry> SOURCE_ENTRIES = new ArrayList<>();

    static {
        HeatCollectorManager.registerEntry(HeatSourceEntry.predicateAlways(4, state -> state.is(ModBlockTags.HEATED_BLOCKS)));
        HeatCollectorManager.registerEntry(HeatSourceEntry.predicateAlways(16, state -> state.is(ModBlockTags.REDHOT_BLOCKS)));
        HeatCollectorManager.registerEntry(HeatSourceEntry.predicateAlways(64, state -> state.is(ModBlockTags.GLOWING_BLOCKS)));
        HeatCollectorManager.registerEntry(HeatSourceEntry.predicateAlways(256, state -> state.is(ModBlockTags.INCANDESCENT_BLOCKS)));
        HeatCollectorManager.registerEntry(HeatSourceEntry.predicateAlways(
            2048,
            state -> state.is(ModBlocks.OVERHEATED_EMBER_METAL_BLOCK.get())
        ));
        HeatCollectorManager.registerEntry(HeatSourceEntry.predicateAlways(1024, state -> state.is(ModBlockTags.OVERHEATED_BLOCKS)));

        HeatCollectorManager.registerEntry(HeatSourceEntry.simple(2, Blocks.MAGMA_BLOCK, Blocks.NETHERRACK));
        HeatCollectorManager.registerEntry(HeatSourceEntry.predicate(
            4,
            CampfireBlock::isLitCampfire,
            it -> it.setValue(CampfireBlock.LIT, false)
        ));
        HeatCollectorManager.registerEntry(HeatSourceEntry.predicate(
            4,
            state -> state.getFluidState().isSourceOfType(Fluids.LAVA),
            _ -> Blocks.OBSIDIAN.defaultBlockState()
        ));
        HeatCollectorManager.registerEntry(HeatSourceEntry.simple(4, Blocks.LAVA_CAULDRON, ModBlocks.OBSIDIAN_CAULDRON.get()));

        HeatCollectorManager.registerEntry(HeatSourceEntry.predicateAlways(2, state -> state.is(ModBlockTags.STORAGE_BLOCKS_URANIUM)));
        HeatCollectorManager.registerEntry(HeatSourceEntry.forever(4, ModBlocks.EMBER_METAL_BLOCK.get()));
        HeatCollectorManager.registerEntry(HeatSourceEntry.predicateAlways(8, state -> state.is(ModBlockTags.STORAGE_BLOCKS_PLUTONIUM)));
    }

    private final Level level;
    private final Set<BlockPos> heatCollectors = Collections.synchronizedSet(new HashSet<>());
    private final Set<BlockPos> infiniteCollectors = Collections.synchronizedSet(new HashSet<>());

    public static void clear() {
        synchronized (HeatCollectorManager.INSTANCES) {
            HeatCollectorManager.INSTANCES.clear();
        }
    }

    /// 获取当前维度的HeatCollectorManager
    public static HeatCollectorManager getInstance(Level level) {
        if (level.isClientSide()) return new HeatCollectorManager(level);
        synchronized (HeatCollectorManager.INSTANCES) {
            return HeatCollectorManager.INSTANCES.computeIfAbsent(level, HeatCollectorManager::new);
        }
    }

    private static Optional<HeatCollectorManager> getExistingInstance(Level level) {
        synchronized (HeatCollectorManager.INSTANCES) {
            return Optional.ofNullable(HeatCollectorManager.INSTANCES.get(level));
        }
    }

    public static void remove(Level level) {
        HeatCollectorManager.INSTANCES.remove(level);
    }

    public static void registerEntry(HeatSourceEntry entry) {
        HeatCollectorManager.SOURCE_ENTRIES.add(entry);
    }

    public static Optional<HeatSourceEntry> getEntry(BlockState state) {
        for (HeatSourceEntry entry : HeatCollectorManager.SOURCE_ENTRIES) {
            if (entry.accepts(state) > 0) return Optional.of(entry);
        }
        return Optional.empty();
    }

    public static void addHeatCollector(BlockPos pos, Level level) {
        if (level.isClientSide()) return;
        HeatCollectorManager.getInstance(level).heatCollectors.add(pos);
    }

    public static void removeHeatCollector(BlockPos pos, Level level) {
        HeatCollectorManager.getExistingInstance(level).ifPresent(manager -> manager.heatCollectors.remove(pos));
    }

    public static void addInfiniteCollector(BlockPos pos, Level level) {
        if (level.isClientSide()) return;
        HeatCollectorManager.getInstance(level).infiniteCollectors.add(pos);
    }

    public static void removeInfiniteCollector(BlockPos pos, Level level) {
        HeatCollectorManager.getExistingInstance(level).ifPresent(manager -> manager.infiniteCollectors.remove(pos));
    }

    public static void checkWhenPlaceCollector(BlockPlaceContext ctx, BlockPos pos, Level level) {
        HeatCollectorManager manager = HeatCollectorManager.getInstance(level);
        AABB validRange = AABB.ofSize(Vec3.atCenterOf(pos), 9, 9, 9);
        for (BlockPos checkedPos : manager.heatCollectors) {
            if (validRange.contains(Vec3.atCenterOf(checkedPos))) {
                Optional.ofNullable(ctx.getPlayer()).ifPresent(player -> player.sendOverlayMessage(
                    Component.translatable("block.anvilcraft.heat_collector.placement_too_close_to_another")
                        .withStyle(ChatFormatting.RED)
                ));
                manager.heatCollectors.add(pos);
                return;
            }
        }
        for (BlockPos checkedPos : manager.infiniteCollectors) {
            if (validRange.contains(Vec3.atCenterOf(checkedPos))) {
                Optional.ofNullable(ctx.getPlayer()).ifPresent(player -> player.sendOverlayMessage(
                    Component.translatable("block.anvilcraft.heat_collector.placement_too_close_to_another")
                        .withStyle(ChatFormatting.RED)
                ));
                manager.heatCollectors.add(pos);
                return;
            }
        }
        manager.heatCollectors.add(pos);
    }

    public static void checkWhenPlaceInfiniteCollector(BlockPlaceContext ctx, BlockPos pos, Level level) {
        HeatCollectorManager manager = HeatCollectorManager.getInstance(level);
        AABB validRange = AABB.ofSize(Vec3.atCenterOf(pos), 9, 9, 9);
        for (BlockPos checkedPos : manager.heatCollectors) {
            if (validRange.contains(Vec3.atCenterOf(checkedPos))) {
                Optional.ofNullable(ctx.getPlayer()).ifPresent(player -> player.sendOverlayMessage(
                    Component.translatable("block.anvilcraft.infinite_collector.placement_too_close_to_another")
                        .withStyle(ChatFormatting.RED)
                ));
                manager.infiniteCollectors.add(pos);
                return;
            }
        }
        for (BlockPos checkedPos : manager.infiniteCollectors) {
            if (validRange.contains(Vec3.atCenterOf(checkedPos))) {
                Optional.ofNullable(ctx.getPlayer()).ifPresent(player -> player.sendOverlayMessage(
                    Component.translatable("block.anvilcraft.infinite_collector.placement_too_close_to_another")
                        .withStyle(ChatFormatting.RED)
                ));
                manager.infiniteCollectors.add(pos);
                return;
            }
        }
        manager.infiniteCollectors.add(pos);
    }

    HeatCollectorManager(Level level) {
        this.level = level;
    }

    public static void tickAll() {
        List<HeatCollectorManager> managers;
        synchronized (HeatCollectorManager.INSTANCES) {
            managers = List.copyOf(HeatCollectorManager.INSTANCES.values());
        }
        managers.forEach(HeatCollectorManager::tick);
    }

    private void tick() {
        if (this.level.isClientSide()) return;
        if (this.level.getGameTime() % PowerGrid.gridInterval() != 0) return;
        List<IHeatCollector> collectors = this.getCollectorsFromNWToSE();
        Map<Entry, Double2ObjectMap<IHeatCollector>> heatSources = new HashMap<>();
        for (IHeatCollector collector : collectors) {
            this.collectSources(collector, heatSources);
        }
        for (Entry entry : heatSources.keySet()) {
            int heat = entry.accepts();
            for (IHeatCollector entity : heatSources.get(entry).values()) {
                heat = entity.inputHeat(heat);
                if (heat == 0) break;
            }
            if (this.level.getGameTime() % entry.entry().timeToTransform() == 0) {
                this.level.setBlockAndUpdate(entry.pos(), entry.transform());
            }
        }
    }

    private void collectSources(IHeatCollector collector, Map<Entry, Double2ObjectMap<IHeatCollector>> heatSources) {
        BlockPos collectorPos = collector.getCollectorPos();
        int collectorRange = collector.getCollectorRange();
        int overlapRange = collectorRange + AnvilCraft.CONFIG.machines.infiniteCollectorRange;
        Map<Entry, Double2ObjectMap<IHeatCollector>> heatSourcesCache = new HashMap<>();
        for (BlockPos pos : BlockPos.betweenClosed(
            collectorPos.above(overlapRange).east(overlapRange).south(overlapRange),
            collectorPos.below(overlapRange).west(overlapRange).north(overlapRange)
        )) {
            pos = pos.immutable();
            if (!this.level.isLoaded(pos)) continue;
            BlockState state = this.level.getBlockState(pos);
            if (!pos.equals(collectorPos)) {
                int otherCollectorRange = collector instanceof InfiniteCollectorBlockEntity
                    && state.is(ModBlocks.VOID_ENERGY_COLLECTOR.get())
                    ? VoidEnergyCollectorBlockEntity.RANGE : this.getCollectorRange(state);
                if (otherCollectorRange > 0
                    && this.isRangeOverlapping(collectorPos, pos, collectorRange, otherCollectorRange)) {
                    collector.setCollectorWorking(false);
                    return;
                }
            }
            if (Math.abs(pos.getX() - collectorPos.getX()) > collectorRange
                || Math.abs(pos.getY() - collectorPos.getY()) > collectorRange
                || Math.abs(pos.getZ() - collectorPos.getZ()) > collectorRange
            ) {
                continue;
            }
            BlockPos finalPos = pos;
            HeatCollectorManager.getEntry(state)
                .ifPresent(entry -> {
                    heatSourcesCache.computeIfAbsent(new Entry(finalPos, state, entry), _ -> new Double2ObjectAVLTreeMap<>())
                        .put(
                            Vector3i.distance(
                                finalPos.getX(), finalPos.getY(), finalPos.getZ(),
                                collector.getCollectorPos().getX(), collector.getCollectorPos().getY(), collector.getCollectorPos().getZ()
                            ), collector
                    );
                    TriggerUtil.heatCollectOn(this.level, finalPos, state, this.level.getBlockEntity(finalPos));
                });
        }
        collector.setCollectorWorking(true);
        for (var entry : heatSourcesCache.entrySet()) {
            heatSources
                .computeIfAbsent(entry.getKey(), _ -> new Double2ObjectAVLTreeMap<>())
                .putAll(entry.getValue());
        }
    }

    private boolean isRangeOverlapping(
        BlockPos collectorPos,
        BlockPos otherPos,
        int collectorRange,
        int otherCollectorRange
    ) {
        return Math.abs(otherPos.getX() - collectorPos.getX()) <= collectorRange + otherCollectorRange
            && Math.abs(otherPos.getY() - collectorPos.getY()) <= collectorRange + otherCollectorRange
            && Math.abs(otherPos.getZ() - collectorPos.getZ()) <= collectorRange + otherCollectorRange;
    }

    private int getCollectorRange(BlockState state) {
        if (state.is(ModBlocks.HEAT_COLLECTOR)) return 2;
        if (state.is(ModBlocks.INFINITE_COLLECTOR)) return AnvilCraft.CONFIG.machines.infiniteCollectorRange;
        return 0;
    }

    /// 获取收集器的List集合(以从西北到东南排序)
    private List<IHeatCollector> getCollectorsFromNWToSE() {
        List<IHeatCollector> collectors = new ArrayList<>();
        // 先复制一份位置集合再遍历，避免遍历过程中移除失效收集器触发并发修改
        for (BlockPos pos : HeatCollectorManager.copyPositions(this.heatCollectors)) {
            Util.castSafely(this.level.getBlockEntity(pos), HeatCollectorBlockEntity.class)
                .ifPresentOrElse(collectors::add, () -> this.heatCollectors.remove(pos));
        }
        for (BlockPos pos : HeatCollectorManager.copyPositions(this.infiniteCollectors)) {
            Util.castSafely(this.level.getBlockEntity(pos), InfiniteCollectorBlockEntity.class)
                .ifPresentOrElse(collectors::add, () -> this.infiniteCollectors.remove(pos));
        }
        collectors.sort(Comparator.comparing(IHeatCollector::getCollectorPos));
        return collectors;
    }

    private static List<BlockPos> copyPositions(Set<BlockPos> positions) {
        synchronized (positions) {
            return List.copyOf(positions);
        }
    }

    private record Entry(BlockPos pos, BlockState state, HeatSourceEntry entry) {
        public int accepts() {
            return this.entry.accepts(this.state);
        }

        public BlockState transform() {
            return this.entry.transform(this.state);
        }

        @Override
        public boolean equals(Object obj) {
            return obj == this || (obj instanceof Entry entry1 && this.pos.equals(entry1.pos));
        }
    }
}
