package dev.dubhe.anvilcraft.client.gui.screen;

import com.mojang.blaze3d.platform.Window;
import dev.anvilcraft.lib.v2.util.MathUtil;
import dev.anvilcraft.lib.v2.util.UnlimitedItemStack;
import dev.dubhe.anvilcraft.api.itemhandler.unlimited.TypeLimitItemStacksResourceHandler;
import dev.dubhe.anvilcraft.client.rpc.StorageClientStub;
import dev.dubhe.anvilcraft.rpc.StorageServerStub;
import dev.dubhe.anvilcraft.saved.setting.mode.NbtDisplayMode;
import it.unimi.dsi.fastutil.ints.Int2IntMap;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import it.unimi.dsi.fastutil.ints.Int2LongMap;
import it.unimi.dsi.fastutil.ints.Int2LongOpenHashMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.neoforge.transfer.item.ItemResource;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/** 维护仓储排序、分页同步和折叠后的显示索引，按可见区域绘制列表。 */
final class StorageListView {
    private final StorageScreen screen;
    int metadataRequest;
    IntList order = new IntArrayList();
    IntList displayOrder = new IntArrayList();
    final Int2ObjectMap<UnlimitedItemStack> contents = new Int2ObjectOpenHashMap<>();
    private final Int2ObjectMap<UnlimitedItemStack> foldedContents = new Int2ObjectOpenHashMap<>();
    final Int2LongMap counts = new Int2LongOpenHashMap();
    final Int2LongMap foldedCounts = new Int2LongOpenHashMap();
    final Int2IntMap serverSlots = new Int2IntOpenHashMap();
    final IntSet emptySlots = new IntOpenHashSet();
    private List<IntList> foldedGroups = List.of();
    double fullness;
    StorageServerStub.@Nullable Capacity capacity;
    @Nullable UUID storageId;
    long version = -1;
    private long orderVersion = -1;
    int scrollRow;
    boolean draggingStorageSlider;
    int reorderRequest;
    int syncRequest;
    int metadataCooldown;
    boolean orderLoaded;
    boolean metadataPending;
    boolean nbtFolded;
    boolean preservingOrder;
    private boolean remappedOrder;
    private int nextLogicalSlot;

    StorageListView(StorageScreen screen) {
        this.screen = screen;
    }

