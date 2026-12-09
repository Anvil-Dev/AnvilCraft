package dev.dubhe.anvilcraft.mixin;

import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import com.mojang.renderpearl.frontend.FrontendRenderPass;
import dev.dubhe.anvilcraft.client.renderer.mun.MunSurfaceRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FrontendRenderPass.class)
public class MunSurfacePassMixin {
    @Inject(method = "setPipeline", at = @At("TAIL"))
    private void anvilcraft$moonUniforms(CompiledRenderPipeline pipeline, CallbackInfo ci) {
        MunSurfaceRenderer.bind((RenderPass) (Object) this, pipeline);
    }
}
