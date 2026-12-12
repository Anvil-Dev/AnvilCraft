package dev.dubhe.anvilcraft.api.power;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** 按维度和坐标查询同步快照，避免元件和提示在集成服务端读取客户端的电网。 */
public final class PowerGridIndex {
    private static final Map<Identifier, Map<BlockPos, SimplePowerGrid>> GRIDS = new ConcurrentHashMap<>();

    private PowerGridIndex() {
    }

    public static Optional<SimplePowerGrid> find(@Nullable Level level, BlockPos pos) {
        if (level == null || !level.isClientSide()) {
            return Optional.empty();
        }
        return find(level.dimension().identifier(), pos);
    }

    public static Optional<SimplePowerGrid> find(Identifier dimension, BlockPos pos) {
        @Nullable Map<BlockPos, SimplePowerGrid> grids = GRIDS.get(dimension);
        return grids == null ? Optional.empty() : Optional.ofNullable(grids.get(pos));
    }

    public static void index(SimplePowerGrid grid) {
        var grids = GRIDS.computeIfAbsent(Identifier.parse(grid.getLevel()), ignored -> new ConcurrentHashMap<>());
        for (BlockPos pos : grid.getBlocks()) {
            grids.put(pos, grid);
        }
    }

    public static void remove(SimplePowerGrid grid) {
        Identifier dimension = Identifier.parse(grid.getLevel());
        @Nullable Map<BlockPos, SimplePowerGrid> grids = GRIDS.get(dimension);
        if (grids == null) {
            return;
        }
        for (BlockPos pos : grid.getBlocks()) {
            grids.remove(pos, grid);
        }
        if (grids.isEmpty()) {
            GRIDS.remove(dimension, grids);
        }
    }

    public static void clear() {
        GRIDS.clear();
    }
}
