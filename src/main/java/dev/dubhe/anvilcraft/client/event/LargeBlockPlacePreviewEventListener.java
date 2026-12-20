package dev.dubhe.anvilcraft.client.event;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import dev.anvilcraft.lib.v2.cube.client.OutlineRenderer;
import dev.anvilcraft.lib.v2.rendering.projection.ProjectionRenderer;
import dev.anvilcraft.lib.v2.rendering.projection.ProjectionScene;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.api.tooltip.TooltipRenderHelper;
import dev.dubhe.anvilcraft.block.cake.LargeCakeBlock;
import dev.dubhe.anvilcraft.block.cfa.CelestialForgingAnvilAmplifierBlock;
import dev.dubhe.anvilcraft.block.entity.CelestialForgingAnvilBlockEntity;
import dev.dubhe.anvilcraft.block.multipart.AbstractMultiPartBlock;
import dev.dubhe.anvilcraft.building.BuildingBlockPlanner;
import dev.dubhe.anvilcraft.client.AnvilCraftClient;
import dev.dubhe.anvilcraft.client.init.ModRenderTypes;
import dev.dubhe.anvilcraft.client.selection.ModelBlockSelection;
import dev.dubhe.anvilcraft.client.selection.SelectionModel;
import dev.dubhe.anvilcraft.config.AnvilCraftClientConfig.EffectsSettings.MultiPartPreviewMode;
import dev.dubhe.anvilcraft.init.block.ModBlockTags;
import dev.dubhe.anvilcraft.init.block.ModBlocks;
import dev.dubhe.anvilcraft.integration.iris.IrisState;
import dev.dubhe.anvilcraft.item.BuildingRodItem;
import dev.dubhe.anvilcraft.item.block.PlaceInWaterBlockItem;
import dev.dubhe.anvilcraft.util.BlockPlacementPicking;
import dev.dubhe.anvilcraft.util.PlacementInteractions;
import dev.dubhe.anvilcraft.util.SegmentedActuator;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import net.neoforged.neoforge.client.event.PrepareRenderBuffersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@EventBusSubscriber(Dist.CLIENT)
public class LargeBlockPlacePreviewEventListener {
    private static int failBoundCooldown = 0;
    private static int failBoundErrorCooldown = 0;

    private static ItemStack currentItem = ItemStack.EMPTY;
    private static @Nullable BlockPos currentPos;

    private static int boundColor = 0xffffffff;
    private static List<BlockPos> cachedErrorPosList = new ObjectArrayList<>();

    private static final Runnable changeBoundColorRed = () -> LargeBlockPlacePreviewEventListener.boundColor = 0xffff0000;
    private static final Runnable changeBoundColorWhite = () -> LargeBlockPlacePreviewEventListener.boundColor = 0xffffffff;

    private static final SegmentedActuator animationActuator = new SegmentedActuator(
        new SegmentedActuator.Task(20, LargeBlockPlacePreviewEventListener.changeBoundColorRed),
        new SegmentedActuator.Task(20, LargeBlockPlacePreviewEventListener.changeBoundColorWhite),
        new SegmentedActuator.Task(20, LargeBlockPlacePreviewEventListener.changeBoundColorRed),
        new SegmentedActuator.Task(20, LargeBlockPlacePreviewEventListener.changeBoundColorWhite)
    );

    private static final ObjectArrayList<RenderEntry> renderEntries = new ObjectArrayList<>();
    private static final PreviewProjection placementProjection = new PreviewProjection();
    private static final PreviewProjection amplifierProjection = new PreviewProjection();
    private static final ContextKey<List<ProjectionRenderer.Prepared>> PREPARED_PROJECTIONS =
        new ContextKey<>(AnvilCraft.of("prepared_placement_projections"));

    private static final long MISSING_AMPLIFIER_PREVIEW_DURATION_MS = 10_000L;
    private static final Map<BlockPos, Long> missingAmplifierAnvilPositions = new HashMap<>();
    private static final BlockPos[] AMPLIFIER_CORNER_OFFSETS = {
        new BlockPos(-2, 0, -2),
        new BlockPos(3, 0, -2),
        new BlockPos(-2, 0, 3),
        new BlockPos(3, 0, 3)
    };
    private static final Direction[] AMPLIFIER_CORNER_FACINGS = {
        Direction.NORTH,
        Direction.EAST,
        Direction.WEST,
        Direction.SOUTH
    };

