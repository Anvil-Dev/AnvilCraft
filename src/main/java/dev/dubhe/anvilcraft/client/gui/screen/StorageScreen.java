package dev.dubhe.anvilcraft.client.gui.screen;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import dev.anvilcraft.lib.v2.ui.flexible.FlyoutRenderer;
import dev.anvilcraft.lib.v2.ui.flexible.PointerDirection;
import dev.anvilcraft.lib.v2.util.MathUtil;
import dev.anvilcraft.lib.v2.util.UnlimitedItemStack;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.api.StoragePortManager;
import dev.dubhe.anvilcraft.block.container.storage.CrateBlock;
import dev.dubhe.anvilcraft.block.container.storage.ShulkerContainerBlock;
import dev.dubhe.anvilcraft.building.StoragePreviewSnapshot;
import dev.dubhe.anvilcraft.client.gui.component.TexturedButton;
import dev.dubhe.anvilcraft.client.rpc.SettingClientStub;
import dev.dubhe.anvilcraft.client.rpc.StorageClientStub;
import dev.dubhe.anvilcraft.client.support.StorageCraftingPrediction;
import dev.dubhe.anvilcraft.client.support.StorageTakePrediction;
import dev.dubhe.anvilcraft.constant.Constant;
import dev.dubhe.anvilcraft.constant.SharedTextures;
import dev.dubhe.anvilcraft.integration.StorageRecipeTransferPlan;
import dev.dubhe.anvilcraft.integration.polymorph.StoragePolymorphBridge;
import dev.dubhe.anvilcraft.rpc.StorageInput;
import dev.dubhe.anvilcraft.rpc.StorageServerStub;
import dev.dubhe.anvilcraft.saved.setting.PlayerSetting;
import dev.dubhe.anvilcraft.saved.setting.mode.SearchMode;
import dev.dubhe.anvilcraft.util.FormattingUtil;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.ItemDecoratorHandler;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.fluids.FluidInstance;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.item.ItemResource;
import org.joml.Vector2i;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/** 协调仓储界面布局、输入和背包交互，子组件共用同一玩家与容器会话。 */
public class StorageScreen extends AbstractContainerScreen<StorageMenu> {
    private static final Identifier BACKGROUND = SharedTextures.bg("misc", "storage_station");
    private static final Identifier CRAFTING_BACKGROUND = SharedTextures.bg("misc", "storage_station_crafting");
    @Nullable StorageTakePrediction takePrediction;
    private CompletableFuture<Void> takeResponses = CompletableFuture.completedFuture(null);
    private boolean spacePressed;
    private static final Identifier FLIPPED_BACKGROUND = SharedTextures.bg("misc", "storage_station_flip");
    private static final Identifier FLIPPED_CRAFTING_BACKGROUND = SharedTextures.bg("misc", "storage_station_crafting_flip");
    boolean flipped;
    TexturedButton flipButton;
    private static final Identifier CAPACITY = SharedTextures.textureGui("misc/storage_station/capacity");
    static final Identifier PUT = SharedTextures.textureGui("misc/storage_station/put");
    static final Identifier TAKE = SharedTextures.textureGui("misc/storage_station/take");
    static final Identifier SLIDER = SharedTextures.textureGui("misc/storage_station/slider_big");
    private static final Identifier SLOT_HIGHLIGHT_BACK_SPRITE = Identifier.withDefaultNamespace("container/slot_highlight_back");
    private static final Identifier SLOT_HIGHLIGHT_FRONT_SPRITE = Identifier.withDefaultNamespace("container/slot_highlight_front");
    private static final Identifier SMALL_FONT = AnvilCraft.of("small");
    private static final int BG_WIDTH = 300;
    private static final int BG_HEIGHT = 222;
    static final FontDescription.Resource SLOT_FONT = new FontDescription.Resource(SMALL_FONT);
    static final int STORAGE_COLUMNS = 9;
    static final int STORAGE_ROWS = 6;
    static final int VISIBLE_STORAGE_SLOTS = StorageScreen.STORAGE_COLUMNS * StorageScreen.STORAGE_ROWS;
    static final int STORAGE_X = 114;
    static final int STORAGE_Y = 18;
    static final int SLOT_SIZE = 18;
    static final int SLIDER_X = 280;
    static final int SLIDER_Y = 18;
    static final int SLIDER_WIDTH = 12;
    static final int SLIDER_HEIGHT = 15;
    static final int SLIDER_TRACK_HEIGHT = 106;
    static final int METADATA_REFRESH_INTERVAL = 10;
    static final int MAX_PRESERVED_SYNC_ATTEMPTS = 3;
    static final int FLUID_SLOT_BASE = StoragePortManager.FLUID_SLOT_BASE;
    private static final int FLYOUT_PADDING = 2;

    /** 工具提示顶边相对鼠标的偏移与浮层之间的额外间距（像素）。 */
    private static final int TOOLTIP_TOP_OFFSET = 12;
    private static final int FLYOUT_GAP = 6;
    private static final FlyoutRenderer FLYOUT_RENDERER = StorageScreen.createFlyoutRenderer();
    final BlockPos sourcePos;
    final Player player;
    final @Nullable StoragePreviewSnapshot preview;
    private final @Nullable PlayerSetting previewSettings;
    private final boolean tracksOpenState;
    ItemStack carried = ItemStack.EMPTY;
    private Component flyoutMessage = Component.empty();
    int flyoutTimer = StorageScreen.flyoutTotalTicks();
    private int flyoutClickX;
    private int flyoutClickY;

    /** 浮窗是否锚定在点击处（失败提示）而非指向合成区（缺失工作台提示）。 */
    private boolean flyoutAtClick;

    /** 待显示提示的锚点，与文本一起提交到 flyoutClickX/Y。 */
    private int noticeAnchorX;
    private int noticeAnchorY;
    private int interactionRequest;
    boolean interactionPending;
    boolean interactionSyncPending;
    final IntSet quickCraftSlots = new IntOpenHashSet();
    final IntSet quickCraftInputs = new IntOpenHashSet();
    boolean quickCrafting;
    private boolean quickMoveDragging;
    private final IntSet quickMoveSlots = new IntOpenHashSet();
    private final IntSet pendingQuickMoveSlots = new IntOpenHashSet();
    private final IntSet storageQuickMoveSlots = new IntOpenHashSet();
    int quickCraftingButton;
    private int lastClickedInventorySlot = -1;
    private long lastInventoryClickTime;
    private int lastInventoryClickSlot = -1;
    private ItemStack lastQuickMoved = ItemStack.EMPTY;
    private int pickupAllSlot = -1;
    Component displayTitle;
    private int left;
    int top;
    final StorageCraftingPanel craftPanel = new StorageCraftingPanel(this);
    final StorageListView storageList = new StorageListView(this);
    final StorageFluidView fluidView = new StorageFluidView(this);
    final StorageSidebar sidebar = new StorageSidebar(this);

    static int flyoutTotalTicks() {
        return AnvilCraft.CLIENT_CONFIG.ui.storageFlyoutFadeInTicks
            + AnvilCraft.CLIENT_CONFIG.ui.storageFlyoutHoldTicks
            + AnvilCraft.CLIENT_CONFIG.ui.storageFlyoutFadeOutTicks;
    }

    private static FlyoutRenderer createFlyoutRenderer() {
        FlyoutRenderer renderer = new FlyoutRenderer();
        renderer.shaded1px();
        return renderer;
    }

    public StorageScreen(BlockPos sourcePos) {
        this(sourcePos, Objects.requireNonNull(Minecraft.getInstance().level).getBlockState(sourcePos).getBlock().getName());
    }

    public StorageScreen(BlockPos sourcePos, Component title) {
        this(Objects.requireNonNull(Minecraft.getInstance().player), sourcePos, title, null);
    }

    /** 预览界面使用隔离玩家与快照，不连接服务端存储或真实背包。 */
    public StorageScreen(Player player, BlockPos sourcePos, Component title, @Nullable StoragePreviewSnapshot preview) {
        super(new StorageMenu(player, sourcePos), player.getInventory(), title, BG_WIDTH, BG_HEIGHT);
        this.displayTitle = title;
        this.sourcePos = sourcePos;
        this.player = player;
        this.preview = preview;
        this.previewSettings = preview == null ? null : new PlayerSetting(player.registryAccess());
        this.storageList.serverSlots.defaultReturnValue(-1);
        this.tracksOpenState = preview == null && player.level().getBlockState(sourcePos).getBlock() instanceof ShulkerContainerBlock;
    }

    PlayerSetting viewSettings() {
        return this.previewSettings == null ? SettingClientStub.setting() : this.previewSettings;
    }

