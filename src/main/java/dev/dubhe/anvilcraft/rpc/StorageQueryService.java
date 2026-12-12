package dev.dubhe.anvilcraft.rpc;

import com.google.common.collect.ArrayListMultimap;
import com.google.common.collect.Multimap;
import dev.anvilcraft.lib.v2.util.UnlimitedItemStack;
import dev.dubhe.anvilcraft.api.StorageComparatorManager;
import dev.dubhe.anvilcraft.api.StoragePortManager;
import dev.dubhe.anvilcraft.api.TerminalSessions;
import dev.dubhe.anvilcraft.api.itemhandler.unlimited.UnlimitedItemStacksResourceHandler;
import dev.dubhe.anvilcraft.block.container.storage.CrateBlock;
import dev.dubhe.anvilcraft.block.entity.storage.CrateBlockEntity;
import dev.dubhe.anvilcraft.block.entity.storage.ShulkerContainerBlockEntity;
import dev.dubhe.anvilcraft.block.entity.storage.StorageBlockEntity;
import dev.dubhe.anvilcraft.init.item.ModComponents;
import dev.dubhe.anvilcraft.item.property.component.StorageRef;
import dev.dubhe.anvilcraft.rpc.StorageServerStub.ContentsPage;
import dev.dubhe.anvilcraft.rpc.StorageServerStub.FluidEntry;
import dev.dubhe.anvilcraft.rpc.StorageServerStub.Metadata;
import dev.dubhe.anvilcraft.rpc.StorageServerStub.StackUpdate;
import dev.dubhe.anvilcraft.rpc.StorageServerStub.StorageUsage;
import dev.dubhe.anvilcraft.rpc.StorageServerStub.SyncResult;
import dev.dubhe.anvilcraft.saved.setting.PlayerSetting;
import dev.dubhe.anvilcraft.saved.setting.PlayerSettings;
import dev.dubhe.anvilcraft.saved.setting.StorageSetting;
import dev.dubhe.anvilcraft.saved.setting.mode.OrderMode;
import dev.dubhe.anvilcraft.saved.setting.mode.SortMode;
import dev.dubhe.anvilcraft.saved.storage.BaseStorage;
import dev.dubhe.anvilcraft.saved.storage.Storages;
import dev.dubhe.anvilcraft.saved.storage.category.store.CategoryEntry;
import dev.dubhe.anvilcraft.saved.storage.category.store.CategoryMode;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import net.neoforged.neoforge.transfer.item.ItemResource;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/** 按玩家和仓储标识维护查询会话、内容版本、排序及视图缓存。 */
final class StorageQueryService {
    private static final int MAX_PLAYER_STUBS = 5;
    static final int MAX_SYNC_SLOTS = 256;
    static final ThreadLocal<HolderLookup.@Nullable Provider> REGISTRIES = new ThreadLocal<>();

    private static final Multimap<UUID, StorageQueryService> STUBS = ArrayListMultimap.create();
    final StorageItemOps.UndoHistory undo = new StorageItemOps.UndoHistory();
    private final UUID storageId;
    private long version;
    private long orderVersion;
    private List<BaseStorage<?>> viewedStorages = List.of();
    private boolean localContents;
    private @Nullable StorageView view;
    private @Nullable StorageView craftingView;
    @Nullable TerminalContentsSnapshot terminalContents;
    private @Nullable ContentsPage craftingContents;
    private final Map<SortOptions, IntList> orders = new HashMap<>();

    long version() {
        return this.version;
    }

    static HolderLookup.Provider getAndClear() {
        HolderLookup.@Nullable Provider registries = REGISTRIES.get();
        REGISTRIES.remove();
        return Objects.requireNonNull(registries);
    }

    static Metadata load(UUID playerId, long sourcePos) {
        StorageView view = getView(getAndClear(), playerId, sourcePos, true);
        StorageQueryService stub = get(playerId, view.primary().getId());
        return new Metadata(
            stub.version, stub.orderVersion, view.fullness(), view.capacity(), view.craftingAvailable(), view.primary().getId()
        );
    }

