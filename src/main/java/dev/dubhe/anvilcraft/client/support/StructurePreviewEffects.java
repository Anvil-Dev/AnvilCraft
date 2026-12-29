package dev.dubhe.anvilcraft.client.support;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import dev.anvilcraft.lib.v2.rendering.ALRPostEffects;
import dev.anvilcraft.lib.v2.rendering.glitch.GlitchPostEffect;
import dev.anvilcraft.lib.v2.rendering.preview.StructurePreviewPipRenderer;
import dev.dubhe.anvilcraft.client.init.ModRenderPipelines;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPassLayouts;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.util.ARGB;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.jspecify.annotations.Nullable;

import java.util.Optional;
import java.util.function.BiConsumer;

/** 为砧库结构预览添加范围框、扫描后处理及轮盘的附加模型。 */
public record StructurePreviewEffects(
    VoxelShape range, float opacity, @Nullable BiConsumer<SubmitNodeCollector, PoseStack> additional,
    @Nullable GlitchPostEffect glitchPostEffect
) implements StructurePreviewPipRenderer.Effects {
    public StructurePreviewEffects(
        VoxelShape range, float opacity, @Nullable BiConsumer<SubmitNodeCollector, PoseStack> additional
    ) {
        this(range, opacity, additional, null);
    }

    @Override
    public void submit(SubmitNodeCollector collector, PoseStack pose) {
        if (this.additional != null) {
            this.additional.accept(collector, pose);
        }
    }

    @Override
    public void render(StructurePreviewPipRenderer.State state, GpuTextureView texture, GuiRenderState guiState) {
        int guiScale = Minecraft.getInstance().gameRenderer.gameRenderState().windowRenderState.guiScale;
        int width = (state.x1() - state.x0()) * guiScale;
        int height = (state.y1() - state.y0()) * guiScale;
        float scale = state.scale() * guiScale;
        if (!this.range.isEmpty()) {
            Matrix4f transform = new Matrix4f().translate(width / 2f, height / 2f, 0)
                .scale(scale, -scale, scale).mul(state.transform());
            drawRangeOverlay(transform, this.range, texture);
        }
        if (this.opacity > 0) {
            this.drawScanEffect(texture, state, width, height, this.opacity, guiState);
        }
    }

    private static void drawRangeBox(Matrix4f pose, VertexConsumer vertices, VoxelShape shape) {
        // 线宽使用预览纹理的像素坐标，避免主窗口尺寸改变线宽。
        float shrink = (1f - 1f / 256) * 0.99975586f;
        shape.forAllEdges((x0, y0, z0, x1, y1, z1) -> {
            var start = pose.transformPosition(new Vector3f((float) x0, (float) y0, (float) z0));
            var end = pose.transformPosition(new Vector3f((float) x1, (float) y1, (float) z1));
            start.mul(shrink);
            end.mul(shrink);
            float dx = end.x - start.x;
            float dy = end.y - start.y;
            float length = (float) Math.sqrt(dx * dx + dy * dy);
            if (length < 0.0001f) {
                return;
            }
            float offsetX = -dy * 1.25F / length;
            float offsetY = dx * 1.25F / length;
            vertices.addVertex(start.x + offsetX, start.y + offsetY, start.z).setColor(0xFF00FFCC);
            vertices.addVertex(start.x - offsetX, start.y - offsetY, start.z).setColor(0xFF00FFCC);
            vertices.addVertex(end.x - offsetX, end.y - offsetY, end.z).setColor(0xFF00FFCC);
            vertices.addVertex(end.x + offsetX, end.y + offsetY, end.z).setColor(0xFF00FFCC);
        });
    }

    private static void drawRangeOverlay(Matrix4f pose, VoxelShape shape, GpuTextureView target) {
        try (ByteBufferBuilder mem = new ByteBufferBuilder(4096)) {
            BufferBuilder builder = new BufferBuilder(mem, PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_COLOR);
            drawRangeBox(pose, builder, shape);
            try (MeshData data = builder.build()) {
                if (data == null) {
                    return;
                }
                int count = data.drawState().indexCount();
                var indices = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
                var indexBuffer = indices.getBuffer(count);
                var transform = RenderSystem.getDynamicUniforms().writeTransform(
                    new Matrix4f(), new Vector4f(1, 1, 1, 1), new Vector3f(), new Matrix4f());
                try (GpuBuffer vertices = RenderSystem.getDevice().createBuffer(
                    () -> "Structure preview range", GpuBuffer.USAGE_VERTEX, data.vertexBuffer());
                     var pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(
                         () -> "Structure preview range", RenderPassLayouts.COLOR_ONLY, target, Optional.empty()
                     )) {
                    pass.setPipeline(RenderSystem.getCompiledPipeline(
                        ModRenderPipelines.STRUCTURE_PREVIEW_RANGE, pass.activeSubpass()));
                    pass.setVertexBuffer(0, vertices.slice());
                    pass.setIndexBuffer(indexBuffer, indices.type());
                    pass.setUniform("DynamicTransforms", transform);
                    RenderSystem.bindDefaultUniforms(pass);
                    pass.drawIndexed(count, 1, 0, 0, 0);
                }
            }
        }
    }

    private void drawScanEffect(
        GpuTextureView source,
        StructurePreviewPipRenderer.State state,
        int width,
        int height,
        float opacity,
        GuiRenderState guiState
    ) {
        GlitchPostEffect effect = this.glitchPostEffect == null
            ? ALRPostEffects.getGlitchPostEffect() : this.glitchPostEffect;
        if (effect == null) return;
        var processed = effect.process(source, width, height);
        float u1 = (float) width / effect.getGlitchOutputTarget().width;
        float v1 = (float) height / effect.getGlitchOutputTarget().height;
        int tint = ARGB.white(Math.clamp(opacity / 0.85f, 0.0f, 1.0f));
        // 同一层的纹理会按哈希值排序，扫描效果必须在原始预览之后混合。
        guiState.up();
        guiState.addBlitToCurrentLayer(new BlitRenderState(
            GuiPipeline.TEXTURED_PREMULTIPLIED_ALPHA,
            TextureSetup.singleTexture(processed, effect.getSampler()),
            state.pose(),
            state.x0(),
            state.y0(),
            state.x1(),
            state.y1(),
            0,
            u1,
            0,
            v1,
            tint,
            state.scissorArea(),
            null
        ));
    }
}
