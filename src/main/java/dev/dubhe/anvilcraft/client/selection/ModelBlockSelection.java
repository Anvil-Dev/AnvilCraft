package dev.dubhe.anvilcraft.client.selection;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.anvilcraft.lib.v2.cube.client.CubeSelection;
import dev.anvilcraft.lib.v2.cube.client.OutlineRenderer;
import dev.anvilcraft.lib.v2.cube.client.SelectionPart;
import dev.anvilcraft.lib.v2.cube.client.model.ModelSelection;
import dev.anvilcraft.lib.v2.cube.geometry.ConvexShape;
import dev.anvilcraft.lib.v2.cube.geometry.PackedOutline;
import dev.anvilcraft.lib.v2.cube.geometry.SelectionGeometry;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.block.RedstoneWireBlock;
import dev.dubhe.anvilcraft.block.RuinsBlock;
import dev.dubhe.anvilcraft.block.entity.ChutePlates;
import dev.dubhe.anvilcraft.block.entity.RuinsBlockEntity;
import dev.dubhe.anvilcraft.block.multipart.AbstractMultiPartBlock;
import dev.dubhe.anvilcraft.client.renderer.blockentity.RuinsRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ExtractBlockOutlineRenderStateEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@EventBusSubscriber(modid = AnvilCraft.MOD_ID, value = Dist.CLIENT)
public final class ModelBlockSelection {
    private static long frame;
    private static volatile Snapshot pending = new Snapshot(Map.of(), Map.of(), Map.of());
    private static Snapshot snapshot = new Snapshot(Map.of(), Map.of(), Map.of());
    private static final Map<BlockPos, List<SelectionPart>> DYNAMIC = new HashMap<>();
    /**
     * 放置预览用的方块实体模型（预览位置上还没有真实实体，故临时构造）。
     *
     * <p>键含放置位：渲染器可能读取自身坐标处的世界状态，同一方块在不同位置的结果不同。
     * 结果还随世界变化而变，故与 {@link #DYNAMIC} 一样逐帧失效。</p>
     */
    private static final Map<PreviewKey, List<SelectionPart>> PREVIEW_BER_PARTS = new HashMap<>();
    private static final Map<PreviewKey, List<ModelPlacement>> PREVIEW_BER_MODELS = new HashMap<>();
    private static final Cache<VoxelShape, SelectionPart> FALLBACK = CacheBuilder.newBuilder().weakKeys()
        .maximumWeight(4 * 1024 * 1024)
        .weigher((VoxelShape key, SelectionPart value) -> (int) value.geometry().estimatedBytes() + 512)
        .build();

    private static final Cache<ChuteOutlineKey, SelectionPart> CHUTE_OUTLINES = CacheBuilder.newBuilder()
        .maximumWeight(2 * 1024 * 1024)
        .weigher((ChuteOutlineKey key, SelectionPart part) -> (int) part.geometry().estimatedBytes() + 128)
        .build();

    private record ChuteOutlineKey(BlockState state, BlockPos pos, Set<Direction> plates) {
    }

    /** 预览缓存键：放置位不同则渲染结果可能不同，必须一并入键。 */
    private record PreviewKey(BlockState state, BlockPos pos) {
    }

    /** 一个离散模型及其在方块内的位姿，供预览按贴图渲染（GHOST 模式）。 */
    public record ModelPlacement(SelectionModel model, Matrix4f pose) {
    }

    private ModelBlockSelection() {
    }

