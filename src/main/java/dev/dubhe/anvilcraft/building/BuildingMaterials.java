package dev.dubhe.anvilcraft.building;

import dev.anvilcraft.lib.v2.util.InventoryUtil;
import dev.dubhe.anvilcraft.api.StoragePortManager;
import dev.dubhe.anvilcraft.api.itemhandler.unlimited.UnlimitedItemStacksResourceHandler;
import dev.dubhe.anvilcraft.init.block.ModBlocks;
import dev.dubhe.anvilcraft.init.item.ModComponents;
import dev.dubhe.anvilcraft.init.item.ModItems;
import dev.dubhe.anvilcraft.inventory.PocketInventory;
import dev.dubhe.anvilcraft.item.block.ResinBlockItem;
import dev.dubhe.anvilcraft.item.tool.AnvilHammerItem;
import dev.dubhe.anvilcraft.rpc.StorageServerStub;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.UUID;
import java.util.function.LongSupplier;
import java.util.function.Predicate;

/** 同一服务端任务内先分配全部材料，预检完成后再统一扣除。 */
public final class BuildingMaterials {
    private final List<Source> sources = new ArrayList<>();
    private final boolean creative;
    private final ServerPlayer player;
    private final List<ItemStack> returned = new ArrayList<>();
    private final Source offhand;
    private boolean renewableWaterReserved;
    private final List<UUID> fluidStorages;
    private final List<StoredFluid> storedFluids = new ArrayList<>();

    private static final class StoredFluid {
        private final UUID storage;
        private final FluidStack fluid;
        private int reserved;

        private StoredFluid(UUID storage, FluidStack fluid) {
            this.storage = storage;
            this.fluid = fluid.copyWithAmount(1);
        }
    }

    private static final class Source {
        private final ItemStack resource;
        private final long available;
        private final LongSupplier liveAmount;
        private final Extraction extract;
        private BuildingBlockMaterial.@Nullable Supplied blockMaterial;
        private int reserved;
        private boolean retainedTool;
        private @Nullable Source container;
        private final List<Source> contents = new ArrayList<>();

        private Source(ItemStack resource, long available, LongSupplier liveAmount, Extraction extract) {
            this.resource = resource.copy();
            this.available = available;
            this.liveAmount = liveAmount;
            this.extract = extract;
        }

        private long available() {
            // 同一次放置不能同时消耗容器本体及其内容。
            if (this.container != null && (this.container.reserved > 0 || this.container.retainedTool)) {
                return 0;
            }
            if (this.contents.stream().anyMatch(source -> source.reserved > 0 || source.retainedTool)) {
                return 0;
            }
            return this.available;
        }
    }

    public BuildingMaterials(ServerPlayer player, ItemStack held) {
        this(player, held, player.isCreative());
    }

    BuildingMaterials(ServerPlayer player, ItemStack held, boolean creative) {
        this.creative = creative;
        this.player = player;
        this.offhand = inventorySource(player, held);
        this.fluidStorages = new ArrayList<>(StorageServerStub.buildingFluidSources(player));
        IdentityHashMap<ItemStack, Source> carried = new IdentityHashMap<>();
        carried.put(held, this.offhand);
        for (ItemStack stack : PocketInventory.carriedItems(player)) {
            if (!stack.isEmpty() && stack != held) {
                Source source = inventorySource(player, stack);
                this.sources.add(source);
                carried.put(stack, source);
            }
        }
        for (UnlimitedItemStacksResourceHandler handler : StorageServerStub.buildingMaterialSources(player)) {
            for (int slot = 0; slot < handler.size(); slot++) {
                int index = slot;
                ItemStack stack = handler.getResource(slot).toStack(handler.getAmountAsInt(slot));
                if (!stack.isEmpty()) {
                    this.sources.add(new Source(
                        stack, handler.getAmountAsLong(slot),
                        () -> index < handler.size() && handler.getResource(index).equals(ItemResource.of(stack))
                            ? handler.getAmountAsLong(index) : 0,
                        (amount, transaction) -> handler.extract(index, ItemResource.of(stack), amount, transaction)
                    ));
                }
            }
        }
        if (!held.isEmpty()) this.sources.add(this.offhand);
        for (ItemStack stack : carriedItems(player)) {
            if (stack.isEmpty()) {
                continue;
            }
            Source container = carried.get(stack);
            if (container == null) {
                container = inventorySource(player, stack);
            }
            this.addContainer(stack, container);
        }
    }

