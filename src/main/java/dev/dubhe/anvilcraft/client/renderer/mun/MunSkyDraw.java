package dev.dubhe.anvilcraft.client.renderer.mun;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import dev.dubhe.anvilcraft.worldgen.MunSkyMath;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.texture.TextureHandle;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.jspecify.annotations.Nullable;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;

/** 在提取阶段准备月球天空的顶点和纹理，绘制阶段只绑定已就绪的资源。 */
final class MunSkyDraw implements AutoCloseable {
    private static final int UNIFORM_SIZE = 192;
    private final GpuBuffer sky = RenderSystem.getDevice().createBuffer(() -> "Mun sky uniforms",
        GpuBuffer.USAGE_COPY_DST | GpuBuffer.USAGE_UNIFORM, UNIFORM_SIZE);
    private final GpuBuffer identityProjection = RenderSystem.getDevice().createBuffer(() -> "Mun sky identity projection",
        GpuBuffer.USAGE_COPY_DST | GpuBuffer.USAGE_UNIFORM, 64);
    private final List<Entry> entries = new ArrayList<>();
    private GpuBuffer vertices = RenderSystem.getDevice().createBuffer(() -> "Mun sky vertices",
        GpuBuffer.USAGE_COPY_DST | GpuBuffer.USAGE_VERTEX, 65536);
    private int vertexCapacity = 65536;
    private @Nullable TextureHandle earth;
    private @Nullable TextureHandle blocks;

    MunSkyDraw() {
        try (var stack = MemoryStack.stackPush()) {
            ByteBuffer identity = stack.malloc(64);
            new Matrix4f().identity().get(0, identity);
            RenderSystem.getDevice().createCommandEncoder().writeToBuffer(this.identityProjection.slice(), identity);
        }
    }

    void uploadStandard(MunSkyRenderer.Frame frame) {
        this.entries.clear();
        // 首次访问和资源重载后的纹理可能需要上传，此时不能有正在执行的渲染通道。
        var textures = Minecraft.getInstance().getTextureManager();
        this.earth = textures.getTexture(MunSkyRenderer.EARTH_TEXTURE);
        this.blocks = textures.getTexture(Sheets.BLOCKS_MAPPER.sheet());
        try (var stack = MemoryStack.stackPush()) {
            var data = stack.malloc(UNIFORM_SIZE);
            frame.skyRotation().get(0, data);
            frame.earthRotation().get(64, data);
            data.putFloat(128, (float) frame.earth().x()).putFloat(132, (float) frame.earth().y())
                .putFloat(136, (float) frame.earth().z()).putFloat(140, (float) MunSkyMath.EARTH_HALF_SIZE);
            data.putFloat(144, (float) frame.sun().x()).putFloat(148, (float) frame.sun().y())
                .putFloat(152, (float) frame.sun().z()).putFloat(156, frame.daylight());
            data.putFloat(160, (float) MunSkyMath.EARTH_PERSPECTIVE)
                .putFloat(164, (float) MunSkyMath.EARTH_ATMOSPHERE_THICKNESS).putFloat(168, 0).putFloat(172, 0);
            frame.sunUv().get(176, data);
            RenderSystem.getDevice().createCommandEncoder().writeToBuffer(this.sky.slice(), data);
        }
    }

