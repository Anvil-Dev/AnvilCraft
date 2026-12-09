package dev.dubhe.anvilcraft.client.renderer.blockentity.state;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.FluidRenderer;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public record WorldFluidRenderState(Map<ChunkSectionLayer, List<Vertex>> layers) {
    public static WorldFluidRenderState extract(BlockAndTintGetter level, BlockPos pos, BlockState state) {
        var models = Minecraft.getInstance().getModelManager().getFluidStateModelSet();
        var renderer = new FluidRenderer(models);
        var fluid = state.getFluidState();
        int baseX = pos.getX() & 15;
        int baseY = pos.getY() & 15;
        int baseZ = pos.getZ() & 15;
        Map<ChunkSectionLayer, List<Vertex>> builders = new EnumMap<>(ChunkSectionLayer.class);
        FluidRenderer.Output output = (layer, fx, fy, fz, quad, color, brightness, lightCoords) -> {
            List<Vertex> list = builders.computeIfAbsent(layer, ignored -> new ArrayList<>());
            int shadedColor = ARGB.color(
                ARGB.alpha(color),
                ARGB.red(color) * brightness / 255,
                ARGB.green(color) * brightness / 255,
                ARGB.blue(color) * brightness / 255
            );
            var normal = quad.direction().getUnitVec3f();
            for (int vertex = 0; vertex < 4; vertex++) {
                var point = quad.position(vertex);
                long packedUv = quad.packedUV(vertex);
                list.add(new Vertex(
                    fx - baseX + point.x(),
                    fy - baseY + point.y(),
                    fz - baseZ + point.z(),
                    shadedColor,
                    UVPair.unpackU(packedUv),
                    UVPair.unpackV(packedUv),
                    OverlayTexture.NO_OVERLAY,
                    lightCoords,
                    normal.x(),
                    normal.y(),
                    normal.z()
                ));
            }
        };
        var custom = models.get(fluid).customRenderer();
        if (custom == null || !custom.renderFluid(renderer, fluid, level, pos, output, state)) {
            renderer.tesselate(level, pos, output, state, fluid);
        }
        Map<ChunkSectionLayer, List<Vertex>> layers = new EnumMap<>(ChunkSectionLayer.class);
        builders.forEach((layer, vertices) -> layers.put(layer, List.copyOf(vertices)));
        return new WorldFluidRenderState(Map.copyOf(layers));
    }

    public void submit(PoseStack pose, SubmitNodeCollector collector) {
        this.layers.forEach((layer, vertices) -> {
            if (vertices.isEmpty()) return;
            var type = switch (layer) {
                case SOLID -> RenderTypes.solidMovingBlock();
                case CUTOUT -> RenderTypes.cutoutMovingBlock();
                case TRANSLUCENT -> RenderTypes.translucentMovingBlock();
            };
            collector.submitCustomGeometry(pose, type, (submittedPose, output) -> {
                for (Vertex vertex : vertices) {
                    output.addVertex(submittedPose, vertex.x, vertex.y, vertex.z).setColor(vertex.color)
                        .setUv(vertex.u, vertex.v).setOverlay(vertex.overlay).setLight(vertex.light)
                        .setNormal(submittedPose, vertex.nx, vertex.ny, vertex.nz);
                }
            });
        });
    }

    public record Vertex(float x, float y, float z, int color, float u, float v, int overlay, int light,
                         float nx, float ny, float nz) {
    }
}
