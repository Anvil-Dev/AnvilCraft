package dev.dubhe.anvilcraft.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.dubhe.anvilcraft.inventory.PocketInventory;
import dev.dubhe.anvilcraft.inventory.PocketLayout;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.RecipeBookMenu;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(RecipeBookComponent.class)
abstract class PocketRecipeBookMixin {
    @Shadow
    protected Minecraft minecraft;
    @Shadow
    @Final
    protected RecipeBookMenu menu;

    @Accessor("xOffset")
    public abstract int anvilcraft$getHorizontalOffset();

    // 配方书展开时 GUI 会右移让位，右侧口袋面板可能被推出屏幕。
    // 这里按配方书与两侧面板各自所需的最小宽度抬高窄屏阈值，让界面在空间不足时改用配方书覆盖 GUI 的原版窄屏表现。
    @ModifyConstant(method = "init", constant = @Constant(intValue = 379))
    private int anvilcraft$allowRoomForPockets(int original) {
        if (!(this.menu instanceof InventoryMenu) || this.minecraft == null || this.minecraft.player == null) {
            return original;
        }
        int imageWidth = this.minecraft.gui.screen() instanceof AbstractContainerScreen<?> screen
            ? screen.getImageWidth() : 176;
        int minWidth = PocketLayout.recipeBookMinWidth(
            PocketInventory.capacity(this.minecraft.player),
            imageWidth
        );
        return Math.max(original, minWidth);
    }

    @ModifyConstant(method = "initVisuals", constant = @Constant(intValue = 86))
    private int anvilcraft$makeRoomForPockets(int original) {
        if (!(this.menu instanceof InventoryMenu) || this.minecraft.player == null) {
            return original;
        }
        int capacity = PocketInventory.capacity(this.minecraft.player);
        return original + (capacity == 0 ? 0 : PocketLayout.of(capacity, 0, 0, 0).width() + 2);
    }

    @ModifyReturnValue(method = "isOffsetNextToMainGUI", at = @At("RETURN"))
    private boolean anvilcraft$recognizePocketOffset(boolean original) {
        return original || this.menu instanceof InventoryMenu && this.anvilcraft$getHorizontalOffset() > 86;
    }
}
