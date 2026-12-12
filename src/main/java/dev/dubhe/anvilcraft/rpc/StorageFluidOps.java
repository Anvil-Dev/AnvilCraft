package dev.dubhe.anvilcraft.rpc;

import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.api.StoragePortManager;
import dev.dubhe.anvilcraft.api.fluid.FluidHandlerWrapper;
import dev.dubhe.anvilcraft.api.fluid.FluidItemRegistryAccess;
import dev.dubhe.anvilcraft.block.entity.FluidTankBlockEntity;
import dev.dubhe.anvilcraft.block.entity.LargeFluidTankBlockEntity;
import dev.dubhe.anvilcraft.init.block.ModBlocks;
import dev.dubhe.anvilcraft.rpc.StorageQueryService.OrderEntry;
import dev.dubhe.anvilcraft.rpc.StorageServerStub.FluidEntry;
import dev.dubhe.anvilcraft.rpc.StorageServerStub.FluidNotice;
import dev.dubhe.anvilcraft.saved.storage.category.store.CategoryEntry;
import dev.dubhe.anvilcraft.saved.storage.category.store.CategoryMode;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.FluidInstance;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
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
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/** 处理流体端口的容器匹配、灌注、回收与流体提示。 */
final class StorageFluidOps {
    private StorageFluidOps() {
    }

    private static final Map<UUID, Boolean> INVERTED_BUCKET_ACTION = new HashMap<>();

    static void updateInvertedBucketAction(UUID playerId, boolean inverted) {
        INVERTED_BUCKET_ACTION.put(playerId, inverted);
    }

    static boolean shouldPourFluid(UUID playerId, int button) {
        return button == (Boolean.TRUE.equals(INVERTED_BUCKET_ACTION.get(playerId)) ? 1 : 0);
    }

    static void addFluidEntries(
        List<OrderEntry> entries,
        StorageView view,
        String search,
        boolean requiresName,
        List<CategoryEntry> categories
    ) {
        List<FluidEntry> fluids = StoragePortManager.collect(view.primary().getId());
        for (int index = 0; index < fluids.size(); index++) {
            FluidEntry entry = fluids.get(index);
            // 与物品的 createOrder 一致：0 数量的条目不进入排序结果，
            // 因此重新排序（例如松开 Shift）后取空的流体就不再显示；
            // 按住 Shift 时由客户端保留的顺序显示 0
            if (entry.amount() <= 0) {
                continue;
            }
            if (!matchesFluidCategoryFilters(entry.icon(), categories)) {
                continue;
            }
            Identifier id = BuiltInRegistries.FLUID.getKey(entry.icon().getFluid());
            // 与 matchesFilters 的搜索判定保持一致：普通文本不在服务端过滤（服务端没有客户端
            // 语言环境），先一律放行，再由客户端 StorageScreen.applySearchFilter 按本地化名称
            // 与 id path 过滤。缺少最后一个放行分支时 matches 恒为 false，一输入普通文本
            // 流体就会整体从服务端 order 里消失，客户端那道过滤根本没机会执行。
            // '#' 前缀是物品标签搜索，流体无对应语义，故不放行（客户端在 '#' 时也不做二次过滤）。
            boolean matches = search.isEmpty()
                || search.charAt(0) == '@'
                   && id.getNamespace().toLowerCase(Locale.ROOT).contains(search.substring(1))
                || search.charAt(0) != '@' && search.charAt(0) != '#';
            if (!matches) {
                continue;
            }
            entries.add(new OrderEntry(
                StoragePortManager.FLUID_SLOT_BASE + index,
                // 按 #4792：数量排序时 1 mB 相当于 1 个物品
                entry.amount(),
                id,
                requiresName ? entry.icon().getHoverName().getString() : ""
            ));
        }
    }

