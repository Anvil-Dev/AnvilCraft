package dev.dubhe.anvilcraft.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.ConvertToMudDispenseBehavior;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ConvertToMudDispenseBehavior.class)
abstract class DispenseItemWaterBottleBehaviorMixin {
    @Inject(
        method = "execute("
                 + "Lnet/minecraft/core/dispenser/BlockSource;"
                 + "Lnet/minecraft/world/item/ItemStack;)"
                 + "Lnet/minecraft/core/dispenser/DispenseBehavior$DispenseResult;",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerLevel;"
                     + "getBlockState(Lnet/minecraft/core/BlockPos;)"
                     + "Lnet/minecraft/world/level/block/state/BlockState;"
        ),
        cancellable = true
    )
    public void takeLiquidFromCauldron(
        BlockSource source,
        ItemStack dispensed,
        CallbackInfoReturnable<DispenseBehavior.DispenseResult> cir,
        @Local(name = "level") ServerLevel level,
        @Local(name = "target") BlockPos target
    ) {
        BlockState state = level.getBlockState(target);
        if (state.is(Blocks.CAULDRON)) {
            level.setBlockAndUpdate(target, Blocks.WATER_CAULDRON.defaultBlockState());
            cir.setReturnValue(DispenseBehavior.consumeWithRemainder(source, dispensed, new ItemStack(Items.GLASS_BOTTLE)));
            return;
        }
        if (state.is(Blocks.WATER_CAULDRON) && state.getValue(LayeredCauldronBlock.LEVEL) < 3) {
            level.setBlockAndUpdate(
                target,
                Blocks.WATER_CAULDRON
                    .defaultBlockState()
                    .setValue(LayeredCauldronBlock.LEVEL, state.getValue(LayeredCauldronBlock.LEVEL) + 1)
            );
            cir.setReturnValue(DispenseBehavior.consumeWithRemainder(source, dispensed, new ItemStack(Items.GLASS_BOTTLE)));
        }
    }
}
