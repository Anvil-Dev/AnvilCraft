package dev.dubhe.anvilcraft.rpc;

import dev.dubhe.anvilcraft.api.StoragePortManager;
import dev.dubhe.anvilcraft.api.TerminalSessions;
import dev.dubhe.anvilcraft.init.item.ModComponents;
import dev.dubhe.anvilcraft.integration.polymorph.StoragePolymorphBridge;
import dev.dubhe.anvilcraft.item.TerminalItem;
import dev.dubhe.anvilcraft.recipe.sync.RecipesRecord;
import dev.dubhe.anvilcraft.rpc.StorageServerStub.CraftingSync;
import dev.dubhe.anvilcraft.rpc.StorageServerStub.InteractionResult;
import dev.dubhe.anvilcraft.rpc.StorageServerStub.TakeAllResult;
import dev.dubhe.anvilcraft.saved.storage.CraftingStorage;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.event.EventHooks;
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** 管理合成面板的输入、拾取、批量合成和选项同步。 */
final class StorageCraftingOps {
    private StorageCraftingOps() {
    }

    private static final int CRAFTING_TAKE_ALL_CHUNK = 64;
    private static final Map<TakeAllKey, TakeAllSession> CRAFTING_BATCHES = new HashMap<>();

    static final class CraftingTarget {
        final StorageView view;
        private final ServerPlayer player;
        private @Nullable ItemStack terminal;

        private CraftingTarget(StorageView view, ServerPlayer player, @Nullable ItemStack terminal) {
            this.view = view;
            this.player = player;
            this.terminal = terminal;
        }

        CraftingStorage read() {
            return this.terminal == null ? this.view.primary().getCrafting()
                : this.terminal.getOrDefault(ModComponents.CRAFTING, CraftingStorage.EMPTY);
        }

        void write(CraftingStorage crafting) {
            if (this.terminal == null) {
                this.view.primary().setCrafting(crafting);
            } else {
                this.terminal = TerminalItem.setCrafting(this.player, this.terminal, crafting);
                this.player.getInventory().setChanged();
            }
            this.player.inventoryMenu.broadcastChanges();
        }
    }

    static CraftingTarget resolveCraftingTarget(ServerPlayer player, long sourcePos) {
        StorageView view = StorageQueryService.getView(StorageQueryService.getAndClear(), player.getGameProfile().id(), sourcePos, true);
        ItemStack terminal = TerminalSessions.contains(player.getUUID(), sourcePos) ? TerminalSessions.terminal(player, sourcePos) : null;
        return new CraftingTarget(view, player, terminal);
    }

    static boolean carriesCraftingTerminal(CraftingTarget target) {
        return target.terminal != null && target.player.inventoryMenu.getCarried() == target.terminal;
    }

    private static ItemStack craftingInput(CraftingStorage state, int slot) {
        if (slot < 0 || slot > CraftingStorage.CRAFTING_GRID_SIZE) {
            throw new IllegalArgumentException("Invalid crafting slot: " + slot);
        }
        return slot == 0 ? state.stonecutterInput() : state.craftingInput().get(slot - 1);
    }

