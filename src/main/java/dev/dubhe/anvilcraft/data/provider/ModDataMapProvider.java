package dev.dubhe.anvilcraft.data.provider;

import dev.dubhe.anvilcraft.init.block.ModBlocks;
import dev.dubhe.anvilcraft.init.block.ModFluids;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.world.level.block.FireBlock;
import net.neoforged.neoforge.common.data.DataMapProvider;
import net.neoforged.neoforge.registries.datamaps.builtin.Flammable;
import net.neoforged.neoforge.registries.datamaps.builtin.FluidTemperature;
import net.neoforged.neoforge.registries.datamaps.builtin.NeoForgeDataMaps;

import java.util.concurrent.CompletableFuture;

public class ModDataMapProvider extends DataMapProvider {
    public ModDataMapProvider(PackOutput packOutput, CompletableFuture<HolderLookup.Provider> lookupProvider) {
        super(packOutput, lookupProvider);
    }

    @Override
    protected void gather(HolderLookup.Provider provider) {
        Flammable plywood = new Flammable(FireBlock.IGNITE_HARD, FireBlock.BURN_MEDIUM);
        this.builder(NeoForgeDataMaps.FLAMMABLE)
            .add(ModBlocks.PLYWOOD_BLOCK.get().builtInRegistryHolder(), plywood, false)
            .add(ModBlocks.PLYWOOD_STAIRS.get().builtInRegistryHolder(), plywood, false)
            .add(ModBlocks.PLYWOOD_SLAB.get().builtInRegistryHolder(), plywood, false);
        this.builder(NeoForgeDataMaps.FLUID_TEMPERATURES)
            .add(ModFluids.MELT_GEM.key(), new FluidTemperature(1300), false);
    }
}
