package dev.dubhe.anvilcraft.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.dubhe.anvilcraft.inventory.PocketLayout;
import dev.dubhe.anvilcraft.inventory.PocketSlot;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen$SlotWrapper")
abstract class CreativePocketSlotMixin extends Slot {
    @Shadow
    @Final
    private Slot target;

    protected CreativePocketSlotMixin(Container container, int slot, int x, int y, Slot.Section section) {
        super(container, slot, x, y, section);
    }

    @ModifyReturnValue(method = "isActive", at = @At("RETURN"))
    private boolean anvilcraft$positionPockets(boolean active) {
        if (this.target instanceof PocketSlot pocket) {
            pocket.updatePosition();
            this.x = pocket.x < 0 ? pocket.x : pocket.x + PocketLayout.CREATIVE_X_SHIFT;
            this.y = pocket.y + PocketLayout.CREATIVE_Y_SHIFT;
        }
        return active;
    }
}
