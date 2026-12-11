package dev.dubhe.anvilcraft.data.recipe;

import dev.anvilcraft.lib.v2.registrum.providers.generators.RegistrumRecipeProvider;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.data.recipe.util.RecipeLoaderUtil;
import dev.dubhe.anvilcraft.init.block.ModBlocks;
import dev.dubhe.anvilcraft.init.item.ModItemTags;
import dev.dubhe.anvilcraft.init.item.ModItems;
import dev.dubhe.anvilcraft.recipe.anvil.wrap.SuperHeatingRecipe;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.Tags;

public class SuperHeatingRecipeLoader {
    public static void init(RegistrumRecipeProvider provider) {
        SuperHeatingRecipe.builder()
            .transform(Blocks.LAVA_CAULDRON, 1000)
            .requires(provider.getItems(), Tags.BlockItems.COBBLESTONES_NORMAL.item(), 4)
            .requires(ModItems.LIME_POWDER)
            .save(provider, AnvilCraft.of("super_heating/lava_from_cobblestone"));
        SuperHeatingRecipe.builder()
            .transform(Blocks.LAVA_CAULDRON, 1000)
            .requires(provider.getItems(), Tags.BlockItems.STONES.item(), 4)
            .requires(ModItems.LIME_POWDER)
            .save(provider, AnvilCraft.of("super_heating/lava_from_stone"));

        SuperHeatingRecipe.builder()
            .fluid(Blocks.LAVA_CAULDRON)
            .consume(250)
            .requires(provider.getItems(), ModItemTags.STORAGE_BLOCKS_TUNGSTEN)
            .result(ModBlocks.HEATED_TUNGSTEN_BLOCK)
            .save(provider);
        SuperHeatingRecipe.builder()
            .fluid(Blocks.LAVA_CAULDRON)
            .consume(250)
            .requires(provider.getItems(), Tags.BlockItems.STORAGE_BLOCKS_NETHERITE.item())
            .result(ModBlocks.HEATED_NETHERITE_BLOCK)
            .save(provider);

        // Royal Steel Ingot Recipes
        SuperHeatingRecipe.builder()
            .requires(provider.getItems(), Tags.Items.INGOTS_IRON, 2)
            .requires(provider.getItems(), Tags.Items.GEMS_DIAMOND)
            .requires(provider.getItems(), ModItemTags.GEMS)
            .result(ModItems.ROYAL_STEEL_INGOT, 1)
            .save(provider, AnvilCraft.of("super_heating/royal_steel_ingot_base"));

        SuperHeatingRecipe.builder()
            .requires(provider.getItems(), Tags.Items.INGOTS_IRON, 2)
            .requires(provider.getItems(), Tags.Items.GEMS_DIAMOND)
            .requires(provider.getItems(), ModItemTags.GEMS)
            .requires(provider.getItems(), Tags.Items.GEMS_AMETHYST)
            .result(ModItems.ROYAL_STEEL_INGOT, 2)
            .save(provider, AnvilCraft.of("super_heating/royal_steel_ingot_bonus_1"));

        SuperHeatingRecipe.builder()
            .requires(provider.getItems(), Tags.Items.INGOTS_IRON, 2)
            .requires(provider.getItems(), Tags.Items.GEMS_DIAMOND)
            .requires(provider.getItems(), ModItemTags.GEMS)
            .requires(provider.getItems(), Tags.Items.GEMS_AMETHYST, 2)
            .result(ModItems.ROYAL_STEEL_INGOT, 3)
            .save(provider, AnvilCraft.of("super_heating/royal_steel_ingot_bonus_2"));

        // Royal Steel Block Recipes
        SuperHeatingRecipe.builder()
            .requires(provider.getItems(), Tags.BlockItems.STORAGE_BLOCKS_IRON.item(), 2)
            .requires(provider.getItems(), Tags.BlockItems.STORAGE_BLOCKS_DIAMOND.item())
            .requires(provider.getItems(), ModItemTags.GEM_BLOCKS)
            .result(ModBlocks.ROYAL_STEEL_BLOCK, 1)
            .save(provider, AnvilCraft.of("super_heating/royal_steel_block_base"));

        SuperHeatingRecipe.builder()
            .requires(provider.getItems(), Tags.BlockItems.STORAGE_BLOCKS_IRON.item(), 2)
            .requires(provider.getItems(), Tags.BlockItems.STORAGE_BLOCKS_DIAMOND.item())
            .requires(provider.getItems(), ModItemTags.GEM_BLOCKS)
            .requires(Blocks.AMETHYST_BLOCK)
            .result(ModBlocks.ROYAL_STEEL_BLOCK, 2)
            .save(provider, AnvilCraft.of("super_heating/royal_steel_block_bonus_1"));

        SuperHeatingRecipe.builder()
            .requires(provider.getItems(), Tags.BlockItems.STORAGE_BLOCKS_IRON.item(), 2)
            .requires(provider.getItems(), Tags.BlockItems.STORAGE_BLOCKS_DIAMOND.item())
            .requires(provider.getItems(), ModItemTags.GEM_BLOCKS)
            .requires(Blocks.AMETHYST_BLOCK, 2)
            .result(ModBlocks.ROYAL_STEEL_BLOCK, 3)
            .save(provider, AnvilCraft.of("super_heating/royal_steel_block_bonus_2"));

        SuperHeatingRecipe.builder()
            .requires(ModBlocks.QUARTZ_SAND, 8)
            .requires(ModItems.ROYAL_STEEL_INGOT)
            .result(ModBlocks.TEMPERING_GLASS, 8)
            .save(provider);
        SuperHeatingRecipe.builder()
            .requires(ModBlocks.QUARTZ_SAND, 8)
            .requires(provider.getItems(), ModItemTags.FROST_METAL_INGOTS)
            .result(ModBlocks.FROST_GLASS, 8)
            .save(provider);
        SuperHeatingRecipe.builder()
            .requires(ModBlocks.QUARTZ_SAND, 8)
            .requires(ModItems.EMBER_METAL_INGOT)
            .result(ModBlocks.EMBER_GLASS, 8)
            .save(provider);

        SuperHeatingRecipe.builder()
            .requires(provider.getItems(), Tags.Items.INGOTS_COPPER, 2)
            .requires(provider.getItems(), ModItemTags.ZINC_INGOTS)
            .result(ModItems.BRASS_INGOT, 3)
            .save(provider);
        SuperHeatingRecipe.builder()
            .requires(provider.getItems(), Tags.Items.INGOTS_COPPER, 2)
            .requires(provider.getItems(), ModItemTags.TIN_INGOTS)
            .result(ModItems.BRONZE_INGOT, 3)
            .save(provider);

        SuperHeatingRecipe.builder()
            .requires(ModItems.WOOD_FIBER, 2)
            .result(Items.CHARCOAL)
            .save(provider);
        SuperHeatingRecipe.builder()
            .requires(provider.getItems(), Tags.BlockItems.STORAGE_BLOCKS_COAL.item(), 8)
            .result(Items.DIAMOND)
            .save(provider);

        SuperHeatingRecipe.builder()
            .requires(ModBlocks.END_DUST)
            .result(Items.END_STONE)
            .save(provider);

        SuperHeatingRecipe.builder()
            .transform(ModBlocks.MELT_GEM_CAULDRON.get(), 1000)
            .requires(provider.getItems(), ModItemTags.GEM_BLOCKS)
            .save(provider, AnvilCraft.of("super_heating/melt_gem_cauldron_from_gem_block"));
        SuperHeatingRecipe.builder()
            .transform(ModBlocks.MELT_GEM_CAULDRON.get(), 1000)
            .requires(ModBlocks.CHROMATIC_STONE)
            .save(provider, AnvilCraft.of("super_heating/melt_gem_cauldron_from_chromatic_stone"));

        // Honey Block to Honey Cauldron
        SuperHeatingRecipe.builder()
            .transform(ModBlocks.HONEY_CAULDRON.get(), 1000)
            .requires(Items.HONEY_BLOCK)
            .save(provider, AnvilCraft.of("super_heating/honey_cauldron_from_honey_block"));

        // metalBlockFromRaw
        metalBlockFromRaw(provider, Tags.BlockItems.STORAGE_BLOCKS_RAW_COPPER.item(), Items.COPPER_BLOCK.weathering().unaffected());
        metalBlockFromRaw(provider, Tags.BlockItems.STORAGE_BLOCKS_RAW_IRON.item(), Items.IRON_BLOCK);
        metalBlockFromRaw(provider, Tags.BlockItems.STORAGE_BLOCKS_RAW_GOLD.item(), Items.GOLD_BLOCK);
        metalBlockFromRaw(provider, ModItemTags.STORAGE_BLOCKS_RAW_ZINC, ModBlocks.ZINC_BLOCK);
        metalBlockFromRaw(provider, ModItemTags.STORAGE_BLOCKS_RAW_TIN, ModBlocks.TIN_BLOCK);
        metalBlockFromRaw(provider, ModItemTags.STORAGE_BLOCKS_RAW_TITANIUM, ModBlocks.TITANIUM_BLOCK);
        metalBlockFromRaw(provider, ModItemTags.STORAGE_BLOCKS_RAW_TUNGSTEN, ModBlocks.TUNGSTEN_BLOCK);
        metalBlockFromRaw(provider, ModItemTags.STORAGE_BLOCKS_RAW_LEAD, ModBlocks.LEAD_BLOCK);
        metalBlockFromRaw(provider, ModItemTags.STORAGE_BLOCKS_RAW_SILVER, ModBlocks.SILVER_BLOCK);
        metalBlockFromRaw(provider, ModItemTags.STORAGE_BLOCKS_RAW_URANIUM, ModBlocks.URANIUM_BLOCK);

        // limePowder
        limePowder(provider, ModItems.CRAB_CLAW, 1);
        limePowder(provider, Items.NAUTILUS_SHELL, 1);
        limePowder(provider, Items.POINTED_DRIPSTONE, 1);
        limePowder(provider, Items.DRIPSTONE_BLOCK, 4);
        limePowder(provider, Items.CALCITE, 4);
        limePowder(provider, ModItemTags.DEAD_CORAL_BLOCKS, 4);
        limePowder(provider, ModItemTags.DEAD_CORALS, 1);

        // ingotFromEarth
        ingotFromEarth(provider, Tags.Items.RAW_MATERIALS_COPPER, Items.COPPER_INGOT);
        ingotFromEarth(provider, Tags.Items.RAW_MATERIALS_IRON, Items.IRON_INGOT);
        ingotFromEarth(provider, Tags.Items.RAW_MATERIALS_GOLD, Items.GOLD_INGOT);
        ingotFromEarth(provider, ModItemTags.RAW_ZINC, ModItems.ZINC_INGOT);
        ingotFromEarth(provider, ModItemTags.RAW_TIN, ModItems.TIN_INGOT);
        ingotFromEarth(provider, ModItemTags.RAW_TITANIUM, ModItems.TITANIUM_INGOT);
        ingotFromEarth(provider, ModItemTags.RAW_TUNGSTEN, ModItems.TUNGSTEN_INGOT);
        ingotFromEarth(provider, ModItemTags.RAW_LEAD, ModItems.LEAD_INGOT);
        ingotFromEarth(provider, ModItemTags.RAW_SILVER, ModItems.SILVER_INGOT);
        ingotFromEarth(provider, ModItemTags.RAW_URANIUM, ModItems.URANIUM_INGOT);
    }