    static InteractionResult craftingQuickCraft(
        UUID playerId, long sourcePos, int button,
        IntList craftingSlots,
        IntList inventorySlots,
        ItemStack clientCarried
    ) {
        ServerPlayer player = StorageQueryService.getServerPlayer(playerId);
        final CraftingTarget target = resolveCraftingTarget(player, sourcePos);
        if (carriesCraftingTerminal(target)) {
            return new InteractionResult(player.inventoryMenu.getCarried(), false);
        }
        cancelCraftingBatch(playerId, sourcePos);
        ItemStack carried = player.hasInfiniteMaterials() ? clientCarried : player.containerMenu.getCarried();
        if (button < 0 || button > 2 || carried.isEmpty() || button == 2 && !player.hasInfiniteMaterials()) {
            return new InteractionResult(carried, false);
        }
        if (craftingSlots.size() > StorageQueryService.MAX_SYNC_SLOTS || inventorySlots.size() > StorageQueryService.MAX_SYNC_SLOTS) {
            throw new IllegalArgumentException("Too many crafting drag targets");
        }
        IntList targets = new IntArrayList();
        IntSet visited = new IntOpenHashSet();
        for (int slot : craftingSlots) {
            if (slot >= 0 && slot <= CraftingStorage.CRAFTING_GRID_SIZE && visited.add(slot)) {
                targets.add(slot);
            }
        }
        for (int slot : inventorySlots) {
            if (slot >= 0 && slot < Inventory.INVENTORY_SIZE && visited.add(slot + 10)) {
                targets.add(slot + 10);
            }
        }
        if (targets.isEmpty()) {
            return new InteractionResult(carried, false);
        }
        boolean clone = button == 2;
        int perSlot = switch (button) {
            case 0 -> carried.getCount() / targets.size();
            case 2 -> carried.getMaxStackSize();
            default -> 1;
        };
        ItemStack remaining = carried.copy();
        CraftingStorage crafting = target.read();
        boolean changed = false;
        boolean stoneAccepted = !player.level().recipeAccess().stonecutterRecipes().selectByInput(carried).entries().isEmpty();
        for (int targetSlot : targets) {
            if (!clone && remaining.isEmpty()) {
                break;
            }
            if (targetSlot == 0 && !stoneAccepted) {
                continue;
            }
            ItemStack current = targetSlot < 10 ? craftingInput(crafting, targetSlot)
                : player.getInventory().getItem(targetSlot - 10);
            if (!current.isEmpty() && !ItemStack.isSameItemSameComponents(current, carried)) {
                continue;
            }
            int room = carried.getMaxStackSize() - current.getCount();
            int placed = Math.min(room, clone ? perSlot : Math.min(perSlot, remaining.getCount()));
            if (placed <= 0) {
                continue;
            }
            ItemStack next = carried.copyWithCount(current.getCount() + placed);
            if (targetSlot < 10) {
                crafting = withCraftingInput(crafting, targetSlot, next);
            } else {
                player.getInventory().setItem(targetSlot - 10, next);
            }
            if (!clone) {
                remaining.shrink(placed);
            }
            changed = true;
        }
        if (!changed) {
            return new InteractionResult(carried, false);
        }
        target.write(crafting);
        player.getInventory().setChanged();
        player.containerMenu.setCarried(remaining);
        player.containerMenu.broadcastChanges();
        return new InteractionResult(remaining, true);
    }

    static InteractionResult craftingPickupAll(
        UUID playerId, long sourcePos, int slot,
        ItemStack clientCarried
    ) {
        ServerPlayer player = StorageQueryService.getServerPlayer(playerId);
        CraftingTarget target = resolveCraftingTarget(player, sourcePos);
        cancelCraftingBatch(playerId, sourcePos);
        ItemStack carried = player.containerMenu.getCarried();
        if (slot < 0 || slot > CraftingStorage.CRAFTING_GRID_SIZE) {
            return new InteractionResult(carried, false);
        }
        ItemStack current = craftingInput(target.read(), slot);
        if (!carried.isEmpty() && !current.isEmpty() && !ItemStack.isSameItemSameComponents(carried, current)) {
            return new InteractionResult(carried, false);
        }
        return collectCraftingInputs(target, slot, true);
    }

    static InteractionResult craftingPickupIntoCarried(
        UUID playerId, long sourcePos,
        ItemStack clientCarried
    ) {
        ServerPlayer player = StorageQueryService.getServerPlayer(playerId);
        CraftingTarget target = resolveCraftingTarget(player, sourcePos);
        cancelCraftingBatch(playerId, sourcePos);
        return collectCraftingInputs(target, -1, false);
    }

    static InteractionResult collectCraftingInputs(CraftingTarget target, int first, boolean includeInventory) {
        CraftingStorage state = target.read();
        ItemStack carried = target.player.containerMenu.getCarried();
        // 收集不创建物品，即使是创造玩家也不能用客户端旧快照替换服务端指针。
        ItemStack sample = carried;
        if (sample.isEmpty() && first >= 0) {
            sample = craftingInput(state, first);
        }
        if (sample.isEmpty()) {
            return new InteractionResult(carried, false);
        }
        int count = carried.getCount();
        int maximum = sample.getMaxStackSize();
        IntList order = new IntArrayList();
        if (first >= 0) {
            order.add(first);
        }
        for (int slot = 0; slot <= CraftingStorage.CRAFTING_GRID_SIZE; slot++) {
            if (slot != first) {
                order.add(slot);
            }
        }
        for (int slot : order) {
            if (count >= maximum) {
                break;
            }
            ItemStack current = craftingInput(state, slot);
            if (current.isEmpty() || !ItemStack.isSameItemSameComponents(current, sample)) {
                continue;
            }
            int take = Math.min(current.getCount(), maximum - count);
            state = withCraftingInput(state, slot, current.copyWithCount(current.getCount() - take));
            count += take;
        }
        if (includeInventory) {
            for (int slot = 0; slot < Inventory.INVENTORY_SIZE && count < maximum; slot++) {
                ItemStack current = target.player.getInventory().getItem(slot);
                if (current.isEmpty() || !ItemStack.isSameItemSameComponents(current, sample)) {
                    continue;
                }
                int take = Math.min(current.getCount(), maximum - count);
                target.player.getInventory().setItem(slot, current.copyWithCount(current.getCount() - take));
                count += take;
            }
        }
        if (count == carried.getCount()) {
            return new InteractionResult(carried, false);
        }
        carried = sample.copyWithCount(count);
        target.write(state);
        target.player.getInventory().setChanged();
        target.player.containerMenu.setCarried(carried);
        target.player.containerMenu.broadcastChanges();
        return new InteractionResult(carried, true);
    }

