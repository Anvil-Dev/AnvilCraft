package dev.dubhe.anvilcraft.client.renderer.blockentity;

import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.block.container.CreativeCrateBlock;
import dev.dubhe.anvilcraft.block.logistics.storage.StoragePortBlock;
import dev.dubhe.anvilcraft.block.logistics.storage.StoragePortConsolidatorBlock;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.lang.ref.WeakReference;

/// 创造板条箱与仓储端口共用的标记物品渲染状态缓存和面剔除辅助。
///
/// 按方块坐标缓存已解析的 `ItemStackRenderState`，并在物品快照、组件、数量、
/// 当前世界或模型重载代数变化时原地重建，避免稳态每帧分配对象和重复解析模型。
@NullMarked
@EventBusSubscriber(modid = AnvilCraft.MOD_ID, value = Dist.CLIENT)
public final class MarkedItemRenderCache {
    /// 物品与流体标记方块实体的渲染距离。
    public static final int VIEW_DISTANCE = 48;

    /// 创造板条箱与仓储端口标记中心相对方块中心的法向偏移（0.9 - 0.5）。
    public static final double MARKER_FACE_OFFSET = 0.4;

    /// 立体物品在固定展示姿态下允许向内延伸的余量，防止近距离或斜视角误剔除。
    public static final double MARKER_BACKFACE_MARGIN = 0.2;

    /// 单个渲染器缓存条目上限，超过后先清理未加载区块再按需清空。
    private static final int MAX_ENTRIES = 4096;

    /// 资源包重载或登出时递增，使所有渲染器实例在下一次提取时清空旧缓存。
    private static volatile int generation;

    private final Long2ObjectOpenHashMap<Entry> entries = new Long2ObjectOpenHashMap<>();
    private final BlockPos.MutableBlockPos neighborPos = new BlockPos.MutableBlockPos();
    private @Nullable WeakReference<Level> lastLevel;
    private int lastGeneration = -1;

    @SubscribeEvent
    public static void onModelBake(ModelEvent.BakingCompleted event) {
        MarkedItemRenderCache.generation++;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        MarkedItemRenderCache.generation++;
    }

    /// 判断指定面是否朝向相机且未被邻块完全遮挡。
    ///
    /// 先执行无世界查询的相机背面剔除，再复用传入的 `MutableBlockPos` 检查邻块遮挡。
    public static boolean isFaceVisible(
        Level level,
        BlockPos pos,
        Vec3 cameraPosition,
        Direction direction,
        double faceOffset,
        double backfaceMargin,
        BlockPos.MutableBlockPos neighborPos
    ) {
        if (!MarkedItemRenderCache.isFacingCamera(pos, cameraPosition, direction, faceOffset, backfaceMargin)) {
            return false;
        }
        neighborPos.setWithOffset(pos, direction);
        BlockState neighbor = level.getBlockState(neighborPos);
        if (MarkedItemRenderCache.isOpaqueFrameBlock(neighbor)) {
            return false;
        }
        return !(neighbor.canOcclude()
            && Block.isFaceFull(neighbor.getOcclusionShape(), direction.getOpposite()));
    }

    /// 使用本实例复用的 `MutableBlockPos` 判断指定面是否可见。
    public boolean isFaceVisible(
        Level level,
        BlockPos pos,
        Vec3 cameraPosition,
        Direction direction,
        double faceOffset,
        double backfaceMargin
    ) {
        return MarkedItemRenderCache.isFaceVisible(
            level, pos, cameraPosition, direction, faceOffset, backfaceMargin, this.neighborPos
        );
    }

    /// 判断指定面是否位于相机可视侧。
    public static boolean isFacingCamera(
        BlockPos pos,
        Vec3 cameraPosition,
        Direction direction,
        double faceOffset,
        double backfaceMargin
    ) {
        double stepX = direction.getStepX();
        double stepY = direction.getStepY();
        double stepZ = direction.getStepZ();
        double centerX = pos.getX() + 0.5 + stepX * faceOffset;
        double centerY = pos.getY() + 0.5 + stepY * faceOffset;
        double centerZ = pos.getZ() + 0.5 + stepZ * faceOffset;
        double dot = (cameraPosition.x - centerX) * stepX
            + (cameraPosition.y - centerY) * stepY
            + (cameraPosition.z - centerZ) * stepZ;
        return dot > -backfaceMargin;
    }

    /// 这些方块虽然带 `noOcclusion`，但外框与实心内胆共同封住了相邻面的可见区域。
    /// 排除 `StorageFluidPortBlock`，避免透过空流体端口的玻璃窗口时误剔除相邻标记。
    private static boolean isOpaqueFrameBlock(BlockState state) {
        Block block = state.getBlock();
        return block instanceof CreativeCrateBlock
            || block instanceof StoragePortBlock
            || block instanceof StoragePortConsolidatorBlock;
    }

    /// 清除指定坐标的缓存条目，用于标记为空时的状态同步。
    public void evict(Level level, BlockPos pos) {
        this.syncContext(level);
        this.entries.remove(pos.asLong());
    }

    /// 获取或刷新指定位置的物品渲染状态，稳态下直接返回缓存实例。
    public @Nullable ItemStackRenderState resolve(
        Level level,
        BlockPos pos,
        ItemStack stack,
        ItemModelResolver resolver
    ) {
        this.syncContext(level);
        long key = pos.asLong();
        if (stack.isEmpty()) {
            this.entries.remove(key);
            return null;
        }
        Entry entry = this.entries.get(key);
        if (entry != null) {
            boolean matches = entry.count == stack.getCount()
                && ItemStack.isSameItemSameComponents(entry.snapshot, stack);
            if (matches && !entry.state.isAnimated()) {
                return entry.state;
            }
            if (!matches) {
                entry.snapshot = stack.copy();
                entry.count = entry.snapshot.getCount();
            }
            entry.state.clear();
            resolver.updateForTopItem(entry.state, entry.snapshot, ItemDisplayContext.FIXED, level, null, 0);
            return entry.state;
        }
        if (this.entries.size() >= MarkedItemRenderCache.MAX_ENTRIES) {
            this.pruneUnloaded(level);
        }
        ItemStack snapshot = stack.copy();
        ItemStackRenderState state = new ItemStackRenderState();
        resolver.updateForTopItem(state, snapshot, ItemDisplayContext.FIXED, level, null, 0);
        this.entries.put(key, new Entry(snapshot, snapshot.getCount(), state));
        return state;
    }

    private void syncContext(Level level) {
        int currentGeneration = MarkedItemRenderCache.generation;
        Level previousLevel = this.lastLevel == null ? null : this.lastLevel.get();
        if (this.lastGeneration != currentGeneration || previousLevel != level) {
            this.entries.clear();
            this.lastGeneration = currentGeneration;
            this.lastLevel = new WeakReference<>(level);
        }
    }

    private void pruneUnloaded(Level level) {
        this.entries.long2ObjectEntrySet().removeIf(
            entry -> !level.isLoaded(this.neighborPos.set(entry.getLongKey()))
        );
        if (this.entries.size() >= MarkedItemRenderCache.MAX_ENTRIES) {
            this.entries.clear();
        }
    }

    private static final class Entry {
        private ItemStack snapshot;
        private int count;
        private final ItemStackRenderState state;

        private Entry(ItemStack snapshot, int count, ItemStackRenderState state) {
            this.snapshot = snapshot;
            this.count = count;
            this.state = state;
        }
    }
}
