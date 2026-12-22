package dev.dubhe.anvilcraft.client.support;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.anvilcraft.lib.v2.rendering.glitch.GlitchPostEffect;
import dev.anvilcraft.lib.v2.rendering.gui.GuiRenderExtras;
import dev.dubhe.anvilcraft.block.container.storage.HyperdimensionStorageStationBlock;
import dev.dubhe.anvilcraft.block.entity.WipBlockEntity;
import dev.dubhe.anvilcraft.block.state.Cube3x3PartHalf;
import dev.dubhe.anvilcraft.client.renderer.blockentity.WipBlockEntityRenderer;
import dev.dubhe.anvilcraft.init.block.ModBlocks;
import dev.dubhe.anvilcraft.recipe.anvil.wrap.AbstractProcessRecipe;
import dev.dubhe.anvilcraft.util.LevelLike;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockStateModelSet;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;

// TODO:
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class RenderSupport {
    public static void renderItemWithTransparency(ItemStack stack, GuiGraphicsExtractor graphics,
                                                  int x, int y, float alpha) {
        TransparentItemRenderer.extract(stack, graphics, x, y, alpha);
    }

    public static void renderSlotGhost(ItemStack stack, GuiGraphicsExtractor graphics,
                                       int x, int y, float alpha, int overlay) {
        TransparentItemRenderer.extract(stack, graphics, x, y, alpha, overlay);
    }

    private static final int MAX_CACHE_SIZE = 64;
    private static final float WIP_PREVIEW_SCALE = 0.6F;
    private static final LinkedHashMap<BlockState, BlockEntity> BLOCK_ENTITY_CACHE = new LinkedHashMap<>();
    private static final LinkedHashMap<WipPreviewKey, LevelLike> WIP_LEVEL_CACHE = new LinkedHashMap<>();
    private static final LinkedHashMap<BlockState, StructurePreviewScene> FLUID_PREVIEWS = new LinkedHashMap<>();
    private static final LinkedHashMap<PreviewModelKey, BlockModelRenderState> PREVIEW_MODELS = new LinkedHashMap<>();
    // private static final RandomSource RANDOM = RandomSource.createThreadLocalInstance();
    // public static final Vector3f L1 = new Vector3f(0.4F, 0.0F, 1.0F).normalize();
    // public static final Vector3f L2 = new Vector3f(-0.4F, 1.0F, -0.2F).normalize();
    private static final PoseStack.Pose BLOCK_DISPLAY_POSE;
    private static @Nullable ClientLevel currentClientLevel;
    private static @Nullable StationPreviewCache stationPreviewCache;

    static {
        BLOCK_DISPLAY_POSE = new PoseStack.Pose();
        RenderSupport.BLOCK_DISPLAY_POSE.rotate(Axis.XP.rotationDegrees(30));
        RenderSupport.BLOCK_DISPLAY_POSE.rotate(Axis.YP.rotationDegrees(45));
    }

    public static int processAnchorIndex(AbstractProcessRecipe<?> recipe) {
        double inputY = recipe.getProperty().getBlockInputOffset().y;
        double outputY = recipe.getProperty().getBlockOutputOffset().y;
        int index = (int) Math.round(inputY - outputY);
        return Math.clamp(index, 0, Math.max(recipe.getInputBlocks().size() - 1, 0));
    }

    public static void renderBlock(GuiGraphicsExtractor graphics, BlockState block, float x, float y, float size) {
        GuiRenderExtras.tessellateBlock(
            graphics,
            block,
            null,
            null,
            x,
            y,
            x + size,
            y + size,
            -1,
            true,
            RenderSupport.BLOCK_DISPLAY_POSE.copy()
        );
    }

    /** Draw a preview at an anchor with a fixed number of GUI pixels per block. */
    public static void renderBlockAt(GuiGraphicsExtractor graphics, BlockState block, float x, float y, float scale) {
        if (!block.getFluidState().isEmpty()) {
            ClientLevel clientLevel = Minecraft.getInstance().level;
            if (clientLevel == null) return;
            if (RenderSupport.currentClientLevel != clientLevel) {
                RenderSupport.currentClientLevel = clientLevel;
                RenderSupport.WIP_LEVEL_CACHE.clear();
                RenderSupport.FLUID_PREVIEWS.clear();
            }
            if (!RenderSupport.FLUID_PREVIEWS.containsKey(block) && RenderSupport.FLUID_PREVIEWS.size() >= MAX_CACHE_SIZE) {
                RenderSupport.FLUID_PREVIEWS.pollFirstEntry();
            }
            StructurePreviewScene preview = RenderSupport.FLUID_PREVIEWS.computeIfAbsent(block, state -> {
                LevelLike source = new LevelLike(clientLevel);
                source.setBlockState(BlockPos.ZERO, state);
                return StructurePreviewScene.of(source);
            });
            float resolution = Math.max(1, Math.max(
                (float) Math.hypot(graphics.pose().m00(), graphics.pose().m01()),
                (float) Math.hypot(graphics.pose().m10(), graphics.pose().m11())));
            float extent = scale * 4;
            graphics.pose().pushMatrix();
            graphics.pose().scale(1 / resolution, 1 / resolution);
            preview.submit(graphics,
                new Matrix4f(RenderSupport.previewPose().last().pose()).translate(-0.5f, -0.5f, -0.5f),
                Math.round((x - extent) * resolution), Math.round((y - extent) * resolution),
                Math.round((x + extent) * resolution), Math.round((y + extent) * resolution),
                scale * resolution, Shapes.empty(), 0);
            graphics.pose().popMatrix();
            return;
        }
        if (block.getBlock() instanceof DoorBlock) {
            BlockState closed = block.setValue(DoorBlock.OPEN, false);
            var models = Minecraft.getInstance().getModelManager().getBlockStateModelSet();
            BlockState lowerBlock = closed.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER);
            BlockState upperBlock = closed.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER);
            final var lower = RenderSupport.previewModel(models.get(lowerBlock), lowerBlock, false);
            final var upper = RenderSupport.previewModel(models.get(upperBlock), upperBlock, false);
            RenderSupport.renderModelsAt(graphics, x, y, scale, (collector, pose) -> {
                pose.pushPose();
                pose.translate(0, -1, 0);
                lower.submitMultiLayer(pose, collector, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
                pose.popPose();
                upper.submitMultiLayer(pose, collector, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
            });
        } else if (block.getBlock() instanceof HyperdimensionStorageStationBlock station) {
            RenderSupport.renderModelsAt(graphics, x, y, scale, RenderSupport.extractHyperdimensionStorageStation(station, block));
        } else if (!RenderSupport.renderBlockEntityAt(graphics, block, x, y, scale)) {
            RenderSupport.renderSingleBlockAt(graphics, block, x, y, scale);
        }
    }

    private static BiConsumer<SubmitNodeCollector, PoseStack> extractHyperdimensionStorageStation(
        HyperdimensionStorageStationBlock station, BlockState block
    ) {
        BlockStateModelSet models = Minecraft.getInstance().getModelManager().getBlockStateModelSet();
        BlockState centerState = block.setValue(HyperdimensionStorageStationBlock.HALF, Cube3x3PartHalf.MID_CENTER);
        StationPreviewCache cached = RenderSupport.stationPreviewCache;
        if (cached != null && cached.models() == models && cached.centerState() == centerState) {
            return cached.draw();
        }
        List<BlockModelRenderState> visibleParts = new ArrayList<>();
        for (Cube3x3PartHalf part : station.getParts()) {
            BlockState partState = station.placedState(part, centerState);
            List<BlockStateModelPart> collected = new ArrayList<>();
            models.get(partState).collectParts(BlockAndTintGetter.EMPTY, BlockPos.ZERO, partState, RandomSource.create(42), collected);
            if (!RenderSupport.hasVisibleQuads(collected)) continue;
            Vec3i offset = station.offsetFrom(centerState, part);
            BlockModelRenderState renderState = new BlockModelRenderState();
            renderState.setupModel(new Matrix4f().translation(offset.getX(), offset.getY(), offset.getZ()), false)
                .addAll(collected);
            visibleParts.add(renderState);
        }
        List<BlockModelRenderState> parts = List.copyOf(visibleParts);
        BiConsumer<SubmitNodeCollector, PoseStack> draw = (collector, pose) -> {
            for (BlockModelRenderState part : parts) {
                part.submitMultiLayer(pose, collector, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
            }
        };
        RenderSupport.stationPreviewCache = new StationPreviewCache(models, centerState, draw);
        return draw;
    }

    private static boolean hasVisibleQuads(List<BlockStateModelPart> parts) {
        for (BlockStateModelPart part : parts) {
            if (!part.getQuads(null).isEmpty()) return true;
            for (Direction direction : Direction.values()) {
                if (!part.getQuads(direction).isEmpty()) return true;
            }
        }
        return false;
    }

    private static boolean renderBlockEntityAt(GuiGraphicsExtractor graphics, BlockState block, float x, float y, float scale) {
        var draw = extractBlockEntity(block);
        if (draw == null) return false;
        renderModelsAt(graphics, x, y, scale, draw);
        return true;
    }

    private static @Nullable BiConsumer<SubmitNodeCollector, PoseStack> extractBlockEntity(BlockState block) {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null) return null;
        BlockEntity entity = RenderSupport.getCachedBlockEntity(block).orElse(null);
        if (entity == null) return null;
        BlockEntityRenderer<BlockEntity, BlockEntityRenderState> renderer = client.getBlockEntityRenderDispatcher().getRenderer(entity);
        if (renderer == null) return null;
        BlockEntityRenderState state = renderer.createRenderState();
        var camera = client.gameRenderer.gameRenderState().levelRenderState.cameraRenderState;
        entity.setLevel(client.level);
        renderer.extractRenderState(entity, state, client.getDeltaTracker().getGameTimeDeltaPartialTick(true), camera.pos, null);
        state.lightCoords = LightCoordsUtil.FULL_BRIGHT;
        BlockModelRenderState model = block.getRenderShape() == RenderShape.MODEL
            ? RenderSupport.previewModel(client.getModelManager().getBlockStateModelSet().get(block), block, false) : null;
        return (collector, pose) -> {
            if (model != null) model.submitMultiLayer(pose, collector, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
            renderer.submit(state, pose, collector, camera);
        };
    }

    private static void renderSingleBlockAt(GuiGraphicsExtractor graphics, BlockState block, float x, float y, float scale) {
        float size = 8 * scale;
        float fittedScale = 8 / (1 + (float) Math.sqrt(2) / 2);
        PoseStack.Pose pose = new PoseStack.Pose();
        pose.scale(1 / fittedScale, 1 / fittedScale, 1 / fittedScale);
        pose.rotate(Axis.XP.rotationDegrees(30));
        pose.rotate(Axis.YP.rotationDegrees(225));
        float left = x - size / 2;
        float top = y + scale * (fittedScale * 0.5F - 7.25F);
        float resolution = Math.max(1, Math.max(
            (float) Math.hypot(graphics.pose().m00(), graphics.pose().m01()),
            (float) Math.hypot(graphics.pose().m10(), graphics.pose().m11())));
        left *= resolution;
        top *= resolution;
        size *= resolution;
        float alignedTop = (float) Math.floor(top);
        graphics.pose().pushMatrix();
        graphics.pose().scale(1 / resolution, 1 / resolution);
        graphics.pose().translate(0, top - alignedTop);
        GuiRenderExtras.tessellateBlock(graphics, block, null, null, left, alignedTop, left + size, alignedTop + size,
            -1, Minecraft.getInstance().options.ambientOcclusion().get(), pose);
        graphics.pose().popMatrix();
    }

    public static void render3x3Block(GuiGraphicsExtractor graphics, BlockState block, float x, float y, float size) {
        PoseStack.Pose poseStack = RenderSupport.BLOCK_DISPLAY_POSE.copy();
        poseStack.scale(0.3f, 0.3f, 0.3f);
        GuiRenderExtras.tessellateBlock(
            graphics,
            block,
            null,
            null,
            x,
            y,
            x + size,
            y + size,
            -1,
            true,
            poseStack
        );
    }

    public static void renderWipBlock(
        GuiGraphicsExtractor graphics,
        Identifier recipeId,
        int stepCount,
        float x,
        float y,
        float size
    ) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            RenderSupport.renderBlock(graphics, ModBlocks.WIP_BLOCK.get().defaultBlockState(), x, y, size);
            return;
        }
        if (RenderSupport.currentClientLevel != level) {
            RenderSupport.currentClientLevel = level;
            RenderSupport.WIP_LEVEL_CACHE.clear();
            RenderSupport.FLUID_PREVIEWS.clear();
        }
        WipPreviewKey key = new WipPreviewKey(recipeId, stepCount);
        if (!RenderSupport.WIP_LEVEL_CACHE.containsKey(key) && RenderSupport.WIP_LEVEL_CACHE.size() >= RenderSupport.MAX_CACHE_SIZE) {
            RenderSupport.WIP_LEVEL_CACHE.pollFirstEntry();
        }
        LevelLike preview = RenderSupport.WIP_LEVEL_CACHE.computeIfAbsent(key, previewKey -> {
            LevelLike result = new LevelLike(level);
            result.setBlockState(BlockPos.ZERO, ModBlocks.WIP_BLOCK.get().defaultBlockState());
            if (result.getBlockEntity(BlockPos.ZERO) instanceof WipBlockEntity wip) {
                wip.setRecipeId(previewKey.recipeId());
                wip.setStepCount(previewKey.stepCount());
            }
            return result;
        });
        PoseStack poseStack = new PoseStack();
        poseStack.last().set(RenderSupport.BLOCK_DISPLAY_POSE);
        StructurePreviewScene.of(preview).submit(graphics, new Matrix4f(poseStack.last().pose()).translate(-0.5f, -0.5f, -0.5f),
            Math.round(x), Math.round(y), Math.round(x + size), Math.round(y + size),
            size * RenderSupport.WIP_PREVIEW_SCALE, Shapes.empty(), 0);
    }

    public static void renderWipBlockAt(
        GuiGraphicsExtractor graphics, @Nullable Identifier displayedModel, float x, float y, float scale
    ) {
        renderModelsAt(graphics, x, y, scale, extractWipBlock(displayedModel));
    }

    private static BiConsumer<SubmitNodeCollector, PoseStack> extractWipBlock(@Nullable Identifier displayedModel) {
        var manager = Minecraft.getInstance().getModelManager();
        var key = displayedModel == null ? null : WipBlockEntityRenderer.getModelKey(displayedModel);
        var body = key == null ? null : manager.getStandaloneModel(key);
        var shell = manager.getBlockStateModelSet().get(ModBlocks.WIP_BLOCK.getDefaultState());
        final BlockModelRenderState bodyState = body == null ? null
            : RenderSupport.previewModel(body, ModBlocks.WIP_BLOCK.getDefaultState(), false);
        final BlockModelRenderState shellState = RenderSupport.previewModel(shell, ModBlocks.WIP_BLOCK.getDefaultState(), true);
        return (collector, pose) -> {
            if (bodyState != null) bodyState.submitMultiLayer(pose, collector, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
            shellState.submitMultiLayer(pose, collector, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
        };
    }

    public static BiConsumer<SubmitNodeCollector, PoseStack> extractProcessBlock(BlockState block, @Nullable Identifier displayedModel) {
        if (block.is(ModBlocks.WIP_BLOCK)) return extractWipBlock(displayedModel);
        if (block.getBlock() instanceof HyperdimensionStorageStationBlock station) {
            return RenderSupport.extractHyperdimensionStorageStation(station, block);
        }
        var entity = extractBlockEntity(block);
        if (entity != null) return entity;
        var model = previewModel(Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(block), block, false);
        return (collector, pose) -> model.submitMultiLayer(pose, collector, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
    }

    private static void renderModelsAt(
        GuiGraphicsExtractor graphics, float x, float y, float scale, BiConsumer<SubmitNodeCollector, PoseStack> draw
    ) {
        PoseStack pose = RenderSupport.previewPose();
        float resolution = Math.max(1, Math.max(
            (float) Math.hypot(graphics.pose().m00(), graphics.pose().m01()),
            (float) Math.hypot(graphics.pose().m10(), graphics.pose().m11())));
        float extent = scale * 4;
        graphics.pose().pushMatrix();
        graphics.pose().scale(1 / resolution, 1 / resolution);
        GuiRenderExtras.submitStructure(graphics, BlockAndTintGetter.EMPTY, BlockPos.ZERO, BlockPos.ZERO,
            (x - extent) * resolution, (y - extent) * resolution, (x + extent) * resolution, (y + extent) * resolution,
            scale * resolution, false, false, pose, draw);
        graphics.pose().popMatrix();
    }

    static PoseStack previewPose() {
        PoseStack pose = new PoseStack();
        pose.scale(-1, 1, -1);
        pose.translate(-0.5, -0.5, 0);
        pose.rotateDegrees(Axis.XP, -30);
        pose.translate(0.5, 0, -0.5);
        pose.rotateDegrees(Axis.YP, 45);
        pose.translate(-0.5, 0, 0.5);
        pose.translate(0.5, 0.5, -0.5);
        return pose;
    }

    private static BlockModelRenderState previewModel(BlockStateModel model, BlockState state, boolean translucent) {
        PreviewModelKey key = new PreviewModelKey(model, state, translucent);
        if (!RenderSupport.PREVIEW_MODELS.containsKey(key) && RenderSupport.PREVIEW_MODELS.size() >= RenderSupport.MAX_CACHE_SIZE) {
            RenderSupport.PREVIEW_MODELS.pollFirstEntry();
        }
        return RenderSupport.PREVIEW_MODELS.computeIfAbsent(key, entry -> {
            BlockModelRenderState result = new BlockModelRenderState();
            entry.model().collectParts(BlockAndTintGetter.EMPTY, BlockPos.ZERO, entry.state(),
                RandomSource.create(42), result.setupModel(new Matrix4f(), entry.translucent()));
            return result;
        });
    }

    private record PreviewModelKey(BlockStateModel model, BlockState state, boolean translucent) {
    }

    private record StationPreviewCache(
        BlockStateModelSet models,
        BlockState centerState,
        BiConsumer<SubmitNodeCollector, PoseStack> draw
    ) {
    }

    /** 保持配方动画的锚点、缩放和旋转，模型由砧库渲染器绘制。 */
    public static void renderLevelLikeAt(
        LevelLike level,
        GuiGraphicsExtractor graphics,
        int posX,
        int posY,
        float scaleFactor,
        float rotationSpeed
    ) {
        RenderSupport.renderLevelLikeAt(level, graphics, posX, posY, scaleFactor, rotationSpeed, Mth.ceil(scaleFactor) * 2, false);
    }

    public static void renderLevelLikeAt(
        LevelLike level, GuiGraphicsExtractor graphics, int posX, int posY, float scaleFactor, float rotationSpeed,
        int previewSize, boolean scanEffect
    ) {
        RenderSupport.renderLevelLikeAt(
            level, graphics, posX, posY, scaleFactor, rotationSpeed, previewSize, scanEffect, null
        );
    }

    public static void renderLevelLikeAt(
        LevelLike level, GuiGraphicsExtractor graphics, int posX, int posY, float scaleFactor, float rotationSpeed,
        int previewSize, boolean scanEffect, @Nullable GlitchPostEffect glitchPostEffect
    ) {
        var min = level.getMinPos();
        var max = level.getMaxPos();
        var minecraft = Minecraft.getInstance();
        var clientLevel = minecraft.level;
        if (min.isEmpty() || max.isEmpty() || clientLevel == null) return;
        int sizeX = level.horizontalSize();
        int sizeY = level.verticalSize();
        if (sizeX <= 0 || sizeY <= 0) return;
        float scale = Math.min(scaleFactor / (sizeX * Mth.SQRT_OF_TWO), scaleFactor / sizeY);
        float centerOffset = (sizeX + 1) % 2 != 0 ? -0.5F : 0;
        float offsetX = -sizeX / 2F + centerOffset;
        float offsetZ = -sizeX / 2F + 1 + centerOffset;
        double rotation = Mth.positiveModulo(
            (double) clientLevel.getGameTime() * rotationSpeed
                + (double) minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(true) * rotationSpeed,
            360.0
        );
        PoseStack pose = new PoseStack();
        pose.scale(-1, 1, -1);
        pose.translate(-sizeX / 2F + centerOffset, -sizeY / 2F, 0);
        pose.rotateDegrees(Axis.XP, -30);
        pose.translate(-offsetX, 0, -offsetZ);
        pose.rotateDegrees(Axis.YP, (float) rotation + 45);
        pose.translate(offsetX, 0, offsetZ);
        pose.translate(0.5f, 0.5f, -0.5f);
        int extent = scanEffect ? previewSize / 2 : Mth.ceil(scaleFactor);
        StructurePreviewScene.of(level).submit(graphics, new Matrix4f(pose.last().pose()).translate(-0.5f, -0.5f, -0.5f),
            posX - extent, posY - extent, posX + extent, posY + extent, scale, Shapes.empty(),
            scanEffect ? 0.75f : 0, null, glitchPostEffect);
    }

    public static void renderLevelLike(
        LevelLike level,
        GuiGraphicsExtractor graphics,
        int posX,
        int posY,
        int size,
        int scale,
        float rotationSpeed,
        boolean glitched
    ) {
        Optional<BlockPos> minPos = level.getMinPos();
        Optional<BlockPos> maxPos = level.getMaxPos();
        if (minPos.isEmpty() || maxPos.isEmpty()) return;
        PoseStack poseStack = new PoseStack();
        poseStack.last().set(RenderSupport.BLOCK_DISPLAY_POSE);
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel currentLevel = minecraft.level;
        if (currentLevel == null) return;
        double rotation = Mth.positiveModulo(
            (double) currentLevel.getGameTime() * rotationSpeed
                + (double) minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(true) * rotationSpeed,
            360.0
        );
        poseStack.rotateDegrees(Axis.YP, (float) rotation);
        poseStack.translate(-(minPos.get().getX() + maxPos.get().getX()) / 2F,
            -(minPos.get().getY() + maxPos.get().getY()) / 2F,
            -(minPos.get().getZ() + maxPos.get().getZ()) / 2F);
        StructurePreviewScene.of(level).submit(graphics, new Matrix4f(poseStack.last().pose()).translate(-0.5f, -0.5f, -0.5f),
            posX, posY, posX + size, posY + size, scale, Shapes.empty(), glitched ? 0.75f : 0);
    }

    public static float autoScale(
        Quaternionf rotation,
        AABB bounds,
        int windowWidth,
        int windowHeight,
        float padding
    ) {
        Matrix3f matrix = new Matrix3f().rotation(rotation);
        float sizeX = (float) bounds.getXsize();
        float sizeY = (float) bounds.getYsize();
        float sizeZ = (float) bounds.getZsize();
        float projectedWidth = Math.abs(matrix.m00()) * sizeX
            + Math.abs(matrix.m10()) * sizeY + Math.abs(matrix.m20()) * sizeZ;
        float projectedHeight = Math.abs(matrix.m01()) * sizeX
            + Math.abs(matrix.m11()) * sizeY + Math.abs(matrix.m21()) * sizeZ;
        return Math.min(
            (windowWidth - padding * 2) / Math.max(projectedWidth, 1.0e-4f),
            (windowHeight - padding * 2) / Math.max(projectedHeight, 1.0e-4f)
        );
    }

    private static Optional<BlockEntity> getCachedBlockEntity(BlockState state) {
        if (!state.hasBlockEntity()) return Optional.empty();
        if (RenderSupport.BLOCK_ENTITY_CACHE.containsKey(state)) return Optional.of(RenderSupport.BLOCK_ENTITY_CACHE.get(state));
        Optional<BlockEntity> opt = Optional.of(state.getBlock())
            .filter(b -> b instanceof EntityBlock)
            .map(b -> ((EntityBlock) b).newBlockEntity(BlockPos.ZERO, state));
        opt.ifPresent(be -> {
            RenderSupport.BLOCK_ENTITY_CACHE.put(state, be);
            if (RenderSupport.BLOCK_ENTITY_CACHE.size() > RenderSupport.MAX_CACHE_SIZE) {
                RenderSupport.BLOCK_ENTITY_CACHE.pollFirstEntry();
            }
        });
        return opt;
    }

    private record WipPreviewKey(Identifier recipeId, int stepCount) {
    }
}
