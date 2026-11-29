package dev.dubhe.anvilcraft.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.anvilcraft.lib.v2.wheel.api.WheelMenuModel;
import dev.anvilcraft.lib.v2.wheel.client.gui.component.WheelWidget;
import dev.anvilcraft.lib.v2.wheel.client.gui.screen.WheelScreen;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.client.gui.screen.AnvilHammerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

/** 锤轮盘的预览、文字和鼠标死区共用屏幕能够容纳的缩放比例。 */
@Mixin(value = WheelScreen.class, remap = false)
public abstract class WheelScreenMixin {
    @WrapOperation(method = "rebuildWheelWidget", at = @At(value = "NEW",
        target = "(IIIIFFLjava/util/List;I)Ldev/anvilcraft/lib/v2/wheel/client/gui/component/WheelWidget;"))
    private WheelWidget anvilcraft$scaleHammerWheel(
        int x, int y, int width, int height, float inner, float outer, List<WheelWidget.RawSection> sections,
        int deadZone, Operation<WheelWidget> original
    ) {
        if ((Object) this instanceof AnvilHammerScreen) {
            float availableRadius = Math.min(width * 0.38f, height * 0.405f);
            float scale = Math.min((float) AnvilCraft.CLIENT_CONFIG.ui.anvilHammerWheelScale, availableRadius / 122);
            return new WheelWidget(x, y, width, height, 43 * scale, 122 * scale, 0, 300, 150, 0x88000000,
                WheelMenuModel.DEFAULT_SELECTION_EFFECT_COLOR, 5, 0xfdfdfd, scale, sections, Math.round(15 * scale));
        }
        return original.call(x, y, width, height, inner, outer, sections, deadZone);
    }
}
