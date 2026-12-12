package dev.dubhe.anvilcraft.rpc;

import com.google.common.collect.ArrayListMultimap;
import com.google.common.collect.Multimap;
import dev.anvilcraft.lib.v2.codec.StreamCodecUtil;
import dev.anvilcraft.lib.v2.rpc.CallableParam;
import dev.anvilcraft.lib.v2.rpc.IRemoteCallableValidator;
import dev.anvilcraft.lib.v2.rpc.RemoteCallable;
import dev.anvilcraft.lib.v2.util.UnlimitedItemStack;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.api.StorageComparatorManager;
import dev.dubhe.anvilcraft.api.StoragePortManager;
import dev.dubhe.anvilcraft.api.TerminalSessions;
import dev.dubhe.anvilcraft.api.fluid.FluidHandlerWrapper;
import dev.dubhe.anvilcraft.api.fluid.FluidItemRegistryAccess;
import dev.dubhe.anvilcraft.api.item.ICannotFitInStationItem;
import dev.dubhe.anvilcraft.api.itemhandler.unlimited.SpaceSizeItemStacksResourceHandler;
import dev.dubhe.anvilcraft.api.itemhandler.unlimited.TypeLimitItemStacksResourceHandler;
import dev.dubhe.anvilcraft.api.itemhandler.unlimited.UnlimitedItemStacksResourceHandler;
import dev.dubhe.anvilcraft.block.container.storage.CrateBlock;
import dev.dubhe.anvilcraft.block.entity.FluidTankBlockEntity;
import dev.dubhe.anvilcraft.block.entity.LargeFluidTankBlockEntity;
import dev.dubhe.anvilcraft.block.entity.storage.CrateBlockEntity;
import dev.dubhe.anvilcraft.block.entity.storage.ShulkerContainerBlockEntity;
import dev.dubhe.anvilcraft.block.entity.storage.StorageBlockEntity;
import dev.dubhe.anvilcraft.init.block.ModBlocks;
import dev.dubhe.anvilcraft.init.item.ModComponents;
import dev.dubhe.anvilcraft.integration.polymorph.StoragePolymorphBridge;
import dev.dubhe.anvilcraft.item.TerminalItem;
import dev.dubhe.anvilcraft.item.property.component.StorageRef;
import dev.dubhe.anvilcraft.recipe.sync.RecipesRecord;
import dev.dubhe.anvilcraft.saved.setting.PlayerSetting;
import dev.dubhe.anvilcraft.saved.setting.PlayerSettings;
import dev.dubhe.anvilcraft.saved.setting.StorageSetting;
import dev.dubhe.anvilcraft.saved.setting.mode.OrderMode;
import dev.dubhe.anvilcraft.saved.setting.mode.SortMode;
import dev.dubhe.anvilcraft.saved.storage.BaseStorage;
import dev.dubhe.anvilcraft.saved.storage.CraftingStorage;
import dev.dubhe.anvilcraft.saved.storage.CrateStorage;
import dev.dubhe.anvilcraft.saved.storage.HyperdimensionStorage;
import dev.dubhe.anvilcraft.saved.storage.ShulkerContainerStorage;
import dev.dubhe.anvilcraft.saved.storage.Storages;
import dev.dubhe.anvilcraft.saved.storage.category.store.CategoryEntry;
import dev.dubhe.anvilcraft.saved.storage.category.store.CategoryMode;
import dev.dubhe.anvilcraft.util.ItemResourceHelper;
import io.netty.buffer.ByteBuf;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.fluids.FluidInstance;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.fluid.FluidUtil;
import net.neoforged.neoforge.transfer.item.CarriedSlotWrapper;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;
import net.neoforged.neoforge.transfer.item.PlayerInventoryWrapper;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.jspecify.annotations.Nullable;

import java.lang.reflect.Method;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

public final class StorageServerStub {
    public static final StreamCodec<RegistryFriendlyByteBuf, List<ItemStack>> ITEM_STACK_LIST_STREAM_CODEC =
        ItemStack.OPTIONAL_STREAM_CODEC.apply(ByteBufCodecs.list());
    private static final Map<UUID, Boolean> INVERTED_BUCKET_ACTION = new HashMap<>();

    @RemoteCallable(validator = BundleLikeServerStub.OwnActionValidator.class)
    public static void updateInvertedBucketAction(UUID playerId, boolean inverted) {
        INVERTED_BUCKET_ACTION.put(playerId, inverted);
    }

    private static boolean shouldPourFluid(UUID playerId, int button) {
        return button == (Boolean.TRUE.equals(INVERTED_BUCKET_ACTION.get(playerId)) ? 1 : 0);
    }

    private static final int MAX_PLAYER_STUBS = 5;
    private static final int MAX_SYNC_SLOTS = 256;
    private static final ThreadLocal<HolderLookup.@Nullable Provider> REGISTRIES = new ThreadLocal<>();
    @SuppressWarnings("unused")
    public static final StreamCodec<ByteBuf, IntList> ORDER_STREAM_CODEC = ByteBufCodecs.VAR_INT
        .apply(ByteBufCodecs.list())
        .map(IntArrayList::new, Function.identity());
    @SuppressWarnings("NullableProblems") // IDEA issue, will be unnecessary in sometime
    private static final Multimap<UUID, StorageServerStub> STUBS = ArrayListMultimap.create();
    private static final int CRAFTING_TAKE_ALL_CHUNK = 64;
    private static final int MAX_RECIPE_CRAFT_BATCHES = Inventory.INVENTORY_SIZE * Item.ABSOLUTE_MAX_STACK_SIZE;
    private static final int BULK_TAKE_STACKS = 8;
    private static final Map<TakeAllKey, TakeAllSession> CRAFTING_BATCHES = new HashMap<>();

    private final Deque<Map<ItemResource, Integer>> undoRecords = new ArrayDeque<>();
    private final Map<ItemResource, Integer> undoGroup = new HashMap<>();
    private boolean undoingGroup;
    private final UUID storageId;
    private long version;
    private long orderVersion;
    private List<BaseStorage<?>> viewedStorages = List.of();
    private boolean localContents;
    private @Nullable StorageView view;
    private @Nullable StorageView craftingView;
    private @Nullable TerminalContentsSnapshot terminalContents;
    private @Nullable ContentsPage craftingContents;
    private final Map<SortOptions, IntList> orders = new HashMap<>();

    private static HolderLookup.Provider getAndClear() {
        HolderLookup.Provider registries = StorageServerStub.REGISTRIES.get();
        StorageServerStub.REGISTRIES.remove();
        return Objects.requireNonNull(registries);
    }

    @RemoteCallable(validator = StorageAccessValidator.class)
    public static Metadata load(UUID playerId, long sourcePos) {
        StorageView view = StorageServerStub.getView(StorageServerStub.getAndClear(), playerId, sourcePos, true);
        StorageServerStub stub = StorageServerStub.get(playerId, view.primary().getId());
        return new Metadata(
            stub.version, stub.orderVersion, view.fullness(), view.capacity(), view.craftingAvailable(), view.primary().getId()
        );
    }

    @RemoteCallable(validator = StorageOpenStateValidator.class)
    public static void setOpen(UUID playerId, long sourcePos, boolean opened) {
        ServerPlayer player = StorageServerStub.getServerPlayer(playerId);
        BlockEntity blockEntity = player.level().getBlockEntity(BlockPos.of(sourcePos));
        if (blockEntity instanceof ShulkerContainerBlockEntity shulkerContainer) {
            shulkerContainer.setOpen(player, opened);
        }
    }

    @CallableParam(clazz = StorageServerStub.class, field = "ORDER_STREAM_CODEC")
    @RemoteCallable(validator = StorageAccessValidator.class)
    public static IntList reorder(UUID playerId, long sourcePos) {
        HolderLookup.Provider registries = StorageServerStub.getAndClear();
        StorageView view = StorageServerStub.getView(registries, playerId, sourcePos);
        StorageServerStub stub = StorageServerStub.get(playerId, view.primary().getId());
        PlayerSetting setting = PlayerSettings.getSetting(registries, playerId);
        IntList order = stub.getOrder(view, setting);
        return new IntArrayList(order);
    }

    @RemoteCallable(validator = StorageAccessValidator.class)
    public static SyncResult sync(
        UUID playerId,
        long sourcePos,
        @CallableParam(clazz = StorageServerStub.class, field = "ORDER_STREAM_CODEC") IntList slots
    ) {
        if (slots.size() > StorageServerStub.MAX_SYNC_SLOTS) {
            StorageServerStub.REGISTRIES.remove();
            throw new IllegalArgumentException("Cannot sync more than " + StorageServerStub.MAX_SYNC_SLOTS + " slots at once");
        }

        StorageView view = StorageServerStub.getView(StorageServerStub.getAndClear(), playerId, sourcePos);
        StorageServerStub stub = StorageServerStub.get(playerId, view.primary().getId());
        List<StackUpdate> updates = new ArrayList<>();
        IntOpenHashSet visited = new IntOpenHashSet(slots.size());
        for (int index : slots) {
            if (index < 0 || index >= StoragePortManager.FLUID_SLOT_BASE || !visited.add(index)) {
                continue;
            }
            updates.add(new StackUpdate(index, StorageServerStub.getStack(view, index), index < view.size() ? view.amount(index) : 0));
        }
        return new SyncResult(stub.version, view.fullness(), updates, StoragePortManager.collect(view.primary().getId()));
    }

    public static final int CONTENTS_PAGE_SIZE = 256;

