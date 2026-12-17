package dev.dubhe.anvilcraft.recipe.anvil.util;

import dev.anvilcraft.lib.v2.recipe.AnvilLibRecipe;
import dev.anvilcraft.lib.v2.recipe.InWorldRecipe;
import dev.anvilcraft.lib.v2.recipe.cache.BlockCache;
import dev.anvilcraft.lib.v2.recipe.cache.ItemCache;
import dev.anvilcraft.lib.v2.recipe.cache.item.ICacheElement;
import dev.anvilcraft.lib.v2.recipe.cache.item.ICacheInput;
import dev.anvilcraft.lib.v2.recipe.cache.item.ICacheInputOutputImpl;
import dev.anvilcraft.lib.v2.recipe.cache.item.ItemResourceHandlerCacheElement;
import dev.anvilcraft.lib.v2.recipe.event.InWorldRecipeCommittedEvent;
import dev.anvilcraft.lib.v2.recipe.event.InWorldRecipeEvent;
import dev.anvilcraft.lib.v2.recipe.outcome.IPlannedItemOutcome;
import dev.anvilcraft.lib.v2.recipe.outcome.IRecipeOutcome;
import dev.anvilcraft.lib.v2.recipe.outcome.PlannedItem;
import dev.anvilcraft.lib.v2.recipe.predicate.IRecipePredicate;
import dev.anvilcraft.lib.v2.recipe.predicate.block.HasBlockIngredient;
import dev.anvilcraft.lib.v2.recipe.predicate.item.HasItemIngredient;
import dev.anvilcraft.lib.v2.recipe.util.InWorldRecipeContext;
import dev.anvilcraft.lib.v2.recipe.util.InWorldRecipeManager;
import dev.anvilcraft.lib.v2.recipe.util.ItemBatchPlan;
import dev.anvilcraft.lib.v2.recipe.util.Range;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.api.recipe.CauldronProcessing;
import dev.dubhe.anvilcraft.block.entity.FishTankBlockEntity;
import dev.dubhe.anvilcraft.init.recipe.ModRecipeTriggers;
import dev.dubhe.anvilcraft.recipe.anvil.outcome.ConsumeBurningHeaterFuel;
import dev.dubhe.anvilcraft.recipe.anvil.outcome.DamageAnvil;
import dev.dubhe.anvilcraft.recipe.anvil.outcome.RoyalPreferenceOutcome;
import dev.dubhe.anvilcraft.recipe.anvil.predicate.block.HasCauldron;
import dev.dubhe.anvilcraft.recipe.anvil.predicate.block.HasCauldronProcessor;
import dev.dubhe.anvilcraft.recipe.anvil.wrap.AbstractProcessRecipe;
import dev.dubhe.anvilcraft.recipe.anvil.wrap.FastCookingRecipe;
import dev.dubhe.anvilcraft.recipe.anvil.wrap.ItemCompressRecipe;
import dev.dubhe.anvilcraft.recipe.anvil.wrap.NeutronIrradiationRecipe;
import dev.dubhe.anvilcraft.recipe.anvil.wrap.SolidLiquidRecipe;
import dev.dubhe.anvilcraft.recipe.anvil.wrap.SqueezingRecipe;
import dev.dubhe.anvilcraft.recipe.anvil.wrap.SuperHeatingRecipe;
import dev.dubhe.anvilcraft.recipe.anvil.wrap.TimeWarpRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/** 在鱼缸副本中匹配加工配方，将容量足够的批次及其流体变化一次提交，避免溢出产物成为掉落物。 */
public final class FishTankRecipes {
    // 附属模组可以重写 matches，只有明确要求全部物品条件成立的内置配方才提前排除。
    private static final Set<Class<?>> ITEM_RECIPES = Set.of(
        FastCookingRecipe.class, ItemCompressRecipe.class, NeutronIrradiationRecipe.class,
        SolidLiquidRecipe.class, SuperHeatingRecipe.class, TimeWarpRecipe.class
    );

