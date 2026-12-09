package dev.dubhe.anvilcraft.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import dev.anvilcraft.lib.v2.rendering.bloom.BloomPostEffect;
import dev.anvilcraft.lib.v2.rendering.bloom.BloomRenderCallback;
import dev.anvilcraft.lib.v2.rendering.cachedber.pipeline.CachedRenderingChunk;
import dev.dubhe.anvilcraft.client.init.ModRenderTypes;
import dev.dubhe.anvilcraft.client.renderer.post.LaserBloomPostEffect;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(CachedRenderingChunk.class)
public abstract class LaserBloomCaptureMixin {
    @WrapOperation(
        method = "enqueueBloom",
        at = @At(
            value = "INVOKE",
            target = "Ldev/anvilcraft/lib/v2/rendering/extension/ALRRenderTypeExtension;isRenderingBloomed("
                + "Lnet/minecraft/client/renderer/rendertype/RenderType;)Z"
        )
    )
    private boolean anvilcraft$trackLaserBloomType(
        RenderType renderType,
        Operation<Boolean> original,
        @Share("laserBloom") LocalBooleanRef laserBloom
    ) {
        boolean bloomed = original.call(renderType);
        laserBloom.set(bloomed && renderType == ModRenderTypes.LASER_TRANSLUCENT_BLOOM);
        return bloomed;
    }

    @WrapOperation(
        method = "enqueueBloom",
        at = @At(
            value = "INVOKE",
            target = "Ldev/anvilcraft/lib/v2/rendering/bloom/BloomPostEffect;drawBloomed("
                + "Ldev/anvilcraft/lib/v2/rendering/bloom/BloomRenderCallback;)V"
        )
    )
    private void anvilcraft$redirectLaserBloomCallback(
        BloomPostEffect effect,
        BloomRenderCallback callback,
        Operation<Void> original,
        @Share("laserBloom") LocalBooleanRef laserBloom
    ) {
        if (!laserBloom.get()) {
            original.call(effect, callback);
            return;
        }
        laserBloom.set(false);
        original.call(effect, (BloomRenderCallback) (collector, poseStack) -> {
            LaserBloomPostEffect.beginTargetOverride();
            try {
                callback.render(collector, poseStack);
            } finally {
                LaserBloomPostEffect.endTargetOverride();
            }
        });
    }
}
