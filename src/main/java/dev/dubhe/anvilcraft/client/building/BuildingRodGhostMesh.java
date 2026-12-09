package dev.dubhe.anvilcraft.client.building;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import dev.dubhe.anvilcraft.integration.iris.IrisState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPassLayouts;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.util.Optional;
import java.util.OptionalDouble;

final class BuildingRodGhostMesh implements AutoCloseable {
    private final GpuBuffer vertices;
    private final int indexCount;
    private final VertexFormat format;
    private final boolean shaders = IrisState.isShaderEnabled();
    private final int generation = IrisState.shaderGeneration();

    BuildingRodGhostMesh(MeshData mesh, VertexFormat format) {
        try (mesh) {
            this.vertices = RenderSystem.getDevice().createBuffer(() -> "AnvilCraft building projection",
                GpuBuffer.USAGE_VERTEX, mesh.vertexBuffer());
            this.format = format;
            this.indexCount = mesh.drawState().indexCount();
        }
    }

    boolean matchesPipeline() {
        return this.format == BuildingRodRenderTypes.BLOCK_GHOST.format() && this.shaders == IrisState.isShaderEnabled()
            && this.generation == IrisState.shaderGeneration();
    }

    void draw(Matrix4f pose) {
        var type = BuildingRodRenderTypes.BLOCK_GHOST;
        var client = Minecraft.getInstance();
        var target = client.gameRenderer.mainRenderTarget();
        var textures = type.state.prepareTextures(
            client.getTextureManager(),
            RenderSystem.getSamplerCache(),
            client.gameRenderer.overlayTexture().getTextureView(),
            client.gameRenderer.lightmap()
        );
        var transforms = RenderSystem.getDynamicUniforms().writeTransform(pose, new Vector4f(1), new Vector3f(), new Matrix4f());
        var sequential = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
        var indices = sequential.getBuffer(this.indexCount);
        try (var pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(
            () -> "AnvilCraft building projection",
            RenderPassLayouts.COLOR_DEPTH,
            target.getColorTextureView(),
            Optional.empty(),
            target.getDepthTextureView(),
            OptionalDouble.empty()
        )) {
            pass.setPipeline(RenderSystem.getCompiledPipeline(type.nonOitPipeline, pass.activeSubpass()));
            RenderSystem.bindDefaultUniforms(pass);
            pass.setUniform("DynamicTransforms", transforms);
            for (var texture : textures) {
                pass.setUniform(texture.name(), texture.textureView(), texture.sampler());
            }
            pass.setVertexBuffer(0, this.vertices.slice());
            pass.setIndexBuffer(indices, sequential.type());
            pass.drawIndexed(this.indexCount, 1, 0, 0, 0);
        }
    }

    @Override
    public void close() {
        this.vertices.close();
    }
}
