package dev.dubhe.anvilcraft.rpc;

import dev.dubhe.anvilcraft.rpc.StorageCraftingOps.CraftOperation;
import dev.dubhe.anvilcraft.rpc.StorageCraftingOps.CraftingTarget;
import dev.dubhe.anvilcraft.rpc.StorageServerStub.CraftDestination;
import dev.dubhe.anvilcraft.rpc.StorageServerStub.InteractionResult;
import dev.dubhe.anvilcraft.rpc.StorageServerStub.RecipeCraftRequest;
import dev.dubhe.anvilcraft.saved.storage.CraftingStorage;
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.transfer.item.CarriedSlotWrapper;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.PlayerInventoryWrapper;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.jspecify.annotations.Nullable;

import java.util.Collections;
import java.util.List;
import java.util.UUID;

/** 处理配方转移、材料检查和整轮合成事务。 */
final class StorageRecipeOps {
    private StorageRecipeOps() {
    }

    private static final int MAX_RECIPE_CRAFT_BATCHES = Inventory.INVENTORY_SIZE * Item.ABSOLUTE_MAX_STACK_SIZE;

    static boolean craftingTransfer(
        UUID playerId, long sourcePos, boolean stonecutter, boolean maxTransfer,
        List<ItemStack> inputs,
        ItemStack stonecutterResult,
        IntList requestedCounts
    ) {
        ServerPlayer player = StorageQueryService.getServerPlayer(playerId);
        final CraftingTarget target = StorageCraftingOps.resolveCraftingTarget(player, sourcePos);
        if (!target.view.craftingAvailable()) {
            return false;
        }
        if (inputs.isEmpty() || inputs.size() > CraftingStorage.CRAFTING_GRID_SIZE
            || requestedCounts.size() > CraftingStorage.CRAFTING_GRID_SIZE) {
            return false;
        }
        int rounds = 0;
        int selected = 0;
        if (stonecutter) {
            ItemStack wanted = inputs.getFirst();
            if (wanted.isEmpty()) {
                return false;
            }
            var recipes = player.level().recipeAccess().stonecutterRecipes().selectByInput(wanted).entries();
            if (recipes.isEmpty()) {
                return false;
            }
            for (int i = 0; i < recipes.size(); i++) {
                var recipe = recipes.get(i).recipe().recipe();
                if (recipe.isPresent() && ItemStack.isSameItemSameComponents(
                    recipe.get().value().assemble(new SingleRecipeInput(wanted)), stonecutterResult)) {
                    selected = i;
                    break;
                }
            }
            rounds = maxTransfer ? wanted.getMaxStackSize() : 1;
        } else {
            for (int i = 0; i < requestedCounts.size(); i++) {
                int count = requestedCounts.getInt(i);
                ItemStack wanted = i < inputs.size() ? inputs.get(i) : ItemStack.EMPTY;
                if (count < 0 || count > (wanted.isEmpty() ? 0 : wanted.getMaxStackSize())) {
                    return false;
                }
                if (count > 0) {
                    rounds = Math.max(rounds, maxTransfer ? wanted.getMaxStackSize() / count : 1);
                }
            }
            if (rounds == 0) {
                return false;
            }
        }
        StorageCraftingOps.cancelCraftingBatch(playerId, sourcePos);
        CraftingStorage before = target.read();
        final boolean cleared = !before.stonecutterInput().isEmpty() || before.craftingInput().stream().anyMatch(stack -> !stack.isEmpty());
        StorageCraftingOps.returnCraftingStack(target, before.stonecutterInput(), true);
        for (ItemStack stack : before.craftingInput()) {
            StorageCraftingOps.returnCraftingStack(target, stack, true);
        }
        CraftingStorage current = before.withStonecutterInput(ItemStack.EMPTY)
            .withCraftingInput(Collections.nCopies(CraftingStorage.CRAFTING_GRID_SIZE, ItemStack.EMPTY));
        target.write(current);
        boolean changed = cleared;
        for (int round = 0; round < rounds; round++) {
            CraftingStorage next = transferCraftingRound(target, current, stonecutter, inputs, requestedCounts);
            if (next == current) {
                break;
            }
            current = next;
            changed = true;
        }
        if (stonecutter) {
            current = current.withStonecutterSelected(selected);
        }
        target.write(current);
        player.getInventory().setChanged();
        return changed;
    }

