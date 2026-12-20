package dev.dubhe.anvilcraft.integration.iris;

import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import dev.anvilcraft.lib.v2.rendering.foundation.FeatureRendering;
import dev.dubhe.anvilcraft.AnvilCraft;
import net.irisshaders.iris.pathways.HandRenderer;
import net.irisshaders.iris.shadows.ShadowRenderingState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;
import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Keeps celestial emission and atmosphere out of the shader pack's color processing. */
@EventBusSubscriber(modid = AnvilCraft.MOD_ID, value = Dist.CLIENT)
public final class CelestialIrisRenderer {
    private static final int MAX_DRAWS = 8192;
    private static final SubmitNodeStorage STORAGE = new SubmitNodeStorage();
    private static final List<Draw> DRAWS = new ArrayList<>();
    private static final List<Draw> ATMOSPHERES = new ArrayList<>();
    private static boolean collecting;
    private static boolean failed;

    private CelestialIrisRenderer() {
    }

    public static void beginFrame() {
        DRAWS.clear();
        ATMOSPHERES.clear();
        FeatureRendering.clear(STORAGE);
        collecting = !failed;
    }

    public static void submit(
        PoseStack pose, OrderedSubmitNodeCollector collector, RenderType type,
        SubmitNodeCollector.CustomGeometryRenderer renderer, boolean atmosphere
    ) {
        if (!IrisState.isShaderEnabled()) {
            collector.submitCustomGeometry(pose, type, renderer);
            return;
        }
        collector.submitCustomGeometry(pose, type, (matrix, vertices) -> {
            if (!defer(matrix, type, renderer, atmosphere)) renderer.render(matrix, vertices);
        });
    }

    private static boolean defer(
        PoseStack.Pose pose, RenderType type, SubmitNodeCollector.CustomGeometryRenderer renderer, boolean atmosphere
    ) {
        if (!collecting || HandRenderer.getInstance().isActive()) return false;
        if (ShadowRenderingState.areShadowsCurrentlyBeingRendered()) return true;
        var projection = RenderSystem.getProjectionMatrixBuffer();
        var fog = RenderSystem.getShaderFog();
        if (projection == null || fog == null || DRAWS.size() + ATMOSPHERES.size() >= MAX_DRAWS) return false;
        var target = atmosphere ? ATMOSPHERES : DRAWS;
        target.add(new Draw(pose.copy(), type, renderer, RenderSystem.getModelViewMatrixCopy(),
            projection, RenderSystem.getProjectionType(), fog));
        return true;
    }

    public static void render() {
        collecting = false;
        if (DRAWS.isEmpty() && ATMOSPHERES.isEmpty()) return;
        var projection = RenderSystem.getProjectionMatrixBuffer();
        var projectionType = RenderSystem.getProjectionType();
        var fog = RenderSystem.getShaderFog();
        var modelView = RenderSystem.getModelViewStack();
        modelView.pushMatrix();
        try {
            flushList(DRAWS);
            flushList(ATMOSPHERES);
        } catch (RuntimeException exception) {
            failed = true;
            AnvilCraft.LOGGER.warn("Celestial Iris composition unavailable; using native rendering", exception);
        } finally {
            modelView.popMatrix();
            if (projection != null) RenderSystem.setProjectionMatrix(projection, projectionType);
            if (fog != null) RenderSystem.setShaderFog(fog);
            FeatureRendering.clear(STORAGE);
            DRAWS.clear();
            ATMOSPHERES.clear();
        }
    }

    private static void flushList(List<Draw> draws) {
        if (draws.isEmpty()) return;
        var client = Minecraft.getInstance();
        var dispatcher = client.gameRenderer.featureRenderDispatcher();
        var target = client.gameRenderer.mainRenderTarget();
        var stack = new PoseStack();
        @Nullable Draw currentState = null;
        for (Draw draw : draws) {
            if (currentState != null && !draw.sameUniforms(currentState)) {
                FeatureRendering.draw(dispatcher, STORAGE, target);
            }
            if (currentState == null || !draw.sameUniforms(currentState)) {
                RenderSystem.getModelViewStack().set(draw.modelView);
                RenderSystem.setProjectionMatrix(draw.projection, draw.projectionType);
                RenderSystem.setShaderFog(draw.fog);
                currentState = draw;
            }
            stack.pushPose();
            try {
                stack.last().pose().set(draw.pose.pose());
                stack.last().normal().set(draw.pose.normal());
                STORAGE.submitCustomGeometry(stack, draw.type, draw.geometry);
            } finally {
                stack.popPose();
            }
        }
        FeatureRendering.draw(dispatcher, STORAGE, target);
    }

    @SubscribeEvent
    public static void reload(ModelEvent.BakingCompleted event) {
        reset();
    }

    public static void reset() {
        DRAWS.clear();
        ATMOSPHERES.clear();
        FeatureRendering.clear(STORAGE);
        collecting = false;
        failed = false;
    }

    private record Draw(PoseStack.Pose pose, RenderType type, SubmitNodeCollector.CustomGeometryRenderer geometry,
                        Matrix4f modelView, GpuBufferSlice projection, ProjectionType projectionType, GpuBufferSlice fog) {
        private boolean sameUniforms(Draw other) {
            return this.projectionType == other.projectionType
                && Objects.equals(this.projection, other.projection)
                && Objects.equals(this.fog, other.fog)
                && this.modelView.equals(other.modelView);
        }
    }
}
