package dev.dubhe.anvilcraft.rpc;

import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.api.StoragePortManager;
import dev.dubhe.anvilcraft.rpc.StorageFluidOps.FluidOutcome;
import dev.dubhe.anvilcraft.rpc.StorageServerStub.DepositResult;
import dev.dubhe.anvilcraft.rpc.StorageServerStub.FluidNotice;
import dev.dubhe.anvilcraft.rpc.StorageServerStub.InteractionResult;
import dev.dubhe.anvilcraft.util.ItemResourceHelper;
import it.unimi.dsi.fastutil.ints.IntList;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.PlayerInventoryWrapper;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** 处理仓储物品操作、背包转移和分组撤销。 */
final class StorageItemOps {
    private StorageItemOps() {
    }

    static final int BULK_TAKE_STACKS = 8;

    static InteractionResult interact(
        UUID playerId, long sourcePos, int slot, int button, StorageInput action,
        FluidStack fluid
    ) {
        if (!action.isValid(button)) {
            StorageQueryService.REGISTRIES.remove();
            throw new IllegalArgumentException("Invalid storage interaction button: " + button);
        }

        StorageView view = StorageQueryService.getView(StorageQueryService.getAndClear(), playerId, sourcePos);
        ServerPlayer player = StorageQueryService.getServerPlayer(playerId);
        return applyInteraction(player, view, slot, button, action, fluid);
    }

