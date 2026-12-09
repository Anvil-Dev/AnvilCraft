package dev.dubhe.anvilcraft.util;

import com.google.common.collect.ImmutableList;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ConcretePowderBlock;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.WeatheringCopperCollection;

public class VanillaConstants {
    public static final ImmutableList<ConcretePowderBlock> CONCRETE_POWDERS = ImmutableList.of(
        (ConcretePowderBlock) Blocks.CONCRETE_POWDER.pick(DyeColor.WHITE),
        (ConcretePowderBlock) Blocks.CONCRETE_POWDER.pick(DyeColor.ORANGE),
        (ConcretePowderBlock) Blocks.CONCRETE_POWDER.pick(DyeColor.MAGENTA),
        (ConcretePowderBlock) Blocks.CONCRETE_POWDER.pick(DyeColor.LIGHT_BLUE),
        (ConcretePowderBlock) Blocks.CONCRETE_POWDER.pick(DyeColor.YELLOW),
        (ConcretePowderBlock) Blocks.CONCRETE_POWDER.pick(DyeColor.LIME),
        (ConcretePowderBlock) Blocks.CONCRETE_POWDER.pick(DyeColor.PINK),
        (ConcretePowderBlock) Blocks.CONCRETE_POWDER.pick(DyeColor.GRAY),
        (ConcretePowderBlock) Blocks.CONCRETE_POWDER.pick(DyeColor.LIGHT_GRAY),
        (ConcretePowderBlock) Blocks.CONCRETE_POWDER.pick(DyeColor.CYAN),
        (ConcretePowderBlock) Blocks.CONCRETE_POWDER.pick(DyeColor.PURPLE),
        (ConcretePowderBlock) Blocks.CONCRETE_POWDER.pick(DyeColor.BLUE),
        (ConcretePowderBlock) Blocks.CONCRETE_POWDER.pick(DyeColor.BROWN),
        (ConcretePowderBlock) Blocks.CONCRETE_POWDER.pick(DyeColor.GREEN),
        (ConcretePowderBlock) Blocks.CONCRETE_POWDER.pick(DyeColor.RED),
        (ConcretePowderBlock) Blocks.CONCRETE_POWDER.pick(DyeColor.BLACK)
    );

    public static final ImmutableList<WeatheringCopperCollection<Block>> WEATHERING_COPPER_COLLECTIONS = ImmutableList.of(
        Blocks.COPPER_BLOCK,
        Blocks.CUT_COPPER,
        Blocks.CHISELED_COPPER,
        Blocks.CUT_COPPER_STAIRS,
        Blocks.CUT_COPPER_SLAB,
        Blocks.COPPER_DOOR,
        Blocks.COPPER_TRAPDOOR,
        Blocks.COPPER_GRATE,
        Blocks.COPPER_BULB
    );

    public static final ImmutableList<WeatheringCopper> WEATHERING_COPPERS = ImmutableList.of(
        (WeatheringCopper) Blocks.COPPER_BLOCK.weathering().unaffected(),
        (WeatheringCopper) Blocks.COPPER_BLOCK.weathering().exposed(),
        (WeatheringCopper) Blocks.COPPER_BLOCK.weathering().weathered(),
        (WeatheringCopper) Blocks.COPPER_BLOCK.weathering().oxidized(),
        (WeatheringCopper) Blocks.CUT_COPPER.weathering().oxidized(),
        (WeatheringCopper) Blocks.CUT_COPPER.weathering().weathered(),
        (WeatheringCopper) Blocks.CUT_COPPER.weathering().exposed(),
        (WeatheringCopper) Blocks.CUT_COPPER.weathering().unaffected(),
        (WeatheringCopper) Blocks.CHISELED_COPPER.weathering().oxidized(),
        (WeatheringCopper) Blocks.CHISELED_COPPER.weathering().weathered(),
        (WeatheringCopper) Blocks.CHISELED_COPPER.weathering().exposed(),
        (WeatheringCopper) Blocks.CHISELED_COPPER.weathering().unaffected(),
        (WeatheringCopper) Blocks.CUT_COPPER_STAIRS.weathering().oxidized(),
        (WeatheringCopper) Blocks.CUT_COPPER_STAIRS.weathering().weathered(),
        (WeatheringCopper) Blocks.CUT_COPPER_STAIRS.weathering().exposed(),
        (WeatheringCopper) Blocks.CUT_COPPER_STAIRS.weathering().unaffected(),
        (WeatheringCopper) Blocks.CUT_COPPER_SLAB.weathering().oxidized(),
        (WeatheringCopper) Blocks.CUT_COPPER_SLAB.weathering().weathered(),
        (WeatheringCopper) Blocks.CUT_COPPER_SLAB.weathering().exposed(),
        (WeatheringCopper) Blocks.CUT_COPPER_SLAB.weathering().unaffected(),
        (WeatheringCopper) Blocks.COPPER_DOOR.weathering().unaffected(),
        (WeatheringCopper) Blocks.COPPER_DOOR.weathering().exposed(),
        (WeatheringCopper) Blocks.COPPER_DOOR.weathering().oxidized(),
        (WeatheringCopper) Blocks.COPPER_DOOR.weathering().weathered(),
        (WeatheringCopper) Blocks.COPPER_TRAPDOOR.weathering().unaffected(),
        (WeatheringCopper) Blocks.COPPER_TRAPDOOR.weathering().exposed(),
        (WeatheringCopper) Blocks.COPPER_TRAPDOOR.weathering().oxidized(),
        (WeatheringCopper) Blocks.COPPER_TRAPDOOR.weathering().weathered(),
        (WeatheringCopper) Blocks.COPPER_GRATE.weathering().unaffected(),
        (WeatheringCopper) Blocks.COPPER_GRATE.weathering().exposed(),
        (WeatheringCopper) Blocks.COPPER_GRATE.weathering().weathered(),
        (WeatheringCopper) Blocks.COPPER_GRATE.weathering().oxidized(),
        (WeatheringCopper) Blocks.COPPER_BULB.weathering().unaffected(),
        (WeatheringCopper) Blocks.COPPER_BULB.weathering().exposed(),
        (WeatheringCopper) Blocks.COPPER_BULB.weathering().weathered(),
        (WeatheringCopper) Blocks.COPPER_BULB.weathering().oxidized()
    );
}