    static FluidOutcome takeFluidBucket(ServerPlayer player, StorageView view, FluidStack fluid, int button) {
        // 指针上拿着装有流体的容器：这一下是「倒进去」。倒不进去（如仓储没有可接收的
        // 端口）时继续往下走，由取出的分支判断指针是否可接收产物
        ItemStack carried = player.inventoryMenu.getCarried();
        // 手持物品态容器时这一键只负责取液：还有空间就灌一桶，灌满了就什么都不做。
        // 倒液改由 Shift 触发，否则「想取液」会先被倒液截走
        if (isFluidTankItem(carried)) {
            return hasFluidSpace(carried)
                ? fillTankFromStorage(player, view, carried, fluid, false)
                : FluidOutcome.failed(FluidNotice.NONE);
        }
        if (!carried.isEmpty() && !hasFluidSpace(carried)) {
            int amount = button == 0 ? carried.getCount() : 1;
            if (pourIntoFluidPort(player, view, carried, amount) > 0) {
                // 指针物品由倒液流程自己收尾：倒空的容器已放回指针，这里不能再清空它
                return FluidOutcome.CHANGED;
            }
        }
        FilledBucket filled = fillBucketFromStorage(player, view, fluid, false);
        if (filled.stack().isEmpty()) {
            return FluidOutcome.failed(filled.notice());
        }
        playBucketSound(player, filled.fluid(), true, filled.bottle());
        // 取出的一桶流体落在鼠标指针上，与点击物品格取物一致；
        // 指针被其它物品占用（例如还剩几个空桶）时才退回背包
        if (player.inventoryMenu.getCarried().isEmpty()) {
            player.inventoryMenu.setCarried(filled.stack());
        } else if (!player.addItem(filled.stack())
            && view.insert(filled.stack().copyWithCount(1), 1) <= 0) {
            Block.popResource(player.level(), player.blockPosition(), filled.stack());
        }
        return FluidOutcome.CHANGED;
    }

    static FluidOutcome takeFluidBucketsIntoInventory(ServerPlayer player, StorageView view, FluidStack fluid) {
        boolean bottle = player.inventoryMenu.getCarried().is(Items.GLASS_BOTTLE);
        FluidEntry entry = StoragePortManager.find(view.primary().getId(), fluid);
        ItemStack filledBucket = entry == null ? ItemStack.EMPTY
            : entry.icon().getFluid().getBucket(entry.icon().copyWithAmount(FluidInstance.BUCKET_VOLUME));
        if (entry != null && (bottle || filledBucket.isEmpty())) {
            filledBucket = FluidHandlerWrapper.determineFilledContainer(
                entry.icon().copyWithAmount(FluidInstance.BUCKET_VOLUME / 4), Items.GLASS_BOTTLE.getDefaultInstance());
        }
        if (filledBucket.isEmpty()) {
            return takeFluidBucketIntoInventory(player, view, fluid);
        }
        int limit = Math.min(StorageItemOps.BULK_TAKE_STACKS,
            StorageItemOps.getInventorySpace(player.getInventory(), filledBucket));
        FluidNotice notice = FluidNotice.NONE;
        FluidStack taken = FluidStack.EMPTY;
        boolean filledBottle = false;
        boolean changed = false;
        for (int bucket = 0; bucket < limit; bucket++) {
            FilledBucket filled = fillBucketFromStorage(player, view, fluid, true, player.inventoryMenu, bottle);
            if (filled.stack().isEmpty()) {
                if (!changed) {
                    notice = filled.notice();
                }
                break;
            }
            giveBucket(player, view, filled.stack());
            taken = filled.fluid();
            filledBottle = filled.bottle();
            changed = true;
        }
        if (changed) {
            playBucketSound(player, taken, true, filledBottle);
        }
        return changed ? FluidOutcome.CHANGED : FluidOutcome.failed(notice);
    }

    private static void giveBucket(ServerPlayer player, StorageView view, ItemStack bucket) {
        if (!player.addItem(bucket) && view.insert(bucket.copyWithCount(1), 1) <= 0) {
            Block.popResource(player.level(), player.blockPosition(), bucket);
        }
    }

    static FluidOutcome takeFluidBucketIntoInventory(
        ServerPlayer player,
        StorageView view,
        FluidStack fluid
    ) {
        FilledBucket filled = fillBucketFromStorage(player, view, fluid, true);
        if (filled.stack().isEmpty()) {
            return FluidOutcome.failed(filled.notice());
        }
        playBucketSound(player, filled.fluid(), true, filled.bottle());
        giveBucket(player, view, filled.stack());
        return FluidOutcome.CHANGED;
    }

    private static void playBucketSound(ServerPlayer player, FluidStack fluid, boolean fill, boolean bottle) {
        SoundEvent sound;
        if (bottle) {
            sound = fill ? SoundEvents.BOTTLE_FILL : SoundEvents.BOTTLE_EMPTY;
        } else {
            sound = fill
                ? fluid.getFluid().getPickupSound().orElse(null)
                : fluid.getFluid().getSound(SoundActions.BUCKET_EMPTY);
        }
        if (sound == null) {
            return;
        }
        player.level().playSound(
            null,
            player.getX(),
            player.getY() + 0.5,
            player.getZ(),
            sound,
            SoundSource.BLOCKS,
            1F,
            1F
        );
    }

    private static void giveEmptiedContainer(ServerPlayer player, ItemStack emptied) {
        if (!player.addItem(emptied)) {
            Block.popResource(player.level(), player.blockPosition(), emptied);
        }
    }

