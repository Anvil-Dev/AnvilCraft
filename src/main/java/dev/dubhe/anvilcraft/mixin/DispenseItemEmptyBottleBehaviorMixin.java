package dev.dubhe.anvilcraft.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.core.dispenser.FillBottleDispenseBehavior;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FillBottleDispenseBehavior.class)
abstract class DispenseItemEmptyBottleBehaviorMixin {
    @Shadow
    private DispenseBehavior.DispenseResult takeLiquid(BlockSource source, ItemStack dispensed, ItemStack filledItemStack) {
        throw new AssertionError();
    }

    @Inject(
        method = "execute(Lnet/minecraft/core/dispenser/BlockSource;Lnet/minecraft/world/item/ItemStack;)"
                 + "Lnet/minecraft/core/dispenser/DispenseBehavior$DispenseResult;",
        at = @At("RETURN"),
        cancellable = true
    )
    public void takeLiquidFromCauldron(
        BlockSource source,
        ItemStack dispensed,
        CallbackInfoReturnable<DispenseBehavior.DispenseResult> cir
    ) {
        if (cir.getReturnValue().shouldStop()) return;
        ServerLevel serverLevel = source.level();
        BlockPos blockPos = source.pos().relative(source.state().getValue(DispenserBlock.FACING));
        BlockState state = serverLevel.getBlockState(blockPos);
        if (state.is(Blocks.WATER_CAULDRON)) {
            LayeredCauldronBlock.lowerFillLevel(state, serverLevel, blockPos);
            cir.setReturnValue(this.takeLiquid(
                source,
                dispensed,
                PotionContents.createItemStack(Items.POTION, Potions.WATER)
            ));
        }
    }
}
