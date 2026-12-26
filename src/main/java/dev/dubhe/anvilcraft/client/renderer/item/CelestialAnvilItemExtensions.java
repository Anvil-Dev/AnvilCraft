package dev.dubhe.anvilcraft.client.renderer.item;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.dubhe.anvilcraft.integration.iris.IrisState;
import dev.dubhe.anvilcraft.mixin.accessor.GameRendererAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

public final class CelestialAnvilItemExtensions implements IClientItemExtensions {
    @Override
    public boolean applyCustomHandTransform(PoseStack pose, PlayerRenderState playerState, HumanoidArm arm, ItemStack stack,
                                            float partialTick, float equipProgress, float swingProgress) {
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        float swing = Mth.sin(Mth.sqrt(swingProgress) * Mth.PI);
        pose.translate(side * (0.42F - swing * 0.08F), -0.5F - equipProgress * 0.6F, -0.8F - swing * 0.15F);
        AvatarRenderState avatar = playerState.avatarRenderState;
        if (avatar != null && !avatar.isInvisible) {
            final var skin = avatar.skin.body().texturePath();
            final int light = avatar.lightCoords;
            pose.pushPose();
            pose.translate(side * -0.4F, 0.07F, 0.75F);
            pose.rotateDegrees(Axis.XP, -90);
            pose.rotateDegrees(Axis.YP, 180);
            var client = Minecraft.getInstance();
            AvatarRenderer<?> renderer = client.getEntityRenderDispatcher().getRenderer(avatar);
            SubmitNodeCollector collector = IrisState.getHandSubmitNodeStorage(
                ((GameRendererAccessor) client.gameRenderer).anvilcraft$getHandAndScreenSubmitNodeStorage()
            );
            if (arm == HumanoidArm.RIGHT) {
                renderer.submitRightHand(pose, collector, light, skin, avatar.showRightSleeve);
            } else {
                renderer.submitLeftHand(pose, collector, light, skin, avatar.showLeftSleeve);
            }
            pose.popPose();
        }
        return true;
    }
}
