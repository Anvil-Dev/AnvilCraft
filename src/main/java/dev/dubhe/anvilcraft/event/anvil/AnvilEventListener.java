package dev.dubhe.anvilcraft.event.anvil;

import dev.anvilcraft.lib.v2.recipe.util.InWorldRecipeContext;
import dev.anvilcraft.lib.v2.recipe.util.InWorldRecipeManager;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.api.IHasMultiBlock;
import dev.dubhe.anvilcraft.api.anvil.IAnvilBehavior;
import dev.dubhe.anvilcraft.api.entity.fakeplayer.AnvilCraftFakePlayers;
import dev.dubhe.anvilcraft.api.event.AnvilEvent;
import dev.dubhe.anvilcraft.block.EmberAnvilBlock;
import dev.dubhe.anvilcraft.block.FrostAnvilBlock;
import dev.dubhe.anvilcraft.block.GiantAnvilBlock;
import dev.dubhe.anvilcraft.block.NeoforgeBlock;
import dev.dubhe.anvilcraft.block.TranscendenceAnvilBlock;
import dev.dubhe.anvilcraft.block.entity.FishTankBlockEntity;
import dev.dubhe.anvilcraft.block.entity.LargeCauldronBlockEntity;
import dev.dubhe.anvilcraft.block.multipart.AbstractMultiPartBlock;
import dev.dubhe.anvilcraft.entity.FallingGiantAnvilEntity;
import dev.dubhe.anvilcraft.init.block.ModBlockEntities;
import dev.dubhe.anvilcraft.init.block.ModBlocks;
import dev.dubhe.anvilcraft.init.recipe.ModRecipeTriggers;
import dev.dubhe.anvilcraft.recipe.anvil.outcome.DamageAnvil;
import dev.dubhe.anvilcraft.recipe.anvil.procedural.ProceduralProcessStepManager;
import dev.dubhe.anvilcraft.recipe.anvil.util.FishTankRecipes;
import dev.dubhe.anvilcraft.util.BlockMiningEffect;
import dev.dubhe.anvilcraft.util.BreakBlockUtil;
import dev.dubhe.anvilcraft.util.TriggerUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForge;

import java.util.List;
import java.util.Optional;

@EventBusSubscriber(modid = AnvilCraft.MOD_ID)
public class AnvilEventListener {

    private static boolean behaviorRegistered = false;

    /**
     * 侦听铁砧落地事件
     *
     * @param event 铁砧落地事件
     */
    @SubscribeEvent
    public static void onLand(AnvilEvent.OnLand event) {
        if (!behaviorRegistered) {
            IAnvilBehavior.register();
            behaviorRegistered = true;
        }
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        final BlockState blockState = level.getBlockState(pos);
        MinecraftServer server = level.getServer();
        if (null == server) return;
        TriggerUtil.anvilOnGround(level, pos);
        final BlockPos hitBlockPos = pos.below();
        final BlockState hitBlockState = level.getBlockState(hitBlockPos);
        boolean hitsLargeCauldron = hitBlockState.is(ModBlocks.LARGE_CAULDRON);
        if (hitsLargeCauldron && event.getEntity() instanceof FallingGiantAnvilEntity) {
            LargeCauldronBlockEntity cauldron = LargeCauldronBlockEntity.getMain(level, hitBlockPos, hitBlockState);
            if (cauldron != null && cauldron.handleGiantAnvilImpact(event)) {
                handleBehaviors(level, hitBlockPos, hitBlockState, event);
                return;
            }
        }
        BlockPos breakBlockPos = hitBlockPos;
        if (hitBlockState.getBlock() instanceof AbstractMultiPartBlock<?> multiPartBlock) {
            BlockPos mainPartPos = multiPartBlock.getMainPartPos(hitBlockPos, hitBlockState);
            if (level.getBlockState(mainPartPos).is(multiPartBlock)) breakBlockPos = mainPartPos;
        }
        BlockState breakBlockState = level.getBlockState(breakBlockPos);
        if (hasStonecutterBelow(level, breakBlockPos, breakBlockState)) {
            brokeBlock(level, breakBlockPos, event);
            return;
        }
        // 直接砸锅仅走巨型铁砧专用流程，砸中锅上方的方块仍可触发压榨。
        if (!hitsLargeCauldron && !ProceduralProcessStepManager.checkAnyMatches(event)) {
            handleNeoAnvilRecipe(event);
        }
        if (handleBehaviors(level, hitBlockPos, hitBlockState, event)) return;
        if (blockState.is(ModBlocks.NEOFORGE)) {
            if (event.getFallDistance() > 1) {
                if (level.random.nextDouble() < AnvilCraft.CONFIG.world.neoforgeAnvilDamageChance) {
                    NeoforgeBlock.damage(level, pos);
                }
            }
        }
    }