    private FishTankRecipes() {
    }

    /** 返回是否已经处理本次触发；其他类型的配方交回世界内配方管理器。 */
    public static boolean trigger(InWorldRecipeManager manager, InWorldRecipeContext impact, FishTankBlockEntity tank) {
        final CauldronPrecheck precheck = new CauldronPrecheck(impact, tank);
        for (RecipeHolder<InWorldRecipe> holder : manager.recipeHolders.get(ModRecipeTriggers.ON_ANVIL_FALL_ON.get())) {
            final InWorldRecipe recipe = holder.value();
            if (!(recipe instanceof AbstractProcessRecipe<?> process) || process.getHasCauldron() == null) {
                boolean matches = recipe.matches(impact, impact.getLevel());
                while (!impact.getStack().isEmpty()) {
                    impact.pop(impact.getStack().getLast());
                }
                if (matches) {
                    return false;
                }
                continue;
            }
            int limit = batchLimit(process, impact, tank);
            if (limit == 0 || !precheck.allows(recipe, !ITEM_RECIPES.contains(recipe.getClass()))) {
                continue;
            }
            FishTankBlockEntity snapshot = tank.copyForRecipe();
            List<ItemStack> inputs = stacks(tank.getInput());
            List<BatchState> batches = new ArrayList<>();
            Predicate<ItemBatchPlan.Batch> prepare = batch -> prepare(holder, impact, tank, snapshot, batches, batch);
            ItemBatchPlan.SlotCapacity capacity = (slot, stack) -> stack.getMaxStackSize();
            ItemBatchPlan plan = tank.isProcessingOutput()
                ? ItemBatchPlan.shared(inputs, limit, capacity, prepare)
                : ItemBatchPlan.separate(inputs, stacks(tank.getOutputHandler()), limit, capacity, prepare);
            if (batches.isEmpty()) {
                continue;
            }
            if (plan.batches() > 0) {
                CompoundTag original = tank.saveWithFullMetadata(impact.getLevel().registryAccess());
                BatchState last = batches.get(plan.batches() - 1);
                for (int index = 0; index < plan.batches(); index++) {
                    if (batches.get(index).context().get(DamageAnvil.DAMAGE_ANVIL)) {
                        impact.put(DamageAnvil.DAMAGE_ANVIL, true);
                    }
                }
                impact.putAcceptor(AnvilCraft.of("fish_tank_batch"), ignored -> plan.commit(selected -> {
                    if (!original.equals(tank.saveWithFullMetadata(impact.getLevel().registryAccess()))) {
                        throw new IllegalStateException("Fish tank changed while planning recipes at " + tank.getBlockPos());
                    }
                    tank.applyRecipePlan(selected, last.fluid(), last.ignited());
                }));
            }
            return true;
        }
        return true;
    }

    private static int batchLimit(AbstractProcessRecipe<?> recipe, InWorldRecipeContext impact, FishTankBlockEntity tank) {
        int limit = Math.min(recipe.maxEfficiency(), AnvilLibRecipe.CONFIG.inWorldRecipeMaxEfficiency);
        if (recipe.getClass() == SqueezingRecipe.class) {
            for (var predicate : recipe.nonConflicting()) {
                if (predicate instanceof HasBlockIngredient block) {
                    BlockPos pos = BlockPos.containing(impact.getPos().add(block.getOffset()));
                    if (!block.getPredicate().testWithoutEntity(impact.getLevel().getBlockState(pos))) {
                        return 0;
                    }
                }
            }
            // 每批使用独立的方块缓存，提交前只能压榨同一位置的原料一次。
            return Math.min(limit, 1);
        }
        if (!ITEM_RECIPES.contains(recipe.getClass())) {
            return limit;
        }
        limit = itemLimit(recipe, tank.getInput(), limit);
        if (limit == 0) {
            return 0;
        }
        for (var predicate : recipe.nonConflicting()) {
            if (predicate instanceof HasCauldronProcessor processor) {
                BlockPos pos = BlockPos.containing(impact.getPos().add(processor.offset()));
                if (!CauldronProcessing.matches(processor.category(), impact.getLevel().getBlockState(pos))) {
                    return 0;
                }
            }
        }
        return limit;
    }

