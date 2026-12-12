package dev.dubhe.anvilcraft.data.lang;

import dev.dubhe.anvilcraft.block.state.Color;
import dev.dubhe.anvilcraft.init.block.ModBlocks;
import dev.dubhe.anvilcraft.init.item.ModFoodItems;
import dev.dubhe.anvilcraft.init.item.ModItems;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 数据生成与旧版提示查询共用同一份分类注册。正常渲染只读取当前语言的资源键。 */
public final class ItemTooltipEntries {
    private static final ItemTooltipEntries INSTANCE = new ItemTooltipEntries();
    private final Map<Item, String> normal = new LinkedHashMap<>();
    private final Map<Item, String> shifted = new LinkedHashMap<>();
    private final Map<Item, String> all;

    private ItemTooltipEntries() {
        this.storage();
        this.toolsAndMaterials();
        this.powerAndProcessing();
        this.metals();
        this.forging();
        this.alloys();
        this.exoticMaterials();
        this.redstone();
        this.machinery();
        this.equipment();
        this.chargingAndFrost();
        this.tools();
        this.advancedMaterials();
        this.fluidAndHeat();
        this.buildingBlocks();
        this.celestialForging();
        this.compression();
        this.vanillaAndLogistics();
        this.processingAndFood();
        this.machineDetails();
        this.equipmentDetails();
        this.logisticsDetails();
        this.processingDetails();
        this.toolDetails();
        Map<Item, String> combined = new LinkedHashMap<>(this.shifted);
        combined.putAll(this.normal);
        this.all = Collections.unmodifiableMap(combined);
    }

    static Map<Item, String> normal() {
        return Collections.unmodifiableMap(INSTANCE.normal);
    }

    public static Map<Item, String> details() {
        return Collections.unmodifiableMap(INSTANCE.shifted);
    }

    /** 普通和详细说明并存时，旧版接口优先返回普通说明。 */
    public static Map<Item, String> all() {
        return INSTANCE.all;
    }

    private void normal(Item item, String text) {
        this.normal.put(item, text);
    }

    private void shift(Item item, String text) {
        this.shifted.put(item, text);
    }

    private void storage() {
        this.normal(ModBlocks.HYPERDIMENSION_UPLOADER.asItem(),
            "Can interact with hoppers or chutes to upload items to the Hyperdimension Storage Station");
        this.shift(ModBlocks.HYPERDIMENSION_UPLOADER.asItem(), """
            Right-click a placed Singularity Crystal with a bound Hyperdimension Terminal to create it
            Buffered items are uploaded into the bound storage station, rate-limited by the server config
            Right-click it with another bound Hyperdimension Terminal to rebind""");

        this.normal(ModBlocks.LARGE_CRATE.asItem(), "A large crate, stores more items");
        this.shift(
            ModBlocks.LARGE_CRATE.asItem(), """
                Can contain 65536 unit of items
                Breaking it drops the contents
                When it holds more than 1000 items, hold Shift to break it
                Hold Shift and right-click to replace a 3×3×3 cube of crates with a large crate, preserving all contents
                Can update to Shulker Container"""
        );
        this.normal(ModBlocks.SHULKER_CONTAINER.asItem(), "A space-folding container upgraded from a Large Crate");
        this.shift(
            ModBlocks.SHULKER_CONTAINER.asItem(), """
                Can contain 1024 types of items by default, each type with 65536 unit of items by default
                Breaking it drops the container with its items stored inside
                Drop Space Overcompressors on top and strike with an anvil to expand capacity
                Each one doubles both the type limit and the space per type (up to 4 times)
                Can update to Hyperdimension Storage Station"""
        );
        this.normal(ModBlocks.HYPERDIMENSION_STORAGE_STATION.asItem(), "An infinite container upgraded from a Shulker Container");
        this.shift(
            ModBlocks.HYPERDIMENSION_STORAGE_STATION.asItem(), """
                Can contain infinite items
                Breaking it drops the container with its items stored inside"""
        );
        this.normal(ModItems.LOCAL_TERMINAL.asItem(), "Link to nearest Large Crate (32-block range)");
        this.normal(ModItems.SHULKER_TERMINAL.asItem(), "Link to Shulker-like storages in world or inventory");
        this.normal(
            ModItems.HYPERDIMENSION_TERMINAL.asItem(), "A portable port of the binding Hyperdimension Storage Station"
        );
        this.shift(ModItems.SHULKER_TERMINAL.asItem(), """
            Automatically links to the first Shulker Container in your inventory
            Otherwise, links to the nearest Shulker Container within 64 blocks""");
    }

    private void toolsAndMaterials() {
        this.normal(ModItems.BUILDING_ROD.get(),
            "Place blocks in bulk and build blueprints quickly; increases reach while carried");
        this.normal(ModItems.MAGNET.get(), "Attract surrounding items when use");
        this.normal(ModItems.GEODE.get(), "Find the surrounding Amethyst Geode when using it");
        this.normal(ModItems.ANVIL_HAMMER.get(), "It's a hammer, an anvil, a wrench, goggles, and a mace");
        this.normal(ModItems.ROYAL_ANVIL_HAMMER.get(), "It's a hammer, an anvil, a wrench, goggles, and a mace");
        this.normal(ModItems.EMBER_ANVIL_HAMMER.get(), "It's a hammer, an anvil, a wrench, goggles, and a mace");
        this.normal(ModItems.FROST_ANVIL_HAMMER.get(), "It's a hammer, an anvil, a wrench, goggles, and a mace");
        this.normal(ModItems.TRANSCENDENCE_ANVIL_HAMMER.get(), "It's a hammer, an anvil, a wrench, goggles, and a mace");
        this.normal(ModBlocks.CURSED_GOLD_BLOCK.asItem(), """
            Carriers will be cursed
            Reduce 1 level of Ench Power"""
        );
        this.normal(ModItems.CURSED_GOLD_INGOT.get(), "Carriers will be cursed");
        this.normal(ModItems.CURSED_GOLD_NUGGET.get(), "Carriers will be cursed");
        this.normal(ModBlocks.ENCHANTED_GOLD_BLOCK.asItem(), "Carrying enchanted gold cancels cursed gold debuffs");
        this.normal(ModItems.ENCHANTED_GOLD_INGOT.get(),
            "Carrying enchanted gold cancels cursed gold debuffs\nPiglins barter with it four times");
        this.normal(ModItems.ENCHANTED_GOLD_NUGGET.get(), "Carrying enchanted gold cancels cursed gold debuffs");
        this.normal(ModItems.TOPAZ.get(), "Containing the power of lightning");
        this.normal(ModItems.RUBY.get(), "Containing the power of fire");
        this.normal(ModItems.SAPPHIRE.get(), "Containing the power of frost");
        this.normal(ModBlocks.RESIN_BLOCK.asItem(), "Use to capture friendly or weak hostile creatures LivingEntity");
        this.normal(ModBlocks.CRAB_TRAP.asItem(), "Placing it in the water to help you catch aquatic products");
        this.normal(ModItems.CRAB_CLAW.get(), "Increase touch length when holding");
        this.normal(ModItems.CEMENT_BUCKETS.get(Color.GRAY).get(), """
                    Engineering’s irreplaceable cornerstone
                    Flows downward along terrain and gradually spreads out
                    Dries and hardens into the corresponding concrete block"""
        );
        for (Color color : Color.values()) {
            if (color != Color.GRAY) {
                this.normal(ModItems.CEMENT_BUCKETS.get(color).get(), """
                    Engineering’s irreplaceable cornerstone
                    Produced by dyeing Gray Cement
                    Flows downward along terrain and gradually spreads out
                    Dries and hardens into the corresponding concrete block"""
                );
            }
        }
    }

    private void powerAndProcessing() {
        this.normal(
            ModBlocks.ROYAL_ANVIL.asItem(), """
                Never triggers Too Expensive
                Explosion proof, does not degrade from falling""");
        this.normal(ModBlocks.ROYAL_GRINDSTONE.asItem(), "Removes curses and repair costs, Explosion proof");
        this.normal(ModBlocks.ROYAL_SMITHING_TABLE.asItem(), "Does not consume Smithing Templates, Explosion proof");
        this.normal(
            ModBlocks.TRANSCENDENCE_SMITHING_TABLE.asItem(),
            "Performs all smithing operations with no templates required\nExplosion, Wither and Ender Dragon proof"
        );
        this.normal(ModBlocks.HEATER.asItem(), "Heating the block above, consumes 16 kW");
        this.normal(
            ModBlocks.BURNING_HEATER.asItem(), """
                Consume fuel to heat the block above
                Each crafting consumes 240 seconds of burn time"""
        );
        this.normal(ModBlocks.TRANSMISSION_POLE.asItem(), "Build a power grid with a transmission length of 8");
        this.normal(ModBlocks.CHARGE_COLLECTOR.asItem(), "Collecting charges to generate power");
        this.normal(ModBlocks.FE_COLLECTOR.asItem(), "Collecting FE to generate power");
        this.normal(ModBlocks.POWER_CONVERTER_SMALL.asItem(), "Convert power into FE, consumes %d kW");
        this.normal(ModBlocks.POWER_CONVERTER_MIDDLE.asItem(), "Convert power into FE, consumes %d kW");
        this.normal(ModBlocks.POWER_CONVERTER_BIG.asItem(), "Convert power into FE, consumes %d kW");
        this.normal(ModBlocks.POWER_CONVERTER_SUPER_BIG.asItem(), "Convert power into FE, consumes %d kW");
        this.normal(ModBlocks.POWER_CONVERTER_EXTREMELY_BIG.asItem(), "Convert power into FE, consumes %d kW");
        this.normal(ModBlocks.PIEZOELECTRIC_CRYSTAL.asItem(), "Charge generated by an anvil fall on it");
    }

