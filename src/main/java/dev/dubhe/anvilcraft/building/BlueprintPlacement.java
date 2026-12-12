package dev.dubhe.anvilcraft.building;

import dev.anvilcraft.lib.v2.blueprint.BlueprintTransform;
import dev.dubhe.anvilcraft.AnvilCraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;

import java.util.List;

/** 蓝图放置参数。建筑杖的平铺开销由非空气方块数和实体数共同决定。 */
public record BlueprintPlacement(BlockPos anchor, Rotation rotation, Mirror mirror) implements BlueprintTransform {
    public static final int MAX_ENTRIES = 4096;

    public static Rotation facingPlayer(Direction source, Direction playerFacing) {
        return BlueprintTransform.facingPlayer(source, playerFacing);
    }

    public List<BlueprintPlacement> tile(StructureSnapshot snapshot, BlockPos last) {
        long entries = (long) snapshot.nonAirBlockCount() + snapshot.entities().size();
        return this.tile(
            snapshot.size(), last, entries, AnvilCraft.CONFIG.equipment.buildingRodMaxBlocks,
            origin -> new BlueprintPlacement(origin, this.rotation, this.mirror)
        );
    }
}