    @SubscribeEvent
    public static void prepare(ModelEvent.ModifyBakingResult event) {
        ModelSelectionDenylist.reload(Minecraft.getInstance().getResourceManager());
        pending = new ModelSelectionBakery(ModelSelectionCapture.take()).bake(event.getBakingResult());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void reload(ModelEvent.BakingCompleted event) {
        snapshot = pending;
        pending = new Snapshot(Map.of(), Map.of(), Map.of());
        DYNAMIC.clear();
        FALLBACK.invalidateAll();
        CHUTE_OUTLINES.invalidateAll();
        WireOutline.clear();
        CubeSelection.registerOutlineExclusion(AnvilCraft.of("combined_outline"), state ->
            state.getBlock() instanceof RedstoneWireBlock
                || AnvilCraft.MOD_ID.equals(BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace()));
        for (Block block : BuiltInRegistries.BLOCK) {
            if (block instanceof RuinsBlock) {
                CubeSelection.registerTargetProvider(block, ModelBlockSelection::ruinsTarget);
            }
            if (!AnvilCraft.MOD_ID.equals(BuiltInRegistries.BLOCK.getKey(block).getNamespace())) continue;
            AABB bounds = null;
            for (BlockState state : block.getStateDefinition().getPossibleStates()) {
                ModelSelection selection = snapshot.states().get(state);
                if (selection != null) bounds = bounds == null ? selection.bounds() : bounds.minmax(selection.bounds());
            }
            if (bounds == null) continue;
            if (block instanceof EntityBlock) bounds = new AABB(-2, -2, -2, 3, 3, 3);
            AABB checked = block.defaultBlockState().hasOffsetFunction() ? bounds.inflate(0.5) : bounds;
            if (CubeSelection.supportedBounds(checked)) {
                CubeSelection.registerDynamic(block, bounds, false, ModelBlockSelection::parts);
            }
        }
    }

    private static CubeSelection.@Nullable Target ruinsTarget(ClientLevel level, BlockPos pos, BlockState state, float partialTick) {
        if (!(level.getBlockEntity(pos) instanceof RuinsBlockEntity ruins)) {
            return CubeSelection.modelTarget(level, pos, state, partialTick);
        }
        try (var ignored = RuinsRenderContext.enter(level)) {
            RuinsSelection.prepare(ruins);
            return CubeSelection.modelTarget(level, pos, ruins.getDisplayState(), partialTick);
        }
    }

    @SubscribeEvent
    public static void beginFrame(RenderFrameEvent.Pre event) {
        frame++;
        DYNAMIC.clear();
        // 预览渲染器可能读取放置位处的世界状态，世界随时在变，逐帧失效以保证姿态不过期
        PREVIEW_BER_PARTS.clear();
        PREVIEW_BER_MODELS.clear();
    }

    public static long frame() {
        return frame;
    }

    /** 返回放置状态或主部件对应的整机描边。 */
    public static List<SelectionPart> multipartOutline(BlockState state) {
        if (state.getBlock() instanceof RedstoneWireBlock) {
            return ModelSelectionBakery.collect(snapshot.states().get(state), state.getSeed(BlockPos.ZERO));
        }
        List<SelectionPart> outline = snapshot.outlines().get(state);
        return outline == null ? List.of() : outline;
    }

    /** 放置预览和准星选中导线时共用同一份外轮廓。 */
    public static List<OutlinePart> placementOutline(BlockState state, BlockPos pos, boolean includeBlockEntity) {
        if (state.getBlock() instanceof RedstoneWireBlock) {
            Vec3 camera = Minecraft.getInstance().gameRenderer.gameRenderState().levelRenderState.cameraRenderState.pos;
            return prepareWireOutline(ModelSelectionBakery.collect(snapshot.states().get(state), state.getSeed(pos)),
                camera.subtract(Vec3.atLowerCornerOf(pos)));
        }
        List<SelectionPart> parts = multipartOutline(state);
        if (includeBlockEntity && state.hasBlockEntity()) {
            parts = new ArrayList<>(parts);
            parts.addAll(previewBerParts(state, pos));
        }
        return parts.stream().map(part -> new OutlinePart(part, CubeSelection.outlines().get(part.geometry()))).toList();
    }

    private static List<OutlinePart> prepareWireOutline(List<SelectionPart> parts, Vec3 camera) {
        WireOutline wire = WireOutline.of(parts);
        if (wire == null) {
            return prepareOutline(parts);
        }
        PackedOutline outline = wire.outline().forView(wire.part().localPosition(camera));
        return List.of(new OutlinePart(wire.part(), outline));
    }

    /**
     * 放置预览用的方块实体模型几何（描边模式）。
     *
     * <p>方块模型与实体模型是两套模型（如智能方块放置器 = 底座方块模型 + 机械臂实体模型），
     * 实体部分不在 {@code snapshot.outlines()} 中。预览位置上还没有方块实体，故按放置状态
     * 临时构造一个（与 {@code RenderSupport} 的做法一致）取其静止姿态。</p>
     *
     * @param state 放置后的方块状态
     * @param pos   放置位；渲染器读自身坐标处的世界状态时以此为准
     */
    public static List<SelectionPart> previewBerParts(BlockState state, BlockPos pos) {
        return ModelBlockSelection.PREVIEW_BER_PARTS.computeIfAbsent(
            new PreviewKey(state, pos.immutable()),
            key -> {
                BlockEntity entity = ModelBlockSelection.previewEntity(key.state(), key.pos());
                return entity == null ? List.of() : ModelBlockSelection.rendererParts(entity, 0.0F, true);
            }
        );
    }

    /**
     * 放置预览用的方块实体模型与位姿（虚影模式，按贴图渲染）。
     *
     * @see #previewBerParts(BlockState, BlockPos)
     */
    public static List<ModelPlacement> previewBerModels(BlockState state, BlockPos pos) {
        return ModelBlockSelection.PREVIEW_BER_MODELS.computeIfAbsent(
            new PreviewKey(state, pos.immutable()),
            key -> {
                BlockEntity entity = ModelBlockSelection.previewEntity(key.state(), key.pos());
                if (entity == null) return List.of();
                BlockEntityRenderer<?, ?> renderer = Minecraft.getInstance()
                    .getBlockEntityRenderDispatcher()
                    .getRenderer(entity);
                if (!(renderer instanceof ModelSelectionRenderer<?> selectionRenderer)) return List.of();
                List<ModelPlacement> result = new ArrayList<>();
                ModelBlockSelection.collectPreviewModels(selectionRenderer, entity, result);
                return List.copyOf(result);
            }
        );
    }

    @SuppressWarnings("unchecked")
    private static <T extends BlockEntity> void collectPreviewModels(
        ModelSelectionRenderer<T> renderer,
        BlockEntity entity,
        List<ModelPlacement> output
    ) {
        renderer.collectPreviewModels((T) entity, 0.0F, new PoseStack(), (model, pose) ->
            output.add(new ModelPlacement(model, new Matrix4f(pose.last().pose()))));
    }

    /**
     * 按放置状态临时构造方块实体；该方块没有方块实体时返回 null。
     *
     * @param pos 放置位：必须是真实放置坐标，渲染器读自身坐标处的世界状态时才有正确结果
     */
    private static @Nullable BlockEntity previewEntity(BlockState state, BlockPos pos) {
        if (!state.hasBlockEntity() || !(state.getBlock() instanceof EntityBlock entityBlock)) return null;
        BlockEntity entity = entityBlock.newBlockEntity(pos, state);
        if (entity == null) return null;
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null) entity.setLevel(level);
        return entity;
    }

