package dev.dubhe.anvilcraft.mixin.projectile;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.dubhe.anvilcraft.util.AtmosphereManager;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ThrowableProjectile.class)
public abstract class ThrowableProjectileMixin {
    @ModifyReturnValue(method = "getAirDrag", at = @At("RETURN"))
    private float anvilcraft$airDrag(float drag) {
        return AtmosphereManager.drag((ThrowableProjectile) (Object) this, drag);
    }
}