    private void metals() {
        this.normal(
            ModBlocks.MAGNET_BLOCK.asItem(),
            "Attracting the anvil below, when pushed and pulled by the piston, causes adjacent copper blocks to generate charges"
        );
        this.normal(
            ModBlocks.HOLLOW_MAGNET_BLOCK.asItem(),
            "Attracting the anvil below, when pushed and pulled by the piston, causes adjacent copper blocks to generate charges"
        );
        this.normal(
            ModBlocks.FERRITE_CORE_MAGNET_BLOCK.asItem(),
            "Attracting the anvil below, when pushed and pulled by the piston, causes adjacent copper blocks to generate charges"
        );
        this.normal(
            ModBlocks.BATCH_CRAFTER.asItem(),
            "Received a redstone signal and crafted all internal items at once, with a power consumption of 4 kW"
        );
        this.normal(
            ModBlocks.BATCH_CUTTER.asItem(),
            "Received a redstone signal and cut all internal items at once, with a power consumption of 4 kW"
        );
        this.normal(ModItems.ROYAL_STEEL_INGOT.get(), "A piece of iron infused with gem magic");
        this.normal(ModBlocks.ROYAL_STEEL_BLOCK.asItem(), "A large block of iron infused with gem magic, Explosion proof");
        this.normal(ModBlocks.SMOOTH_ROYAL_STEEL_BLOCK.asItem(), "Royal Steel decorative block, Explosion proof");
        this.normal(ModBlocks.CUT_ROYAL_STEEL_BLOCK.asItem(), "Royal Steel decorative block, Explosion proof");
        this.normal(ModBlocks.CUT_ROYAL_STEEL_PILLAR.asItem(), "Royal Steel decorative block, Explosion proof");
        this.normal(ModBlocks.CUT_ROYAL_STEEL_STAIRS.asItem(), "Royal Steel decorative block, Explosion proof");
        this.normal(ModBlocks.CUT_ROYAL_STEEL_SLAB.asItem(), "Royal Steel decorative block, Explosion proof");
        this.normal(
            ModBlocks.TEMPERING_GLASS.asItem(),
            "Royal Steel glass, Explosion proof, No tools required on collect"
        );
        this.normal(ModBlocks.REMOTE_TRANSMISSION_POLE.asItem(), "Build a power grid with a transmission length of 16");
        this.normal(ModBlocks.HEAVY_IRON_BLOCK.asItem(), "Heavy Iron block, highly compressed iron, Explosion proof");
        this.normal(ModBlocks.POLISHED_HEAVY_IRON_BLOCK.asItem(), "Heavy Iron decorative block, Explosion proof");
        this.normal(ModBlocks.POLISHED_HEAVY_IRON_SLAB.asItem(), "Heavy Iron decorative block, Explosion proof");
        this.normal(ModBlocks.POLISHED_HEAVY_IRON_STAIRS.asItem(), "Heavy Iron decorative block, Explosion proof");
        this.normal(ModBlocks.CUT_HEAVY_IRON_BLOCK.asItem(), "Heavy Iron decorative block, Explosion proof");
        this.normal(ModBlocks.CUT_HEAVY_IRON_SLAB.asItem(), "Heavy Iron decorative block, Explosion proof");
        this.normal(ModBlocks.CUT_HEAVY_IRON_STAIRS.asItem(), "Heavy Iron decorative block, Explosion proof");
        this.normal(ModBlocks.HEAVY_IRON_PLATE.asItem(), "Heavy Iron decorative block, Explosion proof");
        this.normal(ModBlocks.HEAVY_IRON_COLUMN.asItem(), "Heavy Iron decorative block, Explosion proof");
        this.normal(ModBlocks.HEAVY_IRON_BEAM.asItem(), "Heavy Iron decorative block, Explosion proof");
        this.normal(ModBlocks.HEAVY_IRON_WALL.asItem(), "Heavy Iron decorative block, Explosion proof");
        this.normal(ModBlocks.HEAVY_IRON_DOOR.asItem(), "Heavy Iron door, Explosion proof");
        this.normal(ModBlocks.HEAVY_IRON_TRAPDOOR.asItem(), "Heavy Iron trapdoor, Explosion proof");
    }

    private void forging() {
        this.normal(ModBlocks.ITEM_COLLECTOR.asItem(), "Adjust power consumption based on range and cooling, from 2kW to 32kW");
        this.normal(
            ModBlocks.EMBER_ANVIL.asItem(), """
               Enhanced compatibility with a soul seemingly hidden deep within
               Anvil Looting can obtain player-only drops
               Wither proof, does not degrade from falling""");
        this.normal(ModBlocks.EMBER_GRINDSTONE.asItem(), "Extracts enchantments onto books, Wither proof");
        this.normal(ModBlocks.EMBER_SMITHING_TABLE.asItem(), "All-in-one combination smithing, Wither proof");
        this.normal(
            ModBlocks.EMBER_METAL_BLOCK.asItem(),
            "A large block of heat-resistant Netherite tempered in fire for eons, Wither proof"
        );
        this.normal(
            ModBlocks.EMBER_GLASS.asItem(),
            "Ember Metal glass, Wither proof, No tools required on collect"
        );
        this.normal(ModBlocks.CUT_EMBER_METAL_BLOCK.asItem(), "Ember Metal decorative block, Wither proof");
        this.normal(ModBlocks.CUT_EMBER_METAL_PILLAR.asItem(), "Ember Metal decorative block, Wither proof");
        this.normal(ModBlocks.CUT_EMBER_METAL_SLAB.asItem(), "Ember Metal decorative block, Wither proof");
        this.normal(ModBlocks.CUT_EMBER_METAL_STAIRS.asItem(), "Ember Metal decorative block, Wither proof");
        this.normal(
            ModBlocks.OVERHEATED_EMBER_METAL_BLOCK.asItem(), """
                Extreme heat has broken its mass-energy balance; injecting mass will transform it into Transcendium
                May degrade into Netherite upon cooling""");
    }