    @FunctionalInterface
    private interface Extraction {
        int extract(int amount, TransactionContext transaction);
    }

    private static Source inventorySource(ServerPlayer player, ItemStack stack) {
        if (stack.isEmpty()) return new Source(ItemStack.EMPTY, 0, () -> 0, (amount, transaction) -> 0);
        ItemResource resource = ItemResource.of(stack);
        ItemAccess access = ItemAccess.forStack(stack);
        return new Source(stack, stack.getCount(),
            () -> ItemResource.of(stack).equals(resource) && PocketInventory.carriedItems(player).stream().anyMatch(item -> item == stack)
                ? stack.getCount() : 0,
            (amount, transaction) -> access.extract(resource, amount, transaction));
    }

    private static List<ItemStack> carriedItems(ServerPlayer player) {
        List<ItemStack> items = PocketInventory.carriedItems(player);
        for (ItemStack stack : InventoryUtil.getCompatItems(player)) {
            if (items.stream().noneMatch(item -> item == stack)) {
                items.add(stack);
            }
        }
        return items;
    }

    private void addContainer(ItemStack stack, Source container) {
        if (stack.getCount() != 1) {
            return;
        }
        var handler = ItemAccess.forStack(stack).getCapability(Capabilities.Item.ITEM);
        if (handler == null) {
            return;
        }
        for (int slot = 0; slot < handler.size(); slot++) {
            ItemResource resource = handler.getResource(slot);
            if (resource.isEmpty()) {
                continue;
            }
            int available;
            try (Transaction transaction = Transaction.openRoot()) {
                available = handler.extract(slot, resource, handler.getAmountAsInt(slot), transaction);
            }
            if (available == 0) {
                continue;
            }
            int index = slot;
            Source content = new Source(resource.toStack(), available,
                () -> carriedItems(this.player).stream().anyMatch(item -> item == stack)
                    && ItemStack.matches(stack, container.resource)
                    && index < handler.size() && handler.getResource(index).equals(resource)
                    ? handler.getAmountAsLong(index) : 0,
                (amount, transaction) -> handler.extract(index, resource, amount, transaction));
            content.container = container;
            container.contents.add(content);
            this.sources.add(content);
        }
    }

    public boolean reserve(List<ItemStack> materials) {
        if (this.creative) return true;
        int[] before = this.sources.stream().mapToInt(source -> source.reserved).toArray();
        for (ItemStack material : materials) {
            int remaining = this.reserveItem(material);
            if (remaining > 0) {
                for (int i = 0; i < before.length; i++) this.sources.get(i).reserved = before[i];
                return false;
            }
        }
        return true;
    }

    public boolean reserve(List<ItemStack> materials, List<FluidStack> fluids) {
        if (this.creative) return true;
        int[] before = this.sources.stream().mapToInt(source -> source.reserved).toArray();
        List<ItemStack> returnedBefore = this.returned.stream().map(ItemStack::copy).toList();
        int[] fluidsBefore = this.storedFluids.stream().mapToInt(source -> source.reserved).toArray();
        if (!this.reserve(materials)) return false;
        for (FluidStack fluid : fluids) {
            int remaining = this.reserveFluid(fluid);
            if (remaining > 0) {
                for (int i = 0; i < before.length; i++) this.sources.get(i).reserved = before[i];
                for (int i = 0; i < this.storedFluids.size(); i++) {
                    this.storedFluids.get(i).reserved = i < fluidsBefore.length ? fluidsBefore[i] : 0;
                }
                for (int i = 0; i < returnedBefore.size(); i++) {
                    this.returned.get(i).set(
                        DataComponents.BLOCK_ENTITY_DATA, returnedBefore.get(i).get(DataComponents.BLOCK_ENTITY_DATA)
                    );
                }
                this.returned.subList(returnedBefore.size(), this.returned.size()).clear();
                return false;
            }
        }
        return true;
    }

