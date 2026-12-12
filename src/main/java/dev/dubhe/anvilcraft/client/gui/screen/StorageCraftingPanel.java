package dev.dubhe.anvilcraft.client.gui.screen;

import com.google.common.math.LongMath;
import dev.anvilcraft.lib.v2.util.MathUtil;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.client.gui.component.SwitchableButton;
import dev.dubhe.anvilcraft.client.gui.component.TexturedButton;
import dev.dubhe.anvilcraft.client.rpc.StorageClientStub;
import dev.dubhe.anvilcraft.client.support.StorageCraftingPrediction;
import dev.dubhe.anvilcraft.constant.SharedTextures;
import dev.dubhe.anvilcraft.integration.StorageJeiBridge;
import dev.dubhe.anvilcraft.integration.StorageRecipeTransferPlan;
import dev.dubhe.anvilcraft.integration.polymorph.StoragePolymorphBridge;
import dev.dubhe.anvilcraft.recipe.sync.RecipesRecord;
import dev.dubhe.anvilcraft.rpc.StorageServerStub;
import dev.dubhe.anvilcraft.saved.storage.CraftingStorage;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.neoforged.neoforge.transfer.item.ItemResource;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/** 管理合成和切石面板的配方选择、客户端预测与异步结果。 */
final class StorageCraftingPanel {
    private final StorageScreen screen;
    CraftingStorage crafting = CraftingStorage.EMPTY;
    private List<ItemStack> stonecutterRecipes = List.of();
    ItemStack craftingResult = ItemStack.EMPTY;
    private List<CraftingChoice> craftingChoices = List.of();
    private int craftingSelected;
    private @Nullable Identifier syncedSelectedRecipe;
    List<ItemStack> recipeGridIcons = List.of();
    private boolean recipeGridStonecutter;
    boolean craftingMode;
    boolean craftingLoaded;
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
    long contentsMetadataRequest;
    private long acceptedContentsMetadataRequest;
    private boolean contentsPending;
    private boolean contentsMetadataPending;
    int craftingRequest;
    StorageCraftingPrediction craftingPrediction = new StorageCraftingPrediction();
    CompletableFuture<Void> craftingResponses = CompletableFuture.completedFuture(null);
    int recipeHead;
    boolean recipeDragging;
    private long craftingSoundTick = Long.MIN_VALUE;
    int batchRequest;
    private final long[] craftingPop = new long[10];
    SwitchableButton craftingAutoFill;
    private SwitchableButton craftingToStorage;
    private TexturedButton craftingClear;
    int lastCraftingClickSlot = -1;
    private long lastCraftingClickTime;
    int pendingCraftingPickup = -1;
    int pendingCraftingButton;
    int doubleCraftingPickup = -1;
    int queuedCraftingPickup = -2;
    boolean craftingCloseRequested;

    StorageCraftingPanel(StorageScreen screen) {
        this.screen = screen;
    }

