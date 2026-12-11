package dev.dubhe.anvilcraft.saved.storage;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.anvilcraft.lib.v2.util.UnlimitedItemStack;
import dev.anvilcraft.lib.v2.util.Util;
import dev.dubhe.anvilcraft.api.event.StorageUnlockCraftingEvent;
import dev.dubhe.anvilcraft.api.event.StorageUnlockCraftingEvent.SourceSlot;
import dev.dubhe.anvilcraft.api.itemhandler.unlimited.LinkedStorageItemHandler;
import dev.dubhe.anvilcraft.api.itemhandler.unlimited.UnlimitedItemStacksResourceHandler;
import dev.dubhe.anvilcraft.init.item.ModItemTags;
import dev.dubhe.anvilcraft.rpc.StorageServerStub;
import it.unimi.dsi.fastutil.ints.IntObjectBiConsumer;
import lombok.Getter;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

@Getter
public abstract class BaseStorage<T extends UnlimitedItemStacksResourceHandler> {
    public static final MapCodec<BaseStorage<?>> CODEC = StorageType.CODEC
        .dispatchMap(StorageType::find, StorageType::codec);
    public static final StreamCodec<RegistryFriendlyByteBuf, BaseStorage<?>> STREAM_CODEC = StorageType.STREAM_CODEC
        .<RegistryFriendlyByteBuf>cast()
        .dispatch(StorageType::find, StorageType::streamCodec);
    private final UUID id;
    private final T items = this.constructItemHandler(this::onContentsChanged);
    private @Nullable UnlimitedItemStacksResourceHandler availableItems;
    private CraftingStorage crafting = CraftingStorage.EMPTY;
    private @Nullable List<ItemStack> recipeBases;

    protected BaseStorage(UUID id) {
        this.id = id;
    }

    /** 提供包含已连接端口库存的访问接口，原始物品仍由各自容器保存。 */
    public UnlimitedItemStacksResourceHandler getAvailableItems() {
        if (!(this instanceof ShulkerContainerStorage || this instanceof HyperdimensionStorage)) {
            return this.items;
        }
        if (this.availableItems == null) {
            this.availableItems = new LinkedStorageItemHandler(this.id, this.items);
        }
        return this.availableItems;
    }

    public void setCrafting(CraftingStorage crafting) {
        this.crafting = crafting;
        Storages.get().setDirty();
    }

    public void copyCraftingFrom(BaseStorage<?> source) {
        this.setRecipeBases(source.recipeBases);
        this.setCrafting(source.crafting);
    }

    public boolean isCraftingUnlocked() {
        return this.recipeBases != null;
    }

    public void setRecipeBases(@Nullable List<ItemStack> bases) {
        this.recipeBases = bases == null ? null : bases.stream().map(ItemStack::copy).toList();
        Storages.get().setDirty();
    }

    public void setCraftingUnlocked(boolean unlocked) {
        if (!unlocked) {
            this.setRecipeBases(null);
        } else if (!this.isCraftingUnlocked()) {
            this.setRecipeBases(BaseStorage.legacyRecipeBases());
        }
    }

    private static List<ItemStack> legacyRecipeBases() {
        return List.of(new ItemStack(Items.CRAFTING_TABLE), new ItemStack(Items.STONECUTTER));
    }

    private Optional<List<ItemStack>> recipeBasesForCodec() {
        return Optional.ofNullable(this.recipeBases);
    }

    public boolean unlockCrafting() {
        return this.unlockCrafting(List.of(this));
    }