    private static void giveEmptiedContainerToStorage(
        @Nullable StorageView view,
        ServerPlayer player,
        ItemStack emptied
    ) {
        if (emptied.isEmpty()) {
            return;
        }
        if (view != null) {
            int inserted = view.insert(emptied.copyWithCount(1), emptied.getCount());
            if (inserted >= emptied.getCount()) {
                return;
            }
            if (inserted > 0) {
                ItemStack rest = emptied.copy();
                rest.shrink(inserted);
                giveEmptiedContainer(player, rest);
                return;
            }
        }
        giveEmptiedContainer(player, emptied);
    }

    private static boolean matchesFluidCategoryFilters(FluidStack fluid, List<CategoryEntry> categories) {
        for (CategoryEntry entry : categories) {
            if (entry.getMode() == CategoryMode.UNLIMITED) {
                continue;
            }
            if (entry.getMode() == CategoryMode.ALLOWLIST != entry.getCategory().testFluid(fluid)) {
                return false;
            }
        }
        return true;
    }

    record FluidOutcome(boolean changed, FluidNotice notice) {
        private static final FluidOutcome CHANGED = new FluidOutcome(true, FluidNotice.NONE);

        static FluidOutcome failed(FluidNotice notice) {
            return new FluidOutcome(false, notice);
        }
    }

    record FilledBucket(ItemStack stack, FluidStack fluid, boolean bottle, FluidNotice notice) {
        private static FilledBucket failed(FluidNotice notice) {
            return new FilledBucket(ItemStack.EMPTY, FluidStack.EMPTY, false, notice);
        }
    }

    static FilledBucket fillBucketFromStorage(ServerPlayer player, StorageView view, FluidStack fluid, boolean intoInventory) {
        return fillBucketFromStorage(player, view, fluid, intoInventory, player.inventoryMenu);
    }

    static FilledBucket fillBucketFromStorage(
        ServerPlayer player, StorageView view, FluidStack fluid, boolean intoInventory, AbstractContainerMenu menu
    ) {
        return fillBucketFromStorage(player, view, fluid, intoInventory, menu, menu.getCarried().is(Items.GLASS_BOTTLE));
    }

    static FilledBucket fillBucketFromStorage(
        ServerPlayer player, StorageView view, FluidStack fluid, boolean intoInventory, AbstractContainerMenu menu, boolean bottle
    ) {
        FluidEntry entry = StoragePortManager.find(view.primary().getId(), fluid);
        FluidStack target = (entry == null ? fluid : entry.icon()).copyWithAmount(FluidInstance.BUCKET_VOLUME);
        ItemStack filled = target.getFluid().getBucket(target);
        ItemStack empty;
        if (bottle || filled.isEmpty()) {
            target = target.copyWithAmount(FluidInstance.BUCKET_VOLUME / 4);
            empty = Items.GLASS_BOTTLE.getDefaultInstance();
            filled = FluidHandlerWrapper.determineFilledContainer(target, empty);
        } else {
            empty = emptyContainerOf(filled);
        }
        FluidNotice notEnough = empty.is(Items.GLASS_BOTTLE) ? FluidNotice.BOTTLE_NOT_ENOUGH : FluidNotice.NOT_ENOUGH;
        if (entry == null) {
            return FilledBucket.failed(filled.isEmpty() ? FluidNotice.NOT_ENOUGH : notEnough);
        }
        ItemStack cursor = menu.getCarried();
        if (!intoInventory && !cursor.isEmpty() && !ItemStack.isSameItemSameComponents(cursor, empty)) {
            return FilledBucket.failed(FluidNotice.NONE);
        }
        if (filled.isEmpty() || empty.isEmpty()) {
            return FilledBucket.failed(bottle ? FluidNotice.NOT_BOTTLEABLE : FluidNotice.NONE);
        }
        FluidNotice missing = empty.is(Items.GLASS_BOTTLE) ? FluidNotice.BOTTLE_MISSING : FluidNotice.BUCKET_MISSING;
        if (!hasEmptyContainer(player, view, empty, menu)) {
            return FilledBucket.failed(missing);
        }
        if (entry.amount() < target.getAmount()) {
            return FilledBucket.failed(notEnough);
        }
        try (Transaction transaction = Transaction.openRoot()) {
            if (!consumeEmptyContainer(player, view, empty, menu, transaction)) {
                return FilledBucket.failed(missing);
            }
            if (StoragePortManager.drain(view.primary().getId(), target, target.getAmount(), transaction) < target.getAmount()) {
                return FilledBucket.failed(notEnough);
            }
            transaction.commit();
        }
        return new FilledBucket(filled, target, empty.is(Items.GLASS_BOTTLE), FluidNotice.NONE);
    }

