package dev.dubhe.anvilcraft.init.block;

import dev.dubhe.anvilcraft.AnvilCraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.sounds.BlockSoundSet;

public final class ModBlockSoundSets {
    public static final ResourceKey<BlockSoundSet> GIANT_ANVIL = ResourceKey.create(
        Registries.BLOCK_SOUND_SET,
        AnvilCraft.of("giant_anvil")
    );

    private ModBlockSoundSets() {
    }

    public static void bootstrap(BootstrapContext<BlockSoundSet> context) {
        context.register(ModBlockSoundSets.GIANT_ANVIL, new BlockSoundSet(0.55F, 0.45F, SoundEvents.ANVIL));
    }
}