    static void setOpen(UUID playerId, long sourcePos, boolean opened) {
        ServerPlayer player = getServerPlayer(playerId);
        BlockEntity blockEntity = player.level().getBlockEntity(BlockPos.of(sourcePos));
        if (blockEntity instanceof ShulkerContainerBlockEntity shulkerContainer) {
            shulkerContainer.setOpen(player, opened);
        }
    }

    static IntList reorder(UUID playerId, long sourcePos) {
        HolderLookup.Provider registries = getAndClear();
        StorageView view = getView(registries, playerId, sourcePos);
        StorageQueryService stub = get(playerId, view.primary().getId());
        PlayerSetting setting = PlayerSettings.getSetting(registries, playerId);
        IntList order = stub.getOrder(view, setting);
        return new IntArrayList(order);
    }

    static SyncResult sync(
        UUID playerId,
        long sourcePos,
        IntList slots
    ) {
        if (slots.size() > MAX_SYNC_SLOTS) {
            REGISTRIES.remove();
            throw new IllegalArgumentException("Cannot sync more than " + MAX_SYNC_SLOTS + " slots at once");
        }

        StorageView view = getView(getAndClear(), playerId, sourcePos);
        StorageQueryService stub = get(playerId, view.primary().getId());
        List<StackUpdate> updates = new ArrayList<>();
        IntOpenHashSet visited = new IntOpenHashSet(slots.size());
        for (int index : slots) {
            if (index < 0 || index >= StoragePortManager.FLUID_SLOT_BASE || !visited.add(index)) {
                continue;
            }
            updates.add(new StackUpdate(index, getStack(view, index), index < view.size() ? view.amount(index) : 0));
        }
        return new SyncResult(stub.version, view.fullness(), updates, StoragePortManager.collect(view.primary().getId()));
    }

    static ContentsPage craftingStorageContents(UUID playerId, long sourcePos, int offset) {
        StorageView view = getView(getAndClear(), playerId, sourcePos, true);
        UUID storageId = view.primary().getId();
        StorageQueryService stub = get(playerId, storageId);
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
        int end = (int) Math.min(snapshot.items().size(), (long) start + StorageServerStub.CONTENTS_PAGE_SIZE);
        boolean last = end == snapshot.items().size();
        if (last) {
            stub.craftingContents = null;
        }
        return new ContentsPage(storageId, snapshot.version(), List.copyOf(snapshot.items().subList(start, end)),
            offset == 0 ? snapshot.fluids() : List.of(), last);
    }

    static void onContentsChanged(UUID storageId) {
        StorageComparatorManager.notifyContentsChanged(storageId);
        for (StorageQueryService stub : STUBS.values()) {
            if (stub.storageId.equals(storageId)
                || stub.viewedStorages.stream().anyMatch(storage -> storage.getId().equals(storageId))) {
                stub.view = null;
                stub.version++;
                stub.orderVersion = stub.version;
                stub.orders.clear();
            }
        }
    }

    static void remove(UUID playerId) {
        STUBS.removeAll(playerId);
        StorageFluidOps.forget(playerId);
        StorageCraftingOps.forget(playerId);
        TerminalSessions.clear(playerId);
    }

    static void clear() {
        STUBS.clear();
        StorageFluidOps.reset();
        StorageCraftingOps.reset();
        TerminalSessions.clear();
    }

    static StorageUsage getStorageUsage(UUID ignoredPlayerId, UUID storageId) {
        return Storages.get().get(storageId).map(storage -> {
            UnlimitedItemStacksResourceHandler items = storage.getAvailableItems();
            List<ItemStack> representatives = new ArrayList<>();
            for (int index = 0; index < items.size() && representatives.size() < 9; index++) {
                if (items.getAmountAsLong(index) <= 0) {
                    continue;
                }
                ItemStack stack = items.getResource(index).toStack(1);
                if (representatives.stream().noneMatch(type -> ItemStack.isSameItemSameComponents(type, stack))) {
                    representatives.add(stack);
                }
            }
            int typeLimit = items.getTypeLimit();
            return new StorageUsage(items.getTypeCount(), typeLimit == Integer.MAX_VALUE ? 0 : typeLimit, representatives);
        }).orElse(new StorageUsage(0, 0, List.of()));
    }

