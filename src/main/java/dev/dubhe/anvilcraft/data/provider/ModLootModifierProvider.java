package dev.dubhe.anvilcraft.data.provider;

import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.loot.modifiers.DisintegrationLootModifier;
import dev.dubhe.anvilcraft.loot.modifiers.SmeltingLootModifier;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.common.data.GlobalLootModifierProvider;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;

public class ModLootModifierProvider extends GlobalLootModifierProvider {
    public ModLootModifierProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output.withModId(AnvilCraft.MOD_ID), registries);
    }

    @Override
    protected void start() {
        this.add(
            "smelting_loot_modifier",
            new SmeltingLootModifier(Optional.empty(), 0)
        );
        this.add(
            "disintegration_loot_modifier",
            new DisintegrationLootModifier(Optional.empty(), 0)
        );
    }
}
