package dev.dubhe.anvilcraft.client.gui.screen;

import com.mojang.blaze3d.platform.InputConstants;
import dev.anvilcraft.lib.v2.util.MathUtil;
import dev.dubhe.anvilcraft.api.itemhandler.SlotItemHandlerWithFilter;
import dev.dubhe.anvilcraft.block.entity.TradingStationBlockEntity;
import dev.dubhe.anvilcraft.client.gui.component.SwitchableButton;
import dev.dubhe.anvilcraft.constant.Constant;
import dev.dubhe.anvilcraft.constant.SharedTextures;
import dev.dubhe.anvilcraft.init.item.ModItems;
import dev.dubhe.anvilcraft.inventory.TradingStationMenu;
import dev.dubhe.anvilcraft.inventory.component.FilterOnlySlot;
import dev.dubhe.anvilcraft.item.utility.FilterItem;
import dev.dubhe.anvilcraft.network.SlotDisableChangePacket;
import dev.dubhe.anvilcraft.network.SlotFilterChangePacket;
import dev.dubhe.anvilcraft.network.SlotFilterMaxStackSizeChangePacket;
import dev.dubhe.anvilcraft.network.multiple.TradingStationPackets;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public class TradingStationScreen extends AbstractContainerScreen<TradingStationMenu>
    implements IFilterScreen<TradingStationMenu> {
    private static final Identifier BACKGROUND = SharedTextures.bg("machine", "trading_station");
    private static final Identifier PLAYER_NOT_ALLOW = SharedTextures.textureGui("machine/trading_station/player_not_allow");
    private static final Identifier PLAYER_ALLOW = SharedTextures.textureGui("machine/trading_station/player_allow");
    private static final Identifier VILLAGER_NOT_ALLOW = SharedTextures.textureGui("machine/trading_station/villager_not_allow");
    private static final Identifier VILLAGER_ALLOW = SharedTextures.textureGui("machine/trading_station/villager_allow");
    private static final Identifier INPUT_NOT_ALLOW = SharedTextures.textureGui("machine/trading_station/input_not_allow");
    private static final Identifier INPUT_ALLOW = SharedTextures.textureGui("machine/trading_station/input_allow");
    private static final Identifier OUTPUT_NOT_ALLOW = SharedTextures.textureGui("machine/trading_station/output_not_allow");
    private static final Identifier OUTPUT_ALLOW = SharedTextures.textureGui("machine/trading_station/output_allow");
    private final TradingStationMenu menu;
    private SwitchableButton playerAllowed;
    private SwitchableButton villagerAllowed;
    private SwitchableButton inputAllowed;
    private SwitchableButton outputAllowed;

    public TradingStationScreen(TradingStationMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.menu = menu;
        this.titleLabelY = Constant.SCREEN_TITLE_Y;
    }

    @Override
    protected void updateSlotWidgets() {
        SlotWidget.TooltipProvider baseProvider = this.createFilterTooltipProvider(this.minecraft);
        SlotWidget.TooltipProvider tooltipProvider = new SlotWidget.TooltipProvider() {
            @Override
            public Tooltip forFilledSlot(Slot slot, ItemStack contents) {
                if (slot instanceof FilterOnlySlot) {
                    List<Component> components = new ArrayList<>(Screen.getTooltipFromItem(TradingStationScreen.this.minecraft, contents));
                    components.add(
                        Component.translatable("screen.anvilcraft.filter.scroll_to_change")
                            .withStyle(ChatFormatting.ITALIC, ChatFormatting.GRAY)
                    );
                    components.add(
                        Component.translatable("screen.anvilcraft.filter.shift_to_scroll_faster")
                            .withStyle(ChatFormatting.ITALIC, ChatFormatting.GRAY)
                    );
                    return Tooltip.createForItem(components, contents);
                }
                return baseProvider.forFilledSlot(slot, contents);
            }

            @Override
            public @Nullable Tooltip forEmptySlot(Slot slot) {
                if (slot.index == 48 || slot.index == 49) {
                    return Tooltip.create(Component.translatable("screen.anvilcraft.trading_station.provide"));
                }
                if (slot.index == 50) {
                    return Tooltip.create(Component.translatable("screen.anvilcraft.trading_station.request"));
                }
                return baseProvider.forEmptySlot(slot);
            }
        };
        List<SlotWidget> widgets = new ArrayList<>();
        for (Slot slot : this.menu.slots) {
            widgets.add(new SlotWidget(slot, this.minecraft, this.getImageWidth(), this.leftPos, this.topPos, tooltipProvider) {
                @Override
                protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
                    super.extractWidgetRenderState(graphics);
                    if (this.slot().isActive()) {
                        TradingStationScreen.this.extractSlot(graphics, this.slot(), this.getX() + 1, this.getY() + 1);
                    }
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
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        graphics.blit(
            GuiPipeline.TEXTURED,
            TradingStationScreen.BACKGROUND,
            this.leftPos,
            this.topPos,
            0,
            0,
            this.imageWidth,
            this.imageHeight,
            256,
            256
        );
    }

    @Override
    protected void init() {
        super.init();

        this.playerAllowed = this.addRenderableWidget(new SwitchableButton(
            this.leftPos + 8,
            this.topPos + 50,
            16,
            16,
            List.of(
                TradingStationScreen.PLAYER_NOT_ALLOW,
                TradingStationScreen.PLAYER_ALLOW
            ),
            16,
            16,
            32,
            (btn, index) -> {
                TradingStationBlockEntity be = this.menu.getBe();
                be.setPlayerAllowed(index == 1);
                ClientPacketDistributor.sendToServer(new TradingStationPackets.SyncAllowing(
                    be.getBlockPos(),
                    index == 1,
                    be.isVillagerAllowed(),
                    be.isInputAllowed(),
                    be.isOutputAllowed()
                ));
            }
        ));
        this.playerAllowed.setCurrent(this.menu.getBe().isPlayerAllowed() ? 1 : 0);
        this.villagerAllowed = this.addRenderableWidget(new SwitchableButton(
            this.leftPos + 26,
            this.topPos + 50,
            16,
            16,
            List.of(
                TradingStationScreen.VILLAGER_NOT_ALLOW,
                TradingStationScreen.VILLAGER_ALLOW
            ),
            16,
            16,
            32,
            (btn, index) -> {
                TradingStationBlockEntity be = this.menu.getBe();
                be.setVillagerAllowed(index == 1);
                ClientPacketDistributor.sendToServer(new TradingStationPackets.SyncAllowing(
                    be.getBlockPos(),
                    be.isPlayerAllowed(),
                    index == 1,
                    be.isInputAllowed(),
                    be.isOutputAllowed()
                ));
            }
        ));
        this.villagerAllowed.setCurrent(this.menu.getBe().isVillagerAllowed() ? 1 : 0);
        this.inputAllowed = this.addRenderableWidget(new SwitchableButton(
            this.leftPos + 51,
            this.topPos + 50,
            16,
            16,
            List.of(
                TradingStationScreen.INPUT_NOT_ALLOW,
                TradingStationScreen.INPUT_ALLOW
            ),
            16,
            16,
            32,
            (btn, index) -> {
                TradingStationBlockEntity be = this.menu.getBe();
                be.setInputAllowed(index == 1);
                ClientPacketDistributor.sendToServer(new TradingStationPackets.SyncAllowing(
                    be.getBlockPos(),
                    be.isPlayerAllowed(),
                    be.isVillagerAllowed(),
                    index == 1,
                    be.isOutputAllowed()
                ));
            }
        ));
        this.inputAllowed.setCurrent(this.menu.getBe().isInputAllowed() ? 1 : 0);
        this.outputAllowed = this.addRenderableWidget(new SwitchableButton(
            this.leftPos + 69,
            this.topPos + 50,
            16,
            16,
            List.of(
                TradingStationScreen.OUTPUT_NOT_ALLOW,
                TradingStationScreen.OUTPUT_ALLOW
            ),
            16,
            16,
            32,
            (btn, index) -> {
                TradingStationBlockEntity be = this.menu.getBe();
                be.setOutputAllowed(index == 1);
                ClientPacketDistributor.sendToServer(new TradingStationPackets.SyncAllowing(
                    be.getBlockPos(),
                    be.isPlayerAllowed(),
                    be.isVillagerAllowed(),
                    be.isInputAllowed(),
                    index == 1
                ));
            }
        ));
        this.outputAllowed.setCurrent(this.menu.getBe().isOutputAllowed() ? 1 : 0);

        // 过滤槽和储物槽共用的槽组覆盖了开关，需将槽组排在开关之后才能优先命中开关。
        this.updateSlotWidgets();
    }

    @Override
    public void extractContents(GuiGraphicsExtractor graphics) {
        super.extractContents(graphics);
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        if (MathUtil.isInRange(mouseX, mouseY, this.leftPos + 8, this.topPos + 50, this.leftPos + 24, this.topPos + 66)) {
            graphics.setTooltipForNextFrame(
                this.font,
                this.playerAllowed.getCurrent() == 0
                ? Component.translatable("screen.anvilcraft.trading_station.player_not_allow")
                : Component.translatable("screen.anvilcraft.trading_station.player_allow"),
                mouseX,
                mouseY
            );
        } else if (MathUtil.isInRange(mouseX, mouseY, this.leftPos + 26, this.topPos + 50, this.leftPos + 43, this.topPos + 66)) {
            graphics.setTooltipForNextFrame(
                this.font,
                this.villagerAllowed.getCurrent() == 0
                ? Component.translatable("screen.anvilcraft.trading_station.villager_not_allow")
                : Component.translatable("screen.anvilcraft.trading_station.villager_allow"),
                mouseX,
                mouseY
            );
        } else if (MathUtil.isInRange(mouseX, mouseY, this.leftPos + 51, this.topPos + 50, this.leftPos + 67, this.topPos + 66)) {
            graphics.setTooltipForNextFrame(
                this.font,
                this.inputAllowed.getCurrent() == 0
                ? Component.translatable("screen.anvilcraft.trading_station.input_not_allow")
                : Component.translatable("screen.anvilcraft.trading_station.input_allow"),
                mouseX,
                mouseY
            );
        } else if (MathUtil.isInRange(mouseX, mouseY, this.leftPos + 69, this.topPos + 50, this.leftPos + 85, this.topPos + 66)) {
            graphics.setTooltipForNextFrame(
                this.font,
                this.outputAllowed.getCurrent() == 0
                ? Component.translatable("screen.anvilcraft.trading_station.output_not_allow")
                : Component.translatable("screen.anvilcraft.trading_station.output_allow"),
                mouseX,
                mouseY
            );
        }
    }

    @Override
    protected void slotClicked(@Nullable SlotWidget slotWidget, int slotId, int button, ContainerInput input) {
        Slot slot = slotWidget == null ? null : slotWidget.slot();
        if (slot instanceof SlotItemHandlerWithFilter filterSlot
            && filterSlot.isFilter()
            && !slot.hasItem()) {
            int storageSlot = slot.getContainerSlot();
            ItemStack carriedItem = this.menu.getCarried().copy();
            ItemStack previousFilter = this.menu.getFilter(storageSlot);
            if (!carriedItem.isEmpty()) {
                this.menu.setFilter(storageSlot, carriedItem);
                ClientPacketDistributor.sendToServer(new SlotFilterChangePacket(storageSlot, carriedItem));
                if (carriedItem.is(ModItems.FILTER)
                    && (previousFilter.isEmpty() || !FilterItem.filter(previousFilter, carriedItem))) {
                    return;
                }
            } else if (this.minecraft.hasShiftDown()
                       && button == InputConstants.MOUSE_BUTTON_LEFT
                       && !previousFilter.isEmpty()) {
                this.menu.setSlotDisabled(storageSlot, false);
                ClientPacketDistributor.sendToServer(new SlotDisableChangePacket(storageSlot, false));
                return;
            }
        }
        if (slot instanceof FilterOnlySlot filterSlot) {
            ItemStack filterStack = this.menu.getCarried();
            if (filterStack.isEmpty() && !this.minecraft.hasShiftDown()) return;
            if (!filterStack.isEmpty() && button == InputConstants.MOUSE_BUTTON_RIGHT) {
                filterStack = filterStack.copyWithCount(1);
            } else {
                filterStack = filterStack.copy();
            }
            filterSlot.set(filterStack);
            return;
        }
        super.slotClicked(slotWidget, slotId, button, input);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        Slot slot = this.getRawHoveredSlot();
        if (slot instanceof SlotItemHandlerWithFilter filterSlot && filterSlot.isFilter() && scrollY != 0) {
            int storageSlot = slot.getContainerSlot();
            int limitBefore = this.menu.getSlotLimit(storageSlot);
            int limitAfter = limitBefore + this.getScrollSpeed() * (scrollY > 0 ? 1 : -1);
            limitAfter = Math.clamp(limitAfter, 1, 64);
            if (limitAfter != limitBefore) {
                this.menu.setSlotLimit(storageSlot, limitAfter);
                ClientPacketDistributor.sendToServer(new SlotFilterMaxStackSizeChangePacket(storageSlot, limitAfter));
            }
            return true;
        } else if (slot instanceof FilterOnlySlot filterSlot && scrollY != 0) {
            ItemStack item = filterSlot.getItem();
            int countBefore = item.getCount();
            int countAfter = countBefore + this.getScrollSpeed() * (scrollY > 0 ? 1 : -1);
            countAfter = Math.clamp(countAfter, 1, item.getMaxStackSize());
            ItemStack newItem = item.copyWithCount(countAfter);
            filterSlot.set(newItem);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private int getScrollSpeed() {
        return this.minecraft.hasShiftDown() ? 5 : 1;
    }

    @Override
    public TradingStationMenu getFilterMenu() {
        return this.menu;
    }

    @Override
    public Collection<Integer> getGhostSlots() {
        return IGhostIngredientScreen.range(36, 51, 1);
    }

    @Override
    public void acceptGhost(Slot slot, ItemStack ingredient) {
        if (slot instanceof FilterOnlySlot) {
            slot.set(ingredient.copyWithCount(1));
        } else {
            IFilterScreen.super.acceptGhost(slot, ingredient);
        }
    }
}