    private void alloys() {
        this.normal(ModBlocks.EMBER_DECO_BLOCK.asItem(), "Ember Metal decorative block, low content, not explosion proof");
        this.normal(ModBlocks.EMBER_DECO_OUTLINE.asItem(), "Ember Metal decorative block, low content, not explosion proof");
        this.normal(ModItems.EMBER_METAL_INGOT.get(), "A piece of heat-resistant Netherite tempered in fire for eons");
        this.normal(ModItems.FROST_METAL_INGOT.get(), "A piece of cold-resistant Royal Steel tempered in extreme cold for eons");
        this.normal(ModItems.MAGNET_INGOT.get(), "A piece of magnetized iron");
        this.normal(ModItems.TUNGSTEN_INGOT.get(), "A piece of heat-resistant, dense metal, material for Ancient Debris");
        this.normal(ModBlocks.TUNGSTEN_BLOCK.asItem(),
            "A large block of heat-resistant, dense metal that can be heated to extreme temperatures");
        this.normal(ModItems.TITANIUM_INGOT.get(), "A piece of strong, lightweight metal");
        this.normal(ModBlocks.TITANIUM_BLOCK.asItem(), "A large block of strong, lightweight metal");
        this.normal(ModItems.ZINC_INGOT.get(), "A piece of lightweight metal");
        this.normal(ModBlocks.ZINC_BLOCK.asItem(), "A large block of lightweight metal");
        this.normal(ModItems.TIN_INGOT.get(), "A piece of soft, corrosion-resistant metal");
        this.normal(ModBlocks.TIN_BLOCK.asItem(), "A large block of soft, corrosion-resistant metal");
        this.normal(ModItems.LEAD_INGOT.get(), "A piece of dense, heavy metal");
        this.normal(ModBlocks.LEAD_BLOCK.asItem(), "A large block of dense, heavy metal that absorbs radiation");
        this.normal(ModItems.SILVER_INGOT.get(), "A piece of highly reflective metal");
        this.normal(ModBlocks.SILVER_BLOCK.asItem(), "A large block of highly reflective metal");
        this.normal(ModItems.URANIUM_INGOT.get(), "A piece of radioactive material — handle with care");
        this.normal(ModBlocks.URANIUM_BLOCK.asItem(),
            "A large block of radioactive material that continuously releases heat and does not decay");
        this.normal(
            ModItems.PLUTONIUM_INGOT.get(),
            "A piece of highly radioactive material — cannot be mined naturally, obtained from uranium transmutation"
        );
        this.normal(
            ModBlocks.PLUTONIUM_BLOCK.asItem(),
            "A large block of highly radioactive material obtained only by transmuting uranium; continuously releases heat and"
                + " melts down when all six sides are free of water"
        );
        this.normal(ModItems.BRONZE_INGOT.get(), "A piece of durable copper-tin alloy");
        this.normal(ModBlocks.BRONZE_BLOCK.asItem(), "A large block of durable copper-tin alloy");
        this.normal(ModItems.BRASS_INGOT.get(), "A piece of corrosion-resistant copper-zinc alloy");
        this.normal(ModBlocks.BRASS_BLOCK.asItem(), "A large block of corrosion-resistant copper-zinc alloy");
        this.normal(ModBlocks.CUT_BRONZE_BLOCK.asItem(), "Bronze decorative block");
        this.normal(ModBlocks.CUT_BRONZE_STAIRS.asItem(), "Bronze decorative block");
        this.normal(ModBlocks.CUT_BRONZE_SLAB.asItem(), "Bronze decorative block");
        this.normal(ModBlocks.CUT_BRONZE_PILLAR.asItem(), "Bronze decorative block");
        this.normal(ModBlocks.CHISELED_BRONZE_BLOCK.asItem(), "Bronze decorative block");
        this.normal(ModBlocks.CUT_BRASS_BLOCK.asItem(), "Brass decorative block");
        this.normal(ModBlocks.CUT_BRASS_STAIRS.asItem(), "Brass decorative block");
        this.normal(ModBlocks.CUT_BRASS_SLAB.asItem(), "Brass decorative block");
        this.normal(ModBlocks.CUT_BRASS_PILLAR.asItem(), "Brass decorative block");
        this.normal(ModBlocks.CHISELED_BRASS_BLOCK.asItem(), "Brass decorative block");
        this.normal(ModItems.ROYAL_STEEL_NUGGET.get(), "A small piece of iron infused with gem magic");
        this.normal(ModItems.EMBER_METAL_NUGGET.get(), "A small piece of heat-resistant Netherite tempered in fire for eons");
        this.normal(ModItems.FROST_METAL_NUGGET.get(), "A small piece of cold-resistant Royal Steel tempered in extreme cold for eons");
        this.normal(ModItems.TUNGSTEN_NUGGET.get(), "A small piece of heat-resistant, high-density metal, material for Ancient Debris");
        this.normal(ModItems.TITANIUM_NUGGET.get(), "A small piece of strong, lightweight metal");
        this.normal(ModItems.ZINC_NUGGET.get(), "A small piece of lightweight metal");
        this.normal(ModItems.TIN_NUGGET.get(), "A small piece of soft, corrosion-resistant metal");
        this.normal(ModItems.LEAD_NUGGET.get(), "A small piece of dense, heavy metal");
        this.normal(ModItems.SILVER_NUGGET.get(), "A small piece of highly reflective metal");
        this.normal(ModItems.URANIUM_NUGGET.get(), "A small piece of radioactive material — handle with care");
        this.normal(ModItems.PLUTONIUM_NUGGET.get(),
            "A small piece of highly radioactive material, cannot be mined naturally, obtained from uranium transmutation");
        this.normal(ModItems.BRONZE_NUGGET.get(), "A small piece of durable copper-tin alloy");
        this.normal(ModItems.BRASS_NUGGET.get(), "A small piece of corrosion-resistant copper-zinc alloy");
        this.normal(ModItems.TIN_CAN.asItem(), "Tin cans can be combined with any food to obtain canned food");
        this.normal(ModFoodItems.CANNED_FOOD.asItem(), "Stackable instant food");
    }

    private void exoticMaterials() {
        this.normal(ModItems.IONOCRAFT.asItem(), "It will float when placed in the power grid");
        this.normal(ModItems.LEVITATION_POWDER.asItem(), "Slight weightlessness");
        this.normal(ModItems.NEGATIVE_MATTER.asItem(), "Negative matter is not antimatter, it is anti gravity matter");
        this.normal(ModItems.NEGATIVE_MATTER_NUGGET.asItem(), "Negative matter is not antimatter, it is anti gravity matter");
        this.normal(ModBlocks.NEGATIVE_MATTER_BLOCK.asItem(), "Negative matter is not antimatter, it is anti gravity matter");
        this.normal(ModItems.NEUTRONIUM_INGOT.asItem(), "Pass through most blocks except end dust, negative matter block, and bedrock");
        this.normal(ModItems.STABLE_NEUTRONIUM_INGOT.asItem(), "No more passing through blocks");
        this.normal(
            ModItems.CHARGED_NEUTRONIUM_INGOT.asItem(),
            "No longer passing through blocks, storing a large amount of electrical energy"
        );
        this.normal(
            ModBlocks.TESLA_TOWER.asItem(),
            "Shocks mobs or lightning rods within 8 blocks, consumes 128 kW"
        );
    }

    private void redstone() {
        this.normal(ModBlocks.ACTIVE_SILENCER.asItem(), "Eliminate selected nearby sounds");
        this.normal(ModBlocks.COPPER_PRESSURE_PLATE.asItem(), "Redstone signal increases with pressing time, also a copper plate");
        this.normal(ModBlocks.EXPOSED_COPPER_PRESSURE_PLATE.asItem(), "Redstone signal increases with pressing time, also a copper plate");
        this.normal(ModBlocks.WEATHERED_COPPER_PRESSURE_PLATE.asItem(),
            "Redstone signal increases with pressing time, also a copper plate");
        this.normal(ModBlocks.OXIDIZED_COPPER_PRESSURE_PLATE.asItem(), "Redstone signal increases with pressing time, also a copper plate");
        this.normal(
            ModBlocks.ZINC_PRESSURE_PLATE.asItem(),
            "Output a redstone signal based on the highest percentage of health of the mobs above, also a zinc plate"
        );
        this.normal(
            ModBlocks.TIN_PRESSURE_PLATE.asItem(),
            "Output a redstone signal based on the lowest percentage of health of the mobs above, also a tin plate"
        );
        this.normal(
            ModBlocks.LEAD_PRESSURE_PLATE.asItem(),
            "Output redstone signal based on the number of mob species above, also a lead plate"
        );
        this.normal(
            ModBlocks.SILVER_PRESSURE_PLATE.asItem(),
            "Output redstone signal based on the number of undead mobs above, also a silver plate"
        );
        this.normal(
            ModBlocks.TUNGSTEN_PRESSURE_PLATE.asItem(),
            "Output redstone signal based on the number of fire-resistant entities above, also a tungsten plate"
        );
        this.normal(
            ModBlocks.TITANIUM_PRESSURE_PLATE.asItem(),
            "Output a redstone signal based on the highest durability of the items above, also a titanium plate"
        );
        this.normal(
            ModBlocks.URANIUM_PRESSURE_PLATE.asItem(),
            "Output a redstone signal based on the lowest durability of the items above, also a uranium plate"
        );
        this.normal(
            ModBlocks.PLUTONIUM_PRESSURE_PLATE.asItem(),
            "Output a redstone signal based on the player in hand item durability, also a plutonium plate"
        );
        this.normal(
            ModBlocks.BRONZE_PRESSURE_PLATE.asItem(),
            "Output a redstone signal based on player satiety above, also a bronze plate"
        );
        this.normal(
            ModBlocks.BRASS_PRESSURE_PLATE.asItem(),
            "Output a redstone signal based on the inventory's filling degree of player above, also a brass plate"
        );
    }

    private void machinery() {
        this.normal(ModItems.MULTITOOL_ITEM.get(), "Press [Alt] to switch tool modes");
        this.normal(ModItems.RECOVERY_PEARL.get(), "Right-click to teleport to last death point");
        this.normal(ModBlocks.HEAT_COLLECTOR.asItem(), "Generates power from heat");
        this.normal(ModBlocks.VOID_ENERGY_COLLECTOR.asItem(), "Generates power from Void energy");
        this.normal(ModBlocks.MASS_ENERGY_INVERTER.asItem(), "Doubles the mass growth of adjacent Space Overcompressors, consumes %s kW");
        this.shift(
            ModBlocks.MASS_ENERGY_INVERTER.asItem(), """
                Injects %s mass per tick into adjacent Space Overcompressors
                Doubles the mass gained by adjacent Space Overcompressors from anvil mass injection"""
        );

        this.normal(ModBlocks.CREATIVE_LASER.asItem(), "Emits a laser beam");
        this.shift(ModBlocks.CREATIVE_LASER.asItem(), "Adjustable laser level, lens and gamma mode, can be turned off by redstone");
        this.shift(
            ModBlocks.SINGULARITY_CRYSTAL.asItem(), """
            Stores extreme celestial data from the Celestial Forging Anvil
            Right-click it with a bound Hyperdimension Terminal to convert it into an uploader"""
        );
        this.normal(ModBlocks.RUBY_LASER.asItem(), "Emits a laser beam when powered");
        this.normal(ModBlocks.RUBY_PRISM.asItem(), "Deflects or converges laser beams");
        this.normal(ModBlocks.TRANSPARENT_CRAFTING_TABLE.asItem(), "Aesthetic, connectable Crafting Table");
        this.normal(ModBlocks.MENGER_SPONGE.asItem(), "Absorbs infinite liquid");
        this.normal(ModBlocks.SLIDING_RAIL.asItem(), "Frictionless surface for sliding entities and even blocks");
        this.normal(ModBlocks.POWERED_SLIDING_RAIL.asItem(), "Accelerates items, entities, or blocks when powered");
        this.normal(ModBlocks.DETECTOR_SLIDING_RAIL.asItem(), "Output signal when objects or blocks slide over");
        this.normal(ModBlocks.ACTIVATOR_SLIDING_RAIL.asItem(), "Activates blocks sliding over it");
        this.normal(ModBlocks.SLIDING_RAIL_STOP.asItem(), "Stops sliding items, entities, or blocks");
        this.normal(ModBlocks.PROPEL_PISTON.asItem(), "Integrated piston worm, requires Capacitor or Laser power");
        this.normal(ModBlocks.PULSE_GENERATOR.asItem(), "Customizes pulse delay and duration");
        this.normal(ModBlocks.ADVANCED_COMPARATOR.asItem(), "Supports Hysteresis and Window comparison modes");
    }

