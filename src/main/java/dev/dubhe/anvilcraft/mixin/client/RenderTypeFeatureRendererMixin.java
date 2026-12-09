package dev.dubhe.anvilcraft.mixin.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.dubhe.anvilcraft.client.support.FeatureBufferInterceptor;
import net.minecraft.client.renderer.feature.ItemFeatureRenderer;
import net.minecraft.client.renderer.feature.RenderTypeFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(RenderTypeFeatureRenderer.class)
abstract class RenderTypeFeatureRendererMixin {
    @WrapMethod(method = "getVertexBuilder")
    private VertexConsumer anvilcraft$interceptVertexBuilder(RenderType renderType, Operation<VertexConsumer> original) {
        FeatureBufferInterceptor.Handler handler = FeatureBufferInterceptor.current();
        if (handler == null) {
            return original.call(renderType);
        }
        boolean prevItem = FeatureBufferInterceptor.isItemFeature();
        FeatureBufferInterceptor.setItemFeature((Object) this instanceof ItemFeatureRenderer);
        try {
            VertexConsumer direct = handler.interceptDirect(renderType);
            if (direct != null) {
                return direct;
            }
            RenderType remapped = handler.remapRenderType(renderType);
            VertexConsumer delegate = original.call(remapped);
            return handler.wrapConsumer(renderType, remapped, delegate);
        } finally {
            FeatureBufferInterceptor.setItemFeature(prevItem);
        }
    }
}
