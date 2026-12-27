package dev.dubhe.anvilcraft.event;

import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.api.hammer.IHammerChangeable;
import dev.dubhe.anvilcraft.api.hammer.IHammerRemovable;
import dev.dubhe.anvilcraft.block.AbstractStoragePortBlock;
import dev.dubhe.anvilcraft.block.RedstoneWireBlock;
import dev.dubhe.anvilcraft.block.batch.BaseBatchCraftingBlock;
import dev.dubhe.anvilcraft.block.entity.CreativeCrateBlockEntity;
import dev.dubhe.anvilcraft.block.entity.StoragePortBlockEntity;
import dev.dubhe.anvilcraft.init.block.ModBlockTags;
import dev.dubhe.anvilcraft.init.block.ModBlocks;
import dev.dubhe.anvilcraft.init.item.ModItemTags;
import dev.dubhe.anvilcraft.item.AnvilHammerItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.ParticleUtils;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import org.jspecify.annotations.Nullable;

import java.util.function.Supplier;

@EventBusSubscriber(modid = AnvilCraft.MOD_ID)
public class BlockEventListener {
    @SubscribeEvent
    public static void updateCornerWires(BlockEvent.NeighborNotifyEvent event) {
        if (event.getLevel() instanceof Level level && !level.isClientSide()) {
            RedstoneWireBlock.neighborChangedAroundSupport(level, event.getPos(), event.getState().getBlock());
        }
    }

