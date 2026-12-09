package dev.dubhe.anvilcraft.mixin;

import dev.dubhe.anvilcraft.client.gui.screen.AnvilHammerSlotOverlay;
import dev.dubhe.anvilcraft.inventory.HammerOpenedAnvilMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerScreen.class)
abstract class AbstractContainerScreenMixin<T extends AbstractContainerMenu> {
    @Shadow
    @Final
    protected T menu;
    @Shadow
    protected int leftPos;
    @Shadow
    protected int topPos;

    @Inject(method = "extractSlots", at = @At("TAIL"))
    private void anvilcraft$renderHammerOpenedAnvilSlot(GuiGraphicsExtractor guiGraphics, CallbackInfo ci) {
        if (this.menu instanceof HammerOpenedAnvilMenu hammerOpenedAnvilMenu
            && hammerOpenedAnvilMenu.anvilcraft$isOpenedByHammer()) {
            guiGraphics.pose().pushMatrix();
            guiGraphics.pose().translate(this.leftPos, this.topPos);
            for (Slot slot : this.menu.slots) {
                if (slot.isActive()) {
                    AnvilHammerSlotOverlay.render(guiGraphics, hammerOpenedAnvilMenu, slot);
                }
            }
            guiGraphics.pose().popMatrix();
        }
    }
}