    private void equipment() {
        this.normal(ModItems.IONOCRAFT_BACKPACK.get(), "Allows creative flight while equipped in a powered grid");
        this.shift(ModItems.IONOCRAFT_BACKPACK.get(),
            "Leaving the grid while flying grants slow falling until landing or reentry\nDouble-tap Jump to toggle slow"
                + " falling during this descent");
        this.normal(ModItems.WEATHERPROOF_SPACESUIT_CHESTPLATE.get(),
            "Uses 100 kFE per second\nRechargeable from grids or capacitors");
        final String pockets = "%s pocket slots\nUse the pocket key to swap with your offhand\nEmpty pockets before removing leggings";
        this.normal(ModItems.POCKETS_LEGGINGS.get(), pockets.formatted(ModItems.POCKETS_LEGGINGS.get().getPocketCount()));
        this.normal(
            ModItems.WEATHERPROOF_SPACESUIT_LEGGINGS.get(),
            pockets.formatted(ModItems.WEATHERPROOF_SPACESUIT_LEGGINGS.get().getPocketCount())
        );
        final String boots = "Immune to fall damage\nHold sneak to charge a jump, up to 4 blocks height";
        this.normal(ModItems.BUFFER_BOOTS.get(), boots);
        this.normal(ModItems.WEATHERPROOF_SPACESUIT_BOOTS.get(), boots
            + "\nWalk on still fluid surfaces; sneak to submerge, hold sneak to descend faster");
        this.normal(ModItems.BREATHING_HELMET.get(), "Supplies oxygen underwater and in vacuum\nRemoves underwater mining penalties");
        this.normal(ModItems.WEATHERPROOF_SPACESUIT_HELMET.get(),
            """
                Supplies oxygen underwater and in vacuum
                Removes underwater mining penalties
                Clear vision in all fluids
                Endermen remain calm when stared at
                %s"""
        );
        final String fullSuit = "\nFull suit: immune to environmental damage except the void; prevents falling into the void";
        for (Item armor : List.of(ModItems.WEATHERPROOF_SPACESUIT_HELMET.get(), ModItems.WEATHERPROOF_SPACESUIT_CHESTPLATE.get(),
            ModItems.WEATHERPROOF_SPACESUIT_LEGGINGS.get(), ModItems.WEATHERPROOF_SPACESUIT_BOOTS.get())) {
            this.normal.merge(armor, fullSuit, String::concat);
        }
        this.normal(ModItems.EMERALD_AMULET.get(), "Villagers offer discounts; Iron Golems never become hostile to the wearer");
        this.normal(ModItems.TOPAZ_AMULET.get(), "Grants immunity to lightning damage and Haste I");
        this.normal(ModItems.RUBY_AMULET.get(), "Grants Fire Resistance and Strength I; Strength II while on fire");
        this.normal(ModItems.SAPPHIRE_AMULET.get(),
            "Grants Conduit Power; Resistance I in water or with a Breathing Helmet or Weatherproof Spacesuit Helmet");
        this.normal(ModItems.ANVIL_AMULET.get(),
            "Grants immunity to anvil damage, knockback, Levitation, and celestial gravity from the Celestial Forging Anvil");
        this.normal(ModItems.FEATHER_AMULET.get(), "Grants immunity to fall damage and Slow Falling; holding Shift removes Slow Falling");
        this.normal(ModItems.ARMADILLO_AMULET.get(), "Scares away Spiders; grants Resistance II while holding Shift");
        this.normal(ModItems.CAT_AMULET.get(), "Scares away Creepers and Phantoms; tame wild Cats with one empty-hand interaction");
        this.normal(ModItems.DOG_AMULET.get(), "Scares away Skeletons; tame wild Wolves with one empty-hand interaction");
        this.normal(ModItems.SILENCE_AMULET.get(), "Silences the wearer and grants immunity to Darkness");
        this.normal(ModItems.ABNORMAL_AMULET.get(),
            "Prevents harmful effects from food and from carrying Uranium, Plutonium, Floating Powder, or Cursed Gold items");
        this.normal(ModItems.NATURE_AMULET.get(), "Combines Silence, Cat, Dog, and Armadillo Amulet effects");
        this.normal(ModItems.GEM_AMULET.get(), "Combines effects of all four Gem Amulets");
    }

    private void chargingAndFrost() {
        this.normal(ModItems.CAPACITOR.asItem(), "8 MFE stored");
        this.normal(ModItems.CAPACITOR_EMPTY.asItem(), "8 MFE capacity");
        this.normal(ModItems.SUPER_CAPACITOR.asItem(), "160 MFE stored");
        this.normal(ModItems.SUPER_CAPACITOR_EMPTY.asItem(), "160 MFE capacity");
        this.normal(ModItems.HEAVY_HALBERD_CORE.get(), "Material for crafting the Heavy Halberd");
        this.normal(ModItems.RESONATOR_CORE.get(), "Material for crafting the Resonator");
        this.normal(ModBlocks.BLACK_HOLE.asItem(), "Dev Block with intense gravitational attraction");
        this.normal(ModBlocks.WHITE_HOLE.asItem(), "Dev Block with intense gravitational repulsion");
        this.normal(ModBlocks.CHARGER.asItem(), "Charges items, supports manual or automated input");
        this.normal(ModBlocks.DISCHARGER.asItem(), "Discharges capacitors, supports manual or automated input");
        this.normal(ModBlocks.LASER_RECEIVER.asItem(), "Receives lasers, generating power and a redstone signal based on the laser level");
        this.normal(
            ModBlocks.FROST_ANVIL.asItem(), """
                Slower enchantment penalty growth, repairs any item with Frost Metal, free renaming
                Explosion proof, does not degrade from falling"""
        );
        this.normal(
            ModBlocks.TRANSCENDENCE_ANVIL.asItem(), """
                Ignores enchantment level limits, and Anvil Looting produces additional drops
                Immune to most destruction methods, does not degrade from falling""");
        this.normal(
            ModBlocks.TRANSCENDENCE_GRINDSTONE.asItem(),
            """
                Removes curses and repair costs, selectively removes or transfers multiple enchantments
                Immune to most destruction methods"""
        );
        this.normal(
            ModBlocks.TRANSCENDENCE_DECO_BLOCK.asItem(),
            "Transcendium decorative block – low content, not indestructible"
        );
        this.normal(
            ModBlocks.TRANSCENDENCE_DECO_OUTLINE.asItem(),
            "Transcendium decorative block – low content, not indestructible"
        );
        this.normal(ModBlocks.FROST_GRINDSTONE.asItem(), "Selectively removes individual enchantments, Explosion proof");
        this.normal(
            ModBlocks.FROST_SMITHING_TABLE.asItem(),
            "Works with Permutation and Deformation smithing templates, Explosion proof"
        );
        this.normal(
            ModBlocks.FROST_METAL_BLOCK.asItem(),
            "A large block of cold-resistant Royal Steel tempered in extreme cold for eons, Explosion proof"
        );
        this.normal(ModBlocks.FROST_GLASS.asItem(), "Frost Metal glass, Explosion proof, No tools required on collect");
        this.normal(ModBlocks.CUT_FROST_METAL_BLOCK.asItem(), "Frost Metal decorative block, Explosion proof");
        this.normal(ModBlocks.CUT_FROST_METAL_PILLAR.asItem(), "Frost Metal decorative block, Explosion proof");
        this.normal(ModBlocks.CUT_FROST_METAL_SLAB.asItem(), "Frost Metal decorative block, Explosion proof");
        this.normal(ModBlocks.CUT_FROST_METAL_STAIRS.asItem(), "Frost Metal decorative block, Explosion proof");
        this.normal(ModBlocks.FROST_DECO_BLOCK.asItem(), "Frost Metal decorative block, low content, not explosion proof");
        this.normal(ModBlocks.FROST_DECO_OUTLINE.asItem(), "Frost Metal decorative block, low content, not explosion proof");
        this.normal(ModBlocks.SPECTRAL_ANVIL.asItem(), "Creates phantom shadows when the upper magnet is demagnetized");
        this.normal(ModBlocks.BLOCK_PLACER.asItem(), "Places blocks in front when powered by redstone");
        this.normal(ModItems.STRUCTURE_DISK.get(), "Stores structure data, used in blueprint mode of Smart Block Placer");
        this.normal(ModBlocks.STRUCTURE_SCANNER.asItem(), "Scans and stores structures in Structure Disk");
        this.normal(ModBlocks.SMART_BLOCK_PLACER.asItem(), "Advanced block placer with 5x5x5 configurable placement area");
    }

