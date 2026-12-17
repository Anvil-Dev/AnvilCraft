package dev.dubhe.anvilcraft.building;

import dev.dubhe.anvilcraft.util.BlockPlacementUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** 智能放置器只需触及实际放置点，随核心生成的部件可以伸出网格。 */
public record PlacerGrid(BlueprintPlacement local, int width, int height, int depth) {
    public static final int SIZE = 5;

    public static @Nullable PlacerGrid fit(StructureSnapshot snapshot, Direction facing, boolean upsideDown) {
        return fit(snapshot, facing, upsideDown, BlueprintMultiblocks.partialGroups(snapshot));
    }

    public static @Nullable PlacerGrid fit(
        StructureSnapshot snapshot, Direction facing, boolean upsideDown, List<BlueprintMultiblocks.PartialGroup> groups
    ) {
        var frame = new BlueprintPlacement(BlockPos.ZERO, BlueprintPlacement.facingPlayer(facing, Direction.SOUTH), Mirror.NONE);
        var bounds = frame.bounds(snapshot.size());
        int width = bounds.getXSpan();
        int height = bounds.getYSpan();
        int depth = bounds.getZSpan();
        BlockPos origin = new BlockPos(bounds.minX(), bounds.minY(), bounds.minZ());
        if (width > SIZE || height > SIZE || depth > SIZE) {
            List<BlockPos> targets = new ArrayList<>();
            for (var entry : snapshot.blocks()) {
                if (BlockPlacementUtil.isBlueprintTarget(snapshot.stateOf(entry))) {
                    targets.add(frame.localOf(entry.pos()));
                }
            }
            // 被替换的核心和替换物都可能需要独立放置。
            for (var group : groups) {
                targets.add(frame.localOf(core(group.parts())));
                for (var replacement : group.replacementGroups().values()) {
                    if (replacement.size() > 1) {
                        targets.add(frame.localOf(core(replacement)));
                    }
                }
            }
            var points = BoundingBox.encapsulatingPositions(targets).orElse(null);
            if (points == null || points.getXSpan() > SIZE || points.getYSpan() > SIZE || points.getZSpan() > SIZE) {
                return null;
            }
            var occupied = BoundingBox.encapsulatingPositions(snapshot.blocks().stream()
                .map(entry -> frame.localOf(entry.pos())).toList()).orElseThrow();
            // 正放贴底、倒挂贴顶，只有放置点超出网格时才沿竖直方向平移。
            int baseY = upsideDown ? bounds.maxY() - Math.min(height, SIZE) + 1 : bounds.minY();
            origin = new BlockPos(
                start(bounds.minX(), width, occupied.minX(), points.minX(), points.maxX()),
                Math.clamp(baseY, points.maxY() - SIZE + 1, points.minY()),
                start(bounds.minZ(), depth, occupied.minZ(), points.minZ(), points.maxZ())
            );
        }
        var local = new BlueprintPlacement(BlockPos.ZERO.subtract(origin), frame.rotation(), Mirror.NONE);
        return new PlacerGrid(local, Math.min(width, SIZE), Math.min(height, SIZE), Math.min(depth, SIZE));
    }

    private static BlockPos core(List<BlueprintMultiblocks.PlacedBlock> parts) {
        var part = parts.getFirst();
        return BlueprintMultiblocks.core(part.pos(), part.state());
    }

    private static int start(int origin, int length, int firstBlock, int firstTarget, int lastTarget) {
        // 优先扣除从核心向负方向伸出的部件，保留扫描范围内的空白和核心的相对位置。
        int overhang = firstBlock == origin ? Math.min(firstTarget - origin, Math.max(0, length - SIZE)) : 0;
        return Math.clamp(origin + overhang, lastTarget - SIZE + 1, firstTarget);
    }

    public BlockPos gridPosition(BlockPos pos) {
        BlockPos block = this.local.worldOf(pos);
        return new BlockPos((SIZE + this.width) / 2 - block.getX() - 1, block.getY(), (SIZE + this.depth) / 2 - block.getZ() - 1);
    }
}
