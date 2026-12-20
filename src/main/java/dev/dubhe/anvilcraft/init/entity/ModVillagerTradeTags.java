package dev.dubhe.anvilcraft.init.entity;

import dev.dubhe.anvilcraft.AnvilCraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.trading.VillagerTrade;

public class ModVillagerTradeTags {
    public static final TagKey<VillagerTrade> JEWELER_LEVEL_1 = ModVillagerTradeTags.bind("jeweler/level_1");
    public static final TagKey<VillagerTrade> JEWELER_LEVEL_2 = ModVillagerTradeTags.bind("jeweler/level_2");
    public static final TagKey<VillagerTrade> JEWELER_LEVEL_3 = ModVillagerTradeTags.bind("jeweler/level_3");
    public static final TagKey<VillagerTrade> JEWELER_LEVEL_4 = ModVillagerTradeTags.bind("jeweler/level_4");
    public static final TagKey<VillagerTrade> JEWELER_LEVEL_5 = ModVillagerTradeTags.bind("jeweler/level_5");

    private static TagKey<VillagerTrade> bind(String id) {
        return TagKey.create(Registries.VILLAGER_TRADE, AnvilCraft.of(id));
    }
}
