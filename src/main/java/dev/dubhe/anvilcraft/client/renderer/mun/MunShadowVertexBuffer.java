package dev.dubhe.anvilcraft.client.renderer.mun;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.RenderPass;
import org.jspecify.annotations.Nullable;

import java.nio.ByteBuffer;

/** Shared native GPU vertex buffer for static casters and reusable dynamic geometry. */
final class MunShadowVertexBuffer implements AutoCloseable {
    private final boolean dynamic;
    private @Nullable GpuBuffer buffer;
    private int byteLength;
    private int count;
    private boolean closed;

    MunShadowVertexBuffer(boolean dynamic) {
        this.dynamic = dynamic;
    }

    void upload(MeshData mesh) {
        try (mesh) {
            if (this.closed) {
                throw new IllegalStateException("Shadow buffer is closed");
            }
            ByteBuffer vertexData = mesh.vertexBuffer();
            int bytes = vertexData.remaining();
            this.count = mesh.drawState().vertexCount();
            if (bytes <= 0 || this.count <= 0) {
                this.byteLength = 0;
                this.count = 0;
                return;
            }
            if (this.buffer == null || this.buffer.size() < bytes) {
                if (this.buffer != null) {
                    this.buffer.close();
                }
                long capacity = this.dynamic ? Math.max(bytes, 4096L) : bytes;
                this.buffer = RenderSystem.getDevice().createBuffer(
                    () -> this.dynamic ? "Mun dynamic shadow vertices" : "Mun static shadow vertices",
                    GpuBuffer.USAGE_VERTEX | GpuBuffer.USAGE_COPY_DST,
                    capacity
                );
            }
            this.byteLength = bytes;
            RenderSystem.getDevice().createCommandEncoder().writeToBuffer(this.buffer.slice(0, bytes), vertexData);
        }
    }

    void draw(RenderPass pass) {
        if (this.closed) {
            throw new IllegalStateException("Shadow buffer is closed");
        }
        if (this.buffer == null || this.byteLength <= 0 || this.count <= 0) {
            return;
        }
        pass.setVertexBuffer(0, this.buffer.slice(0, this.byteLength));
        pass.draw(this.count, 1, 0, 0);
    }

    @Override
    public void close() {
        if (this.closed) {
            return;
        }
        this.closed = true;
        if (this.buffer != null) {
            this.buffer.close();
        }
        this.buffer = null;
        this.byteLength = 0;
        this.count = 0;
    }
}
