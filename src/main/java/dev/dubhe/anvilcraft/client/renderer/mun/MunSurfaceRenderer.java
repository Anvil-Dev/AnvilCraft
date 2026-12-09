package dev.dubhe.anvilcraft.client.renderer.mun;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import com.mojang.renderpearl.api.pipeline.ShaderType;
import com.mojang.renderpearl.api.pipeline.UniformType;
import com.mojang.renderpearl.frontend.FrontendRenderPipeline;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.block.entity.celestial.CelestialTravelManager;
import dev.dubhe.anvilcraft.config.AnvilCraftClientConfig.GraphicsSettings.MunLightingQuality;
import dev.dubhe.anvilcraft.integration.iris.IrisState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderPassLayouts;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.pipeline.variant.BlockRenderPipelineVariant;
import net.minecraft.client.renderer.pipeline.variant.EntityRenderPipelineVariant;
import net.minecraft.client.renderer.pipeline.variant.TerrainRenderPipelineVariant;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.pipeline.PipelineModifier;
import net.neoforged.neoforge.client.registries.NeoForgeClientRegistries;
import net.neoforged.neoforge.event.GameShuttingDownEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;
import org.lwjgl.system.MemoryStack;

@EventBusSubscriber(modid = AnvilCraft.MOD_ID, value = Dist.CLIENT)
public final class MunSurfaceRenderer {
    private static final ContextKey<Frame> FRAME = new ContextKey<>(AnvilCraft.of("mun_surface"));
    private static final BindGroupLayout MUN_SURFACE_LAYOUT = BindGroupLayout.builder()
        .withUniform("MunSurface", UniformType.UNIFORM_BUFFER)
        .build();
    private static final BindGroupLayout MUN_SHADOWS_LAYOUT = BindGroupLayout.builder()
        .withUniform("MunShadows", UniformType.UNIFORM_BUFFER)
        .withUniform("ShadowAtlas", UniformType.COMBINED_IMAGE_SAMPLER)
        .withUniform("TranslucentShadowAtlas", UniformType.COMBINED_IMAGE_SAMPLER)
        .build();
    private static final ResourceKey<PipelineModifier> MUN_LIGHTMAP = MunSurfaceRenderer.modifierKey("mun_lightmap");
    private static final ResourceKey<PipelineModifier> MUN_SURFACE = MunSurfaceRenderer.modifierKey("mun_surface");
    private static final ResourceKey<PipelineModifier> MUN_SURFACE_SHADOW = MunSurfaceRenderer.modifierKey("mun_surface_shadow");
    private static final MunShadowReceiver SHADOWS = new MunShadowReceiver();
    private static final RenderPipeline LIGHTMAP = RenderPipelines.LIGHTMAP.toBuilder()
        .withLocation(AnvilCraft.of("pipeline/mun_lightmap"))
        .withFragmentShader(AnvilCraft.of("core/mun/mun_lightmap"))
        .build();
    private static final MunPostProcessing POST = new MunPostProcessing();
    private static final MunSolarLighting SOLAR = new MunSolarLighting();
    private static MunLightingQuality quality = MunLightingQuality.OFF;
    private static MunLightingProfile profile = MunLightingProfile.of(quality);
    private static volatile boolean requested;
    private static boolean compiled;
    private static boolean worldPass;
    private static boolean lightmapPass;
    private static @Nullable ResourceKey<PipelineModifier> activeWorldModifier;
    private static @Nullable GpuBuffer uniforms;

    private MunSurfaceRenderer() {
    }

    private static ResourceKey<PipelineModifier> modifierKey(String path) {
        return ResourceKey.create(NeoForgeClientRegistries.Keys.RENDER_PIPELINE_MODIFIER, AnvilCraft.of(path));
    }

    private static ResourceKey<PipelineModifier> currentSurfaceModifier() {
        return profile.cascades() > 0 ? MUN_SURFACE_SHADOW : MUN_SURFACE;
    }

    public static boolean lightingRequested() {
        return requested;
    }