    public static void openScreen(BlockPos sourcePos) {
        Minecraft.getInstance().setScreenAndShow(new StorageScreen(sourcePos));
    }

    public static void openScreen(BlockPos sourcePos, Component title) {
        Minecraft.getInstance().setScreenAndShow(new StorageScreen(sourcePos, title));
    }

    @Override
    protected void init() {
        // Polymorph 会为本界面挂一个和候选格抢选择的小部件，必须赶在它创建之前屏蔽
        StoragePolymorphBridge.suppressWidget(StorageScreen.class);
        this.storageList.draggingStorageSlider = false;
        if (this.tracksOpenState) {
            StorageClientStub.setOpen(this.sourcePos, true);
        }
        this.flipped = this.viewSettings().storage().isFlipped();
        this.menu.setFlipped(this.flipped);
        this.left = (this.width - StorageScreen.BG_WIDTH) / 2;
        this.top = (this.height - StorageScreen.BG_HEIGHT) / 2;
        this.leftPos = this.left;
        this.topPos = this.top;
        this.remapTitleLabel();

        this.sidebar.init();
        this.craftPanel.initCraftingPanel();
        this.flipButton = this.addRenderableWidget(new TexturedButton(this.sx(280), this.top + 2, 11, 8,
            craftingTexture("flip"), 8, 11, 16, button -> {
                if (this.interactionPending || this.quickCrafting || this.quickMoveDragging) {
                    return;
                }
                SettingClientStub.updateFlipped(!this.flipped);
                this.rebuildWidgets();
            }));
        if (this.preview != null) {
            this.loadPreview();
        } else {
            this.storageList.refreshMetadata();
        }
    }

    private void loadPreview() {
        final StoragePreviewSnapshot snapshot = Objects.requireNonNull(this.preview);
        this.storageList.contents.clear();
        this.storageList.counts.clear();
        this.storageList.order.clear();
        int index = 0;
        for (var entry : snapshot.items()) {
            this.storageList.contents.put(index, new UnlimitedItemStack(ItemResource.of(entry.icon()), 1));
            this.storageList.counts.put(index, entry.count());
            this.storageList.order.add(index++);
        }
        this.fluidView.fluids = snapshot.fluids();
        for (int fluid = 0; fluid < this.fluidView.fluids.size(); fluid++) {
            this.storageList.order.add(FLUID_SLOT_BASE + fluid);
        }
        this.storageList.displayOrder = new IntArrayList(this.storageList.order);
        this.storageList.orderLoaded = true;
        this.storageList.capacity = snapshot.capacity();
        this.storageList.fullness = snapshot.fullness();
        this.children().forEach(child -> {
            if (child instanceof net.minecraft.client.gui.components.AbstractWidget widget) {
                widget.active = false;
            }
        });
    }

    @Override
    protected void containerTick() {
        if (this.preview != null) {
            return;
        }
        this.refreshTitle();
        this.flushQuickMoves();
        this.craftPanel.flushCraftingPickup();
        if (this.craftPanel.craftingCloseRequested && !this.interactionPending && this.craftPanel.queuedCraftingPickup == -2) {
            this.craftPanel.craftingCloseRequested = false;
            this.onClose();
            return;
        }
        if (this.flyoutTimer < StorageScreen.flyoutTotalTicks()) {
            this.flyoutTimer++;
        }
        if (this.storageList.metadataCooldown > 0) {
            this.storageList.metadataCooldown--;
        } else {
            this.storageList.refreshMetadata();
        }
    }

    @Override
    public Component getTitle() {
        return this.displayTitle;
    }

    private void remapTitleLabel() {
        this.titleLabelX = (StorageScreen.BG_WIDTH - 106 - this.font.width(this.displayTitle)) / 2 + (this.flipped ? 0 : 106);
    }

    private void refreshTitle() {
        if (this.minecraft.level == null) {
            return;
        }
        var state = this.minecraft.level.getBlockState(this.sourcePos);
        if (!(state.getBlock() instanceof CrateBlock)) {
            return;
        }
        Component title = CrateBlock.displayName(state);
        if (this.displayTitle.getContents().equals(title.getContents())) {
            return;
        }
        this.displayTitle = title;
        this.remapTitleLabel();
    }

    // 两个功能区整体换位，区块内部的控件与槽位顺序保持不变。
    int sx(int localX) {
        if (!this.flipped) {
            return this.left + localX;
        }
        return this.left + (localX < 106 ? localX + 194 : localX - 106);
    }

    static Identifier craftingTexture(String name) {
        return SharedTextures.textureGui("misc/storage_station/" + name);
    }

    @Override
    protected void slotClicked(@Nullable SlotWidget slotWidget, int slotId, int mouseButton, ContainerInput input) {
        // 本界面已发送容器操作，扩展组件不能再次发送同一点击。
    }

    public boolean isPreview() {
        return this.preview != null;
    }

    public boolean isCraftingUnlocked() {
        return this.craftPanel.isCraftingUnlocked();
    }

    public boolean canTransferRecipe() {
        return this.craftPanel.canTransferRecipe();
    }

    public Map<ItemResource, Long> getTransferMaterials() {
        return this.craftPanel.getTransferMaterials();
    }

    public List<StorageServerStub.FluidEntry> getTransferFluids() {
        return this.craftPanel.getTransferFluids();
    }

    public boolean hasUnfilteredContents() {
        return this.craftPanel.hasUnfilteredContents();
    }

    public void transferRecipe(boolean stonecutter, boolean maximum, StorageRecipeTransferPlan.Result plan, ItemStack result) {
        this.craftPanel.transferRecipe(stonecutter, maximum, plan, result);
    }

    public void transferRecipe(
        boolean stonecutter,
        boolean maximum,
        StorageRecipeTransferPlan.Result plan,
        ItemStack result,
        boolean incomplete
    ) {
        this.craftPanel.transferRecipe(stonecutter, maximum, plan, result, incomplete);
    }

    public boolean executeRecipe(
        StorageServerStub.CraftDestination destination,
        int maxBatches,
        boolean stonecutter,
        StorageRecipeTransferPlan.Result plan,
        ItemStack result
    ) {
        return this.craftPanel.executeRecipe(destination, maxBatches, stonecutter, plan, result);
    }

    private Identifier backgroundTexture() {
        if (this.flipped) {
            return this.craftPanel.craftingMode ? FLIPPED_CRAFTING_BACKGROUND : FLIPPED_BACKGROUND;
        }
        return this.craftPanel.craftingMode ? CRAFTING_BACKGROUND : BACKGROUND;
    }

    private static int dropMode(KeyEvent event) {
        if (!event.hasControlDown()) {
            return 0;
        }
        return event.hasShiftDown() ? 2 : 1;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        graphics.blit(
            GuiPipeline.TEXTURED,
            this.backgroundTexture(),
            this.left,
            this.top,
            0,
            0,
            StorageScreen.BG_WIDTH,
            StorageScreen.BG_HEIGHT,
            512,
            256
        );

        graphics.blit(
            GuiPipeline.TEXTURED,
            StorageScreen.CAPACITY,
            this.sx(106),
            this.top,
            0,
            0,
            Mth.ceil(194 * this.storageList.fullness),
            13,
            194,
            13
        );
        graphics.text(
            this.font,
            this.displayTitle,
            this.left + this.titleLabelX,
            this.top + Constant.SCREEN_TITLE_Y,
            0xFF404040,
            false
        );
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        this.storageList.extractStorageContents(graphics, mouseX, mouseY);
        this.extractPlayerInventory(graphics, mouseX, mouseY);
        if (this.craftPanel.craftingMode) {
            this.craftPanel.extractCraftingPanel(graphics, mouseX, mouseY, graphics.partialTicks());
        }
        for (var renderable : this.renderables) {
            renderable.extractRenderState(graphics);
        }
        NeoForge.EVENT_BUS.post(new ScreenEvent.Render.Foreground(this, graphics));
        this.extractCarriedItem(graphics);
        this.extractFlyout(graphics);
        this.storageList.extractStorageTooltip(graphics, mouseX, mouseY);
    }

    private void extractPlayerInventory(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        Inventory inv = this.player.getInventory();

        int y = this.top + 140 + 58;
        for (int column = 0; column < 9; column++) {
            int x = this.sx(114) + 18 * column;
            this.extractInventorySlot(graphics, inv, column, x, y, mouseX, mouseY);
        }

        for (int row = 0; row < 3; row++) {
            y = this.top + 140 + 18 * row;
            int slot = 9 + row * 9;
            for (int column = 0; column < 9; column++) {
                int x = this.sx(114) + 18 * column;
                this.extractInventorySlot(graphics, inv, slot++, x, y, mouseX, mouseY);
            }
        }
    }

