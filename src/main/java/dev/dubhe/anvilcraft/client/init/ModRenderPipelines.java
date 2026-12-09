package dev.dubhe.anvilcraft.client.init;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.BlendFactor;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.UniformType;
import dev.anvilcraft.lib.v2.rendering.ALRPipelines;
import dev.dubhe.anvilcraft.AnvilCraft;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPassLayouts;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.pipeline.variant.BlockRenderPipelineVariant;
import net.minecraft.client.renderer.pipeline.variant.DebugPrimitiveRenderPipelineVariant;
import net.minecraft.client.renderer.pipeline.variant.EntityRenderPipelineVariant;
import net.minecraft.client.renderer.pipeline.variant.GuiRenderPipelineVariant;
import net.minecraft.client.renderer.pipeline.variant.LineRenderPipelineVariant;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;

@EventBusSubscriber(value = Dist.CLIENT, modid = AnvilCraft.MOD_ID)
public class ModRenderPipelines {
    private static final RenderPipeline BLOCK_SOLID = RenderPipelines.block(
        new RenderPipelines.BlockParameters(BlockRenderPipelineVariant.SOLID, null)
    );
    private static final RenderPipeline BLOCK_CUTOUT = RenderPipelines.block(
        new RenderPipelines.BlockParameters(BlockRenderPipelineVariant.CUTOUT, null)
    );
    private static final RenderPipeline BLOCK_TRANSLUCENT = RenderPipelines.block(
        new RenderPipelines.BlockParameters(BlockRenderPipelineVariant.TRANSLUCENT, null)
    );