    private static CraftingStorage withCraftingInput(CraftingStorage state, int slot, ItemStack stack) {
        return slot == 0 ? state.withStonecutterInput(stack) : state.withCraftingSlot(slot - 1, stack);
    }

    static boolean craftingQuickMoveOut(UUID playerId, long sourcePos, int slot) {
        ServerPlayer player = StorageQueryService.getServerPlayer(playerId);
        CraftingTarget target = resolveCraftingTarget(player, sourcePos);
        cancelCraftingBatch(playerId, sourcePos);
        CraftingStorage state = target.read();
        ItemStack stack = craftingInput(state, slot);
        if (stack.isEmpty()) {
            return false;
        }
        int remaining = stack.getCount();
        try (Transaction transaction = Transaction.openRoot()) {
            ItemResource resource = ItemResource.of(stack);
            remaining -= PlayerInventoryWrapper.of(player).getMainSlots().insert(resource, remaining, transaction);
            if (remaining > 0) {
                remaining -= target.view.insert(resource, remaining, transaction);
            }
            if (remaining == stack.getCount()) {
                return false;
            }
            transaction.commit();
        }
        target.write(withCraftingInput(state, slot, stack.copyWithCount(remaining)));
        return true;
    }

    static InteractionResult craftingThrowSlot(UUID playerId, long sourcePos, int slot, boolean stack) {
        ServerPlayer player = StorageQueryService.getServerPlayer(playerId);
        CraftingTarget target = resolveCraftingTarget(player, sourcePos);
        cancelCraftingBatch(playerId, sourcePos);
        ItemStack carried = player.containerMenu.getCarried();
        if (!carried.isEmpty()) {
            return new InteractionResult(carried, false);
        }
        CraftingStorage state = target.read();
        ItemStack item = craftingInput(state, slot);
        if (item.isEmpty()) {
            return new InteractionResult(carried, false);
        }
        int amount = stack ? item.getCount() : 1;
        target.write(withCraftingInput(state, slot, item.copyWithCount(item.getCount() - amount)));
        player.drop(item.copyWithCount(amount), true, Prediction.SERVER_ONLY);
        player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
        return new InteractionResult(carried, true);
    }

    static InteractionResult craftingCloneSlot(UUID playerId, long sourcePos, int slot) {
        ServerPlayer player = StorageQueryService.getServerPlayer(playerId);
        CraftingTarget target = resolveCraftingTarget(player, sourcePos);
        ItemStack carried = player.containerMenu.getCarried();
        if (!player.isCreative() || !carried.isEmpty()) {
            return new InteractionResult(carried, false);
        }
        ItemStack item = craftingInput(target.read(), slot);
        if (item.isEmpty()) {
            return new InteractionResult(carried, false);
        }
        carried = item.copyWithCount(item.getMaxStackSize());
        player.containerMenu.setCarried(carried);
        player.containerMenu.broadcastChanges();
        return new InteractionResult(carried, true);
    }

    record CraftOperation(
        Identifier recipeId, ItemStack result, CraftingStorage next, List<ItemStack> remainders, boolean consumed,
        RecipeHolder<?> recipe, List<ItemStack> inputs
    ) {
    }

