package dev.dubhe.anvilcraft.mixin;

import dev.anvilcraft.lib.v2.wheel.api.WheelFocusSelection;
import dev.dubhe.anvilcraft.api.injection.wheel.IWheelScreenExtension;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "dev.anvilcraft.lib.v2.wheel.client.gui.screen.WheelHints", remap = false)
abstract class WheelHintsMixin {
    @Shadow
    @Final
    private static Component SCROLL;

    @Shadow
    @Final
    private static Component POINTER;

    @Inject(
        method = "message(ZZLdev/anvilcraft/lib/v2/wheel/api/WheelFocusSelection;I)Lnet/minecraft/network/chat/Component;",
        at = @At("HEAD"),
        cancellable = true
    )
    private static void anvilcraft$showChoiceHint(
        boolean paged, boolean focused, @Nullable WheelFocusSelection directions, int entryIndex, CallbackInfoReturnable<Component> cir
    ) {
        if (Minecraft.getInstance().gui.screen() instanceof IWheelScreenExtension wheel && !wheel.anvilcraft$supportsFocus()) {
            cir.setReturnValue(Component.translatable(
                paged ? "screen.anvillib_wheel.hint.pages" : "screen.anvillib_wheel.hint.choose", SCROLL, POINTER
            ));
        }
    }
}
