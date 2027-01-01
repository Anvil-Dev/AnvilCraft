package dev.dubhe.anvilcraft.client.renderer.blockentity;

import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.block.CreativeCrateBlock;
import dev.dubhe.anvilcraft.block.StoragePortBlock;
import dev.dubhe.anvilcraft.block.StoragePortConsolidatorBlock;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import org.jetbrains.annotations.Nullable;

import java.lang.ref.WeakReference;

/**
 * 创造板条箱与仓储端口共用的标记物品模型缓存和面剔除辅助。
 *
 * <p>按方块坐标缓存已解析的 {@link BakedModel}，并在物品快照、组件、数量、
 * 当前世界或模型重载代数变化时重建，避免稳态每帧重复解析模型与覆写规则。</p>
 */
@EventBusSubscriber(modid = AnvilCraft.MOD_ID, value = Dist.CLIENT)
public final class MarkedItemRenderCache {
    /** 物品与流体标记方块实体的渲染距离。 */
    public static final int VIEW_DISTANCE = 48;

    /** 创造板条箱与仓储端口标记中心相对方块中心的法向偏移（0.9 - 0.5）。 */
    public static final double MARKER_FACE_OFFSET = 0.4;

    /** 立体物品在固定展示姿态下允许向内延伸的余量，防止近距离或斜视角误剔除。 */
    public static final double MARKER_BACKFACE_MARGIN = 0.2;

    /** 单个渲染器缓存条目上限，超过后先清理未加载区块再按需清空。 */
    private static final int MAX_ENTRIES = 4096;

    /** 资源包重载或登出时递增，使所有渲染器实例在下一次渲染时清空旧缓存。 */
    private static volatile int generation;

    private final Long2ObjectOpenHashMap<Entry> entries = new Long2ObjectOpenHashMap<>();
    private final BlockPos.MutableBlockPos neighborPos = new BlockPos.MutableBlockPos();
    @Nullable
    private WeakReference<Level> lastLevel;
    private int lastGeneration = -1;

    @SubscribeEvent
    public static void onModelBake(ModelEvent.BakingCompleted event) {
        MarkedItemRenderCache.generation++;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        MarkedItemRenderCache.generation++;
    }

    /**
     * 判断指定面是否朝向相机且未被邻块完全遮挡。
     *
     * <p>先执行无世界查询的相机背面剔除，再复用传入的 {@link BlockPos.MutableBlockPos} 检查邻块遮挡。</p>
     */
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
            && Block.isFaceFull(neighbor.getOcclusionShape(level, neighborPos), direction.getOpposite()));
    }

    /** 使用本实例复用的 {@link BlockPos.MutableBlockPos} 判断指定面是否可见。 */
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

    /** 判断指定面是否位于相机可视侧。 */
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

    /**
     * 这些方块虽然带 {@code noOcclusion}，但外框与实心内胆共同封住了相邻面的可见区域。
     * 排除 {@code StorageFluidPortBlock}，避免透过空流体端口的玻璃窗口时误剔除相邻标记。
     */
    private static boolean isOpaqueFrameBlock(BlockState state) {
        Block block = state.getBlock();
        return block instanceof CreativeCrateBlock
            || block instanceof StoragePortBlock
            || block instanceof StoragePortConsolidatorBlock;
    }

    /** 清除指定坐标的缓存条目，用于标记为空时的状态同步。 */
    public void evict(Level level, BlockPos pos) {
        this.syncContext(level);
        this.entries.remove(pos.asLong());
    }

    /**
     * 获取或刷新指定位置的物品 {@link BakedModel}，稳态下直接返回缓存实例。
     * 带动态模型覆写或自定义渲染器的物品按帧刷新模型，防止指南针或时钟等显示停滞。
     */
    @Nullable
    public BakedModel resolve(Level level, BlockPos pos, ItemStack stack, ItemRenderer itemRenderer) {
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
            if (matches && !entry.dynamic) {
                return entry.model;
            }
            if (!matches) {
                entry.snapshot = stack.copy();
                entry.count = entry.snapshot.getCount();
                BakedModel baseModel = itemRenderer.getItemModelShaper().getItemModel(entry.snapshot);
                entry.model = itemRenderer.getModel(entry.snapshot, level, null, 0);
                entry.dynamic = MarkedItemRenderCache.isDynamicModel(baseModel, entry.model);
                return entry.model;
            }
            entry.model = itemRenderer.getModel(entry.snapshot, level, null, 0);
            return entry.model;
        }
        if (this.entries.size() >= MarkedItemRenderCache.MAX_ENTRIES) {
            this.pruneUnloaded(level);
        }
        ItemStack snapshot = stack.copy();
        BakedModel baseModel = itemRenderer.getItemModelShaper().getItemModel(snapshot);
        BakedModel model = itemRenderer.getModel(snapshot, level, null, 0);
        boolean dynamic = MarkedItemRenderCache.isDynamicModel(baseModel, model);
        this.entries.put(key, new Entry(snapshot, snapshot.getCount(), model, dynamic));
        return model;
    }

    private static boolean isDynamicModel(BakedModel baseModel, BakedModel resolvedModel) {
        return baseModel.getOverrides() != ItemOverrides.EMPTY || resolvedModel.isCustomRenderer();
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
        private BakedModel model;
        private boolean dynamic;

        private Entry(ItemStack snapshot, int count, BakedModel model, boolean dynamic) {
            this.snapshot = snapshot;
            this.count = count;
            this.model = model;
            this.dynamic = dynamic;
        }
    }
}
