package dev.dubhe.anvilcraft.building;

import dev.anvilcraft.lib.v2.blueprint.BlueprintBlockData;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** 预览、放置和撤销共用同一种方块实体还原方式。 */
public final class BlueprintBlockEntities {
    private BlueprintBlockEntities() {
    }

    public static @Nullable BlockEntity create(Level level, BlockPos pos, BlockState state, @Nullable CompoundTag data) {
        return BlueprintBlockData.create(level, pos, state, data);
    }
}
