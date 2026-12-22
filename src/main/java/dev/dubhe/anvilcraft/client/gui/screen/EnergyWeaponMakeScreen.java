package dev.dubhe.anvilcraft.client.gui.screen;

import dev.anvilcraft.lib.v2.util.ListUtil;
import dev.anvilcraft.lib.v2.util.MathUtil;
import dev.anvilcraft.lib.v2.util.Scrollable;
import dev.dubhe.anvilcraft.client.gui.component.TexturedButton;
import dev.dubhe.anvilcraft.constant.Constant;
import dev.dubhe.anvilcraft.constant.SharedTextures;
import dev.dubhe.anvilcraft.inventory.EnergyWeaponMakeMenu;
import dev.dubhe.anvilcraft.inventory.component.FilteredSlot;
import dev.dubhe.anvilcraft.network.multiple.EnergyWeaponMakePackets;
import dev.dubhe.anvilcraft.recipe.EnergyWeaponMakeRecipe;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class EnergyWeaponMakeScreen extends AbstractContainerScreen<EnergyWeaponMakeMenu> {
    private static final Identifier BACKGROUND = SharedTextures.bg("machine", "energy_weapon_platform");
    private final Scrollable scrollable = new Scrollable() {
        @Override
        public int row() {
            return 2;
        }

        @Override
        public int column() {
            return 3;
        }

        @Override
        public int size() {
            return EnergyWeaponMakeScreen.this.menu.getRecipes().size();
        }

        @Override
        public void setHead(int head) {
            EnergyWeaponMakeScreen.this.head = head;
        }
    };
    private int head;
    private @Nullable ItemStack renderingTooltip;
    private long cantCraftBlinkMs = 0;

    public EnergyWeaponMakeScreen(EnergyWeaponMakeMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, 176, 175);
    }

    @Override
    protected void containerTick() {
        this.renderingTooltip = null;

        super.containerTick();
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

        this.addRenderableWidget(new TexturedButton(
            this.leftPos + 152,
            this.topPos + 34,
            16,
            16,
            SharedTextures.CONFIRM,
            16,
            16,
            32,
            _ -> {
                this.menu.make(Minecraft.getInstance().player);
                ClientPacketDistributor.sendToServer(new EnergyWeaponMakePackets.Make());
                this.cantCraftBlinkMs = 0;
            }
        ));
    }

    @Override
    protected void updateSlotWidgets() {
        SlotWidget.TooltipProvider tooltipProvider = SlotWidget.defaultTooltip(this.minecraft);
        List<SlotWidget> widgets = new ArrayList<>();
        for (Slot slot : this.menu.slots) {
            widgets.add(new SlotWidget(slot, this.minecraft, this.getImageWidth(), this.leftPos, this.topPos, tooltipProvider) {
                @Override
                protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
                    super.extractWidgetRenderState(graphics);
                    if (!this.slot().isActive()) return;
                    if (!(this.slot() instanceof FilteredSlot filtered) || filtered.isFilterEmpty()) return;

                    int itemX = this.getX() + 1;
                    int itemY = this.getY() + 1;
                    if (filtered.getItem().isEmpty()) {
                        ItemStackTemplate[] stacks = filtered.getFilter().getItems();
                        if (stacks.length > 0) {
                            int index = (int) ((System.currentTimeMillis() / 1000) % stacks.length);
                            graphics.item(
                                stacks[index].create(),
                                itemX,
                                itemY,
                                filtered.x + filtered.y * EnergyWeaponMakeScreen.this.getImageWidth()
                            );
                            graphics.fill(GuiPipeline.DEFAULT, itemX, itemY, itemX + 16, itemY + 16, 0x60FFAAAA);
                        }
                    }

                    String limit = String.valueOf(filtered.getMaxStackSize());
                    graphics.pose().pushMatrix();
                    float scale = 0.6F;
                    graphics.pose().scale(scale, scale);
                    int width = EnergyWeaponMakeScreen.this.font.width(limit);
                    int x = (int) ((itemX + 16.25 - width * scale) / scale);
                    int y = (int) ((itemY + 12 - EnergyWeaponMakeScreen.this.font.lineHeight * 2 * scale + 1) / scale);
                    graphics.text(EnergyWeaponMakeScreen.this.font, limit, x, y, 0xFFFFA0A0, true);
                    graphics.pose().popMatrix();
                }
            });
        }
        this.setSlotWidgets(widgets);
    }

    @Override
    public void extractContents(GuiGraphicsExtractor graphics) {
        super.extractContents(graphics);
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        this.extractSelectingArea(graphics, mouseX, mouseY, graphics.partialTicks());
        this.extractCantCraftBlink(graphics);
        if (this.renderingTooltip != null && !this.renderingTooltip.isEmpty()) {
            graphics.setTooltipForNextFrame(
                this.font,
                Screen.getTooltipFromItem(this.minecraft, this.renderingTooltip),
                this.renderingTooltip.getTooltipImage(),
                this.renderingTooltip,
                mouseX,
                mouseY
            );
        }
    }

    protected void extractSelectingArea(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        this.renderingTooltip = null;
        if (this.menu.getRecipes().isEmpty()) return;
        for (int i = this.head; i < this.head + Math.min(this.menu.getRecipes().size() - this.head, 6); i++) {
            int x = this.leftPos + 7 + 18 * (i % 3);
            int y = this.topPos + 24 + 18 * ((i - this.head) / 3);

            RecipeHolder<EnergyWeaponMakeRecipe> recipe = ListUtil.safelyGet(this.menu.getRecipes(), i).orElse(null);
            if (recipe == null) continue;

            ItemStack willRender = recipe.value().result().create();

            int offsetV = 0;
            if (MathUtil.isInRange(mouseX, mouseY, x, y, x + 18, y + 18)) {
                offsetV = 36;
                this.renderingTooltip = willRender;
            }

            boolean selected = false;
            if (this.menu.getSelectedIndex() == i) {
                offsetV = 18;
                selected = true;
            }

            graphics.blit(GuiPipeline.TEXTURED, SharedTextures.SWITCH_TABLE_BUTTON, x, y, 0, offsetV, 18, 18, 18, 54);
            graphics.item(willRender, x + 1, y + (selected ? 1 : 0), (int) (partialTick * 100));
        }
    }

    private void extractCantCraftBlink(GuiGraphicsExtractor graphics) {
        if (this.menu.isCantCraft()) {
            this.menu.setCantCraft(false);
            this.cantCraftBlinkMs = System.currentTimeMillis();
        }
        float ms = System.currentTimeMillis() - this.cantCraftBlinkMs;
        if (ms > 1400) return;

        float subTick = ms % 350;
        float red = subTick / 350;
        if (Math.floor(ms / 350) % 2 == 1) red = 1 - red;
        for (int i = 0; i < 6; i++) {
            FilteredSlot slot = this.menu.getFilteredSlot(i);
            if (slot.isFilterEmpty()) return;
            if (!slot.canCraft()) {
                this.extractSingleCantCraftBlink(graphics, i, red);
            }
        }
    }

    private void extractSingleCantCraftBlink(GuiGraphicsExtractor graphics, int index, float alpha) {
        int x = this.leftPos + 88 + (index % 3) * 18;
        int y = this.topPos + 24 + (index / 2) * 18;
        graphics.fill(
            GuiPipeline.DEFAULT,
            x,
            y,
            x + 18,
            y + 18,
            ARGB.colorFromFloat(alpha * 0.9F, 1, 0, 0)
        );
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        graphics.blit(
            GuiPipeline.TEXTURED,
            EnergyWeaponMakeScreen.BACKGROUND,
            this.leftPos,
            this.topPos,
            0,
            0,
            this.getImageWidth(),
            this.getImageHeight(),
            256,
            256
        );

        if (this.menu.canScroll()) {
            int left = this.leftPos + 64;
            int top = this.topPos + 24;
            int down = top + 36;
            graphics.blit(
                GuiPipeline.TEXTURED,
                SharedTextures.SWITCH_TABLE_SLIDER,
                left,
                top + (int) ((down - top - 12) * this.scrollable.getScrollOffs()),
                0,
                0,
                4,
                12,
                8,
                12
            );
        }
    }

    @Override
    public void resize(int width, int height) {
        this.scrollable.calculateScroll(this.head / 3);
        this.init(width, height);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean handled) {
        if (event.isLeftMouse()) {
            if (this.insideScrollbar(event.x(), event.y())) {
                this.scrollable.scrolling();
                return true;
            }
            for (int i = this.head; i < this.head + Math.min(this.menu.getRecipes().size() - this.head, 6); i++) {
                int x = this.leftPos + 7 + 18 * (i % 3);
                int y = this.topPos + 24 + 18 * ((i - this.head) / 3);

                if (!MathUtil.isInRange(event.x(), event.y(), x, y, x + 18, y + 18)) continue;
                Minecraft.getInstance().getSoundManager().play(
                    SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK)
                );
                if (this.menu.getSelectedIndex() == i) {
                    this.menu.setSelectedIndex(-1);
                    ClientPacketDistributor.sendToServer(new EnergyWeaponMakePackets.Select(-1));
                } else {
                    this.menu.setSelectedIndex(i);
                    ClientPacketDistributor.sendToServer(new EnergyWeaponMakePackets.Select(i));
                }
            }
        }

        return super.mouseClicked(event, handled);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (event.isLeftMouse() && this.scrollable.isScrolling()) {
            this.scrollable.notScrolling();
            return true;
        }

        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (this.scrollable.isScrolling() && event.isLeftMouse()) {
            int top = this.topPos + 24;
            this.scrollable.scrollOnDrag(12, event.y(), top, top + 36);
            return true;
        }
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (!this.scrollable.canScroll()) {
            return false;
        } else {
            this.scrollable.scrollOnScroll(scrollY / 1.2);
            return true;
        }
    }

    protected boolean insideScrollbar(double mouseX, double mouseY) {
        int left = this.leftPos + 64;
        int top = this.topPos + 24;
        int right = left + 4;
        int down = top + 36;
        return MathUtil.isInRange(mouseX, mouseY, left, top, right, down);
    }
}