    private void extractInventorySlot(GuiGraphicsExtractor graphics, Inventory inv, int slot, int x, int y, int mouseX, int mouseY) {
        boolean hovered = MathUtil.isInRange(mouseX, mouseY, x - 2, y - 2, x + 17, y + 17);
        if (hovered) {
            StorageScreen.drawSlotHighlight(graphics, x, y, false);
        }

        ItemStack stack = inv.getItem(slot);
        boolean quickCraftPreview = this.quickCrafting && this.quickCraftSlots.contains(this.getScreenSlot(slot));
        if (quickCraftPreview) {
            stack = this.getQuickCraftPreviewStack(slot);
            graphics.fill(x, y, x + 16, y + 16, -2130706433);
        }
        if (!stack.isEmpty()) {
            graphics.item(stack, x, y);
            graphics.itemDecorations(this.font, stack, x, y);
            if (hovered && this.carried.isEmpty()) {
                graphics.setTooltipForNextFrame(this.font, stack, mouseX, mouseY);
            }
        }

        if (hovered) {
            StorageScreen.drawSlotHighlight(graphics, x, y, true);
        }
    }

    @Override
    public void extractCarriedItem(GuiGraphicsExtractor graphics) {
        ItemStack renderedCarried = this.takePrediction == null ? this.craftPanel.craftingPrediction.carried(this.carried)
            : this.takePrediction.carried(this.carried);
        if (renderedCarried.isEmpty()) {
            return;
        }
        if (this.quickCrafting && this.quickCraftTargetCount() > 0) {
            int remaining = this.getQuickCraftRemaining();
            if (remaining == 0) {
                return;
            }
            renderedCarried = this.carried.copyWithCount(remaining);
        }
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        graphics.nextStratum();
        graphics.item(renderedCarried, mouseX - 8, mouseY - 8);
        graphics.itemDecorations(this.font, renderedCarried, mouseX - 8, mouseY - 8);
    }

    private ItemStack getQuickCraftPreviewStack(int inventorySlot) {
        Slot slot = this.player.inventoryMenu.getSlot(this.getScreenSlot(inventorySlot));
        int currentCount = slot.hasItem() ? slot.getItem().getCount() : 0;
        int maxCount = Math.min(this.carried.getMaxStackSize(), slot.getMaxStackSize(this.carried));
        int placedCount = AbstractContainerMenu.getQuickCraftPlaceCount(
            this.quickCraftTargetCount(),
            this.quickCraftingButton,
            this.carried
        );
        return this.carried.copyWithCount(Math.min(currentCount + placedCount, maxCount));
    }

