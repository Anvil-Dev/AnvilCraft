package dev.dubhe.anvilcraft.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.commands.RenderPass;
import dev.dubhe.anvilcraft.client.renderer.OverworldLikeOrbitalSkyRenderer;
import dev.dubhe.anvilcraft.client.renderer.mun.OverworldSkyRenderer;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import net.minecraft.world.level.MoonPhase;
import org.joml.Vector3fc;
import org.joml.Vector4f;
import org.joml.Vector4fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SkyRenderer.class)
public abstract class OverworldSkyMixin {
    @Shadow
    protected abstract void renderSkyDisc(RenderPass renderPass, Vector3fc skyColor);

    @Shadow
    protected abstract void renderSunriseAndSunset(
        RenderPass renderPass,
        PoseStack poseStack,
        float sunAngle,
        Vector4fc sunriseAndSunsetColor
    );

    @Inject(method = "prepare", at = @At("RETURN"))
    private void anvilcraft$prepareSky(SkyRenderState state, CallbackInfo ci) {
        OverworldSkyRenderer.prepare(state, (pass, fogColor) -> {
            PoseStack pose = new PoseStack();
            this.renderSkyDisc(pass, state.skyColor);
            this.renderSunriseAndSunset(pass, pose, state.sunAngle, state.sunriseAndSunsetColor);
        });
        OverworldLikeOrbitalSkyRenderer.prepare();
    }

    @Inject(method = {"renderSun", "renderMoon"}, at = @At("HEAD"), cancellable = true)
    private void anvilcraft$replaceCelestialBodies(CallbackInfo ci) {
        if (OverworldSkyRenderer.isActive()) {
            ci.cancel();
        }
    }

    @Inject(method = "renderSunMoonAndStars", at = @At("RETURN"))
    private void anvilcraft$renderCelestialBodies(
        RenderPass renderPass,
        PoseStack poseStack,
        float sunAngle,
        float moonAngle,
        float starAngle,
        MoonPhase moonPhase,
        float rainBrightness,
        float starBrightness,
        CallbackInfo ci
    ) {
        OverworldSkyRenderer.render(renderPass);
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void anvilcraft$renderOrbitalRings(SkyRenderState state, RenderPass renderPass, Vector4f fogColor, CallbackInfo ci) {
        OverworldLikeOrbitalSkyRenderer.render(renderPass);
    }
}