    private record RenderEntry(BlockPos pos, BlockState state) {
    }

    private static final class PreviewProjection {
        private final ProjectionRenderer renderer = new ProjectionRenderer();
        private List<RenderEntry> entries = List.of();
        private BlockPos origin = BlockPos.ZERO;
        private int alpha = -1;

        private void update(ClientLevel level, List<RenderEntry> entries) {
            if (entries.isEmpty()) {
                this.clear();
                return;
            }
            int opacity = (int) (255 * AnvilCraftClient.CONFIG.effects.multiPartPreviewGhostOpacity);
            if (this.renderer.isValid() && this.entries.equals(entries) && this.alpha == opacity) return;
            this.origin = entries.getFirst().pos();
            ProjectionScene scene = new ProjectionScene(level, this.origin);
            for (RenderEntry entry : entries) {
                BlockState state = entry.state();
                if (state.hasProperty(BlockStateProperties.WATERLOGGED)) {
                    state = state.setValue(BlockStateProperties.WATERLOGGED, false);
                }
                scene.put(entry.pos().subtract(this.origin), state, null);
            }
            this.renderer.rebuild(scene, opacity);
            this.entries = List.copyOf(entries);
            this.alpha = opacity;
        }

        private void clear() {
            this.renderer.close();
            this.entries = List.of();
        }
    }

    public static void offerMissingAmplifierAnvil(BlockPos anvilPos) {
        LargeBlockPlacePreviewEventListener.missingAmplifierAnvilPositions.put(
            anvilPos.immutable(),
            Util.getMillis() + LargeBlockPlacePreviewEventListener.MISSING_AMPLIFIER_PREVIEW_DURATION_MS
        );
    }

