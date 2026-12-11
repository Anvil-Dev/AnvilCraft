package dev.dubhe.anvilcraft.data.recipe;

import dev.anvilcraft.lib.v2.registrum.providers.generators.RegistrumRecipeProvider;
import dev.anvilcraft.lib.v2.util.predicate.BlockStatePredicate;
import dev.dubhe.anvilcraft.init.block.ModBlocks;
import dev.dubhe.anvilcraft.recipe.anvil.wrap.BlockSmearRecipe;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.component.BlockTransformer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.component.BlockTransformers;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.GrindstoneBlock;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.levelgen.blockpredicates.MatchingBlocksPredicate;
import net.minecraft.world.level.levelgen.feature.stateproviders.CopyPropertiesProvider;
import net.minecraft.world.level.levelgen.feature.stateproviders.RuleBasedStateProvider;
import net.minecraft.world.level.levelgen.feature.stateproviders.SimpleStateProvider;
import net.neoforged.neoforge.common.Tags;

import java.util.function.BiConsumer;

public class BlockSmearRecipeLoader {
    public static void init(RegistrumRecipeProvider provider) {
        BlockSmearRecipe.builder()
            .input(Blocks.MOSS_BLOCK)
            .input(provider.getRegistries().lookup(Registries.BLOCK), Tags.BlockItems.COBBLESTONES_NORMAL.block())
            .result(Blocks.MOSSY_COBBLESTONE)
            .save(provider);
        blockSmear(provider, Blocks.MOSS_BLOCK, Blocks.STONE_BRICKS, Blocks.MOSSY_STONE_BRICKS);

        var transformers = provider.getRegistries().lookup(Registries.BLOCK_TRANSFORMER);
        forEachBlockTransform(
            transformers,
            BlockTransformers.HONEYCOMB,
            SoundEvents.HONEYCOMB_WAX_ON,
            (from, to) -> blockSmear(provider, Blocks.HONEYCOMB_BLOCK, from, to)
        );

        /// 倒置的砂轮（挂在方块下方）可以打磨下方的铜类方块和原木：去蜡、去锈、去皮。
        BlockStatePredicate invertedGrindstone = BlockStatePredicate.builder()
            .of(
                Blocks.GRINDSTONE,
                ModBlocks.EMBER_GRINDSTONE.get(),
                ModBlocks.FROST_GRINDSTONE.get(),
                ModBlocks.ROYAL_GRINDSTONE.get(),
                ModBlocks.TRANSCENDENCE_GRINDSTONE.get()
            )
            .with(GrindstoneBlock.FACE, AttachFace.CEILING)
            .build();

        forEachBlockTransform(
            transformers,
            BlockTransformers.AXE,
            SoundEvents.AXE_WAX_OFF,
            (from, to) -> blockSmear(provider, invertedGrindstone, from, to, "dewax")
        );
        forEachBlockTransform(
            transformers,
            BlockTransformers.AXE,
            SoundEvents.AXE_SCRAPE,
            (from, to) -> blockSmear(provider, invertedGrindstone, from, to, "deoxidize")
        );
        forEachBlockTransform(
            transformers,
            BlockTransformers.AXE,
            SoundEvents.AXE_STRIP,
            (from, to) -> blockSmear(provider, invertedGrindstone, from, to, "strip")
        );
    }

    private static void forEachBlockTransform(
        HolderGetter<BlockTransformer> transformers,
        ResourceKey<BlockTransformer> transformerKey,
        Holder<SoundEvent> targetSound,
        BiConsumer<Block, Block> consumer
    ) {
        for (BlockTransformer.BlockTransformData data : transformers.getOrThrow(transformerKey).value().transforms()) {
            if (data.sound().filter(sound -> sound.equals(targetSound)).isEmpty()) {
                continue;
            }
            if (!(data.blockStateProvider().value() instanceof RuleBasedStateProvider ruleProvider)) {
                continue;
            }
            for (RuleBasedStateProvider.Rule rule : ruleProvider.rules()) {
                if (!(rule.ifTrue() instanceof MatchingBlocksPredicate matchingBlocks)) {
                    continue;
                }
                Block targetBlock = switch (rule.then().value()) {
                    case CopyPropertiesProvider copy when copy.source().value() instanceof SimpleStateProvider simple -> {
                        yield simple.state().getBlock();
                    }
                    case SimpleStateProvider simple -> simple.state().getBlock();
                    default -> null;
                };
                if (targetBlock == null) {
                    continue;
                }
                for (Holder<Block> holder : matchingBlocks.blocks) {
                    consumer.accept(holder.value(), targetBlock);
                }
            }
        }
    }

    private static void blockSmear(RegistrumRecipeProvider provider, Block block1, Block block2, Block result) {
        BlockSmearRecipe.builder().input(block1).input(block2).result(result).save(provider);
    }

    private static void blockSmear(
        RegistrumRecipeProvider provider,
        BlockStatePredicate input1,
        Block input2,
        Block result,
        String suffix
    ) {
        String id = BuiltInRegistries.BLOCK.getKey(result).getPath() + "_" + suffix;
        BlockSmearRecipe.builder().input(input1).input(input2).result(result).save(provider, id);
    }
}
