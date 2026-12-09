package dev.dubhe.anvilcraft.client.gui.screen;

import dev.anvilcraft.lib.v2.util.Util;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.api.recipe.result.RecipeResult;
import dev.dubhe.anvilcraft.client.gui.component.TexturedButton;
import dev.dubhe.anvilcraft.constant.Constant;
import dev.dubhe.anvilcraft.constant.SharedTextures;
import dev.dubhe.anvilcraft.inventory.FrostSmithingMenu;
import dev.dubhe.anvilcraft.item.template.frost.DeformationTemplateItem;
import dev.dubhe.anvilcraft.item.template.frost.PermutationTemplateItem;
import dev.dubhe.anvilcraft.network.multiple.FrostSmithingPackets;
import dev.dubhe.anvilcraft.recipe.frost.IFrostSmithingRecipe;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.CyclingSlotBackground;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.state.ArmorStandRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.Equippable;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.joml.Quaternionf;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class FrostSmithingScreen extends AdjacentSmithingScreen<FrostSmithingMenu> {
    private static final Identifier BACKGROUND = SharedTextures.bg("crafting", "frost_smithing_table");

    private static final Identifier LEFT =
        SharedTextures.textureGui("crafting/frost_smithing_table/button_left");
    private static final Identifier RIGHT =
        SharedTextures.textureGui("crafting/frost_smithing_table/button_right");

    private static final Identifier EMPTY_SLOT_PERMUTATION_SMITHING_TEMPLATE =
        AnvilCraft.of("item/empty_slot_permutation_smithing_template");
    private static final Identifier EMPTY_SLOT_DEFORMATION_SMITHING_TEMPLATE =
        AnvilCraft.of("item/empty_slot_deformation_smithing_template");
    private static final Identifier EMPTY_SLOT_INGOT =
        Identifier.withDefaultNamespace("container/slot/ingot");

    private static final Component MISSING_TEMPLATE_TOOLTIP = Component.translatable(
        "screen.anvilcraft.frost_smithing.tooltip.missing_template"
    );
    private static final Component ERROR_TOOLTIP = Component.translatable("container.upgrade.error_tooltip");

    private static final List<Identifier> EMPTY_SLOT_SMITHING_TEMPLATES = List.of(
        FrostSmithingScreen.EMPTY_SLOT_PERMUTATION_SMITHING_TEMPLATE,
        FrostSmithingScreen.EMPTY_SLOT_DEFORMATION_SMITHING_TEMPLATE
    );
    private static final List<Identifier> EMPTY_SLOT_DEFORM_MATERIAL = List.of(
        FrostSmithingScreen.EMPTY_SLOT_INGOT
    );
    public static final Quaternionf ARMOR_STAND_ANGLE = new Quaternionf().rotationXYZ(0.43633232F, 0.0F, (float) Math.PI);

    private final CyclingSlotBackground templateIcon = new CyclingSlotBackground(0);
    private final CyclingSlotBackground materialIcon = new CyclingSlotBackground(IFrostSmithingRecipe.MATERIAL_SLOT);
    private final CyclingSlotBackground inputIcon = new CyclingSlotBackground(IFrostSmithingRecipe.INPUT_SLOT);

    private @Nullable TexturedButton left;
    private @Nullable TexturedButton right;

    private final ArmorStandRenderState armorStandPreview = new ArmorStandRenderState();

    /// 寒霜锻造台 GUI
    ///
    /// @param menu            菜单
    /// @param playerInventory 背包
    /// @param title           标题
    public FrostSmithingScreen(FrostSmithingMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, FrostSmithingScreen.BACKGROUND);
        this.armorStandPreview.entityType = EntityTypes.ARMOR_STAND;
        this.armorStandPreview.showBasePlate = false;
        this.armorStandPreview.showArms = true;
        this.armorStandPreview.xRot = 25.0F;
        this.armorStandPreview.bodyRot = 210.0F;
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
        ItemStack template = this.menu.getSlot(IFrostSmithingRecipe.TEMPLATE_SLOT).getItem();
        if (template.isEmpty()) {
            return slot.index == IFrostSmithingRecipe.TEMPLATE_SLOT ? Tooltip.create(MISSING_TEMPLATE_TOOLTIP) : null;
        }
        Item item = template.getItem();
        if (item instanceof PermutationTemplateItem permutation) {
            if (slot.index == IFrostSmithingRecipe.INPUT_SLOT) {
                return Tooltip.create(permutation.getInputTooltip());
            } else if (slot.index == IFrostSmithingRecipe.MATERIAL_SLOT) {
                return Tooltip.create(permutation.getMaterialTooltip());
            }
        } else if (item instanceof DeformationTemplateItem deformation) {
            if (slot.index == IFrostSmithingRecipe.INPUT_SLOT) {
                return Tooltip.create(deformation.getInputTooltip());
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
        this.left = this.addRenderableWidget(new TexturedButton(
            this.leftPos + 102,
            this.topPos + 32,
            7,
            11,
            FrostSmithingScreen.LEFT,
            11,
            7,
            22,
            _ -> {
                this.menu.turn(true);
                ClientPacketDistributor.sendToServer(new FrostSmithingPackets.ClickButton(true));
                this.updateArmorStandPreview(this.menu.getSlot(3).getItem());
            }
        ));
        this.right = this.addRenderableWidget(new TexturedButton(
            this.leftPos + 119,
            this.topPos + 32,
            7,
            11,
            FrostSmithingScreen.RIGHT,
            11,
            7,
            22,
            _ -> {
                this.menu.turn(false);
                ClientPacketDistributor.sendToServer(new FrostSmithingPackets.ClickButton(false));
                this.updateArmorStandPreview(this.menu.getSlot(3).getItem());
            }
        ));
        this.modifyButtons(false);
    }

    @Override
    protected void subInit() {
        this.updateArmorStandPreview(this.menu.getSlot(3).getItem());
    }

    @Override
    public void containerTick() {
        super.containerTick();

        this.templateIcon.tick(FrostSmithingScreen.EMPTY_SLOT_SMITHING_TEMPLATES);
        var permut = this.getPermutTemplateItem();
        if (permut.isPresent()) {
            this.materialIcon.tick(permut.get().getEmptySlotTextures());
            this.inputIcon.tick(permut.get().getInputSlotTextures());
            return;
        }
        var deform = this.getDeformTemplateItem();
        if (deform.isPresent()) {
            this.materialIcon.tick(FrostSmithingScreen.EMPTY_SLOT_DEFORM_MATERIAL);
            this.inputIcon.tick(deform.get().getEmptySlotTextures());
        } else {
            this.materialIcon.tick(List.of());
            this.inputIcon.tick(List.of());
        }
    }

    private Optional<PermutationTemplateItem> getPermutTemplateItem() {
        ItemStack stack = this.menu.getSlot(0).getItem();
        if (stack.isEmpty()) return Optional.empty();
        return Util.castSafely(stack.getItem(), PermutationTemplateItem.class);
    }

    private Optional<DeformationTemplateItem> getDeformTemplateItem() {
        ItemStack stack = this.menu.getSlot(0).getItem();
        if (stack.isEmpty()) return Optional.empty();
        return Util.castSafely(stack.getItem(), DeformationTemplateItem.class);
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
        this.inputIcon.extractRenderState(this.menu, graphics, this.leftPos, this.topPos);

        if (!this.menu.getSlot(0).getItem().isEmpty()) {
            List<RecipeResult> results = this.menu.results;
            this.modifyButtons(this.menu.selected != -1 && results != null && results.size() != 1);
        } else {
            this.modifyButtons(false);
        }

        SmithingPreview.extract(graphics, this.armorStandPreview, FrostSmithingScreen.ARMOR_STAND_ANGLE, this.leftPos, this.topPos);
    }

    private void modifyButtons(boolean enabled) {
        TexturedButton left = this.left;
        TexturedButton right = this.right;
        if (left == null || right == null) return;
        left.active = enabled;
        left.setVisible(enabled);
        right.active = enabled;
        right.setVisible(enabled);
    }

    @Override
    public void slotChanged(AbstractContainerMenu containerToSend, int dataSlotIndex, ItemStack stack) {
        if (dataSlotIndex == 3) {
            this.updateArmorStandPreview(stack);
        }
    }

    private void updateArmorStandPreview(ItemStack stack) {
        this.armorStandPreview.leftHandItemStack = ItemStack.EMPTY;
        this.armorStandPreview.leftHandItemState.clear();
        this.armorStandPreview.headEquipment = ItemStack.EMPTY;
        this.armorStandPreview.headItem.clear();
        this.armorStandPreview.chestEquipment = ItemStack.EMPTY;
        this.armorStandPreview.legsEquipment = ItemStack.EMPTY;
        this.armorStandPreview.feetEquipment = ItemStack.EMPTY;
        if (stack.isEmpty()) return;
        Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
        EquipmentSlot slot = equippable != null ? equippable.slot() : null;
        ItemModelResolver itemModelResolver = this.minecraft.getItemModelResolver();
        switch (slot) {
            case HEAD -> {
                if (HumanoidArmorLayer.shouldRender(stack, EquipmentSlot.HEAD)) {
                    this.armorStandPreview.headEquipment = stack.copy();
                } else {
                    itemModelResolver.updateForTopItem(this.armorStandPreview.headItem, stack, ItemDisplayContext.HEAD, null, null, 0);
                }
            }
            case CHEST -> this.armorStandPreview.chestEquipment = stack.copy();
            case LEGS -> this.armorStandPreview.legsEquipment = stack.copy();
            case FEET -> this.armorStandPreview.feetEquipment = stack.copy();
            case null, default -> {
                this.armorStandPreview.leftHandItemStack = stack.copy();
                itemModelResolver.updateForTopItem(
                    this.armorStandPreview.leftHandItemState, stack, ItemDisplayContext.THIRD_PERSON_LEFT_HAND, null, null, 0
                );
            }
        }
    }

    @Override
    protected void extractErrorIcon(GuiGraphicsExtractor graphics, int x, int y) {
        if (
            (this.menu.getSlot(0).hasItem() && this.menu.getSlot(IFrostSmithingRecipe.INPUT_SLOT).hasItem())
            && !this.menu.getSlot(this.menu.getResultSlot()).hasItem()
        ) {
            graphics.blit(GuiPipeline.TEXTURED, SharedTextures.ERROR_SPRITE, x + 83, y + 48, 0, 0, 16, 16, 16, 16);
        }
    }

    private void extractErrorTooltip(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        if (
            (this.menu.getSlot(IFrostSmithingRecipe.TEMPLATE_SLOT).hasItem()
             && this.menu.getSlot(IFrostSmithingRecipe.INPUT_SLOT).hasItem())
            && !this.menu.getSlot(this.menu.getResultSlot()).hasItem()
            && this.isHovering(83, 48, 16, 16, mouseX, mouseY)
        ) {
            graphics.setTooltipForNextFrame(this.font, this.font.split(ERROR_TOOLTIP, 115), mouseX, mouseY);
        }
    }
}
