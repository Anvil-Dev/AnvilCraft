package dev.dubhe.anvilcraft.client.gui.screen;

import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.api.item.IMultipleMaterial;
import dev.dubhe.anvilcraft.constant.Constant;
import dev.dubhe.anvilcraft.constant.SharedTextures;
import dev.dubhe.anvilcraft.inventory.EmberSmithingMenu;
import dev.dubhe.anvilcraft.item.template.mto.BaseMultipleToOneTemplateItem;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.CyclingSlotBackground;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class EmberSmithingScreen extends AdjacentSmithingScreen<EmberSmithingMenu> {
    private static final Identifier BACKGROUND = SharedTextures.bg("crafting", "ember_smithing_table");

    // 空槽位纹理 - 模板
    private static final Identifier EMPTY_SLOT_TWO_TO_ONE_SMITHING_TEMPLATE = AnvilCraft.of(
        "item/empty_slot_two_to_one_smithing_template"
    );
    private static final Identifier EMPTY_SLOT_FOUR_TO_ONE_SMITHING_TEMPLATE = AnvilCraft.of(
        "item/empty_slot_four_to_one_smithing_template"
    );
    private static final Identifier EMPTY_SLOT_EIGHT_TO_ONE_SMITHING_TEMPLATE = AnvilCraft.of(
        "item/empty_slot_eight_to_one_smithing_template"
    );

    // tooltips
    private static final Component MISSING_TEMPLATE_TOOLTIP = Component.translatable(
        "screen.anvilcraft.ember_smithing.tooltip.missing_template"
    );
    private static final Component ERROR_TOOLTIP = Component.translatable("container.upgrade.error_tooltip");

    public static final List<Identifier> EMPTY_SLOT_SMITHING_TEMPLATES = List.of(
        EmberSmithingScreen.EMPTY_SLOT_TWO_TO_ONE_SMITHING_TEMPLATE,
        EmberSmithingScreen.EMPTY_SLOT_FOUR_TO_ONE_SMITHING_TEMPLATE,
        EmberSmithingScreen.EMPTY_SLOT_EIGHT_TO_ONE_SMITHING_TEMPLATE
    );

    private final CyclingSlotBackground templateIcon = new CyclingSlotBackground(0);
    private final CyclingSlotBackground materialIcon = new CyclingSlotBackground(1);
    private final List<CyclingSlotBackground> inputIcons = List.of(
        new CyclingSlotBackground(2),
        new CyclingSlotBackground(3),
        new CyclingSlotBackground(4),
        new CyclingSlotBackground(5),
        new CyclingSlotBackground(6),
        new CyclingSlotBackground(7),
        new CyclingSlotBackground(8),
        new CyclingSlotBackground(9)
    );

    /// 余烬锻造台 GUI
    ///
    /// @param menu      菜单
    /// @param inventory 背包
    /// @param title     标题
    public EmberSmithingScreen(EmberSmithingMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, EmberSmithingScreen.BACKGROUND);
    }

    @Override
    protected void updateSlotWidgets() {
        List<SlotWidget> widgets = new ArrayList<>();
        for (Slot slot : this.menu.slots) {
            widgets.add(new SlotWidget(
                slot,
                this.minecraft,
                this.getImageWidth(),
                this.leftPos,
                this.topPos,
                SlotWidget.defaultTooltipWithCustomEmpty(this.minecraft, this::createEmptySlotTooltip)
            ));
        }
        this.setSlotWidgets(widgets);
    }

    private @Nullable Tooltip createEmptySlotTooltip(Slot slot) {
        ItemStack template = this.menu.getSlot(0).getItem();
        if (template.isEmpty()) {
            return slot.index == 0 ? Tooltip.create(EmberSmithingScreen.MISSING_TEMPLATE_TOOLTIP) : null;
        }
        if (template.getItem() instanceof BaseMultipleToOneTemplateItem templateItem) {
            if (slot.index == 1) {
                return Tooltip.create(templateItem.getMaterialTooltip());
            }
            ItemStack material = this.menu.getSlot(1).getItem();
            if (
                slot.index >= 2 && slot.index <= 9
                && material.getItem() instanceof IMultipleMaterial materialItem
                && this.isSlotEnabled(slot.index)
            ) {
                return Tooltip.create(materialItem.getInputTooltip(
                    this.menu.getSlot(0).getItem(), this.menu.getInputStacks()
                ));
            }
        }
        return null;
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
    public void containerTick() {
        super.containerTick();
        Optional<BaseMultipleToOneTemplateItem> templateOp = this.getTemplateItem();
        if (templateOp.isPresent()) {
            Optional<ItemStack> materialOp = this.getMaterialItem();
            this.materialIcon.tick(templateOp.get().getEmptySlotTextures());
            if (materialOp.isPresent() && materialOp.get().getItem() instanceof IMultipleMaterial material) {
                this.inputIcons.forEach(icon -> icon.tick(material.getEmptySlotTextures(
                    this.menu.getSlot(0).getItem(), icon.slotIndex - 2, this.menu.getInputStacks()
                )));
            } else {
                this.inputIcons.forEach(icon -> icon.tick(List.of()));
            }
        } else {
            this.templateIcon.tick(EmberSmithingScreen.EMPTY_SLOT_SMITHING_TEMPLATES);
            this.materialIcon.tick(List.of());
            this.inputIcons.forEach(icon -> icon.tick(List.of()));
        }
    }

    private Optional<BaseMultipleToOneTemplateItem> getTemplateItem() {
        ItemStack itemStack = this.menu.getSlot(0).getItem();
        if (!itemStack.isEmpty() && itemStack.getItem() instanceof BaseMultipleToOneTemplateItem template) {
            return Optional.of(template);
        }
        return Optional.empty();
    }

    private Optional<ItemStack> getMaterialItem() {
        ItemStack itemStack = this.menu.getSlot(1).getItem();
        if (!itemStack.isEmpty()) {
            return Optional.of(itemStack);
        }
        return Optional.empty();
    }

    @Override
    public void extractContents(GuiGraphicsExtractor graphics) {
        super.extractContents(graphics);
        this.extractErrorTooltip(graphics);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        this.templateIcon.extractRenderState(this.menu, graphics, this.leftPos, this.topPos);
        this.materialIcon.extractRenderState(this.menu, graphics, this.leftPos, this.topPos);
        this.inputIcons.forEach(icon -> icon.extractRenderState(this.menu, graphics, this.leftPos, this.topPos));

        for (int i = 2; i < 10; i++) {
            if (this.isSlotEnabled(i)) continue;
            Slot slot = this.menu.getSlot(i);
            graphics.blit(
                GuiPipeline.TEXTURED,
                SharedTextures.DISABLED_SLOT,
                this.leftPos + slot.x,
                this.topPos + slot.y,
                0,
                0,
                16,
                16,
                16,
                16
            );
        }
    }

    protected boolean isSlotEnabled(int slot) {
        return slot >= 2 && slot < 10 && slot - 2 < this.menu.getInputSize();
    }

    @Override
    protected void extractErrorIcon(GuiGraphicsExtractor graphics, int xo, int yo) {
        if (this.menu.canCreateResult()) return;
        graphics.blit(GuiPipeline.TEXTURED, SharedTextures.ERROR_SPRITE, xo + 123, yo + 48, 0, 0, 16, 16, 16, 16);
    }

    private void extractErrorTooltip(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        if (!this.menu.canCreateResult() && this.isHovering(123, 48, 16, 16, mouseX, mouseY)) {
            graphics.setTooltipForNextFrame(
                this.font,
                this.font.split(EmberSmithingScreen.ERROR_TOOLTIP, 115),
                mouseX,
                mouseY
            );
        }
    }
}