    private static List<SelectionPart> parts(ClientLevel level, BlockPos pos, BlockState state, float partialTick) {
        ModelSelection model = snapshot.states().get(state);
        List<SelectionPart> parts = new ArrayList<>(ModelSelectionBakery.collect(model, state.getSeed(pos)));
        if (state.getBlock() instanceof EntityBlock) parts.addAll(dynamic(level, pos, partialTick));
        if (model == null || parts.isEmpty() && multipartOutline(state).isEmpty()) {
            return fallback(level, pos, state);
        }
        return parts;
    }

    static List<SelectionPart> dynamic(ClientLevel level, BlockPos pos, float partialTick) {
        return DYNAMIC.computeIfAbsent(pos.immutable(), key -> {
            BlockEntity entity = level.getBlockEntity(key);
            if (entity == null || ModelSelectionDenylist.excludesBlockEntity(entity.getBlockState().getBlock())) return List.of();
            return rendererParts(entity, partialTick);
        });
    }

    /** 返回 BER 实际使用的 cube 和姿态，不混入用于交互的碰撞箱回退。 */
    public static <T extends BlockEntity> List<SelectionPart> rendererParts(T entity, float partialTick) {
        return ModelBlockSelection.rendererParts(entity, partialTick, false);
    }

    /**
     * 返回 BER 实际使用的 cube 和姿态，{@code preview} 决定模型收集路径。
     *
     * @param preview 为 true 时走 {@link ModelSelectionRenderer#collectPreviewModels}，
     *                让依赖服务端同步状态的渲染器能给出放置预览用的静止姿态
     */
    private static <T extends BlockEntity> List<SelectionPart> rendererParts(
        T entity,
        float partialTick,
        boolean preview
    ) {
        BlockEntityRenderer<T, ?> renderer = Minecraft.getInstance().getBlockEntityRenderDispatcher().getRenderer(entity);
        if (!(renderer instanceof ModelSelectionRenderer<?>)) return List.of();
        @SuppressWarnings("unchecked")
        ModelSelectionRenderer<T> selectionRenderer = (ModelSelectionRenderer<T>) renderer;
        List<SelectionPart> result = new ArrayList<>();
        ModelSelectionRenderer.ModelConsumer consumer = (model, pose) -> {
            ModelSelection selection = snapshot.models().get(model);
            for (SelectionPart source : ModelSelectionBakery.collect(selection, entity.getBlockState().getSeed(entity.getBlockPos()))) {
                pose.pushPose();
                source.apply(pose);
                Matrix4f transform = pose.last().pose();
                if (transform.isFinite() && transform.isAffine() && Math.abs(transform.determinant()) >= 1.0E-9) {
                    result.add(new SelectionPart(source.geometry(), transform));
                }
                pose.popPose();
            }
        };
        if (preview) {
            selectionRenderer.collectPreviewModels(entity, partialTick, new PoseStack(), consumer);
        } else {
            selectionRenderer.collectSelectionModels(entity, partialTick, new PoseStack(), consumer);
        }
        selectionRenderer.collectSelectionParts(entity, partialTick, result);
        return List.copyOf(result);
    }

