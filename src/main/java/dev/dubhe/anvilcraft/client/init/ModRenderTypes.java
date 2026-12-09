package dev.dubhe.anvilcraft.client.init;

import dev.anvilcraft.lib.v2.rendering.extension.ALRRenderTypeExtension;
import dev.dubhe.anvilcraft.AnvilCraft;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.feature.ItemFeatureRenderer;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.pipeline.variant.BlockRenderPipelineVariant;
import net.minecraft.client.renderer.pipeline.variant.DebugPrimitiveRenderPipelineVariant;
import net.minecraft.client.renderer.pipeline.variant.LineRenderPipelineVariant;
import net.minecraft.client.renderer.rendertype.LayeringTransform;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.TextureTransform;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;

import java.util.function.Function;

public class ModRenderTypes {
    private static final com.mojang.blaze3d.pipeline.RenderPipeline CUTOUT_BLOCK_PIPELINE =
        RenderPipelines.block(new RenderPipelines.BlockParameters(BlockRenderPipelineVariant.CUTOUT, null));
    private static final com.mojang.blaze3d.pipeline.RenderPipeline TRANSLUCENT_BLOCK_PIPELINE =
        RenderPipelines.block(new RenderPipelines.BlockParameters(BlockRenderPipelineVariant.TRANSLUCENT, null));

    public static final RenderType GEODE_HIGHLIGHT = RenderType.create(
        "anvilcraft:geode_highlight",
        RenderSetup.nonOitBuilder(ModRenderPipelines.GEODE_HIGHLIGHT).createRenderSetup()
    );

    public static final RenderType FISH_TANK_FLUID = RenderType.create(
        "anvilcraft:fish_tank_fluid",
        RenderSetup.nonOitBuilder(TRANSLUCENT_BLOCK_PIPELINE)
            .useLightmap().sortOnUpload().affectsCrumbling()
            .withTexture("Sampler0", Sheets.BLOCKS_MAPPER.sheet())
            .createRenderSetup()
    );

    public static final RenderType TRANSLUCENT_COLORED_OVERLAY = RenderType.create(
        "anvilcraft:translucent_colored_overlay",
        RenderSetup.nonOitBuilder(ModRenderPipelines.COLORED_OVERLAY)
            .useLightmap().sortOnUpload()
            .withTexture("Sampler0", Sheets.BLOCKS_MAPPER.sheet())
            .createRenderSetup()
    );

    public static final RenderType HYPERCUBE = RenderType.create(
        "anvilcraft:hypercube",
        RenderSetup.nonOitBuilder(ModRenderPipelines.HYPERCUBE)
            .useLightmap().sortOnUpload().affectsCrumbling()
            .withTexture("Sampler0", Sheets.BLOCKS_MAPPER.sheet())
            .createRenderSetup()
    );

    public static final RenderType OVERWORLD_LIKE_SKY_RING = RenderType.create(
        "anvilcraft:overworld_like_sky_ring",
        RenderSetup.nonOitBuilder(ModRenderPipelines.OVERWORLD_LIKE_SKY_RING)
            .useLightmap()
            .withTexture("Sampler0", Sheets.BLOCKS_MAPPER.sheet())
            .createRenderSetup()
    );

    public static final RenderType PLACEMENT_GHOST = RenderType.create(
        "anvilcraft:placement_ghost",
        RenderSetup.nonOitBuilder(ModRenderPipelines.PLACEMENT_GHOST)
            .useLightmap()
            .sortOnUpload()
            .withTexture("Sampler0", Sheets.BLOCKS_MAPPER.sheet())
            .createRenderSetup()
    );

