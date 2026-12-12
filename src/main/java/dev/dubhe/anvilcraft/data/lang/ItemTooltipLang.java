package dev.dubhe.anvilcraft.data.lang;

import dev.anvilcraft.lib.v2.registrum.providers.RegistrumLangProvider;
import dev.dubhe.anvilcraft.api.tooltip.ItemTooltipManager;

public class ItemTooltipLang {
    public static void init(RegistrumLangProvider provider) {
        ItemTooltipEntries.normal().forEach((item, text) -> provider.add(ItemTooltipManager.getTranslationKey(item), text));
        ItemTooltipEntries.details().forEach((item, text) -> provider.add(ItemTooltipManager.getTranslationKeyShift(item), text));
        provider.add("tooltip.anvilcraft.item.lens.royal",
            "Royal (cyan): drops raw ore blocks instead of raw materials, including Core Shard Ore and Void Stone");
        provider.add("tooltip.anvilcraft.item.lens.frost",
            "Frost (light blue): drops Experience Gems instead of ores, 10%% chance per mined block; Core Shard Ore and Void"
                + " Stone also convert to EXP");
        provider.add("tooltip.anvilcraft.item.lens.ember",
            "Ember (yellow): drops smelted results directly; Core Shard Ore and Void Stone have no smelted form and remain unchanged");
        provider.add("tooltip.anvilcraft.item.reinforced_concrete", "Creeper proof");
        provider.add("tooltip.anvilcraft.item.recipe.processing.chance", "%1$s%% Chance");
        provider.add("tooltip.anvilcraft.item.resin_block.resentment", "Resentment: %s%%");
        provider.add("tooltip.anvilcraft.creative_container.content", "Content: %s");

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

        provider.add("item.anvilcraft.ionocraft_backpack.flight_time", "Remaining Flight Time: %sm %ss");

        provider.add("tooltip.anvilcraft.press_key", "Hold %s for more information");
        provider.add("tooltip.anvilcraft.key", "[%s]");

        provider.add(
            "tooltip.anvilcraft.pill_box",
            "Store pills, right-click to take one pill each, and press [%s] to use them in the inventory"
        );
        provider.add("tooltip.anvilcraft.heavy_halberd.desc", "Press [%s] to switch modes");

        provider.add("tooltip.anvilcraft.resonator.desc", "Hold [%s] to switch modes. Auto mode supports all tools");
        provider.add("tooltip.anvilcraft.resonator.mining_desc", "Hold [%s] to change modes. Auto mode supports all tools and can “resonance‑mine” most blocks when holding right‑click");

        provider.add("tooltip.anvilcraft.comrade_amulet.player", "· %s");
        provider.add("tooltip.anvilcraft.thought", "Press [%s] for more info");
    }
}