    private static int transferCount(boolean stonecutter, IntList counts, int slot) {
        if (stonecutter) {
            return 1;
        }
        return slot < counts.size() ? counts.getInt(slot) : 0;
    }

    private static CraftingStorage transferCraftingRound(
        CraftingTarget target, CraftingStorage current, boolean stonecutter, List<ItemStack> inputs, IntList counts
    ) {
        try (Transaction transaction = Transaction.openRoot()) {
            CraftingStorage next = current;
            for (int i = 0; i < (stonecutter ? 1 : inputs.size()); i++) {
                ItemStack wanted = inputs.get(i);
                int requested = transferCount(stonecutter, counts, i);
                if (wanted.isEmpty() || requested == 0) {
                    continue;
                }
                ItemStack present = stonecutter ? current.stonecutterInput() : current.craftingInput().get(i);
                if (requested > wanted.getMaxStackSize() - present.getCount()) {
                    continue;
                }
                for (int amount = 0; amount < requested; amount++) {
                    if (!StorageCraftingOps.takeCraftingMaterial(target, wanted, transaction)) {
                        return current;
                    }
                }
                ItemStack placed = wanted.copyWithCount(present.getCount() + requested);
                next = stonecutter ? next.withStonecutterInput(placed) : next.withCraftingSlot(i, placed);
            }
            if (next == current) {
                return current;
            }
            transaction.commit();
            return next;
        }
    }

    private static @Nullable CraftingStorage buildCraftingRound(
        CraftingTarget target,
        CraftingStorage current,
        boolean stonecutter,
        List<ItemStack> inputs,
        IntList counts,
        Transaction transaction
    ) {
        CraftingStorage next = current;
        for (int i = 0; i < (stonecutter ? 1 : inputs.size()); i++) {
            ItemStack wanted = inputs.get(i);
            int requested = transferCount(stonecutter, counts, i);
            if (wanted.isEmpty() || requested == 0) {
                continue;
            }
            ItemStack present = stonecutter ? current.stonecutterInput() : current.craftingInput().get(i);
            if (
                !present.isEmpty() && !ItemStack.isSameItemSameComponents(present, wanted)
                || requested > wanted.getMaxStackSize() - present.getCount()
            ) {
                return null;
            }
            for (int amount = 0; amount < requested; amount++) {
                if (!StorageCraftingOps.takeCraftingMaterial(target, wanted, transaction)) {
                    return null;
                }
            }
            ItemStack placed = wanted.copyWithCount(present.getCount() + requested);
            next = stonecutter ? next.withStonecutterInput(placed) : next.withCraftingSlot(i, placed);
        }
        return next == current ? null : next;
    }

    private static @Nullable CraftOperation tryExecuteCraftRound(
        ServerPlayer player,
        CraftingTarget target,
        CraftingStorage emptyState,
        RecipeCraftRequest request,
        List<ItemStack> inputs,
        IntList counts,
        boolean toCursor,
        @Nullable Identifier lockedId
    ) {
        try (Transaction transaction = Transaction.openRoot()) {
            CraftingStorage roundState = buildCraftingRound(
                target,
                emptyState,
                request.stonecutter(),
                inputs,
                counts,
                transaction
            );
            if (roundState == null) {
                return null;
            }
            CraftOperation operation = StorageCraftingOps.prepareCraftOperation(player, roundState, request.stonecutter(), lockedId);
            if (operation == null || operation.result().isEmpty()) {
                return null;
            }
            ItemResource resultResource = ItemResource.of(operation.result());
            if (toCursor) {
                ItemStack carried = player.containerMenu.getCarried();
                if (
                    !carried.isEmpty()
                    && (
                        !ItemStack.isSameItemSameComponents(carried, operation.result())
                        || carried.getCount() + operation.result().getCount() > operation.result().getMaxStackSize()
                    )
                ) {
                    return null;
                }
                if (
                    CarriedSlotWrapper.of(player.containerMenu)
                        .insert(resultResource, operation.result().getCount(), transaction)
                    != operation.result().getCount()
                ) {
                    return null;
                }
            } else if (
                PlayerInventoryWrapper.of(player).getMainSlots()
                    .insert(resultResource, operation.result().getCount(), transaction)
                != operation.result().getCount()
            ) {
                return null;
            }
            transaction.commit();
            return operation;
        }
    }

