package dev.dubhe.anvilcraft.client.support;

import dev.anvilcraft.lib.v2.math.geometry.DelaunayTriangulator;
import dev.anvilcraft.lib.v2.util.OutlineUtil;
import dev.anvilcraft.lib.v2.util.client.Line;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.api.power.PowerComponentInfo;
import dev.dubhe.anvilcraft.api.power.PowerComponentType;
import dev.dubhe.anvilcraft.api.power.SimplePowerGrid;
import dev.dubhe.anvilcraft.util.ColorUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/** 客户端按需构造电网轮廓。功率变化不影响输电塔连线，几何未变时复用已有结果。 */
final class PowerGridVisual {
    private static @Nullable ExecutorService executor;

    final SimplePowerGrid grid;
    final int color;
    final List<Line> links;
    private final Map<BlockPos, Integer> transmitters = new LinkedHashMap<>();
    private final List<AABB> bounds;
    private @Nullable Future<List<Line>> pending;
    private boolean disposed;

    PowerGridVisual(SimplePowerGrid grid, @Nullable PowerGridVisual previous) {
        this.grid = grid;
        int[] rgb = ColorUtil.hsvToRgb(new Random(grid.getId()).nextInt(360), 80, 80);
        this.color = ARGB.color((int) (0.4 * 255), rgb[0], rgb[1], rgb[2]);
        for (PowerComponentInfo info : grid.getPowerComponentInfoList()) {
            if (info.type() == PowerComponentType.TRANSMITTER) {
                this.transmitters.put(info.pos(), info.range());
            }
        }
        this.links = previous != null && this.transmitters.equals(previous.transmitters)
            ? previous.links : this.buildLinks();
        this.bounds = grid.getPowerComponentInfoList().stream().map(PowerComponentInfo::boundingBox).toList();
        if (previous != null && this.bounds.equals(previous.bounds)) {
            this.pending = previous.takeOutline();
        }
    }

    private List<Line> buildLinks() {
        if (this.transmitters.size() < 2) {
            return List.of();
        }
        var positions = List.copyOf(this.transmitters.keySet());
        var edges = DelaunayTriangulator.triangulate(positions.size(), index -> {
            Vec3 center = Vec3.atCenterOf(positions.get(index));
            // 将高度投影为水平微偏移，使同一列的输电塔也能参与剖分。
            double offset = (center.y - 1024) / 2048;
            return new DelaunayTriangulator.Point(index, center.x + offset, center.z + offset);
        });
        List<Line> result = new ArrayList<>();
        for (var edge : edges) {
            BlockPos a = positions.get(edge.a());
            BlockPos b = positions.get(edge.b());
            if (positions.size() > 2 && !new AABB(a).inflate(this.transmitters.get(a))
                .intersects(new AABB(b).inflate(this.transmitters.get(b)))) {
                continue;
            }
            Vec3 start = Vec3.atCenterOf(a);
            Vec3 end = Vec3.atCenterOf(b);
            result.add(new Line(start, end, (float) start.distanceTo(end)));
        }
        return List.copyOf(result);
    }

    boolean visible(String level, Vec3 camera, int distance) {
        if (!this.grid.getLevel().equals(level)) {
            return false;
        }
        for (BlockPos pos : this.grid.getBlocks()) {
            if (pos.closerToCenterThan(camera, distance)) {
                return true;
            }
        }
        return false;
    }

    synchronized List<Line> outline() {
        if (this.disposed) {
            return List.of();
        }
        if (this.pending == null) {
            int id = this.grid.getId();
            List<AABB> boxes = this.bounds;
            this.pending = workers().submit(() -> {
                try {
                    return OutlineUtil.extractOutline(boxes);
                } catch (RuntimeException exception) {
                    AnvilCraft.LOGGER.error("构造电网 {} 的轮廓失败", id, exception);
                    return List.of();
                }
            });
        }
        return this.pending.state() == Future.State.SUCCESS ? this.pending.resultNow() : List.of();
    }

    // 只转移任务的所有权，避免旧快照销毁时取消新快照仍需使用的轮廓。
    private synchronized @Nullable Future<List<Line>> takeOutline() {
        this.disposed = true;
        @Nullable Future<List<Line>> result = this.pending;
        this.pending = null;
        return result;
    }

    synchronized void cancel() {
        this.disposed = true;
        if (this.pending != null) {
            this.pending.cancel(true);
        }
    }

    private static synchronized ExecutorService workers() {
        if (executor == null) {
            executor = Executors.newFixedThreadPool(
                Math.max(Runtime.getRuntime().availableProcessors() / 4, 4),
                Thread.ofPlatform().daemon().name("AnvilCraft-PowerOutline-", 0).factory()
            );
        }
        return executor;
    }

    static synchronized void shutdown() {
        if (executor != null) {
            executor.shutdownNow();
            executor = null;
        }
    }
}
