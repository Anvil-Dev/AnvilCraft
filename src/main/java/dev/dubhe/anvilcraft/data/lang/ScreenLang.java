package dev.dubhe.anvilcraft.data.lang;

import dev.anvilcraft.lib.v2.registrum.providers.RegistrumLangProvider;

public class ScreenLang {
    /**
     * 初始化界面文本生成器。
     *
     * @param provider 语言提供器
     */
    @SuppressWarnings("checkstyle:LineLength")
    public static void init(RegistrumLangProvider provider) {
        provider.add("screen.anvilcraft.spacetime_supercomputer.available_commands", "Available Commands");
        provider.add("screen.anvilcraft.spacetime_supercomputer.history_commands", "History Commands");
        provider.add("tooltip.anvilcraft.storage.types", "Types:");
        provider.add("tooltip.anvilcraft.storage.types.value", "  %s / %s");
        provider.add("tooltip.anvilcraft.storage.types.value.infinite", "  %s / ∞");
        provider.add("screen.anvilcraft.creative_laser.lens.none", "No Lens"); // 无透镜
        provider.add("screen.anvilcraft.creative_laser.lens.royal", "Royal Lens"); // 皇家透镜
        provider.add("screen.anvilcraft.creative_laser.lens.frost", "Frost Lens"); // 浮霜透镜
        provider.add("screen.anvilcraft.creative_laser.lens.ember", "Ember Lens"); // 余烬透镜
        provider.add("screen.anvilcraft.creative_laser.type.normal", "Normal Laser"); // 普通激光
        provider.add("screen.anvilcraft.creative_laser.type.gamma", "Gamma Laser"); // 伽马激光
        provider.add("screen.anvilcraft.auto_enchanting_table.title", "Auto Enchant");
        provider.add("screen.anvilcraft.auto_enchanting_table.search", "Search enchantments");
        provider.add("screen.anvilcraft.auto_enchanting_table.warning.bookshelf", "Not enough bookshelves");
        provider.add("screen.anvilcraft.auto_enchanting_table.warning.fluid_capacity", "Exceeds fluid capacity");
        provider.add("screen.anvilcraft.auto_enchanting_table.warning.liquid_incompatible", "Incompatible with the item");
        provider.add("screen.anvilcraft.auto_enchanting_table.warning.item_incompatible", "Item cannot hold the selected enchantments");
        provider.add("screen.anvilcraft.auto_enchanting_table.primer", "Put primers, like Emerald Amulet or specific anvils");
        provider.add("screen.anvilcraft.auto_enchanting_table.enchant_power_bonus", "Enchant Power Bonus: %s");
        provider.add("screen.anvilcraft.auto_enchanting_table.liquid_enchantment.0", "Scroll on the Enchanted Book");
        provider.add("screen.anvilcraft.auto_enchanting_table.liquid_enchantment.1", "above can tweak the levels");
        provider.add("book.anvilcraft.material_list.title",
            "Material List");
        provider.add("screen.anvilcraft.pockets.empty", "Empty Pocket");
        provider.add("screen.anvilcraft.equipment.charged_jump.on", "Enable Charged Jump");
        provider.add("screen.anvilcraft.equipment.charged_jump.off", "Disable Charged Jump");

        provider.add("screen.anvilcraft.storage.flip", "Flip Layout");
        provider.add("tooltip.anvilcraft.fluid_tank.capacity", "Capacity:");
        provider.add("tooltip.anvilcraft.fluid_tank.capacity.value", "  %s / %s");
        provider.add("tooltip.anvilcraft.fluid_tank.capacity.value.infinity", "  %s / ∞");
        provider.add("tooltip.anvilcraft.fluid_tank.fluid", "Fluid:");
        provider.add("tooltip.anvilcraft.fluid_tank.more", "and %s more...");
        provider.add("tooltip.anvilcraft.large_cauldron.burning", " (burning)");
        provider.add("tooltip.anvilcraft.large_cauldron.fluids", "Fluids");
        provider.add("tooltip.anvilcraft.large_cauldron.inputs", "Inputs");
        provider.add("tooltip.anvilcraft.large_cauldron.outputs", "Outputs");
        provider.add("tooltip.anvilcraft.large_cauldron.will_process", "%1$s → %2$s");
        provider.add("tooltip.anvilcraft.large_fluid_tank.total", "Total: %s / %s (%s)");
        provider.add("tooltip.anvilcraft.large_fluid_tank.total_infinite", "Infinite capacity · Stored: %s");
        provider.add("tooltip.anvilcraft.large_fluid_tank.infinite_count", " · %s infinite");
        provider.add("tooltip.anvilcraft.large_fluid_tank.share", "(%s)");
        provider.add("screen.anvilcraft.storage_port.clear_mark", "Clear Mark");
        provider.add("tooltip.anvilcraft.storage_port.item", "Item:");
        provider.add("tooltip.anvilcraft.storage_port.cache", "Buffer");
        provider.add("tooltip.anvilcraft.storage_port.storage", "Storage");
        provider.add("tooltip.anvilcraft.storage_port.unmarked", "No item marked");
        provider.add("screen.anvilcraft.redstone_dice.uniform", "Uniform Mode");
        provider.add("screen.anvilcraft.redstone_dice.realistic", "Realistic Mode");
        provider.add("screen.anvilcraft.trading_station.not_owner", "You are not the owner of this Trading Station!");
        provider.add("screen.anvilcraft.trading_station.provide", "Mark as providing items");
        provider.add("screen.anvilcraft.trading_station.request", "Mark as requesting items");
        provider.add("screen.anvilcraft.trading_station.player_allow", "Allow trading with player");
        provider.add("screen.anvilcraft.trading_station.player_not_allow", "Disallow trading with player");
        provider.add("screen.anvilcraft.trading_station.villager_allow", "Allow trading with villager");
        provider.add("screen.anvilcraft.trading_station.villager_not_allow", "Disallow trading with villager");
        provider.add("screen.anvilcraft.trading_station.input_allow", "Allow automatically inputting");
        provider.add("screen.anvilcraft.trading_station.input_not_allow", "Disallow automatically inputting");
        provider.add("screen.anvilcraft.trading_station.output_allow", "Allow automatically outputting");
        provider.add("screen.anvilcraft.trading_station.output_not_allow", "Disallow automatically outputting");
        provider.add("screen.anvilcraft.exp_collector.tooltip", "Exp: %s/%smB");
        provider.add("screen.anvilcraft.control_valve.redstone_locked", "Locked by Redstone");
        provider.add("screen.anvilcraft.button.direction", "Output Direction: %s");
        provider.add("screen.anvilcraft.button.direction.down", "Down");
        provider.add("screen.anvilcraft.button.direction.east", "East");
        provider.add("screen.anvilcraft.button.direction.north", "North");
        provider.add("screen.anvilcraft.button.direction.south", "South");
        provider.add("screen.anvilcraft.button.direction.up", "Up");
        provider.add("screen.anvilcraft.button.direction.west", "West");
        provider.add("screen.anvilcraft.hammer.active_emit", "Active Emit");
        provider.add("screen.anvilcraft.hammer.active_output", "Active Output");
        provider.add("screen.anvilcraft.hammer.axis.x", "X Axis");
        provider.add("screen.anvilcraft.hammer.axis.y", "Y Axis");
        provider.add("screen.anvilcraft.hammer.axis.z", "Z Axis");
        provider.add("screen.anvilcraft.hammer.axis_facing", "%1$s · %2$s");
        provider.add("screen.anvilcraft.hammer.bottom", "Bottom %s");
        provider.add("screen.anvilcraft.hammer.down", "Down (%s)");
        provider.add("screen.anvilcraft.hammer.face.down", "Bottom Face · %s");
        provider.add("screen.anvilcraft.hammer.face.east", "East Face · %s");
        provider.add("screen.anvilcraft.hammer.face.north", "North Face · %s");
        provider.add("screen.anvilcraft.hammer.face.south", "South Face · %s");
        provider.add("screen.anvilcraft.hammer.face.up", "Top Face · %s");
        provider.add("screen.anvilcraft.hammer.face.west", "West Face · %s");
        provider.add("screen.anvilcraft.hammer.inverted", "Upside-Down %s");
        provider.add("screen.anvilcraft.hammer.off", "Off");
        provider.add("screen.anvilcraft.hammer.on", "On");
        provider.add("screen.anvilcraft.hammer.option", "Option %s");
        provider.add("screen.anvilcraft.hammer.passive", "Passive");
        provider.add("screen.anvilcraft.hammer.top", "Top %s");
        provider.add("screen.anvilcraft.hammer.up", "Up (%s)");
        provider.add("screen.anvilcraft.hammer.upright", "Upright %s");
        provider.add("screen.anvilcraft.hammer.variant.attachment", "mounting face");
        provider.add("screen.anvilcraft.hammer.variant.axis", "axis");
        provider.add("screen.anvilcraft.hammer.variant.half", "block half");
        provider.add("screen.anvilcraft.hammer.variant.inversion", "upright or inverted placement");
        provider.add("screen.anvilcraft.hammer.variant.rotation", "rotation");
        provider.add("screen.anvilcraft.button.off", "off");
        provider.add("screen.anvilcraft.button.on", "on");
        provider.add("screen.anvilcraft.button.filter_mode", "Filter Mode: %s");
        provider.add("screen.anvilcraft.button.filter_mode_any", "Any");
        provider.add("screen.anvilcraft.button.filter_mode_all", "All");
        provider.add("screen.anvilcraft.button.record", "Retention item filtering: %s");
        provider.add("screen.anvilcraft.batch_crafter.switch_recipe", "Switch crafting recipe");

        provider.add("screen.anvilcraft.button.compare_mode_hysteresis", "Mode: Hysteresis");
        provider.add("screen.anvilcraft.button.compare_mode_window", "Mode: Window");
        provider.add("screen.anvilcraft.button.redstone_control", "Redstone control on\nUse alternate signal to determine thresholds");
        provider.add("screen.anvilcraft.button.redstone_control_off", "Redstone control off");
        provider.add("screen.anvilcraft.button.reverse_off", "Output normal");
        provider.add("screen.anvilcraft.button.reverse", "Output reverse");
        provider.add("screen.anvilcraft.button.inverse", "Inverse proportional output");

        provider.add("screen.anvilcraft.button.pulse_generator.start_mode.rising", "Mode: Rising Mode");
        provider.add("screen.anvilcraft.button.pulse_generator.start_mode.falling", "Mode: Falling Mode");
        provider.add("screen.anvilcraft.button.pulse_generator.start_mode.loop", "Mode: Loop Mode");
        provider.add("screen.anvilcraft.button.pulse_generator.reverse.off", "Reverse Mode: Off");
        provider.add("screen.anvilcraft.button.pulse_generator.reverse.on", "Reverse Mode: On");
        provider.add("tooltip.anvilcraft.pulse_generator.title", "Pulse Generator Settings:");
        provider.add("tooltip.anvilcraft.pulse_generator.delay", "Delay: %s");
        provider.add("tooltip.anvilcraft.pulse_generator.output_duration", "Output Duration: %s");
        provider.add("tooltip.anvilcraft.pulse_generator.remaining_time", "Remaining Time: %s");

        provider.add("screen.anvilcraft.filter.scroll_to_change", "Scroll mouse to change count");
        provider.add("screen.anvilcraft.filter.shift_to_scroll_faster", "Hold Shift to scroll faster");
        provider.add("screen.anvilcraft.slot.disable.tooltip", "Use item clicks to set filter");
        provider.add("screen.anvilcraft.royal_grindstone.will_remove", "Will remove:");
        provider.add("screen.anvilcraft.royal_grindstone.curse_count", "Curses: %1$s / %2$s");
        provider.add("screen.anvilcraft.royal_grindstone.repair_cost", "Repair cost: %1$s / %2$s");
        provider.add("screen.anvilcraft.royal_grindstone.gold_cost", "Gold cost: %1$s");
        provider.add("screen.anvilcraft.royal_grindstone.title", "Remove curse and repair cost");
        provider.add("screen.anvilcraft.ember_grindstone.title", "Extract enchantment");
        provider.add("screen.anvilcraft.ember_grindstone.cost", "Exp. Cost: %d");
        provider.add("screen.anvilcraft.frost_grindstone.title", "Disenchant");
        provider.add("screen.anvilcraft.ember_grindstone.earn", "Exp. Earn: %d");
        provider.add("screen.anvilcraft.transcendence_grindstone.title", "Transcendence Grindstone");
        provider.add("screen.anvilcraft.transcendence_grindstone.penalty", "Penalty: %1$s / %2$s");
        provider.add(
            "screen.anvilcraft.transcendence_grindstone.modifier_slot.tooltip",
            "Accepts gold ingots or blocks, books, weapons or tools, and fluid containers. "
                    + "Leave empty to disenchant"
        );

        provider.add("screen.anvilcraft.royal_steel_upgrade_smithing_template", "Royal Steel Upgrade");
        provider.add("screen.anvilcraft.smithing_template.royal_steel_upgrade_smithing_template.additions_slot_description", "Put the Royal Steel Ingot or Royal Steel Block");
        provider.add("screen.anvilcraft.smithing_template.royal_steel_upgrade_smithing_template.applies_to", "Anvil, Smithing Table, Grindstone, Anvil Hammer, Amethyst Tools, Golden Tools, Iron Tools, Diamond Tools");
        provider.add("screen.anvilcraft.smithing_template.royal_steel_upgrade_smithing_template.base_slot_description", "Put upgradable item");
        provider.add("screen.anvilcraft.smithing_template.royal_steel_upgrade_smithing_template.upgrade_ingredients", "Royal Steel Ingot or Royal Steel Block");

        provider.add("screen.anvilcraft.item_collector.title", "Item Collector");
        provider.add("screen.anvilcraft.item_collector.range", "Range");
        provider.add("screen.anvilcraft.item_collector.cooldown", "Cooldown");
        provider.add("screen.anvilcraft.item_collector.input_power", "Input Power");

        provider.add("tooltip.anvilcraft.grid_information.title", "Power Grid Stats:");
        provider.add("tooltip.anvilcraft.grid_information.producer_stats", "Power Producer Stats:");
        provider.add("tooltip.anvilcraft.grid_information.consumer_stats", "Power Consumer Stats:");
        provider.add("tooltip.anvilcraft.grid_information.output_power", "  Power Generation: %d");
        provider.add("tooltip.anvilcraft.grid_information.input_power", "  Power Consumption: %d");
        provider.add("tooltip.anvilcraft.grid_information.total_consumed", "  Total Consumption: %d");
        provider.add("tooltip.anvilcraft.grid_information.total_generated", "  Total Generation: %d");
        provider.add("tooltip.anvilcraft.grid_information.utilization", "  Power Utilization: %s");
        provider.add("tooltip.anvilcraft.grid_information.overloaded1", "It appears that this grid is overloaded.");
        provider.add("tooltip.anvilcraft.grid_information.overloaded2", "Add more sources or remove the components");
        provider.add("tooltip.anvilcraft.grid_information.overloaded3", "with a high stress impact.");

        provider.add("tooltip.anvilcraft.redstone.title", "Redstone Stats:");
        provider.add("tooltip.anvilcraft.redstone.power", "  Power: %d");
        provider.add("tooltip.anvilcraft.redstone.output_to_redstone", "  Can Output to Redstone: %d");
        provider.add("tooltip.anvilcraft.redstone.output_power", "  Output Power: %d");
        provider.add("tooltip.anvilcraft.redstone.output_mode", "  Output Mode: %s");
        provider.add("tooltip.anvilcraft.redstone.output_mode.compare", "Compare");
        provider.add("tooltip.anvilcraft.redstone.output_mode.subtract", "Subtract");

        provider.add("tooltip.anvilcraft.heat.title", "Heat Stats:");
        provider.add("tooltip.anvilcraft.heat.tier", "Tier: %s");
        provider.add("tooltip.anvilcraft.heat.tier.normal", "Normal");
        provider.add("tooltip.anvilcraft.heat.tier.heated", "Heated");
        provider.add("tooltip.anvilcraft.heat.tier.redhot", "RedHot");
        provider.add("tooltip.anvilcraft.heat.tier.glowing", "Glowing");
        provider.add("tooltip.anvilcraft.heat.tier.incandescent", "Incandescent");
        provider.add("tooltip.anvilcraft.heat.tier.overheated", "Overheated");
        provider.add("tooltip.anvilcraft.heat.duration", "Duration: %s");

        provider.add("tooltip.anvilcraft.propel_piston.state", "Propel Piston State: ");
        provider.add("tooltip.anvilcraft.propel_piston.remaining_energy", "  Remaining Energy: %s");
        provider.add("tooltip.anvilcraft.propel_piston.remaining_push", "  Remaining Push: %s block-time");

        provider.add("block.anvilcraft.heat_collector.placement_too_close_to_another", "Too close to another heat collector");
        provider.add("tooltip.anvilcraft.heat_collector.not_work", "Heat Collector is not working");

        provider.add("block.anvilcraft.void_energy_collector.placement_too_close_to_another", "Ranges overlap with another collector");

        provider.add("screen.anvilcraft.active_silencer.title", "Active Silencer");

        provider.add("block.anvilcraft.heliostats.invalid_placement", "Invalid placement");
        provider.add("block.anvilcraft.heliostats.placement_no_pos", "Irradiation position not set");
        provider.add("item.anvilcraft.heliostats.pos_set", "Will irradiate %s");
        provider.add("tooltip.anvilcraft.heliostats.not_work", "Heliostats are not working");
        provider.add("tooltip.anvilcraft.heliostats.no_rotation_angle", "  No possible rotation angle to irradiate the target");
        provider.add("tooltip.anvilcraft.heliostats.no_sun", "  No sunlight");
        provider.add("tooltip.anvilcraft.heliostats.obscured", "  The illumination path is obscured");
        provider.add("tooltip.anvilcraft.heliostats.too_far", "  The illumination pos is too far");
        provider.add("tooltip.anvilcraft.heliostats.unspecified_irradiation_block", "  Unspecified irradiation block");
        provider.add("tooltip.anvilcraft.heliostats.unknown", "  Unknown reason");

        provider.add("tooltip.anvilcraft.crab_trap.state_name", "Crab Trap State");

        provider.add("tooltip.anvilcraft.working_progress.title", "Working progress:");
        provider.add("tooltip.anvilcraft.working_progress.progress", "  %1$s %2$s%%");
        provider.add("tooltip.anvilcraft.working_progress.time", "  %1$s / %2$s");

        provider.add("tooltip.anvilcraft.space_overcompressor.stored_mass", "Stored Mass: %s");

        provider.add("tooltip.anvilcraft.burning_heater.state_name", "State:");
        provider.add("tooltip.anvilcraft.burning_heater.state_name.off", "  Off");
        provider.add("tooltip.anvilcraft.burning_heater.state_name.smoldering", "  Smoldering");
        provider.add("tooltip.anvilcraft.burning_heater.state_name.lit", "  Lit");
        provider.add("tooltip.anvilcraft.burning_heater.burn_time_label", "Remaining Burn Time:");
        provider.add("tooltip.anvilcraft.burning_heater.can_smelt", "Can Smelt:");
        provider.add("tooltip.anvilcraft.burning_heater.can_smelt.yes", "  Yes");
        provider.add("tooltip.anvilcraft.burning_heater.can_smelt.no", "  No");
        provider.add("tooltip.anvilcraft.burning_heater.fuel", "Fuel:");
        provider.add("tooltip.anvilcraft.burning_heater.fuel.none", "  None");

        provider.add("screen.anvilcraft.ember_metal_upgrade_smithing_template", "Ember Metal Upgrade");
        provider.add("screen.anvilcraft.smithing_template.ember_metal_upgrade_smithing_template.additions_slot_description", "Put the Ember Metal Ingot or Ember Metal Block");
        provider.add("screen.anvilcraft.smithing_template.ember_metal_upgrade_smithing_template.applies_to", "Royal Steel Anvil Hammer, Netherite Tools, Royal Steel Tools, Royal Steel WorkStations");
        provider.add("screen.anvilcraft.smithing_template.ember_metal_upgrade_smithing_template.base_slot_description", "Put upgradable item");
        provider.add("screen.anvilcraft.smithing_template.ember_metal_upgrade_smithing_template.upgrade_ingredients", "Ember Metal Ingot or Ember Metal Block");

        provider.add("screen.anvilcraft.structure_tool.size", "Size:");
        provider.add("screen.anvilcraft.structure_tool.count", "Count: %d");
        provider.add("screen.anvilcraft.structure_tool.to_data_gen", "To Data Gen");
        provider.add("screen.anvilcraft.structure_tool.to_kubejs", "To KubeJS");
        provider.add("screen.anvilcraft.structure_tool.to_json", "To JSON");
        provider.add("screen.anvilcraft.structure_tool.regular_recipe", "Put any normal item to generate multiblock crafting recipe");
        provider.add("screen.anvilcraft.structure_tool.conversion_recipe", "Put another structure tool to generate multiblock conversion recipe");
        provider.add("screen.anvilcraft.structure_tool.conversion_output", "The area selected by it will be the output of recipe");

        provider.add("screen.anvilcraft.anvil_hammer.title", "Modifying Block");

        provider.add("screen.anvilcraft.active_silencer.search", "enter keyword to search");
        provider.add("screen.anvilcraft.active_silencer.refresh", "Refresh Order");

        provider.add("screen.anvilcraft.tesla_tower.filter.unknown", "Unknown");
        provider.add("screen.anvilcraft.tesla_tower.filter.is_player_id", "Player Id");
        provider.add("screen.anvilcraft.tesla_tower.filter.is_player", "Player");
        provider.add("screen.anvilcraft.tesla_tower.filter.is_pet", "Pet");
        provider.add("screen.anvilcraft.tesla_tower.filter.is_on_vehicle", "On Vehicle");
        provider.add("screen.anvilcraft.tesla_tower.filter.is_friendly", "Friendly Entity");
        provider.add("screen.anvilcraft.tesla_tower.filter.is_hostile", "Hostile Entity");
        provider.add("screen.anvilcraft.tesla_tower.filter.is_neutral", "Neutral Entity");
        provider.add("screen.anvilcraft.tesla_tower.filter.is_entity_id", "Entity");
        provider.add("screen.anvilcraft.tesla_tower.filter.is_baby_friendly", "Baby Friendly Entity");
        provider.add("screen.anvilcraft.tesla_tower.filter.has_custom_name", "Custom Named Entity");

        provider.add("hud.anvilcraft.ionocraft_backpack_power", "Ionocraft Backpack Power Remaining: %d%%");

        provider.add("screen.anvilcraft.frost_metal_upgrade_smithing_template", "Frost Metal Upgrade");
        provider.add(
            "screen.anvilcraft.smithing_template.frost_metal_upgrade_smithing_template.additions_slot_description",
            "Put the Frost Metal Ingot or Frost Metal Block"
        );
        provider.add(
            "screen.anvilcraft.smithing_template.frost_metal_upgrade_smithing_template.applies_to",
            "Royal Steel Anvil Hammer, Royal Steel Tools"
        );
        provider.add(
            "screen.anvilcraft.smithing_template.frost_metal_upgrade_smithing_template.base_slot_description",
            "Put upgradable item"
        );
        provider.add(
            "screen.anvilcraft.smithing_template.frost_metal_upgrade_smithing_template.upgrade_ingredients",
            "Frost Metal Ingot or Frost Metal Block"
        );

        provider.add("screen.anvilcraft.ember_smithing.tooltip.missing_template", "Add Multiple to One Template");
        provider.add("screen.anvilcraft.ember_smithing.two.missing", "Add Multiphase Transcendium");
        provider.add("screen.anvilcraft.ember_smithing.four.missing", "Add Resonator Core, Heavy Halberd Core, Multiphase Transcendium or Frost Metal Block");
        provider.add("screen.anvilcraft.ember_smithing.eight.missing", "Add Multiphase Matter");
        provider.add("screen.anvilcraft.ember_smithing.multiphase_matter.missing_tools", "Add a Shear, a Flint and Steel, a Brush, a Spyglass, a Magnet, a Fishing Rod, a Carrot on a Stick and a Warped Fungus on a Stick");
        provider.add("screen.anvilcraft.ember_smithing.heavy_halberd_core.missing_tools", "Add a Frost Metal or Ember Metal Sword, a Netherite Spear, a Trident and a Mace");
        provider.add("screen.anvilcraft.ember_smithing.resonator_core.missing_tools", "Add same Ember or Frost metal tools");
        provider.add("screen.anvilcraft.ember_smithing.frost_metal_block.missing_tools", "Add Amulets in same category");
        provider.add("screen.anvilcraft.ember_smithing.multiphase_transcendium.missing_tools", "Add a Ember Metal Resonator or Heavy Halberd and a Frost Metal Resonator or Heavy Halberd");
        provider.add("screen.anvilcraft.ember_smithing.multiphase_transcendium.resonator_missing_tools", "Add a Ember Metal Resonator and a Frost Metal Resonator");
        provider.add("screen.anvilcraft.ember_smithing.multiphase_transcendium.heavy_halberd_missing_tools", "Add a Ember Metal Heavy Halberd and a Frost Metal Heavy Halberd");

        provider.add("screen.anvilcraft.resonator.title", "Switch resonate mode");
        provider.add("screen.anvilcraft.resonator.auto", "Auto");
        provider.add("screen.anvilcraft.resonator.axe", "Axe");
        provider.add("screen.anvilcraft.resonator.shovel", "Shovel");
        provider.add("screen.anvilcraft.resonator.hoe", "Hoe");
        provider.add("screen.anvilcraft.resonator.pickaxe", "Pickaxe");

        provider.add("screen.anvilcraft.dragon_rod.protect_containers", "Protect Containers");
        provider.add("screen.anvilcraft.dragon_rod.devour_containers", "Devour Containers");

        provider.add("screen.anvilcraft.heavy_halberd.title", "Switch heavy halberd mode");
        provider.add("screen.anvilcraft.heavy_halberd.trident", "Trident");
        provider.add("screen.anvilcraft.heavy_halberd.spear", "Spear");
        provider.add("screen.anvilcraft.heavy_halberd.sword", "Sword");
        provider.add("screen.anvilcraft.heavy_halberd.mace", "Mace");

        provider.add("screen.anvilcraft.multiphase.title", "Switch phase");

        provider.add("screen.anvilcraft.multitool.title", "Switch tool");
        provider.add("screen.anvilcraft.multitool.all", "Enable All");

        provider.add("screen.anvilcraft.deflection_ring.state", "Deflection Ring State");
        provider.add("screen.anvilcraft.deflection_ring.speed", "  Last Entity Speed: %d m/tick");

        provider.add("screen.anvilcraft.filter.deny_list", "Deny List");
        provider.add("screen.anvilcraft.filter.allow_list", "Allow List");
        provider.add("screen.anvilcraft.filter.match_component", "Match Component");
        provider.add("screen.anvilcraft.filter.mismatch_component", "Mismatch Component");

        provider.add("screen.anvilcraft.filter.scroll_wheel_to_change_stack_limit", "Scroll mouse wheel to change stack limit");

        provider.add("screen.anvilcraft.equipment.night_vision.on", "Enable Night Vision");
        provider.add("screen.anvilcraft.equipment.night_vision.off", "Disable Night Vision");
        provider.add("screen.anvilcraft.frost_smithing.permutation.missing_tools", "Add weapons, tools, armors or heavy items");
        provider.add("screen.anvilcraft.frost_smithing.tooltip.missing_template", "Add Permutation Template or Deformation Template");
        provider.add("screen.anvilcraft.frost_smithing.permutation.missing", "Add Frost Metal, Ember Metal, Transcendium, Multiphase Matter and other materials, or leave it empty");
        provider.add("screen.anvilcraft.frost_smithing.deformation.missing_tools", "Add any type of Swords, tools, armors or bow-likes");
        provider.add("screen.anvilcraft.frost_smithing.royal_steel_ingot.missing_tools", "Add Diamond weapons or tools or Royal Steel weapons or tools");
        provider.add("screen.anvilcraft.frost_smithing.ember_metal_ingot.missing_tools", "Add Netherite weapons or tools or Ember Metal weapons or tools");
        provider.add("screen.anvilcraft.frost_smithing.multiphase_matter.missing_tools", "Add Frost Metal weapons or tools or Ember Metal weapons or tools");
        provider.add("screen.anvilcraft.frost_smithing.multiphase_matter_block.missing_tools", "Add Frost workstations or Ember workstations");

        // Celestial Forging Anvil (所有冒号后面都要带空格)
        provider.add("screen.anvilcraft.celestial_forging_anvil", "Celestial Forging Anvil"); // 锻星砧
        provider.add("screen.anvilcraft.cfa.class.special.white_hole", "White Hole");
        provider.add("screen.anvilcraft.cfa.class.special.player_head", "Head Planet");
        provider.add("screen.anvilcraft.cfa.class.special.large_cake", "The Lie");
        provider.add("screen.anvilcraft.cfa.class.special.giant_anvil", "AnvilCraft");
        provider.add("screen.anvilcraft.cfa.spin.stationary", "Stationary");
        provider.add("screen.anvilcraft.cfa.celestial_params", "Parameter"); // 天体参数

        // 标题彩蛋：5% 概率替换锻星砧标题
        provider.add("screen.anvilcraft.cfa.title.conformal_field_anchor", "Conformal Field Anchor"); // 共形场锚点
        provider.add("screen.anvilcraft.cfa.title.cosmic_fidelity_array", "Cosmic Fidelity Array"); // 宇宙保真阵列
        provider.add("screen.anvilcraft.cfa.title.causal_flux_amplifier", "Causal Flux Amplifier"); // 因果通量增幅器
        provider.add("screen.anvilcraft.cfa.lock", "Click to lock"); // 点击锁定
        provider.add("screen.anvilcraft.cfa.locked_tooltip", "Operation requires unlocking first."); // 需要先解锁才可操作，如果你不是锻星砧拥有者，请询问拥有者后操作
        provider.add("screen.anvilcraft.cfa.missing_amplifier.line1", "Amplifier missing,"); // 滚木
        provider.add("screen.anvilcraft.cfa.missing_amplifier.line2", "celestial body status"); // 缺少增幅器，天体状态暂无法同步
        provider.add("screen.anvilcraft.cfa.missing_amplifier.line3", "cannot be synced"); // 滚木
        provider.add("screen.anvilcraft.cfa.power_fail", "Insufficient power"); // 电力不足
        provider.add("screen.anvilcraft.cfa.re_search_tooltip", "Search Again"); // 再次搜索
        provider.add("screen.anvilcraft.cfa.search_fail", "Unreasonable parameters"); // 参数不合理，无法搜索
        provider.add("screen.anvilcraft.cfa.search_loading", "Searching"); // 参数合理，搜索中
        provider.add("screen.anvilcraft.cfa.search_tooltip", "Search for celestial bodies with this parameter"); // 搜索该参数的天体
        provider.add("screen.anvilcraft.cfa.unlock", "Shift-Click to unlock"); // 按住Shift点击以解锁
        provider.add("screen.anvilcraft.cfa.unlock_warning", "Unlock will delete the megastructure, Shift-Click to confirm"); // 解锁会删除已建造的巨构，按住Shift点击确认解锁
        provider.add("screen.anvilcraft.cfa.radius", "Radius: %s"); // 半径: %s
        provider.add("screen.anvilcraft.cfa.age", "Age: %s"); // 年龄: %s
        provider.add("screen.anvilcraft.cfa.mass", "Mass: %s"); // 质量: %s
        provider.add("screen.anvilcraft.cfa.tilt", "Axial Tilt: %s"); // 自转轴倾角: %s

        provider.add("screen.anvilcraft.cfa.atmos", "Atmosphere: %s"); // 大气: %s
        provider.add("screen.anvilcraft.cfa.atmos.yes", "Present"); // 有
        provider.add("screen.anvilcraft.cfa.none", "None"); // 无

        provider.add("screen.anvilcraft.cfa.mag", "Magnetic Field: %s"); // 磁场: %s
        provider.add("screen.anvilcraft.cfa.mag.very_weak", "Negligible"); // 几乎没有
        provider.add("screen.anvilcraft.cfa.mag.weak", "Weak"); // 弱
        provider.add("screen.anvilcraft.cfa.mag.medium", "Medium"); // 中等
        provider.add("screen.anvilcraft.cfa.mag.strong", "Strong"); // 强
        provider.add("screen.anvilcraft.cfa.mag.very_strong", "Very Strong"); // 非常强
        provider.add("screen.anvilcraft.cfa.mag.extreme", "Extreme"); // 极端强

        provider.add("screen.anvilcraft.cfa.spin", "Spin: %s"); // 自转速度: %s
        provider.add("screen.anvilcraft.cfa.spin.very_slow", "Very Slow"); // 非常慢
        provider.add("screen.anvilcraft.cfa.spin.slow", "Slow"); // 慢
        provider.add("screen.anvilcraft.cfa.spin.medium", "Medium"); // 中等
        provider.add("screen.anvilcraft.cfa.spin.fast", "Fast"); // 快
        provider.add("screen.anvilcraft.cfa.spin.very_fast", "Very Fast"); // 非常快
        provider.add("screen.anvilcraft.cfa.spin.super_fast", "Super Fast"); // 极端快

        provider.add("screen.anvilcraft.cfa.temp", "Temperature: %s"); // 表面温度: %s
        provider.add("screen.anvilcraft.cfa.temp.freezing", "Freezing"); // 极寒
        provider.add("screen.anvilcraft.cfa.temp.cold", "Cold"); // 寒冷
        provider.add("screen.anvilcraft.cfa.temp.mild", "Mild"); // 温和
        provider.add("screen.anvilcraft.cfa.temp.hot", "Hot"); // 炎热
        provider.add("screen.anvilcraft.cfa.temp.scorched", "Scorched"); // 焦土

        provider.add("screen.anvilcraft.cfa.liquid", "Liquid Coverage: %s"); // 液体覆盖率: %s
        provider.add("screen.anvilcraft.cfa.liquid.none", "None"); // 无
        provider.add("screen.anvilcraft.cfa.liquid.low", "Low"); // 低
        provider.add("screen.anvilcraft.cfa.liquid.medium", "Medium"); // 中
        provider.add("screen.anvilcraft.cfa.liquid.high", "High"); // 高

        provider.add("screen.anvilcraft.cfa.pressure", "Pressure Type: %s"); // 压力类型: %s
        provider.add("screen.anvilcraft.cfa.pressure.gas", "Gas"); // 气体
        provider.add("screen.anvilcraft.cfa.pressure.ice", "Ice"); // 冰

        provider.add("screen.anvilcraft.cfa.wind", "Wind Speed: %s"); // 风速: %s
        provider.add("screen.anvilcraft.cfa.wind.high", "Fast"); // 高
        provider.add("screen.anvilcraft.cfa.wind.very_high", "Very Fast"); // 非常高

        provider.add("screen.anvilcraft.cfa.type", "Celestial Body Type: %s"); // 天体类型: %s
        provider.add("screen.anvilcraft.cfa.class.no_match", "???"); // ？？？
        provider.add("screen.anvilcraft.cfa.class.large_moon", "Large Moon"); // 大型卫星
        provider.add("screen.anvilcraft.cfa.class.rocky_planet", "Rocky Planet"); // 岩石行星
        // 岩石行星类型，按温度、液体覆盖和大气层组合区分。
        provider.add("screen.anvilcraft.cfa.class.freezing_no_liquid_no_atmos", "Deathly Frozen"); // 死寂冻土
        provider.add("screen.anvilcraft.cfa.class.freezing_no_liquid_atmos", "Desolate Frozen"); // 荒原冻土
        provider.add("screen.anvilcraft.cfa.class.freezing_liquid", "Frozen Planet"); // 冰封星球
        provider.add("screen.anvilcraft.cfa.class.scorched_no_liquid_no_atmos", "Deathly Scorched"); // 死寂焦土
        provider.add("screen.anvilcraft.cfa.class.scorched_no_liquid_atmos", "Desolate Scorched"); // 荒原焦土
        provider.add("screen.anvilcraft.cfa.class.scorched_liquid", "Lava Planet"); // 熔岩星球
        provider.add("screen.anvilcraft.cfa.class.deathly_planet", "Deathly Planet"); // 死寂星球
        provider.add("screen.anvilcraft.cfa.class.desert_planet", "Desert Planet"); // 荒漠星球
        provider.add("screen.anvilcraft.cfa.class.cold_riverbank", "Frozen Riverbank"); // 冰原河滩
        provider.add("screen.anvilcraft.cfa.class.mild_riverbank", "Warm Riverbank"); // 温和河滩
        provider.add("screen.anvilcraft.cfa.class.hot_riverbank", "Sweltering Riverbank"); // 炎热河滩
        provider.add("screen.anvilcraft.cfa.class.cold_land_ocean", "Frozen Land-Ocean"); // 冰原海陆
        provider.add("screen.anvilcraft.cfa.class.mild_land_ocean", "Warm Land-Ocean"); // 温和海陆
        provider.add("screen.anvilcraft.cfa.class.hot_land_ocean", "Sweltering Land-Ocean"); // 炎热海陆
        provider.add("screen.anvilcraft.cfa.class.cold_ocean", "Frozen Ocean"); // 冰封海洋
        provider.add("screen.anvilcraft.cfa.class.mild_ocean", "Warm Ocean"); // 温和海洋
        provider.add("screen.anvilcraft.cfa.class.hot_ocean", "Sweltering Ocean"); // 过热海洋

        provider.add("screen.anvilcraft.cfa.class.ice_giant", "Ice Giant"); // 冰巨行星
        provider.add("screen.anvilcraft.cfa.class.gas_giant", "Gas Giant"); // 气体巨星
        provider.add("screen.anvilcraft.cfa.class.brown_dwarf", "Brown Dwarf");

        provider.add("screen.anvilcraft.cfa.class.m_main", "M-Star"); // Red Dwarf 红矮星
        provider.add("screen.anvilcraft.cfa.class.mutated_red_dwarf", "Mutated Red Dwarf");
        provider.add("screen.anvilcraft.cfa.class.k_main", "K-Star"); // Orange Dwarf 橙矮星
        provider.add("screen.anvilcraft.cfa.class.g_main", "G-Star"); // Yellow Dwarf 黄矮星
        provider.add("screen.anvilcraft.cfa.class.f_main", "F-Star"); // Yellow-White Main 黄白主序星
        provider.add("screen.anvilcraft.cfa.class.a_main", "A-Star"); // White Main 白主序星
        provider.add("screen.anvilcraft.cfa.class.b_main", "B-Star"); // Blue-White Main 蓝主序星
        provider.add("screen.anvilcraft.cfa.class.o_main", "O-Star"); // Blue Main 蓝主序星
        provider.add("screen.anvilcraft.cfa.class.m_giant", "M-Giant"); // Red Giant 红巨星
        provider.add("screen.anvilcraft.cfa.class.k_giant", "K-Giant"); // Orange Giant 橙巨星
        provider.add("screen.anvilcraft.cfa.class.g_giant", "G-Giant"); // Yellow Giant 黄巨星
        provider.add("screen.anvilcraft.cfa.class.f_giant", "F-Giant"); // Yellow-White Giant 黄白巨星
        provider.add("screen.anvilcraft.cfa.class.a_giant", "A-Giant"); // White Giant 白巨星
        provider.add("screen.anvilcraft.cfa.class.b_giant", "B-Giant"); // Blue-White Giant 蓝白巨星
        provider.add("screen.anvilcraft.cfa.class.o_giant", "O-Giant"); // Blue Giant 蓝巨星
        provider.add("screen.anvilcraft.cfa.class.m_supergiant", "M-Supergiant"); // Red Supergiant 红超巨星
        provider.add("screen.anvilcraft.cfa.class.k_supergiant", "K-Supergiant"); // Orange Supergiant 橙超巨星
        provider.add("screen.anvilcraft.cfa.class.g_supergiant", "G-Supergiant"); // Yellow Supergiant 黄超巨星
        provider.add("screen.anvilcraft.cfa.class.f_supergiant", "F-Supergiant"); // Yellow-White Supergiant 黄白超巨星
        provider.add("screen.anvilcraft.cfa.class.a_supergiant", "A-Supergiant"); // White Supergiant 白超巨星
        provider.add("screen.anvilcraft.cfa.class.b_supergiant", "B-Supergiant"); // Blue-White Supergiant 蓝白超巨星
        provider.add("screen.anvilcraft.cfa.class.o_supergiant", "O-Supergiant"); // Blue Supergiant 蓝超巨星
        provider.add("screen.anvilcraft.cfa.class.white_dwarf", "White Dwarf"); // 白矮星

        // 束星环巨构重构。
        provider.add("screen.anvilcraft.cfa.refactor_title", "Megastructure"); // 巨构建造
        provider.add("screen.anvilcraft.cfa.need_lock", "Need to lock"); // 需要先锁定搜索结果
        provider.add("screen.anvilcraft.cfa.no_refactor_option", "No refactoring option selected"); // 未选择再构选项
        provider.add("screen.anvilcraft.cfa.insufficient_materials", "Insufficient building materials"); // 建材不足
        provider.add("screen.anvilcraft.cfa.material_required", "Requires: %s × %s"); // 需求: %s × %s
        provider.add("screen.anvilcraft.cfa.refactor_materials", "Refactor materials"); // 重构建材
        provider.add("screen.anvilcraft.cfa.refactor_start_tooltip", "Refactor Celestial Restriction into a selected megastructure"); // 将束星环重构为选择的巨构
        // 锻星砧接口物品提示。
        provider.add("screen.anvilcraft.cfa.logistics_interface.title", "Logistics Interface"); // 物流接口
        provider.add("screen.anvilcraft.cfa.fluid_interface.title", "Fluid Interface"); // 流体接口
        provider.add("screen.anvilcraft.cfa.laser_interface.title", "Laser Interface"); // 激光接口
        provider.add("screen.anvilcraft.cfa.interface.empty", "(Empty)"); // (空)
        provider.add("screen.anvilcraft.cfa.laser_interface.received", "Receiving: Lv.%s"); // 接收激光: 等级.%s+
        provider.add("screen.anvilcraft.cfa.laser_interface.received_gamma", "Receiving: Gamma Lv.%s"); // 接收伽马激光: 等级.%s+
        provider.add("screen.anvilcraft.cfa.laser_interface.emitting", "Emitting: Lv.%s"); // 发射激光: 等级.%s+
        provider.add("screen.anvilcraft.cfa.laser_interface.emitting_gamma", "Emitting: Gamma Lv.%s"); // 发射伽马激光: 等级.%s+
        provider.add("screen.anvilcraft.cfa.laser_interface.no_laser", "(No laser)"); // (无激光)
        provider.add("screen.anvilcraft.cfa.laser_interface.required", "Required: Lv.%s+"); // 需求激光: 等级.%s+
        provider.add("screen.anvilcraft.cfa.laser_interface.required_gamma", "Required: Gamma Lv.%s+"); // 需求伽马激光: 等级.%s+
        provider.add("screen.anvilcraft.cfa.laser_interface.valid", "✓ Valid"); // ✓ 达成
        provider.add("screen.anvilcraft.cfa.laser_interface.invalid", "✗ Invalid"); // ✗ 未达成

        // 锻星砧接口的铁砧锤浮窗。
        provider.add("screen.anvilcraft.cfa.temple_demand", "◇ Temple Demand ◇"); // ◇ 神庙需求 ◇
        provider.add("screen.anvilcraft.cfa.collider_targets", "◇ Collider Targets ◇"); // ◇ 可撞击的物品 ◇
        provider.add("screen.anvilcraft.cfa.collider_processing", "◇ Processing"); // ◇ 正在加工
        provider.add("screen.anvilcraft.cfa.collider_star_missing", "! Star Missing !"); // ! 天体丢失 !

        // 十一种巨构的名称。
        provider.add("screen.anvilcraft.cfa.megastructure.planet_excavator", "Planet Excavator"); // 行星开采器
        provider.add("screen.anvilcraft.cfa.megastructure.planet_exctractor", "Planet Exctractor"); // 行星抽取器
        provider.add("screen.anvilcraft.cfa.megastructure.eco_station", "Ecological Station"); // 生态站
        provider.add("screen.anvilcraft.cfa.megastructure.temple", "Temple"); // 神庙
        provider.add("screen.anvilcraft.cfa.megastructure.monolith_deployer", "Monolith Deployer"); // 石碑投放器
        provider.add("screen.anvilcraft.cfa.megastructure.giant_planet_exctractor", "Giant Planet Exctractor"); // 巨行星抽取器
        provider.add("screen.anvilcraft.cfa.megastructure.stellar_ring_collider", "Stellar Ring Collider"); // 星环对撞机
        provider.add("screen.anvilcraft.cfa.megastructure.dyson_sphere_brown_dwarf", "Brown Dwarf Dyson Sphere"); // 戴森球（褐矮星）
        provider.add("screen.anvilcraft.cfa.megastructure.dyson_sphere_brown_dwarf.description", "Collecting a brown dwarf's energy to generate power; primordial matter can amplify the output and eventually turn it into a red dwarf");
        provider.add("screen.anvilcraft.cfa.megastructure.dyson_sphere_brown_dwarf.usage",
            """
                Requires:
                §b[Flu Int]§r
                §fPrimordial Matter: 250mB–2B per tick, stable for 40gt§r
                ———————
                Outputs:
                §a[Power Grid]§r
                §fP=(E×R²)/1600 MW; stable supply provides ×1.5/×2/×3/×5§r
                ———————
                Side Effects:
                §fMatter above 2B accumulates; 12800B turns the brown dwarf into a red dwarf§r"""
        );
        provider.add("screen.anvilcraft.cfa.megastructure.dyson_sphere_small", "Dyson Sphere"); // 小戴森球
        provider.add("screen.anvilcraft.cfa.megastructure.dyson_sphere_large", "Dyson Sphere"); // 大戴森球
        provider.add("screen.anvilcraft.cfa.megastructure.magnetar_coil", "Magnetar Coil"); // 磁星线圈
        provider.add("screen.anvilcraft.cfa.megastructure.penrose_sphere", "Penrose Sphere"); // 彭罗斯球
        provider.add("screen.anvilcraft.cfa.megastructure.matter_decompressor", "Matter Decompressor"); // 物质解压器
        provider.add("screen.anvilcraft.cfa.megastructure.stellar_evolution_accelerator", "Stellar Evolution Accelerator"); // 恒星演化加速器
        provider.add("screen.anvilcraft.cfa.megastructure.wormhole_stabilizer", "Wormhole Stabilizer"); // 虫洞稳定器

        // 按住 Shift 展开的巨构说明。
        provider.add("screen.anvilcraft.cfa.megastructure.planet_excavator.description", "Excavating mineral resources on the planet, and this may damage the planet's ecology");
        provider.add("screen.anvilcraft.cfa.megastructure.planet_exctractor.description", "Extracting fluid resources from the planet, and this may damage the planet's ecology");
        provider.add("screen.anvilcraft.cfa.megastructure.eco_station.description", "Cultivate creatures on the planet and harvest biological resources");
        provider.add("screen.anvilcraft.cfa.megastructure.temple.description", "Bestow blessings or mete out punishments to inferior civilization, and reap the resources they offer in homage");
        provider.add("screen.anvilcraft.cfa.megastructure.monolith_deployer.description", "Project monoliths onto the planet and slightly accelerate its evolution");
        provider.add("screen.anvilcraft.cfa.megastructure.giant_planet_exctractor.description", "Extracting resources from the atmosphere of giant planet. In addition to gases and liquids, solid products may also be produced");
        provider.add("screen.anvilcraft.cfa.megastructure.stellar_ring_collider.description", "Utilizing the gravitational and magnetic fields of star to accelerate the anvil to higher speeds or to frequently impact and manufacture items in batches");
        provider.add("screen.anvilcraft.cfa.megastructure.dyson_sphere_small.description", "Collecting light energy from star, generate a large amount of electricity");
        provider.add("screen.anvilcraft.cfa.megastructure.dyson_sphere_large.description", "Collecting light energy from star, generate a large amount of electricity");
        provider.add("screen.anvilcraft.cfa.megastructure.magnetar_coil.description", "Generate electricity by utilizing the rapidly changing magnetic field of a magnetar");
        provider.add("screen.anvilcraft.cfa.megastructure.penrose_sphere.description", "Utilize the ergosphere generated by the high-speed rotation of a black hole to enhance laser energy");
        provider.add("screen.anvilcraft.cfa.megastructure.matter_decompressor.description", "Extract matter from the interior of neutron stars or within the event horizon of black holes by activating the exotic gravitational field with gamma laser");
        provider.add("screen.anvilcraft.cfa.megastructure.stellar_evolution_accelerator.description", "Accelerate the stellar evolution until the end of its lifespan, which may trigger a supernova explosion and give birth to extreme celestial bodys");
        provider.add("screen.anvilcraft.cfa.megastructure.wormhole_stabilizer.description", "By stabilizing the energy of black holes with negative matter, wormholes can be established between multiple identical black holes to enable the transmission of matter and energy");

        // 增幅锻星砧不能建造小型巨构时显示的警告。
        provider.add(
            "screen.anvilcraft.cfa.amplified_planet_warning",
            "Cannot build small megastructures on an amplified CFA"
        );

        // 已建成巨构的接口需求、产物和副作用说明。
        provider.add("screen.anvilcraft.cfa.megastructure.planet_excavator.usage",
            """
                Requires:
                §c[Lsr Int]§r
                §cLaser Lv.16+ §r§f(each beam adds 1× work efficiency)§r
                ———————
                Outputs:
                §e[Log Int]§r
                §fPlanetary mineral resources§r
                ———————
                Side Effects:
                §fReduces liquid coverage, causes biological extinction until the planet becomes a Deathly Planet§r
                §dGamma lasers shatter ordinary planets and destroy the excavator§r"""
        );
        provider.add("screen.anvilcraft.cfa.megastructure.planet_exctractor.usage",
            """
                Requires:
                §7None§r
                ———————
                Outputs:
                §b[Flu Int]§r
                §fPlanetary fluid resources§r
                ———————
                Side Effects:
                §fReduces liquid coverage, causes biological extinction until the planet becomes a Deathly Planet§r"""
        );
        provider.add("screen.anvilcraft.cfa.megastructure.eco_station.usage",
            """
                Requires:
                §a[Power Grid]§r
                §f1000kW§r
                ———————
                Outputs:
                §e[Log Int]§r
                §fPlanetary biological items§r
                §b[Flu Int]§r
                §fPlanetary biological fluids§r
                ———————
                Side Effects:
                §7None§r"""
        );
        provider.add("screen.anvilcraft.cfa.megastructure.temple.usage",
            """
                Requires:
                §e[Log Int]§r
                §fOfferings and punishments§r
                ———————
                Outputs:
                §e[Log Int]§r
                §fPrimitive civilization offering§r
                ———————
                Side Effects:
                §7None§r"""
        );
        provider.add("screen.anvilcraft.cfa.megastructure.monolith_deployer.usage",
            """
                Requires:
                §fRocky planet with at least 3 types of biological item resources, or a primitive civilization§r
                §fNot available on the overworld-like celestial body§r
                ———————
                Effects after 10 seconds:
                §fCreates a primitive civilization on a planet with biological resources§r
                §fExisting primitive civilizations have a 50% chance to become a wasteland planet and a 50% chance to disappear§r
                §fThe deployer is consumed§r"""
        );
        provider.add("screen.anvilcraft.cfa.megastructure.giant_planet_exctractor.usage",
            """
                Requires:
                §7None§r
                ———————
                Outputs:
                §e[Log Int]§r
                §fGiant planet solid resources§r
                §b[Flu Int]§r
                §fGiant planet fluid resources§r
                ———————
                Side Effects:
                §7None§r"""
        );
        provider.add("screen.anvilcraft.cfa.megastructure.stellar_ring_collider.usage",
            """
                Requires:
                §e[Log Int]§r
                §fCollision materials and anvils§r
                §a[Power Grid]§r
                §f4000kW§r
                ———————
                Outputs:
                §e[Log Int]§r
                §fHigh-speed impact processed products§r
                ———————
                Side Effects:
                §7None§r"""
        );
        provider.add("screen.anvilcraft.cfa.megastructure.dyson_sphere_small.usage",
            """
                Requires:
                §7None§r
                ———————
                Outputs:
                §a[Power Grid]§r
                §fGenerates power based on stellar temperature and radius§r
                ———————
                Side Effects:
                §7None§r"""
        );
        provider.add("screen.anvilcraft.cfa.megastructure.dyson_sphere_large.usage",
            """
                Requires:
                §7None§r
                ———————
                Outputs:
                §a[Power Grid]§r
                §fGenerates power based on stellar temperature and radius§r
                ———————
                Side Effects:
                §7None§r"""
        );
        provider.add("screen.anvilcraft.cfa.megastructure.magnetar_coil.usage",
            """
                Requires:
                §7None§r
                ———————
                Outputs:
                §a[Power Grid]§r
                §fGenerates power based on neutron star magnetic field strength and rotation speed§r
                ———————
                Side Effects:
                §7None§r"""
        );
        provider.add("screen.anvilcraft.cfa.megastructure.penrose_sphere.usage",
            """
                Requires:
                §c[Lsr Int]§r
                §cLaser Lv.1+ §r§f(cannot be on the side center of the CFA)§r
                ———————
                Outputs:
                §c[Lsr Int]§r
                §dGamma Laser Lv.= §r§f(output interface is opposite the input on the same side)§r
                ———————
                Side Effects:
                §7None§r"""
        );
        provider.add("screen.anvilcraft.cfa.megastructure.matter_decompressor.usage",
            """
                Requires:
                §c[Lsr Int]§r
                §dGamma Laser Lv.1+ §r§f(each level provides higher work efficiency)§r
                ———————
                Outputs:
                §e[Log Int]§r
                §fOutputs corresponding matter based on celestial body type§r
                ———————
                Side Effects:
                §7None§r"""
        );
        provider.add("screen.anvilcraft.cfa.megastructure.stellar_evolution_accelerator.usage",
            """
                Requires:
                §7None§r
                ———————
                Outputs:
                §a[Power Grid]§r
                §fDyson Sphere generates infinite power during acceleration§r
                ———————
                Side Effects:
                §fThe star becomes a white dwarf, or undergoes a supernova producing a neutron star or black hole§r"""
        );
        provider.add("screen.anvilcraft.cfa.megastructure.wormhole_stabilizer.usage",
            """
                Requires:
                §fIdentical Black Holes§r
                ———————
                Outputs:
                §fEstablish Wormhole Connections§r
                ———————
                Side Effects:
                §7None§r"""
        );

        // 行星资源条。
        provider.add("screen.anvilcraft.cfa.resource_title", "— Celestial Resources —"); // — 天体资源 —
        provider.add("screen.anvilcraft.cfa.resource.mineral", "Mineral: "); // 矿物资源：
        provider.add("screen.anvilcraft.cfa.resource.fluid", "Fluid: "); // 液体资源：
        provider.add("screen.anvilcraft.cfa.resource.giant_item", "Giant Planet: "); // 巨行星资源：
        provider.add("screen.anvilcraft.cfa.resource.giant_fluid", "Giant Planet Fluid: "); // 巨行星液体资源：
        provider.add("screen.anvilcraft.cfa.resource.biological_item", "Biological: "); // 生物资源：
        provider.add("screen.anvilcraft.cfa.resource.biological_fluid", "Biological Fluid: "); // 生物液体资源：
        provider.add("screen.anvilcraft.cfa.resource.offering", "Offerings: "); // 祭品资源：
        provider.add("screen.anvilcraft.cfa.resource.wasteland", "Wasteland: "); // 废土资源：

        // 种子槽位提示。
        provider.add("screen.anvilcraft.cfa.seed_slot.title", "Seed Item"); // 种子物品
        provider.add("screen.anvilcraft.cfa.seed_slot.description", "Consume all items placed in. If specific item has been consumed, a hidden celestial body will be discovered.");

        // 特殊天体类型名称。
        provider.add("screen.anvilcraft.cfa.class.special.void_planet", "Void Planet");
        provider.add("screen.anvilcraft.cfa.class.special.mun", "Mun");
        provider.add("screen.anvilcraft.cfa.class.special.overworld_like", "Overworld Like"); // 类主世界
        provider.add("screen.anvilcraft.cfa.class.special.flesh_planet", "Flesh Planet"); // 血肉星球
        provider.add("screen.anvilcraft.cfa.class.special.intelligent_planet", "Intelligent Planet"); // 智慧星球
        provider.add("screen.anvilcraft.cfa.class.special.shattered_planet", "Shattered Planet"); // 破碎星球
        provider.add("screen.anvilcraft.cfa.class.special.hollow_planet", "Hollow Planet"); // 中空星球
        provider.add("screen.anvilcraft.cfa.class.special.error_planet", "Error Planet"); // 错误星球

        // 恒星残骸类型名称。
        provider.add("screen.anvilcraft.cfa.class.neutron_star", "Neutron Star"); // 中子星
        provider.add("screen.anvilcraft.cfa.class.black_hole", "Black Hole"); // 黑洞

        // 恒星演化加速器阶段。
        provider.add("screen.anvilcraft.cfa.evolution.phase.main_sequence", "Main Sequence");
        provider.add("screen.anvilcraft.cfa.evolution.phase.subgiant", "Subgiant Branch");
        provider.add("screen.anvilcraft.cfa.evolution.phase.rgb", "Red Giant Branch");
        provider.add("screen.anvilcraft.cfa.evolution.phase.helium_flash", "Helium Flash");
        provider.add("screen.anvilcraft.cfa.evolution.phase.red_clump", "Red Clump");
        provider.add("screen.anvilcraft.cfa.evolution.phase.blue_loop", "Blue Loop");
        provider.add("screen.anvilcraft.cfa.evolution.phase.red_supergiant", "Red Supergiant Branch");
        provider.add("screen.anvilcraft.cfa.evolution.phase.wolf_rayet", "Wolf-Rayet Star");
        provider.add("screen.anvilcraft.cfa.evolution.phase.fully_convective_main_sequence", "Fully Convective Main Sequence");
        provider.add("screen.anvilcraft.cfa.evolution.phase.radiative_core_main_sequence", "Radiative Core Main Sequence");
        provider.add("screen.anvilcraft.cfa.evolution.phase.pre_white_dwarf", "Pre-white Dwarf");
        provider.add("screen.anvilcraft.cfa.evolution.phase.hook", "Hook");
        provider.add("screen.anvilcraft.cfa.evolution.phase.hertzsprung_gap", "Hertzsprung Gap");
        provider.add("screen.anvilcraft.cfa.evolution.phase.second_hertzsprung_gap", "Second Hertzsprung Gap");
        provider.add("screen.anvilcraft.cfa.evolution.phase.non_explosive_contraction", "Non-explosive Contraction");
        provider.add("screen.anvilcraft.cfa.evolution.phase.shell_hydrogen_burning", "Shell Hydrogen Burning");
        provider.add("screen.anvilcraft.cfa.evolution.phase.planetary_nebula", "Planetary Nebula");
        provider.add("screen.anvilcraft.cfa.evolution.phase.naked_helium_star", "Naked Helium Star");
        provider.add("screen.anvilcraft.cfa.evolution.phase.breathing_pulses", "Breathing Pulses");
        provider.add("screen.anvilcraft.cfa.evolution.phase.agb_manque", "AGB manqué");
        provider.add("screen.anvilcraft.cfa.evolution.phase.secondary_red_clump", "Secondary Red Clump");
        provider.add("screen.anvilcraft.cfa.evolution.phase.nondegenerate_core_helium_burning", "Nondegenerate Core Helium Burning");
        provider.add("screen.anvilcraft.cfa.evolution.phase.helium_main_sequence", "Helium Main Sequence");
        provider.add("screen.anvilcraft.cfa.evolution.phase.early_agb", "E-AGB");
        provider.add("screen.anvilcraft.cfa.evolution.phase.thermal_pulsing_agb", "TP-AGB");
        provider.add("screen.anvilcraft.cfa.evolution.phase.early_super_agb", "E-SAGB");
        provider.add("screen.anvilcraft.cfa.evolution.phase.thermal_pulsing_agb_superwind", "TP-AGB / Superwind");
        provider.add("screen.anvilcraft.cfa.evolution.phase.red_supergiant_superwind", "Red Supergiant / Superwind");
        provider.add("screen.anvilcraft.cfa.evolution.phase.superwind_contraction", "Superwind / Contraction");
        provider.add("screen.anvilcraft.cfa.evolution.phase.superwind", "Superwind");
        provider.add("screen.anvilcraft.cfa.evolution.phase.contraction", "Contraction");
        provider.add("screen.anvilcraft.cfa.evolution.phase.envelope_stripping", "Envelope Stripping");
        provider.add("screen.anvilcraft.cfa.evolution.phase.bare_core_wr", "Bare-core WR");
        provider.add("screen.anvilcraft.cfa.evolution.phase.supernova", "Supernova");
        provider.add("screen.anvilcraft.cfa.evolution.phase.direct_collapse", "DC: Direct Collapse");
        provider.add("screen.anvilcraft.cfa.evolution.phase.ppisn", "PPISN");
        provider.add("screen.anvilcraft.cfa.evolution.phase.pisn", "PISN");
        provider.add("screen.anvilcraft.cfa.evolution.phase.brown_dwarf_cooling", "Brown Dwarf Cooling");
        provider.add("screen.anvilcraft.cfa.evolution.initial_mass", "Initial mass: %s M☉");
        provider.add("screen.anvilcraft.cfa.evolution.current_mass", "Current mass: %s M☉");
        provider.add("screen.anvilcraft.cfa.evolution.metallicity", "Metallicity Z: %s");
        provider.add("screen.anvilcraft.cfa.evolution.paused", "Paused");
        provider.add("screen.anvilcraft.cfa.evolution.terminal_outcome.keep", "Remains a brown dwarf");
        provider.add("screen.anvilcraft.cfa.evolution.phase_progress", "Phase progress: %s%%");
        provider.add("screen.anvilcraft.cfa.evolution.total_progress", "Total progress: %s%%");
        provider.add("screen.anvilcraft.cfa.evolution.temperature", "Effective temperature: %s K");
        provider.add("screen.anvilcraft.cfa.evolution.surface_class", "Surface class: %s");
        provider.add("screen.anvilcraft.cfa.evolution.terminal_outcome.white_dwarf", "Expected remnant: white dwarf");
        provider.add("screen.anvilcraft.cfa.evolution.terminal_outcome.neutron_star", "Expected remnant: neutron star");
        provider.add("screen.anvilcraft.cfa.evolution.terminal_outcome.black_hole", "Expected remnant: black hole");
        provider.add("screen.anvilcraft.cfa.evolution.terminal_outcome.disruption", "Expected outcome: complete disruption");
        provider.add("screen.anvilcraft.cfa.evolution.time_remaining", "Time Remaining: %s"); // 剩余时间:
        provider.add("screen.anvilcraft.cfa.evolution.infinite_power", "Generating Infinite Power..."); // 无限发电中
        provider.add("screen.anvilcraft.cfa.evolution_cannot_unlock", "The star is currently evolving and cannot be unlocked"); // 天体正在演化，无法解锁

        // 传送门放置提示。
        provider.add("message.anvilcraft.portal.invalid_placement", "Portals can only be placed on CFA side centers"); // 传送门只能放置在锻星砧侧面的中心位置
        // 智能方块放置器。
        provider.add("screen.anvilcraft.smart_block_placer.book_slot", "Book Slot: Place book in blueprint mode");
        provider.add("screen.anvilcraft.smart_block_placer.disk_slot", "Disk Slot: Place Disk and enable blueprint mode");
        provider.add("screen.anvilcraft.smart_block_placer.layer.1", "Layer 1");
        provider.add("screen.anvilcraft.smart_block_placer.layer.2", "Layer 2");
        provider.add("screen.anvilcraft.smart_block_placer.layer.3", "Layer 3");
        provider.add("screen.anvilcraft.smart_block_placer.layer.4", "Layer 4");
        provider.add("screen.anvilcraft.smart_block_placer.layer.5", "Layer 5");
        provider.add("screen.anvilcraft.smart_block_placer.layer_mode.all", "Show All Layers");
        provider.add("screen.anvilcraft.smart_block_placer.layer_mode.single", "Show Layer %s / 5");
        provider.add("screen.anvilcraft.smart_block_placer.missing.block", "Missing:");
        provider.add("screen.anvilcraft.smart_block_placer.missing_mode.skip", "Skip Mode: Skip missing blocks during placement");
        provider.add("screen.anvilcraft.smart_block_placer.missing_mode.stop", "Stop Mode: Stop placement when blocks are missing");
        provider.add("screen.anvilcraft.smart_block_placer.no_structure_record", "Record a structure with the Structure Scanner first");
        provider.add("screen.anvilcraft.smart_block_placer.operation_mode.move", "Move Mode: Move the blocks behind to the placement position.");
        provider.add("screen.anvilcraft.smart_block_placer.operation_mode.pickup", "Pickup Mode: Retrieve blocks from containers behind");
        provider.add("screen.anvilcraft.smart_block_placer.position.selected", "Position (%s, %s) - Selected");
        provider.add("screen.anvilcraft.smart_block_placer.position.unselected", "Position (%s, %s) - Not selected");
        provider.add("screen.anvilcraft.smart_block_placer.preview.empty", "No positions configured");
        provider.add("screen.anvilcraft.smart_block_placer.structure.loaded", "Loaded: ");

        // 结构扫描仪。
        provider.add("screen.anvilcraft.structure_scanner.auto_rotate_off", "Auto rotation: off");
        provider.add("screen.anvilcraft.structure_scanner.auto_rotate_on", "Auto rotation: on");
        provider.add("screen.anvilcraft.structure_scanner.confirm", "Record structure to disk");
        provider.add("screen.anvilcraft.structure_scanner.undo_replace", "Undo the last replacement");
        provider.add("screen.anvilcraft.structure_scanner.replace", "Replace the selected block");
        provider.add("screen.anvilcraft.structure_scanner.replace_all", "Replace all blocks with exactly the same block state");
        provider.add("screen.anvilcraft.structure_scanner.replacement", "Replacement block (drag from JEI; right-click to clear)");
        provider.add("screen.anvilcraft.structure_scanner.replacement_facing", "Facing: %s (left-click to cycle)");
        provider.add("screen.anvilcraft.structure_scanner.export", "Export structure");
        provider.add("screen.anvilcraft.structure_scanner.export_file", "Export file");
        provider.add("screen.anvilcraft.structure_scanner.exported", "Structure exported: %s");
        provider.add("screen.anvilcraft.structure_scanner.upload", "Upload structure file");
        provider.add("screen.anvilcraft.structure_scanner.uploaded", "Structure uploaded: %s");
        provider.add("screen.anvilcraft.structure_scanner.file_failed", "File operation failed: %s");
        provider.add("screen.anvilcraft.structure_scanner.import", "Import structure");
        provider.add("screen.anvilcraft.structure_scanner.import_file", "Import file");
        provider.add("screen.anvilcraft.structure_scanner.imported", "Preview loaded; confirm to record the structure to a disk");
        provider.add("screen.anvilcraft.structure_scanner.info_title", "Structure Info");
        provider.add("screen.anvilcraft.structure_scanner.marker", "Display item (JEI drag supported; right-click to clear)");
        provider.add("screen.anvilcraft.structure_scanner.name", "Structure name");
        provider.add("screen.anvilcraft.structure_scanner.no_files", "No matching files");
        provider.add("screen.anvilcraft.structure_scanner.normalized", "Blueprint repaired: added %s parts, removed %s orphan parts or flows");
        provider.add("screen.anvilcraft.structure_scanner.open_folder", "Open structure folder");
        provider.add("screen.anvilcraft.structure_scanner.ready", "Structure scan ready");
        provider.add("screen.anvilcraft.structure_scanner.scan", "Click to scan structure");
        provider.add("screen.anvilcraft.structure_scanner.scanning", "Scanning");
        provider.add(
            "screen.anvilcraft.structure_scanner.tooltip.placer_range",
            "You can save this area. Smart Block Placer targets must fit within 5×5×5. Only the core of each multiblock counts."
        );
        provider.add("screen.anvilcraft.structure_scanner.tooltip.multiblock_blocks", "Structure contains multiblock blocks, cannot be recognized by Smart Block Placer");
        provider.add("screen.anvilcraft.structure_scanner.tooltip.too_large", "Structure is too large to save");
        provider.add("screen.anvilcraft.structure_scanner.tooltip.unknown_blocks", "Structure contains unknown blocks");

        provider.add("screen.anvilcraft.storage.search.edit", "Search");
        provider.add("screen.anvilcraft.storage.search", "Search Mode: Currently %s");
        provider.add("screen.anvilcraft.storage.search.clear", "Clear");
        provider.add("screen.anvilcraft.storage.search.retention", "Retention");
        provider.add("screen.anvilcraft.storage.sort", "Sort Mode: Currently %s");
        provider.add("screen.anvilcraft.storage.sort.count", "by Count");
        provider.add("screen.anvilcraft.storage.sort.mod", "by Mod ID");
        provider.add("screen.anvilcraft.storage.sort.name", "by Display Name");
        provider.add("screen.anvilcraft.storage.order", "Sort Order: Currently %s");
        provider.add("screen.anvilcraft.storage.order.sequential", "Sequential");
        provider.add("screen.anvilcraft.storage.order.reverse", "Reverse");
        provider.add("screen.anvilcraft.storage.nbt", "Should Fold Items with Diff. NBT: Currently %s");
        provider.add("screen.anvilcraft.storage.nbt.unfold", "False");
        provider.add("screen.anvilcraft.storage.nbt.fold", "True");
        provider.add("screen.anvilcraft.storage.capacity.space", "Total Capacity: %1$s/%2$s");
        provider.add("screen.anvilcraft.storage.capacity.types", "Types: %1$s/%2$s");
        provider.add("screen.anvilcraft.storage.category.name", "Name: %s");
        provider.add("screen.anvilcraft.storage.category.mode", "Mode: %s");
        provider.add("screen.anvilcraft.storage.category.mode.unlimited", "Unlimited");
        provider.add("screen.anvilcraft.storage.category.mode.allowlist", "Allow Display");
        provider.add("screen.anvilcraft.storage.category.mode.blocklist", "Block Display");
        provider.add("screen.anvilcraft.storage.category.tooltip", "Left click to move to alternates, right click to pin to top");
        provider.add("screen.anvilcraft.storage.category.add", "Left click when selecting Filter to add custom category");
        provider.add("screen.anvilcraft.storage.category.alternate.removable", "Left click to list, right click to delete this category");
        provider.add("screen.anvilcraft.storage.category.alternate.unremovable", "Left click to list");
        provider.add("screen.anvilcraft.storage.category.setting.title", "Category Setting");
        provider.add("tooltip.anvilcraft.large_crate.0", "Inject 1 Space Overcompressor and");
        provider.add("tooltip.anvilcraft.large_crate.1", "6 Netherite Blocks into the top of");
        provider.add("tooltip.anvilcraft.large_crate.2", "a Large Crate to upgrade it to Shulker Container");
        provider.add("tooltip.anvilcraft.large_crate.3", "This process is irreversible");
        provider.add("tooltip.anvilcraft.shulker_container.0", "Inject more Space Overcompressors into");
        provider.add("tooltip.anvilcraft.shulker_container.1", "Shulker Container to increase its capacity");
        provider.add("tooltip.anvilcraft.shulker_container.2", "This process is irreversible");
        provider.add("tooltip.anvilcraft.shulker_container.3", "Each injected Space Overcompressor doubles");
        provider.add("tooltip.anvilcraft.shulker_container.4", "the type limit and the space per type, up to");
        provider.add("tooltip.anvilcraft.shulker_container.5", "16384 types x 16384 stacks per type (4 upgrades)");
        provider.add("tooltip.anvilcraft.shulker_container.6", "Currently injected times: %s");
        provider.add("tooltip.anvilcraft.shulker_container.6.waiting", "Waiting for syncing");
        provider.add("tooltip.anvilcraft.shulker_container.hyperdimension.0", "Inject 1x Singularity Crystal and");
        provider.add("tooltip.anvilcraft.shulker_container.hyperdimension.1", "16x Hypercube into the top of a Shulker Container");
        provider.add("tooltip.anvilcraft.shulker_container.hyperdimension.2", "to upgrade it into a Hyperdimension Storage Station");
        provider.add("tooltip.anvilcraft.shulker_container.hyperdimension.3", "This process is irreversible");

        provider.add("tooltip.anvilcraft.waiting", "Waiting for syncing");
        provider.add("tooltip.anvilcraft.creative_crate.item", "Item:");
    }
}