    private void tools() {
        this.normal(ModBlocks.FISH_TANK.asItem(), "It is sturdier than it looks, used for anvil synthesis");
        this.normal(ModBlocks.BLOCK_DEVOURER.asItem(), "Breaks 3×3 area of blocks in front when powered by redstone");
        this.normal(ModBlocks.INDUCTION_LIGHT.asItem(), "Provides lighting and configurable special modes");
        this.normal(ModBlocks.HELIOSTATS.asItem(), "Heats targeted blocks during the day");
        this.normal(ModItems.IONOCRAFT_BACKPACK.asItem(),
            "Allows creative flight while equipped, requires power from the energy grid or capacitors in the inventory");
        this.normal(ModBlocks.BLOCK_COMPARATOR.asItem(),
            "Outputs signal when side blocks are the same, right-click to switch to precise state detection mode");
        this.normal(ModBlocks.ITEM_DETECTOR.asItem(), "Detects specific items behind (drops/containers) to output redstone signal");
        this.normal(ModBlocks.IMPACT_PILE.asItem(),
            "Place on Bedrock or Deepslate and strike with falling anvil to create Moneral Fountain");
        this.normal(ModBlocks.SPACE_OVERCOMPRESSOR.asItem(),
            "Compresses items into Neutronium Ingots, compresses multiblock outputs into drops");
        this.normal(ModBlocks.ACCELERATION_RING.asItem(),
            "Creates acceleration field for anvils, projectiles, or players with Anvil Hammer");
        this.normal(ModBlocks.DEFLECTION_RING.asItem(), "Deflects passing objects 90°, detect speed with Comparator");
        this.normal(ModItems.DRAGON_ROD.asItem(), "Portable block devourer with adjustable range");
        this.normal(ModItems.EMBER_DRAGON_ROD.asItem(), "Portable block devourer with adjustable range");
        this.normal(ModItems.FROST_DRAGON_ROD.asItem(), "Portable block devourer with adjustable range");
        this.normal(ModItems.ROYAL_DRAGON_ROD.asItem(), "Portable block devourer with adjustable range");
        this.normal(ModItems.TRANSCENDENCE_DRAGON_ROD.asItem(), "Portable block devourer with adjustable range");
        this.normal(ModItems.FILTER.asItem(), "Matches items based on configuration, usable in any filter slot");
        this.normal(ModItems.TOTEM_OF_RECOVERY.asItem(), "Teleports to spawn on death, grants a Recall Pearl to return to death point");
        this.normal(ModItems.TOTEM_OF_RAGE.asItem(),
            "Grants invulnerability and berserk on fatal damage, death is inevitable after 1 minute");
        this.normal(ModItems.COMRADE_AMULET.asItem(), "Signable by players via right-click, prevents damage from signed players");
        this.normal(ModItems.PILL_BOX.asItem(), "Store pills for quick use");
        this.normal(ModItems.AMULET_BOX.asItem(), "Stores multiple active amulets or totems");
        this.normal(ModBlocks.CELESTIAL_FORGING_ANVIL.asItem(), "Forge celestial bodies, build megastructures");
        this.normal(ModItems.PIPE.get(), """
            Transports fluids between containers, gravity-driven flow
            Right-click with Glass Pane to turn it into Glass Pipe""");
        this.normal(ModItems.GLASS_PIPE.get(), """
            Creative mode only
            Use an Anvil Hammer to convert it into normal Pipe""");
    }

    private void advancedMaterials() {
        this.normal(ModItems.TRANSCENDIUM_INGOT.get(),
            "A piece of strong-interaction matter sustained by magic, immune to most forms of destruction");
        this.normal(ModBlocks.TRANSCENDIUM_BLOCK.asItem(),
            "A large block of strong-interaction matter sustained by magic, immune to most forms of destruction");
        this.normal(ModItems.TRANSCENDIUM_NUGGET.get(),
            "A small piece of strong-interaction matter sustained by magic, immune to most forms of destruction");
        this.normal(ModItems.VOID_MATTER.get(),
            "The primordial substance that creates all things, mined from the void, decays outside the void");
        this.normal(ModItems.EXCITED_STATE_VOID_MATTER.get(),
            "The substance of black hole singularities, more unstable than ordinary void matter");
        this.normal(ModItems.EARTH_CORE_SHARD.get(), "A fragment of a planet's heart, pulsing with geological might");
        this.normal(
            ModItems.MULTIPHASE_MATTER.get(),
            "Matter that exists in multiple stable phases simultaneously, switchable under special conditions"
        );
        this.normal(ModBlocks.OVERSEER.asItem(), "Chunk loader that works on suitable base");
    }

    private void fluidAndHeat() {
        this.normal(ModBlocks.PUMP.asItem(), "Pumps fluids, consumes 32 kW");
        this.normal(ModBlocks.CREATIVE_CRATE.asItem(), "Infinite item storage and supply");
        this.normal(ModBlocks.CRATE.asItem(), "Stores items");
        this.normal(ModBlocks.CREATIVE_FLUID_TANK.asItem(), "Infinite fluid storage and supply");
        this.normal(ModBlocks.FLUID_TANK.asItem(), "Stores fluids");
        this.normal(ModBlocks.LARGE_FLUID_TANK.asItem(), "Stores multiple fluids");
        this.normal(ModBlocks.DRAIN.asItem(), "Transfers fluid vertically, outputting downward and drawing from above");
        this.normal(ModBlocks.REDSTONE_WIRE.asItem(), "Transmit redstone signals more precisely");
        this.normal(ModBlocks.AUTO_ENCHANTING_TABLE.asItem(),
            "Automatically enchant items with experience fluid, primers, or liquid enchantment");
        this.normal(ModBlocks.TRADING_STATION.asItem(), "Trading platform for players and villagers");
        this.normal(
            ModBlocks.CORRUPTED_BEACON.asItem(),
            "Releases the wither power within the beacon, its beam accelerates time flow or causes mutations"
        );
        this.normal(ModBlocks.LARGE_CAKE.asItem(), "A cake, a very big cake. 27 bites, each bite fills you up");
        this.normal(
            ModBlocks.CONFINEMENT_CHAMBER.asItem(),
            "Contains elementary particles and unstable items, keeping them stable"
        );
        this.normal(ModBlocks.CONFINED_TIME_ANVILON.asItem(), "Confinement chamber for time-type Anvilon");
        this.normal(ModBlocks.CONFINED_SPACE_ANVILON.asItem(), "Confinement chamber for space-type Anvilon");
        this.normal(ModBlocks.CONFINED_MASS_ANVILON.asItem(), "Confinement chamber for mass-type Anvilon");
        this.normal(ModBlocks.CONFINED_ENERGY_ANVILON.asItem(), "Confinement chamber for energy-type Anvilon");
        this.normal(
            ModBlocks.CONFINED_NEUTRONIUM_INGOT_BLOCK.asItem(),
            "A confinement chamber containing a Charged Neutronium Ingot"
        );
    }

