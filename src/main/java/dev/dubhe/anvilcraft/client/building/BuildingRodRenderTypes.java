package dev.dubhe.anvilcraft.client.building;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.client.init.ModRenderPipelines;
import dev.dubhe.anvilcraft.client.support.FeatureBufferInterceptor;
import dev.dubhe.anvilcraft.integration.iris.IrisState;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.pipeline.variant.EntityRenderPipelineVariant;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;

import java.util.LinkedHashMap;
import java.util.Map;

final class BuildingRodRenderTypes {
    static final RenderType BLOCK_GHOST = blockLayer(ModRenderPipelines.BUILDING_ROD_GHOST);
    static final RenderType PLACED = blockLayer(ModRenderPipelines.BUILDING_ROD_PLACED);
    private static final Map<RenderType, RenderType> TYPES = new LinkedHashMap<>();
    private static final Map<RenderPipeline, RenderPipeline> PIPELINES = new LinkedHashMap<>();

    static void clearLayers() {
        TYPES.clear();
    }

    private BuildingRodRenderTypes() {
    }

    private static RenderType blockLayer(RenderPipeline pipeline) {
        return RenderType.create(pipeline.getLocation().toString(), RenderSetup.nonOitBuilder(pipeline)
            .useLightmap()
            .sortOnUpload()
            .withTexture("Sampler0", Sheets.BLOCKS_MAPPER.sheet())
            .createRenderSetup());
    }

    static RenderType ghost(RenderType original) {
        var texture = original.state.textures.get("Sampler0");
        if (IrisState.isBlockFormat(original.format()) && texture != null && texture.location().equals(Sheets.BLOCKS_MAPPER.sheet())) {
            return BLOCK_GHOST;
        }
        if (original.hasBlending()) {
            return original;
        }
        return TYPES.computeIfAbsent(original, type -> {
            var previous = type.state;
            boolean entity = type.format() == DefaultVertexFormat.ENTITY
                && previous.textures.containsKey("Sampler0");
            var source = entity
                ? RenderPipelines.entity(new RenderPipelines.EntityParameters(EntityRenderPipelineVariant.TRANSLUCENT_CULL, null))
                : type.nonOitPipeline;
            var pipeline = PIPELINES.computeIfAbsent(source, originalPipeline -> {
                var blended = originalPipeline.toBuilder()
                    .withLocation(AnvilCraft.of("pipeline/blueprint_entity_" + PIPELINES.size()))
                    .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                    .build();
                IrisState.copyPipeline(originalPipeline, blended);
                return blended;
            });
            var builder = RenderSetup.nonOitBuilder(pipeline)
                .sortOnUpload()
                .setLayeringTransform(previous.layeringTransform)
                .setTextureTransform(previous.textureTransform);
            previous.textures.forEach((name, binding) -> {
                if (FeatureBufferInterceptor.hasSampler(pipeline, name)) {
                    builder.withTexture(name, binding.location(), binding.sampler());
                }
            });
            if (entity || previous.useOverlay) {
                builder.useOverlay();
            }
            if (entity || previous.useLightmap) {
                builder.useLightmap();
            }
            return RenderType.create("anvilcraft:blueprint_entity", builder.createRenderSetup());
        });
    }
}
