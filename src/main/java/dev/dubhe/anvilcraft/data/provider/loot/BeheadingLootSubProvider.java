package dev.dubhe.anvilcraft.data.provider.loot;

import dev.dubhe.anvilcraft.init.enchantment.ModEnchantments;
import dev.dubhe.anvilcraft.init.loot.ModLootTables;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.loot.LootTableSubProvider;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.LevelBasedValue;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.FillPlayerHead;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemKilledByPlayerCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceWithEnchantedBonusCondition;

public class BeheadingLootSubProvider implements LootTableSubProvider {
    private final LootTableSubProvider.Context context;

    public BeheadingLootSubProvider(LootTableSubProvider.Context context) {
        this.context = context;
    }

    @Override
    public void run() {
        this.generateBeheading(
            ModLootTables.BEHEADING_WITHER_SKELETON,
            Items.WITHER_SKELETON_SKULL,
            0.07F,
            0.02F
        );
        this.generateBeheading(
            ModLootTables.BEHEADING_ZOMBIE,
            Items.ZOMBIE_HEAD,
            0.01F,
            0.01F
        );
        this.generateBeheading(
            ModLootTables.BEHEADING_SKELETON,
            Items.SKELETON_SKULL,
            0.01F,
            0.01F
        );
        this.generateBeheading(
            ModLootTables.BEHEADING_CREEPER,
            Items.CREEPER_HEAD,
            0.01F,
            0.01F
        );
        this.generateBeheading(
            ModLootTables.BEHEADING_PIGLIN,
            Items.PIGLIN_HEAD,
            0.01F,
            0.01F
        );
        this.generateBeheading(
            ModLootTables.BEHEADING_ENDER_DRAGON,
            Items.DRAGON_HEAD,
            1.0F,
            0.0F
        );
        this.generateBeheading(
            ModLootTables.BEHEADING_PLAYER,
            Items.PLAYER_HEAD,
            1.0F,
            0.0F,
            FillPlayerHead.fillPlayerHead(LootContext.EntityTarget.THIS)
        );
    }

    public void generateBeheading(
        ResourceKey<LootTable> lootTableKey,
        ItemLike headItem,
        float baseChance,
        float bonusChancePerLevel
    ) {
        this.context.accept(lootTableKey, LootTable.lootTable()
            .withPool(this.generatePool(headItem, baseChance, bonusChancePerLevel))
            .withPool(
                this.generatePool(headItem, baseChance, bonusChancePerLevel)
                    .when(LootItemRandomChanceCondition.randomChance(0.25F)))
            .withPool(
                this.generatePool(headItem, baseChance, bonusChancePerLevel)
                    .when(LootItemRandomChanceCondition.randomChance(0.05F)))
        );
    }

    public void generateBeheading(
        ResourceKey<LootTable> lootTableKey,
        ItemLike headItem,
        float baseChance,
        float bonusChancePerLevel,
        LootItemFunction.Builder extraFunction
    ) {
        this.context.accept(lootTableKey, LootTable.lootTable()
            .withPool(this.generatePool(headItem, baseChance, bonusChancePerLevel, extraFunction))
            .withPool(
                this.generatePool(headItem, baseChance, bonusChancePerLevel, extraFunction)
                    .when(LootItemRandomChanceCondition.randomChance(0.25F)))
            .withPool(
                this.generatePool(headItem, baseChance, bonusChancePerLevel, extraFunction)
                    .when(LootItemRandomChanceCondition.randomChance(0.05F)))
        );
    }

    private LootPool.Builder generatePool(ItemLike headItem, float baseChance, float bonusChancePerLevel) {
        return LootPool.lootPool()
            .add(LootItem.lootTableItem(headItem))
            .when(() -> new LootItemRandomChanceWithEnchantedBonusCondition(
                0.0F,
                LevelBasedValue.perLevel(baseChance, bonusChancePerLevel),
                this.context.lookup(Registries.ENCHANTMENT).getOrThrow(ModEnchantments.BEHEADING_KEY)
            ))
            .when(LootItemKilledByPlayerCondition.killedByPlayer());
    }

    private LootPool.Builder generatePool(
        ItemLike headItem, float baseChance, float bonusChancePerLevel, LootItemFunction.Builder extraFunction
    ) {
        return LootPool.lootPool()
            .add(LootItem.lootTableItem(headItem).apply(extraFunction))
            .when(() -> new LootItemRandomChanceWithEnchantedBonusCondition(
                0.0F,
                LevelBasedValue.perLevel(baseChance, bonusChancePerLevel),
                this.context.lookup(Registries.ENCHANTMENT).getOrThrow(ModEnchantments.BEHEADING_KEY)
            ))
            .when(LootItemKilledByPlayerCondition.killedByPlayer());
    }
}