    @SubscribeEvent
    public static void registerModifiers(RegisterEvent event) {
        event.register(NeoForgeClientRegistries.Keys.RENDER_PIPELINE_MODIFIER, helper -> {
            helper.register(MUN_LIGHTMAP, (pipeline, name) -> pipeline == RenderPipelines.LIGHTMAP ? LIGHTMAP : pipeline);
            helper.register(MUN_SURFACE, (pipeline, name) -> MunSurfaceRenderer.variant(pipeline, name, false));
            helper.register(MUN_SURFACE_SHADOW, (pipeline, name) -> MunSurfaceRenderer.variant(pipeline, name, true));
        });
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        var client = Minecraft.getInstance();
        var nextQuality = AnvilCraft.CLIENT_CONFIG.graphics.munLightingQuality;
        if (quality != nextQuality) {
            SHADOWS.close();
            compiled = false;
            quality = nextQuality;
            profile = MunLightingProfile.of(quality);
        }
        boolean next = client.level != null && CelestialTravelManager.MUN_LEVEL.equals(client.level.dimension())
            && quality != MunLightingQuality.OFF && !IrisState.isShaderEnabled();
        if (next && !compiled) {
            try {
                if (RenderSystem.getCompiledPipelineNullable(LIGHTMAP, RenderPassLayouts.COLOR_ONLY.subpass(0)) == null) {
                    throw new IllegalStateException("Mun lightmap shader did not compile");
                }
                RenderPipeline[] samples = {
                    RenderPipelines.terrain(new RenderPipelines.TerrainParameters(
                        TerrainRenderPipelineVariant.SOLID,
                        false,
                        false,
                        RenderSystem.isMultidrawIndirectAvailable(),
                        false,
                        null,
                        false
                    )),
                    RenderPipelines.block(new RenderPipelines.BlockParameters(BlockRenderPipelineVariant.SOLID, null)),
                    RenderPipelines.entity(new RenderPipelines.EntityParameters(EntityRenderPipelineVariant.SOLID, null))
                };
                RenderSystem.pushPipelineModifier(MunSurfaceRenderer.currentSurfaceModifier());
                try {
                    var subpass = RenderPassLayouts.COLOR_DEPTH.subpass(0);
                    for (RenderPipeline sample : samples) {
                        if (RenderSystem.getCompiledPipelineNullable(sample, subpass) == null) {
                            throw new IllegalStateException("Mun surface shader did not compile");
                        }
                    }
                } finally {
                    RenderSystem.popPipelineModifier();
                }
                POST.validate();
                compiled = true;
            } catch (RuntimeException exception) {
                MunRenderPipeline.fail(exception);
                next = false;
            }
        }
        if (next != requested) {
            requested = next;
            if (!next) {
                POST.close();
                SHADOWS.close();
            }
            if (client.level != null) {
                client.levelRenderer.invalidateCompiledGeometry(
                    client.level,
                    client.options,
                    client.gameRenderer.mainCamera(),
                    client.getBlockColors()
                );
            }
        }
    }

    @SubscribeEvent
    public static void extract(ExtractLevelRenderStateEvent event) {
        if (!requested || !CelestialTravelManager.MUN_LEVEL.equals(event.getLevel().dimension())) {
            return;
        }
        var camera = event.getRenderState().cameraRenderState.pos;
        float partial = event.getDeltaTracker().getGameTimeDeltaPartialTick(Minecraft.getInstance().isPaused());
        var entity = Minecraft.getInstance().getCameraEntity();
        Vec3 anchor = entity == null ? camera : entity.getPosition(partial).add(0, 1.6, 0);
        event.getRenderState().setRenderData(FRAME, new Frame(
            event.getLevel().getOverworldClockTime(),
            MunClientSky.partialDayTime(event.getLevel(), partial),
            partial,
            camera,
            anchor,
            new Matrix4f(event.getRenderState().cameraRenderState.projectionMatrix),
            Minecraft.getInstance().options.ambientOcclusion().get()
        ));
    }

    public static void beginWorld(LevelRenderState state) {
        Frame frame = state.getRenderData(FRAME);
        worldPass = frame != null && AnvilCraft.CLIENT_CONFIG.graphics.munLightingQuality != MunLightingQuality.OFF;
        if (frame == null || !worldPass) {
            return;
        }
        if (uniforms == null) {
            uniforms = RenderSystem.getDevice().createBuffer(
                () -> "Mun surface uniforms",
                GpuBuffer.USAGE_COPY_DST | GpuBuffer.USAGE_UNIFORM,
                384
            );
        }
        Vec3 origin = Vec3.atLowerCornerOf(BlockPos.containing(profile.cascades() > 0 ? frame.anchor : frame.camera));
        SOLAR.update(frame.time, frame.partialTime, origin);
        if (profile.cascades() > 0 && Minecraft.getInstance().level != null) {
            try {
                SHADOWS.begin(
                    Minecraft.getInstance().level,
                    frame.time,
                    frame.partialTime,
                    frame.partialTick,
                    frame.anchor,
                    origin,
                    SOLAR,
                    profile
                );
            } catch (RuntimeException exception) {
                SHADOWS.close();
                MunRenderPipeline.fail(exception);
                worldPass = false;
                return;
            }
        }
        try (var stack = MemoryStack.stackPush()) {
            var bytes = stack.malloc(384);
            SOLAR.write(bytes, frame.camera, profile.ambientFloor());
            RenderSystem.getDevice().createCommandEncoder().writeToBuffer(uniforms.slice(), bytes);
        }
        ResourceKey<PipelineModifier> modifier = MunSurfaceRenderer.currentSurfaceModifier();
        RenderSystem.pushPipelineModifier(modifier);
        activeWorldModifier = modifier;
    }

