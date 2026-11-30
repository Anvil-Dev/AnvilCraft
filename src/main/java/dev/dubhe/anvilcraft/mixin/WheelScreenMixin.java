package dev.dubhe.anvilcraft.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.anvilcraft.lib.v2.wheel.api.WheelMenuModel;
import dev.anvilcraft.lib.v2.wheel.client.gui.component.WheelWidget;
import dev.anvilcraft.lib.v2.wheel.client.gui.screen.WheelScreen;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.api.injection.wheel.IWheelScreenExtension;
import dev.dubhe.anvilcraft.client.gui.screen.AnvilHammerScreen;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/** 轮盘按模型启用聚焦，铁砧锤轮盘按屏幕尺寸缩放。 */
@Mixin(value = WheelScreen.class, remap = false)
public abstract class WheelScreenMixin implements IWheelScreenExtension {
    @Shadow
    @Final
    private WheelMenuModel model;

    @Override
    public boolean anvilcraft$supportsFocus() {
        return this.model.focusTarget() != null || this.model.focusSelection() != null;
    }

    @ModifyReturnValue(method = "isControlDown()Z", at = @At("RETURN"))
    private static boolean anvilcraft$focusKeyDown(boolean controlDown) {
        return controlDown && Minecraft.getInstance().screen instanceof IWheelScreenExtension wheel && wheel.anvilcraft$supportsFocus();
    }

    @Inject(
        method = "hideFocusCrosshair(Lnet/neoforged/neoforge/client/event/RenderGuiLayerEvent$Pre;)V",
        at = @At("HEAD"),
        cancellable = true
    )
    private static void anvilcraft$keepCrosshair(CallbackInfo ci) {
        if (Minecraft.getInstance().screen instanceof IWheelScreenExtension wheel && !wheel.anvilcraft$supportsFocus()) {
            ci.cancel();
        }
    }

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
