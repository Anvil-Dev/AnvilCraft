package dev.dubhe.anvilcraft.data.lang;

import dev.anvilcraft.lib.v2.registrum.providers.RegistrumLangProvider;
import dev.dubhe.anvilcraft.api.tooltip.ItemTooltipManager;

public class ItemTooltipLang {
    @SuppressWarnings("checkstyle:LineLength")
    public static void init(RegistrumLangProvider provider) {
        ItemTooltipManager.getNormalMap().forEach(
            (item, s) -> provider.add(ItemTooltipManager.getTranslationKey(item), s));
        ItemTooltipManager.getShiftMap().forEach(
            (item, s) -> provider.add(ItemTooltipManager.getTranslationKeyShift(item), s));
        provider.add("tooltip.anvilcraft.item.reinforced_concrete", "Creeper proof");
        provider.add("tooltip.anvilcraft.item.recipe.processing.chance", "%1$s%% Chance");
        provider.add("tooltip.anvilcraft.item.resin_block.resentment", "Resentment: %s%%");

        provider.add("tooltip.anvilcraft.item.structure_tool.line_1", "Developer tool");
        provider.add("tooltip.anvilcraft.item.structure_tool.line_2", "Right click to select an area for multiblock recipe");
        provider.add("tooltip.anvilcraft.item.structure_tool.line_3", "Blocks in the area will be the input of recipe");
        provider.add("tooltip.anvilcraft.item.structure_tool.min_pos", "Min: x: %1$d, y: %2$d, z: %3$d");
        provider.add("tooltip.anvilcraft.item.structure_tool.max_pos", "Max: x: %1$d, y: %2$d, z: %3$d");
        provider.add("tooltip.anvilcraft.item.structure_tool.size", "Size: x: %1$d, y: %2$d, z: %3$d");
        provider.add(
            "tooltip.anvilcraft.item.structure_tool.shift_to_clear",
            "Shift + right click to clear selected area"
        );
        provider.add("tooltip.anvilcraft.item.structure_tool.data_removed", "Cleared selected area");
        provider.add("tooltip.anvilcraft.item.structure_tool.must_cube", "The selected area must be a cube");
        provider.add(
            "tooltip.anvilcraft.item.structure_tool.must_odd",
            "The side length of the selected area must be odd and cannot exceed 15"
        );
        provider.add(
            "tooltip.anvilcraft.item.structure_tool.inconsistent_size",
            "The size of input pattern must be same as output pattern"
        );
        provider.add("tooltip.anvilcraft.item.structure_tool.click_to_copy", "Click to copy");
        provider.add("tooltip.anvilcraft.item.disk.store", "Right click block to copy its setting");
        provider.add("tooltip.anvilcraft.item.disk.clear", "Shift + Right click to clear data stored");
        provider.add("tooltip.anvilcraft.heliostats.adjacent_heliostats", "Adjacent heliostats detected.");

        provider.add("tooltip.anvilcraft.fe_collector.low_energy", "Insufficient FE");
        provider.add("tooltip.anvilcraft.fe_collector.title", "Forge Energy");
        provider.add("tooltip.anvilcraft.fe_collector.energy", "  %d/%d kFE");

        provider.add("tooltip.anvilcraft.power_converter.fe_stored", "Forge Energy");
        provider.add("tooltip.anvilcraft.power_converter.fe_stored.value", "  %d/%d kFE");


        provider.add("tooltip.anvilcraft.item.amulet_box.fullness", "Fullness: %1$d / %2$d");

        provider.add("tooltip.anvilcraft.press_key", "Hold %s for more information");



        provider.add("tooltip.anvilcraft.thought", "Press [%s] for more info");

        provider.add("tooltip.anvilcraft.item_count", "%s x%s");
        provider.add("tooltip.anvilcraft.count", " x%s");
        provider.add("tooltip.anvilcraft.indented", "  %s");
        provider.add("tooltip.anvilcraft.fluid_tank.fluid.value", "  %s %s");
        provider.add("tooltip.anvilcraft.comrade_amulet.player", "· %s");
        provider.add("tooltip.anvilcraft.resin_block.mob", "- %s");
        provider.add("tooltip.anvilcraft.thought.progress", "[%s%s]");
        provider.add("tooltip.anvilcraft.key", "[%s]");

        // Structure Disk
        provider.add("item.anvilcraft.structure_disk.structure", "Structure: %s");
        provider.add("item.anvilcraft.structure_disk.size", "Size: %s x %s x %s");
        provider.add("item.anvilcraft.structure_disk.fit_placer", "✓ Can be placed by Smart Block Placer");
        provider.add(
            "item.anvilcraft.structure_disk.targets_out_of_range",
            "✗ Placement targets exceed the Smart Block Placer's 5×5×5 range"
        );

        // Hyperdimension Terminal
        provider.add(
            "item.anvilcraft.hyperdimension_terminal.bound",
            "Bound to a Hyperdimension Storage Station"
        );
        provider.add(
            "item.anvilcraft.hyperdimension_terminal.unbound",
            "Right-click a Hyperdimension Storage Station to bind"
        );
    }
}
