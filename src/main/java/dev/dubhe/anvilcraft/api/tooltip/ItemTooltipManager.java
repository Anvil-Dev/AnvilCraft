package dev.dubhe.anvilcraft.api.tooltip;

import com.google.common.collect.Maps;
import dev.anvilcraft.lib.v2.util.ListUtil;
import dev.anvilcraft.lib.v2.util.Util;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.block.PowerConverterBigBlock;
import dev.dubhe.anvilcraft.block.PowerConverterExtremelyBigBlock;
import dev.dubhe.anvilcraft.block.PowerConverterMiddleBlock;
import dev.dubhe.anvilcraft.block.PowerConverterSmallBlock;
import dev.dubhe.anvilcraft.block.PowerConverterSuperBigBlock;
import dev.dubhe.anvilcraft.block.entity.SmartBlockPlacerBlockEntity;
import dev.dubhe.anvilcraft.block.entity.SmartBlockPlacerBlockEntity.TargetMode;
import dev.dubhe.anvilcraft.block.state.Color;
import dev.dubhe.anvilcraft.client.init.ModKeyMappings;
import dev.dubhe.anvilcraft.client.rpc.StorageClientStub;
import dev.dubhe.anvilcraft.init.block.ModBlocks;
import dev.dubhe.anvilcraft.init.item.ModComponents;
import dev.dubhe.anvilcraft.init.item.ModFoodItems;
import dev.dubhe.anvilcraft.init.item.ModItemTags;
import dev.dubhe.anvilcraft.init.item.ModItems;
import dev.dubhe.anvilcraft.inventory.tooltip.StorageTooltip;
import dev.dubhe.anvilcraft.item.EquipmentArmorItem;
import dev.dubhe.anvilcraft.item.property.component.StorageRef;
import dev.dubhe.anvilcraft.rpc.StorageServerStub;
import dev.dubhe.anvilcraft.util.TooltipUtil;
import dev.dubhe.anvilcraft.util.UnitUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public class ItemTooltipManager {

    private static final Map<Item, String> NORMAL = Maps.newHashMap();
    private static final Map<Item, String> SHIFT = Maps.newHashMap();
    private static final Map<Item, Supplier<?>[]> NORMAL_ARGUMENTS = Maps.newHashMap();
    private static final Map<Item, Supplier<?>[]> SHIFT_ARGUMENTS = Maps.newHashMap();
    private static final Map<UUID, StorageServerStub.StorageUsage> STORAGE_USAGE = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> STORAGE_USAGE_TIMES = new ConcurrentHashMap<>();
    private static final Set<UUID> STORAGE_USAGE_PENDING = ConcurrentHashMap.newKeySet();
    private static final long STORAGE_USAGE_REFRESH_INTERVAL = 2000L;

    static {
        final String breathing = "Supplies oxygen underwater and in vacuum\nRemoves underwater mining penalties";
        final String pockets = "%s pocket slots\nUse the pocket key to swap with your offhand\nEmpty pockets before removing leggings";
        final String boots = "Immune to fall damage\nHold sneak to charge a jump, up to 4 blocks height";
        final String clearVision = "Clear vision in all fluids";
        final String endermanProtection = "Endermen remain calm when stared at";
        final String fullSuit = "\nFull suit: immune to environmental damage except the void; prevents falling into the void";
        ItemTooltipManager.NORMAL.put(ModItems.BREATHING_HELMET.get(), breathing);
        ItemTooltipManager.NORMAL.put(ModItems.POCKETS_LEGGINGS.get(), pockets.formatted(ModItems.POCKETS_LEGGINGS.get().getPocketCount()));
        ItemTooltipManager.NORMAL.put(ModItems.BUFFER_BOOTS.get(), boots);
        ItemTooltipManager.NORMAL.put(
            ModItems.WEATHERPROOF_SPACESUIT_HELMET.get(),
            String.join("\n", breathing, clearVision, endermanProtection, "%s") + fullSuit
        );
        Supplier<?>[] wshNormalArgs = {() -> Component.translatable("effect.minecraft.night_vision")};
        ItemTooltipManager.NORMAL_ARGUMENTS.put(ModItems.WEATHERPROOF_SPACESUIT_HELMET.get(), wshNormalArgs);
        ItemTooltipManager.NORMAL.put(
            ModItems.WEATHERPROOF_SPACESUIT_CHESTPLATE.get(),
            "Uses 100 kFE per second\nRechargeable from grids or capacitors" + fullSuit
        );
        ItemTooltipManager.NORMAL.put(
            ModItems.WEATHERPROOF_SPACESUIT_LEGGINGS.get(),
            pockets.formatted(ModItems.WEATHERPROOF_SPACESUIT_LEGGINGS.get().getPocketCount()) + fullSuit
        );
        ItemTooltipManager.NORMAL.put(
            ModItems.WEATHERPROOF_SPACESUIT_BOOTS.get(),
            boots + "\nWalk on still fluid surfaces; sneak to submerge, hold sneak to descend faster" + fullSuit
        );
        Supplier<?>[] switchToolModeNormalArgs = {() -> Component.keybind("key.anvilcraft.switch_tool_mode")};
        for (Item item : List.of(
            ModItems.FROST_METAL_HEAVY_HALBERD.get(),
            ModItems.EMBER_METAL_HEAVY_HALBERD.get(),
            ModItems.TRANSCENDENCE_HEAVY_HALBERD.get()
        )) {
            ItemTooltipManager.NORMAL.put(item, "Press [%s] to switch modes");
            ItemTooltipManager.NORMAL_ARGUMENTS.put(item, switchToolModeNormalArgs);
        }
        for (Item item : List.of(
            ModItems.FROST_METAL_RESONATOR.get(),
            ModItems.EMBER_METAL_RESONATOR.get(),
            ModItems.TRANSCENDENCE_RESONATOR.get()
        )) {
            ItemTooltipManager.NORMAL.put(
                item,
                "Hold [%s] to change modes. Auto mode supports all tools"
                + " and can “resonance‑mine” most blocks when holding right‑click"
            );
            ItemTooltipManager.NORMAL_ARGUMENTS.put(item, switchToolModeNormalArgs);
        }
        ItemTooltipManager.NORMAL.put(ModBlocks.POWER_CONVERTER_SMALL.asItem(), "Convert power into FE, consumes %d kW");
        Supplier<?>[] pcSmallNormalArgs = {() -> PowerConverterSmallBlock.INPUT_TIME};
        ItemTooltipManager.NORMAL_ARGUMENTS.put(ModBlocks.POWER_CONVERTER_SMALL.asItem(), pcSmallNormalArgs);
        ItemTooltipManager.NORMAL.put(ModBlocks.POWER_CONVERTER_MIDDLE.asItem(), "Convert power into FE, consumes %d kW");
        Supplier<?>[] pcMiddleNormalArgs = {() -> PowerConverterMiddleBlock.INPUT_TIME};
        ItemTooltipManager.NORMAL_ARGUMENTS.put(ModBlocks.POWER_CONVERTER_MIDDLE.asItem(), pcMiddleNormalArgs);
        ItemTooltipManager.NORMAL.put(ModBlocks.POWER_CONVERTER_BIG.asItem(), "Convert power into FE, consumes %d kW");
        Supplier<?>[] pcBigNormalArgs = {() -> PowerConverterBigBlock.INPUT_TIME};
        ItemTooltipManager.NORMAL_ARGUMENTS.put(ModBlocks.POWER_CONVERTER_BIG.asItem(), pcBigNormalArgs);
        ItemTooltipManager.NORMAL.put(ModBlocks.POWER_CONVERTER_SUPER_BIG.asItem(), "Convert power into FE, consumes %d kW");
        Supplier<?>[] pcSuperBigNormalArgs = {() -> PowerConverterSuperBigBlock.INPUT_TIME};
        ItemTooltipManager.NORMAL_ARGUMENTS.put(ModBlocks.POWER_CONVERTER_SUPER_BIG.asItem(), pcSuperBigNormalArgs);
        ItemTooltipManager.NORMAL.put(ModBlocks.POWER_CONVERTER_EXTREMELY_BIG.asItem(), "Convert power into FE, consumes %d kW");
        Supplier<?>[] pcExtremelyBigNormalArgs = {() -> PowerConverterExtremelyBigBlock.INPUT_TIME};
        ItemTooltipManager.NORMAL_ARGUMENTS.put(ModBlocks.POWER_CONVERTER_EXTREMELY_BIG.asItem(), pcExtremelyBigNormalArgs);
        ItemTooltipManager.SHIFT.put(
            ModBlocks.LENS.asItem(), """
                                     Royal (cyan): drops raw ore blocks instead of raw materials, including Core Shard Ore and Void Stone
                                     Frost (light blue): drops Experience Gems instead of ores, 10% chance per mined block; Core Shard Ore and Void Stone also convert to EXP
                                     Ember (yellow): drops smelted results directly; Core Shard Ore and Void Stone have no smelted form and remain unchanged"""
        );
        ItemTooltipManager.NORMAL.put(
            ModItems.BUILDING_ROD.get(),
            "Place blocks in bulk and build blueprints quickly; increases reach while carried"
        );
        ItemTooltipManager.NORMAL.put(ModItems.MAGNET.get(), "Attract surrounding items when use");
        ItemTooltipManager.NORMAL.put(ModItems.GEODE.get(), "Find the surrounding Amethyst Geode when using it");
        ItemTooltipManager.NORMAL.put(ModItems.ANVIL_HAMMER.get(), "It's a hammer, an anvil, a wrench, goggles, and a mace");
        ItemTooltipManager.NORMAL.put(ModItems.ROYAL_ANVIL_HAMMER.get(), "It's a hammer, an anvil, a wrench, goggles, and a mace");
        ItemTooltipManager.NORMAL.put(ModItems.EMBER_ANVIL_HAMMER.get(), "It's a hammer, an anvil, a wrench, goggles, and a mace");
        ItemTooltipManager.NORMAL.put(ModItems.FROST_ANVIL_HAMMER.get(), "It's a hammer, an anvil, a wrench, goggles, and a mace");
        ItemTooltipManager.NORMAL.put(ModItems.TRANSCENDENCE_ANVIL_HAMMER.get(), "It's a hammer, an anvil, a wrench, goggles, and a mace");
        ItemTooltipManager.NORMAL.put(ModBlocks.CURSED_GOLD_BLOCK.asItem(), """
            Carriers will be cursed
            Reduce 1 level of Ench Power""");
        ItemTooltipManager.NORMAL.put(ModItems.CURSED_GOLD_INGOT.get(), "Carriers will be cursed");
        ItemTooltipManager.NORMAL.put(ModItems.CURSED_GOLD_NUGGET.get(), "Carriers will be cursed");
        ItemTooltipManager.NORMAL.put(ModBlocks.ENCHANTED_GOLD_BLOCK.asItem(), "Carrying enchanted gold cancels cursed gold debuffs");
        ItemTooltipManager.NORMAL.put(
            ModItems.ENCHANTED_GOLD_INGOT.get(), """
                                                 Carrying enchanted gold cancels cursed gold debuffs
                                                 Piglins barter with it four times"""
        );
        ItemTooltipManager.NORMAL.put(ModItems.ENCHANTED_GOLD_NUGGET.get(), "Carrying enchanted gold cancels cursed gold debuffs");
        ItemTooltipManager.NORMAL.put(
            ModFoodItems.CURSED_GOLDEN_APPLE.get(), """
                                                    Eating teleports:
                                                    Overworld <-> Nether
                                                    End -> respawn point"""
        );
        ItemTooltipManager.NORMAL.put(ModItems.TOPAZ.get(), "Containing the power of lightning");
        ItemTooltipManager.NORMAL.put(ModItems.RUBY.get(), "Containing the power of fire");
        ItemTooltipManager.NORMAL.put(ModItems.SAPPHIRE.get(), "Containing the power of frost");
        ItemTooltipManager.NORMAL.put(ModBlocks.RESIN_BLOCK.asItem(), "Use to capture friendly or weak hostile creatures LivingEntity");
        ItemTooltipManager.NORMAL.put(ModBlocks.CRAB_TRAP.asItem(), "Placing it in the water to help you catch aquatic products");
        ItemTooltipManager.NORMAL.put(ModItems.CRAB_CLAW.get(), "Increase touch length when holding");
        ItemTooltipManager.NORMAL.put(ModItems.CEMENT_BUCKETS.get(Color.GRAY).get(), """
                    Engineering’s irreplaceable cornerstone
                    Flows downward along terrain and gradually spreads out
                    Dries and hardens into the corresponding concrete block"""
        );
        for (Color color : Color.values()) {
            if (color != Color.GRAY) {
                ItemTooltipManager.NORMAL.put(ModItems.CEMENT_BUCKETS.get(color).get(), """
                    Engineering’s irreplaceable cornerstone
                    Produced by dyeing Gray Cement
                    Flows downward along terrain and gradually spreads out
                    Dries and hardens into the corresponding concrete block""");
            }
        }
        ItemTooltipManager.NORMAL.put(
            ModBlocks.ROYAL_ANVIL.asItem(), """
                                            Never triggers Too Expensive
                                            Explosion proof, does not degrade from falling"""
        );
        ItemTooltipManager.NORMAL.put(ModBlocks.ROYAL_GRINDSTONE.asItem(), "Removes curses and repair costs, Explosion proof");
        ItemTooltipManager.NORMAL.put(ModBlocks.ROYAL_SMITHING_TABLE.asItem(), "Does not consume Smithing Templates, Explosion proof");
        ItemTooltipManager.NORMAL.put(
            ModBlocks.TRANSCENDENCE_SMITHING_TABLE.asItem(), """
                Performs all smithing operations with no templates required
                Explosion, Wither and Ender Dragon proof"""
        );
        ItemTooltipManager.NORMAL.put(ModBlocks.HEATER.asItem(), "Heating the block above, consumes 16 kW");
        ItemTooltipManager.NORMAL.put(
            ModBlocks.BURNING_HEATER.asItem(), """
                                               Consume fuel to heat the block above
                                               Each crafting consumes 240 seconds of burn time"""
        );
        ItemTooltipManager.NORMAL.put(ModBlocks.TRANSMISSION_POLE.asItem(), "Build a power grid with a transmission length of 8");
        ItemTooltipManager.NORMAL.put(ModBlocks.CHARGE_COLLECTOR.asItem(), "Collecting charges to generate power");
        ItemTooltipManager.NORMAL.put(ModBlocks.FE_COLLECTOR.asItem(), "Collecting FE to generate power");
        ItemTooltipManager.NORMAL.put(ModBlocks.PIEZOELECTRIC_CRYSTAL.asItem(), "Charge generated by an anvil fall on it");
        ItemTooltipManager.NORMAL.put(
            ModBlocks.MAGNET_BLOCK.asItem(),
            "Attracting the anvil below, when pushed and pulled by the piston, causes adjacent copper blocks to generate charges"
        );
        ItemTooltipManager.NORMAL.put(
            ModBlocks.HOLLOW_MAGNET_BLOCK.asItem(),
            "Attracting the anvil below, when pushed and pulled by the piston, causes adjacent copper blocks to generate charges"
        );
        ItemTooltipManager.NORMAL.put(
            ModBlocks.FERRITE_CORE_MAGNET_BLOCK.asItem(),
            "Attracting the anvil below, when pushed and pulled by the piston, causes adjacent copper blocks to generate charges"
        );
        ItemTooltipManager.NORMAL.put(
            ModBlocks.BATCH_CRAFTER.asItem(),
            "Received a redstone signal and crafted all internal items at once, with a power consumption of 4 kW"
        );
        ItemTooltipManager.NORMAL.put(
            ModBlocks.BATCH_CUTTER.asItem(),
            "Received a redstone signal and cut all internal items at once, with a power consumption of 4 kW"
        );
        ItemTooltipManager.NORMAL.put(ModItems.ROYAL_STEEL_INGOT.get(), "A piece of iron infused with gem magic");
        ItemTooltipManager.NORMAL.put(
            ModBlocks.ROYAL_STEEL_BLOCK.asItem(),
            "A large block of iron infused with gem magic, Explosion proof"
        );
        ItemTooltipManager.NORMAL.put(ModBlocks.SMOOTH_ROYAL_STEEL_BLOCK.asItem(), "Royal Steel decorative block, Explosion proof");
        ItemTooltipManager.NORMAL.put(ModBlocks.CUT_ROYAL_STEEL_BLOCK.asItem(), "Royal Steel decorative block, Explosion proof");
        ItemTooltipManager.NORMAL.put(ModBlocks.CUT_ROYAL_STEEL_PILLAR.asItem(), "Royal Steel decorative block, Explosion proof");
        ItemTooltipManager.NORMAL.put(ModBlocks.CUT_ROYAL_STEEL_STAIRS.asItem(), "Royal Steel decorative block, Explosion proof");
        ItemTooltipManager.NORMAL.put(ModBlocks.CUT_ROYAL_STEEL_SLAB.asItem(), "Royal Steel decorative block, Explosion proof");
        ItemTooltipManager.NORMAL.put(
            ModBlocks.TEMPERING_GLASS.asItem(),
            "Royal Steel glass, Explosion proof, No tools required on collect"
        );
        ItemTooltipManager.NORMAL.put(ModBlocks.REMOTE_TRANSMISSION_POLE.asItem(), "Build a power grid with a transmission length of 16");
        ItemTooltipManager.NORMAL.put(ModBlocks.HEAVY_IRON_BLOCK.asItem(), "Heavy Iron block, highly compressed iron, Explosion proof");
        ItemTooltipManager.NORMAL.put(ModBlocks.POLISHED_HEAVY_IRON_BLOCK.asItem(), "Heavy Iron decorative block, Explosion proof");
        ItemTooltipManager.NORMAL.put(ModBlocks.POLISHED_HEAVY_IRON_SLAB.asItem(), "Heavy Iron decorative block, Explosion proof");
        ItemTooltipManager.NORMAL.put(ModBlocks.POLISHED_HEAVY_IRON_STAIRS.asItem(), "Heavy Iron decorative block, Explosion proof");
        ItemTooltipManager.NORMAL.put(ModBlocks.CUT_HEAVY_IRON_BLOCK.asItem(), "Heavy Iron decorative block, Explosion proof");
        ItemTooltipManager.NORMAL.put(ModBlocks.CUT_HEAVY_IRON_SLAB.asItem(), "Heavy Iron decorative block, Explosion proof");
        ItemTooltipManager.NORMAL.put(ModBlocks.CUT_HEAVY_IRON_STAIRS.asItem(), "Heavy Iron decorative block, Explosion proof");
        ItemTooltipManager.NORMAL.put(ModBlocks.HEAVY_IRON_PLATE.asItem(), "Heavy Iron decorative block, Explosion proof");
        ItemTooltipManager.NORMAL.put(ModBlocks.HEAVY_IRON_COLUMN.asItem(), "Heavy Iron decorative block, Explosion proof");
        ItemTooltipManager.NORMAL.put(ModBlocks.HEAVY_IRON_BEAM.asItem(), "Heavy Iron decorative block, Explosion proof");
        ItemTooltipManager.NORMAL.put(ModBlocks.HEAVY_IRON_WALL.asItem(), "Heavy Iron decorative block, Explosion proof");
        ItemTooltipManager.NORMAL.put(ModBlocks.HEAVY_IRON_DOOR.asItem(), "Heavy Iron door, Explosion proof");
        ItemTooltipManager.NORMAL.put(ModBlocks.HEAVY_IRON_TRAPDOOR.asItem(), "Heavy Iron trapdoor, Explosion proof");
        ItemTooltipManager.NORMAL.put(
            ModBlocks.ITEM_COLLECTOR.asItem(),
            "Adjust power consumption based on range and cooling, from 2kW to 32kW"
        );
        ItemTooltipManager.NORMAL.put(
            ModBlocks.EMBER_ANVIL.asItem(), """
                                            Enhanced compatibility with a soul seemingly hidden deep within
                                            Anvil Looting can obtain player-only drops
                                            Wither proof, does not degrade from falling"""
        );
        ItemTooltipManager.NORMAL.put(ModBlocks.EMBER_GRINDSTONE.asItem(), "Extracts enchantments onto books, Wither proof");
        ItemTooltipManager.NORMAL.put(ModBlocks.EMBER_SMITHING_TABLE.asItem(), "All-in-one combination smithing, Wither proof");
        ItemTooltipManager.NORMAL.put(
            ModBlocks.EMBER_METAL_BLOCK.asItem(),
            "A large block of heat-resistant Netherite tempered in fire for eons, Wither proof"
        );
        ItemTooltipManager.NORMAL.put(ModBlocks.EMBER_GLASS.asItem(), "Ember Metal glass, Wither proof, No tools required on collect");
        ItemTooltipManager.NORMAL.put(ModBlocks.CUT_EMBER_METAL_BLOCK.asItem(), "Ember Metal decorative block, Wither proof");
        ItemTooltipManager.NORMAL.put(ModBlocks.CUT_EMBER_METAL_PILLAR.asItem(), "Ember Metal decorative block, Wither proof");
        ItemTooltipManager.NORMAL.put(ModBlocks.CUT_EMBER_METAL_SLAB.asItem(), "Ember Metal decorative block, Wither proof");
        ItemTooltipManager.NORMAL.put(ModBlocks.CUT_EMBER_METAL_STAIRS.asItem(), "Ember Metal decorative block, Wither proof");
        ItemTooltipManager.NORMAL.put(
            ModItems.TRANSCENDIUM_INGOT.get(),
            "A piece of strong-interaction matter sustained by magic, immune to most forms of destruction"
        );
        ItemTooltipManager.NORMAL.put(
            ModBlocks.TRANSCENDIUM_BLOCK.asItem(),
            "A large block of strong-interaction matter sustained by magic, immune to most forms of destruction"
        );
        ItemTooltipManager.NORMAL.put(
            ModBlocks.OVERHEATED_EMBER_METAL_BLOCK.asItem(), """
                                                             Extreme heat has broken its mass-energy balance; injecting mass will transform it into Transcendium
                                                             May degrade into Netherite upon cooling"""
        );
        ItemTooltipManager.NORMAL.put(
            ModBlocks.EMBER_DECO_BLOCK.asItem(),
            "Ember Metal decorative block, low content, not explosion proof"
        );
        ItemTooltipManager.NORMAL.put(
            ModBlocks.EMBER_DECO_OUTLINE.asItem(),
            "Ember Metal decorative block, low content, not explosion proof"
        );
        ItemTooltipManager.NORMAL.put(ModItems.EMBER_METAL_INGOT.get(), "A piece of heat-resistant Netherite tempered in fire for eons");
        ItemTooltipManager.NORMAL.put(
            ModItems.FROST_METAL_INGOT.get(),
            "A piece of cold-resistant Royal Steel tempered in extreme cold for eons"
        );
        ItemTooltipManager.NORMAL.put(ModItems.MAGNET_INGOT.get(), "A piece of magnetized iron");
        ItemTooltipManager.NORMAL.put(ModItems.TUNGSTEN_INGOT.get(), "A piece of heat-resistant, dense metal, material for Ancient Debris");
        ItemTooltipManager.NORMAL.put(
            ModBlocks.TUNGSTEN_BLOCK.asItem(),
            "A large block of heat-resistant, dense metal that can be heated to extreme temperatures"
        );
        ItemTooltipManager.NORMAL.put(ModItems.TITANIUM_INGOT.get(), "A piece of strong, lightweight metal");
        ItemTooltipManager.NORMAL.put(ModBlocks.TITANIUM_BLOCK.asItem(), "A large block of strong, lightweight metal");
        ItemTooltipManager.NORMAL.put(ModItems.ZINC_INGOT.get(), "A piece of lightweight metal");
        ItemTooltipManager.NORMAL.put(ModBlocks.ZINC_BLOCK.asItem(), "A large block of lightweight metal");
        ItemTooltipManager.NORMAL.put(ModItems.TIN_INGOT.get(), "A piece of soft, corrosion-resistant metal");
        ItemTooltipManager.NORMAL.put(ModBlocks.TIN_BLOCK.asItem(), "A large block of soft, corrosion-resistant metal");
        ItemTooltipManager.NORMAL.put(ModItems.LEAD_INGOT.get(), "A piece of dense, heavy metal");
        ItemTooltipManager.NORMAL.put(ModBlocks.LEAD_BLOCK.asItem(), "A large block of dense, heavy metal that absorbs radiation");
        ItemTooltipManager.NORMAL.put(ModItems.SILVER_INGOT.get(), "A piece of highly reflective metal");
        ItemTooltipManager.NORMAL.put(ModBlocks.SILVER_BLOCK.asItem(), "A large block of highly reflective metal");
        ItemTooltipManager.NORMAL.put(ModItems.URANIUM_INGOT.get(), "A piece of radioactive material — handle with care");
        ItemTooltipManager.NORMAL.put(
            ModBlocks.URANIUM_BLOCK.asItem(),
            "A large block of radioactive material that continuously releases heat and does not decay"
        );
        ItemTooltipManager.NORMAL.put(
            ModItems.PLUTONIUM_INGOT.get(),
            "A piece of highly radioactive material — cannot be mined naturally, obtained from uranium transmutation"
        );
        ItemTooltipManager.NORMAL.put(
            ModBlocks.PLUTONIUM_BLOCK.asItem(),
            "A large block of highly radioactive material obtained only by transmuting uranium; continuously releases heat and melts down when all six sides are free of water"
        );
        ItemTooltipManager.NORMAL.put(ModItems.BRONZE_INGOT.get(), "A piece of durable copper-tin alloy");
        ItemTooltipManager.NORMAL.put(ModBlocks.BRONZE_BLOCK.asItem(), "A large block of durable copper-tin alloy");
        ItemTooltipManager.NORMAL.put(ModItems.BRASS_INGOT.get(), "A piece of corrosion-resistant copper-zinc alloy");
        ItemTooltipManager.NORMAL.put(ModBlocks.BRASS_BLOCK.asItem(), "A large block of corrosion-resistant copper-zinc alloy");
        ItemTooltipManager.NORMAL.put(ModBlocks.CUT_BRONZE_BLOCK.asItem(), "Bronze decorative block");
        ItemTooltipManager.NORMAL.put(ModBlocks.CUT_BRONZE_STAIRS.asItem(), "Bronze decorative block");
        ItemTooltipManager.NORMAL.put(ModBlocks.CUT_BRONZE_SLAB.asItem(), "Bronze decorative block");
        ItemTooltipManager.NORMAL.put(ModBlocks.CUT_BRONZE_PILLAR.asItem(), "Bronze decorative block");
        ItemTooltipManager.NORMAL.put(ModBlocks.CHISELED_BRONZE_BLOCK.asItem(), "Bronze decorative block");
        ItemTooltipManager.NORMAL.put(ModBlocks.CUT_BRASS_BLOCK.asItem(), "Brass decorative block");
        ItemTooltipManager.NORMAL.put(ModBlocks.CUT_BRASS_STAIRS.asItem(), "Brass decorative block");
        ItemTooltipManager.NORMAL.put(ModBlocks.CUT_BRASS_SLAB.asItem(), "Brass decorative block");
        ItemTooltipManager.NORMAL.put(ModBlocks.CUT_BRASS_PILLAR.asItem(), "Brass decorative block");
        ItemTooltipManager.NORMAL.put(ModBlocks.CHISELED_BRASS_BLOCK.asItem(), "Brass decorative block");
        ItemTooltipManager.NORMAL.put(ModItems.ROYAL_STEEL_NUGGET.get(), "A small piece of iron infused with gem magic");
        ItemTooltipManager.NORMAL.put(
            ModItems.EMBER_METAL_NUGGET.get(),
            "A small piece of heat-resistant Netherite tempered in fire for eons"
        );
        ItemTooltipManager.NORMAL.put(
            ModItems.FROST_METAL_NUGGET.get(),
            "A small piece of cold-resistant Royal Steel tempered in extreme cold for eons"
        );
        ItemTooltipManager.NORMAL.put(
            ModItems.TRANSCENDIUM_NUGGET.get(),
            "A small piece of strong-interaction matter sustained by magic, immune to most forms of destruction"
        );
        ItemTooltipManager.NORMAL.put(
            ModItems.TUNGSTEN_NUGGET.get(),
            "A small piece of heat-resistant, high-density metal, material for Ancient Debris"
        );
        ItemTooltipManager.NORMAL.put(ModItems.TITANIUM_NUGGET.get(), "A small piece of strong, lightweight metal");
        ItemTooltipManager.NORMAL.put(ModItems.ZINC_NUGGET.get(), "A small piece of lightweight metal");
        ItemTooltipManager.NORMAL.put(ModItems.TIN_NUGGET.get(), "A small piece of soft, corrosion-resistant metal");
        ItemTooltipManager.NORMAL.put(ModItems.LEAD_NUGGET.get(), "A small piece of dense, heavy metal");
        ItemTooltipManager.NORMAL.put(ModItems.SILVER_NUGGET.get(), "A small piece of highly reflective metal");
        ItemTooltipManager.NORMAL.put(ModItems.URANIUM_NUGGET.get(), "A small piece of radioactive material — handle with care");
        ItemTooltipManager.NORMAL.put(
            ModItems.PLUTONIUM_NUGGET.get(),
            "A small piece of highly radioactive material, cannot be mined naturally, obtained from uranium transmutation"
        );
        ItemTooltipManager.NORMAL.put(ModItems.BRONZE_NUGGET.get(), "A small piece of durable copper-tin alloy");
        ItemTooltipManager.NORMAL.put(ModItems.BRASS_NUGGET.get(), "A small piece of corrosion-resistant copper-zinc alloy");
        ItemTooltipManager.NORMAL.put(ModItems.TIN_CAN.asItem(), "Tin cans can be combined with any food to obtain canned food");
        ItemTooltipManager.NORMAL.put(ModFoodItems.CANNED_FOOD.asItem(), "Stackable instant food");
        ItemTooltipManager.NORMAL.put(ModItems.IONOCRAFT.asItem(), "It will float when placed in the power grid");
        ItemTooltipManager.NORMAL.put(ModItems.LEVITATION_POWDER.asItem(), "Slight weightlessness");
        ItemTooltipManager.NORMAL.put(ModItems.NEGATIVE_MATTER.asItem(), "Negative matter is not antimatter, it is anti gravity matter");
        ItemTooltipManager.NORMAL.put(
            ModItems.NEGATIVE_MATTER_NUGGET.asItem(),
            "Negative matter is not antimatter, it is anti gravity matter"
        );
        ItemTooltipManager.NORMAL.put(
            ModBlocks.NEGATIVE_MATTER_BLOCK.asItem(),
            "Negative matter is not antimatter, it is anti gravity matter"
        );
        ItemTooltipManager.NORMAL.put(
            ModItems.VOID_MATTER.get(),
            "The primordial substance that creates all things, mined from the void, decays outside the void"
        );
        ItemTooltipManager.NORMAL.put(
            ModItems.EXCITED_STATE_VOID_MATTER.get(),
            "The substance of black hole singularities, more unstable than ordinary void matter"
        );
        ItemTooltipManager.NORMAL.put(ModItems.EARTH_CORE_SHARD.get(), "A fragment of a planet's heart, pulsing with geological might");
        ItemTooltipManager.NORMAL.put(
            ModItems.MULTIPHASE_MATTER.get(),
            "Matter that exists in multiple stable phases simultaneously, switchable under special conditions"
        );
        ItemTooltipManager.NORMAL.put(
            ModItems.NEUTRONIUM_INGOT.asItem(),
            "Pass through most blocks except end dust, negative matter block, and bedrock"
        );
        ItemTooltipManager.NORMAL.put(ModItems.STABLE_NEUTRONIUM_INGOT.asItem(), "No more passing through blocks");
        ItemTooltipManager.NORMAL.put(
            ModItems.CHARGED_NEUTRONIUM_INGOT.asItem(),
            "No longer passing through blocks, storing a large amount of electrical energy"
        );
        ItemTooltipManager.NORMAL.put(ModBlocks.TESLA_TOWER.asItem(), "Shocks mobs or lightning rods within 8 blocks, consumes 128 kW");
        ItemTooltipManager.NORMAL.put(ModBlocks.ACTIVE_SILENCER.asItem(), "Eliminate selected nearby sounds");
        ItemTooltipManager.NORMAL.put(
            ModBlocks.COPPER_PRESSURE_PLATE.asItem(),
            "Redstone signal increases with pressing time, also a copper plate"
        );
        ItemTooltipManager.NORMAL.put(
            ModBlocks.EXPOSED_COPPER_PRESSURE_PLATE.asItem(),
            "Redstone signal increases with pressing time, also a copper plate"
        );
        ItemTooltipManager.NORMAL.put(
            ModBlocks.WEATHERED_COPPER_PRESSURE_PLATE.asItem(),
            "Redstone signal increases with pressing time, also a copper plate"
        );
        ItemTooltipManager.NORMAL.put(
            ModBlocks.OXIDIZED_COPPER_PRESSURE_PLATE.asItem(),
            "Redstone signal increases with pressing time, also a copper plate"
        );
        ItemTooltipManager.NORMAL.put(
            ModBlocks.ZINC_PRESSURE_PLATE.asItem(),
            "Output a redstone signal based on the highest percentage of health of the mobs above, also a zinc plate"
        );
        ItemTooltipManager.NORMAL.put(
            ModBlocks.TIN_PRESSURE_PLATE.asItem(),
            "Output a redstone signal based on the lowest percentage of health of the mobs above, also a tin plate"
        );
        ItemTooltipManager.NORMAL.put(
            ModBlocks.LEAD_PRESSURE_PLATE.asItem(),
            "Output redstone signal based on the number of mob species above, also a lead plate"
        );
        ItemTooltipManager.NORMAL.put(
            ModBlocks.SILVER_PRESSURE_PLATE.asItem(),
            "Output redstone signal based on the number of undead mobs above, also a silver plate"
        );
        ItemTooltipManager.NORMAL.put(
            ModBlocks.TUNGSTEN_PRESSURE_PLATE.asItem(),
            "Output redstone signal based on the number of fire-resistant entities above, also a tungsten plate"
        );
        ItemTooltipManager.NORMAL.put(
            ModBlocks.TITANIUM_PRESSURE_PLATE.asItem(),
            "Output a redstone signal based on the highest durability of the items above, also a titanium plate"
        );
        ItemTooltipManager.NORMAL.put(
            ModBlocks.URANIUM_PRESSURE_PLATE.asItem(),
            "Output a redstone signal based on the lowest durability of the items above, also a uranium plate"
        );
        ItemTooltipManager.NORMAL.put(
            ModBlocks.PLUTONIUM_PRESSURE_PLATE.asItem(),
            "Output a redstone signal based on the player in hand item durability, also a plutonium plate"
        );
        ItemTooltipManager.NORMAL.put(
            ModBlocks.BRONZE_PRESSURE_PLATE.asItem(),
            "Output a redstone signal based on player satiety above, also a bronze plate"
        );
        ItemTooltipManager.NORMAL.put(
            ModBlocks.BRASS_PRESSURE_PLATE.asItem(),
            "Output a redstone signal based on the inventory's filling degree of player above, also a brass plate"
        );
        ItemTooltipManager.NORMAL.put(ModItems.MULTITOOL_ITEM.get(), "Press [Alt] to switch tool modes");
        ItemTooltipManager.NORMAL.put(ModItems.SPECTRAL_SLINGSHOT.get(), "Load a weapon to fire its phantom");
        ItemTooltipManager.NORMAL.put(ModItems.RECOVERY_PEARL.get(), "Right-click to teleport to last death point");
        ItemTooltipManager.NORMAL.put(ModBlocks.HEAT_COLLECTOR.asItem(), "Generates power from heat");
        ItemTooltipManager.NORMAL.put(ModBlocks.VOID_ENERGY_COLLECTOR.asItem(), "Generates power from Void energy");
        ItemTooltipManager.NORMAL.put(ModBlocks.RUBY_LASER.asItem(), "Emits a laser beam when powered");
        ItemTooltipManager.NORMAL.put(ModBlocks.CREATIVE_LASER.asItem(), "Emits a laser beam");
        ItemTooltipManager.NORMAL.put(ModBlocks.RUBY_PRISM.asItem(), "Deflects or converges laser beams");
        ItemTooltipManager.NORMAL.put(ModBlocks.TRANSPARENT_CRAFTING_TABLE.asItem(), "Aesthetic, connectable Crafting Table");
        ItemTooltipManager.NORMAL.put(ModBlocks.MENGER_SPONGE.asItem(), "Absorbs infinite liquid");
        ItemTooltipManager.NORMAL.put(ModBlocks.SLIDING_RAIL.asItem(), "Frictionless surface for sliding entities and even blocks");
        ItemTooltipManager.NORMAL.put(ModBlocks.POWERED_SLIDING_RAIL.asItem(), "Accelerates items, entities, or blocks when powered");
        ItemTooltipManager.NORMAL.put(ModBlocks.DETECTOR_SLIDING_RAIL.asItem(), "Output signal when objects or blocks slide over");
        ItemTooltipManager.NORMAL.put(ModBlocks.ACTIVATOR_SLIDING_RAIL.asItem(), "Activates blocks sliding over it");
        ItemTooltipManager.NORMAL.put(ModBlocks.SLIDING_RAIL_STOP.asItem(), "Stops sliding items, entities, or blocks");
        ItemTooltipManager.NORMAL.put(ModBlocks.PROPEL_PISTON.asItem(), "Integrated piston worm, requires Capacitor or Laser power");
        ItemTooltipManager.NORMAL.put(ModBlocks.PULSE_GENERATOR.asItem(), "Customizes pulse delay and duration");
        ItemTooltipManager.NORMAL.put(ModBlocks.ADVANCED_COMPARATOR.asItem(), "Supports Hysteresis and Window comparison modes");
        ItemTooltipManager.NORMAL.put(
            ModItems.EMERALD_AMULET.get(),
            "Villagers offer discounts; Iron Golems never become hostile to the wearer"
        );
        ItemTooltipManager.NORMAL.put(ModItems.TOPAZ_AMULET.get(), "Grants immunity to lightning damage and Haste I");
        ItemTooltipManager.NORMAL.put(ModItems.RUBY_AMULET.get(), "Grants Fire Resistance and Strength I; Strength II while on fire");
        ItemTooltipManager.NORMAL.put(
            ModItems.SAPPHIRE_AMULET.get(),
            "Grants Conduit Power; Resistance I in water or with a Breathing Helmet or Weatherproof Spacesuit Helmet"
        );
        ItemTooltipManager.NORMAL.put(
            ModItems.ANVIL_AMULET.get(),
            "Grants immunity to anvil damage, knockback, Levitation, and celestial gravity from the Celestial Forging Anvil"
        );
        ItemTooltipManager.NORMAL.put(
            ModItems.FEATHER_AMULET.get(),
            "Grants immunity to fall damage and Slow Falling; holding Shift removes Slow Falling"
        );
        ItemTooltipManager.NORMAL.put(ModItems.ARMADILLO_AMULET.get(), "Scares away Spiders; grants Resistance II while holding Shift");
        ItemTooltipManager.NORMAL.put(
            ModItems.CAT_AMULET.get(),
            "Scares away Creepers and Phantoms; tame wild Cats with one empty-hand interaction"
        );
        ItemTooltipManager.NORMAL.put(ModItems.DOG_AMULET.get(), "Scares away Skeletons; tame wild Wolves with one empty-hand interaction");
        ItemTooltipManager.NORMAL.put(ModItems.SILENCE_AMULET.get(), "Silences the wearer and grants immunity to Darkness");
        ItemTooltipManager.NORMAL.put(
            ModItems.ABNORMAL_AMULET.get(),
            "Prevents harmful effects from food and from carrying Uranium, Plutonium, Floating Powder, or Cursed Gold items"
        );
        ItemTooltipManager.NORMAL.put(ModItems.NATURE_AMULET.get(), "Combines Silence, Cat, Dog, and Armadillo Amulet effects");
        ItemTooltipManager.NORMAL.put(ModItems.GEM_AMULET.get(), "Combines effects of all four Gem Amulets");
        ItemTooltipManager.NORMAL.put(ModItems.CAPACITOR.asItem(), "8 MFE stored");
        ItemTooltipManager.NORMAL.put(ModItems.CAPACITOR_EMPTY.asItem(), "8 MFE capacity");
        ItemTooltipManager.NORMAL.put(ModItems.SUPER_CAPACITOR.asItem(), "160 MFE stored");
        ItemTooltipManager.NORMAL.put(ModItems.SUPER_CAPACITOR_EMPTY.asItem(), "160 MFE capacity");
        ItemTooltipManager.NORMAL.put(ModItems.HEAVY_HALBERD_CORE.get(), "Material for crafting the Heavy Halberd");
        ItemTooltipManager.NORMAL.put(ModItems.RESONATOR_CORE.get(), "Material for crafting the Resonator");
        ItemTooltipManager.NORMAL.put(ModBlocks.BLACK_HOLE.asItem(), "Dev Block with intense gravitational attraction");
        ItemTooltipManager.NORMAL.put(ModBlocks.WHITE_HOLE.asItem(), "Dev Block with intense gravitational repulsion");
        ItemTooltipManager.NORMAL.put(ModBlocks.CHARGER.asItem(), "Charges items, supports manual or automated input");
        ItemTooltipManager.NORMAL.put(ModBlocks.DISCHARGER.asItem(), "Discharges capacitors, supports manual or automated input");
        ItemTooltipManager.NORMAL.put(
            ModBlocks.LASER_RECEIVER.asItem(),
            "Receives lasers, generating power and a redstone signal based on the laser level"
        );
        ItemTooltipManager.NORMAL.put(
            ModBlocks.FROST_ANVIL.asItem(), """
                                            Slower enchantment penalty growth, repairs any item with Frost Metal, free renaming
                                            Explosion proof, does not degrade from falling"""
        );
        ItemTooltipManager.NORMAL.put(
            ModBlocks.TRANSCENDENCE_ANVIL.asItem(), """
                                                    Ignores enchantment level limits, and Anvil Looting produces additional drops
                                                    Immune to most destruction methods, does not degrade from falling"""
        );
        ItemTooltipManager.NORMAL.put(
            ModBlocks.TRANSCENDENCE_GRINDSTONE.asItem(), """
                                                         Removes curses and repair costs, selectively removes or transfers multiple enchantments
                                                         Immune to most destruction methods"""
        );
        ItemTooltipManager.NORMAL.put(
            ModBlocks.TRANSCENDENCE_DECO_BLOCK.asItem(),
            "Transcendium decorative block – low content, not indestructible"
        );
        ItemTooltipManager.NORMAL.put(
            ModBlocks.TRANSCENDENCE_DECO_OUTLINE.asItem(),
            "Transcendium decorative block – low content, not indestructible"
        );
        ItemTooltipManager.NORMAL.put(ModBlocks.FROST_GRINDSTONE.asItem(), "Selectively removes individual enchantments, Explosion proof");
        ItemTooltipManager.NORMAL.put(
            ModBlocks.FROST_SMITHING_TABLE.asItem(),
            "Works with Permutation and Deformation smithing templates, Explosion proof"
        );
        ItemTooltipManager.NORMAL.put(
            ModBlocks.FROST_METAL_BLOCK.asItem(),
            "A large block of cold-resistant Royal Steel tempered in extreme cold for eons, Explosion proof"
        );
        ItemTooltipManager.NORMAL.put(ModBlocks.FROST_GLASS.asItem(), "Frost Metal glass, Explosion proof, No tools required on collect");
        ItemTooltipManager.NORMAL.put(ModBlocks.CUT_FROST_METAL_BLOCK.asItem(), "Frost Metal decorative block, Explosion proof");
        ItemTooltipManager.NORMAL.put(ModBlocks.CUT_FROST_METAL_PILLAR.asItem(), "Frost Metal decorative block, Explosion proof");
        ItemTooltipManager.NORMAL.put(ModBlocks.CUT_FROST_METAL_SLAB.asItem(), "Frost Metal decorative block, Explosion proof");
        ItemTooltipManager.NORMAL.put(ModBlocks.CUT_FROST_METAL_STAIRS.asItem(), "Frost Metal decorative block, Explosion proof");
        ItemTooltipManager.NORMAL.put(
            ModBlocks.FROST_DECO_BLOCK.asItem(),
            "Frost Metal decorative block, low content, not explosion proof"
        );
        ItemTooltipManager.NORMAL.put(
            ModBlocks.FROST_DECO_OUTLINE.asItem(),
            "Frost Metal decorative block, low content, not explosion proof"
        );
        ItemTooltipManager.NORMAL.put(ModBlocks.SPECTRAL_ANVIL.asItem(), "Creates phantom shadows when the upper magnet is demagnetized");
        ItemTooltipManager.NORMAL.put(ModBlocks.BLOCK_PLACER.asItem(), "Places blocks in front when powered by redstone");
        ItemTooltipManager.NORMAL.put(ModBlocks.STRUCTURE_SCANNER.asItem(), "Scans and stores structures in Structure Disk");
        ItemTooltipManager.NORMAL.put(ModItems.STRUCTURE_DISK.get(), "Stores structure data, used in blueprint mode of Smart Block Placer");
        ItemTooltipManager.NORMAL.put(
            ModBlocks.SMART_BLOCK_PLACER.asItem(),
            "Advanced block placer with 5x5x5 configurable placement area"
        );
        ItemTooltipManager.NORMAL.put(ModBlocks.FISH_TANK.asItem(), "It is sturdier than it looks, used for anvil synthesis");
        ItemTooltipManager.NORMAL.put(ModBlocks.BLOCK_DEVOURER.asItem(), "Breaks 3×3 area of blocks in front when powered by redstone");
        ItemTooltipManager.NORMAL.put(ModBlocks.INDUCTION_LIGHT.asItem(), "Provides lighting and configurable special modes");
        ItemTooltipManager.NORMAL.put(ModBlocks.HELIOSTATS.asItem(), "Heats targeted blocks during the day");
        ItemTooltipManager.NORMAL.put(
            ModItems.IONOCRAFT_BACKPACK.asItem(), """
                                                  Allows creative flight while equipped in a powered grid"""
        );
        ItemTooltipManager.NORMAL.put(
            ModBlocks.BLOCK_COMPARATOR.asItem(),
            "Outputs signal when side blocks are the same, right-click to switch to precise state detection mode"
        );
        ItemTooltipManager.NORMAL.put(
            ModBlocks.ITEM_DETECTOR.asItem(),
            "Detects specific items behind (drops/containers) to output redstone signal"
        );
        ItemTooltipManager.NORMAL.put(
            ModBlocks.IMPACT_PILE.asItem(),
            "Place on Bedrock or Deepslate and strike with falling anvil to create Moneral Fountain"
        );
        ItemTooltipManager.NORMAL.put(ModBlocks.OVERSEER_BLOCK.asItem(), "Chunk loader that works on Royal Steel base");
        ItemTooltipManager.NORMAL.put(
            ModBlocks.SPACE_OVERCOMPRESSOR.asItem(),
            "Compresses items into Neutronium Ingots, compresses multiblock outputs into drops"
        );
        ItemTooltipManager.NORMAL.put(
            ModBlocks.MASS_ENERGY_INVERTER.asItem(),
            "Doubles the mass growth of adjacent Space Overcompressors, consumes %s kW"
        );
        Supplier<?>[] massEnergyInverterNormalArgs = {() -> AnvilCraft.CONFIG.machines.massEnergyInverterPower};
        ItemTooltipManager.NORMAL_ARGUMENTS.put(ModBlocks.MASS_ENERGY_INVERTER.asItem(), massEnergyInverterNormalArgs);
        ItemTooltipManager.NORMAL.put(
            ModBlocks.ACCELERATION_RING.asItem(),
            "Creates acceleration field for anvils, projectiles, or players with Anvil Hammer"
        );
        ItemTooltipManager.NORMAL.put(ModBlocks.DEFLECTION_RING.asItem(), "Deflects passing objects 90°, detect speed with Comparator");
        ItemTooltipManager.NORMAL.put(ModItems.DRAGON_ROD.asItem(), "Portable block devourer with adjustable range");
        ItemTooltipManager.NORMAL.put(ModItems.EMBER_DRAGON_ROD.asItem(), "Portable block devourer with adjustable range");
        ItemTooltipManager.NORMAL.put(ModItems.FROST_DRAGON_ROD.asItem(), "Portable block devourer with adjustable range");
        ItemTooltipManager.NORMAL.put(ModItems.ROYAL_DRAGON_ROD.asItem(), "Portable block devourer with adjustable range");
        ItemTooltipManager.NORMAL.put(ModItems.TRANSCENDENCE_DRAGON_ROD.asItem(), "Portable block devourer with adjustable range");
        ItemTooltipManager.NORMAL.put(ModItems.FILTER.asItem(), "Matches items based on configuration, usable in any filter slot");
        ItemTooltipManager.NORMAL.put(
            ModItems.TOTEM_OF_RECOVERY.asItem(),
            "Teleports to spawn on death, grants a Recall Pearl to return to death point"
        );
        ItemTooltipManager.NORMAL.put(
            ModItems.TOTEM_OF_RAGE.asItem(),
            "Grants invulnerability and berserk on fatal damage, death is inevitable after 1 minute"
        );
        ItemTooltipManager.NORMAL.put(
            ModItems.COMRADE_AMULET.asItem(),
            "Signable by players via right-click, prevents damage from signed players"
        );
        ItemTooltipManager.NORMAL.put(ModItems.PILL_BOX.asItem(), "Store pills for quick use");
        ItemTooltipManager.NORMAL.put(ModItems.AMULET_BOX.asItem(), "Stores multiple active amulets or totems");
        ItemTooltipManager.NORMAL.put(ModBlocks.CELESTIAL_FORGING_ANVIL.asItem(), "Forge celestial bodies, build megastructures");
        ItemTooltipManager.NORMAL.put(
            ModItems.PIPE.get(), """
                                 Transports fluids between containers, gravity-driven flow
                                 Right-click with Glass Pane to turn it into Glass Pipe"""
        );
        ItemTooltipManager.NORMAL.put(
            ModItems.GLASS_PIPE.get(), """
                                       Creative mode only
                                       Use an Anvil Hammer to convert it into normal Pipe"""
        );
        ItemTooltipManager.NORMAL.put(ModBlocks.PUMP.asItem(), "Pumps fluids, consumes 32 kW");
        ItemTooltipManager.NORMAL.put(ModBlocks.CREATIVE_CRATE.asItem(), "Infinite item storage and supply");
        ItemTooltipManager.NORMAL.put(ModBlocks.CRATE.asItem(), "Stores items");
        ItemTooltipManager.NORMAL.put(ModBlocks.LARGE_CRATE.asItem(), "A large crate, stores more items");
        ItemTooltipManager.NORMAL.put(ModBlocks.SHULKER_CONTAINER.asItem(), "A space-folding container upgraded from a Large Crate");
        ItemTooltipManager.NORMAL.put(
            ModBlocks.HYPERDIMENSION_STORAGE_STATION.asItem(),
            "An infinite container upgraded from a Shulker Container"
        );
        ItemTooltipManager.NORMAL.put(
            ModBlocks.HYPERDIMENSION_UPLOADER.asItem(),
            "Can interact with hoppers or chutes to upload items to the Hyperdimension Storage Station"
        );
        ItemTooltipManager.SHIFT.put(
            ModBlocks.HYPERDIMENSION_UPLOADER.asItem(), """
                                                        Right-click a placed Singularity Crystal with a bound Hyperdimension Terminal to create it
                                                        Buffered items are uploaded into the bound storage station, rate-limited by the server config
                                                        Right-click it with another bound Hyperdimension Terminal to rebind"""
        );
        ItemTooltipManager.NORMAL.put(
            ModBlocks.STORAGE_PORT.asItem(),
            "External input/output ports of the Shulker Container or the Hyperdimension Storage Station."
        );
        ItemTooltipManager.NORMAL.put(
            ModBlocks.STORAGE_FLUID_PORT.asItem(),
            "External fluid storage of the Shulker Container or the Hyperdimension Storage Station."
        );
        ItemTooltipManager.NORMAL.put(
            ModBlocks.STORAGE_PORT_CONSOLIDATOR.asItem(),
            """
                Exposes the contents of connected Storage Ports and Fluid Ports to external logistics
                Attached directly to a Shulker Container or Hyperdimension Storage Station, also relays that storage"""
        );
        ItemTooltipManager.NORMAL.put(ModItems.LOCAL_TERMINAL.asItem(), "Link to nearest Large Crate (32-block range)");
        ItemTooltipManager.NORMAL.put(ModItems.SHULKER_TERMINAL.asItem(), "Link to Shulker-like storages in world or inventory");
        ItemTooltipManager.NORMAL.put(
            ModItems.HYPERDIMENSION_TERMINAL.asItem(),
            "A portable port of the binding Hyperdimension Storage Station"
        );
        ItemTooltipManager.NORMAL.put(ModBlocks.CREATIVE_FLUID_TANK.asItem(), "Infinite fluid storage and supply");
        ItemTooltipManager.NORMAL.put(ModBlocks.FLUID_TANK.asItem(), "Stores fluids");
        ItemTooltipManager.NORMAL.put(ModBlocks.LARGE_FLUID_TANK.asItem(), "Stores multiple fluids");
        ItemTooltipManager.NORMAL.put(ModBlocks.DRAIN.asItem(), "Transfers fluid vertically, outputting downward and drawing from above");
        ItemTooltipManager.NORMAL.put(
            ModBlocks.CORRUPTED_BEACON.asItem(),
            "Releases the wither power within the beacon, its beam accelerates time flow or causes mutations"
        );
        ItemTooltipManager.NORMAL.put(ModBlocks.LARGE_CAKE.asItem(), "A cake, a very big cake. 27 bites, each bite fills you up");
        ItemTooltipManager.NORMAL.put(
            ModBlocks.CONFINEMENT_CHAMBER.asItem(),
            "Contains elementary particles and unstable items, keeping them stable"
        );
        ItemTooltipManager.NORMAL.put(ModBlocks.CONFINED_TIME_ANVILON.asItem(), "Confinement chamber for time-type Anvilon");
        ItemTooltipManager.NORMAL.put(ModBlocks.CONFINED_SPACE_ANVILON.asItem(), "Confinement chamber for space-type Anvilon");
        ItemTooltipManager.NORMAL.put(ModBlocks.CONFINED_MASS_ANVILON.asItem(), "Confinement chamber for mass-type Anvilon");
        ItemTooltipManager.NORMAL.put(ModBlocks.CONFINED_ENERGY_ANVILON.asItem(), "Confinement chamber for energy-type Anvilon");
        ItemTooltipManager.NORMAL.put(
            ModBlocks.CONFINED_NEUTRONIUM_INGOT_BLOCK.asItem(),
            "A confinement chamber containing a Charged Neutronium Ingot"
        );
        ItemTooltipManager.NORMAL.put(
            ModBlocks.NEUTRON_IRRADIATOR.asItem(),
            "Perform neutron irradiation recipes, absorbs confined anvilons for block procedural process"
        );
        ItemTooltipManager.NORMAL.put(ModBlocks.CAKE_BASE_BLOCK.asItem(), "A block of cake base, use a shovel as a spoon to eat it");
        ItemTooltipManager.NORMAL.put(ModBlocks.CREAM_BLOCK.asItem(), "A block of cream, use a shovel as a spoon to eat it");
        ItemTooltipManager.NORMAL.put(ModBlocks.BERRY_CREAM_BLOCK.asItem(), "A block of berry cream, use a shovel as a spoon to eat it");
        ItemTooltipManager.NORMAL.put(
            ModBlocks.CHOCOLATE_CREAM_BLOCK.asItem(),
            "A block of chocolate cream, use a shovel as a spoon to eat it"
        );
        ItemTooltipManager.NORMAL.put(ModBlocks.HONEY_CREAM_BLOCK.asItem(), "A block of honey cream, use a shovel as a spoon to eat it");
        ItemTooltipManager.NORMAL.put(ModBlocks.MATCHA_CREAM_BLOCK.asItem(), "A block of matcha cream, use a shovel as a spoon to eat it");
        ItemTooltipManager.NORMAL.put(ModBlocks.CAKE_BLOCK.asItem(), "A block of cream cake, use a shovel as a spoon to eat it");
        ItemTooltipManager.NORMAL.put(ModBlocks.BERRY_CAKE_BLOCK.asItem(), "A block of berry cake, use a shovel as a spoon to eat it");
        ItemTooltipManager.NORMAL.put(
            ModBlocks.CHOCOLATE_CAKE_BLOCK.asItem(),
            "A block of chocolate cake, use a shovel as a spoon to eat it"
        );
        ItemTooltipManager.NORMAL.put(ModBlocks.HONEY_CAKE_BLOCK.asItem(), "A block of honey cake, use a shovel as a spoon to eat it");
        ItemTooltipManager.NORMAL.put(ModBlocks.MATCHA_CAKE_BLOCK.asItem(), "A block of matcha cake, use a shovel as a spoon to eat it");
        ItemTooltipManager.NORMAL.put(ModBlocks.COOKIE_BLOCK.asItem(), "A placeable giant cookie!");
        ItemTooltipManager.NORMAL.put(ModBlocks.COOKIE_PILLAR.asItem(), "A hollow cookie block!");
        ItemTooltipManager.NORMAL.put(
            ModBlocks.CONTROL_VALVE.asItem(),
            "Controls the type and flow rate of passing fluids and can be locked by redstone"
        );
        ItemTooltipManager.NORMAL.put(ModBlocks.SPACETIME_SUPERCOMPUTER.asItem(), "Consumes power to run certain time commands");
        ItemTooltipManager.NORMAL.put(
            ModBlocks.CELESTIAL_FORGING_ANVIL_AMPLIFIER.asItem(),
            "Amplifies the Celestial Forging Anvil so it can support larger celestial bodies and megastructures"
        );
        ItemTooltipManager.NORMAL.put(
            ModBlocks.CELESTIAL_FORGING_ANVIL_LOGISTICS_INTERFACE.asItem(),
            "Stores multiple item types, one stack each; switch modes with an Anvil Hammer to output items actively"
        );
        ItemTooltipManager.NORMAL.put(
            ModBlocks.CELESTIAL_FORGING_ANVIL_FLUID_INTERFACE.asItem(),
            "Stores multiple fluids, 80 B each; switch modes with an Anvil Hammer to output fluids actively"
        );
        ItemTooltipManager.NORMAL.put(
            ModBlocks.CELESTIAL_FORGING_ANVIL_LASER_INTERFACE.asItem(),
            "Receives lasers; switch modes with an Anvil Hammer to emit lasers actively"
        );
        ItemTooltipManager.NORMAL.put(
            ModBlocks.CELESTIAL_FORGING_ANVIL_INTERFACE_PLACEHOLDER.asItem(),
            "A decorative, nonfunctional Celestial Forging Anvil interface; right-click it with any of the three functional interfaces to replace it"
        );
        ItemTooltipManager.NORMAL.put(
            ModBlocks.CELESTIAL_FORGING_ANVIL_PORTAL.asItem(),
            "Teleports players and entities between two portals"
        );
        ItemTooltipManager.NORMAL.put(ModBlocks.LENS.asItem(), "Use special glass to enchant lasers");
        ItemTooltipManager.NORMAL.put(ModItems.CHECK_VALVE.get(), "Allows fluid to flow in only one direction");
        ItemTooltipManager.NORMAL.put(
            ModItems.CIVILIZATION_CATALYST.get(),
            "Material for building a Monolith Deployer, used in the Celestial Forging Anvil"
        );
        ItemTooltipManager.NORMAL.put(
            ModItems.DYSON_SPHERE_COMPONENT.get(),
            "Material for building a Dyson Sphere, used in the Celestial Forging Anvil"
        );
        ItemTooltipManager.NORMAL.put(
            ModItems.PENROSE_SPHERE_COMPONENT.get(),
            "Material for building a Penrose Sphere, used in the Celestial Forging Anvil"
        );
        ItemTooltipManager.NORMAL.put(
            ModItems.MATTER_DECOMPRESSOR_COMPONENT.get(),
            "Material for building a Matter Decompressor, used in the Celestial Forging Anvil"
        );
        ItemTooltipManager.NORMAL.put(
            ModItems.WORMHOLE_STABILIZER_COMPONENT.get(),
            "Material for building a Wormhole Stabilizer, used in the Celestial Forging Anvil"
        );
        ItemTooltipManager.NORMAL.put(
            ModItems.STELLAR_RING_COMPONENT.get(),
            "Material for building a Stellar Ring Collider, used in the Celestial Forging Anvil"
        );
        ItemTooltipManager.NORMAL.put(
            ModItems.MAGNETAR_COIL_COMPONENT.get(),
            "Material for building a Magnetar Coil, used in the Celestial Forging Anvil"
        );
        ItemTooltipManager.NORMAL.put(
            ModItems.STELLAR_EVOLUTION_ACCELERATOR_COMPONENT.get(),
            "Material for building a Stellar Evolution Accelerator, used in the Celestial Forging Anvil"
        );
        ItemTooltipManager.NORMAL.put(ModBlocks.REDSTONE_WIRE.asItem(), "Transmit redstone signals more precisely");
        ItemTooltipManager.NORMAL.put(
            ModBlocks.AUTO_ENCHANTING_TABLE.asItem(),
            "Automatically enchant items with experience fluid, primers, or liquid enchantment"
        );
        ItemTooltipManager.NORMAL.put(ModBlocks.TRADING_STATION.asItem(), "Trading platform for players and villagers");
        ItemTooltipManager.NORMAL.put(
            ModBlocks.LARGE_LASER.asItem(),
            "Equivalent to 16 lasers, outputs 16 intensity levels of laser, consumes 256 kW"
        );
        ItemTooltipManager.NORMAL.put(
            ModBlocks.SUGAR_BLOCK.asItem(), """
                                            A large block of sugar
                                            Also a piezoelectric crystal, but seems fragile"""
        );
        ItemTooltipManager.NORMAL.put(
            ModBlocks.FLINT_BLOCK.asItem(), """
                                            A large block of flint
                                            When pushed or pulled by a piston, it creates fire around it if an iron block is nearby"""
        );
        ItemTooltipManager.NORMAL.put(
            ModBlocks.GUNPOWDER_BLOCK.asItem(), """
                                                A large block of gunpowder
                                                If struck by a falling anvil, it explodes and launches the anvil back up to the height it fell from"""
        );
        ItemTooltipManager.NORMAL.put(
            ModBlocks.ROTTEN_FLESH_BLOCK.asItem(), """
                                                   A large block of rotten flesh
                                                   It cushions fall damage, but landing on it will make you nauseous for 30 seconds
                                                   Can also be smelted into Netherrack"""
        );
        ItemTooltipManager.NORMAL.put(
            ModBlocks.SINGULARITY_CRYSTAL.asItem(),
            "A crystal formed of a micro black hole and a micro white hole"
        );
        ItemTooltipManager.NORMAL.put(
            ModItems.LASER_GUN.get(),
            "Hold right-click to consume power and fire a laser that grows increasingly powerful"
        );
        ItemTooltipManager.NORMAL.put(
            ModItems.CORRUPTED_BEACON_ACTIVATOR.get(),
            "Hold right-click to consume power and fire a corruption beam"
        );
        ItemTooltipManager.NORMAL.put(
            ModItems.TESLA_GUN.get(),
            "Hold right-click to consume power and fire chain lightning that bounces between mobs"
        );
        ItemTooltipManager.NORMAL.put(
            ModItems.ANVIL_RAILGUN.get(),
            "Hold right-click to charge, then release to launch an anvil from your inventory"
        );
        ItemTooltipManager.NORMAL.put(
            ModItems.SPECTRAL_WEAPON_LAUNCHER.get(),
            "Hold right-click to consume power and fires spectral weapons"
        );
        ItemTooltipManager.NORMAL.put(ModItems.SPECTRAL_SLINGSHOT.get(), "Hold right-click to fire spectral weapons");
        ItemTooltipManager.NORMAL.put(
            ModItems.ENERGY_WEAPON_PLATFORM.get(),
            "640 MFE stored, but will only inherit the result of Energy Weapon Making"
        );
        ItemTooltipManager.NORMAL.put(
            ModBlocks.INFINITE_COLLECTOR.asItem(), """
                                                   Generates power by collecting both heat and charge, no upper power limit
                                                   Provides %1$s kW base power, boosted by negative void mass
                                                   Mass thresholds -11/-21/-41 in a %2$sx%2$sx%2$s area yield %3$s/%4$s/%5$s kW"""
        );
        ItemTooltipManager.NORMAL_ARGUMENTS.put(ModBlocks.INFINITE_COLLECTOR.asItem(), new Supplier<?>[]{
            () -> AnvilCraft.CONFIG.machines.infiniteCollectorBasePower,
            () -> 2 * AnvilCraft.CONFIG.machines.infiniteCollectorRange + 1,
            () -> 3 * AnvilCraft.CONFIG.machines.infiniteCollectorBasePower,
            () -> 8 * AnvilCraft.CONFIG.machines.infiniteCollectorBasePower,
            () -> 20 * AnvilCraft.CONFIG.machines.infiniteCollectorBasePower
        });
        ItemTooltipManager.NORMAL.put(
            ModBlocks.LOAD_MONITOR.asItem(),
            "Monitor the grid load condition, can output a signal by redstone comparator"
        );
        ItemTooltipManager.NORMAL.put(ModBlocks.CHUTE.asItem(), "An advanced Hopper, can transfer a full stack of items at a time");
        ItemTooltipManager.NORMAL.put(
            ModBlocks.MAGNETIC_CHUTE.asItem(),
            "An advanced Chute, with the ability to transport items vertically"
        );
        ItemTooltipManager.NORMAL.put(
            ModBlocks.OVERFLOW_CHUTE.asItem(),
            "An advanced Magnetic Chute, throws items out of the overflow port when the output is blocked"
        );
        ItemTooltipManager.NORMAL.put(ModBlocks.ITEM_SPLITTER.asItem(), "Evenly splits the stored items among the containers in front");
        ItemTooltipManager.NORMAL.put(ModBlocks.EXP_COLLECTOR.asItem(), "Collect nearby EXP orbs and convert them into EXP Fluid");
        ItemTooltipManager.NORMAL.put(ModBlocks.GIANT_ANVIL.asItem(), "An extremely huge anvil");
        ItemTooltipManager.NORMAL.put(ModBlocks.LARGE_CAULDRON.asItem(), "An extremely huge cauldron");
        ItemTooltipManager.NORMAL.put(ModBlocks.STAMPING_PLATFORM.asItem(), "Perform stamping recipes");
        ItemTooltipManager.NORMAL.put(ModBlocks.CRUSHING_TABLE.asItem(), "Perform crushing recipes");
        ItemTooltipManager.NORMAL.put(ModBlocks.SIFTING_TABLE.asItem(), "Perform sifting recipes");
        ItemTooltipManager.NORMAL.put(ModBlocks.UNPACKING_TABLE.asItem(), "Perform unpacking recipes");
        ItemTooltipManager.NORMAL.put(
            ModBlocks.JEWEL_CRAFTING_TABLE.asItem(), """
                                                     A crafting station for rare items
                                                     Amulets, Smithing Templates, Music Discs, Trial Keys, Totems, and more"""
        );
        ItemTooltipManager.NORMAL.put(
            ModFoodItems.CHOCOLATE.get(),
            "Tasty chocolate made with real cocoa butter, eat a bite to gain Speed"
        );
        ItemTooltipManager.NORMAL.put(
            ModFoodItems.BLACK_CHOCOLATE.get(),
            "Tasty dark chocolate made with real cocoa butter, eat a bite to gain Haste"
        );
        ItemTooltipManager.NORMAL.put(
            ModFoodItems.WHITE_CHOCOLATE.get(),
            "Tasty white chocolate made with real cocoa butter, eat a bite to gain Jump Boost"
        );
        ItemTooltipManager.NORMAL.put(ModBlocks.CHOCOLATE_BLOCK.asItem(), "Made by real cocoa butter, step on it to gain Speed");
        ItemTooltipManager.NORMAL.put(ModBlocks.CHOCOLATE_SLAB.asItem(), "Made by real cocoa butter, step on it to gain Speed");
        ItemTooltipManager.NORMAL.put(ModBlocks.CHOCOLATE_STAIRS.asItem(), "Made by real cocoa butter, step on them to gain Speed");
        ItemTooltipManager.NORMAL.put(ModBlocks.BLACK_CHOCOLATE_BLOCK.asItem(), "Made by real cocoa butter, step on it to gain Haste");
        ItemTooltipManager.NORMAL.put(ModBlocks.BLACK_CHOCOLATE_SLAB.asItem(), "Made by real cocoa butter, step on it to gain Haste");
        ItemTooltipManager.NORMAL.put(ModBlocks.BLACK_CHOCOLATE_STAIRS.asItem(), "Made by real cocoa butter, step on it to gain Haste");
        ItemTooltipManager.NORMAL.put(ModBlocks.WHITE_CHOCOLATE_BLOCK.asItem(), "Made by real cocoa butter, step on it to gain Jump Boost");
        ItemTooltipManager.NORMAL.put(ModBlocks.WHITE_CHOCOLATE_SLAB.asItem(), "Made by real cocoa butter, step on it to gain Jump Boost");
        ItemTooltipManager.NORMAL.put(
            ModBlocks.WHITE_CHOCOLATE_STAIRS.asItem(),
            "Made by real cocoa butter, step on them to gain Jump Boost"
        );
        ItemTooltipManager.NORMAL.put(
            ModBlocks.BLACK_WHITE_CHOCOLATE_BLOCK.asItem(),
            "Made by mixing white and dark chocolate, step on it to gain Haste and Jump Boost"
        );
        ItemTooltipManager.NORMAL.put(ModItems.SEEDS_PACK.get(), "Open to obtain a random seed or crop");
        ItemTooltipManager.NORMAL.put(ModItems.EXP_GEM.get(), "Right-click to extract the EXP contained inside");
        ItemTooltipManager.NORMAL.put(ModBlocks.CONTROLLABLE_SAND.asItem(), "Sand that can be controlled by redstone to rise or fall");
        ItemTooltipManager.NORMAL.put(ModBlocks.PLYWOOD_BLOCK.asItem(), "Solid wood? Not a chance");
        ItemTooltipManager.NORMAL.put(ModBlocks.PLYWOOD_STAIRS.asItem(), "Solid wood? Not a chance");
        ItemTooltipManager.NORMAL.put(ModBlocks.PLYWOOD_SLAB.asItem(), "Solid wood? Not a chance");
        ItemTooltipManager.NORMAL.put(ModBlocks.ANCIENT_SEA_REEF.asItem(), "A chunk of sea reef – looks like it's hiding some treasure");
        ItemTooltipManager.NORMAL.put(ModBlocks.VOID_MATTER_BLOCK.asItem(), "A chunk of void...");
        ItemTooltipManager.NORMAL.put(
            ModBlocks.EXCITED_STATE_VOID_MATTER_BLOCK.asItem(),
            "A chunk of void... exciting void... comes from a Black Hole"
        );
        ItemTooltipManager.NORMAL.put(ModBlocks.CREATIVE_GENERATOR.asItem(), "Provide up to 65536 kW of power, can also be used as a load");
        ItemTooltipManager.NORMAL.put(ModFoodItems.COCOA_BUTTER.asItem(), "One hundred percent natural pure cocoa butter!");

        ItemTooltipManager.NORMAL.put(
            Items.HEAVY_WEIGHTED_PRESSURE_PLATE,
            "Output a redstone signal based on the number of entities, also an iron plate"
        );
        ItemTooltipManager.NORMAL.put(
            Items.LIGHT_WEIGHTED_PRESSURE_PLATE,
            "Output a redstone signal based on the number of entities, also a gold plate"
        );
        ItemTooltipManager.NORMAL.put(Items.CAMPFIRE, "Heating the cauldron above, perform fast cooking recipe");
        ItemTooltipManager.NORMAL.put(Items.STONECUTTER, "Breaks the blocks above it when the anvil slams down");
        ItemTooltipManager.NORMAL.put(Items.GRINDSTONE, "When facing down, perform block polishing recipes upon being struck by an anvil");
        ItemTooltipManager.NORMAL.put(Items.IRON_TRAPDOOR, "Perform unpacking recipes");
        ItemTooltipManager.NORMAL.put(Items.SCAFFOLDING, "Perform sifting recipes");

        ItemTooltipManager.SHIFT.put(
            ModBlocks.STAMPING_PLATFORM.asItem(), """
                                                  Can be converted to the corresponding mode using a Grindstone, Scaffolding, Iron Trapdoor, or Anvil Hammer"""
        );
        ItemTooltipManager.SHIFT.put(
            ModBlocks.CRUSHING_TABLE.asItem(), """
                                               Can be converted to the corresponding mode using a Grindstone, Scaffolding, Iron Trapdoor, or Anvil Hammer"""
        );
        ItemTooltipManager.SHIFT.put(
            ModBlocks.SIFTING_TABLE.asItem(), """
                                              Can be converted to the corresponding mode using a Grindstone, Scaffolding, Iron Trapdoor, or Anvil Hammer"""
        );
        ItemTooltipManager.SHIFT.put(
            ModBlocks.UNPACKING_TABLE.asItem(), """
                                                Can be converted to the corresponding mode using a Grindstone, Scaffolding, Iron Trapdoor, or Anvil Hammer"""
        );
        ItemTooltipManager.SHIFT.put(
            ModItems.LASER_GUN.get(), """
                                      The laser damages mobs and can also mine blocks
                                      Charging longer increases damage, but watch out for overheating!
                                      Enchanting the laser gun alters its beam behavior"""
        );
        ItemTooltipManager.SHIFT.put(
            ModItems.CORRUPTED_BEACON_ACTIVATOR.get(), """
                                                       Fires a beam of corruption that pierces through targets, dealing damage and inflicting Wither
                                                       It passes through glass and does not convert mobs
                                                       Enchanting the Corrupted Beacon Exciter boosts the beam's damage"""
        );
        ItemTooltipManager.SHIFT.put(
            ModItems.TESLA_GUN.get(), """
                                      Fires chain lightning that arcs between up to 4 mobs, dealing reduced damage with each bounce
                                      The lightning can convert mobs, and lightning rods will also be targeted
                                      Each strike is followed by a cooldown, which can be shortened by enchanting the Tesla Gun"""
        );
        ItemTooltipManager.SHIFT.put(
            ModItems.ANVIL_RAILGUN.get(), """
                                          Uses the anvils in your inventory as ammo, no loading needed
                                          Hold right-click to charge, then release to launch an anvil
                                          Longer charging results in higher speed and damage
                                          Quick Charge shortens the charge time by 10% per level
                                          A real anvil explodes when it hits a block above the impact speed threshold
                                          At the default threshold, a fully charged Power VIII shot can explode at close range"""
        );
        ItemTooltipManager.SHIFT.put(
            ModItems.SPECTRAL_WEAPON_LAUNCHER.get(), """
                                                     Hold right-click to load your offhand weapon into the Spectral Weapon Launcher
                                                     Once loaded, right-click again to fire a spectral copy of that weapon, dealing damage
                                                     Each shot has a cooldown, which can be reduced by enchanting the launcher"""
        );
        ItemTooltipManager.SHIFT.put(
            ModItems.SPECTRAL_SLINGSHOT.get(), """
                                               Hold right-click to load your offhand weapon into the Spectral Slingshot
                                               Once loaded, right-click again to fire a spectral copy of that weapon, dealing damage"""
        );
        ItemTooltipManager.SHIFT.put(
            ModItems.ENERGY_WEAPON_PLATFORM.get(), """
                                                   640 MFE stored, but will only inherit the result of Energy Weapon Making
                                                   Can be crafted with different materials to create various energy weapons
                                                   Consumes capacitors to restore power"""
        );
        ItemTooltipManager.SHIFT.put(
            ModItems.CHECK_VALVE.get(), """
                                        When holding a check valve, right-click one end of a pipe to convert that end into a check valve
                                        Can remove check valve by right-clicking it while holding a check valve, or with an empty hand
                                        Supplying a redstone signal reverses the flow direction of the check valve"""
        );
        ItemTooltipManager.SHIFT.put(
            ModBlocks.CELESTIAL_FORGING_ANVIL.asItem(), """
                                                        Place an anvil to determine celestial parameters
                                                        Once a suitable celestial body is found, lock it to build a megastructure
                                                        Unlocking the celestial body will destroy the megastructure
                                                        Different megastructures serve different purposes — check the megastructure button for details"""
        );
        ItemTooltipManager.SHIFT.put(
            ModBlocks.SPECTRAL_ANVIL.asItem(), """
                                               When the upper magnet is demagnetized, a phantom shadow is created and falls downward
                                               It can pass through transparent blocks, and no matter the actual height, the impact is always treated as a 2‑block fall"""
        );
        ItemTooltipManager.SHIFT.put(
            ModBlocks.BLOCK_PLACER.asItem(), """
                                             When powered by redstone, this block places a block in front of it
                                             If struck by a falling anvil, the placement distance increases — the farther the anvil falls, the farther the block is placed
                                             No internal inventory and must obtain blocks from dropped items or container inventories behind it"""
        );
        ItemTooltipManager.SHIFT.put(
            ModBlocks.STRUCTURE_SCANNER.asItem(), """
                                                  Can store structures in Structure Disk and be used in the blueprint mode of Smart Block Placer
                                                  Maximum can store 16×16×16 structure
                                                  When powered by redstone, it will automatically scans and stores structures"""
        );
        ItemTooltipManager.SHIFT.put(
            ModBlocks.SMART_BLOCK_PLACER.asItem(), """
                                                   Advanced block placer with 5x5x5 placement area, configurable via GUI
                                                   Supports pickup mode (from containers or drops) and move mode (direct block movement)
                                                   Requires power supply, consumes %s
                                                   Put Structure Disk to enable Blue Print Mode, consumes %s"""
        );
        // 耗电随配置的放置间隔变化，这里按当前配置动态取值
        Supplier<?>[] smartBlockPlacerShiftArgs = {
            () -> UnitUtil.electricityUnit(
                SmartBlockPlacerBlockEntity.getInputPowerFor(TargetMode.POSITION.getPower()),
                false,
                false
            ),
            () -> UnitUtil.electricityUnit(
                SmartBlockPlacerBlockEntity.getInputPowerFor(TargetMode.BLUEPRINT.getPower()),
                false,
                false
            )
        };
        ItemTooltipManager.SHIFT_ARGUMENTS.put(ModBlocks.SMART_BLOCK_PLACER.asItem(), smartBlockPlacerShiftArgs);
        ItemTooltipManager.SHIFT.put(
            ModBlocks.FISH_TANK.asItem(), """
                                          Wearing it on your head provides a temporary underwater breathing effect
                                          Right-click the top with an item in hand to place the item inside
                                          Right-click the lower part of the fish tank with a tropical fish bucket in hand to release the tropical fish
                                          Can interact with Dispensers for fluid transfer"""
        );
        ItemTooltipManager.SHIFT.put(
            ModBlocks.BLOCK_DEVOURER.asItem(), """
                                               When powered by redstone, this block instantly breaks a 3×3 area of blocks in front of it
                                               If struck by a falling anvil, the breaking range increases — the farther the anvil falls, the larger the area it destroys
                                               No internal inventory, outputs items behind it — into containers, as dropped items, or at the break location if blocked
                                               Base world blocks such as stone, dirt, and deepslate drop only small amounts"""
        );
        ItemTooltipManager.SHIFT.put(
            ModBlocks.INDUCTION_LIGHT.asItem(), """
                                                Provides lighting with a power consumption of 1 kW
                                                Right‑click with Redstone to switch to Growth Acceleration Mode
                                                Right‑click with Glowstone to switch to Anti‑Monster Spawning Mode
                                                Right‑click with Void Matter to switch to Anti‑Animal Spawning Mode
                                                All three special modes consume 16 kW of power"""
        );
        ItemTooltipManager.SHIFT.put(
            ModBlocks.HELIOSTATS.asItem(), """
                                           Right‑click a Netherite Block or Tungsten Block with the handheld heliostat to set target block
                                           After placing the heliostat, it will heat the targeted block during the day, as well as the blocks above it
                                           Right‑click a targeted heliostat to inherit its target"""
        );
        ItemTooltipManager.SHIFT.put(
            ModBlocks.OVERSEER_BLOCK.asItem(),
            "Chunk loader on 3x3 Royal Steel base, higher base layers increase chunk load range (max 3 layers, 7x7 range)"
        );
        ItemTooltipManager.SHIFT.put(
            ModItems.DRAGON_ROD.asItem(),
            "Portable block devourer, left-click to mine, right-click to adjust range, larger range costs more durability"
        );
        ItemTooltipManager.SHIFT.put(
            ModItems.EMBER_DRAGON_ROD.asItem(),
            "Portable block devourer, left-click to mine, right-click to adjust range, larger range costs more durability"
        );
        ItemTooltipManager.SHIFT.put(
            ModItems.FROST_DRAGON_ROD.asItem(),
            "Portable block devourer, left-click to mine, right-click to adjust range, larger range costs more durability"
        );
        ItemTooltipManager.SHIFT.put(
            ModItems.ROYAL_DRAGON_ROD.asItem(),
            "Portable block devourer, left-click to mine, right-click to adjust range, larger range costs more durability"
        );
        ItemTooltipManager.SHIFT.put(
            ModItems.TRANSCENDENCE_DRAGON_ROD.asItem(),
            "Portable block devourer, left-click to mine, right-click to adjust range, larger range costs more durability"
        );
        ItemTooltipManager.SHIFT.put(
            ModItems.PILL_BOX.asItem(),
            "Store pills, right-click to take one pill each, and press [%s] to use them in the inventory"
        );
        Supplier<?>[] pillBoxShiftArgs = {() -> Component.keybind("key.anvilcraft.use_pill_box")};
        ItemTooltipManager.SHIFT_ARGUMENTS.put(ModItems.PILL_BOX.asItem(), pillBoxShiftArgs);
        ItemTooltipManager.SHIFT.put(
            ModItems.AMULET_BOX.asItem(), """
                                          Stores multiple active amulets or totems
                                          Right click to store the Totems of Undying on your inventory, and shift-right-click to retrieve the totems;
                                          When holding, consume the totems in the box when needed, and after consuming the totem, you may receive a secret gift"""
        );
        ItemTooltipManager.SHIFT.put(
            ModItems.SHULKER_TERMINAL.asItem(), """
                                                Automatically links to the first Shulker Container in your inventory
                                                Otherwise, links to the nearest Shulker Container within 64 blocks"""
        );
        ItemTooltipManager.SHIFT.put(
            ModBlocks.STORAGE_PORT.asItem(), """
                                             Right-click with an item to mark the port
                                             When linked, items go directly into or out of the storage
                                             Stored items are used before the port's internal items
                                             The port can hold one stack of marked items internally
                                             Hold right-click with an Anvil Hammer and move the cursor to clear the mark"""
        );
        ItemTooltipManager.SHIFT.put(
            ModBlocks.STORAGE_PORT_CONSOLIDATOR.asItem(), """
                                                          Exposes the contents of connected storage ports to storage buses
                                                          Attached directly to a storage, exposes it read-only and buffers 32 slots of input
                                                          Buffered items are inserted into the storage over time; breaking it drops the buffer
                                                          Inputs are prioritized into ports with matching filters
                                                          Right-click with a fluid bucket to pour fluid into the corresponding fluid port"""
        );

        ItemTooltipManager.SHIFT.put(
            ModBlocks.STORAGE_FLUID_PORT.asItem(), """
                                                   Stores 128 B of a single fluid
                                                   Works even when linked to no storage
                                                   Right-click with a bucket or a bottle to fill or drain it
                                                   Right-click with a Menger Sponge to clear it
                                                   Keeps its fluid when broken"""
        );

        ItemTooltipManager.SHIFT.put(
            ModBlocks.PUMP.asItem(), """
                                     Provides 10 blocks of headlift on both input and output sides (including the pump itself)
                                     Also functions as check valve, allowing liquid to flow through only in the pump's direction
                                     A redstone signal disables the pump"""
        );

        ItemTooltipManager.SHIFT.put(
            ModBlocks.CREATIVE_CRATE.asItem(), """
                                               Provides infinite items of a set type: place items inside to configure
                                               Items will not be consumed when taken out
                                               Destroys all input items when no item is configured
                                               Creative players left-click to clear the configuration
                                               Survival players left-click to take out items"""
        );
        ItemTooltipManager.SHIFT.put(
            ModBlocks.CRATE.asItem(), """
                                      Can contain 2048 unit of items
                                      Breaking it drops the contents
                                      When it holds more than 1000 items, hold Shift to break it"""
        );
        ItemTooltipManager.SHIFT.put(
            ModBlocks.LARGE_CRATE.asItem(), """
                                            Can contain 65536 unit of items
                                            Breaking it drops the contents
                                            When it holds more than 1000 items, hold Shift to break it
                                            Hold Shift and right-click to replace a 3×3×3 cube of crates with a large crate, preserving all contents
                                            Can update to Shulker Container"""
        );
        ItemTooltipManager.SHIFT.put(
            ModBlocks.SHULKER_CONTAINER.asItem(), """
                                                  Can contain 1024 types of items by default, each type with 65536 unit of items by default
                                                  Breaking it drops the container with its items stored inside
                                                  Drop Space Overcompressors on top and strike with an anvil to expand capacity
                                                  Each one doubles both the type limit and the space per type (up to 4 times)
                                                  Can update to Hyperdimension Storage Station"""
        );
        ItemTooltipManager.SHIFT.put(
            ModBlocks.HYPERDIMENSION_STORAGE_STATION.asItem(), """
                                                               Can contain infinite items
                                                               Breaking it drops the container with its items stored inside"""
        );
        ItemTooltipManager.SHIFT.put(
            ModBlocks.CREATIVE_FLUID_TANK.asItem(), """
                                                    Provides infinite fluid of a set type: fill fluid inside to configure
                                                    Fluid will not be consumed when extracted
                                                    Destroys all input fluid when no fluid is configured"""
        );
        ItemTooltipManager.SHIFT.put(
            ModBlocks.SPACETIME_SUPERCOMPUTER.asItem(), """
                                                        Executes commands stored in the supercomputer on a timer
                                                        Each execution consumes power from the grid
                                                        Acts as the computational core of the Celestial Forging Anvil"""
        );
        ItemTooltipManager.SHIFT.put(
            ModBlocks.MASS_ENERGY_INVERTER.asItem(), """
                                                     Injects %s mass per tick into adjacent Space Overcompressors
                                                     Doubles the mass gained by adjacent Space Overcompressors from anvil mass injection"""
        );
        Supplier<?>[] massEnergyInverterShiftArgs = {() -> AnvilCraft.CONFIG.machines.massEnergyInverterMassPerTick};
        ItemTooltipManager.SHIFT_ARGUMENTS.put(ModBlocks.MASS_ENERGY_INVERTER.asItem(), massEnergyInverterShiftArgs);
        ItemTooltipManager.SHIFT.put(
            ModBlocks.CELESTIAL_FORGING_ANVIL_PORTAL.asItem(), """
                                                               Teleports players and entities between two portals
                                                               Connected Celestial Forging Anvil wormholes can link two portals facing the same direction"""
        );
        ItemTooltipManager.SHIFT.put(
            ModBlocks.DRAIN.asItem(), """
                                      Draining: when more than 1 B is stored and there is space below, outputs fluid downward and fills the entire space from the bottom up
                                      Suction: when less than 3 B is stored and the same fluid is above, draws fluid from above and can empty the entire space above
                                      Does not interact with fluid at the same height; fluid can be stored for free only when it forms an infinite source"""
        );
        ItemTooltipManager.SHIFT.put(
            ModBlocks.REDSTONE_WIRE.asItem(), """
                                              It can be attached to any full face of a block,
                                              only inputs and outputs redstone signals at its breaks (ends)
                                              The redstone signal level does not decay within the wire,
                                              and the wire will not output the signal received from redstone dust back to redstone dust
                                              With wire in hand, right-click an end to extend or retract it
                                              Right-click the top of the wire or an empty spot on the same face to change its direction"""
        );
        ItemTooltipManager.SHIFT.put(
            ModBlocks.AUTO_ENCHANTING_TABLE.asItem(), """
                                                      Automatically enchants items with power from the grid
                                                      Random mode: consumes experience fluid, enchants based on nearby bookshelf level (16 kW)
                                                      Primer mode: uses a primer to list selectable enchantments, consumes experience fluid (64 kW)
                                                      Liquid enchantment mode: consumes enchanted liquid enchantment to apply a chosen enchantment up to level 15 (64 kW plus 64 kW per existing enchantment)
                                                      Redstone signal pauses the machine"""
        );
        ItemTooltipManager.SHIFT.put(
            ModBlocks.TRADING_STATION.asItem(), """
                                                Can be set to trade with players or villagers
                                                Villagers will actively trade with stations that have valid offers and fair prices
                                                Has 12 slots for temporary item storage"""
        );
        ItemTooltipManager.SHIFT.put(
            ModBlocks.CHUTE.asItem(), """
                                      Can set item filter
                                      Shift and left‑click a slot to disable it
                                      Use scroll wheel to set slot stack limit
                                      Multiple Chutes connected turn into a Simple Chute
                                      Simple Chute has only one slot and cannot be locked by redstone"""
        );
        ItemTooltipManager.SHIFT.put(
            ModBlocks.MAGNETIC_CHUTE.asItem(), """
                                               The output items will be launched with speed
                                               Can set item filter
                                               Shift and left‑click a slot to disable it
                                               Use scroll wheel to set slot stack limit
                                               Multiple Magnetic Chutes connected turn into a Simple Magnetic Chute
                                               Simple Magnetic Chute has only one slot and cannot be locked by redstone"""
        );
        ItemTooltipManager.SHIFT.put(
            ModBlocks.OVERFLOW_CHUTE.asItem(), """
                                               The output items will be launched with speed
                                               Right‑click a side face with an Anvil Hammer to open or close it as an overflow port
                                               Items leave through the output while it can accept them, and are thrown out of the overflow ports once it is blocked
                                               The input and output faces can never become overflow ports"""
        );
        ItemTooltipManager.SHIFT.put(
            ModBlocks.ITEM_SPLITTER.asItem(), """ 
                                              Holds 16 slots of items
                                              Evenly splits its contents among the containers lined up in front
                                              With no container in front, let a falling anvil strike it
                                              The fall height decides how many shares are made, thrown past obstacles up to 16 blocks ahead
                                              Always divides strictly, the remainder stays inside"""
        );
        ItemTooltipManager.SHIFT.put(
            ModBlocks.GIANT_ANVIL.asItem(), """
                                            Can be used for Multiblock Crafting and Multiblock Conversion
                                            Works with ground blocks to trigger Ground Shaking
                                            Can also perform crafting actions with a Giant Cauldron"""
        );
        ItemTooltipManager.SHIFT.put(
            ModBlocks.LARGE_CAULDRON.asItem(), """
                                               Can perform all cauldron crafting recipes
                                               Compatible with multiple processing types via different base blocks
                                               Can store multiple fluids"""
        );
        ItemTooltipManager.SHIFT.put(
            ModBlocks.FLUID_TANK.asItem(), """
                                           Stores 16B of fluids
                                           Menger Sponges expand it to 12800B and make it infinite when full
                                           Can interact with Dispensers for fluid transfer"""
        );
        ItemTooltipManager.SHIFT.put(
            ModBlocks.LARGE_FLUID_TANK.asItem(), """
                                                 Stores 512B shared by any number of fluids
                                                 Menger Sponges unlock unlimited total storage
                                                 Can store multiple fluids, each type of fluid that reaches 12800B will be converted to infinite
                                                 Can interact with Dispensers for fluid transfer"""
        );
        ItemTooltipManager.SHIFT.put(
            ModBlocks.CREATIVE_LASER.asItem(),
            "Adjustable laser level, lens and gamma mode, can be turned off by redstone"
        );
        ItemTooltipManager.SHIFT.put(
            ModBlocks.SINGULARITY_CRYSTAL.asItem(), """
                                                    Stores extreme celestial data from the Celestial Forging Anvil
                                                    Right-click it with a bound Hyperdimension Terminal to convert it into an uploader"""
        );
        ItemTooltipManager.SHIFT.put(
            ModItems.IONOCRAFT_BACKPACK.asItem(), """
                                                  Leaving the grid while flying grants slow falling until landing or reentry
                                                  Double-tap Jump to toggle slow falling during this descent"""
        );

        Map<Item, String> allTooltips = Maps.newHashMap();
        allTooltips.putAll(ItemTooltipManager.NORMAL);
        allTooltips.putAll(ItemTooltipManager.SHIFT);
        NEED_TOOLTIP_ITEMS = Collections.unmodifiableMap(allTooltips);
    }

    public static final Map<Item, String> NEED_TOOLTIP_ITEMS;

    /**
     * 为模组物品添加工具提示
     *
     * @param stack   需要添加工具提示的物品堆叠
     * @param tooltip 提示内容
     */
    public static void addTooltip(ItemStack stack, List<Component> tooltip) {
        final Item item = stack.getItem();
        final int initialTooltipSize = tooltip.size();
        if (stack.has(ModComponents.STORED_ENERGY) && !stack.is(ModItems.BUILDING_ROD)) {
            ItemTooltipManager.propertyTooltip(
                "stored_energy",
                tooltip,
                ChatFormatting.GRAY,
                UnitUtil.energyUnit(
                    stack.getOrDefault(ModComponents.STORED_ENERGY, 0),
                    Screen.hasShiftDown()
                )
            );
        }
        if (stack.has(ModComponents.MULTIPHASE)) {
            ItemTooltipManager.propertyTooltip(
                "multiphase",
                tooltip,
                0xDD91FA,
                ModKeyMappings.SWITCH_TOOL_MODE.get().getTranslatedKeyMessage()
            );
        }
        var equipmentAbility = EquipmentArmorItem.abilityComponent(stack);
        if (equipmentAbility != null) {
            boolean enabled = stack.getOrDefault(equipmentAbility, true);
            ItemTooltipManager.propertyTooltip(
                equipmentAbility == ModComponents.NIGHT_VISION_ENABLED ? "night_vision" : "charged_jump",
                tooltip,
                0xDD91FA,
                ModKeyMappings.SWITCH_TOOL_MODE.get().getTranslatedKeyMessage(),
                Component.translatable(enabled ? "options.on" : "options.off")
                    .withStyle(enabled ? ChatFormatting.GREEN : ChatFormatting.RED)
            );
        }
        if (stack.has(ModComponents.DEVOUR_PROTECT_CONTAINERS)) {
            boolean protectContainers = stack.getOrDefault(ModComponents.DEVOUR_PROTECT_CONTAINERS, false);
            ItemTooltipManager.propertyTooltip(
                "protect_containers",
                tooltip,
                0xDD91FA,
                Component.translatable(protectContainers ? "tooltip.anvilcraft.property.protect_containers.on"
                                                         : "tooltip.anvilcraft.property.protect_containers.off")
                    .withStyle(protectContainers ? ChatFormatting.GREEN : ChatFormatting.RED)
            );
        }
        if (stack.has(ModComponents.PROVIDENCE)) {
            if (Screen.hasShiftDown()) {
                ItemTooltipManager.propertyTooltip(
                    "providence.shifting", tooltip, 0xFFCB62, ComponentUtils.formatList(
                        List.of(
                            Component.translatable("enchantment.minecraft.fortune"),
                            Component.translatable("enchantment.minecraft.looting"),
                            Component.translatable("enchantment.anvilcraft.beheading"),
                            Component.translatable("enchantment.minecraft.thorns"),
                            Component.translatable("enchantment.minecraft.luck_of_the_sea")
                        ), ComponentUtils.DEFAULT_NO_STYLE_SEPARATOR
                    )
                );
            } else {
                ItemTooltipManager.propertyTooltip(
                    "providence",
                    tooltip,
                    0xFFCB62,
                    Component.translatable("key.keyboard.left.shift")
                );
            }
        }
        if (stack.has(ModComponents.ETERNAL)) {
            ItemTooltipManager.propertyTooltip("eternal", tooltip, 0xD3C5F6);
        }
        if (stack.has(ModComponents.FEROCIOUS)) {
            ItemTooltipManager.propertyTooltip("ferocious", tooltip, 0xDD1212);
        }
        if (stack.has(ModComponents.MERCILESS)) {
            ItemTooltipManager.propertyTooltip("merciless", tooltip, 0xB4F0F6);
        }
        if (stack.has(ModComponents.FIRE_REFORGING)) {
            ItemTooltipManager.propertyTooltip("fire_reforging", tooltip, ChatFormatting.GOLD);
        }
        if (ItemTooltipManager.SHIFT.containsKey(item)) {
            if (Screen.hasShiftDown()) {
                ItemTooltipManager.addShiftTooltip(tooltip, item);
            } else {
                if (ItemTooltipManager.NORMAL.containsKey(item)) {
                    ItemTooltipManager.addNormalTooltip(tooltip, item);
                }
                int anvilCraftLines = tooltip.size() - initialTooltipSize;
                tooltip.add(
                    1 + anvilCraftLines, Component.translatable(
                        "tooltip.anvilcraft.press_key",
                        Component.translatable("tooltip.anvilcraft.key", Component.translatable("key.keyboard.left.shift"))
                            .withStyle(ChatFormatting.WHITE)
                    ).withStyle(ChatFormatting.DARK_GRAY)
                );
            }
        } else if (ItemTooltipManager.NORMAL.containsKey(item)) {
            ItemTooltipManager.addNormalTooltip(tooltip, item);
        }
        if (stack.is(ModItems.BUILDING_ROD)) {
            tooltip.add(
                1, Component.translatable(
                    "tooltip.anvilcraft.property.stored_energy",
                    UnitUtil.energyUnit(stack.getOrDefault(ModComponents.STORED_ENERGY, 0), Screen.hasShiftDown())
                ).withStyle(ChatFormatting.GRAY)
            );
        }
        if (stack.is(ModItemTags.REINFORCED_CONCRETE)) {
            tooltip.add(1, Component.translatable("tooltip.anvilcraft.item.reinforced_concrete").withStyle(ChatFormatting.GRAY));
        }
    }

    public static Optional<TooltipComponent> getStorageTooltip(ItemStack stack) {
        StorageRef ref = stack.get(ModComponents.STORAGE);
        if (ref == null || ref.id().isEmpty()) {
            return Optional.empty();
        }
        UUID storageId = ref.id().get();
        StorageServerStub.StorageUsage usage = ItemTooltipManager.STORAGE_USAGE.get(storageId);
        if (usage == null || System.currentTimeMillis() - ItemTooltipManager.STORAGE_USAGE_TIMES.getOrDefault(storageId, 0L)
                             > ItemTooltipManager.STORAGE_USAGE_REFRESH_INTERVAL) {
            ItemTooltipManager.requestStorageUsage(storageId);
        }
        if (usage == null || usage.typeLimit() < 0) {
            return Optional.empty();
        }
        return Optional.of(new StorageTooltip(usage.usedTypes(), usage.typeLimit(), usage.types()));
    }

    private static void requestStorageUsage(UUID storageId) {
        if (Minecraft.getInstance().player == null) {
            return;
        }
        if (!ItemTooltipManager.STORAGE_USAGE_PENDING.add(storageId)) {
            return;
        }
        StorageClientStub.loadUsage(storageId).whenComplete((usage, error) -> {
            ItemTooltipManager.STORAGE_USAGE_PENDING.remove(storageId);
            if (error != null || usage == null || usage.typeLimit() < 0) {
                return;
            }
            ItemTooltipManager.STORAGE_USAGE.put(storageId, usage);
            ItemTooltipManager.STORAGE_USAGE_TIMES.put(storageId, System.currentTimeMillis());
        });
    }

    /**
     * 添加翻译后的tooltip，自动将 \n 拆分为多行
     */
    private static void addTranslatedTooltip(List<Component> tooltip, String key, Object... args) {
        List<Component> lines = TooltipUtil.translatedLines(key, ChatFormatting.GRAY, args);
        // 倒序插到下标 1，使多行在 tooltip 开头保持原有顺序
        for (int i = lines.size() - 1; i >= 0; i--) {
            tooltip.add(1, lines.get(i));
        }
    }

    private static void addNormalTooltip(List<Component> tooltip, Item item) {
        final int previousSize = tooltip.size();
        ItemTooltipManager.addTranslatedTooltip(
            tooltip,
            ItemTooltipManager.getTranslationKey(item),
            ItemTooltipManager.getAllArgs(ItemTooltipManager.NORMAL_ARGUMENTS.getOrDefault(item, new Supplier<?>[0]))
        );
        if (item instanceof EquipmentArmorItem armor && armor.isWeatherproof() && tooltip.size() > previousSize) {
            int lastLine = tooltip.size() - previousSize;
            tooltip.set(lastLine, tooltip.get(lastLine).copy().withStyle(ChatFormatting.AQUA));
        }
    }

    private static void addShiftTooltip(List<Component> tooltip, Item item) {
        final int previousSize = tooltip.size();
        ItemTooltipManager.addTranslatedTooltip(
            tooltip,
            ItemTooltipManager.getTranslationKeyShift(item),
            ItemTooltipManager.getAllArgs(ItemTooltipManager.SHIFT_ARGUMENTS.getOrDefault(item, new Supplier<?>[0]))
        );
        if (item == ModBlocks.LENS.asItem()) {
            int[] colors = {0x00FFBF, 0xB4F0F6, 0xFFAA00};
            for (int i = 0; i < Math.min(colors.length, tooltip.size() - previousSize); i++) {
                tooltip.set(i + 1, tooltip.get(i + 1).copy().withColor(colors[i]));
            }
        }
    }

    public static String getTranslationKey(Item item) {
        if (item == ModBlocks.INFINITE_COLLECTOR.asItem()) {
            return "tooltip.anvilcraft.item.infinite_collector.generation";
        }
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(item);
        return "tooltip.%s.item.%s".formatted(key.getNamespace(), key.getPath());
    }

    public static String getTranslationKeyShift(Item item) {
        if (item == ModBlocks.STORAGE_PORT.asItem()) {
            return ItemTooltipManager.getTranslationKey(item) + ".shift.direct_access";
        }
        return ItemTooltipManager.getTranslationKey(item) + ".shift";
    }

    public static Map<Item, String> getNormalMap() {
        return Collections.unmodifiableMap(ItemTooltipManager.NORMAL);
    }

    public static Map<Item, String> getShiftMap() {
        return Collections.unmodifiableMap(ItemTooltipManager.SHIFT);
    }

    private static void propertyTooltip(String propertyName, List<Component> tooltip, ChatFormatting color, Object... args) {
        int i = 0;
        for (int j = 0; j < tooltip.size(); j++) {
            if (tooltip.get(j).getContents() instanceof TranslatableContents t && t.getKey().contains("enchantment") && ListUtil.safelyGet(
                    tooltip,
                    j + 1
                ).flatMap(tooltipI -> Util.castSafely(tooltipI.getContents(), TranslatableContents.class)).map(TranslatableContents::getKey)
                .filter(key -> key.contains("enchantment")).isEmpty()) {
                i = j;
                break;
            }
        }
        tooltip.add(1 + i, Component.translatable("tooltip.anvilcraft.property.%s".formatted(propertyName), args).withStyle(color));
    }

    private static void propertyTooltip(String propertyName, List<Component> tooltip, int color) {
        int i = 0;
        for (int j = 0; j < tooltip.size(); j++) {
            if (tooltip.get(j).getContents() instanceof TranslatableContents t && t.getKey().contains("enchantment") && ListUtil.safelyGet(
                    tooltip,
                    j + 1
                ).flatMap(tooltipI -> Util.castSafely(tooltipI.getContents(), TranslatableContents.class)).map(TranslatableContents::getKey)
                .filter(key -> key.contains("enchantment")).isEmpty()) {
                i = j;
                break;
            }
        }
        tooltip.add(1 + i, Component.translatable("tooltip.anvilcraft.property.%s".formatted(propertyName)).withColor(color));
    }

    private static void propertyTooltip(String propertyName, List<Component> tooltip, int color, Object... args) {
        int i = 0;
        for (int j = 0; j < tooltip.size(); j++) {
            if (tooltip.get(j).getContents() instanceof TranslatableContents t && t.getKey().contains("enchantment") && ListUtil.safelyGet(
                    tooltip,
                    j + 1
                ).flatMap(tooltipI -> Util.castSafely(tooltipI.getContents(), TranslatableContents.class)).map(TranslatableContents::getKey)
                .filter(key -> key.contains("enchantment")).isEmpty()) {
                i = j;
                break;
            }
        }
        tooltip.add(1 + i, Component.translatable("tooltip.anvilcraft.property.%s".formatted(propertyName), args).withColor(color));
    }

    private static Object[] getAllArgs(Supplier<?>[] argSuppliers) {
        Object[] args = new Object[argSuppliers.length];
        for (int i = 0, argSuppliersLength = argSuppliers.length; i < argSuppliersLength; i++) {
            Supplier<?> argSupplier = argSuppliers[i];
            args[i] = argSupplier.get();
        }
        return args;
    }
}
