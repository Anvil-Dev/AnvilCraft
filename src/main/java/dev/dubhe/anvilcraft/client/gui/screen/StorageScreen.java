package dev.dubhe.anvilcraft.client.gui.screen;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.Lists;
import com.google.common.math.LongMath;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import dev.anvilcraft.lib.v2.ui.flexible.FlyoutRenderer;
import dev.anvilcraft.lib.v2.ui.flexible.PointerDirection;
import dev.anvilcraft.lib.v2.util.MathUtil;
import dev.anvilcraft.lib.v2.util.UnlimitedItemStack;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.api.StoragePortManager;
import dev.dubhe.anvilcraft.api.itemhandler.unlimited.TypeLimitItemStacksResourceHandler;
import dev.dubhe.anvilcraft.block.container.storage.CrateBlock;
import dev.dubhe.anvilcraft.block.container.storage.ShulkerContainerBlock;
import dev.dubhe.anvilcraft.building.StoragePreviewSnapshot;
import dev.dubhe.anvilcraft.client.gui.component.SwitchableButton;
import dev.dubhe.anvilcraft.client.gui.component.TexturedButton;
import dev.dubhe.anvilcraft.client.gui.component.category.CategoryList;
import dev.dubhe.anvilcraft.client.rpc.SettingClientStub;
import dev.dubhe.anvilcraft.client.rpc.StorageClientStub;
import dev.dubhe.anvilcraft.client.support.FluidRenderHelper;
import dev.dubhe.anvilcraft.client.support.StorageCraftingPrediction;
import dev.dubhe.anvilcraft.client.support.StorageTakePrediction;
import dev.dubhe.anvilcraft.constant.Constant;
import dev.dubhe.anvilcraft.constant.SharedTextures;
import dev.dubhe.anvilcraft.integration.StorageJeiBridge;
import dev.dubhe.anvilcraft.integration.StorageRecipeTransferPlan;
import dev.dubhe.anvilcraft.integration.polymorph.StoragePolymorphBridge;
import dev.dubhe.anvilcraft.recipe.sync.RecipesRecord;
import dev.dubhe.anvilcraft.rpc.StorageInput;
import dev.dubhe.anvilcraft.rpc.StorageServerStub;
import dev.dubhe.anvilcraft.saved.setting.PlayerSetting;
import dev.dubhe.anvilcraft.saved.setting.StorageSetting;
import dev.dubhe.anvilcraft.saved.setting.mode.NbtDisplayMode;
import dev.dubhe.anvilcraft.saved.setting.mode.OrderMode;
import dev.dubhe.anvilcraft.saved.setting.mode.SearchMode;
import dev.dubhe.anvilcraft.saved.setting.mode.SortMode;
import dev.dubhe.anvilcraft.saved.storage.CraftingStorage;
import dev.dubhe.anvilcraft.util.FluidAmountUtil;
import dev.dubhe.anvilcraft.util.FormattingUtil;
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
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.neoforged.neoforge.client.ItemDecoratorHandler;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.fluids.FluidInstance;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.item.ItemResource;
import org.joml.Vector2i;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class StorageScreen extends AbstractContainerScreen<StorageMenu> {
    private static final Identifier BACKGROUND = SharedTextures.bg("misc", "storage_station");
    private static final Identifier CRAFTING_BACKGROUND = SharedTextures.bg("misc", "storage_station_crafting");
    private CraftingStorage crafting = CraftingStorage.EMPTY;
    private List<ItemStack> stonecutterRecipes = List.of();
    private ItemStack craftingResult = ItemStack.EMPTY;
    private List<CraftingChoice> craftingChoices = List.of();
    private int craftingSelected;
    private @Nullable Identifier syncedSelectedRecipe;
    private List<ItemStack> recipeGridIcons = List.of();
    private boolean recipeGridStonecutter;
    private boolean craftingMode;
    private boolean craftingLoaded;
    private boolean craftingAvailable;
    private boolean recipeTransferPending;
    private boolean recipeTransferCompleted;
    private Map<ItemResource, Long> unfilteredContents = Map.of();
    private List<StorageServerStub.FluidEntry> unfilteredFluids = List.of();
    private @Nullable UUID unfilteredStorageId;
    private @Nullable UUID requestedStorageId;
    private long unfilteredVersion = Long.MIN_VALUE;
    private long requestedContentsVersion = Long.MIN_VALUE;
    private long nextContentsMetadata;
    private int contentsRequest;
    private long contentsMetadataRequest;
    private long acceptedContentsMetadataRequest;
    private int metadataRequest;
    private boolean contentsPending;
    private boolean contentsMetadataPending;
    private int craftingRequest;
    private @Nullable StorageTakePrediction takePrediction;
    private CompletableFuture<Void> takeResponses = CompletableFuture.completedFuture(null);
    private StorageCraftingPrediction craftingPrediction = new StorageCraftingPrediction();
    private CompletableFuture<Void> craftingResponses = CompletableFuture.completedFuture(null);
    private int recipeHead;
    private boolean recipeDragging;
    private boolean spacePressed;
    private long craftingSoundTick = Long.MIN_VALUE;
    private int batchRequest;
    private final long[] craftingPop = new long[10];
    private SwitchableButton craftingAutoFill;
    private SwitchableButton craftingToStorage;
    private TexturedButton craftingClear;

    private static final Identifier FLIPPED_BACKGROUND = SharedTextures.bg("misc", "storage_station_flip");
    private static final Identifier FLIPPED_CRAFTING_BACKGROUND = SharedTextures.bg("misc", "storage_station_crafting_flip");
    private boolean flipped;
    private TexturedButton flipButton;

    private static final Identifier CAPACITY = SharedTextures.textureGui("misc/storage_station/capacity");
    private static final Identifier SEARCH_CLEAR = SharedTextures.textureGui("misc/storage_station/search_clear");
    private static final Identifier PUT = SharedTextures.textureGui("misc/storage_station/put");
    private static final Identifier TAKE = SharedTextures.textureGui("misc/storage_station/take");
    private static final Identifier SEARCH_RETENTION = SharedTextures.textureGui("misc/storage_station/search_retention");
    private static final Identifier SORT_COUNT = SharedTextures.textureGui("misc/storage_station/sort_by_number");
    private static final Identifier SORT_MOD = SharedTextures.textureGui("misc/storage_station/sort_by_mod");
    private static final Identifier SORT_NAME = SharedTextures.textureGui("misc/storage_station/sort_by_name");
    private static final Identifier SORT_COUNT_REVERSED = SharedTextures.textureGui("misc/storage_station/sort_by_number_reverse");
    private static final Identifier SORT_NAME_REVERSED = SharedTextures.textureGui("misc/storage_station/sort_by_name_reverse");
    private static final Identifier ORDER_SEQUENTIAL = SharedTextures.textureGui("misc/storage_station/sequential_order");
    private static final Identifier ORDER_REVERSE = SharedTextures.textureGui("misc/storage_station/reverse_order");
    private static final Identifier NBT_UNFOLD = SharedTextures.textureGui("misc/storage_station/nbt_unfold");
    private static final Identifier NBT_FOLD = SharedTextures.textureGui("misc/storage_station/nbt_fold");
    private static final Identifier SLIDER = SharedTextures.textureGui("misc/storage_station/slider_big");
    private static final Identifier SLOT_HIGHLIGHT_BACK_SPRITE = Identifier.withDefaultNamespace("container/slot_highlight_back");
    private static final Identifier SLOT_HIGHLIGHT_FRONT_SPRITE = Identifier.withDefaultNamespace("container/slot_highlight_front");
    private static final Identifier SMALL_FONT = Identifier.fromNamespaceAndPath("anvilcraft", "small");
    private static final int BG_WIDTH = 300;
    private static final int BG_HEIGHT = 222;
    private static final int STORAGE_COLUMNS = 9;
    private static final int STORAGE_ROWS = 6;
    private static final int VISIBLE_STORAGE_SLOTS = StorageScreen.STORAGE_COLUMNS * StorageScreen.STORAGE_ROWS;
    private static final int STORAGE_X = 114;
    private static final int STORAGE_Y = 18;
    private static final int SLOT_SIZE = 18;
    private static final int SLIDER_X = 280;
    private static final int SLIDER_Y = 18;
    private static final int SLIDER_WIDTH = 12;
    private static final int SLIDER_HEIGHT = 15;
    private static final int SLIDER_TRACK_HEIGHT = 106;
    private static final int METADATA_REFRESH_INTERVAL = 10;
    private static final int MAX_PRESERVED_SYNC_ATTEMPTS = 3;
    private static final int FLUID_SLOT_BASE = StoragePortManager.FLUID_SLOT_BASE;
    private static final int FLYOUT_PADDING = 2;
    /** 工具提示顶边相对鼠标的偏移与浮层之间的额外间距（像素）。 */
    private static final int TOOLTIP_TOP_OFFSET = 12;
    private static final int FLYOUT_GAP = 6;

    private static int flyoutTotalTicks() {
        return AnvilCraft.CLIENT_CONFIG.ui.storageFlyoutFadeInTicks
            + AnvilCraft.CLIENT_CONFIG.ui.storageFlyoutHoldTicks
            + AnvilCraft.CLIENT_CONFIG.ui.storageFlyoutFadeOutTicks;
    }

    private static FlyoutRenderer createFlyoutRenderer() {
        FlyoutRenderer renderer = new FlyoutRenderer();
        renderer.shaded1px();
        return renderer;
    }

    private static final FlyoutRenderer FLYOUT_RENDERER = StorageScreen.createFlyoutRenderer();
    private final BlockPos sourcePos;
    private final Player player;
    private final @Nullable StoragePreviewSnapshot preview;
    private final @Nullable PlayerSetting previewSettings;
    private final boolean tracksOpenState;
    private @Nullable AbstractContainerMenu previousContainerMenu;

    private @Nullable EditBox search;
    private @Nullable CategoryList categories;

    private ItemStack carried = ItemStack.EMPTY;
    private IntList order = new IntArrayList();
    private IntList displayOrder = new IntArrayList();
    private final Int2ObjectMap<UnlimitedItemStack> contents = new Int2ObjectOpenHashMap<>();
    private final Int2ObjectMap<UnlimitedItemStack> foldedContents = new Int2ObjectOpenHashMap<>();
    private final Int2LongMap counts = new Int2LongOpenHashMap();
    private final Int2LongMap foldedCounts = new Int2LongOpenHashMap();
    private final Int2IntMap serverSlots = new Int2IntOpenHashMap();
    private final IntSet emptySlots = new IntOpenHashSet();
    private List<IntList> foldedGroups = List.of();
    private List<StorageServerStub.FluidEntry> fluids = List.of();
    private Component flyoutMessage = Component.empty();
    private int flyoutTimer = StorageScreen.flyoutTotalTicks();
    private int flyoutClickX;
    private int flyoutClickY;
    /** 浮窗是否锚定在点击处（失败提示）而非指向合成区（缺失工作台提示）。 */
    private boolean flyoutAtClick;
    /** 待显示提示的锚点，与文本一起提交到 flyoutClickX/Y。 */
    private int noticeAnchorX;
    private int noticeAnchorY;
    private double fullness;
    private StorageServerStub.@Nullable Capacity capacity;
    private @Nullable UUID storageId;
    private long version = -1;
    private long orderVersion = -1;
    private int scrollRow;
    private boolean draggingStorageSlider;
    private int reorderRequest;
    private int syncRequest;
    private int interactionRequest;
    private int metadataCooldown;
    private boolean orderLoaded;
    private boolean metadataPending;
    private boolean interactionPending;
    private boolean interactionSyncPending;
    private boolean nbtFolded;
    private boolean preservingOrder;
    private boolean remappedOrder;
    private int nextLogicalSlot;
    private final IntSet quickCraftSlots = new IntOpenHashSet();
    private final IntSet quickCraftInputs = new IntOpenHashSet();
    private boolean quickCrafting;
    private boolean quickMoveDragging;
    private final IntSet quickMoveSlots = new IntOpenHashSet();
    private final IntSet pendingQuickMoveSlots = new IntOpenHashSet();
    private final IntSet storageQuickMoveSlots = new IntOpenHashSet();
    private int quickCraftingButton;
    private int lastClickedInventorySlot = -1;
    private long lastInventoryClickTime;
    private int lastInventoryClickSlot = -1;
    private ItemStack lastQuickMoved = ItemStack.EMPTY;
    private int pickupAllSlot = -1;
    private int lastCraftingClickSlot = -1;
    private long lastCraftingClickTime;
    private int pendingCraftingPickup = -1;
    private int pendingCraftingButton;
    private int doubleCraftingPickup = -1;
    private int queuedCraftingPickup = -2;
    private boolean craftingCloseRequested;
    private Component displayTitle;
    private int left;
    private int top;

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
        this.serverSlots.defaultReturnValue(-1);
        this.tracksOpenState = preview == null && player.level().getBlockState(sourcePos).getBlock() instanceof ShulkerContainerBlock;
    }

    private PlayerSetting viewSettings() {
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
        this.draggingStorageSlider = false;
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

        this.search = this.addRenderableWidget(new EditBox(
            this.font,
            this.sx(6),
            this.top + 7,
            94,
            9,
            Component.translatable("screen.anvilcraft.storage.search.edit")
        ));
        this.search.setValue(this.viewSettings().storage().getSearchContent());
        this.search.setBordered(false);
        this.search.setResponder(content -> {
            if (this.preview != null) {
                return;
            }
            SettingClientStub.update(content);
            this.reorder(false);
        });
        final SwitchableButton searchMode = this.addRenderableWidget(new SwitchableButton(
            this.sx(2),
            this.top + 23,
            24,
            20,
            ImmutableList.of(
                StorageScreen.SEARCH_CLEAR,
                StorageScreen.SEARCH_RETENTION
            ),
            20,
            24,
            40,
            (_, index) -> {
                SettingClientStub.update(SearchMode.values()[index]);
                this.reorder();
            }
        ));
        List<Identifier> sortTextures = Lists.newArrayList(
            StorageScreen.SORT_COUNT,
            StorageScreen.SORT_MOD,
            StorageScreen.SORT_NAME
        );
        final SwitchableButton sortMode = this.addRenderableWidget(new SwitchableButton(
            this.sx(28),
            this.top + 23,
            24,
            20,
            sortTextures,
            20,
            24,
            40,
            (_, index) -> {
                SettingClientStub.update(SortMode.values()[index]);
                this.reorder();
            }
        ));
        final SwitchableButton orderMode = this.addRenderableWidget(new SwitchableButton(
            this.sx(54),
            this.top + 23,
            24,
            20,
            ImmutableList.of(
                StorageScreen.ORDER_SEQUENTIAL,
                StorageScreen.ORDER_REVERSE
            ),
            20,
            24,
            40,
            (_, index) -> {
                OrderMode mode = OrderMode.values()[index];
                SettingClientStub.update(mode);
                if (mode == OrderMode.SEQUENTIAL) {
                    sortTextures.set(0, StorageScreen.SORT_COUNT);
                    sortTextures.set(2, StorageScreen.SORT_NAME);
                } else {
                    sortTextures.set(0, StorageScreen.SORT_COUNT_REVERSED);
                    sortTextures.set(2, StorageScreen.SORT_NAME_REVERSED);
                }
                this.reorder();
            }
        ));
        final SwitchableButton nbtMode = this.addRenderableWidget(new SwitchableButton(
            this.sx(80),
            this.top + 23,
            24,
            20,
            ImmutableList.of(
                StorageScreen.NBT_UNFOLD,
                StorageScreen.NBT_FOLD
            ),
            20,
            24,
            40,
            (_, index) -> {
                SettingClientStub.update(NbtDisplayMode.values()[index]);
                this.reorder();
            }
        ));
        this.categories = this.addRenderableWidget(new CategoryList(
            this.sx(7),
            this.top + 49,
            this.viewSettings(),
            _ -> SettingClientStub.update(SettingClientStub.listed().stream().toList())
                .thenRunAsync(this::reorder, this.screenExecutor),
            _ -> this.minecraft.setScreenAndShow(new CategorySettingsScreen(this.sourcePos, this.displayTitle))
        ));
        this.addRenderableWidget(new TexturedButton(
            this.sx(278),
            this.top + 139,
            18,
            20,
            StorageScreen.PUT,
            20,
            18,
            40,
            _ -> this.deposit(this.fluidPourButton() == 0, this.minecraft.hasShiftDown())
        ));
        this.addRenderableWidget(new TexturedButton(
            this.sx(278),
            this.top + 161,
            18,
            20,
            StorageScreen.TAKE,
            20,
            18,
            40,
            _ -> StorageClientStub.take(StorageScreen.this.sourcePos).thenAcceptAsync(
                result -> {
                    if (result.changed()) {
                        StorageScreen.this.reorder(false);
                    }
                },
                StorageScreen.this.screenExecutor
            )
        ));

        if (this.preview == null) {
            SettingClientStub.load().thenAcceptAsync(
                setting -> {
                    if (this.categories != null) {
                        this.categories.rebuild(setting);
                    }
                    StorageSetting storage = setting.storage();
                    if (this.flipped != storage.isFlipped()) {
                        this.rebuildWidgets();
                        return;
                    }
                    Objects.requireNonNull(this.search).setValue(storage.getSearchContent());
                    searchMode.setCurrent(storage.getSearch().ordinal());
                    sortMode.setCurrent(storage.getSort().ordinal());
                    orderMode.setCurrent(storage.getOrder().ordinal());
                    nbtMode.setCurrent(storage.getNbtDisplay().ordinal());
                    if (storage.getOrder() == OrderMode.SEQUENTIAL) {
                        sortTextures.set(0, StorageScreen.SORT_COUNT);
                        sortTextures.set(2, StorageScreen.SORT_NAME);
                    } else {
                        sortTextures.set(0, StorageScreen.SORT_COUNT_REVERSED);
                        sortTextures.set(2, StorageScreen.SORT_NAME_REVERSED);
                    }
                    this.reorder();
                },
                this.screenExecutor
            );
        }
        this.initCraftingPanel();
        this.flipButton = this.addRenderableWidget(new TexturedButton(this.sx(280), this.top + 2, 11, 8,
            craftingTexture("flip"), 8, 11, 16, button -> {
                if (this.interactionPending || this.quickCrafting || this.quickMoveDragging) return;
                SettingClientStub.updateFlipped(!this.flipped);
                this.rebuildWidgets();
            }));
        if (this.preview != null) {
            this.loadPreview();
        } else {
            this.refreshMetadata();
        }
    }

    private void loadPreview() {
        final StoragePreviewSnapshot snapshot = Objects.requireNonNull(this.preview);
        this.contents.clear();
        this.counts.clear();
        this.order.clear();
        int index = 0;
        for (var entry : snapshot.items()) {
            this.contents.put(index, new UnlimitedItemStack(ItemResource.of(entry.icon()), 1));
            this.counts.put(index, entry.count());
            this.order.add(index++);
        }
        this.fluids = snapshot.fluids();
        for (int fluid = 0; fluid < this.fluids.size(); fluid++) {
            this.order.add(FLUID_SLOT_BASE + fluid);
        }
        this.displayOrder = new IntArrayList(this.order);
        this.orderLoaded = true;
        this.capacity = snapshot.capacity();
        this.fullness = snapshot.fullness();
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
        this.flushCraftingPickup();
        if (this.craftingCloseRequested && !this.interactionPending && this.queuedCraftingPickup == -2) {
            this.craftingCloseRequested = false;
            this.onClose();
            return;
        }
        if (this.flyoutTimer < StorageScreen.flyoutTotalTicks()) this.flyoutTimer++;
        if (this.metadataCooldown > 0) {
            this.metadataCooldown--;
        } else {
            this.refreshMetadata();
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
        if (this.minecraft.level == null) return;
        var state = this.minecraft.level.getBlockState(this.sourcePos);
        if (!(state.getBlock() instanceof CrateBlock)) return;
        Component title = CrateBlock.displayName(state);
        if (this.displayTitle.getContents().equals(title.getContents())) return;
        this.displayTitle = title;
        this.remapTitleLabel();
    }

    // 两个功能区整体换位，区块内部的控件与槽位顺序保持不变。
    private int sx(int localX) {
        return this.left + (this.flipped ? localX < 106 ? localX + 194 : localX - 106 : localX);
    }

    private static Identifier craftingTexture(String name) {
        return SharedTextures.textureGui("misc/storage_station/" + name);
    }

    private void initCraftingPanel() {
        this.addRenderableWidget(new TexturedButton(this.sx(278), this.top + 195, 18, 20,
            craftingTexture("crafting"), 20, 18, 40, button -> this.toggleCrafting()));
        this.craftingAutoFill = this.addRenderableWidget(new SwitchableButton(this.sx(75), this.top + 182, 12, 12,
            List.of(craftingTexture("crafting_auto_fill_off"), craftingTexture("crafting_auto_fill_on")), 12, 12, 24,
            (button, index) -> {
                this.crafting = this.crafting.withAutoFill(index == 1);
                StorageClientStub.craftingSetOptions(this.sourcePos, this.crafting.autoFill(), this.crafting.toStorage());
            }));
        this.craftingToStorage = this.addRenderableWidget(new SwitchableButton(this.sx(88), this.top + 182, 12, 12,
            List.of(craftingTexture("crafting_to_player"), craftingTexture("crafting_to_storage")), 12, 12, 24,
            (button, index) -> {
                this.crafting = this.crafting.withToStorage(index == 1);
                StorageClientStub.craftingSetOptions(this.sourcePos, this.crafting.autoFill(), this.crafting.toStorage());
            }));
        this.craftingClear = this.addRenderableWidget(new TexturedButton(this.sx(62), this.top + 182, 12, 12,
            craftingTexture("crafting_clear"), 12, 12, 24, button -> this.clearCraftingInputs(true)) {
            @Override
            protected boolean isValidClickButton(MouseButtonInfo info) {
                return info.button() == 0 || info.button() == 1;
            }

            @Override
            public void onClick(MouseButtonEvent event, boolean doubleClick) {
                StorageScreen.this.clearCraftingInputs(event.button() == 0);
            }
        });
        this.setCraftingMode(this.craftingMode);
        if (this.preview != null) {
            this.craftingAvailable = this.preview.craftingUnlocked();
            this.applyCrafting(this.preview.crafting(), ++this.craftingRequest);
            this.setCraftingMode(this.craftingAvailable && this.preview.crafting().lastOpened());
            return;
        }
        final int request = ++this.craftingRequest;
        StorageClientStub.craftingAvailable(this.sourcePos).thenCombine(StorageClientStub.craftingGet(this.sourcePos),
            Map::entry).thenAcceptAsync(response -> {
                if (request != this.craftingRequest) return;
                this.craftingAvailable = response.getKey();
                var sync = response.getValue();
                this.syncedSelectedRecipe = sync.selectedRecipe().orElse(null);
                var data = sync.crafting().withLastOpened(this.craftingAvailable && sync.crafting().lastOpened());
                this.applyCrafting(data, request);
                if (this.recipeTransferCompleted) {
                    this.showCraftingAfterTransfer();
                    return;
                }
                if (data.lastOpened()) this.setCraftingMode(true);
            }, this.screenExecutor);
    }

    @Override
    protected void slotClicked(@Nullable SlotWidget slotWidget, int slotId, int mouseButton, ContainerInput input) {
        // Extensions must not send a second inventory click alongside this screen's own handling.
    }

    public boolean isPreview() {
        return this.preview != null;
    }

    public boolean isCraftingUnlocked() {
        if (StorageJeiBridge.isRecipeParent(this)) {
            this.refreshTransferSnapshot();
        }
        return this.craftingAvailable;
    }

    public boolean canTransferRecipe() {
        // 打开配方查看器会切换当前屏幕，父屏幕状态仍允许发起配方请求。
        return this.preview == null && this.isCraftingUnlocked() && this.isTransferContextActive()
            && (StorageJeiBridge.isRecipeParent(this) || this.orderLoaded && this.craftingLoaded)
            && !this.interactionPending && !this.recipeTransferPending;
    }

    public Map<ItemResource, Long> getTransferMaterials() {
        Map<ItemResource, Long> materials = new HashMap<>();
        if (this.preview != null) {
            for (var entry : this.contents.int2ObjectEntrySet()) {
                if (this.emptySlots.contains(entry.getIntKey()) || entry.getValue().isEmpty()) {
                    continue;
                }
                long count = this.counts.getOrDefault(entry.getIntKey(), entry.getValue().getCount());
                materials.merge(ItemResource.of(entry.getValue().toStack()), count, LongMath::saturatedAdd);
            }
            return materials;
        }
        this.refreshTransferSnapshot();
        if (this.hasUnfilteredContents()) {
            materials.putAll(this.unfilteredContents);
        } else if (Objects.equals(this.requestedStorageId, this.storageId) && this.requestedContentsVersion == this.version) {
            for (var entry : this.contents.int2ObjectEntrySet()) {
                if (this.emptySlots.contains(entry.getIntKey()) || entry.getValue().isEmpty()) continue;
                long count = this.counts.getOrDefault(entry.getIntKey(), entry.getValue().getCount());
                materials.merge(ItemResource.of(entry.getValue().toStack()), count, LongMath::saturatedAdd);
            }
        }
        for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
            ItemStack stack = this.player.getInventory().getItem(slot);
            if (!stack.isEmpty()) materials.merge(ItemResource.of(stack), (long) stack.getCount(), LongMath::saturatedAdd);
        }
        List<ItemStack> inputs = new ArrayList<>(this.crafting.craftingInput());
        inputs.add(this.crafting.stonecutterInput());
        for (ItemStack stack : inputs) {
            if (!stack.isEmpty()) materials.merge(ItemResource.of(stack), (long) stack.getCount(), LongMath::saturatedAdd);
        }
        return materials;
    }

    public List<StorageServerStub.FluidEntry> getTransferFluids() {
        if (this.preview != null) {
            return this.fluids;
        }
        this.refreshTransferSnapshot();
        if (this.hasUnfilteredContents()) return this.unfilteredFluids;
        return Objects.equals(this.requestedStorageId, this.storageId) && this.requestedContentsVersion == this.version
            ? this.fluids : List.of();
    }

    public boolean hasUnfilteredContents() {
        return this.unfilteredStorageId != null && this.unfilteredStorageId.equals(this.requestedStorageId);
    }

    private boolean isTransferContextActive() {
        return this.minecraft.player == this.player && (this.minecraft.gui.screen() == this || StorageJeiBridge.isRecipeParent(this));
    }

    private void refreshTransferSnapshot() {
        if (this.preview != null || !this.isTransferContextActive() || this.contentsMetadataPending
            || System.currentTimeMillis() < this.nextContentsMetadata) return;
        this.contentsMetadataPending = true;
        final long request = ++this.contentsMetadataRequest;
        this.nextContentsMetadata = System.currentTimeMillis() + 1000;
        StorageClientStub.loadMetadata(this.sourcePos).whenCompleteAsync((metadata, error) -> {
            this.contentsMetadataPending = false;
            if (error == null && this.isTransferContextActive()) this.acceptContentsMetadata(metadata, request);
        }, this.minecraft);
    }

    private void acceptContentsMetadata(StorageServerStub.Metadata metadata, long request) {
        if (request < this.acceptedContentsMetadataRequest
            || Objects.equals(this.requestedStorageId, metadata.storageId()) && metadata.version() < this.requestedContentsVersion) return;
        this.acceptedContentsMetadataRequest = request;
        this.craftingAvailable = metadata.craftingAvailable();
        if (!this.craftingAvailable && this.craftingMode) {
            this.setCraftingMode(false);
        }
        this.nextContentsMetadata = System.currentTimeMillis() + 1000;
        if (!Objects.equals(this.requestedStorageId, metadata.storageId())) {
            this.contentsRequest++;
            this.contentsPending = false;
            this.requestedStorageId = metadata.storageId();
            this.requestedContentsVersion = metadata.version();
        }
        this.requestedContentsVersion = metadata.version();
        if (this.contentsPending || this.hasUnfilteredContents() && this.unfilteredVersion >= this.requestedContentsVersion) {
            return;
        }
        this.contentsPending = true;
        this.fetchContentsPage(this.contentsRequest, metadata.storageId(), metadata.version(), 0, new HashMap<>(), List.of());
    }

    private void noticeContentsVersion() {
        if (Objects.equals(this.storageId, this.requestedStorageId) && this.version > this.requestedContentsVersion) {
            this.requestedContentsVersion = this.version;
            this.nextContentsMetadata = 0;
        }
    }

    private void fetchContentsPage(int request, UUID id, long version, int offset, Map<ItemResource, Long> collected,
                                   List<StorageServerStub.FluidEntry> collectedFluids) {
        StorageClientStub.craftingStorageContents(this.sourcePos, offset).whenCompleteAsync((page, error) -> {
            if (request != this.contentsRequest) return;
            if (error != null || !this.isTransferContextActive() || !id.equals(page.storageId())
                || offset > 0 && version != page.version()) {
                this.contentsPending = false;
                return;
            }
            for (var update : page.items()) {
                if (!update.stack().isEmpty()) {
                    collected.merge(ItemResource.of(update.stack().toStack()), update.count(), LongMath::saturatedAdd);
                }
            }
            var fluids = offset == 0 ? page.fluids() : collectedFluids;
            if (!page.last()) {
                this.fetchContentsPage(request, id, page.version(), offset + page.items().size(), collected, fluids);
                return;
            }
            this.unfilteredContents = Map.copyOf(collected);
            this.unfilteredFluids = List.copyOf(fluids);
            this.unfilteredStorageId = id;
            this.unfilteredVersion = page.version();
            this.contentsPending = false;
        }, this.minecraft);
    }

    public void transferRecipe(boolean stonecutter, boolean maximum, StorageRecipeTransferPlan.Result plan, ItemStack result) {
        this.transferRecipe(stonecutter, maximum, plan, result, false);
    }

    public void transferRecipe(
        boolean stonecutter,
        boolean maximum,
        StorageRecipeTransferPlan.Result plan,
        ItemStack result,
        boolean incomplete
    ) {
        if (!this.canTransferRecipe() || !incomplete && !plan.missing().isEmpty()) return;
        this.recipeTransferPending = true;
        StorageClientStub.craftingTransfer(this.sourcePos, stonecutter, maximum, plan.inputs(), result, plan.counts())
            .whenCompleteAsync((changed, error) -> {
                this.recipeTransferPending = false;
                if (error != null) {
                    AnvilCraft.LOGGER.error("Storage recipe transfer failed", error);
                    return;
                }
                if (!Boolean.TRUE.equals(changed)) return;
                this.nextContentsMetadata = 0;
                this.refreshTransferSnapshot();
                this.recipeTransferCompleted = true;
                if (this.minecraft.gui.screen() == this) this.showCraftingAfterTransfer();
            }, this.minecraft);
    }

    public boolean executeRecipe(
        StorageServerStub.CraftDestination destination,
        int maxBatches,
        boolean stonecutter,
        StorageRecipeTransferPlan.Result plan,
        ItemStack result
    ) {
        if (!this.canTransferRecipe() || !plan.missing().isEmpty() || maxBatches <= 0) {
            return false;
        }
        this.recipeTransferPending = true;
        StorageServerStub.RecipeCraftRequest request = new StorageServerStub.RecipeCraftRequest(
            stonecutter,
            destination,
            maxBatches,
            plan.inputs(),
            result,
            plan.counts(),
            this.player.inventoryMenu.getCarried().copy()
        );
        StorageClientStub.craftingExecuteRecipe(this.sourcePos, request).whenCompleteAsync((response, error) -> {
            this.recipeTransferPending = false;
            if (error != null) {
                AnvilCraft.LOGGER.error("Storage recipe execution failed", error);
                return;
            }
            if (this.minecraft.player != this.player) {
                return;
            }
            this.carried = response.carried();
            this.player.inventoryMenu.setCarried(this.carried);
            response.crafting().ifPresent(data -> this.applyCrafting(data, ++this.craftingRequest));
            this.nextContentsMetadata = 0;
            this.refreshTransferSnapshot();
            if (destination == StorageServerStub.CraftDestination.GRID) {
                if (response.changed()) {
                    this.recipeTransferCompleted = true;
                    if (this.minecraft.gui.screen() == this) {
                        this.showCraftingAfterTransfer();
                    }
                }
                return;
            }
            if (response.changed()) {
                if (stonecutter) {
                    this.minecraft.getSoundManager().play(
                        SimpleSoundInstance.forUI(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.UI_STONECUTTER_TAKE_RESULT))
                    );
                }
                if (this.minecraft.gui.screen() == this) {
                    this.reorder(false);
                }
            }
        }, this.minecraft);
        return true;
    }

    private void showCraftingAfterTransfer() {
        this.recipeTransferCompleted = false;
        if (!this.craftingMode) this.toggleCrafting();
        else this.refreshCrafting();
        this.reorder(false);
    }

    private void setCraftingMode(boolean enabled) {
        this.craftingMode = enabled;
        if (this.categories != null) this.categories.setCompact(enabled, this.viewSettings());
        this.craftingAutoFill.setVisible(enabled);
        this.craftingToStorage.setVisible(enabled);
        this.craftingClear.setVisible(enabled);
    }

    private void toggleCrafting() {
        if (this.interactionPending) return;
        if (this.craftingMode) {
            this.setCraftingMode(false);
            StorageClientStub.craftingSetLastOpened(this.sourcePos, false);
            return;
        }
        this.interactionPending = true;
        StorageClientStub.craftingUnlock(this.sourcePos).whenCompleteAsync((available, error) -> {
            this.interactionPending = false;
            if (error != null || !available) {
                this.showFlyout();
                return;
            }
            this.craftingAvailable = true;
            this.flyoutTimer = StorageScreen.flyoutTotalTicks();
            this.setCraftingMode(true);
            StorageClientStub.craftingSetLastOpened(this.sourcePos, true);
            this.refreshCrafting();
            this.reorder(false);
        }, this.screenExecutor);
    }

    private CompletableFuture<Void> refreshCrafting() {
        int request = ++this.craftingRequest;
        return StorageClientStub.craftingGet(this.sourcePos).thenComposeAsync(sync -> {
            if (request != this.craftingRequest) return CompletableFuture.completedFuture(null);
            this.syncedSelectedRecipe = sync.selectedRecipe().orElse(null);
            return this.applyCrafting(sync.crafting(), request);
        }, this.screenExecutor);
    }

    private CompletableFuture<Void> applyCrafting(CraftingStorage data, int request) {
        final ItemStack oldInput = this.crafting.stonecutterInput();
        this.crafting = data;
        this.craftingLoaded = true;
        this.craftingAutoFill.setCurrent(data.autoFill() ? 1 : 0);
        this.craftingToStorage.setCurrent(data.toStorage() ? 1 : 0);
        this.rebuildCraftingChoices();
        if (data.stonecutterInput().isEmpty()) {
            this.stonecutterRecipes = List.of();
            this.recipeHead = 0;
            this.refreshRecipeGrid();
            return CompletableFuture.completedFuture(null);
        }
        if (ItemStack.isSameItemSameComponents(oldInput, data.stonecutterInput()) && !this.stonecutterRecipes.isEmpty()) {
            this.refreshRecipeGrid();
            return CompletableFuture.completedFuture(null);
        }
        this.stonecutterRecipes = List.of();
        if (this.preview != null) {
            if (RecipesRecord.CLIENTSIDE != null) {
                var input = new SingleRecipeInput(data.stonecutterInput());
                this.stonecutterRecipes = RecipesRecord.CLIENTSIDE.byType(RecipeType.STONECUTTING).stream()
                    .filter(recipe -> recipe.value().matches(input, this.player.level()))
                    .map(recipe -> recipe.value().assemble(input)).toList();
            }
            this.refreshRecipeGrid();
            return CompletableFuture.completedFuture(null);
        }
        return StorageClientStub.craftingStonecutterRecipes(this.sourcePos).thenAcceptAsync(recipes -> {
            if (request != this.craftingRequest) return;
            this.stonecutterRecipes = recipes;
            this.recipeHead = Math.min(this.recipeHead, Math.max(0, (recipes.size() + 2) / 3 - 2) * 3);
            this.refreshRecipeGrid();
        }, this.screenExecutor);
    }

    private void rebuildCraftingChoices() {
        this.craftingChoices = List.of();
        this.craftingSelected = -1;
        this.craftingResult = ItemStack.EMPTY;
        if (RecipesRecord.CLIENTSIDE == null || this.minecraft.level == null || this.player == null) {
            return;
        }
        var input = CraftingInput.of(3, 3, this.crafting.craftingInput());
        if (input.isEmpty()) {
            return;
        }
        List<CraftingChoice> choices = RecipesRecord.CLIENTSIDE
            .getRecipesFor(RecipeType.CRAFTING, input, this.minecraft.level)
            .map(holder -> new CraftingChoice(holder, holder.value().assemble(input)))
            .filter(choice -> !choice.result().isEmpty())
            .toList();
        if (choices.isEmpty()) {
            return;
        }
        RecipeHolder<?> selected = choices.size() > 1
            ? StoragePolymorphBridge.selectedRecipe(this.player)
            : null;
        // 本机读不到时用服务端下发的 id，例如选择是在工作台里做的
        Identifier selectedId = selected != null
            ? selected.id().identifier()
            : this.syncedSelectedRecipe;
        int index = -1;
        if (selectedId == null) {
            index = 0;
        } else {
            // ResourceKey 没有重写 equals，只能比较 Identifier
            for (int i = 0; i < choices.size(); i++) {
                if (choices.get(i).recipe().id().identifier().equals(selectedId)) {
                    index = i;
                    break;
                }
            }
        }
        this.craftingChoices = List.copyOf(choices);
        // 选择可能来自别的界面且与当前网格不匹配，服务端此时同样回落到首个候选
        this.craftingSelected = index < 0 ? 0 : index;
        this.craftingResult = choices.get(this.craftingSelected).result();
    }

    private void refreshRecipeGrid() {
        boolean stonecutter = !this.stonecutterRecipes.isEmpty();
        List<ItemStack> icons;
        if (stonecutter) {
            icons = this.stonecutterRecipes;
        } else if (this.craftingChoices.size() > 1 && StoragePolymorphBridge.isLoaded()) {
            icons = this.craftingChoices.stream().map(CraftingChoice::result).toList();
        } else {
            icons = List.of();
        }
        this.recipeGridStonecutter = stonecutter;
        this.recipeGridIcons = icons;
        this.recipeHead = Math.min(this.recipeHead, Math.max(0, (icons.size() + 2) / 3 - 2) * 3);
    }

    private int recipeGridSelected() {
        return this.recipeGridStonecutter ? this.crafting.stonecutterSelected() : this.craftingSelected;
    }

    private void takeCraftingResult(boolean stonecutter) {
        int selected = this.crafting.stonecutterSelected();
        ItemStack output = stonecutter
            ? selected >= 0 && selected < this.stonecutterRecipes.size() ? this.stonecutterRecipes.get(selected) : ItemStack.EMPTY
            : this.craftingResult;
        if (!this.craftingLoaded || !this.craftingPrediction.add(this.carried, output)) return;
        this.interactionPending = true;
        this.craftingRequest++;
        final StorageCraftingPrediction prediction = this.craftingPrediction;
        CompletableFuture<StorageServerStub.InteractionResult> operation;
        try {
            operation = StorageClientStub.craftingTakeResult(this.sourcePos, stonecutter, false);
        } catch (RuntimeException error) {
            operation = CompletableFuture.failedFuture(error);
        }
        final var response = operation;
        this.craftingResponses = this.craftingResponses.handle((ignored, error) -> null)
            .thenCompose(ignored -> response.<Void>handleAsync((result, error) -> {
                prediction.acknowledge();
                if (prediction != this.craftingPrediction || this.minecraft.player != this.player) return null;
                if (error == null) {
                    this.carried = result.carried();
                    this.player.inventoryMenu.setCarried(this.carried);
                    result.crafting().ifPresent(data -> this.applyCrafting(data, ++this.craftingRequest));
                    this.markCraftingRefilled(result.refilledSlots());
                    if (result.changed() && stonecutter) {
                        this.minecraft.getSoundManager().play(
                            SimpleSoundInstance.forUI(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.UI_STONECUTTER_TAKE_RESULT))
                        );
                    }
                } else {
                    this.carried = this.player.inventoryMenu.getCarried();
                }
                if (!this.craftingPrediction.isPending()) {
                    this.interactionPending = false;
                    if (error != null) this.refreshCrafting();
                    this.reorder(false);
                }
                return null;
            }, this.minecraft)).exceptionallyAsync(error -> {
                if (prediction == this.craftingPrediction && this.minecraft.player == this.player) {
                    AnvilCraft.LOGGER.error("Failed to apply storage crafting response", error);
                    this.carried = this.player.inventoryMenu.getCarried();
                    this.interactionPending = prediction.isPending();
                }
                return null;
            }, this.minecraft);
    }

    private void performCrafting(CompletableFuture<StorageServerStub.InteractionResult> operation) {
        this.performCrafting(operation, false);
    }

    private void performCrafting(CompletableFuture<StorageServerStub.InteractionResult> operation, boolean stonecutter) {
        this.interactionPending = true;
        operation.whenCompleteAsync((result, error) -> {
            if (error == null) {
                this.carried = result.carried();
                this.player.inventoryMenu.setCarried(this.carried);
                this.markCraftingRefilled(result.refilledSlots());
                if (result.changed()) {
                    if (stonecutter) {
                        this.minecraft.getSoundManager().play(
                            SimpleSoundInstance.forUI(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.UI_STONECUTTER_TAKE_RESULT))
                        );
                    }
                    this.reorder(false);
                }
            }
            this.refreshCrafting().whenCompleteAsync((ignored, failure) -> this.interactionPending = false, this.screenExecutor);
        }, this.screenExecutor);
    }

    private void takeCraftingBatch(boolean stonecutter, int token, int chunk, int multiplier) {
        StorageClientStub.craftingTakeAll(this.sourcePos, stonecutter, multiplier)
            .whenCompleteAsync((result, error) -> {
                if (token != this.batchRequest) return;
                if (error == null) {
                    this.carried = result.carried();
                    this.player.inventoryMenu.setCarried(this.carried);
                    this.markCraftingRefilled(result.refilledSlots());
                    if (result.changed()) this.reorder(false);
                }
                this.refreshCrafting().whenCompleteAsync((ignored, failure) -> {
                    if (error == null && failure == null && !result.done() && chunk < 63) {
                        this.takeCraftingBatch(stonecutter, token, chunk + 1, multiplier);
                    } else this.interactionPending = false;
                }, this.screenExecutor);
            }, this.screenExecutor);
    }

    private void markCraftingRefilled(int mask) {
        long now = this.minecraft.level.getGameTime();
        if (mask != 0 && this.craftingSoundTick != now) {
            this.craftingSoundTick = now;
            this.minecraft.getSoundManager().play(
                SimpleSoundInstance.forUI(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.ITEM_PICKUP))
            );
        }
        for (int slot = 0; slot < 10; slot++) {
            if ((mask & 1 << slot) != 0) this.craftingPop[slot] = now + 5;
        }
    }

    private int craftingSlotAt(double x, double y) {
        if (MathUtil.isInRange(x, y, this.sx(5), this.top + 128, this.sx(24), this.top + 147)) return 0;
        for (int slot = 0; slot < 9; slot++) {
            int sx = this.sx(7) + slot % 3 * 18;
            int sy = this.top + 162 + slot / 3 * 18;
            if (MathUtil.isInRange(x, y, sx - 2, sy - 2, sx + 17, sy + 17)) return slot + 1;
        }
        return -1;
    }

    private int craftingResultAt(double x, double y) {
        if (MathUtil.isInRange(x, y, this.sx(81), this.top + 160, this.sx(100), this.top + 179)) return 0;
        if (MathUtil.isInRange(x, y, this.sx(81), this.top + 196, this.sx(100), this.top + 215)) return 1;
        return -1;
    }

    private void scrollCraftingRecipes(double mouseY) {
        int rows = Math.max(0, (this.recipeGridIcons.size() + 2) / 3 - 2);
        this.recipeHead = Math.round(Math.clamp((float) (mouseY - this.top - 126) / 24, 0, 1) * rows) * 3;
    }

    private boolean clickCraftingPanel(MouseButtonEvent event) {
        if (event.button() == 0 || event.button() == 1) {
            if (MathUtil.isInRange(event.x(), event.y(), this.sx(24), this.top + 132, this.sx(38), this.top + 147)
                && StorageJeiBridge.openRecipes(true)) return true;
            if (MathUtil.isInRange(event.x(), event.y(), this.sx(65), this.top + 200, this.sx(79), this.top + 215)
                && StorageJeiBridge.openRecipes(false)) return true;
        }
        if (event.button() == 0 && this.recipeGridIcons.size() > 6
            && MathUtil.isInRange(event.x(), event.y(), this.sx(95), this.top + 120, this.sx(99), this.top + 156)) {
            this.recipeDragging = true;
            this.scrollCraftingRecipes(event.y());
            return true;
        }
        int slot = this.craftingSlotAt(event.x(), event.y());
        int result = this.craftingResultAt(event.x(), event.y());
        if (slot >= 0 || result >= 0) {
            if (slot >= 0 && event.button() == 0 && !event.hasShiftDown()) {
                long now = Util.getMillis();
                boolean doubleClick = slot == this.lastCraftingClickSlot && now - this.lastCraftingClickTime < 250;
                if (doubleClick) {
                    this.lastCraftingClickSlot = -1;
                    this.pendingCraftingPickup = -1;
                    this.finishCraftingDrag();
                    this.doubleCraftingPickup = slot;
                    return true;
                }
                if (!this.interactionPending) {
                    this.lastCraftingClickSlot = slot;
                    this.lastCraftingClickTime = now;
                }
            } else this.lastCraftingClickSlot = -1;
            if (this.interactionPending || !this.craftingLoaded) return true;
            if (slot >= 0 && !this.carried.isEmpty() && !event.hasShiftDown()
                && (event.button() == 0 || event.button() == 1 || event.button() == 2 && this.player.hasInfiniteMaterials())) {
                this.startCraftingDrag(event.button());
            } else if (slot >= 0 && event.button() == 2) {
                this.performCrafting(StorageClientStub.craftingCloneSlot(this.sourcePos, slot));
            } else if (slot >= 0 && event.hasShiftDown()) {
                this.interactionPending = true;
                StorageClientStub.craftingQuickMoveOut(this.sourcePos, slot).whenCompleteAsync((changed, error) -> {
                    this.refreshCrafting().whenCompleteAsync((ignored, failure) -> this.interactionPending = false, this.screenExecutor);
                    this.reorder(false);
                }, this.screenExecutor);
            } else if (event.button() == 0 || event.button() == 1) {
                if (slot >= 0) {
                    this.pendingCraftingPickup = slot;
                    this.pendingCraftingButton = event.button();
                } else if (event.hasShiftDown() || this.isBulkActionDown()) {
                    this.interactionPending = true;
                    this.takeCraftingBatch(result == 0, ++this.batchRequest, 0, event.hasShiftDown() ? 1 : 8);
                } else this.takeCraftingResult(result == 0);
            }
            return true;
        }
        for (int i = 0; i < 6 && i + this.recipeHead < this.recipeGridIcons.size(); i++) {
            int x = this.sx(39) + i % 3 * 18;
            int y = this.top + 120 + i / 3 * 18;
            if (MathUtil.isInRange(event.x(), event.y(), x, y, x + 18, y + 18)) {
                if (!this.interactionPending && event.button() == 0) {
                    if (this.recipeGridStonecutter) {
                        int selected = this.recipeHead + i;
                        this.crafting = this.crafting.withStonecutterSelected(selected);
                        StorageClientStub.craftingSelect(this.sourcePos, selected);
                    } else if (!this.selectCraftingChoice(this.recipeHead + i)) {
                        return false;
                    }
                    this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_STONECUTTER_SELECT_RECIPE));
                }
                return true;
            }
        }
        return false;
    }

    private boolean selectCraftingChoice(int index) {
        if (index < 0 || index >= this.craftingChoices.size()) {
            return false;
        }
        if (!StoragePolymorphBridge.select(
            this.minecraft.level,
            this.player,
            this.craftingChoices.get(index).recipe().id().identifier()
        )) {
            return false;
        }
        this.rebuildCraftingChoices();
        this.refreshRecipeGrid();
        return true;
    }

    private void extractCraftingPanel(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        this.extractCraftingSlot(graphics, this.crafting.stonecutterInput(), 7, 130, 0, mouseX, mouseY, partialTick);
        for (int slot = 0; slot < 9; slot++) {
            this.extractCraftingSlot(graphics, this.crafting.craftingInput().get(slot), 7 + slot % 3 * 18,
                162 + slot / 3 * 18, slot + 1, mouseX, mouseY, partialTick);
        }
        int selected = this.crafting.stonecutterSelected();
        ItemStack stoneResult = selected >= 0 && selected < this.stonecutterRecipes.size()
            ? this.stonecutterRecipes.get(selected) : ItemStack.EMPTY;
        this.extractCraftingSlot(graphics, stoneResult, 83, 162, -1, mouseX, mouseY, partialTick);
        this.extractCraftingSlot(graphics, this.craftingResult, 83, 198, -1, mouseX, mouseY, partialTick);
        for (int i = 0; i < 6 && i + this.recipeHead < this.recipeGridIcons.size(); i++) {
            int x = this.sx(39) + i % 3 * 18;
            int y = this.top + 120 + i / 3 * 18;
            boolean chosen = i + this.recipeHead == this.recipeGridSelected();
            boolean hover = MathUtil.isInRange(mouseX, mouseY, x, y, x + 18, y + 18);
            graphics.blit(GuiPipeline.TEXTURED, SharedTextures.SWITCH_TABLE_BUTTON, x, y,
                0, chosen ? 18 : hover ? 36 : 0, 18, 18, 18, 54);
            ItemStack item = this.recipeGridIcons.get(i + this.recipeHead);
            graphics.item(item, x + 1, y + (chosen ? 1 : 0));
            if (hover && this.carried.isEmpty()) graphics.setTooltipForNextFrame(this.font, item, mouseX, mouseY);
        }
        if (this.recipeGridIcons.size() > 6) {
            int rows = (this.recipeGridIcons.size() + 2) / 3 - 2;
            int y = this.top + 120 + Math.round(24F * (this.recipeHead / 3) / rows);
            graphics.blit(GuiPipeline.TEXTURED, SharedTextures.SWITCH_TABLE_SLIDER, this.sx(95), y, 0, 0, 4, 12, 8, 12);
        }
        if (this.craftingClear.isHovered()) {
            graphics.setTooltipForNextFrame(List.of(
                Component.translatable("screen.anvilcraft.storage.crafting.clear.left").getVisualOrderText(),
                Component.translatable("screen.anvilcraft.storage.crafting.clear.right").getVisualOrderText()
            ), mouseX, mouseY);
        }
        if (this.craftingAutoFill.isHovered()) {
            graphics.setTooltipForNextFrame(Component.translatable(
            "screen.anvilcraft.storage.crafting.auto_fill", Component.translatable("screen.anvilcraft.storage.crafting.auto_fill."
                + (this.crafting.autoFill() ? "enabled" : "disabled"))), mouseX, mouseY);
        }
        if (this.craftingToStorage.isHovered()) {
            graphics.setTooltipForNextFrame(Component.translatable(
            "screen.anvilcraft.storage.crafting.to_storage", Component.translatable("screen.anvilcraft.storage.crafting.to_storage."
                + (this.crafting.toStorage() ? "storage" : "player"))), mouseX, mouseY);
        }
    }

    private void extractCraftingSlot(GuiGraphicsExtractor graphics, ItemStack stack, int x, int y, int slot,
                                    int mouseX, int mouseY, float partialTick) {
        x = this.sx(x);
        y += this.top;
        if (this.quickCrafting && this.quickCraftInputs.contains(slot)) {
            int placed = AbstractContainerMenu.getQuickCraftPlaceCount(
                this.quickCraftTargetCount(), this.quickCraftingButton, this.carried);
            stack = this.carried.copyWithCount(Math.min(stack.getCount() + placed, this.carried.getMaxStackSize()));
            graphics.fill(x, y, x + 16, y + 16, 0x80ffffff);
        }
        if (!stack.isEmpty()) {
            float remaining = slot < 0 ? 0 : this.craftingPop[slot] - this.minecraft.level.getGameTime() - partialTick;
            if (remaining > 0) {
                float f = 1 + remaining / 5;
                graphics.pose().pushMatrix();
                graphics.pose().translate(x + 8, y + 12).scale(1 / f, (f + 1) / 2).translate(-x - 8, -y - 12);
            }
            graphics.item(stack, x, y);
            if (remaining > 0) graphics.pose().popMatrix();
            graphics.itemDecorations(this.font, stack, x, y);
        }
        if (MathUtil.isInRange(mouseX, mouseY, x - 2, y - 2, x + 17, y + 17)) {
            graphics.fill(x, y, x + 16, y + 16, 0x80ffffff);
            if (!stack.isEmpty() && this.carried.isEmpty()) graphics.setTooltipForNextFrame(this.font, stack, mouseX, mouseY);
        }
    }

    // region Extract(Render)
    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        graphics.blit(
            GuiPipeline.TEXTURED,
            this.flipped ? (this.craftingMode ? FLIPPED_CRAFTING_BACKGROUND : FLIPPED_BACKGROUND)
                : (this.craftingMode ? CRAFTING_BACKGROUND : BACKGROUND),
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
            Mth.ceil(194 * this.fullness),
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
        this.extractStorageContents(graphics, mouseX, mouseY);
        this.extractPlayerInventory(graphics, mouseX, mouseY);
        if (this.craftingMode) {
            this.extractCraftingPanel(graphics, mouseX, mouseY, graphics.partialTicks());
        }
        for (var renderable : this.renderables) renderable.extractRenderState(graphics);
        NeoForge.EVENT_BUS.post(new ScreenEvent.Render.Foreground(this, graphics));
        this.extractCarriedItem(graphics);
        this.extractFlyout(graphics);
        this.extractStorageTooltip(graphics, mouseX, mouseY);
    }

    private void extractStorageContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        int firstOrderIndex = this.scrollRow * StorageScreen.STORAGE_COLUMNS;
        for (int displayIndex = 0; displayIndex < StorageScreen.VISIBLE_STORAGE_SLOTS; displayIndex++) {
            int orderIndex = firstOrderIndex + displayIndex;
            if (orderIndex >= this.displayOrder.size()) {
                break;
            }

            int x = this.sx(StorageScreen.STORAGE_X)
                + displayIndex % StorageScreen.STORAGE_COLUMNS * StorageScreen.SLOT_SIZE;
            int y = this.top + StorageScreen.STORAGE_Y
                + displayIndex / StorageScreen.STORAGE_COLUMNS * StorageScreen.SLOT_SIZE;
            boolean hovered = MathUtil.isInRange(mouseX, mouseY, x - 2, y - 2, x + 17, y + 17);
            if (hovered) {
                graphics.blitSprite(GuiPipeline.TEXTURED, StorageScreen.SLOT_HIGHLIGHT_BACK_SPRITE, x - 4, y - 4, 24, 24);
            }

            int slot = this.displayOrder.getInt(orderIndex);
            if (slot >= StorageScreen.FLUID_SLOT_BASE) {
                var entry = this.getFluidSlot(slot);
                if (entry != null) {
                    StorageScreen.renderFluidIcon(graphics, this.font, entry, x, y);
                    if (hovered) {
                        List<Component> fluidLines = new ArrayList<>();
                        fluidLines.add(entry.icon().getHoverName());
                        fluidLines.add(Component.translatable("screen.anvilcraft.storage.fluid_amount",
                            FluidAmountUtil.formatExactAmount(entry.amount())));
                        // 手持容器时补上取液提示，免得玩家不知道这里能直接灌
                        if (StorageServerStub.carriedHasFluidSpace(this.carried)) {
                            Component button = Component.translatable("key.mouse.left");
                            fluidLines.add(Component.translatable("tooltip.anvilcraft.storage.container.take", button));
                            fluidLines.add(Component.translatable("tooltip.anvilcraft.storage.container.take_all", button));
                        }
                        graphics.setTooltipForNextFrame(this.font,
                            fluidLines.stream().map(Component::getVisualOrderText).toList(), mouseX, mouseY);
                    }
                }
                if (hovered) {
                    graphics.blitSprite(GuiPipeline.TEXTURED, StorageScreen.SLOT_HIGHLIGHT_FRONT_SPRITE,
                        x - 4, y - 4, 24, 24);
                }
                continue;
            }
            UnlimitedItemStack stack = this.getDisplayedStack(slot);
            if (!stack.isEmpty()) {
                ItemStack itemStack = stack.toStack();
                graphics.item(itemStack, x, y);
                StorageScreen.itemDecorations(
                    graphics,
                    this.minecraft,
                    itemStack,
                    this.getDisplayedCount(slot, stack),
                    x,
                    y
                );
                if (hovered && this.carried.isEmpty()) {
                    long count = this.getDisplayedCount(slot, stack);
                    long itemCapacity = this.getDisplayedCapacity(slot, stack);
                    if (itemCapacity >= 0 || count >= 1000) {
                        List<Component> lines = new ArrayList<>(itemStack.getTooltipLines(Item.TooltipContext.of(this.minecraft.level),
                            this.player, this.minecraft.options.advancedItemTooltips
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
                        if (StorageServerStub.carriedHasFluid(this.carried)) {
                            Component button = Component.translatable("key.mouse.left");
                            lines.add(Component.translatable("tooltip.anvilcraft.storage.container.pour", button));
                            lines.add(Component.translatable("tooltip.anvilcraft.storage.container.pour_all", button));
                        }
                        graphics.setTooltipForNextFrame(this.font, lines, itemStack.getTooltipImage(), itemStack,
                            mouseX, mouseY, itemStack.get(DataComponents.TOOLTIP_STYLE));
                    } else {
                        graphics.setTooltipForNextFrame(this.font, itemStack, mouseX, mouseY);
                    }
                }
            }

            if (hovered) {
                graphics.blitSprite(GuiPipeline.TEXTURED, StorageScreen.SLOT_HIGHLIGHT_FRONT_SPRITE, x - 4, y - 4, 24, 24);
            }
        }
        // 空格子没有物品提示，但手持装有流体的容器时 Shift 能直接倒空，这里补上提示
        if (StorageServerStub.carriedHasFluid(this.carried)) {
            for (int displayIndex = 0; displayIndex < StorageScreen.VISIBLE_STORAGE_SLOTS; displayIndex++) {
                if (firstOrderIndex + displayIndex < this.displayOrder.size()) {
                    continue;
                }
                int x = this.sx(StorageScreen.STORAGE_X)
                    + displayIndex % StorageScreen.STORAGE_COLUMNS * StorageScreen.SLOT_SIZE;
                int y = this.top + StorageScreen.STORAGE_Y
                    + displayIndex / StorageScreen.STORAGE_COLUMNS * StorageScreen.SLOT_SIZE;
                if (!MathUtil.isInRange(mouseX, mouseY, x - 2, y - 2, x + 17, y + 17)) {
                    continue;
                }
                Component button = Component.translatable("key.mouse.left");
                graphics.setTooltipForNextFrame(this.font, List.of(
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
            this.sx(StorageScreen.SLIDER_X),
            this.top + StorageScreen.SLIDER_Y + sliderOffset,
            0,
            0,
            StorageScreen.SLIDER_WIDTH,
            StorageScreen.SLIDER_HEIGHT,
            StorageScreen.SLIDER_WIDTH,
            StorageScreen.SLIDER_HEIGHT
        );
    }

    private boolean isOverStorageSlider(double mouseX, double mouseY) {
        return this.getMaxScrollRow() > 0 && MathUtil.isInRange(
            mouseX, mouseY,
            this.sx(StorageScreen.SLIDER_X) - 2, this.top + StorageScreen.SLIDER_Y,
            this.sx(StorageScreen.SLIDER_X) + StorageScreen.SLIDER_WIDTH + 2,
            this.top + StorageScreen.SLIDER_Y + StorageScreen.SLIDER_TRACK_HEIGHT
        );
    }

    private void dragStorageSlider(double mouseY) {
        double progress = (mouseY - this.top - StorageScreen.SLIDER_Y - StorageScreen.SLIDER_HEIGHT / 2d)
            / (StorageScreen.SLIDER_TRACK_HEIGHT - StorageScreen.SLIDER_HEIGHT);
        int nextScrollRow = (int) Math.round(Math.clamp(progress, 0, 1) * this.getMaxScrollRow());
        if (nextScrollRow != this.scrollRow) {
            this.scrollRow = nextScrollRow;
            if (!this.nbtFolded) {
                this.syncVisible();
            }
        }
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
            graphics.blitSprite(GuiPipeline.TEXTURED, StorageScreen.SLOT_HIGHLIGHT_BACK_SPRITE, x - 4, y - 4, 24, 24);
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
            graphics.blitSprite(GuiPipeline.TEXTURED, StorageScreen.SLOT_HIGHLIGHT_FRONT_SPRITE, x - 4, y - 4, 24, 24);
        }
    }

    private void extractStorageTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        if (this.flipButton != null && this.flipButton.isMouseOver(mouseX, mouseY)) {
            graphics.setTooltipForNextFrame(Component.translatable("screen.anvilcraft.storage.flip"), mouseX, mouseY);
            return;
        }
        if (MathUtil.isInRange(mouseX, mouseY, this.sx(106), this.top, this.sx(300), this.top + 13)) {
            Component tooltip = this.getCapacityTooltip();
            if (tooltip != null) {
                graphics.setTooltipForNextFrame(tooltip, mouseX, mouseY);
            }
        } else if (MathUtil.isInRange(mouseX, mouseY, this.sx(2), this.top + 23, this.sx(26), this.top + 43)) {
            graphics.setTooltipForNextFrame(
                Component.translatable(
                    "screen.anvilcraft.storage.search",
                    this.viewSettings().storage().getSearch().getModeName()
                ),
                mouseX,
                mouseY
            );
        } else if (MathUtil.isInRange(mouseX, mouseY, this.sx(28), this.top + 23, this.sx(52), this.top + 43)) {
            graphics.setTooltipForNextFrame(
                Component.translatable(
                    "screen.anvilcraft.storage.sort",
                    this.viewSettings().storage().getSort().getModeName()
                ),
                mouseX,
                mouseY
            );
        } else if (MathUtil.isInRange(mouseX, mouseY, this.sx(54), this.top + 23, this.sx(78), this.top + 43)) {
            graphics.setTooltipForNextFrame(
                Component.translatable(
                    "screen.anvilcraft.storage.order",
                    this.viewSettings().storage().getOrder().getModeName()
                ),
                mouseX,
                mouseY
            );
        } else if (MathUtil.isInRange(mouseX, mouseY, this.sx(80), this.top + 23, this.sx(104), this.top + 43)) {
            graphics.setTooltipForNextFrame(
                Component.translatable(
                    "screen.anvilcraft.storage.nbt",
                    this.viewSettings().storage().getNbtDisplay().getModeName()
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

    @Override
    public void extractCarriedItem(GuiGraphicsExtractor graphics) {
        ItemStack renderedCarried = this.takePrediction == null ? this.craftingPrediction.carried(this.carried)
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
        if (this.quickCraftingButton == 2) return this.carried.getCount();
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
            ItemStack current = this.craftingDragInput(input);
            int placed = AbstractContainerMenu.getQuickCraftPlaceCount(
                this.quickCraftTargetCount(), this.quickCraftingButton, this.carried);
            remaining -= Math.min(placed, this.carried.getMaxStackSize() - current.getCount());
        }
        return Math.max(0, remaining);
    }
    // endregion

    private void clearCraftingInputs(boolean toStorage) {
        if (this.interactionPending) {
            return;
        }
        this.interactionPending = true;
        StorageClientStub.craftingClear(this.sourcePos, toStorage).whenCompleteAsync((changed, error) -> {
            if (error != null) {
                AnvilCraft.LOGGER.error("清空合成栏失败，访问位置：{}", this.sourcePos, error);
            }
            this.refreshCrafting().whenCompleteAsync((ignored, failure) -> {
                this.interactionPending = false;
                if (failure != null) {
                    AnvilCraft.LOGGER.error("刷新合成栏失败，访问位置：{}", this.sourcePos, failure);
                }
            }, this.screenExecutor);
            this.reorder(false);
        }, this.screenExecutor);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (this.preview != null) {
            return false;
        }
        if (this.takePrediction != null) {
            Integer slot = this.getStorageSlot(event.x(), event.y());
            if (slot != null && (event.button() == 0 || event.button() == 1) && event.hasShiftDown()) {
                this.takeStorageItem(slot, event.button(), true);
            }
            return true;
        }
        if (this.craftingPrediction.isPending()) {
            int result = this.craftingResultAt(event.x(), event.y());
            if (result >= 0 && (event.button() == 0 || event.button() == 1) && !event.hasShiftDown() && !this.isBulkActionDown()
                && !this.craftingCloseRequested) {
                this.takeCraftingResult(result == 0);
            }
            return true;
        }
        int lastClickedInventorySlot = this.lastClickedInventorySlot;
        this.lastClickedInventorySlot = -1;
        if (this.search != null && (event.button() == 0 || event.button() == 1)) {
            boolean hovered = MathUtil.isInRange(event.x(), event.y(), this.sx(6), this.top + 6, this.sx(100), this.top + 16);
            this.search.setFocused(hovered);
            this.setFocused(hovered ? this.search : null);
        }

        if (event.button() == 0 && this.isOverStorageSlider(event.x(), event.y())) {
            this.draggingStorageSlider = true;
            this.dragStorageSlider(event.y());
            return true;
        }
        if (this.craftingMode && this.clickCraftingPanel(event)) return true;
        this.lastCraftingClickSlot = -1;
        if (event.button() == 1 && MathUtil.isInRange(event.x(), event.y(),
            this.sx(278), this.top + 139, this.sx(296), this.top + 159)) {
            this.deposit(this.fluidPourButton() == 1, event.hasShiftDown());
            return true;
        }
        if (this.dispatchMouseClicked(event, doubleClick)) {
            return true;
        }

        if (event.button() == 0 || event.button() == 1) {
            Integer fluidSlot = this.getFluidSlotAt(event.x(), event.y());
            if (fluidSlot != null && this.minecraft.gameMode != null) {
                if (event.button() != this.fluidPourButton()) {
                    if (!this.carried.isEmpty()) this.interactWithStorage(fluidSlot, event.button(), StorageInput.PICKUP);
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
            Integer storageSlot = this.getStorageSlot(event.x(), event.y());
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
            if (!clickedItem.isEmpty()) this.lastQuickMoved = clickedItem.copy();
            if (this.isBulkActionDown()) {
                this.moveSameToStorage(slot, event.button() == this.fluidPourButton());
                return true;
            }
            boolean inventoryDoubleClick = event.button() == 0 && this.isInventoryDoubleClick(slot);

            if (event.hasShiftDown()) {
                if (inventoryDoubleClick) {
                    int target = this.findInventorySlotWith(this.lastQuickMoved);
                    if (target >= 0) this.moveSameToStorage(target, this.fluidPourButton() == 0);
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
                this.startCraftingDrag(event.button());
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
            Integer storageSlot = this.getStorageSlot(event.x(), event.y());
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
                this.startCraftingDrag(event.button());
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
        if (this.draggingStorageSlider) {
            if (event.button() == 0) {
                this.dragStorageSlider(event.y());
            }
            return true;
        }
        if (this.craftingPrediction.isPending() || this.takePrediction != null) return true;
        if (this.recipeDragging) {
            this.scrollCraftingRecipes(event.y());
            return true;
        }
        if (this.quickMoveDragging) {
            if (event.button() == 0 && event.hasShiftDown()) this.quickMoveDrag(event.x(), event.y());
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
        if (this.craftingMode) {
            int input = this.craftingSlotAt(event.x(), event.y());
            if (input >= 0 && (this.quickCraftingButton == 2 || this.carried.getCount() > this.quickCraftTargetCount())
                && this.canDragIntoCrafting(input)) this.quickCraftInputs.add(input);
        }
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (this.preview != null) {
            return false;
        }
        if (event.button() == 0 && this.draggingStorageSlider) {
            this.draggingStorageSlider = false;
            return true;
        }
        if (this.craftingPrediction.isPending() || this.takePrediction != null) return true;
        if (this.recipeDragging) {
            this.recipeDragging = false;
            return true;
        }
        this.dispatchMouseReleased(event);
        if (this.doubleCraftingPickup >= 0) {
            int input = this.doubleCraftingPickup;
            this.doubleCraftingPickup = -1;
            this.pendingCraftingPickup = -1;
            if (event.button() == 0) {
                this.queuedCraftingPickup = input;
                this.flushCraftingPickup();
            }
            return true;
        }
        if (this.pendingCraftingPickup >= 0) {
            int input = this.pendingCraftingPickup;
            this.pendingCraftingPickup = -1;
            if (event.button() == this.pendingCraftingButton && !this.interactionPending) {
                this.performCrafting(input == 0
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
                if (this.craftingMode && !this.carried.isEmpty()) {
                    this.queuedCraftingPickup = -1;
                    this.flushCraftingPickup();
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
                    if (this.quickCraftSlots.contains(this.getScreenSlot(i))) inventory.add(i);
                }
                this.performCrafting(StorageClientStub.craftingQuickCraft(this.sourcePos, event.button(),
                    new IntArrayList(this.quickCraftInputs), inventory, this.carried));
                this.finishCraftingDrag();
                return true;
            }
            int input = this.craftingMode ? this.craftingSlotAt(event.x(), event.y()) : -1;
            if (this.quickCraftSlots.isEmpty() && input >= 0 && event.button() != 2) {
                this.performCrafting(input == 0
                    ? StorageClientStub.craftingPutStonecutterInput(this.sourcePos, event.button(), this.carried)
                    : StorageClientStub.craftingPutCraftingSlot(this.sourcePos, input - 1, event.button(), this.carried));
                this.finishCraftingDrag();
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

        this.finishCraftingDrag();
        return true;
    }

    private void queueQuickMove(int slot) {
        if (slot >= 0 && this.quickMoveSlots.add(slot)) this.pendingQuickMoveSlots.add(slot);
    }

    public void quickMoveDrag(double mouseX, double mouseY) {
        Integer storageSlot = this.getStorageSlot(mouseX, mouseY);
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
        if (sample.isEmpty()) return -1;
        for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
            if (ItemStack.isSameItemSameComponents(this.player.getInventory().getItem(slot), sample)) return slot;
        }
        return -1;
    }

    private void moveSameToStorage(int slot, boolean pour) {
        StorageClientStub.moveSameToStorage(this.sourcePos, slot, pour).thenAcceptAsync(changed -> {
            if (changed) this.refreshAfterQuickMove();
        }, this.screenExecutor);
    }

    private void flushQuickMoves() {
        if (!this.pendingQuickMoveSlots.isEmpty()) {
            IntList slots = new IntArrayList(this.pendingQuickMoveSlots);
            this.pendingQuickMoveSlots.clear();
            StorageClientStub.quickMoveToStorage(this.sourcePos, slots).thenAcceptAsync(changed -> {
                if (changed) this.refreshAfterQuickMove();
            }, this.screenExecutor);
        }
        if (!this.storageQuickMoveSlots.isEmpty()) {
            IntList slots = new IntArrayList(this.storageQuickMoveSlots.size());
            for (int logicalSlot : this.storageQuickMoveSlots) {
                int serverSlot = this.serverSlots.get(logicalSlot);
                if (serverSlot >= 0 && serverSlot < StorageScreen.FLUID_SLOT_BASE) slots.add(serverSlot);
            }
            this.storageQuickMoveSlots.clear();
            if (slots.isEmpty()) return;
            StorageClientStub.quickMoveFromStorage(this.sourcePos, slots).thenAcceptAsync(changed -> {
                if (changed) this.refreshAfterQuickMove();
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
        if (this.preservingOrder) {
            this.interactionSyncPending = true;
            this.syncPreservedOrder();
        } else {
            this.reorder(false);
        }
    }

    private void flushCraftingPickup() {
        if (!this.craftingMode || this.interactionPending || this.queuedCraftingPickup < -1) return;
        int slot = this.queuedCraftingPickup;
        this.queuedCraftingPickup = -2;
        this.performCrafting(slot >= 0
            ? StorageClientStub.craftingPickupAll(this.sourcePos, slot, this.carried)
            : StorageClientStub.craftingPickupIntoCarried(this.sourcePos, this.carried));
    }

    @Override
    public void onClose() {
        if (this.preview != null) {
            return;
        }
        if (this.takePrediction == null && !this.craftingPrediction.isPending()
            && (this.interactionPending || this.queuedCraftingPickup >= -1)) {
            this.craftingCloseRequested = true;
            return;
        }
        this.minecraft.gui.popScreenLayer();
    }

    private void startCraftingDrag(int button) {
        this.quickCrafting = true;
        this.quickCraftingButton = button;
        this.quickCraftSlots.clear();
        this.quickCraftInputs.clear();
    }

    private void finishCraftingDrag() {
        this.quickCrafting = false;
        this.quickCraftSlots.clear();
        this.quickCraftInputs.clear();
    }

    private int quickCraftTargetCount() {
        return this.quickCraftSlots.size() + this.quickCraftInputs.size();
    }

    private ItemStack craftingDragInput(int slot) {
        return slot == 0 ? this.crafting.stonecutterInput() : this.crafting.craftingInput().get(slot - 1);
    }

    private boolean canDragIntoCrafting(int slot) {
        ItemStack current = this.craftingDragInput(slot);
        if (!current.isEmpty() && !ItemStack.isSameItemSameComponents(current, this.carried)) return false;
        if (current.getCount() >= this.carried.getMaxStackSize()) return false;
        if (slot != 0) return true;
        if (RecipesRecord.CLIENTSIDE == null) return false;
        var input = new SingleRecipeInput(this.carried);
        return RecipesRecord.CLIENTSIDE.byType(RecipeType.STONECUTTING).stream()
            .anyMatch(recipe -> recipe.value().matches(input, this.minecraft.level));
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
        if (this.minecraft.gameMode == null || !this.orderLoaded || this.craftingCloseRequested) return;
        ItemStack expected = this.contents.getOrDefault(slot, UnlimitedItemStack.EMPTY).toStack();
        StorageTakePrediction prediction = this.takePrediction == null ? new StorageTakePrediction(quickMove) : this.takePrediction;
        if (!prediction.add(slot, expected, this.getStoredCount(slot), button, quickMove)) return;
        this.takePrediction = prediction;
        this.interactionPending = true;
        this.interactionSyncPending = false;
        this.reorderRequest++;
        this.syncRequest++;
        this.metadataRequest++;
        this.metadataPending = false;
        CompletableFuture<StorageServerStub.InteractionResult> operation;
        try {
            operation = StorageClientStub.takeStorageItem(this.sourcePos, this.serverSlots.get(slot), button, quickMove,
                expected.copyWithCount(1));
        } catch (RuntimeException error) {
            operation = CompletableFuture.failedFuture(error);
        }
        final var response = operation;
        this.takeResponses = this.takeResponses.handle((ignored, error) -> null)
            .thenCompose(ignored -> response.<Void>handleAsync((result, error) -> {
                prediction.acknowledge();
                if (prediction != this.takePrediction || this.minecraft.player != this.player) return null;
                if (error == null) {
                    this.carried = result.carried();
                    this.player.inventoryMenu.setCarried(this.carried);
                    if (!quickMove && result.changed()) {
                        int taken = result.carried().getCount();
                        this.counts.put(slot, Math.max(0, this.getStoredCount(slot) - taken));
                        if (this.nbtFolded) this.foldedCounts.put(slot, Math.max(0, this.foldedCounts.get(slot) - taken));
                    }
                } else {
                    this.carried = this.player.inventoryMenu.getCarried();
                }
                if (!prediction.isPending()) {
                    if (!quickMove || this.craftingCloseRequested || error != null) {
                        this.takePrediction = null;
                        this.interactionPending = false;
                        if (this.craftingCloseRequested) {
                            this.craftingCloseRequested = false;
                            this.onClose();
                            return null;
                        }
                    }
                    this.interactionSyncPending = true;
                    if (this.preservingOrder) this.syncPreservedOrder();
                    else this.reorder(false);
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
            ? slot : this.serverSlots.get(slot);
        var fluidEntry = slot >= StorageScreen.FLUID_SLOT_BASE ? this.getFluidSlot(slot) : null;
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
                    if (this.preservingOrder) {
                        this.interactionSyncPending = true;
                        this.syncPreservedOrder();
                        return;
                    }
                    this.reorder(false);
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
        if (this.takePrediction != null) return true;
        if (this.craftingMode && MathUtil.isInRange(mouseX, mouseY, this.sx(39), this.top + 120, this.sx(101), this.top + 156)) {
            int rows = Math.max(0, (this.recipeGridIcons.size() + 2) / 3 - 2);
            this.recipeHead = Math.clamp(this.recipeHead / 3 - (int) Math.signum(scrollY), 0, rows) * 3;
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
            this.scrollRow + (scrollY > 0 ? -1 : 1),
            0,
            this.getMaxScrollRow()
        );
        if (nextScrollRow != this.scrollRow) {
            this.scrollRow = nextScrollRow;
            if (!this.nbtFolded) {
                this.syncVisible();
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
            && (this.search == null || !this.search.isFocused())
            && !this.preservingOrder
        ) {
            this.preservingOrder = true;
            this.reorderRequest++;
            this.syncRequest++;
            if (this.interactionSyncPending) this.syncPreservedOrder();
        }
        if (this.craftingPrediction.isPending() || this.takePrediction != null) {
            if (event.key() == InputConstants.KEY_SPACE && AnvilCraft.CLIENT_CONFIG.controls.storageBulkActionKey.usesSpace()) {
                this.spacePressed = true;
            }
            if (event.key() == InputConstants.KEY_ESCAPE || this.minecraft.options.keyInventory.isActiveAndMatches(
                InputConstants.getKey(event))) {
                this.onClose();
            }
            return true;
        }

        if (this.search != null && this.search.isFocused()) {
            this.spacePressed = false;
            if (event.key() == InputConstants.KEY_ESCAPE) {
                this.search.setFocused(false);
                this.setFocused(null);
                return true;
            }
            this.search.keyPressed(event);
            return true;
        }

        if (event.hasControlDown() && event.key() == InputConstants.KEY_Z) {
            StorageClientStub.undo(this.sourcePos).thenAcceptAsync(result -> {
                if (result.changed()) this.refreshAfterQuickMove();
            }, this.screenExecutor);
            return true;
        }
        if (event.key() == InputConstants.KEY_SPACE && AnvilCraft.CLIENT_CONFIG.controls.storageBulkActionKey.usesSpace()) {
            this.spacePressed = true;
            return true;
        }
        InputConstants.Key key = InputConstants.getKey(event);
        if (this.craftingMode && this.minecraft.options.keyDrop.isActiveAndMatches(key)) {
            if (this.interactionPending) return true;
            double mx = this.minecraft.mouseHandler.getScaledXPos(this.minecraft.getWindow());
            double my = this.minecraft.mouseHandler.getScaledYPos(this.minecraft.getWindow());
            int slot = this.craftingSlotAt(mx, my);
            if (slot >= 0) {
                this.performCrafting(StorageClientStub.craftingThrowSlot(this.sourcePos, slot, event.hasControlDown()));
                return true;
            }
            int result = this.craftingResultAt(mx, my);
            if (result >= 0) {
                this.performCrafting(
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
            Integer storageSlot = this.getStorageSlot();
            if (storageSlot != null && this.minecraft.gameMode != null) {
                if (this.minecraft.options.keyPickItem.isActiveAndMatches(key)) {
                    this.interactWithStorage(storageSlot, 0, StorageInput.CLONE);
                    return true;
                } else if (this.minecraft.options.keyDrop.isActiveAndMatches(key)) {
                    int dropMode = event.hasControlDown() ? event.hasShiftDown() ? 2 : 1 : 0;
                    this.interactWithStorage(storageSlot, dropMode, StorageInput.THROW);
                    return true;
                }
            }

            int hoveredSlot = this.getInventorySlot();
            if (hoveredSlot == -1 || this.minecraft.gameMode == null) {
                return false;
            }

            // Forge MC-146650: Needs to return true when the key is handled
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
                // Forge MC-146650: Emulate MC bug, so we don't drop from hotbar when pressing drop without hovering over an item.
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
            && this.preservingOrder
        ) {
            this.preservingOrder = false;
            this.reorder(false);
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
        this.interactionPending = this.craftingPrediction.isPending() || this.takePrediction != null;
        this.interactionSyncPending = false;
        this.carried = this.player.inventoryMenu.getCarried();
        if (this.preview == null && this.player.containerMenu != this.menu) {
            // JEI 只允许向玩家当前菜单执行配方转移，仓储界面需要临时接管菜单身份。
            this.previousContainerMenu = this.player.containerMenu;
            this.player.containerMenu = this.menu;
        }
        if (this.craftingMode && this.craftingAutoFill != null) this.refreshCrafting();
    }

    @Override
    public void removed() {
        if (this.preview != null) {
            return;
        }
        this.draggingStorageSlider = false;
        this.takePrediction = null;
        this.takeResponses = CompletableFuture.completedFuture(null);
        this.craftingPrediction = new StorageCraftingPrediction();
        this.craftingResponses = CompletableFuture.completedFuture(null);
        this.craftingCloseRequested = false;
        this.craftingLoaded = false;
        this.pendingCraftingPickup = -1;
        this.doubleCraftingPickup = -1;
        this.queuedCraftingPickup = -2;
        this.craftingRequest++;
        this.batchRequest++;
        StorageClientStub.craftingSetLastOpened(this.sourcePos, this.craftingMode);
        if (this.quickMoveDragging && this.minecraft.player != null) this.finishQuickMove();
        this.reorderRequest++;
        this.syncRequest++;
        this.metadataRequest++;
        this.metadataPending = false;
        if (this.tracksOpenState && this.minecraft.player != null) {
            StorageClientStub.setOpen(this.sourcePos, false);
        }
        if (this.minecraft.player == this.player) StorageClientStub.returnCarriedToInventory(this.sourcePos);
        this.carried = ItemStack.EMPTY;
        if (this.viewSettings().storage().getSearch() == SearchMode.CLEAR) {
            SettingClientStub.update("");
        }
        super.removed();
        if (this.player.containerMenu == this.menu && this.previousContainerMenu != null) {
            this.player.containerMenu = this.previousContainerMenu;
        }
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
        if (child.isEmpty()) return false;
        var widget = child.get();
        if (widget.mouseClicked(event, doubleClick) && widget.shouldTakeFocusAfterInteraction()) {
            this.setFocused(widget);
            if (event.button() == 0) this.setDragging(true);
        }
        return true;
    }

    private void dispatchMouseReleased(MouseButtonEvent event) {
        if (event.button() == 0 && this.isDragging()) {
            this.setDragging(false);
            if (this.getFocused() != null) this.getFocused().mouseReleased(event);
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
        ItemArea itemArea = this.getItemAreaData(mouseX, mouseY);
        return itemArea == null ? null : itemArea.stack().copy();
    }

    public @Nullable Rect2i getItemArea(double mouseX, double mouseY) {
        ItemArea itemArea = this.getItemAreaData(mouseX, mouseY);
        return itemArea == null ? null : new Rect2i(itemArea.x(), itemArea.y(), 16, 16);
    }

    public @Nullable FluidStack getFluidUnderMouse(double mouseX, double mouseY) {
        Integer slot = this.getFluidSlotAt(mouseX, mouseY);
        if (slot == null) {
            return null;
        }
        StorageServerStub.FluidEntry entry = this.getFluidSlot(slot);
        return entry == null || entry.icon().isEmpty() ? null : entry.icon().copyWithAmount(FluidInstance.BUCKET_VOLUME);
    }

    private @Nullable ItemArea getItemAreaData(double mouseX, double mouseY) {
        if (this.craftingMode) {
            int slot = this.craftingSlotAt(mouseX, mouseY);
            if (slot >= 0) {
                ItemStack stack = slot == 0 ? this.crafting.stonecutterInput() : this.crafting.craftingInput().get(slot - 1);
                int x = slot == 0 ? 7 : 7 + (slot - 1) % 3 * 18;
                int y = slot == 0 ? 130 : 162 + (slot - 1) / 3 * 18;
                return stack.isEmpty() ? null : new ItemArea(stack, this.sx(x), this.top + y);
            }
            int result = this.craftingResultAt(mouseX, mouseY);
            if (result >= 0) {
                int selected = this.crafting.stonecutterSelected();
                ItemStack stack = result == 1 ? this.craftingResult
                    : selected >= 0 && selected < this.stonecutterRecipes.size() ? this.stonecutterRecipes.get(selected) : ItemStack.EMPTY;
                return stack.isEmpty() ? null : new ItemArea(stack, this.sx(83), this.top + (result == 0 ? 162 : 198));
            }
            for (int i = 0; i < 6 && i + this.recipeHead < this.recipeGridIcons.size(); i++) {
                int x = this.sx(39) + i % 3 * 18;
                int y = this.top + 120 + i / 3 * 18;
                if (MathUtil.isInRange(mouseX, mouseY, x, y, x + 18, y + 18)) {
                    ItemStack stack = this.recipeGridIcons.get(i + this.recipeHead);
                    return stack.isEmpty() ? null : new ItemArea(stack, x + 1, y);
                }
            }
        }
        int firstOrderIndex = this.scrollRow * StorageScreen.STORAGE_COLUMNS;
        for (int displayIndex = 0; displayIndex < StorageScreen.VISIBLE_STORAGE_SLOTS; displayIndex++) {
            int orderIndex = firstOrderIndex + displayIndex;
            int x = this.sx(StorageScreen.STORAGE_X)
                    + displayIndex % StorageScreen.STORAGE_COLUMNS * StorageScreen.SLOT_SIZE;
            int y = this.top + StorageScreen.STORAGE_Y
                    + displayIndex / StorageScreen.STORAGE_COLUMNS * StorageScreen.SLOT_SIZE;
            if (MathUtil.isInRange(mouseX, mouseY, x - 2, y - 2, x + 17, y + 17)) {
                if (orderIndex >= this.displayOrder.size()) {
                    return null;
                }
                UnlimitedItemStack stack = this.getDisplayedStack(this.displayOrder.getInt(orderIndex));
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

    /** ② 9 宫格匹配到的一个合成候选配方与其产物。 */
    private record CraftingChoice(RecipeHolder<CraftingRecipe> recipe, ItemStack result) {
    }

    private @Nullable Integer getStorageSlot(double mouseX, double mouseY) {
        int firstOrderIndex = this.scrollRow * StorageScreen.STORAGE_COLUMNS;
        for (int displayIndex = 0; displayIndex < StorageScreen.VISIBLE_STORAGE_SLOTS; displayIndex++) {
            int orderIndex = firstOrderIndex + displayIndex;
            int x = this.sx(StorageScreen.STORAGE_X)
                + displayIndex % StorageScreen.STORAGE_COLUMNS * StorageScreen.SLOT_SIZE;
            int y = this.top + StorageScreen.STORAGE_Y
                + displayIndex / StorageScreen.STORAGE_COLUMNS * StorageScreen.SLOT_SIZE;
            if (MathUtil.isInRange(mouseX, mouseY, x - 2, y - 2, x + 17, y + 17)) {
                if (orderIndex < this.displayOrder.size()) {
                    int slot = this.displayOrder.getInt(orderIndex);
                    return slot >= StorageScreen.FLUID_SLOT_BASE ? null : slot;
                }
                return this.carried.isEmpty() ? null : -1;
            }
        }
        return null;
    }

    private @Nullable Integer getStorageSlot() {
        Window window = this.minecraft.getWindow();
        MouseHandler handler = this.minecraft.mouseHandler;
        return this.getStorageSlot(handler.getScaledXPos(window), handler.getScaledYPos(window));
    }

    private @Nullable Integer getFluidSlotAt(double mouseX, double mouseY) {
        int firstOrderIndex = this.scrollRow * StorageScreen.STORAGE_COLUMNS;
        for (int displayIndex = 0; displayIndex < StorageScreen.VISIBLE_STORAGE_SLOTS; displayIndex++) {
            int orderIndex = firstOrderIndex + displayIndex;
            if (orderIndex >= this.displayOrder.size()) {
                break;
            }
            int x = this.sx(StorageScreen.STORAGE_X)
                + displayIndex % StorageScreen.STORAGE_COLUMNS * StorageScreen.SLOT_SIZE;
            int y = this.top + StorageScreen.STORAGE_Y
                + displayIndex / StorageScreen.STORAGE_COLUMNS * StorageScreen.SLOT_SIZE;
            if (MathUtil.isInRange(mouseX, mouseY, x - 2, y - 2, x + 17, y + 17)) {
                int slot = this.displayOrder.getInt(orderIndex);
                return slot >= StorageScreen.FLUID_SLOT_BASE ? slot : null;
            }
        }
        return null;
    }

    private StorageServerStub.@Nullable FluidEntry getFluidSlot(int slot) {
        int index = slot - StorageScreen.FLUID_SLOT_BASE;
        return index >= 0 && index < this.fluids.size() ? this.fluids.get(index) : null;
    }

    /**
     * 把新出现的流体补进显示顺序。
     *
     * <p>流体伪槽位只在首次全量快照里写进 {@code order}，之后新增的流体若只更新
     * {@code fluids}，{@link #appendFluidSlots} 会因为 {@code order} 里没有该槽位而跳过，
     * 表现为按住 Shift 连续倒液时界面要等下一次整体重排才显示。</p>
     */
    private void appendMissingFluidSlots() {
        for (int fluid = 0; fluid < this.fluids.size(); fluid++) {
            int slot = StorageScreen.FLUID_SLOT_BASE + fluid;
            if (!this.order.contains(slot)) {
                this.order.add(slot);
            }
            if (!this.displayOrder.contains(slot)) {
                this.displayOrder.add(slot);
            }
        }
    }

    private IntList appendFluidSlots(IntList itemsOnly) {
        if (this.fluids.isEmpty()) {
            return itemsOnly;
        }
        IntArrayList result = new IntArrayList(itemsOnly.size() + this.fluids.size());
        result.addAll(itemsOnly);
        for (int index = 0; index < this.fluids.size(); index++) {
            int slot = StorageScreen.FLUID_SLOT_BASE + index;
            if (this.order.contains(slot)) {
                result.add(slot);
            }
        }
        return result;
    }

    private IntList applySearchFilter(IntList order) {
        String search = this.viewSettings().storage().getSearchContent().strip().toLowerCase(Locale.ROOT);
        if (search.isEmpty() || search.charAt(0) == '@' || search.charAt(0) == '#') {
            return order;
        }
        IntArrayList filtered = new IntArrayList(order.size());
        for (int slot : order) {
            // 流体伪槽位按流体名称与 id path 过滤，不能当作空物品丢弃
            if (slot >= StorageScreen.FLUID_SLOT_BASE) {
                StorageServerStub.FluidEntry entry = this.getFluidSlot(slot);
                if (entry == null) {
                    continue;
                }
                FluidStack icon = entry.icon();
                String fluidName = icon.getHoverName().getString().toLowerCase(Locale.ROOT);
                String fluidIdPath = BuiltInRegistries.FLUID.getKey(icon.getFluid()).getPath();
                if (fluidName.contains(search) || fluidIdPath.contains(search)) {
                    filtered.add(slot);
                }
                continue;
            }
            UnlimitedItemStack stack = this.getDisplayedStack(slot);
            if (stack.isEmpty()) {
                continue;
            }
            String name = stack.toStack().getHoverName().getString().toLowerCase(Locale.ROOT);
            String idPath = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
            if (name.contains(search) || idPath.contains(search)) {
                filtered.add(slot);
            }
        }
        return filtered;
    }

    public static void renderFluidIcon(GuiGraphicsExtractor graphics, Font font, StorageServerStub.FluidEntry entry, int x, int y) {
        var models = Minecraft.getInstance().getModelManager().getFluidStateModelSet();
        var model = FluidRenderHelper.getModel(models, entry.icon().getFluid());
        var tint = model.fluidTintSource();
        int color = tint == null ? -1 : tint.colorAsStack(entry.icon());
        graphics.blitSprite(GuiPipeline.TEXTURED, model.stillMaterial().sprite(), x, y, 16, 16, ARGB.opaque(color));
        Component amount = Component.literal(FluidAmountUtil.formatAmount(entry.amount()))
            .withStyle(style -> style.withFont(new FontDescription.Resource(StorageScreen.SMALL_FONT)));
        StorageScreen.renderSlotCount(graphics, font, amount, entry.amount() == 0 ? 0xFFFFAA00 : -1, x, y);
    }

    /**
     * 在指定位置显示一条提示浮窗，文本与锚点一起提交，避免旧提示按新位置多画一帧。
     */
    private void showNotice(Component message, int x, int y) {
        if (message.getString().isEmpty()) return;
        this.flyoutMessage = message;
        this.flyoutClickX = x;
        this.flyoutClickY = y;
        this.flyoutAtClick = true;
        this.flyoutTimer = 0;
    }

    /**
     * 显示「仓储内缺失工作台或切石机」浮窗，右对齐到合成区并落在合成按钮下方。
     */
    private void showFlyout() {
        this.flyoutMessage = Component.translatable("tooltip.anvilcraft.storage.missing_workbench");
        this.flyoutAtClick = false;
        this.flyoutTimer = 0;
    }

    private static void renderSlotCount(GuiGraphicsExtractor graphics, Font font, Component text, int color, int x, int y) {
        graphics.pose().pushMatrix();
        graphics.pose().translate(x + 17, y + 9);
        int width = font.width(text);
        if (width > 16) {
            graphics.pose().scale(0.75F, 0.75F);
            graphics.pose().translate(-1.0F, font.lineHeight * 0.25F - 0.25F);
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
            alpha = 1.0F;
        } else if (fadeOut <= 0) {
            alpha = 0.0F;
        } else {
            alpha = 1.0F - (elapsed - hold) / (float) fadeOut;
        }
        if (alpha <= 0.0F) {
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
                    Math.clamp((this.flyoutClickX - flyoutX - 5) / (float) Math.max(size.x - 10, 1), 0.0F, 1.0F)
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

    private int fluidPourButton() {
        return AnvilCraft.CLIENT_CONFIG.controls.invertFluidPortBucketActions ? 1 : 0;
    }

    private boolean isOrderPreserveKey(int keyCode) {
        var key = AnvilCraft.CLIENT_CONFIG.controls.storageBulkActionKey;
        return keyCode == InputConstants.KEY_LSHIFT || keyCode == InputConstants.KEY_RSHIFT
            || key.usesAlt() && (keyCode == InputConstants.KEY_LALT || keyCode == InputConstants.KEY_RALT)
            || key.usesSpace() && keyCode == InputConstants.KEY_SPACE;
    }

    private boolean isBulkActionDown() {
        var key = AnvilCraft.CLIENT_CONFIG.controls.storageBulkActionKey;
        return key.usesAlt() && this.minecraft.hasAltDown() || key.usesSpace() && this.spacePressed;
    }

    private void deposit(boolean pour, boolean all) {
        StorageClientStub.deposit(this.sourcePos, all, pour).thenAcceptAsync(result -> {
            if (result.changed()) this.reorder(false);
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

    private void reorder() {
        this.reorder(true);
    }

    private void reorder(boolean resetScroll) {
        if (this.takePrediction != null && this.takePrediction.isPending()) return;
        int request = ++this.reorderRequest;
        if (resetScroll) {
            this.scrollRow = 0;
        }
        StorageClientStub.reorder(this.sourcePos).whenCompleteAsync(
            (updatedOrder, error) -> {
                if (request != this.reorderRequest || error != null) {
                    if (request == this.reorderRequest) this.finishInteractionSync();
                    return;
                }
                IntList reordered = new IntArrayList(updatedOrder);
                this.orderLoaded = true;
                this.syncReordered(reordered, this.scrollRow, request);
            },
            this.screenExecutor
        );
    }

    private void syncReordered(IntList reordered, int requestedScrollRow, int reorderRequest) {
        boolean foldNbt = this.viewSettings().storage().getNbtDisplay() == NbtDisplayMode.FOLD;
        int reorderedScrollRow = foldNbt
                                 ? requestedScrollRow
                                 : Math.clamp(requestedScrollRow, 0, this.getMaxScrollRow(reordered));
        int request = ++this.syncRequest;
        this.syncSlots(reordered).whenCompleteAsync(
            (results, error) -> {
                if (reorderRequest != this.reorderRequest) {
                    return;
                }
                if (request != this.syncRequest) return;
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
            this.screenExecutor
        );
    }

    private void syncVisible() {
        if (this.takePrediction != null && this.takePrediction.isPending()) return;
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
            this.screenExecutor
        );
    }

    private void syncPreservedOrder() {
        this.syncPreservedOrder(1);
    }

    private void syncPreservedOrder(int attempt) {
        if (this.takePrediction != null && this.takePrediction.isPending()) return;
        int request = ++this.syncRequest;
        int reorderRequest = this.reorderRequest;
        StorageClientStub.reorder(this.sourcePos).whenCompleteAsync(
            (updatedOrder, reorderError) -> {
                if (request != this.syncRequest || reorderRequest != this.reorderRequest) return;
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
                        if (request != this.syncRequest || reorderRequest != this.reorderRequest) return;
                        if (!this.preservingOrder) {
                            this.reorder(false);
                            return;
                        }
                        if (syncError != null) {
                            this.finishInteractionSync();
                            return;
                        }
                        StorageClientStub.reorder(this.sourcePos).whenCompleteAsync(
                            (confirmedOrder, confirmationError) -> {
                                if (request != this.syncRequest || reorderRequest != this.reorderRequest) return;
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
                            this.screenExecutor
                        );
                    },
                    this.screenExecutor
                );
            },
            this.screenExecutor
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
            requests.add(StorageClientStub.sync(this.sourcePos, batch));
        }
        if (requests.isEmpty()) {
            requests.add(StorageClientStub.sync(this.sourcePos, new IntArrayList()));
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
        this.noticeContentsVersion();
        this.fullness = result.fullness();
        this.fluids = result.fluids();
        this.appendMissingFluidSlots();
        for (StorageServerStub.StackUpdate update : result.updates()) {
            if (update.stack().isEmpty()) {
                if (this.contents.containsKey(update.index())) {
                    // Keep the resource mapped to this logical slot while its current count is zero.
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
            if (logicalSlot >= StorageScreen.FLUID_SLOT_BASE) continue;
            UnlimitedItemStack stack = this.contents.get(logicalSlot);
            logicalSlots.put(ItemResource.of(stack.toStack()), logicalSlot);
            this.emptySlots.add(logicalSlot);
        }
        this.serverSlots.clear();

        for (StorageServerStub.SyncResult result : results) {
            this.version = result.version();
            this.noticeContentsVersion();
            this.fullness = result.fullness();
            this.fluids = result.fluids();
            this.appendMissingFluidSlots();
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
            this.displayOrder = this.applySearchFilter(new IntArrayList(this.order));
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
            if (slot >= StorageScreen.FLUID_SLOT_BASE) continue;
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
        if (this.interactionSyncPending) {
            this.interactionSyncPending = false;
            if (this.takePrediction != null && !this.takePrediction.isPending()) this.takePrediction = null;
            this.interactionPending = this.craftingPrediction.isPending() || this.takePrediction != null;
            if (this.craftingCloseRequested && !this.interactionPending) {
                this.craftingCloseRequested = false;
                this.onClose();
            }
        }
    }

    private void rebuildDisplayOrder(boolean foldNbt) {
        this.nbtFolded = foldNbt;
        this.foldedContents.clear();
        this.foldedCounts.clear();
        if (!foldNbt) {
            this.foldedGroups = List.of();
            this.displayOrder = this.applySearchFilter(new IntArrayList(this.order));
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
        this.displayOrder = this.applySearchFilter(this.appendFluidSlots(foldedOrder));
    }

    private UnlimitedItemStack getDisplayedStack(int slot) {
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
        return Math.max(0, count - (this.takePrediction == null ? 0 : this.takePrediction.taken(slot)));
    }

    private long getStoredCount(int slot) {
        return this.emptySlots.contains(slot) ? 0 : this.counts.get(slot);
    }

    private void refreshMetadata() {
        if (this.preview != null) {
            return;
        }
        if (this.metadataPending || this.takePrediction != null) {
            return;
        }
        this.metadataPending = true;
        final int request = ++this.metadataRequest;
        final long contentsRequest = ++this.contentsMetadataRequest;
        this.metadataCooldown = StorageScreen.METADATA_REFRESH_INTERVAL;
        StorageClientStub.loadMetadata(this.sourcePos).whenCompleteAsync(
            (metadata, error) -> {
                if (request != this.metadataRequest) return;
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
                this.acceptContentsMetadata(metadata, contentsRequest);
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
            this.screenExecutor
        );
    }

    private int getMaxScrollRow() {
        return this.getMaxScrollRow(this.displayOrder);
    }

    private int getMaxScrollRow(IntList order) {
        return Math.max(
            0,
            Math.ceilDiv(order.size(), StorageScreen.STORAGE_COLUMNS) - StorageScreen.STORAGE_ROWS
        );
    }

    @SuppressWarnings("UnstableApiUsage")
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
        // region graphic.itemBar(stack, x, y);
        if (stack.isBarVisible()) {
            int left = x + 2;
            int top = y + 13;
            graphic.fill(GuiPipeline.DEFAULT, left, top, left + 13, top + 2, -16777216);
            graphic.fill(GuiPipeline.DEFAULT, left, top, left + stack.getBarWidth(), top + 1, ARGB.opaque(stack.getBarColor()));
        }
        // endregion
        var decoratorHandler = ItemDecoratorHandler.of(stack);
        decoratorHandler.extractDecorations(graphic, minecraft.font, stack, x, y, true);
        // region graphic.itemCooldown(stack, x, y);
        LocalPlayer player = minecraft.player;
        float cooldown = player == null
                         ? 0.0F
                         : player.getCooldowns().getCooldownPercent(stack, minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(true));
        if (cooldown > 0.0F) {
            int top = y + Mth.floor(16.0F * (1.0F - cooldown));
            int bottom = top + Mth.ceil(16.0F * cooldown);
            graphic.fill(GuiPipeline.DEFAULT, x, top, x + 16, bottom, Integer.MAX_VALUE);
        }
        // endregion
        // region graphic.itemCount(minecraft.font, stack, x, y, null);
        Component amount = Component.literal(FormattingUtil.toAbbrNum(count))
            .withStyle(style -> style.withFont(new FontDescription.Resource(StorageScreen.SMALL_FONT)));
        int color = count == 0 ? 0xFFFFAA00 : -1;
        StorageScreen.renderSlotCount(graphic, minecraft.font, amount, color, x, y);
        // endregion
        decoratorHandler.extractDecorations(graphic, minecraft.font, stack, x, y, false);
        graphic.pose().popMatrix();
    }
}
