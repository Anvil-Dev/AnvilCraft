package dev.dubhe.anvilcraft.data.recipe;

import dev.anvilcraft.lib.v2.recipe.data.advancement.predicate.item.NotPredicate;
import dev.anvilcraft.lib.v2.recipe.init.LibDataComponentPredicates;
import dev.anvilcraft.lib.v2.registrum.providers.generators.RegistrumRecipeProvider;
import dev.anvilcraft.lib.v2.util.predicate.ItemIngredientPredicate;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.api.heat.HeatTier;
import dev.dubhe.anvilcraft.block.workstation.CorruptedBeaconBlock;
import dev.dubhe.anvilcraft.data.AnvilCraftDatagen;
import dev.dubhe.anvilcraft.init.block.ModBlocks;
import dev.dubhe.anvilcraft.init.item.ModComponents;
import dev.dubhe.anvilcraft.init.item.ModDataComponentPredicates;
import dev.dubhe.anvilcraft.init.item.ModItemTags;
import dev.dubhe.anvilcraft.init.item.ModItems;
import dev.dubhe.anvilcraft.init.recipe.ModRecipeTriggers;
import dev.dubhe.anvilcraft.item.property.predicate.ItemSavedEntityPredicate;
import dev.dubhe.anvilcraft.recipe.anvil.builder.ExtendInWorldRecipeBuilder;
import dev.dubhe.anvilcraft.recipe.anvil.outcome.ResentmentAmberOutcome;
import dev.dubhe.anvilcraft.recipe.anvil.wrap.TimeWarpRecipe;
import net.minecraft.advancements.predicates.DataComponentMatchers;
import net.minecraft.core.component.DataComponentExactPredicate;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;

import java.util.Map;