    static boolean ownsStorageRef(ServerPlayer player, UUID storageId) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            if (hasStorageRef(player.getInventory().getItem(slot), storageId)) {
                return true;
            }
        }
        for (EquipmentSlot slot : List.of(EquipmentSlot.OFFHAND, EquipmentSlot.HEAD, EquipmentSlot.CHEST,
            EquipmentSlot.LEGS, EquipmentSlot.FEET)) {
            if (hasStorageRef(player.getItemBySlot(slot), storageId)) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasStorageRef(ItemStack stack, UUID storageId) {
        StorageRef ref = stack.get(ModComponents.STORAGE);
        return ref != null && ref.id().filter(storageId::equals).isPresent();
    }

    static StorageQueryService get(UUID playerId, UUID storageId) {
        Collection<StorageQueryService> stubs = STUBS.get(playerId);
        @Nullable StorageQueryService cached = null;
        Iterator<StorageQueryService> iterator = stubs.iterator();
        while (iterator.hasNext()) {
            StorageQueryService stub = iterator.next();
            if (stub.storageId.equals(storageId)) {
                cached = stub;
                iterator.remove();
                break;
            }
        }
        if (cached != null) {
            STUBS.put(playerId, cached);
            return cached;
        }
        if (stubs.size() >= MAX_PLAYER_STUBS) {
            iterator = stubs.iterator();
            iterator.next();
            iterator.remove();
        }
        StorageQueryService stub = new StorageQueryService(storageId);
        STUBS.put(playerId, stub);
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
            return createOrder(view, options, search, categories);
        }
        return this.orders.computeIfAbsent(options, _ -> createOrder(view, options, "", categories));
    }

    static IntList createOrder(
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
            if (!matchesFilters(resource.typeHolder(), unlimitedStack, id, name, search, categories)) {
                continue;
            }
            entries.add(new OrderEntry(index, amount, id, name));
        }

        StorageFluidOps.addFluidEntries(entries, view, search, requiresName, categories);
        Comparator<OrderEntry> comparator = getComparator(options);
        entries.sort(comparator);

        IntArrayList order = new IntArrayList(entries.size());
        for (OrderEntry entry : entries) {
            order.add(entry.index());
        }
        return order;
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
               && item.tags().anyMatch(tag -> matchesTag(tag.location(), search.substring(1)))
            || search.charAt(0) != '@' && search.charAt(0) != '#';
        if (!matchesSearch) {
            return false;
        }

        for (CategoryEntry entry : categories) {
            if (entry.getMode() == CategoryMode.UNLIMITED) {
                continue;
            }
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

    static Comparator<OrderEntry> getComparator(SortOptions options) {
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

    static ServerPlayer getServerPlayer(UUID playerId) {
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

    private StorageQueryService(UUID storageId) {
        this.storageId = storageId;
    }

    static StorageView getView(HolderLookup.Provider registries, UUID playerId, long sourcePos) {
        return getView(registries, playerId, sourcePos, false);
    }

    static StorageView getView(HolderLookup.Provider registries, UUID playerId, long sourcePos, boolean crafting) {
        ServerPlayer player = getServerPlayer(playerId);
        if (TerminalSessions.contains(playerId, sourcePos)) {
            return getView(playerId, List.of(TerminalSessions.storage(player, sourcePos)));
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
        if (storage instanceof CrateBlockEntity crate) {
            crate.refreshDispose();
        }
        String search = PlayerSettings.getSetting(registries, playerId).storage().getSearchContent().strip();
        if (!(storage instanceof CrateBlockEntity)) {
            return getView(playerId, List.of(primary));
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
    static StorageView getView(UUID playerId, List<BaseStorage<?>> storages) {
        return getView(playerId, storages, false, false);
    }

    static StorageView getView(UUID playerId, List<BaseStorage<?>> storages, boolean localContents, boolean crafting) {
        StorageQueryService stub = get(playerId, storages.getLast().getId());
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

    record TerminalContentsSnapshot(long version, long expiresAt, List<ItemStack> items, List<FluidEntry> fluids) {
    }

    record SortOptions(SortMode sort, OrderMode order) {
    }

    record OrderEntry(int index, long amount, Identifier id, String name) {
    }
}
