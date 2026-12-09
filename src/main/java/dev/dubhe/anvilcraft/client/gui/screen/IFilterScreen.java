package dev.dubhe.anvilcraft.client.gui.screen;

import dev.anvilcraft.lib.v2.rendering.gui.GuiRenderExtras;
import dev.dubhe.anvilcraft.api.itemhandler.SlotItemHandlerWithFilter;
import dev.dubhe.anvilcraft.client.gui.component.EnableFilterButton;
import dev.dubhe.anvilcraft.constant.SharedTextures;
import dev.dubhe.anvilcraft.inventory.IFilterMenu;
import dev.dubhe.anvilcraft.network.MachineEnableFilterPacket;
import dev.dubhe.anvilcraft.network.SlotDisableChangePacket;
import dev.dubhe.anvilcraft.network.SlotFilterChangePacket;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.BiFunction;

/// 有过滤的 GUI
public interface IFilterScreen<T extends AbstractContainerMenu & IFilterMenu> extends IGhostIngredientScreen {
    Component SCROLL_WHEEL_TO_CHANGE_STACK_LIMIT_TOOLTIP = Component.translatable(
        "screen.anvilcraft.filter.scroll_wheel_to_change_stack_limit")
            .withStyle(ChatFormatting.ITALIC, ChatFormatting.GRAY);
    Component SHIFT_TO_SCROLL_FASTER_TOOLTIP = Component.translatable("screen.anvilcraft.filter.shift_to_scroll_faster")
            .withStyle(ChatFormatting.ITALIC, ChatFormatting.GRAY);

    T getFilterMenu();

    /// 获取是否开启过滤
    ///
    /// @return 是否开启过滤
    default boolean isFilterEnabled() {
        return this.getFilterMenu().isFilterEnabled();
    }

    /// 设置是否开启过滤
    ///
    /// @param enable 是否开启过滤
    default void setFilterEnabled(boolean enable) {
        this.getFilterMenu().setFilterEnabled(enable);
    }

    /// 设置指定槽位是否禁用
    ///
    /// @param slot    槽位
    /// @param disable 是否禁用
    default void setSlotDisabled(int slot, boolean disable) {
        this.getFilterMenu().setSlotDisabled(slot, disable);
    }

    /// 获取指定槽位是否禁用
    ///
    /// @param slot 槽位
    default boolean isSlotDisabled(int slot) {
        return this.getFilterMenu().isSlotDisabled(slot);
    }

    /// 设置指定槽位的过滤
    ///
    /// @param slot   槽位
    /// @param filter 过滤
    @SuppressWarnings("UnusedReturnValue")
    default boolean setFilter(int slot, ItemStack filter) {
        return this.getFilterMenu().setFilter(slot, filter);
    }

    /// 获取指定槽位的过滤
    ///
    /// @param slot 槽位
    default ItemStack getFilter(int slot) {
        return this.getFilterMenu().getFilter(slot);
    }

    /// 获取指定槽位的物品上限
    ///
    /// @param slot 槽位
    default int getSlotLimit(int slot) {
        return this.getFilterMenu().getSlotLimit(slot);
    }

    /// 设置指定槽位的物品上限
    ///
    /// @param slot  槽位
    /// @param limit 物品上限
    default void setSlotLimit(int slot, int limit) {
        this.getFilterMenu().setSlotLimit(slot, limit);
    }

    /// 刷新
    default void flush() {
    }

    /// 获取一个生成启用过滤按钮的生成器
    ///
    /// @param x 按钮 X 坐标
    /// @param y 按钮 Y 坐标
    /// @return 生成启用过滤按钮的生成器
    default BiFunction<Integer, Integer, EnableFilterButton> getEnableFilterButtonSupplier(int x, int y) {
        return (i, j) -> new EnableFilterButton(
            i + x,
            j + y,
            button -> {
                if (ScreenEditing.isReadOnly()) return;
                if (button instanceof EnableFilterButton enableFilterButton) {
                    MachineEnableFilterPacket packet = new MachineEnableFilterPacket(enableFilterButton.next());
                    ClientPacketDistributor.sendToServer(packet);
                }
            },
            this::isFilterEnabled);
    }