public class TimeWarpRecipeLoader {
    public static void init(RegistrumRecipeProvider provider) {
        timeWarp(provider, ModItemTags.RESIN, 1, ModItems.AMBER, 1);
        timeWarp(provider, Tags.BlockItems.OBSIDIANS_NORMAL.item(), 1, Items.CRYING_OBSIDIAN, 1);
        timeWarp(provider, Items.CHARCOAL, 1, Items.COAL, 2);
        timeWarp(provider, Tags.BlockItems.SANDS_COLORLESS.item(), 1, Items.DIRT, 1);
        timeWarp(provider, Tags.BlockItems.STORAGE_BLOCKS_IRON.item(), 1, Items.RAW_IRON, 3);
        timeWarp(provider, Tags.BlockItems.STORAGE_BLOCKS_GOLD.item(), 1, Items.RAW_GOLD, 3);
        timeWarp(provider, Tags.BlockItems.STORAGE_BLOCKS_COPPER.item(), 1, Items.RAW_COPPER, 3);
        timeWarp(provider, ModItems.GEODE, 1, Items.BUDDING_AMETHYST, 1);
        timeWarp(provider, ModBlocks.CINERITE, 1, Items.TUFF, 1);
        timeWarp(provider, ModBlocks.NETHER_DUST, 1, Items.SOUL_SOIL, 1);
        timeWarp(provider, ModBlocks.END_DUST, 1, Items.END_STONE, 1);
        timeWarp(provider, ModItems.LIME_POWDER, 8, Items.CALCITE, 1);
        timeWarp(provider, ModItemTags.STORAGE_BLOCKS_ZINC, 1, ModItems.RAW_ZINC, 3);
        timeWarp(provider, ModItemTags.STORAGE_BLOCKS_TIN, 1, ModItems.RAW_TIN, 3);
        timeWarp(provider, ModItemTags.STORAGE_BLOCKS_TITANIUM, 1, ModItems.RAW_TITANIUM, 3);
        timeWarp(provider, ModItemTags.TUNGSTEN_BLOCK, 1, ModItems.RAW_TUNGSTEN, 3);
        timeWarp(provider, ModItemTags.STORAGE_BLOCKS_LEAD, 1, ModItems.RAW_LEAD, 3);
        timeWarp(provider, ModItemTags.STORAGE_BLOCKS_SILVER, 1, ModItems.RAW_SILVER, 3);

        TimeWarpRecipe.builder()
            .requires(provider.getItems(), Tags.Items.GEMS_EMERALD)
            .result(Items.EMERALD_BLOCK)
            .consume(1000)
            .fluid(ModBlocks.MELT_GEM_CAULDRON.get())
            .save(provider);
        TimeWarpRecipe.builder()
            .requires(provider.getItems(), ModItemTags.GEMS_RUBY)
            .result(ModBlocks.RUBY_BLOCK)
            .consume(1000)
            .fluid(ModBlocks.MELT_GEM_CAULDRON.get())
            .save(provider);
        TimeWarpRecipe.builder()
            .requires(provider.getItems(), ModItemTags.GEMS_TOPAZ)
            .result(ModBlocks.TOPAZ_BLOCK)
            .consume(1000)
            .fluid(ModBlocks.MELT_GEM_CAULDRON.get())
            .save(provider);
        TimeWarpRecipe.builder()
            .requires(provider.getItems(), ModItemTags.GEMS_SAPPHIRE)
            .result(ModBlocks.SAPPHIRE_BLOCK)
            .consume(1000)
            .fluid(ModBlocks.MELT_GEM_CAULDRON.get())
            .save(provider);
        TimeWarpRecipe.builder()
            .requires(provider.getItems(), ItemTags.LOGS)
            .result(Items.COAL)
            .save(provider, AnvilCraft.of("time_warp/coal_from_logs"));

        TimeWarpRecipe.builder()
            .fluid(ModBlocks.MELT_GEM_CAULDRON.get())
            .consume(1000)
            .result(ModBlocks.CHROMATIC_STONE)
            .save(provider);

        TimeWarpRecipeLoader.oil(provider, ModItemTags.SMALL_MEAT, 64);
        TimeWarpRecipeLoader.oil(provider, ModItemTags.MEDIUM_MEAT, 16);
        TimeWarpRecipeLoader.oil(provider, ModItemTags.LARGE_MEAT, 1);

        TimeWarpRecipe.builder()
            .requires(provider.getItems(), ModItemTags.NETHERITE_BLOCK)
            .result(ModItems.EMBER_METAL_INGOT, 3)
            .fluid(ModBlocks.OIL_CAULDRON.get())
            .ignite()
            .consume(1000)
            .save(provider, AnvilCraft.of("time_warp/ember_metal_ingot_0"));

        TimeWarpRecipe.builder()
            .requires(provider.getItems(), ModItemTags.NETHERITE_BLOCK)
            .requires(ModItems.EARTH_CORE_SHARD, 1)
            .result(ModItems.EMBER_METAL_INGOT, 4)
            .fluid(ModBlocks.OIL_CAULDRON.get())
            .ignite()
            .consume(1000)
            .save(provider, AnvilCraft.of("time_warp/ember_metal_ingot_1"));

        TimeWarpRecipe.builder()
            .requires(provider.getItems(), ModItemTags.NETHERITE_BLOCK)
            .requires(ModItems.EARTH_CORE_SHARD, 2)
            .result(ModItems.EMBER_METAL_INGOT, 5)
            .fluid(ModBlocks.OIL_CAULDRON.get())
            .ignite()
            .consume(1000)
            .save(provider, AnvilCraft.of("time_warp/ember_metal_ingot_2"));

        TimeWarpRecipe.builder()
            .requires(provider.getItems(), ModItemTags.NETHERITE_BLOCK)
            .requires(ModItems.EARTH_CORE_SHARD, 3)
            .result(ModItems.EMBER_METAL_INGOT, 6)
            .fluid(ModBlocks.OIL_CAULDRON.get())
            .ignite()
            .consume(1000)
            .save(provider, AnvilCraft.of("time_warp/ember_metal_ingot_3"));

        TimeWarpRecipe.builder()
            .requires(provider.getItems(), ModItemTags.NETHERITE_BLOCK, 9)
            .result(ModBlocks.EMBER_METAL_BLOCK, 3)
            .fluid(ModBlocks.OIL_CAULDRON.get())
            .ignite()
            .consume(9000)
            .save(provider, AnvilCraft.of("time_warp/ember_metal_block_0"));

        TimeWarpRecipe.builder()
            .requires(provider.getItems(), ModItemTags.NETHERITE_BLOCK, 9)
            .requires(provider.getItems(), ModItemTags.STORAGE_BLOCKS_EARTH_CORE_SHARD, 1)
            .result(ModBlocks.EMBER_METAL_BLOCK, 4)
            .fluid(ModBlocks.OIL_CAULDRON.get())
            .ignite()
            .consume(9000)
            .save(provider, AnvilCraft.of("time_warp/ember_metal_block_1"));

        TimeWarpRecipe.builder()
            .requires(provider.getItems(), ModItemTags.NETHERITE_BLOCK, 9)
            .requires(provider.getItems(), ModItemTags.STORAGE_BLOCKS_EARTH_CORE_SHARD, 2)
            .result(ModBlocks.EMBER_METAL_BLOCK, 5)
            .fluid(ModBlocks.OIL_CAULDRON.get())
            .ignite()
            .consume(9000)
            .save(provider, AnvilCraft.of("time_warp/ember_metal_block_2"));

        TimeWarpRecipe.builder()
            .requires(provider.getItems(), ModItemTags.NETHERITE_BLOCK, 9)
            .requires(provider.getItems(), ModItemTags.STORAGE_BLOCKS_EARTH_CORE_SHARD, 3)
            .result(ModBlocks.EMBER_METAL_BLOCK, 6)
            .fluid(ModBlocks.OIL_CAULDRON.get())
            .ignite()
            .consume(9000)
            .save(provider, AnvilCraft.of("time_warp/ember_metal_block_3"));

        TimeWarpRecipe.builder()
            .requires(Items.SKELETON_SKULL)
            .requires(Items.COAL, 4)
            .requires(Items.WITHER_ROSE)
            .result(Items.WITHER_SKELETON_SKULL)
            .save(provider);

        TimeWarpRecipe.builder()
            .requires(ModItems.ROYAL_STEEL_UPGRADE_SMITHING_TEMPLATE)
            .consume(1000)
            .fluid(Blocks.POWDER_SNOW_CAULDRON)
            .result(ModItems.FROST_METAL_UPGRADE_SMITHING_TEMPLATE)
            .save(provider);

        TimeWarpRecipe.builder()
            .requires(ModItems.ROYAL_STEEL_INGOT, 3)
            .fluid(Blocks.POWDER_SNOW_CAULDRON)
            .consume(1000)
            .result(ModItems.FROST_METAL_INGOT)
            .unlockedBy(AnvilCraftDatagen.hasItem(ModItems.ROYAL_STEEL_INGOT),
                AnvilCraftDatagen.has(provider.getItems(), ModItems.ROYAL_STEEL_INGOT))
            .save(provider, "frost_metal_ingot_0");

        TimeWarpRecipe.builder()
            .requires(ModItems.ROYAL_STEEL_INGOT, 3)
            .requires(provider.getItems(), Tags.Items.INGOTS_IRON)
            .fluid(Blocks.POWDER_SNOW_CAULDRON)
            .consume(1000)
            .result(ModItems.FROST_METAL_INGOT, 2)
            .unlockedBy(AnvilCraftDatagen.hasItem(ModItems.ROYAL_STEEL_INGOT),
                AnvilCraftDatagen.has(provider.getItems(), ModItems.ROYAL_STEEL_INGOT))
            .unlockedBy(AnvilCraftDatagen.hasItem(Items.IRON_INGOT),
                AnvilCraftDatagen.has(provider.getItems(), Tags.Items.INGOTS_IRON))
            .save(provider, "frost_metal_ingot_1");

        TimeWarpRecipe.builder()
            .requires(ModItems.ROYAL_STEEL_INGOT, 3)
            .requires(provider.getItems(), ModItemTags.SILVER_INGOTS)
            .fluid(Blocks.POWDER_SNOW_CAULDRON)
            .consume(1000)
            .result(ModItems.FROST_METAL_INGOT, 4)
            .unlockedBy(AnvilCraftDatagen.hasItem(ModItems.ROYAL_STEEL_INGOT),
                AnvilCraftDatagen.has(provider.getItems(), ModItems.ROYAL_STEEL_INGOT))
            .unlockedBy(AnvilCraftDatagen.hasItem(ModItems.SILVER_INGOT),
                AnvilCraftDatagen.has(provider.getItems(), ModItemTags.SILVER_INGOTS))
            .save(provider, "frost_metal_ingot_2");

        TimeWarpRecipe.builder()
            .requires(ModItems.ROYAL_STEEL_INGOT, 3)
            .requires(provider.getItems(), ModItemTags.TITANIUM_INGOTS)
            .fluid(Blocks.POWDER_SNOW_CAULDRON)
            .consume(1000)
            .result(ModItems.FROST_METAL_INGOT, 8)
            .unlockedBy(AnvilCraftDatagen.hasItem(ModItems.ROYAL_STEEL_INGOT),
                AnvilCraftDatagen.has(provider.getItems(), ModItems.ROYAL_STEEL_INGOT))
            .unlockedBy(AnvilCraftDatagen.hasItem(ModItems.TITANIUM_INGOT),
                AnvilCraftDatagen.has(provider.getItems(), ModItemTags.TITANIUM_INGOTS))
            .save(provider, "frost_metal_ingot_3");

        TimeWarpRecipe.builder()
            .requires(ModBlocks.ROYAL_STEEL_BLOCK, 3)
            .fluid(Blocks.POWDER_SNOW_CAULDRON)
            .consume(9000)
            .result(ModBlocks.FROST_METAL_BLOCK, 1)
            .unlockedBy(AnvilCraftDatagen.hasItem(ModBlocks.ROYAL_STEEL_BLOCK),
                AnvilCraftDatagen.has(provider.getItems(), ModBlocks.ROYAL_STEEL_BLOCK))
            .save(provider, "frost_metal_block_0");

        TimeWarpRecipe.builder()
            .requires(ModBlocks.ROYAL_STEEL_BLOCK, 3)
            .requires(provider.getItems(), Tags.BlockItems.STORAGE_BLOCKS_IRON.item())
            .fluid(Blocks.POWDER_SNOW_CAULDRON)
            .consume(9000)
            .result(ModBlocks.FROST_METAL_BLOCK, 2)
            .unlockedBy(AnvilCraftDatagen.hasItem(ModBlocks.ROYAL_STEEL_BLOCK),
                AnvilCraftDatagen.has(provider.getItems(), ModBlocks.ROYAL_STEEL_BLOCK))
            .unlockedBy(AnvilCraftDatagen.hasItem(Items.IRON_BLOCK),
                AnvilCraftDatagen.has(provider.getItems(), Tags.BlockItems.STORAGE_BLOCKS_IRON.item()))
            .save(provider, "frost_metal_block_1");

        TimeWarpRecipe.builder()
            .requires(ModBlocks.ROYAL_STEEL_BLOCK, 3)
            .requires(provider.getItems(), ModItemTags.STORAGE_BLOCKS_SILVER)
            .fluid(Blocks.POWDER_SNOW_CAULDRON)
            .consume(9000)
            .result(ModBlocks.FROST_METAL_BLOCK, 4)
            .unlockedBy(AnvilCraftDatagen.hasItem(ModBlocks.ROYAL_STEEL_BLOCK),
                AnvilCraftDatagen.has(provider.getItems(), ModBlocks.ROYAL_STEEL_BLOCK))
            .unlockedBy(AnvilCraftDatagen.hasItem(ModBlocks.SILVER_BLOCK),
                AnvilCraftDatagen.has(provider.getItems(), ModItemTags.STORAGE_BLOCKS_SILVER))
            .save(provider, "frost_metal_block_2");

        TimeWarpRecipe.builder()
            .requires(ModBlocks.ROYAL_STEEL_BLOCK, 3)
            .requires(provider.getItems(), ModItemTags.STORAGE_BLOCKS_TITANIUM)
            .fluid(Blocks.POWDER_SNOW_CAULDRON)
            .consume(9000)
            .result(ModBlocks.FROST_METAL_BLOCK, 8)
            .unlockedBy(AnvilCraftDatagen.hasItem(ModBlocks.ROYAL_STEEL_BLOCK),
                AnvilCraftDatagen.has(provider.getItems(), ModBlocks.ROYAL_STEEL_BLOCK))
            .unlockedBy(AnvilCraftDatagen.hasItem(ModBlocks.TITANIUM_BLOCK),
                AnvilCraftDatagen.has(provider.getItems(), ModItemTags.STORAGE_BLOCKS_TITANIUM))
            .save(provider, "frost_metal_block_3");

        TimeWarpRecipe.builder()
            .requires(provider.getItems(), ModItemTags.TIME_WARP_FLOWERS)
            .result(Items.WITHER_ROSE, 0.2f)
            .save(provider);

        TimeWarpRecipe.builder()
            .heat(HeatTier.INCANDESCENT, 6000)
            .requires(provider.getItems(), ModItemTags.STORAGE_BLOCKS_URANIUM)
            .result(ModItems.RAW_URANIUM, 2)
            .result(ModItems.RAW_LEAD)
            .save(provider, AnvilCraft.of("time_warp/raw_uranium_from_uranium_block"));
        TimeWarpRecipe.builder()
            .heat(HeatTier.INCANDESCENT, 12000)
            .requires(provider.getItems(), ModItemTags.STORAGE_BLOCKS_PLUTONIUM)
            .result(ModItems.RAW_URANIUM, 3)
            .result(ModItems.RAW_LEAD)
            .save(provider, AnvilCraft.of("time_warp/raw_uranium_from_plutonium_block"));

        TimeWarpRecipe.builder()
            .requires(ItemIngredientPredicate.of(ModBlocks.RESIN_BLOCK)
                .hasComponents(new DataComponentMatchers(
                    DataComponentExactPredicate.builder().build(),
                    Map.of(LibDataComponentPredicates.NOT.get(),
                    NotPredicate.of(ModDataComponentPredicates.SAVED_ENTITY.get(), ItemSavedEntityPredicate.any()))
                ))
                .build()
            )
            .result(ModBlocks.AMBER_BLOCK)
            .unlockedBy(AnvilCraftDatagen.hasItem(ModBlocks.RESIN_BLOCK),
                AnvilCraftDatagen.has(provider.getItems(), ModBlocks.RESIN_BLOCK))
            .save(provider);

        ExtendInWorldRecipeBuilder.extendCompatible(ModRecipeTriggers.ON_ANVIL_FALL_ON)
            .hasCauldron(0, -1, 0)
            .hasBlock(builder -> builder
                .of(ModBlocks.CORRUPTED_BEACON.get())
                .with(CorruptedBeaconBlock.LIT, true)
                .offset(0, -2, 0)
            )
            .hasItemIngredient(builder -> builder
                .of(ModBlocks.RESIN_BLOCK)
                .offset(0.0, -0.375, 0.0)
                .range(0.75, 0.75, 0.75)
                .has(new DataComponentMatchers(
                    DataComponentExactPredicate.builder().build(),
                    Map.of(LibDataComponentPredicates.NOT.get(),
                    NotPredicate.of(ModDataComponentPredicates.SAVED_ENTITY.get(), ItemSavedEntityPredicate.monster()))
                ))
                .saveComponent(ModComponents.SAVED_ENTITY, AnvilCraft.of("saved_entity"))
            )
            .spawnItem(builder -> builder
                .item(ModBlocks.MOB_AMBER_BLOCK)
                .offset(0.0, -0.75, 0.0)
                .applyComponent(ModComponents.SAVED_ENTITY, AnvilCraft.of("saved_entity"))
            )
            .maxEfficiency(1)
            .unlockedBy(AnvilCraftDatagen.hasItem(ModBlocks.RESIN_BLOCK),
                AnvilCraftDatagen.has(provider.getItems(), ModBlocks.RESIN_BLOCK))
            .group("time_warp")
            .icon(new ItemStackTemplate(ModBlocks.MOB_AMBER_BLOCK.asItem()))
            .save(provider, AnvilCraft.of("mob_amber_block"));

        ExtendInWorldRecipeBuilder.extendCompatible(ModRecipeTriggers.ON_ANVIL_FALL_ON)
            .hasCauldron(0, -1, 0)
            .hasBlock(builder -> builder
                .of(ModBlocks.CORRUPTED_BEACON.get())
                .with(CorruptedBeaconBlock.LIT, true)
                .offset(0, -2, 0)
            )
            .hasItemIngredient(builder -> builder
                .of(ModBlocks.RESIN_BLOCK)
                .offset(0.0, -0.375, 0.0)
                .range(0.75, 0.75, 0.75)
                .has(new DataComponentMatchers(
                    DataComponentExactPredicate.builder().build(),
                    Map.of(ModDataComponentPredicates.SAVED_ENTITY.get(),
                    ItemSavedEntityPredicate.monster())
                ))
                .saveComponent(ModComponents.SAVED_ENTITY, AnvilCraft.of("saved_entity"))
            )
            .out(new ResentmentAmberOutcome(
                new Vec3(0.0, -0.75, 0.0),
                AnvilCraft.of("saved_entity")
            ))
            .maxEfficiency(1)
            .unlockedBy(AnvilCraftDatagen.hasItem(ModBlocks.RESIN_BLOCK),
                AnvilCraftDatagen.has(provider.getItems(), ModBlocks.RESIN_BLOCK))
            .group("time_warp")
            .icon(new ItemStackTemplate(ModBlocks.RESENTFUL_AMBER_BLOCK.asItem()))
            .save(provider, AnvilCraft.of("resentful_amber_block"));
    }

    private static void timeWarp(
        RegistrumRecipeProvider provider,
        ItemLike input,
        int inputCount,
        ItemLike output,
        int outputCount
    ) {
        TimeWarpRecipe.builder()
            .requires(input, inputCount)
            .result(output, outputCount)
            .save(provider);
    }

    @SuppressWarnings("SameParameterValue")
    private static void timeWarp(
        RegistrumRecipeProvider provider,
        TagKey<Item> input,
        int inputCount,
        ItemLike output,
        int outputCount
    ) {
        TimeWarpRecipe.builder()
            .requires(provider.getItems(), input, inputCount)
            .result(output, outputCount)
            .save(provider);
    }

    @SuppressWarnings("SameParameterValue")
    private static void oil(RegistrumRecipeProvider provider, TagKey<Item> input, int inputCount) {
        TimeWarpRecipe.builder()
            .requires(provider.getItems(), input, inputCount)
            .transform(ModBlocks.OIL_CAULDRON.get(), 250)
            .save(
                provider,
                AnvilCraft.of("time_warp/oil_from_" + input.location().getPath())
        );
    }
}
