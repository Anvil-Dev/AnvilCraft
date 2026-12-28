package dev.dubhe.anvilcraft.data.lang;

import dev.anvilcraft.lib.v2.registrum.providers.RegistrumLangProvider;

public class OtherLang {
    public static void init(RegistrumLangProvider provider) {
        provider.add("map.anvilcraft.overseer.loaded", "Overseer: loaded");
        provider.add("map.anvilcraft.overseer.show", "Show Overseer Chunks");
        provider.add("map.anvilcraft.overseer.hide", "Hide Overseer Chunks");
        provider.add("map.anvilcraft.overseer.random_tick", "Random ticks");
        provider.add("map.anvilcraft.overseer.no_random_tick", "No random ticks");
        provider.add("map.anvilcraft.overseer.fire_spread", "Fire spread");
        provider.add("map.anvilcraft.overseer.natural_spawn", "Natural spawning");
        provider.add("map.anvilcraft.overseer.spawner_spawn", "Spawner spawning");

        provider.add("anvilcraft.music.mun.above_the_mun_dust", "Above the Mun Dust");
        provider.add("anvilcraft.music.mun.far_side_glow", "Far Side Glow");
        provider.add("anvilcraft.music.mun.beyond_the_horizon", "Beyond the Horizon");
        provider.add("anvilcraft.music.mun.munlight", "Munlight");
        provider.add("sound.anvilcraft.music.mun.above_the_mun_dust", "Above the Mun Dust");
        provider.add("sound.anvilcraft.music.mun.far_side_glow", "Far Side Glow");
        provider.add("sound.anvilcraft.music.mun.beyond_the_horizon", "Beyond the Horizon");
        provider.add("sound.anvilcraft.music.mun.munlight", "Munlight");
        provider.add("subtitles.anvilcraft.auto_enchanting_table.use", "Auto Enchanting Table used");
        provider.add("tooltip.anvilcraft.auto_enchanting_table.jade.working_progress", "Enchanting Progress: %s");
        provider.add("item.anvilcraft.inherent_enchantment.tooltip", "Inherent enchantments:");
        provider.add(
            "item.anvilcraft.amethyst_pickaxe.tooltip", "Stone pickaxe quality, can mine iron ore, not diamonds!");
        provider.add("item.anvilcraft.comrade_amulet.tooltip", "Signed players:");

        provider.add("item.anvilcraft.geode.find", "Suspected amethyst geode, located %s");
        provider.add("item.anvilcraft.disk.stored_from", "Stored from: %s");
        provider.add("tooltip.anvilcraft.spectral_slingshot.clear", "[Shift+Right-click] to clear the spectral weapon");
        provider.add("tooltip.anvilcraft.spectral_slingshot.current", "Current spectral weapon: %s");

        provider.add("entity.anvilcraft.villager.jeweler", "Jeweler");
        provider.add("attribute.name.anvilcraft.pocket_count", "Pocket Count");

        provider.add("pack.anvilcraft.builtin_pack", "AnvilCraft Builtin ResourcePack");
        provider.add("pack.anvilcraft.builtin_data_pack", "AnvilCraft Builtin DataPack");
        provider.add("pack.anvilcraft.transparent_cauldron.description", "Transparent Cauldron");
        provider.add("pack.anvilcraft.old_resonator_heavy_halberd.description", "Old Resonator & Heavy Halberd");
        provider.add("pack.anvilcraft.first_ancient_debris.description", "First Ancient Debris");

        // 原版没有维度名的翻译键，这里补齐矿物涌泉等界面需要展示的维度
        provider.add("dimension.anvilcraft.mun", "Mun");
        provider.add("dimension.minecraft.overworld", "Overworld");
        provider.add("dimension.minecraft.the_nether", "The Nether");
        provider.add("dimension.minecraft.the_end", "The End");

        provider.add("message.anvilcraft.copied_to_clipboard", "Copied to clipboard");
        provider.add("message.anvilcraft.code_gen_filed", "Code generation failed");
        provider.add(
            "message.anvilcraft.code_gen_check",
            "Please check if the selected area is a cube and if the output slot has items.");
        provider.add("message.anvilcraft.no_file_selected", "No file path selected");
        provider.add("message.anvilcraft.file_save_failed", "An issue occurred while saving file %1$s, %2$s");
        provider.add("message.anvilcraft.file_saved", "File saved to %s");
        provider.add("message.anvilcraft.disk.data_applied", "Applied setting stored in disk to block");
        provider.add("message.anvilcraft.disk.data_incompatible", "This block is incompatible with data stored in disk");
        provider.add("message.anvilcraft.disk.data_cleared", "Cleared data stored in disk");
        provider.add("message.anvilcraft.disk.data_stored", "Stored setting of block into disk");
        provider.add("message.anvilcraft.chute.cannot_place", "Chute cannot face this direction");
        provider.add("message.anvilcraft.structure_scanner.no_disk", "Please insert a structure disk to save the structure!");
        provider.add("message.anvilcraft.structure_scanner.output_not_empty", "Output slot is not empty, please take the item first!");

        // Structure Disk tooltips
        provider.add("item.anvilcraft.structure_disk.structure", "Structure: %s");
        provider.add("item.anvilcraft.structure_disk.size", "Size: %s");
        provider.add("item.anvilcraft.structure_disk.fit_placer", "✓ Can be placed by Smart Block Placer");
        provider.add(
            "item.anvilcraft.structure_disk.targets_out_of_range",
            "✗ Placement targets exceed the Smart Block Placer's 5×5×5 range"
        );

        provider.add("book.anvilcraft.material_list.missing_header", "Missing:");

        provider.add("enchantment.anvilcraft.beheading", "Beheading");
        provider.add("enchantment.anvilcraft.felling", "Felling");
        provider.add("enchantment.anvilcraft.harvest", "Harvest");
        provider.add("enchantment.anvilcraft.smelting", "Smelting");
        provider.add("enchantment.anvilcraft.disintegration", "Disintegration");
        provider.add("subtitles.anvilcraft.plasma_jet", "Plasma Jet roaring");
        provider.add("subtitles.anvilcraft.plasma_jet_lava", "Plasma Jet burst");
        provider.add("subtitles.anvilcraft.burning_heater", "Burning Heater crackled");
        provider.add("subtitles.anvilcraft.giant_anvil_land", "Giant Anvil landed");
        provider.add("subtitles.anvilcraft.giant_anvil_shock", "Giant Anvil shockwave");
        provider.add("subtitles.anvilcraft.giant_anvil_resin_shock", "Giant Anvil resin shock");
        provider.add("subtitles.anvilcraft.tesla_tower_strike", "Tesla Tower strikes");
        provider.add("subtitles.anvilcraft.smart_block_placer_extend", "Smart Block Placer extended");
        provider.add("subtitles.anvilcraft.smart_block_placer_retract", "Smart Block Placer retracted");
        provider.add("subtitles.anvilcraft.anvil_hammer_rotate_block", "Anvil Hammer rotates block");
        provider.add("death.attack.anvilcraft.planetary_collapse", "%1$s was consumed by planetary collapse");
        provider.add("death.attack.anvilcraft.planetary_collapse.player", "%1$s was caught in a planetary collapse while escaping %2$s");
        provider.add("death.attack.anvilcraft.star_contact",
            "%1$s is now part of the corona");
        provider.add("death.attack.anvilcraft.star_contact.player", "%1$s became part of the corona while fleeing %2$s");
        provider.add("death.attack.anvilcraft.planet_contact",
            "%1$s discovered the Roche limit, in pieces");
        provider.add("death.attack.anvilcraft.planet_contact.player", "%1$s crossed the Roche limit while escaping %2$s");
        provider.add("death.attack.anvilcraft.black_hole_contact",
            "%1$s thought they could outrun light");
        provider.add("death.attack.anvilcraft.black_hole_contact.player", "%1$s fell into a black hole while fleeing %2$s");
        provider.add("death.attack.anvilcraft.laser", "%1$s was pierced by laser");
        provider.add("death.attack.anvilcraft.laser.player", "%1$s was pierced by a laser while fighting %2$s");
        provider.add("death.attack.anvilcraft.laser.item", "%1$s was shot by %2$s using %3$s");
        provider.add("death.attack.anvilcraft.gamma_laser", "%1$s want to be Hulk, but he's not Bruce Banner.");
        provider.add("death.attack.anvilcraft.gamma_laser.player", "%1$s was driven into a gamma laser by %2$s");
        provider.add("death.attack.anvilcraft.lost_in_time", "%1$s was lost in the river of time");
        provider.add("death.attack.anvilcraft.lost_in_time.player", "%1$s got lost in the river of time while fleeing %2$s");
        provider.add("death.attack.anvilcraft.lost_in_time.item", "%1$s was cast into the river of time by %2$s using %3$s");
        provider.add("death.attack.anvilcraft.heater_burn", "%1$s was well done by the heater");
        provider.add("death.attack.anvilcraft.heater_burn.player", "%1$s was cooked on a heater while escaping %2$s");
        provider.add("death.attack.anvilcraft.redhot_block", "%1$s was scorched by a scorching-hot block");
        provider.add("death.attack.anvilcraft.redhot_block.player", "%1$s stepped into the danger zone thanks to %2$s");
        provider.add("death.attack.anvilcraft.falling_giant_anvil", "%1$s died due to systemic resonance caused by ground vibrations");
        provider.add("death.attack.anvilcraft.falling_giant_anvil.player", "%1$s was shaken to death by a giant anvil while fighting %2$s");
        provider.add("death.attack.anvilcraft.plasma_jet", "%1$s tried to high-five the plasma jets. They did not high-five back.");
        provider.add("death.attack.anvilcraft.plasma_jet.player", "%1$s ran into a plasma jet while fleeing %2$s");

        provider.add("item.anvilcraft.pill.tooltip",
            "Pills made together with potion to achieve corresponding effects, can be taken quickly");

        provider.add("block.anvilcraft.infinite_collector.placement_too_close_to_another", "Ranges overlap with another collector");
        provider.add("block.anvilcraft.celestial_forging_anvil_amplifier.need_anvil_corner",
            "Must be placed on the corner of a Celestial Forging Anvil");
        provider.add("message.anvilcraft.disk.extreme_body_requires_crystal",
            "Extreme celestial body data can only be stored using singularity crystals.");

        provider.add("subtitles.anvilcraft.quenched_out", "Quenched out");

        provider.add("component_content.anvilcraft.mod_name.unknown", "Unknown <%s>");
        provider.add("component_content.anvilcraft.mod_name.minecraft", "Minecraft");
        provider.add("component_content.anvilcraft.mod_name.anvilcraft", "AnvilCraft");
    }
}
