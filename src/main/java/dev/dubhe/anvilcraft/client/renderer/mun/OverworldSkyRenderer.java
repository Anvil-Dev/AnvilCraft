package dev.dubhe.anvilcraft.client.renderer.mun;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.BlendFactor;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.UniformType;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.config.AnvilCraftClientConfig.GraphicsSettings.OverworldCelestialStyle;
import dev.dubhe.anvilcraft.config.AnvilCraftServerConfig.WorldSettings.OverworldSkyMode;
import dev.dubhe.anvilcraft.worldgen.MunSkyMath.Vector;
import dev.dubhe.anvilcraft.worldgen.OverworldSkyState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPassLayouts;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import net.minecraft.client.renderer.texture.TextureHandle;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.MoonPhase;
import net.minecraft.world.level.dimension.DimensionType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import net.neoforged.neoforge.event.GameShuttingDownEvent;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.jspecify.annotations.Nullable;
import org.lwjgl.system.MemoryStack;

import java.util.Objects;
import java.util.Optional;
import java.util.function.BiConsumer;

@EventBusSubscriber(modid = AnvilCraft.MOD_ID, value = Dist.CLIENT)
public final class OverworldSkyRenderer {
    private static final int UNIFORM_SIZE = 144;
    private static final Identifier MOON = AnvilCraft.of("textures/block/celestial_body/planet_atmosphereless.png");
    private static final Identifier SUN = AnvilCraft.of("block/celestial_body/star");
    private static final RenderPipeline PIPELINE = RenderPipeline.builder()
        .withLocation(AnvilCraft.of("pipeline/overworld_sky"))
        .withBindGroupLayout(BindGroupLayouts.PROJECTION)
        .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
        .withVertexShader(AnvilCraft.of("core/mun/overworld_sky"))
        .withFragmentShader(AnvilCraft.of("core/mun/overworld_sky"))
        .withBindGroupLayout(BindGroupLayout.builder().withUniform("OverworldSky", UniformType.UNIFORM_BUFFER).build())
        .withBindGroupLayout(BindGroupLayouts.SAMPLER0_SAMPLER1_SAMPLER2)
        .withColorTargetState(new ColorTargetState(new BlendFunction(
            BlendFactor.ONE, BlendFactor.ONE_MINUS_SRC_ALPHA, BlendFactor.ONE, BlendFactor.ONE_MINUS_SRC_ALPHA)))
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .withDepthStencilState(Optional.empty()).withCull(false).build();
    private static @Nullable Frame frame;
    private static @Nullable GpuBuffer uniforms;
    private static @Nullable GpuTexture atmosphere;
    private static @Nullable GpuTextureView atmosphereView;
    private static boolean active;
    private static boolean failed;

    private OverworldSkyRenderer() {
    }

    @SubscribeEvent
    public static void register(RegisterRenderPipelinesEvent event) {
        event.registerStaticPipeline(PIPELINE, RenderPassLayouts.COLOR_ONLY, RenderPassLayouts.COLOR_DEPTH);
    }