    void uploadVanilla(List<Layer> layers) {
        this.entries.clear();
        int totalBytes = 0;
        int maxQuadIndices = 0;
        try {
            for (Layer layer : layers) {
                totalBytes = (totalBytes + 255) & ~255;
                ByteBuffer vertexData = layer.mesh.vertexBuffer();
                int byteLength = vertexData.remaining();
                if (byteLength <= 0) {
                    continue;
                }
                boolean indexed = layer.pipeline.getPrimitiveTopology() == PrimitiveTopology.QUADS;
                int count = indexed ? layer.mesh.drawState().indexCount() : layer.mesh.drawState().vertexCount();
                if (indexed) {
                    maxQuadIndices = Math.max(maxQuadIndices, count);
                }
                @Nullable TextureHandle texture = layer.texture == null
                    ? null : Minecraft.getInstance().getTextureManager().getTexture(layer.texture);
                this.entries.add(new Entry(layer.pipeline, texture, totalBytes, byteLength, count, indexed, layer.identity));
                totalBytes += byteLength;
            }
            if (totalBytes <= 0) {
                return;
            }
            if (totalBytes > this.vertexCapacity) {
                this.vertices.close();
                this.vertexCapacity = Math.max(this.vertexCapacity * 2, totalBytes);
                this.vertices = RenderSystem.getDevice().createBuffer(() -> "Mun sky vertices",
                    GpuBuffer.USAGE_COPY_DST | GpuBuffer.USAGE_VERTEX, this.vertexCapacity);
            }
            ByteBuffer staging = MemoryUtil.memAlloc(totalBytes);
            try {
                for (int i = 0, entryIndex = 0; i < layers.size(); i++) {
                    ByteBuffer src = layers.get(i).mesh.vertexBuffer();
                    if (src.remaining() <= 0) {
                        continue;
                    }
                    Entry entry = this.entries.get(entryIndex++);
                    staging.position((int) entry.byteOffset);
                    staging.put(src.duplicate());
                }
                staging.position(0);
                staging.limit(totalBytes);
                RenderSystem.getDevice().createCommandEncoder().writeToBuffer(this.vertices.slice(0, totalBytes), staging);
            } finally {
                MemoryUtil.memFree(staging);
            }
            if (maxQuadIndices > 0) {
                RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS).getBuffer(maxQuadIndices);
            }
        } finally {
            for (Layer layer : layers) {
                layer.mesh.close();
            }
        }
    }

    boolean hasVanilla() {
        return !this.entries.isEmpty();
    }

    boolean drawStandard(RenderPass renderPass, Matrix4fc view) {
        var compiled = RenderSystem.getCompiledPipelineNullable(MunSkyPipelines.STANDARD, renderPass.activeSubpass());
        if (compiled == null || this.earth == null || this.blocks == null) {
            return false;
        }
        renderPass.setPipeline(compiled);
        RenderSystem.bindDefaultUniforms(renderPass);
        var transforms = RenderSystem.getDynamicUniforms().writeTransform(new Matrix4f(view));
        renderPass.setUniform("DynamicTransforms", transforms);
        renderPass.setUniform("MunSky", this.sky);
        renderPass.setUniform("Sampler0", this.earth.textureView(), this.earth.sampler());
        renderPass.setUniform("Sampler1", this.blocks.textureView(), this.blocks.sampler());
        renderPass.draw(3, 1, 0, 0);
        return true;
    }

    void drawVanilla(RenderPass renderPass, Matrix4fc view) {
        if (this.entries.isEmpty()) {
            return;
        }
        var sequential = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
        for (Entry entry : this.entries) {
            if (entry.count <= 0) {
                continue;
            }
            var compiled = RenderSystem.getCompiledPipeline(entry.pipeline, renderPass.activeSubpass());
            renderPass.setPipeline(compiled);
            RenderSystem.bindDefaultUniforms(renderPass);
            if (entry.identity) {
                renderPass.setUniform("Projection", this.identityProjection);
            }
            var transforms = RenderSystem.getDynamicUniforms().writeTransform(
                entry.identity ? new Matrix4f() : new Matrix4f(view),
                new Vector4f(1),
                new Vector3f(),
                new Matrix4f()
            );
            renderPass.setUniform("DynamicTransforms", transforms);
            if (entry.texture != null) {
                renderPass.setUniform("Sampler0", entry.texture.textureView(), entry.texture.sampler());
            }
            renderPass.setVertexBuffer(0, this.vertices.slice(entry.byteOffset, entry.byteLength));
            if (entry.indexed) {
                renderPass.setIndexBuffer(sequential.getBuffer(), sequential.type());
                renderPass.drawIndexed(entry.count, 1, 0, 0, 0);
            } else {
                renderPass.draw(entry.count, 1, 0, 0);
            }
        }
    }

    @Override
    public void close() {
        this.entries.clear();
        this.sky.close();
        this.identityProjection.close();
        this.vertices.close();
    }

    record Layer(RenderPipeline pipeline, @Nullable Identifier texture, MeshData mesh, boolean identity) {
    }

    private record Entry(
        RenderPipeline pipeline,
        @Nullable TextureHandle texture,
        long byteOffset,
        int byteLength,
        int count,
        boolean indexed,
        boolean identity
    ) {
    }
}
