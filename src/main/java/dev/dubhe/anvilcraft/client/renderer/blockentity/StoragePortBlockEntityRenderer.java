package dev.dubhe.anvilcraft.client.renderer.blockentity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.dubhe.anvilcraft.block.entity.StoragePortBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * 仓储端口渲染器：已标记时在可见且朝向相机的面上渲染标记物品。
 */
public class StoragePortBlockEntityRenderer implements BlockEntityRenderer<StoragePortBlockEntity> {
    private static final Direction[] DIRECTIONS = Direction.values();

    private final MarkedItemRenderCache markerCache = new MarkedItemRenderCache();

    public StoragePortBlockEntityRenderer(BlockEntityRendererProvider.Context ignore) {
    }

    @Override
    public int getViewDistance() {
        return MarkedItemRenderCache.VIEW_DISTANCE;
    }

    @Override
    public void render(
        StoragePortBlockEntity port,
        float tickDelta,
        PoseStack poseStack,
        MultiBufferSource vertexConsumers,
        int light,
        int overlay
    ) {
        Level level = port.getLevel();
        if (level == null) {
            return;
        }
        BlockPos pos = port.getBlockPos();
        ItemStack markedItem = port.getMarkedItem();
        if (markedItem.isEmpty()) {
            this.markerCache.evict(level, pos);
            return;
        }

        Minecraft client = Minecraft.getInstance();
        Vec3 cameraPosition = client.gameRenderer.getMainCamera().getPosition();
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

        ItemRenderer itemRenderer = client.getItemRenderer();
        BakedModel model = this.markerCache.resolve(level, pos, markedItem, itemRenderer);
        if (model == null) {
            return;
        }

        for (Direction direction : StoragePortBlockEntityRenderer.DIRECTIONS) {
            if ((visibleFaces & (1 << direction.ordinal())) == 0) {
                continue;
            }
            poseStack.pushPose();
            poseStack.translate(
                0.5 + direction.getStepX() * 0.4,
                0.5 + direction.getStepY() * 0.4,
                0.5 + direction.getStepZ() * 0.4
            );
            poseStack.scale(0.8f, 0.8f, 0.8f);
            // 固定展示姿态的物品正面朝向负 Z，需要将它转向各面的外侧。
            switch (direction) {
                case SOUTH -> poseStack.mulPose(Axis.YP.rotationDegrees(180));
                case EAST -> poseStack.mulPose(Axis.YP.rotationDegrees(-90));
                case WEST -> poseStack.mulPose(Axis.YP.rotationDegrees(90));
                case UP -> poseStack.mulPose(Axis.XP.rotationDegrees(90));
                case DOWN -> poseStack.mulPose(Axis.XP.rotationDegrees(-90));
                default -> {
                }
            }
            itemRenderer.render(markedItem, ItemDisplayContext.FIXED, false, poseStack, vertexConsumers, light, overlay, model);
            poseStack.popPose();
        }
    }
}