    private static int itemLimit(InWorldRecipe recipe, ResourceHandler<ItemResource> input, int limit) {
        var predicates = recipe.conflicting();
        int used = 0;
        boolean shared = false;
        int @Nullable [] candidates = null;
        for (int index = 0; index < predicates.size(); index++) {
            if (!(predicates.get(index) instanceof HasItemIngredient ingredient)) {
                continue;
            }
            var item = ingredient.getItem();
            @Nullable HolderSet<Item> types = item.items().orElse(null);
            if (types != null && !(types instanceof HolderSet.Direct<?>) && types.getClass() != HolderSet.Named.class) {
                continue;
            }
            // 扣料可能改变子谓词的结果，预检只使用物品类型和组件。
            int slots = 0;
            int available = 0;
            for (int slot = 0; slot < input.size(); slot++) {
                ItemResource resource = input.getResource(slot);
                int count = input.getAmountAsInt(slot);
                if (!resource.isEmpty() && count > 0) {
                    ItemStack stack = resource.toStack(1);
                    if ((types == null || stack.is(types)) && item.components().exact().test(stack)) {
                        available += count;
                        slots |= 1 << slot;
                    }
                }
            }
            if (available < item.count()) {
                return 0;
            }
            if (ingredient.isConsume()) {
                limit = Math.min(limit, available / item.count());
            }
            if (predicates.size() > 1 && input.size() <= 8) {
                if (candidates == null) {
                    candidates = new int[predicates.size()];
                }
                candidates[index] = slots;
                shared |= (used & slots) != 0;
                used |= slots;
            }
        }
        if (!shared || candidates == null) {
            return limit;
        }

        // 鱼缸两组库存各有八个槽。只检查命中槽的非空子集，避免无关原料的余量掩盖局部缺料。
        for (int group = used; group != 0; group = (group - 1) & used) {
            int consumed = 0;
            int reserved = 0;
            int covered = 0;
            for (int index = 0; index < candidates.length; index++) {
                int slots = candidates[index];
                if (slots == 0 || (slots & group) != slots) {
                    continue;
                }
                covered |= slots;
                var ingredient = (HasItemIngredient) predicates.get(index);
                if (ingredient.isConsume()) {
                    consumed += ingredient.getItem().count();
                } else {
                    reserved += ingredient.getItem().count();
                }
            }
            if (covered != group) {
                continue;
            }
            int stock = 0;
            for (int slots = group; slots != 0; slots &= slots - 1) {
                stock += input.getAmountAsInt(Integer.numberOfTrailingZeros(slots));
            }
            if (consumed + reserved > stock) {
                return 0;
            }
            // 催化剂每批归还，只需在最后一批扣料后留出一份。
            if (consumed > 0) {
                limit = Math.min(limit, (stock - reserved) / consumed);
            }
        }
        return limit;
    }

