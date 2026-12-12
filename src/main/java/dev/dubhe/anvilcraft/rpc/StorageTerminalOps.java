package dev.dubhe.anvilcraft.rpc;

import dev.dubhe.anvilcraft.api.StoragePortManager;
import dev.dubhe.anvilcraft.api.TerminalSessions;
import dev.dubhe.anvilcraft.api.itemhandler.unlimited.UnlimitedItemStacksResourceHandler;
import dev.dubhe.anvilcraft.item.TerminalItem;
import dev.dubhe.anvilcraft.rpc.StorageFluidOps.FilledBucket;
import dev.dubhe.anvilcraft.rpc.StorageQueryService.SortOptions;
import dev.dubhe.anvilcraft.rpc.StorageQueryService.TerminalContentsSnapshot;
import dev.dubhe.anvilcraft.rpc.StorageServerStub.FluidEntry;
import dev.dubhe.anvilcraft.rpc.StorageServerStub.InteractionResult;
import dev.dubhe.anvilcraft.rpc.StorageServerStub.TerminalContentsPage;
import dev.dubhe.anvilcraft.rpc.StorageServerStub.TerminalRestock;
import dev.dubhe.anvilcraft.rpc.StorageServerStub.TerminalSnapshot;
import dev.dubhe.anvilcraft.saved.setting.PlayerSetting;
import dev.dubhe.anvilcraft.saved.setting.PlayerSettings;
import dev.dubhe.anvilcraft.saved.setting.StorageSetting;
import dev.dubhe.anvilcraft.saved.storage.BaseStorage;
import dev.dubhe.anvilcraft.util.ItemResourceHelper;
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.fluid.FluidUtil;
import net.neoforged.neoforge.transfer.item.CarriedSlotWrapper;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;
import net.neoforged.neoforge.transfer.item.PlayerInventoryWrapper;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/** 处理多仓储终端的远程交互、补货与建造材料访问。 */
final class StorageTerminalOps {
    private StorageTerminalOps() {
    }

    static IntList terminalReorder(UUID playerId, long sourcePos, String search) {
        var registries = StorageQueryService.getAndClear();
        StorageView view = StorageQueryService.getView(registries, playerId, sourcePos);
        PlayerSetting setting = PlayerSettings.getSetting(registries, playerId);
        StorageSetting storage = setting.storage();
        return StorageQueryService.createOrder(view, new SortOptions(storage.getSort(), storage.getOrder()),
            search.strip().toLowerCase(Locale.ROOT), setting.listed());
    }

    static InteractionResult terminalTake(
        UUID playerId, long sourcePos, int slot, int button,
        ItemStack clientCarried
    ) {
        ServerPlayer player = StorageQueryService.getServerPlayer(playerId);
        StorageView view = StorageQueryService.getView(StorageQueryService.getAndClear(), playerId, sourcePos);
        ItemStack carried = player.containerMenu.getCarried();
        boolean blocked = player.hasInfiniteMaterials() ? !clientCarried.isEmpty() : !carried.isEmpty();
        if (blocked || button < 0 || button > 1 || slot < 0 || slot >= view.size()) {
            return new InteractionResult(carried, false);
        }
        ItemResource resource = view.resource(slot);
        int amount = button == 0 ? resource.toStack().getMaxStackSize() : 1;
        try (Transaction transaction = Transaction.openRoot()) {
            int taken = view.extractByResource(resource, amount, transaction);
            if (taken == 0) {
                return new InteractionResult(carried, false);
            }
            var cursor = CarriedSlotWrapper.of(player.containerMenu);
            if (!carried.isEmpty()) {
                cursor.extract(ItemResource.of(carried), carried.getCount(), transaction);
            }
            if (cursor.insert(resource, taken, transaction) != taken) {
                return new InteractionResult(carried, false);
            }
            transaction.commit();
        }
        player.getInventory().setChanged();
        player.containerMenu.broadcastChanges();
        return new InteractionResult(player.containerMenu.getCarried(), true);
    }

