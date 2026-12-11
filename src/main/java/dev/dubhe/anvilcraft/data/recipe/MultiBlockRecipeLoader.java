package dev.dubhe.anvilcraft.data.recipe;

import dev.anvilcraft.lib.v2.registrum.providers.generators.RegistrumRecipeProvider;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.block.decoration.heavyiron.HeavyIronBeamBlock;
import dev.dubhe.anvilcraft.init.block.ModBlockTags;
import dev.dubhe.anvilcraft.init.block.ModBlocks;
import dev.dubhe.anvilcraft.recipe.multiblock.BlockPredicateWithState;
import dev.dubhe.anvilcraft.recipe.multiblock.Multiblock4DRecipe;
import dev.dubhe.anvilcraft.recipe.multiblock.MultiblockRecipe;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.neoforged.neoforge.common.Tags;

public class MultiBlockRecipeLoader {
    public static void init(RegistrumRecipeProvider provider) {
        HolderGetter<Block> blocks = provider.getRegistries().lookup(Registries.BLOCK);

        MultiblockRecipe.builder(ModBlocks.GIANT_ANVIL)
            .layer("ABA", "CDE", "AFA")
            .layer("   ", " D ", "   ")
            .layer("GHG", "IGI", "GHG")
            .symbol(
                'A',
                BlockPredicateWithState.of(ModBlocks.CUT_HEAVY_IRON_SLAB)
                    .hasState(SlabBlock.TYPE, SlabType.BOTTOM)
                    .hasState(SlabBlock.WATERLOGGED, false))
            .symbol(
                'B',
                BlockPredicateWithState.of(ModBlocks.CUT_HEAVY_IRON_STAIRS)
                    .hasState(StairBlock.FACING, Direction.SOUTH)
                    .hasState(StairBlock.HALF, Half.BOTTOM)
                    .hasState(StairBlock.WATERLOGGED, false))
            .symbol(
                'C',
                BlockPredicateWithState.of(ModBlocks.CUT_HEAVY_IRON_STAIRS)
                    .hasState(StairBlock.FACING, Direction.EAST)
                    .hasState(StairBlock.HALF, Half.BOTTOM)
                    .hasState(StairBlock.WATERLOGGED, false))
            .symbol('D', ModBlocks.HEAVY_IRON_COLUMN)
            .symbol(
                'E',
                BlockPredicateWithState.of(ModBlocks.CUT_HEAVY_IRON_STAIRS)
                    .hasState(StairBlock.FACING, Direction.WEST)
                    .hasState(StairBlock.HALF, Half.BOTTOM)
                    .hasState(StairBlock.WATERLOGGED, false))
            .symbol(
                'F',
                BlockPredicateWithState.of(ModBlocks.CUT_HEAVY_IRON_STAIRS)
                    .hasState(StairBlock.FACING, Direction.NORTH)
                    .hasState(StairBlock.HALF, Half.BOTTOM)
                    .hasState(StairBlock.WATERLOGGED, false))
            .symbol('G', ModBlocks.POLISHED_HEAVY_IRON_BLOCK)
            .symbol(
                'H',
                BlockPredicateWithState.of(ModBlocks.HEAVY_IRON_BEAM)
                    .hasState(HeavyIronBeamBlock.AXIS, Direction.Axis.Z))
            .symbol(
                'I',
                BlockPredicateWithState.of(ModBlocks.HEAVY_IRON_BEAM)
                    .hasState(HeavyIronBeamBlock.AXIS, Direction.Axis.X))
            .save(provider, AnvilCraft.of("multiblock/giant_anvil_1"));

        MultiblockRecipe.builder(ModBlocks.GIANT_ANVIL)
            .layer("AAA", "AAA", "AAA")
            .layer("   ", " B ", "   ")
            .layer("CCC", "CCC", "CCC")
            .symbol('A', ModBlocks.CUT_HEAVY_IRON_BLOCK)
            .symbol('B', ModBlocks.HEAVY_IRON_COLUMN)
            .symbol('C', ModBlocks.POLISHED_HEAVY_IRON_BLOCK)
            .save(provider, AnvilCraft.of("multiblock/giant_anvil_2"));

        MultiblockRecipe.builder(ModBlocks.LARGE_FLUID_TANK)
            .layer("AAA", "AAA", "AAA")
            .layer("ABA", "B B", "ABA")
            .layer("AAA", "AAA", "AAA")
            .symbol('A', ModBlocks.CUT_BRASS_BLOCK)
            .symbol('B', Tags.BlockItems.GLASS_BLOCKS.block())
            .save(provider, AnvilCraft.of("multiblock/large_fluid_tank"));

        MultiblockRecipe.builder(ModBlocks.LARGE_CAULDRON, 1)
            .layer("AAA", "AAA", "AAA")
            .layer("ABA", "B B", "ABA")
            .layer("ABA", "B B", "ABA")
            .symbol('A', ModBlocks.CUT_HEAVY_IRON_BLOCK)
            .symbol('B', ModBlocks.TEMPERING_GLASS)
            .save(provider, AnvilCraft.of("multiblock/large_cauldron"));

        MultiblockRecipe.builder(ModBlocks.MENGER_SPONGE)
            .layer("AAA", "A A", "AAA")
            .layer("A A", " B ", "A A")
            .layer("AAA", "A A", "AAA")
            .symbol('A', Blocks.SPONGE)
            .symbol('B', ModBlockTags.STORAGE_BLOCKS_VOID_MATTER)
            .save(provider);

        MultiblockRecipe.builder(Blocks.DIAMOND_BLOCK)
            .layer("AAA", "AAA", "AAA")
            .layer("AAA", "AAA", "AAA")
            .layer("AAA", "AAA", "AAA")
            .symbol('A', Tags.BlockItems.STORAGE_BLOCKS_COAL.block())
            .save(provider);

        MultiblockRecipe.builder(ModBlocks.LARGE_CAKE)
            .layer("AAA", "AAA", "AAA")
            .layer(" B ", "BBB", " B ")
            .layer("   ", " C ", "   ")
            .symbol('A', ModBlocks.CAKE_BLOCK)
            .symbol('B', ModBlocks.BERRY_CAKE_BLOCK)
            .symbol('C', ModBlocks.CHOCOLATE_CAKE_BLOCK)
            .save(provider);

        MultiblockRecipe.builder(ModBlocks.MENGER_SPONGE)
            .layer(
                "AAAAAAAAA",
                "A AA AA A",
                "AAAAAAAAA",
                "AAA   AAA",
                "A A   A A",
                "AAA   AAA",
                "AAAAAAAAA",
                "A AA AA A",
                "AAAAAAAAA")
            .layer(
                "A AA AA A",
                "         ",
                "A AA AA A",
                "A A   A A",
                "         ",
                "A A   A A",
                "A AA AA A",
                "         ",
                "A AA AA A")
            .layer(
                "AAAAAAAAA",
                "A AA AA A",
                "AAAAAAAAA",
                "AAA   AAA",
                "A A   A A",
                "AAA   AAA",
                "AAAAAAAAA",
                "A AA AA A",
                "AAAAAAAAA")
            .layer(
                "AAA   AAA",
                "A A   A A",
                "AAA   AAA",
                "         ",
                "         ",
                "         ",
                "AAA   AAA",
                "A A   A A",
                "AAA   AAA")
            .layer(
                "A A   A A",
                "         ",
                "A A   A A",
                "         ",
                "         ",
                "         ",
                "A A   A A",
                "         ",
                "A A   A A")
            .layer(
                "AAA   AAA",
                "A A   A A",
                "AAA   AAA",
                "         ",
                "         ",
                "         ",
                "AAA   AAA",
                "A A   A A",
                "AAA   AAA")
            .layer(
                "AAAAAAAAA",
                "A AA AA A",
                "AAAAAAAAA",
                "AAA   AAA",
                "A A   A A",
                "AAA   AAA",
                "AAAAAAAAA",
                "A AA AA A",
                "AAAAAAAAA")
            .layer(
                "A AA AA A",
                "         ",
                "A AA AA A",
                "A A   A A",
                "         ",
                "A A   A A",
                "A AA AA A",
                "         ",
                "A AA AA A")
            .layer(
                "AAAAAAAAA",
                "A AA AA A",
                "AAAAAAAAA",
                "AAA   AAA",
                "A A   A A",
                "AAA   AAA",
                "AAAAAAAAA",
                "A AA AA A",
                "AAAAAAAAA")
            .symbol('A', ModBlocks.MENGER_SPONGE)
            .save(provider, AnvilCraft.of("multiblock/menger_sponge_2"));

        MultiblockRecipe.builder(ModBlocks.DEFLECTION_RING, 1)
            .layer("ABA", "BAB", "ABA")
            .layer("   ", "   ", "   ")
            .layer("ABA", "BAB", "ABA")
            .symbol('A', "anvilcraft:magnetoelectric_core")
            .symbol('B', "anvilcraft:heavy_iron_block")
            .save(provider);

        MultiblockRecipe.builder(ModBlocks.ACCELERATION_RING, 1)
            .layer("ABA", "B B", "ABA")
            .layer("CDC", "D D", "CDC")
            .layer("ABA", "B B", "ABA")
            .symbol('A', ModBlockTags.COPPER_BLOCKS)
            .symbol('B', "anvilcraft:heavy_iron_block")
            .symbol('C', "anvilcraft:magnetoelectric_core")
            .symbol('D', ModBlockTags.STORAGE_BLOCKS_TUNGSTEN)
            .save(provider);

        MultiblockRecipe.builder(ModBlocks.LARGE_CRATE)
            .layer("AAA", "AAA", "AAA")
            .layer("AAA", "ABA", "AAA")
            .layer("AAA", "AAA", "AAA")
            .symbol('A', BlockPredicateWithState.of(Tags.BlockItems.STRIPPED_LOGS.block()))
            .symbol('B', ModBlockTags.STORAGE_BLOCKS_RESIN)
            .save(provider);

        MultiblockRecipe.builder(ModBlocks.LARGE_LASER, 1)
            .layer(" A ", "BCD", " E ")
            .layer("BFD", "BCD", "BGD")
            .layer("AAA", "HCI", "EEE")
            .symbol('A', BlockPredicateWithState.of("anvilcraft:ruby_laser")
                .hasState(blocks, "facing", "south")
            )
            .symbol('B', BlockPredicateWithState.of("anvilcraft:ruby_laser")
                .hasState(blocks, "facing", "east")
            )
            .symbol('C', BlockPredicateWithState.of("anvilcraft:ruby_prism")
                .hasState(blocks, "facing", "down")
            )
            .symbol('D', BlockPredicateWithState.of("anvilcraft:ruby_laser")
                .hasState(blocks, "facing", "west")
            )
            .symbol('E', BlockPredicateWithState.of("anvilcraft:ruby_laser")
                .hasState(blocks, "facing", "north")
            )
            .symbol('F', BlockPredicateWithState.of("anvilcraft:ruby_prism")
                .hasState(blocks, "facing", "south")
            )
            .symbol('G', BlockPredicateWithState.of("anvilcraft:ruby_prism")
                .hasState(blocks, "facing", "north")
            )
            .symbol('H', BlockPredicateWithState.of("anvilcraft:ruby_prism")
                .hasState(blocks, "facing", "east")
            )
            .symbol('I', BlockPredicateWithState.of("anvilcraft:ruby_prism")
                .hasState(blocks, "facing", "west")
            )
            .save(provider);

        MultiblockRecipe.builder(ModBlocks.CELESTIAL_FORGING_ANVIL, 1)
            .layer("AAA", "ABA", "AAA")
            .layer("CCC", "CFC", "CCC")
            .layer("DED", "E E", "DED")
            .symbol('A', ModBlockTags.STORAGE_BLOCKS_TRANSCENDIUM)
            .symbol('B', ModBlocks.SPACETIME_SUPERCOMPUTER)
            .symbol('C', ModBlocks.ENCHANTED_GOLD_BLOCK)
            .symbol('D', ModBlocks.CONFINEMENT_CHAMBER)
            .symbol('E', ModBlocks.NEGATIVE_MATTER_BLOCK)
            .symbol('F', ModBlocks.MASS_ENERGY_INVERTER)
            .save(provider);
        Multiblock4DRecipe.builder("anvilcraft:hypercube", 1)
            .layer("AAA", "AAA", "AAA")
            .layer("AAA", "AAA", "AAA")
            .layer("AAA", "AAA", "AAA")
            .symbol('A', "anvilcraft:tempering_glass")
            .next()
            .layer("AAA", "AAA", "AAA")
            .layer("AAA", "AAA", "AAA")
            .layer("AAA", "AAA", "AAA")
            .symbol('A', "anvilcraft:tempering_glass")
            .next()
            .layer("AAA", "AAA", "AAA")
            .layer("AAA", "AAA", "AAA")
            .layer("AAA", "AAA", "AAA")
            .symbol('A', "anvilcraft:tempering_glass")
            .save(provider);
    }
}