    private void buildingBlocks() {
        this.normal(ModBlocks.NEUTRON_IRRADIATOR.asItem(),
            "Perform neutron irradiation recipes, absorbs confined anvilons for block procedural process");
        this.normal(ModBlocks.CAKE_BASE_BLOCK.asItem(), "A block of cake base, use a shovel as a spoon to eat it");
        this.normal(ModBlocks.CREAM_BLOCK.asItem(), "A block of cream, use a shovel as a spoon to eat it");
        this.normal(ModBlocks.BERRY_CREAM_BLOCK.asItem(), "A block of berry cream, use a shovel as a spoon to eat it");
        this.normal(ModBlocks.MATCHA_CREAM_BLOCK.asItem(), "A block of matcha cream, use a shovel as a spoon to eat it");
        this.normal(ModBlocks.MATCHA_CAKE_BLOCK.asItem(), "A block of matcha cake, use a shovel as a spoon to eat it");
        this.normal(ModBlocks.COOKIE_BLOCK.asItem(), "A placeable giant cookie!");
        this.normal(ModBlocks.COOKIE_PILLAR.asItem(), "A hollow cookie block!");
        this.normal(ModBlocks.BLACK_WHITE_CHOCOLATE_BLOCK.asItem(),
            "Made by mixing white and dark chocolate, step on it to gain Haste and Jump Boost");
        this.normal(ModItems.SEEDS_PACK.get(), "Open to obtain a random seed or crop");
        this.normal(ModItems.EXP_GEM.get(), "Right-click to extract the EXP contained inside");
        this.normal(ModBlocks.CONTROLLABLE_SAND.asItem(), "Sand that can be controlled by redstone to rise or fall");
        this.normal(ModBlocks.PLYWOOD_BLOCK.asItem(), "Solid wood? Not a chance");
        this.normal(ModBlocks.PLYWOOD_STAIRS.asItem(), "Solid wood? Not a chance");
        this.normal(ModBlocks.PLYWOOD_SLAB.asItem(), "Solid wood? Not a chance");
        this.normal(ModBlocks.ANCIENT_SEA_REEF.asItem(), "A chunk of sea reef – looks like it's hiding some treasure");
        this.normal(ModBlocks.VOID_MATTER_BLOCK.asItem(), "A chunk of void...");
        this.normal(ModBlocks.EXCITED_STATE_VOID_MATTER_BLOCK.asItem(), "A chunk of void... exciting void... comes from a Black Hole");
        this.normal(ModBlocks.CREATIVE_GENERATOR.asItem(), "Provide up to 65536 kW of power, can also be used as a load");
        this.normal(ModItems.COCOA_BUTTER.asItem(), "One hundred percent natural pure cocoa butter!");
        this.shift(ModBlocks.STAMPING_PLATFORM.asItem(),
            "Can be converted to the corresponding mode using a Grindstone, Scaffolding, Iron Trapdoor, or Anvil Hammer");
        this.shift(ModBlocks.CRUSHING_TABLE.asItem(),
            "Can be converted to the corresponding mode using a Grindstone, Scaffolding, Iron Trapdoor, or Anvil Hammer");
        this.shift(ModBlocks.SIFTING_TABLE.asItem(),
            "Can be converted to the corresponding mode using a Grindstone, Scaffolding, Iron Trapdoor, or Anvil Hammer");
        this.shift(ModBlocks.UNPACKING_TABLE.asItem(),
            "Can be converted to the corresponding mode using a Grindstone, Scaffolding, Iron Trapdoor, or Anvil Hammer");
        this.normal(ModBlocks.CHOCOLATE_CREAM_BLOCK.asItem(), "A block of chocolate cream, use a shovel as a spoon to eat it");
        this.normal(ModBlocks.HONEY_CREAM_BLOCK.asItem(), "A block of honey cream, use a shovel as a spoon to eat it");
        this.normal(ModBlocks.CAKE_BLOCK.asItem(), "A block of cream cake, use a shovel as a spoon to eat it");
        this.normal(ModBlocks.BERRY_CAKE_BLOCK.asItem(), "A block of berry cake, use a shovel as a spoon to eat it");
        this.normal(ModBlocks.CHOCOLATE_CAKE_BLOCK.asItem(), "A block of chocolate cake, use a shovel as a spoon to eat it");
        this.normal(ModBlocks.HONEY_CAKE_BLOCK.asItem(), "A block of honey cake, use a shovel as a spoon to eat it");
        this.normal(ModBlocks.CONTROL_VALVE.asItem(), "Controls the type and flow rate of passing fluids and can be locked by redstone");
    }

    private void celestialForging() {
        this.normal(ModBlocks.SPACETIME_SUPERCOMPUTER.asItem(), "Consumes power to run certain time commands");
        this.normal(ModBlocks.CELESTIAL_FORGING_ANVIL_AMPLIFIER.asItem(),
            "Amplifies the Celestial Forging Anvil so it can support larger celestial bodies and megastructures");
        this.normal(ModBlocks.CELESTIAL_FORGING_ANVIL_LOGISTICS_INTERFACE.asItem(),
            "Stores multiple item types, one stack each; switch modes with an Anvil Hammer to output items actively");
        this.normal(ModBlocks.CELESTIAL_FORGING_ANVIL_FLUID_INTERFACE.asItem(),
            "Stores multiple fluids, 80 B each; switch modes with an Anvil Hammer to output fluids actively");
        this.normal(ModBlocks.CELESTIAL_FORGING_ANVIL_LASER_INTERFACE.asItem(),
            "Receives lasers; switch modes with an Anvil Hammer to emit lasers actively");
        this.normal(ModBlocks.CELESTIAL_FORGING_ANVIL_INTERFACE_PLACEHOLDER.asItem(),
            "A decorative, nonfunctional Celestial Forging Anvil interface; right-click it with any of the three functional"
                + " interfaces to replace it");
        this.normal(ModBlocks.CELESTIAL_FORGING_ANVIL_PORTAL.asItem(), "Teleports players and entities between two portals");
        this.normal(ModBlocks.LENS.asItem(), "Use special glass to enchant lasers");
        this.normal(ModItems.CHECK_VALVE.get(), "Allows fluid to flow in only one direction");
        this.normal(
            ModItems.CIVILIZATION_CATALYST.asItem(),
            "Material for building a Monolith Deployer, used in the Celestial Forging Anvil");
        this.normal(
            ModItems.DYSON_SPHERE_COMPONENT.get(),
            "Material for building a Dyson Sphere, used in the Celestial Forging Anvil"
        );
        this.normal(
            ModItems.PENROSE_SPHERE_COMPONENT.get(),
            "Material for building a Penrose Sphere, used in the Celestial Forging Anvil"
        );
        this.normal(
            ModItems.MATTER_DECOMPRESSOR_COMPONENT.get(),
            "Material for building a Matter Decompressor, used in the Celestial Forging Anvil"
        );
        this.normal(
            ModItems.WORMHOLE_STABILIZER_COMPONENT.get(),
            "Material for building a Wormhole Stabilizer, used in the Celestial Forging Anvil"
        );
        this.normal(
            ModItems.STELLAR_RING_COMPONENT.get(),
            "Material for building a Stellar Ring Collider, used in the Celestial Forging Anvil"
        );
        this.normal(
            ModItems.MAGNETAR_COIL_COMPONENT.get(),
            "Material for building a Magnetar Coil, used in the Celestial Forging Anvil"
        );
        this.normal(
            ModItems.STELLAR_EVOLUTION_ACCELERATOR_COMPONENT.get(),
            "Material for building a Stellar Evolution Accelerator, used in the Celestial Forging Anvil"
        );
        this.normal(ModBlocks.LARGE_LASER.asItem(), "Equivalent to 16 lasers, outputs 16 intensity levels of laser, consumes 256 kW");
    }

    private void compression() {
        this.normal(
            ModBlocks.SUGAR_BLOCK.asItem(), """
            A large block of sugar
            Also a piezoelectric crystal, but seems fragile"""
        );
        this.normal(
            ModBlocks.FLINT_BLOCK.asItem(), """
            A large block of flint
            When pushed or pulled by a piston, it creates fire around it if an iron block is nearby"""
        );
        this.normal(
            ModBlocks.GUNPOWER_BLOCK.asItem(), """
            A large block of gunpowder
            If struck by a falling anvil, it explodes and launches the anvil back up to the height it fell from"""
        );
        this.normal(
            ModBlocks.ROTTEN_FLESH_BLOCK.asItem(), """
            A large block of rotten flesh
            It cushions fall damage, but landing on it will make you nauseous for 30 seconds
            Can also be smelted into Netherrack"""
        );
        this.normal(ModBlocks.SINGULARITY_CRYSTAL.asItem(), "A crystal formed of a micro black hole and a micro white hole");
        this.normal(ModItems.LASER_GUN.get(), "Hold right-click to consume power and fire a laser that grows increasingly powerful");
        this.normal(ModItems.CORRUPTED_BEACON_ACTIVATOR.get(), "Hold right-click to consume power and fire a corruption beam");
        this.normal(ModItems.TESLA_GUN.get(), "Hold right-click to consume power and fire chain lightning that bounces between mobs");
        this.normal(ModItems.ANVIL_RAILGUN.get(), "Hold right-click to charge, then release to launch an anvil from your inventory");
        this.normal(ModItems.SPECTRAL_WEAPON_LAUNCHER.get(), "Hold right-click to consume power and fires spectral weapons");
        this.normal(ModItems.SPECTRAL_SLINGSHOT.get(), "Hold right-click to fire spectral weapons");
        this.normal(ModItems.ENERGY_WEAPON_PLATFORM.get(), "640 MFE stored, but will only inherit the result of Energy Weapon Making");
        this.normal(
            ModBlocks.INFINITE_COLLECTOR.asItem(), """
            Generates power by collecting both heat and charge, no upper power limit
            Provides %1$s kW base power, boosted by negative void mass
            Mass thresholds -11/-21/-41 in a %2$sx%2$sx%2$s area yield %3$s/%4$s/%5$s kW"""
        );
        this.normal(ModBlocks.LOAD_MONITOR.asItem(), "Monitor the grid load condition, can output a signal by redstone comparator");
        this.normal(ModBlocks.CHUTE.asItem(), "An advanced Hopper, can transfer a full stack of items at a time");
        this.normal(ModBlocks.MAGNETIC_CHUTE.asItem(), "An advanced Chute, with the ability to transport items vertically");
        this.normal(
            ModBlocks.OVERFLOW_CHUTE.asItem(),
            "An advanced Magnetic Chute, throws items out of the overflow port when the output is blocked"
        );
        this.normal(Items.HEAVY_WEIGHTED_PRESSURE_PLATE, "Output a redstone signal based on the number of entities, also an iron plate");
    }

