package dev.dubhe.anvilcraft.mixin;

import dev.anvilcraft.lib.v2.wheel.client.gui.component.WheelWidget;
import dev.dubhe.anvilcraft.api.injection.wheel.IWheelWidgetExtension;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;

/** 锤轮盘文字跟随砧艺的界面缩放设置。 */
@SuppressWarnings("UnresolvedMixinReference")
@Mixin(value = WheelWidget.class, remap = false)
public abstract class WheelWidgetMixin implements IWheelWidgetExtension {
    @Mutable
    @Shadow
    @Final
    private float textScale;

    @Override
    public void anvilcraft$setTextScale(float scale) {
        this.textScale *= scale;
    }
}
