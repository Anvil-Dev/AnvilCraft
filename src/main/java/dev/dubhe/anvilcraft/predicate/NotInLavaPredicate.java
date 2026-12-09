package dev.dubhe.anvilcraft.predicate;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.advancements.predicates.entity.EntitySubPredicate;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/// 生物是否不在岩浆里
public record NotInLavaPredicate() implements EntitySubPredicate {
    public static final Codec<NotInLavaPredicate> CODEC = MapCodec.unitCodec(NotInLavaPredicate::new);

    @Override
    public boolean matches(Entity entity, ServerLevel level, @Nullable Vec3 position) {
        return !entity.isInLava();
    }
}
