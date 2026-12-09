package dev.dubhe.anvilcraft.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.dubhe.anvilcraft.block.entity.RuinsBlockEntity;
import dev.dubhe.anvilcraft.client.renderer.blockentity.RuinsBlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BlockEntityRenderDispatcher.class)
abstract class RuinsBlockEntityRenderDispatcherMixin {
    @WrapOperation(
        method = "tryExtractRenderState("
            + "Lnet/minecraft/world/level/block/entity/BlockEntity;F"
            + "Lnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;Z"
            + "Lnet/minecraft/client/renderer/culling/Frustum;)"
            + "Lnet/minecraft/client/renderer/blockentity/state/BlockEntityRenderState;",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/blockentity/BlockEntityRenderer;shouldRenderOffScreen()Z"
        )
    )
    private boolean anvilcraft$ruinsVisibility(
        BlockEntityRenderer<?, ?> renderer,
        Operation<Boolean> original,
        @Local(argsOnly = true) BlockEntity entity
    ) {
        return renderer instanceof RuinsBlockEntityRenderer display && entity instanceof RuinsBlockEntity ruins
            ? display.shouldRenderOffScreen(ruins) : original.call(renderer);
    }
}