    static InteractionResult terminalTakeToInventory(UUID playerId, long sourcePos, int slot, int button) {
        ServerPlayer player = StorageQueryService.getServerPlayer(playerId);
        StorageView view = StorageQueryService.getView(StorageQueryService.getAndClear(), playerId, sourcePos);
        ItemStack carried = player.containerMenu.getCarried();
        if (button < 0 || button > 1 || slot < 0 || slot >= view.size()) {
            return new InteractionResult(carried, false);
        }
        ItemResource resource = view.resource(slot);
        int amount = button == 0 ? resource.toStack().getMaxStackSize() : 1;
        var inventory = PlayerInventoryWrapper.of(player).getMainSlots();
        try (Transaction transaction = Transaction.openRoot()) {
            int fit;
            try (Transaction simulation = Transaction.open(transaction)) {
                fit = inventory.insert(resource, amount, simulation);
            }
            if (fit == 0) {
                return new InteractionResult(carried, false);
            }
            int taken = view.extractByResource(resource, fit, transaction);
            if (taken == 0 || inventory.insert(resource, taken, transaction) != taken) {
                return new InteractionResult(carried, false);
            }
            transaction.commit();
        }
        player.getInventory().setChanged();
        player.containerMenu.broadcastChanges();
        return new InteractionResult(carried, true);
    }

