package dev.dubhe.anvilcraft.client.support;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * 线程局部的 Feature 渲染通道拦截器栈，用于在 26.4 FeatureRenderDispatcher 准备阶段
 * 接管或改写各 FeatureRenderer 的 RenderType 与 VertexConsumer。
 */
@NullMarked
public final class FeatureBufferInterceptor {
    private static final ThreadLocal<Deque<Handler>> STACK = ThreadLocal.withInitial(ArrayDeque::new);
    private static final ThreadLocal<Boolean> IN_ITEM_FEATURE = ThreadLocal.withInitial(() -> Boolean.FALSE);

    private FeatureBufferInterceptor() {
    }

    public static boolean isItemFeature() {
        return Boolean.TRUE.equals(IN_ITEM_FEATURE.get());
    }

    public static void setItemFeature(boolean itemFeature) {
        IN_ITEM_FEATURE.set(itemFeature);
    }

    public static boolean hasSampler(RenderPipeline pipeline, String name) {
        for (var layout : pipeline.getBindGroupLayouts()) {
            for (var uniform : layout.uniforms()) {
                if (uniform.name().equals(name)) {
                    return true;
                }
            }
        }
        return false;
    }

    public static Scope scoped(Handler handler) {
        Deque<Handler> stack = STACK.get();
        stack.push(handler);
        return () -> {
            if (stack.peek() == handler) {
                stack.pop();
            } else {
                stack.remove(handler);
            }
        };
    }

    public static @Nullable Handler current() {
        return STACK.get().peek();
    }

    @FunctionalInterface
    public interface Scope extends AutoCloseable {
        @Override
        void close();
    }

    public interface Handler {
        /** 直接返回离屏或自定义 VertexConsumer；非空时跳过 StagedVertexBuffer 与 RenderType#prepare。 */
        default @Nullable VertexConsumer interceptDirect(RenderType renderType) {
            return null;
        }

        /** 在写入 StagedVertexBuffer 前将提交的 RenderType 重映射为目标通道类型。 */
        default RenderType remapRenderType(RenderType renderType) {
            return renderType;
        }

        /** 包装写入 StagedVertexBuffer 的 VertexConsumer（例如修改透明度或补充着色）。 */
        default VertexConsumer wrapConsumer(
            RenderType originalType,
            RenderType remappedType,
            VertexConsumer delegate
        ) {
            return delegate;
        }
    }
}
