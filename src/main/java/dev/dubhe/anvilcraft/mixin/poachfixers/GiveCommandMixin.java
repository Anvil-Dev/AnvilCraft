package dev.dubhe.anvilcraft.mixin.poachfixers;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.commands.GiveCommand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(GiveCommand.class)
public class GiveCommandMixin {
    @WrapOperation(
        method = "giveItem",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z",
            ordinal = 0
        )
    )
    private static boolean shouldNotPoachPreVeNTDUpLICatioN(
        Level instance, Entity entity, Operation<Boolean> original
    ) {
        return original.call(instance, entity);
    }
}
