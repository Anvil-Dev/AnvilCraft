package dev.dubhe.anvilcraft.mixin.compat;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.dubhe.anvilcraft.init.block.ModFluids;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import snownee.jade.api.fluid.JadeFluidObject;

@Pseudo
@Mixin(targets = "snownee.jade.overlay.DisplayHelper", remap = false)
abstract class JadeDisplayHelperMixin {
    @ModifyReturnValue(method = "getFluidAlpha", at = @At("RETURN"), require = 0)
    private float anvilcraft$powderSnowAlpha(float alpha, JadeFluidObject fluid) {
        // Jade 会把白字下的细雪淡化成深灰，保留少量透底以区分雪面和白字。
        return fluid.is(ModFluids.POWDER_SNOW.get()) ? Math.max(alpha, 0.8f) : alpha;
    }
}
