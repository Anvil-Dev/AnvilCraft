package dev.dubhe.anvilcraft.client.gui.screen;

import dev.dubhe.anvilcraft.api.itemhandler.SlotItemHandlerWithFilter;
import dev.dubhe.anvilcraft.client.gui.component.EnableFilterButton;
import dev.dubhe.anvilcraft.client.gui.component.ItemCollectorButton;
import dev.dubhe.anvilcraft.client.gui.component.TextWidget;
import dev.dubhe.anvilcraft.constant.Constant;
import dev.dubhe.anvilcraft.constant.SharedTextures;
import dev.dubhe.anvilcraft.init.item.ModItems;
import dev.dubhe.anvilcraft.inventory.ItemCollectorMenu;
import dev.dubhe.anvilcraft.item.utility.FilterItem;
import dev.dubhe.anvilcraft.network.SlotDisableChangePacket;
import dev.dubhe.anvilcraft.network.SlotFilterChangePacket;
import dev.dubhe.anvilcraft.network.SlotFilterMaxStackSizeChangePacket;
import lombok.Getter;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;

public class ItemCollectorScreen extends NumberInputScreen<ItemCollectorMenu> implements IFilterScreen<ItemCollectorMenu> {
    private static final Identifier BACKGROUND = SharedTextures.bg("machine", "item_collector");
    BiFunction<Integer, Integer, EnableFilterButton> enableFilterButtonSupplier = this.getEnableFilterButtonSupplier(75, 54);

    @Getter
    private EnableFilterButton enableFilterButton = null;

    private final ItemCollectorMenu menu;

    /// 物品收集器 Screen
    public ItemCollectorScreen(ItemCollectorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.menu = menu;
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        graphics.text(this.font, this.title, this.titleLabelX, this.titleLabelY, 0xFF404040, false);
    }

    @Override
    protected void init() {
        super.init();
        this.titleLabelY = Constant.SCREEN_TITLE_Y;
        this.enableFilterButton = this.enableFilterButtonSupplier.apply(this.leftPos, this.topPos);
        this.addRenderableWidget(this.enableFilterButton);
        // range
        var range = this.addNumber(
            this.leftPos + 57, this.topPos + 24, this.menu.getBlockEntity().getRangeRadius()
        );
        // cooldown
        var cooldown = this.addNumber(
            this.leftPos + 57, this.topPos + 38, this.menu.getBlockEntity().getCooldown()
        );
        // power cost
        this.addRenderableWidget(new TextWidget(
            this.leftPos + 43,
            this.topPos + 51,
            20,
            8,
            this.minecraft.font,
            () -> Component.literal(Integer.toString(this.menu.getBlockEntity().getInputPower()))
        ));
        // range - +
        this.addRenderableWidget(new ItemCollectorButton(
            this.leftPos + 43,
            this.topPos + 23,
            "minus",
            _ -> range.accept(-1)
        ));
        this.addRenderableWidget(new ItemCollectorButton(
            this.leftPos + 81,
            this.topPos + 23,
            "add",
            _ -> range.accept(1)
        ));
        // cooldown - +
        this.addRenderableWidget(new ItemCollectorButton(
            this.leftPos + 43,
            this.topPos + 37,
            "minus",
            _ -> cooldown.accept(-1)
        ));
        this.addRenderableWidget(new ItemCollectorButton(
            this.leftPos + 81,
            this.topPos + 37,
            "add",
            _ -> cooldown.accept(1)
        ));
    }

    @Override
    protected void updateSlotWidgets() {
        List<SlotWidget> widgets = new ArrayList<>();
        for (Slot slot : this.menu.slots) {
            widgets.add(this.createFilterSlotWidget(slot, this.minecraft, this.getImageWidth(), this.leftPos, this.topPos));
        }
        this.setSlotWidgets(widgets);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        graphics.blit(
            GuiPipeline.TEXTURED,
            ItemCollectorScreen.BACKGROUND,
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
    public ItemCollectorMenu getFilterMenu() {
        return this.menu;
    }

    @Override
    public void flush() {
        this.enableFilterButton.flush();
    }

    @Override
    protected void slotClicked(@Nullable SlotWidget slotWidget, int slotId, int buttonNum, ContainerInput containerInput) {
        if (ScreenEditing.isReadOnly()) return;
        Slot slot = slotWidget == null ? null : slotWidget.slot();
        if (slot instanceof SlotItemHandlerWithFilter) {
            int realSlotId = slot.getContainerSlot();
            ItemStack carriedItem = this.menu.getCarried().copy();
            boolean slotEmpty = slot.getItem().isEmpty();
            ItemStack incoming = this.getIncomingStack(this.minecraft.player, containerInput, buttonNum, carriedItem);
            boolean replacing = (containerInput == ContainerInput.PICKUP || containerInput == ContainerInput.SWAP) && !slotEmpty
                && !incoming.isEmpty() && !ItemStack.isSameItemSameComponents(slot.getItem(), incoming);
            if (!incoming.isEmpty() && this.menu.isFilterEnabled() && (slotEmpty || replacing)) {
                final ItemStack filter = this.menu.getFilter(realSlotId);
                if (this.menu.isSlotDisabled(realSlotId)) {
                    ClientPacketDistributor.sendToServer(new SlotDisableChangePacket(realSlotId, false));
                    this.menu.setSlotDisabled(realSlotId, false);
                }
                ClientPacketDistributor.sendToServer(new SlotFilterChangePacket(realSlotId, incoming));
                this.menu.setFilter(realSlotId, incoming);
                if (incoming.is(ModItems.FILTER) && (filter.isEmpty() || !FilterItem.filter(filter, incoming))) return;
                if (slotEmpty && containerInput == ContainerInput.PICKUP) slot.set(carriedItem);
            } else if (slotEmpty && this.minecraft.hasShiftDown()) {
                ClientPacketDistributor.sendToServer(new SlotDisableChangePacket(
                    realSlotId,
                    carriedItem.isEmpty() && !this.menu.isSlotDisabled(realSlotId)
                ));
            }
        }
        super.slotClicked(slotWidget, slotId, buttonNum, containerInput);
    }

    @Override
    public int getOffsetX() {
        return (this.width - this.getImageWidth()) / 2;
    }

    @Override
    public int getOffsetY() {
        return (this.height - this.getImageHeight()) / 2;
    }

    @Override
    protected boolean scrollOutsideNumbers(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (ScreenEditing.isReadOnly()) return super.scrollOutsideNumbers(mouseX, mouseY, scrollX, scrollY);
        Slot slot = this.getRawHoveredSlot();
        if (slot instanceof SlotItemHandlerWithFilter filterSlot && filterSlot.isFilter() && scrollY != 0) {
            int slotIndex = slot.getContainerSlot();
            int currentLimit = this.getSlotLimit(slotIndex);
            int scrollSpeed = this.minecraft.hasShiftDown() ? 5 : 1;
            int newLimit = currentLimit + (scrollY > 0 ? scrollSpeed : -scrollSpeed);
            newLimit = Math.clamp(newLimit, 1, 64);

            if (newLimit != currentLimit) {
                this.setSlotLimit(slotIndex, newLimit);
                ClientPacketDistributor.sendToServer(new SlotFilterMaxStackSizeChangePacket(slotIndex, newLimit));
                return true;
            }
        }
        return super.scrollOutsideNumbers(mouseX, mouseY, scrollX, scrollY);
    }
}
