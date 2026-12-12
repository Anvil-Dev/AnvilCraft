package dev.dubhe.anvilcraft.item.block;

import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.api.tooltip.providers.IItemTooltipProvider;
import dev.dubhe.anvilcraft.block.entity.HasMobBlockEntity;
import dev.dubhe.anvilcraft.init.item.ModComponents;
import dev.dubhe.anvilcraft.item.property.component.SavedEntity;
import dev.dubhe.anvilcraft.util.ResentmentUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

import java.util.Optional;
import java.util.function.Consumer;

public class HasMobBlockItem extends BlockItem implements IItemTooltipProvider {
    public HasMobBlockItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public void appendItemTooltip(
        ItemStack stack,
        TooltipContext context,
        TooltipDisplay display,
        Consumer<Component> builder,
        TooltipFlag tooltipFlag
    ) {
        if (!HasMobBlockItem.hasMob(stack)) return;
        Optional.ofNullable(context.level()).ifPresent(level -> {
            SavedEntity savedEntity = stack.get(ModComponents.SAVED_ENTITY);
            if (savedEntity == null) return;
            Entity entity = HasMobBlockItem.getMobFromItem(level, stack);
            if (entity == null) return;
            builder.accept(Component.literal("- ")
                .append(entity.getDisplayName())
                .withStyle(ChatFormatting.DARK_GRAY));
            int resentment = savedEntity.isMonster() && entity instanceof LivingEntity livingEntity
                ? ResentmentUtil.getResentment(livingEntity)
                : 0;
            builder.accept(Component.translatable(
                "tooltip.anvilcraft.item.resin_block.resentment",
                resentment
            ).withStyle(ChatFormatting.DARK_RED));
        });
    }

    @Override
    public void onBlockPlacedBy(
        BlockPlaceContext context,
        Level level,
        BlockPos pos,
        BlockState state,
        @Nullable Player player,
        ItemStack stack
    ) {
        if (HasMobBlockItem.hasMob(stack)) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof HasMobBlockEntity hmbe) {
                hmbe.setEntity(HasMobBlockItem.getMobFromItem(level, stack));
            }
        }
        super.onBlockPlacedBy(context, level, pos, state, player, stack);
    }

    public static boolean hasMob(ItemStack stack) {
        return stack.has(ModComponents.SAVED_ENTITY);
    }

    /// 获取物品中的实体
    public static @Nullable Entity getMobFromItem(Level level, ItemStack stack) {
        if (!HasMobBlockItem.hasMob(stack)) return null;
        SavedEntity savedEntity = stack.get(ModComponents.SAVED_ENTITY);
        // make idea happy
        if (savedEntity == null) return null;
        return savedEntity.toEntity(level);
    }

    @SuppressWarnings("deprecation")
    public static ItemStack saveMobInItem(Level level, Mob entity, @Nullable Player player, ItemStack stack) {
        if (level.isClientSide()) {
            if (player == null) AnvilCraft.LOGGER.warn("why a dispenser run saveMobInItem in client side???");
            Item item = stack.getItem();
            if (item instanceof ResinBlockItem) {
                BlockPos blockPos = entity.getOnPos();
                BlockState blockState = ((ResinBlockItem) item).getBlock().defaultBlockState();
                BlockSoundSet soundSet = blockState.getSounds(level, blockPos, player);
                soundSet.placeSound().ifPresent(
                    sound -> level.playSound(
                        player,
                        blockPos,
                        sound,
                        SoundSource.BLOCKS,
                        (soundSet.volume() + 1.0F) / 2.0F,
                        soundSet.pitch() * 0.8F
                    )
                );
            }
            return ItemStack.EMPTY;
        }

        SavedEntity savedEntity = SavedEntity.fromEntity(entity);
        ItemStack newStack = stack.split(1);
        newStack.set(ModComponents.SAVED_ENTITY, savedEntity);
        if (entity instanceof Villager villager) {
            villager.releasePoi(MemoryModuleType.HOME);
            villager.releasePoi(MemoryModuleType.JOB_SITE);
            villager.releasePoi(MemoryModuleType.POTENTIAL_JOB_SITE);
            villager.releasePoi(MemoryModuleType.MEETING_POINT);
        }
        entity.remove(Entity.RemovalReason.DISCARDED);
        if (player != null) player.getInventory().placeItemBackInInventory(newStack, Prediction.SERVER_ONLY);
        return newStack;
    }

    public static ItemStack saveMobInItem(Level level, Mob entity, ItemStack stack) {
        return HasMobBlockItem.saveMobInItem(level, entity, null, stack);
    }

    public static boolean canMobBeSaved(Mob entity, @Nullable Player player, @Nullable ItemStack stack) {
        if (player != null && player.getAbilities().instabuild) {
            return true;
        }
        if (stack != null && ResinBlockItem.hasMob(stack)) {
            return false;
        }
        if (entity.getBbHeight() > 2 || entity.getBbWidth() > 1.5) {
            return false;
        }
        return !(entity instanceof Monster) || entity.hasEffect(MobEffects.WEAKNESS);
    }

    public static boolean canMobBeSaved(Mob entity) {
        return HasMobBlockItem.canMobBeSaved(entity, null, null);
    }
}