    static InteractionResult craftingTakeResult(UUID playerId, long sourcePos, boolean stonecutter, boolean shift) {
        ServerPlayer player = StorageQueryService.getServerPlayer(playerId);
        CraftingTarget target = resolveCraftingTarget(player, sourcePos);
        cancelCraftingBatch(playerId, sourcePos);
        CraftingStorage crafting = target.read();
        ItemStack carried = player.containerMenu.getCarried();
        CraftOperation operation = prepareCraftOperation(player, crafting, stonecutter, null);
        if (operation == null || operation.result.isEmpty()) {
            return new InteractionResult(carried, false).withCrafting(target.read());
        }
        ItemStack result = operation.result;
        int overflow = 0;
        if (!shift) {
            if (!carried.isEmpty() && (!ItemStack.isSameItemSameComponents(carried, result)
                || carried.getCount() + result.getCount() > carried.getMaxStackSize())) {
                return new InteractionResult(carried, false).withCrafting(target.read());
            }
            player.containerMenu.setCarried(result.copyWithCount(result.getCount() + carried.getCount()));
        } else {
            int inserted = placeCraftResult(target, result, crafting.toStorage());
            if (inserted == 0) {
                return new InteractionResult(carried, false).withCrafting(target.read());
            }
            overflow = result.getCount() - inserted;
        }
        // 先准备全部剩余物，再发放产物和写回输入；每个取出路径都只执行一次消耗。
        applyCraftOperation(target, operation, crafting.toStorage());
        if (overflow > 0) {
            player.drop(result.copyWithCount(overflow), false, Prediction.SERVER_ONLY);
        }
        int refilled = refillCrafting(target, crafting);
        player.getInventory().setChanged();
        player.containerMenu.broadcastChanges();
        return new InteractionResult(player.containerMenu.getCarried(), true, refilled).withCrafting(target.read());
    }

    /**
     * 按 Polymorph 中玩家的选择解析 ② 的合成配方；未安装 Polymorph 或玩家尚未选择时返回 null。
     *
     * <p>服务端所有「未显式指定配方」的解析都走这里，玩家在仓储界面切换冲突配方的结果
     * 才会真正生效。</p>
     */
    @Nullable
    private static RecipeHolder<CraftingRecipe> selectedCraftingRecipe(
        ServerPlayer player,
        CraftingInput input
    ) {
        if (input.isEmpty()) {
            return null;
        }
        RecipeHolder<?> selected = StoragePolymorphBridge.playerRecipe(
            player,
            player.containerMenu,
            input,
            player.level()
        );
        if (selected != null && selected.value() instanceof CraftingRecipe recipe) {
            return new RecipeHolder<>(selected.id(), recipe);
        }
        return null;
    }

    static @Nullable CraftOperation prepareCraftOperation(
        ServerPlayer player, CraftingStorage crafting, boolean stonecutter, @Nullable Identifier lockedId
    ) {
        if (stonecutter) {
            ItemStack input = crafting.stonecutterInput();
            if (input.isEmpty()) {
                return null;
            }
            var choices = player.level().recipeAccess().stonecutterRecipes().selectByInput(input).entries().stream()
                .flatMap(entry -> entry.recipe().recipe().stream()).toList();
            int selected = crafting.stonecutterSelected();
            if (selected < 0 || selected >= choices.size()) {
                return null;
            }
            Identifier recipeId = choices.get(selected).id().identifier();
            if (lockedId != null && !lockedId.equals(recipeId)) {
                return null;
            }
            ItemStack result = choices.get(selected).value().assemble(new SingleRecipeInput(input));
            return new CraftOperation(recipeId, result,
                crafting.withStonecutterInput(input.copyWithCount(input.getCount() - 1)), List.of(), true,
                choices.get(selected), List.of(input.copy()));
        }
        var positioned = CraftingInput.ofPositioned(3, 3, crafting.craftingInput());
        var input = positioned.input();
        @Nullable RecipeHolder<?> holder;
        if (lockedId == null) {
            List<RecipeHolder<CraftingRecipe>> matches = RecipesRecord.getRecipes(player.level())
                .getRecipesFor(RecipeType.CRAFTING, input, player.level()).toList();
            // 只有一个匹配配方时不存在冲突，无需向 Polymorph 询问
            holder = matches.size() > 1 ? selectedCraftingRecipe(player, input) : null;
            if (holder == null && !matches.isEmpty()) {
                holder = matches.getFirst();
            }
        } else {
            holder = player.level().getServer().getRecipeManager().recipeMap()
                .byKey(ResourceKey.create(Registries.RECIPE, lockedId));
        }
        if (holder == null || !(holder.value() instanceof CraftingRecipe recipe)) {
            return null;
        }
        if (lockedId != null && !recipe.matches(input, player.level())) {
            return null;
        }
        ItemStack result;
        List<ItemStack> remaining;
        final var previousPlayer = CommonHooks.getCraftingPlayer();
        CommonHooks.setCraftingPlayer(player);
        try {
            result = recipe.assemble(input);
            remaining = recipe.getRemainingItems(input);
        } finally {
            CommonHooks.setCraftingPlayer(previousPlayer);
        }
        if (result.isEmpty()) {
            return null;
        }
        List<ItemStack> grid = new ArrayList<>(crafting.craftingInput());
        List<ItemStack> overflow = new ArrayList<>();
        boolean consumed = false;
        for (int row = 0; row < input.height(); row++) {
            for (int column = 0; column < input.width(); column++) {
                int slot = column + positioned.left() + (row + positioned.top()) * 3;
                ItemStack current = grid.get(slot);
                if (current.isEmpty()) {
                    continue;
                }
                ItemStack next = current.copyWithCount(current.getCount() - 1);
                int index = column + row * input.width();
                ItemStack remainder = index < remaining.size() ? remaining.get(index).copy() : ItemStack.EMPTY;
                if (!remainder.isEmpty()) {
                    if (next.isEmpty()) {
                        next = remainder;
                    } else if (ItemStack.isSameItemSameComponents(next, remainder)) {
                        next.grow(remainder.getCount());
                    } else {
                        overflow.add(remainder);
                    }
                }
                grid.set(slot, next);
                consumed |= !ItemStack.isSameItemSameComponents(current, next) || current.getCount() != next.getCount();
            }
        }
        return new CraftOperation(holder.id().identifier(), result, crafting.withCraftingInput(grid), overflow, consumed,
            holder, crafting.craftingInput().stream().map(ItemStack::copy).toList());
    }

