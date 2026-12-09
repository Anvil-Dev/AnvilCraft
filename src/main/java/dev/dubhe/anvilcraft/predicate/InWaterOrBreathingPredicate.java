package dev.dubhe.anvilcraft.predicate;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import dev.dubhe.anvilcraft.item.EquipmentAbilities;
import net.minecraft.advancements.predicates.entity.EntitySubPredicate;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/// 生物是否在水里或戴着能呼吸的头盔
public record InWaterOrBreathingPredicate() implements EntitySubPredicate {
    public static final Codec<InWaterOrBreathingPredicate> CODEC = MapCodec.unitCodec(InWaterOrBreathingPredicate::new);

    @Override
    public boolean matches(Entity entity, ServerLevel level, @Nullable Vec3 position) {
        return entity.isInWater()
            || (entity instanceof LivingEntity living && EquipmentAbilities.canBreathe(living));
    }
}