    private void vanillaAndLogistics() {
        this.normal(Items.LIGHT_WEIGHTED_PRESSURE_PLATE, "Output a redstone signal based on the number of entities, also a gold plate");
        this.normal(Items.CAMPFIRE, "Heating the cauldron above, perform fast cooking recipe");
        this.normal(Items.STONECUTTER, "Breaks the blocks above it when the anvil slams down");
        this.normal(Items.GRINDSTONE, "When facing down, perform block polishing recipes upon being struck by an anvil");
        this.normal(Items.IRON_TRAPDOOR, "Perform unpacking recipes");
        this.normal(Items.SCAFFOLDING, "Perform sifting recipes");

        this.shift(
            ModBlocks.OVERFLOW_CHUTE.asItem(), """
                The output items will be launched with speed
                Right‑click a side face with an Anvil Hammer to open or close it as an overflow port
                Items leave through the output while it can accept them, and are thrown out of the overflow ports once it is blocked
                The input and output faces can never become overflow ports"""
        );
        this.normal(ModBlocks.STORAGE_FLUID_PORT.asItem(),
            "External fluid storage of the Shulker Container or the Hyperdimension Storage Station.");
        this.shift(
            ModBlocks.STORAGE_FLUID_PORT.asItem(), """
                Stores 128 B of a single fluid
                Works even when linked to no storage
                Right-click with a bucket or a bottle to fill or drain it
                Right-click with a Menger Sponge to clear it
                Keeps its fluid when broken""");

        this.shift(
            ModBlocks.CRATE.asItem(), """
            Can contain 2048 unit of items
            Breaking it drops the contents
            When it holds more than 1000 items, hold Shift to break it"""
        );
        this.normal(
            ModBlocks.STORAGE_PORT_CONSOLIDATOR.asItem(), """
                Exposes the contents of connected Storage Ports and Fluid Ports to external logistics
                Attached directly to a Shulker Container or Hyperdimension Storage Station, also relays that storage"""
        );
        this.shift(ModBlocks.STORAGE_PORT_CONSOLIDATOR.asItem(), """
                Exposes the contents of connected storage ports to storage buses
                Attached directly to a storage, exposes it read-only and buffers 32 slots of input
                Buffered items are inserted into the storage over time; breaking it drops the buffer
                Inputs are prioritized into ports with matching filters
                Right-click with a fluid bucket to pour fluid into the corresponding fluid port""");

        this.normal(ModBlocks.STORAGE_PORT.asItem(),
            "External input/output ports of the Shulker Container or the Hyperdimension Storage Station.");
        this.shift(ModBlocks.STORAGE_PORT.asItem(), """
                Right-click with an item to mark the port
                When linked, items go directly into or out of the storage
                Stored items are used before the port's internal items
                The port can hold one stack of marked items internally
                Hold right-click with an Anvil Hammer and move the cursor to clear the mark""");
    }

    private void processingAndFood() {
        this.normal(ModFoodItems.CURSED_GOLDEN_APPLE.get(), """
            Eating teleports:
            Overworld <-> Nether
            End -> respawn point""");
        this.normal(ModBlocks.ITEM_SPLITTER.asItem(), "Evenly splits the stored items among the containers in front");
        this.normal(ModBlocks.EXP_COLLECTOR.asItem(), "Collect nearby EXP orbs and convert them into EXP Fluid");
        this.normal(ModBlocks.GIANT_ANVIL.asItem(), "An extremely huge anvil");
        this.normal(ModBlocks.LARGE_CAULDRON.asItem(), "An extremely huge cauldron");
        this.normal(ModBlocks.STAMPING_PLATFORM.asItem(), "Perform stamping recipes");
        this.normal(ModBlocks.CRUSHING_TABLE.asItem(), "Perform crushing recipes");
        this.normal(ModBlocks.SIFTING_TABLE.asItem(), "Perform sifting recipes");
        this.normal(ModBlocks.UNPACKING_TABLE.asItem(), "Perform unpacking recipes");
        this.normal(
            ModBlocks.JEWEL_CRAFTING_TABLE.asItem(), """
            A crafting station for rare items
            Amulets, Smithing Templates, Music Discs, Trial Keys, Totems, and more"""
        );
        this.normal(ModFoodItems.CHOCOLATE.get(), "Tasty chocolate made with real cocoa butter, eat a bite to gain Speed");
        this.normal(ModFoodItems.BLACK_CHOCOLATE.get(), "Tasty dark chocolate made with real cocoa butter, eat a bite to gain Haste");
        this.normal(ModFoodItems.WHITE_CHOCOLATE.get(), "Tasty white chocolate made with real cocoa butter, eat a bite to gain Jump Boost");
        this.normal(ModBlocks.CHOCOLATE_BLOCK.asItem(), "Made by real cocoa butter, step on it to gain Speed");
        this.normal(ModBlocks.CHOCOLATE_SLAB.asItem(), "Made by real cocoa butter, step on it to gain Speed");
        this.normal(ModBlocks.CHOCOLATE_STAIRS.asItem(), "Made by real cocoa butter, step on them to gain Speed");
        this.normal(ModBlocks.BLACK_CHOCOLATE_BLOCK.asItem(), "Made by real cocoa butter, step on it to gain Haste");
        this.normal(ModBlocks.BLACK_CHOCOLATE_SLAB.asItem(), "Made by real cocoa butter, step on it to gain Haste");
        this.normal(ModBlocks.BLACK_CHOCOLATE_STAIRS.asItem(), "Made by real cocoa butter, step on it to gain Haste");
        this.normal(ModBlocks.WHITE_CHOCOLATE_BLOCK.asItem(), "Made by real cocoa butter, step on it to gain Jump Boost");
        this.normal(ModBlocks.WHITE_CHOCOLATE_SLAB.asItem(), "Made by real cocoa butter, step on it to gain Jump Boost");
        this.normal(ModBlocks.WHITE_CHOCOLATE_STAIRS.asItem(), "Made by real cocoa butter, step on them to gain Jump Boost");
    }

    private void machineDetails() {
        this.shift(
            ModBlocks.ITEM_SPLITTER.asItem(), """
                Holds 16 slots of items
                Evenly splits its contents among the containers lined up in front
                With no container in front, let a falling anvil strike it
                The fall height decides how many shares are made, thrown past obstacles up to 16 blocks ahead
                Always divides strictly, the remainder stays inside"""
        );
        this.shift(
            ModBlocks.GIANT_ANVIL.asItem(), """
            Can be used for Multiblock Crafting and Multiblock Conversion
            Works with ground blocks to trigger Ground Shaking
            Can also perform crafting actions with a Giant Cauldron"""
        );
        this.shift(
            ModBlocks.LARGE_CAULDRON.asItem(), """
            Can perform all cauldron crafting recipes
            Compatible with multiple processing types via different base blocks
            Can store multiple fluids"""
        );
        this.shift(
            ModBlocks.FLUID_TANK.asItem(), """
            Stores 16B of fluids
            Menger Sponges expand it to 12800B and make it infinite when full
            Can interact with Dispensers for fluid transfer"""
        );
        this.shift(
            ModBlocks.LARGE_FLUID_TANK.asItem(), """
            Stores 512B shared by any number of fluids
            Menger Sponges unlock unlimited total storage
            Can store multiple fluids, each type of fluid that reaches 12800B will be converted to infinite
            Can interact with Dispensers for fluid transfer"""
        );

        this.shift(
            ModItems.LASER_GUN.get(), """
                The laser damages mobs and can also mine blocks
                Charging longer increases damage, but watch out for overheating!
                Enchanting the laser gun alters its beam behavior"""
        );
        this.shift(
            ModItems.CORRUPTED_BEACON_ACTIVATOR.get(), """
                Fires a beam of corruption that pierces through targets, dealing damage and inflicting Wither
                It passes through glass and does not convert mobs
                Enchanting the Corrupted Beacon Exciter boosts the beam's damage"""
        );
        this.shift(
            ModItems.TESLA_GUN.get(), """
                Fires chain lightning that arcs between up to 4 mobs, dealing reduced damage with each bounce
                The lightning can convert mobs, and lightning rods will also be targeted
                Each strike is followed by a cooldown, which can be shortened by enchanting the Tesla Gun"""
        );
    }

