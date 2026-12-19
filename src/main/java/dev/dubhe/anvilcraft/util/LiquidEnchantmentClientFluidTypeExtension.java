package dev.dubhe.anvilcraft.util;

import net.minecraft.core.Holder;
import net.minecraft.core.TypedInstance;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.material.Fluid;

import java.util.Optional;

public class LiquidEnchantmentClientFluidTypeExtension extends ModClientFluidTypeExtensionImpl {
    private static final int[] BASE_LAYER = {0xFFFFFFFF};
    private static final int LAYER_ALPHA = 0x80;

    public LiquidEnchantmentClientFluidTypeExtension() {
        super();
    }

    /** 原贴图、魔咒色与诅咒红色按顺序作为独立渲染层。 */
    public <T extends TypedInstance<Fluid> & DataComponentGetter> int[] getLayerColors(T stack) {
        Optional<Holder<Enchantment>> enchantment = LiquidEnchantmentUtil.getEnchantment(stack);
        if (enchantment.isEmpty()) return BASE_LAYER;
        int enchantmentLayer = (LAYER_ALPHA << 24) | LiquidEnchantmentUtil.getColor(enchantment.get());
        if (enchantment.get().is(EnchantmentTags.CURSE)) {
            int curseLayer = LiquidEnchantmentUtil.curseLayer(enchantment.get());
            return new int[]{0xFFFFFFFF, enchantmentLayer, curseLayer};
        }
        return new int[]{0xFFFFFFFF, enchantmentLayer};
    }

    public <T extends TypedInstance<Fluid> & DataComponentGetter> int getTintColor(T stack) {
        int result = 0xFFFFFFFF;
        int[] layers = this.getLayerColors(stack);
        for (int i = 1; i < layers.length; i++) {
            result = layers.length == 3 && i == 2
                ? alphaBlend(result, layers[i])
                : softLight(result, layers[i]);
        }
        return result;
    }

    private static int softLight(int background, int foreground) {
        return blendByMode(background, foreground, false);
    }

    private static int alphaBlend(int background, int foreground) {
        int alpha = foreground >>> 24;
        if (alpha == 0) return background;
        int red = ((foreground >> 16 & 0xFF) * alpha + (background >> 16 & 0xFF) * (255 - alpha)) / 255;
        int green = ((foreground >> 8 & 0xFF) * alpha + (background >> 8 & 0xFF) * (255 - alpha)) / 255;
        int blue = ((foreground & 0xFF) * alpha + (background & 0xFF) * (255 - alpha)) / 255;
        return 0xFF000000 | (red << 16) | (green << 8) | blue;
    }

    private static int blendByMode(int background, int foreground, boolean useOverlay) {
        int alpha = foreground >>> 24;
        if (alpha == 0) return background;
        int red = blendChannel(background >> 16 & 0xFF, foreground >> 16 & 0xFF, alpha, useOverlay);
        int green = blendChannel(background >> 8 & 0xFF, foreground >> 8 & 0xFF, alpha, useOverlay);
        int blue = blendChannel(background & 0xFF, foreground & 0xFF, alpha, useOverlay);
        return 0xFF000000 | (red << 16) | (green << 8) | blue;
    }

    private static int blendChannel(int background, int foreground, int alpha, boolean useOverlay) {
        int result;
        if (useOverlay) {
            result = background < 128
                ? 2 * background * foreground / 255
                : 255 - 2 * (255 - background) * (255 - foreground) / 255;
        } else {
            // Tint composition starts from white, so the layer color must be the soft-light base.
            result = softLightChannel(foreground, background);
        }
        return (result * alpha + background * (255 - alpha)) / 255;
    }

    private static int softLightChannel(int background, int foreground) {
        float base = background / 255.0f;
        float blend = foreground / 255.0f;
        if (blend <= 0.5f) {
            return Math.round((base - (1.0f - 2.0f * blend) * base * (1.0f - base)) * 255.0f);
        }
        float softenedBase = base <= 0.25f
            ? ((16.0f * base - 12.0f) * base + 4.0f) * base
            : (float) Math.sqrt(base);
        return Math.round((base + (2.0f * blend - 1.0f) * (softenedBase - base)) * 255.0f);
    }
}