    BuildingPlan.@Nullable Group reserve(BuildingPlan.Group group, boolean allowMismatch) {
        final int[] before = this.sources.stream().mapToInt(source -> source.reserved).toArray();
        final int returnedBefore = this.returned.size();
        final int[] fluidBefore = this.storedFluids.stream().mapToInt(source -> source.reserved).toArray();
        boolean[] toolsBefore = new boolean[this.sources.size()];
        for (int i = 0; i < toolsBefore.length; i++) toolsBefore[i] = this.sources.get(i).retainedTool;
        BuildingPlan.Group allocated = new BuildingPlan.Group();
        if (group.hammer && !this.reserveHammer()) {
            this.restoreSources(before, toolsBefore);
            return null;
        }
        ItemStack creature = group.creature == null ? ItemStack.EMPTY : this.reserveCreature(group.creature, allocated);
        if (creature == null) {
            this.restoreSources(before, toolsBefore);
            return null;
        }
        List<EntityBuildAdapter.Planned> plannedEntities = new ArrayList<>();
        for (var plan : group.entities) {
            var supplied = creature.isEmpty() ? plan : BlueprintEntities.fromMaterial(this.player, creature, plan);
            if (supplied == null) {
                this.restoreSources(before, toolsBefore);
                return null;
            }
            plannedEntities.add(supplied);
        }
        for (Item tool : group.tools) {
            if (this.reserveTool(tool)) continue;
            this.restoreSources(before, toolsBefore);
            return null;
        }
        if (group.ignitions > 0 && !this.reserveTool(Items.FLINT_AND_STEEL)) {
            if (this.reserveConsumable(Items.FIRE_CHARGE, group.ignitions, allocated.materials) > 0) {
                this.restoreSources(before, toolsBefore);
                return null;
            }
        }
        if (group.leads > 0 && this.reserveConsumable(Items.LEAD, group.leads, allocated.materials) > 0) {
            this.restoreSources(before, toolsBefore);
            return null;
        }
        if (!group.separateContents) allocated.entities.addAll(plannedEntities);
        allocated.fluids.addAll(group.fluids);
        if (group.renewableWater && !this.renewableWaterReserved) {
            allocated.fluids.add(new FluidStack(Fluids.WATER, 2000));
        }
        allocated.materials.addAll(group.materials);
        for (var entry : group.blockMaterials.entrySet()) {
            ItemStack expected = entry.getValue();
            List<BlockSupply> taken = new ArrayList<>();
            int remaining = this.creative ? 0 : this.reserveBlock(expected, true, expected.getCount(), taken, group.separateContents);
            if (this.creative) taken.add(new BlockSupply(expected.copy(), expected.copy(), List.of()));
            if (remaining > 0 && allowMismatch) remaining = this.reserveBlock(expected, false, remaining, taken, group.separateContents);
            if (remaining > 0) {
                this.restoreSources(before, toolsBefore);
                return null;
            }
            allocated.blockMaterials.put(entry.getKey(), taken.getFirst().placed());
            taken.forEach(supply -> {
                allocated.materials.add(supply.original());
                allocated.returned.addAll(supply.returned());
            });
            allocated.componentMismatch |= taken.stream()
                .anyMatch(supply -> !ItemStack.isSameItemSameComponents(supply.placed(), expected));
        }
        if (!this.reserve(group.materials)) {
            this.restoreSources(before, toolsBefore);
            return null;
        }
        for (var cell : group.cells) {
            List<ItemStack> contents = cell.contents().stream().map(BlockEntityContentAdapter.SlotStack::stack).toList();
            if (this.reserve(contents)) {
                allocated.cells.add(cell);
                allocated.materials.addAll(contents);
            } else if (allowMismatch) {
                BlockState state = cell.state();
                if (state.hasProperty(BlockStateProperties.HAS_BOOK)) state = state.setValue(BlockStateProperties.HAS_BOOK, false);
                if (state.hasProperty(BlockStateProperties.HAS_RECORD)) state = state.setValue(BlockStateProperties.HAS_RECORD, false);
                allocated.cells.add(new BuildingPlan.Cell(cell.pos(), state, cell.config(), List.of()));
                allocated.componentMismatch = true;
                allocated.missingContents = true;
            } else {
                this.restoreSources(before, toolsBefore);
                return null;
            }
        }
        if (group.separateContents) {
            for (var entity : plannedEntities) {
                List<ItemStack> contents = entity.contents().stream().map(EntityBuildAdapter.SlotStack::stack).toList();
                if (this.reserve(contents)) {
                    allocated.entities.add(entity);
                    allocated.materials.addAll(contents);
                } else if (allowMismatch) {
                    allocated.entities.add(new EntityBuildAdapter.Planned(entity.material(), entity.returned(),
                        entity.entityNbt(), List.of(), entity.fluids(), false));
                    allocated.componentMismatch = true;
                    allocated.missingContents = true;
                } else {
                    this.restoreSources(before, toolsBefore);
                    return null;
                }
            }
        }
        if (!this.reserve(List.of(), allocated.fluids)) {
            this.restoreSources(before, toolsBefore);
            return null;
        }
        if (!this.creative) {
            allocated.returned.forEach(stack -> this.returned.add(stack.copy()));
            for (ItemStack stack : allocated.blockMaterials.values()) {
                if (stack.is(Items.POWDER_SNOW_BUCKET)) {
                    ItemStack bucket = new ItemStack(Items.BUCKET, stack.getCount());
                    allocated.returned.add(bucket);
                    this.returned.add(bucket.copy());
                }
            }
        }
        if (!this.creative) {
            allocated.entities.forEach(entity -> BlueprintEntities.limitMotion(entity.entityNbt()));
            allocated.materials.clear();
            for (int i = 0; i < this.sources.size(); i++) {
                Source source = this.sources.get(i);
                int count = source.reserved - before[i];
                if (count > 0) allocated.materials.add(source.resource.copyWithCount(count));
            }
            allocated.returned.clear();
            // 后续分组可继续抽取同一储罐，撤销记录需要最终返还的容器状态。
            allocated.returned.addAll(this.returned.subList(returnedBefore, this.returned.size()));
            for (int i = 0; i < this.storedFluids.size(); i++) {
                StoredFluid source = this.storedFluids.get(i);
                int count = source.reserved - (i < fluidBefore.length ? fluidBefore[i] : 0);
                if (count > 0) allocated.fluidPayments.add(new FluidPayment(source.storage, source.fluid.copyWithAmount(count)));
            }
        }
        this.renewableWaterReserved |= group.renewableWater;
        return allocated;
    }