    static InteractionResult takeStorageItem(
        UUID playerId, long sourcePos, int slot, int button, boolean quickMove,
        ItemStack expected
    ) {
        StorageView view = StorageQueryService.getView(StorageQueryService.getAndClear(), playerId, sourcePos);
        ServerPlayer player = StorageQueryService.getServerPlayer(playerId);
        if (button < 0 || button > 1 || expected.isEmpty() || !quickMove && !player.inventoryMenu.getCarried().isEmpty()) {
            return new InteractionResult(player.inventoryMenu.getCarried().copy(), false);
        }
        if (slot < 0 || slot >= view.size() || !matchesTakeItem(player, view, slot, expected)) {
            slot = -1;
            for (int index = 0; index < view.size(); index++) {
                if (!matchesTakeItem(player, view, index, expected)) {
                    continue;
                }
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
            changed = moveInventoryStackToStorage(player, view, slot, StorageFluidOps.shouldPourFluid(playerId, button));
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
            changed = throwStorageStack(player, view, slot, button);
        } else if (action == StorageInput.FLUID_BUCKET) {
            FluidOutcome outcome = StorageFluidOps.takeFluidBucket(player, view, fluid, button);
            changed = outcome.changed();
            notice = outcome.notice();
        } else if (action == StorageInput.QUICK_MOVE_FROM_STORAGE) {
            ItemStack shiftCarried = player.containerMenu.getCarried();
            if (slot >= StoragePortManager.FLUID_SLOT_BASE) {
                // 流体格只负责取出：手持容器时 Shift 一次灌到容器上限，满了则没有可取的空间
                FluidOutcome outcome;
                if (StorageFluidOps.isFluidTankItem(shiftCarried)) {
                    outcome = StorageFluidOps.hasFluidSpace(shiftCarried)
                        ? StorageFluidOps.fillTankFromStorage(player, view, shiftCarried, fluid, true)
                        : FluidOutcome.failed(FluidNotice.NONE);
                } else {
                    outcome = StorageFluidOps.takeFluidBucketIntoInventory(player, view, fluid);
                }
                changed = outcome.changed();
                notice = outcome.notice();
            } else if ((slot < 0 || slot >= view.size() || view.amount(slot) == 0)
                       && StorageFluidOps.hasFluid(shiftCarried)) {
                // 空白格上的 Shift 没有可取的物品：手持装有流体的容器时这一下是「倒完」
                changed = StorageFluidOps.pourTankIntoFluidPort(player, view, shiftCarried, true, true) > 0;
            } else {
                changed = moveStorageStackToInventory(player, view, slot);
            }
        } else if (action == StorageInput.QUICK_MOVE_STACKS_FROM_STORAGE) {
            if (slot >= StoragePortManager.FLUID_SLOT_BASE) {
                FluidOutcome outcome = StorageFluidOps.takeFluidBucketsIntoInventory(player, view, fluid);
                changed = outcome.changed();
                notice = outcome.notice();
            } else {
                changed = moveStorageStacksToInventory(player, view, slot);
            }
        } else if (!carried.isEmpty()) {
            int amount = button == 0 ? carried.getCount() : 1;
            int poured = StorageFluidOps.shouldPourFluid(playerId, button)
                ? StorageFluidOps.pourIntoFluidPort(player, view, carried, amount) : 0;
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

    static void returnCarriedToInventory(UUID playerId, long sourcePos) {
        ServerPlayer player = StorageQueryService.getServerPlayer(playerId);
        ItemStack carried = player.inventoryMenu.getCarried();
        if (carried.isEmpty()) {
            return;
        }
        player.inventoryMenu.setCarried(ItemStack.EMPTY);
        if (!player.getInventory().add(carried)) {
            player.drop(carried, false, Prediction.SERVER_ONLY);
        }
        player.inventoryMenu.broadcastChanges();
    }

    static DepositResult deposit(UUID playerId, long sourcePos, boolean all, boolean pour) {
        StorageView view = StorageQueryService.getView(StorageQueryService.getAndClear(), playerId, sourcePos);
        ServerPlayer player = StorageQueryService.getServerPlayer(playerId);
        StorageQueryService stub = StorageQueryService.get(playerId, view.primary().getId());
        Map<ItemResource, Integer> moved = new HashMap<>();
        boolean changed = false;
        for (int slot = Inventory.SELECTION_SIZE; slot < Inventory.INVENTORY_SIZE; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }
            if (pour && StorageFluidOps.pourIntoFluidPort(player, view, stack, stack.getCount()) > 0) {
                if (stack.isEmpty()) {
                    player.getInventory().setItem(slot, ItemStack.EMPTY);
                }
                changed = true;
                continue;
            }
            if (!all && !matchesStorageItem(view, stack)) {
                continue;
            }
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
            stub.undo.record(moved);
            player.getInventory().setChanged();
            player.inventoryMenu.broadcastChanges();
        }
        return new DepositResult(changed);
    }

    static boolean quickMoveToStorage(
        UUID playerId, long sourcePos,
        IntList slots
    ) {
        if (slots.isEmpty() || slots.size() > StorageQueryService.MAX_SYNC_SLOTS) {
            StorageQueryService.REGISTRIES.remove();
            throw new IllegalArgumentException("Invalid quick move slots");
        }
        StorageView view = StorageQueryService.getView(StorageQueryService.getAndClear(), playerId, sourcePos);
        ServerPlayer player = StorageQueryService.getServerPlayer(playerId);
        StorageQueryService stub = StorageQueryService.get(playerId, view.primary().getId());
        Map<ItemResource, Integer> moved = new HashMap<>();
        IntOpenHashSet visited = new IntOpenHashSet(slots.size());
        boolean changed = false;
        for (int slot : slots) {
            if (slot < 0 || slot >= Inventory.INVENTORY_SIZE || !visited.add(slot)) {
                continue;
            }
            changed |= moveInventoryStackToStorage(player, view, slot, StorageFluidOps.shouldPourFluid(playerId, 0), moved) > 0;
        }
        if (changed) {
            stub.undo.record(moved);
            player.getInventory().setChanged();
            player.inventoryMenu.broadcastChanges();
        }
        return changed;
    }

    static boolean quickMoveFromStorage(
        UUID playerId, long sourcePos,
        IntList slots
    ) {
        if (slots.isEmpty() || slots.size() > StorageQueryService.MAX_SYNC_SLOTS) {
            StorageQueryService.REGISTRIES.remove();
            throw new IllegalArgumentException("Invalid quick move slots");
        }
        StorageView view = StorageQueryService.getView(StorageQueryService.getAndClear(), playerId, sourcePos);
        ServerPlayer player = StorageQueryService.getServerPlayer(playerId);
        IntOpenHashSet visited = new IntOpenHashSet(slots.size());
        boolean changed = false;
        for (int slot : slots) {
            if (slot < 0 || !visited.add(slot)) {
                continue;
            }
            changed |= moveStorageStackToInventory(player, view, slot);
        }
        if (changed) {
            player.getInventory().setChanged();
            player.inventoryMenu.broadcastChanges();
        }
        return changed;
    }

    static boolean moveSameToStorage(UUID playerId, long sourcePos, int slot, boolean pour) {
        StorageView view = StorageQueryService.getView(StorageQueryService.getAndClear(), playerId, sourcePos);
        ServerPlayer player = StorageQueryService.getServerPlayer(playerId);
        if (slot < 0 || slot >= Inventory.INVENTORY_SIZE) {
            return false;
        }
        ItemResource sample = ItemResource.of(player.getInventory().getItem(slot));
        if (sample.isEmpty()) {
            return false;
        }
        StorageQueryService stub = StorageQueryService.get(playerId, view.primary().getId());
        Map<ItemResource, Integer> moved = new HashMap<>();
        boolean changed = false;
        for (int index = 0; index < Inventory.INVENTORY_SIZE; index++) {
            ItemStack stack = player.getInventory().getItem(index);
            if (stack.isEmpty() || !ItemResource.of(stack).equals(sample)) {
                continue;
            }
            changed |= moveInventoryStackToStorage(player, view, index, pour, moved) > 0;
        }
        if (changed) {
            stub.undo.record(moved);
            player.getInventory().setChanged();
            player.inventoryMenu.broadcastChanges();
        }
        return changed;
    }

    static DepositResult undo(UUID playerId, long sourcePos) {
        StorageView view = StorageQueryService.getView(StorageQueryService.getAndClear(), playerId, sourcePos);
        ServerPlayer player = StorageQueryService.getServerPlayer(playerId);
        var record = StorageQueryService.get(playerId, view.primary().getId()).undo.records.pollFirst();
        if (record == null) {
            return new DepositResult(false);
        }
        var inventory = PlayerInventoryWrapper.of(player);
        boolean changed = false;
        for (var entry : record.entrySet()) {
            ItemResource resource = entry.getKey();
            int limit = Math.min(entry.getValue(), getInventorySpace(player.getInventory(), resource.toStack()));
            if (limit <= 0) {
                continue;
            }
            try (Transaction transaction = Transaction.openRoot()) {
                int fit;
                try (Transaction simulation = Transaction.open(transaction)) {
                    fit = inventory.insert(resource, limit, simulation);
                }
                if (fit <= 0) {
                    continue;
                }
                int extracted = view.extractByResource(resource, fit, transaction);
                if (extracted <= 0 || inventory.insert(resource, extracted, transaction) != extracted) {
                    continue;
                }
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

    static void beginUndoGroup(UUID playerId, long sourcePos) {
        StorageView view = StorageQueryService.getView(StorageQueryService.getAndClear(), playerId, sourcePos);
        StorageQueryService stub = StorageQueryService.get(playerId, view.primary().getId());
        stub.undo.begin();
    }

    static void endUndoGroup(UUID playerId, long sourcePos) {
        StorageView view = StorageQueryService.getView(StorageQueryService.getAndClear(), playerId, sourcePos);
        StorageQueryService.get(playerId, view.primary().getId()).undo.end();
    }

    /** 同一次拖动中的多次移动共用一条撤销记录。 */
    static final class UndoHistory {
        private final Deque<Map<ItemResource, Integer>> records = new ArrayDeque<>();
        private final Map<ItemResource, Integer> group = new HashMap<>();
        private boolean grouping;

        private void begin() {
            this.group.clear();
            this.grouping = true;
        }

        private void end() {
            if (this.grouping) {
                this.grouping = false;
                this.record(this.group);
                this.group.clear();
            }
        }

        private void record(Map<ItemResource, Integer> moved) {
            if (moved.isEmpty()) {
                return;
            }
            if (this.grouping) {
                moved.forEach((resource, amount) -> this.group.merge(resource, amount, Integer::sum));
                return;
            }
            this.records.addFirst(new HashMap<>(moved));
            while (this.records.size() > AnvilCraft.CONFIG.machines.storageUndoDepth) {
                this.records.removeLast();
            }
        }
    }

    static DepositResult take(UUID playerId, long sourcePos) {
        StorageView view = StorageQueryService.getView(StorageQueryService.getAndClear(), playerId, sourcePos);
        ServerPlayer player = StorageQueryService.getServerPlayer(playerId);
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
        return moveInventoryStackToStorage(player, view, slot, pour, null) > 0;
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
                      ? StorageFluidOps.pourIntoFluidPort(player, view, stack, stack.getCount(), true, false)
                      : 0;
        if (poured > 0) {
            if (stack.isEmpty()) {
                inventory.setItem(slot, ItemStack.EMPTY);
            }
            return poured;
        }
        try (Transaction transaction = Transaction.openRoot()) {
            int inserted = view.insert(ItemResource.of(stack), stack.getCount(), transaction);
            if (inserted <= 0) {
                return 0;
            }
            transaction.commit();
            if (moved != null) {
                moved.merge(ItemResource.of(stack), inserted, Integer::sum);
            }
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
            getInventorySpace(player.getInventory(), stack)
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
        for (int stack = 0; stack < BULK_TAKE_STACKS; stack++) {
            if (!moveStorageStackToInventory(player, view, slot)) {
                break;
            }
            changed = true;
        }
        return changed;
    }

    static int getInventorySpace(Inventory inventory, ItemStack stack) {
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
}
