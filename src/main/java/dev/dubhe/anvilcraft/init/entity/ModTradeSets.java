package dev.dubhe.anvilcraft.init.entity;

import dev.dubhe.anvilcraft.AnvilCraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.trading.TradeSet;
import net.minecraft.world.item.trading.VillagerTrade;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

import java.util.Optional;

public class ModTradeSets {

    public static final ResourceKey<TradeSet> JEWELER_LEVEL_1 = ModTradeSets.key("jeweler/level_1");
    public static final ResourceKey<TradeSet> JEWELER_LEVEL_2 = ModTradeSets.key("jeweler/level_2");
    public static final ResourceKey<TradeSet> JEWELER_LEVEL_3 = ModTradeSets.key("jeweler/level_3");
    public static final ResourceKey<TradeSet> JEWELER_LEVEL_4 = ModTradeSets.key("jeweler/level_4");
    public static final ResourceKey<TradeSet> JEWELER_LEVEL_5 = ModTradeSets.key("jeweler/level_5");

    public static ResourceKey<TradeSet> key(String name) {
        return ResourceKey.create(Registries.TRADE_SET, AnvilCraft.of(name));
    }

    public static void bootstrap(BootstrapContext<TradeSet> context) {
        ModTradeSets.register(context, ModTradeSets.JEWELER_LEVEL_1, ModVillagerTradeTags.JEWELER_LEVEL_1);
        ModTradeSets.register(context, ModTradeSets.JEWELER_LEVEL_2, ModVillagerTradeTags.JEWELER_LEVEL_2);
        ModTradeSets.register(context, ModTradeSets.JEWELER_LEVEL_3, 1, ModVillagerTradeTags.JEWELER_LEVEL_3);
        ModTradeSets.register(context, ModTradeSets.JEWELER_LEVEL_4, 1, ModVillagerTradeTags.JEWELER_LEVEL_4);
        ModTradeSets.register(context, ModTradeSets.JEWELER_LEVEL_5, ModVillagerTradeTags.JEWELER_LEVEL_5);
    }

    private static void register(
        BootstrapContext<TradeSet> context,
        ResourceKey<TradeSet> key,
        TagKey<VillagerTrade> trades
    ) {
        // 原版无重复抽取会在候选耗尽时停止，标签追加的交易也会全部选中。
        ModTradeSets.register(context, key, Integer.MAX_VALUE, trades);
    }

    private static void register(
        BootstrapContext<TradeSet> context,
        ResourceKey<TradeSet> key,
        int count,
        TagKey<VillagerTrade> trades
    ) {
        context.register(key, new TradeSet(
            context.lookup(Registries.VILLAGER_TRADE).getOrThrow(trades),
            ContextIntProviders.exactly(count),
            false,
            Optional.of(key.identifier().withPrefix("trade_set/"))
        ));
    }
}
