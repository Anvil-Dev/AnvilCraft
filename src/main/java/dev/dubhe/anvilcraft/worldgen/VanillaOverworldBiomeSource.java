package dev.dubhe.anvilcraft.worldgen;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeGenerationSettings;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterList;
import net.minecraft.world.level.biome.NoiseBiomeResolver;

import java.util.function.BiConsumer;
import java.util.stream.Stream;

/** Vanilla overworld climate layout with access to the original biome data. */
public class VanillaOverworldBiomeSource extends BiomeSource {
    public static final MapCodec<VanillaOverworldBiomeSource> CODEC = RecordCodecBuilder.mapCodec(
        instance -> instance.group(RegistryOps.retrieveGetter(Registries.BIOME))
            .apply(instance, VanillaOverworldBiomeSource::new)
    );

    private final MultiNoiseBiomeSource delegate;

    public VanillaOverworldBiomeSource(HolderGetter<Biome> biomes) {
        MultiNoiseBiomeSourceParameterList parameters = new MultiNoiseBiomeSourceParameterList(
            MultiNoiseBiomeSourceParameterList.Preset.OVERWORLD, biomes
        );
        this.delegate = MultiNoiseBiomeSource.createFromList(parameters.parameters());
    }

    public static BiomeGenerationSettings originalGenerationSettings(Holder<Biome> biome) {
        return biome.value().modifiableBiomeInfo().getOriginalBiomeInfo().generationSettings();
    }

    @Override
    protected MapCodec<? extends BiomeSource> codec() {
        return CODEC;
    }

    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return this.delegate.possibleBiomes().stream();
    }

    @Override
    public NoiseBiomeResolver createResolver(Climate.Sampler sampler) {
        return this.delegate.createResolver(sampler);
    }

    @Override
    public NoiseBiomeResolver createResolverForChunk(
        Climate.Sampler sampler,
        int minQuartX,
        int minQuartY,
        int minQuartZ,
        int quartSizeX,
        int quartSizeY,
        int quartSizeZ
    ) {
        return this.delegate.createResolverForChunk(sampler, minQuartX, minQuartY, minQuartZ, quartSizeX, quartSizeY, quartSizeZ);
    }

    @Override
    public void addDebugInfo(BiConsumer<String, String> info, BlockPos pos, Climate.Sampler sampler) {
        this.delegate.addDebugInfo(info, pos, sampler);
    }
}
