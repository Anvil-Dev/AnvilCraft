package dev.dubhe.anvilcraft.client.event;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.client.init.ModRenderTypes;
import dev.dubhe.anvilcraft.client.support.FeatureBufferInterceptor;
import dev.dubhe.anvilcraft.integration.iris.IrisState;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.ARGB;
import net.neoforged.neoforge.client.model.pipeline.VertexConsumerWrapper;
import org.jspecify.annotations.NullMarked;

import java.util.HashMap;
import java.util.Map;

@NullMarked
final class HammerGhostBuffers implements FeatureBufferInterceptor.Handler {
    private static final Map<RenderType, RenderType> SPECIAL_LAYERS = new HashMap<>();
    private static final Map<RenderPipeline, RenderPipeline> PIPELINES = new HashMap<>();
    private final Map<RenderType, RenderType> layers = new HashMap<>();
    private final RenderType blockLayer;

    HammerGhostBuffers(RenderType blockLayer) {
        this.blockLayer = blockLayer;
    }

    static void clearLayers() {
        SPECIAL_LAYERS.clear();
    }

    @Override
    public RenderType remapRenderType(RenderType type) {
        return this.layers.computeIfAbsent(type, this::ghostLayer);
    }

    @Override
    public VertexConsumer wrapConsumer(RenderType originalType, RenderType remappedType, VertexConsumer delegate) {
        boolean shaderTint = remappedType == ModRenderTypes.TRANSLUCENT_COLORED_OVERLAY;
        return new VertexConsumerWrapper(delegate) {
            @Override
            public VertexConsumer setColor(int color) {
                return this.setColor(ARGB.red(color), ARGB.green(color), ARGB.blue(color), ARGB.alpha(color));
            }

            @Override
            public VertexConsumer setColor(int red, int green, int blue, int alpha) {
                this.parent.setColor(shaderTint ? red : red * 3 / 5, shaderTint ? green : green * 9 / 10, blue, alpha * 3 / 5);
                return this;
            }
        };
    }

    RenderType ghostLayer(RenderType type) {
        var texture = type.state.textures.get("Sampler0");
        if (texture != null) {
            if (IrisState.isBlockFormat(type.format()) && texture.location().equals(Sheets.BLOCKS_MAPPER.sheet())) {
                return this.blockLayer;
            }
            if (type.format() == DefaultVertexFormat.ENTITY) {
                return RenderTypes.entityTranslucentCull(texture.location());
            }
        }
        if (type.hasBlending()) {
            return type;
        }
        return SPECIAL_LAYERS.computeIfAbsent(type, HammerGhostBuffers::blendLayer);
    }

    private static RenderType blendLayer(RenderType type) {
        var pipeline = PIPELINES.computeIfAbsent(type.nonOitPipeline, source -> {
            var blended = source.toBuilder()
                .withLocation(AnvilCraft.of("pipeline/hammer_ghost/" + PIPELINES.size()))
                .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                .build();
            IrisState.copyPipeline(source, blended);
            return blended;
        });
        var setup = RenderSetup.nonOitBuilder(pipeline)
            .setLayeringTransform(type.state.layeringTransform)
            .setTextureTransform(type.state.textureTransform);
        type.state.textures.forEach((name, binding) -> setup.withTexture(name, binding.location(), binding.sampler()));
        if (FeatureBufferInterceptor.hasSampler(pipeline, "Sampler1")) {
            setup.useOverlay();
        }
        if (FeatureBufferInterceptor.hasSampler(pipeline, "Sampler2")) {
            setup.useLightmap();
        }
        return RenderType.create("anvilcraft:hammer_ghost", setup.createRenderSetup());
    }
}
