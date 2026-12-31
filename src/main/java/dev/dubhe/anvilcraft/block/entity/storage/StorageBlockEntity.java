package dev.dubhe.anvilcraft.block.entity.storage;

import dev.dubhe.anvilcraft.api.StorageComparatorManager;
import dev.dubhe.anvilcraft.api.StoragePortManager;
import dev.dubhe.anvilcraft.api.TerminalSourceManager;
import dev.dubhe.anvilcraft.api.itemhandler.unlimited.SpaceSizeItemStacksResourceHandler;
import dev.dubhe.anvilcraft.api.itemhandler.unlimited.UnlimitedItemStacksResourceHandler;
import dev.dubhe.anvilcraft.block.multipart.AbstractMultiPartBlock;
import dev.dubhe.anvilcraft.init.item.ModComponents;
import dev.dubhe.anvilcraft.item.property.component.StorageRef;
import dev.dubhe.anvilcraft.saved.storage.BaseStorage;
import dev.dubhe.anvilcraft.saved.storage.IStorageType;
import dev.dubhe.anvilcraft.saved.storage.Storages;
import lombok.Getter;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class StorageBlockEntity extends BlockEntity {
    private final Holder<IStorageType<?>> storageType;
    @Getter
    private @Nullable UUID id;

    public StorageBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, Holder<IStorageType<?>> storageType) {
        super(type, pos, state);
        this.storageType = storageType;
    }

    public void setId(UUID id) {
        if (id.equals(this.id)) {
            return;
        }
        this.updateStorageId(id);
        this.setChanged();
        if (this.level != null) {
            BlockState state = this.getBlockState();
            this.level.sendBlockUpdated(this.getBlockPos(), state, state, Block.UPDATE_ALL);
        }
    }

    public void clearId() {
        this.updateStorageId(null);
        this.setChanged();
    }

    private void updateStorageId(@Nullable UUID id) {
        final UUID previousId = this.id;
        TerminalSourceManager.unregisterIfApplicable(this);
        StorageComparatorManager.unregisterIfApplicable(this);
        this.id = id;
        if (id != null) {
            TerminalSourceManager.registerIfApplicable(this);
            StorageComparatorManager.registerIfApplicable(this);
        }
        if (!Objects.equals(previousId, id)) {
            this.invalidateStorageCapabilities();
            this.invalidateItemPorts(id);
        }
        this.invalidateItemPorts(previousId);
    }

    public Holder<IStorageType<?>> getStorageTypeHolder() {
        return this.storageType;
    }

    public IStorageType<?> getStorageType() {
        return this.storageType.value();
    }

    private void invalidateItemPorts(@Nullable UUID storageId) {
        if (storageId != null && this.level != null && !this.level.isClientSide) {
            StoragePortManager.invalidateItemPorts(storageId);
        }
    }

    private void invalidateStorageCapabilities() {
        if (!(this.level instanceof ServerLevel level)) {
            return;
        }
        BlockState state = this.getBlockState();
        if (state.getBlock() instanceof AbstractMultiPartBlock<?> block) {
            this.invalidatePartCapabilities(level, state, block);
        } else {
            this.invalidateCapabilities();
        }
    }

    private <P extends Enum<P>> void invalidatePartCapabilities(ServerLevel level, BlockState state, AbstractMultiPartBlock<P> block) {
        // 外部设备在所连接的部件坐标缓存库存，即使该部件自身没有方块实体。
        for (P part : block.getParts()) {
            level.invalidateCapabilities(this.getBlockPos().offset(block.offsetFrom(state, part)));
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        if (this.id != null) {
            tag.putUUID("storage_id", this.id);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        if (tag.hasUUID("storage_id")) {
            this.updateStorageId(tag.getUUID("storage_id"));
        }
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (this.id == null && this.level instanceof ServerLevel) {
            this.setId(UUID.randomUUID());
            return;
        }
        this.invalidateStorageCapabilities();
        TerminalSourceManager.registerIfApplicable(this);
        StorageComparatorManager.registerIfApplicable(this);
        this.invalidateItemPorts(this.id);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        if (this.id != null) {
            tag.putUUID("storage_id", this.id);
        }
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        this.invalidateStorageCapabilities();
        TerminalSourceManager.unregisterIfApplicable(this);
        StorageComparatorManager.unregisterIfApplicable(this);
        this.invalidateItemPorts(this.id);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        this.invalidateStorageCapabilities();
        TerminalSourceManager.unregisterIfApplicable(this);
        StorageComparatorManager.unregisterIfApplicable(this);
        this.invalidateItemPorts(this.id);
    }

    @Override
    protected void applyImplicitComponents(BlockEntity.DataComponentInput componentInput) {
        super.applyImplicitComponents(componentInput);
        StorageRef ref = componentInput.get(ModComponents.STORAGE);
        // noinspection deprecation
        if (ref == null || !ref.type().is(this.storageType)) {
            return;
        }
        if (this.id == null || ref.id().isPresent()) {
            this.setId(ref.id().orElseGet(UUID::randomUUID));
        }
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);
        builder.set(ModComponents.STORAGE, new StorageRef(this.storageType, this.id));
    }

    @Override
    @SuppressWarnings("deprecation")
    public void removeComponentsFromTag(CompoundTag tag) {
        super.removeComponentsFromTag(tag);
        tag.remove("storage_id");
    }

    /**
     * 计算比较器输出信号强度：按存储容量占用率换算为 0-15。
     *
     * <p>板条箱与大型板条箱的处理器都是 {@link SpaceSizeItemStacksResourceHandler}，
     * 信号与界面容量条一致（空箱 0、满箱 15）。</p>
     */
    public int getComparatorSignal() {
        if (this.level == null || this.level.isClientSide() || this.id == null) {
            return 0;
        }
        BaseStorage<?> storage = Storages.get().get(this.id).orElse(null);
        if (storage == null) {
            return 0;
        }
        if (storage.getItems() instanceof SpaceSizeItemStacksResourceHandler spaceHandler) {
            double fullness = spaceHandler.getFullness();
            return (int) (fullness * 14) + (fullness > 0 ? 1 : 0);
        }
        return 0;
    }

    /**
     * 存储内容变化后刷新相邻比较器输出信号。
     */
    public void refreshComparatorSignal() {
        if (this.level == null || this.level.isClientSide()) {
            return;
        }
        BlockState state = this.getBlockState();
        this.level.updateNeighbourForOutputSignal(this.getBlockPos(), state.getBlock());
    }

    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    public boolean isCraftingUnlocked() {
        return this.id != null && Storages.get().get(this.id)
            .map(storage -> storage.getRecipeBases() != null)
            .orElse(false);
    }

    public long getTotalCount() {
        if (this.id == null) {
            return 0;
        }
        return Storages.get().get(this.id)
            .map(storage -> {
                UnlimitedItemStacksResourceHandler items = storage.getAvailableItems();
                long total = 0;
                for (int i = 0; i < items.size(); i++) {
                    total += items.getAmountAsLong(i);
                }
                return total;
            })
            .orElse(0L);
    }

    public void dropContents(Level level, BlockPos pos) {
        if (level.isClientSide()) return;
        if (this.id != null) {
            Storages.get().get(this.id).ifPresent(storage -> {
                UnlimitedItemStacksResourceHandler items = storage.getItems();
                for (int i = 0; i < items.size(); i++) {
                    StorageBlockEntity.dropStack(level, pos, items.getUnlimitedStackInSlot(i).toStack());
                }
                var crafting = storage.getCrafting();
                StorageBlockEntity.dropStack(level, pos, crafting.stonecutterInput().copy());
                for (ItemStack input : crafting.craftingInput()) {
                    StorageBlockEntity.dropStack(level, pos, input.copy());
                }
                List<ItemStack> recipeBases = storage.getRecipeBases();
                if (recipeBases != null) {
                    for (ItemStack base : recipeBases) {
                        StorageBlockEntity.dropStack(level, pos, base.copy());
                    }
                }
                Storages.get().remove(this.id);
            });
        }
    }

    /**
     * 掉落实物，堆叠数量超过一组时按组分批掉落。
     */
    private static void dropStack(Level level, BlockPos pos, ItemStack stack) {
        while (!stack.isEmpty()) {
            Block.popResource(level, pos, stack.split(Math.min(64, stack.getCount())));
        }
    }

    /**
     * 中键复制仓储方块时，把（多方块）主方块的存储 ID 写入复制物品的 STORAGE 组件。
     * 仅在客户端且按住 Ctrl 时生效；普通中键保持原样（不带存储 ID）。
     *
     * @param stack  复制出的物品
     * @param level  所在世界
     * @param pos    被点击的方块位置（可能是多方块的 part）
     * @param state  被点击的方块状态
     * @param type   该仓储方块的存储类型
     */
    public static void applyPickStorageId(
        ItemStack stack,
        LevelReader level,
        BlockPos pos,
        BlockState state,
        Holder<IStorageType<?>> type
    ) {
        if (!level.isClientSide() || !Screen.hasControlDown()) {
            return;
        }
        BlockPos mainPos = pos;
        if (state.getBlock() instanceof AbstractMultiPartBlock<?> multipart) {
            mainPos = multipart.getMainPartPos(pos, state);
        }
        BlockEntity blockEntity = level.getBlockEntity(mainPos);
        if (!(blockEntity instanceof StorageBlockEntity storage)) {
            return;
        }
        UUID id = storage.getId();
        if (id == null) {
            return;
        }
        stack.set(ModComponents.STORAGE, new StorageRef(type, id));
    }
}
