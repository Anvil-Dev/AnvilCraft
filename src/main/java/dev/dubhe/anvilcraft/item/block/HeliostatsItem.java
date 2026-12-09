package dev.dubhe.anvilcraft.item.block;

import dev.dubhe.anvilcraft.api.tooltip.providers.IItemTooltipProvider;
import dev.dubhe.anvilcraft.block.entity.HeliostatsBlockEntity;
import dev.dubhe.anvilcraft.block.heatable.HeatableBlock;
import dev.dubhe.anvilcraft.init.block.ModBlocks;
import dev.dubhe.anvilcraft.init.item.ModComponents;
import dev.dubhe.anvilcraft.item.property.component.HeliostatsData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

import java.util.function.Consumer;

public class HeliostatsItem extends BlockItem implements IItemTooltipProvider {
    public HeliostatsItem(Block block, Properties properties) {
        super(block, properties);
    }

    /// 磁盘中是否存储有数据
    public static boolean hasDataStored(ItemStack stack) {
        return stack.has(ModComponents.HELIOSTATS_DATA);
    }

    /// 获取存储的数据
    @SuppressWarnings("DataFlowIssue")
    public static BlockPos getData(ItemStack stack) {
        HeliostatsData heliostatsData = stack.get(ModComponents.HELIOSTATS_DATA);
        return heliostatsData.pos();
    }

    public static void deleteData(ItemStack stack) {
        stack.remove(ModComponents.HELIOSTATS_DATA);
    }

    @Override
    public boolean supportsEnchantment(ItemStack stack, Holder<Enchantment> enchantment) {
        return false;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return HeliostatsItem.hasDataStored(stack);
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
        if (!level.isClientSide()) {
            if (!HeliostatsItem.hasDataStored(stack)) {
                if (player != null) {
                    player.sendOverlayMessage(
                        Component.translatable("block.anvilcraft.heliostats.placement_no_pos")
                            .withStyle(ChatFormatting.RED)
                    );
                }
            } else {
                BlockPos irritatePos = HeliostatsItem.getData(stack);
                BlockEntity entity = level.getBlockEntity(pos);
                if (entity instanceof HeliostatsBlockEntity e && !e.setIrritatePos(irritatePos) && player != null) {
                    player.sendOverlayMessage(
                        Component.translatable("block.anvilcraft.heliostats.invalid_placement")
                            .withStyle(ChatFormatting.RED)
                    );
                }
            }
        }
        super.onBlockPlacedBy(context, level, pos, state, player, stack);
    }

    @Override
    public void appendItemTooltip(
        ItemStack stack,
        TooltipContext context,
        TooltipDisplay display,
        Consumer<Component> builder,
        TooltipFlag tooltipFlag
    ) {
        if (HeliostatsItem.hasDataStored(stack)) {
            BlockPos pos = HeliostatsItem.getData(stack);
            builder.accept(
                Component.translatable("item.anvilcraft.heliostats.pos_set", pos.toShortString())
                    .withStyle(Style.EMPTY.applyFormat(ChatFormatting.GRAY))
            );
        }
    }

    @Override
    protected @Nullable Holder<SoundEvent> getPlaceSound(BlockState state, Level world, BlockPos pos, @Nullable Player entity) {
        return ModBlocks.HELIOSTATS.getDefaultState().getSounds(world, pos, entity).placeSound().orElse(null);
    }

    @SuppressWarnings("deprecation")
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        boolean sneaking = player != null && player.isShiftKeyDown();
        if (sneaking && HeliostatsItem.hasDataStored(context.getItemInHand())) {
            HeliostatsItem.deleteData(context.getItemInHand());
            return InteractionResult.SUCCESS;
        }
        BlockState blockState = level.getBlockState(context.getClickedPos());
        if (!sneaking && blockState.is(this.getBlock())
            && level.getBlockEntity(context.getClickedPos()) instanceof HeliostatsBlockEntity blockEntity) {
            if (!level.isClientSide()) {
                ItemStack stack = context.getItemInHand();
                BlockPos target = blockEntity.getIrritatePos();
                if (HeliostatsItem.hasDataStored(stack)) {
                    if (target == null && !blockEntity.setIrritatePos(HeliostatsItem.getData(stack)) && player != null) {
                        player.sendOverlayMessage(
                            Component.translatable("block.anvilcraft.heliostats.invalid_placement")
                                .withStyle(ChatFormatting.RED)
                        );
                    }
                } else if (target != null) {
                    stack.set(ModComponents.HELIOSTATS_DATA, new HeliostatsData(target));
                }
            }
            return InteractionResult.SUCCESS;
        }
        if (blockState.is(Blocks.NETHERITE_BLOCK)
            || blockState.getBlock() instanceof HeatableBlock
        ) {
            ItemStack stack = context.getItemInHand();
            if (HeliostatsItem.hasDataStored(stack)) {
                InteractionResult result = super.useOn(context);
                if (result != InteractionResult.FAIL) {
                    BlockSoundSet soundSet = blockState.getSounds(level, context.getClickedPos(), context.getPlayer());
                    soundSet.placeSound().ifPresent(
                        sound -> level.playSound(
                            context.getPlayer(),
                            context.getClickedPos(),
                            sound,
                            SoundSource.BLOCKS
                        )
                    );
                }
                return result;
            } else {
                BlockPos clickPos = context.getClickedPos();
                stack.set(ModComponents.HELIOSTATS_DATA, new HeliostatsData(clickPos));
            }
            return InteractionResult.SUCCESS;
        } else {
            return super.useOn(context);
        }
    }

    @Override
    public InteractionResult use(
        Level level, Player player, InteractionHand usedHand) {
        if (!level.isClientSide() && player.isShiftKeyDown()) {
            ItemStack itemStack = player.getItemInHand(usedHand);
            if (HeliostatsItem.hasDataStored(itemStack)) {
                HeliostatsItem.deleteData(itemStack);
            }
            return InteractionResult.SUCCESS;
        }
        return super.use(level, player, usedHand);
    }
}
