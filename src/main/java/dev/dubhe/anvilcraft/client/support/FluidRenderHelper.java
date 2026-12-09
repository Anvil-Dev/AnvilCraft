/*
 * Original Code Copyright (C) 2022 The Create Team
 * Source: https://github.com/Creators-of-Create/Ponder
 *
 * This file is part of "Ponder" project, which is licensed under
 * the MIT License.
 *
 * --- MODIFICATIONS ---
 * This file has been modified for use in AnvilCraft.
 * Modifications made by: QiuShui1012
 * Modification date: 2026/4/24
 * These modifications continue to be licensed under LGPLv3.
 * -------------------------------------------------------------
 */

package dev.dubhe.anvilcraft.client.support;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.dubhe.anvilcraft.mixin.accessor.FluidStateModelSetAccessor;
import dev.dubhe.anvilcraft.util.LiquidEnchantmentClientFluidTypeExtension;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.block.FluidStateModelSet;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.client.extensions.common.IClientFluidExtensions;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import org.joml.Vector3f;

import java.util.Set;

public final class FluidRenderHelper {
    public static final FluidRenderHelper INSTANCE = new FluidRenderHelper();

    public static FluidModel getModel(FluidStateModelSet set, Fluid fluid) {
        FluidStateModelSetAccessor accessor = (FluidStateModelSetAccessor) set;
        return accessor.getModelByFluid().getOrDefault(fluid, accessor.getMissingModel());
    }

    public static void submitFluidBox(
        FluidResource resource, int amount, float minX, float minY, float minZ, float maxX, float maxY, float maxZ,
        float opacity, PoseStack pose, SubmitNodeCollector collector, int light, RenderType translucent
    ) {
        submitFluidBox(resource, amount, minX, minY, minZ, maxX, maxY, maxZ,
            opacity, pose, collector, light, translucent, true, false);
    }

    public static void submitFluidBox(
        FluidResource resource, int amount, float minX, float minY, float minZ, float maxX, float maxY, float maxZ,
        float opacity, PoseStack pose, SubmitNodeCollector collector, int light, RenderType translucent,
        boolean renderBottom, boolean flowingSides
    ) {
        var model = getModel(Minecraft.getInstance().getModelManager().getFluidStateModelSet(), resource.getFluid());
        var tint = model.fluidTintSource();
        int color = tint == null ? -1 : tint.colorAsStack(resource.toStack(Math.max(1, amount)));
        var sprite = model.stillMaterial().sprite();
        RenderType type = renderType(resource, translucent);
        var sideSprite = flowingSides ? model.flowingMaterial().sprite() : sprite;
        collector.submitCustomGeometry(pose, type, (submittedPose, output) -> INSTANCE.renderFluidBox(
            sprite, resource, minX, minY, minZ, maxX, maxY, maxZ,
            color, output, submittedPose, light, renderBottom ? Set.of() : Set.of(Direction.DOWN), false, opacity, sideSprite));
    }

    public static RenderType renderType(FluidResource resource, RenderType translucent) {
        return resource.is(NeoForgeMod.MILK.get()) ? RenderTypes.cutoutMovingBlock() : translucent;
    }

    public void renderFluidBox(
        TextureAtlasSprite sprite,
        FluidResource fluid,
        float minX,
        float minY,
        float minZ,
        float maxX,
        float maxY,
        float maxZ,
        int color,
        VertexConsumer builder,
        PoseStack.Pose pose,
        int light,
        boolean renderBottom,
        boolean invertGasses
    ) {
        this.renderFluidBox(sprite, fluid, minX, minY, minZ, maxX, maxY, maxZ, color, builder, pose, light, renderBottom, invertGasses, 1);
    }

    public void renderFluidBox(
        TextureAtlasSprite sprite, FluidResource fluid,
        float minX, float minY, float minZ, float maxX, float maxY, float maxZ,
        int color, VertexConsumer builder, PoseStack.Pose pose, int light, boolean renderBottom, boolean invertGasses, float opacity
    ) {
        this.renderFluidBox(sprite, fluid, minX, minY, minZ, maxX, maxY, maxZ, color, builder, pose, light,
            renderBottom ? Set.of() : Set.of(Direction.DOWN), invertGasses, opacity);
    }

