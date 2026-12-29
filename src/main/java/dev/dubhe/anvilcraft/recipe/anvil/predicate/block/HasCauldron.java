package dev.dubhe.anvilcraft.recipe.anvil.predicate.block;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.anvilcraft.lib.v2.codec.StreamCodecUtil;
import dev.anvilcraft.lib.v2.recipe.cache.BlockCache;
import dev.anvilcraft.lib.v2.recipe.predicate.IRecipePredicate;
import dev.anvilcraft.lib.v2.recipe.util.InWorldRecipeContext;
import dev.anvilcraft.lib.v2.recipe.util.InWorldRecipeData;
import dev.anvilcraft.lib.v2.util.MathUtil;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.api.block.ICauldron;
import dev.dubhe.anvilcraft.api.block.IIgnitableCauldron;
import dev.dubhe.anvilcraft.api.entity.IEntityCauldron;
import dev.dubhe.anvilcraft.api.fluid.IFluidResourceHandlerHolder;
import dev.dubhe.anvilcraft.api.fluid.LargeCauldronFluidHandler;
import dev.dubhe.anvilcraft.block.entity.FishTankBlockEntity;
import dev.dubhe.anvilcraft.block.entity.LargeCauldronBlockEntity;
import dev.dubhe.anvilcraft.block.workstation.FishTankBlock;
import dev.dubhe.anvilcraft.entity.FallingSpectralBlockEntity;
import dev.dubhe.anvilcraft.init.recipe.ModRecipePredicateTypes;
import dev.dubhe.anvilcraft.item.tool.AnvilHammerItem;
import dev.dubhe.anvilcraft.recipe.anvil.util.WrapUtils;
import dev.dubhe.anvilcraft.util.CauldronUtil;
import dev.dubhe.anvilcraft.util.CompatUtil;
import dev.dubhe.anvilcraft.util.FluidStackPredicate;
import net.minecraft.advancements.predicates.MinMaxBounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.CauldronFluidContent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidStackTemplate;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;

/**
 * 炼药锅条件谓词
 *
 * <p>用于检查指定位置是否存在特定炼药锅的谓词条件，并在配方完成后处理炼药锅中的流体</p>
 *
 * @param offset    偏移量
 * @param fluid     流体谓词
 * @param consume   消耗量
 * @param transforms 转换后的流体栈列表，每个栈的数量为产生量
 * @param chance    转换成功的概率
 * @param ignited   是否需要点燃
 */