    private static List<SelectionPart> fallback(ClientLevel level, BlockPos pos, BlockState state) {
        Minecraft minecraft = Minecraft.getInstance();
        CollisionContext context = minecraft.player == null ? CollisionContext.empty() : CollisionContext.of(minecraft.player);
        VoxelShape shape = state.getShape(level, pos, context);
        if (shape.isEmpty()) return List.of();
        SelectionPart part = FALLBACK.getIfPresent(shape);
        if (part == null) {
            List<AABB> boxes = shape.toAabbs();
            if (boxes.size() > SelectionGeometry.MAX_SHAPES) boxes = List.of(shape.bounds());
            List<ConvexShape> shapes = boxes.stream().map(box -> ConvexShape.box(new AABB(
                box.minX * ModelCubeGeometry.SCALE, box.minY * ModelCubeGeometry.SCALE, box.minZ * ModelCubeGeometry.SCALE,
                box.maxX * ModelCubeGeometry.SCALE, box.maxY * ModelCubeGeometry.SCALE, box.maxZ * ModelCubeGeometry.SCALE
            ))).toList();
            part = new SelectionPart(new SelectionGeometry(shapes), new Matrix4f().scaling(1 / ModelCubeGeometry.SCALE));
            FALLBACK.put(shape, part);
        }
        return List.of(part);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void highlight(ExtractBlockOutlineRenderStateEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.gui.hud.isHidden()) return;
        if (event.getLevel().getBlockEntity(event.getBlockPos()) instanceof RuinsBlockEntity ruins) {
            try (var ignored = RuinsRenderContext.enter(event.getLevel())) {
                RuinsSelection.prepare(ruins);
                if (!highlight(event, ruins.getDisplayState())) {
                    submitOutline(event, event.getBlockPos().immutable(), Vec3.ZERO,
                        prepareOutline(fallback(event.getLevel(), event.getBlockPos(), ruins.getDisplayState())));
                }
            }
        } else {
            highlight(event, event.getBlockState());
        }
    }

