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
import net.neoforged.neoforge.client.event.RenderTooltipEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector2ic;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class TooltipHoverWindow {
    private static final Map<Item, Entry> WINDOWS = new LinkedHashMap<>();

    private static @Nullable ItemStack hoveredStack;
    private static @Nullable List<ClientTooltipComponent> hoveredComponents;
    private static @Nullable Font hoveredFont;
    private static int anchorX;
    private static int anchorY;
    private static int tooltipX;
    private static int tooltipY;
    private static int tooltipWidth;
    private static int tooltipHeight;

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
        TooltipHoverWindow.hoveredStack = null;
        TooltipHoverWindow.hoveredComponents = null;
        TooltipHoverWindow.hoveredFont = null;
    }

    public static void onTooltip(RenderTooltipEvent.Pre event) {
        ItemStack stack = event.getItemStack();
        if (!TooltipHoverWindow.matches(stack)) return;

        Font font = event.getFont();
        List<ClientTooltipComponent> components = event.getComponents();
        int width = 0;
        int height = components.size() == 1 ? -2 : 0;
        for (ClientTooltipComponent component : components) {
            width = Math.max(width, component.getWidth(font));
            height += component.getHeight();
        }
        final Vector2ic position = event.getTooltipPositioner().positionTooltip(
            event.getScreenWidth(),
            event.getScreenHeight(),
            event.getX(),
            event.getY(),
            width,
            height
        );

        TooltipHoverWindow.hoveredStack = stack;
        TooltipHoverWindow.hoveredComponents = components;
        TooltipHoverWindow.hoveredFont = font;
        TooltipHoverWindow.anchorX = event.getX();
        TooltipHoverWindow.anchorY = event.getY();
        TooltipHoverWindow.tooltipX = position.x();
        TooltipHoverWindow.tooltipY = position.y();
        TooltipHoverWindow.tooltipWidth = width;
        TooltipHoverWindow.tooltipHeight = height;
    }

    public static void render(GuiGraphics graphics, int mouseX, int mouseY) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!(minecraft.screen instanceof AbstractContainerScreen<?> container)) return;
        if (!container.getMenu().getCarried().isEmpty()) {
            TooltipHoverWindow.runResets(null);
            return;
        }
        ItemStack stack = TooltipHoverWindow.hoveredStack;
        if (stack == null) {
            Slot hoveredSlot = container.getSlotUnderMouse();
            stack = hoveredSlot != null ? hoveredSlot.getItem() : ItemStack.EMPTY;
        }
        Entry entry = TooltipHoverWindow.WINDOWS.get(stack.getItem());
        if (entry == null) {
            TooltipHoverWindow.runResets(null);
            return;
        }
        TooltipHoverWindow.runResets(stack.getItem());

        Context context = TooltipHoverWindow.context(graphics, container, stack, minecraft, mouseX, mouseY);
        if (context == null) return;
        graphics.pose().pushPose();
        try {
            entry.renderer().render(context);
        } finally {
            graphics.pose().popPose();
        }
    }

    private static @Nullable Context context(
        GuiGraphics graphics,
        AbstractContainerScreen<?> container,
        ItemStack stack,
        Minecraft minecraft,
        int mouseX,
        int mouseY
    ) {
        List<ClientTooltipComponent> components = TooltipHoverWindow.hoveredComponents;
        if (components != null) {
            Font font = TooltipHoverWindow.hoveredFont != null ? TooltipHoverWindow.hoveredFont : minecraft.font;
            return new Context(
                graphics,
                font,
                container,
                stack,
                TooltipHoverWindow.anchorX,
                TooltipHoverWindow.anchorY,
                TooltipHoverWindow.tooltipX,
                TooltipHoverWindow.tooltipY,
                mouseX,
                mouseY,
                TooltipHoverWindow.tooltipWidth,
                TooltipHoverWindow.tooltipHeight
            );
        }

        components = TooltipHoverWindow.tooltipComponents(stack, minecraft);
        if (components.isEmpty()) return null;
        Font font = minecraft.font;
        int width = components.stream().mapToInt(component -> component.getWidth(font)).max().orElse(0);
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
        return new Context(
            graphics,
            font,
            container,
            stack,
            position.x() - 12,
            position.y() + 12,
            position.x(),
            position.y(),
            mouseX,
            mouseY,
            width,
            height
        );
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
        Slot hoveredSlot = context.container().getSlotUnderMouse();
        AmuletSelectorSupport.setHoveredSlot(
            hoveredSlot == null || context.container() instanceof CreativeModeInventoryScreen
                ? -1
                : context.container().getMenu().slots.indexOf(hoveredSlot)
        );
        AmuletSelectorSupport.setCurrentHoveringItemStack(context.stack());
        AmuletSelectorSupport.render(context.graphics(), context.anchorX(), context.anchorY());
    }

    private static void clearAmuletBox() {
        AmuletSelectorSupport.setCurrentHoveringItemStack(ItemStack.EMPTY);
    }

    private static void renderPillBox(Context context) {
        AnvilCraftClient.pillSelectorSupport.render(context.graphics(), context.anchorX(), context.anchorY());
    }

    private static void renderFilter(Context context) {
        FilterContentHoverWindow.render(
            context.graphics(),
            context.stack(),
            context.anchorX(),
            context.anchorY(),
            context.font()
        );
    }

    private static void renderStructureDisk(Context context) {
        context.graphics().pose().translate(0.0F, 0.0F, 400.0F);
        StructureDiskPreviewSupport.renderPreviewAt(
            context.graphics(),
            context.stack(),
            context.mouseX(),
            context.mouseY(),
            context.tooltipX(),
            context.tooltipY(),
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
        ItemStack stack,
        int anchorX,
        int anchorY,
        int tooltipX,
        int tooltipY,
        int mouseX,
        int mouseY,
        int width,
        int height
    ) {
    }
}
