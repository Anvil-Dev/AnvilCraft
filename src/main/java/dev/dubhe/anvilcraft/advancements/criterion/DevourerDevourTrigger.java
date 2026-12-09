package dev.dubhe.anvilcraft.advancements.criterion;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.dubhe.anvilcraft.init.ModCriterionTriggers;
import net.minecraft.advancements.triggers.Criterion;
import net.minecraft.advancements.triggers.SimpleCriterionTrigger;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

import java.util.Optional;

public class DevourerDevourTrigger extends SimpleCriterionTrigger<DevourerDevourTrigger.TriggerInstance> {
    @Override
    public Codec<TriggerInstance> codec() {
        return TriggerInstance.CODEC;
    }

    public void trigger(ServerPlayer player, Block block) {
        this.trigger(player, instance -> instance.matches(block));
    }

    public record TriggerInstance(Optional<Holder<LootItemCondition>> player, Optional<BlockPredicate> block) implements SimpleInstance {
        public static final Codec<TriggerInstance> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            LootItemCondition.CODEC.optionalFieldOf("player").forGetter(TriggerInstance::player),
            BlockPredicate.CODEC.optionalFieldOf("block").forGetter(TriggerInstance::block)
        ).apply(instance, TriggerInstance::new));

        public static Criterion<TriggerInstance> devourBlock(Block block) {
            return TriggerInstance.devourBlock(BlockPredicate.Builder.block().of(block));
        }

        public static Criterion<TriggerInstance> devourBlock(BlockPredicate.Builder block) {
            return ModCriterionTriggers.DEVOURER_DEVOUR_BLOCK.get().createCriterion(
                new TriggerInstance(Optional.empty(), Optional.of(block.build()))
            );
        }

        public boolean matches(Block block) {
            return this.block.isEmpty() || this.block.get().test(block);
        }
    }
}