    private static boolean highlight(ExtractBlockOutlineRenderStateEvent event, BlockState state) {
        Minecraft minecraft = Minecraft.getInstance();
        Block block = state.getBlock();
        if (minecraft.gui.hud.isHidden() || !AnvilCraft.MOD_ID.equals(BuiltInRegistries.BLOCK.getKey(block).getNamespace())) return false;
        if (!CubeSelection.isEnabled(block) || CubeSelection.isTargetExcluded(state)) {
            return false;
        }
        ClientLevel level = event.getLevel();
        BlockPos pos = event.getBlockPos().immutable();
        float partialTick = event.getCamera().getCameraEntityPartialTicks(minecraft.getDeltaTracker());
        if (block instanceof RedstoneWireBlock) {
            var target = CubeSelection.outlineTarget(level, pos, state, partialTick);
            List<SelectionPart> parts = target == null ? parts(level, pos, state, partialTick) : target.parts();
            Vec3 offset = state.getOffset(pos);
            Vec3 camera = event.getCamera().position().subtract(Vec3.atLowerCornerOf(pos)).subtract(offset);
            List<OutlinePart> outline = prepareWireOutline(parts, camera);
            if (outline.isEmpty()) {
                return false;
            }
            submitOutline(event, pos, offset, outline);
            return true;
        }
        ChutePlates plates = state.hasBlockEntity() ? ChutePlates.at(level, pos) : null;
        if (plates != null && !plates.getPlates().isEmpty()) {
            ChuteOutlineKey key = new ChuteOutlineKey(state, pos, plates.getPlates());
            SelectionPart merged = CHUTE_OUTLINES.asMap().computeIfAbsent(key, ignored ->
                ModelSelectionBakery.mergeOutline(parts(level, pos, state, partialTick)));
            if (merged == null) {
                return false;
            }
            PackedOutline outline = CubeSelection.outlines().get(merged.geometry());
            // 后台并集尚未就绪时，原版会描绘槽体与盖板合并后的 VoxelShape。
            if (outline == merged.geometry().fallbackOutline()) {
                return false;
            }
            Vec3 offset = state.getOffset(pos);
            Vec3 camera = event.getCamera().position().subtract(Vec3.atLowerCornerOf(pos)).subtract(offset);
            submitOutline(event, pos, offset, List.of(new OutlinePart(merged, outline.forView(merged.localPosition(camera)))));
            return true;
        }
        List<SelectionPart> whole = snapshot.outlines().get(state);
        boolean multipart = whole != null && block instanceof AbstractMultiPartBlock<?>;
        List<SelectionPart> outline = multipart ? whole : parts(level, pos, state, partialTick);
        if (outline.isEmpty() && !multipart) return false;
        List<OutlinePart> prepared = prepareOutline(outline);
        if (multipart && block instanceof AbstractMultiPartBlock<?> multi) {
            collectDynamicOutline(multi, state, pos, level, partialTick, prepared);
        }
        submitOutline(event, pos, multipart ? Vec3.ZERO : state.getOffset(pos), prepared);
        return true;
    }