    void extractStorageContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        int firstOrderIndex = this.scrollRow * StorageScreen.STORAGE_COLUMNS;
        for (int displayIndex = 0; displayIndex < StorageScreen.VISIBLE_STORAGE_SLOTS; displayIndex++) {
            int orderIndex = firstOrderIndex + displayIndex;
            if (orderIndex >= this.displayOrder.size()) {
                break;
            }

            int x = this.screen.sx(StorageScreen.STORAGE_X)
                + displayIndex % StorageScreen.STORAGE_COLUMNS * StorageScreen.SLOT_SIZE;
            int y = this.screen.top + StorageScreen.STORAGE_Y
                + displayIndex / StorageScreen.STORAGE_COLUMNS * StorageScreen.SLOT_SIZE;
            boolean hovered = MathUtil.isInRange(mouseX, mouseY, x - 2, y - 2, x + 17, y + 17);
            if (hovered) {
                StorageScreen.drawSlotHighlight(graphics, x, y, false);
            }

            int slot = this.displayOrder.getInt(orderIndex);
            if (slot >= StorageScreen.FLUID_SLOT_BASE) {
                this.screen.fluidView.extractSlot(graphics, mouseX, mouseY, slot, x, y, hovered);
                continue;
            }
            UnlimitedItemStack stack = this.getDisplayedStack(slot);
            if (!stack.isEmpty()) {
                ItemStack itemStack = stack.toStack();
                graphics.item(itemStack, x, y);
                StorageScreen.itemDecorations(
                    graphics,
                    this.screen.getMinecraft(),
                    itemStack,
                    this.getDisplayedCount(slot, stack),
                    x,
                    y
                );
                if (hovered && this.screen.carried.isEmpty()) {
                    long count = this.getDisplayedCount(slot, stack);
                    long itemCapacity = this.getDisplayedCapacity(slot, stack);
                    if (itemCapacity >= 0 || count >= 1000) {
                        List<Component> lines = new ArrayList<>(itemStack.getTooltipLines(
                            Item.TooltipContext.of(this.screen.getMinecraft().level),
                            this.screen.player, this.screen.getMinecraft().options.advancedItemTooltips
                                ? TooltipFlag.Default.ADVANCED : TooltipFlag.Default.NORMAL));
                        if (itemCapacity >= 0) {
                            lines.add(Component.translatable(
                                "screen.anvilcraft.storage.count_with_capacity",
                                String.format(Locale.ROOT, "%,d", count),
                                String.format(Locale.ROOT, "%,d", itemCapacity)
                            ));
                        } else {
                            lines.add(Component.translatable("screen.anvilcraft.storage.count", count));
                        }
                        if (StorageServerStub.carriedHasFluid(this.screen.carried)) {
                            Component button = Component.translatable("key.mouse.left");
                            lines.add(Component.translatable("tooltip.anvilcraft.storage.container.pour", button));
                            lines.add(Component.translatable("tooltip.anvilcraft.storage.container.pour_all", button));
                        }
                        graphics.setTooltipForNextFrame(this.screen.contentFont(), lines, itemStack.getTooltipImage(), itemStack,
                            mouseX, mouseY, itemStack.get(DataComponents.TOOLTIP_STYLE));
                    } else {
                        graphics.setTooltipForNextFrame(this.screen.contentFont(), itemStack, mouseX, mouseY);
                    }
                }
            }

            if (hovered) {
                StorageScreen.drawSlotHighlight(graphics, x, y, true);
            }
        }
        // 空格子没有物品提示，但手持装有流体的容器时 Shift 能直接倒空，这里补上提示
        if (StorageServerStub.carriedHasFluid(this.screen.carried)) {
            for (int displayIndex = 0; displayIndex < StorageScreen.VISIBLE_STORAGE_SLOTS; displayIndex++) {
                if (firstOrderIndex + displayIndex < this.displayOrder.size()) {
                    continue;
                }
                int x = this.screen.sx(StorageScreen.STORAGE_X)
                    + displayIndex % StorageScreen.STORAGE_COLUMNS * StorageScreen.SLOT_SIZE;
                int y = this.screen.top + StorageScreen.STORAGE_Y
                    + displayIndex / StorageScreen.STORAGE_COLUMNS * StorageScreen.SLOT_SIZE;
                if (!MathUtil.isInRange(mouseX, mouseY, x - 2, y - 2, x + 17, y + 17)) {
                    continue;
                }
                Component button = Component.translatable("key.mouse.left");
                graphics.setTooltipForNextFrame(this.screen.contentFont(), List.of(
                    Component.translatable("tooltip.anvilcraft.storage.container.pour", button).getVisualOrderText(),
                    Component.translatable("tooltip.anvilcraft.storage.container.pour_all", button).getVisualOrderText()
                ), mouseX, mouseY);
                break;
            }
        }
        this.extractStorageSlider(graphics);
    }

    private void extractStorageSlider(GuiGraphicsExtractor graphics) {
        int maxScrollRow = this.getMaxScrollRow();
        int sliderOffset = maxScrollRow == 0
            ? 0
            : Math.round(
                (StorageScreen.SLIDER_TRACK_HEIGHT - StorageScreen.SLIDER_HEIGHT)
                    * (float) this.scrollRow / maxScrollRow
            );
        graphics.blit(
            GuiPipeline.TEXTURED,
            StorageScreen.SLIDER,
            this.screen.sx(StorageScreen.SLIDER_X),
            this.screen.top + StorageScreen.SLIDER_Y + sliderOffset,
            0,
            0,
            StorageScreen.SLIDER_WIDTH,
            StorageScreen.SLIDER_HEIGHT,
            StorageScreen.SLIDER_WIDTH,
            StorageScreen.SLIDER_HEIGHT
        );
    }

    boolean isOverStorageSlider(double mouseX, double mouseY) {
        return this.getMaxScrollRow() > 0 && MathUtil.isInRange(
            mouseX, mouseY,
            this.screen.sx(StorageScreen.SLIDER_X) - 2, this.screen.top + StorageScreen.SLIDER_Y,
            this.screen.sx(StorageScreen.SLIDER_X) + StorageScreen.SLIDER_WIDTH + 2,
            this.screen.top + StorageScreen.SLIDER_Y + StorageScreen.SLIDER_TRACK_HEIGHT
        );
    }

    void dragStorageSlider(double mouseY) {
        double progress = (mouseY - this.screen.top - StorageScreen.SLIDER_Y - StorageScreen.SLIDER_HEIGHT / 2d)
            / (StorageScreen.SLIDER_TRACK_HEIGHT - StorageScreen.SLIDER_HEIGHT);
        int nextScrollRow = (int) Math.round(Math.clamp(progress, 0, 1) * this.getMaxScrollRow());
        if (nextScrollRow != this.scrollRow) {
            this.scrollRow = nextScrollRow;
            if (!this.nbtFolded) {
                this.syncVisible();
            }
        }
    }

    void extractStorageTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        if (this.screen.flipButton != null && this.screen.flipButton.isMouseOver(mouseX, mouseY)) {
            graphics.setTooltipForNextFrame(Component.translatable("screen.anvilcraft.storage.flip"), mouseX, mouseY);
            return;
        }
        if (MathUtil.isInRange(mouseX, mouseY, this.screen.sx(106), this.screen.top, this.screen.sx(300), this.screen.top + 13)) {
            Component tooltip = this.getCapacityTooltip();
            if (tooltip != null) {
                graphics.setTooltipForNextFrame(tooltip, mouseX, mouseY);
            }
        } else if (MathUtil.isInRange(mouseX, mouseY, this.screen.sx(2), this.screen.top + 23, this.screen.sx(26), this.screen.top + 43)) {
            graphics.setTooltipForNextFrame(
                Component.translatable(
                    "screen.anvilcraft.storage.search",
                    this.screen.viewSettings().storage().getSearch().getModeName()
                ),
                mouseX,
                mouseY
            );
        } else if (MathUtil.isInRange(mouseX, mouseY, this.screen.sx(28), this.screen.top + 23, this.screen.sx(52), this.screen.top + 43)) {
            graphics.setTooltipForNextFrame(
                Component.translatable(
                    "screen.anvilcraft.storage.sort",
                    this.screen.viewSettings().storage().getSort().getModeName()
                ),
                mouseX,
                mouseY
            );
        } else if (MathUtil.isInRange(mouseX, mouseY, this.screen.sx(54), this.screen.top + 23, this.screen.sx(78), this.screen.top + 43)) {
            graphics.setTooltipForNextFrame(
                Component.translatable(
                    "screen.anvilcraft.storage.order",
                    this.screen.viewSettings().storage().getOrder().getModeName()
                ),
                mouseX,
                mouseY
            );
        } else if (MathUtil.isInRange(
            mouseX, mouseY, this.screen.sx(80), this.screen.top + 23, this.screen.sx(104), this.screen.top + 43)) {
            graphics.setTooltipForNextFrame(
                Component.translatable(
                    "screen.anvilcraft.storage.nbt",
                    this.screen.viewSettings().storage().getNbtDisplay().getModeName()
                ),
                mouseX,
                mouseY
            );
        }
    }

    private @Nullable Component getCapacityTooltip() {
        StorageServerStub.Capacity capacity = this.capacity;
        if (capacity == null) {
            return null;
        }
        if (capacity.typeLimit() != Integer.MAX_VALUE) {
            return Component.translatable("screen.anvilcraft.storage.capacity.types", capacity.typeCount(), capacity.typeLimit());
        }
        return Component.translatable("screen.anvilcraft.storage.capacity.space", capacity.space(), capacity.spaceSize());
    }

    @Nullable Integer getStorageSlot(double mouseX, double mouseY) {
        int firstOrderIndex = this.scrollRow * StorageScreen.STORAGE_COLUMNS;
        for (int displayIndex = 0; displayIndex < StorageScreen.VISIBLE_STORAGE_SLOTS; displayIndex++) {
            int orderIndex = firstOrderIndex + displayIndex;
            int x = this.screen.sx(StorageScreen.STORAGE_X)
                + displayIndex % StorageScreen.STORAGE_COLUMNS * StorageScreen.SLOT_SIZE;
            int y = this.screen.top + StorageScreen.STORAGE_Y
                + displayIndex / StorageScreen.STORAGE_COLUMNS * StorageScreen.SLOT_SIZE;
            if (MathUtil.isInRange(mouseX, mouseY, x - 2, y - 2, x + 17, y + 17)) {
                if (orderIndex < this.displayOrder.size()) {
                    int slot = this.displayOrder.getInt(orderIndex);
                    return slot >= StorageScreen.FLUID_SLOT_BASE ? null : slot;
                }
                return this.screen.carried.isEmpty() ? null : -1;
            }
        }
        return null;
    }

    @Nullable Integer getStorageSlot() {
        Window window = this.screen.getMinecraft().getWindow();
        MouseHandler handler = this.screen.getMinecraft().mouseHandler;
        return this.getStorageSlot(handler.getScaledXPos(window), handler.getScaledYPos(window));
    }

    void reorder() {
        this.reorder(true);
    }

    void reorder(boolean resetScroll) {
        if (this.screen.takePrediction != null && this.screen.takePrediction.isPending()) {
            return;
        }
        int request = ++this.reorderRequest;
        if (resetScroll) {
            this.scrollRow = 0;
        }
        StorageClientStub.reorder(this.screen.sourcePos).whenCompleteAsync(
            (updatedOrder, error) -> {
                if (request != this.reorderRequest || error != null) {
                    if (request == this.reorderRequest) {
                        this.finishInteractionSync();
                    }
                    return;
                }
                IntList reordered = new IntArrayList(updatedOrder);
                this.orderLoaded = true;
                this.syncReordered(reordered, this.scrollRow, request);
            },
            this.screen.callbackExecutor()
        );
    }

    private void syncReordered(IntList reordered, int requestedScrollRow, int reorderRequest) {
        boolean foldNbt = this.screen.viewSettings().storage().getNbtDisplay() == NbtDisplayMode.FOLD;
        int reorderedScrollRow = foldNbt
                                 ? requestedScrollRow
                                 : Math.clamp(requestedScrollRow, 0, this.getMaxScrollRow(reordered));
        int request = ++this.syncRequest;
        this.syncSlots(reordered).whenCompleteAsync(
            (results, error) -> {
                if (reorderRequest != this.reorderRequest) {
                    return;
                }
                if (request != this.syncRequest) {
                    return;
                }
                if (error != null) {
                    this.finishInteractionSync();
                    this.orderLoaded = false;
                    return;
                }
                if (!this.applyReorderedSyncResults(results) || !this.hasContents(reordered)) {
                    this.reorder(false);
                    return;
                }
                this.order = reordered;
                this.resetServerSlots(reordered);
                this.rebuildDisplayOrder(foldNbt);
                this.scrollRow = Math.clamp(reorderedScrollRow, 0, this.getMaxScrollRow());
                this.finishInteractionSync();
            },
            this.screen.callbackExecutor()
        );
    }

    void syncVisible() {
        if (this.screen.takePrediction != null && this.screen.takePrediction.isPending()) {
            return;
        }
        if (this.preservingOrder) {
            this.syncPreservedOrder();
            return;
        }
        if (this.remappedOrder) {
            this.reorder(false);
            return;
        }
        boolean foldNbt = this.nbtFolded;
        IntList slots = foldNbt
                        ? this.order
                        : this.getVisibleSlots(this.displayOrder, this.scrollRow);
        int request = ++this.syncRequest;
        this.syncSlots(slots).whenCompleteAsync(
            (results, error) -> {
                if (request != this.syncRequest || error != null) {
                    return;
                }
                if (this.applySyncResults(results)) {
                    if (foldNbt) {
                        this.rebuildFoldedDisplay(true);
                        this.scrollRow = Math.clamp(this.scrollRow, 0, this.getMaxScrollRow());
                    }
                } else {
                    this.reorder(false);
                }
            },
            this.screen.callbackExecutor()
        );
    }

    void syncPreservedOrder() {
        this.syncPreservedOrder(1);
    }

    void syncPreservedOrder(int attempt) {
        if (this.screen.takePrediction != null && this.screen.takePrediction.isPending()) {
            return;
        }
        int request = ++this.syncRequest;
        int reorderRequest = this.reorderRequest;
        StorageClientStub.reorder(this.screen.sourcePos).whenCompleteAsync(
            (updatedOrder, reorderError) -> {
                if (request != this.syncRequest || reorderRequest != this.reorderRequest) {
                    return;
                }
                if (!this.preservingOrder) {
                    this.reorder(false);
                    return;
                }
                if (reorderError != null) {
                    this.finishInteractionSync();
                    return;
                }
                IntList currentOrder = new IntArrayList(updatedOrder);
                this.syncSlots(currentOrder).whenCompleteAsync(
                    (results, syncError) -> {
                        if (request != this.syncRequest || reorderRequest != this.reorderRequest) {
                            return;
                        }
                        if (!this.preservingOrder) {
                            this.reorder(false);
                            return;
                        }
                        if (syncError != null) {
                            this.finishInteractionSync();
                            return;
                        }
                        StorageClientStub.reorder(this.screen.sourcePos).whenCompleteAsync(
                            (confirmedOrder, confirmationError) -> {
                                if (request != this.syncRequest || reorderRequest != this.reorderRequest) {
                                    return;
                                }
                                if (!this.preservingOrder) {
                                    this.reorder(false);
                                    return;
                                }
                                if (confirmationError != null) {
                                    this.finishInteractionSync();
                                    return;
                                }
                                if (!currentOrder.equals(confirmedOrder) || !this.applyPreservedSyncResults(results)) {
                                    if (attempt < StorageScreen.MAX_PRESERVED_SYNC_ATTEMPTS) {
                                        this.syncPreservedOrder(attempt + 1);
                                    } else {
                                        this.reorder(false);
                                    }
                                    return;
                                }
                                this.orderVersion = this.version;
                                this.scrollRow = Math.clamp(this.scrollRow, 0, this.getMaxScrollRow());
                                this.finishInteractionSync();
                            },
                            this.screen.callbackExecutor()
                        );
                    },
                    this.screen.callbackExecutor()
                );
            },
            this.screen.callbackExecutor()
        );
    }

    private CompletableFuture<List<StorageServerStub.SyncResult>> syncSlots(IntList slots) {
        List<CompletableFuture<StorageServerStub.SyncResult>> requests = new ArrayList<>();
        for (int start = 0; start < slots.size(); start += StorageServerStub.CONTENTS_PAGE_SIZE) {
            int end = Math.min(start + StorageServerStub.CONTENTS_PAGE_SIZE, slots.size());
            IntArrayList batch = new IntArrayList(end - start);
            for (int index = start; index < end; index++) {
                batch.add(slots.getInt(index));
            }
            requests.add(StorageClientStub.sync(this.screen.sourcePos, batch));
        }
        if (requests.isEmpty()) {
            requests.add(StorageClientStub.sync(this.screen.sourcePos, new IntArrayList()));
        }
        return CompletableFuture.allOf(requests.toArray(CompletableFuture<?>[]::new))
            .thenApply(_ -> requests.stream().map(CompletableFuture::join).toList());
    }

    private IntList getVisibleSlots(IntList order, int scrollRow) {
        int firstOrderIndex = scrollRow * StorageScreen.STORAGE_COLUMNS;
        int endOrderIndex = Math.min(firstOrderIndex + StorageScreen.VISIBLE_STORAGE_SLOTS, order.size());
        IntArrayList slots = new IntArrayList(endOrderIndex - firstOrderIndex);
        for (int orderIndex = firstOrderIndex; orderIndex < endOrderIndex; orderIndex++) {
            slots.add(order.getInt(orderIndex));
        }
        return slots;
    }

    private void applySyncResult(StorageServerStub.SyncResult result) {
        this.version = result.version();
        this.screen.craftPanel.noticeContentsVersion();
        this.fullness = result.fullness();
        this.screen.fluidView.fluids = result.fluids();
        this.screen.fluidView.appendMissingFluidSlots();
        for (StorageServerStub.StackUpdate update : result.updates()) {
            if (update.stack().isEmpty()) {
                if (this.contents.containsKey(update.index())) {
                    // 数量暂时变为零时保留槽位映射，以便增量同步后按原位置显示。
                    this.emptySlots.add(update.index());
                }
            } else {
                this.contents.put(update.index(), update.stack());
                this.counts.put(update.index(), update.count());
                this.emptySlots.remove(update.index());
            }
        }
    }

    private boolean applySyncResults(List<StorageServerStub.SyncResult> results) {
        if (this.hasInconsistentVersion(results)) {
            return false;
        }
        results.forEach(this::applySyncResult);
        return true;
    }

    private boolean applyReorderedSyncResults(List<StorageServerStub.SyncResult> results) {
        if (this.hasInconsistentVersion(results)) {
            return false;
        }
        this.contents.clear();
        this.counts.clear();
        this.emptySlots.clear();
        results.forEach(this::applySyncResult);
        return true;
    }

    private boolean applyPreservedSyncResults(List<StorageServerStub.SyncResult> results) {
        if (this.hasInconsistentVersion(results)) {
            return false;
        }

        Map<ItemResource, Integer> logicalSlots = new HashMap<>();
        for (int logicalSlot : this.order) {
            if (logicalSlot >= StorageScreen.FLUID_SLOT_BASE) {
                continue;
            }
            UnlimitedItemStack stack = this.contents.get(logicalSlot);
            logicalSlots.put(ItemResource.of(stack.toStack()), logicalSlot);
            this.emptySlots.add(logicalSlot);
        }
        this.serverSlots.clear();

        for (StorageServerStub.SyncResult result : results) {
            this.version = result.version();
            this.screen.craftPanel.noticeContentsVersion();
            this.fullness = result.fullness();
            this.screen.fluidView.fluids = result.fluids();
            this.screen.fluidView.appendMissingFluidSlots();
            for (StorageServerStub.StackUpdate update : result.updates()) {
                if (update.stack().isEmpty()) {
                    continue;
                }
                ItemResource resource = ItemResource.of(update.stack().toStack());
                Integer logicalSlot = logicalSlots.get(resource);
                if (logicalSlot == null) {
                    logicalSlot = this.nextLogicalSlot++;
                    logicalSlots.put(resource, logicalSlot);
                    this.order.add(logicalSlot.intValue());
                }
                this.contents.put(logicalSlot.intValue(), update.stack());
                this.counts.put(logicalSlot.intValue(), update.count());
                this.emptySlots.remove(logicalSlot.intValue());
                this.serverSlots.put(logicalSlot.intValue(), update.index());
            }
        }

        if (this.nbtFolded) {
            this.rebuildFoldedGroups(true);
        } else {
            this.displayOrder = this.screen.sidebar.applySearchFilter(new IntArrayList(this.order));
        }
        this.remappedOrder = true;
        return true;
    }

    private boolean hasInconsistentVersion(List<StorageServerStub.SyncResult> results) {
        long syncedVersion = results.getFirst().version();
        return syncedVersion < this.version
            || results.stream().anyMatch(result -> result.version() != syncedVersion);
    }

    private void resetServerSlots(IntList slots) {
        this.serverSlots.clear();
        this.nextLogicalSlot = 0;
        this.remappedOrder = false;
        for (int slot : slots) {
            if (slot >= StorageScreen.FLUID_SLOT_BASE) {
                continue;
            }
            this.serverSlots.put(slot, slot);
            this.nextLogicalSlot = Math.max(this.nextLogicalSlot, slot + 1);
        }
    }

    private boolean hasContents(IntList slots) {
        for (int slot : slots) {
            if (slot < StorageScreen.FLUID_SLOT_BASE && !this.contents.containsKey(slot)) {
                return false;
            }
        }
        return true;
    }

    private void finishInteractionSync() {
        if (this.screen.interactionSyncPending) {
            this.screen.interactionSyncPending = false;
            if (this.screen.takePrediction != null && !this.screen.takePrediction.isPending()) {
                this.screen.takePrediction = null;
            }
            this.screen.interactionPending = this.screen.craftPanel.craftingPrediction.isPending() || this.screen.takePrediction != null;
            if (this.screen.craftPanel.craftingCloseRequested && !this.screen.interactionPending) {
                this.screen.craftPanel.craftingCloseRequested = false;
                this.screen.onClose();
            }
        }
    }

    private void rebuildDisplayOrder(boolean foldNbt) {
        this.nbtFolded = foldNbt;
        this.foldedContents.clear();
        this.foldedCounts.clear();
        if (!foldNbt) {
            this.foldedGroups = List.of();
            this.displayOrder = this.screen.sidebar.applySearchFilter(new IntArrayList(this.order));
            return;
        }

        this.rebuildFoldedGroups(false);
    }

    private void rebuildFoldedGroups(boolean preserveRepresentatives) {
        List<IntList> groups = new ArrayList<>();
        Map<Item, IntList> groupsByItem = new HashMap<>();
        for (int slot : this.order) {
            UnlimitedItemStack stack = this.contents.getOrDefault(slot, UnlimitedItemStack.EMPTY);
            if (stack.isEmpty()) {
                continue;
            }
            IntList group = groupsByItem.get(stack.getItem());
            if (group == null) {
                group = new IntArrayList();
                groupsByItem.put(stack.getItem(), group);
                groups.add(group);
            }
            group.add(slot);
        }
        this.foldedGroups = groups;
        this.rebuildFoldedDisplay(preserveRepresentatives);
    }

    private void rebuildFoldedDisplay(boolean preserveRepresentatives) {
        IntArrayList foldedOrder = new IntArrayList(this.foldedGroups.size());
        this.foldedContents.clear();
        this.foldedCounts.clear();
        for (int groupIndex = 0; groupIndex < this.foldedGroups.size(); groupIndex++) {
            IntList group = this.foldedGroups.get(groupIndex);
            int representative = group.getInt(0);
            if (preserveRepresentatives && groupIndex < this.displayOrder.size()) {
                int previousRepresentative = this.displayOrder.getInt(groupIndex);
                if (group.contains(previousRepresentative)) {
                    representative = previousRepresentative;
                }
            }

            long count = 0;
            boolean foundNonEmpty = preserveRepresentatives && this.getStoredCount(representative) > 0;
            for (int slot : group) {
                long slotCount = this.getStoredCount(slot);
                count += slotCount;
                if (!foundNonEmpty && slotCount > 0) {
                    representative = slot;
                    foundNonEmpty = true;
                }
            }

            UnlimitedItemStack stack = Objects.requireNonNull(this.contents.get(representative));
            UnlimitedItemStack folded = stack.copy();
            folded.setCount((int) Math.max(Math.min(count, Integer.MAX_VALUE), 1));
            foldedOrder.add(representative);
            this.foldedContents.put(representative, folded);
            this.foldedCounts.put(representative, count);
        }
        this.displayOrder = this.screen.sidebar.applySearchFilter(this.screen.fluidView.appendFluidSlots(foldedOrder));
    }

    UnlimitedItemStack getDisplayedStack(int slot) {
        Int2ObjectMap<UnlimitedItemStack> displayedContents = this.nbtFolded ? this.foldedContents : this.contents;
        return displayedContents.getOrDefault(slot, UnlimitedItemStack.EMPTY);
    }

    private long getDisplayedCapacity(int slot, UnlimitedItemStack stack) {
        StorageServerStub.Capacity capacity = this.capacity;
        if (capacity == null || capacity.typeLimit() == Integer.MAX_VALUE) {
            return -1;
        }
        if (this.nbtFolded) {
            return this.foldedGroups.stream()
                .filter(group -> group.contains(slot))
                .flatMapToInt(IntList::intStream)
                .mapToLong(index -> TypeLimitItemStacksResourceHandler.computeCount(
                    Objects.requireNonNull(this.contents.get(index)), capacity.spaceSize()
                ))
                .sum();
        }
        return TypeLimitItemStacksResourceHandler.computeCount(stack, capacity.spaceSize());
    }

    private long getDisplayedCount(int slot, UnlimitedItemStack stack) {
        long count = this.nbtFolded ? this.foldedCounts.get(slot) : this.getStoredCount(slot);
        return Math.max(0, count - (this.screen.takePrediction == null ? 0 : this.screen.takePrediction.taken(slot)));
    }

    long getStoredCount(int slot) {
        return this.emptySlots.contains(slot) ? 0 : this.counts.get(slot);
    }

    void refreshMetadata() {
        if (this.screen.preview != null) {
            return;
        }
        if (this.metadataPending || this.screen.takePrediction != null) {
            return;
        }
        this.metadataPending = true;
        final int request = ++this.metadataRequest;
        final long contentsRequest = ++this.screen.craftPanel.contentsMetadataRequest;
        this.metadataCooldown = StorageScreen.METADATA_REFRESH_INTERVAL;
        StorageClientStub.loadMetadata(this.screen.sourcePos).whenCompleteAsync(
            (metadata, error) -> {
                if (request != this.metadataRequest) {
                    return;
                }
                this.metadataPending = false;
                if (error != null) {
                    return;
                }
                if (!Objects.equals(this.storageId, metadata.storageId())) {
                    this.storageId = metadata.storageId();
                    this.reorderRequest++;
                    this.syncRequest++;
                    this.orderLoaded = false;
                    this.version = -1;
                    this.order.clear();
                    this.contents.clear();
                    this.counts.clear();
                    this.emptySlots.clear();
                    this.serverSlots.clear();
                    this.rebuildDisplayOrder(this.nbtFolded);
                    this.scrollRow = 0;
                }
                this.screen.craftPanel.acceptContentsMetadata(metadata, contentsRequest);
                this.fullness = metadata.fullness();
                this.capacity = metadata.capacity();
                if (!this.orderLoaded || metadata.orderVersion() != this.orderVersion) {
                    this.orderVersion = metadata.orderVersion();
                    if (this.preservingOrder) {
                        this.syncPreservedOrder();
                    } else {
                        this.reorder(false);
                    }
                } else if (metadata.version() != this.version) {
                    this.syncVisible();
                }
            },
            this.screen.callbackExecutor()
        );
    }

    int getMaxScrollRow() {
        return this.getMaxScrollRow(this.displayOrder);
    }

    int getMaxScrollRow(IntList order) {
        return Math.max(
            0,
            Math.ceilDiv(order.size(), StorageScreen.STORAGE_COLUMNS) - StorageScreen.STORAGE_ROWS
        );
    }
}