    @SubscribeEvent
    public static void extract(ExtractLevelRenderStateEvent event) {
        frame = null;
        boolean vanillaStyle = AnvilCraft.CLIENT_CONFIG.graphics.overworldCelestialStyle == OverworldCelestialStyle.VANILLA;
        if ((AnvilCraft.CONFIG.world.overworldSkyMode != OverworldSkyMode.SPECIAL && vanillaStyle)
            || !Level.OVERWORLD.equals(event.getLevel().dimension()) || event.getRenderState().customSkyboxRenderer != null) {
            return;
        }
        var client = Minecraft.getInstance();
        float partialTick = event.getDeltaTracker().getGameTimeDeltaPartialTick(client.isPaused());
        var sky = event.getRenderState().skyRenderState;
        var state = AnvilCraft.CONFIG.world.overworldSkyMode == OverworldSkyMode.SPECIAL
            ? OverworldSkyState.at(event.getLevel().getOverworldClockTime(),
                MunClientSky.partialDayTime(event.getLevel(), partialTick), sky.sunAngle / (Math.PI * 2))
            : OverworldSkyState.vanilla(sky.sunAngle, sky.moonAngle - Math.PI, sky.moonPhase.index());
        // 特殊月球纹理可能尚未上传，不能等到天空通道已经开始绘制后再加载。
        TextureHandle moon;
        TextureHandle atlas;
        if (vanillaStyle) {
            moon = client.getAtlasManager().getAtlasOrThrow(AtlasIds.CELESTIALS).getTexture();
            atlas = moon;
        } else {
            moon = client.getTextureManager().getTexture(MOON);
            atlas = client.getTextureManager().getTexture(Sheets.BLOCKS_MAPPER.sheet());
        }
        frame = new Frame(state, sky.rainBrightness, vanillaStyle, moon, atlas);
    }

    public static boolean isActive() {
        return active;
    }

    public static void prepare(SkyRenderState state, BiConsumer<RenderPass, Vector4f> drawAtmosphere) {
        active = false;
        if (frame == null || failed) {
            return;
        }
        try (var stack = MemoryStack.stackPush()) {
            var client = Minecraft.getInstance();
            var device = RenderSystem.getDevice();
            boolean improvedFog = client.gameRenderer.gameRenderState().optionsRenderState.improvedFog;
            var subpass = (improvedFog ? RenderPassLayouts.COLOR_ONLY : RenderPassLayouts.COLOR_DEPTH).subpass(0);
            if (RenderSystem.getCompiledPipelineNullable(PIPELINE, subpass) == null) {
                throw new IllegalStateException("Overworld sky shader did not compile");
            }
            if (uniforms == null) {
                uniforms = device.createBuffer(() -> "Overworld sky uniforms",
                    GpuBuffer.USAGE_COPY_DST | GpuBuffer.USAGE_UNIFORM, UNIFORM_SIZE);
            }
            var celestials = client.getAtlasManager().getAtlasOrThrow(AtlasIds.CELESTIALS);
            final var sun = frame.vanillaStyle ? celestials.getSprite(Identifier.withDefaultNamespace("sun"))
                : client.getAtlasManager().get(new SpriteId(Sheets.BLOCKS_MAPPER.sheet(), SUN));
            var data = stack.malloc(UNIFORM_SIZE);
            var skyState = frame.state;
            Vector x = skyState.moonNormal(new Vector(1, 0, 0));
            Vector y = skyState.moonNormal(new Vector(0, 1, 0));
            Vector z = skyState.moonNormal(new Vector(0, 0, 1));
            new Matrix4f((float) x.x(), (float) x.y(), (float) x.z(), 0,
                (float) y.x(), (float) y.y(), (float) y.z(), 0,
                (float) z.x(), (float) z.y(), (float) z.z(), 0, 0, 0, 0, 1).get(0, data);
            data.putFloat(64, (float) skyState.moon().x()).putFloat(68, (float) skyState.moon().y())
                .putFloat(72, (float) skyState.moon().z()).putFloat(76, frame.visibility);
            data.putFloat(80, (float) skyState.sun().x()).putFloat(84, (float) skyState.sun().y())
                .putFloat(88, (float) skyState.sun().z()).putFloat(92, 0);
            data.putFloat(96, sun.getU0()).putFloat(100, sun.getV0()).putFloat(104, sun.getU1()).putFloat(108, sun.getV1());
            data.putFloat(112, (float) skyState.moonLight().x()).putFloat(116, (float) skyState.moonLight().y())
                .putFloat(120, (float) skyState.moonLight().z()).putFloat(124, frame.vanillaStyle ? 1f : 0f);
            var phase = MoonPhase.values()[skyState.moonPhase()];
            var moonSprite = celestials.getSprite(Identifier.withDefaultNamespace("moon/" + phase.getSerializedName()));
            data.putFloat(128, moonSprite.getU1()).putFloat(132, moonSprite.getV1())
                .putFloat(136, moonSprite.getU0()).putFloat(140, moonSprite.getV0());
            var encoder = device.createCommandEncoder();
            encoder.writeToBuffer(uniforms.slice(), data);
            if (!frame.vanillaStyle && state.skybox == DimensionType.Skybox.OVERWORLD) {
                var main = client.gameRenderer.mainRenderTarget();
                int width = main.width;
                int height = main.height;
                if (atmosphere == null || atmosphere.getWidth(0) != width || atmosphere.getHeight(0) != height) {
                    closeAtmosphere();
                    atmosphere = device.createTexture("Overworld sky atmosphere",
                        GpuTexture.USAGE_RENDER_ATTACHMENT | GpuTexture.USAGE_TEXTURE_BINDING,
                        GpuFormat.RGBA8_UNORM, width, height, 1, 1);
                    atmosphereView = device.createTextureView(atmosphere);
                }
                Vector4f fogColor = client.gameRenderer.gameRenderState().levelRenderState.cameraRenderState.fogData.color;
                try (RenderPass atmosPass = encoder.createRenderPass(
                    () -> "Overworld sky atmosphere",
                    RenderPassLayouts.COLOR_ONLY,
                    Objects.requireNonNull(atmosphereView),
                    Optional.of(fogColor)
                )) {
                    RenderSystem.bindDefaultUniforms(atmosPass);
                    drawAtmosphere.accept(atmosPass, fogColor);
                }
            }
            active = true;
        } catch (RuntimeException exception) {
            fail(exception);
        }
    }

