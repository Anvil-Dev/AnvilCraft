package dev.dubhe.anvilcraft.client.gui.screen;

import com.mojang.blaze3d.platform.InputConstants;
import dev.anvilcraft.lib.v2.rendering.gui.GuiRenderExtras;
import dev.dubhe.anvilcraft.constant.Constant;
import dev.dubhe.anvilcraft.constant.SharedTextures;
import dev.dubhe.anvilcraft.inventory.JewelCraftingMenu;
import dev.dubhe.anvilcraft.inventory.component.jewel.JewelInputSlot;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3x2fStack;

import java.util.ArrayList;
import java.util.List;

public class JewelCraftingScreen extends AbstractContainerScreen<JewelCraftingMenu> {
    private static final Identifier BACKGROUND = SharedTextures.bg("crafting", "jewelcrafting_table");

    public JewelCraftingScreen(JewelCraftingMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
    }

    @Override
    protected void updateSlotWidgets() {
        SlotWidget.TooltipProvider tooltipProvider = SlotWidget.defaultTooltipWithCustomEmpty(
            this.minecraft,
            slot -> {
                if (this.menu.getCarried().isEmpty() && slot instanceof JewelInputSlot inputSlot) {
                    List<ItemStack> ingredientItems = inputSlot.getIngredientItems();
                    if (ingredientItems != null && !ingredientItems.isEmpty()) {
                        int index = (int) ((System.currentTimeMillis() / 1000) % ingredientItems.size());
                        ItemStack stack = ingredientItems.get(index);
                        return Tooltip.createForItem(Screen.getTooltipFromItem(this.minecraft, stack), stack);
                    }
                }
                return null;
            }
        );
        List<SlotWidget> widgets = new ArrayList<>();
        for (Slot slot : this.menu.slots) {
            widgets.add(new SlotWidget(slot, this.minecraft, this.imageWidth, this.leftPos, this.topPos, tooltipProvider) {
                @Override
                protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
                    if (
                        this.slot().isActive()
                        && this.slot() instanceof JewelInputSlot inputSlot
                        && !this.slot().getItem().isEmpty()
                        && this.slot().getItem().getCount() < inputSlot.getHintCount()
                    ) {
                        ItemStack itemstack = this.slot().getItem();
                        int itemX = this.getX() + 1;
                        int itemY = this.getY() + 1;
                        this.extractSlotHighlight(graphics, SlotWidget.SLOT_HIGHLIGHT_BACK_SPRITE);
                        int seed = this.slot().x + this.slot().y * JewelCraftingScreen.this.imageWidth;
                        if (this.slot().isFake()) {
                            graphics.fakeItem(itemstack, itemX, itemY, seed);
                        } else {
                            graphics.item(itemstack, itemX, itemY, seed);
                        }
                        graphics.pose().pushMatrix();
                        String s = String.valueOf(itemstack.getCount());
                        graphics.pose().translate(0.0F, 0.0F);
                        graphics.text(
                            JewelCraftingScreen.this.font,
                            s,
                            itemX + 19 - 2 - JewelCraftingScreen.this.font.width(s),
                            itemY + 6 + 3,
                            0xFFFF5555,
                            true
                        );
                        graphics.pose().popMatrix();
                        this.extractSlotHighlight(graphics, SlotWidget.SLOT_HIGHLIGHT_FRONT_SPRITE);
                        return;
                    }
                    super.extractWidgetRenderState(graphics);
                }
            });
        }
        this.setSlotWidgets(widgets);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        graphics.text(this.font, this.title, this.titleLabelX, this.titleLabelY, 0xFF404040, false);
    }

    @Override
    protected void init() {
        super.init();
        this.titleLabelX = (this.getImageWidth() - this.font.width(this.title)) / 2;
        this.titleLabelY = Constant.SCREEN_TITLE_Y;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        graphics.blit(
            GuiPipeline.TEXTURED,
            JewelCraftingScreen.BACKGROUND,
            this.leftPos,
            this.topPos,
            0,
            0,
            this.getImageWidth(),
            this.getImageHeight(),
            256,
            256
        );
    }

    @Override
    public void extractContents(GuiGraphicsExtractor graphics) {
        super.extractContents(graphics);
        this.extractHintItemSlot(graphics);
    }

    private void extractHintItemSlot(GuiGraphicsExtractor graphics) {
        Matrix3x2fStack pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(this.leftPos, this.topPos);
        for (int i = JewelCraftingMenu.CRAFT_SLOT_START; i <= JewelCraftingMenu.CRAFT_SLOT_END; i++) {
            Slot slot = this.menu.getSlot(i);
            if (!slot.hasItem() && slot instanceof JewelInputSlot inputSlot) {
                int count = inputSlot.getHintCount();
                List<ItemStack> ingredientItems = inputSlot.getIngredientItems();
                if (ingredientItems != null) {
                    int index = (int) ((System.currentTimeMillis() / 1000) % ingredientItems.size());
                    ItemStack stack = ingredientItems.get(index);
                    GuiRenderExtras.itemWithTransparency(graphics, stack, slot.x, slot.y, 0.52F);
                    graphics.itemDecorations(this.font, stack.copyWithCount(count), slot.x, slot.y);
                }
            }
        }
        pose.popMatrix();
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == InputConstants.KEY_SPACE) {
            // 处理空格键快速填充配方逻辑
            this.menu.autoFill();
            return true;
        }
        return super.keyPressed(event);
    }
}