    void initCraftingPanel() {
        this.screen.addSectionWidget(new TexturedButton(this.screen.sx(278), this.screen.top + 195, 18, 20,
            StorageScreen.craftingTexture("crafting"), 20, 18, 40, button -> this.toggleCrafting()));
        this.craftingAutoFill = this.screen.addSectionWidget(new SwitchableButton(this.screen.sx(75), this.screen.top + 182, 12, 12,
            List.of(StorageScreen.craftingTexture("crafting_auto_fill_off"),
                StorageScreen.craftingTexture("crafting_auto_fill_on")), 12, 12, 24,
            (button, index) -> {
                this.crafting = this.crafting.withAutoFill(index == 1);
                StorageClientStub.craftingSetOptions(this.screen.sourcePos, this.crafting.autoFill(), this.crafting.toStorage());
            }));
        this.craftingToStorage = this.screen.addSectionWidget(new SwitchableButton(this.screen.sx(88), this.screen.top + 182, 12, 12,
            List.of(StorageScreen.craftingTexture("crafting_to_player"), StorageScreen.craftingTexture("crafting_to_storage")), 12, 12, 24,
            (button, index) -> {
                this.crafting = this.crafting.withToStorage(index == 1);
                StorageClientStub.craftingSetOptions(this.screen.sourcePos, this.crafting.autoFill(), this.crafting.toStorage());
            }));
        this.craftingClear = this.screen.addSectionWidget(new TexturedButton(this.screen.sx(62), this.screen.top + 182, 12, 12,
            StorageScreen.craftingTexture("crafting_clear"), 12, 12, 24, button -> this.clearCraftingInputs(true)) {
            @Override
            protected boolean isValidClickButton(MouseButtonInfo info) {
                return info.button() == 0 || info.button() == 1;
            }

            @Override
            public void onClick(MouseButtonEvent event, boolean doubleClick) {
                StorageCraftingPanel.this.clearCraftingInputs(event.button() == 0);
            }
        });
        this.setCraftingMode(this.craftingMode);
        if (this.screen.preview != null) {
            this.craftingAvailable = this.screen.preview.craftingUnlocked();
            this.applyCrafting(this.screen.preview.crafting(), ++this.craftingRequest);
            this.setCraftingMode(this.craftingAvailable && this.screen.preview.crafting().lastOpened());
            return;
        }
        final int request = ++this.craftingRequest;
        StorageClientStub.craftingAvailable(this.screen.sourcePos).thenCombine(StorageClientStub.craftingGet(this.screen.sourcePos),
            Map::entry).thenAcceptAsync(response -> {
                if (request != this.craftingRequest) {
                    return;
                }
                this.craftingAvailable = response.getKey();
                var sync = response.getValue();
                this.syncedSelectedRecipe = sync.selectedRecipe().orElse(null);
                var data = sync.crafting().withLastOpened(this.craftingAvailable && sync.crafting().lastOpened());
                this.applyCrafting(data, request);
                if (this.recipeTransferCompleted) {
                    this.showCraftingAfterTransfer();
                    return;
                }
                if (data.lastOpened()) {
                    this.setCraftingMode(true);
                }
            }, this.screen.callbackExecutor());
    }

    boolean isCraftingUnlocked() {
        if (StorageJeiBridge.isRecipeParent(this.screen)) {
            this.refreshTransferSnapshot();
        }
        return this.craftingAvailable;
    }

    boolean canTransferRecipe() {
        // 打开配方查看器会切换当前屏幕，父屏幕状态仍允许发起配方请求。
        return this.screen.preview == null && this.isCraftingUnlocked() && this.isTransferContextActive()
            && (StorageJeiBridge.isRecipeParent(this.screen) || this.screen.storageList.orderLoaded && this.craftingLoaded)
            && !this.screen.interactionPending && !this.recipeTransferPending;
    }