    static ItemStack emptyContainerOf(ItemStack filled) {
        return emptyContainerOf(filled, null);
    }

    static ItemStack emptyContainerOf(ItemStack filled, @Nullable Transaction parent) {
        ItemStacksResourceHandler single = new ItemStacksResourceHandler(1);
        single.set(0, ItemResource.of(filled), 1);
        var handler = ItemAccess.forHandlerIndexStrict(single, 0).getCapability(Capabilities.Fluid.ITEM);
        if (handler == null) {
            return ItemStack.EMPTY;
        }
        try (Transaction transaction = Transaction.open(parent)) {
            for (int index = 0; index < handler.size(); index++) {
                FluidResource resource = handler.getResource(index);
                if (resource.isEmpty()) {
                    continue;
                }
                handler.extract(resource, Integer.MAX_VALUE, transaction);
                break;
            }
            transaction.commit();
        }
        return single.getResource(0).toStack(single.getAmountAsInt(0));
    }

    private static boolean hasEmptyContainer(ServerPlayer player, StorageView view, ItemStack empty, AbstractContainerMenu menu) {
        ItemStack carried = menu.getCarried();
        if (!carried.isEmpty() && ItemStack.isSameItemSameComponents(carried, empty)) {
            return true;
        }
        for (int index = 0; index < Inventory.INVENTORY_SIZE; index++) {
            ItemStack stack = player.getInventory().getItem(index);
            if (!stack.isEmpty() && ItemStack.isSameItemSameComponents(stack, empty)) {
                return true;
            }
        }
        ItemResource resource = ItemResource.of(empty);
        for (int index = 0; index < view.size(); index++) {
            if (view.amount(index) > 0 && view.resource(index).equals(resource)) {
                return true;
            }
        }
        return false;
    }

    private static boolean consumeEmptyContainer(
        ServerPlayer player, StorageView view, ItemStack empty, AbstractContainerMenu menu, Transaction transaction
    ) {
        ItemResource resource = ItemResource.of(empty);
        if (CarriedSlotWrapper.of(menu).extract(resource, 1, transaction) > 0) {
            return true;
        }
        var inventory = PlayerInventoryWrapper.of(player);
        for (int index = 0; index < Inventory.INVENTORY_SIZE; index++) {
            if (inventory.extract(index, resource, 1, transaction) > 0) {
                return true;
            }
        }
        for (int index = 0; index < view.size(); index++) {
            if (view.amount(index) > 0 && view.resource(index).equals(resource)
                && view.extract(index, resource, 1, transaction) > 0) {
                return true;
            }
        }
        return false;
    }

    static int pourIntoFluidPort(ServerPlayer player, StorageView view, ItemStack stack, int maxAmount) {
        return pourIntoFluidPort(player, view, stack, maxAmount, maxAmount > 1, true);
    }

    static int pourIntoFluidPort(
        ServerPlayer player,
        StorageView view,
        ItemStack stack,
        int maxAmount,
        boolean pourAll,
        boolean keepContainer
    ) {
        if (stack.isEmpty() || maxAmount <= 0) {
            return 0;
        }
        if (isFluidTankItem(stack)) {
            // 指针上的容器一律留在指针上（含 Shift 倒完），只有快速转移才把它收进仓储
            return pourTankIntoFluidPort(player, view, stack, pourAll, keepContainer) > 0 ? 1 : 0;
        }
        PotionContents potion = stack.get(DataComponents.POTION_CONTENTS);
        boolean waterBottle = stack.is(Items.POTION) && potion != null && potion.is(Potions.WATER);
        FluidStack content = waterBottle ? new FluidStack(Fluids.WATER, FluidInstance.BUCKET_VOLUME / 4)
            : FluidUtil.getFirstStackContained(stack);
        if (content.isEmpty()) {
            return 0;
        }
        var acceptor = StoragePortManager.findAcceptor(view.primary().getId(), content);
        if (acceptor == null) {
            return 0;
        }
        int poured = 0;
        boolean bottle = false;
        List<ItemStack> emptiedContainers = new ArrayList<>();
        while (poured < maxAmount && !stack.isEmpty()) {
            ItemStack emptied;
            try (Transaction transaction = Transaction.openRoot()) {
                if (waterBottle) {
                    if (acceptor.insert(FluidResource.of(content), content.getAmount(), transaction) != content.getAmount()) {
                        break;
                    }
                    emptied = Items.GLASS_BOTTLE.getDefaultInstance();
                } else {
                    ItemStacksResourceHandler single = new ItemStacksResourceHandler(1);
                    single.set(0, ItemResource.of(stack), 1);
                    var handler = ItemAccess.forHandlerIndexStrict(single, 0).getCapability(Capabilities.Fluid.ITEM);
                    if (handler == null) {
                        break;
                    }
                    if (ResourceHandlerUtil.moveFirst(handler, acceptor, fluid -> true, Integer.MAX_VALUE, transaction) == null) {
                        break;
                    }
                    emptied = single.getResource(0).toStack(single.getAmountAsInt(0));
                }
                transaction.commit();
            }
            bottle = emptied.is(Items.GLASS_BOTTLE);
            emptiedContainers.add(emptied);
            stack.shrink(1);
            poured++;
        }
        if (keepContainer) {
            // 倒空的容器留在鼠标上：与指针上剩下的物品同类就并进去
            ItemStack onCursor = player.containerMenu.getCarried();
            while (!emptiedContainers.isEmpty()) {
                ItemStack emptied = emptiedContainers.getFirst();
                if (onCursor.isEmpty()) {
                    onCursor = emptied.copy();
                } else if (ItemStack.isSameItemSameComponents(onCursor, emptied)
                           && onCursor.getCount() < onCursor.getMaxStackSize()) {
                    onCursor.grow(1);
                } else {
                    break;
                }
                emptiedContainers.removeFirst();
            }
            player.containerMenu.setCarried(onCursor);
        }
        for (ItemStack emptied : emptiedContainers) {
            giveEmptiedContainerToStorage(view, player, emptied);
        }
        if (poured > 0) {
            playBucketSound(player, content, false, bottle);
            // 主动推一次内容变更，让界面立即显示新流体
            StorageQueryService.onContentsChanged(view.primary().getId());
        }
        return poured;
    }

