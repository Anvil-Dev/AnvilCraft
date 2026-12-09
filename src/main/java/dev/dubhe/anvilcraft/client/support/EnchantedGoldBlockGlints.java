package dev.dubhe.anvilcraft.client.support;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.SheetedDecalTextureGenerator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.anvilcraft.lib.v2.rendering.foundation.FeatureRendering;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.client.init.ModRenderTypes;
import dev.dubhe.anvilcraft.init.block.ModBlocks;
import dev.dubhe.anvilcraft.util.EnchantedGoldBlockPositions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import java.util.ArrayList;
import java.util.List;

@EventBusSubscriber(modid = AnvilCraft.MOD_ID, value = Dist.CLIENT)
public final class EnchantedGoldBlockGlints {
    private static final EnchantedGoldBlockGlints INSTANCE = new EnchantedGoldBlockGlints();
    private static final SubmitNodeStorage STORAGE = new SubmitNodeStorage();
    private static final float GLINT_TEXTURE_SCALE = 0.0078125F;
    private final RandomSource random = RandomSource.create();
    private final List<BlockStateModelPart> parts = new ArrayList<>();

    private EnchantedGoldBlockGlints() {
    }

    public static EnchantedGoldBlockGlints getInstance() {
        return INSTANCE;
    }

    @SubscribeEvent
    public static void frame(RenderLevelStageEvent.AfterLevel event) {
        if (EnchantedGoldBlockPositions.getPositions().isEmpty()) {
            return;
        }
        var mc = Minecraft.getInstance();
        var matrices = RenderSystem.getModelViewStack();
        matrices.pushMatrix().set(event.getModelViewMatrix());
        try {
            INSTANCE.render(new PoseStack(), STORAGE, event.getLevelRenderState().cameraRenderState.pos);
            FeatureRendering.draw(mc.gameRenderer.featureRenderDispatcher(), STORAGE, mc.gameRenderer.mainRenderTarget());
        } finally {
            matrices.popMatrix();
        }
    }

    public void render(PoseStack pose, SubmitNodeCollector collector, Vec3 camera) {
        var client = Minecraft.getInstance();
        var level = client.level;
        if (level == null) return;
        double distance = client.options.getEffectiveRenderDistance() * 16.0;
        var iterator = EnchantedGoldBlockPositions.getPositions().iterator();
        while (iterator.hasNext()) {
            var pos = iterator.next();
            if (pos.distToCenterSqr(camera) > distance * distance) continue;
            var state = level.getBlockState(pos);
            if (!state.is(ModBlocks.ENCHANTED_GOLD_BLOCK)) {
                iterator.remove();
                continue;
            }
            this.parts.clear();
            this.random.setSeed(42);
            client.getModelManager().getBlockStateModelSet().get(state).collectParts(level, pos, state, this.random, this.parts);
            final List<BlockStateModelPart> snapshot = List.copyOf(this.parts);
            pose.pushPose();
            pose.translate(pos.getX() - camera.x, pos.getY() - camera.y, pos.getZ() - camera.z);
            collector.submitCustomGeometry(pose, ModRenderTypes.ENCHANTED_GOLD_GLINT, (matrix, buffer) -> {
                var vertices = new SheetedDecalTextureGenerator(buffer, matrix, GLINT_TEXTURE_SCALE);
                for (var part : snapshot) {
                    for (var direction : Direction.values()) {
                        if (!Block.shouldRenderFace(level, pos, state, level.getBlockState(pos.relative(direction)), direction)) continue;
                        for (var quad : part.getQuads(direction)) emit(matrix, vertices, quad);
                    }
                    for (var quad : part.getQuads(null)) emit(matrix, vertices, quad);
                }
            });
            pose.popPose();
        }
    }

    private static void emit(PoseStack.Pose pose, VertexConsumer vertices, BakedQuad quad) {
        var normal = quad.direction().getUnitVec3i();
        for (int index = 0; index < 4; index++) {
            var point = quad.position(index);
            vertices.addVertex(pose, point.x(), point.y(), point.z()).setNormal(pose, normal.getX(), normal.getY(), normal.getZ());
        }
    }
}
