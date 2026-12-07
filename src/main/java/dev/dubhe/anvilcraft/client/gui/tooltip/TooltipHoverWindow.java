package dev.dubhe.anvilcraft.client.gui.tooltip;

import dev.dubhe.anvilcraft.client.AnvilCraftClient;
import dev.dubhe.anvilcraft.client.support.AmuletSelectorSupport;
import dev.dubhe.anvilcraft.client.support.StructureDiskPreviewSupport;
import dev.dubhe.anvilcraft.init.item.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector2ic;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class TooltipHoverWindow {
    private static final Map<Item, Entry> WINDOWS = new LinkedHashMap<>();

    private static ItemStack hoveredStack = ItemStack.EMPTY;
    private static int anchorX;
    private static int anchorY;
    private static boolean hasAnchor;

    static {
        TooltipHoverWindow.register(
            ModItems.AMULET_BOX.get(),
            TooltipHoverWindow::renderAmuletBox,
            true,
            TooltipHoverWindow::clearAmuletBox
        );
        TooltipHoverWindow.register(ModItems.PILL_BOX.get(), TooltipHoverWindow::renderPillBox);
        TooltipHoverWindow.register(ModItems.FILTER.get(), TooltipHoverWindow::renderFilter);
        TooltipHoverWindow.register(
            ModItems.STRUCTURE_DISK.get(),
            TooltipHoverWindow::renderStructureDisk,
            false,
            null
        );
    }

    private TooltipHoverWindow() {
    }

    public static void register(Item item, Renderer renderer) {
        TooltipHoverWindow.register(item, renderer, true, null);
    }

    public static void register(Item item, Renderer renderer, boolean shiftTooltip, @Nullable Runnable notHovered) {
        TooltipHoverWindow.WINDOWS.put(item, new Entry(renderer, shiftTooltip, notHovered));
    }

    public static boolean matches(ItemStack stack) {
        return !stack.isEmpty() && TooltipHoverWindow.WINDOWS.containsKey(stack.getItem());
    }

    public static boolean shouldShiftTooltip(ItemStack stack) {
        Entry entry = TooltipHoverWindow.WINDOWS.get(stack.getItem());
        return entry != null && entry.shiftTooltip();
    }

    public static void beginFrame() {
        TooltipHoverWindow.hoveredStack = ItemStack.EMPTY;
        TooltipHoverWindow.hasAnchor = false;
    }

    public static void onTooltip(ItemStack stack, int x, int y) {
        TooltipHoverWindow.hoveredStack = stack;
        TooltipHoverWindow.anchorX = x;
        TooltipHoverWindow.anchorY = y;
        TooltipHoverWindow.hasAnchor = true;
    }

    public static void render(GuiGraphics graphics, int mouseX, int mouseY) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!(minecraft.screen instanceof AbstractContainerScreen<?> container)) return;
        Slot slot = container.getSlotUnderMouse();
        ItemStack stack = slot != null ? slot.getItem() : TooltipHoverWindow.hoveredStack;
        Entry entry = TooltipHoverWindow.WINDOWS.get(stack.getItem());
        if (entry == null) {
            TooltipHoverWindow.runResets(null);
            return;
        }
        TooltipHoverWindow.runResets(stack.getItem());

        Font font = minecraft.font;
        List<ClientTooltipComponent> components = TooltipHoverWindow.tooltipComponents(stack, minecraft);
        if (components.isEmpty()) return;

        int width = components.stream().mapToInt(component -> component.getWidth(font)).max().orElse(0);
        int x;
        int y;
        if (TooltipHoverWindow.hasAnchor) {
            x = TooltipHoverWindow.anchorX;
            y = TooltipHoverWindow.anchorY;
        } else {
            int height = components.stream().mapToInt(ClientTooltipComponent::getHeight).sum();
            if (components.size() == 1) height -= 2;
            Vector2ic position = DefaultTooltipPositioner.INSTANCE.positionTooltip(
                minecraft.getWindow().getGuiScaledWidth(),
                minecraft.getWindow().getGuiScaledHeight(),
                mouseX,
                mouseY,
                width,
                height
            );
            x = position.x();
            y = position.y();
        }

        Context context = new Context(graphics, font, container, slot, stack, x, y, mouseX, mouseY, width);
        graphics.pose().pushPose();
        try {
            entry.renderer().render(context);
        } finally {
            graphics.pose().popPose();
        }
    }

    private static void runResets(@Nullable Item hovered) {
        for (Map.Entry<Item, Entry> window : TooltipHoverWindow.WINDOWS.entrySet()) {
            Runnable reset = window.getValue().notHovered();
            if (reset != null && window.getKey() != hovered) reset.run();
        }
    }

    private static List<ClientTooltipComponent> tooltipComponents(ItemStack stack, Minecraft minecraft) {
        return stack.getTooltipLines(
                Item.TooltipContext.of(minecraft.level),
                minecraft.player,
                minecraft.options.advancedItemTooltips ? TooltipFlag.Default.ADVANCED : TooltipFlag.Default.NORMAL
            ).stream()
            .map(Component::getVisualOrderText)
            .map(ClientTooltipComponent::create)
            .toList();
    }

    private static void renderAmuletBox(Context context) {
        Slot slot = context.slot();
        AmuletSelectorSupport.setHoveredSlot(
            slot == null || context.container() instanceof CreativeModeInventoryScreen
                ? -1
                : context.container().getMenu().slots.indexOf(slot)
        );
        AmuletSelectorSupport.setCurrentHoveringItemStack(context.stack());
        AmuletSelectorSupport.render(context.graphics(), context.x(), context.y());
    }

    private static void clearAmuletBox() {
        AmuletSelectorSupport.setCurrentHoveringItemStack(ItemStack.EMPTY);
    }

    private static void renderPillBox(Context context) {
        AnvilCraftClient.pillSelectorSupport.render(context.graphics(), context.x(), context.y());
    }

    private static void renderFilter(Context context) {
        FilterContentHoverWindow.render(context.graphics(), context.stack(), context.x(), context.y(), context.font());
    }

    private static void renderStructureDisk(Context context) {
        context.graphics().pose().translate(0.0F, 0.0F, 400.0F);
        StructureDiskPreviewSupport.renderPreviewAt(
            context.graphics(),
            context.stack(),
            context.mouseX(),
            context.mouseY(),
            context.x(),
            context.y(),
            context.width()
        );
    }

    private record Entry(Renderer renderer, boolean shiftTooltip, @Nullable Runnable notHovered) {
    }

    @FunctionalInterface
    public interface Renderer {
        void render(Context context);
    }

    public record Context(
        GuiGraphics graphics,
        Font font,
        AbstractContainerScreen<?> container,
        @Nullable Slot slot,
        ItemStack stack,
        int x,
        int y,
        int mouseX,
        int mouseY,
        int width
    ) {
    }
}