    public static void removeMissingAmplifierAnvil(BlockPos anvilPos) {
        LargeBlockPlacePreviewEventListener.missingAmplifierAnvilPositions.remove(anvilPos);
    }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) {
            LargeBlockPlacePreviewEventListener.missingAmplifierAnvilPositions.clear();
            renderEntries.clear();
            placementProjection.clear();
            amplifierProjection.clear();
        }
    }

    private static void updatePreview() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || player.isSpectator() || mc.level == null) {
            return;
        }
        LargeBlockPlacePreviewEventListener.boundColor = 0xffffffff;
        if (LargeBlockPlacePreviewEventListener.failBoundCooldown > 0) {
            LargeBlockPlacePreviewEventListener.failBoundCooldown--;
            LargeBlockPlacePreviewEventListener.animationActuator.execute();
        }
        if (LargeBlockPlacePreviewEventListener.failBoundErrorCooldown > 0) {
            LargeBlockPlacePreviewEventListener.failBoundErrorCooldown--;
        }
        LargeBlockPlacePreviewEventListener.renderEntries.clear();
        Inventory inventory = player.getInventory();
        InteractionHand hand = InteractionHand.MAIN_HAND;
        ItemStack item = inventory.getSelectedItem();
        if (!(item.getItem() instanceof BlockItem)) {
            hand = InteractionHand.OFF_HAND;
            item = player.getItemInHand(InteractionHand.OFF_HAND);
        }
        if (!(item.getItem() instanceof BlockItem blockItem)) {
            return;
        }
        // 多方块方块自成一体；标签内的单方块（红石类 / 物流类）走单方块预览
        if (!isPreviewable(blockItem.getBlock())) {
            return;
        }
        UseOnContext useContext;
        if (item.getItem() instanceof PlaceInWaterBlockItem) {
            // 这类物品只在水面放置：useOn() 返回 PASS，实际落点由 use() 用流体射线
            // （Fluid.SOURCE_ONLY）取得。而准星拾取用的是 Fluid.NONE，且水方块 getShape()
            // 为空，水面根本不会出现在 mc.hitResult 里（还可能被前方实体挡成 EntityHitResult），
            // 故这里不依赖 mc.hitResult，按放置逻辑同样的流体射线重算落点。
            BlockHitResult fluidHit = Item.getPlayerPOVHitResult(mc.level, player, ClipContext.Fluid.SOURCE_ONLY);
            if (fluidHit.getType() == HitResult.Type.MISS) {
                return;
            }
            useContext = new UseOnContext(mc.level, player, hand, item, fluidHit.withPosition(fluidHit.getBlockPos()));
        } else {
            if (!(mc.hitResult instanceof BlockHitResult target)) {
                return;
            }
            if (target.getType() == HitResult.Type.MISS) {
                BlockHitResult hit = BlockPlacementPicking.findAirPlacementHit(item, mc.level, player);
                if (hit == null) return;
                useContext = new UseOnContext(mc.level, player, hand, item, hit);
            } else {
                useContext = new UseOnContext(player, hand, target);
                if (!PlacementInteractions.allowsPlacement(useContext)) {
                    return;
                }
                useContext = BlockPlacementPicking.forPlacement(useContext);
            }
        }
        if (useContext instanceof BlockPlacementPicking.PlayerClick click && !click.anvilcraft$hasBlockHit()) {
            return;
        }
        var cells = BuildingBlockPlanner.singlePlacement(useContext);
        if (cells.isEmpty()) return;
        LargeBlockPlacePreviewEventListener.validateCanRender(item, blockItem, cells.getFirst().pos());
        for (var cell : cells) {
            LargeBlockPlacePreviewEventListener.renderEntries.add(new RenderEntry(cell.pos(), cell.state()));
        }
    }

    /**
     * 该方块是否参与放置预览：多方块方块，或 {@link ModBlockTags#PLACEMENT_PREVIEW} 内的单方块。
     */
    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    public static boolean isPreviewable(Block block) {
        return block instanceof AbstractMultiPartBlock<?> || block instanceof LargeCakeBlock
               || block.defaultBlockState().is(ModBlockTags.PLACEMENT_PREVIEW);
    }

    private static void expandRenderEntriesForGhost() {
        RenderEntry base = LargeBlockPlacePreviewEventListener.renderEntries.getFirst();
        if (!(base.state().getBlock() instanceof AbstractMultiPartBlock<?> block)) {
            return;
        }
        ObjectArrayList<RenderEntry> parts = new ObjectArrayList<>();
        for (Enum<?> part : block.getParts()) {
            BlockPos partPos = base.pos().offset(block.offsetFrom(base.state(), LargeBlockPlacePreviewEventListener.cast(part)));
            parts.add(new RenderEntry(partPos, block.placedState(LargeBlockPlacePreviewEventListener.cast(part), base.state())));
        }
        LargeBlockPlacePreviewEventListener.renderEntries.clear();
        LargeBlockPlacePreviewEventListener.renderEntries.addAll(parts);
    }

    private static final ContextKey<PreviewFrame> PREVIEW = new ContextKey<>(AnvilCraft.of("placement_preview"));

    private record OutlineBatch(BlockPos pos, List<ModelBlockSelection.OutlinePart> parts, int color, float alpha) {
    }

    private record GhostBatch(BlockPos pos, Matrix4f pose, List<BakedQuad> quads, int color, double inset) {
    }

    private record PreviewFrame(
        List<OutlineBatch> outlines, List<GhostBatch> ghosts, List<RenderEntry> blocks, List<RenderEntry> amplifiers, List<BlockPos> errors
    ) {
    }

    @SubscribeEvent
    public static void extractPreview(ExtractLevelRenderStateEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.player.isSpectator()) {

            LargeBlockPlacePreviewEventListener.renderEntries.clear();

            LargeBlockPlacePreviewEventListener.missingAmplifierAnvilPositions.clear();
            return;
        }
        List<OutlineBatch> outlines = new ArrayList<>();
        List<GhostBatch> ghosts = new ArrayList<>();
        List<RenderEntry> blocks = new ArrayList<>();
        List<RenderEntry> amplifiers = new ArrayList<>();
        collectMissingAmplifiers(mc.level, outlines, amplifiers);
        if (!BuildingRodItem.isHeld(mc.player)
            && AnvilCraftClient.CONFIG.effects.multiPartPreviewMode != MultiPartPreviewMode.OFF) {
            updatePreview();
            if (!renderEntries.isEmpty()) {
                RenderEntry base = renderEntries.getFirst();
                boolean outlined = false;
                if (AnvilCraftClient.CONFIG.effects.multiPartPreviewMode == MultiPartPreviewMode.OUTLINE) {
                    var entries = base.state().getBlock() instanceof AbstractMultiPartBlock<?> ? List.of(base) : renderEntries;
                    List<OutlineBatch> placementOutlines = new ArrayList<>();
                    for (RenderEntry entry : entries) {
                        var parts = ModelBlockSelection.placementOutline(entry.state(), entry.pos(), true);
                        if (parts.isEmpty()) {
                            placementOutlines.clear();
                            break;
                        }
                        placementOutlines.add(new OutlineBatch(entry.pos(), parts, boundColor,
                            (float) AnvilCraftClient.CONFIG.effects.multiPartPreviewOutlineOpacity));
                    }
                    outlined = !placementOutlines.isEmpty();
                    if (outlined) outlines.addAll(placementOutlines);
                    else expandRenderEntriesForGhost();
                }
                if (!outlined) {
                    int color = ARGB.color((int) (255 * AnvilCraftClient.CONFIG.effects.multiPartPreviewGhostOpacity), boundColor);
                    blocks.addAll(renderEntries);
                    if (boundColor != -1) {
                        var entries = base.state().getBlock() instanceof AbstractMultiPartBlock<?> ? List.of(base) : renderEntries;
                        for (RenderEntry entry : entries) {
                            var parts = ModelBlockSelection.placementOutline(entry.state(), entry.pos(), false);
                            outlines.add(new OutlineBatch(entry.pos(), parts, boundColor, 1));
                        }
                    }
                    for (ModelBlockSelection.ModelPlacement placement : ModelBlockSelection.previewBerModels(base.state(), base.pos())) {
                        collectGhost(base, placement.pose(), placement.model(), color, ghosts, -0.0005);
                    }
                }
            }
        } else {
            renderEntries.clear();
        }
        List<BlockPos> errors = !renderEntries.isEmpty() && failBoundErrorCooldown > 0 ? List.copyOf(cachedErrorPosList) : List.of();
        event.getRenderState().setRenderData(PREVIEW, new PreviewFrame(
            List.copyOf(outlines), List.copyOf(ghosts), List.copyOf(blocks), List.copyOf(amplifiers), errors));
    }

    private static void collectMissingAmplifiers(Level level, List<OutlineBatch> outlines, List<RenderEntry> amplifiers) {
        long now = Util.getMillis();
        missingAmplifierAnvilPositions.entrySet().removeIf(entry -> now >= entry.getValue()
            || !(level.getBlockEntity(entry.getKey()) instanceof CelestialForgingAnvilBlockEntity anvil)
            || anvil.isRemoved() || anvil.isAmplifierPresent());
        CelestialForgingAnvilAmplifierBlock amplifier = ModBlocks.CELESTIAL_FORGING_ANVIL_AMPLIFIER.get();
        boolean outline = AnvilCraftClient.CONFIG.effects.multiPartPreviewMode != MultiPartPreviewMode.GHOST;
        for (BlockPos anvilPos : missingAmplifierAnvilPositions.keySet()) {
            for (int i = 0; i < AMPLIFIER_CORNER_OFFSETS.length; i++) {
                BlockPos mainPos = anvilPos.offset(AMPLIFIER_CORNER_OFFSETS[i]);
                if (level.getBlockState(mainPos).is(amplifier)) continue;
                BlockState state = amplifier.defaultBlockState().setValue(CelestialForgingAnvilAmplifierBlock.FACING,
                    AMPLIFIER_CORNER_FACINGS[i]);
                if (outline) {
                    var parts = ModelBlockSelection.placementOutline(state, mainPos, false);
                    if (!parts.isEmpty()) {
                        outlines.add(new OutlineBatch(mainPos, parts, -1,
                            (float) AnvilCraftClient.CONFIG.effects.multiPartPreviewOutlineOpacity));
                    }
                } else {
                    for (var part : amplifier.getParts()) {
                        amplifiers.add(new RenderEntry(
                            mainPos.offset(amplifier.offsetFrom(state, part)), amplifier.placedState(part, state)));
                    }
                }
            }
        }
    }

    private static void collectGhost(
        RenderEntry entry, Matrix4f pose, @Nullable SelectionModel selected, int color, List<GhostBatch> ghosts, double inset
    ) {
        Minecraft mc = Minecraft.getInstance();
        BlockStateModel model;
        if (selected instanceof SelectionModel.Standalone standalone) {
            Object standaloneModel = mc.getModelManager().getStandaloneModel(standalone.key());
            if (!(standaloneModel instanceof BlockStateModel blockModel)) return;
            model = blockModel;
        } else {
            BlockState state = selected instanceof SelectionModel.State stateModel ? stateModel.state() : entry.state();
            model = mc.getModelManager().getBlockStateModelSet().get(state);
        }
        List<BlockStateModelPart> parts = new ArrayList<>();
        model.collectParts(mc.level, entry.pos(), entry.state(), RandomSource.create(42), parts);
        List<BakedQuad> quads = new ArrayList<>();
        for (BlockStateModelPart part : parts) {
            for (Direction direction : Direction.values()) quads.addAll(part.getQuads(direction));
            quads.addAll(part.getQuads(null));
        }
        if (!quads.isEmpty()) ghosts.add(new GhostBatch(entry.pos(), new Matrix4f(pose), List.copyOf(quads), color, inset));
    }

    private static boolean useStandalonePass() {
        return IrisState.isShaderEnabled() || Minecraft.getInstance().gameRenderer.useImprovedTransparency();
    }

    @SubscribeEvent
    public static void prepareProjections(PrepareRenderBuffersEvent event) {
        LevelRenderState state = event.getLevelRenderState();
        state.setRenderData(PREPARED_PROJECTIONS, null);
        if (IrisState.isRenderingShadows() || useStandalonePass() || !updateProjections(state)) {
            return;
        }
        // 此时世界的模型视图矩阵已包含相机旋转。
        var projections = collectProjections(new PoseStack(), state.cameraRenderState);
        if (!projections.isEmpty()) {
            ProjectionRenderer.prepareRenderBuffers(projections);
            state.setRenderData(PREPARED_PROJECTIONS, projections);
        }
    }

    @SubscribeEvent
    public static void renderProjections(RenderLevelStageEvent.AfterTranslucentBlocks event) {
        LevelRenderState state = event.getLevelRenderState();
        var projections = state.getRenderData(PREPARED_PROJECTIONS);
        state.setRenderData(PREPARED_PROJECTIONS, null);
        if (projections != null && !IrisState.isRenderingShadows() && !useStandalonePass()) {
            ProjectionRenderer.renderAll(event.getRenderPass(), projections);
        }
    }

    @SubscribeEvent
    public static void renderProjectionsAfterLevel(RenderLevelStageEvent.AfterLevel event) {
        LevelRenderState state = event.getLevelRenderState();
        state.setRenderData(PREPARED_PROJECTIONS, null);
        if (IrisState.isRenderingShadows() || !useStandalonePass() || !updateProjections(state)) {
            return;
        }
        var matrices = RenderSystem.getModelViewStack();
        matrices.pushMatrix();
        try {
            matrices.identity();
            PoseStack pose = new PoseStack();
            pose.mulPose(event.getModelViewMatrix());
            ProjectionRenderer.renderAll(collectProjections(pose, state.cameraRenderState));
        } finally {
            matrices.popMatrix();
        }
    }

    private static boolean updateProjections(LevelRenderState state) {
        PreviewFrame frame = state.getRenderData(PREVIEW);
        ClientLevel level = Minecraft.getInstance().level;
        if (frame == null || level == null) {
            placementProjection.clear();
            amplifierProjection.clear();
            return false;
        }
        placementProjection.update(level, frame.blocks());
        amplifierProjection.update(level, frame.amplifiers());
        return placementProjection.renderer.isValid() || amplifierProjection.renderer.isValid();
    }

    private static List<ProjectionRenderer.Prepared> collectProjections(PoseStack pose, CameraRenderState camera) {
        List<ProjectionRenderer.Prepared> projections = new ArrayList<>(2);
        collectProjection(placementProjection, pose, camera, projections);
        collectProjection(amplifierProjection, pose, camera, projections);
        return projections;
    }

    private static void collectProjection(
        PreviewProjection projection, PoseStack pose, CameraRenderState camera, List<ProjectionRenderer.Prepared> projections
    ) {
        BlockPos origin = projection.origin;
        pose.pushPose();
        try {
            pose.translate(origin.getX() - camera.pos.x, origin.getY() - camera.pos.y, origin.getZ() - camera.pos.z);
            var prepared = projection.renderer.prepare(pose, camera);
            if (prepared != null) {
                projections.add(prepared);
            }
        } finally {
            pose.popPose();
        }
    }

    @SubscribeEvent
    public static void submitPreview(SubmitCustomGeometryEvent event) {
        PreviewFrame frame = event.getLevelRenderState().getRenderData(PREVIEW);
        if (frame == null) return;
        Vec3 camera = event.getLevelRenderState().cameraRenderState.pos;
        PoseStack pose = event.getPoseStack();
        for (GhostBatch batch : frame.ghosts()) {
            pose.pushPose();
            pose.translate(batch.pos().getX() - camera.x + batch.inset(), batch.pos().getY() - camera.y + batch.inset(),
                batch.pos().getZ() - camera.z + batch.inset());
            pose.scale(1.001F, 1.001F, 1.001F);
            pose.mulPose(batch.pose());
            event.getSubmitNodeCollector().submitCustomGeometry(pose, ModRenderTypes.PLACEMENT_GHOST, (renderPose, consumer) -> {
                QuadInstance instance = new QuadInstance();
                instance.setLightCoords(240);
                instance.setColor(batch.color());
                for (BakedQuad quad : batch.quads()) consumer.putBakedQuad(renderPose, quad, instance);
            });
            pose.popPose();
        }
        for (OutlineBatch batch : frame.outlines()) {
            pose.pushPose();
            pose.translate(batch.pos().getX() - camera.x, batch.pos().getY() - camera.y, batch.pos().getZ() - camera.z);
            for (var part : batch.parts()) {
                pose.pushPose();
                part.part().apply(pose);
                var outline = part.outline();
                event.getSubmitNodeCollector().submitCustomGeometry(pose, RenderTypes.lines(), (renderPose, consumer) -> {
                    PoseStack stack = new PoseStack();
                    stack.last().set(renderPose);
                    OutlineRenderer.render(stack, consumer, outline, ARGB.red(batch.color()) / 255F,
                        ARGB.green(batch.color()) / 255F, ARGB.blue(batch.color()) / 255F, batch.alpha());
                });
                pose.popPose();
            }
            pose.popPose();
        }
        if (!frame.errors().isEmpty()) {
            event.getSubmitNodeCollector().submitCustomGeometry(pose, RenderTypes.lines(), (renderPose, consumer) -> {
                PoseStack stack = new PoseStack();
                stack.last().set(renderPose);
                for (BlockPos pos : frame.errors()) {
                    TooltipRenderHelper.renderOutline(stack, consumer, camera.x, camera.y, camera.z, pos, Shapes.block(), 0xffff0000);
                }
            });
        }
    }

    private static void validateCanRender(ItemStack item, BlockItem blockItem, BlockPos pos) {
        if (LargeBlockPlacePreviewEventListener.currentItem.isEmpty()) {
            LargeBlockPlacePreviewEventListener.currentItem = item.copy();
        } else if (!LargeBlockPlacePreviewEventListener.currentItem.is(blockItem)) {
            LargeBlockPlacePreviewEventListener.currentItem = ItemStack.EMPTY;
            LargeBlockPlacePreviewEventListener.failBoundCooldown = 0;
        }
        if (LargeBlockPlacePreviewEventListener.currentPos == null) {
            LargeBlockPlacePreviewEventListener.currentPos = pos;
        } else if (!LargeBlockPlacePreviewEventListener.currentPos.equals(pos)) {
            LargeBlockPlacePreviewEventListener.currentPos = null;
            LargeBlockPlacePreviewEventListener.failBoundCooldown = 0;
        }
    }

    @SuppressWarnings("unchecked")
    private static <P extends Enum<P>> P cast(Enum<?> e) {
        return (P) e;
    }

    public static void startFailBoundCooldown() {
        LargeBlockPlacePreviewEventListener.failBoundCooldown = 80;
        LargeBlockPlacePreviewEventListener.animationActuator.reset();
    }

    public static void startFailBoundErrorCooldown(List<BlockPos> errorPosList) {
        LargeBlockPlacePreviewEventListener.failBoundErrorCooldown = 60;
        LargeBlockPlacePreviewEventListener.cachedErrorPosList = new ObjectArrayList<>(errorPosList);
    }
}