    public void renderFluidBox(
        TextureAtlasSprite sprite, FluidResource fluid,
        float minX, float minY, float minZ, float maxX, float maxY, float maxZ,
        int color, VertexConsumer builder, PoseStack.Pose pose, int light, Set<Direction> skippedSides, boolean invertGasses, float opacity
    ) {
        this.renderFluidBox(sprite, fluid, minX, minY, minZ, maxX, maxY, maxZ, color, builder, pose, light,
            skippedSides, invertGasses, opacity, sprite);
    }

    public void renderFluidBox(
        TextureAtlasSprite sprite, FluidResource fluid,
        float minX, float minY, float minZ, float maxX, float maxY, float maxZ,
        int color, VertexConsumer builder, PoseStack.Pose pose, int light, Set<Direction> skippedSides,
        boolean invertGasses, float opacity, TextureAtlasSprite sideSprite
    ) {
        int blockLightIn = (light >> 4) & 0xF;
        int luminosity = Math.max(blockLightIn, fluid.getFluid().getLightEmission());
        light = (light & 0xF00000) | luminosity << 4;

        Vector3f center = new Vector3f(minX + (maxX - minX) / 2, minY + (maxY - minY) / 2, minZ + (maxZ - minZ) / 2);
        if (invertGasses && fluid.is(Tags.Fluids.LIGHTER_THAN_AIR)) {
            pose.translate(center.x, center.y, center.z);
            pose.rotate(Axis.XP.rotationDegrees(180));
            pose.translate(-center.x, -center.y, -center.z);
        }

        IClientFluidExtensions extension = IClientFluidExtensions.of(fluid.getFluid());
        int[] colors = extension instanceof LiquidEnchantmentClientFluidTypeExtension liquidEnchantment
            ? liquidEnchantment.getLayerColors(fluid.toStack(1))
            : new int[]{color};
        for (int layerColor : colors) {
            layerColor = ARGB.color(ARGB.alpha(layerColor) * (int) (Math.clamp(opacity, 0.0F, 1.0F) * 255) / 255, layerColor);
            for (Direction side : Direction.values()) {
                if (skippedSides.contains(side)) continue;

                TextureAtlasSprite texture = side.getAxis().isHorizontal() ? sideSprite : sprite;
                boolean positive = side.getAxisDirection() == Direction.AxisDirection.POSITIVE;
                if (side.getAxis().isHorizontal()) {
                    if (side.getAxis() == Direction.Axis.X) {
                        FluidRenderHelper.renderStillTiledFace(
                            side, minZ, minY, maxZ, maxY, positive ? maxX : minX,
                            builder, pose, light, layerColor, texture
                        );
                    } else {
                        FluidRenderHelper.renderStillTiledFace(
                            side, minX, minY, maxX, maxY, positive ? maxZ : minZ,
                            builder, pose, light, layerColor, texture
                        );
                    }
                } else {
                    FluidRenderHelper.renderStillTiledFace(
                        side, minX, minZ, maxX, maxZ, positive ? maxY : minY,
                        builder, pose, light, layerColor, texture
                    );
                }
            }
        }
    }

    public static void renderStillTiledFace(
        Direction dir, float left, float down, float right, float up,
        float depth, VertexConsumer builder, PoseStack.Pose pose, int light, int color, TextureAtlasSprite texture
    ) {
        FluidRenderHelper.renderTiledFace(dir, left, down, right, up, depth, builder, pose, light, color, texture, 1);
    }