    /** 自家储罐，单罐返回一项、大罐返回多项，空项已剔除。 */
    private static List<FluidStack> ownTankFluids(ItemStack stack, HolderLookup.Provider registries) {
        List<FluidStack> fluids = new ArrayList<>(stack.is(ModBlocks.LARGE_FLUID_TANK.asItem())
            ? LargeFluidTankBlockEntity.containedFluids(stack, registries)
            : List.of(FluidTankBlockEntity.containedFluid(stack, registries)));
        fluids.removeIf(FluidStack::isEmpty);
        return fluids;
    }

    /** 自家储罐还能装入的流体量。 */
    private static int ownTankSpace(ItemStack stack, HolderLookup.Provider registries) {
        return stack.is(ModBlocks.LARGE_FLUID_TANK.asItem())
            ? LargeFluidTankBlockEntity.remainingCapacity(stack, registries)
            : FluidTankBlockEntity.remainingCapacity(stack, registries);
    }

    /** 向自家储罐灌入流体并写回，返回实际接收量。 */
    private static int ownTankInsert(ItemStack stack, FluidStack fluid, HolderLookup.Provider registries) {
        return stack.is(ModBlocks.LARGE_FLUID_TANK.asItem())
            ? LargeFluidTankBlockEntity.insertIntoItem(stack, fluid, registries)
            : FluidTankBlockEntity.insertIntoItem(stack, fluid, registries);
    }

    /** 从自家储罐抽出流体并写回，返回实际抽出量。 */
    private static int ownTankDrain(ItemStack stack, FluidStack fluid, HolderLookup.Provider registries) {
        return stack.is(ModBlocks.LARGE_FLUID_TANK.asItem())
            ? LargeFluidTankBlockEntity.drainItem(stack, fluid, registries)
            : FluidTankBlockEntity.drainItem(stack, fluid, registries);
    }

    /** 自家的两种储罐直接走方块实体的静态方法，避免能力查询异常时整个取液流程失效。 */
    private static boolean isOwnFluidTank(ItemStack stack) {
        return stack.is(ModBlocks.FLUID_TANK.asItem()) || stack.is(ModBlocks.LARGE_FLUID_TANK.asItem());
    }