    public static final RenderType LINE_BLOOM = RenderType.create(
        "anvilcraft:line_bloom",
        RenderSetup.nonOitBuilder(RenderPipelines.lines(new RenderPipelines.LinesParameters(LineRenderPipelineVariant.TRANSLUCENT, null)))
            .setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING)
            .createRenderSetup()
    );

    public static final RenderType LASER_TRANSLUCENT = RenderType.create(
        "anvilcraft:laser_translucent",
        RenderSetup.nonOitBuilder(ModRenderPipelines.LASER_TRANSLUCENT)
            .useLightmap()
            .sortOnUpload()
            .withTexture("Sampler0", ModTextureAtlases.LOCATION_LASER)
            .createRenderSetup()
    );

    public static final RenderType LASER_TRANSLUCENT_BLOOM = ALRRenderTypeExtension.copyWithBloom(ModRenderTypes.LASER_TRANSLUCENT);

    public static final RenderType LASER_SOLID = RenderType.create(
        "anvilcraft:laser_solid",
        RenderSetup.nonOitBuilder(ModRenderPipelines.LASER_SOLID)
            .useLightmap()
            .withTexture("Sampler0", ModTextureAtlases.LOCATION_LASER)
            .createRenderSetup()
    );

    public static final RenderType LIGHTNING = RenderType.create(
        "anvilcraft:lightning",
        RenderSetup.nonOitBuilder(ModRenderPipelines.LIGHTNING)
            .affectsCrumbling()
            .createRenderSetup()
    );

    public static final RenderType SUPERNOVA_BEAM = RenderType.create(
        "anvilcraft:supernova_beam",
        RenderSetup.nonOitBuilder(ModRenderPipelines.SUPERNOVA_BEAM)
            .useLightmap()
            .withTexture("Sampler0", ModTextureAtlases.LOCATION_LASER)
            .createRenderSetup()
    );

    public static final RenderType HELIOSTATS_BEAM = RenderType.create(
        "anvilcraft:heliostats_beam",
        RenderSetup.nonOitBuilder(
            RenderPipelines.debugPrimitive(
                new RenderPipelines.DebugPrimitiveParameters(DebugPrimitiveRenderPipelineVariant.QUADS, null)
            )
        ).sortOnUpload().createRenderSetup()
    );

    public static final RenderType STELLAR_BEAM = RenderType.create(
        "anvilcraft:stellar_beam",
        RenderSetup.nonOitBuilder(ModRenderPipelines.STELLAR_BEAM)
            .sortOnUpload()
            .createRenderSetup()
    );

    public static final RenderType BEACON_GLASS = RenderType.create(
        "anvilcraft:beacon_glass",
        RenderSetup.nonOitBuilder(ModRenderPipelines.BEACON_GLASS)
            .useLightmap().sortOnUpload().affectsCrumbling()
            .withTexture("Sampler0", Sheets.BLOCKS_MAPPER.sheet())
            .createRenderSetup()
    );

    public static final RenderType CORRUPTED_BEACON_BEAM_CORE = RenderType.create(
        "anvilcraft:corrupted_beacon_beam_core",
        RenderSetup.nonOitBuilder(ModRenderPipelines.CORRUPTED_BEACON_BEAM_CORE).createRenderSetup()
    );

    public static final RenderType CORRUPTED_BEACON_BEAM = RenderType.create(
        "anvilcraft:corrupted_beacon_beam",
        RenderSetup.nonOitBuilder(ModRenderPipelines.CORRUPTED_BEACON_BEAM).createRenderSetup()
    );

    private static final Identifier WHITE_TEXTURE = AnvilCraft.of("textures/misc/white.png");

    public static final RenderType STAR_COLOR_OVERLAY = RenderType.create(
            "anvilcraft:star_color_overlay",
            RenderSetup.nonOitBuilder(ModRenderPipelines.STAR_COLOR_OVERLAY)
                    .useLightmap()
                    .withTexture("Sampler0", ModRenderTypes.WHITE_TEXTURE)
                    .createRenderSetup()
    );

    public static final RenderType CELESTIAL_ATMOSPHERE = RenderType.create(
            "anvilcraft:celestial_atmosphere",
            RenderSetup.nonOitBuilder(ModRenderPipelines.CELESTIAL_ATMOSPHERE)
                    .useLightmap()
                    .sortOnUpload()
                    .withTexture("Sampler0", ModRenderTypes.WHITE_TEXTURE)
                    .createRenderSetup()
    );

    public static final Function<Identifier, RenderType> STAR_CUTOUT =
            Util.memoize(tex -> RenderType.create("anvilcraft:celestial_planet_cutout",
                RenderSetup.nonOitBuilder(ModRenderPipelines.CELESTIAL_PLANET_CUTOUT)
                    .withTexture("Sampler0", tex).useLightmap().createRenderSetup()));

    /**
     * 天体环使用独立的方块半透明管线，以保持与 1.21 相同的深度和混合行为。
     * 环的正反面使用贴图中的不同象限，因此保持双面渲染。
     */
    public static final Function<Identifier, RenderType> CELESTIAL_RING = Util.memoize(
            tex -> RenderType.create(
                    "anvilcraft:celestial_ring",
                    RenderSetup.nonOitBuilder(ModRenderPipelines.CELESTIAL_RING)
                            .withTexture("Sampler0", tex)
                            .useLightmap()
                            .affectsCrumbling()
                            .createRenderSetup()
            )
    );

    public static final Function<Identifier, RenderType> SUPERNOVA_FLASH = Util.memoize(
            tex -> RenderType.create(
                    "anvilcraft:supernova_flash",
                    RenderSetup.nonOitBuilder(ModRenderPipelines.SUPERNOVA_FLASH)
                            .useLightmap()
                            .withTexture("Sampler0", tex)
                            .createRenderSetup()
            )
    );

    public static final Function<Identifier, RenderType> CUTOUT_NO_LIGHTING = Util.memoize(
            tex -> RenderType.create(
                    "anvilcraft:cutout_no_lighting",
                    RenderSetup.nonOitBuilder(CUTOUT_BLOCK_PIPELINE)
                            .withTexture("Sampler0", tex)
                            .useLightmap()
                            .createRenderSetup()
            )
    );

    public static final Function<Identifier, RenderType> TRANSLUCENT_NO_LIGHTING = Util.memoize(
            tex -> RenderType.create(
                    "anvilcraft:translucent_no_lighting",
                    RenderSetup.nonOitBuilder(TRANSLUCENT_BLOCK_PIPELINE)
                            .withTexture("Sampler0", tex)
                            .useLightmap()
                            .sortOnUpload()
                            .createRenderSetup()
            )
    );

    public static final RenderType ENCHANTED_GOLD_GLINT = RenderType.create(
        "anvilcraft:enchanted_gold_glint",
        RenderSetup.nonOitBuilder(ModRenderPipelines.ENCHANTED_GOLD_GLINT)
            .withTexture("Sampler0", ItemFeatureRenderer.ENCHANTED_GLINT_ITEM)
            .setTextureTransform(TextureTransform.GLINT_TEXTURING)
            .setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING)
            .createRenderSetup()
    );

    public static final RenderType GLASS_PIPE_FLUID = RenderType.create(
        "anvilcraft:glass_pipe_fluid",
        RenderSetup.nonOitBuilder(TRANSLUCENT_BLOCK_PIPELINE)
            .withTexture("Sampler0", Sheets.BLOCKS_MAPPER.sheet())
            .useLightmap()
            .sortOnUpload()
            .createRenderSetup()
    );

    public static final RenderType CUTOUT_BLOCK = ModRenderTypes.CUTOUT_NO_LIGHTING.apply(Sheets.BLOCKS_MAPPER.sheet());
    public static final RenderType TRANSLUCENT_BLOCK = ModRenderTypes.TRANSLUCENT_NO_LIGHTING.apply(Sheets.BLOCKS_MAPPER.sheet());
}
