package dev.dubhe.anvilcraft.rpc;

import dev.anvilcraft.lib.v2.codec.StreamCodecUtil;
import dev.anvilcraft.lib.v2.rpc.CallableParam;
import dev.anvilcraft.lib.v2.rpc.IRemoteCallableValidator;
import dev.anvilcraft.lib.v2.rpc.RemoteCallable;
import dev.anvilcraft.lib.v2.util.UnlimitedItemStack;
import dev.dubhe.anvilcraft.api.TerminalSessions;
import dev.dubhe.anvilcraft.api.itemhandler.unlimited.UnlimitedItemStacksResourceHandler;
import dev.dubhe.anvilcraft.block.entity.storage.ShulkerContainerBlockEntity;
import dev.dubhe.anvilcraft.block.entity.storage.StorageBlockEntity;
import dev.dubhe.anvilcraft.saved.storage.CraftingStorage;
import io.netty.buffer.ByteBuf;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

/** 仓储远程调用入口。保持协议、参数编解码器和权限校验，具体操作由各服务处理。 */
public final class StorageServerStub {
    private StorageServerStub() {
    }

    public static final StreamCodec<RegistryFriendlyByteBuf, List<ItemStack>> ITEM_STACK_LIST_STREAM_CODEC =
        ItemStack.OPTIONAL_STREAM_CODEC.apply(ByteBufCodecs.list());

    @RemoteCallable(validator = BundleLikeServerStub.OwnActionValidator.class)
    public static void updateInvertedBucketAction(UUID playerId, boolean inverted) {
        StorageFluidOps.updateInvertedBucketAction(playerId, inverted);
    }

    public static final StreamCodec<ByteBuf, IntList> ORDER_STREAM_CODEC = ByteBufCodecs.VAR_INT
        .apply(ByteBufCodecs.list())
        .map(IntArrayList::new, Function.identity());

    @RemoteCallable(validator = StorageAccessValidator.class)
    public static Metadata load(UUID playerId, long sourcePos) {
        return StorageQueryService.load(playerId, sourcePos);
    }

    @RemoteCallable(validator = StorageOpenStateValidator.class)
    public static void setOpen(UUID playerId, long sourcePos, boolean opened) {
        StorageQueryService.setOpen(playerId, sourcePos, opened);
    }

    @CallableParam(clazz = StorageServerStub.class, field = "ORDER_STREAM_CODEC")
    @RemoteCallable(validator = StorageAccessValidator.class)
    public static IntList reorder(UUID playerId, long sourcePos) {
        return StorageQueryService.reorder(playerId, sourcePos);
    }

    @RemoteCallable(validator = StorageAccessValidator.class)
    public static SyncResult sync(
        UUID playerId,
        long sourcePos,
        @CallableParam(clazz = StorageServerStub.class, field = "ORDER_STREAM_CODEC") IntList slots
    ) {
        return StorageQueryService.sync(playerId, sourcePos, slots);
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
        return StorageQueryService.craftingStorageContents(playerId, sourcePos, offset);
    }

    @RemoteCallable(validator = StorageAccessValidator.class)
    public static InteractionResult interact(
        UUID playerId, long sourcePos, int slot, int button, StorageInput action,
        @CallableParam(clazz = FluidStack.class, field = "OPTIONAL_STREAM_CODEC") FluidStack fluid
    ) {
        return StorageItemOps.interact(playerId, sourcePos, slot, button, action, fluid);
    }

    @RemoteCallable(validator = StorageAccessValidator.class)
    public static InteractionResult takeStorageItem(
        UUID playerId, long sourcePos, int slot, int button, boolean quickMove,
        @CallableParam(clazz = ItemStack.class, field = "OPTIONAL_STREAM_CODEC") ItemStack expected
    ) {
        return StorageItemOps.takeStorageItem(playerId, sourcePos, slot, button, quickMove, expected);
    }

    @RemoteCallable(validator = CursorReturnValidator.class)
    public static void returnCarriedToInventory(UUID playerId, long sourcePos) {
        StorageItemOps.returnCarriedToInventory(playerId, sourcePos);
    }

    @RemoteCallable(validator = StorageAccessValidator.class)
    public static DepositResult deposit(UUID playerId, long sourcePos, boolean all, boolean pour) {
        return StorageItemOps.deposit(playerId, sourcePos, all, pour);
    }

