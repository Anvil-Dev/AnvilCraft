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

import java.util.List;
import java.util.function.IntUnaryOperator;

/** 板条箱使用共享空间，保留旧存档和网络包的字段顺序。 */
public class SpaceSizeItemStacksResourceHandler extends UnlimitedItemStacksResourceHandler {
    public static final MapCodec<SpaceSizeItemStacksResourceHandler> CODEC = CodecUtil.mapCodec(
        UnlimitedItemStacksResourceHandler.STACKS_CODEC
            .fieldOf(UnlimitedItemStacksResourceHandler.STACKS_KEY)
            .forGetter(SpaceSizeItemStacksResourceHandler::copyToList),
        Codec.INT
            .fieldOf(SpaceSizeItemStacksResourceHandler.SPACE_SIZE_KEY)
            .forGetter(SpaceSizeItemStacksResourceHandler::getSpaceSize),
        SpaceSizeItemStacksResourceHandler::new
    );
    public static final StreamCodec<RegistryFriendlyByteBuf, SpaceSizeItemStacksResourceHandler> STREAM_CODEC =
        StreamCodec.composite(
            UnlimitedItemStacksResourceHandler.STACKS_STREAM_CODEC,
            SpaceSizeItemStacksResourceHandler::copyToList,
            ByteBufCodecs.VAR_INT,
            SpaceSizeItemStacksResourceHandler::getSpaceSize,
            SpaceSizeItemStacksResourceHandler::new
        );

    public SpaceSizeItemStacksResourceHandler(int spaceSize) {
        super(StorageCapacity.shared(spaceSize), List.of());
    }

    public SpaceSizeItemStacksResourceHandler(int spaceSize, NonNullList<UnlimitedItemStack> stacks) {
        super(StorageCapacity.shared(spaceSize), stacks);
    }

    public SpaceSizeItemStacksResourceHandler(NonNullList<UnlimitedItemStack> stacks, int spaceSize) {
        this(spaceSize, stacks);
    }

    public void addSpaceSize(IntUnaryOperator adder) {
        int next = adder.applyAsInt(this.getSpaceSize());
        if (next >= this.getSpaceSize()) {
            this.expand(StorageCapacity.shared(next));
        }
    }

    @Override
    public void sync(UnlimitedItemStacksResourceHandler items) {
        if (items instanceof SpaceSizeItemStacksResourceHandler shared) {
            this.restore(shared.limits(), shared.copyToList());
        } else {
            super.sync(items);
        }
    }
}
