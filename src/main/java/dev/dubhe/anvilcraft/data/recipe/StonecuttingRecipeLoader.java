package dev.dubhe.anvilcraft.data.recipe;

import dev.anvilcraft.lib.v2.registrum.providers.generators.RegistrumRecipeProvider;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.data.AnvilCraftDatagen;
import dev.dubhe.anvilcraft.init.block.ModBlocks;
import dev.dubhe.anvilcraft.init.item.ModItemTags;
import dev.dubhe.anvilcraft.init.item.ModItems;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderSet;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.SingleItemRecipeBuilder;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;

public class StonecuttingRecipeLoader {
    private final RegistrumRecipeProvider provider;

    public StonecuttingRecipeLoader(RegistrumRecipeProvider provider) {
        this.provider = provider;

        this.bronzeSeriesBlockRecipe();
        this.brassSeriesBlockRecipe();
        this.plywoodSeriesBlockRecipe();

        this.markersBlockRecipe();

        this.stonecuttingRecipe(
            RecipeCategory.BUILDING_BLOCKS,
            Ingredient.of(ModItems.EMBER_METAL_NUGGET.asItem()),
            ModBlocks.EMBER_DECO_BLOCK,
            16
        );
        this.stonecuttingRecipe(
            RecipeCategory.BUILDING_BLOCKS,
            Ingredient.of(ModItems.EMBER_METAL_NUGGET.asItem()),
            ModBlocks.EMBER_DECO_OUTLINE,
            16
        );

        this.stonecuttingRecipe(
            RecipeCategory.BUILDING_BLOCKS,
            Ingredient.of(this.provider.getItems().getOrThrow(ModItemTags.FROST_METAL_NUGGETS)),
            ModBlocks.FROST_DECO_BLOCK,
            16
        );
        this.stonecuttingRecipe(
            RecipeCategory.BUILDING_BLOCKS,
            Ingredient.of(this.provider.getItems().getOrThrow(ModItemTags.FROST_METAL_NUGGETS)),
            ModBlocks.FROST_DECO_OUTLINE,
            16
        );

        this.stonecuttingRecipe(
            RecipeCategory.BUILDING_BLOCKS,
            Ingredient.of(this.provider.getItems().getOrThrow(ModItemTags.TRANSCENDIUM_NUGGETS)),
            ModBlocks.TRANSCENDENCE_DECO_BLOCK,
            16
        );
        this.stonecuttingRecipe(
            RecipeCategory.BUILDING_BLOCKS,
            Ingredient.of(this.provider.getItems().getOrThrow(ModItemTags.TRANSCENDIUM_NUGGETS)),
            ModBlocks.TRANSCENDENCE_DECO_OUTLINE,
            16
        );
    }

    private void markersBlockRecipe() {
        this.stonecuttingRecipe(
            RecipeCategory.BUILDING_BLOCKS,
            Ingredient.of(ModBlocks.INDUCTION_LIGHT),
            ModBlocks.ARROW,
            16
        );
        this.stonecuttingRecipe(
            RecipeCategory.BUILDING_BLOCKS,
            Ingredient.of(ModBlocks.INDUCTION_LIGHT),
            ModBlocks.CHECK_MARK,
            16
        );
        this.stonecuttingRecipe(
            RecipeCategory.BUILDING_BLOCKS,
            Ingredient.of(ModBlocks.INDUCTION_LIGHT),
            ModBlocks.CROSS_MARK,
            16
        );
        this.stonecuttingRecipe(
            RecipeCategory.BUILDING_BLOCKS,
            Ingredient.of(ModBlocks.INDUCTION_LIGHT),
            ModBlocks.EXCLAMATION_MARK,
            16
        );
        this.stonecuttingRecipe(
            RecipeCategory.BUILDING_BLOCKS,
            Ingredient.of(ModBlocks.INDUCTION_LIGHT),
            ModBlocks.QUESTION_MARK,
            16
        );
    }