    private void equipmentDetails() {
        this.shift(
            ModItems.ANVIL_RAILGUN.get(), """
                Uses the anvils in your inventory as ammo, no loading needed
                Hold right-click to charge, then release to launch an anvil
                Longer charging results in higher speed and damage
                Quick Charge shortens the charge time by 10% per level
                A real anvil explodes when it hits a block above the impact speed threshold
                At the default threshold, a fully charged Power VIII shot can explode at close range"""
        );
        this.shift(
            ModItems.SPECTRAL_WEAPON_LAUNCHER.get(), """
            Hold right-click to load your offhand weapon into the Spectral Weapon Launcher
            Once loaded, right-click again to fire a spectral copy of that weapon, dealing damage
            Each shot has a cooldown, which can be reduced by enchanting the launcher"""
        );
        this.shift(
            ModItems.SPECTRAL_SLINGSHOT.get(), """
                Hold right-click to load your offhand weapon into the Spectral Slingshot
                Once loaded, right-click again to fire a spectral copy of that weapon, dealing damage"""
        );
        this.shift(
            ModItems.ENERGY_WEAPON_PLATFORM.get(), """
                640 MFE stored, but will only inherit the result of Energy Weapon Making
                Can be crafted with different materials to create various energy weapons
                Consumes capacitors to restore power"""
        );

        this.shift(
            ModItems.CHECK_VALVE.get(), """
                When holding a check valve, right-click one end of a pipe to convert that end into a check valve
                Can remove check valve by right-clicking it while holding a check valve, or with an empty hand
                Supplying a redstone signal reverses the flow direction of the check valve"""
        );
        this.shift(
            ModBlocks.CELESTIAL_FORGING_ANVIL.asItem(), """
                Place an anvil to determine celestial parameters
                Once a suitable celestial body is found, lock it to build a megastructure
                Unlocking the celestial body will destroy the megastructure
                Different megastructures serve different purposes — check the megastructure button for details""");
        this.shift(
            ModBlocks.SPECTRAL_ANVIL.asItem(), """
                When the upper magnet is demagnetized, a phantom shadow is created and falls downward
                It can pass through transparent blocks, and no matter the actual height, the impact is always treated as a 2‑block fall"""
        );
        this.shift(
            ModBlocks.BLOCK_PLACER.asItem(), """
                When powered by redstone, this block places a block in front of it
                If struck by a falling anvil, the placement distance increases — the farther the anvil falls, the farther the block is placed
                No internal inventory and must obtain blocks from dropped items or container inventories behind it"""
        );
        this.shift(
            ModBlocks.SMART_BLOCK_PLACER.asItem(), """
                Advanced block placer with 5x5x5 placement area, configurable via GUI
                Supports pickup mode (from containers or drops) and move mode (direct block movement)
                Requires power supply, consumes %s
                Put Structure Disk to enable Blue Print Mode, consumes %s"""
        );
        this.shift(
            ModBlocks.STRUCTURE_SCANNER.asItem(), """
                Can store structures in Structure Disk and be used in the blueprint mode of Smart Block Placer
                Maximum can store 16×16×16 structure
                When powered by redstone, it will automatically scans and stores structures"""
        );
    }

    private void logisticsDetails() {
        this.shift(
            ModBlocks.FISH_TANK.asItem(), """
                Wearing it on your head provides a temporary underwater breathing effect
                Right-click the top with an item in hand to place the item inside
                Right-click the lower part of the fish tank with a tropical fish bucket in hand to release the tropical fish
                Can interact with Dispensers for fluid transfer"""
        );
        this.shift(
            ModBlocks.BLOCK_DEVOURER.asItem(), """
                When powered by redstone, this block instantly breaks a 3×3 area of blocks in front of it
                If struck by a falling anvil, the breaking range increases — the farther the anvil falls, the larger the area it destroys
                No internal inventory, outputs items behind it — into containers, as dropped items, or at the break location if blocked
                Base world blocks such as stone, dirt, and deepslate drop only small amounts"""
        );
        this.shift(
            ModBlocks.INDUCTION_LIGHT.asItem(), """
                Provides lighting with a power consumption of 1 kW
                Right‑click with Redstone to switch to Growth Acceleration Mode
                Right‑click with Glowstone to switch to Anti‑Monster Spawning Mode
                Right‑click with Void Matter to switch to Anti‑Animal Spawning Mode
                All three special modes consume 16 kW of power"""
        );
        this.shift(
            ModBlocks.HELIOSTATS.asItem(), """
                Right‑click a Netherite Block or Tungsten Block with the handheld heliostat to set target block
                After placing the heliostat, it will heat the targeted block during the day, as well as the blocks above it
                Right‑click a targeted heliostat to inherit its target"""
        );
        this.shift(
            ModBlocks.OVERSEER.asItem(),
            "Chunk loader that works on suitable pyramid-shaped base, higher base layers provide a larger maximum load range"
                + " (max 4 layers, 9x9 range), different base blocks provide different effects"
        );
        this.shift(ModBlocks.PUMP.asItem(), """
            Provides 10 blocks of headlift on both input and output sides (including the pump itself)
            Also functions as check valve, allowing liquid to flow through only in the pump's direction
            A redstone signal disables the pump""");
        this.shift(
            ModBlocks.CREATIVE_CRATE.asItem(), """
                Provides infinite items of a set type: place items inside to configure
                Items will not be consumed when taken out
                Destroys all input items when no item is configured
                Creative players left-click to clear the configuration
                Survival players left-click to take out items"""
        );
        this.shift(
            ModBlocks.CREATIVE_FLUID_TANK.asItem(), """
                Provides infinite fluid of a set type: fill fluid inside to configure
                Fluid will not be consumed when extracted
                Destroys all input fluid when no fluid is configured"""
        );
        this.shift(
            ModBlocks.SPACETIME_SUPERCOMPUTER.asItem(), """
                Executes commands stored in the supercomputer on a timer
                Each execution consumes power from the grid
                Acts as the computational core of the Celestial Forging Anvil"""
        );
        this.shift(
            ModBlocks.CELESTIAL_FORGING_ANVIL_PORTAL.asItem(), """
                Teleports players and entities between two portals
                Connected Celestial Forging Anvil wormholes can link two portals facing the same direction"""
        );
    }

    private void processingDetails() {
        this.shift(
            ModBlocks.DRAIN.asItem(), """
                Draining: when more than 1 B is stored and there is space below, outputs fluid downward and fills the entire space from the bottom up
                Suction: when less than 3 B is stored and the same fluid is above, draws fluid from above and can empty the entire space above
                Does not interact with fluid at the same height; fluid can be stored for free only when it forms an infinite source"""
        );
        this.shift(
            ModBlocks.REDSTONE_WIRE.asItem(), """
                It can be attached to any full face of a block,
                only inputs and outputs redstone signals at its breaks (ends)
                The redstone signal level does not decay within the wire,
                and the wire will not output the signal received from redstone dust back to redstone dust
                With wire in hand, right-click an end to extend or retract it
                Right-click the top of the wire or an empty spot on the same face to change its direction"""
        );
        this.shift(
            ModBlocks.AUTO_ENCHANTING_TABLE.asItem(), """
            Automatically enchants items with power from the grid
            Random mode: consumes experience fluid, enchants based on nearby bookshelf level (16 kW)
            Primer mode: uses a primer to list selectable enchantments, consumes experience fluid (64 kW)
            Liquid enchantment mode: consumes enchanted liquid enchantment to apply a chosen enchantment up to level 15 (64 kW plus 64 kW per existing enchantment)
            Redstone signal pauses the machine"""
        );
        this.shift(
            ModBlocks.TRADING_STATION.asItem(), """
                Can be set to trade with players or villagers
                Villagers will actively trade with stations that have valid offers and fair prices
                Has 12 slots for temporary item storage"""
        );
        this.shift(
            ModBlocks.CHUTE.asItem(), """
                Can set item filter
                Shift and left‑click a slot to disable it
                Use scroll wheel to set slot stack limit
                Multiple Chutes connected turn into a Simple Chute
                Simple Chute has only one slot and cannot be locked by redstone"""
        );
        this.shift(
            ModBlocks.MAGNETIC_CHUTE.asItem(), """
                The output items will be launched with speed
                Can set item filter
                Shift and left‑click a slot to disable it
                Use scroll wheel to set slot stack limit
                Multiple Magnetic Chutes connected turn into a Simple Magnetic Chute
                Simple Magnetic Chute has only one slot and cannot be locked by redstone"""
        );
    }

    private void toolDetails() {
        this.shift(
            ModItems.DRAGON_ROD.asItem(),
            "Portable block devourer, left-click to mine, right-click to adjust range, larger range costs more durability"
        );
        this.shift(
            ModItems.EMBER_DRAGON_ROD.asItem(),
            "Portable block devourer, left-click to mine, right-click to adjust range, larger range costs more durability"
        );
        this.shift(
            ModItems.FROST_DRAGON_ROD.asItem(),
            "Portable block devourer, left-click to mine, right-click to adjust range, larger range costs more durability"
        );
        this.shift(
            ModItems.ROYAL_DRAGON_ROD.asItem(),
            "Portable block devourer, left-click to mine, right-click to adjust range, larger range costs more durability"
        );
        this.shift(
            ModItems.TRANSCENDENCE_DRAGON_ROD.asItem(),
            "Portable block devourer, left-click to mine, right-click to adjust range, larger range costs more durability"
        );
        this.shift(
            ModItems.PILL_BOX.asItem(),
            "Store pills, right-click to take one pill each, and press [%s] to use them in the inventory"
        );
        this.shift(
            ModItems.AMULET_BOX.asItem(), """
                Stores multiple active amulets or totems
                Right click to store the Totems of Undying on your inventory, and shift-right-click to retrieve the totems;
                When holding, consume the totems in the box when needed, and after consuming the totem, you may receive a secret gift"""
        );
    }
}
