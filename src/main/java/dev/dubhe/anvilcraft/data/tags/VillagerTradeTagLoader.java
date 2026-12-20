package dev.dubhe.anvilcraft.data.tags;

import dev.anvilcraft.lib.v2.registrum.providers.RegistrumTagsProvider;
import dev.dubhe.anvilcraft.init.entity.ModVillagerTradeTags;
import dev.dubhe.anvilcraft.init.entity.ModVillagerTrades;
import net.minecraft.world.item.trading.VillagerTrade;

public class VillagerTradeTagLoader {
    public static void init(RegistrumTagsProvider<VillagerTrade> provider) {
        provider.rawBuilder(ModVillagerTradeTags.JEWELER_LEVEL_1)
            .addElement(ModVillagerTrades.AMETHYST_SHARD_FOR_EMERALD.identifier())
            .addElement(ModVillagerTrades.EMERALD_FOR_TINTED_GLASS.identifier());
        provider.rawBuilder(ModVillagerTradeTags.JEWELER_LEVEL_2)
            .addElement(ModVillagerTrades.SEA_LANTERN_FOR_EMERALD.identifier())
            .addElement(ModVillagerTrades.AMBER_FOR_EMERALD.identifier());

        // 配方查看器需要枚举三级和四级的固定交易，AbstractVillagerMixin 会在随机抽取前排除它们。
        provider.rawBuilder(ModVillagerTradeTags.JEWELER_LEVEL_3)
            .addElement(ModVillagerTrades.TOPAZ_BLOCK_FOR_EMERALD.identifier())
            .addElement(ModVillagerTrades.SAPPHIRE_BLOCK_FOR_EMERALD.identifier())
            .addElement(ModVillagerTrades.RUBY_BLOCK_FOR_EMERALD.identifier())
            .addElement(ModVillagerTrades.EMERALD_FOR_ROYAL_STEEL_TEMPLATE.identifier());
        provider.rawBuilder(ModVillagerTradeTags.JEWELER_LEVEL_4)
            .addElement(ModVillagerTrades.MOB_AMBER_FOR_EMERALD.identifier())
            .addElement(ModVillagerTrades.RESENTFUL_AMBER_FOR_EMERALD.identifier())
            .addElement(ModVillagerTrades.NAUTILUS_SHELL_FOR_EMERALD.identifier());

        provider.rawBuilder(ModVillagerTradeTags.JEWELER_LEVEL_5)
            .addElement(ModVillagerTrades.EMERALD_FOR_GEODE.identifier())
            .addElement(ModVillagerTrades.EMERALD_FOR_AMULET_BOX.identifier());
    }
}
