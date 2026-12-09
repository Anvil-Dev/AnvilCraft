package dev.dubhe.anvilcraft.client.gui.screen;

import dev.dubhe.anvilcraft.api.itemhandler.SlotItemHandlerWithFilter;
import dev.dubhe.anvilcraft.block.entity.BaseChuteBlockEntity;
import dev.dubhe.anvilcraft.client.gui.component.EnableFilterButton;
import dev.dubhe.anvilcraft.constant.SharedTextures;
import dev.dubhe.anvilcraft.init.item.ModItems;
import dev.dubhe.anvilcraft.inventory.BaseChuteMenu;
import dev.dubhe.anvilcraft.item.utility.FilterItem;
import dev.dubhe.anvilcraft.network.SlotDisableChangePacket;
import dev.dubhe.anvilcraft.network.SlotFilterChangePacket;
import dev.dubhe.anvilcraft.network.SlotFilterMaxStackSizeChangePacket;
import lombok.Getter;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.core.Direction;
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

/// 溜槽屏幕基类
public abstract class BaseChuteScreen<T extends BaseChuteBlockEntity, M extends BaseChuteMenu<T>> extends BaseMachineScreen<M>
    implements IFilterScreen<M> {
    private static final Identifier BACKGROUND = SharedTextures.bg("machine", "chute");

    BiFunction<Integer, Integer, EnableFilterButton> enableFilterButtonSupplier = this.getEnableFilterButtonSupplier(134, 36);

    @Getter
    private EnableFilterButton enableFilterButton = null;

    private final M menu;

    public BaseChuteScreen(M menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.menu = menu;
    }

    @Override
    protected void init() {
        super.init();
        this.enableFilterButton = this.enableFilterButtonSupplier.apply(this.leftPos, this.topPos);
        for (Direction value : Direction.values()) {
            if (this.shouldSkipDirection(value)) {
                this.getDirectionButton().skip(value);
            }
        }
        this.addRenderableWidget(this.enableFilterButton);
    }

    @Override
    protected void updateSlotWidgets() {
        List<SlotWidget> widgets = new ArrayList<>();
        for (Slot slot : this.menu.slots) {
            widgets.add(this.createFilterSlotWidget(slot, this.minecraft, this.getImageWidth(), this.leftPos, this.topPos));
        }
        this.setSlotWidgets(widgets);
    }

    abstract boolean shouldSkipDirection(Direction direction);

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        graphics.blit(
            GuiPipeline.TEXTURED,
            BaseChuteScreen.BACKGROUND,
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
    public M getFilterMenu() {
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
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (ScreenEditing.isReadOnly()) return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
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
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }
}
