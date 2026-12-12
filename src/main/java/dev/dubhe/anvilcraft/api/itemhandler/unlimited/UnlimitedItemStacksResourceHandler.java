package dev.dubhe.anvilcraft.api.itemhandler.unlimited;

import com.mojang.serialization.MapCodec;
import dev.anvilcraft.lib.v2.codec.CodecUtil;
import dev.anvilcraft.lib.v2.storage.IndexedItemStorage;
import dev.anvilcraft.lib.v2.storage.StorageCapacity;
import dev.anvilcraft.lib.v2.util.UnlimitedItemStack;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemInstance;
import net.neoforged.neoforge.transfer.item.ItemResource;

import java.util.List;

/** 保留仓储保存和同步格式，容量、事务及数量索引由砧库维护。 */
public class UnlimitedItemStacksResourceHandler extends IndexedItemStorage {
    public static final MapCodec<UnlimitedItemStacksResourceHandler> CODEC = CodecUtil.mapCodec(
        UnlimitedItemStacksResourceHandler.STACKS_CODEC
            .fieldOf(UnlimitedItemStacksResourceHandler.STACKS_KEY)
            .forGetter(UnlimitedItemStacksResourceHandler::copyToList),
        UnlimitedItemStacksResourceHandler::new
    );
    public static final StreamCodec<RegistryFriendlyByteBuf, UnlimitedItemStacksResourceHandler> STREAM_CODEC =
        UnlimitedItemStacksResourceHandler.STACKS_STREAM_CODEC
            .map(UnlimitedItemStacksResourceHandler::new, UnlimitedItemStacksResourceHandler::copyToList);

    public UnlimitedItemStacksResourceHandler(int size) {
        super(size);
    }

    public UnlimitedItemStacksResourceHandler(NonNullList<UnlimitedItemStack> stacks) {
        super(StorageCapacity.fixedSlots(), stacks);
    }

    protected UnlimitedItemStacksResourceHandler(StorageCapacity capacity, List<UnlimitedItemStack> stacks) {
        super(capacity, stacks);
    }

    /** 在原有处理器内替换内容，保留自动化设备持有的引用。 */
    public void sync(UnlimitedItemStacksResourceHandler items) {
        NonNullList<UnlimitedItemStack> source = UnlimitedItemStacksResourceHandler.trim(items.copyToList());
        NonNullList<UnlimitedItemStack> synced = NonNullList.withSize(this.size(), UnlimitedItemStack.EMPTY);
        for (int index = 0; index < Math.min(source.size(), synced.size()); index++) {
            synced.set(index, source.get(index));
        }
        this.setStacks(synced);
    }

    public static int computeSpace(ItemResource resource, int count) {
        return StorageCapacity.computeSpace(resource, count);
    }

    public static int computeSpace(ItemInstance instance, int count) {
        return StorageCapacity.computeSpace(instance, count);
    }

    public static int computeCount(ItemResource resource, int space) {
        return StorageCapacity.computeCount(resource, space);
    }

    public static int computeCount(ItemInstance instance, int space) {
        return StorageCapacity.computeCount(instance, space);
    }
}
