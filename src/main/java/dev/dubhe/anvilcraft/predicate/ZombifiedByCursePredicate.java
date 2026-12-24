package dev.dubhe.anvilcraft.predicate;

import com.mojang.serialization.MapCodec;
import dev.dubhe.anvilcraft.init.ModDataAttachments;
import dev.dubhe.anvilcraft.init.entity.ModEntitySubPredicates;
import net.minecraft.advancements.criterion.EntitySubPredicate;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/// 直接读取实体的诅咒转化标记，避免掉落条件依赖附件的存档格式。
public record ZombifiedByCursePredicate() implements EntitySubPredicate {
    public static final MapCodec<ZombifiedByCursePredicate> CODEC = MapCodec.unit(ZombifiedByCursePredicate::new);

    @Override
    public MapCodec<ZombifiedByCursePredicate> codec() {
        return ModEntitySubPredicates.ZOMBIFIED_BY_CURSE.get();
    }

    @Override
    public boolean matches(Entity entity, ServerLevel level, @Nullable Vec3 position) {
        return entity.getExistingData(ModDataAttachments.ZOMBIFICATED_BY_CURSE).orElse(false);
    }
}
