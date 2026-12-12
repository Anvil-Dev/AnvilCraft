package dev.dubhe.anvilcraft.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import dev.dubhe.anvilcraft.client.renderer.mun.MunSurfaceRenderer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public class MunWorldPassMixin {
    @Shadow
    @Final
    private LevelRenderState levelRenderState;

    @Shadow
    @Final
    private GameRenderer gameRenderer;

    // 开启 OIT 时实体和地形先结束不透明通道，此时合成月面光照不会影响后续透明物体。
    @Inject(method = "executeOit", at = @At("HEAD"))
    private void anvilcraft$postBeforeOit(CallbackInfo ci) {
        MunSurfaceRenderer.post(this.levelRenderState);
    }

    // 普通透明绘制和实体共用主通道，只能在该通道结束、描边开始前合成一次。
    @Inject(method = "executeOutline", at = @At("HEAD"))
    private void anvilcraft$postBeforeOutline(CallbackInfo ci) {
        if (!this.gameRenderer.useImprovedTransparency()) {
            MunSurfaceRenderer.post(this.levelRenderState);
        }
    }

    @WrapMethod(method = "render")
    private void anvilcraft$moonWorld(
        GraphicsResourceAllocator resourceAllocator,
        boolean renderOutline,
        CameraRenderState cameraState,
        GpuBufferSlice fogBuffer,
        boolean consistentDepthRequired,
        Operation<Void> original
    ) {
        try {
            MunSurfaceRenderer.beginWorld(this.levelRenderState);
            original.call(resourceAllocator, renderOutline, cameraState, fogBuffer, consistentDepthRequired);
        } finally {
            MunSurfaceRenderer.endWorld();
        }
    }
}
