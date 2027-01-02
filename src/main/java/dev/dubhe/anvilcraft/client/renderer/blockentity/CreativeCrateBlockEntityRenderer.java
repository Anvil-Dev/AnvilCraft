package dev.dubhe.anvilcraft.client.renderer.blockentity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.dubhe.anvilcraft.api.item.InfinityItemStackHandler;
import dev.dubhe.anvilcraft.block.entity.CreativeCrateBlockEntity;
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

public class CreativeCrateBlockEntityRenderer implements BlockEntityRenderer<CreativeCrateBlockEntity> {
    private static final Direction[] FACE_DIRECTIONS = {
        Direction.SOUTH,
        Direction.NORTH,
        Direction.EAST,
        Direction.WEST,
        Direction.DOWN,
        Direction.UP
    };

    private final MarkedItemRenderCache markerCache = new MarkedItemRenderCache();

    public CreativeCrateBlockEntityRenderer(BlockEntityRendererProvider.Context ignore) {
    }

    @Override
    public int getViewDistance() {
        return MarkedItemRenderCache.VIEW_DISTANCE;
    }

    @Override
    public void render(
        CreativeCrateBlockEntity crate, float tickDelta, PoseStack poseStack, MultiBufferSource vertexConsumers, int light, int overlay) {
        Level level = crate.getLevel();
        if (level == null) {
            return;
        }
        BlockPos pos = crate.getBlockPos();
        InfinityItemStackHandler itemStackHandler = crate.getItemStackHandler();
        ItemStack stackInSlot = itemStackHandler.getStackInSlot(0);
        if (stackInSlot.isEmpty()) {
            this.markerCache.evict(level, pos);
            return;
        }

        Minecraft client = Minecraft.getInstance();
        Vec3 cameraPosition = client.gameRenderer.getMainCamera().getPosition();
        int visibleFaces = 0;
        for (int side = 0; side < 6; side++) {
            if (this.markerCache.isFaceVisible(
                level,
                pos,
                cameraPosition,
                CreativeCrateBlockEntityRenderer.FACE_DIRECTIONS[side],
                MarkedItemRenderCache.MARKER_FACE_OFFSET,
                MarkedItemRenderCache.MARKER_BACKFACE_MARGIN
            )) {
                visibleFaces |= 1 << side;
            }
        }
        if (visibleFaces == 0) {
            return;
        }

        ItemRenderer itemRenderer = client.getItemRenderer();
        BakedModel model = this.markerCache.resolve(level, pos, stackInSlot, itemRenderer);
        if (model == null) {
            return;
        }

        for (int side = 0; side < 6; side++) {
            if ((visibleFaces & (1 << side)) == 0) {
                continue;
            }
            poseStack.pushPose();
            CreativeCrateBlockEntityRenderer.applyFace(poseStack, side);
            itemRenderer.render(stackInSlot, ItemDisplayContext.FIXED, false, poseStack, vertexConsumers, light, overlay, model);
            poseStack.popPose();
        }
    }

    private static void applyFace(PoseStack poseStack, int side) {
        switch (side) {
            case 0 -> poseStack.translate(0.5, 0.5, 0.9);
            case 1 -> poseStack.translate(0.5, 0.5, 0.1);
            case 2 -> poseStack.translate(0.9, 0.5, 0.5);
            case 3 -> poseStack.translate(0.1, 0.5, 0.5);
            case 4 -> poseStack.translate(0.5, 0.1, 0.5);
            case 5 -> poseStack.translate(0.5, 0.9, 0.5);
            default -> throw new IllegalArgumentException("Invalid crate face: " + side);
        }
        poseStack.scale(0.8f, 0.8f, 0.8f);
        if (side == 2 || side == 3) {
            poseStack.mulPose(Axis.YP.rotationDegrees(90));
        }
        if (side == 4 || side == 5) {
            poseStack.mulPose(Axis.XP.rotationDegrees(90));
        }
        if (side == 5) {
            poseStack.mulPose(Axis.ZP.rotationDegrees(180));
        }
    }
}
