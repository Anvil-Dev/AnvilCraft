package dev.dubhe.anvilcraft.api.itemhandler;

import com.google.common.collect.ImmutableList;
import com.mojang.serialization.MapCodec;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.block.entity.LargeCauldronBlockEntity;
import dev.dubhe.anvilcraft.block.utility.BlockPlacerBlock;
import dev.dubhe.anvilcraft.init.item.ModComponents;
import dev.dubhe.anvilcraft.item.property.component.OverLimitItemContainerContents;
import dev.dubhe.anvilcraft.util.AnvilUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.ContainerEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.jetbrains.annotations.Unmodifiable;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiPredicate;

public class ItemHandlerUtil {
    public static void deserializeCompatibleStacks(ItemStacksResourceHandler handler, ValueInput input) {
        for (int slot = 0; slot < handler.size(); slot++) handler.set(slot, ItemResource.EMPTY, 0);
        CompoundTag tag = input.read(MapCodec.assumeMapUnsafe(CompoundTag.CODEC)).orElseGet(CompoundTag::new);
        if (tag.get("Items") instanceof ListTag items) {
            var ops = input.lookup().createSerializationContext(NbtOps.INSTANCE);
            for (int index = 0; index < items.size(); index++) {
                CompoundTag entry = items.getCompoundOrEmpty(index);
                int slot = entry.getIntOr("Slot", -1);
                if (slot < 0 || slot >= handler.size()) continue;
                ItemStack stack = ItemStack.CODEC.parse(ops, entry).result().orElse(ItemStack.EMPTY);
                handler.set(slot, ItemResource.of(stack), stack.getCount());
            }
        } else {
            handler.deserialize(input);
        }
    }

    public static boolean exportToTarget(
        ResourceHandler<ItemResource> source,
        int maxAmountWeight,
        BiPredicate<ItemResource, Integer> predicate,
        @Nullable ResourceHandler<ItemResource> target
    ) {
        if (target == null || maxAmountWeight <= 0) return false;
        boolean success = false;
        ItemResource selected = ItemResource.EMPTY;
        int remaining = 0;
        try (Transaction root = Transaction.openRoot()) {
            for (int slot = 0; slot < source.size(); slot++) {
                ItemResource resource = source.getResource(slot);
                if (resource.isEmpty() || !selected.isEmpty() && !selected.equals(resource)) continue;
                int available;
                try (Transaction simulation = Transaction.open(root)) {
                    available = source.extract(slot, resource, Integer.MAX_VALUE, simulation);
                }
                if (available <= 0 || !predicate.test(resource, available)) continue;
                if (selected.isEmpty()) {
                    selected = resource;
                    remaining = (int) (maxAmountWeight / 64F * resource.getMaxStackSize());
                    if (remaining <= 0) break;
                }
                try (Transaction transaction = Transaction.open(root)) {
                    int limit = Math.min(remaining, available);
                    int inserted = 0;
                    while (inserted < limit) {
                        int accepted = target.insert(resource, limit - inserted, transaction);
                        if (accepted == 0) {
                            break;
                        }
                        inserted += accepted;
                    }
                    if (inserted <= 0) {
                        if (!success) selected = ItemResource.EMPTY;
                        continue;
                    }
                    if (source.extract(slot, resource, inserted, transaction) != inserted) {
                        if (!success) selected = ItemResource.EMPTY;
                        continue;
                    }
                    success = true;
                    remaining -= inserted;
                    transaction.commit();
                }
                if (remaining <= 0) break;
            }
            root.commit();
        }
        return success;
    }

    public static boolean importFromTarget(
        ResourceHandler<ItemResource> target,
        int maxAmountWeight,
        BiPredicate<ItemResource, Integer> predicate,
        ResourceHandler<ItemResource> source
    ) {
        return ItemHandlerUtil.exportToTarget(source, maxAmountWeight, predicate, target);
    }