    private static CraftingStorage clearCraftingInputsToStorage(
        CraftingTarget target,
        CraftingStorage before,
        int selected,
        boolean stonecutter
    ) {
        StorageCraftingOps.returnCraftingStack(target, before.stonecutterInput(), true);
        for (ItemStack stack : before.craftingInput()) {
            StorageCraftingOps.returnCraftingStack(target, stack, true);
        }
        CraftingStorage emptyState = before.withStonecutterInput(ItemStack.EMPTY)
            .withCraftingInput(Collections.nCopies(CraftingStorage.CRAFTING_GRID_SIZE, ItemStack.EMPTY));
        if (stonecutter) {
            emptyState = emptyState.withStonecutterSelected(selected);
        }
        target.write(emptyState);
        return emptyState;
    }

    static InteractionResult craftingExecuteRecipe(UUID playerId, long sourcePos, RecipeCraftRequest request) {
        ServerPlayer player = StorageQueryService.getServerPlayer(playerId);
        CraftingTarget target = StorageCraftingOps.resolveCraftingTarget(player, sourcePos);
        ItemStack currentCarried = player.containerMenu.getCarried();
        if (
            StorageCraftingOps.carriesCraftingTerminal(target)
            || !target.view.craftingAvailable()
            || request.maxBatches() <= 0
        ) {
            return new InteractionResult(currentCarried.copy(), false).withCrafting(target.read());
        }
        List<ItemStack> inputs = request.inputs();
        IntList counts = request.requestedCounts();
        if (
            inputs.isEmpty()
            || inputs.size() > CraftingStorage.CRAFTING_GRID_SIZE
            || counts.size() > CraftingStorage.CRAFTING_GRID_SIZE
        ) {
            return new InteractionResult(currentCarried.copy(), false).withCrafting(target.read());
        }
        int maxGridRounds;
        int selected = 0;
        if (request.stonecutter()) {
            ItemStack wanted = inputs.getFirst();
            if (wanted.isEmpty()) {
                return new InteractionResult(currentCarried.copy(), false).withCrafting(target.read());
            }
            var recipes = player.level().recipeAccess().stonecutterRecipes().selectByInput(wanted).entries();
            if (recipes.isEmpty()) {
                return new InteractionResult(currentCarried.copy(), false).withCrafting(target.read());
            }
            int matched = -1;
            for (int i = 0; i < recipes.size(); i++) {
                var recipe = recipes.get(i).recipe().recipe();
                if (
                    recipe.isPresent()
                    && ItemStack.isSameItemSameComponents(
                        recipe.get().value().assemble(new SingleRecipeInput(wanted)),
                        request.stonecutterResult()
                    )
                ) {
                    matched = i;
                    break;
                }
            }
            if (matched < 0 && (!request.stonecutterResult().isEmpty() || request.destination() != CraftDestination.GRID)) {
                return new InteractionResult(currentCarried.copy(), false).withCrafting(target.read());
            }
            selected = Math.max(0, matched);
            maxGridRounds = Math.min(request.maxBatches(), wanted.getMaxStackSize());
        } else {
            maxGridRounds = request.maxBatches();
            boolean hasInput = false;
            for (int i = 0; i < counts.size(); i++) {
                int count = counts.getInt(i);
                ItemStack wanted = i < inputs.size() ? inputs.get(i) : ItemStack.EMPTY;
                if (count < 0 || count > (wanted.isEmpty() ? 0 : wanted.getMaxStackSize())) {
                    return new InteractionResult(currentCarried.copy(), false).withCrafting(target.read());
                }
                if (count > 0) {
                    hasInput = true;
                    maxGridRounds = Math.min(maxGridRounds, wanted.getMaxStackSize() / count);
                }
            }
            if (!hasInput || maxGridRounds <= 0) {
                return new InteractionResult(currentCarried.copy(), false).withCrafting(target.read());
            }
        }
        StorageCraftingOps.cancelCraftingBatch(playerId, sourcePos);
        CraftingStorage before = target.read();
        boolean hadGridItems = !before.stonecutterInput().isEmpty()
            || before.craftingInput().stream().anyMatch(stack -> !stack.isEmpty());
        if (request.destination() == CraftDestination.GRID) {
            CraftingStorage current = clearCraftingInputsToStorage(
                target,
                before,
                selected,
                request.stonecutter()
            );
            boolean placed = false;
            for (int round = 0; round < maxGridRounds; round++) {
                try (Transaction transaction = Transaction.openRoot()) {
                    CraftingStorage next = buildCraftingRound(
                        target,
                        current,
                        request.stonecutter(),
                        inputs,
                        counts,
                        transaction
                    );
                    if (next == null) {
                        break;
                    }
                    transaction.commit();
                    current = next;
                    placed = true;
                }
            }
            target.write(current);
            if (hadGridItems || placed) {
                player.getInventory().setChanged();
                player.containerMenu.broadcastChanges();
            }
            return new InteractionResult(player.containerMenu.getCarried().copy(), hadGridItems || placed).withCrafting(target.read());
        }
        CraftingStorage emptyState = before.withStonecutterInput(ItemStack.EMPTY)
            .withCraftingInput(Collections.nCopies(CraftingStorage.CRAFTING_GRID_SIZE, ItemStack.EMPTY));
        if (request.stonecutter()) {
            emptyState = emptyState.withStonecutterSelected(selected);
        }
        boolean toCursor = request.destination() == CraftDestination.CURSOR;
        if (toCursor && player.hasInfiniteMaterials()) {
            player.containerMenu.setCarried(request.clientCarried().copy());
        }
        int limit = toCursor ? 1 : Math.min(request.maxBatches(), MAX_RECIPE_CRAFT_BATCHES);
        @Nullable Identifier lockedId = null;
        boolean cleared = false;
        boolean crafted = false;
        for (int performed = 0; performed < limit; performed++) {
            boolean missingDirectMaterials;
            try (Transaction check = Transaction.openRoot()) {
                missingDirectMaterials = buildCraftingRound(
                    target,
                    emptyState,
                    request.stonecutter(),
                    inputs,
                    counts,
                    check
                ) == null;
            }
            if (missingDirectMaterials && !cleared && hadGridItems) {
                // 网格内的材料已被客户端计入可用池，仓储与背包直扣不足时再退回网格重试。
                emptyState = clearCraftingInputsToStorage(target, before, selected, request.stonecutter());
                cleared = true;
            }
            CraftOperation operation = tryExecuteCraftRound(
                player,
                target,
                emptyState,
                request,
                inputs,
                counts,
                toCursor,
                lockedId
            );
            if (operation == null) {
                break;
            }
            if (lockedId == null) {
                lockedId = operation.recipeId();
                if (!toCursor && request.maxBatches() == Integer.MAX_VALUE) {
                    limit = Math.min(MAX_RECIPE_CRAFT_BATCHES, StorageCraftingOps.craftBudget(operation.result(), 1));
                }
            }
            operation.result().onCraftedBy(player, operation.result().getCount());
            if (operation.recipe().value() instanceof CraftingRecipe) {
                EventHooks.firePlayerCraftingEvent(
                    player,
                    operation.result(),
                    new SimpleContainer(operation.inputs().toArray(ItemStack[]::new))
                );
            }
            player.triggerRecipeCrafted(operation.recipe(), operation.inputs());
            if (!operation.recipe().value().isSpecial()) {
                player.awardRecipes(List.of(operation.recipe()));
            }
            StorageCraftingOps.returnCraftingStack(target, operation.next().stonecutterInput(), false);
            for (ItemStack slotRemainder : operation.next().craftingInput()) {
                StorageCraftingOps.returnCraftingStack(target, slotRemainder, false);
            }
            for (ItemStack remainder : operation.remainders()) {
                StorageCraftingOps.returnCraftingStack(target, remainder, false);
            }
            crafted = true;
            if (!operation.consumed()) {
                break;
            }
        }
        if (cleared || crafted) {
            player.getInventory().setChanged();
            player.containerMenu.broadcastChanges();
        }
        return new InteractionResult(player.containerMenu.getCarried().copy(), cleared || crafted).withCrafting(target.read());
    }