    private int getQuickCraftRemaining() {
        if (this.quickCraftingButton == 2) {
            return this.carried.getCount();
        }
        int remaining = this.carried.getCount();
        for (int screenSlot : this.quickCraftSlots) {
            Slot slot = this.player.inventoryMenu.getSlot(screenSlot);
            int currentCount = slot.hasItem() ? slot.getItem().getCount() : 0;
            int maxCount = Math.min(this.carried.getMaxStackSize(), slot.getMaxStackSize(this.carried));
            int placedCount = AbstractContainerMenu.getQuickCraftPlaceCount(
                this.quickCraftTargetCount(),
                this.quickCraftingButton,
                this.carried
            );
            remaining -= Math.min(placedCount, maxCount - currentCount);
        }
        for (int input : this.quickCraftInputs) {
            ItemStack current = this.craftPanel.craftingDragInput(input);
            int placed = AbstractContainerMenu.getQuickCraftPlaceCount(
                this.quickCraftTargetCount(), this.quickCraftingButton, this.carried);
            remaining -= Math.min(placed, this.carried.getMaxStackSize() - current.getCount());
        }
        return Math.max(0, remaining);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (this.preview != null) {
            return false;
        }
        if (this.takePrediction != null) {
            @Nullable Integer slot = this.storageList.getStorageSlot(event.x(), event.y());
            if (slot != null && (event.button() == 0 || event.button() == 1) && event.hasShiftDown()) {
                this.takeStorageItem(slot, event.button(), true);
            }
            return true;
        }
        if (this.craftPanel.craftingPrediction.isPending()) {
            int result = this.craftPanel.craftingResultAt(event.x(), event.y());
            if (result >= 0 && (event.button() == 0 || event.button() == 1) && !event.hasShiftDown() && !this.isBulkActionDown()
                && !this.craftPanel.craftingCloseRequested) {
                this.craftPanel.takeCraftingResult(result == 0);
            }
            return true;
        }
        int lastClickedInventorySlot = this.lastClickedInventorySlot;
        this.lastClickedInventorySlot = -1;
        if (this.sidebar.search != null && (event.button() == 0 || event.button() == 1)) {
            boolean hovered = MathUtil.isInRange(event.x(), event.y(), this.sx(6), this.top + 6, this.sx(100), this.top + 16);
            this.sidebar.search.setFocused(hovered);
            this.setFocused(hovered ? this.sidebar.search : null);
        }

        if (event.button() == 0 && this.storageList.isOverStorageSlider(event.x(), event.y())) {
            this.storageList.draggingStorageSlider = true;
            this.storageList.dragStorageSlider(event.y());
            return true;
        }
        if (this.craftPanel.craftingMode && this.craftPanel.clickCraftingPanel(event)) {
            return true;
        }
        this.craftPanel.lastCraftingClickSlot = -1;
        if (event.button() == 1 && MathUtil.isInRange(event.x(), event.y(),
            this.sx(278), this.top + 139, this.sx(296), this.top + 159)) {
            this.deposit(this.fluidView.fluidPourButton() == 1, event.hasShiftDown());
            return true;
        }
        if (this.dispatchMouseClicked(event, doubleClick)) {
            return true;
        }

        if (event.button() == 0 || event.button() == 1) {
            Integer fluidSlot = this.fluidView.getFluidSlotAt(event.x(), event.y());
            if (fluidSlot != null && this.minecraft.gameMode != null) {
                if (event.button() != this.fluidView.fluidPourButton()) {
                    if (!this.carried.isEmpty()) {
                        this.interactWithStorage(fluidSlot, event.button(), StorageInput.PICKUP);
                    }
                    return true;
                }
                // 失败提示的锚点先记下，等提示真正返回时再与文本一起提交，避免旧提示先按新位置画一帧
                this.noticeAnchorX = (int) event.x();
                this.noticeAnchorY = (int) event.y();
                StorageInput action;
                if (event.hasShiftDown()) {
                    action = StorageInput.QUICK_MOVE_FROM_STORAGE;
                } else if (this.isBulkActionDown() && event.button() == 0 && this.carried.isEmpty()) {
                    action = StorageInput.QUICK_MOVE_STACKS_FROM_STORAGE;
                } else {
                    action = StorageInput.FLUID_BUCKET;
                }
                this.interactWithStorage(fluidSlot, event.button(), action);
                return true;
            }
            @Nullable Integer storageSlot = this.storageList.getStorageSlot(event.x(), event.y());
            if (storageSlot != null && this.minecraft.gameMode != null) {
                StorageInput action;
                if (event.hasShiftDown()) {
                    action = StorageInput.QUICK_MOVE_FROM_STORAGE;
                } else if (this.isBulkActionDown() && event.button() == 0 && this.carried.isEmpty()) {
                    action = StorageInput.QUICK_MOVE_STACKS_FROM_STORAGE;
                } else {
                    action = StorageInput.PICKUP;
                }
                this.interactWithStorage(storageSlot, event.button(), action);
                return true;
            }

            int slot = this.getInventorySlot(event.x(), event.y());
            if (slot == -1) {
                boolean insideGui = event.x() >= this.left && event.x() < this.left + StorageScreen.BG_WIDTH
                    && event.y() >= this.top && event.y() < this.top + StorageScreen.BG_HEIGHT;
                if (!insideGui && !this.interactionPending && this.minecraft.gameMode != null && !this.carried.isEmpty()) {
                    this.player.inventoryMenu.setCarried(this.carried);
                    this.minecraft.gameMode.handleContainerInput(
                        this.player.inventoryMenu.containerId,
                        -999,
                        event.button(),
                        ContainerInput.PICKUP,
                        this.player
                    );
                    this.carried = this.player.inventoryMenu.getCarried();
                    return true;
                }
                return false;
            }
            if (this.minecraft.gameMode == null) {
                return false;
            }
            this.lastClickedInventorySlot = slot;
            ItemStack clickedItem = this.player.getInventory().getItem(slot);
            if (!clickedItem.isEmpty()) {
                this.lastQuickMoved = clickedItem.copy();
            }
            if (this.isBulkActionDown()) {
                this.moveSameToStorage(slot, event.button() == this.fluidView.fluidPourButton());
                return true;
            }
            boolean inventoryDoubleClick = event.button() == 0 && this.isInventoryDoubleClick(slot);

            if (event.hasShiftDown()) {
                if (inventoryDoubleClick) {
                    int target = this.findInventorySlotWith(this.lastQuickMoved);
                    if (target >= 0) {
                        this.moveSameToStorage(target, this.fluidView.fluidPourButton() == 0);
                    }
                    return true;
                }
                if (event.button() == 0 && this.carried.isEmpty()) {
                    this.quickMoveDragging = true;
                    StorageClientStub.beginUndoGroup(this.sourcePos);
                    this.queueQuickMove(slot);
                } else {
                    this.interactWithStorage(slot, event.button(), StorageInput.QUICK_MOVE_TO_STORAGE);
                }
                return true;
            }

            if (!this.carried.isEmpty()) {
                if (inventoryDoubleClick && slot == lastClickedInventorySlot) {
                    this.pickupAllSlot = this.getScreenSlot(slot);
                    return true;
                }
                this.craftPanel.startCraftingDrag(event.button());
                return true;
            }

            this.player.inventoryMenu.setCarried(this.carried);
            this.minecraft.gameMode.handleContainerInput(
                this.player.inventoryMenu.containerId,
                this.getScreenSlot(slot),
                event.button(),
                ContainerInput.PICKUP,
                this.player
            );
            this.carried = this.player.inventoryMenu.getCarried();
            return true;
        } else if (event.button() == 2) {
            @Nullable Integer storageSlot = this.storageList.getStorageSlot(event.x(), event.y());
            if (
                storageSlot != null
                && this.player.hasInfiniteMaterials()
                && this.carried.isEmpty()
                && this.minecraft.options.keyPickItem.isActiveAndMatches(InputConstants.Type.MOUSE.getOrCreate(event.input()))
            ) {
                this.interactWithStorage(storageSlot, 0, StorageInput.CLONE);
                return true;
            }

            int slot = this.getScreenSlot();
            if (slot == -1 || this.minecraft.gameMode == null) {
                return false;
            }

            if (!this.minecraft.options.keyPickItem.isActiveAndMatches(InputConstants.Type.MOUSE.getOrCreate(event.input()))) {
                return false;
            }

            if (this.carried.isEmpty()) {
                this.minecraft.gameMode.handleContainerInput(
                    this.player.inventoryMenu.containerId,
                    slot,
                    0,
                    ContainerInput.CLONE,
                    this.player
                );
                this.carried = this.player.inventoryMenu.getCarried();
            } else if (this.player.hasInfiniteMaterials()) {
                this.craftPanel.startCraftingDrag(event.button());
            }
            return true;
        }

        return false;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (this.preview != null) {
            return false;
        }
        if (this.storageList.draggingStorageSlider) {
            if (event.button() == 0) {
                this.storageList.dragStorageSlider(event.y());
            }
            return true;
        }
        if (this.craftPanel.craftingPrediction.isPending() || this.takePrediction != null) {
            return true;
        }
        if (this.craftPanel.recipeDragging) {
            this.craftPanel.scrollCraftingRecipes(event.y());
            return true;
        }
        if (this.quickMoveDragging) {
            if (event.button() == 0 && event.hasShiftDown()) {
                this.quickMoveDrag(event.x(), event.y());
            }
            return true;
        }
        if (!this.quickCrafting || event.button() != this.quickCraftingButton || this.carried.isEmpty()) {
            return this.dispatchMouseDragged(event, dragX, dragY);
        }

        int inventorySlot = this.getInventorySlot(event.x(), event.y());
        if (inventorySlot != -1) {
            int screenSlot = this.getScreenSlot(inventorySlot);
            Slot slot = this.player.inventoryMenu.getSlot(screenSlot);
            if (
                (this.quickCraftingButton == 2 || this.carried.getCount() > this.quickCraftTargetCount())
                && AbstractContainerMenu.canItemQuickReplace(slot, this.carried, true)
                && slot.mayPlace(this.carried)
                && this.player.inventoryMenu.canDragTo(slot)
            ) {
                this.quickCraftSlots.add(screenSlot);
            }
        }
        if (this.craftPanel.craftingMode) {
            int input = this.craftPanel.craftingSlotAt(event.x(), event.y());
            if (input >= 0 && (this.quickCraftingButton == 2 || this.carried.getCount() > this.quickCraftTargetCount())
                && this.craftPanel.canDragIntoCrafting(input)) {
                this.quickCraftInputs.add(input);
            }
        }
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (this.preview != null) {
            return false;
        }
        if (event.button() == 0 && this.storageList.draggingStorageSlider) {
            this.storageList.draggingStorageSlider = false;
            return true;
        }
        if (this.craftPanel.craftingPrediction.isPending() || this.takePrediction != null) {
            return true;
        }
        if (this.craftPanel.recipeDragging) {
            this.craftPanel.recipeDragging = false;
            return true;
        }
        this.dispatchMouseReleased(event);
        if (this.craftPanel.doubleCraftingPickup >= 0) {
            int input = this.craftPanel.doubleCraftingPickup;
            this.craftPanel.doubleCraftingPickup = -1;
            this.craftPanel.pendingCraftingPickup = -1;
            if (event.button() == 0) {
                this.craftPanel.queuedCraftingPickup = input;
                this.craftPanel.flushCraftingPickup();
            }
            return true;
        }
        if (this.craftPanel.pendingCraftingPickup >= 0) {
            int input = this.craftPanel.pendingCraftingPickup;
            this.craftPanel.pendingCraftingPickup = -1;
            if (event.button() == this.craftPanel.pendingCraftingButton && !this.interactionPending) {
                this.craftPanel.performCrafting(input == 0
                    ? StorageClientStub.craftingPutStonecutterInput(this.sourcePos, event.button(), this.carried)
                    : StorageClientStub.craftingPutCraftingSlot(this.sourcePos, input - 1, event.button(), this.carried));
            }
            return true;
        }
        if (this.quickMoveDragging) {
            this.finishQuickMove();
            return true;
        }
        if (this.pickupAllSlot != -1) {
            if (event.button() == 0 && this.minecraft.gameMode != null) {
                this.player.inventoryMenu.setCarried(this.carried);
                this.minecraft.gameMode.handleContainerInput(
                    this.player.inventoryMenu.containerId,
                    this.pickupAllSlot,
                    0,
                    ContainerInput.PICKUP_ALL,
                    this.player
                );
                this.carried = this.player.inventoryMenu.getCarried();
                if (this.craftPanel.craftingMode && !this.carried.isEmpty()) {
                    this.craftPanel.queuedCraftingPickup = -1;
                    this.craftPanel.flushCraftingPickup();
                }
            }
            this.pickupAllSlot = -1;
            return true;
        }
        if (!this.quickCrafting) {
            return false;
        }

        if (event.button() == this.quickCraftingButton && this.minecraft.gameMode != null) {
            this.player.inventoryMenu.setCarried(this.carried);
            if (!this.quickCraftInputs.isEmpty()) {
                IntList inventory = new IntArrayList();
                for (int i = 0; i < Inventory.INVENTORY_SIZE; i++) {
                    if (this.quickCraftSlots.contains(this.getScreenSlot(i))) {
                        inventory.add(i);
                    }
                }
                this.craftPanel.performCrafting(StorageClientStub.craftingQuickCraft(this.sourcePos, event.button(),
                    new IntArrayList(this.quickCraftInputs), inventory, this.carried));
                this.craftPanel.finishCraftingDrag();
                return true;
            }
            int input = this.craftPanel.craftingMode ? this.craftPanel.craftingSlotAt(event.x(), event.y()) : -1;
            if (this.quickCraftSlots.isEmpty() && input >= 0 && event.button() != 2) {
                this.craftPanel.performCrafting(input == 0
                    ? StorageClientStub.craftingPutStonecutterInput(this.sourcePos, event.button(), this.carried)
                    : StorageClientStub.craftingPutCraftingSlot(this.sourcePos, input - 1, event.button(), this.carried));
                this.craftPanel.finishCraftingDrag();
                return true;
            }
            if (this.quickCraftSlots.isEmpty()) {
                int inventorySlot = this.getInventorySlot(event.x(), event.y());
                if (inventorySlot != -1) {
                    this.minecraft.gameMode.handleContainerInput(
                        this.player.inventoryMenu.containerId,
                        this.getScreenSlot(inventorySlot),
                        event.button(),
                        ContainerInput.PICKUP,
                        this.player
                    );
                }
            } else {
                this.quickCraftToSlots(event.button());
            }
            this.carried = this.player.inventoryMenu.getCarried();
        }

        this.craftPanel.finishCraftingDrag();
        return true;
    }