    @SubscribeEvent
    public static void post(RenderLevelStageEvent.AfterOpaqueFeatures event) {
        Frame frame = event.getLevelRenderState().getRenderData(FRAME);
        if (worldPass && frame != null) {
            try {
                POST.render(frame.projection, profile, frame.ambientOcclusion);
            } catch (RuntimeException exception) {
                MunRenderPipeline.fail(exception);
                worldPass = false;
            }
        }
    }

    public static void endWorld() {
        if (activeWorldModifier != null) {
            RenderSystem.popPipelineModifier();
            activeWorldModifier = null;
        }
        SHADOWS.end();
        worldPass = false;
    }

    public static void lightmap(boolean active) {
        if (active) {
            if (!lightmapPass) {
                RenderSystem.pushPipelineModifier(MUN_LIGHTMAP);
                lightmapPass = true;
            }
        } else if (lightmapPass) {
            RenderSystem.popPipelineModifier();
            lightmapPass = false;
        }
    }

    private static RenderPipeline variant(RenderPipeline original, Identifier name, boolean shadows) {
        Identifier vs = original.getShaders().get(ShaderType.VERTEX);
        Identifier fs = original.getShaders().get(ShaderType.FRAGMENT);
        if (vs == null || !vs.equals(fs) || !"minecraft".equals(vs.getNamespace())
            || original.getShaderDefines().flags().contains("EMISSIVE")
            || original.getShaderDefines().flags().contains("OIT_ALPHA_ONLY")
            || original.getColorTargetStates().size() != 1) {
            return original;
        }
        String shader = vs.getPath();
        if (!"core/terrain".equals(shader) && !"core/block".equals(shader) && !"core/entity".equals(shader)) {
            return original;
        }
        var builder = original.toBuilder()
            .withLocation(name)
            .withVertexShader(AnvilCraft.of("core/mun/mun_surface"))
            .withFragmentShader(AnvilCraft.of("core/mun/mun_surface"))
            .withBindGroupLayout(MUN_SURFACE_LAYOUT);
        if (shadows) {
            builder.withShaderDefine("MUN_SHADOWS").withBindGroupLayout(MUN_SHADOWS_LAYOUT);
        }
        if ("core/terrain".equals(shader)) {
            builder.withShaderDefine("MUN_TERRAIN");
        }
        if ("core/entity".equals(shader)) {
            builder.withShaderDefine("MUN_ENTITY");
        }
        return builder.build();
    }

    public static void bind(RenderPass pass, CompiledRenderPipeline compiled) {
        if (compiled instanceof FrontendRenderPipeline front
            && worldPass
            && uniforms != null
            && front.uniformIndices().containsKey("MunSurface")) {
            pass.setUniform("MunSurface", uniforms);
            if (front.uniformIndices().containsKey("MunShadows")) {
                SHADOWS.bind(pass);
            }
        }
    }

    @SubscribeEvent
    public static void register(RegisterRenderPipelinesEvent event) {
        event.registerStaticPipeline(LIGHTMAP, RenderPassLayouts.COLOR_ONLY);
    }

    @SubscribeEvent
    public static void reload(ModelEvent.BakingCompleted event) {
        compiled = false;
        SHADOWS.close();
        POST.close();
    }

    @SubscribeEvent
    public static void shutdown(GameShuttingDownEvent event) {
        SHADOWS.close();
        POST.close();
        if (uniforms != null) {
            uniforms.close();
        }
        uniforms = null;
        worldPass = false;
        lightmapPass = false;
        activeWorldModifier = null;
    }

    public static boolean shadowsRequested() {
        return worldPass && profile.cascades() > 0;
    }

    public static void onBlockChanged(ClientLevel level, BlockPos pos, BlockState previous, BlockState state) {
        if (requested && profile.cascades() > 0 && level == Minecraft.getInstance().level) {
            SHADOWS.map.blockChanged(level, pos, previous, state);
        }
    }

    public static void onModelChanged(ClientLevel level, BlockPos pos) {
        if (!requested || profile.cascades() == 0 || level != Minecraft.getInstance().level) {
            return;
        }
        for (int z = (pos.getZ() - 1) >> 4; z <= (pos.getZ() + 1) >> 4; z++) {
            for (int x = (pos.getX() - 1) >> 4; x <= (pos.getX() + 1) >> 4; x++) {
                SHADOWS.map.chunkChanged(new ChunkPos(x, z));
            }
        }
    }

    public static void onChunkChanged(ClientLevel level, ChunkPos pos) {
        if (requested && profile.cascades() > 0 && level == Minecraft.getInstance().level) {
            SHADOWS.map.chunkChanged(pos);
        }
    }

    private record Frame(long time, double partialTime, float partialTick, Vec3 camera, Vec3 anchor,
                         Matrix4f projection, boolean ambientOcclusion) {
    }
}
