package dev.dubhe.anvilcraft.data.recipe;

import dev.anvilcraft.lib.v2.registrum.providers.DataGenContext;
import dev.anvilcraft.lib.v2.registrum.providers.generators.RegistrumRecipeProvider;
import dev.anvilcraft.lib.v2.util.nullness.NonNullBiConsumer;
import dev.anvilcraft.lib.v2.util.nullness.NonNullBiFunction;
import dev.anvilcraft.lib.v2.util.nullness.NonNullConsumer;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.data.AnvilCraftDatagen;
import dev.dubhe.anvilcraft.init.block.ModBlocks;
import dev.dubhe.anvilcraft.init.item.ModComponents;
import dev.dubhe.anvilcraft.init.item.ModFoodItems;
import dev.dubhe.anvilcraft.init.item.ModItemTags;
import dev.dubhe.anvilcraft.init.item.ModItems;
import dev.dubhe.anvilcraft.item.property.component.StoredEnergy;
import dev.dubhe.anvilcraft.recipe.JewelCraftingRecipe;
import dev.dubhe.anvilcraft.recipe.NeutroniumChargingRecipe;
import dev.dubhe.anvilcraft.recipe.TerminalUpgradeRecipe;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.data.recipes.SmithingTransformRecipeBuilder;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.Tags;

public class RegistrumItemRecipeLoader {
    public static <T extends Item> void guideBook(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapelessRecipeBuilder.shapeless(lookup, RecipeCategory.TOOLS, ctx.get())
            .requires(Ingredient.of(Items.ANVIL, Items.CHIPPED_ANVIL, Items.DAMAGED_ANVIL))
            .requires(Items.BOOK)
            .unlockedBy(AnvilCraftDatagen.hasItem(Items.ANVIL), AnvilCraftDatagen.has(lookup, Items.ANVIL))
            .unlockedBy(AnvilCraftDatagen.hasItem(Items.CHIPPED_ANVIL), AnvilCraftDatagen.has(lookup, Items.CHIPPED_ANVIL))
            .unlockedBy(AnvilCraftDatagen.hasItem(Items.DAMAGED_ANVIL), AnvilCraftDatagen.has(lookup, Items.DAMAGED_ANVIL))
            .unlockedBy(AnvilCraftDatagen.hasItem(Items.BOOK), AnvilCraftDatagen.has(lookup, Items.BOOK))
            .save(provider);
    }

    public static <T extends Item> void buildingRod(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        for (boolean charged : new boolean[]{false, true}) {
            var result = new ItemStackTemplate(ctx.get(), DataComponentPatch.builder()
                .set(ModComponents.STORED_ENERGY, new StoredEnergy(charged ? 8_000_000 : 0)).build());
            var builder = ShapedRecipeBuilder.shaped(provider.getItems(), RecipeCategory.TOOLS, result)
                .pattern("ABA")
                .pattern("ACA")
                .pattern(" D ")
                .define('A', ModBlocks.SMART_BLOCK_PLACER)
                .define('B', ModBlocks.MAGNETO_ELECTRIC_CORE_BLOCK)
                .define('C', ModItems.ANVIL_HAMMER)
                .define('D', charged ? ModItems.CAPACITOR.get() : ModItems.CAPACITOR_EMPTY.get())
                .unlockedBy("hasitem", AnvilCraftDatagen.has(provider.getItems(), ModItems.ANVIL_HAMMER));
            if (charged) builder.save(provider, AnvilCraft.of("building_rod_charged").toString());
            else builder.save(provider);
        }
    }