    public record FluidPayment(UUID storage, FluidStack fluid) {
    }

    private boolean reserveTool(Item tool) {
        if (this.creative) return true;
        for (Source source : this.sources) {
            if (!source.resource.is(tool) || source.available() <= source.reserved) {
                continue;
            }
            source.retainedTool = true;
            return true;
        }
        return false;
    }

    private boolean reserveHammer() {
        if (this.creative) return true;
        for (Source source : this.sources) {
            if (source.resource.getItem() instanceof AnvilHammerItem && source.available() > source.reserved) {
                source.retainedTool = true;
                return true;
            }
        }
        return false;
    }

    @Nullable
    private ItemStack reserveCreature(EntityType<?> type, BuildingPlan.Group allocated) {
        if (this.creative) return ItemStack.EMPTY;
        for (int pass = 0; pass < 2; pass++) {
            for (Source source : this.sources) {
                if (source.available() <= source.reserved + (source.retainedTool ? 1 : 0)) {
                    continue;
                }
                var saved = source.resource.get(ModComponents.SAVED_ENTITY);
                boolean resin = source.resource.getItem() instanceof ResinBlockItem && saved != null
                    && saved.type() == type;
                boolean egg = source.resource.getItem() instanceof SpawnEggItem && SpawnEggItem.spawnsEntity(source.resource, type);
                if (pass == 0 ? !resin : !egg) continue;
                source.reserved++;
                allocated.materials.add(source.resource.copyWithCount(1));
                if (resin) allocated.returned.add(ModItems.RESIN.asStack(this.player.getRandom().nextInt(1, 4)));
                return source.resource.copyWithCount(1);
            }
        }
        return null;
    }