    private static void submitOutline(ExtractBlockOutlineRenderStateEvent event, BlockPos pos, Vec3 offset, List<OutlinePart> prepared) {
        List<OutlinePart> drawing = List.copyOf(prepared);
        float lineWidth = Minecraft.getInstance().gameRenderer.gameRenderState().windowRenderState.appropriateLineWidth;
        // 回调只保留本帧提取的数据，不能在提交阶段读取世界或方块实体。
        event.addCustomRenderer((renderState, collector, pose, levelState) -> {
            Vec3 camera = levelState.cameraRenderState.pos;
            pose.pushPose();
            pose.translate(pos.getX() - camera.x + offset.x, pos.getY() - camera.y + offset.y, pos.getZ() - camera.z + offset.z);
            for (int pass = renderState.highContrast() ? 0 : 1; pass < 2; pass++) {
                boolean secondary = pass == 0;
                int color = secondary ? 0xFF000000 : renderState.highContrast() ? 0xFF57FFE1 : 0x66000000;
                float red = (color >> 16 & 255) / 255F;
                float green = (color >> 8 & 255) / 255F;
                float blue = (color & 255) / 255F;
                float alpha = (color >>> 24) / 255F;
                float strokeWidth = secondary ? 7.0F : lineWidth;
                RenderType renderType;
                if (secondary) {
                    renderType = RenderTypes.lines();
                } else if (renderState.highContrast()) {
                    renderType = RenderTypes.linesDepthBias();
                } else if (Minecraft.getInstance().gameRenderer.useImprovedTransparency()) {
                    renderType = RenderTypes.linesTranslucentNoDepthWrite();
                } else {
                    renderType = RenderTypes.linesTranslucent();
                }
                collector.submitCustomGeometry(pose, renderType,
                    (entry, consumer) -> {
                        PoseStack local = new PoseStack();
                        local.last().set(entry);
                        for (OutlinePart part : drawing) {
                            local.pushPose();
                            part.part().apply(local);
                            OutlineRenderer.render(local, consumer, part.outline(), red, green, blue, alpha,
                                SelectionGeometry.MAX_OUTLINE_SEGMENTS, strokeWidth);
                            local.popPose();
                        }
                    });
            }
            pose.popPose();
            return true;
        });
    }

    private static List<OutlinePart> prepareOutline(List<SelectionPart> parts) {
        List<OutlinePart> result = new ArrayList<>();
        int segments = 0;
        AABB bounds = null;
        for (SelectionPart part : parts) {
            PackedOutline outline = CubeSelection.outlines().get(part.geometry());
            result.add(new OutlinePart(part, outline));
            segments += outline.segmentCount();
            bounds = bounds == null ? part.bounds() : bounds.minmax(part.bounds());
        }
        if (segments > SelectionGeometry.MAX_OUTLINE_SEGMENTS && bounds != null) {
            SelectionGeometry geometry = new SelectionGeometry(List.of(ConvexShape.box(bounds)));
            result.clear();
            result.add(new OutlinePart(new SelectionPart(geometry), geometry.fallbackOutline()));
        }
        return result;
    }

    private static <P extends Enum<P>> void collectDynamicOutline(
        AbstractMultiPartBlock<P> block, BlockState state, BlockPos pos, ClientLevel level, float partialTick, List<OutlinePart> output
    ) {
        for (P part : block.getParts()) {
            BlockPos partPos = pos.offset(block.offsetFrom(state, part));
            if (!level.getBlockState(partPos).is(block)) continue;
            for (SelectionPart dynamic : dynamic(level, partPos, partialTick)) {
                PoseStack pose = new PoseStack();
                pose.translate(partPos.getX() - pos.getX(), partPos.getY() - pos.getY(), partPos.getZ() - pos.getZ());
                dynamic.apply(pose);
                output.add(new OutlinePart(new SelectionPart(dynamic.geometry(), pose.last().pose()),
                    CubeSelection.outlines().get(dynamic.geometry())));
            }
        }
    }

    @SubscribeEvent
    public static void disconnect(ClientPlayerNetworkEvent.LoggingOut event) {
        DYNAMIC.clear();
        PREVIEW_BER_PARTS.clear();
        PREVIEW_BER_MODELS.clear();
        FALLBACK.invalidateAll();
        CHUTE_OUTLINES.invalidateAll();
        WireOutline.clear();
    }

    /** 部件的位姿与本帧要绘制的轮廓。 */
    public record OutlinePart(SelectionPart part, PackedOutline outline) {
    }

    record Snapshot(Map<BlockState, ModelSelection> states, Map<BlockState, List<SelectionPart>> outlines,
                    Map<SelectionModel, ModelSelection> models) {
    }
}
