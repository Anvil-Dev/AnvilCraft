package dev.dubhe.anvilcraft.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.api.event.ItemEntityEvent;
import dev.dubhe.anvilcraft.api.injection.entity.IItemEntityExtension;
import dev.dubhe.anvilcraft.block.entity.ItemCollectorBlockEntity;
import dev.dubhe.anvilcraft.block.logistics.chute.ChuteBlock;
import dev.dubhe.anvilcraft.block.storage.MagnetBlock;
import dev.dubhe.anvilcraft.entity.MagnetizedNodeEntity;
import dev.dubhe.anvilcraft.init.ModDataAttachments;
import dev.dubhe.anvilcraft.init.block.ModBlockTags;
import dev.dubhe.anvilcraft.init.block.ModBlocks;
import dev.dubhe.anvilcraft.init.item.ModComponents;
import dev.dubhe.anvilcraft.init.item.ModItemTags;
import dev.dubhe.anvilcraft.init.item.ModItems;
import dev.dubhe.anvilcraft.recipe.anvil.util.RecipeOutputTracker;
import dev.dubhe.anvilcraft.util.FireReforgingUtil;
import dev.dubhe.anvilcraft.util.GravityManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.NeoForge;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Mixin(ItemEntity.class)
abstract class ItemEntityMixin extends Entity implements IItemEntityExtension {
    @Unique
    private static final String MAGNET_OUTPUT_ORIGIN = "anvilcraft_magnet_output_origin";

    public ItemEntityMixin(EntityType<?> type, Level level) {
        super(type, level);
    }

    @Shadow
    public abstract ItemStack getItem();

    @Shadow
    public abstract void setItem(ItemStack itemStack);

    @Unique
    public int anvilcraft$mergeCooldown = 0;

    @Unique
    public boolean anvilcraft$isAdsorbable = true;

    @Unique
    private @Nullable BlockPos anvilcraft$blockPos;

    @Unique
    private @Nullable MagnetizedNodeEntity anvilcraft$magnetizedNode;

    @Override
    public void anvilcraft$attachToMagnetizedNode(MagnetizedNodeEntity node) {
        this.anvilcraft$magnetizedNode = node;
        Vec3 anchor = node.position();
        if (!anchor.equals(this.getExistingDataOrNull(ModDataAttachments.MAGNETIZED_ITEM_POSITION))) {
            this.setData(ModDataAttachments.MAGNETIZED_ITEM_POSITION, anchor);
            this.needsSync = true;
        }
        if (!anchor.equals(this.position())) {
            this.teleportTo(anchor.x, anchor.y, anchor.z);
        }
        this.setDeltaMovement(Vec3.ZERO);
    }

    @Unique
    private @Nullable Vec3 anvilcraft$magnetizedItemPosition() {
        if (this.level().isClientSide()) {
            return this.getExistingDataOrNull(ModDataAttachments.MAGNETIZED_ITEM_POSITION);
        }
        MagnetizedNodeEntity node = this.anvilcraft$magnetizedNode;
        if (node == null) {
            return null;
        }
        if (!node.isRemoved() && node.level() == this.level() && this.anvilcraft$isAdsorbable()) {
            if (node.position().equals(this.position())) {
                return node.position();
            }
            if (node.getAttractionArea().intersects(this.getBoundingBox())) {
                this.anvilcraft$attachToMagnetizedNode(node);
                return node.position();
            }
        }
        this.anvilcraft$magnetizedNode = null;
        this.removeData(ModDataAttachments.MAGNETIZED_ITEM_POSITION);
        this.needsSync = true;
        return null;
    }

    @Inject(method = "tick", at = @At("RETURN"))
    private void tickReturn(CallbackInfo ci) {
        Vec3 anchor = this.anvilcraft$magnetizedItemPosition();
        if (anchor != null) {
            if (!anchor.equals(this.position())) {
                this.snapTo(anchor);
            }
            this.setDeltaMovement(Vec3.ZERO);
        }
        if (!this.level().isClientSide()) RecipeOutputTracker.getOrigin((ItemEntity) (Object) this);
        BlockPos blockPos = BlockPos.containing(this.position());
        if (!blockPos.equals(this.anvilcraft$blockPos)) {
            NeoForge.EVENT_BUS.post(new ItemEntityEvent.InToBlock(
                this.level(),
                (ItemEntity) (Object) this,
                blockPos,
                this.position(),
                this.getDeltaMovement()
            ));
        }
        this.anvilcraft$blockPos = blockPos;
    }

