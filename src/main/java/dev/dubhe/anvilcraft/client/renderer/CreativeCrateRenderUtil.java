package dev.dubhe.anvilcraft.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.core.Direction;

public final class CreativeCrateRenderUtil {
    /// 全部六个面的可见位掩码。
    public static final int ALL_FACES = 0b111111;

    /// 各面下标对应的世界方向，与 `applyFace` 的平移偏移一一对应。
    private static final Direction[] FACE_DIRECTIONS = {
        Direction.SOUTH,
        Direction.NORTH,
        Direction.EAST,
        Direction.WEST,
        Direction.DOWN,
        Direction.UP
    };

    private CreativeCrateRenderUtil() {
    }

    /// 返回面下标对应的外法向方向。
    public static Direction faceDirection(int side) {
        return CreativeCrateRenderUtil.FACE_DIRECTIONS[side];
    }

    public static void submit(
        ItemStackRenderState item, PoseStack pose, SubmitNodeCollector collector, int light, int overlay, int outline
    ) {
        CreativeCrateRenderUtil.submit(item, pose, collector, light, overlay, outline, CreativeCrateRenderUtil.ALL_FACES);
    }

    /// 按位掩码提交可见面的物品标记，物品渲染路径传入 `ALL_FACES` 保持六面完整显示。
    public static void submit(
        ItemStackRenderState item,
        PoseStack pose,
        SubmitNodeCollector collector,
        int light,
        int overlay,
        int outline,
        int visibleFaces
    ) {
        if (visibleFaces == 0) {
            return;
        }
        for (int side = 0; side < 6; side++) {
            if ((visibleFaces & (1 << side)) == 0) {
                continue;
            }
            pose.pushPose();
            CreativeCrateRenderUtil.applyFace(pose, side);
            item.submit(pose, collector, light, overlay, outline);
            pose.popPose();
        }
    }

    public static void applyFace(PoseStack pose, int side) {
        switch (side) {
            case 0 -> pose.translate(0.5, 0.5, 0.9);
            case 1 -> pose.translate(0.5, 0.5, 0.1);
            case 2 -> pose.translate(0.9, 0.5, 0.5);
            case 3 -> pose.translate(0.1, 0.5, 0.5);
            case 4 -> pose.translate(0.5, 0.1, 0.5);
            case 5 -> pose.translate(0.5, 0.9, 0.5);
            default -> throw new IllegalArgumentException("Invalid crate face: " + side);
        }
        pose.scale(0.8F, 0.8F, 0.8F);
        if (side == 2 || side == 3) pose.mulPose(Axis.YP.rotationDegrees(90));
        if (side == 4 || side == 5) pose.mulPose(Axis.XP.rotationDegrees(90));
        if (side == 5) pose.mulPose(Axis.ZP.rotationDegrees(180));
    }
}
