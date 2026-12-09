package dev.dubhe.anvilcraft.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.dubhe.anvilcraft.api.sliding.SlidingBlockStructureResolver;
import dev.dubhe.anvilcraft.util.PistonMoveGuard;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.piston.PistonStructureResolver;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(PistonStructureResolver.class)
abstract class PistonStructureResolverMixin {
    @Shadow
    @Final
    private List<BlockPos> toPush;

    @Shadow
    @Final
    private List<BlockPos> toDestroy;

    @Shadow
    @Final
    private Level level;

    @Shadow
    @Final
    private Direction pushDirection;

    @Inject(method = "resolve", at = @At("RETURN"))
    private void onPistonResolve(CallbackInfoReturnable<Boolean> cir) {
        if (this.level.isClientSide()) {
            return;
        }
        if (!cir.getReturnValue()) return;
        PistonMoveGuard.reserve(this.level, this.toPush, this.toDestroy);
    }

    @ModifyConstant(method = "addBlockLine", constant = @Constant(intValue = 12, ordinal = 0))
    private int updateMaxPushDepth(int constant) {
        SlidingBlockStructureResolver.syncPistonPushDepth(constant);
        return constant;
    }

    @WrapOperation(
        method = "addBlockLine",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/piston/PistonStructureResolver;"
                + "canStickToEachOther("
                + "Lnet/minecraft/world/level/block/state/BlockState;"
                + "Lnet/minecraft/world/level/block/state/BlockState;)Z"
        )
    )
    private boolean useEnhancedCheckInLine(
        BlockState previousState,
        BlockState nextState,
        Operation<Boolean> original,
        @Local(name = "pos") BlockPos pos
    ) {
        BlockPos previousPos = pos.relative(this.pushDirection);
        return previousState.anvilcraft$canStickTo(previousPos, pos, nextState)
            && nextState.anvilcraft$canStickTo(pos, previousPos, previousState);
    }

    @WrapOperation(
        method = "addBranchingBlocks",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/piston/PistonStructureResolver;"
                + "canStickToEachOther("
                + "Lnet/minecraft/world/level/block/state/BlockState;"
                + "Lnet/minecraft/world/level/block/state/BlockState;)Z"
        )
    )
    private boolean useEnhancedCheckInBranch(
        BlockState neighbourState,
        BlockState fromState,
        Operation<Boolean> original,
        @Local(argsOnly = true, name = "fromPos") BlockPos fromPos,
        @Local(name = "neighbourPos") BlockPos neighbourPos
    ) {
        return neighbourState.anvilcraft$canStickTo(neighbourPos, fromPos, fromState)
            && fromState.anvilcraft$canStickTo(fromPos, neighbourPos, neighbourState);
    }
}