    private void bronzeSeriesBlockRecipe() {
        // 青铜块 -> 切制青铜块x4
        this.stonecuttingRecipe(
            RecipeCategory.BUILDING_BLOCKS,
            Ingredient.of(this.provider.getItems().getOrThrow(ModItemTags.STORAGE_BLOCKS_BRONZE)),
            ModBlocks.CUT_BRONZE_BLOCK,
            4
        );

        // 青铜块 -> 切制青铜楼梯x4
        this.stonecuttingRecipe(
            RecipeCategory.BUILDING_BLOCKS,
            Ingredient.of(this.provider.getItems().getOrThrow(ModItemTags.STORAGE_BLOCKS_BRONZE)),
            ModBlocks.CUT_BRONZE_STAIRS,
            4,
            "cut_bronze_stairs_from_bronze_block"
        );

        // 青铜块 -> 切制青铜台阶x8
        this.stonecuttingRecipe(
            RecipeCategory.BUILDING_BLOCKS,
            Ingredient.of(this.provider.getItems().getOrThrow(ModItemTags.STORAGE_BLOCKS_BRONZE)),
            ModBlocks.CUT_BRONZE_SLAB,
            8,
            "cut_bronze_slab_from_bronze_block"
        );

        // 青铜块 -> 切制青铜柱x4
        this.stonecuttingRecipe(
            RecipeCategory.BUILDING_BLOCKS,
            Ingredient.of(this.provider.getItems().getOrThrow(ModItemTags.STORAGE_BLOCKS_BRONZE)),
            ModBlocks.CUT_BRONZE_PILLAR,
            4,
            "cut_bronze_pillar_from_bronze_block"
        );

        // 切制青铜块 -> 切制青铜楼梯
        this.stonecuttingRecipe(
            RecipeCategory.BUILDING_BLOCKS,
            Ingredient.of(ModBlocks.CUT_BRONZE_BLOCK),
            ModBlocks.CUT_BRONZE_STAIRS,
            "cut_bronze_stairs_from_cut_bronze_block"
        );

        // 切制青铜块 -> 切制青铜台阶x2
        this.stonecuttingRecipe(
            RecipeCategory.BUILDING_BLOCKS,
            Ingredient.of(ModBlocks.CUT_BRONZE_BLOCK),
            ModBlocks.CUT_BRONZE_SLAB,
            2,
            "cut_bronze_slab_from_cut_bronze_block"
        );

        // 切制青铜块 -> 切制青铜柱
        this.stonecuttingRecipe(
            RecipeCategory.BUILDING_BLOCKS,
            Ingredient.of(ModBlocks.CUT_BRONZE_BLOCK),
            ModBlocks.CUT_BRONZE_PILLAR,
            "cut_bronze_pillar_from_cut_bronze_block"
        );

        // 青铜块 -> 雕纹青铜块x4
        this.stonecuttingRecipe(
            RecipeCategory.BUILDING_BLOCKS,
            Ingredient.of(this.provider.getItems().getOrThrow(ModItemTags.STORAGE_BLOCKS_BRONZE)),
            ModBlocks.CHISELED_BRONZE_BLOCK,
            4,
            "chiseled_bronze_block_from_bronze_block"
        );

        // 切制青铜块 -> 雕纹青铜块
        this.stonecuttingRecipe(
            RecipeCategory.BUILDING_BLOCKS,
            Ingredient.of(ModBlocks.CUT_BRONZE_BLOCK),
            ModBlocks.CHISELED_BRONZE_BLOCK,
            "chiseled_bronze_block_from_cut_bronze_block"
        );
    }

    private void brassSeriesBlockRecipe() {
        // 黄铜块 -> 切制黄铜块x4
        this.stonecuttingRecipe(
            RecipeCategory.BUILDING_BLOCKS,
            Ingredient.of(this.provider.getItems().getOrThrow(ModItemTags.STORAGE_BLOCKS_BRASS)),
            ModBlocks.CUT_BRASS_BLOCK,
            4
        );

        // 黄铜块 -> 切制黄铜楼梯x4
        this.stonecuttingRecipe(
            RecipeCategory.BUILDING_BLOCKS,
            Ingredient.of(this.provider.getItems().getOrThrow(ModItemTags.STORAGE_BLOCKS_BRASS)),
            ModBlocks.CUT_BRASS_STAIRS,
            4,
            "cut_brass_stairs_from_brass_block"
        );

        // 黄铜块 -> 切制黄铜台阶x8
        this.stonecuttingRecipe(
            RecipeCategory.BUILDING_BLOCKS,
            Ingredient.of(this.provider.getItems().getOrThrow(ModItemTags.STORAGE_BLOCKS_BRASS)),
            ModBlocks.CUT_BRASS_SLAB,
            8,
            "cut_brass_slab_from_brass_block"
        );

        // 黄铜块 -> 切制黄铜柱x4
        this.stonecuttingRecipe(
            RecipeCategory.BUILDING_BLOCKS,
            Ingredient.of(this.provider.getItems().getOrThrow(ModItemTags.STORAGE_BLOCKS_BRASS)),
            ModBlocks.CUT_BRASS_PILLAR,
            4,
            "cut_brass_pillar_from_brass_block"
        );

        // 切制黄铜块 -> 切制黄铜楼梯
        this.stonecuttingRecipe(
            RecipeCategory.BUILDING_BLOCKS,
            Ingredient.of(ModBlocks.CUT_BRASS_BLOCK),
            ModBlocks.CUT_BRASS_STAIRS,
            "cut_brass_stairs_from_cut_brass_block"
        );

        // 切制黄铜块 -> 切制黄铜台阶x2
        this.stonecuttingRecipe(
            RecipeCategory.BUILDING_BLOCKS,
            Ingredient.of(ModBlocks.CUT_BRASS_BLOCK),
            ModBlocks.CUT_BRASS_SLAB,
            2,
            "cut_brass_slab_from_cut_brass_block"
        );

        // 切制黄铜块 -> 切制黄铜柱
        this.stonecuttingRecipe(
            RecipeCategory.BUILDING_BLOCKS,
            Ingredient.of(ModBlocks.CUT_BRASS_BLOCK),
            ModBlocks.CUT_BRASS_PILLAR,
            "cut_brass_pillar_from_cut_brass_block"
        );

        // 黄铜块 -> 雕纹黄铜块x4
        this.stonecuttingRecipe(
            RecipeCategory.BUILDING_BLOCKS,
            Ingredient.of(this.provider.getItems().getOrThrow(ModItemTags.STORAGE_BLOCKS_BRASS)),
            ModBlocks.CHISELED_BRASS_BLOCK,
            4,
            "chiseled_brass_block_from_brass_block"
        );

        // 切制黄铜块 -> 雕纹黄铜块
        this.stonecuttingRecipe(
            RecipeCategory.BUILDING_BLOCKS,
            Ingredient.of(ModBlocks.CUT_BRASS_BLOCK),
            ModBlocks.CHISELED_BRASS_BLOCK,
            "chiseled_brass_block_from_cut_brass_block"
        );
    }

