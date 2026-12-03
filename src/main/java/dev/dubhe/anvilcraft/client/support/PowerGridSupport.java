package dev.dubhe.anvilcraft.client.support;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.dubhe.anvilcraft.api.power.PowerComponentInfo;
import dev.dubhe.anvilcraft.api.power.SimplePowerGrid;
import dev.dubhe.anvilcraft.client.AnvilCraftClient;
import dev.dubhe.anvilcraft.client.init.ModRenderTargets;
import dev.dubhe.anvilcraft.client.init.ModRenderTypes;
import dev.dubhe.anvilcraft.client.renderer.Line;
import dev.dubhe.anvilcraft.client.renderer.RenderState;
import dev.dubhe.anvilcraft.constant.Constant;
import dev.dubhe.anvilcraft.network.PowerGridSyncChunkPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class PowerGridSupport {
    private static final Map<Integer, SimplePowerGrid> GRID_MAP = new ConcurrentHashMap<>();
    private static final Map<String, Map<BlockPos, SimplePowerGrid>> GRID_BY_LEVEL_AND_POS = new ConcurrentHashMap<>();
    private static final Object GRID_LOCK = new Object();
    private static final Map<Integer, PendingGridSync> PENDING = Collections.synchronizedMap(new HashMap<>());
    private static volatile @Nullable ResourceKey<Level> cachedLevelKey;
    private static volatile @Nullable String cachedLevelId;

    public static Map<Integer, SimplePowerGrid> getGridMap() {
        return PowerGridSupport.GRID_MAP;
    }

    public static Optional<SimplePowerGrid> findGrid(BlockPos pos) {
        String level = PowerGridSupport.currentLevelId();
        if (level != null) {
            return PowerGridSupport.findGrid(level, pos);
        }
        for (Map<BlockPos, SimplePowerGrid> posMap : PowerGridSupport.GRID_BY_LEVEL_AND_POS.values()) {
            SimplePowerGrid grid = posMap.get(pos);
            if (grid != null) {
                return Optional.of(grid);
            }
        }
        return Optional.empty();
    }

    public static Optional<SimplePowerGrid> findGrid(String level, BlockPos pos) {
        Map<BlockPos, SimplePowerGrid> posMap = PowerGridSupport.GRID_BY_LEVEL_AND_POS.get(level);
        if (posMap == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(posMap.get(pos));
    }

    private static @Nullable String currentLevelId() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null || minecraft.level == null) {
            return null;
        }
        ResourceKey<Level> dimension = minecraft.level.dimension();
        if (dimension == PowerGridSupport.cachedLevelKey) {
            return PowerGridSupport.cachedLevelId;
        }
        String levelId = dimension.location().toString();
        PowerGridSupport.cachedLevelId = levelId;
        PowerGridSupport.cachedLevelKey = dimension;
        return levelId;
    }

    /**
     * 渲染
     */
    public static void render(PoseStack poseStack, MultiBufferSource.BufferSource bufferSource, Vec3 camera) {
        if (Minecraft.getInstance().level == null) return;
        String level = Minecraft.getInstance().level.dimension().location().toString();
        VertexConsumer consumer = bufferSource.getBuffer(RenderType.lines());
        for (SimplePowerGrid grid : PowerGridSupport.GRID_MAP.values()) {
            if (!grid.shouldRender(camera)) continue;
            if (!grid.getLevel().equals(level)) continue;
            grid.requestGridOutline();
            for (Line line : grid.getPowerGridBoundLines()) {
                line.render(poseStack, consumer, camera, grid.getColor());
            }
        }
    }

    public static void renderEnhancedTransmitterLine(PoseStack poseStack, MultiBufferSource.BufferSource bufferSource, Vec3 camera) {
        if (!RenderState.isEnhancedRenderingAvailable() || !RenderState.isBloomEffectEnabled()) return;
        if (!AnvilCraftClient.CONFIG.graphics.renderPowerTransmitterLines) return;
        if (Minecraft.getInstance().level == null) return;
        if (ModRenderTargets.getBloomTarget() != null) {
            ModRenderTargets.getBloomTarget().setClearColor(0, 0, 0, 0);
            ModRenderTargets.getBloomTarget().clear(Minecraft.ON_OSX);
            ModRenderTargets.getBloomTarget().copyDepthFrom(Minecraft.getInstance().getMainRenderTarget());
        }
        String level = Minecraft.getInstance().level.dimension().location().toString();

        VertexConsumer consumer1 = bufferSource.getBuffer(ModRenderTypes.LINE_BLOOM);
        for (SimplePowerGrid grid : PowerGridSupport.GRID_MAP.values()) {
            if (!grid.shouldRender(camera)) continue;
            if (!grid.getLevel().equals(level)) continue;
            grid.getPowerTransmitterLines().forEach(it -> it.render(poseStack, consumer1, camera, Constant.TRANSMITTER_LINE_COLOR));
        }
        bufferSource.endBatch();
    }

    public static void renderTransmitterLine(PoseStack poseStack, MultiBufferSource.BufferSource bufferSource, Vec3 camera) {
        if (RenderState.isEnhancedRenderingAvailable() && RenderState.isBloomEffectEnabled()) return;
        if (!AnvilCraftClient.CONFIG.graphics.renderPowerTransmitterLines) return;
        if (Minecraft.getInstance().level == null) return;
        String level = Minecraft.getInstance().level.dimension().location().toString();
        VertexConsumer consumer = bufferSource.getBuffer(RenderType.LINES);
        for (SimplePowerGrid grid : PowerGridSupport.GRID_MAP.values()) {
            if (!grid.shouldRender(camera)) continue;
            if (!grid.getLevel().equals(level)) continue;
            grid.getPowerTransmitterLines().forEach(it -> it.render(poseStack, consumer, camera, Constant.TRANSMITTER_LINE_COLOR));
        }
    }

    public static void mergeSyncChunk(PowerGridSyncChunkPacket packet) {
        int key = packet.gridId();
        int totalChunks = packet.totalChunks();
        int chunkIndex = packet.chunkIndex();
        if (totalChunks <= 0 || chunkIndex < 0 || chunkIndex >= totalChunks) {
            return;
        }
        PENDING.compute(key, (id, pending) -> {
            if (pending == null || pending.totalChunks != packet.totalChunks()) {
                pending = new PendingGridSync(packet.totalChunks());
            }
            pending.chunks[packet.chunkIndex()] = List.copyOf(packet.components());
            pending.generate = packet.generate();
            pending.consume = packet.consume();
            pending.infinitePower = packet.infinitePower();
            if (pending.isComplete()) {
                List<PowerComponentInfo> all = new ArrayList<>();
                for (List<PowerComponentInfo> chunk : pending.chunks) {
                    if (chunk != null) {
                        all.addAll(chunk);
                    }
                }
                SimplePowerGrid grid = new SimplePowerGrid(
                    packet.gridId(),
                    packet.level(),
                    packet.pos(),
                    all,
                    pending.generate,
                    pending.consume,
                    pending.infinitePower
                );
                PowerGridSupport.installGrid(grid);
                return null;
            }
            return pending;
        });
    }

    private static void installGrid(SimplePowerGrid grid) {
        synchronized (PowerGridSupport.GRID_LOCK) {
            SimplePowerGrid previous = PowerGridSupport.GRID_MAP.put(grid.getId(), grid);
            grid.rebuildTransmitterVisualLines(previous);
            PowerGridSupport.indexGrid(grid);
            if (previous != null && previous != grid) {
                PowerGridSupport.unindexGrid(previous);
                previous.destroy();
            }
        }
    }

    public static void removeGrid(int gridId) {
        PowerGridSupport.PENDING.remove(gridId);
        synchronized (PowerGridSupport.GRID_LOCK) {
            SimplePowerGrid powerGrid = PowerGridSupport.GRID_MAP.remove(gridId);
            if (powerGrid != null) {
                PowerGridSupport.unindexGrid(powerGrid);
                powerGrid.destroy();
            }
        }
    }

    public static void clearAllGrid() {
        PowerGridSupport.PENDING.clear();
        synchronized (PowerGridSupport.GRID_LOCK) {
            SimplePowerGrid.recreateExecutorLimitedParallelism();
            for (SimplePowerGrid value : PowerGridSupport.GRID_MAP.values()) {
                value.destroy();
            }
            PowerGridSupport.GRID_MAP.clear();
            PowerGridSupport.GRID_BY_LEVEL_AND_POS.clear();
        }
    }

    private static void indexGrid(SimplePowerGrid grid) {
        Map<BlockPos, SimplePowerGrid> posMap = PowerGridSupport.GRID_BY_LEVEL_AND_POS.computeIfAbsent(
            grid.getLevel(),
            ignored -> new ConcurrentHashMap<>()
        );
        for (BlockPos block : grid.getBlocks()) {
            posMap.put(block, grid);
        }
    }

    private static void unindexGrid(SimplePowerGrid grid) {
        Map<BlockPos, SimplePowerGrid> posMap = PowerGridSupport.GRID_BY_LEVEL_AND_POS.get(grid.getLevel());
        if (posMap == null) {
            return;
        }
        for (BlockPos block : grid.getBlocks()) {
            posMap.remove(block, grid);
        }
        if (posMap.isEmpty()) {
            PowerGridSupport.GRID_BY_LEVEL_AND_POS.remove(grid.getLevel(), posMap);
        }
    }

    private static final class PendingGridSync {
        private final int totalChunks;
        private final List<PowerComponentInfo>[] chunks;
        private int generate;
        private int consume;
        private boolean infinitePower;

        @SuppressWarnings("unchecked")
        private PendingGridSync(int totalChunks) {
            this.totalChunks = totalChunks;
            this.chunks = new List[totalChunks];
        }

        private boolean isComplete() {
            for (List<PowerComponentInfo> chunk : this.chunks) {
                if (chunk == null) return false;
            }
            return true;
        }
    }
}
