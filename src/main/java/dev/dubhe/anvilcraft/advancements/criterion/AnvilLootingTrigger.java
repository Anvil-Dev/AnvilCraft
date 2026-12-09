package dev.dubhe.anvilcraft.advancements.criterion;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.dubhe.anvilcraft.init.ModCriterionTriggers;
import net.minecraft.advancements.predicates.entity.EntityPredicate;
import net.minecraft.advancements.triggers.Criterion;
import net.minecraft.advancements.triggers.SimpleCriterionTrigger;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

import java.util.Optional;

public class AnvilLootingTrigger extends SimpleCriterionTrigger<AnvilLootingTrigger.TriggerInstance> {
    @Override
    public Codec<TriggerInstance> codec() {
        return TriggerInstance.CODEC;
    }

    public void trigger(ServerPlayer player, Entity entity) {
        LootContext context = EntityPredicate.createContext(player, entity);
        this.trigger(player, instance -> instance.matches(context));
    }

    public record TriggerInstance(
        Optional<Holder<LootItemCondition>> player, Optional<Holder<LootItemCondition>> entity
    ) implements SimpleInstance {
        public static final Codec<TriggerInstance> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            LootItemCondition.CODEC.optionalFieldOf("player").forGetter(TriggerInstance::player),
            LootItemCondition.CODEC.optionalFieldOf("entity").forGetter(TriggerInstance::entity)
        ).apply(instance, TriggerInstance::new));

        public static Criterion<TriggerInstance> looting() {
            return ModCriterionTriggers.ANVIL_LOOTING.get().createCriterion(
                new TriggerInstance(Optional.empty(), Optional.empty())
            );
        }

        public static Criterion<TriggerInstance> looting(HolderGetter<EntityType<?>> lookup, EntityType<?> entityType) {
            return ModCriterionTriggers.ANVIL_LOOTING.get().createCriterion(
                new TriggerInstance(
                    Optional.empty(),
                    Optional.of(EntityPredicate.wrap(EntityPredicate.Builder.entity().of(lookup, entityType).build())))
            );
        }

        public boolean matches(LootContext lootContext) {
            return this.entity.map(condition -> condition.value().test(lootContext)).orElse(true);
        }
    }
}
