package dev.dubhe.anvilcraft.init;

import com.mojang.serialization.MapCodec;
import dev.dubhe.anvilcraft.block.storage.MagnetBlock;
import dev.dubhe.anvilcraft.fluid.HoneyFluid;
import dev.dubhe.anvilcraft.init.block.ModBlocks;
import dev.dubhe.anvilcraft.init.item.ModItems;
import dev.dubhe.anvilcraft.item.FluidTankMinecartItem;
import dev.dubhe.anvilcraft.item.block.HasMobBlockItem;
import dev.dubhe.anvilcraft.item.block.ResinBlockItem;
import dev.dubhe.anvilcraft.util.CauldronIgnition;
import dev.dubhe.anvilcraft.util.EntityUtil;
import dev.dubhe.anvilcraft.util.PlayerUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.core.dispenser.DropItemDispenseBehavior;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.cow.MushroomCow;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.monster.zombie.ZombieVillager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractCauldronBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.event.ModifyDefaultComponentsEvent;
import net.neoforged.neoforge.fluids.FluidInstance;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public class ModDispenserBehavior {
    // "anvilcraft".hashcode() == 976850d4
    // "dispenser".hashcode() == e652ab5
    // "representing".hashcode() == 83d24bba
    // "all_players".hashcode() == 75a6b114
    public static final UUID ANVILCRAFT_DISPENSER = new UUID(0x976850D40E652AB5L, 0x83D24BBA75A6B114L);

    public static final DeferredRegister<MapCodec<? extends DispenseBehavior>> DISPENSE_BEHAVIOR_TYPES =
        DeferredRegister.create(Registries.DISPENSE_BEHAVIOR_TYPE, "anvilcraft");

    public static final DispenseBehavior FLUID_BUCKET = new SimpleBehavior() {
        @Override
        public DispenseResult execute(BlockSource source, ItemStack stack) {
            BlockPos blockpos = source.pos().relative(source.state().getValue(DispenserBlock.FACING));
            Level level = source.level();
            ResourceHandler<FluidResource> target = level.getCapability(Capabilities.Fluid.BLOCK, blockpos, null);
            if (target != null) {
                // 单独取一份容器物品用于读取其流体内容，避免影响发射器槽内的整组堆叠
                ItemStack single = stack.copyWithCount(1);
                ResourceHandler<FluidResource> itemHandler =
                    single.getCapability(Capabilities.Fluid.ITEM, ItemAccess.forStack(single));
                if (itemHandler != null) {
                    for (int i = 0; i < itemHandler.size(); i++) {
                        FluidResource resource = itemHandler.getResource(i);
                        int available = itemHandler.getAmountAsInt(i);
                        if (resource.isEmpty() || available <= 0) continue;
                        try (Transaction transaction = Transaction.openRoot()) {
                            int filled = target.insert(resource, available, transaction);
                            if (filled < available) continue;
                            transaction.commit();
                            return DispenseBehavior.consumeWithRemainder(source, stack, ModDispenserBehavior.emptyContainerFor(stack));
                        }
                    }
                }
            }
            return DispenseResult.failure();
        }
    };

    public static final DispenseBehavior EMPTY_FLUID_CONTAINER = new SimpleBehavior() {
        @Override
        public DispenseResult execute(BlockSource source, ItemStack stack) {
            BlockPos blockpos = source.pos().relative(source.state().getValue(DispenserBlock.FACING));
            Level level = source.level();
            ResourceHandler<FluidResource> target = level.getCapability(Capabilities.Fluid.BLOCK, blockpos, null);
            if (target != null) {
                boolean isBottle = stack.is(Items.GLASS_BOTTLE);
                int amount = isBottle ? FluidInstance.BUCKET_VOLUME / 4 : FluidInstance.BUCKET_VOLUME;
                for (int i = 0; i < target.size(); i++) {
                    FluidResource resource = target.getResource(i);
                    if (resource.isEmpty()) continue;
                    try (Transaction transaction = Transaction.openRoot()) {
                        int drained = target.extract(i, resource, amount, transaction);
                        if (drained < amount) continue;
                        ItemStack result;
                        if (isBottle && resource.getFluid() instanceof HoneyFluid) {
                            result = new ItemStack(Items.HONEY_BOTTLE);
                        } else if (!isBottle) {
                            result = resource.getFluid().getBucket(resource.toStack(amount));
                            if (result.isEmpty()) {
                                continue;
                            }
                        } else {
                            continue;
                        }
                        transaction.commit();
                        return DispenseBehavior.consumeWithRemainder(source, stack, result);
                    }
                }
            }
            return DispenseResult.failure();
        }
    };

    public static final DispenseBehavior CAULDRON_IGNITION = new SimpleBehavior() {
        @Override
        public DispenseResult execute(BlockSource source, ItemStack stack) {
            BlockPos pos = source.pos().relative(source.state().getValue(DispenserBlock.FACING));
            if (!CauldronIgnition.dispenseIgnite(source.level(), pos)) {
                return DispenseResult.failure();
            }
            if (stack.is(Items.FIRE_CHARGE)) {
                stack.shrink(1);
            } else {
                stack.hurtAndBreak(1, source.level(), null, ignored -> {});
            }
            return DispenseResult.success(stack);
        }
    };

    public static final DispenseBehavior MENGER_SPONGE = new SimpleBehavior() {
        @Override
        public DispenseResult execute(BlockSource source, ItemStack stack) {
            ServerLevel level = source.level();
            BlockPos pos = source.pos().relative(source.state().getValue(DispenserBlock.FACING));
            if (level.getBlockState(pos).getBlock() instanceof AbstractCauldronBlock) {
                level.setBlockAndUpdate(pos, Blocks.CAULDRON.defaultBlockState());
            }
            return DispenseResult.success(stack);
        }
    };

    public static final DispenseBehavior IRON_INGOT = new SimpleBehavior() {
        @Override
        public DispenseResult execute(BlockSource source, ItemStack stack) {
            return ModDispenserBehavior.ironIngot(source, stack);
        }
    };

    public static final DispenseBehavior BOWL = new SimpleBehavior() {
        @Override
        public DispenseResult execute(BlockSource source, ItemStack stack) {
            return ModDispenserBehavior.bowl(source, stack);
        }
    };

    public static final DispenseBehavior GOLDEN_APPLE = new SimpleBehavior() {
        @Override
        public DispenseResult execute(BlockSource source, ItemStack stack) {
            return ModDispenserBehavior.goldenApple(source, stack);
        }
    };

    public static final DispenseBehavior RESIN_BLOCK = new SimpleBehavior() {
        @Override
        public DispenseResult execute(BlockSource source, ItemStack stack) {
            return ModDispenserBehavior.resinBlock(source, stack);
        }
    };

    private static final MapCodec<SimpleBehavior> FLUID_BUCKET_CODEC = unitCodec(FLUID_BUCKET);
    private static final MapCodec<SimpleBehavior> EMPTY_FLUID_CONTAINER_CODEC = unitCodec(EMPTY_FLUID_CONTAINER);
    private static final MapCodec<SimpleBehavior> CAULDRON_IGNITION_CODEC = unitCodec(CAULDRON_IGNITION);
    private static final MapCodec<SimpleBehavior> MENGER_SPONGE_CODEC = unitCodec(MENGER_SPONGE);
    private static final MapCodec<SimpleBehavior> IRON_INGOT_CODEC = unitCodec(IRON_INGOT);
    private static final MapCodec<SimpleBehavior> BOWL_CODEC = unitCodec(BOWL);
    private static final MapCodec<SimpleBehavior> GOLDEN_APPLE_CODEC = unitCodec(GOLDEN_APPLE);
    private static final MapCodec<SimpleBehavior> RESIN_BLOCK_CODEC = unitCodec(RESIN_BLOCK);

    static {
        ((SimpleBehavior) FLUID_BUCKET).codec = FLUID_BUCKET_CODEC;
        ((SimpleBehavior) EMPTY_FLUID_CONTAINER).codec = EMPTY_FLUID_CONTAINER_CODEC;
        ((SimpleBehavior) CAULDRON_IGNITION).codec = CAULDRON_IGNITION_CODEC;
        ((SimpleBehavior) MENGER_SPONGE).codec = MENGER_SPONGE_CODEC;
        ((SimpleBehavior) IRON_INGOT).codec = IRON_INGOT_CODEC;
        ((SimpleBehavior) BOWL).codec = BOWL_CODEC;
        ((SimpleBehavior) GOLDEN_APPLE).codec = GOLDEN_APPLE_CODEC;
        ((SimpleBehavior) RESIN_BLOCK).codec = RESIN_BLOCK_CODEC;

        DISPENSE_BEHAVIOR_TYPES.register("fluid_bucket", () -> FLUID_BUCKET_CODEC);
        DISPENSE_BEHAVIOR_TYPES.register("empty_fluid_container", () -> EMPTY_FLUID_CONTAINER_CODEC);
        DISPENSE_BEHAVIOR_TYPES.register("cauldron_ignition", () -> CAULDRON_IGNITION_CODEC);
        DISPENSE_BEHAVIOR_TYPES.register("menger_sponge", () -> MENGER_SPONGE_CODEC);
        DISPENSE_BEHAVIOR_TYPES.register("iron_ingot", () -> IRON_INGOT_CODEC);
        DISPENSE_BEHAVIOR_TYPES.register("bowl", () -> BOWL_CODEC);
        DISPENSE_BEHAVIOR_TYPES.register("golden_apple", () -> GOLDEN_APPLE_CODEC);
        DISPENSE_BEHAVIOR_TYPES.register("resin_block", () -> RESIN_BLOCK_CODEC);
        DISPENSE_BEHAVIOR_TYPES.register("fluid_tank_minecart", () -> FluidTankMinecartItem.FluidTankMinecartDispenseBehavior.MAP_CODEC);
    }

    private static MapCodec<SimpleBehavior> unitCodec(DispenseBehavior instance) {
        return MapCodec.unit((SimpleBehavior) instance);
    }

    private abstract static class SimpleBehavior implements DispenseBehavior {
        @SuppressWarnings("NotNullFieldNotInitialized")
        MapCodec<SimpleBehavior> codec;

        @Override
        public MapCodec<? extends DispenseBehavior> codec() {
            return this.codec;
        }
    }

    /// 根据装满的液体容器返回其对应的空容器
    private static ItemStack emptyContainerFor(ItemStack filled) {
        if (filled.is(Items.HONEY_BOTTLE)) {
            return new ItemStack(Items.GLASS_BOTTLE);
        }
        return new ItemStack(Items.BUCKET);
    }

    public static void onModifyDefaultComponents(ModifyDefaultComponentsEvent event) {
        ModDispenserBehavior.prependBehavior(event, Items.IRON_INGOT, ModDispenserBehavior.IRON_INGOT);
        ModDispenserBehavior.prependBehavior(event, Items.BOWL, ModDispenserBehavior.BOWL);
        ModDispenserBehavior.prependBehavior(event, Items.GOLDEN_APPLE, ModDispenserBehavior.GOLDEN_APPLE);
        ModDispenserBehavior.prependBehavior(event, ModBlocks.RESIN_BLOCK, ModDispenserBehavior.RESIN_BLOCK);
        ModDispenserBehavior.prependBehavior(event, Items.MILK_BUCKET, ModDispenserBehavior.FLUID_BUCKET);
        ModDispenserBehavior.prependBehavior(event, Items.HONEY_BOTTLE, ModDispenserBehavior.FLUID_BUCKET);
        ModDispenserBehavior.setBehavior(event, ModBlocks.MENGER_SPONGE, ModDispenserBehavior.MENGER_SPONGE);
        ModDispenserBehavior.prependBehavior(event, ModItems.FLUID_TANK_MINECART, FluidTankMinecartItem.DISPENSE_BEHAVIOR);

        // 空桶与玻璃瓶：优先尝试从目标方块的流体能力抽取液体，未命中时降级到原版行为
        ModDispenserBehavior.prependBehavior(event, Items.BUCKET, ModDispenserBehavior.EMPTY_FLUID_CONTAINER);
        ModDispenserBehavior.prependBehavior(event, Items.GLASS_BOTTLE, ModDispenserBehavior.EMPTY_FLUID_CONTAINER);

        // 打火石与烈焰弹：点燃前方的原油容器，失败回退原版
        ModDispenserBehavior.prependBehavior(event, Items.FLINT_AND_STEEL, ModDispenserBehavior.CAULDRON_IGNITION);
        ModDispenserBehavior.prependBehavior(event, Items.FIRE_CHARGE, ModDispenserBehavior.CAULDRON_IGNITION);
    }

    private static void prependBehavior(
        ModifyDefaultComponentsEvent event,
        ItemLike item,
        DispenseBehavior... customBehaviors
    ) {
        event.modify(item, (components, context, key) -> {
            List<DispenseBehavior> merged = new ArrayList<>();
            Collections.addAll(merged, customBehaviors);
            Holder<List<DispenseBehavior>> existing = components.get(DataComponents.DISPENSE_BEHAVIOR);
            if (existing != null && !existing.value().isEmpty()) {
                merged.addAll(existing.value());
            } else {
                merged.add(DropItemDispenseBehavior.INSTANCE);
            }
            components.set(DataComponents.DISPENSE_BEHAVIOR, Holder.direct(List.copyOf(merged)));
        });
    }

    private static void setBehavior(
        ModifyDefaultComponentsEvent event,
        ItemLike item,
        DispenseBehavior... behaviors
    ) {
        event.modify(item, (components, context, key) ->
            components.set(DataComponents.DISPENSE_BEHAVIOR, Holder.direct(List.of(behaviors)))
        );
    }

    private static DispenseBehavior.DispenseResult ironIngot(BlockSource source, ItemStack stack) {
        BlockPos blockPos = source.pos().relative(source.state().getValue(DispenserBlock.FACING));
        ServerLevel level = source.level();
        if (level.getBlockState(blockPos).is(ModBlocks.HOLLOW_MAGNET_BLOCK)) {
            BlockState blockState = ModBlocks.FERRITE_CORE_MAGNET_BLOCK.get().defaultBlockState();
            if (blockState.hasProperty(MagnetBlock.LIT)) {
                blockState = blockState.setValue(MagnetBlock.LIT, level.hasNeighborSignal(blockPos));
            }
            level.setBlockAndUpdate(blockPos, blockState);
            stack.shrink(1);
            return DispenseBehavior.DispenseResult.success(stack);
        }
        List<IronGolem> entities =
            level
                .getEntities(EntityTypeTest.forClass(IronGolem.class), new AABB(blockPos), Entity::isAlive)
                .stream()
                .filter(e -> e.getHealth() < e.getMaxHealth())
                .toList();
        if (entities.isEmpty()) return DispenseBehavior.DispenseResult.failure();
        IronGolem ironGolem = entities.get(level.getRandom().nextInt(0, entities.size()));
        ironGolem.heal(25.0F);
        float g = 1.0F + (level.getRandom().nextFloat() - level.getRandom().nextFloat()) * 0.2F;
        ironGolem.playSound(SoundEvents.IRON_GOLEM_REPAIR, 1.0F, g);
        stack.shrink(1);
        for (ServerPlayer player : PlayerUtil.searchPlayerByPos(level, blockPos, 5)) {
            ModCriterionTriggers.REPAIR_IRON_GOLEM.get().trigger(player);
        }
        return DispenseBehavior.DispenseResult.success(stack);
    }

    private static DispenseBehavior.DispenseResult bowl(BlockSource blockSource, ItemStack bowlStack) {
        MushroomCow mushroomCow = EntityUtil.getAnyEntityOfClass(
            blockSource.level(), MushroomCow.class,
            new AABB(blockSource.pos().relative(blockSource.state().getValue(DirectionalBlock.FACING))),
            m -> !m.isBaby()
        );

        if (mushroomCow == null) return DispenseBehavior.DispenseResult.failure();

        ItemStack stewItem;
        SoundEvent sound;
        if (mushroomCow.stewEffects == null) {
            stewItem = new ItemStack(Items.MUSHROOM_STEW);
            sound = SoundEvents.MOOSHROOM_MILK;
        } else {
            stewItem = new ItemStack(Items.SUSPICIOUS_STEW);
            stewItem.set(DataComponents.SUSPICIOUS_STEW_EFFECTS, mushroomCow.stewEffects);
            mushroomCow.stewEffects = null;
            sound = SoundEvents.MOOSHROOM_MILK_SUSPICIOUSLY;
        }
        mushroomCow.playSound(sound, 1.0F, 1.0F);
        return DispenseBehavior.consumeWithRemainder(blockSource, bowlStack, stewItem);
    }

    private static DispenseBehavior.DispenseResult goldenApple(BlockSource blockSource, ItemStack stack) {
        ZombieVillager zombieVillager = EntityUtil.getAnyEntityOfClass(
            blockSource.level(), ZombieVillager.class,
            new AABB(blockSource.pos().relative(blockSource.state().getValue(DirectionalBlock.FACING))),
            z -> z.hasEffect(MobEffects.WEAKNESS) && !z.isConverting()
        );
        if (zombieVillager == null) return DispenseBehavior.DispenseResult.failure();
        zombieVillager.startConverting(ModDispenserBehavior.ANVILCRAFT_DISPENSER, zombieVillager.getRandom().nextInt(2401) + 3600);
        stack.shrink(1);
        return DispenseBehavior.DispenseResult.success(stack);
    }

    private static DispenseBehavior.DispenseResult resinBlock(BlockSource blockSource, ItemStack resinBlockItem) {
        if (ResinBlockItem.hasMob(resinBlockItem)) {
            ItemStack resin = ResinBlockItem.spawnMobFromItem(
                blockSource.level(), blockSource.pos().relative(blockSource.state().getValue(DirectionalBlock.FACING)), resinBlockItem
            );
            if (!resin.isEmpty()) {
                DropItemDispenseBehavior.spawnItem(blockSource, resin);
            }
            return DispenseBehavior.DispenseResult.success(resinBlockItem);
        } else {
            Mob mob = EntityUtil.getAnyEntityOfClass(
                blockSource.level(), Mob.class,
                new AABB(blockSource.pos().relative(blockSource.state().getValue(DirectionalBlock.FACING))),
                HasMobBlockItem::canMobBeSaved
            );
            if (mob == null) return DispenseBehavior.DispenseResult.failure();
            ItemStack mobResin = ResinBlockItem.saveMobInItem(blockSource.level(), mob, resinBlockItem);
            if (resinBlockItem.isEmpty()) return DispenseBehavior.DispenseResult.success(mobResin);

            ItemStack remainedMobResin = blockSource.blockEntity().insertItem(mobResin);
            if (!remainedMobResin.isEmpty()) {
                DropItemDispenseBehavior.spawnItem(blockSource, remainedMobResin);
            }
            return DispenseBehavior.DispenseResult.success(resinBlockItem);
        }
    }
}
