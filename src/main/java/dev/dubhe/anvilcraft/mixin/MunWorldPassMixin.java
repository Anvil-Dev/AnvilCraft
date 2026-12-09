package dev.dubhe.anvilcraft.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import dev.dubhe.anvilcraft.client.renderer.mun.MunSurfaceRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(LevelRenderer.class)
public class MunWorldPassMixin {
    @Shadow
    @Final
    private LevelRenderState levelRenderState;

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