    static InteractionResult craftingPutStonecutterInput(
        UUID playerId,
        long sourcePos,
        int button,
        ItemStack clientCarried
    ) {
        ServerPlayer player = StorageQueryService.getServerPlayer(playerId);
        StorageCraftingOps.CraftingTarget target = StorageCraftingOps.resolveCraftingTarget(player, sourcePos);
        if (StorageCraftingOps.carriesCraftingTerminal(target)) {
            return new InteractionResult(player.inventoryMenu.getCarried(), false);
        }
        StorageCraftingOps.cancelCraftingBatch(playerId, sourcePos);
        CraftingStorage crafting = target.read();
        // 指针物品以客户端上报为准（与服务端 getCarried 一致；创造模式下服务端指针可能已过期）
        ItemStack carried = player.hasInfiniteMaterials() ? clientCarried : player.inventoryMenu.getCarried();
        ItemStack current = crafting.stonecutterInput();
        // 指针为空：取出①（左键整堆 / 右键半堆）
        if (carried.isEmpty()) {
            if (current.isEmpty()) {
                return new InteractionResult(ItemStack.EMPTY, false);
            }
            int amount = button == 0 ? current.getCount() : Math.ceilDiv(current.getCount(), 2);
            ItemStack taken = current.copyWithCount(amount);
            ItemStack rest = current.copy();
            rest.shrink(amount);
            target.write(crafting.withStonecutterInput(rest.isEmpty() ? ItemStack.EMPTY : rest));
            player.inventoryMenu.setCarried(taken);
            player.inventoryMenu.broadcastChanges();
            return new InteractionResult(taken, true);
        }
        // 指针有物品：仅接受能匹配切石机配方的输入
        var recipes = player.level().recipeAccess().stonecutterRecipes().selectByInput(carried);
        if (recipes.isEmpty()) {
            return new InteractionResult(carried, false);
        }
        // 空槽 / 同种：堆叠（左键放全部、右键放 1 个，不超过最大堆叠）
        if (current.isEmpty() || ItemStack.isSameItemSameComponents(current, carried)) {
            int space = current.isEmpty() ? carried.getCount()
                : Math.min(carried.getCount(), current.getMaxStackSize() - current.getCount());
            int place = button == 0 ? space : Math.min(1, space);
            if (place <= 0) {
                return new InteractionResult(carried, false);
            }
            ItemStack newCurrent = current.copy();
            if (current.isEmpty()) {
                newCurrent = carried.copyWithCount(place);
            } else {
                newCurrent.grow(place);
            }
            target.write(crafting.withStonecutterInput(newCurrent));
            ItemStack newCarried = carried.copy();
            newCarried.shrink(place);
            player.inventoryMenu.setCarried(newCarried);
            player.inventoryMenu.broadcastChanges();
            return new InteractionResult(newCarried, true);
        }
        // 异种：整个交换（输入变化后重置选中配方）
        target.write(crafting.withStonecutterInput(carried.copy()).withStonecutterSelected(0));
        player.inventoryMenu.setCarried(current);
        player.inventoryMenu.broadcastChanges();
        return new InteractionResult(current, true);
    }

