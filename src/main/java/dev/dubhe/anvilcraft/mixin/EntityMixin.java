package dev.dubhe.anvilcraft.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.dubhe.anvilcraft.api.entity.IAnvilCraftEntityExtension;
import dev.dubhe.anvilcraft.api.event.AnvilEvent;
import dev.dubhe.anvilcraft.api.event.EntityThroughPortalEvent;
import dev.dubhe.anvilcraft.api.injection.entity.IEntityExtension;
import dev.dubhe.anvilcraft.api.portal.PortalType;
import dev.dubhe.anvilcraft.block.entity.DeflectionRingBlockEntity;
import dev.dubhe.anvilcraft.item.EquipmentAbilities;
import dev.dubhe.anvilcraft.mixin.accessor.PortalProcessorAccessor;
import dev.dubhe.anvilcraft.util.AccelerateManager;
import dev.dubhe.anvilcraft.util.AtmosphereManager;
import dev.dubhe.anvilcraft.util.CompatUtil;
import dev.dubhe.anvilcraft.util.GravityManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PortalProcessor;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.BlockCollisions;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EntityMixin implements IEntityExtension {
    @ModifyVariable(method = {"onInsideBubbleColumn", "onAboveBubbleCol"}, at = @At("HEAD"), argsOnly = true)
    private boolean anvilcraft$sinkInBubbleColumn(boolean downwards) {
        return downwards || (Object) this instanceof Player player && EquipmentAbilities.shouldSinkInFluid(player);
    }

    @Inject(method = "setAirSupply", at = @At("HEAD"), cancellable = true)
    private void anvilcraft$preventBreathingWithoutOxygen(int airSupply, CallbackInfo ci) {
        if ((Object) this instanceof LivingEntity living && EquipmentAbilities.canBreathe(living)
            && airSupply < living.getAirSupply()) {
            ci.cancel();
            return;
        }
        if ((Object) this instanceof LivingEntity living && airSupply > living.getAirSupply()
            && airSupply > 0 && AtmosphereManager.isSuffocating(living)) {
            // 保留窒息伤害后将气息重置为零的行为，阻止水生生物在真空中自行补满气息。
            ci.cancel();
        }
    }

    @Unique
    private final GravityManager.OrbitalMotion anvilcraft$orbitalMotion = new GravityManager.OrbitalMotion();

    @Override
    public GravityManager.OrbitalMotion anvilcraft$getOrbitalMotion() {
        return this.anvilcraft$orbitalMotion;
    }

    @Unique
    public Vec3 anvil$fixedDeltaMovement = Vec3.ZERO;

    @Unique
    public boolean anvil$isDeflected = false;

    @Unique
    private BlockPos anvil$hitDeflectionRing;

    @Unique
    private boolean anvil$isMovementFixed;

    @Unique
    private Vec3 anvil$beforeBoundingMovement = Vec3.ZERO;
    @Unique
    private @Nullable BlockPos anvilcraft$collisionPos;
    @Unique
    private double anvilcraft$normalCollisionSpeed;

    @Shadow
    private Level level;

    @Shadow
    public abstract Vec3 position();

    @Shadow
    public abstract void setPos(Vec3 pos);

    @Shadow
    public abstract void setPos(double x, double y, double z);

    @Shadow
    public abstract double getX();

    @Shadow
    public abstract double getY();

    @Shadow
    public abstract double getZ();

    @Shadow
    public abstract Vec3 getDeltaMovement();

    @Shadow
    public abstract void setPosRaw(double x, double y, double z);

    @Shadow
    public abstract void setBoundingBox(AABB bb);

    @Shadow
    protected abstract AABB makeBoundingBox();

    @Shadow
    public boolean horizontalCollision;

    @Shadow
    public abstract Pose getPose();

    @Shadow
    private Vec3 position;

    @Shadow
    @Nullable
    public PortalProcessor portalProcess;

    @Override
    public boolean anvilcraft$isDeflected() {
        return this.anvil$isDeflected;
    }

    @Override
    public Vec3 anvilcraft$getFixedDeltaMovement() {
        return this.anvil$fixedDeltaMovement;
    }

    @ModifyVariable(method = "move", at = @At("HEAD"), argsOnly = true)
    private Vec3 anvilcraft$applyGravityMovementEffects(Vec3 movement, MoverType type, Vec3 originalMovement) {
        return GravityManager.applyMovementEffects((Entity) (Object) this, type, movement);
    }

    @ModifyVariable(method = "collide", at = @At("HEAD"), argsOnly = true)
    private Vec3 anvilcraft$collideWithVoidFloor(Vec3 movement) {
        return (Object) this instanceof Player player ? EquipmentAbilities.collideWithVoidFloor(player, movement) : movement;
    }

    @Shadow
    protected abstract double getDefaultGravity();

    @WrapOperation(
        method = "applyGravity",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getGravity()D")
    )
    private double anvilcraft$deferOrbitalGravity(Entity entity, Operation<Double> original) {
        return GravityManager.deferVerticalGravity(entity, original.call(entity), this.getDefaultGravity());
    }

    @WrapOperation(
        method = "move(Lnet/minecraft/world/entity/MoverType;Lnet/minecraft/world/phys/Vec3;)V", at = @At(
        value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;setPos(DDD)V", ordinal = 1
    )
    )
    public void anvilcraft$fixFallingBlockEntity(
        Entity instance,
        double x,
        double y,
        double z,
        Operation<Void> original
    ) {
        Vec3 vec3 = new Vec3(x - this.getX(), y - this.getY(), z - this.getZ());
        if (instance instanceof Projectile
            || instance instanceof FallingBlockEntity
            || instance instanceof Player) {
            double movementLengthSqr = vec3.lengthSqr();
            if (!Double.isFinite(movementLengthSqr) || movementLengthSqr <= 0.98 * 0.98) {
                this.anvil$isDeflected = false;
                original.call(instance, x, y, z);
                return;
            }
            Vec3 start = this.anvilcraft$getMovementCenter();
            if (!this.anvilcraft$findDeflectionRing(start, vec3)) {
                this.anvil$isDeflected = false;
                original.call(instance, x, y, z);
                return;
            }
            Vec3 target = this.anvilcraft$getDeflectionTarget();
            Vec3 fixedMovement = target.subtract(this.position());
            original.call(instance, target.x, target.y, target.z);
            this.anvil$isMovementFixed = true;
            this.anvil$fixedDeltaMovement = fixedMovement;
            this.anvil$isDeflected = true;

            return;
        }
        this.anvil$isDeflected = false;
        original.call(instance, x, y, z);
    }

    @WrapOperation(
        method = "move(Lnet/minecraft/world/entity/MoverType;Lnet/minecraft/world/phys/Vec3;)V", at = @At(
        value = "INVOKE", target = "Lnet/minecraft/util/Mth;equal(DD)Z", ordinal = 0
    )
    )
    public boolean anvilcraft$cancelCollision1(double x, double y, Operation<Boolean> original) {
        return this.anvil$isMovementFixed || original.call(x, y);
    }

    @WrapOperation(
        method = "move(Lnet/minecraft/world/entity/MoverType;Lnet/minecraft/world/phys/Vec3;)V", at = @At(
        value = "INVOKE", target = "Lnet/minecraft/util/Mth;equal(DD)Z", ordinal = 1
    )
    )
    public boolean anvilcraft$cancelCollision2(double x, double y, Operation<Boolean> original) {
        return this.anvil$isMovementFixed || original.call(x, y);
    }

    @Inject(
        method = "move(Lnet/minecraft/world/entity/MoverType;Lnet/minecraft/world/phys/Vec3;)V", at = @At(
        value = "INVOKE",
        target = "Lnet/minecraft/world/entity/Entity;setOnGroundWithMovement(ZLnet/minecraft/world/phys/Vec3;)V",
        shift = At.Shift.AFTER
    )
    )
    public void anvilcraft$cancelCollisionBySable(MoverType type, Vec3 pos, CallbackInfo ci) {
        // Sable 的 mixin 执行其碰撞逻辑后，在 setOnGroundWithMovement 方法被调用前覆盖了 horizontalCollision 字段
        // 铁砧在被加速环控制时，此字段会影响铁砧碰撞结果，因此此处重新将其覆盖回去
        if (!CompatUtil.HAS_SABLE.get()) {
            return;
        }
        if (this.anvil$isMovementFixed) {
            this.horizontalCollision = false;
        }
    }

    @WrapOperation(
        method = "move(Lnet/minecraft/world/entity/MoverType;Lnet/minecraft/world/phys/Vec3;)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/Block;"
                     + "updateEntityAfterFallOn(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/world/entity/Entity;)V"
        )
    )
    private void anvilcraft$preserveVerticalSpeedAtDeflectionRing(
        Block block,
        BlockGetter level,
        Entity entity,
        Operation<Void> original
    ) {
        if (!this.anvil$isMovementFixed) original.call(block, level, entity);
    }

    @Inject(method = "setPos(DDD)V", at = @At("HEAD"), cancellable = true)
    public void anvilcraft$changeProjectilePosSetResult(double x, double y, double z, CallbackInfo ci) {
        Entity instance = (Entity) (Object) this;
        if (!(instance instanceof Projectile)) return;
        Vec3 vec3 = new Vec3(x - this.getX(), y - this.getY(), z - this.getZ());
        if (!this.anvilcraft$isProjectileMovement(vec3)) return;
        if (!this.anvilcraft$findDeflectionRing(this.anvilcraft$getMovementCenter(), vec3)) return;
        Vec3 pos = this.anvilcraft$getDeflectionTarget();
        this.setPosRaw(pos.x, pos.y, pos.z);
        this.setBoundingBox(this.makeBoundingBox());
        ci.cancel();
    }

    @Unique
    private boolean anvilcraft$isProjectileMovement(Vec3 movement) {
        double movementLengthSqr = movement.lengthSqr();
        double velocityLengthSqr = this.getDeltaMovement().lengthSqr();
        if (!Double.isFinite(movementLengthSqr)
            || !Double.isFinite(velocityLengthSqr)
            || movementLengthSqr <= 0.98 * 0.98
            || velocityLengthSqr < 1.0E-12) {
            return false;
        }
        double movementLength = Math.sqrt(movementLengthSqr);
        double velocityLength = Math.sqrt(velocityLengthSqr);
        double lengthRatio = movementLength / velocityLength;
        double directionSimilarity = movement.dot(this.getDeltaMovement()) / (movementLength * velocityLength);
        return lengthRatio >= 0.5 && lengthRatio <= 2.0 && directionSimilarity >= 0.95;
    }

    @Unique
    private Vec3 anvilcraft$getMovementCenter() {
        return AccelerateManager.getMovementCenter((Entity) (Object) this);
    }

    @Unique
    private Vec3 anvilcraft$getDeflectionTarget() {
        Entity entity = (Entity) (Object) this;
        return this.anvil$hitDeflectionRing.getCenter().subtract(AccelerateManager.getMovementOffset(entity));
    }

    @Unique
    private boolean anvilcraft$findDeflectionRing(Vec3 start, Vec3 movement) {
        this.anvil$hitDeflectionRing = DeflectionRingBlockEntity.findFirstRing((Entity) (Object) this, start, movement);
        return this.anvil$hitDeflectionRing != null;
    }

    @Inject(method = "move", at = @At("HEAD"))
    public void anvil$recordMovement(
        MoverType type,
        Vec3 pos,
        CallbackInfo ci
    ) {
        this.anvil$isMovementFixed = false;
        this.anvilcraft$collisionPos = null;
        this.anvil$beforeBoundingMovement = this.getDeltaMovement();
    }

    @WrapOperation(
        method = "move",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;collide("
                + "Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;"
        )
    )
    private Vec3 anvilcraft$findCollisionBlock(Entity entity, Vec3 movement, Operation<Vec3> original) {
        Vec3 resolved = original.call(entity, movement);
        if (resolved.equals(movement) || this.level.isClientSide() || !(entity instanceof FallingBlockEntity)
            || entity instanceof IAnvilCraftEntityExtension extension && !extension.anvilcraft$canCollisionCraft()) {
            return resolved;
        }
        final Vec3 velocity = this.anvil$beforeBoundingMovement;
        final double speed = velocity.length();
        AABB box = entity.getBoundingBox();
        // 沿原版轴顺序选择第一个法向速度达标的面，避免擦地遮住同一次移动中撞上的墙。
        for (Direction.Axis axis : (Math.abs(movement.x) < Math.abs(movement.z)
            ? new Direction.Axis[] {Direction.Axis.Y, Direction.Axis.Z, Direction.Axis.X}
            : new Direction.Axis[] {Direction.Axis.Y, Direction.Axis.X, Direction.Axis.Z})) {
            box = box.move(Vec3.ZERO.with(axis, resolved.get(axis)));
            if (movement.get(axis) == resolved.get(axis)) {
                continue;
            }
            Vec3 offset = Vec3.ZERO.with(axis, Math.copySign(1.0E-5, movement.get(axis)));
            var collisions = new BlockCollisions<>(this.level, entity, box.deflate(1.0E-7).move(offset), false,
                (pos, shape) -> pos.immutable());
            if (collisions.hasNext()) {
                double normalSpeed = velocity.get(axis) * Math.signum(movement.get(axis));
                boolean sufficient = AnvilEvent.CollisionBlock.hasSufficientNormalSpeed(speed, normalSpeed);
                if (this.anvilcraft$collisionPos == null || sufficient) {
                    this.anvilcraft$collisionPos = collisions.next();
                    this.anvilcraft$normalCollisionSpeed = normalSpeed;
                }
                if (sufficient) {
                    break;
                }
            }
        }
        return resolved;
    }

    @Inject(method = "move", at = @At("RETURN"))
    public void anvil$collisionCraft(MoverType type, Vec3 movement, CallbackInfo ci) {
        if (!((Object) this instanceof FallingBlockEntity thiz) || thiz.isRemoved()
            || this.anvil$isMovementFixed || this.anvilcraft$collisionPos == null) {
            return;
        }
        NeoForge.EVENT_BUS.post(new AnvilEvent.CollisionBlock(
            this.level, this.anvilcraft$collisionPos, thiz, this.anvil$beforeBoundingMovement.length(), this.anvilcraft$normalCollisionSpeed
        ));
    }

    @WrapOperation(
        method = "handlePortal",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;changeDimension("
                     + "Lnet/minecraft/world/level/portal/DimensionTransition;"
                     + ")"
                     + "Lnet/minecraft/world/entity/Entity;"
        )
    )
    private Entity handlePortal(Entity instance, DimensionTransition transition, Operation<Entity> original) {
        if (!(this.portalProcess instanceof PortalProcessorAccessor accessor)) return original.call(instance, transition);
        EntityThroughPortalEvent event = NeoForge.EVENT_BUS.post(new EntityThroughPortalEvent(
            this.level,
            instance,
            PortalType.assume(accessor.getPortal())
        ));
        if (event.isCanceled()) return instance;
        return original.call(event.getEntity(), transition);
    }

    @Inject(
        method = "getGravity", at = @At("RETURN"), cancellable = true
    )
    private void anvilcraft$ApplyGravity(CallbackInfoReturnable<Double> cir) {
        Entity entity = (Entity) (Object) this;
        if (entity.isNoGravity()) {
            cir.setReturnValue(0.0);
            return;
        }
        if (AccelerateManager.isControlledByRing(entity)) {
            cir.setReturnValue(0.0);
            return;
        }
        Level level = entity.level();

        // 获取基础重力
        double vanillaGravity = cir.getReturnValue();
        double baseGravity = vanillaGravity * GravityManager.getGravityType(entity).getScalar();
        Vec3 localGravity = GravityManager.getGravityVector(entity, vanillaGravity);

        // 维度重力 = 基础重力 * 维度系数
        double dimensionGravity = baseGravity * GravityManager.getDimensionGravity(level);

        // 实际重力 = 维度重力 - 引力向量.y
        double newGravity = dimensionGravity - localGravity.y;

        // 返回实际重力
        cir.setReturnValue(newGravity);
    }

    @Inject(method = "move", at = @At("RETURN"))
    private void anvilcraft$applyCelestialBodyContactEffects(MoverType type, Vec3 movement, CallbackInfo ci) {
        GravityManager.applyBodyContactEffects((Entity) (Object) this);
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void anvilcraft$ApplyHorizontalGravity(CallbackInfo ci) {
        Entity entity = (Entity) (Object) this;

        // 排除无重力实体和创造飞行玩家
        if (
            entity instanceof FallingBlockEntity
            || entity.isNoGravity()
            || AccelerateManager.isControlledByRing(entity)
            || (entity instanceof Player player && player.getAbilities().flying)
        ) {
            return;
        }

        // 应用引力向量的水平分量
        Vec3 localGravity = GravityManager.deferHorizontalGravity(entity, GravityManager.getGravityVector(entity));
        if (localGravity.x != 0 || localGravity.z != 0) {
            entity.setDeltaMovement(entity.getDeltaMovement().add(localGravity.x, 0, localGravity.z));
        }
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void anvilcraft$handleAcceleration(CallbackInfo ci) {
        AccelerateManager.handleAcceleration((Entity) (Object) this);
    }
}
