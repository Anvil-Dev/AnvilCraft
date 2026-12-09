package dev.dubhe.anvilcraft.api.laser;

import dev.dubhe.anvilcraft.init.entity.ModDamageTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public record LaserDamageBehavior() implements ILaserComponent {
    @Override
    public boolean onHitBlock(ILaserComponentOwner owner, Level level, BlockPos blockPos) {
        if (!(level instanceof ServerLevel serverLevel)) return true;
        int strength = LaserStrengthComponent.getStrength(owner);
        if (LaserTypeComponent.isGamma(owner)) {
            GammaLaserEffects.damageEntities(level, owner.getLaserSourcePos(), blockPos, owner.getLaserDirection(), strength);
            return true;
        }
        int damage = Math.min(16, strength - 4);
        if (damage <= 0) return true;
        Direction direction = owner.getLaserDirection();
        AABB bounds = new AABB(
            Vec3.atCenterOf(owner.getLaserOrigin().relative(direction)).add(-0.0625, -0.0625, -0.0625),
            Vec3.atCenterOf(blockPos.relative(direction.getOpposite())).add(0.0625, 0.0625, 0.0625)
        );
        level.getEntities(EntityTypeTest.forClass(LivingEntity.class), bounds, Entity::isAlive)
            .forEach(entity -> entity.hurtServer(serverLevel, ModDamageTypes.laser(level), damage));
        return true;
    }
}