    private void plywoodSeriesBlockRecipe() {
        this.stonecuttingRecipe(
            RecipeCategory.BUILDING_BLOCKS,
            Ingredient.of(ModBlocks.PLYWOOD_BLOCK),
            ModBlocks.PLYWOOD_STAIRS,
            "plywood_stairs_from_plywood_block"
        );
        this.stonecuttingRecipe(
            RecipeCategory.BUILDING_BLOCKS,
            Ingredient.of(ModBlocks.PLYWOOD_BLOCK),
            ModBlocks.PLYWOOD_SLAB,
            2,
            "plywood_slab_from_plywood_block"
        );
    }

    private void stonecuttingRecipe(
        RecipeCategory recipeCategory,
        Ingredient ingredient,
        ItemLike result
    ) {
        this.stonecuttingRecipe(recipeCategory, ingredient, result, 1);
    }

    private void stonecuttingRecipe(
        RecipeCategory recipeCategory,
        Ingredient ingredient,
        ItemLike result,
        String path
    ) {
        this.stonecuttingRecipe(recipeCategory, ingredient, result, 1, path);
    }

    private void stonecuttingRecipe(
        RecipeCategory recipeCategory,
        Ingredient ingredient,
        ItemLike result,
        int count
    ) {
        SingleItemRecipeBuilder stonecutting = SingleItemRecipeBuilder.stonecutting(
            ingredient,
            recipeCategory,
            result,
            count
        );
        StonecuttingRecipeLoader.unlockStonecutting(stonecutting, ingredient, this.provider.getItems());
        stonecutting.save(this.provider);
    }

    private void stonecuttingRecipe(
        RecipeCategory recipeCategory,
        Ingredient ingredient,
        ItemLike result,
        int count,
        String path
    ) {
        SingleItemRecipeBuilder stonecutting = SingleItemRecipeBuilder.stonecutting(
            ingredient,
            recipeCategory,
            result,
            count
        );
        StonecuttingRecipeLoader.unlockStonecutting(stonecutting, ingredient, this.provider.getItems());
        stonecutting.save(this.provider, StonecuttingRecipeLoader.recipeId(path));
    }

    private static void unlockStonecutting(
        SingleItemRecipeBuilder recipe,
        Ingredient ingredient,
        HolderGetter<Item> items
    ) {
        HolderSet<Item> values = ingredient.getValues();
        if (values instanceof HolderSet.Named<Item> named) {
            TagKey<Item> tag = named.key();
            recipe.unlockedBy(AnvilCraftDatagen.hasItem(tag), AnvilCraftDatagen.has(items, tag));
            return;
        }
        for (Holder<Item> item : values) {
            recipe.unlockedBy(
                AnvilCraftDatagen.hasItem(item.value()),
                AnvilCraftDatagen.has(items, item.value())
            );
        }
    }

    private static String recipeId(String id) {
        return AnvilCraft.recipe("stonecutting/" + id);
    }
}