    private static boolean prepare(
        RecipeHolder<InWorldRecipe> holder, InWorldRecipeContext impact, FishTankBlockEntity tank,
        FishTankBlockEntity snapshot, List<BatchState> batches, ItemBatchPlan.Batch batch
    ) {
        final InWorldRecipe recipe = holder.value();
        InWorldRecipeContext context = new InWorldRecipeContext(impact.getLevel(), impact.getPos(), impact.getEntity());
        BlockCache blocks = new BlockCache(impact.getLevel());
        blocks.setBlockEntity(tank.getBlockPos(), snapshot);
        context.put(BlockCache.BLOCK_CACHE, blocks);
        SnapshotItems items = new SnapshotItems(context, snapshot.getInput(), tank.getInput(), tank.getBlockPos());
        context.put(ItemCache.ITEM_CACHE, items);
        if (!recipe.matches(context, impact.getLevel())) {
            return false;
        }
        final List<ItemStack> before = stacks(snapshot.getInput());
        context.beginBatch();
        if (recipe instanceof SuperHeatingRecipe) {
            context.put(RoyalPreferenceOutcome.IS_ROYAL_STEEL_RECIPE, true);
        }
        List<IRecipePredicate<?>> predicates = List.copyOf(context.getStack());
        predicates.forEach(predicate -> predicate.accept(context));
        List<PlannedItem> outside = new ArrayList<>();
        List<IRecipeOutcome<?>> effects = new ArrayList<>();
        for (IRecipeOutcome<?> outcome : recipe.outcomes()) {
            if (outcome instanceof IPlannedItemOutcome<?> planned) {
                for (PlannedItem result : planned.planWithChance(context)) {
                    if (BlockPos.containing(result.pos()).equals(tank.getBlockPos())) {
                        batch.produce(result.stack());
                    } else {
                        outside.add(result);
                    }
                }
            } else if (outcome instanceof DamageAnvil) {
                outcome.acceptWithChance(context);
            } else {
                effects.add(outcome);
            }
        }
        items.syncInputs();
        predicates.forEach(predicate -> predicate.clearStack(context));
        context.getStack().clear();
        ResourceHandler<ItemResource> after = snapshot.getInput();
        for (int slot = 0; slot < before.size(); slot++) {
            ItemStack stack = before.get(slot);
            int consumed = stack.getCount() - after.getAmountAsInt(slot);
            if (consumed > 0 && batch.take(value -> ItemStack.isSameItemSameComponents(value, stack), consumed).isEmpty()) {
                throw new IllegalStateException("Fish tank recipe reservation changed at " + tank.getBlockPos());
            }
        }
        context.put(ItemCache.ITEM_CACHE, new ItemCache(impact.getLevel()));
        FluidStack fluid = snapshot.getFluidHandler().getStack().copy();
        // 自动点燃会消耗物品，只在最终库存提交后统一处理。
        snapshot.setIgnited(snapshot.isIgnited() && FishTankBlockEntity.canIgnite(fluid));
        BatchState state = new BatchState(context, fluid, snapshot.isIgnited());
        batches.add(state);
        batch.afterCommit(() -> {
            blocks.setBlockEntity(tank.getBlockPos(), tank);
            for (IRecipeOutcome<?> effect : effects) {
                effect.acceptWithChance(effect instanceof ConsumeBurningHeaterFuel ? impact : context);
            }
            outside.forEach(result -> result.accept(context));
            NeoForge.EVENT_BUS.post(new InWorldRecipeEvent(recipe.getType(), holder.id().identifier(), recipe, context));
            long batchId = context.getBatchId();
            context.afterCommit(() -> NeoForge.EVENT_BUS.post(new InWorldRecipeCommittedEvent(
                recipe.getType(), holder.id().identifier(), recipe, context, batchId
            )));
            context.accept();
        });
        return true;
    }

    private static List<ItemStack> stacks(ResourceHandler<ItemResource> handler) {
        List<ItemStack> stacks = new ArrayList<>(handler.size());
        for (int slot = 0; slot < handler.size(); slot++) {
            stacks.add(handler.getResource(slot).toStack(handler.getAmountAsInt(slot)));
        }
        return stacks;
    }

    private record BatchState(InWorldRecipeContext context, FluidStack fluid, boolean ignited) {
    }

    private static final class SnapshotItems extends ItemCache {
        private final List<ICacheElement> inputs = new ArrayList<>();
        private final Range bounds;

        private SnapshotItems(
            InWorldRecipeContext context, ResourceHandler<ItemResource> snapshot,
            ResourceHandler<ItemResource> source, BlockPos pos
        ) {
            super(context.getLevel());
            Vec3 center = Vec3.atCenterOf(pos);
            Vec3 size = new Vec3(1, 1, 1);
            this.bounds = Range.of(center, size);
            for (int slot = 0; slot < snapshot.size(); slot++) {
                this.inputs.add(new ItemResourceHandlerCacheElement(this, snapshot, slot, center, size) {
                    @Override
                    public Object getSource() {
                        return source;
                    }
                });
            }
        }

