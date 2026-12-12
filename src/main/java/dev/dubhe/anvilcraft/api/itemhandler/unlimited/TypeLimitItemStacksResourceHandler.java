package dev.dubhe.anvilcraft.api.itemhandler.unlimited;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import dev.anvilcraft.lib.v2.codec.CodecUtil;
import dev.anvilcraft.lib.v2.storage.StorageCapacity;
import dev.anvilcraft.lib.v2.util.UnlimitedItemStack;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemInstance;
import net.neoforged.neoforge.transfer.item.ItemResource;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;

/** 潜影容器按种类扩容。同步时保留本地已有的升级和超限旧存量。 */
public class TypeLimitItemStacksResourceHandler extends UnlimitedItemStacksResourceHandler {
    public static final MapCodec<TypeLimitItemStacksResourceHandler> CODEC = CodecUtil.mapCodec(
        UnlimitedItemStacksResourceHandler.STACKS_CODEC
            .fieldOf(UnlimitedItemStacksResourceHandler.STACKS_KEY)
            .forGetter(TypeLimitItemStacksResourceHandler::copyToList),
        Codec.INT
            .fieldOf(TypeLimitItemStacksResourceHandler.TYPE_LIMIT_KEY)
            .forGetter(TypeLimitItemStacksResourceHandler::getTypeLimit),
        Codec.INT
            .fieldOf(TypeLimitItemStacksResourceHandler.SPACE_SIZE_KEY)
            .forGetter(TypeLimitItemStacksResourceHandler::getSpaceSize),
        TypeLimitItemStacksResourceHandler::new
    );
    public static final StreamCodec<RegistryFriendlyByteBuf, TypeLimitItemStacksResourceHandler> STREAM_CODEC =
        StreamCodec.composite(
            UnlimitedItemStacksResourceHandler.STACKS_STREAM_CODEC,
            TypeLimitItemStacksResourceHandler::copyToList,
            ByteBufCodecs.VAR_INT,
            TypeLimitItemStacksResourceHandler::getTypeLimit,
            ByteBufCodecs.VAR_INT,
            TypeLimitItemStacksResourceHandler::getSpaceSize,
            TypeLimitItemStacksResourceHandler::new
        );

    public TypeLimitItemStacksResourceHandler(int spaceSize) {
        this(Integer.MAX_VALUE, spaceSize);
    }

    public TypeLimitItemStacksResourceHandler(int typeLimit, int spaceSize) {
        super(StorageCapacity.perType(typeLimit, spaceSize), List.of());
    }

    private TypeLimitItemStacksResourceHandler(NonNullList<UnlimitedItemStack> stacks, int typeLimit, int spaceSize) {
        super(StorageCapacity.perType(typeLimit, spaceSize), stacks);
    }

    public void addTypeLimit(IntUnaryOperator adder) {
        int next = adder.applyAsInt(this.getTypeLimit());
        if (next >= this.getTypeLimit()) {
            this.expand(StorageCapacity.perType(next, this.getSpaceSize()));
        }
    }

    public void retainIgnoringTypeLimit(List<UnlimitedItemStack> incoming) {
        var retained = new ArrayList<>(this.copyToList());
        retained.addAll(incoming);
        this.restore(this.limits(), retained);
        this.onContentsChanged(-1, UnlimitedItemStack.EMPTY);
    }

    public void addSpaceSize(IntUnaryOperator adder) {
        int next = adder.applyAsInt(this.getSpaceSize());
        if (next >= this.getSpaceSize()) {
            this.expand(StorageCapacity.perType(this.getTypeLimit(), next));
        }
    }

    @Override
    public void sync(UnlimitedItemStacksResourceHandler items) {
        StorageCapacity limits = this.limits();
        if (items instanceof TypeLimitItemStacksResourceHandler other) {
            limits = StorageCapacity.perType(
                Math.max(this.getTypeLimit(), other.getTypeLimit()),
                Math.max(this.getSpaceSize(), other.getSpaceSize())
            );
        }
        this.restore(limits, items.copyToList());
    }

    protected int computeEmptySize(ItemResource resource) {
        int index = this.findSlot(resource);
        int count = index < 0 ? 0 : this.getAmountAsInt(index);
        return StorageCapacity.computeCount(resource, this.getSpaceSize()) - count;
    }

    protected int computeEmptySize(ItemInstance instance) {
        return StorageCapacity.computeCount(instance, this.getSpaceSize());
    }

    protected int findNewSlot() {
        return this.getTypeCount() >= this.getTypeLimit() ? -1 : this.firstEmptySlot();
    }
}