    /** 自家储罐的灌装流程。 */
    static FluidOutcome fillOwnTankFromStorage(
        ServerPlayer player, StorageView view, ItemStack carried, FluidStack fluid, boolean fillAll
    ) {
        HolderLookup.Provider registries = player.registryAccess();
        UUID storageId = view.primary().getId();
        FluidEntry entry = StoragePortManager.find(storageId, fluid);
        if (entry == null) {
            return FluidOutcome.failed(FluidNotice.NONE);
        }
        int space = ownTankSpace(carried, registries);
        if (space <= 0) {
            return FluidOutcome.failed(FluidNotice.NONE);
        }
        int available = fillAll ? entry.amount() : FluidInstance.BUCKET_VOLUME;
        int amount = Math.min(space, available);
        if (amount <= 0) {
            return FluidOutcome.failed(FluidNotice.NOT_ENOUGH);
        }
        ItemStack single = carried.copyWithCount(1);
        // 静态方法内部自己开根事务，这里不能再包一层；先模拟抽取确定可用量，再按容器实际接收量真抽
        int availableMb = StoragePortManager.drain(storageId, entry.icon(), amount, true);
        if (availableMb <= 0) {
            return FluidOutcome.failed(FluidNotice.NONE);
        }
        int accepted = ownTankInsert(
            single, entry.icon().copyWithAmount(availableMb), registries);
        if (accepted <= 0) {
            return FluidOutcome.failed(FluidNotice.NOT_ENOUGH);
        }
        int drained = StoragePortManager.drain(storageId, entry.icon(), accepted, false);
        if (drained != accepted) {
            // 端口没能给足：把多抽的部分退回端口，容器不改动
            var acceptor = StoragePortManager.findAcceptor(storageId, entry.icon());
            if (acceptor != null) {
                int refund = Math.min(drained, accepted);
                try (Transaction transaction = Transaction.openRoot()) {
                    acceptor.insert(FluidResource.of(entry.icon()), refund, transaction);
                    transaction.commit();
                }
            }
            return FluidOutcome.failed(FluidNotice.NOT_ENOUGH);
        }
        if (carried.getCount() == 1) {
            player.inventoryMenu.setCarried(single);
        } else {
            giveBucket(player, view, single);
            carried.shrink(1);
        }
        playBucketSound(player, entry.icon(), true, false);
        return FluidOutcome.CHANGED;
    }

    /** 自家储罐的倒液流程。 */
    private static int pourOwnTankIntoFluidPort(
        ServerPlayer player, StorageView view, ItemStack stack, boolean pourAll, boolean keepContainer
    ) {
        HolderLookup.Provider registries = player.registryAccess();
        UUID storageId = view.primary().getId();
        ItemStack single = stack.copyWithCount(1);
        int budget = pourAll ? Integer.MAX_VALUE : FluidInstance.BUCKET_VOLUME;
        int poured = 0;
        FluidStack soundFluid = FluidStack.EMPTY;
        for (FluidStack fluid : ownTankFluids(single, registries)) {
            if (poured >= budget) {
                break;
            }
            var acceptor = StoragePortManager.findAcceptor(storageId, fluid);
            if (acceptor == null) {
                continue;
            }
            int want = Math.min(fluid.getAmount(), budget - poured);
            // 端口侧自己开根事务并先提交，物品侧的静态方法随后再开自己的根事务，两者不能嵌套
            int inserted;
            try (Transaction transaction = Transaction.openRoot()) {
                inserted = acceptor.insert(FluidResource.of(fluid), want, transaction);
                if (inserted <= 0) {
                    continue;
                }
                transaction.commit();
            }
            int drained = ownTankDrain(single, fluid.copyWithAmount(inserted), registries);
            if (drained != inserted) {
                // 物品没抽出这么多：把刚灌进端口的量抽回去，避免凭空产生流体
                StoragePortManager.drain(storageId, fluid, inserted, false);
                break;
            }
            poured += inserted;
            if (soundFluid.isEmpty()) {
                soundFluid = fluid.copyWithAmount(inserted);
            }
        }
        if (poured <= 0) {
            return 0;
        }
        playBucketSound(player, soundFluid, false, false);
        StorageQueryService.onContentsChanged(storageId);
        if (keepContainer) {
            if (stack.getCount() <= 1) {
                player.containerMenu.setCarried(single);
            } else {
                ItemStack remaining = stack.copyWithCount(stack.getCount() - 1);
                if (!player.getInventory().add(remaining)) {
                    giveEmptiedContainerToStorage(view, player, remaining);
                }
                player.containerMenu.setCarried(single);
            }
        } else {
            giveEmptiedContainerToStorage(view, player, single);
            stack.shrink(1);
        }
        return poured;
    }

    /** 物品是否带 ITEM 流体能力，不是容器时返回 {@code null}。 */
    private static @Nullable ResourceHandler<FluidResource> fluidHandlerOf(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        ItemStack single = stack.copyWithCount(1);
        ItemStacksResourceHandler holder = new ItemStacksResourceHandler(1);
        holder.set(0, ItemResource.of(single), 1);
        ResourceHandler<FluidResource> handler =
            ItemAccess.forHandlerIndexStrict(holder, 0).getCapability(Capabilities.Fluid.ITEM);
        if (handler == null) {
            AnvilCraft.LOGGER.warn("[储罐能力] 物品没有流体能力: {}", stack);
        }
        return handler;
    }