        @Override
        public ICacheInput getInput(
            Predicate<ItemStack> predicate, Vec3 pos, Vec3 range, Predicate<ICacheElement> sourceFilter
        ) {
            Range area = Range.of(pos, range);
            return new ICacheInputOutputImpl(predicate, this, pos, area,
                this.bounds.cross(area) ? this.inputs : List.of(),
                element -> sourceFilter.test(element) && predicate.test(element.getStack()));
        }

        private void syncInputs() {
            this.inputs.forEach(ICacheElement::sync);
        }
    }

    /**
     * 加工配方的坩埚条件预检，一次触发内复用同一个预检上下文。
     */
    private static final class CauldronPrecheck {
        private final InWorldRecipeContext impact;
        private final FishTankBlockEntity tank;
        private @Nullable InWorldRecipeContext context;

        private CauldronPrecheck(InWorldRecipeContext impact, FishTankBlockEntity tank) {
            this.impact = impact;
            this.tank = tank;
        }

        /**
         * 判断加工配方声明的坩埚条件在真实鱼缸上是否全部成立。
         *
         * <p>坩埚条件在昂贵的快照和批次规划之前就能判定，提前判定可以避免为必然失败的配方构建整套准备。</p>
         *
         * @param recipe 带坩埚条件的加工配方
         * @param checkProcessor 是否需要在这里预检 {@link HasCauldronProcessor}；内置物品配方已提前校验时传 {@code false}
         * @return 所有坩埚谓词都成立，或者配方里找不到坩埚谓词时为 true。非坩埚谓词不在这里判定，
         *     配方最终是否成立仍由 {@code prepare} 里的 {@code recipe.matches} 决定
         */
        private boolean allows(InWorldRecipe recipe, boolean checkProcessor) {
            @Nullable InWorldRecipeContext context = this.context;
            if (context == null) {
                // 此时快照尚未创建，真实鱼缸与随后创建的快照状态相同。
                context = new InWorldRecipeContext(this.impact.getLevel(), this.impact.getPos(), this.impact.getEntity());
                context.computeIfAbsent(BlockCache.BLOCK_CACHE).setBlockEntity(this.tank.getBlockPos(), this.tank);
                this.context = context;
            }
            for (IRecipePredicate<?> predicate : recipe.nonConflicting()) {
                if (!this.holds(predicate, context, checkProcessor)) {
                    return false;
                }
            }
            for (IRecipePredicate<?> predicate : recipe.conflicting()) {
                if (!this.holds(predicate, context, checkProcessor)) {
                    return false;
                }
            }
            return true;
        }

        /**
         * 判断单个谓词是否成立：非坩埚谓词不做判定，坩埚谓词调用自身的判定。
         * 指向鱼缸本位的 {@link HasCauldron} 直接走单层锅匹配，与模拟副本隔离附近实体锅的行为一致。
         *
         * @param predicate 配方谓词
         * @param context 只登记了真实鱼缸的预检上下文
         * @param checkProcessor 是否预检 {@link HasCauldronProcessor}
         * @return 谓词成立，或者谓词不需要预检时为 true
         */
        private boolean holds(IRecipePredicate<?> predicate, InWorldRecipeContext context, boolean checkProcessor) {
            if (predicate instanceof HasCauldron cauldron) {
                BlockPos pos = BlockPos.containing(context.getPos().add(cauldron.offset()));
                if (pos.equals(this.tank.getBlockPos())) {
                    return cauldron.matchesSingleTank(context.computeIfAbsent(BlockCache.BLOCK_CACHE), pos);
                }
                return cauldron.test(context);
            }
            if (predicate instanceof HasCauldronProcessor) {
                return !checkProcessor || predicate.test(context);
            }
            return true;
        }
    }
}
