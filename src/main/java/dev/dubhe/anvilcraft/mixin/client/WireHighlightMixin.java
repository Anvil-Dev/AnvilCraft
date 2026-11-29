package dev.dubhe.anvilcraft.mixin.client;

import dev.anvilcraft.lib.v2.cube.client.CubeHighlightEvents;
import dev.dubhe.anvilcraft.block.RedstoneWireBlock;
import net.neoforged.neoforge.client.event.ExtractBlockOutlineRenderStateEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = CubeHighlightEvents.class, remap = false)
abstract class WireHighlightMixin {
    @Inject(method = "highlight", at = @At("HEAD"), cancellable = true)
    private static void anvilcraft$skipWireParts(ExtractBlockOutlineRenderStateEvent event, CallbackInfo ci) {
        // NeoForge 会执行所有自定义描边回调；逐段绘制会在导线的整体轮廓上叠回中缝。
        if (event.getBlockState().getBlock() instanceof RedstoneWireBlock) {
            ci.cancel();
        }
    }
}
