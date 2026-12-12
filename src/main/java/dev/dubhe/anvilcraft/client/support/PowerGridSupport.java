package dev.dubhe.anvilcraft.client.support;

import com.google.common.collect.Maps;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.anvilcraft.lib.v2.util.client.Line;
import dev.dubhe.anvilcraft.api.power.PowerComponentInfo;
import dev.dubhe.anvilcraft.api.power.PowerGridIndex;
import dev.dubhe.anvilcraft.api.power.SimplePowerGrid;
import dev.dubhe.anvilcraft.client.AnvilCraftClient;
import dev.dubhe.anvilcraft.client.init.ModRenderTypes;
import dev.dubhe.anvilcraft.client.renderer.RenderState;
import dev.dubhe.anvilcraft.constant.Constant;
import dev.dubhe.anvilcraft.network.PowerGridSyncChunkPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class PowerGridSupport {
    private static final Map<Integer, PowerGridVisual> VISUALS = new ConcurrentHashMap<>();
    private static final Map<Integer, SimplePowerGrid> GRIDS = Collections.unmodifiableMap(
        Maps.transformValues(VISUALS, visual -> visual.grid)
    );
    private static final Map<Integer, PendingGridSync> PENDING = new HashMap<>();

    public static Map<Integer, SimplePowerGrid> getGridMap() {
        return GRIDS;
    }

    public static Optional<SimplePowerGrid> findGrid(BlockPos pos) {
        return PowerGridIndex.find(Minecraft.getInstance().level, pos);
    }

    public static Optional<SimplePowerGrid> findGrid(String level, BlockPos pos) {
        return PowerGridIndex.find(Identifier.parse(level), pos);
    }

    public static void submitPowerGridBounds(PoseStack poseStack, SubmitNodeCollector nodeCollector, Vec3 camera) {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null) {
            return;
        }
        String level = client.level.dimension().identifier().toString();
        int distance = client.options.getEffectiveRenderDistance() * 16;
        List<PowerGridVisual> gridsToRender = new ArrayList<>();
        for (PowerGridVisual grid : VISUALS.values()) {
            if (grid.visible(level, camera, distance) && !grid.outline().isEmpty()) {
                gridsToRender.add(grid);
            }
        }
        if (gridsToRender.isEmpty()) {
            return;
        }
        float width = lineWidth();
        nodeCollector.submitCustomGeometry(
            poseStack, RenderTypes.lines(), (pose, buffer) -> {
                for (PowerGridVisual grid : gridsToRender) {
                    for (Line line : grid.outline()) {
                        renderLine(line, pose, buffer, camera, grid.color, width);
                    }
                }
            }
        );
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
        Minecraft client = Minecraft.getInstance();
        if (!AnvilCraftClient.CONFIG.graphics.renderPowerTransmitterLines || client.level == null) {
            return;
        }
        String level = client.level.dimension().identifier().toString();
        int distance = client.options.getEffectiveRenderDistance() * 16;
        List<Line> lines = new ArrayList<>();
        for (PowerGridVisual visual : VISUALS.values()) {
            if (!visual.links.isEmpty() && visual.visible(level, camera, distance)) {
                lines.addAll(visual.links);
            }
        }
        if (lines.isEmpty()) {
            return;
        }
        float width = lineWidth();
        collector.submitCustomGeometry(poseStack, renderType, (pose, buffer) -> {
            for (Line line : lines) {
                renderLine(line, pose, buffer, camera, Constant.TRANSMITTER_LINE_COLOR, width);
            }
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

    public static synchronized void mergeSyncChunk(PowerGridSyncChunkPacket packet) {
        int count = packet.totalChunks();
        int index = packet.chunkIndex();
        if (count <= 0 || index < 0 || index >= count) {
            return;
        }
        int id = packet.gridId();
        @Nullable PendingGridSync pending = PENDING.get(id);
        if (pending == null || !pending.matches(packet)) {
            pending = new PendingGridSync(packet);
            PENDING.put(id, pending);
        }
        pending.chunks.put(index, packet.components());
        if (!pending.complete()) {
            return;
        }
        List<PowerComponentInfo> components = new ArrayList<>();
        for (int part = 0; part < count; part++) {
            components.addAll(pending.chunks.get(part));
        }
        acceptGrid(new SimplePowerGrid(id, packet.level(), packet.pos(), components,
            packet.generate(), packet.consume(), packet.infinitePower()));
    }

    public static synchronized void acceptGrid(SimplePowerGrid grid) {
        int id = grid.getId();
        if (grid.getPowerComponentInfoList().isEmpty()) {
            removeGrid(id);
            return;
        }
        PENDING.remove(id);
        @Nullable PowerGridVisual previous = VISUALS.get(id);
        if (previous != null && previous.grid == grid) {
            return;
        }
        PowerGridVisual visual = new PowerGridVisual(grid, previous);
        VISUALS.put(id, visual);
        PowerGridIndex.index(grid);
        if (previous != null) {
            PowerGridIndex.remove(previous.grid);
            previous.cancel();
        }
    }

    public static synchronized void removeGrid(int id) {
        PENDING.remove(id);
        @Nullable PowerGridVisual visual = VISUALS.remove(id);
        if (visual != null) {
            PowerGridIndex.remove(visual.grid);
            visual.cancel();
        }
    }

    private static final class PendingGridSync {
        private final int count;
        private final String level;
        private final BlockPos origin;
        private final Map<Integer, List<PowerComponentInfo>> chunks = new HashMap<>();

        private PendingGridSync(PowerGridSyncChunkPacket packet) {
            this.count = packet.totalChunks();
            this.level = packet.level();
            this.origin = packet.pos().immutable();
        }

        private boolean matches(PowerGridSyncChunkPacket packet) {
            return this.count == packet.totalChunks() && this.level.equals(packet.level()) && this.origin.equals(packet.pos());
        }

        private boolean complete() {
            return this.chunks.size() == this.count;
        }
    }

    public static synchronized void clearAllGrid() {
        PENDING.clear();
        VISUALS.values().forEach(PowerGridVisual::cancel);
        VISUALS.clear();
        PowerGridIndex.clear();
        PowerGridVisual.shutdown();
    }
}
