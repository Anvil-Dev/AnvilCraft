package dev.dubhe.anvilcraft.client.renderer.mun;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.anvilcraft.lib.v2.rendering.foundation.FeatureRendering;
import dev.dubhe.anvilcraft.client.support.FeatureBufferInterceptor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.jspecify.annotations.Nullable;

/** Replays native submissions into capture consumers without drawing world render passes. */
final class MunShadowFeatures implements AutoCloseable {
    final SubmitNodeStorage submits = new SubmitNodeStorage();
    private final MunEntityShadows destination;
    private final FeatureBufferInterceptor.Handler interceptor = new FeatureBufferInterceptor.Handler() {
        @Override
        public @Nullable VertexConsumer interceptDirect(RenderType renderType) {
            return MunShadowFeatures.this.destination.getBuffer(renderType);
        }
    };

    MunShadowFeatures(MunEntityShadows destination) {
        this.destination = destination;
    }

    void render() {
        try (var ignored = FeatureBufferInterceptor.scoped(this.interceptor);
             var ignoredFrame = Minecraft.getInstance().gameRenderer.featureRenderDispatcher().prepareFrame(this.submits)) {
            // RenderTypeFeatureRenderer#getVertexBuilder 已将支持的类型直写 ShadowBuffer，无需光栅化绘制。
        } finally {
            FeatureRendering.clear(this.submits);
        }
    }

    void endFrame() {
        FeatureRendering.clear(this.submits);
    }

    @Override
    public void close() {
        FeatureRendering.clear(this.submits);
    }
}
