package dev.dubhe.anvilcraft.client.gui.tooltip;

import dev.dubhe.anvilcraft.client.AnvilCraftClient;
import dev.dubhe.anvilcraft.client.support.AmuletSelectorSupport;
import dev.dubhe.anvilcraft.client.support.FilterSelectorSupport;
import dev.dubhe.anvilcraft.client.support.StructureDiskPreviewSupport;
import dev.dubhe.anvilcraft.init.item.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.joml.Vector2ic;
import org.jspecify.annotations.Nullable;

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
        TooltipHoverWindow.register(
            ModItems.FILTER.get(),
            TooltipHoverWindow::renderFilter,
            true,
            TooltipHoverWindow::clearFilter
        );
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

    public static void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!(minecraft.screen instanceof AbstractContainerScreen<?> container)) return;
        Slot slot = container.getHoveredSlot();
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
        int height = components.stream().mapToInt(component -> component.getHeight(font)).sum();
        if (components.size() == 1) height -= 2;
        int x;
        int y;
        if (TooltipHoverWindow.hasAnchor) {
            x = TooltipHoverWindow.anchorX;
            y = TooltipHoverWindow.anchorY;
        } else {
            Vector2ic position = DefaultTooltipPositioner.INSTANCE.positionTooltip(
                graphics.guiWidth(),
                graphics.guiHeight(),
                mouseX,
                mouseY,
                width,
                height
            );
            x = position.x() - 12;
            y = position.y() + 12;
        }

        Context context = new Context(
            graphics, font, container, slot, stack, x, y, mouseX, mouseY, width, height
        );
        graphics.pose().pushMatrix();
        try {
            entry.renderer().render(context);
        } finally {
            graphics.pose().popMatrix();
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
        AmuletSelectorSupport.render(context.graphics(), context.x(), context.y());
    }

    private static void clearAmuletBox() {
        AmuletSelectorSupport.setCurrentHoveringItemStack(ItemStack.EMPTY);
    }

    private static void renderPillBox(Context context) {
        AnvilCraftClient.pillSelectorSupport.render(context.graphics(), context.x(), context.y());
    }

    private static void renderFilter(Context context) {
        FilterSelectorSupport.setCurrentFilterStack(context.stack());
        FilterSelectorSupport.render(context.graphics(), context.x(), context.y());
    }

    private static void clearFilter() {
        FilterSelectorSupport.setCurrentFilterStack(ItemStack.EMPTY);
    }

    private static void renderStructureDisk(Context context) {
        Vector2ic position = DefaultTooltipPositioner.INSTANCE.positionTooltip(
            context.graphics().guiWidth(),
            context.graphics().guiHeight(),
            context.x(),
            context.y(),
            context.width(),
            context.height()
        );
        StructureDiskPreviewSupport.renderPreviewAt(
            context.graphics(),
            context.stack(),
            context.mouseX(),
            context.mouseY(),
            position.x(),
            position.y(),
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
        GuiGraphicsExtractor graphics,
        Font font,
        AbstractContainerScreen<?> container,
        @Nullable Slot slot,
        ItemStack stack,
        int x,
        int y,
        int mouseX,
        int mouseY,
        int width,
        int height
    ) {
    }
}