    static void applyCraftOperation(CraftingTarget target, CraftOperation operation, boolean storageFirst) {
        ServerPlayer player = target.player;
        operation.result.onCraftedBy(player, operation.result.getCount());
        if (operation.recipe.value() instanceof CraftingRecipe) {
            EventHooks.firePlayerCraftingEvent(player, operation.result, new SimpleContainer(operation.inputs.toArray(ItemStack[]::new)));
        }
        player.triggerRecipeCrafted(operation.recipe, operation.inputs);
        if (!operation.recipe.value().isSpecial()) {
            player.awardRecipes(List.of(operation.recipe));
        }
        if (operation.consumed) {
            target.write(operation.next);
        }
        for (ItemStack remainder : operation.remainders) {
            returnCraftingStack(target, remainder, storageFirst);
        }
    }

    private record TakeAllKey(UUID player, long sourcePos) {
    }

    private record TakeAllSession(
        UUID storageId, Identifier dimension, Identifier recipeId, boolean stonecutter,
        int remaining, CraftingStorage template, CraftingStorage expected
    ) {
    }

    static int craftBudget(ItemStack result, int multiplier) {
        long batches = Math.max(1, result.getMaxStackSize() / Math.max(1, result.getCount()));
        return (int) Math.min(Integer.MAX_VALUE, batches * Math.max(1L, multiplier));
    }

    private static boolean sameCraftingState(CraftingStorage left, CraftingStorage right) {
        if (left.autoFill() != right.autoFill() || left.toStorage() != right.toStorage()
            || left.stonecutterSelected() != right.stonecutterSelected()
            || !ItemStack.matches(left.stonecutterInput(), right.stonecutterInput())) {
            return false;
        }
        for (int slot = 0; slot < CraftingStorage.CRAFTING_GRID_SIZE; slot++) {
            if (!ItemStack.matches(left.craftingInput().get(slot), right.craftingInput().get(slot))) {
                return false;
            }
        }
        return true;
    }

    private static CraftingStorage copyCraftingState(CraftingStorage state) {
        return state.withStonecutterInput(state.stonecutterInput().copy())
            .withCraftingInput(state.craftingInput().stream().map(ItemStack::copy).toList());
    }

    static void cancelCraftingBatch(UUID player, long sourcePos) {
        CRAFTING_BATCHES.remove(new TakeAllKey(player, sourcePos));
    }