    @RemoteCallable(validator = StorageAccessValidator.class)
    public static boolean quickMoveToStorage(
        UUID playerId, long sourcePos,
        @CallableParam(clazz = StorageServerStub.class, field = "ORDER_STREAM_CODEC") IntList slots
    ) {
        return StorageItemOps.quickMoveToStorage(playerId, sourcePos, slots);
    }

    @RemoteCallable(validator = CraftingAccessValidator.class)
    public static InteractionResult craftingQuickCraft(
        UUID playerId, long sourcePos, int button,
        @CallableParam(clazz = StorageServerStub.class, field = "ORDER_STREAM_CODEC") IntList craftingSlots,
        @CallableParam(clazz = StorageServerStub.class, field = "ORDER_STREAM_CODEC") IntList inventorySlots,
        @CallableParam(clazz = ItemStack.class, field = "OPTIONAL_STREAM_CODEC") ItemStack clientCarried
    ) {
        return StorageCraftingOps.craftingQuickCraft(playerId, sourcePos, button, craftingSlots, inventorySlots, clientCarried);
    }

    @RemoteCallable(validator = CraftingAccessValidator.class)
    public static InteractionResult craftingPickupAll(
        UUID playerId, long sourcePos, int slot,
        @CallableParam(clazz = ItemStack.class, field = "OPTIONAL_STREAM_CODEC") ItemStack clientCarried
    ) {
        return StorageCraftingOps.craftingPickupAll(playerId, sourcePos, slot, clientCarried);
    }

    @RemoteCallable(validator = CraftingAccessValidator.class)
    public static InteractionResult craftingPickupIntoCarried(
        UUID playerId, long sourcePos,
        @CallableParam(clazz = ItemStack.class, field = "OPTIONAL_STREAM_CODEC") ItemStack clientCarried
    ) {
        return StorageCraftingOps.craftingPickupIntoCarried(playerId, sourcePos, clientCarried);
    }

    @RemoteCallable(validator = CraftingAccessValidator.class)
    public static boolean craftingQuickMoveOut(UUID playerId, long sourcePos, int slot) {
        return StorageCraftingOps.craftingQuickMoveOut(playerId, sourcePos, slot);
    }

    @RemoteCallable(validator = CraftingAccessValidator.class)
    public static InteractionResult craftingThrowSlot(UUID playerId, long sourcePos, int slot, boolean stack) {
        return StorageCraftingOps.craftingThrowSlot(playerId, sourcePos, slot, stack);
    }

    @RemoteCallable(validator = CraftingAccessValidator.class)
    public static InteractionResult craftingCloneSlot(UUID playerId, long sourcePos, int slot) {
        return StorageCraftingOps.craftingCloneSlot(playerId, sourcePos, slot);
    }

    @RemoteCallable(validator = CraftingAccessValidator.class)
    public static InteractionResult craftingTakeResult(UUID playerId, long sourcePos, boolean stonecutter, boolean shift) {
        return StorageCraftingOps.craftingTakeResult(playerId, sourcePos, stonecutter, shift);
    }

    @RemoteCallable(validator = CraftingAccessValidator.class)
    public static TakeAllResult craftingTakeAll(UUID playerId, long sourcePos, boolean stonecutter, int multiplier) {
        return StorageCraftingOps.craftingTakeAll(playerId, sourcePos, stonecutter, multiplier);
    }

    @RemoteCallable(validator = CraftingAccessValidator.class)
    public static InteractionResult craftingThrowResult(UUID playerId, long sourcePos, boolean stonecutter, boolean stack) {
        return StorageCraftingOps.craftingThrowResult(playerId, sourcePos, stonecutter, stack);
    }

