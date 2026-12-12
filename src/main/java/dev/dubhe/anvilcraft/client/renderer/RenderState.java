package dev.dubhe.anvilcraft.client.renderer;

import dev.anvilcraft.lib.v2.util.Util;
import dev.dubhe.anvilcraft.client.AnvilCraftClient;
import dev.dubhe.anvilcraft.integration.iris.IrisState;
import lombok.Getter;

public class RenderState {
    private static final boolean IRIS_PRESENT;
    @Getter
    private static boolean bloomRenderStage;

    static {
        IRIS_PRESENT = Util.isLoaded("iris") || Util.isLoaded("oculus");
    }

    public static boolean isIrisPresent() {
        return RenderState.IRIS_PRESENT;
    }

    public static void bloomStage() {
        RenderState.bloomRenderStage = true;
    }

    public static void levelStage() {
        RenderState.bloomRenderStage = false;
    }

    public static boolean isEnhancedRenderingAvailable() {
        // 泛光和引力透镜在场景合成后绘制，缓存几何由砧库按当前透明度阶段提交。
        return !IrisState.isShaderEnabled();
    }

    public static boolean isBloomEffectEnabled() {
        return AnvilCraftClient.CONFIG.effects.renderBloomEffect;
    }

    public static boolean isLensEffectEnabled() {
        return RenderState.isEnhancedRenderingAvailable() && AnvilCraftClient.CONFIG.graphics.gravitationalLens.enabled;
    }
}