    static TakeAllResult craftingTakeAll(UUID playerId, long sourcePos, boolean stonecutter, int multiplier) {
        ServerPlayer player = StorageQueryService.getServerPlayer(playerId);
        CraftingTarget target = resolveCraftingTarget(player, sourcePos);
        TakeAllKey key = new TakeAllKey(playerId, sourcePos);
        TakeAllSession session = CRAFTING_BATCHES.remove(key);
        CraftingStorage initial = target.read();
        if (session != null && (session.stonecutter != stonecutter
            || !session.storageId.equals(target.view.primary().getId())
            || !session.dimension.equals(player.level().dimension().identifier())
            || !sameCraftingState(session.expected, initial))) {
            return new TakeAllResult(player.containerMenu.getCarried(), false, true, 0);
        }
        CraftingStorage template = session == null ? copyCraftingState(initial) : session.template;
        Identifier lockedId = session == null ? null : session.recipeId;
        int remaining = session == null ? -1 : session.remaining;
        boolean changed = false;
        int refilled = 0;
        for (int iteration = 0; iteration < CRAFTING_TAKE_ALL_CHUNK; iteration++) {
            CraftingStorage crafting = target.read();
            CraftOperation operation = prepareCraftOperation(player, crafting, stonecutter, lockedId);
            if (operation == null || operation.result.isEmpty()) {
                int filled = refillCrafting(target, template);
                refilled |= filled;
                if (filled != 0) {
                    continue;
                }
                return finishCraftingBatch(player, changed, true, refilled);
            }
            if (lockedId == null) {
                lockedId = operation.recipeId;
                if (template.autoFill()) {
                    remaining = craftBudget(operation.result, multiplier);
                }
            }
            int inserted = placeBatchCraftResult(target, operation.result, crafting.toStorage());
            if (inserted == 0) {
                return finishCraftingBatch(player, changed, true, refilled);
            }
            applyCraftOperation(target, operation, crafting.toStorage());
            changed = true;
            if (inserted < operation.result.getCount()) {
                player.drop(operation.result.copyWithCount(operation.result.getCount() - inserted), false, Prediction.SERVER_ONLY);
                return finishCraftingBatch(player, true, true, refilled);
            }
            if (!operation.consumed) {
                return finishCraftingBatch(player, true, true, refilled);
            }
            // 预算结束时也恢复已耗尽的模板槽，避免桶、瓶等剩余物覆盖下一次点击的补料模板。
            refilled |= refillCrafting(target, template);
            if (remaining > 0 && --remaining == 0) {
                return finishCraftingBatch(player, true, true, refilled);
            }
            CraftingStorage after = target.read();
            if (stonecutter ? after.stonecutterInput().isEmpty() : after.craftingInput().stream().allMatch(ItemStack::isEmpty)) {
                return finishCraftingBatch(player, true, true, refilled);
            }
        }
        if (lockedId != null) {
            CRAFTING_BATCHES.put(key, new TakeAllSession(target.view.primary().getId(), player.level().dimension().identifier(),
                lockedId, stonecutter, remaining, template, copyCraftingState(target.read())));
        }
        return finishCraftingBatch(player, changed, false, refilled);
    }

    private static TakeAllResult finishCraftingBatch(ServerPlayer player, boolean changed, boolean done, int refilled) {
        if (changed) {
            player.getInventory().setChanged();
        }
        player.containerMenu.broadcastChanges();
        return new TakeAllResult(player.containerMenu.getCarried(), changed, done, refilled);
    }

    static int placeBatchCraftResult(CraftingTarget target, ItemStack result, boolean storageFirst) {
        if (storageFirst) {
            return placeCraftResult(target, result, true);
        }
        ItemResource resource = ItemResource.of(result);
        try (Transaction transaction = Transaction.openRoot()) {
            int remaining = result.getCount()
                - PlayerInventoryWrapper.of(target.player).getMainSlots().insert(resource, result.getCount(), transaction);
            ItemStack carried = target.player.containerMenu.getCarried();
            if (remaining > 0 && (carried.isEmpty() || ItemStack.isSameItemSameComponents(carried, result))) {
                remaining -= CarriedSlotWrapper.of(target.player.containerMenu).insert(resource, remaining, transaction);
            }
            if (remaining != 0) {
                return 0;
            }
            transaction.commit();
        }
        return result.getCount();
    }

    static InteractionResult craftingThrowResult(UUID playerId, long sourcePos, boolean stonecutter, boolean stack) {
        ServerPlayer player = StorageQueryService.getServerPlayer(playerId);
        CraftingTarget target = resolveCraftingTarget(player, sourcePos);
        cancelCraftingBatch(playerId, sourcePos);
        if (!player.containerMenu.getCarried().isEmpty()) {
            return new InteractionResult(player.containerMenu.getCarried(), false);
        }
        CraftingStorage template = target.read();
        @Nullable Identifier lockedId = null;
        boolean changed = false;
        int refilled = 0;
        int limit = 1;
        for (int performed = 0; performed < limit; performed++) {
            CraftOperation operation = prepareCraftOperation(player, target.read(), stonecutter, lockedId);
            if (operation == null || operation.result.isEmpty()) {
                break;
            }
            if (lockedId == null) {
                lockedId = operation.recipeId;
                if (stack) {
                    limit = Math.min(CRAFTING_TAKE_ALL_CHUNK, craftBudget(operation.result, 1));
                }
            }
            player.drop(operation.result.copy(), true, Prediction.SERVER_ONLY);
            applyCraftOperation(target, operation, template.toStorage());
            changed = true;
            if (!operation.consumed) {
                break;
            }
            refilled |= refillCrafting(target, template);
        }
        if (changed) {
            player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
            player.getInventory().setChanged();
            player.containerMenu.broadcastChanges();
        }
        return new InteractionResult(player.containerMenu.getCarried(), changed, refilled);
    }

