package dev.dubhe.anvilcraft.client.support;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.anvilcraft.lib.v2.util.client.Line;
import dev.dubhe.anvilcraft.api.power.PowerComponentInfo;
import dev.dubhe.anvilcraft.api.power.SimplePowerGrid;
import dev.dubhe.anvilcraft.client.AnvilCraftClient;
import dev.dubhe.anvilcraft.client.init.ModRenderTypes;
import dev.dubhe.anvilcraft.client.renderer.RenderState;
import dev.dubhe.anvilcraft.constant.Constant;
import dev.dubhe.anvilcraft.network.PowerGridSyncChunkPacket;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4fc;
import org.joml.Vector4f;
import org.jspecify.annotations.Nullable;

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
        String levelId = dimension.identifier().toString();
        PowerGridSupport.cachedLevelId = levelId;
        PowerGridSupport.cachedLevelKey = dimension;
        return levelId;
    }

    /// 渲染
    public static void submitPowerGridBounds(PoseStack poseStack, SubmitNodeCollector nodeCollector, Vec3 camera) {
        if (Minecraft.getInstance().level == null) return;
        String level = Minecraft.getInstance().level.dimension().identifier().toString();
        List<SimplePowerGrid> gridsToRender = new ArrayList<>();
        for (SimplePowerGrid grid : PowerGridSupport.GRID_MAP.values()) {
            if (!grid.shouldRender(camera)) continue;
            if (!grid.getLevel().equals(level)) continue;
            grid.requestGridOutline();
            if (grid.getPowerGridBoundLines().isEmpty()) continue;
            gridsToRender.add(grid);
        }
        if (gridsToRender.isEmpty()) return;
        float width = lineWidth();
        nodeCollector.submitCustomGeometry(poseStack, RenderTypes.lines(), (pose, buffer) -> {
            Matrix4fc modelView = RenderSystem.getModelViewMatrixCopy();
            Vector4f start = new Vector4f();
            Vector4f end = new Vector4f();
            Vector4f startView = new Vector4f();
            Vector4f endView = new Vector4f();
            for (SimplePowerGrid grid : gridsToRender) {
                int color = grid.getColor();
                for (Line line : grid.getPowerGridBoundLines()) {
                    start.set(line.start().x - camera.x, line.start().y - camera.y, line.start().z - camera.z, 1);
                    end.set(line.end().x - camera.x, line.end().y - camera.y, line.end().z - camera.z, 1);
                    start.mul(modelView, startView);
                    end.mul(modelView, endView);
                    if (!clipToNearPlane(start, end, startView.z, endView.z)) {
                        continue;
                    }
                    float dx = end.x - start.x;
                    float dy = end.y - start.y;
                    float dz = end.z - start.z;
                    buffer.addVertex(pose, start.x, start.y, start.z).setNormal(pose, dx, dy, dz).setColor(color).setLineWidth(width);
                    buffer.addVertex(pose, end.x, end.y, end.z).setNormal(pose, dx, dy, dz).setColor(color).setLineWidth(width);
                }
            }
        });
    }

    // 线着色器在裁剪前投影并扩展线宽，跨过相机的线段会被拉成楔形。
    private static boolean clipToNearPlane(Vector4f start, Vector4f end, float startZ, float endZ) {
        float nearZ = -Camera.PROJECTION_Z_NEAR;
        boolean clipStart = startZ > nearZ;
        boolean clipEnd = endZ > nearZ;
        if (clipStart && clipEnd) {
            return false;
        }
        if (clipStart || clipEnd) {
            float denom = endZ - startZ;
            if (Math.abs(denom) < 1e-9f) {
                return false;
            }
            float intersection = Math.clamp((nearZ - startZ) / denom, 0f, 1f);
            start.lerp(end, intersection, clipStart ? start : end);
        }
        return !start.equals(end);
    }

    public static void submitEnhancedTransmitterLine(PoseStack poseStack, SubmitNodeCollector collector, Vec3 camera) {
        if (!RenderState.isEnhancedRenderingAvailable() || !RenderState.isBloomEffectEnabled()) return;
        submitTransmitterLines(poseStack, collector, camera, ModRenderTypes.LINE_BLOOM);
    }

    public static void submitTransmitterLine(PoseStack poseStack, SubmitNodeCollector collector, Vec3 camera) {
        if (RenderState.isEnhancedRenderingAvailable() && RenderState.isBloomEffectEnabled()) return;
        submitTransmitterLines(poseStack, collector, camera, RenderTypes.lines());
    }

    private static void submitTransmitterLines(
        PoseStack poseStack, SubmitNodeCollector collector, Vec3 camera,
        RenderType renderType
    ) {
        if (!AnvilCraftClient.CONFIG.graphics.renderPowerTransmitterLines || Minecraft.getInstance().level == null) return;
        String level = Minecraft.getInstance().level.dimension().identifier().toString();
        List<Line> lines = new ArrayList<>();
        synchronized (GRID_MAP) {
            for (SimplePowerGrid grid : GRID_MAP.values()) {
                if (grid.shouldRender(camera) && grid.getLevel().equals(level)) lines.addAll(grid.getPowerTransmitterLines());
            }
        }
        if (lines.isEmpty()) return;
        float width = lineWidth();
        collector.submitCustomGeometry(poseStack, renderType, (pose, buffer) -> {
            for (Line line : lines) renderLine(line, pose, buffer, camera, Constant.TRANSMITTER_LINE_COLOR, width);
        });
    }

    private static float lineWidth() {
        return Math.max(2.5F, Minecraft.getInstance().getWindow().getWidth() / 1920.0F * 2.5F);
    }

    private static void renderLine(Line line, PoseStack.Pose pose, VertexConsumer buffer, Vec3 camera, int color, float width) {
        float dx = (float) (line.start().x - line.end().x) / line.length();
        float dy = (float) (line.start().y - line.end().y) / line.length();
        float dz = (float) (line.start().z - line.end().z) / line.length();
        buffer.addVertex(pose.pose(), (float) (line.start().x - camera.x), (float) (line.start().y - camera.y),
            (float) (line.start().z - camera.z)).setColor(color).setLineWidth(width).setNormal(pose, dx, dy, dz);
        buffer.addVertex(pose.pose(), (float) (line.end().x - camera.x), (float) (line.end().y - camera.y),
            (float) (line.end().z - camera.z)).setColor(color).setLineWidth(width).setNormal(pose, dx, dy, dz);
    }

    public static void mergeSyncChunk(PowerGridSyncChunkPacket packet) {
        int count = packet.totalChunks();
        int index = packet.chunkIndex();
        if (count <= 0 || index < 0 || index >= count) return;
        PENDING.compute(packet.gridId(), (id, pending) -> {
            if (pending == null || !pending.matches(packet)) {
                pending = new PendingGridSync(packet);
            }
            pending.chunks.put(index, packet.components());
            if (!pending.complete()) return pending;
            List<PowerComponentInfo> components = new ArrayList<>();
            for (int part = 0; part < count; part++) components.addAll(pending.chunks.get(part));
            installGrid(new SimplePowerGrid(packet.gridId(), packet.level(), packet.pos(), components,
                packet.generate(), packet.consume(), packet.infinitePower()));
            return null;
        });
    }

    public static void acceptGrid(SimplePowerGrid grid) {
        PENDING.remove(grid.getId());
        installGrid(grid);
    }

    private static void installGrid(SimplePowerGrid grid) {
        if (grid.getBlocks().isEmpty()) {
            // 合并分片时仍在更新待收表，不能在这里再次修改同一条分片记录。
            clearInstalledGrid(grid.getId());
            return;
        }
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

    public static void removeGrid(int id) {
        PowerGridSupport.PENDING.remove(id);
        clearInstalledGrid(id);
    }

    private static void clearInstalledGrid(int id) {
        synchronized (PowerGridSupport.GRID_LOCK) {
            @Nullable SimplePowerGrid grid = PowerGridSupport.GRID_MAP.remove(id);
            if (grid != null) {
                PowerGridSupport.unindexGrid(grid);
                grid.destroy();
            }
        }
    }

    private static final class PendingGridSync {
        private final PowerGridSyncChunkPacket first;
        private final Map<Integer, List<PowerComponentInfo>> chunks = new HashMap<>();

        private PendingGridSync(PowerGridSyncChunkPacket first) {
            this.first = first;
        }

        // 电网编号会被复用，不能只根据编号和分片数量拼接不同维度或不同状态的快照。
        private boolean matches(PowerGridSyncChunkPacket packet) {
            return this.first.totalChunks() == packet.totalChunks()
                && this.first.level().equals(packet.level())
                && this.first.pos().equals(packet.pos())
                && this.first.generate() == packet.generate()
                && this.first.consume() == packet.consume()
                && this.first.infinitePower() == packet.infinitePower();
        }

        private boolean complete() {
            return this.chunks.size() == this.first.totalChunks();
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
}