    @Inject(method = "tick", at = @At(value = "HEAD"))
    private void voidResistant(CallbackInfo ci) {
        if (!this.getItem().is(ModItemTags.VOID_RESISTANT)
            && (!this.getItem().has(ModComponents.ETERNAL) || AnvilCraft.CONFIG.equipment.eternalItemsVoidKillable)) return;
        if (this.getY() < this.level().getMinY() + 5) {
            double dy = (this.level().getMinY() + 4 - this.getY()) * 0.01;
            dy += this.getDeltaMovement().y * -0.1;
            this.addDeltaMovement(new Vec3(0, 0.04 + dy, 0));
        }
    }

    @Unique
    private static final Map<Block, Integer> REPAIR_EFFICIENCY = new HashMap<>();

    static {
        ItemEntityMixin.REPAIR_EFFICIENCY.put(Blocks.FIRE, 2);
        ItemEntityMixin.REPAIR_EFFICIENCY.put(Blocks.SOUL_FIRE, 5);
        ItemEntityMixin.REPAIR_EFFICIENCY.put(Blocks.LAVA, 10);
        ItemEntityMixin.REPAIR_EFFICIENCY.put(Blocks.LAVA_CAULDRON, 10);
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void fireReforging(CallbackInfo ci) {
        ItemStack item = this.getItem();
        Block block = this.level().getBlockState(this.blockPosition()).getBlock();
        Integer repairAmount = ItemEntityMixin.REPAIR_EFFICIENCY.get(block);
        if (repairAmount == null) return;
        FireReforgingUtil.repair(item, repairAmount, this.level(), this.anvilcraft$blockPos);
    }

    @Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
    private void explosionProof(
        ServerLevel level,
        DamageSource source,
        float damage,
        CallbackInfoReturnable<Boolean> cir
    ) {
        if (!this.getItem().isEmpty()
            && this.getItem().is(ModItemTags.EXPLOSION_PROOF)
            && source.is(DamageTypeTags.IS_EXPLOSION)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
    private void eternalProof(
        ServerLevel level,
        DamageSource source,
        float damage,
        CallbackInfoReturnable<Boolean> cir
    ) {
        boolean typeMatches = source.is(DamageTypeTags.IS_EXPLOSION)
            || source.is(DamageTypeTags.IS_FIRE)
            || source.is(DamageTypes.CACTUS)
            || source.is(DamageTypes.FELL_OUT_OF_WORLD);
        if (this.getItem().has(ModComponents.ETERNAL) && typeMatches) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "getBlockPosBelowThatAffectsMyMovement", at = @At("HEAD"), cancellable = true)
    private void slidingRailProgress(CallbackInfoReturnable<BlockPos> cir) {
        BlockState blockState = this.level().getBlockState(this.getOnPos(0.1F));
        if (blockState.is(ModBlockTags.SLIDING_RAILS)) {
            cir.setReturnValue(this.getOnPos(0.1F));
        }
    }

    // 以下是中子锭运动相关mixin
    @WrapOperation(
        method = "tick",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/item/ItemEntity;moveTowardsClosestSpace(DDD)V")
    )
    private void preventNeutroniumEscape(ItemEntity instance, double x, double y, double z, Operation<Void> original) {
        if (!this.getItem().is(ModItems.NEUTRONIUM_INGOT)) original.call(instance, x, y, z);
    }

    @WrapOperation(
        method = "tick",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/entity/item/ItemEntity;"
                + "move(Lnet/minecraft/world/entity/MoverType;Lnet/minecraft/world/phys/Vec3;)V"
        )
    )
    private void replaceTickWhenNeutronium(
        ItemEntity instance,
        MoverType moverType,
        Vec3 vec3,
        Operation<Void> original
    ) {
        if (this.anvilcraft$magnetizedItemPosition() != null) {
            this.setDeltaMovement(Vec3.ZERO);
            return;
        }
        ItemStack item = this.getItem();
        if (!item.is(ModItems.NEUTRONIUM_INGOT)) {
            original.call(instance, moverType, vec3);
        } else {
            this.anvilcraft$neutroniumMove(moverType, vec3);
        }
    }

    @Override
    protected void onBelowWorld() {
        if (this.getItem().has(ModComponents.ETERNAL) && !AnvilCraft.CONFIG.equipment.eternalItemsVoidKillable) return;
        super.onBelowWorld();
    }

    @Override
    public PushReaction getPistonPushReaction() {
        if (this.getItem().is(ModItems.NEUTRONIUM_INGOT)) return PushReaction.IGNORE_ENTITY;
        return super.getPistonPushReaction();
    }

    @SuppressWarnings({
        "unused",
        "SameParameterValue",
        "deprecation"
    })
    @Unique
    private void anvilcraft$neutroniumMove(MoverType moverType, Vec3 motion) {
        motion = GravityManager.applyOrbitalMovementEffects(this, moverType, motion);

        // 代替原版move方法中的collide调用
        AABB box = this.getBoundingBox().expandTowards(motion);
        int x1 = Mth.floor(box.minX - 1.0E-7) - 1;
        int x2 = Mth.floor(box.maxX + 1.0E-7) + 1;
        int y1 = Mth.floor(box.minY - 1.0E-7) - 1;
        int y2 = Mth.floor(box.maxY + 1.0E-7) + 1;
        int z1 = Mth.floor(box.minZ - 1.0E-7) - 1;
        int z2 = Mth.floor(box.maxZ + 1.0E-7) + 1;
        List<VoxelShape> shapes = new ArrayList<>();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = x1; x < x2; x++) {
            for (int y = y1; y < y2; y++) {
                for (int z = z1; z < z2; z++) {
                    pos.set(x, y, z);
                    BlockState blockState = this.level().getBlockState(pos);
                    // 只检测带有特定标签的方块的碰撞
                    if (blockState.is(ModBlockTags.NEUTRONIUM_CANNOT_PASS_THROUGH)) {
                        shapes.add(blockState.getCollisionShape(this.level(), pos).move(x, y, z));
                    }
                }
            }
        }
        Vec3 motion2 = Entity.collideWithShapes(motion, this.getBoundingBox(), shapes);
        if (motion2.lengthSqr() > 1.0E-7) {
            this.setPos(this.getX() + motion2.x, this.getY() + motion2.y, this.getZ() + motion2.z);
        }

        // 处理一些原版move方法中，对ItemEntity有必要的后续操作
        boolean collisionX = !Mth.equal(motion2.x, motion.x);
        boolean collisionZ = !Mth.equal(motion2.z, motion.z);
        this.horizontalCollision = collisionX || collisionZ;

        this.verticalCollision = motion2.y != motion.y;
        this.verticalCollisionBelow = this.verticalCollision && motion.y < 0.0;
        this.minorHorizontalCollision = false;
        this.setOnGroundWithMovement(this.verticalCollisionBelow, this.horizontalCollision, motion2);
        BlockPos blockpos = this.getOnPosLegacy();
        BlockState blockState = this.level().getBlockState(blockpos);
        if (this.horizontalCollision) {
            Vec3 vec31 = this.getDeltaMovement();
            this.setDeltaMovement(collisionX ? 0.0 : vec31.x, vec31.y, collisionZ ? 0.0 : vec31.z);
        }
        Block block = blockState.getBlock();
        if (motion2.y != motion.y) {
            Vec3 currentMovement = this.getDeltaMovement();
            double restitution = this.isSuppressingBounce() ? 0.0 : this.getEntityBounciness();
            if (this.verticalCollisionBelow) {
                restitution = !(-currentMovement.y <= this.getEffectiveGravity())
                    && !this.isSuppressingBounce()
                    && !blockState.is(BlockTags.SUPPRESSES_BOUNCE)
                    ? Math.max(restitution, this.getBlockBounciness(blockpos, blockState))
                    : 0.0;
            }
            if (restitution > 0.0 && currentMovement.y != 0.0) {
                double portionWithMovement = motion2.y / currentMovement.y;
                double gravityCompensation = portionWithMovement * this.getEffectiveGravity();
                double effectiveDrag = Mth.lerp(portionWithMovement, 1.0, this.getAirDrag());
                this.setDeltaMovement(
                    currentMovement.x,
                    (gravityCompensation - currentMovement.y) * effectiveDrag * restitution,
                    currentMovement.z
                );
                block.bounceOn(this.level(), blockState, this.getBlockPosBelowThatAffectsMyMovement(), this, this.fallDistance);
                this.gameEvent(GameEvent.BOUNCE);
            } else {
                this.setDeltaMovement(currentMovement.x, 0.0, currentMovement.z);
            }
        }
        if (this.onGround()) {
            block.stepOn(this.level(), blockpos, blockState, this);
        }
        this.applyEffectsFromBlocks();

    }

    @WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/item/ItemEntity;isMergable()Z"))
    public boolean preventMerge(ItemEntity instance, Operation<Boolean> original) {
        if (!original.call(instance)) return false;
        if (this.anvilcraft$mergeCooldown <= 0) return true;
        this.anvilcraft$mergeCooldown--;
        return false;
    }

    @Inject(method = "tryToMerge", at = @At("HEAD"), cancellable = true)
    private void keepRecipeOutputSeparate(ItemEntity other, CallbackInfo ci) {
        if (!RecipeOutputTracker.canMerge((ItemEntity) (Object) this, other)) ci.cancel();
    }

    @Override
    public void anvilcraft$setMergeCooldown(int cooldown) {
        this.anvilcraft$mergeCooldown = cooldown;
    }

    @Unique
    public boolean anvilcraft$discarded = false;

    @Unique
    public boolean anvilcraft$shouldPoach = true;

    @Unique
    public void anvilcraft$poach() {
        if (!this.anvilcraft$shouldPoach) return;
        Level level = this.level();
        if (level.isClientSide()) return;
        ItemCollectorBlockEntity.poachItemEntity((ItemEntity) (Object) this);
    }

    @Unique
    private static final Map<String, Double> MATERIAL_MAP = new HashMap<>();
    @Unique
    private static final Map<String, String> SPECIAL_MAP = new HashMap<>();
    @Unique
    private static final List<String> SPECIAL_BLACKLIST = List.of("spawn_egg", "waxed");

    static {
        // 1. 定义材质关键词及其减速 (数值越小越慢)
        ItemEntityMixin.MATERIAL_MAP.put("iron", 0.50);
        ItemEntityMixin.MATERIAL_MAP.put("magnet", 0.50);
        ItemEntityMixin.MATERIAL_MAP.put("steel", 0.75);

        ItemEntityMixin.MATERIAL_MAP.put("silver", 0.25);
        ItemEntityMixin.MATERIAL_MAP.put("copper", 0.27);
        ItemEntityMixin.MATERIAL_MAP.put("gold", 0.28);
        ItemEntityMixin.MATERIAL_MAP.put("netherite", 0.30);
        ItemEntityMixin.MATERIAL_MAP.put("ember", 0.30);
        ItemEntityMixin.MATERIAL_MAP.put("aluminum", 0.30);
        ItemEntityMixin.MATERIAL_MAP.put("tungsten", 0.38);
        ItemEntityMixin.MATERIAL_MAP.put("zinc", 0.40);
        ItemEntityMixin.MATERIAL_MAP.put("brass", 0.42);
        ItemEntityMixin.MATERIAL_MAP.put("bronze", 0.45);
        ItemEntityMixin.MATERIAL_MAP.put("royal", 0.50);
        ItemEntityMixin.MATERIAL_MAP.put("tin", 0.55);
        ItemEntityMixin.MATERIAL_MAP.put("lead", 0.65);
        ItemEntityMixin.MATERIAL_MAP.put("uranium", 0.80);
        ItemEntityMixin.MATERIAL_MAP.put("titanium", 0.88);
        ItemEntityMixin.MATERIAL_MAP.put("frost_metal", 0.90);
        ItemEntityMixin.MATERIAL_MAP.put("plutonium", 0.99);
        // 在这里继续添加材料...

        // 2. 将不含关键词的物品映射到上述材质
        ItemEntityMixin.SPECIAL_MAP.put("lightning_rod", "copper");
        ItemEntityMixin.SPECIAL_MAP.put("bucket", "iron");
        ItemEntityMixin.SPECIAL_MAP.put("hopper", "iron");
        ItemEntityMixin.SPECIAL_MAP.put("shears", "iron");
        ItemEntityMixin.SPECIAL_MAP.put("anvil", "iron");
        ItemEntityMixin.SPECIAL_MAP.put("minecart", "iron");
        ItemEntityMixin.SPECIAL_MAP.put("tripwire_hook", "iron");
        ItemEntityMixin.SPECIAL_MAP.put("chain", "iron");
        ItemEntityMixin.SPECIAL_MAP.put("chute", "iron");
        ItemEntityMixin.SPECIAL_MAP.put("compass", "iron");
        // 在这里继续添加特判...
    }

    @Unique
    private @Nullable String anvilcraft$getMaterialKey(ItemStack stack) {
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        for (String black : ItemEntityMixin.SPECIAL_BLACKLIST) {
            if (id.contains(black)) return null; // 黑名单检查
        }
        if (ItemEntityMixin.SPECIAL_MAP.containsKey(id)) return ItemEntityMixin.SPECIAL_MAP.get(id); // 别名/特判检查
        for (String key : ItemEntityMixin.MATERIAL_MAP.keySet()) { // 关键词匹配
            if (id.contains(key)) return key;
        }
        return null;
    }

    @Unique
    private boolean anvilcraft$isTouchingMagnet() {
        AABB box = this.getBoundingBox().inflate(0.01);
        return BlockPos.betweenClosedStream(box).anyMatch(p -> {
            BlockState s = this.level().getBlockState(p);
            return s.is(ModBlockTags.MAGNET)
                && !s.getOptionalValue(MagnetBlock.LIT).orElse(false)
                && !s.getCollisionShape(this.level(), p).isEmpty()
                && s.getCollisionShape(this.level(), p).toAabbs().stream().anyMatch(b -> b.move(p).intersects(box));
        });
    }

    @Unique
    private Vec3 anvilcraft$magnetAttraction() {
        Vec3 center = this.getBoundingBox().getCenter();
        AABB area = this.getBoundingBox().inflate(0.5);
        Object[] result = {null, Double.MAX_VALUE};
        BlockPos.betweenClosedStream(area).forEach(pos -> {
            BlockState state = this.level().getBlockState(pos);
            if (!state.is(ModBlockTags.MAGNET)
                || state.getOptionalValue(MagnetBlock.LIT).orElse(false)) {
                return;
            }
            for (AABB box : state.getCollisionShape(this.level(), pos).toAabbs()) {
                AABB wb = box.move(pos);
                Vec3 p = new Vec3(
                    Math.clamp(center.x, wb.minX, wb.maxX),
                    Math.clamp(center.y, wb.minY, wb.maxY),
                    Math.clamp(center.z, wb.minZ, wb.maxZ)
                );
                double dist = center.distanceToSqr(p);
                if (dist < (double) result[1]) {
                    result[1] = dist;
                    result[0] = p;
                }
            }
        });
        return result[0] != null && (double) result[1] > 1.0E-7 ? ((Vec3) result[0]).subtract(center).normalize().scale(
            0.05) : Vec3.ZERO;
    }

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void anvilcraft$magnetLogic(CallbackInfo ci) {
        if (this.isRemoved()) return;

        BlockPos pos = this.blockPosition();
        BlockState state = this.level().getBlockState(pos);
        this.anvilcraft$updateMagnetOutputOrigin(pos, state);
        ItemStack stack = this.getItem();
        String matKey = this.anvilcraft$getMaterialKey(stack);
        // 不是金属直接跳过
        if (matKey == null) return;
        if ("iron".equals(matKey) || "magnet".equals(matKey)) {
            if (this.anvilcraft$fillHollowMagnet(pos)) {
                if (this.isRemoved()) ci.cancel();
                return;
            }
            // 2. 吸铁石就要吸铁
            if (this.anvilcraft$isTouchingMagnet()) {
                this.setDeltaMovement(Vec3.ZERO);
                this.setNoGravity(true);
                this.setOnGround(true);
                return;
            } else {
                if (this.isNoGravity() && !stack.has(ModComponents.ETERNAL)) this.setNoGravity(false);
                if (this.anvilcraft$magnetAttraction().lengthSqr() > 0) {
                    this.addDeltaMovement(this.anvilcraft$magnetAttraction());
                }
            }
        }
        // 3. 涡流减速
        if (state.is(ModBlocks.HOLLOW_MAGNET_BLOCK.get()) && !state.getValue(MagnetBlock.LIT)) {
            Double speedFactor = ItemEntityMixin.MATERIAL_MAP.get(matKey);
            if (speedFactor != null) this.setDeltaMovement(this.getDeltaMovement().scale(speedFactor));
        }
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void anvilcraft$pickupInsideChute(CallbackInfo ci) {
        if (this.isRemoved() || this.level().isClientSide()) return;
        AABB bounds = this.getBoundingBox();
        for (BlockPos pos : BlockPos.betweenClosed(
            Mth.floor(bounds.minX), Mth.floor(bounds.minY), Mth.floor(bounds.minZ),
            Mth.floor(bounds.maxX), Mth.floor(bounds.maxY), Mth.floor(bounds.maxZ)
        )) {
            BlockState state = this.level().getBlockState(pos);
            if (ChuteBlock.isChuteBlock(state)) ChuteBlock.pickupItem(state, this.level(), pos, this);
            if (this.isRemoved()) return;
        }
    }

    @WrapOperation(
        method = "tick",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/item/ItemEntity;"
            + "move(Lnet/minecraft/world/entity/MoverType;Lnet/minecraft/world/phys/Vec3;)V")
    )
    private void anvilcraft$fillMagnetAfterMovement(
        ItemEntity item, MoverType moverType, Vec3 movement, Operation<Void> original
    ) {
        Vec3 start = item.position();
        original.call(item, moverType, movement);
        if (this.isRemoved() || this.level().isClientSide() || !this.getItem().getItem().getDescriptionId().contains("ingot")) return;
        Vec3 end = item.position();
        BlockGetter.traverseBlocks(start, end, this, (entity, pos) -> {
            AABB bounds = new AABB(pos).deflate(1.0E-7);
            if (!bounds.contains(start) && bounds.clip(start, end).isEmpty()) return null;
            return entity.anvilcraft$fillHollowMagnet(pos) ? Boolean.TRUE : null;
        }, entity -> false);
    }

    @Unique
    private void anvilcraft$updateMagnetOutputOrigin(BlockPos pos, BlockState state) {
        if (this.level().isClientSide()) return;
        CompoundTag data = this.getPersistentData();
        if (data.contains(ItemEntityMixin.MAGNET_OUTPUT_ORIGIN)) {
            String location = this.level().dimension().identifier() + "/" + pos.asLong();
            if (!location.equals(data.getStringOr(ItemEntityMixin.MAGNET_OUTPUT_ORIGIN, ""))) {
                data.remove(ItemEntityMixin.MAGNET_OUTPUT_ORIGIN);
            }
        } else if (this.anvilcraft$blockPos == null && !this.anvilcraft$isAdsorbable()
            && state.is(ModBlocks.HOLLOW_MAGNET_BLOCK.get())) {
            data.putString(ItemEntityMixin.MAGNET_OUTPUT_ORIGIN, this.level().dimension().identifier() + "/" + pos.asLong());
        }
    }

    @Unique
    private boolean anvilcraft$fillHollowMagnet(BlockPos pos) {
        if (this.isRemoved() || this.level().isClientSide()) return false;
        BlockState state = this.level().getBlockState(pos);
        if (!state.is(ModBlocks.HOLLOW_MAGNET_BLOCK.get())) return false;
        String origin = this.getPersistentData().getStringOr(ItemEntityMixin.MAGNET_OUTPUT_ORIGIN, "");
        if (origin.equals(this.level().dimension().identifier() + "/" + pos.asLong())) return false;
        ItemStack stack = this.getItem();
        String material = this.anvilcraft$getMaterialKey(stack);
        if (!("iron".equals(material) || "magnet".equals(material))
            || !stack.getItem().getDescriptionId().contains("ingot")) {
            return false;
        }
        Block target = "iron".equals(material) ? ModBlocks.FERRITE_CORE_MAGNET_BLOCK.get() : ModBlocks.MAGNET_BLOCK.get();
        BlockState filled = target.defaultBlockState().setValue(MagnetBlock.LIT, this.level().hasNeighborSignal(pos));
        if (!this.level().setBlockAndUpdate(pos, filled)) return false;
        this.setItem(stack.copyWithCount(stack.getCount() - 1));
        if (this.getItem().isEmpty()) this.discard();
        return true;
    }

    @Override
    public boolean anvilcraft$getDiscarded() {
        return this.anvilcraft$discarded;
    }

    @Override
    public void anvilcraft$setShouldPoach(boolean shouldPoach) {
        this.anvilcraft$shouldPoach = shouldPoach;
    }

    @Override
    public void anvilcraft$setIsAdsorbable(boolean value) {
        this.anvilcraft$isAdsorbable = value;
    }

    @Override
    public boolean anvilcraft$isAdsorbable() {
        return this.anvilcraft$isAdsorbable;
    }

    @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/block/state/BlockState;getFriction("
            + "Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/Entity;)F"))
    private float anvilcraft$directionalFriction(float friction) {
        return GravityManager.hasCustomSurfaceFriction(this) ? 1.0F : friction;
    }
}