    static int placeCraftResult(CraftingTarget target, ItemStack result, boolean storageFirst) {
        ItemResource resource = ItemResource.of(result);
        int remaining = result.getCount();
        try (Transaction transaction = Transaction.openRoot()) {
            if (storageFirst) {
                remaining -= target.view.insert(resource, remaining, transaction);
            }
            remaining -= PlayerInventoryWrapper.of(target.player).getMainSlots().insert(resource, remaining, transaction);
            if (remaining > 0) {
                ItemStack carried = target.player.containerMenu.getCarried();
                if (carried.isEmpty() || ItemStack.isSameItemSameComponents(carried, result)) {
                    int room = result.getMaxStackSize() - carried.getCount();
                    if (remaining <= room) {
                        remaining -= CarriedSlotWrapper.of(target.player.containerMenu).insert(resource, remaining, transaction);
                    }
                }
            }
            if (!storageFirst && remaining > 0) {
                remaining -= target.view.insert(resource, remaining, transaction);
            }
            if (remaining == result.getCount()) {
                return 0;
            }
            transaction.commit();
        }
        return result.getCount() - remaining;
    }

    static void returnCraftingStack(CraftingTarget target, ItemStack stack, boolean storageFirst) {
        if (stack.isEmpty()) {
            return;
        }
        ItemResource resource = ItemResource.of(stack);
        int remaining = stack.getCount();
        try (Transaction transaction = Transaction.openRoot()) {
            if (storageFirst) {
                remaining -= target.view.insert(resource, remaining, transaction);
            }
            remaining -= PlayerInventoryWrapper.of(target.player).getMainSlots().insert(resource, remaining, transaction);
            if (!storageFirst && remaining > 0) {
                remaining -= target.view.insert(resource, remaining, transaction);
            }
            transaction.commit();
        }
        if (remaining > 0) {
            target.player.drop(stack.copyWithCount(remaining), false, Prediction.SERVER_ONLY);
        }
    }

    static int refillCrafting(CraftingTarget target, CraftingStorage template) {
        if (!template.autoFill()) {
            return 0;
        }
        final CraftingStorage before = target.read();
        CraftingStorage current = before;
        int mask = 0;
        if (!template.stonecutterInput().isEmpty() && current.stonecutterInput().isEmpty()
            && takeCraftingMaterial(target, template.stonecutterInput())) {
            current = current.withStonecutterInput(template.stonecutterInput().copyWithCount(1));
            mask |= 1;
        }
        for (int slot = 0; slot < CraftingStorage.CRAFTING_GRID_SIZE; slot++) {
            ItemStack wanted = template.craftingInput().get(slot);
            if (wanted.isEmpty()) {
                continue;
            }
            ItemStack present = current.craftingInput().get(slot);
            if (!present.isEmpty() && !ItemStack.isSameItemSameComponents(present, wanted)) {
                returnCraftingStack(target, present, false);
                current = current.withCraftingSlot(slot, ItemStack.EMPTY);
                present = ItemStack.EMPTY;
            }
            if (present.isEmpty() && takeCraftingMaterial(target, wanted)) {
                current = current.withCraftingSlot(slot, wanted.copyWithCount(1));
                mask |= 1 << (slot + 1);
            }
        }
        if (current != before) {
            target.write(current);
        }
        return mask;
    }

    static boolean takeCraftingMaterial(CraftingTarget target, ItemStack wanted) {
        try (Transaction transaction = Transaction.openRoot()) {
            if (!takeCraftingMaterial(target, wanted, transaction)) {
                return false;
            }
            transaction.commit();
            return true;
        }
    }

    static boolean takeCraftingMaterial(CraftingTarget target, ItemStack wanted, Transaction parent) {
        var resource = ItemResource.of(wanted);
        try (Transaction transaction = Transaction.open(parent)) {
            if (extractCraftingMaterial(target, resource, transaction)) {
                transaction.commit();
                return true;
            }
            FluidStack fluid = FluidUtil.getFirstStackContained(wanted);
            ItemStack empty = StorageFluidOps.emptyContainerOf(wanted, transaction);
            if (fluid.isEmpty() || empty.isEmpty()) {
                return false;
            }
            var single = new ItemStacksResourceHandler(1);
            single.set(0, ItemResource.of(empty), 1);
            var handler = ItemAccess.forHandlerIndexStrict(single, 0).getCapability(Capabilities.Fluid.ITEM);
            if (handler == null || handler.insert(FluidResource.of(fluid), fluid.getAmount(), transaction) != fluid.getAmount()
                || !single.getResource(0).equals(resource)
                || !extractCraftingMaterial(target, ItemResource.of(empty), transaction)
                || StoragePortManager.drain(target.view.primary().getId(), fluid, fluid.getAmount(), transaction) != fluid.getAmount()) {
                return false;
            }
            transaction.commit();
            return true;
        }
    }