    /** 容器内现有的全部流体。 */
    private static List<FluidStack> fluidContentsOf(ResourceHandler<FluidResource> handler) {
        List<FluidStack> fluids = new ArrayList<>();
        for (int index = 0; index < handler.size(); index++) {
            FluidResource resource = handler.getResource(index);
            int amount = handler.getAmountAsInt(index);
            if (resource.isEmpty() || amount <= 0) {
                continue;
            }
            fluids.add(resource.toStack(amount));
        }
        return fluids;
    }

    /** 容器还能装入的流体总量。 */
    private static int fluidSpaceOf(ResourceHandler<FluidResource> handler) {
        int space = 0;
        for (int index = 0; index < handler.size(); index++) {
            FluidResource resource = handler.getResource(index);
            long capacity = handler.getCapacityAsLong(index, resource);
            space += (int) Math.max(0, capacity - handler.getAmountAsLong(index));
        }
        return space;
    }

    static boolean carriedHasFluidSpace(ItemStack stack) {
        return hasFluidSpace(stack);
    }

    static boolean carriedHasFluid(ItemStack stack) {
        return hasFluid(stack);
    }

    /** 物品态容器是否还有空间接收流体，不是容器时返回 {@code false}。 */
    static boolean hasFluidSpace(ItemStack stack) {
        if (isOwnFluidTank(stack)) {
            HolderLookup.Provider registries = FluidItemRegistryAccess.get();
            return registries != null && ownTankSpace(stack, registries) > 0;
        }
        ResourceHandler<FluidResource> handler = fluidHandlerOf(stack);
        return handler != null && fluidSpaceOf(handler) > 0;
    }

    /** 物品态容器里是否装着流体，不是容器或为空时返回 {@code false}。 */
    static boolean hasFluid(ItemStack stack) {
        if (isOwnFluidTank(stack)) {
            HolderLookup.Provider registries = FluidItemRegistryAccess.get();
            return registries != null && !ownTankFluids(stack, registries).isEmpty();
        }
        ResourceHandler<FluidResource> handler = fluidHandlerOf(stack);
        return handler != null && !fluidContentsOf(handler).isEmpty();
    }

    /**
     * 判断物品是否该走「物品态储罐」流程，而不是「桶」流程。
     *
     * <p>两条路径的分界不是模组或物品白名单，而是容器结构：只有一格且容量不超过一桶的物品是桶
     * （原版桶、玻璃瓶，以及其它模组的流体桶都落在这一侧），容量超过一桶或拥有多格的才是储罐。</p>
     */
    static boolean isFluidTankItem(ItemStack stack) {
        if (isOwnFluidTank(stack)) {
            return true;
        }
        ResourceHandler<FluidResource> handler = fluidHandlerOf(stack);
        if (handler == null) {
            return false;
        }
        if (handler.size() > 1) {
            return true;
        }
        FluidResource resource = handler.getResource(0);
        return handler.getCapacityAsLong(0, resource) > FluidInstance.BUCKET_VOLUME;
    }

    /** 把物品态容器里的流体倒进仓储端口，容器是否留在指针上由 keepContainer 决定。 */
    static int pourTankIntoFluidPort(
        ServerPlayer player,
        StorageView view,
        ItemStack stack,
        boolean pourAll,
        boolean keepContainer
    ) {
        if (stack.isEmpty()) {
            return 0;
        }
        if (isOwnFluidTank(stack)) {
            return pourOwnTankIntoFluidPort(player, view, stack, pourAll, keepContainer);
        }
        UUID storageId = view.primary().getId();
        ItemStack single = stack.copyWithCount(1);
        ItemStacksResourceHandler holder = new ItemStacksResourceHandler(1);
        holder.set(0, ItemResource.of(single), 1);
        ResourceHandler<FluidResource> source =
            ItemAccess.forHandlerIndexStrict(holder, 0).getCapability(Capabilities.Fluid.ITEM);
        if (source == null) {
            return 0;
        }
        int budget = pourAll ? Integer.MAX_VALUE : FluidInstance.BUCKET_VOLUME;
        int poured = 0;
        List<FluidStack> moved = new ArrayList<>();
        // 部分模组的抽取单次只给一桶，需要反复抽到容器见底或端口存满
        for (int pass = 0; pass < 64 && poured < budget; pass++) {
            int before = poured;
            for (int index = 0; index < source.size() && poured < budget; index++) {
                FluidResource resource = source.getResource(index);
                int amount = source.getAmountAsInt(index);
                if (resource.isEmpty() || amount <= 0) {
                    continue;
                }
                FluidStack fluid = resource.toStack(amount);
                var acceptor = StoragePortManager.findAcceptor(storageId, fluid);
                if (acceptor == null) {
                    continue;
                }
                int want = Math.min(amount, budget - poured);
                try (Transaction transaction = Transaction.openRoot()) {
                    int extracted = source.extract(index, resource, want, transaction);
                    if (extracted <= 0) {
                        continue;
                    }
                    int inserted = acceptor.insert(resource, extracted, transaction);
                    if (inserted != extracted) {
                        continue;
                    }
                    transaction.commit();
                    moved.add(fluid.copyWithAmount(inserted));
                    poured += inserted;
                }
            }
            if (poured == before) {
                break;
            }
        }
        if (moved.isEmpty()) {
            return 0;
        }
        ItemStack result = holder.getResource(0).toStack(holder.getAmountAsInt(0));
        playBucketSound(player, moved.getFirst(), false, false);
        // 主动推一次内容变更，否则按住 Shift 连续倒时界面要等松手才刷新
        StorageQueryService.onContentsChanged(storageId);
        if (keepContainer) {
            if (stack.getCount() <= 1) {
                player.containerMenu.setCarried(result);
            } else {
                // 整叠容器共用同一份数据，只能拆出被倒的那一件：余下的原样退回背包
                ItemStack remaining = stack.copyWithCount(stack.getCount() - 1);
                if (!player.getInventory().add(remaining)) {
                    giveEmptiedContainerToStorage(view, player, remaining);
                }
                player.containerMenu.setCarried(result);
            }
        } else {
            giveEmptiedContainerToStorage(view, player, result);
            stack.shrink(1);
        }
        return moved.size();
    }