    private void queueQuickMove(int slot) {
        if (slot >= 0 && this.quickMoveSlots.add(slot)) {
            this.pendingQuickMoveSlots.add(slot);
        }
    }

    public void quickMoveDrag(double mouseX, double mouseY) {
        @Nullable Integer storageSlot = this.storageList.getStorageSlot(mouseX, mouseY);
        if (storageSlot != null && storageSlot >= 0) {
            int key = -1 - storageSlot;
            if (this.quickMoveSlots.add(key)) {
                this.storageQuickMoveSlots.add(storageSlot.intValue());
            } else {
                this.quickMoveSlots.remove(key);
                this.storageQuickMoveSlots.remove(storageSlot.intValue());
            }
            return;
        }
        this.queueQuickMove(this.getInventorySlot(mouseX, mouseY));
    }

    private boolean isInventoryDoubleClick(int slot) {
        long now = System.currentTimeMillis();
        boolean quick = slot == this.lastInventoryClickSlot && now - this.lastInventoryClickTime < 250L;
        this.lastInventoryClickSlot = slot;
        this.lastInventoryClickTime = now;
        return quick;
    }

    private int findInventorySlotWith(ItemStack sample) {
        if (sample.isEmpty()) {
            return -1;
        }
        for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
            if (ItemStack.isSameItemSameComponents(this.player.getInventory().getItem(slot), sample)) {
                return slot;
            }
        }
        return -1;
    }

    private void moveSameToStorage(int slot, boolean pour) {
        StorageClientStub.moveSameToStorage(this.sourcePos, slot, pour).thenAcceptAsync(changed -> {
            if (changed) {
                this.refreshAfterQuickMove();
            }
        }, this.screenExecutor);
    }

    private void flushQuickMoves() {
        if (!this.pendingQuickMoveSlots.isEmpty()) {
            IntList slots = new IntArrayList(this.pendingQuickMoveSlots);
            this.pendingQuickMoveSlots.clear();
            StorageClientStub.quickMoveToStorage(this.sourcePos, slots).thenAcceptAsync(changed -> {
                if (changed) {
                    this.refreshAfterQuickMove();
                }
            }, this.screenExecutor);
        }
        if (!this.storageQuickMoveSlots.isEmpty()) {
            IntList slots = new IntArrayList(this.storageQuickMoveSlots.size());
            for (int logicalSlot : this.storageQuickMoveSlots) {
                int serverSlot = this.storageList.serverSlots.get(logicalSlot);
                if (serverSlot >= 0 && serverSlot < StorageScreen.FLUID_SLOT_BASE) {
                    slots.add(serverSlot);
                }
            }
            this.storageQuickMoveSlots.clear();
            if (slots.isEmpty()) {
                return;
            }
            StorageClientStub.quickMoveFromStorage(this.sourcePos, slots).thenAcceptAsync(changed -> {
                if (changed) {
                    this.refreshAfterQuickMove();
                }
            }, this.screenExecutor);
        }
    }

    private void finishQuickMove() {
        this.quickMoveDragging = false;
        this.flushQuickMoves();
        StorageClientStub.endUndoGroup(this.sourcePos);
        this.quickMoveSlots.clear();
    }

    private void refreshAfterQuickMove() {
        if (this.storageList.preservingOrder) {
            this.interactionSyncPending = true;
            this.storageList.syncPreservedOrder();
        } else {
            this.storageList.reorder(false);
        }
    }

    @Override
    public void onClose() {
        if (this.preview != null) {
            return;
        }
        if (this.takePrediction == null && !this.craftPanel.craftingPrediction.isPending()
            && (this.interactionPending || this.craftPanel.queuedCraftingPickup >= -1)) {
            this.craftPanel.craftingCloseRequested = true;
            return;
        }
        this.minecraft.gui.popScreenLayer();
    }

    int quickCraftTargetCount() {
        return this.quickCraftSlots.size() + this.quickCraftInputs.size();
    }

    private void quickCraftToSlots(int button) {
        if (this.minecraft.gameMode == null) {
            return;
        }
        this.minecraft.gameMode.handleContainerInput(
            this.player.inventoryMenu.containerId,
            -999,
            AbstractContainerMenu.getQuickcraftMask(0, button),
            ContainerInput.QUICK_CRAFT,
            this.player
        );
        for (int slot : this.quickCraftSlots) {
            this.minecraft.gameMode.handleContainerInput(
                this.player.inventoryMenu.containerId,
                slot,
                AbstractContainerMenu.getQuickcraftMask(1, button),
                ContainerInput.QUICK_CRAFT,
                this.player
            );
        }
        this.minecraft.gameMode.handleContainerInput(
            this.player.inventoryMenu.containerId,
            -999,
            AbstractContainerMenu.getQuickcraftMask(2, button),
            ContainerInput.QUICK_CRAFT,
            this.player
        );
    }

    private void takeStorageItem(int slot, int button, boolean quickMove) {
        if (this.minecraft.gameMode == null || !this.storageList.orderLoaded || this.craftPanel.craftingCloseRequested) {
            return;
        }
        ItemStack expected = this.storageList.contents.getOrDefault(slot, UnlimitedItemStack.EMPTY).toStack();
        StorageTakePrediction prediction = this.takePrediction == null ? new StorageTakePrediction(quickMove) : this.takePrediction;
        if (!prediction.add(slot, expected, this.storageList.getStoredCount(slot), button, quickMove)) {
            return;
        }
        this.takePrediction = prediction;
        this.interactionPending = true;
        this.interactionSyncPending = false;
        this.storageList.reorderRequest++;
        this.storageList.syncRequest++;
        this.storageList.metadataRequest++;
        this.storageList.metadataPending = false;
        CompletableFuture<StorageServerStub.InteractionResult> operation;
        try {
            operation = StorageClientStub.takeStorageItem(this.sourcePos, this.storageList.serverSlots.get(slot), button, quickMove,
                expected.copyWithCount(1));
        } catch (RuntimeException error) {
            operation = CompletableFuture.failedFuture(error);
        }
        final var response = operation;
        this.takeResponses = this.takeResponses.handle((ignored, error) -> null)
            .thenCompose(ignored -> response.<Void>handleAsync((result, error) -> {
                prediction.acknowledge();
                if (prediction != this.takePrediction || this.minecraft.player != this.player) {
                    return null;
                }
                if (error == null) {
                    this.carried = result.carried();
                    this.player.inventoryMenu.setCarried(this.carried);
                    if (!quickMove && result.changed()) {
                        int taken = result.carried().getCount();
                        this.storageList.counts.put(slot, Math.max(0, this.storageList.getStoredCount(slot) - taken));
                        if (this.storageList.nbtFolded) {
                            this.storageList.foldedCounts.put(slot, Math.max(0, this.storageList.foldedCounts.get(slot) - taken));
                        }
                    }
                } else {
                    this.carried = this.player.inventoryMenu.getCarried();
                }
                if (!prediction.isPending()) {
                    if (!quickMove || this.craftPanel.craftingCloseRequested || error != null) {
                        this.takePrediction = null;
                        this.interactionPending = false;
                        if (this.craftPanel.craftingCloseRequested) {
                            this.craftPanel.craftingCloseRequested = false;
                            this.onClose();
                            return null;
                        }
                    }
                    this.interactionSyncPending = true;
                    if (this.storageList.preservingOrder) {
                        this.storageList.syncPreservedOrder();
                    } else {
                        this.storageList.reorder(false);
                    }
                }
                return null;
            }, this.minecraft)).exceptionallyAsync(error -> {
                if (prediction == this.takePrediction && this.minecraft.player == this.player) {
                    AnvilCraft.LOGGER.error("Failed to apply storage pickup response", error);
                    this.carried = this.player.inventoryMenu.getCarried();
                    this.interactionPending = prediction.isPending();
                    if (!prediction.isPending()) {
                        this.takePrediction = null;
                        this.interactionSyncPending = false;
                    }
                }
                return null;
            }, this.minecraft);
    }

    private void interactWithStorage(int slot, int button, StorageInput action) {
        if (slot >= 0 && slot < StorageScreen.FLUID_SLOT_BASE && (button == 0 || button == 1)
            && (action == StorageInput.QUICK_MOVE_FROM_STORAGE || action == StorageInput.PICKUP && this.carried.isEmpty())
            && (!this.interactionPending || this.takePrediction != null)) {
            this.takeStorageItem(slot, button, action == StorageInput.QUICK_MOVE_FROM_STORAGE);
            return;
        }
        if (this.minecraft.gameMode == null || this.interactionPending) {
            return;
        }
        this.interactionPending = true;
        this.player.inventoryMenu.setCarried(this.carried);
        int request = ++this.interactionRequest;
        int serverSlot = action == StorageInput.QUICK_MOVE_TO_STORAGE || slot >= StorageScreen.FLUID_SLOT_BASE
            ? slot : this.storageList.serverSlots.get(slot);
        StorageServerStub.@Nullable FluidEntry fluidEntry = slot >= StorageScreen.FLUID_SLOT_BASE
            ? this.fluidView.getFluidSlot(slot) : null;
        FluidStack fluidIdentity = fluidEntry == null ? FluidStack.EMPTY : fluidEntry.icon().copyWithAmount(FluidInstance.BUCKET_VOLUME);
        StorageClientStub.interact(this.sourcePos, serverSlot, button, action, fluidIdentity).whenCompleteAsync(
            (result, error) -> {
                if (request != this.interactionRequest || error != null) {
                    this.interactionPending = false;
                    return;
                }
                if (result.notice() != StorageServerStub.FluidNotice.NONE) {
                    this.showNotice(result.notice().text(), this.noticeAnchorX, this.noticeAnchorY);
                }
                this.carried = result.carried();
                this.player.inventoryMenu.setCarried(this.carried);
                if (result.changed()) {
                    if (this.storageList.preservingOrder) {
                        this.interactionSyncPending = true;
                        this.storageList.syncPreservedOrder();
                        return;
                    }
                    this.storageList.reorder(false);
                }
                this.interactionPending = false;
            },
            this.screenExecutor
        );
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (this.preview != null) {
            return false;
        }
        if (this.takePrediction != null) {
            return true;
        }
        if (this.craftPanel.craftingMode && MathUtil.isInRange(mouseX, mouseY, this.sx(39), this.top + 120, this.sx(101), this.top + 156)) {
            int rows = Math.max(0, (this.craftPanel.recipeGridIcons.size() + 2) / 3 - 2);
            this.craftPanel.recipeHead = Math.clamp(this.craftPanel.recipeHead / 3 - (int) Math.signum(scrollY), 0, rows) * 3;
            return true;
        }
        if (
            scrollY == 0
            || !MathUtil.isInRange(
                mouseX,
                mouseY,
                this.sx(StorageScreen.STORAGE_X) - 2,
                this.top + StorageScreen.SLIDER_Y,
                this.sx(StorageScreen.SLIDER_X) + StorageScreen.SLIDER_WIDTH,
                this.top + StorageScreen.STORAGE_Y + StorageScreen.STORAGE_ROWS * StorageScreen.SLOT_SIZE
            )
        ) {
            return this.getChildAt(mouseX, mouseY)
                .filter(child -> child.mouseScrolled(mouseX, mouseY, scrollX, scrollY)).isPresent();
        }

        int nextScrollRow = Math.clamp(
            this.storageList.scrollRow + (scrollY > 0 ? -1 : 1),
            0,
            this.storageList.getMaxScrollRow()
        );
        if (nextScrollRow != this.storageList.scrollRow) {
            this.storageList.scrollRow = nextScrollRow;
            if (!this.storageList.nbtFolded) {
                this.storageList.syncVisible();
            }
        }
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (this.preview != null) {
            return false;
        }
        if (
            this.isOrderPreserveKey(event.key())
            && (this.sidebar.search == null || !this.sidebar.search.isFocused())
            && !this.storageList.preservingOrder
        ) {
            this.storageList.preservingOrder = true;
            this.storageList.reorderRequest++;
            this.storageList.syncRequest++;
            if (this.interactionSyncPending) {
                this.storageList.syncPreservedOrder();
            }
        }
        if (this.craftPanel.craftingPrediction.isPending() || this.takePrediction != null) {
            if (event.key() == InputConstants.KEY_SPACE && AnvilCraft.CLIENT_CONFIG.controls.storageBulkActionKey.usesSpace()) {
                this.spacePressed = true;
            }
            if (event.key() == InputConstants.KEY_ESCAPE || this.minecraft.options.keyInventory.isActiveAndMatches(
                InputConstants.getKey(event))) {
                this.onClose();
            }
            return true;
        }

        if (this.sidebar.search != null && this.sidebar.search.isFocused()) {
            this.spacePressed = false;
            if (event.key() == InputConstants.KEY_ESCAPE) {
                this.sidebar.search.setFocused(false);
                this.setFocused(null);
                return true;
            }
            this.sidebar.search.keyPressed(event);
            return true;
        }

        if (event.hasControlDown() && event.key() == InputConstants.KEY_Z) {
            StorageClientStub.undo(this.sourcePos).thenAcceptAsync(result -> {
                if (result.changed()) {
                    this.refreshAfterQuickMove();
                }
            }, this.screenExecutor);
            return true;
        }
        if (event.key() == InputConstants.KEY_SPACE && AnvilCraft.CLIENT_CONFIG.controls.storageBulkActionKey.usesSpace()) {
            this.spacePressed = true;
            return true;
        }
        InputConstants.Key key = InputConstants.getKey(event);
        if (this.craftPanel.craftingMode && this.minecraft.options.keyDrop.isActiveAndMatches(key)) {
            if (this.interactionPending) {
                return true;
            }
            double mx = this.minecraft.mouseHandler.getScaledXPos(this.minecraft.getWindow());
            double my = this.minecraft.mouseHandler.getScaledYPos(this.minecraft.getWindow());
            int slot = this.craftPanel.craftingSlotAt(mx, my);
            if (slot >= 0) {
                this.craftPanel.performCrafting(StorageClientStub.craftingThrowSlot(this.sourcePos, slot, event.hasControlDown()));
                return true;
            }
            int result = this.craftPanel.craftingResultAt(mx, my);
            if (result >= 0) {
                this.craftPanel.performCrafting(
                    StorageClientStub.craftingThrowResult(this.sourcePos, result == 0, event.hasControlDown()), result == 0);
                return true;
            }
        }
        if (!this.minecraft.options.keyDrop.isActiveAndMatches(key) && super.keyPressed(event)) {
            return true;
        } else if (this.minecraft.options.keyInventory.isActiveAndMatches(key)) {
            this.onClose();
            return true;
        } else {
            @Nullable Integer storageSlot = this.storageList.getStorageSlot();
            if (storageSlot != null && this.minecraft.gameMode != null) {
                if (this.minecraft.options.keyPickItem.isActiveAndMatches(key)) {
                    this.interactWithStorage(storageSlot, 0, StorageInput.CLONE);
                    return true;
                } else if (this.minecraft.options.keyDrop.isActiveAndMatches(key)) {
                    this.interactWithStorage(storageSlot, dropMode(event), StorageInput.THROW);
                    return true;
                }
            }

            int hoveredSlot = this.getInventorySlot();
            if (hoveredSlot == -1 || this.minecraft.gameMode == null) {
                return false;
            }

            // 快捷键已在本界面处理，阻止事件继续传递。
            boolean handled = this.checkHotbarKeyPressed(event);
            if (!Objects.requireNonNull(this.minecraft.player).getInventory().getItem(hoveredSlot).isEmpty()) {
                hoveredSlot = this.getScreenSlot(hoveredSlot);
                if (this.minecraft.options.keyDrop.isActiveAndMatches(key)) {
                    this.minecraft.gameMode.handleContainerInput(
                        this.player.inventoryMenu.containerId,
                        hoveredSlot,
                        event.hasControlDown() ? 1 : 0,
                        ContainerInput.THROW,
                        this.player
                    );
                    handled = true;
                }
            } else if (this.minecraft.options.keyDrop.isActiveAndMatches(key)) {
                // 鼠标未悬停物品时按丢弃键，不能误丢快捷栏中的物品。
                handled = true;
            }

            return handled;
        }
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        if (this.preview != null) {
            return false;
        }
        if (event.key() == InputConstants.KEY_SPACE) {
            this.spacePressed = false;
        }
        if (
            this.isOrderPreserveKey(event.key())
            && !event.hasShiftDown()
            && !this.isBulkActionDown()
            && this.storageList.preservingOrder
        ) {
            this.storageList.preservingOrder = false;
            this.storageList.reorder(false);
            return true;
        }
        if (event.key() == InputConstants.KEY_SPACE && AnvilCraft.CLIENT_CONFIG.controls.storageBulkActionKey.usesSpace()) {
            return true;
        }
        return super.keyReleased(event);
    }

    protected boolean checkHotbarKeyPressed(KeyEvent event) {
        int hoveredSlot = this.getScreenSlot();
        if (hoveredSlot == -1 || this.minecraft.gameMode == null) {
            return false;
        }

        InputConstants.Key key = InputConstants.getKey(event);
        if (this.carried.isEmpty()) {
            if (this.minecraft.options.keySwapOffhand.isActiveAndMatches(key)) {
                this.minecraft.gameMode.handleContainerInput(
                    this.player.inventoryMenu.containerId,
                    hoveredSlot,
                    40,
                    ContainerInput.SWAP,
                    this.player
                );
                return true;
            }
            for (int i = 0; i < 9; i++) {
                if (this.minecraft.options.keyHotbarSlots[i].isActiveAndMatches(key)) {
                    this.minecraft.gameMode.handleContainerInput(
                        this.player.inventoryMenu.containerId,
                        hoveredSlot,
                        i,
                        ContainerInput.SWAP,
                        this.player
                    );
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public void added() {
        this.interactionPending = this.craftPanel.craftingPrediction.isPending() || this.takePrediction != null;
        this.interactionSyncPending = false;
        this.carried = this.player.inventoryMenu.getCarried();
        if (this.craftPanel.craftingMode && this.craftPanel.craftingAutoFill != null) {
            this.craftPanel.refreshCrafting();
        }
    }

    @Override
    public void removed() {
        if (this.preview != null) {
            return;
        }
        this.storageList.draggingStorageSlider = false;
        this.takePrediction = null;
        this.takeResponses = CompletableFuture.completedFuture(null);
        this.craftPanel.craftingPrediction = new StorageCraftingPrediction();
        this.craftPanel.craftingResponses = CompletableFuture.completedFuture(null);
        this.craftPanel.craftingCloseRequested = false;
        this.craftPanel.craftingLoaded = false;
        this.craftPanel.pendingCraftingPickup = -1;
        this.craftPanel.doubleCraftingPickup = -1;
        this.craftPanel.queuedCraftingPickup = -2;
        this.craftPanel.craftingRequest++;
        this.craftPanel.batchRequest++;
        StorageClientStub.craftingSetLastOpened(this.sourcePos, this.craftPanel.craftingMode);
        if (this.quickMoveDragging && this.minecraft.player != null) {
            this.finishQuickMove();
        }
        this.storageList.reorderRequest++;
        this.storageList.syncRequest++;
        this.storageList.metadataRequest++;
        this.storageList.metadataPending = false;
        if (this.tracksOpenState && this.minecraft.player != null) {
            StorageClientStub.setOpen(this.sourcePos, false);
        }
        if (this.minecraft.player == this.player) {
            StorageClientStub.returnCarriedToInventory(this.sourcePos);
        }
        this.carried = ItemStack.EMPTY;
        if (this.viewSettings().storage().getSearch() == SearchMode.CLEAR) {
            SettingClientStub.update("");
        }
        super.removed();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean isInGameUi() {
        return true;
    }

    private boolean dispatchMouseClicked(MouseButtonEvent event, boolean doubleClick) {
        var child = this.getChildAt(event.x(), event.y());
        if (child.isEmpty()) {
            return false;
        }
        var widget = child.get();
        if (widget.mouseClicked(event, doubleClick) && widget.shouldTakeFocusAfterInteraction()) {
            this.setFocused(widget);
            if (event.button() == 0) {
                this.setDragging(true);
            }
        }
        return true;
    }

    private void dispatchMouseReleased(MouseButtonEvent event) {
        if (event.button() == 0 && this.isDragging()) {
            this.setDragging(false);
            if (this.getFocused() != null) {
                this.getFocused().mouseReleased(event);
            }
        }
    }

    private boolean dispatchMouseDragged(MouseButtonEvent event, double dx, double dy) {
        return this.getFocused() != null && this.isDragging() && event.button() == 0
            && this.getFocused().mouseDragged(event, dx, dy);
    }

    @Override
    public @Nullable Slot getRawHoveredSlot() {
        int index = this.getScreenSlot();
        return index < 0 ? null : this.menu.getSlot(index);
    }

    public int getLeftPos() {
        return this.left;
    }

    public int getTopPos() {
        return this.top;
    }

    public int getImageWidth() {
        return StorageScreen.BG_WIDTH;
    }

    public int getImageHeight() {
        return StorageScreen.BG_HEIGHT;
    }

    public @Nullable ItemStack getItemUnderMouse(double mouseX, double mouseY) {
        @Nullable ItemArea itemArea = this.getItemAreaData(mouseX, mouseY);
        return itemArea == null ? null : itemArea.stack().copy();
    }

    public @Nullable Rect2i getItemArea(double mouseX, double mouseY) {
        @Nullable ItemArea itemArea = this.getItemAreaData(mouseX, mouseY);
        return itemArea == null ? null : new Rect2i(itemArea.x(), itemArea.y(), 16, 16);
    }

    public @Nullable FluidStack getFluidUnderMouse(double mouseX, double mouseY) {
        return this.fluidView.getFluidUnderMouse(mouseX, mouseY);
    }

    private @Nullable ItemArea getItemAreaData(double mouseX, double mouseY) {
        if (this.craftPanel.craftingMode) {
            int slot = this.craftPanel.craftingSlotAt(mouseX, mouseY);
            if (slot >= 0) {
                ItemStack stack = slot == 0
                    ? this.craftPanel.crafting.stonecutterInput() : this.craftPanel.crafting.craftingInput().get(slot - 1);
                int x = slot == 0 ? 7 : 7 + (slot - 1) % 3 * 18;
                int y = slot == 0 ? 130 : 162 + (slot - 1) / 3 * 18;
                return stack.isEmpty() ? null : new ItemArea(stack, this.sx(x), this.top + y);
            }
            int result = this.craftPanel.craftingResultAt(mouseX, mouseY);
            if (result >= 0) {
                ItemStack stack = result == 1 ? this.craftPanel.craftingResult : this.craftPanel.stonecutterResult();
                if (stack.isEmpty()) {
                    return null;
                }
                return new ItemArea(stack, this.sx(83), this.top + (result == 0 ? 162 : 198));
            }
            for (int i = 0; i < 6 && i + this.craftPanel.recipeHead < this.craftPanel.recipeGridIcons.size(); i++) {
                int x = this.sx(39) + i % 3 * 18;
                int y = this.top + 120 + i / 3 * 18;
                if (MathUtil.isInRange(mouseX, mouseY, x, y, x + 18, y + 18)) {
                    ItemStack stack = this.craftPanel.recipeGridIcons.get(i + this.craftPanel.recipeHead);
                    return stack.isEmpty() ? null : new ItemArea(stack, x + 1, y);
                }
            }
        }
        int firstOrderIndex = this.storageList.scrollRow * StorageScreen.STORAGE_COLUMNS;
        for (int displayIndex = 0; displayIndex < StorageScreen.VISIBLE_STORAGE_SLOTS; displayIndex++) {
            int orderIndex = firstOrderIndex + displayIndex;
            int x = this.sx(StorageScreen.STORAGE_X)
                    + displayIndex % StorageScreen.STORAGE_COLUMNS * StorageScreen.SLOT_SIZE;
            int y = this.top + StorageScreen.STORAGE_Y
                    + displayIndex / StorageScreen.STORAGE_COLUMNS * StorageScreen.SLOT_SIZE;
            if (MathUtil.isInRange(mouseX, mouseY, x - 2, y - 2, x + 17, y + 17)) {
                if (orderIndex >= this.storageList.displayOrder.size()) {
                    return null;
                }
                UnlimitedItemStack stack = this.storageList.getDisplayedStack(this.storageList.displayOrder.getInt(orderIndex));
                return stack.isEmpty() ? null : new ItemArea(stack.toStack(), x, y);
            }
        }

        int inventorySlot = this.getInventorySlot(mouseX, mouseY);
        if (inventorySlot == -1) {
            return null;
        }
        ItemStack stack = this.player.getInventory().getItem(inventorySlot);
        if (stack.isEmpty()) {
            return null;
        }
        int x = this.sx(114) + 18 * (inventorySlot % 9);
        int y = inventorySlot < 9
                ? this.top + 140 + 58
                : this.top + 140 + 18 * ((inventorySlot - 9) / 9);
        return new ItemArea(stack, x, y);
    }

    private record ItemArea(ItemStack stack, int x, int y) {
    }

    public static void renderFluidIcon(GuiGraphicsExtractor graphics, Font font, StorageServerStub.FluidEntry entry, int x, int y) {
        StorageFluidView.renderFluidIcon(graphics, font, entry, x, y);
    }

    /**
     * 在指定位置显示一条提示浮窗，文本与锚点一起提交，避免旧提示按新位置多画一帧。
     */
    private void showNotice(Component message, int x, int y) {
        if (message.getString().isEmpty()) {
            return;
        }
        this.flyoutMessage = message;
        this.flyoutClickX = x;
        this.flyoutClickY = y;
        this.flyoutAtClick = true;
        this.flyoutTimer = 0;
    }

    /**
     * 显示「仓储内缺失工作台或切石机」浮窗，右对齐到合成区并落在合成按钮下方。
     */
    void showFlyout() {
        this.flyoutMessage = Component.translatable("tooltip.anvilcraft.storage.missing_workbench");
        this.flyoutAtClick = false;
        this.flyoutTimer = 0;
    }

    static void drawSlotHighlight(GuiGraphicsExtractor graphics, int x, int y, boolean front) {
        Identifier sprite = front ? SLOT_HIGHLIGHT_FRONT_SPRITE : SLOT_HIGHLIGHT_BACK_SPRITE;
        graphics.blitSprite(GuiPipeline.TEXTURED, sprite, x - 4, y - 4, 24, 24);
    }

    static void renderSlotCount(GuiGraphicsExtractor graphics, Font font, Component text, int color, int x, int y) {
        graphics.pose().pushMatrix();
        graphics.pose().translate(x + 17, y + 9);
        int width = font.width(text);
        if (width > 16) {
            graphics.pose().scale(0.75F, 0.75F);
            graphics.pose().translate(-1F, font.lineHeight * 0.25F - 0.25F);
        }
        graphics.text(font, text, -width, 0, color, true);
        graphics.pose().popMatrix();
    }

    private void extractFlyout(GuiGraphicsExtractor graphics) {
        int fadeIn = AnvilCraft.CLIENT_CONFIG.ui.storageFlyoutFadeInTicks;
        int fadeOut = AnvilCraft.CLIENT_CONFIG.ui.storageFlyoutFadeOutTicks;
        int hold = AnvilCraft.CLIENT_CONFIG.ui.storageFlyoutHoldTicks;
        int elapsed = this.flyoutTimer - fadeIn;
        float alpha;
        if (this.flyoutTimer < fadeIn) {
            alpha = this.flyoutTimer / (float) fadeIn;
        } else if (elapsed < hold) {
            alpha = 1F;
        } else if (fadeOut <= 0) {
            alpha = 0F;
        } else {
            alpha = 1F - (elapsed - hold) / (float) fadeOut;
        }
        if (alpha <= 0F) {
            return;
        }
        StorageScreen.FLYOUT_RENDERER.alpha(alpha);
        try (FlyoutRenderer.Scope scope = StorageScreen.FLYOUT_RENDERER.open()) {
            scope.graphics(graphics)
                .font(this.font)
                .text(this.flyoutMessage.copy().withColor(0xEE0000))
                .flexSize(StorageScreen.FLYOUT_PADDING);
            Vector2i size = Objects.requireNonNull(scope.resolveSize());
            int flyoutX;
            int flyoutY;
            if (this.flyoutAtClick) {
                // 点击处提示：贴近点击位置上方居中，并夹在窗口内
                flyoutX = Math.clamp(this.flyoutClickX - size.x / 2, 4, Math.max(4, this.width - size.x - 4));
                // 整体让开工具提示的顶边，否则底边会落进提示矩形内被盖住
                flyoutY = Math.max(
                    4,
                    this.flyoutClickY - StorageScreen.TOOLTIP_TOP_OFFSET - StorageScreen.FLYOUT_GAP - size.y
                );
                // 浮窗整体落在点击位置上方，指针贴下边指向点击点
                scope.pointer(
                    PointerDirection.DOWN,
                    Math.clamp((this.flyoutClickX - flyoutX - 5) / (float) Math.max(size.x - 10, 1), 0F, 1F)
                );
            } else {
                // 缺失工作台提示：右对齐到合成区，落在合成按钮下方，指针贴这个上边指向图标
                flyoutX = this.sx(296) - size.x;
                flyoutY = this.top + 219;
                // 砧库自本体上边内缩 2px 起、按指针左边缘在剩余长度上的位置摆放，指针宽 6px；
                // 由此反算百分比，使指针中心落在合成区图标中心 sx(286) 上
                scope.pointer(
                    PointerDirection.UP,
                    (this.sx(286) - flyoutX - 5) / (float) Math.max(size.x - 10, 1)
                );
            }
            graphics.nextStratum();
            scope.pos(flyoutX, flyoutY).render();
        }
    }

    private boolean isOrderPreserveKey(int keyCode) {
        var key = AnvilCraft.CLIENT_CONFIG.controls.storageBulkActionKey;
        return keyCode == InputConstants.KEY_LSHIFT || keyCode == InputConstants.KEY_RSHIFT
            || key.usesAlt() && (keyCode == InputConstants.KEY_LALT || keyCode == InputConstants.KEY_RALT)
            || key.usesSpace() && keyCode == InputConstants.KEY_SPACE;
    }

    boolean isBulkActionDown() {
        var key = AnvilCraft.CLIENT_CONFIG.controls.storageBulkActionKey;
        return key.usesAlt() && this.minecraft.hasAltDown() || key.usesSpace() && this.spacePressed;
    }

    void deposit(boolean pour, boolean all) {
        StorageClientStub.deposit(this.sourcePos, all, pour).thenAcceptAsync(result -> {
            if (result.changed()) {
                this.storageList.reorder(false);
            }
        }, this.screenExecutor);
    }

    private int getInventorySlot(double mouseX, double mouseY) {
        int y = this.top + 140 + 58;
        for (int column = 0; column < 9; column++) {
            int x = this.sx(114) + 18 * column;
            if (MathUtil.isInRange(mouseX, mouseY, x - 2, y - 2, x + 17, y + 17)) {
                return column;
            }
        }

        for (int row = 0; row < 3; row++) {
            y = this.top + 140 + 18 * row;
            int slot = 9 + row * 9;
            for (int column = 0; column < 9; column++) {
                int x = this.sx(114) + 18 * column;
                if (MathUtil.isInRange(mouseX, mouseY, x - 2, y - 2, x + 17, y + 17)) {
                    return slot;
                }
                slot++;
            }
        }
        return -1;
    }

    private int getInventorySlot() {
        Window window = this.minecraft.getWindow();
        MouseHandler handler = this.minecraft.mouseHandler;
        return this.getInventorySlot(handler.getScaledXPos(window), handler.getScaledYPos(window));
    }

    private int getScreenSlot(int invSlot) {
        return invSlot >= 0 && invSlot < 9 ? invSlot + 36 : invSlot;
    }

    private int getScreenSlot() {
        return this.getScreenSlot(this.getInventorySlot());
    }

    public static void itemDecorations(
        GuiGraphicsExtractor graphic,
        Minecraft minecraft,
        ItemStack stack,
        long count,
        int x,
        int y
    ) {
        if (stack.isEmpty()) {
            return;
        }

        graphic.pose().pushMatrix();
        if (stack.isBarVisible()) {
            int left = x + 2;
            int top = y + 13;
            graphic.fill(GuiPipeline.DEFAULT, left, top, left + 13, top + 2, -16777216);
            graphic.fill(GuiPipeline.DEFAULT, left, top, left + stack.getBarWidth(), top + 1, ARGB.opaque(stack.getBarColor()));
        }
        var decoratorHandler = ItemDecoratorHandler.of(stack);
        decoratorHandler.extractDecorations(graphic, minecraft.font, stack, x, y, true);
        LocalPlayer player = minecraft.player;
        float cooldown = player == null
                         ? 0F
                         : player.getCooldowns().getCooldownPercent(stack, minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(true));
        if (cooldown > 0F) {
            int top = y + Mth.floor(16F * (1F - cooldown));
            int bottom = top + Mth.ceil(16F * cooldown);
            graphic.fill(GuiPipeline.DEFAULT, x, top, x + 16, bottom, Integer.MAX_VALUE);
        }
        Component amount = Component.literal(FormattingUtil.toAbbrNum(count))
            .withStyle(style -> style.withFont(StorageScreen.SLOT_FONT));
        int color = count == 0 ? 0xFFFFAA00 : -1;
        StorageScreen.renderSlotCount(graphic, minecraft.font, amount, color, x, y);
        decoratorHandler.extractDecorations(graphic, minecraft.font, stack, x, y, false);
        graphic.pose().popMatrix();
    }

    <T extends GuiEventListener & Renderable & NarratableEntry> T addSectionWidget(T widget) {
        return this.addRenderableWidget(widget);
    }

    Executor callbackExecutor() {
        return this.screenExecutor;
    }

    Font contentFont() {
        return this.font;
    }

    void refreshWidgets() {
        this.rebuildWidgets();
    }
}
