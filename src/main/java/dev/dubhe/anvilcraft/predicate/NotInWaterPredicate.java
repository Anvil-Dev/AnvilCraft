package dev.dubhe.anvilcraft.predicate;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.advancements.predicates.entity.EntitySubPredicate;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/// 生物是否不在水里
public record NotInWaterPredicate() implements EntitySubPredicate {
    public static final Codec<NotInWaterPredicate> CODEC = MapCodec.unitCodec(NotInWaterPredicate::new);

    @Override
    public boolean matches(Entity entity, ServerLevel level, @Nullable Vec3 position) {
        return !entity.isInWater();
    }
}