    static FluidOutcome fillTankFromStorage(
        ServerPlayer player,
        StorageView view,
        ItemStack carried,
        FluidStack fluid,
        boolean fillAll
    ) {
        if (carried.isEmpty()) {
            return FluidOutcome.failed(FluidNotice.NONE);
        }
        if (isOwnFluidTank(carried)) {
            return fillOwnTankFromStorage(player, view, carried, fluid, fillAll);
        }
        ItemStack single = carried.copyWithCount(1);
        ItemStacksResourceHandler holder = new ItemStacksResourceHandler(1);
        holder.set(0, ItemResource.of(single), 1);
        ResourceHandler<FluidResource> handler =
            ItemAccess.forHandlerIndexStrict(holder, 0).getCapability(Capabilities.Fluid.ITEM);
        if (handler == null) {
            AnvilCraft.LOGGER.warn("[取液] 容器没有流体能力: {}", carried);
            return FluidOutcome.failed(FluidNotice.NONE);
        }
        int space = fluidSpaceOf(handler);
        if (space <= 0) {
            AnvilCraft.LOGGER.warn("[取液] 容器没有空间: item={} handler size={} space={}", carried, handler.size(), space);
            return FluidOutcome.failed(FluidNotice.NONE);
        }
        UUID storageId = view.primary().getId();
        FluidEntry entry = StoragePortManager.find(storageId, fluid);
        if (entry == null) {
            AnvilCraft.LOGGER.warn("[取液] 仓储里找不到流体: {}", fluid);
            return FluidOutcome.failed(FluidNotice.NONE);
        }
        // 普通点击灌一桶；Shift 灌满时直接把端口取干，不再保留一桶兜底
        int available = fillAll ? entry.amount() : FluidInstance.BUCKET_VOLUME;
        int amount = Math.min(space, available);
        if (amount <= 0) {
            return FluidOutcome.failed(FluidNotice.NOT_ENOUGH);
        }
        FluidResource resource = FluidResource.of(entry.icon());
        try (Transaction transaction = Transaction.openRoot()) {
            int extracted = StoragePortManager.drain(storageId, entry.icon(), amount, transaction);
            if (extracted <= 0) {
                return FluidOutcome.failed(FluidNotice.NONE);
            }
            int remaining = extracted;
            for (int index = 0; index < handler.size() && remaining > 0; index++) {
                remaining -= handler.insert(index, resource, remaining, transaction);
            }
            if (remaining != 0) {
                return FluidOutcome.failed(FluidNotice.NOT_ENOUGH);
            }
            transaction.commit();
        }
        ItemStack filled = holder.getResource(0).toStack(holder.getAmountAsInt(0));
        if (carried.getCount() == 1) {
            // 单件时直接把指针上的容器换成灌好的那件，与装桶时把指针换成满桶一致
            player.inventoryMenu.setCarried(filled);
        } else {
            giveBucket(player, view, filled);
            carried.shrink(1);
        }
        playBucketSound(player, entry.icon(), true, false);
        return FluidOutcome.CHANGED;
    }

    static void forget(UUID playerId) {
        INVERTED_BUCKET_ACTION.remove(playerId);
    }

    static void reset() {
        INVERTED_BUCKET_ACTION.clear();
    }
}