    private static boolean handleBehaviors(
        Level level,
        BlockPos hitBlockPos,
        BlockState hitBlockState,
        AnvilEvent.OnLand event
    ) {
        for (IAnvilBehavior behavior : IAnvilBehavior.findMatching(hitBlockState)) {
            if (behavior.handle(level, hitBlockPos, hitBlockState, event.getFallDistance(), event)) return true;
        }
        return false;
    }

    public static void handleNeoAnvilRecipe(AnvilEvent.OnLand event) {
        Level level = event.getLevel();
        if (!(level instanceof ServerLevel serverLevel)) return;
        NeoForge.EVENT_BUS.post(new AnvilEvent.BeforeInWorldRecipe(event));
        try {
            BlockPos pos = event.getPos();
            FallingBlockEntity entity = event.getEntity();
            InWorldRecipeManager manager = level.getRecipeManager().anvillib$getInWorldRecipeManager();
            InWorldRecipeContext context = new InWorldRecipeContext(serverLevel, pos.getCenter().subtract(0.0, 0.5, 0.0), entity);
            BlockPos fishTankPos = pos.below();
            BlockState fishTankState = level.getBlockState(fishTankPos);
            FishTankBlockEntity fishTank = ModBlockEntities.FISH_TANK.get().isValid(fishTankState)
                ? level.getBlockEntity(fishTankPos, ModBlockEntities.FISH_TANK.get()).orElse(null)
                : null;
            if (fishTank != null) fishTank.beginRecipeProcessing();
            try {
                if (fishTank == null || !FishTankRecipes.trigger(manager, context, fishTank)) {
                    manager.trigger(ModRecipeTriggers.ON_ANVIL_FALL_ON, context);
                }
                boolean damageAnvil = context.get(DamageAnvil.DAMAGE_ANVIL);
                if (!event.isAnvilDamage()) event.setAnvilDamage(damageAnvil);
                GiantAnvilBlock.SUPPRESS_DROPS.set(true);
                try {
                    context.accept();
                } finally {
                    GiantAnvilBlock.SUPPRESS_DROPS.set(false);
                }
            } finally {
                if (fishTank != null) fishTank.finishRecipeProcessing();
            }
        } finally {
            NeoForge.EVENT_BUS.post(new AnvilEvent.AfterInWorldRecipe(event));
        }
    }

    private static boolean hasStonecutterBelow(Level level, BlockPos pos, BlockState state) {
        if (state.getBlock() instanceof AbstractMultiPartBlock<?> multiPartBlock) {
            return hasStonecutterBelowAnyPart(level, pos, state, multiPartBlock);
        }
        return level.getBlockState(pos.below()).is(Blocks.STONECUTTER);
    }

    private static <P extends Enum<P>> boolean hasStonecutterBelowAnyPart(
        Level level,
        BlockPos mainPartPos,
        BlockState mainPartState,
        AbstractMultiPartBlock<P> multiPartBlock
    ) {
        for (P part : multiPartBlock.getParts()) {
            BlockPos partPos = mainPartPos.offset(multiPartBlock.offsetFrom(mainPartState, part));
            if (level.getBlockState(partPos).is(multiPartBlock)
                && level.getBlockState(partPos.below()).is(Blocks.STONECUTTER)) {
                return true;
            }
        }
        return false;
    }

    private static void brokeBlock(Level level, BlockPos pos, AnvilEvent.OnLand event) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        BlockState state = level.getBlockState(pos);
        // noinspection deprecation
        if (state.getBlock().getExplosionResistance() >= 1200.0) event.setAnvilDamage(true);
        if (state.getDestroySpeed(level, pos) < 0) return;

        BlockMiningEffect miningEffect = BlockMiningEffect.fromAnvil(event.getEntity().getBlockState().getBlock())
            .orElse(BlockMiningEffect.NORMAL);
        ItemStack dummyTool = BreakBlockUtil.createTool(serverLevel, state, miningEffect);
        if (miningEffect.isDisintegration()) {
            BreakBlockUtil.dropExperience(serverLevel, pos, state, miningEffect);
        }
        state.spawnAfterBreak(serverLevel, pos, dummyTool, false);
        if (state.getBlock() instanceof IHasMultiBlock multiBlock) {
            multiBlock.onRemove(level, pos, state);
        }