    public record ContentsPage(UUID storageId, long version, List<StackUpdate> items, List<FluidEntry> fluids, boolean last) {
        public static final StreamCodec<RegistryFriendlyByteBuf, ContentsPage> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, ContentsPage::storageId,
            ByteBufCodecs.VAR_LONG, ContentsPage::version,
            StackUpdate.STREAM_CODEC.apply(ByteBufCodecs.list()), ContentsPage::items,
            FluidEntry.STREAM_CODEC.apply(ByteBufCodecs.list()), ContentsPage::fluids,
            ByteBufCodecs.BOOL, ContentsPage::last, ContentsPage::new
        );
    }

    @RemoteCallable(validator = StorageAccessValidator.class)
    public static ContentsPage craftingStorageContents(UUID playerId, long sourcePos, int offset) {
        StorageView view = getView(getAndClear(), playerId, sourcePos, true);
        UUID storageId = view.primary().getId();
        StorageServerStub stub = get(playerId, storageId);
        if (offset < 0) {
            throw new IllegalArgumentException("Invalid crafting contents offset: " + offset);
        }
        if (offset == 0) {
            List<StackUpdate> items = new ArrayList<>(view.size());
            for (int index = 0; index < view.size(); index++) {
                long amount = view.amount(index);
                if (amount > 0) {
                    items.add(new StackUpdate(index, getStack(view, index), amount));
                }
            }
            stub.craftingContents = new ContentsPage(storageId, stub.version, List.copyOf(items),
                List.copyOf(StoragePortManager.collect(storageId)), true);
        }
        ContentsPage snapshot = stub.craftingContents;
        if (snapshot == null) {
            throw new IllegalStateException("No crafting contents snapshot for " + storageId);
        }
        int start = Math.min(offset, snapshot.items().size());
        int end = (int) Math.min(snapshot.items().size(), (long) start + CONTENTS_PAGE_SIZE);
        boolean last = end == snapshot.items().size();
        if (last) {
            stub.craftingContents = null;
        }
        return new ContentsPage(storageId, snapshot.version(), List.copyOf(snapshot.items().subList(start, end)),
            offset == 0 ? snapshot.fluids() : List.of(), last);
    }

    @RemoteCallable(validator = StorageAccessValidator.class)
    public static InteractionResult interact(
        UUID playerId, long sourcePos, int slot, int button, StorageInput action,
        @CallableParam(clazz = FluidStack.class, field = "OPTIONAL_STREAM_CODEC") FluidStack fluid
    ) {
        if (!action.isValid(button)) {
            StorageServerStub.REGISTRIES.remove();
            throw new IllegalArgumentException("Invalid storage interaction button: " + button);
        }

        StorageView view = StorageServerStub.getView(StorageServerStub.getAndClear(), playerId, sourcePos);
        ServerPlayer player = StorageServerStub.getServerPlayer(playerId);
        return applyInteraction(player, view, slot, button, action, fluid);
    }

    @RemoteCallable(validator = StorageAccessValidator.class)
    public static InteractionResult takeStorageItem(
        UUID playerId, long sourcePos, int slot, int button, boolean quickMove,
        @CallableParam(clazz = ItemStack.class, field = "OPTIONAL_STREAM_CODEC") ItemStack expected
    ) {
        StorageView view = StorageServerStub.getView(StorageServerStub.getAndClear(), playerId, sourcePos);
        ServerPlayer player = StorageServerStub.getServerPlayer(playerId);
        if (button < 0 || button > 1 || expected.isEmpty() || !quickMove && !player.inventoryMenu.getCarried().isEmpty()) {
            return new InteractionResult(player.inventoryMenu.getCarried().copy(), false);
        }
        if (slot < 0 || slot >= view.size() || !matchesTakeItem(player, view, slot, expected)) {
            slot = -1;
            for (int index = 0; index < view.size(); index++) {
                if (!matchesTakeItem(player, view, index, expected)) continue;
                slot = index;
                break;
            }
        }
        return applyInteraction(player, view, slot, button, quickMove ? StorageInput.QUICK_MOVE_FROM_STORAGE : StorageInput.PICKUP,
            FluidStack.EMPTY);
    }

    private static boolean matchesTakeItem(ServerPlayer player, StorageView view, int slot, ItemStack expected) {
        return ItemResourceHelper.matchesNetworkStack(view.resource(slot).toStack(), expected, player.registryAccess());
    }

    private static InteractionResult applyInteraction(
        ServerPlayer player, StorageView view, int slot, int button, StorageInput action, FluidStack fluid
    ) {
        UUID playerId = player.getUUID();
        ItemStack carried = player.inventoryMenu.getCarried();
        boolean changed = false;
        FluidNotice notice = FluidNotice.NONE;
        if (action == StorageInput.QUICK_MOVE_TO_STORAGE) {
            changed = StorageServerStub.moveInventoryStackToStorage(player, view, slot, shouldPourFluid(playerId, button));
        } else if (action == StorageInput.CLONE) {
            if (
                player.hasInfiniteMaterials()
                && carried.isEmpty()
                && slot >= 0
                && slot < view.size()
                && view.amount(slot) > 0
            ) {
                ItemStack stack = view.resource(slot).toStack();
                carried = stack.copyWithCount(stack.getMaxStackSize());
                player.inventoryMenu.setCarried(carried);
            }
        } else if (action == StorageInput.THROW) {
            changed = StorageServerStub.throwStorageStack(player, view, slot, button);
        } else if (action == StorageInput.FLUID_BUCKET) {
            FluidOutcome outcome = StorageServerStub.takeFluidBucket(player, view, fluid, button);
            changed = outcome.changed();
            notice = outcome.notice();
        } else if (action == StorageInput.QUICK_MOVE_FROM_STORAGE) {
            ItemStack shiftCarried = player.containerMenu.getCarried();
            if (slot >= StoragePortManager.FLUID_SLOT_BASE) {
                // 流体格只负责取出：手持容器时 Shift 一次灌到容器上限，满了则没有可取的空间
                FluidOutcome outcome;
                if (StorageServerStub.isFluidTankItem(shiftCarried)) {
                    outcome = StorageServerStub.hasFluidSpace(shiftCarried)
                        ? StorageServerStub.fillTankFromStorage(player, view, shiftCarried, fluid, true)
                        : FluidOutcome.failed(FluidNotice.NONE);
                } else {
                    outcome = StorageServerStub.takeFluidBucketIntoInventory(player, view, fluid);
                }
                changed = outcome.changed();
                notice = outcome.notice();
            } else if ((slot < 0 || slot >= view.size() || view.amount(slot) == 0)
                       && StorageServerStub.hasFluid(shiftCarried)) {
                // 空白格上的 Shift 没有可取的物品：手持装有流体的容器时这一下是「倒完」
                changed = StorageServerStub.pourTankIntoFluidPort(player, view, shiftCarried, true, true) > 0;
            } else {
                changed = StorageServerStub.moveStorageStackToInventory(player, view, slot);
            }
        } else if (action == StorageInput.QUICK_MOVE_STACKS_FROM_STORAGE) {
            if (slot >= StoragePortManager.FLUID_SLOT_BASE) {
                FluidOutcome outcome = StorageServerStub.takeFluidBucketsIntoInventory(player, view, fluid);
                changed = outcome.changed();
                notice = outcome.notice();
            } else {
                changed = StorageServerStub.moveStorageStacksToInventory(player, view, slot);
            }
        } else if (!carried.isEmpty()) {
            int amount = button == 0 ? carried.getCount() : 1;
            int poured = shouldPourFluid(playerId, button) ? StorageServerStub.pourIntoFluidPort(player, view, carried, amount) : 0;
            if (poured > 0) {
                // 指针物品由倒液流程自己收尾：倒空的容器已经放回指针，这里再清一次会把它吞掉
                changed = true;
            } else {
                try (Transaction transaction = Transaction.openRoot()) {
                    int inserted = view.insert(ItemResource.of(carried), amount, transaction);
                    if (inserted > 0) {
                        transaction.commit();
                        carried.shrink(inserted);
                        changed = true;
                    }
                }
            }
        } else if (slot >= 0 && slot < view.size() && view.amount(slot) > 0) {
            ItemResource resource = view.resource(slot);
            ItemStack itemStack = resource.toStack();
            int maxPickup = (int) Math.min(itemStack.getMaxStackSize(), view.amount(slot));
            int amount = button == 0 ? maxPickup : Math.ceilDiv(maxPickup, 2);
            try (Transaction transaction = Transaction.openRoot()) {
                int extracted = view.extract(slot, resource, amount, transaction);
                if (extracted > 0) {
                    transaction.commit();
                    carried = itemStack.copyWithCount(extracted);
                    player.inventoryMenu.setCarried(carried);
                    changed = true;
                }
            }
        }
        if (changed) {
            player.getInventory().setChanged();
            player.inventoryMenu.broadcastChanges();
        }
        return new InteractionResult(player.inventoryMenu.getCarried().copy(), changed, 0, notice);
    }

    @RemoteCallable(validator = CursorReturnValidator.class)
    public static void returnCarriedToInventory(UUID playerId, long sourcePos) {
        ServerPlayer player = StorageServerStub.getServerPlayer(playerId);
        ItemStack carried = player.inventoryMenu.getCarried();
        if (carried.isEmpty()) return;
        player.inventoryMenu.setCarried(ItemStack.EMPTY);
        if (!player.getInventory().add(carried)) player.drop(carried, false, Prediction.SERVER_ONLY);
        player.inventoryMenu.broadcastChanges();
    }

    @RemoteCallable(validator = StorageAccessValidator.class)
    public static DepositResult deposit(UUID playerId, long sourcePos, boolean all, boolean pour) {
        StorageView view = StorageServerStub.getView(StorageServerStub.getAndClear(), playerId, sourcePos);
        ServerPlayer player = StorageServerStub.getServerPlayer(playerId);
        StorageServerStub stub = StorageServerStub.get(playerId, view.primary().getId());
        Map<ItemResource, Integer> moved = new HashMap<>();
        boolean changed = false;
        for (int slot = Inventory.SELECTION_SIZE; slot < Inventory.INVENTORY_SIZE; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.isEmpty()) continue;
            if (pour && StorageServerStub.pourIntoFluidPort(player, view, stack, stack.getCount()) > 0) {
                if (stack.isEmpty()) player.getInventory().setItem(slot, ItemStack.EMPTY);
                changed = true;
                continue;
            }
            if (!all && !StorageServerStub.matchesStorageItem(view, stack)) continue;
            try (Transaction transaction = Transaction.openRoot()) {
                int inserted = view.insert(ItemResource.of(stack), stack.getCount(), transaction);
                if (inserted > 0) {
                    transaction.commit();
                    moved.merge(ItemResource.of(stack), inserted, Integer::sum);
                    stack.shrink(inserted);
                    changed = true;
                }
            }
        }
        if (changed) {
            StorageServerStub.recordUndo(stub, moved);
            player.getInventory().setChanged();
            player.inventoryMenu.broadcastChanges();
        }
        return new DepositResult(changed);
    }

    @RemoteCallable(validator = StorageAccessValidator.class)
    public static boolean quickMoveToStorage(
        UUID playerId, long sourcePos,
        @CallableParam(clazz = StorageServerStub.class, field = "ORDER_STREAM_CODEC") IntList slots
    ) {
        if (slots.isEmpty() || slots.size() > StorageServerStub.MAX_SYNC_SLOTS) {
            StorageServerStub.REGISTRIES.remove();
            throw new IllegalArgumentException("Invalid quick move slots");
        }
        StorageView view = StorageServerStub.getView(StorageServerStub.getAndClear(), playerId, sourcePos);
        ServerPlayer player = StorageServerStub.getServerPlayer(playerId);
        StorageServerStub stub = StorageServerStub.get(playerId, view.primary().getId());
        Map<ItemResource, Integer> moved = new HashMap<>();
        IntOpenHashSet visited = new IntOpenHashSet(slots.size());
        boolean changed = false;
        for (int slot : slots) {
            if (slot < 0 || slot >= Inventory.INVENTORY_SIZE || !visited.add(slot)) continue;
            changed |= StorageServerStub.moveInventoryStackToStorage(player, view, slot, shouldPourFluid(playerId, 0), moved) > 0;
        }
        if (changed) {
            StorageServerStub.recordUndo(stub, moved);
            player.getInventory().setChanged();
            player.inventoryMenu.broadcastChanges();
        }
        return changed;
    }

    private static final class CraftingTarget {
        private final StorageView view;
        private final ServerPlayer player;
        private @Nullable ItemStack terminal;

        private CraftingTarget(StorageView view, ServerPlayer player, @Nullable ItemStack terminal) {
            this.view = view;
            this.player = player;
            this.terminal = terminal;
        }

        CraftingStorage read() {
            return this.terminal == null ? this.view.primary().getCrafting()
                : this.terminal.getOrDefault(ModComponents.CRAFTING, CraftingStorage.EMPTY);
        }

        void write(CraftingStorage crafting) {
            if (this.terminal == null) this.view.primary().setCrafting(crafting);
            else {
                this.terminal = TerminalItem.setCrafting(this.player, this.terminal, crafting);
                this.player.getInventory().setChanged();
            }
            this.player.inventoryMenu.broadcastChanges();
        }
    }

    private static CraftingTarget resolveCraftingTarget(ServerPlayer player, long sourcePos) {
        StorageView view = StorageServerStub.getView(StorageServerStub.getAndClear(), player.getGameProfile().id(), sourcePos, true);
        ItemStack terminal = TerminalSessions.contains(player.getUUID(), sourcePos) ? TerminalSessions.terminal(player, sourcePos) : null;
        return new CraftingTarget(view, player, terminal);
    }

    private static boolean carriesCraftingTerminal(CraftingTarget target) {
        return target.terminal != null && target.player.inventoryMenu.getCarried() == target.terminal;
    }

    private static ItemStack craftingInput(CraftingStorage state, int slot) {
        if (slot < 0 || slot > CraftingStorage.CRAFTING_GRID_SIZE) throw new IllegalArgumentException("Invalid crafting slot: " + slot);
        return slot == 0 ? state.stonecutterInput() : state.craftingInput().get(slot - 1);
    }

    @RemoteCallable(validator = CraftingAccessValidator.class)
    public static InteractionResult craftingQuickCraft(
        UUID playerId, long sourcePos, int button,
        @CallableParam(clazz = StorageServerStub.class, field = "ORDER_STREAM_CODEC") IntList craftingSlots,
        @CallableParam(clazz = StorageServerStub.class, field = "ORDER_STREAM_CODEC") IntList inventorySlots,
        @CallableParam(clazz = ItemStack.class, field = "OPTIONAL_STREAM_CODEC") ItemStack clientCarried
    ) {
        ServerPlayer player = getServerPlayer(playerId);
        final CraftingTarget target = resolveCraftingTarget(player, sourcePos);
        if (carriesCraftingTerminal(target)) return new InteractionResult(player.inventoryMenu.getCarried(), false);
        cancelCraftingBatch(playerId, sourcePos);
        ItemStack carried = player.hasInfiniteMaterials() ? clientCarried : player.containerMenu.getCarried();
        if (button < 0 || button > 2 || carried.isEmpty() || button == 2 && !player.hasInfiniteMaterials()) {
            return new InteractionResult(carried, false);
        }
        if (craftingSlots.size() > MAX_SYNC_SLOTS || inventorySlots.size() > MAX_SYNC_SLOTS) {
            throw new IllegalArgumentException("Too many crafting drag targets");
        }
        IntList targets = new IntArrayList();
        IntSet visited = new IntOpenHashSet();
        for (int slot : craftingSlots) {
            if (slot >= 0 && slot <= CraftingStorage.CRAFTING_GRID_SIZE && visited.add(slot)) targets.add(slot);
        }
        for (int slot : inventorySlots) {
            if (slot >= 0 && slot < Inventory.INVENTORY_SIZE && visited.add(slot + 10)) targets.add(slot + 10);
        }
        if (targets.isEmpty()) return new InteractionResult(carried, false);
        boolean clone = button == 2;
        int perSlot = switch (button) {
            case 0 -> carried.getCount() / targets.size();
            case 2 -> carried.getMaxStackSize();
            default -> 1;
        };
        ItemStack remaining = carried.copy();
        CraftingStorage crafting = target.read();
        boolean changed = false;
        boolean stoneAccepted = !player.level().recipeAccess().stonecutterRecipes().selectByInput(carried).entries().isEmpty();
        for (int targetSlot : targets) {
            if (!clone && remaining.isEmpty()) break;
            if (targetSlot == 0 && !stoneAccepted) continue;
            ItemStack current = targetSlot < 10 ? craftingInput(crafting, targetSlot)
                : player.getInventory().getItem(targetSlot - 10);
            if (!current.isEmpty() && !ItemStack.isSameItemSameComponents(current, carried)) continue;
            int room = carried.getMaxStackSize() - current.getCount();
            int placed = Math.min(room, clone ? perSlot : Math.min(perSlot, remaining.getCount()));
            if (placed <= 0) continue;
            ItemStack next = carried.copyWithCount(current.getCount() + placed);
            if (targetSlot < 10) crafting = withCraftingInput(crafting, targetSlot, next);
            else player.getInventory().setItem(targetSlot - 10, next);
            if (!clone) remaining.shrink(placed);
            changed = true;
        }
        if (!changed) return new InteractionResult(carried, false);
        target.write(crafting);
        player.getInventory().setChanged();
        player.containerMenu.setCarried(remaining);
        player.containerMenu.broadcastChanges();
        return new InteractionResult(remaining, true);
    }

    @RemoteCallable(validator = CraftingAccessValidator.class)
    public static InteractionResult craftingPickupAll(
        UUID playerId, long sourcePos, int slot,
        @CallableParam(clazz = ItemStack.class, field = "OPTIONAL_STREAM_CODEC") ItemStack clientCarried
    ) {
        ServerPlayer player = getServerPlayer(playerId);
        CraftingTarget target = resolveCraftingTarget(player, sourcePos);
        cancelCraftingBatch(playerId, sourcePos);
        ItemStack carried = player.containerMenu.getCarried();
        if (slot < 0 || slot > CraftingStorage.CRAFTING_GRID_SIZE) return new InteractionResult(carried, false);
        ItemStack current = craftingInput(target.read(), slot);
        if (!carried.isEmpty() && !current.isEmpty() && !ItemStack.isSameItemSameComponents(carried, current)) {
            return new InteractionResult(carried, false);
        }
        return collectCraftingInputs(target, slot, true);
    }

    @RemoteCallable(validator = CraftingAccessValidator.class)
    public static InteractionResult craftingPickupIntoCarried(
        UUID playerId, long sourcePos,
        @CallableParam(clazz = ItemStack.class, field = "OPTIONAL_STREAM_CODEC") ItemStack clientCarried
    ) {
        ServerPlayer player = getServerPlayer(playerId);
        CraftingTarget target = resolveCraftingTarget(player, sourcePos);
        cancelCraftingBatch(playerId, sourcePos);
        return collectCraftingInputs(target, -1, false);
    }

    private static InteractionResult collectCraftingInputs(CraftingTarget target, int first, boolean includeInventory) {
        CraftingStorage state = target.read();
        ItemStack carried = target.player.containerMenu.getCarried();
        // 收集不创建物品，即使是创造玩家也不能用客户端旧快照替换服务端指针。
        ItemStack sample = carried;
        if (sample.isEmpty() && first >= 0) {
            sample = craftingInput(state, first);
        }
        if (sample.isEmpty()) return new InteractionResult(carried, false);
        int count = carried.getCount();
        int maximum = sample.getMaxStackSize();
        IntList order = new IntArrayList();
        if (first >= 0) order.add(first);
        for (int slot = 0; slot <= CraftingStorage.CRAFTING_GRID_SIZE; slot++) {
            if (slot != first) order.add(slot);
        }
        for (int slot : order) {
            if (count >= maximum) break;
            ItemStack current = craftingInput(state, slot);
            if (current.isEmpty() || !ItemStack.isSameItemSameComponents(current, sample)) continue;
            int take = Math.min(current.getCount(), maximum - count);
            state = withCraftingInput(state, slot, current.copyWithCount(current.getCount() - take));
            count += take;
        }
        if (includeInventory) {
            for (int slot = 0; slot < Inventory.INVENTORY_SIZE && count < maximum; slot++) {
                ItemStack current = target.player.getInventory().getItem(slot);
                if (current.isEmpty() || !ItemStack.isSameItemSameComponents(current, sample)) continue;
                int take = Math.min(current.getCount(), maximum - count);
                target.player.getInventory().setItem(slot, current.copyWithCount(current.getCount() - take));
                count += take;
            }
        }
        if (count == carried.getCount()) return new InteractionResult(carried, false);
        carried = sample.copyWithCount(count);
        target.write(state);
        target.player.getInventory().setChanged();
        target.player.containerMenu.setCarried(carried);
        target.player.containerMenu.broadcastChanges();
        return new InteractionResult(carried, true);
    }

    private static CraftingStorage withCraftingInput(CraftingStorage state, int slot, ItemStack stack) {
        return slot == 0 ? state.withStonecutterInput(stack) : state.withCraftingSlot(slot - 1, stack);
    }

    @RemoteCallable(validator = CraftingAccessValidator.class)
    public static boolean craftingQuickMoveOut(UUID playerId, long sourcePos, int slot) {
        ServerPlayer player = getServerPlayer(playerId);
        CraftingTarget target = resolveCraftingTarget(player, sourcePos);
        cancelCraftingBatch(playerId, sourcePos);
        CraftingStorage state = target.read();
        ItemStack stack = craftingInput(state, slot);
        if (stack.isEmpty()) return false;
        int remaining = stack.getCount();
        try (Transaction transaction = Transaction.openRoot()) {
            ItemResource resource = ItemResource.of(stack);
            remaining -= PlayerInventoryWrapper.of(player).getMainSlots().insert(resource, remaining, transaction);
            if (remaining > 0) remaining -= target.view.insert(resource, remaining, transaction);
            if (remaining == stack.getCount()) return false;
            transaction.commit();
        }
        target.write(withCraftingInput(state, slot, stack.copyWithCount(remaining)));
        return true;
    }

    @RemoteCallable(validator = CraftingAccessValidator.class)
    public static InteractionResult craftingThrowSlot(UUID playerId, long sourcePos, int slot, boolean stack) {
        ServerPlayer player = getServerPlayer(playerId);
        CraftingTarget target = resolveCraftingTarget(player, sourcePos);
        cancelCraftingBatch(playerId, sourcePos);
        ItemStack carried = player.containerMenu.getCarried();
        if (!carried.isEmpty()) return new InteractionResult(carried, false);
        CraftingStorage state = target.read();
        ItemStack item = craftingInput(state, slot);
        if (item.isEmpty()) return new InteractionResult(carried, false);
        int amount = stack ? item.getCount() : 1;
        target.write(withCraftingInput(state, slot, item.copyWithCount(item.getCount() - amount)));
        player.drop(item.copyWithCount(amount), true, Prediction.SERVER_ONLY);
        player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
        return new InteractionResult(carried, true);
    }

    @RemoteCallable(validator = CraftingAccessValidator.class)
    public static InteractionResult craftingCloneSlot(UUID playerId, long sourcePos, int slot) {
        ServerPlayer player = getServerPlayer(playerId);
        CraftingTarget target = resolveCraftingTarget(player, sourcePos);
        ItemStack carried = player.containerMenu.getCarried();
        if (!player.isCreative() || !carried.isEmpty()) return new InteractionResult(carried, false);
        ItemStack item = craftingInput(target.read(), slot);
        if (item.isEmpty()) return new InteractionResult(carried, false);
        carried = item.copyWithCount(item.getMaxStackSize());
        player.containerMenu.setCarried(carried);
        player.containerMenu.broadcastChanges();
        return new InteractionResult(carried, true);
    }

    private record CraftOperation(
        Identifier recipeId, ItemStack result, CraftingStorage next, List<ItemStack> remainders, boolean consumed,
        RecipeHolder<?> recipe, List<ItemStack> inputs
    ) {
    }

    @RemoteCallable(validator = CraftingAccessValidator.class)
    public static InteractionResult craftingTakeResult(UUID playerId, long sourcePos, boolean stonecutter, boolean shift) {
        ServerPlayer player = StorageServerStub.getServerPlayer(playerId);
        CraftingTarget target = StorageServerStub.resolveCraftingTarget(player, sourcePos);
        cancelCraftingBatch(playerId, sourcePos);
        CraftingStorage crafting = target.read();
        ItemStack carried = player.containerMenu.getCarried();
        CraftOperation operation = StorageServerStub.prepareCraftOperation(player, crafting, stonecutter, null);
        if (operation == null || operation.result.isEmpty()) return new InteractionResult(carried, false).withCrafting(target.read());
        ItemStack result = operation.result;
        int overflow = 0;
        if (!shift) {
            if (!carried.isEmpty() && (!ItemStack.isSameItemSameComponents(carried, result)
                || carried.getCount() + result.getCount() > carried.getMaxStackSize())) {
                return new InteractionResult(carried, false).withCrafting(target.read());
            }
            player.containerMenu.setCarried(result.copyWithCount(result.getCount() + carried.getCount()));
        } else {
            int inserted = StorageServerStub.placeCraftResult(target, result, crafting.toStorage());
            if (inserted == 0) return new InteractionResult(carried, false).withCrafting(target.read());
            overflow = result.getCount() - inserted;
        }
        // 先准备全部剩余物，再发放产物和写回输入；每个取出路径都只执行一次消耗。
        StorageServerStub.applyCraftOperation(target, operation, crafting.toStorage());
        if (overflow > 0) player.drop(result.copyWithCount(overflow), false, Prediction.SERVER_ONLY);
        int refilled = StorageServerStub.refillCrafting(target, crafting);
        player.getInventory().setChanged();
        player.containerMenu.broadcastChanges();
        return new InteractionResult(player.containerMenu.getCarried(), true, refilled).withCrafting(target.read());
    }

    /**
     * 按 Polymorph 中玩家的选择解析 ② 的合成配方；未安装 Polymorph 或玩家尚未选择时返回 null。
     *
     * <p>服务端所有「未显式指定配方」的解析都走这里，玩家在仓储界面切换冲突配方的结果
     * 才会真正生效。</p>
     */
    @Nullable
    private static RecipeHolder<CraftingRecipe> selectedCraftingRecipe(
        ServerPlayer player,
        CraftingInput input
    ) {
        if (input.isEmpty()) {
            return null;
        }
        RecipeHolder<?> selected = StoragePolymorphBridge.playerRecipe(
            player,
            player.containerMenu,
            input,
            player.level()
        );
        if (selected != null && selected.value() instanceof CraftingRecipe recipe) {
            return new RecipeHolder<>(selected.id(), recipe);
        }
        return null;
    }

    private static @Nullable CraftOperation prepareCraftOperation(
        ServerPlayer player, CraftingStorage crafting, boolean stonecutter, @Nullable Identifier lockedId
    ) {
        if (stonecutter) {
            ItemStack input = crafting.stonecutterInput();
            if (input.isEmpty()) return null;
            var choices = player.level().recipeAccess().stonecutterRecipes().selectByInput(input).entries().stream()
                .flatMap(entry -> entry.recipe().recipe().stream()).toList();
            int selected = crafting.stonecutterSelected();
            if (selected < 0 || selected >= choices.size()) return null;
            Identifier recipeId = choices.get(selected).id().identifier();
            if (lockedId != null && !lockedId.equals(recipeId)) return null;
            ItemStack result = choices.get(selected).value().assemble(new SingleRecipeInput(input));
            return new CraftOperation(recipeId, result,
                crafting.withStonecutterInput(input.copyWithCount(input.getCount() - 1)), List.of(), true,
                choices.get(selected), List.of(input.copy()));
        }
        var positioned = CraftingInput.ofPositioned(3, 3, crafting.craftingInput());
        var input = positioned.input();
        @Nullable RecipeHolder<?> holder;
        if (lockedId == null) {
            List<RecipeHolder<CraftingRecipe>> matches = RecipesRecord.getRecipes(player.level())
                .getRecipesFor(RecipeType.CRAFTING, input, player.level()).toList();
            // 只有一个匹配配方时不存在冲突，无需向 Polymorph 询问
            holder = matches.size() > 1 ? StorageServerStub.selectedCraftingRecipe(player, input) : null;
            if (holder == null && !matches.isEmpty()) {
                holder = matches.getFirst();
            }
        } else {
            holder = player.level().getServer().getRecipeManager().recipeMap()
                .byKey(ResourceKey.create(Registries.RECIPE, lockedId));
        }
        if (holder == null || !(holder.value() instanceof CraftingRecipe recipe)) return null;
        if (lockedId != null && !recipe.matches(input, player.level())) return null;
        ItemStack result;
        List<ItemStack> remaining;
        final var previousPlayer = CommonHooks.getCraftingPlayer();
        CommonHooks.setCraftingPlayer(player);
        try {
            result = recipe.assemble(input);
            remaining = recipe.getRemainingItems(input);
        } finally {
            CommonHooks.setCraftingPlayer(previousPlayer);
        }
        if (result.isEmpty()) return null;
        List<ItemStack> grid = new ArrayList<>(crafting.craftingInput());
        List<ItemStack> overflow = new ArrayList<>();
        boolean consumed = false;
        for (int row = 0; row < input.height(); row++) {
            for (int column = 0; column < input.width(); column++) {
                int slot = column + positioned.left() + (row + positioned.top()) * 3;
                ItemStack current = grid.get(slot);
                if (current.isEmpty()) continue;
                ItemStack next = current.copyWithCount(current.getCount() - 1);
                int index = column + row * input.width();
                ItemStack remainder = index < remaining.size() ? remaining.get(index).copy() : ItemStack.EMPTY;
                if (!remainder.isEmpty()) {
                    if (next.isEmpty()) {
                        next = remainder;
                    } else if (ItemStack.isSameItemSameComponents(next, remainder)) {
                        next.grow(remainder.getCount());
                    } else {
                        overflow.add(remainder);
                    }
                }
                grid.set(slot, next);
                consumed |= !ItemStack.isSameItemSameComponents(current, next) || current.getCount() != next.getCount();
            }
        }
        return new CraftOperation(holder.id().identifier(), result, crafting.withCraftingInput(grid), overflow, consumed,
            holder, crafting.craftingInput().stream().map(ItemStack::copy).toList());
    }

    private static void applyCraftOperation(CraftingTarget target, CraftOperation operation, boolean storageFirst) {
        ServerPlayer player = target.player;
        operation.result.onCraftedBy(player, operation.result.getCount());
        if (operation.recipe.value() instanceof CraftingRecipe) {
            EventHooks.firePlayerCraftingEvent(player, operation.result, new SimpleContainer(operation.inputs.toArray(ItemStack[]::new)));
        }
        player.triggerRecipeCrafted(operation.recipe, operation.inputs);
        if (!operation.recipe.value().isSpecial()) player.awardRecipes(List.of(operation.recipe));
        if (operation.consumed) target.write(operation.next);
        for (ItemStack remainder : operation.remainders) {
            StorageServerStub.returnCraftingStack(target, remainder, storageFirst);
        }
    }

    private record TakeAllKey(UUID player, long sourcePos) {
    }

    private record TakeAllSession(
        UUID storageId, Identifier dimension, Identifier recipeId, boolean stonecutter,
        int remaining, CraftingStorage template, CraftingStorage expected
    ) {
    }

    private static int craftBudget(ItemStack result, int multiplier) {
        long batches = Math.max(1, result.getMaxStackSize() / Math.max(1, result.getCount()));
        return (int) Math.min(Integer.MAX_VALUE, batches * Math.max(1L, multiplier));
    }

    private static boolean sameCraftingState(CraftingStorage left, CraftingStorage right) {
        if (left.autoFill() != right.autoFill() || left.toStorage() != right.toStorage()
            || left.stonecutterSelected() != right.stonecutterSelected()
            || !ItemStack.matches(left.stonecutterInput(), right.stonecutterInput())) return false;
        for (int slot = 0; slot < CraftingStorage.CRAFTING_GRID_SIZE; slot++) {
            if (!ItemStack.matches(left.craftingInput().get(slot), right.craftingInput().get(slot))) return false;
        }
        return true;
    }

    private static CraftingStorage copyCraftingState(CraftingStorage state) {
        return state.withStonecutterInput(state.stonecutterInput().copy())
            .withCraftingInput(state.craftingInput().stream().map(ItemStack::copy).toList());
    }

    private static void cancelCraftingBatch(UUID player, long sourcePos) {
        CRAFTING_BATCHES.remove(new TakeAllKey(player, sourcePos));
    }

    @RemoteCallable(validator = CraftingAccessValidator.class)
    public static TakeAllResult craftingTakeAll(UUID playerId, long sourcePos, boolean stonecutter, int multiplier) {
        ServerPlayer player = StorageServerStub.getServerPlayer(playerId);
        CraftingTarget target = StorageServerStub.resolveCraftingTarget(player, sourcePos);
        TakeAllKey key = new TakeAllKey(playerId, sourcePos);
        TakeAllSession session = CRAFTING_BATCHES.remove(key);
        CraftingStorage initial = target.read();
        if (session != null && (session.stonecutter != stonecutter
            || !session.storageId.equals(target.view.primary().getId())
            || !session.dimension.equals(player.level().dimension().identifier())
            || !sameCraftingState(session.expected, initial))) {
            return new TakeAllResult(player.containerMenu.getCarried(), false, true, 0);
        }
        CraftingStorage template = session == null ? copyCraftingState(initial) : session.template;
        Identifier lockedId = session == null ? null : session.recipeId;
        int remaining = session == null ? -1 : session.remaining;
        boolean changed = false;
        int refilled = 0;
        for (int iteration = 0; iteration < CRAFTING_TAKE_ALL_CHUNK; iteration++) {
            CraftingStorage crafting = target.read();
            CraftOperation operation = prepareCraftOperation(player, crafting, stonecutter, lockedId);
            if (operation == null || operation.result.isEmpty()) {
                int filled = refillCrafting(target, template);
                refilled |= filled;
                if (filled != 0) continue;
                return finishCraftingBatch(player, changed, true, refilled);
            }
            if (lockedId == null) {
                lockedId = operation.recipeId;
                if (template.autoFill()) remaining = craftBudget(operation.result, multiplier);
            }
            int inserted = placeBatchCraftResult(target, operation.result, crafting.toStorage());
            if (inserted == 0) return finishCraftingBatch(player, changed, true, refilled);
            applyCraftOperation(target, operation, crafting.toStorage());
            changed = true;
            if (inserted < operation.result.getCount()) {
                player.drop(operation.result.copyWithCount(operation.result.getCount() - inserted), false, Prediction.SERVER_ONLY);
                return finishCraftingBatch(player, true, true, refilled);
            }
            if (!operation.consumed) return finishCraftingBatch(player, true, true, refilled);
            // 预算结束时也恢复已耗尽的模板槽，避免桶、瓶等剩余物覆盖下一次点击的补料模板。
            refilled |= refillCrafting(target, template);
            if (remaining > 0 && --remaining == 0) return finishCraftingBatch(player, true, true, refilled);
            CraftingStorage after = target.read();
            if (stonecutter ? after.stonecutterInput().isEmpty() : after.craftingInput().stream().allMatch(ItemStack::isEmpty)) {
                return finishCraftingBatch(player, true, true, refilled);
            }
        }
        if (lockedId != null) {
            CRAFTING_BATCHES.put(key, new TakeAllSession(target.view.primary().getId(), player.level().dimension().identifier(),
                lockedId, stonecutter, remaining, template, copyCraftingState(target.read())));
        }
        return finishCraftingBatch(player, changed, false, refilled);
    }

    private static TakeAllResult finishCraftingBatch(ServerPlayer player, boolean changed, boolean done, int refilled) {
        if (changed) player.getInventory().setChanged();
        player.containerMenu.broadcastChanges();
        return new TakeAllResult(player.containerMenu.getCarried(), changed, done, refilled);
    }

    private static int placeBatchCraftResult(CraftingTarget target, ItemStack result, boolean storageFirst) {
        if (storageFirst) return placeCraftResult(target, result, true);
        ItemResource resource = ItemResource.of(result);
        try (Transaction transaction = Transaction.openRoot()) {
            int remaining = result.getCount()
                - PlayerInventoryWrapper.of(target.player).getMainSlots().insert(resource, result.getCount(), transaction);
            ItemStack carried = target.player.containerMenu.getCarried();
            if (remaining > 0 && (carried.isEmpty() || ItemStack.isSameItemSameComponents(carried, result))) {
                remaining -= CarriedSlotWrapper.of(target.player.containerMenu).insert(resource, remaining, transaction);
            }
            if (remaining != 0) return 0;
            transaction.commit();
        }
        return result.getCount();
    }

    @RemoteCallable(validator = CraftingAccessValidator.class)
    public static InteractionResult craftingThrowResult(UUID playerId, long sourcePos, boolean stonecutter, boolean stack) {
        ServerPlayer player = StorageServerStub.getServerPlayer(playerId);
        CraftingTarget target = StorageServerStub.resolveCraftingTarget(player, sourcePos);
        cancelCraftingBatch(playerId, sourcePos);
        if (!player.containerMenu.getCarried().isEmpty()) return new InteractionResult(player.containerMenu.getCarried(), false);
        CraftingStorage template = target.read();
        Identifier lockedId = null;
        boolean changed = false;
        int refilled = 0;
        int limit = 1;
        for (int performed = 0; performed < limit; performed++) {
            CraftOperation operation = prepareCraftOperation(player, target.read(), stonecutter, lockedId);
            if (operation == null || operation.result.isEmpty()) break;
            if (lockedId == null) {
                lockedId = operation.recipeId;
                if (stack) limit = Math.min(CRAFTING_TAKE_ALL_CHUNK, craftBudget(operation.result, 1));
            }
            player.drop(operation.result.copy(), true, Prediction.SERVER_ONLY);
            applyCraftOperation(target, operation, template.toStorage());
            changed = true;
            if (!operation.consumed) break;
            refilled |= refillCrafting(target, template);
        }
        if (changed) {
            player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
            player.getInventory().setChanged();
            player.containerMenu.broadcastChanges();
        }
        return new InteractionResult(player.containerMenu.getCarried(), changed, refilled);
    }

    private static int placeCraftResult(CraftingTarget target, ItemStack result, boolean storageFirst) {
        ItemResource resource = ItemResource.of(result);
        int remaining = result.getCount();
        try (Transaction transaction = Transaction.openRoot()) {
            if (storageFirst) remaining -= target.view.insert(resource, remaining, transaction);
            remaining -= PlayerInventoryWrapper.of(target.player).getMainSlots().insert(resource, remaining, transaction);
            if (remaining > 0) {
                ItemStack carried = target.player.containerMenu.getCarried();
                if (carried.isEmpty() || ItemStack.isSameItemSameComponents(carried, result)) {
                    int room = result.getMaxStackSize() - carried.getCount();
                    if (remaining <= room) {
                        remaining -= CarriedSlotWrapper.of(target.player.containerMenu).insert(resource, remaining, transaction);
                    }
                }
            }
            if (!storageFirst && remaining > 0) remaining -= target.view.insert(resource, remaining, transaction);
            if (remaining == result.getCount()) return 0;
            transaction.commit();
        }
        return result.getCount() - remaining;
    }

    private static void returnCraftingStack(CraftingTarget target, ItemStack stack, boolean storageFirst) {
        if (stack.isEmpty()) return;
        ItemResource resource = ItemResource.of(stack);
        int remaining = stack.getCount();
        try (Transaction transaction = Transaction.openRoot()) {
            if (storageFirst) remaining -= target.view.insert(resource, remaining, transaction);
            remaining -= PlayerInventoryWrapper.of(target.player).getMainSlots().insert(resource, remaining, transaction);
            if (!storageFirst && remaining > 0) remaining -= target.view.insert(resource, remaining, transaction);
            transaction.commit();
        }
        if (remaining > 0) target.player.drop(stack.copyWithCount(remaining), false, Prediction.SERVER_ONLY);
    }

    private static int refillCrafting(CraftingTarget target, CraftingStorage template) {
        if (!template.autoFill()) return 0;
        final CraftingStorage before = target.read();
        CraftingStorage current = before;
        int mask = 0;
        if (!template.stonecutterInput().isEmpty() && current.stonecutterInput().isEmpty()
            && StorageServerStub.takeCraftingMaterial(target, template.stonecutterInput())) {
            current = current.withStonecutterInput(template.stonecutterInput().copyWithCount(1));
            mask |= 1;
        }
        for (int slot = 0; slot < CraftingStorage.CRAFTING_GRID_SIZE; slot++) {
            ItemStack wanted = template.craftingInput().get(slot);
            if (wanted.isEmpty()) continue;
            ItemStack present = current.craftingInput().get(slot);
            if (!present.isEmpty() && !ItemStack.isSameItemSameComponents(present, wanted)) {
                StorageServerStub.returnCraftingStack(target, present, false);
                current = current.withCraftingSlot(slot, ItemStack.EMPTY);
                present = ItemStack.EMPTY;
            }
            if (present.isEmpty() && StorageServerStub.takeCraftingMaterial(target, wanted)) {
                current = current.withCraftingSlot(slot, wanted.copyWithCount(1));
                mask |= 1 << (slot + 1);
            }
        }
        if (current != before) target.write(current);
        return mask;
    }

    private static boolean takeCraftingMaterial(CraftingTarget target, ItemStack wanted) {
        try (Transaction transaction = Transaction.openRoot()) {
            if (!takeCraftingMaterial(target, wanted, transaction)) return false;
            transaction.commit();
            return true;
        }
    }

    private static boolean takeCraftingMaterial(CraftingTarget target, ItemStack wanted, Transaction parent) {
        var resource = ItemResource.of(wanted);
        try (Transaction transaction = Transaction.open(parent)) {
            if (StorageServerStub.extractCraftingMaterial(target, resource, transaction)) {
                transaction.commit();
                return true;
            }
            FluidStack fluid = FluidUtil.getFirstStackContained(wanted);
            ItemStack empty = StorageServerStub.emptyContainerOf(wanted, transaction);
            if (fluid.isEmpty() || empty.isEmpty()) return false;
            var single = new ItemStacksResourceHandler(1);
            single.set(0, ItemResource.of(empty), 1);
            var handler = ItemAccess.forHandlerIndexStrict(single, 0).getCapability(Capabilities.Fluid.ITEM);
            if (handler == null || handler.insert(FluidResource.of(fluid), fluid.getAmount(), transaction) != fluid.getAmount()
                || !single.getResource(0).equals(resource)
                || !StorageServerStub.extractCraftingMaterial(target, ItemResource.of(empty), transaction)
                || StoragePortManager.drain(target.view.primary().getId(), fluid, fluid.getAmount(), transaction) != fluid.getAmount()) {
                return false;
            }
            transaction.commit();
            return true;
        }
    }

    private static boolean extractCraftingMaterial(CraftingTarget target, ItemResource resource, Transaction transaction) {
        var inventory = PlayerInventoryWrapper.of(target.player);
        for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
            if (target.terminal != null && target.player.getInventory().getItem(slot) == target.terminal) continue;
            if (inventory.extract(slot, resource, 1, transaction) == 1) return true;
        }
        return target.view.extractByResource(resource, 1, transaction) == 1;
    }

    @RemoteCallable(validator = StorageAccessValidator.class)
    public static boolean craftingTransfer(
        UUID playerId, long sourcePos, boolean stonecutter, boolean maxTransfer,
        @CallableParam(clazz = StorageServerStub.class, field = "ITEM_STACK_LIST_STREAM_CODEC") List<ItemStack> inputs,
        @CallableParam(clazz = ItemStack.class, field = "OPTIONAL_STREAM_CODEC") ItemStack stonecutterResult,
        @CallableParam(clazz = StorageServerStub.class, field = "ORDER_STREAM_CODEC") IntList requestedCounts
    ) {
        ServerPlayer player = getServerPlayer(playerId);
        final CraftingTarget target = resolveCraftingTarget(player, sourcePos);
        if (!target.view.craftingAvailable()) {
            return false;
        }
        if (inputs.isEmpty() || inputs.size() > CraftingStorage.CRAFTING_GRID_SIZE
            || requestedCounts.size() > CraftingStorage.CRAFTING_GRID_SIZE) return false;
        int rounds = 0;
        int selected = 0;
        if (stonecutter) {
            ItemStack wanted = inputs.getFirst();
            if (wanted.isEmpty()) return false;
            var recipes = player.level().recipeAccess().stonecutterRecipes().selectByInput(wanted).entries();
            if (recipes.isEmpty()) return false;
            for (int i = 0; i < recipes.size(); i++) {
                var recipe = recipes.get(i).recipe().recipe();
                if (recipe.isPresent() && ItemStack.isSameItemSameComponents(
                    recipe.get().value().assemble(new SingleRecipeInput(wanted)), stonecutterResult)) {
                    selected = i;
                    break;
                }
            }
            rounds = maxTransfer ? wanted.getMaxStackSize() : 1;
        } else {
            for (int i = 0; i < requestedCounts.size(); i++) {
                int count = requestedCounts.getInt(i);
                ItemStack wanted = i < inputs.size() ? inputs.get(i) : ItemStack.EMPTY;
                if (count < 0 || count > (wanted.isEmpty() ? 0 : wanted.getMaxStackSize())) return false;
                if (count > 0) rounds = Math.max(rounds, maxTransfer ? wanted.getMaxStackSize() / count : 1);
            }
            if (rounds == 0) return false;
        }
        cancelCraftingBatch(playerId, sourcePos);
        CraftingStorage before = target.read();
        final boolean cleared = !before.stonecutterInput().isEmpty() || before.craftingInput().stream().anyMatch(stack -> !stack.isEmpty());
        returnCraftingStack(target, before.stonecutterInput(), true);
        for (ItemStack stack : before.craftingInput()) returnCraftingStack(target, stack, true);
        CraftingStorage current = before.withStonecutterInput(ItemStack.EMPTY)
            .withCraftingInput(Collections.nCopies(CraftingStorage.CRAFTING_GRID_SIZE, ItemStack.EMPTY));
        target.write(current);
        boolean changed = cleared;
        for (int round = 0; round < rounds; round++) {
            CraftingStorage next = transferCraftingRound(target, current, stonecutter, inputs, requestedCounts);
            if (next == current) break;
            current = next;
            changed = true;
        }
        if (stonecutter) current = current.withStonecutterSelected(selected);
        target.write(current);
        player.getInventory().setChanged();
        return changed;
    }

    private static int transferCount(boolean stonecutter, IntList counts, int slot) {
        if (stonecutter) {
            return 1;
        }
        return slot < counts.size() ? counts.getInt(slot) : 0;
    }

    private static CraftingStorage transferCraftingRound(
        CraftingTarget target, CraftingStorage current, boolean stonecutter, List<ItemStack> inputs, IntList counts
    ) {
        try (Transaction transaction = Transaction.openRoot()) {
            CraftingStorage next = current;
            for (int i = 0; i < (stonecutter ? 1 : inputs.size()); i++) {
                ItemStack wanted = inputs.get(i);
                int requested = transferCount(stonecutter, counts, i);
                if (wanted.isEmpty() || requested == 0) continue;
                ItemStack present = stonecutter ? current.stonecutterInput() : current.craftingInput().get(i);
                if (requested > wanted.getMaxStackSize() - present.getCount()) continue;
                for (int amount = 0; amount < requested; amount++) {
                    if (!takeCraftingMaterial(target, wanted, transaction)) return current;
                }
                ItemStack placed = wanted.copyWithCount(present.getCount() + requested);
                next = stonecutter ? next.withStonecutterInput(placed) : next.withCraftingSlot(i, placed);
            }
            if (next == current) return current;
            transaction.commit();
            return next;
        }
    }

    private static @Nullable CraftingStorage buildCraftingRound(
        CraftingTarget target,
        CraftingStorage current,
        boolean stonecutter,
        List<ItemStack> inputs,
        IntList counts,
        Transaction transaction
    ) {
        CraftingStorage next = current;
        for (int i = 0; i < (stonecutter ? 1 : inputs.size()); i++) {
            ItemStack wanted = inputs.get(i);
            int requested = transferCount(stonecutter, counts, i);
            if (wanted.isEmpty() || requested == 0) {
                continue;
            }
            ItemStack present = stonecutter ? current.stonecutterInput() : current.craftingInput().get(i);
            if (
                !present.isEmpty() && !ItemStack.isSameItemSameComponents(present, wanted)
                || requested > wanted.getMaxStackSize() - present.getCount()
            ) {
                return null;
            }
            for (int amount = 0; amount < requested; amount++) {
                if (!StorageServerStub.takeCraftingMaterial(target, wanted, transaction)) {
                    return null;
                }
            }
            ItemStack placed = wanted.copyWithCount(present.getCount() + requested);
            next = stonecutter ? next.withStonecutterInput(placed) : next.withCraftingSlot(i, placed);
        }
        return next == current ? null : next;
    }

    public enum CraftDestination {
        GRID,
        CURSOR,
        INVENTORY;

        public static final StreamCodec<ByteBuf, CraftDestination> STREAM_CODEC =
            StreamCodecUtil.enumStreamCodec(CraftDestination.class);
    }

    public record RecipeCraftRequest(
        boolean stonecutter,
        CraftDestination destination,
        int maxBatches,
        List<ItemStack> inputs,
        ItemStack stonecutterResult,
        IntList requestedCounts,
        ItemStack clientCarried
    ) {
        public static final StreamCodec<RegistryFriendlyByteBuf, RecipeCraftRequest> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, RecipeCraftRequest::stonecutter,
            CraftDestination.STREAM_CODEC, RecipeCraftRequest::destination,
            ByteBufCodecs.VAR_INT, RecipeCraftRequest::maxBatches,
            ITEM_STACK_LIST_STREAM_CODEC, RecipeCraftRequest::inputs,
            ItemStack.OPTIONAL_STREAM_CODEC, RecipeCraftRequest::stonecutterResult,
            ORDER_STREAM_CODEC, RecipeCraftRequest::requestedCounts,
            ItemStack.OPTIONAL_STREAM_CODEC, RecipeCraftRequest::clientCarried,
            RecipeCraftRequest::new
        );
    }

    private static @Nullable CraftOperation tryExecuteCraftRound(
        ServerPlayer player,
        CraftingTarget target,
        CraftingStorage emptyState,
        RecipeCraftRequest request,
        List<ItemStack> inputs,
        IntList counts,
        boolean toCursor,
        @Nullable Identifier lockedId
    ) {
        try (Transaction transaction = Transaction.openRoot()) {
            CraftingStorage roundState = StorageServerStub.buildCraftingRound(
                target,
                emptyState,
                request.stonecutter(),
                inputs,
                counts,
                transaction
            );
            if (roundState == null) {
                return null;
            }
            CraftOperation operation = StorageServerStub.prepareCraftOperation(player, roundState, request.stonecutter(), lockedId);
            if (operation == null || operation.result.isEmpty()) {
                return null;
            }
            ItemResource resultResource = ItemResource.of(operation.result);
            if (toCursor) {
                ItemStack carried = player.containerMenu.getCarried();
                if (
                    !carried.isEmpty()
                    && (
                        !ItemStack.isSameItemSameComponents(carried, operation.result)
                        || carried.getCount() + operation.result.getCount() > operation.result.getMaxStackSize()
                    )
                ) {
                    return null;
                }
                if (
                    CarriedSlotWrapper.of(player.containerMenu)
                        .insert(resultResource, operation.result.getCount(), transaction)
                    != operation.result.getCount()
                ) {
                    return null;
                }
            } else if (
                PlayerInventoryWrapper.of(player).getMainSlots()
                    .insert(resultResource, operation.result.getCount(), transaction)
                != operation.result.getCount()
            ) {
                return null;
            }
            transaction.commit();
            return operation;
        }
    }

    private static CraftingStorage clearCraftingInputsToStorage(
        CraftingTarget target,
        CraftingStorage before,
        int selected,
        boolean stonecutter
    ) {
        StorageServerStub.returnCraftingStack(target, before.stonecutterInput(), true);
        for (ItemStack stack : before.craftingInput()) {
            StorageServerStub.returnCraftingStack(target, stack, true);
        }
        CraftingStorage emptyState = before.withStonecutterInput(ItemStack.EMPTY)
            .withCraftingInput(Collections.nCopies(CraftingStorage.CRAFTING_GRID_SIZE, ItemStack.EMPTY));
        if (stonecutter) {
            emptyState = emptyState.withStonecutterSelected(selected);
        }
        target.write(emptyState);
        return emptyState;
    }

    @RemoteCallable(validator = StorageAccessValidator.class)
    public static InteractionResult craftingExecuteRecipe(UUID playerId, long sourcePos, RecipeCraftRequest request) {
        ServerPlayer player = StorageServerStub.getServerPlayer(playerId);
        CraftingTarget target = StorageServerStub.resolveCraftingTarget(player, sourcePos);
        ItemStack currentCarried = player.containerMenu.getCarried();
        if (
            StorageServerStub.carriesCraftingTerminal(target)
            || !target.view.craftingAvailable()
            || request.maxBatches() <= 0
        ) {
            return new InteractionResult(currentCarried.copy(), false).withCrafting(target.read());
        }
        List<ItemStack> inputs = request.inputs();
        IntList counts = request.requestedCounts();
        if (
            inputs.isEmpty()
            || inputs.size() > CraftingStorage.CRAFTING_GRID_SIZE
            || counts.size() > CraftingStorage.CRAFTING_GRID_SIZE
        ) {
            return new InteractionResult(currentCarried.copy(), false).withCrafting(target.read());
        }
        int maxGridRounds;
        int selected = 0;
        if (request.stonecutter()) {
            ItemStack wanted = inputs.getFirst();
            if (wanted.isEmpty()) {
                return new InteractionResult(currentCarried.copy(), false).withCrafting(target.read());
            }
            var recipes = player.level().recipeAccess().stonecutterRecipes().selectByInput(wanted).entries();
            if (recipes.isEmpty()) {
                return new InteractionResult(currentCarried.copy(), false).withCrafting(target.read());
            }
            int matched = -1;
            for (int i = 0; i < recipes.size(); i++) {
                var recipe = recipes.get(i).recipe().recipe();
                if (
                    recipe.isPresent()
                    && ItemStack.isSameItemSameComponents(
                        recipe.get().value().assemble(new SingleRecipeInput(wanted)),
                        request.stonecutterResult()
                    )
                ) {
                    matched = i;
                    break;
                }
            }
            if (matched < 0 && (!request.stonecutterResult().isEmpty() || request.destination() != CraftDestination.GRID)) {
                return new InteractionResult(currentCarried.copy(), false).withCrafting(target.read());
            }
            selected = Math.max(0, matched);
            maxGridRounds = Math.min(request.maxBatches(), wanted.getMaxStackSize());
        } else {
            maxGridRounds = request.maxBatches();
            boolean hasInput = false;
            for (int i = 0; i < counts.size(); i++) {
                int count = counts.getInt(i);
                ItemStack wanted = i < inputs.size() ? inputs.get(i) : ItemStack.EMPTY;
                if (count < 0 || count > (wanted.isEmpty() ? 0 : wanted.getMaxStackSize())) {
                    return new InteractionResult(currentCarried.copy(), false).withCrafting(target.read());
                }
                if (count > 0) {
                    hasInput = true;
                    maxGridRounds = Math.min(maxGridRounds, wanted.getMaxStackSize() / count);
                }
            }
            if (!hasInput || maxGridRounds <= 0) {
                return new InteractionResult(currentCarried.copy(), false).withCrafting(target.read());
            }
        }
        StorageServerStub.cancelCraftingBatch(playerId, sourcePos);
        CraftingStorage before = target.read();
        boolean hadGridItems = !before.stonecutterInput().isEmpty()
            || before.craftingInput().stream().anyMatch(stack -> !stack.isEmpty());
        if (request.destination() == CraftDestination.GRID) {
            CraftingStorage current = StorageServerStub.clearCraftingInputsToStorage(
                target,
                before,
                selected,
                request.stonecutter()
            );
            boolean placed = false;
            for (int round = 0; round < maxGridRounds; round++) {
                try (Transaction transaction = Transaction.openRoot()) {
                    CraftingStorage next = StorageServerStub.buildCraftingRound(
                        target,
                        current,
                        request.stonecutter(),
                        inputs,
                        counts,
                        transaction
                    );
                    if (next == null) {
                        break;
                    }
                    transaction.commit();
                    current = next;
                    placed = true;
                }
            }
            target.write(current);
            if (hadGridItems || placed) {
                player.getInventory().setChanged();
                player.containerMenu.broadcastChanges();
            }
            return new InteractionResult(player.containerMenu.getCarried().copy(), hadGridItems || placed).withCrafting(target.read());
        }
        CraftingStorage emptyState = before.withStonecutterInput(ItemStack.EMPTY)
            .withCraftingInput(Collections.nCopies(CraftingStorage.CRAFTING_GRID_SIZE, ItemStack.EMPTY));
        if (request.stonecutter()) {
            emptyState = emptyState.withStonecutterSelected(selected);
        }
        boolean toCursor = request.destination() == CraftDestination.CURSOR;
        if (toCursor && player.hasInfiniteMaterials()) {
            player.containerMenu.setCarried(request.clientCarried().copy());
        }
        int limit = toCursor ? 1 : Math.min(request.maxBatches(), StorageServerStub.MAX_RECIPE_CRAFT_BATCHES);
        Identifier lockedId = null;
        boolean cleared = false;
        boolean crafted = false;
        for (int performed = 0; performed < limit; performed++) {
            boolean missingDirectMaterials;
            try (Transaction check = Transaction.openRoot()) {
                missingDirectMaterials = StorageServerStub.buildCraftingRound(
                    target,
                    emptyState,
                    request.stonecutter(),
                    inputs,
                    counts,
                    check
                ) == null;
            }
            if (missingDirectMaterials && !cleared && hadGridItems) {
                // 网格内的材料已被客户端计入可用池，仓储与背包直扣不足时再退回网格重试。
                emptyState = StorageServerStub.clearCraftingInputsToStorage(target, before, selected, request.stonecutter());
                cleared = true;
            }
            CraftOperation operation = StorageServerStub.tryExecuteCraftRound(
                player,
                target,
                emptyState,
                request,
                inputs,
                counts,
                toCursor,
                lockedId
            );
            if (operation == null) {
                break;
            }
            if (lockedId == null) {
                lockedId = operation.recipeId;
                if (!toCursor && request.maxBatches() == Integer.MAX_VALUE) {
                    limit = Math.min(StorageServerStub.MAX_RECIPE_CRAFT_BATCHES, StorageServerStub.craftBudget(operation.result, 1));
                }
            }
            operation.result.onCraftedBy(player, operation.result.getCount());
            if (operation.recipe.value() instanceof CraftingRecipe) {
                EventHooks.firePlayerCraftingEvent(
                    player,
                    operation.result,
                    new SimpleContainer(operation.inputs.toArray(ItemStack[]::new))
                );
            }
            player.triggerRecipeCrafted(operation.recipe, operation.inputs);
            if (!operation.recipe.value().isSpecial()) {
                player.awardRecipes(List.of(operation.recipe));
            }
            StorageServerStub.returnCraftingStack(target, operation.next.stonecutterInput(), false);
            for (ItemStack slotRemainder : operation.next.craftingInput()) {
                StorageServerStub.returnCraftingStack(target, slotRemainder, false);
            }
            for (ItemStack remainder : operation.remainders) {
                StorageServerStub.returnCraftingStack(target, remainder, false);
            }
            crafted = true;
            if (!operation.consumed) {
                break;
            }
        }
        if (cleared || crafted) {
            player.getInventory().setChanged();
            player.containerMenu.broadcastChanges();
        }
        return new InteractionResult(player.containerMenu.getCarried().copy(), cleared || crafted).withCrafting(target.read());
    }

    @RemoteCallable(validator = CraftingAccessValidator.class)
    public static InteractionResult craftingPutStonecutterInput(
        UUID playerId,
        long sourcePos,
        int button,
        @CallableParam(clazz = ItemStack.class, field = "OPTIONAL_STREAM_CODEC") ItemStack clientCarried
    ) {
        ServerPlayer player = StorageServerStub.getServerPlayer(playerId);
        StorageServerStub.CraftingTarget target = StorageServerStub.resolveCraftingTarget(player, sourcePos);
        if (carriesCraftingTerminal(target)) return new InteractionResult(player.inventoryMenu.getCarried(), false);
        cancelCraftingBatch(playerId, sourcePos);
        CraftingStorage crafting = target.read();
        // 指针物品以客户端上报为准（与服务端 getCarried 一致；创造模式下服务端指针可能已过期）
        ItemStack carried = player.hasInfiniteMaterials() ? clientCarried : player.inventoryMenu.getCarried();
        ItemStack current = crafting.stonecutterInput();
        // 指针为空：取出①（左键整堆 / 右键半堆）
        if (carried.isEmpty()) {
            if (current.isEmpty()) {
                return new InteractionResult(ItemStack.EMPTY, false);
            }
            int amount = button == 0 ? current.getCount() : Math.ceilDiv(current.getCount(), 2);
            ItemStack taken = current.copyWithCount(amount);
            ItemStack rest = current.copy();
            rest.shrink(amount);
            target.write(crafting.withStonecutterInput(rest.isEmpty() ? ItemStack.EMPTY : rest));
            player.inventoryMenu.setCarried(taken);
            player.inventoryMenu.broadcastChanges();
            return new InteractionResult(taken, true);
        }
        // 指针有物品：仅接受能匹配切石机配方的输入
        var recipes = player.level().recipeAccess().stonecutterRecipes().selectByInput(carried);
        if (recipes.isEmpty()) {
            return new InteractionResult(carried, false);
        }
        // 空槽 / 同种：堆叠（左键放全部、右键放 1 个，不超过最大堆叠）
        if (current.isEmpty() || ItemStack.isSameItemSameComponents(current, carried)) {
            int space = current.isEmpty() ? carried.getCount()
                : Math.min(carried.getCount(), current.getMaxStackSize() - current.getCount());
            int place = button == 0 ? space : Math.min(1, space);
            if (place <= 0) {
                return new InteractionResult(carried, false);
            }
            ItemStack newCurrent = current.copy();
            if (current.isEmpty()) {
                newCurrent = carried.copyWithCount(place);
            } else {
                newCurrent.grow(place);
            }
            target.write(crafting.withStonecutterInput(newCurrent));
            ItemStack newCarried = carried.copy();
            newCarried.shrink(place);
            player.inventoryMenu.setCarried(newCarried);
            player.inventoryMenu.broadcastChanges();
            return new InteractionResult(newCarried, true);
        }
        // 异种：整个交换（输入变化后重置选中配方）
        target.write(crafting.withStonecutterInput(carried.copy()).withStonecutterSelected(0));
        player.inventoryMenu.setCarried(current);
        player.inventoryMenu.broadcastChanges();
        return new InteractionResult(current, true);
    }

    @RemoteCallable(validator = CraftingAccessValidator.class)
    public static InteractionResult craftingPutCraftingSlot(
        UUID playerId,
        long sourcePos,
        int slot,
        int button,
        @CallableParam(clazz = ItemStack.class, field = "OPTIONAL_STREAM_CODEC") ItemStack clientCarried
    ) {
        if (slot < 0 || slot >= CraftingStorage.CRAFTING_GRID_SIZE) {
            StorageServerStub.REGISTRIES.remove();
            throw new IllegalArgumentException("Invalid crafting grid slot: " + slot);
        }
        ServerPlayer player = StorageServerStub.getServerPlayer(playerId);
        StorageServerStub.CraftingTarget target = StorageServerStub.resolveCraftingTarget(player, sourcePos);
        if (carriesCraftingTerminal(target)) return new InteractionResult(player.inventoryMenu.getCarried(), false);
        cancelCraftingBatch(playerId, sourcePos);
        CraftingStorage crafting = target.read();
        ItemStack carried = player.hasInfiniteMaterials() ? clientCarried : player.inventoryMenu.getCarried();
        ItemStack current = crafting.craftingInput().get(slot);
        // 指针为空：取出②槽（左键整堆 / 右键半堆）
        if (carried.isEmpty()) {
            if (current.isEmpty()) {
                return new InteractionResult(ItemStack.EMPTY, false);
            }
            int amount = button == 0 ? current.getCount() : Math.ceilDiv(current.getCount(), 2);
            ItemStack taken = current.copyWithCount(amount);
            ItemStack rest = current.copy();
            rest.shrink(amount);
            target.write(crafting.withCraftingSlot(slot, rest.isEmpty() ? ItemStack.EMPTY : rest));
            player.inventoryMenu.setCarried(taken);
            player.inventoryMenu.broadcastChanges();
            return new InteractionResult(taken, true);
        }
        // 空槽 / 同种：堆叠（左键放全部、右键放 1 个，不超过最大堆叠）
        if (current.isEmpty() || ItemStack.isSameItemSameComponents(current, carried)) {
            int space = current.isEmpty() ? carried.getCount()
                : Math.min(carried.getCount(), current.getMaxStackSize() - current.getCount());
            int place = button == 0 ? space : Math.min(1, space);
            if (place <= 0) {
                return new InteractionResult(carried, false);
            }
            ItemStack newCurrent = current.copy();
            if (current.isEmpty()) {
                newCurrent = carried.copyWithCount(place);
            } else {
                newCurrent.grow(place);
            }
            target.write(crafting.withCraftingSlot(slot, newCurrent));
            ItemStack newCarried = carried.copy();
            newCarried.shrink(place);
            player.inventoryMenu.setCarried(newCarried);
            player.inventoryMenu.broadcastChanges();
            return new InteractionResult(newCarried, true);
        }
        // 异种：整个交换
        target.write(crafting.withCraftingSlot(slot, carried.copy()));
        player.inventoryMenu.setCarried(current);
        player.inventoryMenu.broadcastChanges();
        return new InteractionResult(current, true);
    }

    @CallableParam(clazz = StorageServerStub.class, field = "ITEM_STACK_LIST_STREAM_CODEC")
    @RemoteCallable(validator = StorageAccessValidator.class)
    public static List<ItemStack> craftingStonecutterRecipes(UUID playerId, long sourcePos) {
        ServerPlayer player = StorageServerStub.getServerPlayer(playerId);
        ItemStack input = StorageServerStub.resolveCraftingTarget(player, sourcePos).read().stonecutterInput();
        if (input.isEmpty()) {
            return List.of();
        }
        return player.level().recipeAccess().stonecutterRecipes().selectByInput(input).entries().stream()
            .flatMap(entry -> entry.recipe().recipe().stream())
            .map(holder -> holder.value().assemble(new SingleRecipeInput(input)))
            .toList();
    }

    @RemoteCallable(validator = CraftingAccessValidator.class)
    public static boolean craftingClear(UUID playerId, long sourcePos, boolean toStorage) {
        ServerPlayer player = StorageServerStub.getServerPlayer(playerId);
        StorageServerStub.CraftingTarget target = StorageServerStub.resolveCraftingTarget(player, sourcePos);
        StorageServerStub.cancelCraftingBatch(playerId, sourcePos);
        CraftingStorage crafting = target.read();
        StorageView view = target.view;
        List<ItemStack> remaining = new ArrayList<>(CraftingStorage.CRAFTING_GRID_SIZE + 1);
        remaining.add(crafting.stonecutterInput());
        remaining.addAll(crafting.craftingInput());
        boolean changed = false;
        try (Transaction transaction = Transaction.openRoot()) {
            for (int slot = 0; slot < remaining.size(); slot++) {
                ItemStack stack = remaining.get(slot);
                if (stack.isEmpty()) {
                    continue;
                }
                ItemResource resource = ItemResource.of(stack);
                int inserted = toStorage
                    ? view.insert(resource, stack.getCount(), transaction)
                    : PlayerInventoryWrapper.of(player).getMainSlots().insert(resource, stack.getCount(), transaction);
                if (inserted > 0) {
                    int rest = stack.getCount() - inserted;
                    remaining.set(slot, rest == 0 ? ItemStack.EMPTY : stack.copyWithCount(rest));
                    changed = true;
                }
            }
            if (!changed) {
                return false;
            }
            transaction.commit();
        }
        target.write(crafting.withStonecutterInput(remaining.removeFirst()).withCraftingInput(List.copyOf(remaining)));
        return true;
    }

    @RemoteCallable(validator = StorageAccessValidator.class)
    public static boolean craftingAvailable(UUID playerId, long sourcePos) {
        return StorageServerStub.getView(StorageServerStub.getAndClear(), playerId, sourcePos, true).craftingAvailable();
    }

    @RemoteCallable(validator = StorageAccessValidator.class)
    public static boolean craftingUnlock(UUID playerId, long sourcePos) {
        return StorageServerStub.getView(StorageServerStub.getAndClear(), playerId, sourcePos, true).unlockCrafting();
    }

    public record CraftingSync(CraftingStorage crafting, Optional<Identifier> selectedRecipe) {
        public static final StreamCodec<RegistryFriendlyByteBuf, CraftingSync> STREAM_CODEC = StreamCodec.composite(
            CraftingStorage.STREAM_CODEC, CraftingSync::crafting,
            ByteBufCodecs.optional(Identifier.STREAM_CODEC), CraftingSync::selectedRecipe,
            CraftingSync::new
        );
    }

    @RemoteCallable(validator = StorageAccessValidator.class)
    public static CraftingSync craftingGet(UUID playerId, long sourcePos) {
        ServerPlayer player = StorageServerStub.getServerPlayer(playerId);
        CraftingStorage crafting = StorageServerStub.resolveCraftingTarget(player, sourcePos).read();
        RecipeHolder<?> selected = StoragePolymorphBridge.selectedRecipe(player);
        return new CraftingSync(
            crafting,
            Optional.ofNullable(selected == null ? null : selected.id().identifier())
        );
    }

    @RemoteCallable(validator = CraftingAccessValidator.class)
    public static void craftingSelect(UUID playerId, long sourcePos, int index) {
        CraftingTarget target = resolveCraftingTarget(getServerPlayer(playerId), sourcePos);
        cancelCraftingBatch(playerId, sourcePos);
        target.write(target.read().withStonecutterSelected(index));
    }

    @RemoteCallable(validator = CraftingAccessValidator.class)
    public static void craftingSetOptions(UUID playerId, long sourcePos, boolean autoFill, boolean toStorage) {
        CraftingTarget target = resolveCraftingTarget(getServerPlayer(playerId), sourcePos);
        cancelCraftingBatch(playerId, sourcePos);
        target.write(target.read().withAutoFill(autoFill).withToStorage(toStorage));
    }

    @RemoteCallable(validator = StorageAccessValidator.class)
    public static void craftingSetLastOpened(UUID playerId, long sourcePos, boolean opened) {
        CraftingTarget target = resolveCraftingTarget(getServerPlayer(playerId), sourcePos);
        if (!opened) cancelCraftingBatch(playerId, sourcePos);
        target.write(target.read().withLastOpened(opened));
    }

    @RemoteCallable(validator = StorageAccessValidator.class)
    public static boolean quickMoveFromStorage(
        UUID playerId, long sourcePos,
        @CallableParam(clazz = StorageServerStub.class, field = "ORDER_STREAM_CODEC") IntList slots
    ) {
        if (slots.isEmpty() || slots.size() > StorageServerStub.MAX_SYNC_SLOTS) {
            StorageServerStub.REGISTRIES.remove();
            throw new IllegalArgumentException("Invalid quick move slots");
        }
        StorageView view = StorageServerStub.getView(StorageServerStub.getAndClear(), playerId, sourcePos);
        ServerPlayer player = StorageServerStub.getServerPlayer(playerId);
        IntOpenHashSet visited = new IntOpenHashSet(slots.size());
        boolean changed = false;
        for (int slot : slots) {
            if (slot < 0 || !visited.add(slot)) continue;
            changed |= StorageServerStub.moveStorageStackToInventory(player, view, slot);
        }
        if (changed) {
            player.getInventory().setChanged();
            player.inventoryMenu.broadcastChanges();
        }
        return changed;
    }

    @RemoteCallable(validator = StorageAccessValidator.class)
    public static boolean moveSameToStorage(UUID playerId, long sourcePos, int slot, boolean pour) {
        StorageView view = StorageServerStub.getView(StorageServerStub.getAndClear(), playerId, sourcePos);
        ServerPlayer player = StorageServerStub.getServerPlayer(playerId);
        if (slot < 0 || slot >= Inventory.INVENTORY_SIZE) return false;
        ItemResource sample = ItemResource.of(player.getInventory().getItem(slot));
        if (sample.isEmpty()) return false;
        StorageServerStub stub = StorageServerStub.get(playerId, view.primary().getId());
        Map<ItemResource, Integer> moved = new HashMap<>();
        boolean changed = false;
        for (int index = 0; index < Inventory.INVENTORY_SIZE; index++) {
            ItemStack stack = player.getInventory().getItem(index);
            if (stack.isEmpty() || !ItemResource.of(stack).equals(sample)) continue;
            changed |= StorageServerStub.moveInventoryStackToStorage(player, view, index, pour, moved) > 0;
        }
        if (changed) {
            StorageServerStub.recordUndo(stub, moved);
            player.getInventory().setChanged();
            player.inventoryMenu.broadcastChanges();
        }
        return changed;
    }

    @RemoteCallable(validator = StorageAccessValidator.class)
    public static DepositResult undo(UUID playerId, long sourcePos) {
        StorageView view = StorageServerStub.getView(StorageServerStub.getAndClear(), playerId, sourcePos);
        ServerPlayer player = StorageServerStub.getServerPlayer(playerId);
        var record = StorageServerStub.get(playerId, view.primary().getId()).undoRecords.pollFirst();
        if (record == null) return new DepositResult(false);
        var inventory = PlayerInventoryWrapper.of(player);
        boolean changed = false;
        for (var entry : record.entrySet()) {
            ItemResource resource = entry.getKey();
            int limit = Math.min(entry.getValue(), StorageServerStub.getInventorySpace(player.getInventory(), resource.toStack()));
            if (limit <= 0) continue;
            try (Transaction transaction = Transaction.openRoot()) {
                int fit;
                try (Transaction simulation = Transaction.open(transaction)) {
                    fit = inventory.insert(resource, limit, simulation);
                }
                if (fit <= 0) continue;
                int extracted = view.extractByResource(resource, fit, transaction);
                if (extracted <= 0 || inventory.insert(resource, extracted, transaction) != extracted) continue;
                transaction.commit();
                changed = true;
            }
        }
        if (changed) {
            player.getInventory().setChanged();
            player.inventoryMenu.broadcastChanges();
        }
        return new DepositResult(changed);
    }

    @RemoteCallable(validator = StorageAccessValidator.class)
    public static void beginUndoGroup(UUID playerId, long sourcePos) {
        StorageView view = StorageServerStub.getView(StorageServerStub.getAndClear(), playerId, sourcePos);
        StorageServerStub stub = StorageServerStub.get(playerId, view.primary().getId());
        stub.undoGroup.clear();
        stub.undoingGroup = true;
    }

    @RemoteCallable(validator = StorageAccessValidator.class)
    public static void endUndoGroup(UUID playerId, long sourcePos) {
        StorageView view = StorageServerStub.getView(StorageServerStub.getAndClear(), playerId, sourcePos);
        StorageServerStub stub = StorageServerStub.get(playerId, view.primary().getId());
        if (!stub.undoingGroup) return;
        stub.undoingGroup = false;
        StorageServerStub.pushUndo(stub, stub.undoGroup);
        stub.undoGroup.clear();
    }

    private static void recordUndo(StorageServerStub stub, Map<ItemResource, Integer> moved) {
        if (stub.undoingGroup) {
            moved.forEach((resource, amount) -> stub.undoGroup.merge(resource, amount, Integer::sum));
        } else {
            StorageServerStub.pushUndo(stub, moved);
        }
    }

    private static void pushUndo(StorageServerStub stub, Map<ItemResource, Integer> moved) {
        if (moved.isEmpty()) return;
        stub.undoRecords.addFirst(new HashMap<>(moved));
        while (stub.undoRecords.size() > AnvilCraft.CONFIG.machines.storageUndoDepth) stub.undoRecords.removeLast();
    }

    @RemoteCallable(validator = StorageAccessValidator.class)
    public static DepositResult take(UUID playerId, long sourcePos) {
        StorageView view = StorageServerStub.getView(StorageServerStub.getAndClear(), playerId, sourcePos);
        ServerPlayer player = StorageServerStub.getServerPlayer(playerId);
        boolean changed = false;
        Inventory inventory = player.getInventory();
        for (int slot = Inventory.SELECTION_SIZE; slot < Inventory.INVENTORY_SIZE; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }
            ItemResource resource = ItemResource.of(stack);
            int amount = inventory.getMaxStackSize(stack) - stack.getCount();
            if (amount <= 0) {
                continue;
            }
            for (int index = 0; index < view.size() && amount > 0; index++) {
                if (
                    view.amount(index) <= 0
                    || !ItemStack.isSameItemSameComponents(view.resource(index).toStack(), stack)
                ) {
                    continue;
                }
                try (Transaction transaction = Transaction.openRoot()) {
                    int extracted = view.extract(index, resource, amount, transaction);
                    if (extracted > 0) {
                        transaction.commit();
                        stack.grow(extracted);
                        amount -= extracted;
                        changed = true;
                    }
                }
            }
        }
        if (changed) {
            inventory.setChanged();
            player.inventoryMenu.broadcastChanges();
        }
        return new DepositResult(changed);
    }

    private static boolean matchesStorageItem(StorageView view, ItemStack stack) {
        for (int index = 0; index < view.size(); index++) {
            if (view.amount(index) > 0 && ItemStack.isSameItemSameComponents(view.resource(index).toStack(), stack)) {
                return true;
            }
        }
        return false;
    }

    private static boolean moveInventoryStackToStorage(ServerPlayer player, StorageView view, int slot, boolean pour) {
        return StorageServerStub.moveInventoryStackToStorage(player, view, slot, pour, null) > 0;
    }

    private static int moveInventoryStackToStorage(
        ServerPlayer player, StorageView view, int slot, boolean pour, @Nullable Map<ItemResource, Integer> moved
    ) {
        Inventory inventory = player.getInventory();
        if (slot < 0 || slot >= Inventory.INVENTORY_SIZE) {
            return 0;
        }
        ItemStack stack = inventory.getItem(slot);
        if (stack.isEmpty()) {
            return 0;
        }
        // Shift 快速转移是「整叠一次处理」：容器一律倒完，并把容器一并收进仓储
        int poured = pour
                      ? StorageServerStub.pourIntoFluidPort(player, view, stack, stack.getCount(), true, false)
                      : 0;
        if (poured > 0) {
            if (stack.isEmpty()) inventory.setItem(slot, ItemStack.EMPTY);
            return poured;
        }
        try (Transaction transaction = Transaction.openRoot()) {
            int inserted = view.insert(ItemResource.of(stack), stack.getCount(), transaction);
            if (inserted <= 0) {
                return 0;
            }
            transaction.commit();
            if (moved != null) moved.merge(ItemResource.of(stack), inserted, Integer::sum);
            stack.shrink(inserted);
            return inserted;
        }
    }

    private static boolean moveStorageStackToInventory(
        ServerPlayer player,
        StorageView view,
        int slot
    ) {
        if (slot < 0 || slot >= view.size() || view.amount(slot) <= 0) {
            return false;
        }
        ItemResource resource = view.resource(slot);
        ItemStack stack = resource.toStack();
        int amount = (int) Math.min(
            Math.min(view.amount(slot), stack.getMaxStackSize()),
            StorageServerStub.getInventorySpace(player.getInventory(), stack)
        );
        if (amount <= 0) {
            return false;
        }
        try (Transaction transaction = Transaction.openRoot()) {
            int extracted = view.extract(slot, resource, amount, transaction);
            if (extracted <= 0 || PlayerInventoryWrapper.of(player).insert(resource, extracted, transaction) != extracted) {
                return false;
            }
            transaction.commit();
            return true;
        }
    }

    private static boolean moveStorageStacksToInventory(ServerPlayer player, StorageView view, int slot) {
        boolean changed = false;
        for (int stack = 0; stack < StorageServerStub.BULK_TAKE_STACKS; stack++) {
            if (!StorageServerStub.moveStorageStackToInventory(player, view, slot)) break;
            changed = true;
        }
        return changed;
    }

    private static int getInventorySpace(Inventory inventory, ItemStack stack) {
        long space = 0;
        for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
            ItemStack existing = inventory.getItem(slot);
            if (existing.isEmpty()) {
                space += stack.getMaxStackSize();
            } else if (ItemStack.isSameItemSameComponents(existing, stack) && existing.isStackable()) {
                space += Math.max(0, inventory.getMaxStackSize(existing) - existing.getCount());
            }
        }
        return (int) Math.min(Integer.MAX_VALUE, space);
    }

    private static boolean throwStorageStack(
        ServerPlayer player,
        StorageView view,
        int slot,
        int button
    ) {
        if (
            !player.inventoryMenu.getCarried().isEmpty()
            || !player.canDropItems()
            || slot < 0
            || slot >= view.size()
            || view.amount(slot) <= 0
        ) {
            return false;
        }
        ItemResource resource = view.resource(slot);
        ItemStack stack = resource.toStack();
        int stackCount = stack.getMaxStackSize();
        long requested = switch (button) {
            case 0 -> 1;
            case 1 -> stackCount;
            default -> 9L * stackCount;
        };
        int amount = (int) Math.min(view.amount(slot), requested);
        try (Transaction transaction = Transaction.openRoot()) {
            int extracted = view.extract(slot, resource, amount, transaction);
            if (extracted <= 0) {
                return false;
            }
            transaction.commit();
            int remaining = extracted;
            while (remaining > 0) {
                int dropCount = Math.min(stackCount, remaining);
                ItemStack dropped = stack.copyWithCount(dropCount);
                player.drop(dropped, true, Prediction.SERVER_ONLY);
                player.handleCreativeModeItemDrop(dropped);
                remaining -= dropCount;
            }
            return true;
        }
    }

    public static void onContentsChanged(UUID storageId) {
        StorageComparatorManager.notifyContentsChanged(storageId);
        for (StorageServerStub stub : StorageServerStub.STUBS.values()) {
            if (stub.storageId.equals(storageId)
                || stub.viewedStorages.stream().anyMatch(storage -> storage.getId().equals(storageId))) {
                stub.view = null;
                stub.version++;
                stub.orderVersion = stub.version;
                stub.orders.clear();
            }
        }
    }

    public static void remove(UUID playerId) {
        StorageServerStub.STUBS.removeAll(playerId);
        INVERTED_BUCKET_ACTION.remove(playerId);
        CRAFTING_BATCHES.keySet().removeIf(key -> key.player.equals(playerId));
        TerminalSessions.clear(playerId);
    }

    public static void clear() {
        StorageServerStub.STUBS.clear();
        INVERTED_BUCKET_ACTION.clear();
        CRAFTING_BATCHES.clear();
        TerminalSessions.clear();
    }

    @RemoteCallable(validator = StorageUsageValidator.class)
    public static StorageUsage getStorageUsage(UUID ignoredPlayerId, UUID storageId) {
        return Storages.get().get(storageId).map(storage -> {
            UnlimitedItemStacksResourceHandler items = storage.getAvailableItems();
            List<ItemStack> representatives = new ArrayList<>();
            for (int index = 0; index < items.size() && representatives.size() < 9; index++) {
                if (items.getAmountAsLong(index) <= 0) continue;
                ItemStack stack = items.getResource(index).toStack(1);
                if (representatives.stream().noneMatch(type -> ItemStack.isSameItemSameComponents(type, stack))) {
                    representatives.add(stack);
                }
            }
            int typeLimit = items.getTypeLimit();
            return new StorageUsage(items.getTypeCount(), typeLimit == Integer.MAX_VALUE ? 0 : typeLimit, representatives);
        }).orElse(new StorageUsage(0, 0, List.of()));
    }

    private static boolean ownsStorageRef(ServerPlayer player, UUID storageId) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            if (StorageServerStub.hasStorageRef(player.getInventory().getItem(slot), storageId)) return true;
        }
        for (EquipmentSlot slot : List.of(EquipmentSlot.OFFHAND, EquipmentSlot.HEAD, EquipmentSlot.CHEST,
            EquipmentSlot.LEGS, EquipmentSlot.FEET)) {
            if (StorageServerStub.hasStorageRef(player.getItemBySlot(slot), storageId)) return true;
        }
        return false;
    }

    private static boolean hasStorageRef(ItemStack stack, UUID storageId) {
        StorageRef ref = stack.get(ModComponents.STORAGE);
        return ref != null && ref.id().filter(storageId::equals).isPresent();
    }

    public static final class StorageUsageValidator implements IRemoteCallableValidator {
        @Override
        public boolean validate(IPayloadContext context, Method method, Object[] args) {
            return context.player() instanceof ServerPlayer player && args.length == 2 && args[0] instanceof UUID playerId
                && player.getUUID().equals(playerId) && args[1] instanceof UUID requestedStorageId
                && (!TerminalSessions.findTerminal(player, requestedStorageId).isEmpty()
                    || StorageServerStub.ownsStorageRef(player, requestedStorageId));
        }
    }

    public static final class CursorReturnValidator implements IRemoteCallableValidator {
        @Override
        public boolean validate(IPayloadContext context, Method method, Object[] args) {
            return context.player() instanceof ServerPlayer player && args.length == 2
                && args[0] instanceof UUID id && id.equals(player.getUUID()) && args[1] instanceof Long
                && player.containerMenu == player.inventoryMenu;
        }
    }

    public static class StorageAccessValidator implements IRemoteCallableValidator {
        @Override
        public boolean validate(IPayloadContext ctx, Method method, Object[] args) {
            boolean valid = this.isValid(ctx, args);
            if (valid) {
                StorageServerStub.REGISTRIES.set(ctx.player().registryAccess());
            }
            return valid;
        }

        protected boolean isValid(IPayloadContext ctx, Object[] args) {
            if (
                !(ctx.player() instanceof ServerPlayer player)
                || args.length < 2
                || !(args[0] instanceof UUID playerId)
                || !player.getGameProfile().id().equals(playerId)
                || !(args[1] instanceof Long sourcePos)
            ) {
                return false;
            }
            if (TerminalSessions.contains(playerId, sourcePos)) return !TerminalSessions.terminal(player, sourcePos).isEmpty();
            BlockPos pos = BlockPos.of(sourcePos);
            if (player.level().isOutsideBuildHeight(pos) || !player.level().hasChunkAt(pos)) return false;
            BlockEntity blockEntity = player.level().getBlockEntity(pos);
            return blockEntity instanceof StorageBlockEntity storage
                   && storage.getId() != null
                   && AbstractContainerMenu.stillValid(
                ContainerLevelAccess.create(player.level(), pos),
                player,
                storage.getBlockState().getBlock()
            );
        }
    }

    /** 合成面板的操作需要当前存储仍能访问已安装的工作站。 */
    public static final class CraftingAccessValidator extends StorageAccessValidator {
        @Override
        protected boolean isValid(IPayloadContext ctx, Object[] args) {
            return super.isValid(ctx, args)
                && getView(ctx.player().registryAccess(), (UUID) args[0], (long) args[1], true).craftingAvailable();
        }
    }

    public static final class StorageOpenStateValidator implements IRemoteCallableValidator {
        @Override
        public boolean validate(IPayloadContext ctx, Method method, Object[] args) {
            if (
                !(ctx.player() instanceof ServerPlayer player)
                || args.length != 3
                || !(args[0] instanceof UUID playerId)
                || !player.getGameProfile().id().equals(playerId)
                || !(args[1] instanceof Long sourcePos)
                || !(args[2] instanceof Boolean opened)
            ) {
                return false;
            }
            BlockPos pos = BlockPos.of(sourcePos);
            BlockEntity blockEntity = player.level().getBlockEntity(pos);
            return blockEntity instanceof ShulkerContainerBlockEntity
                   && (!opened || AbstractContainerMenu.stillValid(
                ContainerLevelAccess.create(player.level(), pos),
                player,
                blockEntity.getBlockState().getBlock()
            ));
        }
    }

    public record Metadata(long version, long orderVersion, double fullness, Capacity capacity, boolean craftingAvailable, UUID storageId) {
        public static final StreamCodec<ByteBuf, Metadata> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_LONG,
            Metadata::version,
            ByteBufCodecs.VAR_LONG,
            Metadata::orderVersion,
            ByteBufCodecs.DOUBLE,
            Metadata::fullness,
            Capacity.STREAM_CODEC,
            Metadata::capacity,
            ByteBufCodecs.BOOL,
            Metadata::craftingAvailable,
            UUIDUtil.STREAM_CODEC,
            Metadata::storageId,
            Metadata::new
        );
    }

    public record StorageUsage(int usedTypes, int typeLimit, List<ItemStack> types) {
        public static final StreamCodec<RegistryFriendlyByteBuf, StorageUsage> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT,
            StorageUsage::usedTypes,
            ByteBufCodecs.VAR_INT,
            StorageUsage::typeLimit,
            ItemStack.OPTIONAL_STREAM_CODEC.apply(ByteBufCodecs.list()),
            StorageUsage::types,
            StorageUsage::new
        );
    }

    public record Capacity(int space, int spaceSize, int typeCount, int typeLimit) {
        public static final StreamCodec<ByteBuf, Capacity> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT,
            Capacity::space,
            ByteBufCodecs.VAR_INT,
            Capacity::spaceSize,
            ByteBufCodecs.VAR_INT,
            Capacity::typeCount,
            ByteBufCodecs.VAR_INT,
            Capacity::typeLimit,
            Capacity::new
        );
    }

    public record StackUpdate(int index, UnlimitedItemStack stack, long count) {
        public static final StreamCodec<RegistryFriendlyByteBuf, StackUpdate> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT,
            StackUpdate::index,
            UnlimitedItemStack.OPTIONAL_STREAM_CODEC,
            StackUpdate::stack,
            ByteBufCodecs.VAR_LONG,
            StackUpdate::count,
            StackUpdate::new
        );
    }

    /**
     * 仓储界面中的一个流体条目。
     *
     * <p>取空后条目仍需留在列表里显示 0（与物品一致），但数量为 0 的 {@link FluidStack}
     * 连流体类型都会丢失、无法在网络上传输，因此图标与数量分开携带。</p>
     *
     * @param icon   流体类型与组件（用于渲染图标、匹配与显示名），一定非空
     * @param amount 数量（mB），取空后的占位条目为 0
     */
    public record FluidEntry(FluidStack icon, int amount) {
        public static final StreamCodec<RegistryFriendlyByteBuf, FluidEntry> STREAM_CODEC = StreamCodec.composite(
            FluidStack.OPTIONAL_STREAM_CODEC,
            FluidEntry::icon,
            ByteBufCodecs.VAR_INT,
            FluidEntry::amount,
            FluidEntry::new
        );
    }

    public record SyncResult(long version, double fullness, List<StackUpdate> updates, List<FluidEntry> fluids) {
        public static final StreamCodec<RegistryFriendlyByteBuf, SyncResult> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_LONG,
            SyncResult::version,
            ByteBufCodecs.DOUBLE,
            SyncResult::fullness,
            StackUpdate.STREAM_CODEC.apply(ByteBufCodecs.list()),
            SyncResult::updates,
            FluidEntry.STREAM_CODEC.apply(ByteBufCodecs.list()),
            SyncResult::fluids,
            SyncResult::new
        );
    }

    public enum FluidNotice {
        /** 无提示。 */
        NONE(""),
        /** 缺少空容器。 */
        BUCKET_MISSING("screen.anvilcraft.storage.fluid.bucket_missing"),
        /** 储量不足一桶。 */
        NOT_ENOUGH("screen.anvilcraft.storage.fluid.not_enough"),
        BOTTLE_MISSING("screen.anvilcraft.storage.fluid.bottle_missing"),
        BOTTLE_NOT_ENOUGH("screen.anvilcraft.storage.fluid.bottle_not_enough"),
        NOT_BOTTLEABLE("screen.anvilcraft.storage.fluid.not_bottleable");

        public static final StreamCodec<ByteBuf, FluidNotice> STREAM_CODEC =
            StreamCodecUtil.enumStreamCodec(FluidNotice.class);

        private final String translationKey;

        FluidNotice(String translationKey) {
            this.translationKey = translationKey;
        }

        /** 提示文本；{@link #NONE} 返回空组件。 */
        public Component text() {
            return this.translationKey.isEmpty() ? Component.empty() : Component.translatable(this.translationKey);
        }
    }

    public record InteractionResult(
        ItemStack carried, boolean changed, int refilledSlots, FluidNotice notice, Optional<CraftingStorage> crafting
    ) {
        public InteractionResult(ItemStack carried, boolean changed, int refilledSlots, FluidNotice notice) {
            this(carried, changed, refilledSlots, notice, Optional.empty());
        }

        public InteractionResult(ItemStack carried, boolean changed) {
            this(carried, changed, 0, FluidNotice.NONE);
        }

        public InteractionResult(ItemStack carried, boolean changed, int refilledSlots) {
            this(carried, changed, refilledSlots, FluidNotice.NONE);
        }

        public InteractionResult withCrafting(CraftingStorage state) {
            CraftingStorage snapshot = state.withStonecutterInput(state.stonecutterInput().copy())
                .withCraftingInput(state.craftingInput().stream().map(ItemStack::copy).toList());
            return new InteractionResult(this.carried.copy(), this.changed, this.refilledSlots, this.notice, Optional.of(snapshot));
        }

        public static final StreamCodec<RegistryFriendlyByteBuf, InteractionResult> STREAM_CODEC = StreamCodec.composite(
            ItemStack.OPTIONAL_STREAM_CODEC,
            InteractionResult::carried,
            ByteBufCodecs.BOOL,
            InteractionResult::changed,
            ByteBufCodecs.VAR_INT,
            InteractionResult::refilledSlots,
            FluidNotice.STREAM_CODEC,
            InteractionResult::notice,
            ByteBufCodecs.optional(CraftingStorage.STREAM_CODEC),
            InteractionResult::crafting,
            InteractionResult::new
        );
    }

    public record TakeAllResult(ItemStack carried, boolean changed, boolean done, int refilledSlots) {
        public static final StreamCodec<RegistryFriendlyByteBuf, TakeAllResult> STREAM_CODEC = StreamCodec.composite(
            ItemStack.OPTIONAL_STREAM_CODEC, TakeAllResult::carried,
            ByteBufCodecs.BOOL, TakeAllResult::changed,
            ByteBufCodecs.BOOL, TakeAllResult::done,
            ByteBufCodecs.VAR_INT, TakeAllResult::refilledSlots,
            TakeAllResult::new
        );
    }

    public record DepositResult(boolean changed) {
        public static final StreamCodec<ByteBuf, DepositResult> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL,
            DepositResult::changed,
            DepositResult::new
        );
    }

    private static StorageServerStub get(UUID playerId, UUID storageId) {
        Collection<StorageServerStub> stubs = StorageServerStub.STUBS.get(playerId);
        StorageServerStub cached = null;
        Iterator<StorageServerStub> iterator = stubs.iterator();
        while (iterator.hasNext()) {
            StorageServerStub stub = iterator.next();
            if (stub.storageId.equals(storageId)) {
                cached = stub;
                iterator.remove();
                break;
            }
        }
        if (cached != null) {
            StorageServerStub.STUBS.put(playerId, cached);
            return cached;
        }
        if (stubs.size() >= StorageServerStub.MAX_PLAYER_STUBS) {
            iterator = stubs.iterator();
            iterator.next();
            iterator.remove();
        }
        StorageServerStub stub = new StorageServerStub(storageId);
        StorageServerStub.STUBS.put(playerId, stub);
        return stub;
    }

    private static UnlimitedItemStack getStack(StorageView view, int index) {
        if (index >= view.size() || view.amount(index) <= 0) {
            return UnlimitedItemStack.EMPTY;
        }
        return new UnlimitedItemStack(view.resource(index), (int) Math.min(view.amount(index), Integer.MAX_VALUE));
    }

    private IntList getOrder(StorageView view, PlayerSetting setting) {
        StorageSetting storageSetting = setting.storage();
        SortOptions options = new SortOptions(storageSetting.getSort(), storageSetting.getOrder());
        String search = storageSetting.getSearchContent().strip().toLowerCase(Locale.ROOT);
        List<CategoryEntry> categories = setting.listed();
        boolean hasCategoryRestriction = categories.stream()
            .anyMatch(entry -> entry.getMode() != CategoryMode.UNLIMITED);
        if (!search.isEmpty() || hasCategoryRestriction) {
            return StorageServerStub.createOrder(view, options, search, categories);
        }
        return this.orders.computeIfAbsent(options, _ -> StorageServerStub.createOrder(view, options, "", categories));
    }

    private static IntList createOrder(
        StorageView view,
        SortOptions options,
        String search,
        List<CategoryEntry> categories
    ) {
        List<OrderEntry> entries = new ArrayList<>(view.size());
        boolean requiresName = options.sort() == SortMode.NAME;
        for (int index = 0; index < view.size(); index++) {
            long amount = view.amount(index);
            if (amount <= 0) {
                continue;
            }
            ItemResource resource = view.resource(index);
            ItemStack stack = resource.toStack();
            Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
            String name = requiresName ? stack.getHoverName().getString() : "";
            UnlimitedItemStack unlimitedStack = new UnlimitedItemStack(resource, (int) Math.min(amount, Integer.MAX_VALUE));
            if (!StorageServerStub.matchesFilters(resource.typeHolder(), unlimitedStack, id, name, search, categories)) {
                continue;
            }
            entries.add(new OrderEntry(index, amount, id, name));
        }

        StorageServerStub.addFluidEntries(entries, view, search, requiresName, categories);
        Comparator<OrderEntry> comparator = StorageServerStub.getComparator(options);
        entries.sort(comparator);

        IntArrayList order = new IntArrayList(entries.size());
        for (OrderEntry entry : entries) {
            order.add(entry.index());
        }
        return order;
    }

    private static void addFluidEntries(
        List<OrderEntry> entries,
        StorageView view,
        String search,
        boolean requiresName,
        List<CategoryEntry> categories
    ) {
        List<FluidEntry> fluids = StoragePortManager.collect(view.primary().getId());
        for (int index = 0; index < fluids.size(); index++) {
            FluidEntry entry = fluids.get(index);
            // 与物品的 createOrder 一致：0 数量的条目不进入排序结果，
            // 因此重新排序（例如松开 Shift）后取空的流体就不再显示；
            // 按住 Shift 时由客户端保留的顺序显示 0
            if (entry.amount() <= 0) {
                continue;
            }
            if (!StorageServerStub.matchesFluidCategoryFilters(entry.icon(), categories)) {
                continue;
            }
            Identifier id = BuiltInRegistries.FLUID.getKey(entry.icon().getFluid());
            // 与 matchesFilters 的搜索判定保持一致：普通文本不在服务端过滤（服务端没有客户端
            // 语言环境），先一律放行，再由客户端 StorageScreen.applySearchFilter 按本地化名称
            // 与 id path 过滤。缺少最后一个放行分支时 matches 恒为 false，一输入普通文本
            // 流体就会整体从服务端 order 里消失，客户端那道过滤根本没机会执行。
            // '#' 前缀是物品标签搜索，流体无对应语义，故不放行（客户端在 '#' 时也不做二次过滤）。
            boolean matches = search.isEmpty()
                || search.charAt(0) == '@'
                   && id.getNamespace().toLowerCase(Locale.ROOT).contains(search.substring(1))
                || search.charAt(0) != '@' && search.charAt(0) != '#';
            if (!matches) {
                continue;
            }
            entries.add(new OrderEntry(
                StoragePortManager.FLUID_SLOT_BASE + index,
                // 按 #4792：数量排序时 1 mB 相当于 1 个物品
                entry.amount(),
                id,
                requiresName ? entry.icon().getHoverName().getString() : ""
            ));
        }
    }

    private static FluidOutcome takeFluidBucket(ServerPlayer player, StorageView view, FluidStack fluid, int button) {
        // 指针上拿着装有流体的容器：这一下是「倒进去」。倒不进去（如仓储没有可接收的
        // 端口）时继续往下走，由取出的分支判断指针是否可接收产物
        ItemStack carried = player.inventoryMenu.getCarried();
        // 手持物品态容器时这一键只负责取液：还有空间就灌一桶，灌满了就什么都不做。
        // 倒液改由 Shift 触发，否则「想取液」会先被倒液截走
        if (StorageServerStub.isFluidTankItem(carried)) {
            return StorageServerStub.hasFluidSpace(carried)
                ? StorageServerStub.fillTankFromStorage(player, view, carried, fluid, false)
                : FluidOutcome.failed(FluidNotice.NONE);
        }
        if (!carried.isEmpty() && !StorageServerStub.hasFluidSpace(carried)) {
            int amount = button == 0 ? carried.getCount() : 1;
            if (StorageServerStub.pourIntoFluidPort(player, view, carried, amount) > 0) {
                // 指针物品由倒液流程自己收尾：倒空的容器已放回指针，这里不能再清空它
                return FluidOutcome.CHANGED;
            }
        }
        FilledBucket filled = StorageServerStub.fillBucketFromStorage(player, view, fluid, false);
        if (filled.stack().isEmpty()) {
            return FluidOutcome.failed(filled.notice());
        }
        StorageServerStub.playBucketSound(player, filled.fluid(), true, filled.bottle());
        // 取出的一桶流体落在鼠标指针上，与点击物品格取物一致；
        // 指针被其它物品占用（例如还剩几个空桶）时才退回背包
        if (player.inventoryMenu.getCarried().isEmpty()) {
            player.inventoryMenu.setCarried(filled.stack());
        } else if (!player.addItem(filled.stack())
            && view.insert(filled.stack().copyWithCount(1), 1) <= 0) {
            Block.popResource(player.level(), player.blockPosition(), filled.stack());
        }
        return FluidOutcome.CHANGED;
    }

    private static FluidOutcome takeFluidBucketsIntoInventory(ServerPlayer player, StorageView view, FluidStack fluid) {
        boolean bottle = player.inventoryMenu.getCarried().is(Items.GLASS_BOTTLE);
        FluidEntry entry = StoragePortManager.find(view.primary().getId(), fluid);
        ItemStack filledBucket = entry == null ? ItemStack.EMPTY
            : entry.icon().getFluid().getBucket(entry.icon().copyWithAmount(FluidInstance.BUCKET_VOLUME));
        if (entry != null && (bottle || filledBucket.isEmpty())) {
            filledBucket = FluidHandlerWrapper.determineFilledContainer(
                entry.icon().copyWithAmount(FluidInstance.BUCKET_VOLUME / 4), Items.GLASS_BOTTLE.getDefaultInstance());
        }
        if (filledBucket.isEmpty()) return StorageServerStub.takeFluidBucketIntoInventory(player, view, fluid);
        int limit = Math.min(StorageServerStub.BULK_TAKE_STACKS,
            StorageServerStub.getInventorySpace(player.getInventory(), filledBucket));
        FluidNotice notice = FluidNotice.NONE;
        FluidStack taken = FluidStack.EMPTY;
        boolean filledBottle = false;
        boolean changed = false;
        for (int bucket = 0; bucket < limit; bucket++) {
            FilledBucket filled = StorageServerStub.fillBucketFromStorage(player, view, fluid, true, player.inventoryMenu, bottle);
            if (filled.stack().isEmpty()) {
                if (!changed) notice = filled.notice();
                break;
            }
            StorageServerStub.giveBucket(player, view, filled.stack());
            taken = filled.fluid();
            filledBottle = filled.bottle();
            changed = true;
        }
        if (changed) StorageServerStub.playBucketSound(player, taken, true, filledBottle);
        return changed ? FluidOutcome.CHANGED : FluidOutcome.failed(notice);
    }

    private static void giveBucket(ServerPlayer player, StorageView view, ItemStack bucket) {
        if (!player.addItem(bucket) && view.insert(bucket.copyWithCount(1), 1) <= 0) {
            Block.popResource(player.level(), player.blockPosition(), bucket);
        }
    }

    private static FluidOutcome takeFluidBucketIntoInventory(
        ServerPlayer player,
        StorageView view,
        FluidStack fluid
    ) {
        FilledBucket filled = StorageServerStub.fillBucketFromStorage(player, view, fluid, true);
        if (filled.stack().isEmpty()) {
            return FluidOutcome.failed(filled.notice());
        }
        StorageServerStub.playBucketSound(player, filled.fluid(), true, filled.bottle());
        StorageServerStub.giveBucket(player, view, filled.stack());
        return FluidOutcome.CHANGED;
    }

    private static void playBucketSound(ServerPlayer player, FluidStack fluid, boolean fill, boolean bottle) {
        SoundEvent sound;
        if (bottle) {
            sound = fill ? SoundEvents.BOTTLE_FILL : SoundEvents.BOTTLE_EMPTY;
        } else {
            sound = fill
                ? fluid.getFluid().getPickupSound().orElse(null)
                : fluid.getFluid().getSound(SoundActions.BUCKET_EMPTY);
        }
        if (sound == null) {
            return;
        }
        player.level().playSound(
            null,
            player.getX(),
            player.getY() + 0.5,
            player.getZ(),
            sound,
            SoundSource.BLOCKS,
            1.0F,
            1.0F
        );
    }

    private static void giveEmptiedContainer(ServerPlayer player, ItemStack emptied) {
        if (!player.addItem(emptied)) {
            Block.popResource(player.level(), player.blockPosition(), emptied);
        }
    }

    private static void giveEmptiedContainerToStorage(
        @Nullable StorageView view,
        ServerPlayer player,
        ItemStack emptied
    ) {
        if (emptied.isEmpty()) {
            return;
        }
        if (view != null) {
            int inserted = view.insert(emptied.copyWithCount(1), emptied.getCount());
            if (inserted >= emptied.getCount()) {
                return;
            }
            if (inserted > 0) {
                ItemStack rest = emptied.copy();
                rest.shrink(inserted);
                StorageServerStub.giveEmptiedContainer(player, rest);
                return;
            }
        }
        StorageServerStub.giveEmptiedContainer(player, emptied);
    }

    private static boolean matchesFluidCategoryFilters(FluidStack fluid, List<CategoryEntry> categories) {
        for (CategoryEntry entry : categories) {
            if (entry.getMode() == CategoryMode.UNLIMITED) continue;
            if (entry.getMode() == CategoryMode.ALLOWLIST != entry.getCategory().testFluid(fluid)) {
                return false;
            }
        }
        return true;
    }

    private record FluidOutcome(boolean changed, FluidNotice notice) {
        private static final FluidOutcome CHANGED = new FluidOutcome(true, FluidNotice.NONE);

        private static FluidOutcome failed(FluidNotice notice) {
            return new FluidOutcome(false, notice);
        }
    }

    private record FilledBucket(ItemStack stack, FluidStack fluid, boolean bottle, FluidNotice notice) {
        private static FilledBucket failed(FluidNotice notice) {
            return new FilledBucket(ItemStack.EMPTY, FluidStack.EMPTY, false, notice);
        }
    }

    private static FilledBucket fillBucketFromStorage(ServerPlayer player, StorageView view, FluidStack fluid, boolean intoInventory) {
        return fillBucketFromStorage(player, view, fluid, intoInventory, player.inventoryMenu);
    }

    private static FilledBucket fillBucketFromStorage(
        ServerPlayer player, StorageView view, FluidStack fluid, boolean intoInventory, AbstractContainerMenu menu
    ) {
        return fillBucketFromStorage(player, view, fluid, intoInventory, menu, menu.getCarried().is(Items.GLASS_BOTTLE));
    }

    private static FilledBucket fillBucketFromStorage(
        ServerPlayer player, StorageView view, FluidStack fluid, boolean intoInventory, AbstractContainerMenu menu, boolean bottle
    ) {
        FluidEntry entry = StoragePortManager.find(view.primary().getId(), fluid);
        FluidStack target = (entry == null ? fluid : entry.icon()).copyWithAmount(FluidInstance.BUCKET_VOLUME);
        ItemStack filled = target.getFluid().getBucket(target);
        ItemStack empty;
        if (bottle || filled.isEmpty()) {
            target = target.copyWithAmount(FluidInstance.BUCKET_VOLUME / 4);
            empty = Items.GLASS_BOTTLE.getDefaultInstance();
            filled = FluidHandlerWrapper.determineFilledContainer(target, empty);
        } else {
            empty = StorageServerStub.emptyContainerOf(filled);
        }
        FluidNotice notEnough = empty.is(Items.GLASS_BOTTLE) ? FluidNotice.BOTTLE_NOT_ENOUGH : FluidNotice.NOT_ENOUGH;
        if (entry == null) return FilledBucket.failed(filled.isEmpty() ? FluidNotice.NOT_ENOUGH : notEnough);
        ItemStack cursor = menu.getCarried();
        if (!intoInventory && !cursor.isEmpty() && !ItemStack.isSameItemSameComponents(cursor, empty)) {
            return FilledBucket.failed(FluidNotice.NONE);
        }
        if (filled.isEmpty() || empty.isEmpty()) {
            return FilledBucket.failed(bottle ? FluidNotice.NOT_BOTTLEABLE : FluidNotice.NONE);
        }
        FluidNotice missing = empty.is(Items.GLASS_BOTTLE) ? FluidNotice.BOTTLE_MISSING : FluidNotice.BUCKET_MISSING;
        if (!StorageServerStub.hasEmptyContainer(player, view, empty, menu)) return FilledBucket.failed(missing);
        if (entry.amount() < target.getAmount()) return FilledBucket.failed(notEnough);
        try (Transaction transaction = Transaction.openRoot()) {
            if (!StorageServerStub.consumeEmptyContainer(player, view, empty, menu, transaction)) {
                return FilledBucket.failed(missing);
            }
            if (StoragePortManager.drain(view.primary().getId(), target, target.getAmount(), transaction) < target.getAmount()) {
                return FilledBucket.failed(notEnough);
            }
            transaction.commit();
        }
        return new FilledBucket(filled, target, empty.is(Items.GLASS_BOTTLE), FluidNotice.NONE);
    }

    private static ItemStack emptyContainerOf(ItemStack filled) {
        return emptyContainerOf(filled, null);
    }

    private static ItemStack emptyContainerOf(ItemStack filled, @Nullable Transaction parent) {
        ItemStacksResourceHandler single = new ItemStacksResourceHandler(1);
        single.set(0, ItemResource.of(filled), 1);
        var handler = ItemAccess.forHandlerIndexStrict(single, 0).getCapability(Capabilities.Fluid.ITEM);
        if (handler == null) return ItemStack.EMPTY;
        try (Transaction transaction = Transaction.open(parent)) {
            for (int index = 0; index < handler.size(); index++) {
                FluidResource resource = handler.getResource(index);
                if (resource.isEmpty()) continue;
                handler.extract(resource, Integer.MAX_VALUE, transaction);
                break;
            }
            transaction.commit();
        }
        return single.getResource(0).toStack(single.getAmountAsInt(0));
    }

    private static boolean hasEmptyContainer(ServerPlayer player, StorageView view, ItemStack empty, AbstractContainerMenu menu) {
        ItemStack carried = menu.getCarried();
        if (!carried.isEmpty() && ItemStack.isSameItemSameComponents(carried, empty)) return true;
        for (int index = 0; index < Inventory.INVENTORY_SIZE; index++) {
            ItemStack stack = player.getInventory().getItem(index);
            if (!stack.isEmpty() && ItemStack.isSameItemSameComponents(stack, empty)) return true;
        }
        ItemResource resource = ItemResource.of(empty);
        for (int index = 0; index < view.size(); index++) {
            if (view.amount(index) > 0 && view.resource(index).equals(resource)) return true;
        }
        return false;
    }

    private static boolean consumeEmptyContainer(
        ServerPlayer player, StorageView view, ItemStack empty, AbstractContainerMenu menu, Transaction transaction
    ) {
        ItemResource resource = ItemResource.of(empty);
        if (CarriedSlotWrapper.of(menu).extract(resource, 1, transaction) > 0) return true;
        var inventory = PlayerInventoryWrapper.of(player);
        for (int index = 0; index < Inventory.INVENTORY_SIZE; index++) {
            if (inventory.extract(index, resource, 1, transaction) > 0) return true;
        }
        for (int index = 0; index < view.size(); index++) {
            if (view.amount(index) > 0 && view.resource(index).equals(resource)
                && view.extract(index, resource, 1, transaction) > 0) return true;
        }
        return false;
    }

    private static int pourIntoFluidPort(ServerPlayer player, StorageView view, ItemStack stack, int maxAmount) {
        return StorageServerStub.pourIntoFluidPort(player, view, stack, maxAmount, maxAmount > 1, true);
    }

    private static int pourIntoFluidPort(
        ServerPlayer player,
        StorageView view,
        ItemStack stack,
        int maxAmount,
        boolean pourAll,
        boolean keepContainer
    ) {
        if (stack.isEmpty() || maxAmount <= 0) return 0;
        if (StorageServerStub.isFluidTankItem(stack)) {
            // 指针上的容器一律留在指针上（含 Shift 倒完），只有快速转移才把它收进仓储
            return StorageServerStub.pourTankIntoFluidPort(player, view, stack, pourAll, keepContainer) > 0 ? 1 : 0;
        }
        PotionContents potion = stack.get(DataComponents.POTION_CONTENTS);
        boolean waterBottle = stack.is(Items.POTION) && potion != null && potion.is(Potions.WATER);
        FluidStack content = waterBottle ? new FluidStack(Fluids.WATER, FluidInstance.BUCKET_VOLUME / 4)
            : FluidUtil.getFirstStackContained(stack);
        if (content.isEmpty()) return 0;
        var acceptor = StoragePortManager.findAcceptor(view.primary().getId(), content);
        if (acceptor == null) return 0;
        int poured = 0;
        boolean bottle = false;
        List<ItemStack> emptiedContainers = new ArrayList<>();
        while (poured < maxAmount && !stack.isEmpty()) {
            ItemStack emptied;
            try (Transaction transaction = Transaction.openRoot()) {
                if (waterBottle) {
                    if (acceptor.insert(FluidResource.of(content), content.getAmount(), transaction) != content.getAmount()) break;
                    emptied = Items.GLASS_BOTTLE.getDefaultInstance();
                } else {
                    ItemStacksResourceHandler single = new ItemStacksResourceHandler(1);
                    single.set(0, ItemResource.of(stack), 1);
                    var handler = ItemAccess.forHandlerIndexStrict(single, 0).getCapability(Capabilities.Fluid.ITEM);
                    if (handler == null) break;
                    if (ResourceHandlerUtil.moveFirst(handler, acceptor, fluid -> true, Integer.MAX_VALUE, transaction) == null) break;
                    emptied = single.getResource(0).toStack(single.getAmountAsInt(0));
                }
                transaction.commit();
            }
            bottle = emptied.is(Items.GLASS_BOTTLE);
            emptiedContainers.add(emptied);
            stack.shrink(1);
            poured++;
        }
        if (keepContainer) {
            // 倒空的容器留在鼠标上：与指针上剩下的物品同类就并进去
            ItemStack onCursor = player.containerMenu.getCarried();
            while (!emptiedContainers.isEmpty()) {
                ItemStack emptied = emptiedContainers.getFirst();
                if (onCursor.isEmpty()) {
                    onCursor = emptied.copy();
                } else if (ItemStack.isSameItemSameComponents(onCursor, emptied)
                           && onCursor.getCount() < onCursor.getMaxStackSize()) {
                    onCursor.grow(1);
                } else {
                    break;
                }
                emptiedContainers.removeFirst();
            }
            player.containerMenu.setCarried(onCursor);
        }
        for (ItemStack emptied : emptiedContainers) {
            StorageServerStub.giveEmptiedContainerToStorage(view, player, emptied);
        }
        if (poured > 0) {
            StorageServerStub.playBucketSound(player, content, false, bottle);
            // 主动推一次内容变更，让界面立即显示新流体
            StorageServerStub.onContentsChanged(view.primary().getId());
        }
        return poured;
    }

    /// 自家储罐：单罐返回一项、大罐返回多项，空项已剔除。
    private static List<FluidStack> ownTankFluids(ItemStack stack, HolderLookup.Provider registries) {
        List<FluidStack> fluids = new ArrayList<>(stack.is(ModBlocks.LARGE_FLUID_TANK.asItem())
            ? LargeFluidTankBlockEntity.containedFluids(stack, registries)
            : List.of(FluidTankBlockEntity.containedFluid(stack, registries)));
        fluids.removeIf(FluidStack::isEmpty);
        return fluids;
    }

    /// 自家储罐还能装入的流体量。
    private static int ownTankSpace(ItemStack stack, HolderLookup.Provider registries) {
        return stack.is(ModBlocks.LARGE_FLUID_TANK.asItem())
            ? LargeFluidTankBlockEntity.remainingCapacity(stack, registries)
            : FluidTankBlockEntity.remainingCapacity(stack, registries);
    }

    /// 向自家储罐灌入流体并写回，返回实际接收量。
    private static int ownTankInsert(ItemStack stack, FluidStack fluid, HolderLookup.Provider registries) {
        return stack.is(ModBlocks.LARGE_FLUID_TANK.asItem())
            ? LargeFluidTankBlockEntity.insertIntoItem(stack, fluid, registries)
            : FluidTankBlockEntity.insertIntoItem(stack, fluid, registries);
    }

    /// 从自家储罐抽出流体并写回，返回实际抽出量。
    private static int ownTankDrain(ItemStack stack, FluidStack fluid, HolderLookup.Provider registries) {
        return stack.is(ModBlocks.LARGE_FLUID_TANK.asItem())
            ? LargeFluidTankBlockEntity.drainItem(stack, fluid, registries)
            : FluidTankBlockEntity.drainItem(stack, fluid, registries);
    }

    /// 自家的两种储罐直接走方块实体的静态方法，避免能力查询异常时整个取液流程失效。
    private static boolean isOwnFluidTank(ItemStack stack) {
        return stack.is(ModBlocks.FLUID_TANK.asItem()) || stack.is(ModBlocks.LARGE_FLUID_TANK.asItem());
    }

    /// 自家储罐的灌装流程。
    private static FluidOutcome fillOwnTankFromStorage(
        ServerPlayer player, StorageView view, ItemStack carried, FluidStack fluid, boolean fillAll
    ) {
        HolderLookup.Provider registries = player.registryAccess();
        UUID storageId = view.primary().getId();
        FluidEntry entry = StoragePortManager.find(storageId, fluid);
        if (entry == null) return FluidOutcome.failed(FluidNotice.NONE);
        int space = StorageServerStub.ownTankSpace(carried, registries);
        if (space <= 0) return FluidOutcome.failed(FluidNotice.NONE);
        int available = fillAll ? entry.amount() : FluidInstance.BUCKET_VOLUME;
        int amount = Math.min(space, available);
        if (amount <= 0) return FluidOutcome.failed(FluidNotice.NOT_ENOUGH);
        ItemStack single = carried.copyWithCount(1);
        // 静态方法内部自己开根事务，这里不能再包一层；先模拟抽取确定可用量，再按容器实际接收量真抽
        int availableMb = StoragePortManager.drain(storageId, entry.icon(), amount, true);
        if (availableMb <= 0) return FluidOutcome.failed(FluidNotice.NONE);
        int accepted = StorageServerStub.ownTankInsert(
            single, entry.icon().copyWithAmount(availableMb), registries);
        if (accepted <= 0) return FluidOutcome.failed(FluidNotice.NOT_ENOUGH);
        int drained = StoragePortManager.drain(storageId, entry.icon(), accepted, false);
        if (drained != accepted) {
            // 端口没能给足：把多抽的部分退回端口，容器不改动
            var acceptor = StoragePortManager.findAcceptor(storageId, entry.icon());
            if (acceptor != null) {
                int refund = Math.min(drained, accepted);
                try (Transaction transaction = Transaction.openRoot()) {
                    acceptor.insert(FluidResource.of(entry.icon()), refund, transaction);
                    transaction.commit();
                }
            }
            return FluidOutcome.failed(FluidNotice.NOT_ENOUGH);
        }
        if (carried.getCount() == 1) {
            player.inventoryMenu.setCarried(single);
        } else {
            StorageServerStub.giveBucket(player, view, single);
            carried.shrink(1);
        }
        StorageServerStub.playBucketSound(player, entry.icon(), true, false);
        return FluidOutcome.CHANGED;
    }

    /// 自家储罐的倒液流程。
    private static int pourOwnTankIntoFluidPort(
        ServerPlayer player, StorageView view, ItemStack stack, boolean pourAll, boolean keepContainer
    ) {
        HolderLookup.Provider registries = player.registryAccess();
        UUID storageId = view.primary().getId();
        ItemStack single = stack.copyWithCount(1);
        int budget = pourAll ? Integer.MAX_VALUE : FluidInstance.BUCKET_VOLUME;
        int poured = 0;
        FluidStack soundFluid = FluidStack.EMPTY;
        for (FluidStack fluid : StorageServerStub.ownTankFluids(single, registries)) {
            if (poured >= budget) break;
            var acceptor = StoragePortManager.findAcceptor(storageId, fluid);
            if (acceptor == null) continue;
            int want = Math.min(fluid.getAmount(), budget - poured);
            // 端口侧自己开根事务并先提交，物品侧的静态方法随后再开自己的根事务，两者不能嵌套
            int inserted;
            try (Transaction transaction = Transaction.openRoot()) {
                inserted = acceptor.insert(FluidResource.of(fluid), want, transaction);
                if (inserted <= 0) continue;
                transaction.commit();
            }
            int drained = StorageServerStub.ownTankDrain(single, fluid.copyWithAmount(inserted), registries);
            if (drained != inserted) {
                // 物品没抽出这么多：把刚灌进端口的量抽回去，避免凭空产生流体
                StoragePortManager.drain(storageId, fluid, inserted, false);
                break;
            }
            poured += inserted;
            if (soundFluid.isEmpty()) {
                soundFluid = fluid.copyWithAmount(inserted);
            }
        }
        if (poured <= 0) return 0;
        StorageServerStub.playBucketSound(player, soundFluid, false, false);
        StorageServerStub.onContentsChanged(storageId);
        if (keepContainer) {
            if (stack.getCount() <= 1) {
                player.containerMenu.setCarried(single);
            } else {
                ItemStack remaining = stack.copyWithCount(stack.getCount() - 1);
                if (!player.getInventory().add(remaining)) {
                    StorageServerStub.giveEmptiedContainerToStorage(view, player, remaining);
                }
                player.containerMenu.setCarried(single);
            }
        } else {
            StorageServerStub.giveEmptiedContainerToStorage(view, player, single);
            stack.shrink(1);
        }
        return poured;
    }

    /// 物品是否带 ITEM 流体能力；不是容器时返回 {@code null}。
    private static @Nullable ResourceHandler<FluidResource> fluidHandlerOf(ItemStack stack) {
        if (stack.isEmpty()) return null;
        ItemStack single = stack.copyWithCount(1);
        ItemStacksResourceHandler holder = new ItemStacksResourceHandler(1);
        holder.set(0, ItemResource.of(single), 1);
        ResourceHandler<FluidResource> handler =
            ItemAccess.forHandlerIndexStrict(holder, 0).getCapability(Capabilities.Fluid.ITEM);
        if (handler == null) {
            AnvilCraft.LOGGER.warn("[储罐能力] 物品没有流体能力: {}", stack);
        }
        return handler;
    }

    /// 容器内现有的全部流体。
    private static List<FluidStack> fluidContentsOf(ResourceHandler<FluidResource> handler) {
        List<FluidStack> fluids = new ArrayList<>();
        for (int index = 0; index < handler.size(); index++) {
            FluidResource resource = handler.getResource(index);
            int amount = handler.getAmountAsInt(index);
            if (resource.isEmpty() || amount <= 0) continue;
            fluids.add(resource.toStack(amount));
        }
        return fluids;
    }

    /// 容器还能装入的流体总量。
    private static int fluidSpaceOf(ResourceHandler<FluidResource> handler) {
        int space = 0;
        for (int index = 0; index < handler.size(); index++) {
            FluidResource resource = handler.getResource(index);
            long capacity = handler.getCapacityAsLong(index, resource);
            space += (int) Math.max(0, capacity - handler.getAmountAsLong(index));
        }
        return space;
    }

    /// 客户端界面用：手持物品是否还能装流体。
    public static boolean carriedHasFluidSpace(ItemStack stack) {
        return StorageServerStub.hasFluidSpace(stack);
    }

    /// 客户端界面用：手持物品是否装着流体。
    public static boolean carriedHasFluid(ItemStack stack) {
        return StorageServerStub.hasFluid(stack);
    }

    /// 物品态容器是否还有空间接收流体；不是容器时返回 {@code false}。
    private static boolean hasFluidSpace(ItemStack stack) {
        if (StorageServerStub.isOwnFluidTank(stack)) {
            HolderLookup.Provider registries = FluidItemRegistryAccess.get();
            return registries != null && StorageServerStub.ownTankSpace(stack, registries) > 0;
        }
        ResourceHandler<FluidResource> handler = StorageServerStub.fluidHandlerOf(stack);
        return handler != null && StorageServerStub.fluidSpaceOf(handler) > 0;
    }

    /// 物品态容器里是否装着流体；不是容器或为空时返回 {@code false}。
    private static boolean hasFluid(ItemStack stack) {
        if (StorageServerStub.isOwnFluidTank(stack)) {
            HolderLookup.Provider registries = FluidItemRegistryAccess.get();
            return registries != null && !StorageServerStub.ownTankFluids(stack, registries).isEmpty();
        }
        ResourceHandler<FluidResource> handler = StorageServerStub.fluidHandlerOf(stack);
        return handler != null && !StorageServerStub.fluidContentsOf(handler).isEmpty();
    }

    /**
     * 判断物品是否该走「物品态储罐」流程，而不是「桶」流程。
     *
     * <p>两条路径的分界不是模组或物品白名单，而是容器结构：只有一格且容量不超过一桶的物品是桶
     * （原版桶、玻璃瓶，以及其它模组的流体桶都落在这一侧），容量超过一桶或拥有多格的才是储罐。</p>
     */
    private static boolean isFluidTankItem(ItemStack stack) {
        if (StorageServerStub.isOwnFluidTank(stack)) return true;
        ResourceHandler<FluidResource> handler = StorageServerStub.fluidHandlerOf(stack);
        if (handler == null) return false;
        if (handler.size() > 1) return true;
        FluidResource resource = handler.getResource(0);
        return handler.getCapacityAsLong(0, resource) > FluidInstance.BUCKET_VOLUME;
    }

    /// 把物品态容器里的流体倒进仓储端口；容器是否留在指针上由 keepContainer 决定。
    private static int pourTankIntoFluidPort(
        ServerPlayer player,
        StorageView view,
        ItemStack stack,
        boolean pourAll,
        boolean keepContainer
    ) {
        if (stack.isEmpty()) return 0;
        if (StorageServerStub.isOwnFluidTank(stack)) {
            return StorageServerStub.pourOwnTankIntoFluidPort(player, view, stack, pourAll, keepContainer);
        }
        UUID storageId = view.primary().getId();
        ItemStack single = stack.copyWithCount(1);
        ItemStacksResourceHandler holder = new ItemStacksResourceHandler(1);
        holder.set(0, ItemResource.of(single), 1);
        ResourceHandler<FluidResource> source =
            ItemAccess.forHandlerIndexStrict(holder, 0).getCapability(Capabilities.Fluid.ITEM);
        if (source == null) return 0;
        int budget = pourAll ? Integer.MAX_VALUE : FluidInstance.BUCKET_VOLUME;
        int poured = 0;
        List<FluidStack> moved = new ArrayList<>();
        // 部分模组的抽取单次只给一桶，需要反复抽到容器见底或端口存满
        for (int pass = 0; pass < 64 && poured < budget; pass++) {
            int before = poured;
            for (int index = 0; index < source.size() && poured < budget; index++) {
                FluidResource resource = source.getResource(index);
                int amount = source.getAmountAsInt(index);
                if (resource.isEmpty() || amount <= 0) continue;
                FluidStack fluid = resource.toStack(amount);
                var acceptor = StoragePortManager.findAcceptor(storageId, fluid);
                if (acceptor == null) continue;
                int want = Math.min(amount, budget - poured);
                try (Transaction transaction = Transaction.openRoot()) {
                    int extracted = source.extract(index, resource, want, transaction);
                    if (extracted <= 0) continue;
                    int inserted = acceptor.insert(resource, extracted, transaction);
                    if (inserted != extracted) continue;
                    transaction.commit();
                    moved.add(fluid.copyWithAmount(inserted));
                    poured += inserted;
                }
            }
            if (poured == before) break;
        }
        if (moved.isEmpty()) return 0;
        ItemStack result = holder.getResource(0).toStack(holder.getAmountAsInt(0));
        StorageServerStub.playBucketSound(player, moved.getFirst(), false, false);
        // 主动推一次内容变更，否则按住 Shift 连续倒时界面要等松手才刷新
        StorageServerStub.onContentsChanged(storageId);
        if (keepContainer) {
            if (stack.getCount() <= 1) {
                player.containerMenu.setCarried(result);
            } else {
                // 整叠容器共用同一份数据，只能拆出被倒的那一件：余下的原样退回背包
                ItemStack remaining = stack.copyWithCount(stack.getCount() - 1);
                if (!player.getInventory().add(remaining)) {
                    StorageServerStub.giveEmptiedContainerToStorage(view, player, remaining);
                }
                player.containerMenu.setCarried(result);
            }
        } else {
            StorageServerStub.giveEmptiedContainerToStorage(view, player, result);
            stack.shrink(1);
        }
        return moved.size();
    }

    private static FluidOutcome fillTankFromStorage(
        ServerPlayer player,
        StorageView view,
        ItemStack carried,
        FluidStack fluid,
        boolean fillAll
    ) {
        if (carried.isEmpty()) return FluidOutcome.failed(FluidNotice.NONE);
        if (StorageServerStub.isOwnFluidTank(carried)) {
            return StorageServerStub.fillOwnTankFromStorage(player, view, carried, fluid, fillAll);
        }
        ItemStack single = carried.copyWithCount(1);
        ItemStacksResourceHandler holder = new ItemStacksResourceHandler(1);
        holder.set(0, ItemResource.of(single), 1);
        ResourceHandler<FluidResource> handler =
            ItemAccess.forHandlerIndexStrict(holder, 0).getCapability(Capabilities.Fluid.ITEM);
        if (handler == null) {
            AnvilCraft.LOGGER.warn("[取液] 容器没有流体能力: {}", carried);
            return FluidOutcome.failed(FluidNotice.NONE);
        }
        int space = StorageServerStub.fluidSpaceOf(handler);
        if (space <= 0) {
            AnvilCraft.LOGGER.warn("[取液] 容器没有空间: item={} handler size={} space={}", carried, handler.size(), space);
            return FluidOutcome.failed(FluidNotice.NONE);
        }
        UUID storageId = view.primary().getId();
        FluidEntry entry = StoragePortManager.find(storageId, fluid);
        if (entry == null) {
            AnvilCraft.LOGGER.warn("[取液] 仓储里找不到流体: {}", fluid);
            return FluidOutcome.failed(FluidNotice.NONE);
        }
        // 普通点击灌一桶；Shift 灌满时直接把端口取干，不再保留一桶兜底
        int available = fillAll ? entry.amount() : FluidInstance.BUCKET_VOLUME;
        int amount = Math.min(space, available);
        if (amount <= 0) return FluidOutcome.failed(FluidNotice.NOT_ENOUGH);
        FluidResource resource = FluidResource.of(entry.icon());
        try (Transaction transaction = Transaction.openRoot()) {
            int extracted = StoragePortManager.drain(storageId, entry.icon(), amount, transaction);
            if (extracted <= 0) return FluidOutcome.failed(FluidNotice.NONE);
            int remaining = extracted;
            for (int index = 0; index < handler.size() && remaining > 0; index++) {
                remaining -= handler.insert(index, resource, remaining, transaction);
            }
            if (remaining != 0) return FluidOutcome.failed(FluidNotice.NOT_ENOUGH);
            transaction.commit();
        }
        ItemStack filled = holder.getResource(0).toStack(holder.getAmountAsInt(0));
        if (carried.getCount() == 1) {
            // 单件时直接把指针上的容器换成灌好的那件，与装桶时把指针换成满桶一致
            player.inventoryMenu.setCarried(filled);
        } else {
            StorageServerStub.giveBucket(player, view, filled);
            carried.shrink(1);
        }
        StorageServerStub.playBucketSound(player, entry.icon(), true, false);
        return FluidOutcome.CHANGED;
    }

    private static boolean matchesFilters(
        Holder<Item> item,
        UnlimitedItemStack stack,
        Identifier id,
        String name,
        String search,
        List<CategoryEntry> categories
    ) {
        boolean matchesSearch = search.isEmpty()
            || search.charAt(0) == '@' && id.getNamespace().toLowerCase(Locale.ROOT).contains(search.substring(1))
            || search.charAt(0) == '#'
               && item.tags().anyMatch(tag -> StorageServerStub.matchesTag(tag.location(), search.substring(1)))
            || search.charAt(0) != '@' && search.charAt(0) != '#';
        if (!matchesSearch) {
            return false;
        }

        for (CategoryEntry entry : categories) {
            if (entry.getMode() == CategoryMode.UNLIMITED) continue;
            if (entry.getMode() == CategoryMode.ALLOWLIST != entry.getCategory().test(stack)) {
                return false;
            }
        }
        return true;
    }

    private static boolean matchesTag(Identifier id, String search) {
        return id.toString().toLowerCase(Locale.ROOT).contains(search)
            || id.getPath().toLowerCase(Locale.ROOT).contains(search);
    }

    private static Comparator<OrderEntry> getComparator(SortOptions options) {
        Comparator<OrderEntry> comparator = switch (options.sort()) {
            case COUNT -> Comparator.comparingLong(OrderEntry::amount);
            case MOD -> Comparator.comparing(entry -> entry.id().getNamespace());
            case NAME -> Comparator.comparing(OrderEntry::name, String.CASE_INSENSITIVE_ORDER);
        };
        comparator = comparator
            .thenComparing(entry -> entry.id().toString())
            .thenComparingInt(OrderEntry::index);
        if (options.order() == OrderMode.REVERSE) {
            comparator = comparator.reversed();
        }
        return comparator;
    }

    private static ServerPlayer getServerPlayer(UUID playerId) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            throw new IllegalStateException("Cannot access storage without a running server");
        }
        ServerPlayer player = server.getPlayerList().getPlayer(playerId);
        if (player == null) {
            throw new IllegalStateException("Cannot access storage without a server player");
        }
        return player;
    }

    private StorageServerStub(UUID storageId) {
        this.storageId = storageId;
    }

    private static StorageView getView(HolderLookup.Provider registries, UUID playerId, long sourcePos) {
        return getView(registries, playerId, sourcePos, false);
    }

    private static StorageView getView(HolderLookup.Provider registries, UUID playerId, long sourcePos, boolean crafting) {
        ServerPlayer player = StorageServerStub.getServerPlayer(playerId);
        if (TerminalSessions.contains(playerId, sourcePos)) {
            return StorageServerStub.getView(playerId, List.of(TerminalSessions.storage(player, sourcePos)));
        }
        BlockPos pos = BlockPos.of(sourcePos);
        BlockEntity blockEntity = player.level().getBlockEntity(pos);
        if (!(blockEntity instanceof StorageBlockEntity storage)) {
            throw new IllegalStateException("Cannot access storage without a storage block entity");
        }
        UUID id = storage.getId();
        if (id == null) {
            id = UUID.randomUUID();
            storage.setId(id);
        }
        BaseStorage<?> primary = Storages.get().getOrCreate(id, storage.getStorageType().clazz());
        if (storage instanceof CrateBlockEntity crate) crate.refreshDispose();
        String search = PlayerSettings.getSetting(registries, playerId).storage().getSearchContent().strip();
        if (!(storage instanceof CrateBlockEntity)) {
            return StorageServerStub.getView(playerId, List.of(primary));
        }
        List<BaseStorage<?>> storages = new ArrayList<>();
        for (CrateBlockEntity crate : CrateBlock.getNearbyCrates(player.level(), pos)) {
            if (crate.getId() != null) {
                Storages.get().get(crate.getId()).ifPresent(nearby -> {
                    crate.refreshDispose();
                    storages.add(nearby);
                });
            }
        }
        return getView(playerId, storages, search.isEmpty(), crafting);
    }

    // 分页请求复用同一份汇总，库存或来源变化时重新构建。
    private static StorageView getView(UUID playerId, List<BaseStorage<?>> storages) {
        return getView(playerId, storages, false, false);
    }

    private static StorageView getView(UUID playerId, List<BaseStorage<?>> storages, boolean localContents, boolean crafting) {
        StorageServerStub stub = StorageServerStub.get(playerId, storages.getLast().getId());
        if (stub.localContents != localContents || !stub.viewedStorages.equals(storages)) {
            stub.localContents = localContents;
            stub.viewedStorages = List.copyOf(storages);
            stub.view = null;
            stub.version++;
            stub.orderVersion = stub.version;
            stub.orders.clear();
        }
        if (stub.view == null) {
            List<BaseStorage<?>> displayed = localContents ? List.of(storages.getLast()) : stub.viewedStorages;
            stub.view = new StorageView(displayed);
            stub.craftingView = displayed.size() == storages.size() ? stub.view : new StorageView(stub.viewedStorages, displayed);
        }
        return crafting ? Objects.requireNonNull(stub.craftingView) : stub.view;
    }

    @CallableParam(clazz = StorageServerStub.class, field = "ORDER_STREAM_CODEC")
    @RemoteCallable(validator = StorageAccessValidator.class)
    public static IntList terminalReorder(UUID playerId, long sourcePos, String search) {
        var registries = getAndClear();
        StorageView view = getView(registries, playerId, sourcePos);
        PlayerSetting setting = PlayerSettings.getSetting(registries, playerId);
        StorageSetting storage = setting.storage();
        return createOrder(view, new SortOptions(storage.getSort(), storage.getOrder()),
            search.strip().toLowerCase(Locale.ROOT), setting.listed());
    }

    @RemoteCallable(validator = StorageAccessValidator.class)
    public static InteractionResult terminalTake(
        UUID playerId, long sourcePos, int slot, int button,
        @CallableParam(clazz = ItemStack.class, field = "OPTIONAL_STREAM_CODEC") ItemStack clientCarried
    ) {
        ServerPlayer player = getServerPlayer(playerId);
        StorageView view = getView(getAndClear(), playerId, sourcePos);
        ItemStack carried = player.containerMenu.getCarried();
        boolean blocked = player.hasInfiniteMaterials() ? !clientCarried.isEmpty() : !carried.isEmpty();
        if (blocked || button < 0 || button > 1 || slot < 0 || slot >= view.size()) return new InteractionResult(carried, false);
        ItemResource resource = view.resource(slot);
        int amount = button == 0 ? resource.toStack().getMaxStackSize() : 1;
        try (Transaction transaction = Transaction.openRoot()) {
            int taken = view.extractByResource(resource, amount, transaction);
            if (taken == 0) return new InteractionResult(carried, false);
            var cursor = CarriedSlotWrapper.of(player.containerMenu);
            if (!carried.isEmpty()) cursor.extract(ItemResource.of(carried), carried.getCount(), transaction);
            if (cursor.insert(resource, taken, transaction) != taken) return new InteractionResult(carried, false);
            transaction.commit();
        }
        player.getInventory().setChanged();
        player.containerMenu.broadcastChanges();
        return new InteractionResult(player.containerMenu.getCarried(), true);
    }

    @RemoteCallable(validator = StorageAccessValidator.class)
    public static InteractionResult terminalTakeToInventory(UUID playerId, long sourcePos, int slot, int button) {
        ServerPlayer player = getServerPlayer(playerId);
        StorageView view = getView(getAndClear(), playerId, sourcePos);
        ItemStack carried = player.containerMenu.getCarried();
        if (button < 0 || button > 1 || slot < 0 || slot >= view.size()) return new InteractionResult(carried, false);
        ItemResource resource = view.resource(slot);
        int amount = button == 0 ? resource.toStack().getMaxStackSize() : 1;
        var inventory = PlayerInventoryWrapper.of(player).getMainSlots();
        try (Transaction transaction = Transaction.openRoot()) {
            int fit;
            try (Transaction simulation = Transaction.open(transaction)) {
                fit = inventory.insert(resource, amount, simulation);
            }
            if (fit == 0) return new InteractionResult(carried, false);
            int taken = view.extractByResource(resource, fit, transaction);
            if (taken == 0 || inventory.insert(resource, taken, transaction) != taken) return new InteractionResult(carried, false);
            transaction.commit();
        }
        player.getInventory().setChanged();
        player.containerMenu.broadcastChanges();
        return new InteractionResult(carried, true);
    }

    @RemoteCallable(validator = StorageAccessValidator.class)
    public static InteractionResult terminalTakeFluid(
        UUID playerId, long sourcePos,
        @CallableParam(clazz = FluidStack.class, field = "OPTIONAL_STREAM_CODEC") FluidStack fluid,
        boolean intoInventory,
        @CallableParam(clazz = ItemStack.class, field = "OPTIONAL_STREAM_CODEC") ItemStack clientCarried
    ) {
        ServerPlayer player = getServerPlayer(playerId);
        StorageView view = getView(getAndClear(), playerId, sourcePos);
        AbstractContainerMenu menu = player.containerMenu;
        boolean blocked = player.hasInfiniteMaterials() ? !clientCarried.isEmpty() : !menu.getCarried().isEmpty();
        if (blocked) return new InteractionResult(menu.getCarried(), false);
        if (player.hasInfiniteMaterials()) menu.setCarried(ItemStack.EMPTY);
        FilledBucket filled = fillBucketFromStorage(player, view, fluid, intoInventory, menu);
        if (filled.stack().isEmpty()) return new InteractionResult(menu.getCarried(), false, 0, filled.notice());
        if (intoInventory) {
            if (!player.addItem(filled.stack()) && view.insert(filled.stack().copyWithCount(1), 1) <= 0) {
                Block.popResource(player.level(), player.blockPosition(), filled.stack());
            }
        } else {
            menu.setCarried(filled.stack());
        }
        player.getInventory().setChanged();
        menu.broadcastChanges();
        return new InteractionResult(menu.getCarried(), true);
    }

    @RemoteCallable(validator = StorageAccessValidator.class)
    public static InteractionResult terminalInsert(
        UUID playerId, long sourcePos,
        @CallableParam(clazz = ItemStack.class, field = "OPTIONAL_STREAM_CODEC") ItemStack clientCarried
    ) {
        ServerPlayer player = getServerPlayer(playerId);
        StorageView view = getView(getAndClear(), playerId, sourcePos);
        ItemStack carried = (player.hasInfiniteMaterials() ? clientCarried : player.containerMenu.getCarried()).copy();
        if (carried.isEmpty()) return new InteractionResult(carried, false);
        int poured = pourIntoFluidPort(player, view, carried, carried.getCount());
        int inserted = poured == 0 ? view.insert(carried, carried.getCount()) : 0;
        if (poured == 0 && inserted == 0) return new InteractionResult(carried, false);
        carried.shrink(inserted);
        player.containerMenu.setCarried(carried);
        player.getInventory().setChanged();
        player.containerMenu.broadcastChanges();
        return new InteractionResult(carried, true);
    }

    private static List<BaseStorage<?>> boundStorages(ServerPlayer player) {
        List<BaseStorage<?>> storages = new ArrayList<>();
        List<ItemStack> terminals = TerminalItem.getAll(player);
        for (TerminalItem.Kind kind : new TerminalItem.Kind[]{
            TerminalItem.Kind.HYPERDIMENSION, TerminalItem.Kind.LOCAL, TerminalItem.Kind.SHULKER
        }) {
            for (ItemStack stack : terminals) {
                if (((TerminalItem) stack.getItem()).kind() != kind) continue;
                BaseStorage<?> storage = TerminalSessions.targetStorage(player, stack, false);
                if (storage != null && storages.stream().noneMatch(existing -> existing.getId().equals(storage.getId()))) {
                    storages.add(storage);
                }
            }
        }
        return storages;
    }

    public static void depositExcess(ServerPlayer player) {
        if (player.hasInfiniteMaterials()) return;
        List<BaseStorage<?>> storages = boundStorages(player);
        if (storages.isEmpty()) return;
        Map<ItemResource, Long> totals = new LinkedHashMap<>();
        for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (!stack.isEmpty()) totals.merge(ItemResource.of(stack), (long) stack.getCount(), Long::sum);
        }
        boolean changed = false;
        var inventory = PlayerInventoryWrapper.of(player);
        int selected = player.getInventory().getSelectedSlot();
        for (var entry : totals.entrySet()) {
            ItemResource resource = entry.getKey();
            int excess = (int) Math.min(Integer.MAX_VALUE, entry.getValue() - resource.toStack().getMaxStackSize());
            if (excess <= 0) continue;
            try (Transaction transaction = Transaction.openRoot()) {
                int remaining = insertBalanceResource(storages, resource, excess, transaction);
                if (remaining == 0) continue;
                for (int slot = Inventory.INVENTORY_SIZE - 1; slot >= 0 && remaining > 0; slot--) {
                    if (slot != selected) remaining -= inventory.extract(slot, resource, remaining, transaction);
                }
                if (remaining > 0) remaining -= inventory.extract(selected, resource, remaining, transaction);
                if (remaining != 0) continue;
                transaction.commit();
                changed = true;
            }
        }
        if (changed) {
            player.getInventory().setChanged();
            player.containerMenu.broadcastChanges();
        }
    }

    private static int insertBalanceResource(List<BaseStorage<?>> storages, ItemResource resource, int amount, Transaction transaction) {
        int inserted = 0;
        for (BaseStorage<?> storage : storages) {
            if (!StorageView.canStore(storage, resource) || !StorageView.contains(storage.getAvailableItems(), resource)) continue;
            inserted += storage.getAvailableItems().insert(resource, amount - inserted, transaction);
            if (inserted == amount) return inserted;
        }
        for (BaseStorage<?> storage : storages) {
            if (!StorageView.canStore(storage, resource)) continue;
            inserted += storage.getAvailableItems().insert(resource, amount - inserted, transaction);
            if (inserted == amount) return inserted;
        }
        return inserted;
    }

    public static void restockHand(ServerPlayer player, ItemStack usedUpItem, int inventorySlot) {
        if (usedUpItem.isEmpty() || player.hasInfiniteMaterials() || !player.containerMenu.getCarried().isEmpty()
            || inventorySlot < 0 || inventorySlot >= Inventory.INVENTORY_SIZE && inventorySlot != 40
            || !player.getInventory().getItem(inventorySlot).isEmpty()) return;
        ItemResource resource = ItemResource.of(usedUpItem);
        int needed = usedUpItem.getMaxStackSize();
        try (Transaction transaction = Transaction.openRoot()) {
            List<BaseStorage<?>> storages = boundStorages(player).stream()
                .filter(storage -> StorageView.canStore(storage, resource)).toList();
            int taken = new StorageView(storages).extractByResource(resource, needed, transaction);
            if (taken == 0 || PlayerInventoryWrapper.of(player).insert(inventorySlot, resource, taken, transaction) != taken) return;
            transaction.commit();
        }
        player.getInventory().setChanged();
        player.containerMenu.broadcastChanges();
    }

    public static boolean withdrawForPickItem(ServerPlayer player, ItemStack wanted) {
        if (wanted.isEmpty() || player.hasInfiniteMaterials() || player.isSpectator()) return false;
        ItemResource resource = ItemResource.of(wanted.copyWithCount(1));
        try (Transaction transaction = Transaction.openRoot()) {
            var inventory = PlayerInventoryWrapper.of(player).getMainSlots();
            int fit;
            try (Transaction simulation = Transaction.open(transaction)) {
                fit = inventory.insert(resource, wanted.getMaxStackSize(), simulation);
            }
            if (fit <= 0) return false;
            int taken = new StorageView(boundStorages(player)).extractByResource(resource, fit, transaction);
            if (taken == 0 || inventory.insert(resource, taken, transaction) != taken) return false;
            transaction.commit();
        }
        player.getInventory().setChanged();
        player.containerMenu.broadcastChanges();
        return true;
    }

    /** 按随身终端顺序提供当前可达的建筑物品源，同一仓储只分配一次。 */
    public static List<UnlimitedItemStacksResourceHandler> buildingMaterialSources(ServerPlayer player) {
        List<UnlimitedItemStacksResourceHandler> result = new ArrayList<>();
        for (BaseStorage<?> storage : buildingStorages(player)) result.add(storage.getAvailableItems());
        return result;
    }

    /** 与建筑物品源共用目标解析，流体预留使用真实仓储标识。 */
    public static List<UUID> buildingFluidSources(ServerPlayer player) {
        List<UUID> result = new ArrayList<>();
        for (BaseStorage<?> storage : buildingStorages(player)) result.add(storage.getId());
        return result;
    }

    private static List<BaseStorage<?>> buildingStorages(ServerPlayer player) {
        List<BaseStorage<?>> result = new ArrayList<>();
        for (ItemStack terminal : TerminalItem.getAll(player)) {
            BaseStorage<?> storage = TerminalSessions.targetStorage(player, terminal, false);
            if (storage != null && result.stream().noneMatch(existing -> existing.getId().equals(storage.getId()))) {
                result.add(storage);
            }
        }
        return result;
    }

    public static int insertIntoTerminal(ServerPlayer player, UUID targetId, ItemStack stack, int amount) {
        ItemStack terminal = TerminalSessions.findTerminal(player, targetId);
        if (terminal.isEmpty() || stack.isEmpty() || amount <= 0) return 0;
        BaseStorage<?> storage = TerminalSessions.targetStorage(player, terminal, false);
        if (storage == null) return 0;
        return new StorageView(List.of(storage)).insert(stack, Math.min(amount, stack.getCount()));
    }

    public static ItemStack extractFromTerminal(ServerPlayer player, UUID targetId, int amount, Slot targetSlot) {
        ItemStack terminal = TerminalSessions.findTerminal(player, targetId);
        if (terminal.isEmpty() || amount <= 0 || !targetSlot.isActive() || !targetSlot.allowModification(player)) return ItemStack.EMPTY;
        BaseStorage<?> storage = TerminalSessions.targetStorage(player, terminal, false);
        if (storage == null) return ItemStack.EMPTY;
        try (Transaction transaction = Transaction.openRoot()) {
            ItemStack extracted = extractTerminalItem(player, storage, amount, targetSlot, transaction);
            transaction.commit();
            return extracted;
        }
    }

    private static ItemStack extractTerminalItem(
        ServerPlayer player, BaseStorage<?> storage, int amount, Slot slot, Transaction transaction
    ) {
        var view = new StorageView(List.of(storage));
        var setting = PlayerSettings.getSetting(player.registryAccess(), player.getUUID());
        var options = new SortOptions(setting.storage().getSort(), setting.storage().getOrder());
        for (int index : createOrder(view, options, "", setting.listed())) {
            if (index < 0 || index >= view.size()) continue;
            ItemResource resource = view.resource(index);
            ItemStack stack = resource.toStack();
            if (!slot.mayPlace(stack)) continue;
            int limit = Math.min(amount, Math.min(stack.getMaxStackSize(), slot.getMaxStackSize(stack)));
            int extracted = view.extractByResource(resource, limit, transaction);
            if (extracted > 0) return resource.toStack(extracted);
        }
        return ItemStack.EMPTY;
    }

    public static final StreamCodec<ByteBuf, List<UUID>> TERMINAL_IDS_STREAM_CODEC = UUIDUtil.STREAM_CODEC.apply(ByteBufCodecs.list());
    private static final int MAX_TERMINAL_TARGETS = 64;
    private static final int MAX_TERMINAL_ITEMS = 512;
    private static final int MAX_TERMINAL_SCAN = 4096;
    private static long terminalSnapshotSequence;

    public record TerminalSnapshot(List<ItemStack> items, List<FluidEntry> fluids, boolean complete) {
        public static final StreamCodec<RegistryFriendlyByteBuf, TerminalSnapshot> STREAM_CODEC = StreamCodec.composite(
            ITEM_STACK_LIST_STREAM_CODEC, TerminalSnapshot::items,
            FluidEntry.STREAM_CODEC.apply(ByteBufCodecs.list()), TerminalSnapshot::fluids,
            ByteBufCodecs.BOOL, TerminalSnapshot::complete, TerminalSnapshot::new
        );
    }

    public record TerminalRestock(List<ItemStack> withdrawn, List<ItemStack> inventoryBefore) {
        public static final StreamCodec<RegistryFriendlyByteBuf, TerminalRestock> STREAM_CODEC = StreamCodec.composite(
            ITEM_STACK_LIST_STREAM_CODEC, TerminalRestock::withdrawn,
            ITEM_STACK_LIST_STREAM_CODEC, TerminalRestock::inventoryBefore, TerminalRestock::new
        );
        public static final TerminalRestock EMPTY = new TerminalRestock(List.of(), List.of());
    }

    @RemoteCallable(validator = TerminalRecipeAccessValidator.class)
    public static TerminalSnapshot terminalSnapshot(
        UUID playerId, @CallableParam(clazz = StorageServerStub.class, field = "TERMINAL_IDS_STREAM_CODEC") List<UUID> targets
    ) {
        ServerPlayer player = getServerPlayer(playerId);
        Map<ItemResource, Long> counts = new LinkedHashMap<>();
        Map<FluidResource, FluidEntry> fluids = new LinkedHashMap<>();
        boolean complete = true;
        for (BaseStorage<?> storage : terminalRecipeStorages(player, targets)) {
            var items = storage.getAvailableItems();
            if (items.size() > MAX_TERMINAL_SCAN) complete = false;
            for (int slot = 0; slot < Math.min(items.size(), MAX_TERMINAL_SCAN); slot++) {
                ItemResource resource = items.getResource(slot);
                long amount = items.getAmountAsLong(slot);
                if (resource.isEmpty() || amount <= 0) continue;
                if (counts.size() >= MAX_TERMINAL_ITEMS && !counts.containsKey(resource)) {
                    complete = false;
                    continue;
                }
                counts.merge(resource, amount, Long::sum);
            }
            for (FluidEntry entry : StoragePortManager.collect(storage.getId())) {
                fluids.merge(FluidResource.of(entry.icon()), entry, (first, second) -> new FluidEntry(first.icon(),
                    (int) Math.min(Integer.MAX_VALUE, (long) first.amount() + second.amount())));
            }
        }
        List<ItemStack> items = counts.entrySet().stream()
            .map(entry -> entry.getKey().toStack((int) Math.min(Integer.MAX_VALUE, entry.getValue()))).toList();
        return new TerminalSnapshot(items, List.copyOf(fluids.values()), complete);
    }

    public record TerminalContentsPage(UUID storageId, long version, int nextOffset,
                                       List<ItemStack> items, List<FluidEntry> fluids, boolean last) {
        public static final StreamCodec<RegistryFriendlyByteBuf, TerminalContentsPage> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, TerminalContentsPage::storageId,
            ByteBufCodecs.VAR_LONG, TerminalContentsPage::version,
            ByteBufCodecs.VAR_INT, TerminalContentsPage::nextOffset,
            ITEM_STACK_LIST_STREAM_CODEC, TerminalContentsPage::items,
            FluidEntry.STREAM_CODEC.apply(ByteBufCodecs.list()), TerminalContentsPage::fluids,
            ByteBufCodecs.BOOL, TerminalContentsPage::last, TerminalContentsPage::new
        );
    }

    private record TerminalContentsSnapshot(long version, long expiresAt, List<ItemStack> items, List<FluidEntry> fluids) {
    }

    @RemoteCallable(validator = TerminalRecipeAccessValidator.class)
    public static TerminalContentsPage terminalContentsPage(
        UUID playerId, @CallableParam(clazz = StorageServerStub.class, field = "TERMINAL_IDS_STREAM_CODEC") List<UUID> targets,
        int offset
    ) {
        if (targets.size() != 1) throw new IllegalArgumentException("A terminal contents page requires one target");
        ServerPlayer player = getServerPlayer(playerId);
        List<BaseStorage<?>> storages = terminalRecipeStorages(player, targets);
        if (storages.isEmpty()) return new TerminalContentsPage(targets.getFirst(), -1, 0, List.of(), List.of(), true);
        BaseStorage<?> storage = storages.getFirst();
        StorageServerStub stub = get(playerId, storage.getId());
        if (offset < 0) return new TerminalContentsPage(storage.getId(), stub.version, 0, List.of(), List.of(), true);
        if (offset == 0) {
            List<ItemStack> items = new ArrayList<>();
            var handler = storage.getAvailableItems();
            for (int slot = 0; slot < handler.size(); slot++) {
                long count = handler.getAmountAsLong(slot);
                if (count <= 0) continue;
                ItemResource resource = handler.getResource(slot);
                if (!resource.isEmpty()) items.add(resource.toStack((int) Math.min(Integer.MAX_VALUE, count)));
            }
            stub.terminalContents = new TerminalContentsSnapshot(++terminalSnapshotSequence, System.nanoTime() + 30000000000L,
                List.copyOf(items), List.copyOf(StoragePortManager.collect(storage.getId())));
        }
        TerminalContentsSnapshot snapshot = stub.terminalContents;
        if (snapshot == null || System.nanoTime() > snapshot.expiresAt) {
            stub.terminalContents = null;
            throw new IllegalStateException("Terminal contents snapshot expired");
        }
        int start = Math.min(offset, snapshot.items.size());
        int end = (int) Math.min(snapshot.items.size(), (long) start + CONTENTS_PAGE_SIZE);
        boolean last = end == snapshot.items.size();
        if (last) stub.terminalContents = null;
        return new TerminalContentsPage(storage.getId(), snapshot.version, end, List.copyOf(snapshot.items.subList(start, end)),
            offset == 0 ? snapshot.fluids : List.of(), last);
    }

    private static List<BaseStorage<?>> terminalRecipeStorages(ServerPlayer player, List<UUID> targets) {
        if (!ownsTerminalTargets(player, targets)) return List.of();
        List<BaseStorage<?>> storages = new ArrayList<>();
        for (UUID target : targets) {
            var terminal = TerminalSessions.findTerminal(player, target);
            BaseStorage<?> storage = TerminalSessions.targetStorage(player, terminal, false);
            if (storage != null && storages.stream().noneMatch(existing -> existing.getId().equals(storage.getId()))) storages.add(storage);
        }
        return storages;
    }

    /** Desired counts are final main-inventory totals, not an already-subtracted deficit. */
    @RemoteCallable(validator = TerminalRecipeAccessValidator.class)
    public static TerminalRestock terminalRestock(
        UUID playerId, int menuId,
        @CallableParam(clazz = StorageServerStub.class, field = "TERMINAL_IDS_STREAM_CODEC") List<UUID> targets,
        @CallableParam(clazz = StorageServerStub.class, field = "ITEM_STACK_LIST_STREAM_CODEC") List<ItemStack> desired
    ) {
        ServerPlayer player = getServerPlayer(playerId);
        if (player.containerMenu.containerId != menuId || desired.size() > MAX_TERMINAL_ITEMS) return TerminalRestock.EMPTY;
        List<BaseStorage<?>> storages = terminalRecipeStorages(player, targets);
        if (storages.isEmpty()) return TerminalRestock.EMPTY;
        List<ItemStack> before = new ArrayList<>();
        List<ItemStack> withdrawn = new ArrayList<>();
        for (ItemStack need : mergeTerminalCounts(player, desired, false)) {
            int have = terminalInventoryCount(player, need);
            if (have > 0) before.add(need.copyWithCount(have));
            int required = Math.max(0, need.getCount() - have);
            if (required == 0) continue;
            int filled = fillTerminalContainers(player, storages, need.copyWithCount(1), required);
            if (filled > 0) withdrawn.add(need.copyWithCount(filled));
            required -= filled;
            StorageView view = new StorageView(storages);
            for (int slot = 0; slot < view.size() && required > 0; slot++) {
                ItemResource resource = view.resource(slot);
                if (resource.isEmpty() || view.amount(slot) <= 0
                    || !sameTerminalItem(player, need, resource.toStack())) continue;
                try (Transaction transaction = Transaction.openRoot()) {
                    var inventory = PlayerInventoryWrapper.of(player).getMainSlots();
                    int fit;
                    try (Transaction simulation = Transaction.open(transaction)) {
                        fit = inventory.insert(resource, required, simulation);
                    }
                    int taken = view.extractByResource(resource, fit, transaction);
                    if (taken == 0 || inventory.insert(resource, taken, transaction) != taken) continue;
                    transaction.commit();
                    withdrawn.add(resource.toStack(taken));
                    required -= taken;
                }
            }
        }
        if (!withdrawn.isEmpty()) {
            player.getInventory().setChanged();
            player.containerMenu.broadcastChanges();
        }
        return new TerminalRestock(mergeTerminalCounts(player, withdrawn, true), List.copyOf(before));
    }

    private static boolean sameTerminalItem(ServerPlayer player, ItemStack first, ItemStack second) {
        return !first.isEmpty() && !second.isEmpty()
            && ItemResourceHelper.matchesNetworkStack(first.copyWithCount(1), second.copyWithCount(1), player.registryAccess());
    }

    private static List<ItemStack> mergeTerminalCounts(ServerPlayer player, List<ItemStack> stacks, boolean add) {
        List<ItemStack> result = new ArrayList<>();
        for (ItemStack stack : stacks) {
            if (stack.isEmpty()) continue;
            ItemStack existing = result.stream().filter(item -> sameTerminalItem(player, item, stack)).findFirst().orElse(null);
            if (existing == null) result.add(stack.copy());
            else existing.setCount(add ? (int) Math.min(Integer.MAX_VALUE, (long) existing.getCount() + stack.getCount())
                : Math.max(existing.getCount(), stack.getCount()));
        }
        return List.copyOf(result);
    }

    private static int terminalInventoryCount(ServerPlayer player, ItemStack wanted) {
        long count = 0;
        for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (sameTerminalItem(player, wanted, stack)) count += stack.getCount();
        }
        return (int) Math.min(Integer.MAX_VALUE, count);
    }

    private static int fillTerminalContainers(ServerPlayer player, List<BaseStorage<?>> storages, ItemStack wanted, int limit) {
        FluidStack fluid = FluidUtil.getFirstStackContained(wanted);
        if (fluid.isEmpty()) return 0;
        ItemStack empty = emptyContainerOf(wanted);
        if (empty.isEmpty()) return 0;
        var inventory = PlayerInventoryWrapper.of(player).getMainSlots();
        var view = new StorageView(storages);
        int produced = 0;
        while (produced < limit) {
            try (Transaction transaction = Transaction.openRoot()) {
                var single = new ItemStacksResourceHandler(1);
                single.set(0, ItemResource.of(empty), 1);
                var handler = ItemAccess.forHandlerIndexStrict(single, 0).getCapability(Capabilities.Fluid.ITEM);
                if (handler == null || handler.insert(FluidResource.of(fluid), fluid.getAmount(), transaction) != fluid.getAmount()
                    || !sameTerminalItem(player, wanted, single.getResource(0).toStack())) break;
                ItemResource container = ItemResource.of(empty);
                if (inventory.extract(container, 1, transaction) == 0 && view.extractByResource(container, 1, transaction) == 0) break;
                if (inventory.insert(single.getResource(0), 1, transaction) != 1) break;
                int remaining = fluid.getAmount();
                for (BaseStorage<?> storage : storages) {
                    remaining -= StoragePortManager.drain(storage.getId(), fluid, remaining, transaction);
                    if (remaining == 0) break;
                }
                if (remaining != 0) break;
                transaction.commit();
                produced++;
            }
        }
        return produced;
    }

    /** Return only the supplied surplus above the inventory count observed before restocking. */
    @RemoteCallable(validator = TerminalRecipeAccessValidator.class)
    public static boolean terminalReturnExcess(
        UUID playerId,
        @CallableParam(clazz = StorageServerStub.class, field = "TERMINAL_IDS_STREAM_CODEC") List<UUID> targets,
        TerminalRestock restock
    ) {
        ServerPlayer player = getServerPlayer(playerId);
        if (restock.withdrawn().size() > MAX_TERMINAL_ITEMS || restock.inventoryBefore().size() > MAX_TERMINAL_ITEMS) return false;
        List<BaseStorage<?>> storages = terminalRecipeStorages(player, targets);
        if (storages.isEmpty()) return false;
        boolean changed = false;
        var inventory = PlayerInventoryWrapper.of(player);
        int selected = player.getInventory().getSelectedSlot();
        for (ItemStack supplied : mergeTerminalCounts(player, restock.withdrawn(), true)) {
            int before = restock.inventoryBefore().stream().filter(item -> sameTerminalItem(player, supplied, item))
                .mapToInt(ItemStack::getCount).max().orElse(0);
            int remaining = Math.min(supplied.getCount(), Math.max(0, terminalInventoryCount(player, supplied) - before));
            for (int pass = Inventory.INVENTORY_SIZE; pass >= 0 && remaining > 0; pass--) {
                int slot = pass == 0 ? selected : pass - 1;
                if (pass != 0 && slot == selected) continue;
                ItemStack actual = player.getInventory().getItem(slot);
                if (!sameTerminalItem(player, supplied, actual)) continue;
                ItemResource resource = ItemResource.of(actual);
                try (Transaction transaction = Transaction.openRoot()) {
                    int inserted = insertBalanceResource(storages, resource, Math.min(remaining, actual.getCount()), transaction);
                    if (inserted == 0 || inventory.extract(slot, resource, inserted, transaction) != inserted) continue;
                    transaction.commit();
                    remaining -= inserted;
                    changed = true;
                }
            }
        }
        if (changed) {
            player.getInventory().setChanged();
            player.containerMenu.broadcastChanges();
        }
        return changed;
    }

    private static boolean ownsTerminalTargets(ServerPlayer player, List<UUID> targets) {
        return !targets.isEmpty() && targets.size() <= MAX_TERMINAL_TARGETS
            && targets.stream().allMatch(target -> target != null && !TerminalSessions.findTerminal(player, target).isEmpty());
    }

    public static final class TerminalRecipeAccessValidator implements IRemoteCallableValidator {
        @Override
        public boolean validate(IPayloadContext context, Method method, Object[] args) {
            if (!(context.player() instanceof ServerPlayer player) || args.length < 2 || !(args[0] instanceof UUID playerId)
                || !playerId.equals(player.getUUID())) return false;
            int targetIndex = 1;
            if (args[1] instanceof Integer menuId) {
                if (menuId != player.containerMenu.containerId || args.length != 4) return false;
                targetIndex = 2;
            }
            if (!(args[targetIndex] instanceof List<?> targets) || targets.isEmpty() || targets.size() > MAX_TERMINAL_TARGETS) return false;
            for (Object target : targets) {
                if (!(target instanceof UUID id) || TerminalSessions.findTerminal(player, id).isEmpty()) return false;
            }
            return true;
        }
    }

    @RemoteCallable(validator = CreativeTerminalAccessValidator.class)
    public static InteractionResult creativeTerminalTransfer(
        UUID playerId, UUID targetId, int menuSlot, boolean extract,
        @CallableParam(clazz = ItemStack.class, field = "OPTIONAL_STREAM_CODEC") ItemStack expected,
        @CallableParam(clazz = ItemStack.class, field = "OPTIONAL_STREAM_CODEC") ItemStack terminalStack
    ) {
        ServerPlayer player = getServerPlayer(playerId);
        ItemStack carried = terminalStack.copy();
        if (!validCreativeTerminal(player, targetId, menuSlot, terminalStack)) return new InteractionResult(carried, false);
        Slot slot = player.inventoryMenu.getSlot(menuSlot);
        if (!slot.allowModification(player) || extract != expected.isEmpty()
            || !ItemResourceHelper.matchesNetworkStack(slot.getItem(), expected, player.registryAccess())) {
            return new InteractionResult(carried, false);
        }
        BaseStorage<?> storage = TerminalSessions.targetStorage(player, terminalStack, false);
        var inventory = PlayerInventoryWrapper.of(player);
        int inventorySlot = slot.getContainerSlot();
        boolean changed = false;
        try (Transaction transaction = Transaction.openRoot()) {
            if (extract) {
                ItemStack result = storage == null ? ItemStack.EMPTY : extractTerminalItem(player, storage, 64, slot, transaction);
                changed = !result.isEmpty();
                if (!changed) {
                    if (!slot.mayPlace(carried) || carried.getCount() > slot.getMaxStackSize(carried)) {
                        return new InteractionResult(carried, false);
                    }
                    result = carried;
                }
                if (inventory.insert(inventorySlot, ItemResource.of(result), result.getCount(), transaction) != result.getCount()) {
                    return new InteractionResult(carried, false);
                }
                if (!changed) carried = ItemStack.EMPTY;
            } else if (storage != null) {
                ItemStack actual = slot.getItem();
                ItemResource resource = ItemResource.of(actual);
                int inserted = new StorageView(List.of(storage)).insert(resource, actual.getCount(), transaction);
                if (inventory.extract(inventorySlot, resource, inserted, transaction) != inserted) {
                    return new InteractionResult(carried, false);
                }
                changed = inserted > 0;
            }
            transaction.commit();
        }
        player.getInventory().setChanged();
        player.inventoryMenu.broadcastChanges();
        return new InteractionResult(carried, changed);
    }

    private static boolean validCreativeTerminal(ServerPlayer player, UUID targetId, int menuSlot, ItemStack terminalStack) {
        return player.isCreative() && player.containerMenu == player.inventoryMenu
            && menuSlot >= 0 && menuSlot < player.inventoryMenu.slots.size()
            && player.inventoryMenu.getSlot(menuSlot).container == player.getInventory()
            && player.inventoryMenu.getSlot(menuSlot).isActive() && terminalStack.getCount() == 1
            && terminalStack.getItem() instanceof TerminalItem terminal && targetId.equals(terminal.targetId(player, terminalStack));
    }

    public static final class CreativeTerminalAccessValidator implements IRemoteCallableValidator {
        @Override
        public boolean validate(IPayloadContext context, Method method, Object[] args) {
            return context.player() instanceof ServerPlayer player && args.length == 6
                && args[0] instanceof UUID playerId && playerId.equals(player.getUUID()) && args[1] instanceof UUID targetId
                && args[2] instanceof Integer menuSlot && args[3] instanceof Boolean && args[4] instanceof ItemStack
                && args[5] instanceof ItemStack terminalStack && validCreativeTerminal(player, targetId, menuSlot, terminalStack);
        }
    }

    private record SortOptions(SortMode sort, OrderMode order) {
    }

    private record OrderEntry(int index, long amount, Identifier id, String name) {
    }

    private static final class StorageView {
        private final List<BaseStorage<?>> storages;
        private final List<BaseStorage<?>> destinations;
        private @Nullable List<Entry> entries;

        private StorageView(List<BaseStorage<?>> storages) {
            this(storages, storages);
        }

        private StorageView(List<BaseStorage<?>> storages, List<BaseStorage<?>> destinations) {
            this.storages = storages;
            this.destinations = destinations;
        }

        private List<Entry> entries() {
            if (this.entries != null) {
                return this.entries;
            }
            List<Entry> entries = new ArrayList<>();
            Map<ItemResource, Entry> merged = new HashMap<>();
            for (int storageIndex = 0; storageIndex < this.storages.size(); storageIndex++) {
                UnlimitedItemStacksResourceHandler items = this.storages.get(storageIndex).getAvailableItems();
                for (int slot = 0; slot < items.size(); slot++) {
                    if (items.getAmountAsLong(slot) <= 0) {
                        continue;
                    }
                    ItemResource resource = items.getResource(slot);
                    Entry entry = merged.get(resource);
                    if (entry == null) {
                        entry = new Entry(resource, 0);
                        merged.put(resource, entry);
                        entries.add(entry);
                    }
                    entry.amount += items.getAmountAsLong(slot);
                }
            }
            this.entries = entries;
            return entries;
        }

        BaseStorage<?> primary() {
            return this.storages.getLast();
        }

        boolean craftingAvailable() {
            if (this.primary() instanceof CrateStorage) {
                return this.storages.stream().anyMatch(BaseStorage::isCraftingUnlocked);
            }
            return this.primary().isCraftingUnlocked();
        }

        boolean unlockCrafting() {
            if (this.craftingAvailable()) {
                return true;
            }
            return this.primary() instanceof CrateStorage
                ? this.primary().unlockCrafting(this.storages.reversed()) : this.primary().unlockCrafting();
        }

        int size() {
            return this.entries().size();
        }

        long amount(int index) {
            return this.entries().get(index).amount;
        }

        ItemResource resource(int index) {
            return this.entries().get(index).resource;
        }

        double fullness() {
            return this.primary().getItems().getFullness();
        }

        Capacity capacity() {
            UnlimitedItemStacksResourceHandler items = this.primary().getItems();
            int space = 0;
            int spaceSize = Integer.MAX_VALUE;
            if (items instanceof SpaceSizeItemStacksResourceHandler spaceHandler) {
                space = spaceHandler.getSpace();
                spaceSize = spaceHandler.getSpaceSize();
            } else if (items instanceof TypeLimitItemStacksResourceHandler typeHandler) {
                spaceSize = typeHandler.getSpaceSize();
            }
            return new Capacity(space, spaceSize, items.getTypeCount(), items.getTypeLimit());
        }

        int insert(ItemStack stack, int amount) {
            if (stack.isEmpty() || amount <= 0) return 0;
            try (Transaction transaction = Transaction.openRoot()) {
                int inserted = this.insert(ItemResource.of(stack), amount, transaction);
                transaction.commit();
                return inserted;
            }
        }

        int insert(ItemResource resource, int amount, Transaction tx) {
            int inserted = 0;
            for (int i = 0; i < this.destinations.size() - 1; i++) {
                UnlimitedItemStacksResourceHandler items = this.destinations.get(i).getAvailableItems();
                if (!canStore(this.destinations.get(i), resource) || !StorageView.contains(items, resource)) {
                    continue;
                }
                inserted += items.insert(resource, amount - inserted, tx);
                if (inserted == amount) return inserted;
            }
            UnlimitedItemStacksResourceHandler primaryItems = this.primary().getAvailableItems();
            if (canStore(this.primary(), resource)) inserted += primaryItems.insert(resource, amount - inserted, tx);
            if (inserted == amount) return inserted;
            for (int i = 0; i < this.destinations.size() - 1; i++) {
                if (canStore(this.destinations.get(i), resource)) {
                    inserted += this.destinations.get(i).getAvailableItems().insert(resource, amount - inserted, tx);
                }
                if (inserted == amount) return inserted;
            }
            return inserted;
        }

        private static boolean canStore(BaseStorage<?> storage, ItemResource resource) {
            if (!(storage instanceof HyperdimensionStorage || storage instanceof ShulkerContainerStorage)) return true;
            return !(resource.getItem() instanceof ICannotFitInStationItem);
        }

        private static boolean contains(UnlimitedItemStacksResourceHandler items, ItemResource resource) {
            for (int i = 0; i < items.size(); i++) {
                if (items.getAmountAsLong(i) > 0 && items.getResource(i).equals(resource)) return true;
            }
            return false;
        }

        int extractByResource(ItemResource resource, int amount, Transaction transaction) {
            int extracted = 0;
            for (BaseStorage<?> storage : this.storages) {
                extracted += storage.getItems().extract(resource, amount - extracted, transaction);
                if (extracted == amount) {
                    return extracted;
                }
            }
            for (BaseStorage<?> storage : this.storages) {
                extracted += storage.getAvailableItems().extract(resource, amount - extracted, transaction);
                if (extracted == amount) {
                    break;
                }
            }
            return extracted;
        }

        int extract(int index, ItemResource resource, int amount, Transaction tx) {
            if (amount <= 0) return 0;
            Entry entry = this.entries().get(index);
            if (!entry.resource.equals(resource)) return 0;
            int extracted = this.extractByResource(resource, amount, tx);
            entry.updateSnapshots(tx);
            entry.amount = Math.max(0, entry.amount - extracted);
            return extracted;
        }

        private static final class Entry extends SnapshotJournal<Long> {
            final ItemResource resource;
            long amount;

            Entry(ItemResource resource, long amount) {
                this.resource = resource;
                this.amount = amount;
            }

            @Override
            protected Long createSnapshot() {
                return this.amount;
            }

            @Override
            protected void revertToSnapshot(Long snapshot) {
                this.amount = snapshot;
            }
        }
    }
}