    public static final RenderPipeline GEODE_HIGHLIGHT = RenderPipelines.lines(
        new RenderPipelines.LinesParameters(LineRenderPipelineVariant.TRANSLUCENT, null)
    ).toBuilder()
        .withLocation(AnvilCraft.of("pipeline/geode_highlight"))
        .withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS, false))
        .build();

    public static final RenderPipeline HYPERCUBE = BLOCK_SOLID.toBuilder()
        .withLocation(AnvilCraft.of("pipeline/hypercube"))
        .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
        .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
        .build();

    public static final RenderPipeline ENCHANTED_GOLD_GLINT = RenderPipelines.GLINT.toBuilder()
        .withLocation(AnvilCraft.of("pipeline/enchanted_gold_glint"))
        .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
        .build();

    public static final RenderPipeline STRUCTURE_PREVIEW_RANGE = RenderPipelines.gui(
        new RenderPipelines.GuiParameters(GuiRenderPipelineVariant.DEFAULT)
    ).toBuilder()
        .withCull(false)
        .withLocation(AnvilCraft.of("pipeline/structure_preview_range"))
        .build();

    public static final RenderPipeline EQUIPMENT_CHARGE = RenderPipelines.gui(
        new RenderPipelines.GuiParameters(GuiRenderPipelineVariant.TEXTURED)
    ).toBuilder()
        .withLocation(AnvilCraft.of("pipeline/equipment_charge"))
        .withFragmentShader(AnvilCraft.of("core/equipment_charge"))
        .build();

    public static final GuiPipeline EQUIPMENT_CHARGE_GUI = GuiPipeline.of(() -> EQUIPMENT_CHARGE);

    public static final RenderPipeline FITTED_ITEM = RenderPipelines.entity(
        new RenderPipelines.EntityParameters(EntityRenderPipelineVariant.SOLID, null)
    ).toBuilder()
        .withColorTargetState(new ColorTargetState(new BlendFunction(
            BlendFactor.ONE, BlendFactor.ONE_MINUS_SRC_ALPHA, BlendFactor.ONE, BlendFactor.ONE_MINUS_SRC_ALPHA)))
        .withDepthStencilState(DepthStencilState.DEFAULT)
        .withShaderDefine("PER_FACE_LIGHTING")
        .withShaderDefine("ALPHA_CUTOUT", 0.001F)
        .withCull(false)
        .withLocation(AnvilCraft.of("pipeline/fitted_item"))
        .build();

    public static final RenderPipeline BUILDING_ROD_GHOST = BLOCK_SOLID.toBuilder()
        .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
        .withFragmentShader(AnvilCraft.of("core/building_rod_ghost"))
        .withLocation(AnvilCraft.of("pipeline/building_rod_ghost"))
        .build();

    // 交接期间由已写入深度的地形显示真实颜色。
    public static final RenderPipeline BUILDING_ROD_PLACED = BUILDING_ROD_GHOST.toBuilder()
        .withLocation(AnvilCraft.of("pipeline/building_rod_placed"))
        .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN, false))
        .build();

    public static final RenderPipeline OVERWORLD_LIKE_SKY_RING = BLOCK_CUTOUT.toBuilder()
        .withVertexShader(AnvilCraft.of("core/overworld_like_sky_ring"))
        .withFragmentShader(AnvilCraft.of("core/overworld_like_sky_ring"))
        .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
        .withCull(false)
        .withLocation(AnvilCraft.of("pipeline/overworld_like_sky_ring"))
        .build();

    public static final RenderPipeline PLACEMENT_GHOST = BLOCK_SOLID.toBuilder()
        .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
        .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
        .withLocation(AnvilCraft.of("pipeline/placement_ghost"))
        .build();

    public static final BlendFunction LASER_BLEND = new BlendFunction(
        BlendFactor.SRC_COLOR,
        BlendFactor.ONE_MINUS_SRC_ALPHA,
        BlendFactor.ZERO,
        BlendFactor.ONE
    );

    public static final BlendFunction ADDITIVE_BLEND = new BlendFunction(
        BlendFactor.SRC_ALPHA,
        BlendFactor.ONE,
        BlendFactor.ONE,
        BlendFactor.ONE
    );

    public static final BlendFunction MULTIPLY_BLEND = new BlendFunction(
        BlendFactor.DST_COLOR,
        BlendFactor.ZERO,
        BlendFactor.ZERO,
        BlendFactor.ONE
    );

    public static final RenderPipeline COLORED_OVERLAY = BLOCK_SOLID.toBuilder()
        .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
        .withFragmentShader(AnvilCraft.of("core/rendertype_translucent_colored_overlay"))
        .withShaderDefine("OVERLAY_COLOR")
        .withShaderDefine("OVERLAY_COLOR_A", 221.0F / 255.0F)
        .withShaderDefine("OVERLAY_COLOR_R", 0.4f)
        .withShaderDefine("OVERLAY_COLOR_G", 0.8f)
        .withShaderDefine("OVERLAY_COLOR_B", 1f)
        .withDepthStencilState(DepthStencilState.DEFAULT)
        .withLocation(AnvilCraft.of("pipeline/colored_overlay_block"))
        .build();

    public static final RenderPipeline LASER_SOLID = BLOCK_SOLID.toBuilder()
        .withVertexShader(AnvilCraft.of("core/laser"))
        .withLocation(AnvilCraft.of("pipeline/solid_laser"))
        .build();

    public static final RenderPipeline LASER_TRANSLUCENT = BLOCK_SOLID.toBuilder()
        .withVertexShader(AnvilCraft.of("core/laser"))
        .withColorTargetState(new ColorTargetState(ModRenderPipelines.LASER_BLEND))
        .withShaderDefine("ALPHA_CUTOUT", 0.01F)
        .withDepthStencilState(DepthStencilState.DEFAULT)
        .withLocation(AnvilCraft.of("pipeline/translucent_laser"))
        .build();

    public static final RenderPipeline LIGHTNING = RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
        .withColorTargetState(new ColorTargetState(ModRenderPipelines.LASER_BLEND))
        .withShaderDefine("ALPHA_CUTOUT", 0.01F)
        .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
        .withPrimitiveTopology(PrimitiveTopology.QUADS)
        .withVertexShader(Identifier.withDefaultNamespace("core/position_tex_color"))
        .withFragmentShader(AnvilCraft.of("core/rendertype_lightning"))
        .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
        .withCull(false)
        .withLocation(AnvilCraft.of("pipeline/lightning"))
        .build();

    public static final RenderPipeline SUPERNOVA_BEAM = RenderPipelines.beaconBeam(
        new RenderPipelines.BeaconBeamParameters(true, null)
    ).toBuilder()
        .withColorTargetState(new ColorTargetState(ModRenderPipelines.ADDITIVE_BLEND))
        .withShaderDefine("ALPHA_CUTOUT", 0.01F)
        .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
        .withCull(false)
        .withLocation(AnvilCraft.of("pipeline/supernova_beam"))
        .build();

    /**
     * 托举光束和超新星放射光束使用的纯顶点色叠加管线。
     * 不采样纹理且不写入深度，与 1.21 的 POSITION_COLOR 渲染类型保持一致。
     */
    public static final RenderPipeline STELLAR_BEAM = RenderPipelines.debugPrimitive(
        new RenderPipelines.DebugPrimitiveParameters(DebugPrimitiveRenderPipelineVariant.QUADS, null)
    ).toBuilder()
        .withColorTargetState(new ColorTargetState(ModRenderPipelines.ADDITIVE_BLEND))
        .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
        .withCull(false)
        .withLocation(AnvilCraft.of("pipeline/stellar_beam"))
        .build();

    public static final RenderPipeline BEACON_GLASS = BLOCK_TRANSLUCENT.toBuilder()
        .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
        .withLocation(AnvilCraft.of("pipeline/beacon_glass"))
        .build();

    public static final RenderPipeline CORRUPTED_BEACON_BEAM_CORE = RenderPipelines.debugPrimitive(
        new RenderPipelines.DebugPrimitiveParameters(DebugPrimitiveRenderPipelineVariant.QUADS, null)
    ).toBuilder()
        .withColorTargetState(ColorTargetState.DEFAULT)
        .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .withDepthStencilState(DepthStencilState.DEFAULT)
        .withCull(false)
        .withLocation(AnvilCraft.of("pipeline/corrupted_beacon_beam_core"))
        .build();

    /**
     * 腐化信标外层与武器光束使用纯顶点色半透明管线，不写入深度。
     * 不采样激光图集，避免贴图透明度冲淡黑紫色光束。
     */
    public static final RenderPipeline CORRUPTED_BEACON_BEAM = RenderPipelines.debugPrimitive(
        new RenderPipelines.DebugPrimitiveParameters(DebugPrimitiveRenderPipelineVariant.QUADS, null)
    ).toBuilder()
        .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
        .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
        .withCull(false)
        .withLocation(AnvilCraft.of("pipeline/corrupted_beacon_beam"))
        .build();

    public static final RenderPipeline STAR_COLOR_OVERLAY = BLOCK_SOLID.toBuilder()
        .withColorTargetState(new ColorTargetState(ModRenderPipelines.MULTIPLY_BLEND))
        .withShaderDefine("ALPHA_CUTOUT", 0.01F)
        .withDepthStencilState(DepthStencilState.DEFAULT)
        .withLocation(AnvilCraft.of("pipeline/star_color_overlay"))
        .build();

    public static final RenderPipeline SLOT_GHOST_OVERLAY = RenderPipelines.gui(
        new RenderPipelines.GuiParameters(GuiRenderPipelineVariant.DEFAULT)
    ).toBuilder()
        .withVertexShader("core/position_color")
        .withFragmentShader("core/position_color")
        .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
        .withPrimitiveTopology(PrimitiveTopology.QUADS)
        .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
        .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
        .withCull(false)
        .withLocation(AnvilCraft.of("pipeline/slot_ghost_overlay"))
        .build();

    public static final RenderPipeline CELESTIAL_PLANET_CUTOUT = BLOCK_SOLID.toBuilder()
        .withShaderDefine("ALPHA_CUTOUT", 0.1F)
        .withLocation(AnvilCraft.of("pipeline/celestial_planet_cutout"))
        .build();

    public static final RenderPipeline CFA_PREVIEW_CUTOUT = CELESTIAL_PLANET_CUTOUT.toBuilder()
        .withFragmentShader(AnvilCraft.of("core/cfa_preview_cutout"))
        .withLocation(AnvilCraft.of("pipeline/cfa_preview_cutout"))
        .build();

    public static final RenderPipeline CFA_PREVIEW_TRANSLUCENT = BLOCK_SOLID.toBuilder()
        .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
        .withDepthStencilState(DepthStencilState.DEFAULT)
        .withLocation(AnvilCraft.of("pipeline/cfa_preview_translucent"))
        .build();

    public static final RenderPipeline CELESTIAL_COLOR_SHELL = BLOCK_SOLID.toBuilder()
        .withColorTargetState(new ColorTargetState(ModRenderPipelines.MULTIPLY_BLEND))
        .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
        .withLocation(AnvilCraft.of("pipeline/celestial_color_shell"))
        .build();

    public static final RenderPipeline STELLAR_SURFACE = RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
        .withVertexShader(AnvilCraft.of("core/stellar_surface"))
        .withFragmentShader(AnvilCraft.of("core/stellar_surface"))
        .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
        .withVertexBinding(0, DefaultVertexFormat.ENTITY)
        .withPrimitiveTopology(PrimitiveTopology.QUADS)
        .withColorTargetState(ColorTargetState.DEFAULT)
        .withDepthStencilState(DepthStencilState.DEFAULT)
        .withLocation(AnvilCraft.of("pipeline/stellar_surface"))
        .build();

    public static final RenderPipeline STELLAR_CORONA = STELLAR_SURFACE.toBuilder()
        .withFragmentShader(AnvilCraft.of("core/stellar_corona"))
        .withColorTargetState(new ColorTargetState(new BlendFunction(
            BlendFactor.SRC_ALPHA, BlendFactor.ONE, BlendFactor.ZERO, BlendFactor.ONE)))
        .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
        .withCull(false)
        .withLocation(AnvilCraft.of("pipeline/stellar_corona"))
        .build();

    public static final RenderPipeline PLANET_ATMOSPHERE = RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
        .withVertexShader(AnvilCraft.of("core/planet_atmosphere"))
        .withFragmentShader(AnvilCraft.of("core/planet_atmosphere"))
        .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
        .withPrimitiveTopology(PrimitiveTopology.QUADS)
        .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
        .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
        .withCull(false)
        .withLocation(AnvilCraft.of("pipeline/planet_atmosphere"))
        .build();

    public static final RenderPipeline MONOLITH_SURFACE = RenderPipelines.endPortal(
        new RenderPipelines.EndPortalParameters(false, false)
    ).toBuilder()
        .withLocation(AnvilCraft.of("pipeline/monolith_surface"))
        .withFragmentShader(AnvilCraft.of("core/monolith_surface"))
        // 固定深度偏移让内表面覆盖底材，避免斜视时偏移随坡度放大、穿过外壳。
        .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, true, 0f, 2f))
        .build();

    public static final RenderPipeline MONOLITH_SURFACE_GUI = MONOLITH_SURFACE.toBuilder()
        .withLocation(AnvilCraft.of("pipeline/monolith_surface_gui"))
        .withVertexShader(AnvilCraft.of("core/monolith_surface"))
        .build();

    public static final RenderPipeline CELESTIAL_GATEWAY = RenderPipelines.endPortal(
        new RenderPipelines.EndPortalParameters(true, false)
    ).toBuilder()
        .withLocation(AnvilCraft.of("pipeline/celestial_gateway"))
        .withFragmentShader(AnvilCraft.of("core/celestial_gateway"))
        .build();

    public static final RenderPipeline CELESTIAL_GATEWAY_PREVIEW = CELESTIAL_GATEWAY.toBuilder()
        .withLocation(AnvilCraft.of("pipeline/celestial_gateway_preview"))
        .withVertexShader(AnvilCraft.of("core/celestial_gateway_preview"))
        .build();

    public static final RenderPipeline PLANET_ATMOSPHERE_INSIDE = PLANET_ATMOSPHERE.toBuilder()
        .withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS, false))
        .withLocation(AnvilCraft.of("pipeline/planet_atmosphere_inside"))
        .build();

    public static final RenderPipeline CELESTIAL_ATMOSPHERE = BLOCK_SOLID.toBuilder()
        .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
        .withShaderDefine("ALPHA_CUTOUT", 0.01F)
        .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
        .withCull(false)
        .withLocation(AnvilCraft.of("pipeline/celestial_atmosphere"))
        .build();

    public static final RenderPipeline STELLAR_ENVELOPE = BLOCK_SOLID.toBuilder()
        .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
        .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
        .withCull(true)
        .withLocation(AnvilCraft.of("pipeline/stellar_envelope"))
        .build();

    /**
     * 天体环使用方块半透明着色器，只写颜色并保留深度测试。
     * 这样行星主体能够遮挡环的背面部分，同时不会让环本身写入深度。
     */
    public static final RenderPipeline CELESTIAL_RING = BLOCK_SOLID.toBuilder()
        .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
        .withShaderDefine("ALPHA_CUTOUT", 0.01F)
        .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
        .withCull(false)
        .withLocation(AnvilCraft.of("pipeline/celestial_ring"))
        .build();

    public static final RenderPipeline SUPERNOVA_FLASH = BLOCK_SOLID.toBuilder()
        .withColorTargetState(new ColorTargetState(ModRenderPipelines.ADDITIVE_BLEND))
        .withShaderDefine("ALPHA_CUTOUT", 0.01F)
        .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
        .withCull(false)
        .withLocation(AnvilCraft.of("pipeline/supernova_flash"))
        .build();

    public static final RenderPipeline GRAVITATIONAL_LENS = RenderPipeline.builder(ALRPipelines.POST_PASS)
        .withLocation(AnvilCraft.of("pipeline/gravitational_lens"))
        .withFragmentShader(AnvilCraft.of("core/gravitational_lens"))
        .withBindGroupLayout(BindGroupLayout.builder()
            .withUniform("SamplerInfo", UniformType.UNIFORM_BUFFER)
            .withUniform("BlackHoles", UniformType.UNIFORM_BUFFER)
            .build())
        .build();

    @SubscribeEvent
    public static void on(RegisterRenderPipelinesEvent event) {
        event.registerStaticPipeline(ModRenderPipelines.ENCHANTED_GOLD_GLINT, RenderPassLayouts.COLOR_DEPTH);
        event.registerStaticPipeline(ModRenderPipelines.GEODE_HIGHLIGHT, RenderPassLayouts.COLOR_DEPTH);
        event.registerStaticPipeline(ModRenderPipelines.HYPERCUBE, RenderPassLayouts.COLOR_DEPTH);
        event.registerStaticPipeline(ModRenderPipelines.STRUCTURE_PREVIEW_RANGE, RenderPassLayouts.COLOR_ONLY);
        event.registerStaticPipeline(ModRenderPipelines.EQUIPMENT_CHARGE, RenderPassLayouts.COLOR_ONLY);
        event.registerStaticPipeline(ModRenderPipelines.FITTED_ITEM, RenderPassLayouts.COLOR_DEPTH);
        event.registerStaticPipeline(ModRenderPipelines.PLACEMENT_GHOST, RenderPassLayouts.COLOR_DEPTH);
        event.registerStaticPipeline(ModRenderPipelines.OVERWORLD_LIKE_SKY_RING, RenderPassLayouts.COLOR_DEPTH);
        event.registerStaticPipeline(ModRenderPipelines.BUILDING_ROD_GHOST, RenderPassLayouts.COLOR_DEPTH);
        event.registerStaticPipeline(ModRenderPipelines.BUILDING_ROD_PLACED, RenderPassLayouts.COLOR_DEPTH);
        event.registerStaticPipeline(ModRenderPipelines.LASER_TRANSLUCENT, RenderPassLayouts.COLOR_DEPTH);
        event.registerStaticPipeline(ModRenderPipelines.LASER_SOLID, RenderPassLayouts.COLOR_DEPTH);
        event.registerStaticPipeline(ModRenderPipelines.LIGHTNING, RenderPassLayouts.COLOR_DEPTH);
        event.registerStaticPipeline(ModRenderPipelines.SUPERNOVA_BEAM, RenderPassLayouts.COLOR_DEPTH);
        event.registerStaticPipeline(ModRenderPipelines.STELLAR_BEAM, RenderPassLayouts.COLOR_DEPTH);
        event.registerStaticPipeline(ModRenderPipelines.BEACON_GLASS, RenderPassLayouts.COLOR_DEPTH);
        event.registerStaticPipeline(ModRenderPipelines.CORRUPTED_BEACON_BEAM_CORE, RenderPassLayouts.COLOR_DEPTH);
        event.registerStaticPipeline(ModRenderPipelines.CORRUPTED_BEACON_BEAM, RenderPassLayouts.COLOR_DEPTH);
        event.registerStaticPipeline(ModRenderPipelines.STAR_COLOR_OVERLAY, RenderPassLayouts.COLOR_DEPTH);
        event.registerStaticPipeline(ModRenderPipelines.COLORED_OVERLAY, RenderPassLayouts.COLOR_DEPTH);
        event.registerStaticPipeline(ModRenderPipelines.CELESTIAL_COLOR_SHELL, RenderPassLayouts.COLOR_DEPTH);
        event.registerStaticPipeline(ModRenderPipelines.SLOT_GHOST_OVERLAY, RenderPassLayouts.COLOR_DEPTH);
        event.registerStaticPipeline(ModRenderPipelines.CFA_PREVIEW_TRANSLUCENT, RenderPassLayouts.COLOR_DEPTH);
        event.registerStaticPipeline(ModRenderPipelines.CELESTIAL_PLANET_CUTOUT, RenderPassLayouts.COLOR_DEPTH);
        event.registerStaticPipeline(ModRenderPipelines.CFA_PREVIEW_CUTOUT, RenderPassLayouts.COLOR_DEPTH);
        event.registerStaticPipeline(ModRenderPipelines.CELESTIAL_ATMOSPHERE, RenderPassLayouts.COLOR_DEPTH);
        event.registerStaticPipeline(ModRenderPipelines.PLANET_ATMOSPHERE, RenderPassLayouts.COLOR_DEPTH);
        event.registerStaticPipeline(ModRenderPipelines.PLANET_ATMOSPHERE_INSIDE, RenderPassLayouts.COLOR_DEPTH);
        event.registerStaticPipeline(ModRenderPipelines.MONOLITH_SURFACE, RenderPassLayouts.COLOR_DEPTH);
        event.registerStaticPipeline(ModRenderPipelines.MONOLITH_SURFACE_GUI, RenderPassLayouts.COLOR_DEPTH);
        event.registerStaticPipeline(ModRenderPipelines.CELESTIAL_GATEWAY, RenderPassLayouts.COLOR_DEPTH);
        event.registerStaticPipeline(ModRenderPipelines.CELESTIAL_GATEWAY_PREVIEW, RenderPassLayouts.COLOR_DEPTH);
        event.registerStaticPipeline(ModRenderPipelines.STELLAR_SURFACE, RenderPassLayouts.COLOR_DEPTH);
        event.registerStaticPipeline(ModRenderPipelines.STELLAR_CORONA, RenderPassLayouts.COLOR_DEPTH);
        event.registerStaticPipeline(ModRenderPipelines.STELLAR_ENVELOPE, RenderPassLayouts.COLOR_DEPTH);
        event.registerStaticPipeline(ModRenderPipelines.CELESTIAL_RING, RenderPassLayouts.COLOR_DEPTH);
        event.registerStaticPipeline(ModRenderPipelines.SUPERNOVA_FLASH, RenderPassLayouts.COLOR_DEPTH);
        event.registerStaticPipeline(ModRenderPipelines.GRAVITATIONAL_LENS, RenderPassLayouts.COLOR_ONLY);
    }
}
