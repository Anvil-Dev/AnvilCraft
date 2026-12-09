package dev.dubhe.anvilcraft.data.advancement;

import dev.anvilcraft.lib.v2.registrum.providers.RegistrumAdvancementProvider;
import dev.anvilcraft.lib.v2.util.predicate.BlockStatePredicate;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.advancements.criterion.AnvilHammerHurtEntityTrigger;
import dev.dubhe.anvilcraft.api.advancement.AdvancementLineHelper;
import dev.dubhe.anvilcraft.block.entity.HeatCollectorBlockEntity;
import dev.dubhe.anvilcraft.block.entity.celestial.StellarTerminal;
import dev.dubhe.anvilcraft.init.block.ModBlockTags;
import dev.dubhe.anvilcraft.init.block.ModBlocks;
import dev.dubhe.anvilcraft.init.item.ModFoodItems;
import dev.dubhe.anvilcraft.init.item.ModItems;
import dev.dubhe.anvilcraft.init.loot.ModLootTables;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementRequirements;
import net.minecraft.advancements.AdvancementRewards;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.advancements.predicates.MinMaxBounds;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.advancements.triggers.ImpossibleTrigger;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.List;
import java.util.Objects;

public class ModAdvancementsHandler {
    @SuppressWarnings("unused")
    public static void init(RegistrumAdvancementProvider provider) {
        HolderLookup.Provider registries = Objects.requireNonNull(provider.getProvider());
        HolderGetter<Item> itemLookup = registries.lookupOrThrow(Registries.ITEM);
        HolderGetter<Block> blockLookup = registries.lookupOrThrow(Registries.BLOCK);
        HolderGetter<EntityType<?>> entityTypeLookup = registries.lookupOrThrow(Registries.ENTITY_TYPE);
        AdvancementLineHelper mainLine = new AdvancementLineHelper(AnvilCraft.MOD_ID, registries);
        AdvancementHolder root = mainLine.next()
            .display(
                ModBlocks.ROYAL_ANVIL.asItem(),
                Component.translatable("advancements.anvilcraft.root.title"),
                Component.translatable("advancements.anvilcraft.root.description"),
                AnvilCraft.of("gui/misc/background/advancement"),
                AdvancementType.TASK,
                false,
                true,
                false
            )
            .playerFirstDetected("join")
            .rewardLoot(ModLootTables.ADVANCEMENT_ROOT)
            .save(provider, "root");

        AdvancementLineHelper wisdomLine = mainLine.createBranch();
        AdvancementHolder wisdomTree = wisdomLine.next()
            .display(
                ModBlocks.MONOLITH.asItem(),
                Component.translatable("advancements.anvilcraft.wisdom_tree.title"),
                Component.translatable("advancements.anvilcraft.wisdom_tree.description"),
                AdvancementType.TASK
            )
            .monolithTouch("monolith_touch")
            .save(provider, "wisdom_tree");

        AdvancementLineHelper diceLine = mainLine.createBranch();
        AdvancementHolder diceTripleSix = diceLine.next()
            .display(
                ModBlocks.REDSTONE_DICE.asItem(),
                Component.translatable("advancements.anvilcraft.dice_triple_six.title"),
                Component.translatable("advancements.anvilcraft.dice_triple_six.description"),
                AdvancementType.GOAL
            )
            .diceTripleSix("dice_triple_six")
            .save(provider, "dice_triple_six");

        AdvancementLineHelper fishTankLine = mainLine.createBranch();
        AdvancementHolder fishTank = fishTankLine.next()
            .display(
                ModBlocks.FISH_TANK.asItem(),
                Component.translatable("advancements.anvilcraft.fish_tank.title"),
                Component.translatable("advancements.anvilcraft.fish_tank.description"),
                AdvancementType.TASK
            )
            .recipeAnc("craft_fish_tank", "fish_tank")
            .playerPlace("place_fish_tank", ModBlocks.FISH_TANK)
            .requireAll()
            .save(provider, "fish_tank");
        AdvancementHolder breathingHelmet = fishTankLine.next()
            .display(
                ModItems.BREATHING_HELMET,
                Component.translatable("advancements.anvilcraft.breathing_helmet.title"),
                Component.translatable("advancements.anvilcraft.breathing_helmet.description"),
                AdvancementType.TASK
            )
            .wearBreathingHelmet("wear_breathing_helmet")
            .save(provider, "breathing_helmet");
        AdvancementHolder moonLanding = fishTankLine.next()
            .display(
                ModBlocks.LUNAR_ROCK.asItem(),
                Component.translatable("advancements.anvilcraft.moon_landing.title"),
                Component.translatable("advancements.anvilcraft.moon_landing.description"),
                AdvancementType.GOAL
            )
            .moonLanding("moon_landing")
            .save(provider, "moon_landing");
        AdvancementHolder moonFarSide = fishTankLine.next()
            .display(
                ModBlocks.LUNAR_SOIL.asItem(),
                Component.translatable("advancements.anvilcraft.moon_far_side.title"),
                Component.translatable("advancements.anvilcraft.moon_far_side.description"),
                AdvancementType.CHALLENGE
            )
            .moonFarSide("moon_far_side")
            .save(provider, "moon_far_side");

        AdvancementLineHelper clawLine = mainLine.createBranch();
        AdvancementHolder crabClaw = clawLine.next()
            .display(
                ModItems.CRAB_CLAW,
                Component.translatable("advancements.anvilcraft.crab_claw.title"),
                Component.translatable("advancements.anvilcraft.crab_claw.description"),
                AdvancementType.TASK
            )
            .hasItems("has_crab_claw", ModItems.CRAB_CLAW)
            .save(provider, "crab_claw");
        AdvancementHolder placer = clawLine.next()
            .display(
                ModBlocks.BLOCK_PLACER.asItem(),
                Component.translatable("advancements.anvilcraft.placer.title"),
                Component.translatable("advancements.anvilcraft.placer.description"),
                AdvancementType.TASK
            )
            .placerPlace("placer_place_placer", ModBlocks.BLOCK_PLACER)
            .save(provider, "block_placer");
        AdvancementHolder placerShuttle = clawLine.createBranch().next()
            .display(
                ModBlocks.SMART_BLOCK_PLACER.asItem(),
                Component.translatable("advancements.anvilcraft.placer_shuttle.title"),
                Component.translatable("advancements.anvilcraft.placer_shuttle.description"),
                AdvancementType.GOAL,
                true
            )
            .placerShuttle("placer_shuttle")
            .save(provider, "placer_shuttle");
        AdvancementHolder devourer = clawLine.next()
            .display(
                ModBlocks.BLOCK_DEVOURER.asItem(),
                Component.translatable("advancements.anvilcraft.devourer.title"),
                Component.translatable("advancements.anvilcraft.devourer.description"),
                AdvancementType.CHALLENGE
            )
            .devourerDevour("devourer_devour_devourer", ModBlocks.BLOCK_DEVOURER)
            .save(provider, "block_devourer");

        AdvancementLineHelper geodeLine = mainLine.createBranch();
        AdvancementHolder geode = geodeLine.next()
            .display(
                ModItems.GEODE,
                Component.translatable("advancements.anvilcraft.geode.title"),
                Component.translatable("advancements.anvilcraft.geode.description"),
                AdvancementType.TASK
            )
            .useItem("use_geode", itemLookup, ModItems.GEODE)
            .save(provider, "geode");
        AdvancementHolder amethystPickaxe = geodeLine.next()
            .display(
                ModItems.AMETHYST_PICKAXE,
                Component.translatable("advancements.anvilcraft.amethyst_pickaxe.title"),
                Component.translatable("advancements.anvilcraft.amethyst_pickaxe.description"),
                AdvancementType.TASK
            )
            .recipeAnc("crafting_amethyst_pickaxe", "amethyst_pickaxe")
            .save(provider, "amethyst_pickaxe");
        AdvancementHolder topaz = geodeLine.next()
            .display(
                ModItems.TOPAZ,
                Component.translatable("advancements.anvilcraft.topaz.title"),
                Component.translatable("advancements.anvilcraft.topaz.description"),
                AdvancementType.GOAL
            )
            .useItem("use_topaz", itemLookup, ModItems.TOPAZ)
            .save(provider, "topaz");
        AdvancementHolder liftingAnvil = geodeLine.next()
            .display(
                ModBlocks.MAGNET_BLOCK,
                Component.translatable("advancements.anvilcraft.lifting_anvil.title"),
                Component.translatable("advancements.anvilcraft.lifting_anvil.description"),
                AdvancementType.TASK
            )
            .liftingAnvil("lifting_anvil")
            .anvilOnGround("anvil_on_ground")
            .save(provider, "lifting_anvil");

        AdvancementLineHelper autoLine = mainLine.createBranch();
        AdvancementHolder redstoneMilker = autoLine.next()
            .display(
                Blocks.DISPENSER,
                Component.translatable("advancements.anvilcraft.redstone_milker.title"),
                Component.translatable("advancements.anvilcraft.redstone_milker.description"),
                AdvancementType.TASK
            )
            .milk("milk")
            .save(provider, "redstone_milker");
        AdvancementHolder realLooting = autoLine.next()
            .display(
                Blocks.ANVIL,
                Component.translatable("advancements.anvilcraft.real_looting.title"),
                Component.translatable("advancements.anvilcraft.real_looting.description"),
                AdvancementType.TASK
            )
            .anvilLooting("anvil_looting")
            .save(provider, "real_looting");
        AdvancementHolder ironMeterReversal = autoLine.next()
            .display(
                Blocks.IRON_BLOCK,
                Component.translatable("advancements.anvilcraft.iron_meter_reversal.title"),
                Component.translatable("advancements.anvilcraft.iron_meter_reversal.description"),
                AdvancementType.GOAL
            )
            .anvilLooting("anvil_looting_iron_golem", entityTypeLookup, EntityTypes.IRON_GOLEM)
            .repairIronGolem("repair_iron_golem")
            .save(provider, "iron_meter_reversal");

        AdvancementHolder dang = mainLine.next()
            .display(
                Blocks.ANVIL,
                Component.translatable("advancements.anvilcraft.dang.title"),
                Component.translatable("advancements.anvilcraft.dang.description"),
                AdvancementType.GOAL
            )
            .inWorldRecipe("anything_anvil_crafting")
            .save(provider, "dang");

        AdvancementLineHelper foodLine = mainLine.createBranch();
        AdvancementHolder compressedBiscuit = foodLine.next()
            .display(
                ModFoodItems.CANNED_FOOD,
                Component.translatable("advancements.anvilcraft.compressed_biscuit.title"),
                Component.translatable("advancements.anvilcraft.compressed_biscuit.description"),
                AdvancementType.TASK
            )
            .compressedBiscuit("compressed_biscuit")
            .save(provider, "compressed_biscuit");
        AdvancementHolder bigStomach = foodLine.next()
            .display(
                ModItems.TIN_CAN,
                Component.translatable("advancements.anvilcraft.big_stomach.title"),
                Component.translatable("advancements.anvilcraft.big_stomach.description"),
                AdvancementType.CHALLENGE
            )
            .bigStomach("big_stomach")
            .save(provider, "big_stomach");

        mainLine.createBranch().next()
            .display(
                ModItems.PILL_BOX,
                Component.translatable("advancements.anvilcraft.pill_box_eight.title"),
                Component.translatable("advancements.anvilcraft.pill_box_eight.description"),
                AdvancementType.GOAL
            )
            .pillBoxEight("pill_box_eight")
            .save(provider, "pill_box_eight");

        AdvancementLineHelper stoneLine = mainLine.createBranch();
        AdvancementHolder stoneCrusher = stoneLine.next()
            .display(
                Blocks.SAND,
                Component.translatable("advancements.anvilcraft.stone_crusher.title"),
                Component.translatable("advancements.anvilcraft.stone_crusher.description"),
                AdvancementType.TASK
            )
            .inWorldRecipeAnc("crush_cobblestone", "block_crush/gravel")
            .inWorldRecipeAnc("crush_gravel", "block_crush/sand")
            .save(provider, "stone_crusher");
        AdvancementHolder fossick = stoneLine.next()
            .display(
                Items.GOLD_NUGGET,
                Component.translatable("advancements.anvilcraft.fossick.title"),
                Component.translatable("advancements.anvilcraft.fossick.description"),
                AdvancementType.TASK
            )
            .inWorldRecipeAnc("mesh", "mesh/sand")
            .save(provider, "fossick");

        AdvancementLineHelper iceLine = mainLine.createBranch();
        AdvancementHolder iceMaker = iceLine.next()
            .display(
                Items.ICE,
                Component.translatable("advancements.anvilcraft.ice_maker.title"),
                Component.translatable("advancements.anvilcraft.ice_maker.description"),
                AdvancementType.TASK
            )
            .inWorldRecipeAnc("make_ice", "squeezing/powder_snow_cauldron_from_snow_block")
            .save(provider, "ice_maker");
        AdvancementHolder four281 = iceLine.next()
            .display(
                Items.BLUE_ICE,
                Component.translatable("advancements.anvilcraft.four281.title"),
                Component.translatable("advancements.anvilcraft.four281.description"),
                AdvancementType.TASK
            )
            .inWorldRecipeAnc("packed_ice", "block_compress/packed_ice")
            .inWorldRecipeAnc("blue_ice", "block_compress/blue_ice")
            .save(provider, "4281");

        AdvancementLineHelper stampingLine = mainLine.createBranch();
        AdvancementHolder vanillaIronPlate = stampingLine.next()
            .display(
                Items.HEAVY_WEIGHTED_PRESSURE_PLATE,
                Component.translatable("advancements.anvilcraft.vanilla_iron_plate.title"),
                Component.translatable("advancements.anvilcraft.vanilla_iron_plate.description"),
                AdvancementType.TASK
            )
            .inWorldRecipeAnc("heavy_weighted_pressure_plate", "stamping/heavy_weighted_pressure_plate")
            .save(provider, "vanilla_iron_plate");
        AdvancementHolder recyclingDiamonds = stampingLine.next()
            .display(
                Items.DIAMOND,
                Component.translatable("advancements.anvilcraft.recycling_diamonds.title"),
                Component.translatable("advancements.anvilcraft.recycling_diamonds.description"),
                AdvancementType.TASK
            )
            .requireAny()
            .inWorldRecipeAnc("diamond_pickaxe", "item_crush/tool/diamond_pickaxe_2_diamond")
            .inWorldRecipeAnc("diamond_axe", "item_crush/tool/diamond_axe_2_diamond")
            .inWorldRecipeAnc("diamond_sword", "item_crush/tool/diamond_sword_2_diamond")
            .inWorldRecipeAnc("diamond_hoe", "item_crush/tool/diamond_hoe_2_diamond")
            .inWorldRecipeAnc("diamond_shovel", "item_crush/tool/diamond_shovel_2_diamond")
            .inWorldRecipeAnc("diamond_helmet", "item_crush/armor/diamond_helmet_2_diamond")
            .inWorldRecipeAnc("diamond_chestplate", "item_crush/armor/diamond_chestplate_2_diamond")
            .inWorldRecipeAnc("diamond_leggings", "item_crush/armor/diamond_leggings_2_diamond")
            .inWorldRecipeAnc("diamond_boots", "item_crush/armor/diamond_boots_2_diamond")
            .inWorldRecipeAnc("diamond_horse_armor", "item_crush/armor/diamond_horse_armor_2_diamond")
            .save(provider, "recycling_diamonds");

        AdvancementHolder circularEconomy = stampingLine.next()
            .display(
                Items.IRON_INGOT,
                Component.translatable("advancements.anvilcraft.circular_economy.title"),
                Component.translatable("advancements.anvilcraft.circular_economy.description"),
                AdvancementType.GOAL
            )
            .inWorldRecipeAnc("chainmail_boots", "item_crush/armor/chainmail_boots_2_iron_chain")
            .inWorldRecipeAnc("chainmail_chestplate", "item_crush/armor/chainmail_chestplate_2_iron_chain")
            .inWorldRecipeAnc("chainmail_helmet", "item_crush/armor/chainmail_helmet_2_iron_chain")
            .inWorldRecipeAnc("chainmail_leggings", "item_crush/armor/chainmail_leggings_2_iron_chain")
            .inWorldRecipeAnc("leather_boots", "item_crush/armor/leather_boots_2_leather")
            .inWorldRecipeAnc("leather_chestplate", "item_crush/armor/leather_chestplate_2_leather")
            .inWorldRecipeAnc("leather_helmet", "item_crush/armor/leather_helmet_2_leather")
            .inWorldRecipeAnc("leather_leggings", "item_crush/armor/leather_leggings_2_leather")
            .inWorldRecipeAnc("leather_horse_armor", "item_crush/armor/leather_horse_armor_2_leather")
            .inWorldRecipeAnc("golden_boots", "item_crush/armor/golden_boots_2_gold_ingot")
            .inWorldRecipeAnc("golden_chestplate", "item_crush/armor/golden_chestplate_2_gold_ingot")
            .inWorldRecipeAnc("golden_helmet", "item_crush/armor/golden_helmet_2_gold_ingot")
            .inWorldRecipeAnc("golden_leggings", "item_crush/armor/golden_leggings_2_gold_ingot")
            .inWorldRecipeAnc("golden_horse_armor", "item_crush/armor/golden_horse_armor_2_gold_ingot")
            .inWorldRecipeAnc("golden_axe", "item_crush/tool/golden_axe_2_gold_ingot")
            .inWorldRecipeAnc("golden_hoe", "item_crush/tool/golden_hoe_2_gold_ingot")
            .inWorldRecipeAnc("golden_pickaxe", "item_crush/tool/golden_pickaxe_2_gold_ingot")
            .inWorldRecipeAnc("golden_shovel", "item_crush/tool/golden_shovel_2_gold_ingot")
            .inWorldRecipeAnc("golden_sword", "item_crush/tool/golden_sword_2_gold_ingot")
            .inWorldRecipeAnc("iron_boots", "item_crush/armor/iron_boots_2_iron_ingot")
            .inWorldRecipeAnc("iron_chestplate", "item_crush/armor/iron_chestplate_2_iron_ingot")
            .inWorldRecipeAnc("iron_helmet", "item_crush/armor/iron_helmet_2_iron_ingot")
            .inWorldRecipeAnc("iron_leggings", "item_crush/armor/iron_leggings_2_iron_ingot")
            .inWorldRecipeAnc("iron_horse_armor", "item_crush/armor/iron_horse_armor_2_iron_ingot")
            .inWorldRecipeAnc("iron_axe", "item_crush/tool/iron_axe_2_iron_ingot")
            .inWorldRecipeAnc("iron_hoe", "item_crush/tool/iron_hoe_2_iron_ingot")
            .inWorldRecipeAnc("iron_pickaxe", "item_crush/tool/iron_pickaxe_2_iron_ingot")
            .inWorldRecipeAnc("iron_shovel", "item_crush/tool/iron_shovel_2_iron_ingot")
            .inWorldRecipeAnc("iron_sword", "item_crush/tool/iron_sword_2_iron_ingot")
            .inWorldRecipeAnc("diamond_boots", "item_crush/armor/diamond_boots_2_diamond")
            .inWorldRecipeAnc("diamond_chestplate", "item_crush/armor/diamond_chestplate_2_diamond")
            .inWorldRecipeAnc("diamond_helmet", "item_crush/armor/diamond_helmet_2_diamond")
            .inWorldRecipeAnc("diamond_leggings", "item_crush/armor/diamond_leggings_2_diamond")
            .inWorldRecipeAnc("diamond_horse_armor", "item_crush/armor/diamond_horse_armor_2_diamond")
            .inWorldRecipeAnc("diamond_axe", "item_crush/tool/diamond_axe_2_diamond")
            .inWorldRecipeAnc("diamond_hoe", "item_crush/tool/diamond_hoe_2_diamond")
            .inWorldRecipeAnc("diamond_pickaxe", "item_crush/tool/diamond_pickaxe_2_diamond")
            .inWorldRecipeAnc("diamond_shovel", "item_crush/tool/diamond_shovel_2_diamond")
            .inWorldRecipeAnc("diamond_sword", "item_crush/tool/diamond_sword_2_diamond")
            .requirements(new AdvancementRequirements(List.of(
                List.of("chainmail_boots", "chainmail_chestplate", "chainmail_helmet", "chainmail_leggings"),
                List.of("leather_boots", "leather_chestplate", "leather_helmet", "leather_leggings", "leather_horse_armor"),
                List.of("golden_boots", "golden_chestplate", "golden_helmet", "golden_leggings", "golden_horse_armor",
                    "golden_axe", "golden_hoe", "golden_pickaxe", "golden_shovel", "golden_sword"),
                List.of("iron_boots", "iron_chestplate", "iron_helmet", "iron_leggings", "iron_horse_armor",
                    "iron_axe", "iron_hoe", "iron_pickaxe", "iron_shovel", "iron_sword"),
                List.of("diamond_boots", "diamond_chestplate", "diamond_helmet", "diamond_leggings", "diamond_horse_armor",
                    "diamond_axe", "diamond_hoe", "diamond_pickaxe", "diamond_shovel", "diamond_sword")
            )))
            .save(provider, "circular_economy");

        AdvancementHolder allInOne = mainLine.next()
            .display(
                ModItems.ANVIL_HAMMER,
                Component.translatable("advancements.anvilcraft.all_in_one.title"),
                Component.translatable("advancements.anvilcraft.all_in_one.description"),
                AdvancementType.TASK
            )
            .recipeAnc("anvil_hammer", "anvil_hammer")
            .recipeAnc("royal_anvil_hammer", "smithing/royal_anvil_hammer")
            .recipeAnc("ember_anvil_hammer", "smithing/ember_anvil_hammer")
            .recipeAnc("transcendence_anvil_hammer", "two_to_one_smithing/transcendence_anvil_hammer")
            .hammerLeftClick("left_click")
            .hammerRightClick("right_click")
            .hammerShiftRightClick("shift_right_click")
            .hammerHurt("hurt_entity")
            .requireAdvs(
                List.of("anvil_hammer", "royal_anvil_hammer", "ember_anvil_hammer", "transcendence_anvil_hammer"),
                List.of("left_click"),
                List.of("right_click"),
                List.of("shift_right_click"),
                List.of("hurt_entity")
            )
            .save(provider, "all_in_one");

        AdvancementHolder saltedFishTurnsOver = mainLine.createBranch().next()
            .display(
                ModBlocks.BLOCK_COMPARATOR,
                Component.translatable("advancements.anvilcraft.salted_fish_turns_over.title"),
                Component.translatable("advancements.anvilcraft.salted_fish_turns_over.description"),
                AdvancementType.TASK,
                true
            )
            .blockComparatorTurnOver("block_comparator_turn_over")
            .save(provider, "salted_fish_turns_over");

        AdvancementLineHelper killingLine = mainLine.createBranch();
        AdvancementHolder hammerAndNail = killingLine.next()
            .display(
                ModItems.ANVIL_HAMMER,
                Component.translatable("advancements.anvilcraft.hammer.title"),
                Component.translatable("advancements.anvilcraft.hammer.description"),
                AdvancementType.CHALLENGE
            )
            .hammerKill("kill_zombie", entityTypeLookup, EntityTypes.ZOMBIE)
            .hammerKill("kill_skeleton", entityTypeLookup, EntityTypes.SKELETON)
            .hammerKill("kill_creeper", entityTypeLookup, EntityTypes.CREEPER)
            .hammerKill("kill_spider", entityTypeLookup, EntityTypes.SPIDER)
            .hammerKill("kill_pig", entityTypeLookup, EntityTypes.PIG)
            .hammerKill("kill_cow", entityTypeLookup, EntityTypes.COW)
            .hammerKill("kill_sheep", entityTypeLookup, EntityTypes.SHEEP)
            .hammerKill("kill_chicken", entityTypeLookup, EntityTypes.CHICKEN)
            .save(provider, "hammer");
        AdvancementHolder superKill = killingLine.next()
            .display(
                ModItems.ROYAL_ANVIL_HAMMER,
                Component.translatable("advancements.anvilcraft.super_kill.title"),
                Component.translatable("advancements.anvilcraft.super_kill.description"),
                AdvancementType.CHALLENGE
            )
            .addCriterion("super_kill",
                AnvilHammerHurtEntityTrigger.TriggerInstance.hurtEntity(itemLookup, 80, ModItems.ROYAL_ANVIL_HAMMER.get()))
            .save(provider, "super_kill");

        AdvancementLineHelper electLine = mainLine.createBranch();
        AdvancementHolder heartsOfIron = electLine.next()
            .display(
                ModBlocks.MAGNETO_ELECTRIC_CORE_BLOCK,
                Component.translatable("advancements.anvilcraft.hearts_of_iron.title"),
                Component.translatable("advancements.anvilcraft.hearts_of_iron.description"),
                AdvancementType.TASK
            )
            .recipeAnc("craft_magnetoelectric_core", "magnetoelectric_core")
            .save(provider, "hearts_of_iron");

        AdvancementLineHelper firepowerLine = electLine.createBranch();
        AdvancementHolder charger = firepowerLine.next()
            .display(
                ModBlocks.CHARGER,
                Component.translatable("advancements.anvilcraft.charger.title"),
                Component.translatable("advancements.anvilcraft.charger.description"),
                AdvancementType.TASK
            )
            .recipeAnc("craft_charger", "charger")
            .recipeAnc("convert_discharger", "charger_from_discharger")
            .playerPlace("place_charger", ModBlocks.CHARGER)
            .requireAdvs(List.of("craft_charger", "convert_discharger"), List.of("place_charger"))
            .save(provider, "charger");
        AdvancementHolder supercapacitor = firepowerLine.next()
            .display(
                ModItems.SUPER_CAPACITOR,
                Component.translatable("advancements.anvilcraft.supercapacitor.title"),
                Component.translatable("advancements.anvilcraft.supercapacitor.description"),
                AdvancementType.TASK
            )
            .hasItems("has_supercapacitor", ModItems.SUPER_CAPACITOR)
            .save(provider, "supercapacitor");

        AdvancementLineHelper armoryLine = firepowerLine.createBranch();
        AdvancementHolder notEnoughFirepower = armoryLine.next()
            .display(
                ModItems.ENERGY_WEAPON_PLATFORM,
                Component.translatable("advancements.anvilcraft.not_enough_firepower.title"),
                Component.translatable("advancements.anvilcraft.not_enough_firepower.description"),
                AdvancementType.CHALLENGE
            )
            .hasItems("has_anvil_railgun", ModItems.ANVIL_RAILGUN)
            .hasItems("has_laser_gun", ModItems.LASER_GUN)
            .hasItems("has_tesla_gun", ModItems.TESLA_GUN)
            .hasItems("has_corrupted_beacon_activator", ModItems.CORRUPTED_BEACON_ACTIVATOR)
            .hasItems("has_spectral_weapon_launcher", ModItems.SPECTRAL_WEAPON_LAUNCHER)
            .requireAll()
            .save(provider, "not_enough_firepower");

        AdvancementHolder railgunCollision = firepowerLine.next()
            .display(
                ModItems.ANVIL_RAILGUN,
                Component.translatable("advancements.anvilcraft.railgun_collision.title"),
                Component.translatable("advancements.anvilcraft.railgun_collision.description"),
                AdvancementType.CHALLENGE
            )
            .railgunCollision("railgun_collision")
            .save(provider, "railgun_collision");
        firepowerLine.next()
            .display(
                ModItems.ANVIL_RAILGUN,
                Component.translatable("advancements.anvilcraft.railgun_self_kill.title"),
                Component.translatable("advancements.anvilcraft.railgun_self_kill.description"),
                AdvancementType.CHALLENGE,
                true
            )
            .railgunSelfKill("railgun_self_kill")
            .save(provider, "railgun_self_kill");

        AdvancementLineHelper generateElectLine = electLine.createBranch();
        AdvancementHolder notBeacon = generateElectLine.next()
            .display(
                ModBlocks.CHARGE_COLLECTOR,
                Component.translatable("advancements.anvilcraft.not_beacon.title"),
                Component.translatable("advancements.anvilcraft.not_beacon.description"),
                AdvancementType.TASK
            )
            .recipeAnc("craft_charge_collector", "charge_collector")
            .playerPlace("place_charge_collector", ModBlocks.CHARGE_COLLECTOR)
            .save(provider, "not_beacon");
        AdvancementHolder lighter = generateElectLine.next()
            .display(
                ModBlocks.PIEZOELECTRIC_CRYSTAL,
                Component.translatable("advancements.anvilcraft.lighter.title"),
                Component.translatable("advancements.anvilcraft.lighter.description"),
                AdvancementType.TASK
            )
            .hitPiezoelectricCrystal("hit_piezoelectric_crystal")
            .save(provider, "lighter");

        AdvancementHolder networking = electLine.next()
            .display(
                ModBlocks.TRANSMISSION_POLE,
                Component.translatable("advancements.anvilcraft.networking.title"),
                Component.translatable("advancements.anvilcraft.networking.description"),
                AdvancementType.TASK
            )
            .recipeAnc("craft_transmission_pole", "transmission_pole")
            .playerPlace("place_transmission_pole", ModBlocks.TRANSMISSION_POLE)
            .save(provider, "networking");
        AdvancementHolder electricFieldRhythm = electLine.next()
            .display(
                ModItems.ANVIL_HAMMER,
                Component.translatable("advancements.anvilcraft.electric_filed_rhythm.title"),
                Component.translatable("advancements.anvilcraft.electric_filed_rhythm.description"),
                AdvancementType.TASK
            )
            .enterPowerGrid("enter_power_grid")
            .save(provider, "electric_filed_rhythm");

        AdvancementLineHelper voltageLine = electLine.createBranch();
        AdvancementHolder highVoltageTower = voltageLine.next()
            .display(
                ModBlocks.TRANSMISSION_POLE,
                Component.translatable("advancements.anvilcraft.high_voltage_tower.title"),
                Component.translatable("advancements.anvilcraft.high_voltage_tower.description"),
                AdvancementType.GOAL
            )
            .highVoltageTower("high_voltage_tower")
            .save(provider, "high_voltage_tower");

        AdvancementHolder industrialGradeSmelting = mainLine.next()
            .display(
                ModBlocks.HEATER,
                Component.translatable("advancements.anvilcraft.industrial_grade_smelting.title"),
                Component.translatable("advancements.anvilcraft.industrial_grade_smelting.description"),
                AdvancementType.GOAL
            )
            .inWorldRecipeTypeAnc("super_heating", "super_heating")
            .save(provider, "industrial_grade_smelting");

        AdvancementHolder waterFlowsDownhill = mainLine.createBranch().next()
            .display(
                ModItems.PIPE,
                Component.translatable("advancements.anvilcraft.water_flows_downhill.title"),
                Component.translatable("advancements.anvilcraft.water_flows_downhill.description"),
                AdvancementType.TASK
            )
            .pipeConnectContainers("pipe_connect_containers")
            .save(provider, "water_flows_downhill");

        AdvancementHolder nobleMetal = mainLine.next()
            .display(
                ModItems.ROYAL_STEEL_INGOT,
                Component.translatable("advancements.anvilcraft.noble_metal.title"),
                Component.translatable("advancements.anvilcraft.noble_metal.description"),
                AdvancementType.TASK
            )
            .requireAny()
            .hasItemAny("has_", ModBlocks.ROYAL_STEEL_BLOCK, ModItems.ROYAL_STEEL_INGOT, ModItems.ROYAL_STEEL_NUGGET)
            .save(provider, "noble_metal");

        AdvancementHolder overseer = mainLine.createBranch().next()
            .display(
                ModBlocks.OVERSEER,
                Component.translatable("advancements.anvilcraft.overseer.title"),
                Component.translatable("advancements.anvilcraft.overseer.description"),
                AdvancementType.TASK
            )
            .recipeAnc("craft_overseer", "overseer")
            .save(provider, "overseer");

        AdvancementHolder smithingTable = mainLine.next()
            .parent(overseer)
            .display(
                ModBlocks.ROYAL_SMITHING_TABLE,
                Component.translatable("advancements.anvilcraft.smithing_table.title"),
                Component.translatable("advancements.anvilcraft.smithing_table.description"),
                AdvancementType.TASK
            )
            .recipeAnc("craft_smithing", "smithing/royal_smithing_table")
            .save(provider, "smithing_table");

        AdvancementHolder durableGoods = mainLine.createBranch().next()
            .display(
                ModItems.ROYAL_STEEL_PICKAXE,
                Component.translatable("advancements.anvilcraft.durable_goods.title"),
                Component.translatable("advancements.anvilcraft.durable_goods.description"),
                AdvancementType.TASK
            )
            .requireAny()
            .recipeAnc("royal_steel_pickaxe", "smithing/royal_steel_pickaxe")
            .recipeAnc("royal_steel_axe", "smithing/royal_steel_axe")
            .recipeAnc("royal_steel_shovel", "smithing/royal_steel_shovel")
            .recipeAnc("royal_steel_hoe", "smithing/royal_steel_hoe")
            .recipeAnc("royal_steel_sword", "smithing/royal_steel_sword")
            .save(provider, "durable_goods");

        AdvancementHolder royalBlacksmith = mainLine.next()
            .display(
                ModBlocks.ROYAL_ANVIL,
                Component.translatable("advancements.anvilcraft.royal_blacksmith.title"),
                Component.translatable("advancements.anvilcraft.royal_blacksmith.description"),
                AdvancementType.TASK
            )
            .recipeAnc("craft_royal_anvil", "smithing/royal_anvil")
            .recipeAnc("craft_royal_smithing_table", "smithing/royal_smithing_table")
            .recipeAnc("craft_royal_grindstone", "smithing/royal_grindstone")
            .playerPlace("place_royal_anvil", ModBlocks.ROYAL_ANVIL)
            .playerPlace("place_royal_smithing_table", ModBlocks.ROYAL_SMITHING_TABLE)
            .playerPlace("place_royal_grindstone", ModBlocks.ROYAL_GRINDSTONE)
            .requireAll()
            .save(provider, "royal_blacksmith");
        AdvancementHolder wither = mainLine.next()
            .display(
                ModBlocks.CORRUPTED_BEACON,
                Component.translatable("advancements.anvilcraft.wither.title"),
                Component.translatable("advancements.anvilcraft.wither.description"),
                AdvancementType.TASK
            )
            .convertBeacon("convert_beacon")
            .save(provider, "wither");
        AdvancementHolder ripVanWinkle = mainLine.next()
            .display(
                ModBlocks.CORRUPTED_BEACON,
                Component.translatable("advancements.anvilcraft.rip_van_winkle.title"),
                Component.translatable("advancements.anvilcraft.rip_van_winkle.description"),
                AdvancementType.GOAL
            )
            .inWorldRecipeTypeAnc("time_warp_recipe", "time_warp")
            .save(provider, "rip_van_winkle");

        AdvancementLineHelper frostLine = mainLine.createBranch();
        AdvancementHolder frostMetal = frostLine.next()
            .display(
                ModItems.FROST_METAL_INGOT,
                Component.translatable("advancements.anvilcraft.frost_metal.title"),
                Component.translatable("advancements.anvilcraft.frost_metal.description"),
                AdvancementType.TASK
            )
            .requireAny()
            .hasItemAny("has_", ModBlocks.FROST_METAL_BLOCK, ModItems.FROST_METAL_INGOT, ModItems.FROST_METAL_NUGGET)
            .save(provider, "frost_metal");
        AdvancementHolder taiShangWangQing = frostLine.next()
            .display(
                ModItems.FROST_METAL_SWORD,
                Component.translatable("advancements.anvilcraft.tai_shang_wang_qing.title"),
                Component.translatable("advancements.anvilcraft.tai_shang_wang_qing.description"),
                AdvancementType.CHALLENGE
            )
            .hurt(
                "hurt",
                49,
                ModItems.FROST_METAL_SWORD,
                ModItems.FROST_METAL_AXE,
                ModItems.FROST_METAL_PICKAXE,
                ModItems.FROST_METAL_SHOVEL,
                ModItems.FROST_METAL_HOE,
                ModItems.FROST_METAL_HEAVY_HALBERD
            )
            .save(provider, "tai_shang_wang_qing");

        AdvancementLineHelper emberLine = mainLine.createBranch();
        AdvancementHolder forAeons = emberLine.next()
            .display(
                ModItems.OIL_BUCKET,
                Component.translatable("advancements.anvilcraft.for_aeons.title"),
                Component.translatable("advancements.anvilcraft.for_aeons.description"),
                AdvancementType.TASK
            )
            .requireAny()
            .inWorldRecipeAnc("oil_from_raw_beef", "time_warp/oil_from_medium_meat")
            .inWorldRecipeAnc("oil_from_raw_chicken", "time_warp/oil_from_small_meat")
            .inWorldRecipeAnc("oil_from_raw_fish", "time_warp/oil_from_small_meat")
            .inWorldRecipeAnc("oil_from_raw_mutton", "time_warp/oil_from_medium_meat")
            .inWorldRecipeAnc("oil_from_raw_porkchop", "time_warp/oil_from_medium_meat")
            .inWorldRecipeAnc("oil_from_raw_rabbit", "time_warp/oil_from_medium_meat")
            .inWorldRecipeAnc("oil_from_piglin_head", "time_warp/oil_from_large_meat")
            .inWorldRecipeAnc("oil_from_rotten_flesh", "time_warp/oil_from_small_meat")
            .inWorldRecipeAnc("oil_from_spider_eye", "time_warp/oil_from_small_meat")
            .inWorldRecipeAnc("oil_from_zombie_head", "time_warp/oil_from_large_meat")
            .save(provider, "for_aeons");
        AdvancementHolder forgedOverEons = emberLine.next()
            .display(
                ModItems.EMBER_METAL_INGOT,
                Component.translatable("advancements.anvilcraft.forged_over_eons.title"),
                Component.translatable("advancements.anvilcraft.forged_over_eons.description"),
                AdvancementType.GOAL
            )
            .requireAny()
            .hasItems("has_ember_metal_block", ModBlocks.EMBER_METAL_BLOCK)
            .hasItems("has_ember_metal_ingot", ModItems.EMBER_METAL_INGOT)
            .hasItems("has_ember_metal_nugget", ModItems.EMBER_METAL_NUGGET)
            .save(provider, "forged_over_eons");

        AdvancementHolder iceAndFire = emberLine.createBranch().next()
            .display(
                ModBlocks.EMBER_ANVIL,
                Component.translatable("advancements.anvilcraft.ice_and_fire.title"),
                Component.translatable("advancements.anvilcraft.ice_and_fire.description"),
                AdvancementType.CHALLENGE
            )
            .requireAll()
            .recipeAnc("craft_ember_smithing_table", "smithing/ember_smithing_table")
            .recipeAnc("craft_ember_anvil", "smithing/ember_anvil")
            .recipeAnc("craft_ember_grindstone", "smithing/ember_grindstone")
            .recipeAnc("craft_frost_smithing_table", "smithing/frost_smithing_table")
            .recipeAnc("craft_frost_anvil", "smithing/frost_anvil")
            .recipeAnc("craft_frost_grindstone", "smithing/frost_grindstone")
            .playerPlace("place_ember_smithing_table", ModBlocks.EMBER_SMITHING_TABLE)
            .playerPlace("place_ember_anvil", ModBlocks.EMBER_ANVIL)
            .playerPlace("place_ember_grindstone", ModBlocks.EMBER_GRINDSTONE)
            .playerPlace("place_frost_smithing_table", ModBlocks.FROST_SMITHING_TABLE)
            .playerPlace("place_frost_anvil", ModBlocks.FROST_ANVIL)
            .playerPlace("place_frost_grindstone", ModBlocks.FROST_GRINDSTONE)
            .save(provider, "ice_and_fire");

        AdvancementHolder selfInFlaming = emberLine.next()
            .display(
                ModItems.EMBER_METAL_PICKAXE,
                Component.translatable("advancements.anvilcraft.self_in_flaming.title"),
                Component.translatable("advancements.anvilcraft.self_in_flaming.description"),
                AdvancementType.TASK
            )
            .fireReforge("fire_reforge")
            .save(provider, "self_in_flaming");

        AdvancementLineHelper gemLine = mainLine.createBranch();
        AdvancementHolder gemTransform = gemLine.next()
            .display(
                ModItems.RUBY,
                Component.translatable("advancements.anvilcraft.gem_transform.title"),
                Component.translatable("advancements.anvilcraft.gem_transform.description"),
                AdvancementType.TASK
            )
            .requireAny()
            .inWorldRecipeAnc("emerald_block", "time_warp/emerald_block")
            .inWorldRecipeAnc("ruby_block", "time_warp/ruby_block")
            .inWorldRecipeAnc("sapphire_block", "time_warp/sapphire_block")
            .inWorldRecipeAnc("topaz_block", "time_warp/topaz_block")
            .save(provider, "gem_transform");

        AdvancementHolder laser = gemLine.createBranch().next()
            .display(
                ModBlocks.RUBY_LASER,
                Component.translatable("advancements.anvilcraft.laser.title"),
                Component.translatable("advancements.anvilcraft.laser.description"),
                AdvancementType.TASK
            )
            .recipeAnc("craft_ruby_laser", "ruby_laser")
            .playerPlace("place_ruby_laser", ModBlocks.RUBY_LASER)
            .requireAll()
            .save(provider, "laser");

        AdvancementHolder heatUtilizing = gemLine.next()
            .display(
                ModBlocks.HEAT_COLLECTOR,
                Component.translatable("advancements.anvilcraft.heat_utilizing.title"),
                Component.translatable("advancements.anvilcraft.heat_utilizing.description"),
                AdvancementType.TASK
            )
            .recipeAnc("craft_heat_collector", "heat_collector")
            .playerPlace("place_heat_collector", ModBlocks.HEAT_COLLECTOR)
            .requireAll()
            .save(provider, "heat_utilizing");

        AdvancementLineHelper nuclearLine = gemLine.createBranch();
        AdvancementHolder isotopeDecayBattery = nuclearLine.next()
            .display(
                ModBlocks.URANIUM_BLOCK,
                Component.translatable("advancements.anvilcraft.isotope_decay_battery.title"),
                Component.translatable("advancements.anvilcraft.isotope_decay_battery.description"),
                AdvancementType.CHALLENGE
            )
            .heatCollectOn("nuclear_sources", BlockStatePredicate.builder().of(ModBlocks.URANIUM_BLOCK, ModBlocks.PLUTONIUM_BLOCK))
            .save(provider, "isotope_decay_battery");
        AdvancementHolder nuclearPower10a = nuclearLine.next()
            .display(
                ModBlocks.HEAT_COLLECTOR,
                Component.translatable("advancements.anvilcraft.nuclear_power_10a.title"),
                Component.translatable("advancements.anvilcraft.nuclear_power_10a.description"),
                AdvancementType.CHALLENGE
            )
            .heatCollectOn("collect_overheated", BlockStatePredicate.builder().of(blockLookup, ModBlockTags.OVERHEATED_BLOCKS))
            .save(provider, "nuclear_power_10a");

        AdvancementHolder superHeat = gemLine.next()
            .display(
                ModBlocks.HEAT_COLLECTOR,
                Component.translatable("advancements.anvilcraft.super_heat.title"),
                Component.translatable("advancements.anvilcraft.super_heat.description"),
                AdvancementType.GOAL
            )
            .heatCollectorOutput("super_heat", MinMaxBounds.Ints.atLeast(HeatCollectorBlockEntity.SUPER_HEAT_OUTPUT_POWER))
            .save(provider, "super_heat");

        AdvancementLineHelper oreLine = mainLine.createBranch();
        AdvancementHolder orePoint = oreLine.next()
            .display(
                ModBlocks.MINERAL_FOUNTAIN,
                Component.translatable("advancements.anvilcraft.ore_point.title"),
                Component.translatable("advancements.anvilcraft.ore_point.description"),
                AdvancementType.TASK
            )
            .mineralFountainCreate("mineral_fountain_create")
            .save(provider, "ore_point");
        AdvancementHolder miningVoid = oreLine.next()
            .display(
                ModItems.VOID_MATTER,
                Component.translatable("advancements.anvilcraft.mining_void.title"),
                Component.translatable("advancements.anvilcraft.mining_void.description"),
                AdvancementType.TASK
            )
            .hasItems("has_void_matter", ModItems.VOID_MATTER)
            .save(provider, "mining_void");

        AdvancementHolder voidGenerateEnergy = oreLine.createBranch().next()
            .display(
                ModBlocks.VOID_ENERGY_COLLECTOR,
                Component.translatable("advancements.anvilcraft.void_generate_energy.title"),
                Component.translatable("advancements.anvilcraft.void_generate_energy.description"),
                AdvancementType.TASK
            )
            .voidEnergyCollectorWorking("void_energy_collector_working")
            .save(provider, "void_generate_energy");

        AdvancementLineHelper mengerSpongeLine = oreLine.createBranch();
        AdvancementHolder saikouScrubber = mengerSpongeLine.next()
            .display(
                ModBlocks.MENGER_SPONGE,
                Component.translatable("advancements.anvilcraft.saikou_scrubber.title"),
                Component.translatable("advancements.anvilcraft.saikou_scrubber.description"),
                AdvancementType.TASK
            )
            .inWorldRecipeAnc("multiblock_menger_sponge", "multiblock/menger_sponge")
            .inWorldRecipeAnc("multiblock_menger_sponge_2", "multiblock/menger_sponge_2")
            .requireAny()
            .save(provider, "saikou_scrubber");
        mengerSpongeLine.createBranch().next()
            .display(ModBlocks.MENGER_SPONGE,
                Component.translatable("advancements.anvilcraft.understand_fractals.title"),
                Component.translatable("advancements.anvilcraft.understand_fractals.description"), AdvancementType.TASK, true)
            .inWorldRecipeAnc("menger_sponge_2", "multiblock/menger_sponge_2")
            .save(provider, "understand_fractals");
        AdvancementHolder infinityCapacity = mengerSpongeLine.next()
            .display(
                ModBlocks.LARGE_FLUID_TANK,
                Component.translatable("advancements.anvilcraft.infinity_capacity.title"),
                Component.translatable("advancements.anvilcraft.infinity_capacity.description"),
                AdvancementType.CHALLENGE
            )
            .multiBlockForm("multi_block_form")
            .save(provider, "infinity_capacity");

        AdvancementLineHelper neutronLine = oreLine.createBranch();
        AdvancementHolder shulkerBoxWithinShulkerBox = neutronLine.next()
            .display(
                ModBlocks.SPACE_OVERCOMPRESSOR,
                Component.translatable("advancements.anvilcraft.shulker_box_within_shulker_box.title"),
                Component.translatable("advancements.anvilcraft.shulker_box_within_shulker_box.description"),
                AdvancementType.TASK
            )
            .hasItems("has_space_overcompressor", ModBlocks.SPACE_OVERCOMPRESSOR)
            .save(provider, "shulker_box_within_shulker_box");
        AdvancementHolder spoonOfNeutronStar = neutronLine.next()
            .display(
                ModItems.NEUTRONIUM_INGOT,
                Component.translatable("advancements.anvilcraft.spoon_of_neutron_star.title"),
                Component.translatable("advancements.anvilcraft.spoon_of_neutron_star.description"),
                AdvancementType.GOAL
            )
            .hasItems("has_neutronium_ingot", ModItems.NEUTRONIUM_INGOT)
            .save(provider, "spoon_of_neutron_star");

        AdvancementHolder giantAge = mainLine.next()
            .display(
                ModBlocks.GIANT_ANVIL,
                Component.translatable("advancements.anvilcraft.giant_age.title"),
                Component.translatable("advancements.anvilcraft.giant_age.description"),
                AdvancementType.TASK
            )
            .hasItems("has_giant_anvil", ModBlocks.GIANT_ANVIL)
            .save(provider, "giant_age");

        AdvancementLineHelper storageLine = mainLine.createBranch();
        AdvancementHolder largeCrate = storageLine.next()
            .display(
                ModBlocks.LARGE_CRATE,
                Component.translatable("advancements.anvilcraft.large_crate.title"),
                Component.translatable("advancements.anvilcraft.large_crate.description"),
                AdvancementType.TASK
            )
            .inWorldRecipeAnc("multiblock_large_crate", "multiblock/large_crate")
            .inWorldRecipeAnc("multiblock_conversion_large_crate", "multiblock_conversion/large_crate")
            .requireAny()
            .save(provider, "large_crate");
        AdvancementHolder shulkerContainer = storageLine.next()
            .display(
                ModBlocks.SHULKER_CONTAINER,
                Component.translatable("advancements.anvilcraft.shulker_container.title"),
                Component.translatable("advancements.anvilcraft.shulker_container.description"),
                AdvancementType.GOAL
            )
            .shulkerContainerUpgrade("shulker_container_upgrade")
            .save(provider, "shulker_container");
        AdvancementHolder hyperdimensionStation = storageLine.next()
            .display(
                ModBlocks.HYPERDIMENSION_STORAGE_STATION,
                Component.translatable("advancements.anvilcraft.hyperdimension_station.title"),
                Component.translatable("advancements.anvilcraft.hyperdimension_station.description"),
                AdvancementType.CHALLENGE
            )
            .hyperdimensionStationUpgrade("hyperdimension_station_upgrade")
            .save(provider, "hyperdimension_station");

        AdvancementLineHelper cauldronLine = mainLine.createBranch();
        AdvancementHolder superpower = cauldronLine.next()
            .display(
                ModBlocks.LARGE_CAULDRON,
                Component.translatable("advancements.anvilcraft.superpower.title"),
                Component.translatable("advancements.anvilcraft.superpower.description"),
                AdvancementType.TASK
            )
            .inWorldRecipeAnc("multiblock_large_cauldron", "multiblock/large_cauldron")
            .inWorldRecipeAnc("multiblock_conversion_large_cauldron", "multiblock_conversion/large_cauldron")
            .requireAny()
            .save(provider, "superpower");
        AdvancementHolder cocktail = cauldronLine.next()
            .display(
                Items.POTION,
                Component.translatable("advancements.anvilcraft.cocktail.title"),
                Component.translatable("advancements.anvilcraft.cocktail.description"),
                AdvancementType.GOAL,
                true
            )
            .largeCauldronCocktail("large_cauldron_cocktail")
            .save(provider, "cocktail");

        AdvancementHolder anvilAccelerator = mainLine.createBranch().next()
            .display(
                ModBlocks.ACCELERATION_RING,
                Component.translatable("advancements.anvilcraft.anvil_accelerator.title"),
                Component.translatable("advancements.anvilcraft.anvil_accelerator.description"),
                AdvancementType.TASK
            )
            .inWorldRecipeAnc("multiblock_acceleration_ring", "multiblock/acceleration_ring")
            .inWorldRecipeAnc("multiblock_conversion_acceleration_ring", "multiblock_conversion/acceleration_ring")
            .inWorldRecipeAnc("multiblock_deflection_ring", "multiblock/deflection_ring")
            .inWorldRecipeAnc("multiblock_conversion_deflection_ring", "multiblock_conversion/deflection_ring")
            .requirements(new AdvancementRequirements(List.of(
                List.of("multiblock_acceleration_ring", "multiblock_conversion_acceleration_ring"),
                List.of("multiblock_deflection_ring", "multiblock_conversion_deflection_ring")
            )))
            .save(provider, "anvil_accelerator");

        AdvancementLineHelper sideLine1 = mainLine.createBranch();
        AdvancementHolder newMatter = sideLine1.next()
            .display(
                ModItems.MULTIPHASE_MATTER,
                Component.translatable("advancements.anvilcraft.new_matter.title"),
                Component.translatable("advancements.anvilcraft.new_matter.description"),
                AdvancementType.GOAL
            )
            .requireAny()
            .recipeAnc("uranium", "anvil_collision/anvil_tier_1_and_redstone_block_32")
            .recipeAnc("multiphase_matter", "anvil_collision/ember_anvil_and_frost_metal_block_32")
            .recipeAnc("negative_matter", "anvil_collision/anvil_tier_1_and_levitation_powder_block_32")
            .save(provider, "new_matter");

        AdvancementLineHelper spacesuitLine = sideLine1.createBranch();
        AdvancementHolder fullSpacesuit = spacesuitLine.next()
            .display(
                ModItems.WEATHERPROOF_SPACESUIT_CHESTPLATE,
                Component.translatable("advancements.anvilcraft.full_spacesuit.title"),
                Component.translatable("advancements.anvilcraft.full_spacesuit.description"),
                AdvancementType.CHALLENGE
            )
            .fullSpacesuit("full_spacesuit")
            .save(provider, "full_spacesuit");
        AdvancementHolder voidWalker = spacesuitLine.next()
            .display(
                ModItems.WEATHERPROOF_SPACESUIT_BOOTS,
                Component.translatable("advancements.anvilcraft.void_walker.title"),
                Component.translatable("advancements.anvilcraft.void_walker.description"),
                AdvancementType.CHALLENGE
            )
            .voidWalker("void_walker")
            .save(provider, "void_walker");

        AdvancementHolder anvilon = sideLine1.next()
            .display(
                ModBlocks.CONFINED_SPACE_ANVILON,
                Component.translatable("advancements.anvilcraft.anvilon.title"),
                Component.translatable("advancements.anvilcraft.anvilon.description"),
                AdvancementType.CHALLENGE
            )
            .requireAny()
            .recipeAnc("mass_16", "anvil_collision/anvil_tier_0_and_giant_anvil_32")
            .recipeAnc("energy_8", "anvil_collision/anvil_tier_0_and_giant_anvil_128")
            .recipeAnc("time_8", "anvil_collision/anvil_tier_0_and_corrupted_beacon_32")
            .recipeAnc("energy_4_beacon", "anvil_collision/anvil_tier_0_and_corrupted_beacon_128")
            .recipeAnc("space_8", "anvil_collision/anvil_tier_0_and_space_overcompressor_32")
            .recipeAnc("energy_4_space", "anvil_collision/anvil_tier_0_and_space_overcompressor_128")
            .save(provider, "anvilon");

        AdvancementHolder overheated = mainLine.next()
            .display(
                ModBlocks.OVERHEATED_EMBER_METAL_BLOCK,
                Component.translatable("advancements.anvilcraft.overheated.title"),
                Component.translatable("advancements.anvilcraft.overheated.description"),
                AdvancementType.GOAL
            )
            .requireAny()
            .recipeAnc("uranium_heat", "anvil_collision/anvil_tier_2_and_uranium_block_256")
            .recipeAnc("plutonium_heat", "anvil_collision/anvil_tier_2_and_plutonium_block_256")
            .save(provider, "overheated");
        AdvancementHolder transcendence = mainLine.next()
            .display(
                ModBlocks.TRANSCENDIUM_BLOCK,
                Component.translatable("advancements.anvilcraft.transcendence.title"),
                Component.translatable("advancements.anvilcraft.transcendence.description"),
                AdvancementType.GOAL
            )
            .requireAny()
            .hasItemAny("has_", ModBlocks.TRANSCENDIUM_BLOCK, ModItems.TRANSCENDIUM_INGOT, ModItems.TRANSCENDIUM_NUGGET)
            .save(provider, "transcendence");

        AdvancementHolder electricAllergy = mainLine.createBranch().next()
            .display(
                ModBlocks.TRANSCENDENCE_ANVIL,
                Component.translatable("advancements.anvilcraft.electric_allergy.title"),
                Component.translatable("advancements.anvilcraft.electric_allergy.description"),
                AdvancementType.CHALLENGE,
                true
            )
            .requireAny()
            .electricAllergy("electric_allergy")
            .save(provider, "electric_allergy");

        AdvancementHolder theEnd = mainLine.next()
            .display(
                ModBlocks.TRANSCENDENCE_ANVIL,
                Component.translatable("advancements.anvilcraft.the_end.title"),
                Component.translatable("advancements.anvilcraft.the_end.description"),
                AdvancementType.CHALLENGE
            )
            .hasItems("has_transcendence_anvil", ModBlocks.TRANSCENDENCE_ANVIL)
            .save(provider, "the_end");
        AdvancementHolder theStart = mainLine.next()
            .display(
                ModBlocks.CELESTIAL_FORGING_ANVIL,
                Component.translatable("advancements.anvilcraft.the_start.title"),
                Component.translatable("advancements.anvilcraft.the_start.description"),
                AdvancementType.CHALLENGE
            )
            .inWorldRecipeAnc("multiblock_celestial_forging_anvil", "multiblock/celestial_forging_anvil")
            .save(provider, "the_start");

        AdvancementHolder hitchhikerGuide = mainLine.createBranch().next()
            .display(
                ModItems.DYSON_SPHERE_COMPONENT,
                Component.translatable("advancements.anvilcraft.hitchhiker_guide.title"),
                Component.translatable("advancements.anvilcraft.hitchhiker_guide.description"),
                AdvancementType.CHALLENGE
            )
            .celestialVisit("visited_1", 1)
            .celestialVisit("visited_2", 2)
            .celestialVisit("visited_3", 3)
            .celestialVisit("visited_4", 4)
            .celestialVisit("visited_5", 5)
            .celestialVisit("visited_6", 6)
            .celestialVisit("visited_7", 7)
            .celestialVisit("visited_8", 8)
            .celestialVisit("visited_9", 9)
            .celestialVisit("visited_10", 10)
            .celestialVisit("visited_11", 11)
            .requireAll()
            .save(provider, "hitchhiker_guide");

        AdvancementLineHelper deliveryLine = mainLine.createBranch();
        AdvancementHolder wormholeDelivery = deliveryLine.next()
            .display(
                ModBlocks.CELESTIAL_FORGING_ANVIL_LOGISTICS_INTERFACE.asItem(),
                Component.translatable("advancements.anvilcraft.wormhole_delivery.title"),
                Component.translatable("advancements.anvilcraft.wormhole_delivery.description"),
                AdvancementType.GOAL
            )
            .wormholeDelivery("wormhole_delivery")
            .save(provider, "wormhole_delivery");

        AdvancementLineHelper dysonLine = mainLine.createBranch();
        AdvancementHolder dysonSphere = dysonLine.next()
            .display(
                ModItems.DYSON_SPHERE_COMPONENT,
                Component.translatable("advancements.anvilcraft.dyson_sphere.title"),
                Component.translatable("advancements.anvilcraft.dyson_sphere.description"),
                AdvancementType.CHALLENGE
            )
            .dysonSphere("dyson_sphere")
            .save(provider, "dyson_sphere");
        AdvancementHolder inexhaustible = dysonLine.next()
            .display(
                ModItems.STELLAR_EVOLUTION_ACCELERATOR_COMPONENT,
                Component.translatable("advancements.anvilcraft.inexhaustible.title"),
                Component.translatable("advancements.anvilcraft.inexhaustible.description"),
                AdvancementType.CHALLENGE
            )
            .inexhaustible("inexhaustible")
            .infinitePower("infinite_power")
            .requireAll()
            .save(provider, "inexhaustible");

        mainLine.createBranch().next()
            .display(
                ModItems.EARTH_CORE_SHARD,
                Component.translatable("advancements.anvilcraft.efficiency.title"),
                Component.translatable("advancements.anvilcraft.efficiency.description"),
                AdvancementType.CHALLENGE,
                true
            )
            .planetDetonation("efficiency")
            .save(provider, "efficiency");
        mainLine.createBranch().next()
            .display(
                Items.PLAYER_HEAD,
                Component.translatable("advancements.anvilcraft.cannon_fodder.title"),
                Component.translatable("advancements.anvilcraft.cannon_fodder.description"),
                AdvancementType.CHALLENGE,
                true
            )
            .planetaryCollapseDeath("cannon_fodder")
            .save(provider, "cannon_fodder");
        AdvancementLineHelper blackHoleLine = mainLine.createBranch();
        blackHoleLine.next()
            .display(
                ModBlocks.BLACK_HOLE,
                Component.translatable("advancements.anvilcraft.black_hole.title"),
                Component.translatable("advancements.anvilcraft.black_hole.description"),
                AdvancementType.CHALLENGE
            )
            .celestialEvolution("black_hole", StellarTerminal.Kind.BLACK_HOLE)
            .save(provider, "black_hole");
        blackHoleLine.next()
            .display(
                ModItems.PENROSE_SPHERE_COMPONENT,
                Component.translatable("advancements.anvilcraft.gamma_laser.title"),
                Component.translatable("advancements.anvilcraft.gamma_laser.description"),
                AdvancementType.TASK
            )
            .gammaLaser("gamma_laser")
            .save(provider, "gamma_laser");
        mainLine.createBranch().next()
            .display(
                ModItems.MAGNETAR_COIL_COMPONENT,
                Component.translatable("advancements.anvilcraft.neutron_star.title"),
                Component.translatable("advancements.anvilcraft.neutron_star.description"),
                AdvancementType.CHALLENGE
            )
            .celestialEvolution("neutron_star", StellarTerminal.Kind.NEUTRON_STAR)
            .save(provider, "neutron_star");
        mainLine.createBranch().next()
            .display(
                ModBlocks.CELESTIAL_FORGING_ANVIL,
                Component.translatable("advancements.anvilcraft.come_at_night.title"),
                Component.translatable("advancements.anvilcraft.come_at_night.description"),
                AdvancementType.TASK,
                true
            )
            .starContactDeath("come_at_night")
            .save(provider, "come_at_night");
        mainLine.next()
            .display(
                ModItems.STELLAR_EVOLUTION_ACCELERATOR_COMPONENT,
                Component.translatable("advancements.anvilcraft.no_remnant.title"),
                Component.translatable("advancements.anvilcraft.no_remnant.description"),
                AdvancementType.CHALLENGE,
                true
            )
            .celestialEvolution("no_remnant", MinMaxBounds.Ints.exactly(64))
            .save(provider, "no_remnant");
        mainLine.next()
            .display(
                ModItems.CIVILIZATION_CATALYST,
                Component.translatable("advancements.anvilcraft.new_cycle.title"),
                Component.translatable("advancements.anvilcraft.new_cycle.description"),
                AdvancementType.CHALLENGE,
                true
            )
            .addCriterion("new_cycle", CriteriaTriggers.IMPOSSIBLE.createCriterion(new ImpossibleTrigger.TriggerInstance()))
            .rewards(AdvancementRewards.Builder.experience(1395))
            .save(provider, "new_cycle");
    }
}