    public static void exportAllToTarget(
        ResourceHandler<ItemResource> source,
        BiPredicate<ItemResource, Integer> predicate,
        ResourceHandler<ItemResource> target
    ) {
        try (Transaction root = Transaction.openRoot()) {
            for (int srcIndex = 0; srcIndex < source.size(); srcIndex++) {
                ItemResource resource = source.getResource(srcIndex);
                if (resource.isEmpty()) continue;
                try (Transaction transaction = Transaction.open(root)) {
                    int inserted = target.insert(resource, source.getAmountAsInt(srcIndex), transaction);
                    if (inserted <= 0) continue;
                    int extracted = source.extract(srcIndex, resource, inserted, transaction);
                    if (extracted != inserted || !predicate.test(resource, extracted)) continue;
                    transaction.commit();
                }
            }
            root.commit();
        }
    }

    public static void exportContentsToItemHandlers(
        ResourceHandler<ItemResource> source,
        @Nullable List<ResourceHandler<ItemResource>> itemHandlerList
    ) {
        if (itemHandlerList == null) return;
        for (ResourceHandler<ItemResource> target : itemHandlerList) {
            ItemHandlerUtil.exportAllToTarget(source, (_, _) -> true, target);
        }
    }

    public static void dropAllToPos(ResourceHandler<ItemResource> source, Level level, Vec3 pos) {
        List<ItemStack> items = new ArrayList<>();
        try (Transaction root = Transaction.openRoot()) {
            for (int srcIndex = 0; srcIndex < source.size(); srcIndex++) {
                ItemResource resource = source.getResource(srcIndex);
                if (resource.isEmpty()) continue;
                try (Transaction transaction = Transaction.open(root)) {
                    int extracted = source.extract(srcIndex, resource, Integer.MAX_VALUE, transaction);
                    if (extracted != 0) items.add(resource.toStack(extracted));
                    transaction.commit();
                }
            }
            root.commit();
        }
        AnvilUtil.dropItems(items, level, pos);
    }

    public static @Nullable ResourceHandler<ItemResource> getSourceItemHandler(
        BlockPos inputBlockPos,
        Direction context,
        @Nullable Level level
    ) {
        if (level == null) return null;
        ResourceHandler<ItemResource> itemHandler = level.getCapability(
            Capabilities.Item.BLOCK,
            inputBlockPos,
            context
        );
        if (itemHandler != null) return itemHandler;
        AABB aabb = new AABB(inputBlockPos);
        List<ContainerEntity> entities = level.getEntitiesOfClass(
            Entity.class,
            aabb,
            e -> e instanceof ContainerEntity && !((ContainerEntity) e).isEmpty()
        ).stream().map(it -> (ContainerEntity) it).toList();
        if (!entities.isEmpty()) {
            itemHandler = ((Entity) entities.getFirst()).getCapability(
                Capabilities.Item.ENTITY,
                null
            );
        }
        return itemHandler;
    }

    public static @Nullable List<ResourceHandler<ItemResource>> getTargetItemHandlerList(
        BlockPos inputBlockPos,
        @Nullable Direction context,
        @Nullable Level level
    ) {
        if (level == null) return null;
        List<ResourceHandler<ItemResource>> list = new ArrayList<>();
        ResourceHandler<ItemResource> input = level.getCapability(
            Capabilities.Item.BLOCK,
            inputBlockPos,
            context
        );
        if (input != null) {
            list.add(input);
            return list;
        }
        // 玩家也暴露物品能力，但不应被机器当作目标容器
        AABB aabb = new AABB(inputBlockPos).inflate(0.01D);
        list = level.getEntitiesOfClass(
            Entity.class,
            aabb,
            entity -> entity.isAlive()
                && !(entity instanceof Player)
                && BlockPos.containing(entity.getBoundingBox().getCenter()).equals(inputBlockPos)
        ).stream().map(entity -> entity instanceof IItemResourceHandlerHolder holder
            ? holder.getItemHandler()
            : entity.getCapability(Capabilities.Item.ENTITY, null)
        ).filter(handler -> handler != null).toList();
        return list;
    }

    public static @Nullable List<ResourceHandler<ItemResource>> getOutletTargetItemHandlerList(
        BlockPos inputBlockPos,
        @Nullable Direction context,
        @Nullable Level level
    ) {
        if (level == null) return null;
        LargeCauldronBlockEntity cauldron = LargeCauldronBlockEntity.getMain(
            level,
            inputBlockPos,
            level.getBlockState(inputBlockPos)
        );
        if (cauldron != null) {
            return List.of(cauldron.getInputHandler());
        }
        return ItemHandlerUtil.getTargetItemHandlerList(inputBlockPos, context, level);
    }

