package dev.dubhe.anvilcraft.event;

import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.init.item.ModItems;
import dev.dubhe.anvilcraft.loot.functions.CurseLootItemFunction;
import dev.dubhe.anvilcraft.predicate.ZombifiedByCursePredicate;
import net.minecraft.advancements.predicates.entity.EntityPredicate;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.functions.SequenceFunction;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.LootTableLoadEvent;

import java.util.List;
import java.util.Optional;

@EventBusSubscriber(modid = AnvilCraft.MOD_ID)
public class LootTableEventListener {
    /// 战利品表加载事件侦听器
    ///
    /// @param event 战利品表加载事件
    @SubscribeEvent
    public static void lootTable(LootTableLoadEvent event) {
        Identifier id = event.getName();
        LootTable table = event.getTable();
        if (Blocks.BUDDING_AMETHYST.getLootTable().orElseThrow().identifier().equals(id)) {
            table.addPool(new LootPool.Builder()
                .add(LootItem.lootTableItem(ModItems.GEODE))
                .apply(SetItemCountFunction.setCount(ContextIntProviders.exactly(1)))
                .build());
        }
        if (BuiltInLootTables.SPAWN_BONUS_CHEST.identifier().equals(id)) {
            table.addPool(new LootPool.Builder()
                .add(LootItem.lootTableItem(ModItems.GEODE))
                .apply(SetItemCountFunction.setCount(ContextIntProviders.between(3, 6)))
                .build());
        }
        if (BuiltInLootTables.VILLAGE_WEAPONSMITH.identifier().equals(id)) {
            table.addPool(LootPool.lootPool()
                .setRolls(ContextIntProviders.exactly(1))
                .add(LootItem.lootTableItem(ModItems.ROYAL_STEEL_UPGRADE_SMITHING_TEMPLATE)
                    .setWeight(2)
                    .apply(SetItemCountFunction.setCount(ContextIntProviders.exactly(1))))
                .add(LootItem.lootTableItem(ModItems.ROYAL_STEEL_INGOT)
                    .setWeight(3)
                    .apply(SetItemCountFunction.setCount(ContextIntProviders.exactly(1))))
                .add(LootItem.lootTableItem(ModItems.ROYAL_STEEL_NUGGET)
                    .setWeight(10)
                    .apply(SetItemCountFunction.setCount(ContextIntProviders.between(1, 5))))
                .build());
        }
        if (EntityTypes.ZOMBIFIED_PIGLIN.getDefaultLootTable().orElseThrow().identifier().equals(id)) {
            EntityPredicate cursedPiglin = EntityPredicate.Builder.entity()
                .of(event.getRegistries().lookupOrThrow(Registries.ENTITY_TYPE), EntityTypes.ZOMBIFIED_PIGLIN)
                .put(ZombifiedByCursePredicate.CODEC, new ZombifiedByCursePredicate())
                .build();
            Holder<LootItemFunction> convertToCursed = Holder.direct(
                new CurseLootItemFunction(Optional.of(EntityPredicate.wrap(cursedPiglin)))
            );
            table.modifier = Optional.of(
                table.modifier
                    .<Holder<LootItemFunction>>map(existing -> Holder.direct(SequenceFunction.of(List.of(existing, convertToCursed))))
                    .orElse(convertToCursed)
            );
        }
        event.setTable(table);
    }
}
