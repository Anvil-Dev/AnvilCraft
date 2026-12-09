package dev.dubhe.anvilcraft.client.renderer.mun;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.UniformType;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.client.init.ModRenderPipelines;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPassLayouts;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;

import java.util.Optional;

@EventBusSubscriber(modid = AnvilCraft.MOD_ID, value = Dist.CLIENT)
public final class MunSkyPipelines {
    public static final RenderPipeline STANDARD = RenderPipeline.builder()
        .withLocation(AnvilCraft.of("pipeline/mun_sky"))
        .withBindGroupLayout(BindGroupLayouts.PROJECTION)
        .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
        .withVertexShader(AnvilCraft.of("core/mun/mun_sky"))
        .withFragmentShader(AnvilCraft.of("core/mun/mun_sky"))
        .withBindGroupLayout(BindGroupLayout.builder().withUniform("MunSky", UniformType.UNIFORM_BUFFER).build())
        .withBindGroupLayout(BindGroupLayouts.SAMPLER0_SAMPLER1)
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .withColorTargetState(ColorTargetState.DEFAULT)
        .withDepthStencilState(Optional.empty())
        .withCull(false)
        .build();
    public static final RenderPipeline BACKGROUND = color("background", PrimitiveTopology.QUADS, ColorTargetState.DEFAULT);
    public static final RenderPipeline COLOR = color("color", PrimitiveTopology.TRIANGLES, ColorTargetState.DEFAULT);
    public static final RenderPipeline ADDITIVE = color("additive", PrimitiveTopology.TRIANGLES,
        new ColorTargetState(ModRenderPipelines.ADDITIVE_BLEND));
    public static final RenderPipeline TRANSLUCENT = color("translucent", PrimitiveTopology.TRIANGLES,
        new ColorTargetState(BlendFunction.TRANSLUCENT));
    public static final RenderPipeline TEXTURED = RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
        .withLocation(AnvilCraft.of("pipeline/mun_sky_textured"))
        .withBindGroupLayout(BindGroupLayouts.PROJECTION)
        .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
        .withVertexShader("core/position_tex_color")
        .withFragmentShader("core/position_tex_color")
        .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
        .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .withColorTargetState(ColorTargetState.DEFAULT)
        .withDepthStencilState(Optional.empty())
        .withCull(false)
        .build();

    private MunSkyPipelines() {
    }

    private static RenderPipeline color(String name, PrimitiveTopology mode, ColorTargetState target) {
        return RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
            .withLocation(AnvilCraft.of("pipeline/mun_sky_" + name))
            .withBindGroupLayout(BindGroupLayouts.PROJECTION)
            .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
            .withVertexShader("core/position_color")
            .withFragmentShader("core/position_color")
            .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
            .withPrimitiveTopology(mode)
            .withColorTargetState(target)
            .withDepthStencilState(Optional.empty())
            .withCull(false)
            .build();
    }

    @SubscribeEvent
    public static void register(RegisterRenderPipelinesEvent event) {
        for (var pipeline : new RenderPipeline[]{STANDARD, BACKGROUND, COLOR, ADDITIVE, TRANSLUCENT, TEXTURED}) {
            event.registerStaticPipeline(pipeline, RenderPassLayouts.COLOR_ONLY, RenderPassLayouts.COLOR_DEPTH);
        }
    }
}
