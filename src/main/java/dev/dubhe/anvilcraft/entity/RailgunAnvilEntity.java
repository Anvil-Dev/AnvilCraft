package dev.dubhe.anvilcraft.entity;

import dev.dubhe.anvilcraft.init.block.ModBlocks;
import dev.dubhe.anvilcraft.init.entity.ModEntities;
import dev.dubhe.anvilcraft.util.AccelerateManager;
import lombok.Setter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class RailgunAnvilEntity extends FallingBlockEntity {
    private static final String GHOST_TAG = "AnvilCraftRailgunGhost";
    /// 弹丸进入加速区会转成普通掉落方块，转换时把发射者写进来，撞击配方据此派发进度。
    public static final String RAILGUN_OWNER_TAG = "AnvilCraftRailgunOwner";
    private static final float BASE_DAMAGE_MULTIPLIER = 4.0F;
    private static final EntityDataAccessor<BlockState> DISPLAY_STATE = SynchedEntityData.defineId(
        RailgunAnvilEntity.class, EntityDataSerializers.BLOCK_STATE);
    private static final EntityDataAccessor<Boolean> GHOST = SynchedEntityData.defineId(
        RailgunAnvilEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> PIERCE = SynchedEntityData.defineId(
        RailgunAnvilEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> KNOCKBACK = SynchedEntityData.defineId(
        RailgunAnvilEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> FLYING = SynchedEntityData.defineId(
        RailgunAnvilEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> RETURNING = SynchedEntityData.defineId(
        RailgunAnvilEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> OWNER_ID = SynchedEntityData.defineId(
        RailgunAnvilEntity.class, EntityDataSerializers.INT);
    @Setter
    private boolean loyalty;
    private @Nullable UUID owner;
    private ItemStack weapon = ItemStack.EMPTY;
    private final Set<UUID> hitEntities = new HashSet<>();

    public RailgunAnvilEntity(EntityType<? extends RailgunAnvilEntity> type, Level level) {
        super(type, level);
        this.blockState = Blocks.STONE.defaultBlockState();
    }

    public static RailgunAnvilEntity create(
        Level level,
        LivingEntity owner,
        BlockState state,
        ItemStack weapon,
        boolean ghost,
        boolean loyalty,
        int pierce,
        int knockback
    ) {
        RailgunAnvilEntity entity = new RailgunAnvilEntity(ModEntities.RAILGUN_ANVIL.get(), level);
        entity.setPos(owner.getEyePosition().add(owner.getViewVector(1.0F).scale(0.75)));
        entity.entityData.set(RailgunAnvilEntity.DISPLAY_STATE, state);
        entity.entityData.set(RailgunAnvilEntity.GHOST, ghost);
        entity.entityData.set(RailgunAnvilEntity.PIERCE, pierce);
        entity.entityData.set(RailgunAnvilEntity.KNOCKBACK, knockback);
        entity.entityData.set(RailgunAnvilEntity.OWNER_ID, owner.getId());
        entity.owner = owner.getUUID();
        entity.weapon = weapon.copy();
        entity.dropItem = !ghost;
        if (ghost) entity.disableDrop();
        return entity;
    }

    @Override
    public BlockState getBlockState() {
        return this.entityData.get(RailgunAnvilEntity.DISPLAY_STATE);
    }

    public static boolean isGhost(FallingBlockEntity entity) {
        return entity instanceof RailgunAnvilEntity railgun && railgun.entityData.get(RailgunAnvilEntity.GHOST)
            || entity.getPersistentData().getBooleanOr(RailgunAnvilEntity.GHOST_TAG, false);
    }

    @Override
    public void tick() {
        if (this.isReturning()) {
            this.tickReturning();
            return;
        }
        if (!this.isFlying()) {
            BlockPos below = this.blockPosition().below();
            if (this.loyalty
                && this.getDeltaMovement().y <= 0.0
                && !this.level().getBlockState(below).getCollisionShape(this.level(), below).isEmpty()
            ) {
                this.startReturning();
                return;
            }
            super.tick();
            return;
        }
        if (this.tickCount++ > 200) {
            this.startFalling();
            return;
        }
        Vec3 movement = this.getDeltaMovement().add(0.0, -this.getGravity(), 0.0);
        this.setDeltaMovement(movement);
        AccelerateManager.AccelerationEntry accelerationEntry = this.level().isClientSide()
                                                                ? null
                                                                : AccelerateManager.findFirstAccelerationEntry(this, movement);
        MovementResult result = this.moveInSubsteps(movement, accelerationEntry);
        if (this.isRemoved()) {
            return;
        }
        if (result.collided() && !this.level().isClientSide()) this.startFalling();
        if (this.isFlying()) {
            this.setDeltaMovement(movement.scale(0.99));
        } else if (result.collided()) {
            Vec3 reflected = result.velocity();
            this.setDeltaMovement(reflected.x, Math.min(0.0, reflected.y), reflected.z);
        } else {
            this.setDeltaMovement(0.0, Math.min(0.0, movement.y), 0.0);
        }
    }

    private List<EntityHitResult> findEntityHits(Vec3 start, Vec3 movement) {
        if (this.level().isClientSide()) {
            return List.of();
        }
        Vec3 end = start.add(movement);
        List<EntityHitResult> hits = new ArrayList<>();
        for (Entity entity : this.level().getEntities(this, this.getBoundingBox().expandTowards(movement).inflate(0.5),
            candidate -> candidate instanceof LivingEntity living && living.isAlive()
                && candidate.isAttackable() && !this.hitEntities.contains(candidate.getUUID()))) {
            entity.getBoundingBox().inflate(0.3F).clip(start, end)
                .ifPresent(location -> hits.add(new EntityHitResult(entity, location)));
        }
        hits.sort(Comparator.comparingDouble(hit -> start.distanceToSqr(hit.getLocation())));
        return hits;
    }

    private MovementResult moveInSubsteps(
        Vec3 movement,
        AccelerateManager.@Nullable AccelerationEntry accelerationEntry
    ) {
        int steps = Math.max(1, (int) Math.ceil(movement.length() / 0.25));
        Vec3 step = movement.scale(1.0 / steps);
        Vec3 startPosition = this.position();
        Vec3 end = startPosition.add(movement);
        Vec3 flightEnd = accelerationEntry == null ? end : startPosition.add(movement.scale(accelerationEntry.progress()));
        List<EntityHitResult> hits = this.findEntityHits(startPosition, movement);
        int hitIndex = 0;
        boolean collided = false;
        for (int i = 1; i <= steps;) {
            boolean reachesAccelerationArea = accelerationEntry != null && accelerationEntry.progress() <= (double) i / steps;
            Vec3 destination = reachesAccelerationArea ? flightEnd : startPosition.add(step.scale(i));
            EntityHitResult entityHit = hitIndex < hits.size() ? hits.get(hitIndex) : null;
            boolean reachesEntity = entityHit != null
                && startPosition.distanceToSqr(entityHit.getLocation()) <= startPosition.distanceToSqr(destination);
            if (reachesEntity) {
                destination = entityHit.getLocation();
            }
            Vec3 before = this.position();
            // 沿实体或加速区之间的实际路程移动，先接触到的方块可以挡住后面的命中。
            Vec3 requestedMovement = collided ? step : destination.subtract(before);
            this.move(MoverType.SELF, requestedMovement);
            if (this.isRemoved()) {
                break;
            }
            Vec3 actual = this.position().subtract(before);
            boolean blockedX = Math.abs(actual.x - requestedMovement.x) > 1.0E-6;
            boolean blockedY = Math.abs(actual.y - requestedMovement.y) > 1.0E-6;
            boolean blockedZ = Math.abs(actual.z - requestedMovement.z) > 1.0E-6;
            if (blockedX || blockedY || blockedZ) {
                collided = true;
                accelerationEntry = null;
                hitIndex = hits.size();
                step = new Vec3(
                    blockedX ? -step.x * 0.1 : step.x,
                    blockedY ? -step.y * 0.1 : step.y,
                    blockedZ ? -step.z * 0.1 : step.z
                );
                // 后续子步需要按反弹后的整刻速度判断下一次撞击。
                this.setDeltaMovement(step.scale(steps));
            } else if (reachesEntity) {
                if (entityHit.getEntity().isAlive()) {
                    this.hit(entityHit);
                }
                if (!this.isFlying()) {
                    break;
                }
                hitIndex++;
                continue;
            } else if (reachesAccelerationArea) {
                if (this.convertToFallingBlock(accelerationEntry)) {
                    break;
                }
                accelerationEntry = null;
                flightEnd = end;
                continue;
            }
            i++;
        }
        return new MovementResult(collided, step.scale(steps));
    }

    /** 用发射者 UUID 关联飞行中的弹丸与加速区转换出的掉落方块。 */
    public static @Nullable UUID getRailgunOwner(Entity entity) {
        if (entity instanceof RailgunAnvilEntity railgun) {
            return railgun.owner;
        }
        String raw = entity.getPersistentData().getStringOr(RAILGUN_OWNER_TAG, "");
        if (raw.isEmpty()) {
            return null;
        }
        try {
            return UUID.fromString(raw);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private boolean convertToFallingBlock(AccelerateManager.AccelerationEntry accelerationEntry) {
        if (this.level().isClientSide() || !this.isFlying()) return false;
        FallingBlockEntity falling = new FallingBlockEntity(
            this.level(), this.getX(), this.getY(), this.getZ(), this.getBlockState());
        falling.setDeltaMovement(this.getDeltaMovement());
        if (falling.getBlockState().getBlock() instanceof FallingBlock fallingBlock) {
            fallingBlock.falling(falling);
        }
        if (this.entityData.get(RailgunAnvilEntity.GHOST)) {
            falling.dropItem = false;
            falling.disableDrop();
            falling.getPersistentData().putBoolean(RailgunAnvilEntity.GHOST_TAG, true);
        }
        if (this.owner != null) {
            falling.getPersistentData().putString(RailgunAnvilEntity.RAILGUN_OWNER_TAG, this.owner.toString());
        }
        AccelerateManager.applyAcceleration(falling, accelerationEntry);
        if (!this.level().addFreshEntity(falling)) return false;
        this.discard();
        return true;
    }

    private void hit(EntityHitResult hit) {
        Entity target = hit.getEntity();
        this.hitEntities.add(target.getUUID());
        Entity ownerEntity = this.owner == null ? null : this.level().getEntity(this.owner);
        float damage = (float) (this.getDeltaMovement().length() * 2.0)
                       * RailgunAnvilEntity.BASE_DAMAGE_MULTIPLIER
                       * this.getAmmoDamageMultiplier();
        DamageSource source = ownerEntity instanceof LivingEntity livingOwner
            ? this.damageSources().source(DamageTypes.FALLING_ANVIL, this, livingOwner)
            : this.damageSources().anvil(this);
        if (target.hurtServer((ServerLevel) this.level(), source, damage)
            && ownerEntity instanceof LivingEntity livingOwner
            && target instanceof LivingEntity livingTarget
        ) {
            livingOwner.setLastHurtMob(target);
            EnchantmentHelper.doPostAttackEffectsWithItemSource(
                (ServerLevel) this.level(), livingTarget, source, this.weapon);
            int knockback = this.entityData.get(RailgunAnvilEntity.KNOCKBACK);
            if (knockback > 0) {
                livingTarget.push(
                    this.getDeltaMovement().x * knockback * 0.4,
                    0.1,
                    this.getDeltaMovement().z * knockback * 0.4
                );
            }
        }
        if (this.hitEntities.size() > this.entityData.get(RailgunAnvilEntity.PIERCE)) this.startFalling();
    }

    private void startFalling() {
        if (!this.isFlying()) return;
        this.entityData.set(RailgunAnvilEntity.FLYING, false);
        this.blockState = this.getBlockState();
        this.setNoGravity(false);
        this.setDeltaMovement(0.0, Math.min(0.0, this.getDeltaMovement().y), 0.0);
        if (this.entityData.get(RailgunAnvilEntity.GHOST) || this.loyalty) {
            this.cancelDrop = true;
            this.dropItem = false;
        }
    }

    private float getAmmoDamageMultiplier() {
        BlockState state = this.getBlockState();
        if (state.is(ModBlocks.TRANSCENDENCE_ANVIL.get())) return 8.0F;
        if (state.is(ModBlocks.FROST_ANVIL.get()) || state.is(ModBlocks.EMBER_ANVIL.get())) return 4.0F;
        if (state.is(ModBlocks.ROYAL_ANVIL.get())) return 2.0F;
        return 1.0F;
    }

    private void startReturning() {
        if (this.level().isClientSide() || this.isReturning()) return;
        this.entityData.set(RailgunAnvilEntity.RETURNING, true);
        this.setNoGravity(true);
        this.noPhysics = true;
        this.setDeltaMovement(Vec3.ZERO);
    }

    private void tickReturning() {
        this.tickCount++;
        this.setNoGravity(true);
        this.noPhysics = true;
        Entity ownerEntity = this.getOwnerEntity();
        if (!(ownerEntity instanceof ServerPlayer
              || this.level().isClientSide() && ownerEntity instanceof Player)
            || !ownerEntity.isAlive()
        ) {
            if (!this.level().isClientSide()) this.dropReturnedItem(this.position(), 10);
            this.discard();
            return;
        }

        Vec3 destination = ownerEntity.position().add(0.0, 0.5, 0.0);
        Vec3 offset = destination.subtract(this.position());
        if (offset.lengthSqr() < 1.0) {
            if (!this.level().isClientSide()) this.dropReturnedItem(destination, 0);
            this.discard();
            return;
        }

        Vec3 velocity = this.getDeltaMovement().scale(0.8).add(offset.normalize().scale(0.22));
        if (velocity.lengthSqr() > 2.25) velocity = velocity.normalize().scale(1.5);
        this.setDeltaMovement(velocity);
        this.move(MoverType.SELF, velocity);
    }

    public @Nullable Entity getOwnerEntity() {
        Entity entity = this.level().getEntity(this.entityData.get(RailgunAnvilEntity.OWNER_ID));
        if (entity != null || !(this.level() instanceof ServerLevel serverLevel) || this.owner == null) return entity;
        entity = serverLevel.getEntity(this.owner);
        if (entity != null) this.entityData.set(RailgunAnvilEntity.OWNER_ID, entity.getId());
        return entity;
    }

    private void dropReturnedItem(Vec3 position, int pickupDelay) {
        ItemEntity item = new ItemEntity(
            this.level(),
            position.x,
            position.y,
            position.z,
            this.getReturnedItem(),
            0.0,
            0.0,
            0.0
        );
        item.setPickUpDelay(pickupDelay);
        this.level().addFreshEntity(item);
    }

    public boolean isReturning() {
        return this.entityData.get(RailgunAnvilEntity.RETURNING);
    }

    public ItemStack getReturnedItem() {
        return this.getBlockState().getBlock().asItem().getDefaultInstance();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(RailgunAnvilEntity.DISPLAY_STATE, Blocks.ANVIL.defaultBlockState())
            .define(RailgunAnvilEntity.GHOST, false)
            .define(RailgunAnvilEntity.PIERCE, 0)
            .define(RailgunAnvilEntity.KNOCKBACK, 0)
            .define(RailgunAnvilEntity.FLYING, true)
            .define(RailgunAnvilEntity.RETURNING, false)
            .define(RailgunAnvilEntity.OWNER_ID, -1);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("Flying", this.isFlying());
        output.putBoolean("Ghost", this.entityData.get(RailgunAnvilEntity.GHOST));
        output.putInt("Pierce", this.entityData.get(RailgunAnvilEntity.PIERCE));
        output.putInt("Knockback", this.entityData.get(RailgunAnvilEntity.KNOCKBACK));
        output.putBoolean("Loyalty", this.loyalty);
        output.putBoolean("Returning", this.isReturning());
        output.putInt("FlightTicks", this.tickCount);
        output.store("DisplayState", BlockState.CODEC, this.getBlockState());
        if (this.owner != null) output.store("Owner", UUIDUtil.CODEC, this.owner);
        if (!this.weapon.isEmpty()) output.store("Weapon", ItemStack.OPTIONAL_CODEC, this.weapon);
        ValueOutput.TypedOutputList<UUID> hits = output.list("HitEntities", UUIDUtil.CODEC);
        this.hitEntities.forEach(hits::add);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.entityData.set(RailgunAnvilEntity.FLYING, input.getBooleanOr("Flying", true));
        this.entityData.set(RailgunAnvilEntity.GHOST, input.getBooleanOr("Ghost", false));
        this.entityData.set(RailgunAnvilEntity.PIERCE, input.getIntOr("Pierce", 0));
        this.entityData.set(RailgunAnvilEntity.KNOCKBACK, input.getIntOr("Knockback", 0));
        this.loyalty = input.getBooleanOr("Loyalty", false);
        this.entityData.set(RailgunAnvilEntity.RETURNING, input.getBooleanOr("Returning", false));
        this.tickCount = input.getIntOr("FlightTicks", 0);
        if (this.isReturning()) {
            this.setNoGravity(true);
            this.noPhysics = true;
        }
        input.read("DisplayState", BlockState.CODEC).ifPresent(state -> this.entityData.set(RailgunAnvilEntity.DISPLAY_STATE, state));
        this.owner = input.read("Owner", UUIDUtil.CODEC).orElse(null);
        this.weapon = input.read("Weapon", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        this.hitEntities.clear();
        input.listOrEmpty("HitEntities", UUIDUtil.CODEC).forEach(this.hitEntities::add);
        if (this.entityData.get(RailgunAnvilEntity.GHOST) || this.loyalty) {
            this.dropItem = false;
            this.disableDrop();
        }
    }

    private boolean isFlying() {
        return this.entityData.get(RailgunAnvilEntity.FLYING);
    }

    private record MovementResult(boolean collided, Vec3 velocity) {
    }
}
