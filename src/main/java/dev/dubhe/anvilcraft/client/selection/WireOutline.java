package dev.dubhe.anvilcraft.client.selection;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import dev.anvilcraft.lib.v2.cube.client.CubeSelection;
import dev.anvilcraft.lib.v2.cube.client.SelectionPart;
import dev.anvilcraft.lib.v2.cube.geometry.ConvexShape;
import dev.anvilcraft.lib.v2.cube.geometry.OutlineBuilder;
import dev.anvilcraft.lib.v2.cube.geometry.PackedOutline;
import it.unimi.dsi.fastutil.doubles.DoubleOpenHashSet;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** 同一组烘焙部件共用整根导线的描边，缓存键与方块位置、功率和相机位置无关。 */
record WireOutline(SelectionPart part, PackedOutline initial) {
    private static final int CACHE_BYTES = 2 * 1024 * 1024;
    private static final Cache<List<SelectionPart>, WireOutline> CACHE = CacheBuilder.newBuilder()
        .concurrencyLevel(1)
        .maximumWeight(CACHE_BYTES)
        .weigher((List<SelectionPart> parts, WireOutline wire) ->
            (int) (wire.part.geometry().estimatedBytes() + (wire.initial == wire.part.geometry().fallbackOutline()
                ? 0 : wire.initial.estimatedBytes()) + 256 + 8L * parts.size()))
        .build();

    static @Nullable WireOutline of(List<SelectionPart> parts) {
        if (parts.isEmpty()) {
            return null;
        }
        WireOutline cached = CACHE.getIfPresent(parts);
        if (cached != null) {
            return cached;
        }
        // 无法缓存的资源包组合沿用各部件的描边，避免每帧重新变换凸体和构造空间索引。
        long bytes = 256 + 8L * parts.size();
        for (SelectionPart part : parts) {
            bytes += part.geometry().estimatedBytes();
        }
        if (bytes > CACHE_BYTES) {
            return null;
        }
        SelectionPart merged = parts.size() == 1 ? parts.getFirst() : ModelSelectionBakery.mergeOutline(parts);
        if (merged == null) {
            return null;
        }
        WireOutline wire = new WireOutline(merged, initialOutline(merged));
        CACHE.put(List.copyOf(parts), wire);
        return wire;
    }

    private static PackedOutline initialOutline(SelectionPart part) {
        // 后台计算完成前，砧库默认会画出每个凸体的边。原版形状并集可立即消除轴对齐部件的内部接缝。
        var geometry = part.geometry();
        List<ConvexShape> shapes = geometry.shapes();
        if (shapes.size() > 24 || !fitsVoxelGrid(shapes)) {
            return geometry.fallbackOutline();
        }
        VoxelShape union = Shapes.empty();
        for (ConvexShape shape : shapes) {
            AABB box = shape.bounds();
            if (shape.vertices().size() != 8) {
                return geometry.fallbackOutline();
            }
            for (Vec3 v : shape.vertices()) {
                if ((v.x != box.minX && v.x != box.maxX) || (v.y != box.minY && v.y != box.maxY)
                    || (v.z != box.minZ && v.z != box.maxZ)) {
                    return geometry.fallbackOutline();
                }
            }
            union = Shapes.joinUnoptimized(union, Shapes.create(box), BooleanOp.OR);
        }
        List<OutlineBuilder.Segment> edges = new ArrayList<>();
        union.forAllEdges((x0, y0, z0, x1, y1, z1) ->
            edges.add(new OutlineBuilder.Segment(new Vec3(x0, y0, z0), new Vec3(x1, y1, z1))));
        return PackedOutline.of(edges);
    }

    private static boolean fitsVoxelGrid(List<ConvexShape> shapes) {
        // 八个盒子每轴最多产生 15 段；更多盒子按实际边界数限制首次选中的工作量。
        if (shapes.size() <= 8) {
            return true;
        }
        var xs = new DoubleOpenHashSet();
        var ys = new DoubleOpenHashSet();
        var zs = new DoubleOpenHashSet();
        for (ConvexShape shape : shapes) {
            AABB box = shape.bounds();
            xs.add(box.minX);
            xs.add(box.maxX);
            ys.add(box.minY);
            ys.add(box.maxY);
            zs.add(box.minZ);
            zs.add(box.maxZ);
        }
        return (xs.size() - 1) * (ys.size() - 1) * (zs.size() - 1) <= 4096;
    }

    PackedOutline outline() {
        var geometry = this.part.geometry();
        PackedOutline outline = CubeSelection.outlines().get(geometry);
        return outline == geometry.fallbackOutline() ? this.initial : outline;
    }

    static void clear() {
        CACHE.invalidateAll();
    }
}