    static InteractionResult craftingPutCraftingSlot(
        UUID playerId,
        long sourcePos,
        int slot,
        int button,
        ItemStack clientCarried
    ) {
        if (slot < 0 || slot >= CraftingStorage.CRAFTING_GRID_SIZE) {
            StorageQueryService.REGISTRIES.remove();
            throw new IllegalArgumentException("Invalid crafting grid slot: " + slot);
        }
        ServerPlayer player = StorageQueryService.getServerPlayer(playerId);
        StorageCraftingOps.CraftingTarget target = StorageCraftingOps.resolveCraftingTarget(player, sourcePos);
        if (StorageCraftingOps.carriesCraftingTerminal(target)) {
            return new InteractionResult(player.inventoryMenu.getCarried(), false);
        }
        StorageCraftingOps.cancelCraftingBatch(playerId, sourcePos);
        CraftingStorage crafting = target.read();
        ItemStack carried = player.hasInfiniteMaterials() ? clientCarried : player.inventoryMenu.getCarried();
        ItemStack current = crafting.craftingInput().get(slot);
        // 指针为空：取出②槽（左键整堆 / 右键半堆）
        if (carried.isEmpty()) {
            if (current.isEmpty()) {
                return new InteractionResult(ItemStack.EMPTY, false);
            }
            int amount = button == 0 ? current.getCount() : Math.ceilDiv(current.getCount(), 2);
            ItemStack taken = current.copyWithCount(amount);
            ItemStack rest = current.copy();
            rest.shrink(amount);
            target.write(crafting.withCraftingSlot(slot, rest.isEmpty() ? ItemStack.EMPTY : rest));
            player.inventoryMenu.setCarried(taken);
            player.inventoryMenu.broadcastChanges();
            return new InteractionResult(taken, true);
        }
        // 空槽 / 同种：堆叠（左键放全部、右键放 1 个，不超过最大堆叠）
        if (current.isEmpty() || ItemStack.isSameItemSameComponents(current, carried)) {
            int space = current.isEmpty() ? carried.getCount()
                : Math.min(carried.getCount(), current.getMaxStackSize() - current.getCount());
            int place = button == 0 ? space : Math.min(1, space);
            if (place <= 0) {
                return new InteractionResult(carried, false);
            }
            ItemStack newCurrent = current.copy();
            if (current.isEmpty()) {
                newCurrent = carried.copyWithCount(place);
            } else {
                newCurrent.grow(place);
            }
            target.write(crafting.withCraftingSlot(slot, newCurrent));
            ItemStack newCarried = carried.copy();
            newCarried.shrink(place);
            player.inventoryMenu.setCarried(newCarried);
            player.inventoryMenu.broadcastChanges();
            return new InteractionResult(newCarried, true);
        }
        // 异种：整个交换
        target.write(crafting.withCraftingSlot(slot, carried.copy()));
        player.inventoryMenu.setCarried(current);
        player.inventoryMenu.broadcastChanges();
        return new InteractionResult(current, true);
    }

    static List<ItemStack> craftingStonecutterRecipes(UUID playerId, long sourcePos) {
        ServerPlayer player = StorageQueryService.getServerPlayer(playerId);
        ItemStack input = StorageCraftingOps.resolveCraftingTarget(player, sourcePos).read().stonecutterInput();
        if (input.isEmpty()) {
            return List.of();
        }
        return player.level().recipeAccess().stonecutterRecipes().selectByInput(input).entries().stream()
            .flatMap(entry -> entry.recipe().recipe().stream())
            .map(holder -> holder.value().assemble(new SingleRecipeInput(input)))
            .toList();
    }
}
