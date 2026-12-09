package dev.dubhe.anvilcraft.data.provider;

import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.data.provider.loot.AdvancementLootSubProvider;
import dev.dubhe.anvilcraft.data.provider.loot.BeheadingLootSubProvider;
import dev.dubhe.anvilcraft.data.provider.loot.CrabTrapLootSubProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.loot.LootTableProvider;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.neoforged.neoforge.common.data.DatapackBuiltinEntriesProvider;

import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

public final class ModLootTableProvider {
    private ModLootTableProvider() {
    }

    public static DatapackBuiltinEntriesProvider create(
        PackOutput output,
        CompletableFuture<HolderLookup.Provider> worldRegistries,
        CompletableFuture<HolderLookup.Provider> reloadableRegistries
    ) {
        RegistrySetBuilder entries = new RegistrySetBuilder().add(
            Registries.LOOT_TABLE,
            new LootTableProvider(
                Set.of(),
                List.of(
                    new LootTableProvider.SubProviderEntry(CrabTrapLootSubProvider::new, LootContextParamSets.CHEST),
                    new LootTableProvider.SubProviderEntry(AdvancementLootSubProvider::new, LootContextParamSets.ENTITY),
                    new LootTableProvider.SubProviderEntry(BeheadingLootSubProvider::new, LootContextParamSets.ENTITY)
                )
            )
        );
        return DatapackBuiltinEntriesProvider.forReloadableLayer(
            output,
            "AnvilCraft loot tables",
            worldRegistries,
            reloadableRegistries,
            entries,
            Set.of(AnvilCraft.MOD_ID)
        );
    }
}