    private static void metalBlockFromRaw(RegistrumRecipeProvider provider, TagKey<Item> raw, ItemLike result) {
        SuperHeatingRecipe.builder()
            .requires(provider.getItems(), raw)
            .result(result, 2)
            .save(provider, AnvilCraft.of("super_heating/metal_block/%s_from_%s".formatted(
                RecipeLoaderUtil.getName(result), RecipeLoaderUtil.getName(raw))));
    }

    private static void ingotFromEarth(RegistrumRecipeProvider provider, TagKey<Item> raw, ItemLike result) {
        SuperHeatingRecipe.builder()
            .requires(provider.getItems(), raw, 8)
            .requires(ModItems.EARTH_CORE_SHARD)
            .result(result, 24)
            .save(provider, AnvilCraft.of("super_heating/raw/%s".formatted(RecipeLoaderUtil.getName(result))));
    }

    private static void limePowder(RegistrumRecipeProvider provider, ItemLike item, int resultCount) {
        SuperHeatingRecipe.builder()
            .requires(item)
            .result(ModItems.LIME_POWDER, resultCount)
            .save(provider, AnvilCraft.of("super_heating/lime_powder/%s_from_%s".formatted("lime_powder", RecipeLoaderUtil.getName(item))));
    }

    private static void limePowder(RegistrumRecipeProvider provider, TagKey<Item> tag, int resultCount) {
        SuperHeatingRecipe.builder()
            .requires(provider.getItems(), tag)
            .result(ModItems.LIME_POWDER, resultCount)
            .save(provider, AnvilCraft.of("super_heating/lime_powder/%s_from_%s".formatted("lime_powder", RecipeLoaderUtil.getName(tag))));
    }
}