    /**
     * 侦听左键方块事件
     *
     * @param event 左键方块事件
     */
    @SubscribeEvent
    public static void anvilHammerAttack(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getAction() != PlayerInteractEvent.LeftClickBlock.Action.START
            || !(event.getItemStack().getItem() instanceof AnvilHammerItem)) {
            return;
        }
        // 客户端取消挖掘后不会发送中止包，服务端也必须阻止原版挖掘开始。
        event.setCanceled(true);
        AnvilHammerItem.dropAnvil(event.getEntity(), event.getLevel(), event.getPos());
    }

    @SubscribeEvent
    public static void onCreativeCrateAttack(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getLevel().getBlockEntity(event.getPos()) instanceof CreativeCrateBlockEntity crate
            && !crate.getItemStackHandler().getStackInSlot(0).isEmpty()
            && !StoragePortBlockEntity.isEdgeHit(BlockEventListener.aimHit(event.getEntity()))) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void clickStoragePortEvent(PlayerInteractEvent.LeftClickBlock event) {
        Level level = event.getLevel();
        Player player = event.getEntity();
        BlockPos pos = event.getPos();
        if (!(level.getBlockState(pos).getBlock() instanceof AbstractStoragePortBlock portBlock)) {
            return;
        }
        // 交互区域之外（例如模型外边缘一像素框架）：敲掉逻辑，不拦截
        if (!portBlock.interceptsLeftClick(level, pos, player, BlockEventListener.aimHit(player))) {
            return;
        }
        // 取消事件，阻止挖掘（客户端与服务端都会触发本事件）
        event.setCanceled(true);

    }

    /**
     * 沿玩家视线做射线检测，得到精确的瞄准位置（左键事件本身不提供命中点）。
     */
    @Nullable
    private static BlockHitResult aimHit(Player player) {
        HitResult pick = player.pick(player.blockInteractionRange(), 1.0F, false);
        return pick instanceof BlockHitResult hitResult ? hitResult : null;
    }

    /**
     * 主手铁砧锤、副手持有方块且目标为普通方块时，取消使用物品事件，
     * 使服务端不进入铁砧锤长按，配合客户端完成副手方块放置。
     */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void anvilHammerUseItem(PlayerInteractEvent.RightClickItem event) {
        Player player = event.getEntity();
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        if (!player.getMainHandItem().is(ModItemTags.ANVIL_HAMMER)) return;
        HitResult hit = player.pick(player.blockInteractionRange(), 1.0F, false);
        if (hit instanceof BlockHitResult blockHit && AnvilHammerItem.shouldPlaceOffhandBlock(player, event.getLevel(), blockHit)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void useMagnetBlockWithOffhandItem(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        if (event.getHand() != InteractionHand.MAIN_HAND
            || !player.isShiftKeyDown()
            || !player.getMainHandItem().isEmpty()
            || !event.getLevel().getBlockState(event.getPos()).is(ModBlocks.MAGNET_BLOCK)) {
            return;
        }
        event.setUseBlock(TriState.TRUE);
    }

    @SubscribeEvent
    public static void useRuinsBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().getBlockState(event.getPos()).is(ModBlocks.RUINS_BLOCK)) {
            event.setUseBlock(TriState.TRUE);
        }
    }

    /**
     * 侦听右键方块事件
     *
     * @param event 右键方块事件
     */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        InteractionHand hand = event.getHand();
        ItemStack stack = player.getItemInHand(hand);
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        BlockState targetState = level.getBlockState(pos);
        if (stack.is(ModItemTags.ANVIL_HAMMER)) {
            if (level.isClientSide() || player.isSpectator()) return;
            if (player.isShiftKeyDown() && !targetState.is(ModBlockTags.HAMMER_REMOVABLE)
                && !(targetState.getBlock() instanceof IHammerRemovable)) {
                return;
            }
            boolean canHammerInteract = AnvilHammerItem.ableToUseAnvilHammer(level, pos, player);
            if (!player.getAbilities().mayBuild && !(canHammerInteract && targetState.getBlock() instanceof IHammerChangeable)) return;
            if (!canHammerInteract && AnvilHammerItem.findModifyableProperty(targetState) != null) return;
            if (canHammerInteract || (!targetState.is(BlockTags.CAULDRONS) && !targetState.is(ModBlockTags.ANVIL_HAMMER_DENYLIST)
                && !AnvilHammerItem.shouldPlaceOffhandBlock(player, level, event.getHitVec()))) {
                event.setCancellationResult(InteractionResult.SUCCESS);
                event.setCanceled(true);
            }
        } else if (
            stack.is(Items.IRON_BLOCK)
            && (targetState.is(Blocks.CHIPPED_ANVIL) || targetState.is(Blocks.DAMAGED_ANVIL))
            && player.isShiftKeyDown()
        ) {
            onAnvilFixed(level, stack, pos, targetState);
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
        } else if (targetState.getBlock() instanceof BaseBatchCraftingBlock target && player.isShiftKeyDown()) {
            for (Supplier<BaseBatchCraftingBlock> getter : BaseBatchCraftingBlock.getBatchCraftingBlockGetters()) {
                BaseBatchCraftingBlock block = getter.get();
                if (!stack.is(block.getToastSymbol())) continue;
                if (!level.isClientSide) {
                    level.setBlockAndUpdate(pos, BaseBatchCraftingBlock.copy(targetState, block.defaultBlockState()));
                    Block.popResourceFromFace(level, pos, Direction.UP, target.getToastSymbol().getDefaultInstance().copyWithCount(1));
                    stack.shrink(1);
                }
                event.setCancellationResult(InteractionResult.CONSUME);
                event.setCanceled(true);
                return;
            }
        }
    }

    public static void onAnvilFixed(LevelAccessor level, ItemStack item, BlockPos pos, BlockState state) {
        if (!state.is(Blocks.CHIPPED_ANVIL) && !state.is(Blocks.DAMAGED_ANVIL)) return;
        RandomSource random = level.getRandom();
        double chance = random.nextDouble();
        item.shrink(1);
        if (chance >= AnvilCraft.CONFIG.world.chippedAnvilRepairChance) return;
        Direction facing = state.getValue(AnvilBlock.FACING);
        BlockState intact = Blocks.ANVIL.defaultBlockState().setValue(AnvilBlock.FACING, facing);
        if (state.is(Blocks.CHIPPED_ANVIL)) {
            level.setBlock(pos, intact, 3);
            level.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
            ParticleUtils.spawnParticles(level, pos, 10, 1.0, 1.0, true, ParticleTypes.HAPPY_VILLAGER);
        } else if (state.is(Blocks.DAMAGED_ANVIL)) {
            if (chance < AnvilCraft.CONFIG.world.damagedAnvilRepairChance) {
                level.setBlock(pos, intact, 3);
                level.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
                ParticleUtils.spawnParticles(level, pos, 10, 1.0, 1.0, true, ParticleTypes.HAPPY_VILLAGER);
                return;
            }
            BlockState chipped = Blocks.CHIPPED_ANVIL.defaultBlockState().setValue(AnvilBlock.FACING, facing);
            level.setBlock(pos, chipped, 3);
            level.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
            ParticleUtils.spawnParticles(level, pos, 10, 1.0, 1.0, true, ParticleTypes.HAPPY_VILLAGER);
        }
    }
}