    static boolean extractCraftingMaterial(CraftingTarget target, ItemResource resource, Transaction transaction) {
        var inventory = PlayerInventoryWrapper.of(target.player);
        for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
            if (target.terminal != null && target.player.getInventory().getItem(slot) == target.terminal) {
                continue;
            }
            if (inventory.extract(slot, resource, 1, transaction) == 1) {
                return true;
            }
        }
        return target.view.extractByResource(resource, 1, transaction) == 1;
    }

    static boolean craftingClear(UUID playerId, long sourcePos, boolean toStorage) {
        ServerPlayer player = StorageQueryService.getServerPlayer(playerId);
        CraftingTarget target = resolveCraftingTarget(player, sourcePos);
        cancelCraftingBatch(playerId, sourcePos);
        CraftingStorage crafting = target.read();
        StorageView view = target.view;
        List<ItemStack> remaining = new ArrayList<>(CraftingStorage.CRAFTING_GRID_SIZE + 1);
        remaining.add(crafting.stonecutterInput());
        remaining.addAll(crafting.craftingInput());
        boolean changed = false;
        try (Transaction transaction = Transaction.openRoot()) {
            for (int slot = 0; slot < remaining.size(); slot++) {
                ItemStack stack = remaining.get(slot);
                if (stack.isEmpty()) {
                    continue;
                }
                ItemResource resource = ItemResource.of(stack);
                int inserted = toStorage
                    ? view.insert(resource, stack.getCount(), transaction)
                    : PlayerInventoryWrapper.of(player).getMainSlots().insert(resource, stack.getCount(), transaction);
                if (inserted > 0) {
                    int rest = stack.getCount() - inserted;
                    remaining.set(slot, rest == 0 ? ItemStack.EMPTY : stack.copyWithCount(rest));
                    changed = true;
                }
            }
            if (!changed) {
                return false;
            }
            transaction.commit();
        }
        target.write(crafting.withStonecutterInput(remaining.removeFirst()).withCraftingInput(List.copyOf(remaining)));
        return true;
    }

    static boolean craftingAvailable(UUID playerId, long sourcePos) {
        return StorageQueryService.getView(StorageQueryService.getAndClear(), playerId, sourcePos, true).craftingAvailable();
    }

    static boolean craftingUnlock(UUID playerId, long sourcePos) {
        return StorageQueryService.getView(StorageQueryService.getAndClear(), playerId, sourcePos, true).unlockCrafting();
    }

    static CraftingSync craftingGet(UUID playerId, long sourcePos) {
        ServerPlayer player = StorageQueryService.getServerPlayer(playerId);
        CraftingStorage crafting = resolveCraftingTarget(player, sourcePos).read();
        RecipeHolder<?> selected = StoragePolymorphBridge.selectedRecipe(player);
        return new CraftingSync(
            crafting,
            Optional.ofNullable(selected == null ? null : selected.id().identifier())
        );
    }

    static void craftingSelect(UUID playerId, long sourcePos, int index) {
        CraftingTarget target = resolveCraftingTarget(StorageQueryService.getServerPlayer(playerId), sourcePos);
        cancelCraftingBatch(playerId, sourcePos);
        target.write(target.read().withStonecutterSelected(index));
    }

    static void craftingSetOptions(UUID playerId, long sourcePos, boolean autoFill, boolean toStorage) {
        CraftingTarget target = resolveCraftingTarget(StorageQueryService.getServerPlayer(playerId), sourcePos);
        cancelCraftingBatch(playerId, sourcePos);
        target.write(target.read().withAutoFill(autoFill).withToStorage(toStorage));
    }

    static void craftingSetLastOpened(UUID playerId, long sourcePos, boolean opened) {
        CraftingTarget target = resolveCraftingTarget(StorageQueryService.getServerPlayer(playerId), sourcePos);
        if (!opened) {
            cancelCraftingBatch(playerId, sourcePos);
        }
        target.write(target.read().withLastOpened(opened));
    }

    static void forget(UUID playerId) {
        CRAFTING_BATCHES.keySet().removeIf(key -> key.player().equals(playerId));
    }

    static void reset() {
        CRAFTING_BATCHES.clear();
    }
}
