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
import net.minecraft.client.renderer.oit.OitStage;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.pipeline.variant.BlockRenderPipelineVariant;
import net.minecraft.client.renderer.pipeline.variant.DebugPrimitiveRenderPipelineVariant;
import net.minecraft.client.renderer.pipeline.variant.GuiRenderPipelineVariant;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import org.jspecify.annotations.Nullable;

@EventBusSubscriber(value = Dist.CLIENT, modid = AnvilCraft.MOD_ID)
public class ModRenderPipelines {
    private static final RenderPipeline BLOCK_SOLID = RenderPipelines.block(
        new RenderPipelines.BlockParameters(BlockRenderPipelineVariant.SOLID, null)
    );
    private static final RenderPipeline BLOCK_CUTOUT = RenderPipelines.block(
        new RenderPipelines.BlockParameters(BlockRenderPipelineVariant.CUTOUT, null)
    );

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

    public static final RenderPipeline GEODE_HIGHLIGHT = geodeHighlight(null);

    public static final RenderPipeline HYPERCUBE = hypercube(null);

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

    public static final RenderPipeline FITTED_ITEM = fittedItem(null);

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

    public static final RenderPipeline PLACEMENT_GHOST = placementGhost(null);

    public static final RenderPipeline COLORED_OVERLAY = coloredOverlay(null);

    public static final RenderPipeline LASER_SOLID = BLOCK_SOLID.toBuilder()
        .withVertexShader(AnvilCraft.of("core/laser"))
        .withLocation(AnvilCraft.of("pipeline/solid_laser"))
        .build();

    public static final RenderPipeline LASER_TRANSLUCENT = laserTranslucent(null);

    public static final RenderPipeline LIGHTNING = lightning(null);

    public static final RenderPipeline SUPERNOVA_BEAM = supernovaBeam(null);

    /**
     * 托举光束和超新星放射光束使用的纯顶点色叠加管线。
     * 不采样纹理且不写入深度，与 1.21 的 POSITION_COLOR 渲染类型保持一致。
     */
    public static final RenderPipeline STELLAR_BEAM = stellarBeam(null);

    public static final RenderPipeline BEACON_GLASS = beaconGlass(null);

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
    public static final RenderPipeline CORRUPTED_BEACON_BEAM = corruptedBeaconBeam(null);

    public static final RenderPipeline STAR_COLOR_OVERLAY = starColorOverlay(null);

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

    public static final RenderPipeline CELESTIAL_COLOR_SHELL = celestialColorShell(null);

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

    public static final RenderPipeline STELLAR_CORONA = stellarCorona(null);

    public static final RenderPipeline PLANET_ATMOSPHERE = planetAtmosphere(null);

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

    public static final RenderPipeline PLANET_ATMOSPHERE_INSIDE = planetAtmosphereInside(null);

    public static final RenderPipeline CELESTIAL_ATMOSPHERE = celestialAtmosphere(null);

    public static final RenderPipeline STELLAR_ENVELOPE = stellarEnvelope(null);

    /**
     * 天体环使用方块半透明着色器，只写颜色并保留深度测试。
     * 这样行星主体能够遮挡环的背面部分，同时不会让环本身写入深度。
     */
    public static final RenderPipeline CELESTIAL_RING = celestialRing(null);

    public static final RenderPipeline SUPERNOVA_FLASH = supernovaFlash(null);

    public static final RenderPipeline GRAVITATIONAL_LENS = RenderPipeline.builder(ALRPipelines.POST_PASS)
        .withLocation(AnvilCraft.of("pipeline/gravitational_lens"))
        .withFragmentShader(AnvilCraft.of("core/gravitational_lens"))
        .withBindGroupLayout(BindGroupLayout.builder()
            .withUniform("SamplerInfo", UniformType.UNIFORM_BUFFER)
            .withUniform("BlackHoles", UniformType.UNIFORM_BUFFER)
            .build())
        .build();

    private static RenderPipeline.Builder blockBaseBuilder() {
        return RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
            .withBindGroupLayout(BindGroupLayouts.PROJECTION)
            .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
            .withBindGroupLayout(BindGroupLayouts.FOG)
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
            .withVertexBinding(0, DefaultVertexFormat.BLOCK)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .withVertexShader("core/block")
            .withFragmentShader("core/block");
    }