        List<ItemStack> drops = BreakBlockUtil.drop(serverLevel, pos, miningEffect);
        Vec3 dropPos = pos.getCenter();
        for (ItemStack drop : drops) {
            if (drop.isEmpty()) {
                continue;
            }
            int maxStackSize = drop.getMaxStackSize();
            for (int remaining = drop.getCount(); remaining > 0; remaining -= maxStackSize) {
                ItemEntity item = new ItemEntity(
                    level, dropPos.x, dropPos.y, dropPos.z,
                    drop.copyWithCount(Math.min(remaining, maxStackSize)), 0d, 0d, 0d
                );
                item.anvilcraft$setIsAdsorbable(true);
                level.addFreshEntity(item);
            }
        }
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
    }

    /**
     * 侦听铁砧伤害实体事件
     *
     * @param event 铁砧伤害实体事件
     */
    @SubscribeEvent
    public static void onAnvilHurtEntity(AnvilEvent.HurtEntity event) {
        Entity hurtedEntity = event.getHurtedEntity();
        if (!(hurtedEntity instanceof LivingEntity entity) || entity.isBaby()) return;
        if (!(hurtedEntity.level() instanceof ServerLevel serverLevel)) return;
        if (!entity.isAlive()) return;
        if (entity.isDeadOrDying()) return;
        if (entity.hurtTime > 0) return;
        float damage = event.getDamage();
        float maxHealth = entity.getMaxHealth();
        double rate = damage / maxHealth;
        if (rate < 0.4) return;
        FallingBlockEntity eventEntity = event.getEntity();
        DamageSource source = entity.level().damageSources().anvil(eventEntity);
        if (entity.isInvulnerableTo(source)) return;
        Vec3 pos = entity.position();
        LootParams.Builder builder = new LootParams.Builder(serverLevel)
            .withParameter(LootContextParams.DAMAGE_SOURCE, source)
            .withOptionalParameter(LootContextParams.DIRECT_ATTACKING_ENTITY, eventEntity)
            .withOptionalParameter(LootContextParams.ATTACKING_ENTITY, eventEntity)
            .withParameter(LootContextParams.THIS_ENTITY, entity)
            .withParameter(LootContextParams.ORIGIN, pos);
        Block anvil = eventEntity.getBlockState().getBlock();
        switch (anvil) {
            case FrostAnvilBlock ignored -> AnvilEventListener.dropExps(
                serverLevel,
                entity,
                pos,
                rate
            );
            case EmberAnvilBlock ignored -> AnvilEventListener.dropItems(
                serverLevel,
                entity,
                rate,
                builder,
                true,
                false
            );
            case TranscendenceAnvilBlock ignored -> AnvilEventListener.dropItems(
                serverLevel,
                entity,
                rate,
                builder,
                true,
                true
            );
            default -> AnvilEventListener.dropItems(
                serverLevel,
                entity,
                rate,
                builder,
                false,
                false
            );
        }
        TriggerUtil.anvilLooting(serverLevel, BlockPos.containing(pos), entity);
    }

    private static void dropItems(
        ServerLevel level,
        LivingEntity entity,
        double rate,
        LootParams.Builder builder,
        boolean enableKiller,
        boolean enableLooting5
    ) {
        Optional<ServerPlayer> killerOp = Optional.empty();
        try {
            if (enableKiller) {
                ServerPlayer killer = AnvilCraftFakePlayers.getKiller().offerPlayer(level);
                killerOp = Optional.of(killer);
                builder.withParameter(LootContextParams.DAMAGE_SOURCE, entity.level().damageSources().playerAttack(killer))
                    .withParameter(LootContextParams.ATTACKING_ENTITY, killer)
                    .withParameter(LootContextParams.LAST_DAMAGE_PLAYER, killer);
                if (enableLooting5) {
                    AnvilCraftFakePlayers.getKiller().enableLooting5(level, killer);
                }
            }
            LootParams lootParams = builder.create(LootContextParamSets.ENTITY);
            LootTable lootTable = level.getServer().reloadableRegistries().getLootTable(entity.getLootTable());
            lootTable.getRandomItems(lootParams, entity::spawnAtLocation);
            if (rate >= 0.6) lootTable.getRandomItems(lootParams, entity::spawnAtLocation);
            if (rate >= 0.8) lootTable.getRandomItems(lootParams, entity::spawnAtLocation);
        } finally {
            killerOp.ifPresent(killer -> AnvilCraftFakePlayers.getKiller().disable(killer));
        }
    }

    private static void dropExps(
        ServerLevel level,
        LivingEntity entity,
        Vec3 pos,
        double rate
    ) {
        ServerPlayer killer = AnvilCraftFakePlayers.getKiller().offerPlayer(level);
        try {
            int baseExp = entity.getExperienceReward(level, killer);
            int expMultiplier = 1;
            if (rate >= 0.8) {
                expMultiplier = 3;
            } else if (rate >= 0.6) {
                expMultiplier = 2;
            }
            ExperienceOrb.award(level, pos, baseExp * expMultiplier);
        } finally {
            AnvilCraftFakePlayers.getKiller().disable(killer);
        }
    }
}