    Map<ItemResource, Long> getTransferMaterials() {
        Map<ItemResource, Long> materials = new HashMap<>();
        if (this.screen.preview != null) {
            for (var entry : this.screen.storageList.contents.int2ObjectEntrySet()) {
                if (this.screen.storageList.emptySlots.contains(entry.getIntKey()) || entry.getValue().isEmpty()) {
                    continue;
                }
                long count = this.screen.storageList.counts.getOrDefault(entry.getIntKey(), entry.getValue().getCount());
                materials.merge(ItemResource.of(entry.getValue().toStack()), count, LongMath::saturatedAdd);
            }
            return materials;
        }
        this.refreshTransferSnapshot();
        if (this.hasUnfilteredContents()) {
            materials.putAll(this.unfilteredContents);
        } else if (Objects.equals(this.requestedStorageId, this.screen.storageList.storageId)
            && this.requestedContentsVersion == this.screen.storageList.version) {
            for (var entry : this.screen.storageList.contents.int2ObjectEntrySet()) {
                if (this.screen.storageList.emptySlots.contains(entry.getIntKey()) || entry.getValue().isEmpty()) {
                    continue;
                }
                long count = this.screen.storageList.counts.getOrDefault(entry.getIntKey(), entry.getValue().getCount());
                materials.merge(ItemResource.of(entry.getValue().toStack()), count, LongMath::saturatedAdd);
            }
        }
        for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
            ItemStack stack = this.screen.player.getInventory().getItem(slot);
            if (!stack.isEmpty()) {
                materials.merge(ItemResource.of(stack), (long) stack.getCount(), LongMath::saturatedAdd);
            }
        }
        List<ItemStack> inputs = new ArrayList<>(this.crafting.craftingInput());
        inputs.add(this.crafting.stonecutterInput());
        for (ItemStack stack : inputs) {
            if (!stack.isEmpty()) {
                materials.merge(ItemResource.of(stack), (long) stack.getCount(), LongMath::saturatedAdd);
            }
        }
        return materials;
    }

    List<StorageServerStub.FluidEntry> getTransferFluids() {
        if (this.screen.preview != null) {
            return this.screen.fluidView.fluids;
        }
        this.refreshTransferSnapshot();
        if (this.hasUnfilteredContents()) {
            return this.unfilteredFluids;
        }
        return Objects.equals(this.requestedStorageId, this.screen.storageList.storageId)
            && this.requestedContentsVersion == this.screen.storageList.version
            ? this.screen.fluidView.fluids : List.of();
    }

    boolean hasUnfilteredContents() {
        return this.unfilteredStorageId != null && this.unfilteredStorageId.equals(this.requestedStorageId);
    }

    private boolean isTransferContextActive() {
        return this.screen.getMinecraft().player == this.screen.player
            && (this.screen.getMinecraft().gui.screen() == this.screen || StorageJeiBridge.isRecipeParent(this.screen));
    }

    private void refreshTransferSnapshot() {
        if (this.screen.preview != null || !this.isTransferContextActive() || this.contentsMetadataPending
            || System.currentTimeMillis() < this.nextContentsMetadata) {
            return;
        }
        this.contentsMetadataPending = true;
        final long request = ++this.contentsMetadataRequest;
        this.nextContentsMetadata = System.currentTimeMillis() + 1000;
        StorageClientStub.loadMetadata(this.screen.sourcePos).whenCompleteAsync((metadata, error) -> {
            this.contentsMetadataPending = false;
            if (error == null && this.isTransferContextActive()) {
                this.acceptContentsMetadata(metadata, request);
            }
        }, this.screen.getMinecraft());
    }

    void acceptContentsMetadata(StorageServerStub.Metadata metadata, long request) {
        if (request < this.acceptedContentsMetadataRequest
            || Objects.equals(this.requestedStorageId, metadata.storageId()) && metadata.version() < this.requestedContentsVersion) {
            return;
        }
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

    void noticeContentsVersion() {
        if (Objects.equals(this.screen.storageList.storageId, this.requestedStorageId)
            && this.screen.storageList.version > this.requestedContentsVersion) {
            this.requestedContentsVersion = this.screen.storageList.version;
            this.nextContentsMetadata = 0;
        }
    }

    private void fetchContentsPage(int request, UUID id, long version, int offset, Map<ItemResource, Long> collected,
                                   List<StorageServerStub.FluidEntry> collectedFluids) {
        StorageClientStub.craftingStorageContents(this.screen.sourcePos, offset).whenCompleteAsync((page, error) -> {
            if (request != this.contentsRequest) {
                return;
            }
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
        }, this.screen.getMinecraft());
    }

    void transferRecipe(boolean stonecutter, boolean maximum, StorageRecipeTransferPlan.Result plan, ItemStack result) {
        this.transferRecipe(stonecutter, maximum, plan, result, false);
    }

    void transferRecipe(
        boolean stonecutter,
        boolean maximum,
        StorageRecipeTransferPlan.Result plan,
        ItemStack result,
        boolean incomplete
    ) {
        if (!this.canTransferRecipe() || !incomplete && !plan.missing().isEmpty()) {
            return;
        }
        this.recipeTransferPending = true;
        StorageClientStub.craftingTransfer(this.screen.sourcePos, stonecutter, maximum, plan.inputs(), result, plan.counts())
            .whenCompleteAsync((changed, error) -> {
                this.recipeTransferPending = false;
                if (error != null) {
                    AnvilCraft.LOGGER.error("Storage recipe transfer failed", error);
                    return;
                }
                if (!Boolean.TRUE.equals(changed)) {
                    return;
                }
                this.nextContentsMetadata = 0;
                this.refreshTransferSnapshot();
                this.recipeTransferCompleted = true;
                if (this.screen.getMinecraft().gui.screen() == this.screen) {
                    this.showCraftingAfterTransfer();
                }
            }, this.screen.getMinecraft());
    }

    boolean executeRecipe(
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
            this.screen.player.inventoryMenu.getCarried().copy()
        );
        StorageClientStub.craftingExecuteRecipe(this.screen.sourcePos, request).whenCompleteAsync((response, error) -> {
            this.recipeTransferPending = false;
            if (error != null) {
                AnvilCraft.LOGGER.error("Storage recipe execution failed", error);
                return;
            }
            if (this.screen.getMinecraft().player != this.screen.player) {
                return;
            }
            this.screen.carried = response.carried();
            this.screen.player.inventoryMenu.setCarried(this.screen.carried);
            response.crafting().ifPresent(data -> this.applyCrafting(data, ++this.craftingRequest));
            this.nextContentsMetadata = 0;
            this.refreshTransferSnapshot();
            if (destination == StorageServerStub.CraftDestination.GRID) {
                if (response.changed()) {
                    this.recipeTransferCompleted = true;
                    if (this.screen.getMinecraft().gui.screen() == this.screen) {
                        this.showCraftingAfterTransfer();
                    }
                }
                return;
            }
            if (response.changed()) {
                if (stonecutter) {
                    this.screen.getMinecraft().getSoundManager().play(
                        SimpleSoundInstance.forUI(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.UI_STONECUTTER_TAKE_RESULT))
                    );
                }
                if (this.screen.getMinecraft().gui.screen() == this.screen) {
                    this.screen.storageList.reorder(false);
                }
            }
        }, this.screen.getMinecraft());
        return true;
    }

    private void showCraftingAfterTransfer() {
        this.recipeTransferCompleted = false;
        if (!this.craftingMode) {
            this.toggleCrafting();
        } else {
            this.refreshCrafting();
        }
        this.screen.storageList.reorder(false);
    }

    private void setCraftingMode(boolean enabled) {
        this.craftingMode = enabled;
        if (this.screen.sidebar.categories != null) {
            this.screen.sidebar.categories.setCompact(enabled, this.screen.viewSettings());
        }
        this.craftingAutoFill.setVisible(enabled);
        this.craftingToStorage.setVisible(enabled);
        this.craftingClear.setVisible(enabled);
    }

    private void toggleCrafting() {
        if (this.screen.interactionPending) {
            return;
        }
        if (this.craftingMode) {
            this.setCraftingMode(false);
            StorageClientStub.craftingSetLastOpened(this.screen.sourcePos, false);
            return;
        }
        this.screen.interactionPending = true;
        StorageClientStub.craftingUnlock(this.screen.sourcePos).whenCompleteAsync((available, error) -> {
            this.screen.interactionPending = false;
            if (error != null || !available) {
                this.screen.showFlyout();
                return;
            }
            this.craftingAvailable = true;
            this.screen.flyoutTimer = StorageScreen.flyoutTotalTicks();
            this.setCraftingMode(true);
            StorageClientStub.craftingSetLastOpened(this.screen.sourcePos, true);
            this.refreshCrafting();
            this.screen.storageList.reorder(false);
        }, this.screen.callbackExecutor());
    }

    CompletableFuture<Void> refreshCrafting() {
        int request = ++this.craftingRequest;
        return StorageClientStub.craftingGet(this.screen.sourcePos).thenComposeAsync(sync -> {
            if (request != this.craftingRequest) {
                return CompletableFuture.completedFuture(null);
            }
            this.syncedSelectedRecipe = sync.selectedRecipe().orElse(null);
            return this.applyCrafting(sync.crafting(), request);
        }, this.screen.callbackExecutor());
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
        if (this.screen.preview != null) {
            if (RecipesRecord.CLIENTSIDE != null) {
                var input = new SingleRecipeInput(data.stonecutterInput());
                this.stonecutterRecipes = RecipesRecord.CLIENTSIDE.byType(RecipeType.STONECUTTING).stream()
                    .filter(recipe -> recipe.value().matches(input, this.screen.player.level()))
                    .map(recipe -> recipe.value().assemble(input)).toList();
            }
            this.refreshRecipeGrid();
            return CompletableFuture.completedFuture(null);
        }
        return StorageClientStub.craftingStonecutterRecipes(this.screen.sourcePos).thenAcceptAsync(recipes -> {
            if (request != this.craftingRequest) {
                return;
            }
            this.stonecutterRecipes = recipes;
            this.recipeHead = Math.min(this.recipeHead, Math.max(0, (recipes.size() + 2) / 3 - 2) * 3);
            this.refreshRecipeGrid();
        }, this.screen.callbackExecutor());
    }

    private void rebuildCraftingChoices() {
        this.craftingChoices = List.of();
        this.craftingSelected = -1;
        this.craftingResult = ItemStack.EMPTY;
        if (RecipesRecord.CLIENTSIDE == null || this.screen.getMinecraft().level == null || this.screen.player == null) {
            return;
        }
        var input = CraftingInput.of(3, 3, this.crafting.craftingInput());
        if (input.isEmpty()) {
            return;
        }
        List<CraftingChoice> choices = RecipesRecord.CLIENTSIDE
            .getRecipesFor(RecipeType.CRAFTING, input, this.screen.getMinecraft().level)
            .map(holder -> new CraftingChoice(holder, holder.value().assemble(input)))
            .filter(choice -> !choice.result().isEmpty())
            .toList();
        if (choices.isEmpty()) {
            return;
        }
        RecipeHolder<?> selected = choices.size() > 1
            ? StoragePolymorphBridge.selectedRecipe(this.screen.player)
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

    void takeCraftingResult(boolean stonecutter) {
        ItemStack output = stonecutter ? this.stonecutterResult() : this.craftingResult;
        if (!this.craftingLoaded || !this.craftingPrediction.add(this.screen.carried, output)) {
            return;
        }
        this.screen.interactionPending = true;
        this.craftingRequest++;
        final StorageCraftingPrediction prediction = this.craftingPrediction;
        CompletableFuture<StorageServerStub.InteractionResult> operation;
        try {
            operation = StorageClientStub.craftingTakeResult(this.screen.sourcePos, stonecutter, false);
        } catch (RuntimeException error) {
            operation = CompletableFuture.failedFuture(error);
        }
        final var response = operation;
        this.craftingResponses = this.craftingResponses.handle((ignored, error) -> null)
            .thenCompose(ignored -> response.<Void>handleAsync((result, error) -> {
                prediction.acknowledge();
                if (prediction != this.craftingPrediction || this.screen.getMinecraft().player != this.screen.player) {
                    return null;
                }
                if (error == null) {
                    this.screen.carried = result.carried();
                    this.screen.player.inventoryMenu.setCarried(this.screen.carried);
                    result.crafting().ifPresent(data -> this.applyCrafting(data, ++this.craftingRequest));
                    this.markCraftingRefilled(result.refilledSlots());
                    if (result.changed() && stonecutter) {
                        this.screen.getMinecraft().getSoundManager().play(
                            SimpleSoundInstance.forUI(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.UI_STONECUTTER_TAKE_RESULT))
                        );
                    }
                } else {
                    this.screen.carried = this.screen.player.inventoryMenu.getCarried();
                }
                if (!this.craftingPrediction.isPending()) {
                    this.screen.interactionPending = false;
                    if (error != null) {
                        this.refreshCrafting();
                    }
                    this.screen.storageList.reorder(false);
                }
                return null;
            }, this.screen.getMinecraft())).exceptionallyAsync(error -> {
                if (prediction == this.craftingPrediction && this.screen.getMinecraft().player == this.screen.player) {
                    AnvilCraft.LOGGER.error("Failed to apply storage crafting response", error);
                    this.screen.carried = this.screen.player.inventoryMenu.getCarried();
                    this.screen.interactionPending = prediction.isPending();
                }
                return null;
            }, this.screen.getMinecraft());
    }

    void performCrafting(CompletableFuture<StorageServerStub.InteractionResult> operation) {
        this.performCrafting(operation, false);
    }

    void performCrafting(CompletableFuture<StorageServerStub.InteractionResult> operation, boolean stonecutter) {
        this.screen.interactionPending = true;
        operation.whenCompleteAsync((result, error) -> {
            if (error == null) {
                this.screen.carried = result.carried();
                this.screen.player.inventoryMenu.setCarried(this.screen.carried);
                this.markCraftingRefilled(result.refilledSlots());
                if (result.changed()) {
                    if (stonecutter) {
                        this.screen.getMinecraft().getSoundManager().play(
                            SimpleSoundInstance.forUI(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.UI_STONECUTTER_TAKE_RESULT))
                        );
                    }
                    this.screen.storageList.reorder(false);
                }
            }
            this.refreshCrafting().whenCompleteAsync(
                (ignored, failure) -> this.screen.interactionPending = false, this.screen.callbackExecutor());
        }, this.screen.callbackExecutor());
    }

    private void takeCraftingBatch(boolean stonecutter, int token, int chunk, int multiplier) {
        StorageClientStub.craftingTakeAll(this.screen.sourcePos, stonecutter, multiplier)
            .whenCompleteAsync((result, error) -> {
                if (token != this.batchRequest) {
                    return;
                }
                if (error == null) {
                    this.screen.carried = result.carried();
                    this.screen.player.inventoryMenu.setCarried(this.screen.carried);
                    this.markCraftingRefilled(result.refilledSlots());
                    if (result.changed()) {
                        this.screen.storageList.reorder(false);
                    }
                }
                this.refreshCrafting().whenCompleteAsync((ignored, failure) -> {
                    if (error == null && failure == null && !result.done() && chunk < 63) {
                        this.takeCraftingBatch(stonecutter, token, chunk + 1, multiplier);
                    } else {
                        this.screen.interactionPending = false;
                    }
                }, this.screen.callbackExecutor());
            }, this.screen.callbackExecutor());
    }

    private void markCraftingRefilled(int mask) {
        long now = this.screen.getMinecraft().level.getGameTime();
        if (mask != 0 && this.craftingSoundTick != now) {
            this.craftingSoundTick = now;
            this.screen.getMinecraft().getSoundManager().play(
                SimpleSoundInstance.forUI(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.ITEM_PICKUP))
            );
        }
        for (int slot = 0; slot < 10; slot++) {
            if ((mask & 1 << slot) != 0) {
                this.craftingPop[slot] = now + 5;
            }
        }
    }

    int craftingSlotAt(double x, double y) {
        if (MathUtil.isInRange(x, y, this.screen.sx(5), this.screen.top + 128, this.screen.sx(24), this.screen.top + 147)) {
            return 0;
        }
        for (int slot = 0; slot < 9; slot++) {
            int sx = this.screen.sx(7) + slot % 3 * 18;
            int sy = this.screen.top + 162 + slot / 3 * 18;
            if (MathUtil.isInRange(x, y, sx - 2, sy - 2, sx + 17, sy + 17)) {
                return slot + 1;
            }
        }
        return -1;
    }

    int craftingResultAt(double x, double y) {
        if (MathUtil.isInRange(x, y, this.screen.sx(81), this.screen.top + 160, this.screen.sx(100), this.screen.top + 179)) {
            return 0;
        }
        if (MathUtil.isInRange(x, y, this.screen.sx(81), this.screen.top + 196, this.screen.sx(100), this.screen.top + 215)) {
            return 1;
        }
        return -1;
    }

    void scrollCraftingRecipes(double mouseY) {
        int rows = Math.max(0, (this.recipeGridIcons.size() + 2) / 3 - 2);
        this.recipeHead = Math.round(Math.clamp((float) (mouseY - this.screen.top - 126) / 24, 0, 1) * rows) * 3;
    }

    boolean clickCraftingPanel(MouseButtonEvent event) {
        if (event.button() == 0 || event.button() == 1) {
            if (MathUtil.isInRange(
                event.x(), event.y(), this.screen.sx(24), this.screen.top + 132, this.screen.sx(38), this.screen.top + 147)
                && StorageJeiBridge.openRecipes(true)) {
                return true;
            }
            if (MathUtil.isInRange(
                event.x(), event.y(), this.screen.sx(65), this.screen.top + 200, this.screen.sx(79), this.screen.top + 215)
                && StorageJeiBridge.openRecipes(false)) {
                return true;
            }
        }
        if (event.button() == 0 && this.recipeGridIcons.size() > 6
            && MathUtil.isInRange(
                event.x(), event.y(), this.screen.sx(95), this.screen.top + 120, this.screen.sx(99), this.screen.top + 156)) {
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
                if (!this.screen.interactionPending) {
                    this.lastCraftingClickSlot = slot;
                    this.lastCraftingClickTime = now;
                }
            } else {
                this.lastCraftingClickSlot = -1;
            }
            if (this.screen.interactionPending || !this.craftingLoaded) {
                return true;
            }
            if (slot >= 0 && !this.screen.carried.isEmpty() && !event.hasShiftDown()
                && (event.button() == 0 || event.button() == 1 || event.button() == 2 && this.screen.player.hasInfiniteMaterials())) {
                this.startCraftingDrag(event.button());
            } else if (slot >= 0 && event.button() == 2) {
                this.performCrafting(StorageClientStub.craftingCloneSlot(this.screen.sourcePos, slot));
            } else if (slot >= 0 && event.hasShiftDown()) {
                this.screen.interactionPending = true;
                StorageClientStub.craftingQuickMoveOut(this.screen.sourcePos, slot).whenCompleteAsync((changed, error) -> {
                    this.refreshCrafting().whenCompleteAsync(
                        (ignored, failure) -> this.screen.interactionPending = false, this.screen.callbackExecutor());
                    this.screen.storageList.reorder(false);
                }, this.screen.callbackExecutor());
            } else if (event.button() == 0 || event.button() == 1) {
                if (slot >= 0) {
                    this.pendingCraftingPickup = slot;
                    this.pendingCraftingButton = event.button();
                } else if (event.hasShiftDown() || this.screen.isBulkActionDown()) {
                    this.screen.interactionPending = true;
                    this.takeCraftingBatch(result == 0, ++this.batchRequest, 0, event.hasShiftDown() ? 1 : 8);
                } else {
                    this.takeCraftingResult(result == 0);
                }
            }
            return true;
        }
        for (int i = 0; i < 6 && i + this.recipeHead < this.recipeGridIcons.size(); i++) {
            int x = this.screen.sx(39) + i % 3 * 18;
            int y = this.screen.top + 120 + i / 3 * 18;
            if (MathUtil.isInRange(event.x(), event.y(), x, y, x + 18, y + 18)) {
                if (!this.screen.interactionPending && event.button() == 0) {
                    if (this.recipeGridStonecutter) {
                        int selected = this.recipeHead + i;
                        this.crafting = this.crafting.withStonecutterSelected(selected);
                        StorageClientStub.craftingSelect(this.screen.sourcePos, selected);
                    } else if (!this.selectCraftingChoice(this.recipeHead + i)) {
                        return false;
                    }
                    this.screen.getMinecraft().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_STONECUTTER_SELECT_RECIPE));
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
            this.screen.getMinecraft().level,
            this.screen.player,
            this.craftingChoices.get(index).recipe().id().identifier()
        )) {
            return false;
        }
        this.rebuildCraftingChoices();
        this.refreshRecipeGrid();
        return true;
    }

    void extractCraftingPanel(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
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
            int x = this.screen.sx(39) + i % 3 * 18;
            int y = this.screen.top + 120 + i / 3 * 18;
            boolean chosen = i + this.recipeHead == this.recipeGridSelected();
            boolean hover = MathUtil.isInRange(mouseX, mouseY, x, y, x + 18, y + 18);
            int textureY = chosen ? 18 : 0;
            if (hover && !chosen) {
                textureY = 36;
            }
            graphics.blit(GuiPipeline.TEXTURED, SharedTextures.SWITCH_TABLE_BUTTON, x, y,
                0, textureY, 18, 18, 18, 54);
            ItemStack item = this.recipeGridIcons.get(i + this.recipeHead);
            graphics.item(item, x + 1, y + (chosen ? 1 : 0));
            if (hover && this.screen.carried.isEmpty()) {
                graphics.setTooltipForNextFrame(this.screen.contentFont(), item, mouseX, mouseY);
            }
        }
        if (this.recipeGridIcons.size() > 6) {
            int rows = (this.recipeGridIcons.size() + 2) / 3 - 2;
            int y = this.screen.top + 120 + Math.round(24F * (this.recipeHead / 3) / rows);
            graphics.blit(GuiPipeline.TEXTURED, SharedTextures.SWITCH_TABLE_SLIDER, this.screen.sx(95), y, 0, 0, 4, 12, 8, 12);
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
        x = this.screen.sx(x);
        y += this.screen.top;
        if (this.screen.quickCrafting && this.screen.quickCraftInputs.contains(slot)) {
            int placed = AbstractContainerMenu.getQuickCraftPlaceCount(
                this.screen.quickCraftTargetCount(), this.screen.quickCraftingButton, this.screen.carried);
            stack = this.screen.carried.copyWithCount(Math.min(stack.getCount() + placed, this.screen.carried.getMaxStackSize()));
            graphics.fill(x, y, x + 16, y + 16, 0x80ffffff);
        }
        if (!stack.isEmpty()) {
            float remaining = slot < 0 ? 0 : this.craftingPop[slot] - this.screen.getMinecraft().level.getGameTime() - partialTick;
            if (remaining > 0) {
                float f = 1 + remaining / 5;
                graphics.pose().pushMatrix();
                graphics.pose().translate(x + 8, y + 12).scale(1 / f, (f + 1) / 2).translate(-x - 8, -y - 12);
            }
            graphics.item(stack, x, y);
            if (remaining > 0) {
                graphics.pose().popMatrix();
            }
            graphics.itemDecorations(this.screen.contentFont(), stack, x, y);
        }
        if (MathUtil.isInRange(mouseX, mouseY, x - 2, y - 2, x + 17, y + 17)) {
            graphics.fill(x, y, x + 16, y + 16, 0x80ffffff);
            if (!stack.isEmpty() && this.screen.carried.isEmpty()) {
                graphics.setTooltipForNextFrame(this.screen.contentFont(), stack, mouseX, mouseY);
            }
        }
    }

    ItemStack stonecutterResult() {
        int selected = this.crafting.stonecutterSelected();
        return selected >= 0 && selected < this.stonecutterRecipes.size() ? this.stonecutterRecipes.get(selected) : ItemStack.EMPTY;
    }

    private void clearCraftingInputs(boolean toStorage) {
        if (this.screen.interactionPending) {
            return;
        }
        this.screen.interactionPending = true;
        StorageClientStub.craftingClear(this.screen.sourcePos, toStorage).whenCompleteAsync((changed, error) -> {
            if (error != null) {
                AnvilCraft.LOGGER.error("清空合成栏失败，访问位置：{}", this.screen.sourcePos, error);
            }
            this.refreshCrafting().whenCompleteAsync((ignored, failure) -> {
                this.screen.interactionPending = false;
                if (failure != null) {
                    AnvilCraft.LOGGER.error("刷新合成栏失败，访问位置：{}", this.screen.sourcePos, failure);
                }
            }, this.screen.callbackExecutor());
            this.screen.storageList.reorder(false);
        }, this.screen.callbackExecutor());
    }

    void flushCraftingPickup() {
        if (!this.craftingMode || this.screen.interactionPending || this.queuedCraftingPickup < -1) {
            return;
        }
        int slot = this.queuedCraftingPickup;
        this.queuedCraftingPickup = -2;
        this.performCrafting(slot >= 0
            ? StorageClientStub.craftingPickupAll(this.screen.sourcePos, slot, this.screen.carried)
            : StorageClientStub.craftingPickupIntoCarried(this.screen.sourcePos, this.screen.carried));
    }

    void startCraftingDrag(int button) {
        this.screen.quickCrafting = true;
        this.screen.quickCraftingButton = button;
        this.screen.quickCraftSlots.clear();
        this.screen.quickCraftInputs.clear();
    }

    void finishCraftingDrag() {
        this.screen.quickCrafting = false;
        this.screen.quickCraftSlots.clear();
        this.screen.quickCraftInputs.clear();
    }

    ItemStack craftingDragInput(int slot) {
        return slot == 0 ? this.crafting.stonecutterInput() : this.crafting.craftingInput().get(slot - 1);
    }

    boolean canDragIntoCrafting(int slot) {
        ItemStack current = this.craftingDragInput(slot);
        if (!current.isEmpty() && !ItemStack.isSameItemSameComponents(current, this.screen.carried)) {
            return false;
        }
        if (current.getCount() >= this.screen.carried.getMaxStackSize()) {
            return false;
        }
        if (slot != 0) {
            return true;
        }
        if (RecipesRecord.CLIENTSIDE == null) {
            return false;
        }
        var input = new SingleRecipeInput(this.screen.carried);
        return RecipesRecord.CLIENTSIDE.byType(RecipeType.STONECUTTING).stream()
            .anyMatch(recipe -> recipe.value().matches(input, this.screen.getMinecraft().level));
    }

    /** ② 9 宫格匹配到的一个合成候选配方与其产物。 */
    private record CraftingChoice(RecipeHolder<CraftingRecipe> recipe, ItemStack result) {
    }
}