    /** 从参与合成的存储中扣除工作台和切石机，将安装记录保存在当前存储。 */
    public boolean unlockCrafting(List<BaseStorage<?>> sources) {
        if (this.isCraftingUnlocked()) {
            return true;
        }
        SourceSlot workbench = null;
        SourceSlot stonecutter = null;
        for (BaseStorage<?> source : sources) {
            var available = source.getAvailableItems();
            for (int slot = 0; slot < available.size(); slot++) {
                var stack = available.getResource(slot);
                if (stack.isEmpty() || available.getAmountAsLong(slot) <= 0) {
                    continue;
                }
                if (workbench == null && stack.is(Tags.BlockItems.PLAYER_WORKSTATIONS_CRAFTING_TABLES.item())) {
                    workbench = new SourceSlot(source, slot);
                } else if (stonecutter == null && stack.is(ModItemTags.PLAYER_WORKSTATIONS_STONECUTTERS)) {
                    stonecutter = new SourceSlot(source, slot);
                }
                if (workbench != null && stonecutter != null) {
                    break;
                }
            }
            if (workbench != null && stonecutter != null) {
                break;
            }
        }
        if (workbench == null || stonecutter == null) {
            return false;
        }
        StorageUnlockCraftingEvent event = new StorageUnlockCraftingEvent(this);
        event.addRecipeBaseSlot(workbench.storage(), workbench.slot());
        event.addRecipeBaseSlot(stonecutter.storage(), stonecutter.slot());
        if (NeoForge.EVENT_BUS.post(event).isCanceled()) {
            return false;
        }
        List<ItemStack> bases = new ArrayList<>();
        try (Transaction transaction = Transaction.openRoot()) {
            for (SourceSlot source : event.getSources()) {
                var available = source.storage().getAvailableItems();
                int slot = source.slot();
                if (!sources.contains(source.storage()) || slot < 0 || slot >= available.size()) {
                    return false;
                }
                ItemResource resource = available.getResource(slot);
                if (resource.isEmpty() || available.extract(slot, resource, 1, transaction) != 1) {
                    return false;
                }
                bases.add(resource.toStack());
            }
            transaction.commit();
        }
        this.setRecipeBases(bases);
        return true;
    }

    protected static <S extends BaseStorage<?>> MapCodec<S> withCrafting(MapCodec<S> body) {
        return RecordCodecBuilder.mapCodec(instance -> instance.group(
            body.forGetter(Function.identity()),
            CraftingStorage.CODEC.codec().optionalFieldOf("crafting", CraftingStorage.EMPTY).forGetter(BaseStorage::getCrafting),
            Codec.BOOL.optionalFieldOf("crafting_unlocked", false).forGetter(BaseStorage::isCraftingUnlocked),
            ItemStack.CODEC.listOf().optionalFieldOf("recipe_bases").forGetter(BaseStorage::recipeBasesForCodec)
        ).apply(instance, BaseStorage::restoreCrafting));
    }

    protected static <S extends BaseStorage<?>> StreamCodec<RegistryFriendlyByteBuf, S> withCrafting(
        StreamCodec<RegistryFriendlyByteBuf, S> body
    ) {
        return StreamCodec.composite(
            body, Function.identity(),
            CraftingStorage.STREAM_CODEC, BaseStorage::getCrafting,
            ByteBufCodecs.BOOL, BaseStorage::isCraftingUnlocked,
            ByteBufCodecs.optional(ItemStack.STREAM_CODEC.apply(ByteBufCodecs.list())), BaseStorage::recipeBasesForCodec,
            BaseStorage::restoreCrafting
        );
    }

    private static <S extends BaseStorage<?>> S restoreCrafting(
        S storage, CraftingStorage crafting, boolean unlocked, Optional<List<ItemStack>> bases
    ) {
        BaseStorage<?> base = storage;
        base.crafting = crafting;
        base.recipeBases = bases.map(value -> value.stream().map(ItemStack::copy).toList())
            .orElseGet(() -> unlocked ? BaseStorage.legacyRecipeBases() : null);
        return storage;
    }

    protected abstract T constructItemHandler(
        IntObjectBiConsumer<UnlimitedItemStack> onContentsChanged
    );

    protected void onContentsChanged(int index, UnlimitedItemStack original) {
        StorageServerStub.onContentsChanged(this.id);
        Storages.get().setDirty();
    }

    protected <S extends BaseStorage<?>> S sync(T items) {
        this.items.sync(items);
        return Util.cast(this);
    }
}