    /// 创建用于过滤槽位的 {@link SlotWidget}
    default SlotWidget createFilterSlotWidget(Slot slot, Minecraft minecraft, int containerWidth, int leftPos, int topPos) {
        return new SlotWidget(slot, minecraft, containerWidth, leftPos, topPos, this.createFilterTooltipProvider(minecraft)) {
            @Override
            protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
                super.extractWidgetRenderState(graphics);
                if (this.slot().isActive()) {
                    IFilterScreen.this.extractSlot(graphics, this.slot(), this.getX() + 1, this.getY() + 1);
                }
            }
        };
    }

    /// 创建过滤槽位提示提供器
    default SlotWidget.TooltipProvider createFilterTooltipProvider(Minecraft minecraft) {
        return new SlotWidget.TooltipProvider() {
            @Override
            public Tooltip forFilledSlot(Slot slot, ItemStack contents) {
                List<Component> lines = new ArrayList<>(Screen.getTooltipFromItem(minecraft, contents));
                if (
                    slot instanceof SlotItemHandlerWithFilter filterSlot
                    && filterSlot.isFilter()
                ) {
                    lines.add(IFilterScreen.SCROLL_WHEEL_TO_CHANGE_STACK_LIMIT_TOOLTIP);
                    lines.add(IFilterScreen.SHIFT_TO_SCROLL_FASTER_TOOLTIP);
                }
                return Tooltip.createForItem(lines, contents);
            }

            @Override
            public @Nullable Tooltip forEmptySlot(Slot slot) {
                if (!(slot instanceof SlotItemHandlerWithFilter filterSlot) || !filterSlot.isFilter()) {
                    return null;
                }
                int slotIndex = filterSlot.getContainerSlot();
                if (IFilterScreen.this.isFilterEnabled() && IFilterScreen.this.isSlotDisabled(slotIndex)) {
                    return Tooltip.create(Component.translatable("screen.anvilcraft.slot.disable.tooltip"));
                }
                if (!IFilterScreen.this.getFilterMenu().getCarried().isEmpty()) {
                    return null;
                }
                ItemStack filter = IFilterScreen.this.getHoveredFilterItem(slot);
                if (filter.isEmpty()) {
                    return null;
                }
                List<Component> lines = new ArrayList<>(Screen.getTooltipFromItem(minecraft, filter));
                lines.add(IFilterScreen.SCROLL_WHEEL_TO_CHANGE_STACK_LIMIT_TOOLTIP);
                lines.add(IFilterScreen.SHIFT_TO_SCROLL_FASTER_TOOLTIP);
                return Tooltip.createForItem(lines, filter);
            }
        };
    }

    /// 渲染槽位（屏幕坐标）
    ///
    /// @param graphics 画布
    /// @param slot     槽位
    /// @param x        槽位内容左上角屏幕 X 坐标
    /// @param y        槽位内容左上角屏幕 Y 坐标
    default void extractSlot(GuiGraphicsExtractor graphics, Slot slot, int x, int y) {
        if (!(slot instanceof SlotItemHandlerWithFilter crafterSlot)) return;
        if (!crafterSlot.isFilter()) return;
        if (this.isSlotDisabled(slot.getContainerSlot())) {
            this.extractDisabledSlot(graphics, x, y);
            return;
        }
        ItemStack filter = this.getFilter(slot.getContainerSlot());
        if (!slot.hasItem() && !filter.isEmpty()) {
            this.extractFilterItem(graphics, filter, x, y);
        }
        this.renderSlotLimit(graphics, slot, x, y);
    }

    /// 渲染禁用的槽位
    ///
    /// @param graphics 画布
    /// @param x        槽位内容左上角屏幕 X 坐标
    /// @param y        槽位内容左上角屏幕 Y 坐标
    default void extractDisabledSlot(GuiGraphicsExtractor graphics, int x, int y) {
        graphics.blit(
            GuiPipeline.TEXTURED,
            SharedTextures.DISABLED_SLOT,
            x,
            y,
            0,
            0,
            16,
            16,
            16,
            16
        );
    }

    /// 渲染过滤物品
    ///
    /// @param graphics 画布
    /// @param stack    物品堆叠
    /// @param x        槽位内容左上角屏幕 X 坐标
    /// @param y        槽位内容左上角屏幕 Y 坐标
    default void extractFilterItem(GuiGraphicsExtractor graphics, ItemStack stack, int x, int y) {
        GuiRenderExtras.itemWithTransparency(graphics, stack, x, y, 0.52F);
        graphics.fill(x, y, x + 16, y + 16, 0x60Ffaaaa);
    }

    default void renderSlotLimit(GuiGraphicsExtractor graphics, Slot slot, int slotX, int slotY) {
        if (!(slot instanceof SlotItemHandlerWithFilter filterSlot) || !filterSlot.isFilter()) {
            return;
        }
        int slotIndex = slot.getContainerSlot();
        int limit = this.getSlotLimit(slotIndex);
        if (limit == 64) {
            return;
        }
        String text = String.valueOf(limit);
        graphics.pose().pushMatrix();
        graphics.pose().translate(0, 0);
        float scale = 0.6F;
        graphics.pose().scale(scale, scale);
        int width = Minecraft.getInstance().font.width(text);
        int height = Minecraft.getInstance().font.lineHeight;
        int x = (int) ((slotX + 16.25 - width * scale) / scale);
        int y = (int) ((slotY + 12 - height * 2 * scale + 1) / scale);
        graphics.text(
            Minecraft.getInstance().font,
            text,
            x,
            y,
            0xFFFFA0A0,
            true
        );
        graphics.pose().popMatrix();
    }

    default ItemStack getHoveredFilterItem(@Nullable Slot slot) {
        if (!(slot instanceof SlotItemHandlerWithFilter filterSlot) || !filterSlot.isFilter() || filterSlot.hasItem()) {
            return ItemStack.EMPTY;
        }
        int slotIndex = filterSlot.getContainerSlot();
        return this.isSlotDisabled(slotIndex) ? ItemStack.EMPTY : this.getFilter(slotIndex);
    }

    default ItemStack getIncomingStack(@Nullable Player player, ContainerInput input, int button, ItemStack carried) {
        if (input != ContainerInput.SWAP || player == null) return carried;
        return player.getInventory().getItem(button).copy();
    }

    default int getOffsetY() {
        return 0;
    }

    default int getOffsetX() {
        return 0;
    }

    @Override
    default Collection<Integer> getGhostSlots() {
        if (ScreenEditing.isReadOnly() || !this.getFilterMenu().isFilterEnabled()) return List.of();
        return IGhostIngredientScreen.range(36, 45, 1);
    }

    @Override
    default void acceptGhost(Slot slot, ItemStack ingredient) {
        if (ScreenEditing.isReadOnly() || !this.getFilterMenu().isFilterEnabled()) return;
        int slotIndex = slot.getSlotIndex();
        ClientPacketDistributor.sendToServer(new SlotDisableChangePacket(slotIndex, false));
        ClientPacketDistributor.sendToServer(new SlotFilterChangePacket(slotIndex, ingredient.copyWithCount(1)));
        this.getFilterMenu().setFilter(slotIndex, ingredient.copyWithCount(1));
    }
}
