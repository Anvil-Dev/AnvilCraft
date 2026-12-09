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

public class PlayerKilledEntityByAnvilHammerTrigger extends SimpleCriterionTrigger<PlayerKilledEntityByAnvilHammerTrigger.TriggerInstance> {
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
    ) implements SimpleCriterionTrigger.SimpleInstance {
        public static final Codec<TriggerInstance> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            LootItemCondition.CODEC.optionalFieldOf("player").forGetter(TriggerInstance::player),
            LootItemCondition.CODEC.optionalFieldOf("entity").forGetter(TriggerInstance::entity)
        ).apply(instance, TriggerInstance::new));

        public static Criterion<TriggerInstance> killedEntity(HolderGetter<EntityType<?>> lookup, EntityType<?> type) {
            return ModCriterionTriggers.PLAYER_KILLED_ENTITY_BY_ANVIL_HAMMER.get().createCriterion(
                new TriggerInstance(Optional.empty(), Optional.of(EntityPredicate.wrap(
                    EntityPredicate.Builder.entity().of(lookup, type)
                )))
            );
        }

        public boolean matches(LootContext context) {
            return this.entity.isEmpty() || this.entity.get().value().test(context);
        }
    }
}