    public static RenderPipeline geodeHighlight(@Nullable OitStage stage) {
        return RenderPipelines.dynamicPipeline(stage, AnvilCraft.of("geode_highlight"), oitStage -> {
            RenderPipeline.Builder builder = RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
                .withVertexShader("core/rendertype_lines")
                .withFragmentShader("core/rendertype_lines")
                .withCull(false)
                .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH)
                .withPrimitiveTopology(PrimitiveTopology.LINES);
            RenderPipeline pipeline = RenderPipelines.finishDynamicPipeline(
                builder,
                AnvilCraft.of("geode_highlight"),
                true,
                oitStage,
                nonOitBuilder -> nonOitBuilder
                    .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                    .withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS, false))
            );
            if (oitStage != null) {
                return pipeline.toBuilder()
                    .withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS, false))
                    .build();
            }
            return pipeline;
        });
    }

    public static RenderPipeline hypercube(@Nullable OitStage stage) {
        return RenderPipelines.dynamicPipeline(stage, AnvilCraft.of("hypercube"), oitStage -> RenderPipelines.finishDynamicPipeline(
            blockBaseBuilder(),
            AnvilCraft.of("hypercube"),
            true,
            oitStage,
            nonOitBuilder -> nonOitBuilder
                .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false)),
            null,
            null,
            colorOutputBuilder -> colorOutputBuilder.withBindGroupLayout(BindGroupLayouts.SAMPLER2),
            null
        ));
    }

    public static RenderPipeline fittedItem(@Nullable OitStage stage) {
        return RenderPipelines.dynamicPipeline(stage, AnvilCraft.of("fitted_item"), oitStage -> {
            RenderPipeline.Builder builder = RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
                .withBindGroupLayout(BindGroupLayouts.PROJECTION)
                .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
                .withBindGroupLayout(BindGroupLayouts.FOG)
                .withVertexShader("core/entity")
                .withFragmentShader("core/entity")
                .withVertexBinding(0, DefaultVertexFormat.ENTITY)
                .withPrimitiveTopology(PrimitiveTopology.QUADS)
                .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
                .withBindGroupLayout(BindGroupLayouts.LIGHTING)
                .withShaderDefine("PER_FACE_LIGHTING")
                .withShaderDefine("ALPHA_CUTOUT", 0.001F)
                .withCull(false);
            return RenderPipelines.finishDynamicPipeline(
                builder,
                AnvilCraft.of("fitted_item"),
                true,
                oitStage,
                nonOitBuilder -> nonOitBuilder
                    .withColorTargetState(new ColorTargetState(new BlendFunction(
                        BlendFactor.ONE, BlendFactor.ONE_MINUS_SRC_ALPHA, BlendFactor.ONE, BlendFactor.ONE_MINUS_SRC_ALPHA
                    )))
                    .withDepthStencilState(DepthStencilState.DEFAULT),
                null,
                null,
                colorOutputBuilder -> colorOutputBuilder
                    .withBindGroupLayout(BindGroupLayouts.SAMPLER1)
                    .withBindGroupLayout(BindGroupLayouts.SAMPLER2),
                null
            );
        });
    }

    public static RenderPipeline placementGhost(@Nullable OitStage stage) {
        return RenderPipelines.dynamicPipeline(stage, AnvilCraft.of("placement_ghost"), oitStage -> RenderPipelines.finishDynamicPipeline(
            blockBaseBuilder(),
            AnvilCraft.of("placement_ghost"),
            true,
            oitStage,
            nonOitBuilder -> nonOitBuilder
                .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false)),
            null,
            null,
            colorOutputBuilder -> colorOutputBuilder.withBindGroupLayout(BindGroupLayouts.SAMPLER2),
            null
        ));
    }

    public static RenderPipeline coloredOverlay(@Nullable OitStage stage) {
        return RenderPipelines.dynamicPipeline(stage, AnvilCraft.of("colored_overlay_block"), oitStage -> {
            RenderPipeline.Builder builder = blockBaseBuilder()
                .withFragmentShader(AnvilCraft.of("core/rendertype_translucent_colored_overlay"))
                .withShaderDefine("OVERLAY_COLOR")
                .withShaderDefine("OVERLAY_COLOR_A", 221.0F / 255.0F)
                .withShaderDefine("OVERLAY_COLOR_R", 0.4f)
                .withShaderDefine("OVERLAY_COLOR_G", 0.8f)
                .withShaderDefine("OVERLAY_COLOR_B", 1f);
            return RenderPipelines.finishDynamicPipeline(
                builder,
                AnvilCraft.of("colored_overlay_block"),
                true,
                oitStage,
                nonOitBuilder -> nonOitBuilder
                    .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                    .withDepthStencilState(DepthStencilState.DEFAULT),
                null,
                null,
                colorOutputBuilder -> colorOutputBuilder.withBindGroupLayout(BindGroupLayouts.SAMPLER2),
                null
            );
        });
    }

    public static RenderPipeline laserTranslucent(@Nullable OitStage stage) {
        return RenderPipelines.dynamicPipeline(stage, AnvilCraft.of("translucent_laser"), oitStage -> {
            RenderPipeline.Builder builder = blockBaseBuilder()
                .withVertexShader(AnvilCraft.of("core/laser"))
                .withShaderDefine("ALPHA_CUTOUT", 0.01F);
            return RenderPipelines.finishDynamicPipeline(
                builder,
                AnvilCraft.of("translucent_laser"),
                true,
                oitStage,
                nonOitBuilder -> nonOitBuilder
                    .withColorTargetState(new ColorTargetState(ModRenderPipelines.LASER_BLEND))
                    .withDepthStencilState(DepthStencilState.DEFAULT),
                null,
                accumulate -> accumulate.withFragmentShader(AnvilCraft.of("core/laser_accumulate")),
                colorOutputBuilder -> colorOutputBuilder.withBindGroupLayout(BindGroupLayouts.SAMPLER2),
                null
            );
        });
    }

    public static RenderPipeline lightning(@Nullable OitStage stage) {
        return RenderPipelines.dynamicPipeline(stage, AnvilCraft.of("lightning"), oitStage -> {
            RenderPipeline.Builder builder = RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
                .withShaderDefine("ALPHA_CUTOUT", 0.01F)
                .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
                .withPrimitiveTopology(PrimitiveTopology.QUADS)
                .withVertexShader(Identifier.withDefaultNamespace("core/position_tex_color"))
                .withFragmentShader(AnvilCraft.of("core/rendertype_lightning"))
                .withCull(false);
            return RenderPipelines.finishDynamicPipeline(
                builder,
                AnvilCraft.of("lightning"),
                true,
                oitStage,
                nonOitBuilder -> nonOitBuilder
                    .withColorTargetState(new ColorTargetState(ModRenderPipelines.LASER_BLEND))
                    .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
            );
        });
    }

    public static RenderPipeline supernovaBeam(@Nullable OitStage stage) {
        return RenderPipelines.dynamicPipeline(stage, AnvilCraft.of("supernova_beam"), oitStage -> {
            RenderPipeline.Builder builder = RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
                .withVertexShader("core/rendertype_beacon_beam")
                .withFragmentShader("core/rendertype_beacon_beam")
                .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
                .withVertexBinding(0, DefaultVertexFormat.BLOCK)
                .withPrimitiveTopology(PrimitiveTopology.QUADS)
                .withShaderDefine("ALPHA_CUTOUT", 0.01F)
                .withCull(false);
            return RenderPipelines.finishDynamicPipeline(
                builder,
                AnvilCraft.of("supernova_beam"),
                true,
                oitStage,
                nonOitBuilder -> nonOitBuilder
                    .withColorTargetState(new ColorTargetState(ModRenderPipelines.ADDITIVE_BLEND))
                    .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false)),
                oitBuilder -> oitBuilder.withShaderDefine("OIT_ADDITIVE"),
                null,
                null,
                null
            );
        });
    }

    public static RenderPipeline stellarBeam(@Nullable OitStage stage) {
        return RenderPipelines.dynamicPipeline(stage, AnvilCraft.of("stellar_beam"), oitStage -> {
            RenderPipeline.Builder builder = RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
                .withBindGroupLayout(BindGroupLayouts.PROJECTION)
                .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
                .withVertexShader("core/position_color")
                .withFragmentShader("core/position_color")
                .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
                .withPrimitiveTopology(PrimitiveTopology.QUADS)
                .withCull(false);
            return RenderPipelines.finishDynamicPipeline(
                builder,
                AnvilCraft.of("stellar_beam"),
                true,
                oitStage,
                nonOitBuilder -> nonOitBuilder
                    .withColorTargetState(new ColorTargetState(ModRenderPipelines.ADDITIVE_BLEND))
                    .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false)),
                oitBuilder -> oitBuilder.withShaderDefine("OIT_ADDITIVE"),
                null,
                null,
                null
            );
        });
    }

    public static RenderPipeline beaconGlass(@Nullable OitStage stage) {
        return RenderPipelines.dynamicPipeline(stage, AnvilCraft.of("beacon_glass"), oitStage -> RenderPipelines.finishDynamicPipeline(
            blockBaseBuilder(),
            AnvilCraft.of("beacon_glass"),
            true,
            oitStage,
            nonOitBuilder -> nonOitBuilder
                .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false)),
            null,
            null,
            colorOutputBuilder -> colorOutputBuilder.withBindGroupLayout(BindGroupLayouts.SAMPLER2),
            null
        ));
    }

    public static RenderPipeline corruptedBeaconBeam(@Nullable OitStage stage) {
        return RenderPipelines.dynamicPipeline(stage, AnvilCraft.of("corrupted_beacon_beam"), oitStage -> {
            RenderPipeline.Builder builder = RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
                .withBindGroupLayout(BindGroupLayouts.PROJECTION)
                .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
                .withVertexShader("core/position_color")
                .withFragmentShader("core/position_color")
                .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
                .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
                .withCull(false);
            return RenderPipelines.finishDynamicPipeline(
                builder,
                AnvilCraft.of("corrupted_beacon_beam"),
                true,
                oitStage,
                nonOitBuilder -> nonOitBuilder
                    .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                    .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
            );
        });
    }

    public static RenderPipeline starColorOverlay(@Nullable OitStage stage) {
        return RenderPipelines.dynamicPipeline(
            stage,
            AnvilCraft.of("star_color_overlay"),
            oitStage -> RenderPipelines.finishDynamicPipeline(
                blockBaseBuilder().withShaderDefine("ALPHA_CUTOUT", 0.01F),
                AnvilCraft.of("star_color_overlay"),
                true,
                oitStage,
                nonOitBuilder -> nonOitBuilder
                    .withColorTargetState(new ColorTargetState(ModRenderPipelines.MULTIPLY_BLEND))
                    .withDepthStencilState(DepthStencilState.DEFAULT),
                null,
                null,
                colorOutputBuilder -> colorOutputBuilder.withBindGroupLayout(BindGroupLayouts.SAMPLER2),
                null
            )
        );
    }

    public static RenderPipeline celestialColorShell(@Nullable OitStage stage) {
        return RenderPipelines.dynamicPipeline(
            stage,
            AnvilCraft.of("celestial_color_shell"),
            oitStage -> RenderPipelines.finishDynamicPipeline(
                blockBaseBuilder(),
                AnvilCraft.of("celestial_color_shell"),
                true,
                oitStage,
                nonOitBuilder -> nonOitBuilder
                    .withColorTargetState(new ColorTargetState(ModRenderPipelines.MULTIPLY_BLEND))
                    .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false)),
                null,
                null,
                colorOutputBuilder -> colorOutputBuilder.withBindGroupLayout(BindGroupLayouts.SAMPLER2),
                null
            )
        );
    }

    public static RenderPipeline stellarCorona(@Nullable OitStage stage) {
        return RenderPipelines.dynamicPipeline(stage, AnvilCraft.of("stellar_corona"), oitStage -> {
            RenderPipeline.Builder builder = RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
                .withVertexShader(AnvilCraft.of("core/stellar_surface"))
                .withFragmentShader(AnvilCraft.of("core/stellar_corona"))
                .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
                .withVertexBinding(0, DefaultVertexFormat.ENTITY)
                .withPrimitiveTopology(PrimitiveTopology.QUADS)
                .withCull(false);
            return RenderPipelines.finishDynamicPipeline(
                builder,
                AnvilCraft.of("stellar_corona"),
                true,
                oitStage,
                nonOitBuilder -> nonOitBuilder
                    .withColorTargetState(new ColorTargetState(new BlendFunction(
                        BlendFactor.SRC_ALPHA, BlendFactor.ONE, BlendFactor.ZERO, BlendFactor.ONE
                    )))
                    .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false)),
                oitBuilder -> oitBuilder.withShaderDefine("OIT_ADDITIVE"),
                null,
                null,
                null
            );
        });
    }

    public static RenderPipeline planetAtmosphere(@Nullable OitStage stage) {
        return RenderPipelines.dynamicPipeline(stage, AnvilCraft.of("planet_atmosphere"), oitStage -> {
            RenderPipeline.Builder builder = RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
                .withVertexShader(AnvilCraft.of("core/planet_atmosphere"))
                .withFragmentShader(AnvilCraft.of("core/planet_atmosphere"))
                .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
                .withPrimitiveTopology(PrimitiveTopology.QUADS)
                .withCull(false);
            return RenderPipelines.finishDynamicPipeline(
                builder,
                AnvilCraft.of("planet_atmosphere"),
                true,
                oitStage,
                nonOitBuilder -> nonOitBuilder
                    .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                    .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
            );
        });
    }

    public static RenderPipeline planetAtmosphereInside(@Nullable OitStage stage) {
        return RenderPipelines.dynamicPipeline(stage, AnvilCraft.of("planet_atmosphere_inside"), oitStage -> {
            RenderPipeline.Builder builder = RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
                .withVertexShader(AnvilCraft.of("core/planet_atmosphere"))
                .withFragmentShader(AnvilCraft.of("core/planet_atmosphere"))
                .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
                .withPrimitiveTopology(PrimitiveTopology.QUADS)
                .withCull(false);
            RenderPipeline pipeline = RenderPipelines.finishDynamicPipeline(
                builder,
                AnvilCraft.of("planet_atmosphere_inside"),
                true,
                oitStage,
                nonOitBuilder -> nonOitBuilder
                    .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                    .withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS, false))
            );
            if (oitStage != null) {
                return pipeline.toBuilder()
                    .withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS, false))
                    .build();
            }
            return pipeline;
        });
    }

    public static RenderPipeline celestialAtmosphere(@Nullable OitStage stage) {
        return RenderPipelines.dynamicPipeline(
            stage,
            AnvilCraft.of("celestial_atmosphere"),
            oitStage -> RenderPipelines.finishDynamicPipeline(
                blockBaseBuilder()
                    .withShaderDefine("ALPHA_CUTOUT", 0.01F)
                    .withCull(false),
                AnvilCraft.of("celestial_atmosphere"),
                true,
                oitStage,
                nonOitBuilder -> nonOitBuilder
                    .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                    .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false)),
                null,
                null,
                colorOutputBuilder -> colorOutputBuilder.withBindGroupLayout(BindGroupLayouts.SAMPLER2),
                null
            )
        );
    }

    public static RenderPipeline stellarEnvelope(@Nullable OitStage stage) {
        return RenderPipelines.dynamicPipeline(stage, AnvilCraft.of("stellar_envelope"), oitStage -> RenderPipelines.finishDynamicPipeline(
            blockBaseBuilder().withCull(true),
            AnvilCraft.of("stellar_envelope"),
            true,
            oitStage,
            nonOitBuilder -> nonOitBuilder
                .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false)),
            null,
            null,
            colorOutputBuilder -> colorOutputBuilder.withBindGroupLayout(BindGroupLayouts.SAMPLER2),
            null
        ));
    }

    public static RenderPipeline celestialRing(@Nullable OitStage stage) {
        return RenderPipelines.dynamicPipeline(stage, AnvilCraft.of("celestial_ring"), oitStage -> RenderPipelines.finishDynamicPipeline(
            blockBaseBuilder()
                .withShaderDefine("ALPHA_CUTOUT", 0.01F)
                .withCull(false),
            AnvilCraft.of("celestial_ring"),
            true,
            oitStage,
            nonOitBuilder -> nonOitBuilder
                .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false)),
            null,
            null,
            colorOutputBuilder -> colorOutputBuilder.withBindGroupLayout(BindGroupLayouts.SAMPLER2),
            null
        ));
    }

    public static RenderPipeline supernovaFlash(@Nullable OitStage stage) {
        return RenderPipelines.dynamicPipeline(stage, AnvilCraft.of("supernova_flash"), oitStage -> RenderPipelines.finishDynamicPipeline(
            blockBaseBuilder()
                .withShaderDefine("ALPHA_CUTOUT", 0.01F)
                .withCull(false),
            AnvilCraft.of("supernova_flash"),
            true,
            oitStage,
            nonOitBuilder -> nonOitBuilder
                .withColorTargetState(new ColorTargetState(ModRenderPipelines.ADDITIVE_BLEND))
                .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false)),
            oitBuilder -> oitBuilder.withShaderDefine("OIT_ADDITIVE"),
            null,
            colorOutputBuilder -> colorOutputBuilder.withBindGroupLayout(BindGroupLayouts.SAMPLER2),
            null
        ));
    }

    @SubscribeEvent
    public static void on(RegisterRenderPipelinesEvent event) {
        event.registerStaticPipeline(ModRenderPipelines.ENCHANTED_GOLD_GLINT, RenderPassLayouts.COLOR_DEPTH);
        event.registerStaticPipeline(ModRenderPipelines.STRUCTURE_PREVIEW_RANGE, RenderPassLayouts.COLOR_ONLY);
        event.registerStaticPipeline(ModRenderPipelines.EQUIPMENT_CHARGE, RenderPassLayouts.COLOR_ONLY);
        event.registerStaticPipeline(ModRenderPipelines.OVERWORLD_LIKE_SKY_RING, RenderPassLayouts.COLOR_DEPTH);
        event.registerStaticPipeline(ModRenderPipelines.BUILDING_ROD_GHOST, RenderPassLayouts.COLOR_DEPTH);
        event.registerStaticPipeline(ModRenderPipelines.BUILDING_ROD_PLACED, RenderPassLayouts.COLOR_DEPTH);
        event.registerStaticPipeline(ModRenderPipelines.LASER_SOLID, RenderPassLayouts.COLOR_DEPTH);
        event.registerStaticPipeline(ModRenderPipelines.CORRUPTED_BEACON_BEAM_CORE, RenderPassLayouts.COLOR_DEPTH);
        event.registerStaticPipeline(ModRenderPipelines.SLOT_GHOST_OVERLAY, RenderPassLayouts.COLOR_DEPTH);
        event.registerStaticPipeline(ModRenderPipelines.CFA_PREVIEW_TRANSLUCENT, RenderPassLayouts.COLOR_DEPTH);
        event.registerStaticPipeline(ModRenderPipelines.CELESTIAL_PLANET_CUTOUT, RenderPassLayouts.COLOR_DEPTH);
        event.registerStaticPipeline(ModRenderPipelines.CFA_PREVIEW_CUTOUT, RenderPassLayouts.COLOR_DEPTH);
        event.registerStaticPipeline(ModRenderPipelines.MONOLITH_SURFACE, RenderPassLayouts.COLOR_DEPTH);
        event.registerStaticPipeline(ModRenderPipelines.MONOLITH_SURFACE_GUI, RenderPassLayouts.COLOR_DEPTH);
        event.registerStaticPipeline(ModRenderPipelines.CELESTIAL_GATEWAY, RenderPassLayouts.COLOR_DEPTH);
        event.registerStaticPipeline(ModRenderPipelines.CELESTIAL_GATEWAY_PREVIEW, RenderPassLayouts.COLOR_DEPTH);
        event.registerStaticPipeline(ModRenderPipelines.STELLAR_SURFACE, RenderPassLayouts.COLOR_DEPTH);
        event.registerStaticPipeline(ModRenderPipelines.GRAVITATIONAL_LENS, RenderPassLayouts.COLOR_ONLY);
        event.registerDynamicPipelines((registrar, context) -> {
            registrar.registerOit(ModRenderPipelines::geodeHighlight);
            registrar.registerOit(ModRenderPipelines::hypercube);
            registrar.registerOit(ModRenderPipelines::fittedItem);
            registrar.registerOit(ModRenderPipelines::placementGhost);
            registrar.registerOit(ModRenderPipelines::coloredOverlay);
            registrar.registerOit(ModRenderPipelines::laserTranslucent);
            registrar.registerOit(ModRenderPipelines::lightning);
            registrar.registerOit(ModRenderPipelines::supernovaBeam);
            registrar.registerOit(ModRenderPipelines::stellarBeam);
            registrar.registerOit(ModRenderPipelines::beaconGlass);
            registrar.registerOit(ModRenderPipelines::corruptedBeaconBeam);
            registrar.registerOit(ModRenderPipelines::starColorOverlay);
            registrar.registerOit(ModRenderPipelines::celestialColorShell);
            registrar.registerOit(ModRenderPipelines::stellarCorona);
            registrar.registerOit(ModRenderPipelines::planetAtmosphere);
            registrar.registerOit(ModRenderPipelines::planetAtmosphereInside);
            registrar.registerOit(ModRenderPipelines::celestialAtmosphere);
            registrar.registerOit(ModRenderPipelines::stellarEnvelope);
            registrar.registerOit(ModRenderPipelines::celestialRing);
            registrar.registerOit(ModRenderPipelines::supernovaFlash);
        });
    }
}