    private int reserveConsumable(Item item, int remaining, List<ItemStack> materials) {
        if (this.creative) return 0;
        for (Source source : this.sources) {
            if (!source.resource.is(item)) continue;
            int take = (int) Math.min(remaining, source.available() - source.reserved - (source.retainedTool ? 1 : 0));
            if (take == 0) continue;
            source.reserved += take;
            remaining -= take;
            materials.add(source.resource.copyWithCount(take));
            if (remaining == 0) break;
        }
        return remaining;
    }

    private void restoreSources(int[] reserved, boolean[] tools) {
        for (int i = 0; i < reserved.length; i++) {
            Source source = this.sources.get(i);
            source.reserved = reserved[i];
            source.retainedTool = tools[i];
        }
    }

    private record BlockSupply(ItemStack original, ItemStack placed, List<ItemStack> returned) {
    }

    private int reserveBlock(ItemStack expected, boolean exact, int remaining, List<BlockSupply> taken, boolean separateContents) {
        for (Source source : this.sources) {
            if (!ItemStack.isSameItem(source.resource, expected)
                || source.available() <= source.reserved + (source.retainedTool ? 1 : 0)) {
                continue;
            }
            if (separateContents && source.blockMaterial == null) {
                source.blockMaterial = BuildingBlockMaterial.separateContents(source.resource, this.player.level());
            }
            var material = separateContents && source.blockMaterial != null
                ? source.blockMaterial : new BuildingBlockMaterial.Supplied(source.resource, List.of());
            ItemStack empty = material.stack();
            if (ItemStack.isSameItemSameComponents(empty, expected) != exact) continue;
            int take = (int) Math.min(remaining, source.available() - source.reserved - (source.retainedTool ? 1 : 0));
            source.reserved += take;
            remaining -= take;
            List<ItemStack> returned = material.contents().stream()
                .map(content -> content.stack().copyWithCount(content.stack().getCount() * take)).toList();
            taken.add(new BlockSupply(source.resource.copyWithCount(take), empty.copyWithCount(take), returned));
            if (remaining == 0) break;
        }
        return remaining;
    }

    private int reserveItem(ItemStack material) {
        int remaining = material.getCount();
        for (Source source : this.sources) {
            if (!ItemStack.isSameItemSameComponents(source.resource, material)) continue;
            int take = (int) Math.min(remaining, source.available() - source.reserved - (source.retainedTool ? 1 : 0));
            source.reserved += take;
            remaining -= take;
            if (remaining == 0) break;
        }
        return remaining;
    }

    private int reserveFluid(FluidStack fluid) {
        int remaining = fluid.getAmount();
        for (ItemStack container : this.returned) {
            if (remaining <= 0) {
                break;
            }
            remaining -= BuildingMaterials.drainContainerInto(container, fluid.copyWithAmount(remaining));
        }
        for (Source source : this.sources) {
            if (source == this.offhand) continue;
            remaining = this.reserveContainer(source, fluid, remaining);
            if (remaining <= 0) break;
        }
        for (UUID storage : this.fluidStorages) {
            if (remaining <= 0) break;
            StoredFluid source = this.storedFluids.stream().filter(value -> value.storage.equals(storage)
                && FluidStack.isSameFluidSameComponents(value.fluid, fluid)).findFirst().orElse(null);
            if (source == null) {
                source = new StoredFluid(storage, fluid);
                this.storedFluids.add(source);
            }
            int available = StoragePortManager.drain(storage, fluid, source.reserved + remaining, true);
            int take = Math.min(remaining, Math.max(0, available - source.reserved));
            source.reserved += take;
            remaining -= take;
        }
        remaining = this.reserveContainer(this.offhand, fluid, remaining);
        return Math.max(0, remaining);
    }

