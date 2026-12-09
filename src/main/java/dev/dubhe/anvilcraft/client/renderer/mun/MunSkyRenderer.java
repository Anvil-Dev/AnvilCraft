package dev.dubhe.anvilcraft.client.renderer.mun;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.commands.RenderPass;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.config.AnvilCraftClientConfig.GraphicsSettings.MunLightingQuality;
import dev.dubhe.anvilcraft.worldgen.MunSkyMath;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.material.FogType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.CustomSkyboxRenderer;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.registries.NeoForgeClientRegistries;
import net.neoforged.neoforge.event.GameShuttingDownEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector4f;
import org.jspecify.annotations.Nullable;

@EventBusSubscriber(modid = AnvilCraft.MOD_ID, value = Dist.CLIENT)
public final class MunSkyRenderer implements CustomSkyboxRenderer {
    static final Identifier EARTH_TEXTURE = AnvilCraft.of("textures/block/celestial_body/planet_overworld.png");
    private static final Identifier SUN_TEXTURE = AnvilCraft.of("block/celestial_body/star");
    private static final MunSkyRenderer INSTANCE = new MunSkyRenderer();
    private static final ContextKey<Frame> FRAME = new ContextKey<>(AnvilCraft.of("mun_sky"));
    private static @Nullable MunSkyDraw buffers;
    private static boolean checked;
    private static boolean failed;
    private static MunLightingQuality lastQuality = MunLightingQuality.STANDARD;

    private MunSkyRenderer() {
    }

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(NeoForgeClientRegistries.Keys.CUSTOM_SKYBOX_RENDERER, AnvilCraft.of("mun"), () -> INSTANCE);
    }

    @SubscribeEvent
    public static void reload(ModelEvent.BakingCompleted event) {
        Minecraft.getInstance().execute(() -> {
            closeBuffers();
            checked = false;
            failed = false;
        });
    }

    @SubscribeEvent
    public static void shutdown(GameShuttingDownEvent event) {
        closeBuffers();
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        MunClientSky.clear();
    }

    private static void closeBuffers() {
        if (buffers != null) buffers.close();
        buffers = null;
    }

    @SubscribeEvent
    public static void extract(ExtractLevelRenderStateEvent event) {
        if (event.getRenderState().customSkyboxRenderer != INSTANCE) return;
        var camera = event.getCamera();
        if (camera.getFogType() != FogType.NONE) return;
        if (camera.entity() instanceof LivingEntity living
            && (living.hasEffect(MobEffects.BLINDNESS) || living.hasEffect(MobEffects.DARKNESS))) return;
        var client = Minecraft.getInstance();
        MunLightingQuality quality = AnvilCraft.CLIENT_CONFIG.graphics.munLightingQuality;
        if (quality != lastQuality) {
            lastQuality = quality;
            checked = false;
            failed = false;
        }
        var position = event.getRenderState().cameraRenderState.pos;
        long time = event.getLevel().getOverworldClockTime();
        float partialTick = event.getDeltaTracker().getGameTimeDeltaPartialTick(client.isPaused());
        double partialTime = MunClientSky.partialDayTime(event.getLevel(), partialTick);
        var rotation = MunSkyMath.skyRotation(position.x, position.z, time, partialTime);
        var sunSprite = client.getAtlasManager().get(new SpriteId(Sheets.BLOCKS_MAPPER.sheet(), SUN_TEXTURE));
        Frame frame = new Frame(position.x, position.z, time, partialTime,
            MunClientSky.sunlight(event.getLevel(), position), rotationMatrix(rotation), earthMatrix(time, partialTime),
            MunSkyMath.earthCenter(time, partialTime), MunSkyMath.referenceSun(time, partialTime),
            new Vector4f(sunSprite.getU0(), sunSprite.getV0(), sunSprite.getU1(), sunSprite.getV1()),
            quality != MunLightingQuality.OFF);
        event.getRenderState().setRenderData(FRAME, frame);
        MunSkyDraw draw = buffers;
        if (draw == null) buffers = draw = new MunSkyDraw();
        if (frame.standard && !failed) {
            draw.uploadStandard(frame);
        } else {
            MunVanillaSkyRenderer.prepare(frame, draw);
        }
    }

    @Override
    public boolean renderSky(RenderPass renderPass, LevelRenderState state, SkyRenderState sky, Matrix4fc view) {
        Frame frame = state.getRenderData(FRAME);
        MunSkyDraw draw = buffers;
        if (frame == null || draw == null) return true;
        if (frame.standard && !failed) {
            try {
                if (!checked) {
                    checked = true;
                    if (RenderSystem.getCompiledPipelineNullable(MunSkyPipelines.STANDARD, renderPass.activeSubpass()) == null) {
                        throw new IllegalStateException("Mun sky shader did not compile");
                    }
                }
                if (draw.drawStandard(renderPass, view)) {
                    return true;
                }
                throw new IllegalStateException("Mun sky shader did not compile");
            } catch (RuntimeException exception) {
                failed = true;
                MunRenderPipeline.fail(exception);
                return true;
            }
        }
        if (draw.hasVanilla()) {
            draw.drawVanilla(renderPass, view);
        }
        return true;
    }

    public static Matrix4f earthMatrix(long time, double partialTick) {
        var libration = MunSkyMath.libration(time, partialTick);
        return rotationMatrix(libration.longitude()).mul(rotationMatrix(libration.latitude()))
            .mul(rotationMatrix(MunSkyMath.EARTH_ROTATION)).mul(rotationMatrix(MunSkyMath.earthSpin(time, partialTick)));
    }

    public static Matrix4f rotationMatrix(MunSkyMath.Rotation rotation) {
        var axis = rotation.axis();
        return new Matrix4f().rotation((float) rotation.angle(), (float) axis.x(), (float) axis.y(), (float) axis.z());
    }

    public record Frame(double x, double z, long time, double partialTime, float daylight, Matrix4f skyRotation,
                        Matrix4f earthRotation, MunSkyMath.Vector earth, MunSkyMath.Vector sun, Vector4f sunUv, boolean standard) {
    }
}