    public static void renderTiledFace(
        Direction dir,
        float left,
        float down,
        float right,
        float up,
        float depth,
        VertexConsumer builder,
        PoseStack.Pose pose,
        int light,
        int color,
        TextureAtlasSprite texture,
        float textureScale
    ) {
        boolean positive = dir.getAxisDirection() == Direction.AxisDirection.POSITIVE;
        boolean horizontal = dir.getAxis().isHorizontal();
        boolean x = dir.getAxis() == Direction.Axis.X;

        float widthSize = (float) texture.contents().width() / (texture.getU1() - texture.getU0());
        float heightSize = (float) texture.contents().height() / (texture.getV1() - texture.getV0());
        float shrink = 4.0F / Math.max(heightSize, widthSize) * 0.25F * textureScale;
        float centerU = texture.getU0() + (texture.getU1() - texture.getU0()) * 0.5F * textureScale;
        float centerV = texture.getV0() + (texture.getV1() - texture.getV0()) * 0.5F * textureScale;

        float f;
        float x2;
        float y2;
        float u1;
        float u2;
        float v1;
        float v2;
        for (float x1 = left; x1 < right; x1 = x2) {
            f = Mth.floor(x1);
            x2 = Math.min(f + 1, right);
            if (dir == Direction.NORTH || dir == Direction.EAST) {
                f = Mth.ceil(x2);
                u1 = texture.getU((f - x2) * textureScale);
                u2 = texture.getU((f - x1) * textureScale);
            } else {
                u1 = texture.getU((x1 - f) * textureScale);
                u2 = texture.getU((x2 - f) * textureScale);
            }
            u1 = Mth.lerp(shrink, u1, centerU);
            u2 = Mth.lerp(shrink, u2, centerU);
            for (float y1 = down; y1 < up; y1 = y2) {
                f = Mth.floor(y1);
                y2 = Math.min(f + 1, up);
                if (dir == Direction.UP) {
                    v1 = texture.getV((y1 - f) * textureScale);
                    v2 = texture.getV((y2 - f) * textureScale);
                } else {
                    f = Mth.ceil(y2);
                    v1 = texture.getV((f - y2) * textureScale);
                    v2 = texture.getV((f - y1) * textureScale);
                }
                v1 = Mth.lerp(shrink, v1, centerV);
                v2 = Mth.lerp(shrink, v2, centerV);

                if (horizontal) {
                    if (x) {
                        FluidRenderHelper.putVertex(builder, pose, depth, y2, positive ? x2 : x1, color, u1, v1, dir, light);
                        FluidRenderHelper.putVertex(builder, pose, depth, y1, positive ? x2 : x1, color, u1, v2, dir, light);
                        FluidRenderHelper.putVertex(builder, pose, depth, y1, positive ? x1 : x2, color, u2, v2, dir, light);
                        FluidRenderHelper.putVertex(builder, pose, depth, y2, positive ? x1 : x2, color, u2, v1, dir, light);
                    } else {
                        FluidRenderHelper.putVertex(builder, pose, positive ? x1 : x2, y2, depth, color, u1, v1, dir, light);
                        FluidRenderHelper.putVertex(builder, pose, positive ? x1 : x2, y1, depth, color, u1, v2, dir, light);
                        FluidRenderHelper.putVertex(builder, pose, positive ? x2 : x1, y1, depth, color, u2, v2, dir, light);
                        FluidRenderHelper.putVertex(builder, pose, positive ? x2 : x1, y2, depth, color, u2, v1, dir, light);
                    }
                } else {
                    FluidRenderHelper.putVertex(builder, pose, x1, depth, positive ? y1 : y2, color, u1, v1, dir, light);
                    FluidRenderHelper.putVertex(builder, pose, x1, depth, positive ? y2 : y1, color, u1, v2, dir, light);
                    FluidRenderHelper.putVertex(builder, pose, x2, depth, positive ? y2 : y1, color, u2, v2, dir, light);
                    FluidRenderHelper.putVertex(builder, pose, x2, depth, positive ? y1 : y2, color, u2, v1, dir, light);
                }
            }
        }
    }

    private static void putVertex(
        VertexConsumer builder, PoseStack.Pose pose, float x, float y, float z, int color, float u,
        float v, Direction face, int light
    ) {

        Vec3i normal = face.getUnitVec3i();
        int a = color >> 24 & 0xff;
        int r = color >> 16 & 0xff;
        int g = color >> 8 & 0xff;
        int b = color & 0xff;

        builder.addVertex(pose.pose(), x, y, z)
            .setColor(r, g, b, a)
            .setUv(u, v)
            .setLight(light)
            .setNormal(pose.copy(), normal.getX(), normal.getY(), normal.getZ());
    }
}

