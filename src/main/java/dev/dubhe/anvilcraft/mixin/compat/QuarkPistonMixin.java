package dev.dubhe.anvilcraft.mixin.compat;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.anvilcraft.lib.v2.piston.IMoveableEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "org.violetmoon.quark.content.automation.module.PistonsMoveTileEntitiesModule", remap = false)
abstract class QuarkPistonMixin {
    // Quark 在砧库之前取走可移动方块实体，会使砧库在原位重新创建并搬走空实体。
    @ModifyExpressionValue(
        method = "detachTileEntities",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;getBlockEntity(Lnet/minecraft/core/BlockPos;)"
                + "Lnet/minecraft/world/level/block/entity/BlockEntity;"
        ),
        require = 0
    )
    private static @Nullable BlockEntity anvilcraft$keepMoveableEntityBlockForAnvilLib(@Nullable BlockEntity entity) {
        return entity != null && entity.getBlockState().getBlock() instanceof IMoveableEntityBlock ? null : entity;
    }
}
