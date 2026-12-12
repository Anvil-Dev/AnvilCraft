package dev.dubhe.anvilcraft.rpc;

import dev.dubhe.anvilcraft.api.item.ICannotFitInStationItem;
import dev.dubhe.anvilcraft.api.itemhandler.unlimited.SpaceSizeItemStacksResourceHandler;
import dev.dubhe.anvilcraft.api.itemhandler.unlimited.TypeLimitItemStacksResourceHandler;
import dev.dubhe.anvilcraft.api.itemhandler.unlimited.UnlimitedItemStacksResourceHandler;
import dev.dubhe.anvilcraft.rpc.StorageServerStub.Capacity;
import dev.dubhe.anvilcraft.saved.storage.BaseStorage;
import dev.dubhe.anvilcraft.saved.storage.CrateStorage;
import dev.dubhe.anvilcraft.saved.storage.HyperdimensionStorage;
import dev.dubhe.anvilcraft.saved.storage.ShulkerContainerStorage;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 在同一份物品清单上汇总多个仓储的存量、空位和可用容量。 */
final class StorageView {
    private final List<BaseStorage<?>> storages;
    private final List<BaseStorage<?>> destinations;
    private @Nullable List<Entry> entries;

    StorageView(List<BaseStorage<?>> storages) {
        this(storages, storages);
    }

    StorageView(List<BaseStorage<?>> storages, List<BaseStorage<?>> destinations) {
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
        if (stack.isEmpty() || amount <= 0) {
            return 0;
        }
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
            if (inserted == amount) {
                return inserted;
            }
        }
        UnlimitedItemStacksResourceHandler primaryItems = this.primary().getAvailableItems();
        if (canStore(this.primary(), resource)) {
            inserted += primaryItems.insert(resource, amount - inserted, tx);
        }
        if (inserted == amount) {
            return inserted;
        }
        for (int i = 0; i < this.destinations.size() - 1; i++) {
            if (canStore(this.destinations.get(i), resource)) {
                inserted += this.destinations.get(i).getAvailableItems().insert(resource, amount - inserted, tx);
            }
            if (inserted == amount) {
                return inserted;
            }
        }
        return inserted;
    }

    static boolean canStore(BaseStorage<?> storage, ItemResource resource) {
        if (!(storage instanceof HyperdimensionStorage || storage instanceof ShulkerContainerStorage)) {
            return true;
        }
        return !(resource.getItem() instanceof ICannotFitInStationItem);
    }

    static boolean contains(UnlimitedItemStacksResourceHandler items, ItemResource resource) {
        for (int i = 0; i < items.size(); i++) {
            if (items.getAmountAsLong(i) > 0 && items.getResource(i).equals(resource)) {
                return true;
            }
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
        if (amount <= 0) {
            return 0;
        }
        Entry entry = this.entries().get(index);
        if (!entry.resource.equals(resource)) {
            return 0;
        }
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