    static InteractionResult terminalTakeFluid(
        UUID playerId, long sourcePos,
        FluidStack fluid,
        boolean intoInventory,
        ItemStack clientCarried
    ) {
        ServerPlayer player = StorageQueryService.getServerPlayer(playerId);
        StorageView view = StorageQueryService.getView(StorageQueryService.getAndClear(), playerId, sourcePos);
        AbstractContainerMenu menu = player.containerMenu;
        boolean blocked = player.hasInfiniteMaterials() ? !clientCarried.isEmpty() : !menu.getCarried().isEmpty();
        if (blocked) {
            return new InteractionResult(menu.getCarried(), false);
        }
        if (player.hasInfiniteMaterials()) {
            menu.setCarried(ItemStack.EMPTY);
        }
        FilledBucket filled = StorageFluidOps.fillBucketFromStorage(player, view, fluid, intoInventory, menu);
        if (filled.stack().isEmpty()) {
            return new InteractionResult(menu.getCarried(), false, 0, filled.notice());
        }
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

    static InteractionResult terminalInsert(
        UUID playerId, long sourcePos,
        ItemStack clientCarried
    ) {
        ServerPlayer player = StorageQueryService.getServerPlayer(playerId);
        StorageView view = StorageQueryService.getView(StorageQueryService.getAndClear(), playerId, sourcePos);
        ItemStack carried = (player.hasInfiniteMaterials() ? clientCarried : player.containerMenu.getCarried()).copy();
        if (carried.isEmpty()) {
            return new InteractionResult(carried, false);
        }
        int poured = StorageFluidOps.pourIntoFluidPort(player, view, carried, carried.getCount());
        int inserted = poured == 0 ? view.insert(carried, carried.getCount()) : 0;
        if (poured == 0 && inserted == 0) {
            return new InteractionResult(carried, false);
        }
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
                if (((TerminalItem) stack.getItem()).kind() != kind) {
                    continue;
                }
                BaseStorage<?> storage = TerminalSessions.targetStorage(player, stack, false);
                if (storage != null && storages.stream().noneMatch(existing -> existing.getId().equals(storage.getId()))) {
                    storages.add(storage);
                }
            }
        }
        return storages;
    }

    static void depositExcess(ServerPlayer player) {
        if (player.hasInfiniteMaterials()) {
            return;
        }
        List<BaseStorage<?>> storages = boundStorages(player);
        if (storages.isEmpty()) {
            return;
        }
        Map<ItemResource, Long> totals = new LinkedHashMap<>();
        for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (!stack.isEmpty()) {
                totals.merge(ItemResource.of(stack), (long) stack.getCount(), Long::sum);
            }
        }
        boolean changed = false;
        var inventory = PlayerInventoryWrapper.of(player);
        int selected = player.getInventory().getSelectedSlot();
        for (var entry : totals.entrySet()) {
            ItemResource resource = entry.getKey();
            int excess = (int) Math.min(Integer.MAX_VALUE, entry.getValue() - resource.toStack().getMaxStackSize());
            if (excess <= 0) {
                continue;
            }
            try (Transaction transaction = Transaction.openRoot()) {
                int remaining = insertBalanceResource(storages, resource, excess, transaction);
                if (remaining == 0) {
                    continue;
                }
                for (int slot = Inventory.INVENTORY_SIZE - 1; slot >= 0 && remaining > 0; slot--) {
                    if (slot != selected) {
                        remaining -= inventory.extract(slot, resource, remaining, transaction);
                    }
                }
                if (remaining > 0) {
                    remaining -= inventory.extract(selected, resource, remaining, transaction);
                }
                if (remaining != 0) {
                    continue;
                }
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
            if (!StorageView.canStore(storage, resource) || !StorageView.contains(storage.getAvailableItems(), resource)) {
                continue;
            }
            inserted += storage.getAvailableItems().insert(resource, amount - inserted, transaction);
            if (inserted == amount) {
                return inserted;
            }
        }
        for (BaseStorage<?> storage : storages) {
            if (!StorageView.canStore(storage, resource)) {
                continue;
            }
            inserted += storage.getAvailableItems().insert(resource, amount - inserted, transaction);
            if (inserted == amount) {
                return inserted;
            }
        }
        return inserted;
    }

    static void restockHand(ServerPlayer player, ItemStack usedUpItem, int inventorySlot) {
        if (usedUpItem.isEmpty() || player.hasInfiniteMaterials() || !player.containerMenu.getCarried().isEmpty()
            || inventorySlot < 0 || inventorySlot >= Inventory.INVENTORY_SIZE && inventorySlot != 40
            || !player.getInventory().getItem(inventorySlot).isEmpty()) {
            return;
        }
        ItemResource resource = ItemResource.of(usedUpItem);
        int needed = usedUpItem.getMaxStackSize();
        try (Transaction transaction = Transaction.openRoot()) {
            List<BaseStorage<?>> storages = boundStorages(player).stream()
                .filter(storage -> StorageView.canStore(storage, resource)).toList();
            int taken = new StorageView(storages).extractByResource(resource, needed, transaction);
            if (taken == 0 || PlayerInventoryWrapper.of(player).insert(inventorySlot, resource, taken, transaction) != taken) {
                return;
            }
            transaction.commit();
        }
        player.getInventory().setChanged();
        player.containerMenu.broadcastChanges();
    }

    static boolean withdrawForPickItem(ServerPlayer player, ItemStack wanted) {
        if (wanted.isEmpty() || player.hasInfiniteMaterials() || player.isSpectator()) {
            return false;
        }
        ItemResource resource = ItemResource.of(wanted.copyWithCount(1));
        try (Transaction transaction = Transaction.openRoot()) {
            var inventory = PlayerInventoryWrapper.of(player).getMainSlots();
            int fit;
            try (Transaction simulation = Transaction.open(transaction)) {
                fit = inventory.insert(resource, wanted.getMaxStackSize(), simulation);
            }
            if (fit <= 0) {
                return false;
            }
            int taken = new StorageView(boundStorages(player)).extractByResource(resource, fit, transaction);
            if (taken == 0 || inventory.insert(resource, taken, transaction) != taken) {
                return false;
            }
            transaction.commit();
        }
        player.getInventory().setChanged();
        player.containerMenu.broadcastChanges();
        return true;
    }

    static List<UnlimitedItemStacksResourceHandler> buildingMaterialSources(ServerPlayer player) {
        List<UnlimitedItemStacksResourceHandler> result = new ArrayList<>();
        for (BaseStorage<?> storage : buildingStorages(player)) {
            result.add(storage.getAvailableItems());
        }
        return result;
    }

    static List<UUID> buildingFluidSources(ServerPlayer player) {
        List<UUID> result = new ArrayList<>();
        for (BaseStorage<?> storage : buildingStorages(player)) {
            result.add(storage.getId());
        }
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

    static int insertIntoTerminal(ServerPlayer player, UUID targetId, ItemStack stack, int amount) {
        ItemStack terminal = TerminalSessions.findTerminal(player, targetId);
        if (terminal.isEmpty() || stack.isEmpty() || amount <= 0) {
            return 0;
        }
        BaseStorage<?> storage = TerminalSessions.targetStorage(player, terminal, false);
        if (storage == null) {
            return 0;
        }
        return new StorageView(List.of(storage)).insert(stack, Math.min(amount, stack.getCount()));
    }

    static ItemStack extractFromTerminal(ServerPlayer player, UUID targetId, int amount, Slot targetSlot) {
        ItemStack terminal = TerminalSessions.findTerminal(player, targetId);
        if (terminal.isEmpty() || amount <= 0 || !targetSlot.isActive() || !targetSlot.allowModification(player)) {
            return ItemStack.EMPTY;
        }
        BaseStorage<?> storage = TerminalSessions.targetStorage(player, terminal, false);
        if (storage == null) {
            return ItemStack.EMPTY;
        }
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
        for (int index : StorageQueryService.createOrder(view, options, "", setting.listed())) {
            if (index < 0 || index >= view.size()) {
                continue;
            }
            ItemResource resource = view.resource(index);
            ItemStack stack = resource.toStack();
            if (!slot.mayPlace(stack)) {
                continue;
            }
            int limit = Math.min(amount, Math.min(stack.getMaxStackSize(), slot.getMaxStackSize(stack)));
            int extracted = view.extractByResource(resource, limit, transaction);
            if (extracted > 0) {
                return resource.toStack(extracted);
            }
        }
        return ItemStack.EMPTY;
    }

    static final int MAX_TERMINAL_TARGETS = 64;
    private static final int MAX_TERMINAL_ITEMS = 512;
    private static final int MAX_TERMINAL_SCAN = 4096;
    private static long terminalSnapshotSequence;

    static TerminalSnapshot terminalSnapshot(
        UUID playerId, List<UUID> targets
    ) {
        ServerPlayer player = StorageQueryService.getServerPlayer(playerId);
        Map<ItemResource, Long> counts = new LinkedHashMap<>();
        Map<FluidResource, FluidEntry> fluids = new LinkedHashMap<>();
        boolean complete = true;
        for (BaseStorage<?> storage : terminalRecipeStorages(player, targets)) {
            var items = storage.getAvailableItems();
            if (items.size() > MAX_TERMINAL_SCAN) {
                complete = false;
            }
            for (int slot = 0; slot < Math.min(items.size(), MAX_TERMINAL_SCAN); slot++) {
                ItemResource resource = items.getResource(slot);
                long amount = items.getAmountAsLong(slot);
                if (resource.isEmpty() || amount <= 0) {
                    continue;
                }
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

    static TerminalContentsPage terminalContentsPage(
        UUID playerId, List<UUID> targets,
        int offset
    ) {
        if (targets.size() != 1) {
            throw new IllegalArgumentException("A terminal contents page requires one target");
        }
        ServerPlayer player = StorageQueryService.getServerPlayer(playerId);
        List<BaseStorage<?>> storages = terminalRecipeStorages(player, targets);
        if (storages.isEmpty()) {
            return new TerminalContentsPage(targets.getFirst(), -1, 0, List.of(), List.of(), true);
        }
        BaseStorage<?> storage = storages.getFirst();
        StorageQueryService stub = StorageQueryService.get(playerId, storage.getId());
        if (offset < 0) {
            return new TerminalContentsPage(storage.getId(), stub.version(), 0, List.of(), List.of(), true);
        }
        if (offset == 0) {
            List<ItemStack> items = new ArrayList<>();
            var handler = storage.getAvailableItems();
            for (int slot = 0; slot < handler.size(); slot++) {
                long count = handler.getAmountAsLong(slot);
                if (count <= 0) {
                    continue;
                }
                ItemResource resource = handler.getResource(slot);
                if (!resource.isEmpty()) {
                    items.add(resource.toStack((int) Math.min(Integer.MAX_VALUE, count)));
                }
            }
            stub.terminalContents = new TerminalContentsSnapshot(++terminalSnapshotSequence, System.nanoTime() + 30000000000L,
                List.copyOf(items), List.copyOf(StoragePortManager.collect(storage.getId())));
        }
        @Nullable TerminalContentsSnapshot snapshot = stub.terminalContents;
        if (snapshot == null || System.nanoTime() > snapshot.expiresAt()) {
            stub.terminalContents = null;
            throw new IllegalStateException("Terminal contents snapshot expired");
        }
        int start = Math.min(offset, snapshot.items().size());
        int end = (int) Math.min(snapshot.items().size(), (long) start + StorageServerStub.CONTENTS_PAGE_SIZE);
        boolean last = end == snapshot.items().size();
        if (last) {
            stub.terminalContents = null;
        }
        return new TerminalContentsPage(storage.getId(), snapshot.version(), end, List.copyOf(snapshot.items().subList(start, end)),
            offset == 0 ? snapshot.fluids() : List.of(), last);
    }

    private static List<BaseStorage<?>> terminalRecipeStorages(ServerPlayer player, List<UUID> targets) {
        if (!ownsTerminalTargets(player, targets)) {
            return List.of();
        }
        List<BaseStorage<?>> storages = new ArrayList<>();
        for (UUID target : targets) {
            var terminal = TerminalSessions.findTerminal(player, target);
            BaseStorage<?> storage = TerminalSessions.targetStorage(player, terminal, false);
            if (storage != null && storages.stream().noneMatch(existing -> existing.getId().equals(storage.getId()))) {
                storages.add(storage);
            }
        }
        return storages;
    }

    static TerminalRestock terminalRestock(
        UUID playerId, int menuId,
        List<UUID> targets,
        List<ItemStack> desired
    ) {
        ServerPlayer player = StorageQueryService.getServerPlayer(playerId);
        if (player.containerMenu.containerId != menuId || desired.size() > MAX_TERMINAL_ITEMS) {
            return TerminalRestock.EMPTY;
        }
        List<BaseStorage<?>> storages = terminalRecipeStorages(player, targets);
        if (storages.isEmpty()) {
            return TerminalRestock.EMPTY;
        }
        List<ItemStack> before = new ArrayList<>();
        List<ItemStack> withdrawn = new ArrayList<>();
        for (ItemStack need : mergeTerminalCounts(player, desired, false)) {
            int have = terminalInventoryCount(player, need);
            if (have > 0) {
                before.add(need.copyWithCount(have));
            }
            int required = Math.max(0, need.getCount() - have);
            if (required == 0) {
                continue;
            }
            int filled = fillTerminalContainers(player, storages, need.copyWithCount(1), required);
            if (filled > 0) {
                withdrawn.add(need.copyWithCount(filled));
            }
            required -= filled;
            StorageView view = new StorageView(storages);
            for (int slot = 0; slot < view.size() && required > 0; slot++) {
                ItemResource resource = view.resource(slot);
                if (resource.isEmpty() || view.amount(slot) <= 0
                    || !sameTerminalItem(player, need, resource.toStack())) {
                    continue;
                }
                try (Transaction transaction = Transaction.openRoot()) {
                    var inventory = PlayerInventoryWrapper.of(player).getMainSlots();
                    int fit;
                    try (Transaction simulation = Transaction.open(transaction)) {
                        fit = inventory.insert(resource, required, simulation);
                    }
                    int taken = view.extractByResource(resource, fit, transaction);
                    if (taken == 0 || inventory.insert(resource, taken, transaction) != taken) {
                        continue;
                    }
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
            if (stack.isEmpty()) {
                continue;
            }
            @Nullable ItemStack existing = result.stream().filter(item -> sameTerminalItem(player, item, stack)).findFirst().orElse(null);
            if (existing == null) {
                result.add(stack.copy());
            } else {
                existing.setCount(add ? (int) Math.min(Integer.MAX_VALUE, (long) existing.getCount() + stack.getCount())
                    : Math.max(existing.getCount(), stack.getCount()));
            }
        }
        return List.copyOf(result);
    }

    private static int terminalInventoryCount(ServerPlayer player, ItemStack wanted) {
        long count = 0;
        for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (sameTerminalItem(player, wanted, stack)) {
                count += stack.getCount();
            }
        }
        return (int) Math.min(Integer.MAX_VALUE, count);
    }

    private static int fillTerminalContainers(ServerPlayer player, List<BaseStorage<?>> storages, ItemStack wanted, int limit) {
        FluidStack fluid = FluidUtil.getFirstStackContained(wanted);
        if (fluid.isEmpty()) {
            return 0;
        }
        ItemStack empty = StorageFluidOps.emptyContainerOf(wanted);
        if (empty.isEmpty()) {
            return 0;
        }
        var inventory = PlayerInventoryWrapper.of(player).getMainSlots();
        var view = new StorageView(storages);
        int produced = 0;
        while (produced < limit) {
            try (Transaction transaction = Transaction.openRoot()) {
                var single = new ItemStacksResourceHandler(1);
                single.set(0, ItemResource.of(empty), 1);
                var handler = ItemAccess.forHandlerIndexStrict(single, 0).getCapability(Capabilities.Fluid.ITEM);
                if (handler == null || handler.insert(FluidResource.of(fluid), fluid.getAmount(), transaction) != fluid.getAmount()
                    || !sameTerminalItem(player, wanted, single.getResource(0).toStack())) {
                    break;
                }
                ItemResource container = ItemResource.of(empty);
                if (inventory.extract(container, 1, transaction) == 0 && view.extractByResource(container, 1, transaction) == 0) {
                    break;
                }
                if (inventory.insert(single.getResource(0), 1, transaction) != 1) {
                    break;
                }
                int remaining = fluid.getAmount();
                for (BaseStorage<?> storage : storages) {
                    remaining -= StoragePortManager.drain(storage.getId(), fluid, remaining, transaction);
                    if (remaining == 0) {
                        break;
                    }
                }
                if (remaining != 0) {
                    break;
                }
                transaction.commit();
                produced++;
            }
        }
        return produced;
    }

    static boolean terminalReturnExcess(
        UUID playerId,
        List<UUID> targets,
        TerminalRestock restock
    ) {
        ServerPlayer player = StorageQueryService.getServerPlayer(playerId);
        if (restock.withdrawn().size() > MAX_TERMINAL_ITEMS || restock.inventoryBefore().size() > MAX_TERMINAL_ITEMS) {
            return false;
        }
        List<BaseStorage<?>> storages = terminalRecipeStorages(player, targets);
        if (storages.isEmpty()) {
            return false;
        }
        boolean changed = false;
        var inventory = PlayerInventoryWrapper.of(player);
        int selected = player.getInventory().getSelectedSlot();
        for (ItemStack supplied : mergeTerminalCounts(player, restock.withdrawn(), true)) {
            int before = restock.inventoryBefore().stream().filter(item -> sameTerminalItem(player, supplied, item))
                .mapToInt(ItemStack::getCount).max().orElse(0);
            int remaining = Math.min(supplied.getCount(), Math.max(0, terminalInventoryCount(player, supplied) - before));
            for (int pass = Inventory.INVENTORY_SIZE; pass >= 0 && remaining > 0; pass--) {
                int slot = pass == 0 ? selected : pass - 1;
                if (pass != 0 && slot == selected) {
                    continue;
                }
                ItemStack actual = player.getInventory().getItem(slot);
                if (!sameTerminalItem(player, supplied, actual)) {
                    continue;
                }
                ItemResource resource = ItemResource.of(actual);
                try (Transaction transaction = Transaction.openRoot()) {
                    int inserted = insertBalanceResource(storages, resource, Math.min(remaining, actual.getCount()), transaction);
                    if (inserted == 0 || inventory.extract(slot, resource, inserted, transaction) != inserted) {
                        continue;
                    }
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

    static InteractionResult creativeTerminalTransfer(
        UUID playerId, UUID targetId, int menuSlot, boolean extract,
        ItemStack expected,
        ItemStack terminalStack
    ) {
        ServerPlayer player = StorageQueryService.getServerPlayer(playerId);
        ItemStack carried = terminalStack.copy();
        if (!validCreativeTerminal(player, targetId, menuSlot, terminalStack)) {
            return new InteractionResult(carried, false);
        }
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
                if (!changed) {
                    carried = ItemStack.EMPTY;
                }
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

    static boolean validCreativeTerminal(ServerPlayer player, UUID targetId, int menuSlot, ItemStack terminalStack) {
        return player.isCreative() && player.containerMenu == player.inventoryMenu
            && menuSlot >= 0 && menuSlot < player.inventoryMenu.slots.size()
            && player.inventoryMenu.getSlot(menuSlot).container == player.getInventory()
            && player.inventoryMenu.getSlot(menuSlot).isActive() && terminalStack.getCount() == 1
            && terminalStack.getItem() instanceof TerminalItem terminal && targetId.equals(terminal.targetId(player, terminalStack));
    }
}