    List<Component> missing(List<BuildingPlan.Group> groups) {
        List<ItemStack> items = new ArrayList<>();
        List<FluidStack> fluids = new ArrayList<>();
        if (!this.renewableWaterReserved && groups.stream().anyMatch(group -> group.renewableWater)) {
            fluids.add(new FluidStack(Fluids.WATER, 2000));
        }
        List<Item> tools = new ArrayList<>();
        int ignitions = 0;
        int leads = 0;
        for (var group : groups) {
            for (Item tool : group.tools) {
                if (!tools.contains(tool)) tools.add(tool);
            }
            if (group.hammer && !this.reserveHammer() && !tools.contains(ModItems.ANVIL_HAMMER.get())) {
                tools.add(ModItems.ANVIL_HAMMER.get());
            }
            if (group.creature != null && this.reserveCreature(group.creature, new BuildingPlan.Group()) == null) {
                items.add(SpawnEggItem.byId(group.creature).map(holder -> new ItemStack(holder.value()))
                    .orElseGet(ModBlocks.RESIN_BLOCK::asStack));
            }
            ignitions += group.ignitions;
            leads += group.leads;
            List<ItemStack> required = new ArrayList<>(group.materials);
            group.cells.forEach(cell -> cell.contents().forEach(content -> required.add(content.stack())));
            if (group.separateContents) {
                group.entities.forEach(entity -> entity.contents().forEach(content -> required.add(content.stack())));
            }
            required.addAll(group.blockMaterials.values());
            for (ItemStack material : required) {
                ItemStack combined = items.stream().filter(stack -> ItemStack.isSameItemSameComponents(stack, material))
                    .findFirst().orElse(null);
                if (combined == null) items.add(material.copy());
                else combined.grow(material.getCount());
            }
            for (FluidStack fluid : group.fluids) {
                FluidStack combined = fluids.stream().filter(stack -> FluidStack.isSameFluidSameComponents(stack, fluid))
                    .findFirst().orElse(null);
                if (combined == null) fluids.add(fluid.copy());
                else combined.grow(fluid.getAmount());
            }
        }
        List<Component> lines = new ArrayList<>();
        int missingLeads = this.reserveConsumable(Items.LEAD, leads, new ArrayList<>());
        if (missingLeads > 0) lines.add(new ItemStack(Items.LEAD).getHoverName().copy().append(" ×" + missingLeads));
        for (Item tool : tools) {
            if (!this.reserveTool(tool)) lines.add(new ItemStack(tool).getHoverName().copy().append(" ×1"));
        }
        if (ignitions > 0 && !this.reserveTool(Items.FLINT_AND_STEEL)) {
            int missing = this.reserveConsumable(Items.FIRE_CHARGE, ignitions, new ArrayList<>());
            if (missing > 0) {
                lines.add(new ItemStack(Items.FLINT_AND_STEEL).getHoverName().copy().append(" ×1 / ")
                    .append(new ItemStack(Items.FIRE_CHARGE).getHoverName()).append(" ×" + missing));
            }
        }
        for (ItemStack material : items) {
            int missing = this.reserveItem(material);
            if (missing > 0) lines.add(material.getHoverName().copy().append(" ×" + missing));
        }
        for (FluidStack fluid : fluids) {
            int missing = this.reserveFluid(fluid);
            if (missing > 0) lines.add(fluid.getHoverName().copy().append(" ×" + missing + " mB"));
        }
        return lines;
    }

    private int reserveContainer(Source source, FluidStack fluid, int remaining) {
        while (remaining > 0 && source.available() > source.reserved + (source.retainedTool ? 1 : 0)) {
            ItemStack container = source.resource.copyWithCount(1);
            var items = new ItemStacksResourceHandler(1);
            items.set(0, ItemResource.of(container), 1);
            var access = ItemAccess.forHandlerIndexStrict(items, 0);
            var handler = access.getCapability(Capabilities.Fluid.ITEM);
            if (handler == null) {
                break;
            }
            int drained;
            try (Transaction transaction = Transaction.openRoot()) {
                drained = handler.extract(FluidResource.of(fluid), remaining, transaction);
                transaction.commit();
            }
            container = items.getResource(0).toStack(items.getAmountAsInt(0));
            if (drained <= 0) {
                break;
            }
            source.reserved++;
            remaining -= drained;
            this.returned.add(container);
        }
        return remaining;
    }

    /// 从物品态容器中抽出流体并写回该物品，返回抽出量。
    private static int drainContainerInto(ItemStack stack, FluidStack fluid) {
        ItemStack single = stack.copyWithCount(1);
        ItemStacksResourceHandler items = new ItemStacksResourceHandler(1);
        items.set(0, ItemResource.of(single), 1);
        var handler = ItemAccess.forHandlerIndexStrict(items, 0).getCapability(Capabilities.Fluid.ITEM);
        if (handler == null) {
            return 0;
        }
        int drained;
        try (Transaction transaction = Transaction.openRoot()) {
            drained = handler.extract(FluidResource.of(fluid), fluid.getAmount(), transaction);
            if (drained > 0) {
                transaction.commit();
            }
        }
        if (drained > 0) {
            stack.applyComponents(items.getResource(0).toStack(items.getAmountAsInt(0)).getComponentsPatch());
        }
        return drained;
    }