    @RemoteCallable(validator = StorageAccessValidator.class)
    public static boolean craftingTransfer(
        UUID playerId, long sourcePos, boolean stonecutter, boolean maxTransfer,
        @CallableParam(clazz = StorageServerStub.class, field = "ITEM_STACK_LIST_STREAM_CODEC") List<ItemStack> inputs,
        @CallableParam(clazz = ItemStack.class, field = "OPTIONAL_STREAM_CODEC") ItemStack stonecutterResult,
        @CallableParam(clazz = StorageServerStub.class, field = "ORDER_STREAM_CODEC") IntList requestedCounts
    ) {
        return StorageRecipeOps.craftingTransfer(playerId, sourcePos, stonecutter, maxTransfer, inputs, stonecutterResult, requestedCounts);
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

    @RemoteCallable(validator = StorageAccessValidator.class)
    public static InteractionResult craftingExecuteRecipe(UUID playerId, long sourcePos, RecipeCraftRequest request) {
        return StorageRecipeOps.craftingExecuteRecipe(playerId, sourcePos, request);
    }

    @RemoteCallable(validator = CraftingAccessValidator.class)
    public static InteractionResult craftingPutStonecutterInput(
        UUID playerId,
        long sourcePos,
        int button,
        @CallableParam(clazz = ItemStack.class, field = "OPTIONAL_STREAM_CODEC") ItemStack clientCarried
    ) {
        return StorageRecipeOps.craftingPutStonecutterInput(playerId, sourcePos, button, clientCarried);
    }

    @RemoteCallable(validator = CraftingAccessValidator.class)
    public static InteractionResult craftingPutCraftingSlot(
        UUID playerId,
        long sourcePos,
        int slot,
        int button,
        @CallableParam(clazz = ItemStack.class, field = "OPTIONAL_STREAM_CODEC") ItemStack clientCarried
    ) {
        return StorageRecipeOps.craftingPutCraftingSlot(playerId, sourcePos, slot, button, clientCarried);
    }

    @CallableParam(clazz = StorageServerStub.class, field = "ITEM_STACK_LIST_STREAM_CODEC")
    @RemoteCallable(validator = StorageAccessValidator.class)
    public static List<ItemStack> craftingStonecutterRecipes(UUID playerId, long sourcePos) {
        return StorageRecipeOps.craftingStonecutterRecipes(playerId, sourcePos);
    }

    @RemoteCallable(validator = CraftingAccessValidator.class)
    public static boolean craftingClear(UUID playerId, long sourcePos, boolean toStorage) {
        return StorageCraftingOps.craftingClear(playerId, sourcePos, toStorage);
    }

    @RemoteCallable(validator = StorageAccessValidator.class)
    public static boolean craftingAvailable(UUID playerId, long sourcePos) {
        return StorageCraftingOps.craftingAvailable(playerId, sourcePos);
    }

    @RemoteCallable(validator = StorageAccessValidator.class)
    public static boolean craftingUnlock(UUID playerId, long sourcePos) {
        return StorageCraftingOps.craftingUnlock(playerId, sourcePos);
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
        return StorageCraftingOps.craftingGet(playerId, sourcePos);
    }

    @RemoteCallable(validator = CraftingAccessValidator.class)
    public static void craftingSelect(UUID playerId, long sourcePos, int index) {
        StorageCraftingOps.craftingSelect(playerId, sourcePos, index);
    }

    @RemoteCallable(validator = CraftingAccessValidator.class)
    public static void craftingSetOptions(UUID playerId, long sourcePos, boolean autoFill, boolean toStorage) {
        StorageCraftingOps.craftingSetOptions(playerId, sourcePos, autoFill, toStorage);
    }

    @RemoteCallable(validator = StorageAccessValidator.class)
    public static void craftingSetLastOpened(UUID playerId, long sourcePos, boolean opened) {
        StorageCraftingOps.craftingSetLastOpened(playerId, sourcePos, opened);
    }

    @RemoteCallable(validator = StorageAccessValidator.class)
    public static boolean quickMoveFromStorage(
        UUID playerId, long sourcePos,
        @CallableParam(clazz = StorageServerStub.class, field = "ORDER_STREAM_CODEC") IntList slots
    ) {
        return StorageItemOps.quickMoveFromStorage(playerId, sourcePos, slots);
    }

    @RemoteCallable(validator = StorageAccessValidator.class)
    public static boolean moveSameToStorage(UUID playerId, long sourcePos, int slot, boolean pour) {
        return StorageItemOps.moveSameToStorage(playerId, sourcePos, slot, pour);
    }

    @RemoteCallable(validator = StorageAccessValidator.class)
    public static DepositResult undo(UUID playerId, long sourcePos) {
        return StorageItemOps.undo(playerId, sourcePos);
    }

    @RemoteCallable(validator = StorageAccessValidator.class)
    public static void beginUndoGroup(UUID playerId, long sourcePos) {
        StorageItemOps.beginUndoGroup(playerId, sourcePos);
    }

    @RemoteCallable(validator = StorageAccessValidator.class)
    public static void endUndoGroup(UUID playerId, long sourcePos) {
        StorageItemOps.endUndoGroup(playerId, sourcePos);
    }

    @RemoteCallable(validator = StorageAccessValidator.class)
    public static DepositResult take(UUID playerId, long sourcePos) {
        return StorageItemOps.take(playerId, sourcePos);
    }

    public static void onContentsChanged(UUID storageId) {
        StorageQueryService.onContentsChanged(storageId);
    }

    public static void remove(UUID playerId) {
        StorageQueryService.remove(playerId);
    }

    public static void clear() {
        StorageQueryService.clear();
    }

    @RemoteCallable(validator = StorageUsageValidator.class)
    public static StorageUsage getStorageUsage(UUID ignoredPlayerId, UUID storageId) {
        return StorageQueryService.getStorageUsage(ignoredPlayerId, storageId);
    }

    public static final class StorageUsageValidator implements IRemoteCallableValidator {
        @Override
        public boolean validate(IPayloadContext context, Method method, Object[] args) {
            return context.player() instanceof ServerPlayer player && args.length == 2 && args[0] instanceof UUID playerId
                && player.getUUID().equals(playerId) && args[1] instanceof UUID requestedStorageId
                && (!TerminalSessions.findTerminal(player, requestedStorageId).isEmpty()
                    || StorageQueryService.ownsStorageRef(player, requestedStorageId));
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
                StorageQueryService.REGISTRIES.set(ctx.player().registryAccess());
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
            if (TerminalSessions.contains(playerId, sourcePos)) {
                return !TerminalSessions.terminal(player, sourcePos).isEmpty();
            }
            BlockPos pos = BlockPos.of(sourcePos);
            if (player.level().isOutsideBuildHeight(pos) || !player.level().hasChunkAt(pos)) {
                return false;
            }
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
                && StorageQueryService.getView(ctx.player().registryAccess(), (UUID) args[0], (long) args[1], true).craftingAvailable();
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

    /** 客户端界面用，手持物品是否还能装流体。 */
    public static boolean carriedHasFluidSpace(ItemStack stack) {
        return StorageFluidOps.carriedHasFluidSpace(stack);
    }

    /** 客户端界面用，手持物品是否装着流体。 */
    public static boolean carriedHasFluid(ItemStack stack) {
        return StorageFluidOps.carriedHasFluid(stack);
    }

    @CallableParam(clazz = StorageServerStub.class, field = "ORDER_STREAM_CODEC")
    @RemoteCallable(validator = StorageAccessValidator.class)
    public static IntList terminalReorder(UUID playerId, long sourcePos, String search) {
        return StorageTerminalOps.terminalReorder(playerId, sourcePos, search);
    }

    @RemoteCallable(validator = StorageAccessValidator.class)
    public static InteractionResult terminalTake(
        UUID playerId, long sourcePos, int slot, int button,
        @CallableParam(clazz = ItemStack.class, field = "OPTIONAL_STREAM_CODEC") ItemStack clientCarried
    ) {
        return StorageTerminalOps.terminalTake(playerId, sourcePos, slot, button, clientCarried);
    }

    @RemoteCallable(validator = StorageAccessValidator.class)
    public static InteractionResult terminalTakeToInventory(UUID playerId, long sourcePos, int slot, int button) {
        return StorageTerminalOps.terminalTakeToInventory(playerId, sourcePos, slot, button);
    }

    @RemoteCallable(validator = StorageAccessValidator.class)
    public static InteractionResult terminalTakeFluid(
        UUID playerId, long sourcePos,
        @CallableParam(clazz = FluidStack.class, field = "OPTIONAL_STREAM_CODEC") FluidStack fluid,
        boolean intoInventory,
        @CallableParam(clazz = ItemStack.class, field = "OPTIONAL_STREAM_CODEC") ItemStack clientCarried
    ) {
        return StorageTerminalOps.terminalTakeFluid(playerId, sourcePos, fluid, intoInventory, clientCarried);
    }

    @RemoteCallable(validator = StorageAccessValidator.class)
    public static InteractionResult terminalInsert(
        UUID playerId, long sourcePos,
        @CallableParam(clazz = ItemStack.class, field = "OPTIONAL_STREAM_CODEC") ItemStack clientCarried
    ) {
        return StorageTerminalOps.terminalInsert(playerId, sourcePos, clientCarried);
    }

    public static void depositExcess(ServerPlayer player) {
        StorageTerminalOps.depositExcess(player);
    }

    public static void restockHand(ServerPlayer player, ItemStack usedUpItem, int inventorySlot) {
        StorageTerminalOps.restockHand(player, usedUpItem, inventorySlot);
    }

    public static boolean withdrawForPickItem(ServerPlayer player, ItemStack wanted) {
        return StorageTerminalOps.withdrawForPickItem(player, wanted);
    }

    /** 按随身终端顺序提供当前可达的建筑物品源，同一仓储只分配一次。 */
    public static List<UnlimitedItemStacksResourceHandler> buildingMaterialSources(ServerPlayer player) {
        return StorageTerminalOps.buildingMaterialSources(player);
    }

    /** 与建筑物品源共用目标解析，流体预留使用真实仓储标识。 */
    public static List<UUID> buildingFluidSources(ServerPlayer player) {
        return StorageTerminalOps.buildingFluidSources(player);
    }

    public static int insertIntoTerminal(ServerPlayer player, UUID targetId, ItemStack stack, int amount) {
        return StorageTerminalOps.insertIntoTerminal(player, targetId, stack, amount);
    }

    public static ItemStack extractFromTerminal(ServerPlayer player, UUID targetId, int amount, Slot targetSlot) {
        return StorageTerminalOps.extractFromTerminal(player, targetId, amount, targetSlot);
    }

    public static final StreamCodec<ByteBuf, List<UUID>> TERMINAL_IDS_STREAM_CODEC = UUIDUtil.STREAM_CODEC.apply(ByteBufCodecs.list());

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
        return StorageTerminalOps.terminalSnapshot(playerId, targets);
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

    @RemoteCallable(validator = TerminalRecipeAccessValidator.class)
    public static TerminalContentsPage terminalContentsPage(
        UUID playerId, @CallableParam(clazz = StorageServerStub.class, field = "TERMINAL_IDS_STREAM_CODEC") List<UUID> targets,
        int offset
    ) {
        return StorageTerminalOps.terminalContentsPage(playerId, targets, offset);
    }

    /** 目标数量表示主背包补充后的总量，由服务端扣除已有物品。 */
    @RemoteCallable(validator = TerminalRecipeAccessValidator.class)
    public static TerminalRestock terminalRestock(
        UUID playerId, int menuId,
        @CallableParam(clazz = StorageServerStub.class, field = "TERMINAL_IDS_STREAM_CODEC") List<UUID> targets,
        @CallableParam(clazz = StorageServerStub.class, field = "ITEM_STACK_LIST_STREAM_CODEC") List<ItemStack> desired
    ) {
        return StorageTerminalOps.terminalRestock(playerId, menuId, targets, desired);
    }

    /** 只归还本次补货产生且高于补货前库存的多余物品。 */
    @RemoteCallable(validator = TerminalRecipeAccessValidator.class)
    public static boolean terminalReturnExcess(
        UUID playerId,
        @CallableParam(clazz = StorageServerStub.class, field = "TERMINAL_IDS_STREAM_CODEC") List<UUID> targets,
        TerminalRestock restock
    ) {
        return StorageTerminalOps.terminalReturnExcess(playerId, targets, restock);
    }

    public static final class TerminalRecipeAccessValidator implements IRemoteCallableValidator {
        @Override
        public boolean validate(IPayloadContext context, Method method, Object[] args) {
            if (!(context.player() instanceof ServerPlayer player) || args.length < 2 || !(args[0] instanceof UUID playerId)
                || !playerId.equals(player.getUUID())) {
                return false;
            }
            int targetIndex = 1;
            if (args[1] instanceof Integer menuId) {
                if (menuId != player.containerMenu.containerId || args.length != 4) {
                    return false;
                }
                targetIndex = 2;
            }
            if (!(args[targetIndex] instanceof List<?> targets) || targets.isEmpty()
                || targets.size() > StorageTerminalOps.MAX_TERMINAL_TARGETS) {
                return false;
            }
            for (Object target : targets) {
                if (!(target instanceof UUID id) || TerminalSessions.findTerminal(player, id).isEmpty()) {
                    return false;
                }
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
        return StorageTerminalOps.creativeTerminalTransfer(playerId, targetId, menuSlot, extract, expected, terminalStack);
    }

    public static final class CreativeTerminalAccessValidator implements IRemoteCallableValidator {
        @Override
        public boolean validate(IPayloadContext context, Method method, Object[] args) {
            return context.player() instanceof ServerPlayer player && args.length == 6
                && args[0] instanceof UUID playerId && playerId.equals(player.getUUID()) && args[1] instanceof UUID targetId
                && args[2] instanceof Integer menuSlot && args[3] instanceof Boolean && args[4] instanceof ItemStack
                && args[5] instanceof ItemStack terminalStack
                    && StorageTerminalOps.validCreativeTerminal(player, targetId, menuSlot, terminalStack);
        }
    }
}