    public static void render(RenderPass renderPass) {
        if (!active || frame == null) {
            return;
        }
        active = false;
        try {
            renderPass.setPipeline(RenderSystem.getCompiledPipeline(PIPELINE, renderPass.activeSubpass()));
            RenderSystem.bindDefaultUniforms(renderPass);
            var dynamicTransforms = RenderSystem.getDynamicUniforms().writeTransform(RenderSystem.getModelViewMatrixCopy());
            renderPass.setUniform("DynamicTransforms", dynamicTransforms);
            renderPass.setUniform("OverworldSky", Objects.requireNonNull(uniforms));
            TextureHandle moon = frame.moon;
            TextureHandle atlas = frame.atlas;
            renderPass.setUniform("Sampler0", moon.textureView(), moon.sampler());
            renderPass.setUniform("Sampler1", atlas.textureView(), atlas.sampler());
            var sampler2View = !frame.vanillaStyle && atmosphereView != null ? atmosphereView : moon.textureView();
            renderPass.setUniform("Sampler2", sampler2View, moon.sampler());
            renderPass.draw(3, 1, 0, 0);
        } catch (RuntimeException exception) {
            fail(exception);
        }
    }

    private static void fail(RuntimeException exception) {
        failed = true;
        active = false;
        AnvilCraft.LOGGER.warn("Special Overworld sky unavailable; using vanilla sun and moon.", exception);
    }

    private static void closeAtmosphere() {
        if (atmosphereView != null) atmosphereView.close();
        if (atmosphere != null) atmosphere.close();
        atmosphereView = null;
        atmosphere = null;
    }

    private static void close() {
        closeAtmosphere();
        if (uniforms != null) uniforms.close();
        uniforms = null;
        frame = null;
        active = false;
        failed = false;
    }

    @SubscribeEvent
    public static void reload(ModelEvent.BakingCompleted event) {
        Minecraft.getInstance().execute(OverworldSkyRenderer::close);
    }

    @SubscribeEvent
    public static void shutdown(GameShuttingDownEvent event) {
        close();
    }

    private record Frame(OverworldSkyState state, float visibility, boolean vanillaStyle, TextureHandle moon, TextureHandle atlas) {
    }
}