    /// 向物品态容器灌入流体并写回该物品，返回接收量。
    private static int fillContainerInto(ItemStack stack, FluidStack fluid) {
        ItemStack single = stack.copyWithCount(1);
        ItemStacksResourceHandler items = new ItemStacksResourceHandler(1);
        items.set(0, ItemResource.of(single), 1);
        var handler = ItemAccess.forHandlerIndexStrict(items, 0).getCapability(Capabilities.Fluid.ITEM);
        if (handler == null) {
            return 0;
        }
        int accepted;
        try (Transaction transaction = Transaction.openRoot()) {
            accepted = handler.insert(FluidResource.of(fluid), fluid.getAmount(), transaction);
            if (accepted > 0) {
                transaction.commit();
            }
        }
        if (accepted > 0) {
            stack.applyComponents(items.getResource(0).toStack(items.getAmountAsInt(0)).getComponentsPatch());
        }
        return accepted;
    }

    void excludeFluidSources(Predicate<BlockPos> excluded) {
        this.fluidStorages.removeIf(storage -> StoragePortManager.positions(storage).stream().anyMatch(excluded));
    }

    void reserveRefundContainers(List<FluidStack> fluids, List<ItemStack> refunds) {
        List<ItemStack> filled = new ArrayList<>();
        for (FluidStack fluid : fluids) {
            for (ItemStack stack : filled) {
                fluid.shrink(BuildingMaterials.fillContainerInto(stack, fluid));
            }
            for (ItemStack stack : refunds) this.fillRefundContainer(stack, fluid, filled);
            for (ItemStack stack : this.returned) this.fillRefundContainer(stack, fluid, filled);
            for (Source source : this.sources) {
                while (!fluid.isEmpty() && source.available() > source.reserved) {
                    ItemStack container = source.resource.copyWithCount(1);
                    if (!this.fillRefundContainer(container, fluid, filled)) break;
                    source.reserved++;
                }
            }
        }
        refunds.removeIf(ItemStack::isEmpty);
        refunds.addAll(filled);
    }

    private boolean fillRefundContainer(ItemStack stack, FluidStack fluid, List<ItemStack> filled) {
        boolean changed = false;
        while (!stack.isEmpty() && !fluid.isEmpty()) {
            ItemStack container = stack.copyWithCount(1);
            var items = new ItemStacksResourceHandler(1);
            items.set(0, ItemResource.of(container), 1);
            var handler = ItemAccess.forHandlerIndexStrict(items, 0).getCapability(Capabilities.Fluid.ITEM);
            if (handler == null) {
                break;
            }
            int amount;
            try (Transaction transaction = Transaction.openRoot()) {
                amount = handler.insert(FluidResource.of(fluid), fluid.getAmount(), transaction);
                transaction.commit();
            }
            ItemStack result = items.getResource(0).toStack(items.getAmountAsInt(0));
            if (result.isEmpty()) break;
            if (amount <= 0) break;
            fluid.shrink(amount);
            stack.shrink(1);
            filled.add(result);
            changed = true;
        }
        return changed;
    }

    public boolean consume() {
        try (Transaction transaction = Transaction.openRoot()) {
            for (Source source : this.sources) {
                if (source.liveAmount.getAsLong() < (long) source.reserved + (source.retainedTool ? 1 : 0)) return false;
            }
            for (StoredFluid source : this.storedFluids) {
                if (StoragePortManager.drain(source.storage, source.fluid, source.reserved, transaction) != source.reserved) return false;
            }
            for (Source source : this.sources) {
                if (source.reserved > 0 && source.extract.extract(source.reserved, transaction) != source.reserved) return false;
            }
            transaction.commit();
        }
        for (ItemStack stack : this.returned) this.player.getInventory().placeItemBackInInventory(stack, Prediction.SERVER_ONLY);
        return true;
    }
}