    public static <T extends Item> void fluidTankMinecart(
        DataGenContext<Item, T> ctx,
        RegistrumRecipeProvider provider
    ) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapelessRecipeBuilder.shapeless(lookup, RecipeCategory.TRANSPORTATION, ctx.get())
            .requires(ModBlocks.FLUID_TANK)
            .requires(Items.MINECART)
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModBlocks.FLUID_TANK),
                AnvilCraftDatagen.has(lookup, ModBlocks.FLUID_TANK)
            )
            .unlockedBy(
                AnvilCraftDatagen.hasItem(Items.MINECART),
                AnvilCraftDatagen.has(lookup, Items.MINECART)
            )
            .save(provider);
    }

    public static <T extends Item> void magnet(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapedRecipeBuilder.shaped(lookup, RecipeCategory.TOOLS, ctx.get())
            .pattern(" A ")
            .pattern("BCB")
            .pattern(" A ")
            .define('A', Tags.Items.ENDER_PEARLS)
            .define('B', ModItemTags.MAGNET_INGOTS)
            .define('C', Tags.Items.DUSTS_REDSTONE)
            .unlockedBy(AnvilCraftDatagen.hasItem(ModItems.MAGNET_INGOT), AnvilCraftDatagen.has(lookup, ModItemTags.MAGNET_INGOTS))
            .save(provider);
    }

    public static <T extends Item> void royalSteelPickaxe(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        SmithingTransformRecipeBuilder.smithing(
                Ingredient.of(ModItems.ROYAL_STEEL_UPGRADE_SMITHING_TEMPLATE.asItem()),
                Ingredient.of(lookup.getOrThrow(ModItemTags.ROYAL_STEEL_PICKAXE_BASE)),
                Ingredient.of(ModItems.ROYAL_STEEL_INGOT.asItem()),
                RecipeCategory.TOOLS,
                ctx.get()
            )
            .unlocks(AnvilCraftDatagen.hasItem(ModItems.ROYAL_STEEL_INGOT), AnvilCraftDatagen.has(lookup, ModItems.ROYAL_STEEL_INGOT))
            .save(provider, AnvilCraft.recipe("smithing/royal_steel_pickaxe"));
    }

    public static <T extends Item> void royalSteelAxe(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        SmithingTransformRecipeBuilder.smithing(
                Ingredient.of(ModItems.ROYAL_STEEL_UPGRADE_SMITHING_TEMPLATE.asItem()),
                Ingredient.of(lookup.getOrThrow(ModItemTags.ROYAL_STEEL_AXE_BASE)),
                Ingredient.of(ModItems.ROYAL_STEEL_INGOT.asItem()),
                RecipeCategory.TOOLS,
                ctx.get()
            )
            .unlocks(AnvilCraftDatagen.hasItem(ModItems.ROYAL_STEEL_INGOT), AnvilCraftDatagen.has(lookup, ModItems.ROYAL_STEEL_INGOT))
            .save(provider, AnvilCraft.recipe("smithing/royal_steel_axe"));
    }

    public static <T extends Item> void royalSteelShovel(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        SmithingTransformRecipeBuilder.smithing(
                Ingredient.of(ModItems.ROYAL_STEEL_UPGRADE_SMITHING_TEMPLATE.asItem()),
                Ingredient.of(lookup.getOrThrow(ModItemTags.ROYAL_STEEL_SHOVEL_BASE)),
                Ingredient.of(ModItems.ROYAL_STEEL_INGOT.asItem()),
                RecipeCategory.TOOLS,
                ctx.get()
            )
            .unlocks(AnvilCraftDatagen.hasItem(ModItems.ROYAL_STEEL_INGOT), AnvilCraftDatagen.has(lookup, ModItems.ROYAL_STEEL_INGOT))
            .save(provider, AnvilCraft.recipe("smithing/royal_steel_shovel"));
    }

    public static <T extends Item> void royalSteelHoe(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        SmithingTransformRecipeBuilder.smithing(
                Ingredient.of(ModItems.ROYAL_STEEL_UPGRADE_SMITHING_TEMPLATE.asItem()),
                Ingredient.of(lookup.getOrThrow(ModItemTags.ROYAL_STEEL_HOE_BASE)),
                Ingredient.of(ModItems.ROYAL_STEEL_INGOT.asItem()),
                RecipeCategory.TOOLS,
                ctx.get()
            )
            .unlocks(AnvilCraftDatagen.hasItem(ModItems.ROYAL_STEEL_INGOT), AnvilCraftDatagen.has(lookup, ModItems.ROYAL_STEEL_INGOT))
            .save(provider, AnvilCraft.recipe("smithing/royal_steel_hoe"));
    }

    public static <T extends Item> void royalSteelSword(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        SmithingTransformRecipeBuilder.smithing(
                Ingredient.of(ModItems.ROYAL_STEEL_UPGRADE_SMITHING_TEMPLATE.asItem()),
                Ingredient.of(lookup.getOrThrow(ModItemTags.ROYAL_STEEL_SWORD_BASE)),
                Ingredient.of(ModItems.ROYAL_STEEL_INGOT.asItem()),
                RecipeCategory.TOOLS,
                ctx.get()
            )
            .unlocks(AnvilCraftDatagen.hasItem(ModItems.ROYAL_STEEL_INGOT), AnvilCraftDatagen.has(lookup, ModItems.ROYAL_STEEL_INGOT))
            .save(provider, AnvilCraft.recipe("smithing/royal_steel_sword"));
    }

    public static <T extends Item> void frostMetalPickaxe(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        SmithingTransformRecipeBuilder.smithing(
                Ingredient.of(ModItems.FROST_METAL_UPGRADE_SMITHING_TEMPLATE.asItem()),
                Ingredient.of(lookup.getOrThrow(ModItemTags.FROST_METAL_PICKAXE_BASE)),
                Ingredient.of(lookup.getOrThrow(ModItemTags.FROST_METAL_INGOTS)),
                RecipeCategory.TOOLS,
                ctx.get()
            )
            .unlocks(AnvilCraftDatagen.hasItem(ModItems.FROST_METAL_INGOT), AnvilCraftDatagen.has(lookup, ModItemTags.FROST_METAL_INGOTS))
            .save(provider, AnvilCraft.recipe("smithing/frost_metal_pickaxe"));
    }

    public static <T extends Item> void frostMetalAxe(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        SmithingTransformRecipeBuilder.smithing(
                Ingredient.of(ModItems.FROST_METAL_UPGRADE_SMITHING_TEMPLATE.asItem()),
                Ingredient.of(lookup.getOrThrow(ModItemTags.FROST_METAL_AXE_BASE)),
                Ingredient.of(lookup.getOrThrow(ModItemTags.FROST_METAL_INGOTS)),
                RecipeCategory.TOOLS,
                ctx.get()
            )
            .unlocks(AnvilCraftDatagen.hasItem(ModItems.FROST_METAL_INGOT), AnvilCraftDatagen.has(lookup, ModItemTags.FROST_METAL_INGOTS))
            .save(provider, AnvilCraft.recipe("smithing/frost_metal_axe"));
    }

    public static <T extends Item> void frostMetalShovel(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        SmithingTransformRecipeBuilder.smithing(
                Ingredient.of(ModItems.FROST_METAL_UPGRADE_SMITHING_TEMPLATE.asItem()),
                Ingredient.of(lookup.getOrThrow(ModItemTags.FROST_METAL_SHOVEL_BASE)),
                Ingredient.of(lookup.getOrThrow(ModItemTags.FROST_METAL_INGOTS)),
                RecipeCategory.TOOLS,
                ctx.get()
            )
            .unlocks(AnvilCraftDatagen.hasItem(ModItems.FROST_METAL_INGOT), AnvilCraftDatagen.has(lookup, ModItemTags.FROST_METAL_INGOTS))
            .save(provider, AnvilCraft.recipe("smithing/frost_metal_shovel"));
    }

    public static <T extends Item> void frostMetalHoe(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        SmithingTransformRecipeBuilder.smithing(
                Ingredient.of(ModItems.FROST_METAL_UPGRADE_SMITHING_TEMPLATE.asItem()),
                Ingredient.of(lookup.getOrThrow(ModItemTags.FROST_METAL_HOE_BASE)),
                Ingredient.of(lookup.getOrThrow(ModItemTags.FROST_METAL_INGOTS)),
                RecipeCategory.TOOLS,
                ctx.get()
            )
            .unlocks(AnvilCraftDatagen.hasItem(ModItems.FROST_METAL_INGOT), AnvilCraftDatagen.has(lookup, ModItemTags.FROST_METAL_INGOTS))
            .save(provider, AnvilCraft.recipe("smithing/frost_metal_hoe"));
    }

    public static <T extends Item> void frostMetalSword(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        SmithingTransformRecipeBuilder.smithing(
                Ingredient.of(ModItems.FROST_METAL_UPGRADE_SMITHING_TEMPLATE.asItem()),
                Ingredient.of(lookup.getOrThrow(ModItemTags.FROST_METAL_SWORD_BASE)),
                Ingredient.of(lookup.getOrThrow(ModItemTags.FROST_METAL_INGOTS)),
                RecipeCategory.TOOLS,
                ctx.get()
            )
            .unlocks(AnvilCraftDatagen.hasItem(ModItems.FROST_METAL_INGOT), AnvilCraftDatagen.has(lookup, ModItemTags.FROST_METAL_INGOTS))
            .save(provider, AnvilCraft.recipe("smithing/frost_metal_sword"));
    }

    public static <T extends Item> void emberMetalPickaxe(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        SmithingTransformRecipeBuilder.smithing(
                Ingredient.of(ModItems.EMBER_METAL_UPGRADE_SMITHING_TEMPLATE.asItem()),
                Ingredient.of(lookup.getOrThrow(ModItemTags.EMBER_METAL_PICKAXE_BASE)),
                Ingredient.of(ModItems.EMBER_METAL_INGOT.asItem()),
                RecipeCategory.TOOLS,
                ctx.get()
            )
            .unlocks(AnvilCraftDatagen.hasItem(ModItems.EMBER_METAL_INGOT), AnvilCraftDatagen.has(lookup, ModItems.EMBER_METAL_INGOT))
            .save(provider, AnvilCraft.recipe("smithing/ember_metal_pickaxe"));
    }

    public static <T extends Item> void emberMetalAxe(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        SmithingTransformRecipeBuilder.smithing(
                Ingredient.of(ModItems.EMBER_METAL_UPGRADE_SMITHING_TEMPLATE.asItem()),
                Ingredient.of(lookup.getOrThrow(ModItemTags.EMBER_METAL_AXE_BASE)),
                Ingredient.of(ModItems.EMBER_METAL_INGOT.asItem()),
                RecipeCategory.TOOLS,
                ctx.get()
            )
            .unlocks(AnvilCraftDatagen.hasItem(ModItems.EMBER_METAL_INGOT), AnvilCraftDatagen.has(lookup, ModItems.EMBER_METAL_INGOT))
            .save(provider, AnvilCraft.recipe("smithing/ember_metal_axe"));
    }

    public static <T extends Item> void emberMetalShovel(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        SmithingTransformRecipeBuilder.smithing(
                Ingredient.of(ModItems.EMBER_METAL_UPGRADE_SMITHING_TEMPLATE.asItem()),
                Ingredient.of(lookup.getOrThrow(ModItemTags.EMBER_METAL_SHOVEL_BASE)),
                Ingredient.of(ModItems.EMBER_METAL_INGOT.asItem()),
                RecipeCategory.TOOLS,
                ctx.get()
            )
            .unlocks(AnvilCraftDatagen.hasItem(ModItems.EMBER_METAL_INGOT), AnvilCraftDatagen.has(lookup, ModItems.EMBER_METAL_INGOT))
            .save(provider, AnvilCraft.recipe("smithing/ember_metal_shovel"));
    }

    public static <T extends Item> void emberMetalHoe(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        SmithingTransformRecipeBuilder.smithing(
                Ingredient.of(ModItems.EMBER_METAL_UPGRADE_SMITHING_TEMPLATE.asItem()),
                Ingredient.of(lookup.getOrThrow(ModItemTags.EMBER_METAL_HOE_BASE)),
                Ingredient.of(ModItems.EMBER_METAL_INGOT.asItem()),
                RecipeCategory.TOOLS,
                ctx.get()
            )
            .unlocks(AnvilCraftDatagen.hasItem(ModItems.EMBER_METAL_INGOT), AnvilCraftDatagen.has(lookup, ModItems.EMBER_METAL_INGOT))
            .save(provider, AnvilCraft.recipe("smithing/ember_metal_hoe"));
    }

    public static <T extends Item> void emberMetalSword(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        SmithingTransformRecipeBuilder.smithing(
                Ingredient.of(ModItems.EMBER_METAL_UPGRADE_SMITHING_TEMPLATE.asItem()),
                Ingredient.of(lookup.getOrThrow(ModItemTags.EMBER_METAL_SWORD_BASE)),
                Ingredient.of(ModItems.EMBER_METAL_INGOT.asItem()),
                RecipeCategory.TOOLS,
                ctx.get()
            )
            .unlocks(AnvilCraftDatagen.hasItem(ModItems.EMBER_METAL_INGOT), AnvilCraftDatagen.has(lookup, ModItems.EMBER_METAL_INGOT))
            .save(provider, AnvilCraft.recipe("smithing/ember_metal_sword"));
    }

    public static <T extends Item> void anvilHammer(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapedRecipeBuilder.shaped(lookup, RecipeCategory.TOOLS, ctx.get())
            .pattern("A")
            .pattern("B")
            .pattern("C")
            .define('A', Items.ANVIL)
            .define('B', Items.LIGHTNING_ROD.weathering().unaffected())
            .define('C', Tags.Items.INGOTS_IRON)
            .unlockedBy(AnvilCraftDatagen.hasItem(Items.ANVIL), AnvilCraftDatagen.has(lookup, Items.ANVIL))
            .unlockedBy(
                AnvilCraftDatagen.hasItem(Items.LIGHTNING_ROD.weathering().unaffected()),
                AnvilCraftDatagen.has(lookup, Items.LIGHTNING_ROD.weathering().unaffected())
            )
            .unlockedBy(AnvilCraftDatagen.hasItem(Items.IRON_INGOT), AnvilCraftDatagen.has(lookup, Tags.Items.INGOTS_IRON))
            .save(provider);
    }

    public static <T extends Item> void royalAnvilHammer(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        SmithingTransformRecipeBuilder.smithing(
                Ingredient.of(ModItems.ROYAL_STEEL_UPGRADE_SMITHING_TEMPLATE.asItem()),
                Ingredient.of(ModItems.ANVIL_HAMMER.asItem()),
                Ingredient.of(ModBlocks.ROYAL_STEEL_BLOCK),
                RecipeCategory.TOOLS,
                ctx.get()
            )
            .unlocks(AnvilCraftDatagen.hasItem(ModBlocks.ROYAL_STEEL_BLOCK), AnvilCraftDatagen.has(lookup, ModBlocks.ROYAL_STEEL_BLOCK))
            .save(provider, AnvilCraft.recipe("smithing/royal_anvil_hammer"));
    }

    public static <T extends Item> void emberAnvilHammer(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        SmithingTransformRecipeBuilder.smithing(
                Ingredient.of(ModItems.EMBER_METAL_UPGRADE_SMITHING_TEMPLATE.asItem()),
                Ingredient.of(ModItems.ROYAL_ANVIL_HAMMER.asItem()),
                Ingredient.of(ModBlocks.EMBER_METAL_BLOCK),
                RecipeCategory.TOOLS,
                ctx.get()
            )
            .unlocks(AnvilCraftDatagen.hasItem(ModBlocks.EMBER_METAL_BLOCK), AnvilCraftDatagen.has(lookup, ModBlocks.EMBER_METAL_BLOCK))
            .save(provider, AnvilCraft.recipe("smithing/ember_anvil_hammer"));
    }

    public static <T extends Item> void frostAnvilHammer(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        SmithingTransformRecipeBuilder.smithing(
                Ingredient.of(ModItems.FROST_METAL_UPGRADE_SMITHING_TEMPLATE.asItem()),
                Ingredient.of(ModItems.ROYAL_ANVIL_HAMMER.asItem()),
                Ingredient.of(lookup.getOrThrow(ModItemTags.STORAGE_BLOCKS_FROST_METAL)),
                RecipeCategory.TOOLS,
                ctx.get()
            )
            .unlocks(
                AnvilCraftDatagen.hasItem(ModBlocks.FROST_METAL_BLOCK),
                AnvilCraftDatagen.has(lookup, ModItemTags.STORAGE_BLOCKS_FROST_METAL)
            )
            .save(provider, AnvilCraft.recipe("smithing/frost_anvil_hammer"));
    }

    public static <T extends Item> void dragonRod(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapelessRecipeBuilder.shapeless(lookup, RecipeCategory.TOOLS, ctx.get())
            .requires(ModBlocks.BLOCK_DEVOURER)
            .requires(ModItems.ANVIL_HAMMER)
            .unlockedBy(AnvilCraftDatagen.hasItem(ModBlocks.BLOCK_DEVOURER), AnvilCraftDatagen.has(lookup, ModBlocks.BLOCK_DEVOURER))
            .unlockedBy(AnvilCraftDatagen.hasItem(ModItems.ANVIL_HAMMER), AnvilCraftDatagen.has(lookup, ModItems.ANVIL_HAMMER))
            .save(provider);
    }

    public static <T extends Item> void royalDragonRod(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapelessRecipeBuilder.shapeless(lookup, RecipeCategory.TOOLS, ctx.get())
            .requires(ModBlocks.BLOCK_DEVOURER)
            .requires(ModItems.ROYAL_ANVIL_HAMMER)
            .unlockedBy(AnvilCraftDatagen.hasItem(ModBlocks.BLOCK_DEVOURER), AnvilCraftDatagen.has(lookup, ModBlocks.BLOCK_DEVOURER))
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModItems.ROYAL_ANVIL_HAMMER),
                AnvilCraftDatagen.has(lookup, ModItems.ROYAL_ANVIL_HAMMER)
            )
            .save(provider);
        SmithingTransformRecipeBuilder.smithing(
            Ingredient.of(ModItems.ROYAL_STEEL_UPGRADE_SMITHING_TEMPLATE.asItem()),
            Ingredient.of(ModItems.DRAGON_ROD.asItem()),
            Ingredient.of(ModBlocks.ROYAL_STEEL_BLOCK),
            RecipeCategory.TOOLS,
            ctx.get()
        ).unlocks(
            AnvilCraftDatagen.hasItem(ModItems.ROYAL_STEEL_UPGRADE_SMITHING_TEMPLATE),
            AnvilCraftDatagen.has(lookup, ModItems.ROYAL_STEEL_UPGRADE_SMITHING_TEMPLATE)
        ).unlocks(
            AnvilCraftDatagen.hasItem(ModItems.DRAGON_ROD),
            AnvilCraftDatagen.has(lookup, ModItems.DRAGON_ROD)
        ).unlocks(
            AnvilCraftDatagen.hasItem(ModBlocks.ROYAL_STEEL_BLOCK),
            AnvilCraftDatagen.has(lookup, ModBlocks.ROYAL_STEEL_BLOCK)
        ).save(provider, ctx.getId().withPrefix("smithing/").toString());
    }

    public static <T extends Item> void emberDragonRod(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapelessRecipeBuilder.shapeless(lookup, RecipeCategory.TOOLS, ctx.get())
            .requires(ModBlocks.BLOCK_DEVOURER)
            .requires(ModItems.EMBER_ANVIL_HAMMER)
            .unlockedBy(AnvilCraftDatagen.hasItem(ModBlocks.BLOCK_DEVOURER), AnvilCraftDatagen.has(lookup, ModBlocks.BLOCK_DEVOURER))
            .unlockedBy(AnvilCraftDatagen.hasItem(ModItems.EMBER_ANVIL_HAMMER), AnvilCraftDatagen.has(lookup, ModItems.EMBER_ANVIL_HAMMER))
            .save(provider);
        SmithingTransformRecipeBuilder.smithing(
            Ingredient.of(ModItems.EMBER_METAL_UPGRADE_SMITHING_TEMPLATE.asItem()),
            Ingredient.of(ModItems.ROYAL_DRAGON_ROD.asItem()),
            Ingredient.of(ModBlocks.EMBER_METAL_BLOCK),
            RecipeCategory.TOOLS,
            ctx.get()
        ).unlocks(
            AnvilCraftDatagen.hasItem(ModBlocks.EMBER_METAL_BLOCK),
            AnvilCraftDatagen.has(lookup, ModBlocks.EMBER_METAL_BLOCK)
        ).save(provider, ctx.getId().withPrefix("smithing/").toString());
    }

    public static <T extends Item> void frostDragonRod(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapelessRecipeBuilder.shapeless(lookup, RecipeCategory.TOOLS, ctx.get())
            .requires(ModBlocks.BLOCK_DEVOURER)
            .requires(ModItems.FROST_ANVIL_HAMMER)
            .unlockedBy(AnvilCraftDatagen.hasItem(ModBlocks.BLOCK_DEVOURER), AnvilCraftDatagen.has(lookup, ModBlocks.BLOCK_DEVOURER))
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModItems.FROST_ANVIL_HAMMER),
                AnvilCraftDatagen.has(lookup, ModItems.FROST_ANVIL_HAMMER)
            )
            .save(provider);
        SmithingTransformRecipeBuilder.smithing(
            Ingredient.of(ModItems.FROST_METAL_UPGRADE_SMITHING_TEMPLATE.asItem()),
            Ingredient.of(ModItems.ROYAL_DRAGON_ROD.asItem()),
            Ingredient.of(lookup.getOrThrow(ModItemTags.STORAGE_BLOCKS_FROST_METAL)),
            RecipeCategory.TOOLS,
            ctx.get()
        ).unlocks("hasitem", AnvilCraftDatagen.has(lookup, ModItemTags.STORAGE_BLOCKS_FROST_METAL))
            .save(provider, ctx.getId().withPrefix("smithing/").toString());
    }

    public static <T extends Item> void energyWeaponPlatform(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapedRecipeBuilder.shaped(lookup, RecipeCategory.MISC, ctx.get())
            .pattern("ASS")
            .pattern("ASS")
            .pattern("FPC")
            .define('A', Blocks.ANVIL)
            .define('C', ModBlocks.SPACE_OVERCOMPRESSOR)
            .define('F', Blocks.SMITHING_TABLE)
            .define('P', ModItems.PROCESSOR)
            .define('S', ModItems.SUPER_CAPACITOR)
            .group(ctx.getId().toString())
            .unlockedBy(AnvilCraftDatagen.hasItem(Blocks.ANVIL), AnvilCraftDatagen.has(lookup, Blocks.ANVIL))
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModBlocks.SPACE_OVERCOMPRESSOR),
                AnvilCraftDatagen.has(lookup, ModBlocks.SPACE_OVERCOMPRESSOR)
            )
            .unlockedBy(AnvilCraftDatagen.hasItem(Blocks.SMITHING_TABLE), AnvilCraftDatagen.has(lookup, Blocks.SMITHING_TABLE))
            .unlockedBy(AnvilCraftDatagen.hasItem(ModItems.PROCESSOR), AnvilCraftDatagen.has(lookup, ModItems.PROCESSOR))
            .unlockedBy(AnvilCraftDatagen.hasItem(ModItems.SUPER_CAPACITOR), AnvilCraftDatagen.has(lookup, ModItems.SUPER_CAPACITOR))
            .save(provider);
    }

    public static <T extends Item> void spectralSlingshot(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapedRecipeBuilder.shaped(lookup, RecipeCategory.MISC, ctx.get())
            .pattern("AAA")
            .pattern("B B")
            .pattern(" C ")
            .define('A', Items.PHANTOM_MEMBRANE)
            .define('B', ModBlocks.SPECTRAL_ANVIL.asItem())
            .define('C', Items.CROSSBOW)
            .group(ctx.getId().toString())
            .unlockedBy(AnvilCraftDatagen.hasItem(Items.PHANTOM_MEMBRANE), AnvilCraftDatagen.has(lookup, Items.PHANTOM_MEMBRANE))
            .unlockedBy(AnvilCraftDatagen.hasItem(ModBlocks.SPECTRAL_ANVIL), AnvilCraftDatagen.has(lookup, ModBlocks.SPECTRAL_ANVIL))
            .unlockedBy(AnvilCraftDatagen.hasItem(Items.CROSSBOW), AnvilCraftDatagen.has(lookup, Items.CROSSBOW))
            .save(provider);
    }

    public static <T extends Item> void ionocraft(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapedRecipeBuilder.shaped(lookup, RecipeCategory.MISC, ctx.get())
            .pattern("AAA")
            .pattern("BBB")
            .pattern(" C ")
            .define('A', ModItemTags.COPPER_NUGGETS)
            .define('B', Tags.Items.RODS_WOODEN)
            .define('C', ModItemTags.TIN_PLATES)
            .group(ctx.getId().toString())
            .unlockedBy(AnvilCraftDatagen.hasItem(ModItemTags.COPPER_NUGGETS), AnvilCraftDatagen.has(lookup, ModItemTags.COPPER_NUGGETS))
            .unlockedBy(AnvilCraftDatagen.hasItem(Tags.Items.RODS_WOODEN), AnvilCraftDatagen.has(lookup, Tags.Items.RODS_WOODEN))
            .unlockedBy(AnvilCraftDatagen.hasItem(ModItemTags.TIN_PLATES), AnvilCraftDatagen.has(lookup, ModItemTags.TIN_PLATES))
            .save(provider);
    }

    public static <T extends Item> void ionocraftBackpack(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        ShapedRecipeBuilder.shaped(provider.getItems(), RecipeCategory.COMBAT, ctx.get())
            .pattern("ABA")
            .pattern("ADA")
            .pattern("C C")
            .define('A', ModItems.IONOCRAFT)
            .define('B', ModBlocks.MAGNETO_ELECTRIC_CORE_BLOCK)
            .define('C', ModItemTags.TIN_PLATES)
            .define('D', Items.IRON_CHESTPLATE)
            .unlockedBy("has_material", AnvilCraftDatagen.has(provider.getItems(), ModItems.IONOCRAFT))
            .save(provider);
    }

    public static <T extends Item> void breathingArmor(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        ShapedRecipeBuilder.shaped(provider.getItems(), RecipeCategory.COMBAT, ctx.get())
            .pattern(" W ").pattern("PFP").pattern("NHN")
            .define('W', Tags.Items.BUCKETS_WATER).define('P', ModItems.PIPE).define('F', ModBlocks.FISH_TANK)
            .define('N', Items.NAUTILUS_SHELL).define('H', Items.HEART_OF_THE_SEA)
            .unlockedBy("has_material", AnvilCraftDatagen.has(provider.getItems(), ModBlocks.FISH_TANK))
            .save(provider);
    }

    public static <T extends Item> void weatherproofCore(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        ShapedRecipeBuilder.shaped(provider.getItems(), RecipeCategory.COMBAT, ctx.get())
            .pattern("LTL").pattern("TMT").pattern("LTL")
            .define('L', ModItemTags.LEAD_INGOTS).define('T', ModItemTags.TITANIUM_INGOTS).define('M', ModItems.MULTIPHASE_MATTER)
            .unlockedBy("has_material", AnvilCraftDatagen.has(provider.getItems(), ModItems.MULTIPHASE_MATTER))
            .save(provider);
    }

    public static <T extends Item> void permutationTemplateItem(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapedRecipeBuilder.shaped(lookup, RecipeCategory.MISC, ctx.get())
            .pattern("EEE")
            .pattern("ETV")
            .pattern("VVV")
            .define('E', ModItems.EARTH_CORE_SHARD)
            .define('T', ModItemTags.TEMPLATES)
            .define('V', ModItems.VOID_MATTER)
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModBlocks.FROST_SMITHING_TABLE),
                AnvilCraftDatagen.has(lookup, ModBlocks.FROST_SMITHING_TABLE)
            )
            .unlockedBy(AnvilCraftDatagen.hasItem(ModItems.EARTH_CORE_SHARD), AnvilCraftDatagen.has(lookup, ModItems.EARTH_CORE_SHARD))
            .unlockedBy(AnvilCraftDatagen.hasItem(ModItems.VOID_MATTER), AnvilCraftDatagen.has(lookup, ModItems.VOID_MATTER))
            .save(provider);
        ShapelessRecipeBuilder.shapeless(lookup, RecipeCategory.MISC, ctx.get())
            .requires(ModItems.DEFORMATION_TEMPLATE)
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModItems.DEFORMATION_TEMPLATE),
                AnvilCraftDatagen.has(lookup, ModItems.DEFORMATION_TEMPLATE)
            )
            .save(provider, AnvilCraft.recipe("shapeless/deform_to_permut"));
    }

    public static <T extends Item> void deformationTemplateItem(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapedRecipeBuilder.shaped(lookup, RecipeCategory.MISC, ctx.get())
            .pattern("VVV")
            .pattern("VTE")
            .pattern("EEE")
            .define('E', ModItems.EARTH_CORE_SHARD)
            .define('T', ModItemTags.TEMPLATES)
            .define('V', ModItems.VOID_MATTER)
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModBlocks.FROST_SMITHING_TABLE),
                AnvilCraftDatagen.has(lookup, ModBlocks.FROST_SMITHING_TABLE)
            )
            .unlockedBy(AnvilCraftDatagen.hasItem(ModItems.EARTH_CORE_SHARD), AnvilCraftDatagen.has(lookup, ModItems.EARTH_CORE_SHARD))
            .unlockedBy(AnvilCraftDatagen.hasItem(ModItems.VOID_MATTER), AnvilCraftDatagen.has(lookup, ModItems.VOID_MATTER))
            .save(provider);
        ShapelessRecipeBuilder.shapeless(lookup, RecipeCategory.MISC, ctx.get())
            .requires(ModItems.PERMUTATION_TEMPLATE)
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModItems.PERMUTATION_TEMPLATE),
                AnvilCraftDatagen.has(lookup, ModItems.PERMUTATION_TEMPLATE)
            )
            .save(provider, AnvilCraft.recipe("shapeless/permut_to_deform"));
    }

    public static <T extends Item> void disk(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapedRecipeBuilder.shaped(lookup, RecipeCategory.TOOLS, ctx.get())
            .pattern("ABA")
            .pattern("ACA")
            .pattern("AAA")
            .define('A', ModItems.HARDENED_RESIN)
            .define('B', Tags.Items.INGOTS_IRON)
            .define('C', ModItemTags.MAGNET_INGOTS)
            .unlockedBy(AnvilCraftDatagen.hasItem(ModItems.HARDENED_RESIN), AnvilCraftDatagen.has(lookup, ModItems.HARDENED_RESIN))
            .unlockedBy(AnvilCraftDatagen.hasItem(Items.IRON_INGOT), AnvilCraftDatagen.has(lookup, Tags.Items.INGOTS_IRON))
            .unlockedBy(AnvilCraftDatagen.hasItem(ModItems.MAGNET_INGOT), AnvilCraftDatagen.has(lookup, ModItemTags.MAGNET_INGOTS))
            .save(provider);
    }

    public static <T extends Item> void structureDisk(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapelessRecipeBuilder.shapeless(lookup, RecipeCategory.TOOLS, ctx.get())
            .requires(ModItems.DISK)
            .unlockedBy(AnvilCraftDatagen.hasItem(ModItems.DISK), AnvilCraftDatagen.has(lookup, ModItems.DISK))
            .save(provider, AnvilCraft.recipe("disk_to_structure_disk"));
        ShapelessRecipeBuilder.shapeless(lookup, RecipeCategory.TOOLS, ModItems.DISK.get())
            .requires(ctx.get())
            .unlockedBy(AnvilCraftDatagen.hasItem(ctx.get()), AnvilCraftDatagen.has(lookup, ctx.get()))
            .save(provider, AnvilCraft.recipe("disk_from_structure_disk"));
    }

    public static <T extends Item> void filter(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapedRecipeBuilder.shaped(lookup, RecipeCategory.TOOLS, ctx.get())
            .pattern("ACA")
            .pattern("ABA")
            .pattern("AAA")
            .define('A', ModItems.HARDENED_RESIN)
            .define('B', Items.HOPPER)
            .define('C', ModItems.CIRCUIT_BOARD)
            .unlockedBy(AnvilCraftDatagen.hasItem(ModItems.HARDENED_RESIN), AnvilCraftDatagen.has(lookup, ModItems.HARDENED_RESIN))
            .unlockedBy(AnvilCraftDatagen.hasItem(Items.HOPPER), AnvilCraftDatagen.has(lookup, Items.HOPPER))
            .unlockedBy(AnvilCraftDatagen.hasItem(ModItems.CIRCUIT_BOARD), AnvilCraftDatagen.has(lookup, ModItems.CIRCUIT_BOARD))
            .save(provider);
    }

    public static <T extends Item> void totemOfRecovery(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapedRecipeBuilder.shaped(lookup, RecipeCategory.MISC, ctx.get())
            .pattern("CCC")
            .pattern("BAB")
            .pattern("CCC")
            .define('A', Items.TOTEM_OF_UNDYING)
            .define('B', ModItems.RECOVERY_PEARL)
            .define('C', Items.ECHO_SHARD)
            .unlockedBy(AnvilCraftDatagen.hasItem(Items.TOTEM_OF_UNDYING), AnvilCraftDatagen.has(lookup, Items.TOTEM_OF_UNDYING))
            .unlockedBy(AnvilCraftDatagen.hasItem(ModItems.RECOVERY_PEARL), AnvilCraftDatagen.has(lookup, ModItems.RECOVERY_PEARL))
            .unlockedBy(AnvilCraftDatagen.hasItem(Items.ECHO_SHARD), AnvilCraftDatagen.has(lookup, Items.ECHO_SHARD))
            .save(provider);
    }

    public static <T extends Item> void totemOfRage(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapedRecipeBuilder.shaped(lookup, RecipeCategory.MISC, ctx.get())
            .pattern("BBB")
            .pattern("CAC")
            .pattern("BBB")
            .define('A', Items.TOTEM_OF_UNDYING)
            .define('B', ModBlocks.CURSED_GOLD_BLOCK)
            .define('C', ModItems.EMBER_METAL_NUGGET)
            .unlockedBy(AnvilCraftDatagen.hasItem(Items.TOTEM_OF_UNDYING), AnvilCraftDatagen.has(lookup, Items.TOTEM_OF_UNDYING))
            .unlockedBy(AnvilCraftDatagen.hasItem(ModBlocks.CURSED_GOLD_BLOCK), AnvilCraftDatagen.has(lookup, ModBlocks.CURSED_GOLD_BLOCK))
            .unlockedBy(AnvilCraftDatagen.hasItem(ModItems.EMBER_METAL_NUGGET), AnvilCraftDatagen.has(lookup, ModItems.EMBER_METAL_NUGGET))
            .save(provider);
    }

    public static <T extends Item> void capacitorEmpty(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapedRecipeBuilder.shaped(lookup, RecipeCategory.MISC, ctx.get())
            .pattern("A")
            .pattern("B")
            .pattern("A")
            .define('A', ModItemTags.COPPER_PLATES)
            .define('B', ModItemTags.RESIN)
            .unlockedBy("has_copper_plates", AnvilCraftDatagen.has(lookup, ModItemTags.COPPER_PLATES))
            .unlockedBy("has_resin", AnvilCraftDatagen.has(lookup, ModItemTags.RESIN))
            .save(provider);
    }

    public static <T extends Item> void recoveryPearl(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapedRecipeBuilder.shaped(lookup, RecipeCategory.TOOLS, ctx.get())
            .pattern(" B ")
            .pattern("BAB")
            .pattern(" B ")
            .define('A', Tags.Items.ENDER_PEARLS)
            .define('B', Items.ECHO_SHARD)
            .unlockedBy(AnvilCraftDatagen.hasItem(Items.ENDER_PEARL), AnvilCraftDatagen.has(lookup, Tags.Items.ENDER_PEARLS))
            .save(provider);
    }

    public static <T extends Item> void pillBox(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapedRecipeBuilder.shaped(lookup, RecipeCategory.MISC, ctx.get())
            .pattern("AAA")
            .pattern("ABA")
            .pattern("AAA")
            .define('A', ModItems.HARDENED_RESIN)
            .define('B', ModFoodItems.PILL)
            .unlockedBy("has_hardend_resin", AnvilCraftDatagen.has(lookup, ModItems.HARDENED_RESIN))
            .unlockedBy("has_pill", AnvilCraftDatagen.has(lookup, ModFoodItems.PILL))
            .save(provider);
    }

    public static <T extends Item> NonNullBiConsumer<DataGenContext<Item, T>, RegistrumRecipeProvider> amulet(
        NonNullConsumer<JewelCraftingRecipe.Builder> builderConsumer
    ) {
        return (ctx, provider) -> {
            JewelCraftingRecipe.Builder builder = JewelCraftingRecipe.builder(provider.getItems())
                .requires(ModItemTags.SILVER_INGOTS, 1)
                .result(ctx.get());
            builderConsumer.accept(builder);
            builder.save(provider);
        };
    }

    public static <T extends Item> void magnetIngot(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapelessRecipeBuilder.shapeless(lookup, RecipeCategory.MISC, ctx.get(), 9)
            .requires(ModItemTags.STORAGE_BLOCKS_MAGNET)
            .unlockedBy(AnvilCraftDatagen.hasItem(ModBlocks.MAGNET_BLOCK), AnvilCraftDatagen.has(lookup, ModItemTags.STORAGE_BLOCKS_MAGNET))
            .group(ctx.getId().toString())
            .save(provider, AnvilCraft.recipe("magnet_ingot_from_block"));
        ShapelessRecipeBuilder.shapeless(lookup, RecipeCategory.MISC, ctx.get(), 8)
            .requires(ModBlocks.HOLLOW_MAGNET_BLOCK)
            .group(ctx.getId().toString())
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModBlocks.HOLLOW_MAGNET_BLOCK),
                AnvilCraftDatagen.has(lookup, ModBlocks.HOLLOW_MAGNET_BLOCK)
            )
            .save(provider, AnvilCraft.recipe("magnet_ingot_from_hollow_block"));
    }

    public static <T extends Item> void royalSteelIngot(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapelessRecipeBuilder.shapeless(lookup, RecipeCategory.MISC, ctx.get(), 9)
            .requires(ModBlocks.ROYAL_STEEL_BLOCK)
            .group(ctx.getId().toString())
            .unlockedBy(AnvilCraftDatagen.hasItem(ModBlocks.ROYAL_STEEL_BLOCK), AnvilCraftDatagen.has(lookup, ModBlocks.ROYAL_STEEL_BLOCK))
            .save(provider, AnvilCraft.recipe("royal_steel_ingot_from_royal_steel_block"));
        ShapedRecipeBuilder.shaped(lookup, RecipeCategory.MISC, ModItems.ROYAL_STEEL_INGOT)
            .pattern("AAA")
            .pattern("AAA")
            .pattern("AAA")
            .define('A', ModItems.ROYAL_STEEL_NUGGET)
            .group(ctx.getId().toString())
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModItems.ROYAL_STEEL_NUGGET.get()),
                AnvilCraftDatagen.has(lookup, ModItems.ROYAL_STEEL_NUGGET)
            )
            .save(provider, AnvilCraft.recipe("royal_steel_ingot_from_royal_steel_nugget"));
    }

    public static <T extends Item> void royalSteelNugget(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapelessRecipeBuilder.shapeless(lookup, RecipeCategory.MISC, ctx.get(), 9)
            .requires(ModItems.ROYAL_STEEL_INGOT)
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModItems.ROYAL_STEEL_INGOT.get()),
                AnvilCraftDatagen.has(lookup, ModItems.ROYAL_STEEL_INGOT)
            )
            .save(provider);
    }

    public static <T extends Item> void frostMetalIngot(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapelessRecipeBuilder.shapeless(lookup, RecipeCategory.MISC, ctx.get(), 9)
            .requires(ModItemTags.STORAGE_BLOCKS_FROST_METAL)
            .group(ctx.getId().toString())
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModBlocks.FROST_METAL_BLOCK.asItem()),
                AnvilCraftDatagen.has(lookup, ModItemTags.STORAGE_BLOCKS_FROST_METAL)
            )
            .save(provider, AnvilCraft.recipe(BuiltInRegistries.ITEM.getKey(ctx.get()).getPath() + "_from_block"));
        ShapedRecipeBuilder.shaped(lookup, RecipeCategory.MISC, ctx.get())
            .pattern("AAA")
            .pattern("AAA")
            .pattern("AAA")
            .define('A', ModItemTags.FROST_METAL_NUGGETS)
            .group(ctx.getId().toString())
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModItems.FROST_METAL_NUGGET),
                AnvilCraftDatagen.has(lookup, ModItemTags.FROST_METAL_NUGGETS)
            )
            .save(provider);
    }

    public static <T extends Item> void frostMetalNugget(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapelessRecipeBuilder.shapeless(lookup, RecipeCategory.MISC, ctx.get(), 9)
            .requires(ModItemTags.FROST_METAL_INGOTS)
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModItems.FROST_METAL_INGOT),
                AnvilCraftDatagen.has(lookup, ModItemTags.FROST_METAL_INGOTS)
            )
            .save(provider);
    }

    public static <T extends Item> void emberMetalIngot(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapelessRecipeBuilder.shapeless(lookup, RecipeCategory.MISC, ctx.get(), 9)
            .requires(ModBlocks.EMBER_METAL_BLOCK)
            .group(ctx.getId().toString())
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModBlocks.EMBER_METAL_BLOCK.asItem()),
                AnvilCraftDatagen.has(lookup, ModBlocks.EMBER_METAL_BLOCK)
            )
            .save(provider, AnvilCraft.recipe(BuiltInRegistries.ITEM.getKey(ctx.get()).getPath() + "_from_block"));
        ShapedRecipeBuilder.shaped(lookup, RecipeCategory.MISC, ctx.get())
            .pattern("AAA")
            .pattern("AAA")
            .pattern("AAA")
            .define('A', ModItems.EMBER_METAL_NUGGET)
            .group(ctx.getId().toString())
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModItems.EMBER_METAL_NUGGET),
                AnvilCraftDatagen.has(lookup, ModItems.EMBER_METAL_NUGGET)
            )
            .save(provider);
    }

    public static <T extends Item> void emberMetalNugget(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapelessRecipeBuilder.shapeless(lookup, RecipeCategory.MISC, ctx.get(), 9)
            .requires(ModItems.EMBER_METAL_INGOT)
            .unlockedBy(AnvilCraftDatagen.hasItem(ModItems.EMBER_METAL_INGOT), AnvilCraftDatagen.has(lookup, ModItems.EMBER_METAL_INGOT))
            .save(provider, AnvilCraft.recipe(BuiltInRegistries.ITEM.getKey(ctx.get()).getPath() + "_from_ingot"));
    }

    public static <T extends Item> void transcendiumIngot(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapelessRecipeBuilder.shapeless(lookup, RecipeCategory.MISC, ctx.get(), 9)
            .requires(ModItemTags.STORAGE_BLOCKS_TRANSCENDIUM)
            .group(ctx.getId().toString())
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModBlocks.TRANSCENDIUM_BLOCK.asItem()),
                AnvilCraftDatagen.has(lookup, ModItemTags.STORAGE_BLOCKS_TRANSCENDIUM)
            )
            .save(provider, AnvilCraft.recipe(BuiltInRegistries.ITEM.getKey(ctx.get()).getPath() + "_from_block"));
        ShapedRecipeBuilder.shaped(lookup, RecipeCategory.MISC, ctx.get())
            .pattern("AAA")
            .pattern("AAA")
            .pattern("AAA")
            .define('A', ModItemTags.TRANSCENDIUM_NUGGETS)
            .group(ctx.getId().toString())
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModItems.TRANSCENDIUM_NUGGET),
                AnvilCraftDatagen.has(lookup, ModItemTags.TRANSCENDIUM_NUGGETS)
            )
            .save(provider);
    }

    public static <T extends Item> void transcendiumNugget(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapelessRecipeBuilder.shapeless(lookup, RecipeCategory.MISC, ctx.get(), 9)
            .requires(ModItemTags.TRANSCENDIUM_INGOTS)
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModItems.TRANSCENDIUM_INGOT),
                AnvilCraftDatagen.has(lookup, ModItemTags.TRANSCENDIUM_INGOTS)
            )
            .save(provider, AnvilCraft.recipe(ctx.getId().getPath() + "_from_ingot"));
    }

    public static <T extends Item> void hyperdimensionTerminal(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        ShapedRecipeBuilder.shaped(provider.getItems(), RecipeCategory.MISC, ctx.get())
            .pattern(" B ").pattern("ACA").pattern(" D ")
            .define('A', ModItemTags.TRANSCENDIUM_INGOTS)
            .define('B', ModBlocks.SINGULARITY_CRYSTAL)
            .define('C', ModItems.SHULKER_TERMINAL)
            .define('D', ModBlocks.HYPERCUBE)
            .group(ctx.getId().toString())
            .unlockedBy(AnvilCraftDatagen.hasItem(ModItems.TRANSCENDIUM_INGOT),
                AnvilCraftDatagen.has(provider.getItems(), ModItemTags.TRANSCENDIUM_INGOTS))
            .unlockedBy(AnvilCraftDatagen.hasItem(ModBlocks.SINGULARITY_CRYSTAL.asItem()),
                AnvilCraftDatagen.has(provider.getItems(), ModBlocks.SINGULARITY_CRYSTAL))
            .unlockedBy(AnvilCraftDatagen.hasItem(ModItems.SHULKER_TERMINAL),
                AnvilCraftDatagen.has(provider.getItems(), ModItems.SHULKER_TERMINAL))
            .unlockedBy(AnvilCraftDatagen.hasItem(ModBlocks.HYPERCUBE.asItem()),
                AnvilCraftDatagen.has(provider.getItems(), ModBlocks.HYPERCUBE))
            .save(TerminalUpgradeRecipe.output(provider));
        RegistrumItemRecipeLoader.hyperdimensionTerminalUnbind(ctx, provider);
    }

    public static <T extends Item> void hyperdimensionTerminalUnbind(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        ShapelessRecipeBuilder.shapeless(provider.getItems(), RecipeCategory.MISC, ctx.get())
            .requires(ModItems.HYPERDIMENSION_TERMINAL)
            .group(ctx.getId().toString())
            .unlockedBy(AnvilCraftDatagen.hasItem(ModItems.HYPERDIMENSION_TERMINAL),
                AnvilCraftDatagen.has(provider.getItems(), ModItems.HYPERDIMENSION_TERMINAL))
            .save(TerminalUpgradeRecipe.output(provider), "anvilcraft:hyperdimension_terminal_unbind");
    }

    public static <T extends Item> void localTerminal(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        ShapedRecipeBuilder.shaped(provider.getItems(), RecipeCategory.MISC, ctx.get())
            .pattern("ABA")
            .pattern("CDC")
            .pattern("AEA")
            .define('A', ModBlocks.CRATE)
            .define('B', Tags.Items.ENDER_PEARLS)
            .define('C', ModItems.PROCESSOR)
            .define('D', Tags.Items.GEMS_LAPIS)
            .define('E', Tags.BlockItems.STORAGE_BLOCKS_REDSTONE.item())
            .group(ctx.getId().toString())
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModBlocks.CRATE),
                AnvilCraftDatagen.has(provider.getItems(), ModBlocks.CRATE)
            )
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModItems.PROCESSOR),
                AnvilCraftDatagen.has(provider.getItems(), ModItems.PROCESSOR)
            )
            .unlockedBy(
                AnvilCraftDatagen.hasItem(Items.ENDER_PEARL),
                AnvilCraftDatagen.has(provider.getItems(), Tags.Items.ENDER_PEARLS)
            )
            .unlockedBy(
                AnvilCraftDatagen.hasItem(Items.LAPIS_LAZULI),
                AnvilCraftDatagen.has(provider.getItems(), Tags.Items.GEMS_LAPIS)
            )
            .unlockedBy(
                AnvilCraftDatagen.hasItem(Blocks.REDSTONE_BLOCK),
                AnvilCraftDatagen.has(provider.getItems(), Tags.BlockItems.STORAGE_BLOCKS_REDSTONE.item())
            )
            .save(provider);
    }

    public static <T extends Item> void shulkerTerminal(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        ShapedRecipeBuilder.shaped(provider.getItems(), RecipeCategory.MISC, ctx.get())
            .pattern("A")
            .pattern("B")
            .pattern("A")
            .define('A', Items.SHULKER_SHELL)
            .define('B', ModItems.LOCAL_TERMINAL)
            .group(ctx.getId().toString())
            .unlockedBy(
                AnvilCraftDatagen.hasItem(Items.SHULKER_SHELL),
                AnvilCraftDatagen.has(provider.getItems(), Items.SHULKER_SHELL)
            )
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModItems.LOCAL_TERMINAL),
                AnvilCraftDatagen.has(provider.getItems(), ModItems.LOCAL_TERMINAL)
            )
            .save(TerminalUpgradeRecipe.output(provider));
    }

    public static <T extends Item> void cursedGoldIngot(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapelessRecipeBuilder.shapeless(lookup, RecipeCategory.MISC, ctx.get(), 9)
            .requires(ModBlocks.CURSED_GOLD_BLOCK)
            .group(ctx.getId().toString())
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModBlocks.CURSED_GOLD_BLOCK.asItem()),
                AnvilCraftDatagen.has(lookup, ModBlocks.CURSED_GOLD_BLOCK)
            )
            .save(provider, AnvilCraft.recipe("cursed_gold_ingot_from_cursed_gold_block"));
        ShapedRecipeBuilder.shaped(lookup, RecipeCategory.MISC, ctx.get())
            .pattern("AAA")
            .pattern("AAA")
            .pattern("AAA")
            .define('A', ModItems.CURSED_GOLD_NUGGET)
            .group(ctx.getId().toString())
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModItems.CURSED_GOLD_NUGGET.get()),
                AnvilCraftDatagen.has(lookup, ModItems.CURSED_GOLD_NUGGET)
            )
            .save(provider, AnvilCraft.recipe("cursed_gold_ingot_from_cursed_gold_nugget"));
    }

    public static <T extends Item> void cursedGoldNugget(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapelessRecipeBuilder.shapeless(lookup, RecipeCategory.MISC, ctx.get(), 9)
            .requires(ModItems.CURSED_GOLD_INGOT)
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModItems.CURSED_GOLD_INGOT.get()),
                AnvilCraftDatagen.has(lookup, ModItems.CURSED_GOLD_INGOT)
            )
            .save(provider);
    }

    public static <T extends Item> void topaz(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapelessRecipeBuilder.shapeless(lookup, RecipeCategory.MISC, ctx.get(), 9)
            .requires(ModItemTags.STORAGE_BLOCKS_TOPAZ)
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModBlocks.TOPAZ_BLOCK),
                AnvilCraftDatagen.has(lookup, ModItemTags.STORAGE_BLOCKS_TOPAZ)
            )
            .save(provider);
    }

    public static <T extends Item> void ruby(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapelessRecipeBuilder.shapeless(lookup, RecipeCategory.MISC, ctx.get(), 9)
            .requires(ModItemTags.STORAGE_BLOCKS_RUBY)
            .unlockedBy(AnvilCraftDatagen.hasItem(ModBlocks.RUBY_BLOCK), AnvilCraftDatagen.has(lookup, ModItemTags.STORAGE_BLOCKS_RUBY))
            .save(provider);
    }

    public static <T extends Item> void sapphire(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapelessRecipeBuilder.shapeless(lookup, RecipeCategory.MISC, ctx.get(), 9)
            .requires(ModItemTags.STORAGE_BLOCKS_SAPPHIRE)
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModBlocks.SAPPHIRE_BLOCK),
                AnvilCraftDatagen.has(lookup, ModItemTags.STORAGE_BLOCKS_SAPPHIRE)
            )
            .save(provider);
    }

    public static <T extends Item> void expGem(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapelessRecipeBuilder.shapeless(lookup, RecipeCategory.MISC, ctx.get(), 9)
            .requires(ModItemTags.STORAGE_BLOCKS_EXP_GEM)
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModBlocks.EXP_GEM_BLOCK),
                AnvilCraftDatagen.has(lookup, ModItemTags.STORAGE_BLOCKS_EXP_GEM)
            )
            .save(provider);
    }

    public static <T extends Item> void resin(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapelessRecipeBuilder.shapeless(lookup, RecipeCategory.MISC, ctx.get(), 9)
            .requires(ModItemTags.STORAGE_BLOCKS_RESIN)
            .unlockedBy(AnvilCraftDatagen.hasItem(ModBlocks.RESIN_BLOCK), AnvilCraftDatagen.has(lookup, ModItemTags.STORAGE_BLOCKS_RESIN))
            .save(provider);
    }

    public static <T extends Item> void amber(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapelessRecipeBuilder.shapeless(lookup, RecipeCategory.MISC, ctx.get(), 9)
            .requires(ModItemTags.STORAGE_BLOCKS_AMBER)
            .unlockedBy(AnvilCraftDatagen.hasItem(ModBlocks.AMBER_BLOCK), AnvilCraftDatagen.has(lookup, ModItemTags.STORAGE_BLOCKS_AMBER))
            .save(provider);
    }

    public static <T extends Item> void circuitBoard(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapedRecipeBuilder.shaped(lookup, RecipeCategory.MISC, ctx.get())
            .pattern("W")
            .pattern("R")
            .define('W', ModBlocks.REDSTONE_WIRE)
            .define('R', ModItems.HARDENED_RESIN)
            .unlockedBy(AnvilCraftDatagen.hasItem(ModBlocks.REDSTONE_WIRE), AnvilCraftDatagen.has(lookup, ModBlocks.REDSTONE_WIRE))
            .unlockedBy(AnvilCraftDatagen.hasItem(ModItems.HARDENED_RESIN), AnvilCraftDatagen.has(lookup, ModItems.HARDENED_RESIN))
            .save(provider);
    }

    public static <T extends Item> void processor(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapedRecipeBuilder.shaped(lookup, RecipeCategory.MISC, ctx.get())
            .pattern("CDC")
            .pattern("DCD")
            .pattern("BBB")
            .define('B', ModItems.HARDENED_RESIN)
            .define('C', ModItemTags.COPPER_NUGGETS)
            .define('D', Tags.Items.GEMS_QUARTZ)
            .group(ctx.getId().toString())
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModItems.HARDENED_RESIN),
                AnvilCraftDatagen.has(lookup, ModItems.HARDENED_RESIN)
            )
            .save(provider);
    }

    public static <T extends Item> void tungstenNugget(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapelessRecipeBuilder.shapeless(lookup, RecipeCategory.MISC, ctx.get(), 9)
            .requires(ModItemTags.TUNGSTEN_INGOTS)
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModItemTags.TUNGSTEN_INGOTS),
                AnvilCraftDatagen.has(lookup, ModItemTags.TUNGSTEN_INGOTS)
            )
            .save(provider);
    }

    private static <T extends Item> void standardMetalIngotWithOreRecipes(
        DataGenContext<Item, T> ctx,
        RegistrumRecipeProvider provider,
        ItemLike storageBlock,
        TagKey<Item> blockTag,
        TagKey<Item> nuggetTag,
        TagKey<Item> rawMaterial,
        TagKey<Item> ore
    ) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapelessRecipeBuilder.shapeless(lookup, RecipeCategory.MISC, ctx.get(), 9)
            .requires(blockTag)
            .group(ctx.getId().toString())
            .unlockedBy(AnvilCraftDatagen.hasItem(storageBlock), AnvilCraftDatagen.has(lookup, blockTag))
            .save(provider, AnvilCraft.recipe(BuiltInRegistries.ITEM.getKey(ctx.get()).getPath() + "_from_block"));
        ShapedRecipeBuilder.shaped(lookup, RecipeCategory.MISC, ctx.get())
            .pattern("AAA")
            .pattern("AAA")
            .pattern("AAA")
            .define('A', nuggetTag)
            .group(ctx.getId().toString())
            .unlockedBy(AnvilCraftDatagen.hasItem(nuggetTag), AnvilCraftDatagen.has(lookup, nuggetTag))
            .save(provider);
        Ingredient rawIngredient = Ingredient.of(lookup.getOrThrow(rawMaterial));
        SimpleCookingRecipeBuilder.smelting(rawIngredient, RecipeCategory.MISC, CookingBookCategory.MISC, ctx.get(), 1, 200)
            .group(ctx.getId().toString())
            .unlockedBy("has_item", AnvilCraftDatagen.has(lookup, rawMaterial))
            .save(provider, AnvilCraft.recipe("smelting/" + ctx.getName()));
        SimpleCookingRecipeBuilder.blasting(rawIngredient, RecipeCategory.MISC, CookingBookCategory.MISC, ctx.get(), 1, 100)
            .group(ctx.getId().toString())
            .unlockedBy("has_item", AnvilCraftDatagen.has(lookup, rawMaterial))
            .save(provider, AnvilCraft.recipe("blasting/" + ctx.getName()));
        Ingredient oreIngredient = Ingredient.of(lookup.getOrThrow(ore));
        SimpleCookingRecipeBuilder.smelting(oreIngredient, RecipeCategory.MISC, CookingBookCategory.MISC, ctx.get(), 1, 200)
            .group(ctx.getId().toString())
            .unlockedBy("has_item", AnvilCraftDatagen.has(lookup, ore))
            .save(provider, AnvilCraft.recipe("smelting/" + ctx.getName() + "_from_ore"));
        SimpleCookingRecipeBuilder.blasting(oreIngredient, RecipeCategory.MISC, CookingBookCategory.MISC, ctx.get(), 1, 100)
            .group(ctx.getId().toString())
            .unlockedBy("has_item", AnvilCraftDatagen.has(lookup, ore))
            .save(provider, AnvilCraft.recipe("blasting/" + ctx.getName() + "_from_ore"));
    }

    public static <T extends Item> void tungstenIngot(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        RegistrumItemRecipeLoader.standardMetalIngotWithOreRecipes(
            ctx,
            provider,
            ModBlocks.TUNGSTEN_BLOCK,
            ModItemTags.STORAGE_BLOCKS_TUNGSTEN,
            ModItemTags.TUNGSTEN_NUGGETS,
            ModItemTags.RAW_TUNGSTEN,
            ModItemTags.TUNGSTEN_ORES
        );
    }

    public static <T extends Item> void titaniumNugget(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapelessRecipeBuilder.shapeless(lookup, RecipeCategory.MISC, ctx.get(), 9)
            .requires(ModItemTags.TITANIUM_INGOTS)
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModItemTags.TITANIUM_INGOTS),
                AnvilCraftDatagen.has(lookup, ModItemTags.TITANIUM_INGOTS)
            )
            .save(provider);
    }

    public static <T extends Item> void titaniumIngot(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        RegistrumItemRecipeLoader.standardMetalIngotWithOreRecipes(
            ctx,
            provider,
            ModBlocks.TITANIUM_BLOCK,
            ModItemTags.STORAGE_BLOCKS_TITANIUM,
            ModItemTags.TITANIUM_NUGGETS,
            ModItemTags.RAW_TITANIUM,
            ModItemTags.TITANIUM_ORES
        );
    }

    public static <T extends Item> void zincNugget(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapelessRecipeBuilder.shapeless(lookup, RecipeCategory.MISC, ctx.get(), 9)
            .requires(ModItemTags.ZINC_INGOTS)
            .unlockedBy(AnvilCraftDatagen.hasItem(ModItemTags.ZINC_INGOTS), AnvilCraftDatagen.has(lookup, ModItemTags.ZINC_INGOTS))
            .save(provider);
    }

    public static <T extends Item> void zincIngot(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        RegistrumItemRecipeLoader.standardMetalIngotWithOreRecipes(
            ctx,
            provider,
            ModBlocks.ZINC_BLOCK,
            ModItemTags.STORAGE_BLOCKS_ZINC,
            ModItemTags.ZINC_NUGGETS,
            ModItemTags.RAW_ZINC,
            ModItemTags.ZINC_ORES
        );
    }

    public static <T extends Item> void tinNugget(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapelessRecipeBuilder.shapeless(lookup, RecipeCategory.MISC, ctx.get(), 9)
            .requires(ModItemTags.TIN_INGOTS)
            .unlockedBy(AnvilCraftDatagen.hasItem(ModItemTags.TIN_INGOTS), AnvilCraftDatagen.has(lookup, ModItemTags.TIN_INGOTS))
            .save(provider);
    }

    public static <T extends Item> void tinIngot(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        RegistrumItemRecipeLoader.standardMetalIngotWithOreRecipes(
            ctx,
            provider,
            ModBlocks.TIN_BLOCK,
            ModItemTags.STORAGE_BLOCKS_TIN,
            ModItemTags.TIN_NUGGETS,
            ModItemTags.RAW_TIN,
            ModItemTags.TIN_ORES
        );
    }

    public static <T extends Item> void leadNugget(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapelessRecipeBuilder.shapeless(lookup, RecipeCategory.MISC, ctx.get(), 9)
            .requires(ModItemTags.LEAD_INGOTS)
            .unlockedBy(AnvilCraftDatagen.hasItem(ModItemTags.LEAD_INGOTS), AnvilCraftDatagen.has(lookup, ModItemTags.LEAD_INGOTS))
            .save(provider);
    }

    public static <T extends Item> void leadIngot(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        RegistrumItemRecipeLoader.standardMetalIngotWithOreRecipes(
            ctx,
            provider,
            ModBlocks.LEAD_BLOCK,
            ModItemTags.STORAGE_BLOCKS_LEAD,
            ModItemTags.LEAD_NUGGETS,
            ModItemTags.RAW_LEAD,
            ModItemTags.LEAD_ORES
        );
    }

    public static <T extends Item> void silverNugget(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapelessRecipeBuilder.shapeless(lookup, RecipeCategory.MISC, ctx.get(), 9)
            .requires(ModItemTags.SILVER_INGOTS)
            .unlockedBy(AnvilCraftDatagen.hasItem(ModItemTags.SILVER_INGOTS), AnvilCraftDatagen.has(lookup, ModItemTags.SILVER_INGOTS))
            .save(provider);
    }

    public static <T extends Item> void silverIngot(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        RegistrumItemRecipeLoader.standardMetalIngotWithOreRecipes(
            ctx,
            provider,
            ModBlocks.SILVER_BLOCK,
            ModItemTags.STORAGE_BLOCKS_SILVER,
            ModItemTags.SILVER_NUGGETS,
            ModItemTags.RAW_SILVER,
            ModItemTags.SILVER_ORES
        );
    }

    public static <T extends Item> void uraniumNugget(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapelessRecipeBuilder.shapeless(lookup, RecipeCategory.MISC, ctx.get(), 9)
            .requires(ModItemTags.URANIUM_INGOTS)
            .unlockedBy(AnvilCraftDatagen.hasItem(ModItemTags.URANIUM_INGOTS), AnvilCraftDatagen.has(lookup, ModItemTags.URANIUM_INGOTS))
            .save(provider);
    }

    public static <T extends Item> void uraniumIngot(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        RegistrumItemRecipeLoader.standardMetalIngotWithOreRecipes(
            ctx,
            provider,
            ModBlocks.URANIUM_BLOCK,
            ModItemTags.STORAGE_BLOCKS_URANIUM,
            ModItemTags.URANIUM_NUGGETS,
            ModItemTags.RAW_URANIUM,
            ModItemTags.URANIUM_ORES
        );
    }

    public static <T extends Item> void plutoniumNugget(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapelessRecipeBuilder.shapeless(lookup, RecipeCategory.MISC, ctx.get(), 9)
            .requires(ModItemTags.PLUTONIUM_INGOTS)
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModItemTags.PLUTONIUM_INGOTS),
                AnvilCraftDatagen.has(lookup, ModItemTags.PLUTONIUM_INGOTS)
            )
            .save(provider, AnvilCraft.recipe(BuiltInRegistries.ITEM.getKey(ctx.get()).getPath() + "_from_ingot"));
    }

    public static <T extends Item> void plutoniumIngot(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapelessRecipeBuilder.shapeless(lookup, RecipeCategory.MISC, ctx.get(), 9)
            .requires(ModItemTags.STORAGE_BLOCKS_PLUTONIUM)
            .group(ctx.getId().toString())
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModBlocks.PLUTONIUM_BLOCK.asItem()),
                AnvilCraftDatagen.has(lookup, ModItemTags.STORAGE_BLOCKS_PLUTONIUM)
            )
            .save(provider, AnvilCraft.recipe(BuiltInRegistries.ITEM.getKey(ctx.get()).getPath() + "_from_block"));
        ShapedRecipeBuilder.shaped(lookup, RecipeCategory.MISC, ctx.get())
            .pattern("AAA")
            .pattern("AAA")
            .pattern("AAA")
            .define('A', ModItemTags.PLUTONIUM_NUGGETS)
            .group(ctx.getId().toString())
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModItemTags.PLUTONIUM_NUGGETS),
                AnvilCraftDatagen.has(lookup, ModItemTags.PLUTONIUM_NUGGETS)
            )
            .save(provider, AnvilCraft.recipe(BuiltInRegistries.ITEM.getKey(ctx.get()).getPath() + "_from_nuggets"));
    }

    public static <T extends Item> void bronzeIngot(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapelessRecipeBuilder.shapeless(lookup, RecipeCategory.MISC, ctx.get(), 9)
            .requires(ModItemTags.STORAGE_BLOCKS_BRONZE)
            .group(ctx.getId().toString())
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModBlocks.BRONZE_BLOCK.asItem()),
                AnvilCraftDatagen.has(lookup, ModItemTags.STORAGE_BLOCKS_BRONZE)
            )
            .save(provider, AnvilCraft.recipe(BuiltInRegistries.ITEM.getKey(ctx.get()).getPath() + "_from_block"));
        ShapedRecipeBuilder.shaped(lookup, RecipeCategory.MISC, ctx.get())
            .pattern("AAA")
            .pattern("AAA")
            .pattern("AAA")
            .define('A', ModItemTags.BRONZE_NUGGETS)
            .group(ctx.getId().toString())
            .unlockedBy(AnvilCraftDatagen.hasItem(ModItemTags.BRONZE_NUGGETS), AnvilCraftDatagen.has(lookup, ModItemTags.BRONZE_NUGGETS))
            .save(provider);
    }

    public static <T extends Item> void bronzeNugget(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapelessRecipeBuilder.shapeless(lookup, RecipeCategory.MISC, ctx.get(), 9)
            .requires(ModItemTags.BRONZE_INGOTS)
            .unlockedBy(AnvilCraftDatagen.hasItem(ModItemTags.BRONZE_INGOTS), AnvilCraftDatagen.has(lookup, ModItemTags.BRONZE_INGOTS))
            .save(provider);
    }

    public static <T extends Item> void brassIngot(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapelessRecipeBuilder.shapeless(lookup, RecipeCategory.MISC, ctx.get(), 9)
            .requires(ModItemTags.STORAGE_BLOCKS_BRASS)
            .group(ctx.getId().toString())
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModBlocks.BRASS_BLOCK.asItem()),
                AnvilCraftDatagen.has(lookup, ModItemTags.STORAGE_BLOCKS_BRASS)
            )
            .save(provider, AnvilCraft.recipe(BuiltInRegistries.ITEM.getKey(ctx.get()).getPath() + "_from_block"));
        ShapedRecipeBuilder.shaped(lookup, RecipeCategory.MISC, ctx.get())
            .pattern("AAA")
            .pattern("AAA")
            .pattern("AAA")
            .define('A', ModItemTags.BRASS_NUGGETS)
            .group(ctx.getId().toString())
            .unlockedBy(AnvilCraftDatagen.hasItem(ModItemTags.BRASS_NUGGETS), AnvilCraftDatagen.has(lookup, ModItemTags.BRASS_NUGGETS))
            .save(provider);
    }

    public static <T extends Item> void brassNugget(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapelessRecipeBuilder.shapeless(lookup, RecipeCategory.MISC, ctx.get(), 9)
            .requires(ModItemTags.BRASS_INGOTS)
            .unlockedBy(AnvilCraftDatagen.hasItem(ModItemTags.BRASS_INGOTS), AnvilCraftDatagen.has(lookup, ModItemTags.BRASS_INGOTS))
            .save(provider);
    }

    public static <T extends Item> void levitationPowder(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapelessRecipeBuilder.shapeless(lookup, RecipeCategory.MISC, ctx.get(), 9)
            .requires(ModBlocks.LEVITATION_POWDER_BLOCK)
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModBlocks.LEVITATION_POWDER_BLOCK),
                AnvilCraftDatagen.has(lookup, ModBlocks.LEVITATION_POWDER_BLOCK)
            )
            .save(provider, ctx.getId().withSuffix("_from_block").toString());
    }

    public static <T extends Item> void rawZinc(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapelessRecipeBuilder.shapeless(lookup, RecipeCategory.MISC, ctx.get(), 9)
            .requires(ModItemTags.STORAGE_BLOCKS_RAW_ZINC)
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModBlocks.RAW_ZINC_BLOCK),
                AnvilCraftDatagen.has(lookup, ModItemTags.STORAGE_BLOCKS_RAW_ZINC)
            )
            .save(provider);
    }

    public static <T extends Item> void rawTin(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapelessRecipeBuilder.shapeless(lookup, RecipeCategory.MISC, ctx.get(), 9)
            .requires(ModItemTags.STORAGE_BLOCKS_RAW_TIN)
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModBlocks.RAW_TIN_BLOCK),
                AnvilCraftDatagen.has(lookup, ModItemTags.STORAGE_BLOCKS_RAW_TIN)
            )
            .save(provider);
    }

    public static <T extends Item> void rawTitanium(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapelessRecipeBuilder.shapeless(lookup, RecipeCategory.MISC, ctx.get(), 9)
            .requires(ModItemTags.STORAGE_BLOCKS_RAW_TITANIUM)
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModBlocks.RAW_TITANIUM_BLOCK),
                AnvilCraftDatagen.has(lookup, ModItemTags.STORAGE_BLOCKS_RAW_TITANIUM)
            )
            .save(provider);
    }

    public static <T extends Item> void rawTungsten(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapelessRecipeBuilder.shapeless(lookup, RecipeCategory.MISC, ctx.get(), 9)
            .requires(ModItemTags.STORAGE_BLOCKS_RAW_TUNGSTEN)
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModBlocks.RAW_TUNGSTEN_BLOCK),
                AnvilCraftDatagen.has(lookup, ModItemTags.STORAGE_BLOCKS_RAW_TUNGSTEN)
            )
            .save(provider);
    }

    public static <T extends Item> void rawLead(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapelessRecipeBuilder.shapeless(lookup, RecipeCategory.MISC, ctx.get(), 9)
            .requires(ModItemTags.STORAGE_BLOCKS_RAW_LEAD)
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModBlocks.RAW_LEAD_BLOCK),
                AnvilCraftDatagen.has(lookup, ModItemTags.STORAGE_BLOCKS_RAW_LEAD)
            )
            .save(provider);
    }

    public static <T extends Item> void rawSilver(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapelessRecipeBuilder.shapeless(lookup, RecipeCategory.MISC, ctx.get(), 9)
            .requires(ModItemTags.STORAGE_BLOCKS_RAW_SILVER)
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModBlocks.RAW_SILVER_BLOCK),
                AnvilCraftDatagen.has(lookup, ModItemTags.STORAGE_BLOCKS_RAW_SILVER)
            )
            .save(provider);
    }

    public static <T extends Item> void rawUranium(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapelessRecipeBuilder.shapeless(lookup, RecipeCategory.MISC, ctx.get(), 9)
            .requires(ModItemTags.STORAGE_BLOCKS_RAW_URANIUM)
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModBlocks.RAW_URANIUM_BLOCK),
                AnvilCraftDatagen.has(lookup, ModItemTags.STORAGE_BLOCKS_RAW_URANIUM)
            )
            .save(provider);
    }

    public static <T extends Item> void voidMatter(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapelessRecipeBuilder.shapeless(lookup, RecipeCategory.MISC, ctx.get(), 9)
            .requires(ModItemTags.STORAGE_BLOCKS_VOID_MATTER)
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModBlocks.VOID_MATTER_BLOCK),
                AnvilCraftDatagen.has(lookup, ModItemTags.STORAGE_BLOCKS_VOID_MATTER)
            )
            .save(provider);
    }

    public static <T extends Item> void excitedStateVoidMatter(
        DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider
    ) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapelessRecipeBuilder.shapeless(lookup, RecipeCategory.MISC, ctx.get(), 9)
            .requires(ModBlocks.EXCITED_STATE_VOID_MATTER_BLOCK)
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModBlocks.EXCITED_STATE_VOID_MATTER_BLOCK),
                AnvilCraftDatagen.has(lookup, ModBlocks.EXCITED_STATE_VOID_MATTER_BLOCK)
            )
            .save(provider);
    }

    public static <T extends Item> void matterDecompressorComponent(
        DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider
    ) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapedRecipeBuilder.shaped(lookup, RecipeCategory.MISC, ctx.get(), 10)
            .pattern("ABA")
            .pattern("BCB")
            .pattern("ABA")
            .define('A', ModItemTags.TRANSCENDIUM_INGOTS)
            .define('B', ModBlocks.LASER_RECEIVER)
            .define('C', ModBlocks.SINGULARITY_CRYSTAL)
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModItems.TRANSCENDIUM_INGOT),
                AnvilCraftDatagen.has(lookup, ModItemTags.TRANSCENDIUM_INGOTS)
            )
            .save(provider);
    }

    public static <T extends Item> void wormholeStabilizerComponent(
        DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider
    ) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapedRecipeBuilder.shaped(lookup, RecipeCategory.MISC, ctx.get(), 4)
            .pattern("ABA")
            .pattern("B B")
            .pattern("ABA")
            .define('A', ModItemTags.TRANSCENDIUM_INGOTS)
            .define('B', ModBlocks.NEGATIVE_MATTER_BLOCK)
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModItems.TRANSCENDIUM_INGOT),
                AnvilCraftDatagen.has(lookup, ModItemTags.TRANSCENDIUM_INGOTS)
            )
            .save(provider);
    }

    public static <T extends Item> void earthCoreShard(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapelessRecipeBuilder.shapeless(lookup, RecipeCategory.MISC, ctx.get(), 9)
            .requires(ModItemTags.STORAGE_BLOCKS_EARTH_CORE_SHARD)
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModBlocks.EARTH_CORE_SHARD_BLOCK),
                AnvilCraftDatagen.has(lookup, ModItemTags.STORAGE_BLOCKS_EARTH_CORE_SHARD)
            )
            .save(provider);
    }

    public static <T extends Item> void multiphaseMatter(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapelessRecipeBuilder.shapeless(lookup, RecipeCategory.MISC, ctx.get(), 9)
            .requires(ModItemTags.STORAGE_BLOCKS_MULTIPHASE_MATTER)
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModBlocks.MULTIPHASE_MATTER_BLOCK.asItem()),
                AnvilCraftDatagen.has(lookup, ModItemTags.STORAGE_BLOCKS_MULTIPHASE_MATTER)
            )
            .save(provider, AnvilCraft.recipe(BuiltInRegistries.ITEM.getKey(ctx.get()).getPath() + "_from_block"));
    }

    public static <T extends Item> void heavyHalberdCore(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapedRecipeBuilder.shaped(lookup, RecipeCategory.MISC, ctx.get())
            .pattern("HHH")
            .pattern("HMH")
            .pattern("HHH")
            .define('H', ModBlocks.HEAVY_IRON_BLOCK)
            .define('M', ModItems.MULTIPHASE_MATTER)
            .unlockedBy("has_heavy_iron_block", AnvilCraftDatagen.has(lookup, ModBlocks.HEAVY_IRON_BLOCK))
            .unlockedBy(AnvilCraftDatagen.hasItem(ModItems.MULTIPHASE_MATTER), AnvilCraftDatagen.has(lookup, ModItems.MULTIPHASE_MATTER))
            .save(provider);
    }

    public static <T extends Item> void resonatorCore(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapedRecipeBuilder.shaped(lookup, RecipeCategory.MISC, ctx.get())
            .pattern("AEA")
            .pattern("EME")
            .pattern("AEA")
            .define('A', Tags.Items.GEMS_AMETHYST)
            .define('E', Items.ECHO_SHARD)
            .define('M', ModItems.MULTIPHASE_MATTER)
            .unlockedBy(AnvilCraftDatagen.hasItem(Items.AMETHYST_SHARD), AnvilCraftDatagen.has(lookup, Tags.Items.GEMS_AMETHYST))
            .unlockedBy(AnvilCraftDatagen.hasItem(Items.ECHO_SHARD), AnvilCraftDatagen.has(lookup, Items.ECHO_SHARD))
            .unlockedBy(AnvilCraftDatagen.hasItem(ModItems.MULTIPHASE_MATTER), AnvilCraftDatagen.has(lookup, ModItems.MULTIPHASE_MATTER))
            .save(provider);
    }

    public static <T extends Item> void multiphaseTranscendium(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapedRecipeBuilder.shaped(lookup, RecipeCategory.MISC, ctx.get())
            .pattern("NNN")
            .pattern("NMN")
            .pattern("NNN")
            .define('M', ModItems.MULTIPHASE_MATTER)
            .define('N', ModItemTags.TRANSCENDIUM_NUGGETS)
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModItems.MULTIPHASE_MATTER),
                AnvilCraftDatagen.has(lookup, ModItems.MULTIPHASE_MATTER)
            )
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModItems.TRANSCENDIUM_NUGGET),
                AnvilCraftDatagen.has(lookup, ModItemTags.TRANSCENDIUM_NUGGETS)
            )
            .save(provider);
    }

    public static <T extends Item> void negativeMatter(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapelessRecipeBuilder.shapeless(lookup, RecipeCategory.MISC, ctx.get(), 9)
            .requires(ModBlocks.NEGATIVE_MATTER_BLOCK)
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModBlocks.NEGATIVE_MATTER_BLOCK.asItem()),
                AnvilCraftDatagen.has(lookup, ModBlocks.NEGATIVE_MATTER_BLOCK)
            )
            .save(provider, AnvilCraft.recipe(BuiltInRegistries.ITEM.getKey(ctx.get()).getPath() + "_from_block"));
        ShapedRecipeBuilder.shaped(lookup, RecipeCategory.MISC, ctx.get())
            .pattern("AAA")
            .pattern("AAA")
            .pattern("AAA")
            .define('A', ModItems.NEGATIVE_MATTER_NUGGET)
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModItems.NEGATIVE_MATTER_NUGGET),
                AnvilCraftDatagen.has(lookup, ModItems.NEGATIVE_MATTER_NUGGET)
            )
            .save(provider);
    }

    public static <T extends Item> void negativeMatterNugget(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapelessRecipeBuilder.shapeless(lookup, RecipeCategory.MISC, ctx.get(), 9)
            .requires(ModItems.NEGATIVE_MATTER)
            .unlockedBy(AnvilCraftDatagen.hasItem(ModItems.NEGATIVE_MATTER), AnvilCraftDatagen.has(lookup, ModItems.NEGATIVE_MATTER))
            .save(provider, AnvilCraft.recipe(BuiltInRegistries.ITEM.getKey(ctx.get()).getPath() + "_from_ingot"));
    }

    public static <T extends Item> void stableNeutroniumIngot(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapelessRecipeBuilder.shapeless(lookup, RecipeCategory.MISC, ctx.get(), 1)
            .requires(ModItems.NEUTRONIUM_INGOT)
            .requires(ModItems.LEVITATION_POWDER)
            .unlockedBy(AnvilCraftDatagen.hasItem(ModItems.NEUTRONIUM_INGOT), AnvilCraftDatagen.has(lookup, ModItems.NEUTRONIUM_INGOT))
            .save(provider);
    }

    public static <T extends Item> void chargedNeutroniumIngot(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapedRecipeBuilder.shaped(lookup, RecipeCategory.MISC, ctx.get())
            .pattern("SSS")
            .pattern("SNS")
            .pattern("SSS")
            .define('S', ModItems.SUPER_CAPACITOR)
            .define('N', ModItemTags.UNCHARGED_NEUTRONIUM_INGOTS)
            .unlockedBy(AnvilCraftDatagen.hasItem(ModItems.SUPER_CAPACITOR), AnvilCraftDatagen.has(lookup, ModItems.SUPER_CAPACITOR))
            .save(NeutroniumChargingRecipe.output(provider));
    }

    public static <T extends Item> void cocoaLiquor(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapelessRecipeBuilder.shapeless(lookup, RecipeCategory.FOOD, ctx.get(), 2)
            .requires(ModItems.COCOA_POWDER)
            .requires(ModItems.COCOA_POWDER)
            .requires(ModItems.COCOA_BUTTER)
            .unlockedBy(AnvilCraftDatagen.hasItem(ModItems.COCOA_POWDER), AnvilCraftDatagen.has(lookup, ModItems.COCOA_POWDER))
            .unlockedBy(AnvilCraftDatagen.hasItem(ModItems.COCOA_BUTTER), AnvilCraftDatagen.has(lookup, ModItems.COCOA_BUTTER))
            .save(provider);
    }

    public static <T extends Item> void chocolate(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapedRecipeBuilder.shaped(lookup, RecipeCategory.FOOD, ctx.get(), 4)
            .pattern("ABA")
            .pattern("CDC")
            .pattern("ABA")
            .define('A', ModItems.COCOA_LIQUOR)
            .define('B', ModItems.COCOA_BUTTER)
            .define('C', ModItemTags.CREAM)
            .define('D', Items.SUGAR)
            .unlockedBy(AnvilCraftDatagen.hasItem(ModItems.COCOA_LIQUOR), AnvilCraftDatagen.has(lookup, ModItems.COCOA_LIQUOR))
            .unlockedBy(AnvilCraftDatagen.hasItem(ModItems.COCOA_BUTTER), AnvilCraftDatagen.has(lookup, ModItems.COCOA_BUTTER))
            .unlockedBy(AnvilCraftDatagen.hasItem(ModItems.CREAM), AnvilCraftDatagen.has(lookup, ModItemTags.CREAM))
            .unlockedBy(AnvilCraftDatagen.hasItem(Items.SUGAR), AnvilCraftDatagen.has(lookup, Items.SUGAR))
            .save(provider);
        ShapelessRecipeBuilder.shapeless(lookup, RecipeCategory.FOOD, ctx.get(), 9)
            .requires(ModBlocks.CHOCOLATE_BLOCK)
            .unlockedBy(AnvilCraftDatagen.hasItem(ModBlocks.CHOCOLATE_BLOCK), AnvilCraftDatagen.has(lookup, ModBlocks.CHOCOLATE_BLOCK))
            .save(provider, AnvilCraft.recipe("chocolate_from_block"));
    }

    public static <T extends Item> void chocolateBlack(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapedRecipeBuilder.shaped(lookup, RecipeCategory.FOOD, ctx.get(), 4)
            .pattern("AAA")
            .pattern("BCB")
            .pattern("AAA")
            .define('A', ModItems.COCOA_LIQUOR)
            .define('B', ModItems.COCOA_BUTTER)
            .define('C', Items.SUGAR)
            .unlockedBy(AnvilCraftDatagen.hasItem(ModItems.COCOA_LIQUOR), AnvilCraftDatagen.has(lookup, ModItems.COCOA_LIQUOR))
            .unlockedBy(AnvilCraftDatagen.hasItem(ModItems.CREAM), AnvilCraftDatagen.has(lookup, ModItems.CREAM))
            .unlockedBy(AnvilCraftDatagen.hasItem(Items.SUGAR), AnvilCraftDatagen.has(lookup, Items.SUGAR))
            .save(provider);
        ShapelessRecipeBuilder.shapeless(lookup, RecipeCategory.FOOD, ctx.get(), 9)
            .requires(ModBlocks.BLACK_CHOCOLATE_BLOCK)
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModBlocks.BLACK_CHOCOLATE_BLOCK),
                AnvilCraftDatagen.has(lookup, ModBlocks.BLACK_CHOCOLATE_BLOCK)
            )
            .save(provider, AnvilCraft.recipe("black_chocolate_from_block"));
    }

    public static <T extends Item> void chocolateWhite(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapedRecipeBuilder.shaped(lookup, RecipeCategory.FOOD, ctx.get(), 4)
            .pattern("AAA")
            .pattern("BCB")
            .pattern("AAA")
            .define('A', ModItems.COCOA_BUTTER)
            .define('B', ModItemTags.CREAM)
            .define('C', Items.SUGAR)
            .unlockedBy(AnvilCraftDatagen.hasItem(ModItems.COCOA_BUTTER), AnvilCraftDatagen.has(lookup, ModItems.COCOA_BUTTER))
            .unlockedBy(AnvilCraftDatagen.hasItem(ModItems.CREAM), AnvilCraftDatagen.has(lookup, ModItemTags.CREAM))
            .unlockedBy(AnvilCraftDatagen.hasItem(Items.SUGAR), AnvilCraftDatagen.has(lookup, Items.SUGAR))
            .save(provider);
        ShapelessRecipeBuilder.shapeless(lookup, RecipeCategory.FOOD, ctx.get(), 9)
            .requires(ModBlocks.WHITE_CHOCOLATE_BLOCK)
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModBlocks.WHITE_CHOCOLATE_BLOCK),
                AnvilCraftDatagen.has(lookup, ModBlocks.WHITE_CHOCOLATE_BLOCK)
            )
            .save(provider, AnvilCraft.recipe("white_chocolate_from_block"));
    }

    public static <T extends Item> void creamyBreadRoll(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapelessRecipeBuilder.shapeless(lookup, RecipeCategory.FOOD, ctx.get())
            .requires(Tags.Items.FOODS_BREAD)
            .requires(Items.SUGAR)
            .requires(ModItemTags.CREAM)
            .unlockedBy(AnvilCraftDatagen.hasItem(ModItems.CREAM), AnvilCraftDatagen.has(lookup, ModItemTags.CREAM))
            .save(provider);
    }

    @SuppressWarnings("unused")
    public static <T extends Item> void recipe(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
    }

    public static <T extends Item> NonNullBiConsumer<DataGenContext<Item, T>, RegistrumRecipeProvider> axe(
        ItemLike ingredient
    ) {
        return RegistrumItemRecipeLoader.axe(ingredient, (ctx, _) -> new ItemStackTemplate(ctx.get()));
    }

    public static <T extends Item> NonNullBiConsumer<DataGenContext<Item, T>, RegistrumRecipeProvider> axe(
        ItemLike ingredient,
        NonNullBiFunction<DataGenContext<Item, T>, RegistrumRecipeProvider, ItemStackTemplate> result
    ) {
        return RegistrumItemRecipeLoader.tool("AA", "AB", " B", ingredient, result);
    }

    public static <T extends Item> NonNullBiConsumer<DataGenContext<Item, T>, RegistrumRecipeProvider> hoe(
        ItemLike ingredient
    ) {
        return RegistrumItemRecipeLoader.hoe(ingredient, (ctx, _) -> new ItemStackTemplate(ctx.get()));
    }

    public static <T extends Item> NonNullBiConsumer<DataGenContext<Item, T>, RegistrumRecipeProvider> hoe(
        ItemLike ingredient,
        NonNullBiFunction<DataGenContext<Item, T>, RegistrumRecipeProvider, ItemStackTemplate> result
    ) {
        return RegistrumItemRecipeLoader.tool("AA", " B", " B", ingredient, result);
    }

    public static <T extends Item> NonNullBiConsumer<DataGenContext<Item, T>, RegistrumRecipeProvider> sword(
        ItemLike ingredient
    ) {
        return RegistrumItemRecipeLoader.sword(ingredient, (ctx, _) -> new ItemStackTemplate(ctx.get()));
    }

    public static <T extends Item> NonNullBiConsumer<DataGenContext<Item, T>, RegistrumRecipeProvider> sword(
        ItemLike ingredient,
        NonNullBiFunction<DataGenContext<Item, T>, RegistrumRecipeProvider, ItemStackTemplate> result
    ) {
        return RegistrumItemRecipeLoader.tool("A", "A", "B", ingredient, result);
    }

    public static <T extends Item> NonNullBiConsumer<DataGenContext<Item, T>, RegistrumRecipeProvider> shovel(
        ItemLike ingredient
    ) {
        return RegistrumItemRecipeLoader.shovel(ingredient, (ctx, _) -> new ItemStackTemplate(ctx.get()));
    }

    public static <T extends Item> NonNullBiConsumer<DataGenContext<Item, T>, RegistrumRecipeProvider> shovel(
        ItemLike ingredient,
        NonNullBiFunction<DataGenContext<Item, T>, RegistrumRecipeProvider, ItemStackTemplate> result
    ) {
        return RegistrumItemRecipeLoader.tool("A", "B", "B", ingredient, result);
    }

    public static <T extends Item> NonNullBiConsumer<DataGenContext<Item, T>, RegistrumRecipeProvider> pickaxe(
        ItemLike ingredient
    ) {
        return RegistrumItemRecipeLoader.pickaxe(ingredient, (ctx, _) -> new ItemStackTemplate(ctx.get()));
    }

    public static <T extends Item> NonNullBiConsumer<DataGenContext<Item, T>, RegistrumRecipeProvider> pickaxe(
        ItemLike ingredient,
        NonNullBiFunction<DataGenContext<Item, T>, RegistrumRecipeProvider, ItemStackTemplate> result
    ) {
        return RegistrumItemRecipeLoader.tool("AAA", " B ", " B ", ingredient, result);
    }

    public static <T extends Item> void dysonSphereComponent(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapedRecipeBuilder.shaped(lookup, RecipeCategory.MISC, ctx.get(), 6)
            .pattern("ABA")
            .pattern("BCB")
            .pattern("ABA")
            .define('A', ModItemTags.TRANSCENDIUM_INGOTS)
            .define('B', ModItems.EMBER_METAL_INGOT)
            .define('C', ModBlocks.INFINITE_COLLECTOR)
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModItems.EMBER_METAL_INGOT),
                AnvilCraftDatagen.has(lookup, ModItems.EMBER_METAL_INGOT)
            )
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModItems.TRANSCENDIUM_INGOT),
                AnvilCraftDatagen.has(lookup, ModItemTags.TRANSCENDIUM_INGOTS)
            )
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModBlocks.INFINITE_COLLECTOR.asItem()),
                AnvilCraftDatagen.has(lookup, ModBlocks.INFINITE_COLLECTOR)
            )
            .save(provider);
    }

    public static <T extends Item> void penroseSphereComponent(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        // 超限合金锭 定日镜 超限合金锭 / 定日镜 棱镜 定日镜 / 超限合金锭 定日镜 超限合金锭 → 4个
        ShapedRecipeBuilder.shaped(lookup, RecipeCategory.MISC, ctx.get(), 4)
            .pattern("ABA")
            .pattern("BCB")
            .pattern("ABA")
            .define('A', ModItemTags.TRANSCENDIUM_INGOTS)
            .define('B', ModBlocks.HELIOSTATS)
            .define('C', ModBlocks.RUBY_PRISM)
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModItems.TRANSCENDIUM_INGOT),
                AnvilCraftDatagen.has(lookup, ModItemTags.TRANSCENDIUM_INGOTS)
            )
            .save(provider);
    }

    public static <T extends Item> NonNullBiConsumer<DataGenContext<Item, T>, RegistrumRecipeProvider> tool(
        String pattern1,
        String pattern2,
        String pattern3,
        ItemLike ingredient,
        NonNullBiFunction<DataGenContext<Item, T>, RegistrumRecipeProvider, ItemStackTemplate> result
    ) {
        return (ctx, provider) -> {
            HolderGetter<Item> lookup = provider.getItems();
            var recipe = ShapedRecipeBuilder.shaped(lookup, RecipeCategory.TOOLS, result.apply(ctx, provider))
                .pattern(pattern1)
                .pattern(pattern2)
                .pattern(pattern3)
                .define('B', Tags.Items.RODS_WOODEN);
            if (ingredient.asItem() == Items.AMETHYST_SHARD) {
                recipe.define('A', Tags.Items.GEMS_AMETHYST)
                    .unlockedBy(AnvilCraftDatagen.hasItem(ingredient), AnvilCraftDatagen.has(lookup, Tags.Items.GEMS_AMETHYST));
            } else {
                recipe.define('A', ingredient)
                    .unlockedBy(AnvilCraftDatagen.hasItem(ingredient), AnvilCraftDatagen.has(lookup, ingredient));
            }
            recipe.save(provider);
        };
    }

    public static <T extends Item> void stellarRingComponent(
        DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider
    ) {
        HolderGetter<Item> lookup = provider.getItems();
        // 超限合金锭 加速环 超限合金锭 / 加速环 偏转环 加速环 / 超限合金锭 加速环 超限合金锭 → 4个
        ShapedRecipeBuilder.shaped(lookup, RecipeCategory.MISC, ctx.get(), 4)
            .pattern("ABA")
            .pattern("BCB")
            .pattern("ABA")
            .define('A', ModItemTags.TRANSCENDIUM_INGOTS)
            .define('B', ModBlocks.ACCELERATION_RING)
            .define('C', ModBlocks.DEFLECTION_RING)
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModItems.TRANSCENDIUM_INGOT),
                AnvilCraftDatagen.has(lookup, ModItemTags.TRANSCENDIUM_INGOTS)
            )
            .save(provider);
    }

    public static <T extends Item> void magnetarCoilComponent(
        DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider
    ) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapedRecipeBuilder.shaped(lookup, RecipeCategory.MISC, ctx.get(), 6)
            .pattern("ABA")
            .pattern("BCB")
            .pattern("ABA")
            .define('A', ModItemTags.TRANSCENDIUM_INGOTS)
            .define('B', Tags.BlockItems.STORAGE_BLOCKS_COPPER.item())
            .define('C', ModBlocks.INFINITE_COLLECTOR)
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModItems.TRANSCENDIUM_INGOT),
                AnvilCraftDatagen.has(lookup, ModItemTags.TRANSCENDIUM_INGOTS)
            )
            .save(provider);
    }

    public static <T extends Item> void stellarEvolutionAcceleratorComponent(
        DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider
    ) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapedRecipeBuilder.shaped(lookup, RecipeCategory.MISC, ctx.get(), 4)
            .pattern("ABA")
            .pattern("BCB")
            .pattern("ABA")
            .define('A', ModItemTags.TRANSCENDIUM_INGOTS)
            .define('B', ModBlocks.CURSED_GOLD_BLOCK)
            .define('C', ModBlocks.CORRUPTED_BEACON)
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModItems.TRANSCENDIUM_INGOT),
                AnvilCraftDatagen.has(lookup, ModItemTags.TRANSCENDIUM_INGOTS)
            )
            .save(provider);
    }

    // ==== Pipe Recipe ====

    public static <T extends Item> void pipe(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapedRecipeBuilder.shaped(lookup, RecipeCategory.MISC, ctx.get(), 16)
            .pattern(" B ")
            .pattern("B B")
            .pattern(" B ")
            .define('B', ModItemTags.BRASS_PLATES)
            .group(ctx.getId().toString())
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModBlocks.BRASS_PRESSURE_PLATE),
                AnvilCraftDatagen.has(lookup, ModItemTags.BRASS_PLATES)
            )
            .save(provider);
    }

    public static <T extends Item> void civilizationCatalyst(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapedRecipeBuilder.shaped(lookup, RecipeCategory.MISC, ctx.get(), 4)
            .pattern("MEM")
            .pattern("MBM")
            .pattern("MEM")
            .define('M', ModBlocks.MONOLITH)
            .define('E', ModItems.LEGACY_ESSENCE)
            .define('B', ModBlocks.CORRUPTED_BEACON)
            .unlockedBy(AnvilCraftDatagen.hasItem(ModBlocks.MONOLITH), AnvilCraftDatagen.has(lookup, ModBlocks.MONOLITH))
            .unlockedBy(AnvilCraftDatagen.hasItem(ModItems.LEGACY_ESSENCE), AnvilCraftDatagen.has(lookup, ModItems.LEGACY_ESSENCE))
            .unlockedBy(AnvilCraftDatagen.hasItem(ModBlocks.CORRUPTED_BEACON), AnvilCraftDatagen.has(lookup, ModBlocks.CORRUPTED_BEACON))
            .save(provider);
    }

    public static <T extends Item> void checkValve(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        HolderGetter<Item> lookup = provider.getItems();
        ShapelessRecipeBuilder.shapeless(lookup, RecipeCategory.MISC, ctx.get())
            .requires(ModItems.PIPE)
            .group(ctx.getId().toString())
            .unlockedBy(AnvilCraftDatagen.hasItem(ModItems.PIPE), AnvilCraftDatagen.has(lookup, ModItems.PIPE))
            .save(provider);
    }

    public static <T extends Item> void bufferArmor(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        ShapedRecipeBuilder.shaped(provider.getItems(), RecipeCategory.COMBAT, ctx.get())
            .pattern("R R")
            .pattern("RIR")
            .pattern("B B")
            .define('R', ModItems.HARDENED_RESIN)
            .define('I', Items.IRON_BOOTS)
            .define('B', ModItemTags.STORAGE_BLOCKS_RESIN)
            .unlockedBy("has_material", AnvilCraftDatagen.has(provider.getItems(), Items.IRON_BOOTS))
            .save(provider);
    }

    public static <T extends Item> void pocketsArmor(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        ShapedRecipeBuilder.shaped(provider.getItems(), RecipeCategory.COMBAT, ctx.get())
            .pattern("S S")
            .pattern("LIL")
            .define('S', Tags.Items.STRINGS)
            .define('L', Tags.Items.LEATHERS)
            .define('I', Items.IRON_LEGGINGS)
            .unlockedBy("has_material", AnvilCraftDatagen.has(provider.getItems(), Items.IRON_LEGGINGS))
            .save(provider);
    }

    public static <T extends Item> void enchantedGoldIngot(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        ShapelessRecipeBuilder.shapeless(provider.getItems(), RecipeCategory.MISC, ctx.get(), 9)
            .requires(ModBlocks.ENCHANTED_GOLD_BLOCK)
            .group(ctx.getId().toString())
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModBlocks.ENCHANTED_GOLD_BLOCK.asItem()),
                AnvilCraftDatagen.has(provider.getItems(), ModBlocks.ENCHANTED_GOLD_BLOCK)
            )
            .save(provider, AnvilCraft.recipe("enchanted_gold_ingot_from_enchanted_gold_block"));
        ShapedRecipeBuilder.shaped(provider.getItems(), RecipeCategory.MISC, ctx.get())
            .pattern("AAA")
            .pattern("AAA")
            .pattern("AAA")
            .define('A', ModItems.ENCHANTED_GOLD_NUGGET)
            .group(ctx.getId().toString())
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModItems.ENCHANTED_GOLD_NUGGET.get()),
                AnvilCraftDatagen.has(provider.getItems(), ModItems.ENCHANTED_GOLD_NUGGET)
            )
            .save(provider, AnvilCraft.recipe("enchanted_gold_ingot_from_enchanted_gold_nugget"));
    }

    public static <T extends Item> void enchantedGoldNugget(DataGenContext<Item, T> ctx, RegistrumRecipeProvider provider) {
        ShapelessRecipeBuilder.shapeless(provider.getItems(), RecipeCategory.MISC, ctx.get(), 9)
            .requires(ModItems.ENCHANTED_GOLD_INGOT)
            .unlockedBy(
                AnvilCraftDatagen.hasItem(ModItems.ENCHANTED_GOLD_INGOT.get()),
                AnvilCraftDatagen.has(provider.getItems(), ModItems.ENCHANTED_GOLD_INGOT)
            )
            .save(provider);
    }
}
