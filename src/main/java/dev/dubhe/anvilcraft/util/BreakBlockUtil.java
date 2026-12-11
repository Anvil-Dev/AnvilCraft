package dev.dubhe.anvilcraft.util;

import dev.anvilcraft.lib.v2.util.Util;
import dev.dubhe.anvilcraft.api.entity.fakeplayer.AnvilCraftFakePlayers;
import dev.dubhe.anvilcraft.api.heat.HeatRecorder;
import dev.dubhe.anvilcraft.init.enchantment.ModEnchantments;
import dev.dubhe.anvilcraft.init.item.ModItemTags;
import dev.dubhe.anvilcraft.init.item.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public class BreakBlockUtil {
    private static @Nullable ItemStack DUMMY_SILK_TOUCH_TOOL = null;
    private static @Nullable ItemStack DUMMY_FORTUNE_5_TOOL = null;
    private static @Nullable ItemStack DUMMY_DISINTEGRATION_TOOL = null;
    private static final ItemStack SHEARS_INSTANCE = Items.SHEARS.getDefaultInstance();

    public static ItemStack getDummySilkTouchTool(ServerLevel level) {
        if (BreakBlockUtil.DUMMY_SILK_TOUCH_TOOL == null) {
            ItemStack tool = Items.NETHERITE_PICKAXE.getDefaultInstance();
            tool.set(DataComponents.CUSTOM_NAME, Component.literal("Dummy Silk Touch Tool"));
            level.holderLookup(Registries.ENCHANTMENT)
                .get(Enchantments.SILK_TOUCH)
                .ifPresent(e -> tool.enchant(e, 1));
            BreakBlockUtil.DUMMY_SILK_TOUCH_TOOL = tool;
        }
        return BreakBlockUtil.DUMMY_SILK_TOUCH_TOOL;
    }

    public static List<ItemStack> dropWithTool(ServerLevel level, BlockPos pos, ItemStack tool) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) return List.of();
        return BreakBlockUtil.dropWithTool(level, pos, state, level.getBlockEntity(pos), tool);
    }

    private static List<ItemStack> dropWithTool(
        ServerLevel level,
        BlockPos pos,
        BlockState state,
        @Nullable BlockEntity blockEntity,
        ItemStack tool
    ) {
        ServerPlayer fakePlayer = AnvilCraftFakePlayers.getDestroyer().offerPlayer(level);
        AnvilCraftFakePlayers.getDestroyer().enabledDestroy(fakePlayer, tool);
        try {
            LootParams.Builder builder = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos))
                .withParameter(LootContextParams.TOOL, tool)
                .withOptionalParameter(LootContextParams.THIS_ENTITY, fakePlayer)
                .withOptionalParameter(LootContextParams.BLOCK_ENTITY, blockEntity);
            return state.getDrops(builder);
        } finally {
            AnvilCraftFakePlayers.getDestroyer().disable(fakePlayer);
        }
    }

    public static List<ItemStack> drop(ServerLevel level, BlockPos pos) {
        return BreakBlockUtil.dropWithTool(level, pos, ItemStack.EMPTY);
    }

    public static List<ItemStack> drop(ServerLevel level, BlockPos pos, BlockMiningEffect effect) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) return List.of();
        return BreakBlockUtil.drop(level, pos, state, level.getBlockEntity(pos), effect, null);
    }

    public static List<ItemStack> drop(
        ServerLevel level,
        BlockPos pos,
        BlockState state,
        BlockMiningEffect effect,
        @Nullable ItemStack baseTool
    ) {
        return BreakBlockUtil.drop(level, pos, state, level.getBlockEntity(pos), effect, baseTool);
    }

    private static List<ItemStack> drop(
        ServerLevel level,
        BlockPos pos,
        BlockState state,
        @Nullable BlockEntity blockEntity,
        BlockMiningEffect effect,
        @Nullable ItemStack baseTool
    ) {
        ItemStack tool = baseTool == null ? BreakBlockUtil.createTool(level, state, effect) : effect.applyTo(level, baseTool);
        return BreakBlockUtil.dropWithTool(level, pos, state, blockEntity, tool);
    }

    public static List<ItemStack> dropVirtual(
        ServerLevel level,
        BlockPos origin,
        BlockState state,
        BlockMiningEffect effect
    ) {
        return BreakBlockUtil.drop(level, origin, state, null, effect, null);
    }

    public static List<ItemStack> dropSilkTouch(ServerLevel level, BlockPos pos) {
        return BreakBlockUtil.dropWithTool(level, pos, BreakBlockUtil.getDummySilkTouchTool(level));
    }

    public static List<ItemStack> dropForLaser(ServerLevel level, BlockPos pos, BlockMiningEffect effect) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) return List.of();
        return BreakBlockUtil.dropForLaser(level, pos, state, level.getBlockEntity(pos), effect);
    }

    private static List<ItemStack> dropForLaser(
        ServerLevel level,
        BlockPos pos,
        BlockState state,
        @Nullable BlockEntity blockEntity,
        BlockMiningEffect effect
    ) {
        if (effect.isDisintegration()) {
            return level.getRandom().nextFloat() <= 0.25f ? List.of(ModItems.EXP_GEM.asStack()) : List.of();
        }
        return BreakBlockUtil.drop(level, pos, state, blockEntity, effect, null);
    }

    public static List<ItemStack> dropVirtualForLaser(
        ServerLevel level,
        BlockPos origin,
        BlockState state,
        BlockMiningEffect effect
    ) {
        return BreakBlockUtil.dropForLaser(level, origin, state, null, effect);
    }

    public static Optional<BlockState> findOreForRawMaterial(
        ServerLevel level,
        BlockPos origin,
        ItemStack rawMaterial
    ) {
        Set<String> materials = new LinkedHashSet<>();
        for (TagKey<Item> tag : BuiltInRegistries.ITEM.wrapAsHolder(rawMaterial.getItem()).tags().toList()) {
            Identifier tagId = tag.location();
            if (tagId.getNamespace().equals("c") && tagId.getPath().startsWith("raw_materials/")) {
                materials.add(tagId.getPath().substring("raw_materials/".length()));
            }
        }
        materials.add(BuiltInRegistries.ITEM.getKey(rawMaterial.getItem()).getPath());

        BlockState fallback = null;
        for (String material : materials) {
            TagKey<Item> oreTag = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", "ores/" + material));
            for (Holder<Item> oreHolder : BuiltInRegistries.ITEM.getTagOrEmpty(oreTag)) {
                Block ore = Block.byItem(oreHolder.value());
                if (ore == Blocks.AIR) {
                    continue;
                }
                BlockState oreState = ore.defaultBlockState();
                List<ItemStack> normalDrops = BreakBlockUtil.dropVirtual(level, origin, oreState, BlockMiningEffect.NORMAL);
                if (normalDrops.stream().noneMatch(stack -> stack.is(rawMaterial.getItem()))) {
                    continue;
                }
                if (oreState.is(Tags.BlockItems.ORES_IN_GROUND_DEEPSLATE.block())) {
                    return Optional.of(oreState);
                }
                if (fallback == null) {
                    fallback = oreState;
                }
            }
        }
        return Optional.ofNullable(fallback);
    }

    public static List<ItemStack> dropSmelt(ServerLevel level, BlockPos pos) {
        List<ItemStack> drops = BreakBlockUtil.drop(level, pos);
        if (
            drops.size() == 1
            && drops.getFirst().is(ModItemTags.HEATABLE_BLOCKS)
            && Util.instanceOfAny(drops.getFirst().getItem(), BlockItem.class)
        ) {
            return List.of(
                HeatRecorder.getNextTierHeatableBlock(level, pos, Block.byItem(drops.getFirst().getItem()).defaultBlockState())
                    .map(block -> block.asItem().getDefaultInstance())
                    .orElse(ItemStack.EMPTY)
            );
        }
        return new ArrayList<>(
            drops.stream()
                .map(item -> BreakBlockUtil.smeltDrop(level, item))
                .toList()
        );
    }

    private static ItemStack smeltDrop(ServerLevel level, ItemStack item) {
        SingleRecipeInput input = new SingleRecipeInput(item);
        var recipe = level.recipeAccess().getRecipeFor(RecipeType.SMELTING, input, level);
        if (recipe.isEmpty()) return item;
        return recipe.get().value().assemble(input);
    }

    public static ItemStack getDummyFortune5Tool(ServerLevel level) {
        if (BreakBlockUtil.DUMMY_FORTUNE_5_TOOL == null) {
            ItemStack tool = Items.NETHERITE_PICKAXE.getDefaultInstance();
            tool.set(DataComponents.CUSTOM_NAME, Component.literal("Dummy Fortune 5 Tool"));
            level.holderLookup(Registries.ENCHANTMENT)
                .get(Enchantments.FORTUNE)
                .ifPresent(e -> tool.enchant(e, 5));
            BreakBlockUtil.DUMMY_FORTUNE_5_TOOL = tool;
        }
        return BreakBlockUtil.DUMMY_FORTUNE_5_TOOL;
    }

    public static List<ItemStack> dropFortune5(ServerLevel level, BlockPos pos) {
        return BreakBlockUtil.dropWithTool(level, pos, BreakBlockUtil.getDummyFortune5Tool(level));
    }

    public static List<ItemStack> dropSilkTouchOrShears(ServerLevel level, BlockPos pos) {
        List<ItemStack> drops = BreakBlockUtil.dropWithTool(level, pos, BreakBlockUtil.SHEARS_INSTANCE);
        if (drops.stream().allMatch(ItemStack::isEmpty)) return BreakBlockUtil.dropSilkTouch(level, pos);
        return drops;
    }

    public static List<ItemStack> dropFromSnowLayers(BlockState state) {
        if (!state.hasProperty(SnowLayerBlock.LAYERS)) return List.of();
        int layers = state.getValue(SnowLayerBlock.LAYERS);
        return List.of(layers <= 7 ? new ItemStack(Blocks.SNOW, layers) :
            Blocks.SNOW_BLOCK.asItem().getDefaultInstance());
    }

    public static ItemStack createTool(ServerLevel level, BlockState state, BlockMiningEffect effect) {
        ItemStack tool = state.is(Blocks.SNOW)
            ? Items.NETHERITE_SHOVEL.getDefaultInstance()
            : Items.NETHERITE_PICKAXE.getDefaultInstance();
        tool.set(DataComponents.CUSTOM_NAME, Component.literal("AnvilCraft Mining Tool"));
        return effect.applyTo(level, tool);
    }

    public static int getExperience(
        ServerLevel level,
        BlockPos pos,
        BlockState state,
        BlockMiningEffect effect
    ) {
        ItemStack tool = BreakBlockUtil.createTool(level, state, effect);
        ServerPlayer fakePlayer = AnvilCraftFakePlayers.getDestroyer().offerPlayer(level);
        AnvilCraftFakePlayers.getDestroyer().enabledDestroy(fakePlayer, tool);
        try {
            int experience = state.getExpDrop(level, pos, level.getBlockEntity(pos), fakePlayer, tool);
            return EnchantmentHelper.processBlockExperience(level, tool, experience);
        } finally {
            AnvilCraftFakePlayers.getDestroyer().disable(fakePlayer);
        }
    }

    public static void dropExperience(
        ServerLevel level,
        BlockPos pos,
        BlockState state,
        BlockMiningEffect effect
    ) {
        ExperienceOrb.award(level, Vec3.atCenterOf(pos), BreakBlockUtil.getExperience(level, pos, state, effect));
    }

    public static ItemStack getDummyDisintegrationTool(ServerLevel level) {
        if (BreakBlockUtil.DUMMY_DISINTEGRATION_TOOL == null) {
            ItemStack tool = Items.NETHERITE_PICKAXE.getDefaultInstance();
            tool.set(DataComponents.CUSTOM_NAME, Component.literal("Dummy Disintegration Tool"));
            level.holderLookup(Registries.ENCHANTMENT)
                .get(ModEnchantments.DISINTEGRATION_KEY)
                .ifPresent(e -> tool.enchant(e, 1));
            BreakBlockUtil.DUMMY_DISINTEGRATION_TOOL = tool;
        }
        return BreakBlockUtil.DUMMY_DISINTEGRATION_TOOL;
    }
}
