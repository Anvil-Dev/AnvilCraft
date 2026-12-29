package dev.dubhe.anvilcraft.mixin.compat;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.anvilcraft.lib.v2.piston.IMoveableEntityBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "net.mehvahdjukaar.supplementaries.common.misc.block_movement.BlockMovementHelper", remap = false)
abstract class SupplementariesPistonMixin {
    @WrapOperation(
        method = "captureAndDetachBlockEntity",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;getBlockEntity(Lnet/minecraft/core/BlockPos;)"
                + "Lnet/minecraft/world/level/block/entity/BlockEntity;"
        ),
        require = 0
    )
    private static @Nullable BlockEntity anvilcraft$findExistingMoveableBlockEntity(
        Level level,
        BlockPos pos,
        Operation<BlockEntity> original
    ) {
        if (level.getBlockState(pos).getBlock() instanceof IMoveableEntityBlock) {
            // 活塞已取走可移动方块实体时，只查询区块现有数据，避免生成空实体并覆盖原有状态。
            return level.getChunkAt(pos).getBlockEntity(pos);
        }
        return original.call(level, pos);
    }
}
