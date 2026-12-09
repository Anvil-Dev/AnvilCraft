package dev.dubhe.anvilcraft.mixin.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import dev.anvilcraft.lib.v2.rendering.bloom.BloomPostEffect;
import dev.dubhe.anvilcraft.client.renderer.post.LaserBloomPostEffect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BloomPostEffect.class)
public abstract class BloomPostEffectMixin {
    @Inject(method = "getBloomInputTarget", at = @At("HEAD"), cancellable = true)
    private void anvilcraft$redirectLaserBloomTarget(CallbackInfoReturnable<RenderTarget> cir) {
        if (LaserBloomPostEffect.isTargetOverrideActive()) {
            cir.setReturnValue(LaserBloomPostEffect.lineTarget());
        }
    }
}
