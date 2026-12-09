package dev.dubhe.anvilcraft.data.provider.loot;

import dev.dubhe.anvilcraft.init.item.ModItems;
import dev.dubhe.anvilcraft.init.loot.ModLootTables;
import net.minecraft.data.loot.LootTableSubProvider;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

public class AdvancementLootSubProvider implements LootTableSubProvider {
    private final LootTableSubProvider.Context context;

    public AdvancementLootSubProvider(LootTableSubProvider.Context context) {
        this.context = context;
    }

    @Override
    public void run() {
        this.context.accept(
            ModLootTables.ADVANCEMENT_ROOT,
            LootTable.lootTable()
                .withPool(LootPool.lootPool()
                    .setRolls(ContextIntProviders.exactly(1))
                    .add(LootItem.lootTableItem(ModItems.GUIDE_BOOK))));
    }
}
