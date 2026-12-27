package dev.dubhe.anvilcraft.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.dubhe.anvilcraft.inventory.PocketInventory;
import dev.dubhe.anvilcraft.inventory.PocketLayout;
import dev.dubhe.anvilcraft.inventory.PocketSlot;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.RecipeBookMenu;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(AbstractRecipeBookScreen.class)
abstract class PocketRecipeScreenMixin<T extends RecipeBookMenu> extends AbstractContainerScreen<T> {
    protected PocketRecipeScreenMixin(T menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Inject(method = "init", at = @At("HEAD"))
    private void anvilcraft$preparePocketSlots(CallbackInfo ci) {
        if (!((Object) this instanceof InventoryScreen) || this.menu == null) {
            return;
        }
        for (Slot slot : this.menu.slots) {
            if (slot instanceof PocketSlot pocket) {
                pocket.updatePosition();
            }
        }
    }

    // 原版按整组控件计算点击范围，隐藏的口袋槽会让范围覆盖配方书按钮。
    @ModifyArg(
        method = "updateSlotWidgets",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/inventory/AbstractRecipeBookScreen;setSlotWidgets(Ljava/util/List;)V"
        )
    )
    private List<SlotWidget> anvilcraft$excludeHiddenPockets(List<SlotWidget> widgets) {
        if ((Object) this instanceof InventoryScreen) {
            widgets.removeIf(widget -> widget.slot() instanceof PocketSlot pocket && !pocket.isActive());
        }
        return widgets;
    }

    /**
     * 口袋面板位于 GUI 左右两侧，原版界外判定不认识它们；台阶面板还要按收窄后的轮廓判断。
     * 此外口袋会把配方书整体左移，原版按 {@code leftPos - 147} 划定的保护区不再覆盖书页实际位置，
     * 书页左侧空白会被判为界外点击并丢出光标上的物品，这里一并按书页真实原点补充保护。
     */
    @ModifyReturnValue(method = "hasClickedOutside", at = @At("RETURN"))
    private boolean anvilcraft$includePockets(boolean original, double mouseX, double mouseY) {
        if (!original || !((Object) this instanceof InventoryScreen)) {
            return original;
        }
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || PocketInventory.capacity(client.player) <= 0) {
            return original;
        }
        double localX = mouseX - this.leftPos;
        double localY = mouseY - this.topPos;
        if (PocketLayout.containsPocket(
            PocketInventory.capacity(client.player),
            this.getImageWidth(),
            PocketSlot.SCREEN_PANEL_TOP,
            localX,
            localY
        )) {
            return false;
        }
        PocketRecipeBookAccessor book = (PocketRecipeBookAccessor) ((PocketRecipeScreenAccessor) this)
            .anvilcraft$getRecipeBookComponent();
        int bookX = (this.width - RecipeBookComponent.IMAGE_WIDTH) / 2 - book.anvilcraft$getHorizontalOffset();
        int bookY = (this.height - RecipeBookComponent.IMAGE_HEIGHT) / 2;
        if (mouseX >= bookX && mouseX < bookX + RecipeBookComponent.IMAGE_WIDTH
            && mouseY >= bookY && mouseY < bookY + RecipeBookComponent.IMAGE_HEIGHT) {
            return false;
        }
        return original;
    }
}