    public static int countItemsInHandler(ResourceHandler<ItemResource> handler) {
        int count = 0;
        for (int i = 0; i < handler.size(); i++) {
            count += handler.getAmountAsInt(i);
        }
        return count;
    }

    @Nullable
    public static ResourceHandler<ItemResource> getSourceItemHandlerRecursive(
        Block source,
        BlockPos inputPos,
        Direction context,
        @Nullable Level level
    ) {
        int i = 0;
        do {
            if (level == null) {
                return null;
            }
            if (level.getBlockState(inputPos).is(source)
                    && level.getBlockState(inputPos).getValue(BlockPlacerBlock.ORIENTATION).getDirection() == context
            ) {
                i++;
                inputPos = inputPos.relative(context.getOpposite());
            } else {
                return ItemHandlerUtil.getSourceItemHandler(inputPos, context, level);
            }
        } while (i < AnvilCraft.CONFIG.world.blockPlacerMaxRecursiveRetrievalDistance);
        return null;
    }

    /// 往一个物品处理器内放入一个物品堆。
    /// @param dest 要放入物品堆的物品处理器。
    /// @param stack 要放入的物品堆。
    /// @param simulate 是否为模拟放入。
    /// @return 放入后剩余的物品堆。
    public static ItemStack insertItem(@Nullable ResourceHandler<ItemResource> dest, ItemStack stack, boolean simulate) {
        if (dest == null || stack.isEmpty()) return stack;

        ItemStack remainingStack = stack.copy();

        if (dest instanceof PollableFilteredItemStackHandler pollable) {
            try (Transaction root = Transaction.openRoot()) {
                for (int i = 0; i < dest.size(); i++) {
                    try (Transaction transaction = Transaction.open(root)) {
                        int inserted = pollable.insertNoPolling(
                            i,
                            pollable.getResourceFrom(remainingStack),
                            remainingStack.getCount(),
                            transaction
                        );
                        remainingStack.shrink(inserted);
                        if (!simulate) {
                            transaction.commit();
                        }
                        if (remainingStack.isEmpty()) {
                            break;
                        }
                    }
                }
                if (!simulate) {
                    root.commit();
                }
            }
        } else {
            try (Transaction transaction = Transaction.openRoot()) {
                int inserted = dest.insert(
                    ItemResource.of(remainingStack.getItem(), remainingStack.getComponentsPatch()),
                    remainingStack.getCount(),
                    transaction
                );
                remainingStack.shrink(inserted);
                if (!simulate) {
                    transaction.commit();
                }
            }
        }
        if (remainingStack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        return remainingStack;
    }

    public static boolean isEmptyContainer(@Nullable ResourceHandler<ItemResource> handler) {
        if (handler != null) {
            for (int i = 0; i < handler.size(); i++) {
                if (!handler.getResource(i).isEmpty()) return false;
            }
        }
        return true;
    }

    public static boolean isEmptyContainer(ItemStack stack) {
        if (stack.has(ModComponents.OVER_LIMIT_CONTAINER)) {
            OverLimitItemContainerContents contents = stack.get(ModComponents.OVER_LIMIT_CONTAINER);
            return contents != null && contents != OverLimitItemContainerContents.EMPTY;
        }
        return ItemHandlerUtil.isEmptyContainer(stack.getCapability(Capabilities.Item.ITEM, ItemAccess.forStack(stack)));
    }

    public static int hash(ResourceHandler<ItemResource> handler) {
        int hash = 0;
        for (int i = 0; i < handler.size(); i++) {
            ItemStack stack = handler.getResource(i).toStack();
            if (stack.isEmpty()) continue;
            hash *= 31;
            hash += Item.getId(stack.getItem()) + stack.getDamageValue();
        }
        return hash;
    }

    public static @Unmodifiable List<ItemStack> getNonEmptyItemsFromHandler(ResourceHandler<ItemResource> handler) {
        ImmutableList.Builder<ItemStack> builder = ImmutableList.builder();
        for (int i = 0; i < handler.size(); i++) {
            ItemResource resource = handler.getResource(i);
            ItemStack stack = new ItemStack(resource.typeHolder(), handler.getAmountAsInt(i), resource.getComponentsPatch());
            if (stack.isEmpty()) continue;
            builder.add(stack);
        }
        return builder.build();
    }
}
