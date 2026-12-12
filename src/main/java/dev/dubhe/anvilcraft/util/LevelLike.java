package dev.dubhe.anvilcraft.util;

import dev.anvilcraft.lib.v2.blueprint.BlueprintBlockData;
import dev.anvilcraft.lib.v2.blueprint.client.PreviewWorld;
import dev.dubhe.anvilcraft.building.BlueprintBlockConfiguration;
import dev.dubhe.anvilcraft.building.BlueprintMultiblocks;
import dev.dubhe.anvilcraft.building.BlueprintPlacement;
import dev.dubhe.anvilcraft.building.BuildingEntityTransform;
import dev.dubhe.anvilcraft.building.EntityBuildAdapters;
import dev.dubhe.anvilcraft.building.StructureSnapshot;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;

/** 将砧艺的多方块、配置和实体变换应用到独立的预览世界。 */
public class LevelLike extends PreviewWorld {
    public LevelLike(ClientLevel parent) {
        super(parent);
    }

    public void addBlueprint(StructureSnapshot snapshot, BlueprintPlacement placement) {
        BlockPos sourceOrigin = BlueprintBlockConfiguration.sourceOrigin(snapshot);
        BlueprintBlockData.Adapter adapter = (pos, state, data) ->
            BlueprintBlockConfiguration.transform(data, placement, sourceOrigin);
        for (var block : BlueprintMultiblocks.expand(snapshot, placement, -1)) {
            this.setSnapshotBlock(block.pos(), block.state(), block.nbt().orElse(null), adapter);
        }
        for (var entry : snapshot.entities()) {
            EntityBuildAdapters.create(BuildingEntityTransform.transform(entry, placement), this.parent())
                .filter(entity -> !EntityBuildAdapters.isTransient(entity))
                .ifPresent(this::addEntity);
        }
    }

    public static class AirLevelLike extends LevelLike {

        public AirLevelLike(ClientLevel parent) {
            super(parent);
        }

        @Override
        public BlockState getBlockState(BlockPos pos) {
            return Blocks.AIR.defaultBlockState();
        }

        @Override
        public FluidState getFluidState(BlockPos blockPos) {
            return Fluids.EMPTY.defaultFluidState();
        }
    }
}