public record HasCauldron(
    Vec3 offset,
    FluidStackPredicate fluid,
    int consume,
    List<FluidStackTemplate> transforms,
    float chance,
    boolean ignited
) implements IRecipePredicate<HasCauldron> {
    public static final Identifier EMPTY = Identifier.withDefaultNamespace("empty");
    public static final Identifier NULL = Identifier.withDefaultNamespace("null");

    public static FluidStackPredicate legacyFluid(Identifier fluid, @Nullable Identifier tag) {
        if (tag != null) return FluidStackPredicate.builder().fluid(TagKey.create(Registries.FLUID, tag)).build();
        if (fluid.equals(EMPTY)) return FluidStackPredicate.builder().amount(0).build();
        if (fluid.equals(NULL)) return FluidStackPredicate.ANY;
        return FluidStackPredicate.builder().fluid(BuiltInRegistries.FLUID.getValue(fluid)).build();
    }

    public static List<FluidStackTemplate> legacyTransforms(Identifier fluid, int amount) {
        if (amount < 0 || amount > 0 && !isNotEmpty(fluid)) {
            throw new IllegalArgumentException("Invalid legacy cauldron output");
        }
        return amount == 0 ? List.of() : List.of(new FluidStackTemplate(BuiltInRegistries.FLUID.getValue(fluid), amount));
    }

    public static boolean isNotEmpty(Identifier fluid) {
        return !fluid.equals(EMPTY) && !fluid.equals(NULL);
    }

    private static final List<EntityCauldronSelector> ENTITY_CAULDRON_SELECTORS = new CopyOnWriteArrayList<>();

    private static final InWorldRecipeData<ContextCache> CONTEXT_CACHE = InWorldRecipeData.of(
        AnvilCraft.of("has_cauldron_context_cache"),
        (context, key) -> new ContextCache()
    );

    private static final class ContextCache {
        private final Map<BlockPos, List<IEntityCauldron>> entityCauldrons = new ConcurrentHashMap<>();
    }

    /**
     * 在最近实体锅查找之后调用。查询不得改变世界状态。
     */
    public static void registerEntityCauldronSelector(EntityCauldronSelector selector) {
        ENTITY_CAULDRON_SELECTORS.add(selector);
    }

    @FunctionalInterface
    public interface EntityCauldronSelector {
        @Nullable
        IEntityCauldron select(InWorldRecipeContext context, BlockPos pos, @Nullable IEntityCauldron current);
    }

    private static final Codec<List<FluidStackTemplate>> TRANSFORMS_CODEC = Codec
        .either(FluidStackTemplate.CODEC, FluidStackTemplate.CODEC.listOf())
        .xmap(
            either -> either.map(List::of, Function.identity()),
            transforms -> transforms.size() == 1 ? Either.left(transforms.getFirst()) : Either.right(transforms)
        );
    private static final FluidStackPredicate EMPTY_PREDICATE = FluidStackPredicate.builder().amount(0).build();

    /**
     * 构造一个炼药锅条件谓词
     *
     * @param offset    偏移量
     * @param fluid     流体谓词
     * @param consume   消耗量
     * @param transforms 转换后的流体栈列表
     * @param chance    转换成功的概率
     * @param ignited   是否需要点燃
     */
    public HasCauldron {
        transforms = List.copyOf(transforms);
    }

    public HasCauldron(Vec3 offset, Identifier fluid, int consume, Identifier transform, int produce,
                       float chance, boolean ignited, @Nullable Identifier fluidTag) {
        this(offset, legacyFluid(fluid, fluidTag), consume, legacyTransforms(transform, produce), chance, ignited);
    }

    /**
     * 创建一个空的炼药锅条件谓词
     *
     * @param offset 偏移量
     * @return HasCauldron实例
     */
    public static HasCauldron empty(Vec3 offset) {
        return new HasCauldron(offset, EMPTY_PREDICATE, 0, List.of(), 1.0f, false);
    }

    @Override
    public boolean test(InWorldRecipeContext context) {
        if (!this.hasValidAmounts()) {
            return false;
        }

        BlockPos pos = BlockPos.containing(context.getPos().add(this.offset()));
        BlockCache cache = context.computeIfAbsent(BlockCache.BLOCK_CACHE);
        BlockState state = cache.getBlockState(pos);
        @Nullable IEntityCauldron entityCauldron = isFishTankSnapshot(cache, pos, state) ? null : findEntityCauldron(context, pos);
        if (!state.is(BlockTags.CAULDRONS) && entityCauldron == null) {
            return false;
        }
        if (this.hasMultipleFluidOutputs() && !HasCauldron.supportsMultipleFluidOutputs(cache, pos)) {
            return false;
        }

        if (cache.getBlockEntity(pos) instanceof LargeCauldronBlockEntity cauldron) {
            if (context.getEntity() instanceof AnvilHammerItem.HammerAnvil || context.getEntity() instanceof FallingSpectralBlockEntity) {
                return false;
            }
            if (
                this.consume() > LargeCauldronFluidHandler.tankCapacity()
                || this.transforms().stream()
                    .anyMatch(transform -> transform.amount() > LargeCauldronFluidHandler.tankCapacity())
            ) {
                return false;
            }
            return cauldron.testFluidRecipe(context, this);
        }

        return this.matchesSingleTank(cache, pos, entityCauldron);
    }

    /** 检查方块内单层流体的需求和剩余容量，供鱼缸预览读取当前流体。 */
    public boolean matchesSingleTank(BlockCache cache, BlockPos pos) {
        return this.hasValidAmounts() && !this.hasMultipleFluidOutputs()
            && cache.getBlockState(pos).is(BlockTags.CAULDRONS) && this.matchesSingleTank(cache, pos, null);
    }

    private boolean matchesSingleTank(BlockCache cache, BlockPos pos, @Nullable IEntityCauldron entityCauldron) {
        double capacity = HasCauldron.getCapacity(cache, pos, entityCauldron);
        int produced = this.produce();
        if (this.consume() > capacity || produced > capacity) {
            return false;
        }
        FluidStack curFluid = HasCauldron.getCurFluidStack(cache, pos, entityCauldron);
        if (this.hasCheck() && !this.matchesFluid(curFluid)) {
            return false;
        }
        // 单层锅中只检查流体、不消耗流体的配方也需要一桶存量。
        if (this.hasCheck() && !this.requiresEmptyCauldron() && this.consume() == 0
            && HasCauldron.getCur(cache, pos, entityCauldron) < 1000) {
            return false;
        }
        if (this.ignited) {
            if (entityCauldron != null) {
                if (!entityCauldron.anvilcraft$isIgnited()) {
                    return false;
                }
            } else if (!(cache.getBlockState(pos).getBlock() instanceof IIgnitableCauldron cauldron) || !cauldron.isIgnited(cache, pos)) {
                return false;
            }
        }
        if (this.consume() == 0 && produced == 0) {
            return true;
        }
        double cur = HasCauldron.getCur(cache, pos, entityCauldron);
        if (this.consume() > cur) {
            return false;
        }
        double afterConsume = cur - this.consume();
        if (afterConsume + produced > capacity) {
            return false;
        }
        return cur <= 0 || this.transforms().isEmpty()
            || FluidStack.isSameFluidSameComponents(curFluid, this.transforms().getFirst().create()) || afterConsume == 0;
    }

    private boolean hasValidAmounts() {
        return !(this.consume() < 0 || this.chance() < 0 || this.chance() > 1
            || this.fluid().amount().flatMap(MinMaxBounds.Ints::max).map(max -> this.consume() > max).orElse(false));
    }

    @Override
    public void accept(InWorldRecipeContext context) {
        BlockPos pos = BlockPos.containing(context.getPos().add(this.offset()));
        BlockCache cache = context.computeIfAbsent(BlockCache.BLOCK_CACHE);
        if (cache.getBlockEntity(pos) instanceof LargeCauldronBlockEntity cauldron) {
            cauldron.acceptFluidRecipe(context);
            return;
        }
        if (context.getLevel().getRandom().nextFloat() > this.chance()) return;
        if (this.consume() == 0 && this.transforms().isEmpty()) return;

        @Nullable IEntityCauldron entityCauldron = isFishTankSnapshot(cache, pos, cache.getBlockState(pos))
            ? null : findEntityCauldron(context, pos);
        FluidStack curFluid = HasCauldron.getCurFluidStack(cache, pos, entityCauldron);
        double cur = HasCauldron.getCur(cache, pos, entityCauldron);
        double afterConsume = cur - this.consume();
        double amount = afterConsume + this.produce();

        FluidStack newFluid = this.transforms().isEmpty() ? curFluid : this.transforms().getFirst().create();
        if (amount > 0 && !newFluid.isEmpty()) {
            HasCauldron.applyFluid(context, pos, newFluid, amount, this.ignited, entityCauldron);
        } else {
            HasCauldron.applyEmpty(context, pos, entityCauldron);
        }

        context.putAcceptor(BlockCache.BLOCK_CACHE.location(), BlockCache.DEFAULT_ACCEPTOR);
    }

    @Override
    public void snapshot(InWorldRecipeContext context) {
        LargeCauldronBlockEntity cauldron = this.getLargeCauldron(context);
        if (cauldron != null) cauldron.snapshotFluidRecipe(context, this);
    }

    @Override
    public void rollback(InWorldRecipeContext context) {
        LargeCauldronBlockEntity cauldron = this.getLargeCauldron(context);
        if (cauldron != null) cauldron.rollbackFluidRecipe(context);
    }

    @Override
    public void clearStack(InWorldRecipeContext context) {
        LargeCauldronBlockEntity cauldron = this.getLargeCauldron(context);
        if (cauldron != null) cauldron.clearFluidRecipeStack(context);
    }

    private @Nullable LargeCauldronBlockEntity getLargeCauldron(InWorldRecipeContext context) {
        BlockPos pos = BlockPos.containing(context.getPos().add(this.offset()));
        BlockCache cache = context.computeIfAbsent(BlockCache.BLOCK_CACHE);
        return cache.getBlockEntity(pos) instanceof LargeCauldronBlockEntity cauldron ? cauldron : null;
    }

    /**
     * 创建一个构建器
     *
     * @return 构建器实例
     */
    public static Builder builder() {
        return new Builder();
    }

    public int produce() {
        if (this.transforms.isEmpty()) {
            return 0;
        }
        int total = 0;
        for (FluidStackTemplate transform : this.transforms) {
            total += transform.amount();
        }
        return total;
    }

    public boolean hasMultipleFluidOutputs() {
        return this.transforms.size() > 1;
    }

    public boolean hasCheck() {
        return this.fluid().fluids().isPresent()
               || this.fluid().component().map(predicate -> !predicate.patch().isEmpty() || predicate.isNegate()).orElse(false)
               || this.fluid().amount().isPresent()
               || this.fluid().isNegate();
    }

    public boolean requiresEmptyCauldron() {
        return this.fluid().equals(EMPTY_PREDICATE);
    }

    /**
     * 检查当前流体是否匹配条件
     *
     * @param curFluid 当前流体栈
     * @return 是否匹配
     */
    public boolean matchesFluid(FluidStack curFluid) {
        return this.fluid().test(curFluid);
    }

    private static boolean supportsMultipleFluidOutputs(BlockCache cache, BlockPos pos) {
        if (cache.getBlockEntity(pos) instanceof ICauldron cauldron) {
            return cauldron.supportsMultipleFluidOutputs();
        }
        return cache.getBlockState(pos).getBlock() instanceof ICauldron cauldron
               && cauldron.supportsMultipleFluidOutputs();
    }

    public static double getCapacity(BlockCache cache, BlockPos pos) {
        return getCapacity(cache, pos, null);
    }

    private static double getCapacity(BlockCache cache, BlockPos pos, @Nullable IEntityCauldron entityCauldron) {
        ResourceHandler<FluidResource> handler = getFluidHandler(cache, pos, entityCauldron);
        return handler == null ? 1000 : handler.getCapacityAsInt(0, handler.getResource(0));
    }

    private static FluidStack getCurFluidStack(
        BlockCache cache,
        BlockPos pos,
        @Nullable IEntityCauldron entityCauldron
    ) {
        ResourceHandler<FluidResource> handler = getFluidHandler(cache, pos, entityCauldron);
        if (handler != null) return handler.getResource(0).toStack(handler.getAmountAsInt(0));
        Fluid fluid = cache.getBlockState(pos).getBlock() instanceof IIgnitableCauldron cauldron
                      ? cauldron.getFluid(cache, pos)
                      : BuiltInRegistries.FLUID.getValue(WrapUtils.cauldron2Fluid(cache.getBlockState(pos).getBlock()));
        return new FluidStack(fluid, (int) Math.round(getCur(cache, pos)));
    }

    private static double getCur(BlockCache cache, BlockPos pos, @Nullable IEntityCauldron entityCauldron) {
        ResourceHandler<FluidResource> handler = getFluidHandler(cache, pos, entityCauldron);
        if (handler != null) return handler.getResource(0).toStack(handler.getAmountAsInt(0)).getAmount();
        BlockState state = cache.getBlockState(pos);
        if (state.is(Blocks.CAULDRON)) return 0.0;
        IntegerProperty property = CauldronUtil.LEVEL_4;
        Optional<Integer> value = state.getOptionalValue(property);
        if (value.isEmpty()) {
            property = CauldronUtil.LEVEL_3;
            value = state.getOptionalValue(property);
        }
        IntegerProperty finalProperty = property;
        return value.map(layer -> (double) layer / finalProperty.max * 1000.0).orElse(1000.0);
    }

    private static double getCur(BlockCache cache, BlockPos pos) {
        return getCur(cache, pos, null);
    }

    public static void applyEmpty(InWorldRecipeContext ctx, BlockPos pos) {
        HasCauldron.applyEmpty(ctx, pos, null);
    }

    private static void applyEmpty(
        InWorldRecipeContext ctx,
        BlockPos pos,
        @Nullable IEntityCauldron entityCauldron
    ) {
        ResourceHandler<FluidResource> handler = HasCauldron.getFluidHandler(ctx, pos, entityCauldron);
        if (handler == null) return;
        FluidResource resource = handler.getResource(0);
        if (resource.isEmpty()) {
            HasCauldron.replaceWithEmptyCauldron(ctx, pos, entityCauldron);
            return;
        }
        try (Transaction transaction = Transaction.openRoot()) {
            handler.extract(resource, Integer.MAX_VALUE, transaction);
            transaction.commit();
        }
        HasCauldron.replaceWithEmptyCauldron(ctx, pos, entityCauldron);
    }

    private static void replaceWithEmptyCauldron(
        InWorldRecipeContext ctx,
        BlockPos pos,
        @Nullable IEntityCauldron entityCauldron
    ) {
        if (entityCauldron != null) return;
        BlockCache cache = ctx.computeIfAbsent(BlockCache.BLOCK_CACHE);
        if (cache.getBlockEntity(pos) != null) return;
        if (!cache.getBlockState(pos).is(BlockTags.CAULDRONS)) return;
        cache.setBlock(pos, Blocks.CAULDRON);
    }

    public static void applyFluid(InWorldRecipeContext ctx, BlockPos pos, FluidStack fluid, double mb, boolean ignited) {
        HasCauldron.applyFluid(ctx, pos, fluid, mb, ignited, null);
    }

    private static void applyFluid(
        InWorldRecipeContext ctx,
        BlockPos pos,
        FluidStack fluid,
        double mb,
        boolean ignited,
        @Nullable IEntityCauldron entityCauldron
    ) {
        if (HasCauldron.usesCauldronBlock(ctx, pos, entityCauldron, fluid)) {
            HasCauldron.setCauldronFluid(ctx, pos, fluid, mb, ignited);
            return;
        }
        ResourceHandler<FluidResource> handler = HasCauldron.getFluidHandler(ctx, pos, entityCauldron);
        if (handler == null) return;
        BlockCache cache = ctx.computeIfAbsent(BlockCache.BLOCK_CACHE);
        if (cache.getBlockState(pos).getBlock() instanceof IIgnitableCauldron cauldron) {
            if (cauldron.isIgnited(cache, pos)) ignited = true;
        }
        if (entityCauldron != null && entityCauldron.anvilcraft$isIgnited()) ignited = true;
        try (Transaction transaction = Transaction.openRoot()) {
            FluidResource resource = FluidResource.of(fluid);
            FluidResource handlerResource = handler.getResource(0);
            if (!handlerResource.equals(resource) && !handlerResource.isEmpty()) {
                handler.extract(handlerResource, Integer.MAX_VALUE, transaction);
            }
            int amount = (int) Math.round(mb);
            amount -= handler.getAmountAsInt(0);
            if (amount < 0) {
                handler.extract(resource, -amount, transaction);
            } else {
                handler.insert(resource, amount, transaction);
            }
            transaction.commit();
        }
        if (cache.getBlockState(pos).getBlock() instanceof IIgnitableCauldron cauldron) {
            if (cauldron.isIgnited(cache, pos) != ignited) {
                cauldron.setIgnited(cache, pos, ignited);
            }
        }
        if (entityCauldron != null && entityCauldron.anvilcraft$isIgnited() != ignited) {
            entityCauldron.anvilcraft$setIgnited(ignited);
        }
    }

    private static boolean usesCauldronBlock(
        InWorldRecipeContext ctx,
        BlockPos pos,
        @Nullable IEntityCauldron entityCauldron,
        FluidStack fluid
    ) {
        if (entityCauldron != null) return false;
        if (!fluid.isComponentsPatchEmpty()) return false;
        CauldronFluidContent content = CauldronFluidContent.getForFluid(fluid.getFluid());
        if (content == null) return false;
        if (content.levelProperty == null) return false;
        if (content.maxLevel != CauldronUtil.maxLevel(content.block)) return false;
        BlockCache cache = ctx.computeIfAbsent(BlockCache.BLOCK_CACHE);
        if (cache.getBlockEntity(pos) != null) return false;
        BlockState state = cache.getBlockState(pos);
        return state.is(BlockTags.CAULDRONS) && !state.hasBlockEntity();
    }

    private static void setCauldronFluid(InWorldRecipeContext ctx, BlockPos pos, FluidStack fluid, double mb, boolean ignited) {
        CauldronFluidContent content = CauldronFluidContent.getForFluid(fluid.getFluid());
        if (content == null) return;
        Block cauldron = content.block;
        int maxLevel = CauldronUtil.maxLevel(cauldron);
        int totalAmount = Math.max(1, content.totalAmount);
        int level = maxLevel > 1 ? (int) Math.round(mb / totalAmount * maxLevel) : 1;
        BlockState state = CauldronUtil.getStateFromContentAndLevel(cauldron, level);
        BlockCache cache = ctx.computeIfAbsent(BlockCache.BLOCK_CACHE);
        if (cache.getBlockState(pos).getBlock() instanceof IIgnitableCauldron currentCauldron) {
            ignited |= currentCauldron.isIgnited(cache, pos);
        }
        cache.setBlock(pos, state);
        if (state.getBlock() instanceof IIgnitableCauldron ignitableCauldron) {
            ignitableCauldron.setIgnited(cache, pos, ignited);
        }
    }

    private static @Nullable ResourceHandler<FluidResource> getFluidHandler(
        BlockCache cache,
        BlockPos pos,
        @Nullable IEntityCauldron entityCauldron
    ) {
        if (entityCauldron != null) return entityCauldron.getFluidHandler();
        return cache.getBlockEntity(pos) instanceof IFluidResourceHandlerHolder holder ? holder.getFluidHandler() : null;
    }

    private static @Nullable ResourceHandler<FluidResource> getFluidHandler(
        InWorldRecipeContext ctx,
        BlockPos pos,
        @Nullable IEntityCauldron entityCauldron
    ) {
        if (entityCauldron != null) {
            return entityCauldron.getFluidHandler();
        }
        BlockCache cache = ctx.computeIfAbsent(BlockCache.BLOCK_CACHE);
        if (cache.getBlockEntity(pos) instanceof IFluidResourceHandlerHolder holder) {
            return holder.getFluidHandler();
        }
        return ctx.getLevel().getCapability(Capabilities.Fluid.BLOCK, pos, null);
    }

    public static List<IEntityCauldron> getEntityCauldronCandidates(
        InWorldRecipeContext context,
        BlockPos pos
    ) {
        ContextCache contextCache = context.computeIfAbsent(CONTEXT_CACHE);
        return contextCache.entityCauldrons.computeIfAbsent(pos.immutable(), lookupPos -> {
            List<Entity> entities = context.getLevel().getEntitiesOfClass(
                Entity.class,
                new AABB(lookupPos).inflate(0.0625),
                entity -> entity.isAlive() && entity instanceof IEntityCauldron
            );
            List<IEntityCauldron> candidates = new ArrayList<>(entities.size());
            for (Entity entity : entities) {
                candidates.add((IEntityCauldron) entity);
            }
            return List.copyOf(candidates);
        });
    }

    private static boolean isFishTankSnapshot(BlockCache cache, BlockPos pos, BlockState state) {
        // 鱼缸副本没有世界引用。模拟批次可能因输出已满而被舍弃，此时不能对附近的实体锅执行流体操作。
        return state.getBlock() instanceof FishTankBlock
            && cache.getBlockEntity(pos) instanceof FishTankBlockEntity tank && !tank.hasLevel();
    }

    private static @Nullable IEntityCauldron findEntityCauldron(InWorldRecipeContext context, BlockPos pos) {
        List<IEntityCauldron> candidates = getEntityCauldronCandidates(context, pos);
        if (candidates.isEmpty() && ENTITY_CAULDRON_SELECTORS.isEmpty()) {
            return null;
        }
        Vec3 center = Vec3.atCenterOf(pos);
        AABB lookupArea = new AABB(pos).inflate(0.0625);
        @Nullable IEntityCauldron closest = null;
        double closestDistance = Double.POSITIVE_INFINITY;
        for (IEntityCauldron candidate : candidates) {
            Entity entity = (Entity) candidate;
            if (!entity.isAlive() || !entity.getBoundingBox().intersects(lookupArea)) {
                continue;
            }
            double distance = entity.getBoundingBox().getCenter().distanceToSqr(center);
            if (distance >= closestDistance) {
                continue;
            }
            closest = candidate;
            closestDistance = distance;
        }
        for (EntityCauldronSelector selector : ENTITY_CAULDRON_SELECTORS) {
            closest = selector.select(context, pos, closest);
        }
        return closest;
    }

    /**
     * 根据流体ID获取默认的炼药锅方块
     *
     * @param fluid 流体
     * @return 炼药锅方块
     */
    public static Block getDefaultCauldron(Fluid fluid) {
        Identifier fluidId = BuiltInRegistries.FLUID.getKey(fluid);
        if (CompatUtil.F2C_TRANSFORM.containsKey(fluidId)) return CompatUtil.F2C_TRANSFORM.get(fluidId).get();
        String namespace = fluidId.getNamespace();
        String path = fluidId.getPath();
        Identifier cauldron = Identifier.fromNamespaceAndPath(namespace, "%s_cauldron".formatted(path));
        Holder.Reference<Block> reference = BuiltInRegistries.BLOCK.get(cauldron).orElse(null);
        Block block = Blocks.WATER_CAULDRON;
        if (reference != null) block = reference.value();
        return block;
    }

    public static Block getDefaultCauldron(FluidStackPredicate fluid) {
        return fluid.fluids().stream()
            .flatMap(HolderSet::stream)
            .map(Holder::value)
            .findFirst()
            .map(HasCauldron::getDefaultCauldron)
            .orElse(Blocks.CAULDRON);
    }

    @Override
    public Type getType() {
        return ModRecipePredicateTypes.HAS_CAULDRON.get();
    }

    /**
     * HasCauldron的类型
     */
    public static class Type implements IRecipePredicate.Type<HasCauldron> {
        /**
         * 编解码器
         */
        public final MapCodec<HasCauldron> codec = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Vec3.CODEC.fieldOf("offset").forGetter(HasCauldron::offset),
                FluidStackPredicate.CODEC.optionalFieldOf("fluid", FluidStackPredicate.ANY)
                    .forGetter(HasCauldron::fluid),
                Codec.INT.optionalFieldOf("consume", 0).forGetter(HasCauldron::consume),
                TRANSFORMS_CODEC.optionalFieldOf("transform", List.of())
                    .forGetter(HasCauldron::transforms),
                Codec.FLOAT.optionalFieldOf("chance", 1.0f).forGetter(HasCauldron::chance),
                Codec.BOOL.optionalFieldOf("ignited", false).forGetter(HasCauldron::ignited)
            ).apply(instance, HasCauldron::new)
        );

        /**
         * 流编解码器
         */
        public final StreamCodec<RegistryFriendlyByteBuf, HasCauldron> mapCodec = StreamCodec.composite(
            StreamCodecUtil.VEC3,
            HasCauldron::offset,
            FluidStackPredicate.STREAM_CODEC,
            HasCauldron::fluid,
            ByteBufCodecs.INT,
            HasCauldron::consume,
            FluidStackTemplate.STREAM_CODEC.apply(ByteBufCodecs.list()),
            HasCauldron::transforms,
            ByteBufCodecs.FLOAT,
            HasCauldron::chance,
            ByteBufCodecs.BOOL,
            HasCauldron::ignited,
            HasCauldron::new
        );

        @Override
        public MapCodec<HasCauldron> codec() {
            return this.codec;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, HasCauldron> streamCodec() {
            return this.mapCodec;
        }
    }

    /**
     * 构建器类，用于构建HasCauldron实例
     */
    public static class Builder {
        private Vec3 offset = Vec3.ZERO;
        private FluidStackPredicate fluid = FluidStackPredicate.ANY;
        private int consume = 0;
        private final List<FluidStackTemplate> transforms = new ArrayList<>();
        private float chance = 1.00F;
        private boolean ignited = false;

        /**
         * 设置偏移量
         *
         * @param offset 偏移量
         * @return 构建器实例
         */
        public Builder offset(Vec3 offset) {
            this.offset = offset;
            return this;
        }

        /**
         * 设置偏移量
         *
         * @param x X坐标偏移
         * @param y Y坐标偏移
         * @param z Z坐标偏移
         * @return 构建器实例
         */
        public Builder offset(double x, double y, double z) {
            return this.offset(new Vec3(x, y, z));
        }

        /**
         * 设置向下偏移
         *
         * @param below 向下偏移量
         * @return 构建器实例
         */
        public Builder below(double below) {
            return this.offset(Vec3.ZERO.subtract(0, below, 0));
        }

        /**
         * 设置向下偏移1格
         *
         * @return 构建器实例
         */
        public Builder below() {
            return this.below(1);
        }

        /**
         * 设置向上偏移
         *
         * @param above 向上偏移量
         * @return 构建器实例
         */
        public Builder above(double above) {
            return this.offset(Vec3.ZERO.add(0, above, 0));
        }

        /**
         * 设置向上偏移1格
         *
         * @return 构建器实例
         */
        public Builder above() {
            return this.above(1);
        }

        /**
         * 设置为空炼药锅
         *
         * @return 构建器实例
         */
        public Builder empty() {
            this.fluid = EMPTY_PREDICATE;
            return this;
        }

        /**
         * 设置流体ID
         *
         * @param fluid 流体ID
         * @return 构建器实例
         */
        public Builder fluid(Identifier fluid) {
            this.fluid = legacyFluid(fluid, null);
            return this;
        }

        public Builder fluid(FluidStackPredicate fluid) {
            this.fluid = fluid;
            return this;
        }

        public Builder fluid(Fluid fluid) {
            this.fluid = FluidStackPredicate.builder().fluid(fluid).build();
            return this;
        }

        public Builder fluid(Holder<Fluid> fluid) {
            this.fluid = FluidStackPredicate.builder().fluid(fluid).build();
            return this;
        }

        public Builder fluid(TagKey<Fluid> fluid) {
            this.fluid = FluidStackPredicate.builder().fluid(fluid).build();
            return this;
        }

        /**
         * 设置炼药锅方块
         *
         * @param cauldron 炼药锅方块
         * @return 构建器实例
         */
        public Builder cauldron(Block cauldron) {
            if (cauldron == Blocks.CAULDRON) return this.empty();
            return this.fluid(BuiltInRegistries.FLUID.getValue(WrapUtils.cauldron2Fluid(cauldron)));
        }

        public Builder transform(Fluid transform, int produce) {
            return this.transform(new FluidStackTemplate(transform, produce));
        }

        public Builder transform(Holder<Fluid> transform, int produce) {
            return this.transform(new FluidStackTemplate(transform, produce));
        }

        public Builder transform(FluidStack transform) {
            if (!transform.isEmpty()) this.transform(FluidStackTemplate.fromNonEmptyStack(transform));
            return this;
        }

        public Builder transform(FluidStackTemplate transform) {
            this.transforms.add(transform);
            return this;
        }

        public Builder transforms(List<FluidStackTemplate> transforms) {
            this.transforms.addAll(transforms);
            return this;
        }

        /**
         * 设置消耗指定单位流体
         *
         * @param consume 消耗量
         * @return 构建器实例
         */
        public Builder consume(int consume) {
            this.consume = consume;
            return this;
        }

        /**
         * 设置转换成功的概率
         *
         * @param chance 概率
         * @return 构建器实例
         */
        public Builder chance(float chance) {
            this.chance = MathUtil.clampWithProportion(chance, 0, 1);
            return this;
        }

        /**
         * 设置需要点燃锅
         *
         * @return 构建器实例
         */
        public Builder ignite() {
            this.ignited = true;
            return this;
        }

        /**
         * 构建HasCauldron实例
         *
         * @return HasCauldron实例
         */
        public HasCauldron build() {
            return new HasCauldron(
                this.offset,
                this.fluid,
                this.consume,
                this.transforms,
                this.chance,
                this.ignited
            );
        }
    }
}
