package dev.dubhe.anvilcraft.data.lang;

import dev.anvilcraft.lib.v2.registrum.providers.RegistrumLangProvider;

public class ToolPropertyLang {
    // 禁用行长警告"""
    public static void init(RegistrumLangProvider provider) {
        provider.add("tooltip.anvilcraft.property.fire_reforging", "Reforging: mending in fire or lava");
        provider.add("tooltip.anvilcraft.property.multiphase", "Multiphase: hold [%1$s] to open the wheel, scroll to switch between states and phases");
        provider.add("tooltip.anvilcraft.property.multiphase.name.0", "α");
        provider.add("tooltip.anvilcraft.property.multiphase.name.1", "β");
        provider.add("tooltip.anvilcraft.property.multiphase.name.2", "γ");
        provider.add("tooltip.anvilcraft.property.multiphase.name.3", "δ");
        provider.add("tooltip.anvilcraft.property.multiphase.suffix.0", "-α");
        provider.add("tooltip.anvilcraft.property.multiphase.suffix.1", "-β");
        provider.add("tooltip.anvilcraft.property.multiphase.suffix.2", "-γ");
        provider.add("tooltip.anvilcraft.property.multiphase.suffix.3", "-δ");
        provider.add("tooltip.anvilcraft.property.protect_containers", "Container Protection [Left Alt]: %1$s");
        provider.add("tooltip.anvilcraft.property.protect_containers.on", "On");
        provider.add("tooltip.anvilcraft.property.protect_containers.off", "Off");
        provider.add("tooltip.anvilcraft.property.merciless", "Merciless: disable all enchantments and convert them into attack damage and mining efficiency");
        provider.add("tooltip.anvilcraft.property.ferocious", "Ferocious: enhance attack damage and mining efficiency based on the level of all enchantments");
        provider.add("tooltip.anvilcraft.property.eternal", "Eternal: unbreakable, immune fire, explode, cactus, even the time and the void");
        provider.add("tooltip.anvilcraft.property.providence", "Providence: has chance to trigger [Hold %s] enchantments multiple times");
        provider.add("tooltip.anvilcraft.property.providence.shifting", "Providence: has chance to trigger (%s) enchantments multiple times");
        provider.add("tooltip.anvilcraft.property.stored_energy", "Remaining Energy: %s");
        provider.add("tooltip.anvilcraft.property.box_contents", "Fullness: %1$d / %2$d");
        provider.add("tooltip.anvilcraft.property.devour_range", "Current Devour Range: %s");
        provider.add("tooltip.anvilcraft.property.devour_range.range_3", "3x3");
        provider.add("tooltip.anvilcraft.property.devour_range.range_5", "5x5");
        provider.add("tooltip.anvilcraft.property.devour_range.range_7", "7x7");
        provider.add("tooltip.anvilcraft.property.devour_range.range_9", "9x9");
        provider.add("tooltip.anvilcraft.property.storage.id", "Storage ID: %s");
        provider.add("tooltip.anvilcraft.property.storage.id.null", "None yet, will create when placing");
    }
    // 启用行长警告"""
}
