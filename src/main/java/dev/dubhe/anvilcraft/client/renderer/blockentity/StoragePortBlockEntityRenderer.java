package dev.dubhe.anvilcraft.client.renderer.blockentity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.dubhe.anvilcraft.block.entity.StoragePortBlockEntity;
import dev.dubhe.anvilcraft.client.renderer.blockentity.state.StoragePortRenderState;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public class StoragePortBlockEntityRenderer implements BlockEntityRenderer<StoragePortBlockEntity, StoragePortRenderState> {
    private static final Direction[] DIRECTIONS = Direction.values();

    private final ItemModelResolver resolver;
    private final MarkedItemRenderCache markerCache = new MarkedItemRenderCache();

    public StoragePortBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
        this.resolver = context.itemModelResolver();
    }

    @Override
    public int getViewDistance() {
        return MarkedItemRenderCache.VIEW_DISTANCE;
    }

    @Override
    public StoragePortRenderState createRenderState() {
        return new StoragePortRenderState();
    }

    @Override
    public void extractRenderState(
        StoragePortBlockEntity port, StoragePortRenderState state, float partialTick, Vec3 cameraPosition,
        ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress
    ) {
        BlockEntityRenderer.super.extractRenderState(port, state, partialTick, cameraPosition, breakProgress);
        state.visibleFaces = 0;
        state.markedItem = null;
        Level level = port.getLevel();
        if (level == null) {
            return;
        }
        BlockPos pos = port.getBlockPos();
        ItemStack marked = port.getMarkedItem();
        if (marked.isEmpty()) {
            this.markerCache.evict(level, pos);
            return;
        }
        int visibleFaces = 0;
        for (Direction direction : StoragePortBlockEntityRenderer.DIRECTIONS) {
            if (this.markerCache.isFaceVisible(
                level,
                pos,
                cameraPosition,
                direction,
                MarkedItemRenderCache.MARKER_FACE_OFFSET,
                MarkedItemRenderCache.MARKER_BACKFACE_MARGIN
            )) {
                visibleFaces |= 1 << direction.ordinal();
            }
        }
        if (visibleFaces == 0) {
            return;
        }
        state.markedItem = this.markerCache.resolve(level, pos, marked, this.resolver);
        state.visibleFaces = visibleFaces;
    }

    @Override
    public void submit(StoragePortRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.markedItem == null || state.visibleFaces == 0) {
            return;
        }
        for (Direction direction : StoragePortBlockEntityRenderer.DIRECTIONS) {
            if ((state.visibleFaces & (1 << direction.ordinal())) == 0) {
                continue;
            }
            pose.pushPose();
            pose.translate(0.5 + direction.getStepX() * 0.4, 0.5 + direction.getStepY() * 0.4, 0.5 + direction.getStepZ() * 0.4);
            pose.scale(0.8F, 0.8F, 0.8F);
            // 固定展示姿态的物品正面朝向负 Z，需要将它转向各面的外侧。
            switch (direction) {
                case SOUTH -> pose.mulPose(Axis.YP.rotationDegrees(180));
                case EAST -> pose.mulPose(Axis.YP.rotationDegrees(-90));
                case WEST -> pose.mulPose(Axis.YP.rotationDegrees(90));
                case UP -> pose.mulPose(Axis.XP.rotationDegrees(90));
                case DOWN -> pose.mulPose(Axis.XP.rotationDegrees(-90));
                default -> {
                }
            }
            state.markedItem.submit(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            pose.popPose();
        }
    }
}
