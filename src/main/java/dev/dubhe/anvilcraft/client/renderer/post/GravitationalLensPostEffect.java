package dev.dubhe.anvilcraft.client.renderer.post;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.textures.AddressMode;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import dev.anvilcraft.lib.v2.rendering.bloom.TransformsUbo;
import dev.anvilcraft.lib.v2.rendering.foundation.buffers.layout.BufferLayout;
import dev.dubhe.anvilcraft.client.init.ModRenderPipelines;
import dev.dubhe.anvilcraft.client.support.GravitationalLensSupport;
import dev.dubhe.anvilcraft.client.support.GravitationalLensSupport.HoleProjection;
import lombok.Getter;
import net.minecraft.client.renderer.RenderPassLayouts;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import org.joml.Matrix4f;
import org.lwjgl.system.MemoryStack;

import java.nio.ByteBuffer;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;

public class GravitationalLensPostEffect {
    public static final int UNIFORM_TRANSFORM_SIZE = TransformsUbo.DEFINITION.size(BufferLayout.STD140);
    private static final int MAX_HOLES = 256;
    private static final int SAMPLER_INFO_SIZE = SamplerInfoUbo.DEFINITION.size(BufferLayout.STD140);
    private static final int BLACK_HOLES_LENS_PARAMS_OFFSET = 0;
    private static final int BLACK_HOLES_ARRAY_OFFSET = 16;
    private static final int BLACK_HOLE_STRIDE = 16;
    private static final int BLACK_HOLES_SIZE =
        GravitationalLensPostEffect.BLACK_HOLES_ARRAY_OFFSET
        + GravitationalLensPostEffect.MAX_HOLES * GravitationalLensPostEffect.BLACK_HOLE_STRIDE;

    @Getter
    private final RenderTarget lensOutputTarget = new TextureTarget("Gravitational Lens Result", 854, 480, GpuFormat.RGBA8_UNORM, null);
    private final GpuDevice device = RenderSystem.getDevice();
    private final GpuBuffer transformUBO = this.device.createBuffer(
        () -> "GravitationalLensPostEffect TransformUBO",
        GpuBuffer.USAGE_COPY_DST | GpuBuffer.USAGE_UNIFORM,
        GravitationalLensPostEffect.UNIFORM_TRANSFORM_SIZE
    );
    @Getter
    private final GpuBuffer samplerInfoUBO = this.device.createBuffer(
        () -> "GravitationalLensPostEffect SamplerInfoUBO",
        GpuBuffer.USAGE_COPY_DST | GpuBuffer.USAGE_UNIFORM,
        GravitationalLensPostEffect.SAMPLER_INFO_SIZE
    );
    @Getter
    private final GpuBuffer blackHolesUBO = this.device.createBuffer(
        () -> "GravitationalLensPostEffect BlackHolesUBO",
        GpuBuffer.USAGE_COPY_DST | GpuBuffer.USAGE_UNIFORM,
        GravitationalLensPostEffect.BLACK_HOLES_SIZE
    );
    private final GpuBuffer vertexBuffer = this.device.createBuffer(
        () -> "GravitationalLensPostEffect VertexBuffer",
        GpuBuffer.USAGE_COPY_DST | GpuBuffer.USAGE_VERTEX,
        1024
    );
    @Getter
    private final GpuSampler sampler = this.device.createSampler(
        AddressMode.CLAMP_TO_EDGE,
        AddressMode.CLAMP_TO_EDGE,
        FilterMode.LINEAR,
        FilterMode.LINEAR,
        1,
        OptionalDouble.empty()
    );
    private final TransformsUbo transform = new TransformsUbo(new Matrix4f());
    private final SamplerInfoUbo samplerInfo = new SamplerInfoUbo();
    private int indexCount = 0;
    private int width = 0;
    private int height = 0;

    public void resize(int width, int height) {
        this.width = width;
        this.height = height;
        this.lensOutputTarget.resize(width, height);
        CommandEncoder commandEncoder = this.device.createCommandEncoder();
        this.transform.getProjMat().setOrtho(0, width, 0, height, -10000, 10000, this.device.getDeviceInfo().isZZeroToOne());
        this.transform.upload(commandEncoder, this.transformUBO.slice());
        this.rebuildQuad(commandEncoder, width, height);
    }

    public void uploadSamplerInfo(
        CommandEncoder commandEncoder,
        int outWidth,
        int outHeight,
        int inWidth,
        int inHeight
    ) {
        this.samplerInfo.getOutSize().set(outWidth, outHeight);
        this.samplerInfo.getInSize().set(inWidth, inHeight);
        this.samplerInfo.upload(commandEncoder, this.samplerInfoUBO.slice());
    }

    public void uploadBlackHoles(
        CommandEncoder commandEncoder,
        List<HoleProjection> holes,
        int count,
        float lensStrength,
        float eventHorizonRadius,
        float perspectiveScale
    ) {
        int clampedCount = Math.min(Math.min(count, holes.size()), GravitationalLensPostEffect.MAX_HOLES);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            ByteBuffer buffer = stack.calloc(GravitationalLensPostEffect.BLACK_HOLES_SIZE);

            buffer.putFloat(GravitationalLensPostEffect.BLACK_HOLES_LENS_PARAMS_OFFSET, clampedCount);
            buffer.putFloat(GravitationalLensPostEffect.BLACK_HOLES_LENS_PARAMS_OFFSET + 4, lensStrength);
            buffer.putFloat(GravitationalLensPostEffect.BLACK_HOLES_LENS_PARAMS_OFFSET + 8, eventHorizonRadius);
            buffer.putFloat(GravitationalLensPostEffect.BLACK_HOLES_LENS_PARAMS_OFFSET + 12, perspectiveScale);

            for (int i = 0; i < clampedCount; i++) {
                HoleProjection hole = holes.get(i);
                int offset = GravitationalLensPostEffect.BLACK_HOLES_ARRAY_OFFSET + i * GravitationalLensPostEffect.BLACK_HOLE_STRIDE;
                buffer.putFloat(offset, hole.centerU);
                buffer.putFloat(offset + 4, hole.centerV);
                buffer.putFloat(offset + 8, hole.cameraDistance);
                buffer.putFloat(offset + 12, hole.lensDirection);
            }

            commandEncoder.writeToBuffer(this.blackHolesUBO.slice(), buffer);
        }
    }

    @SuppressWarnings("DataFlowIssue")
    public void process(
        GpuTextureView input,
        RenderTarget output,
        int width,
        int height,
        LevelRenderState levelRenderState
    ) {
        if (width <= 0 || height <= 0) {
            return;
        }
        if (this.width != width || this.height != height || this.indexCount == 0) {
            this.resize(width, height);
        }
        CommandEncoder commandEncoder = this.device.createCommandEncoder();
        if (!GravitationalLensSupport.uploadBlackHoles(this, commandEncoder, levelRenderState)) {
            return;
        }
        this.uploadSamplerInfo(commandEncoder, width, height, width, height);

        RenderSystem.AutoStorageIndexBuffer buffer = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
        GpuBuffer indexBuffer = buffer.getBuffer(this.indexCount);
        try (RenderPass pass = commandEncoder.createRenderPass(
            () -> "Gravitational Lens Post Pass",
            RenderPassLayouts.COLOR_ONLY,
            this.lensOutputTarget.getColorTextureView(),
            Optional.of(new org.joml.Vector4f())
        )) {
            pass.setPipeline(RenderSystem.getCompiledPipeline(ModRenderPipelines.GRAVITATIONAL_LENS, pass.activeSubpass()));
            pass.setUniform("Transforms", this.transformUBO);
            pass.setUniform("SamplerInfo", this.samplerInfoUBO);
            pass.setUniform("BlackHoles", this.blackHolesUBO);
            pass.setUniform("DiffuseSampler", input, this.sampler);
            pass.setVertexBuffer(0, this.vertexBuffer.slice());
            pass.setIndexBuffer(indexBuffer, buffer.type());
            pass.drawIndexed(this.indexCount, 1, 0, 0, 0);
        }
        commandEncoder.copyTextureToTexture(
            this.lensOutputTarget.getColorTexture(),
            output.getColorTexture(),
            0,
            0,
            0,
            0,
            0,
            this.width,
            this.height
        );
    }

    private void rebuildQuad(CommandEncoder commandEncoder, int width, int height) {
        try (ByteBufferBuilder memory = new ByteBufferBuilder(256)) {
            BufferBuilder builder = new BufferBuilder(memory, PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_TEX);
            builder.addVertex(0, 0, 100).setUv(0, 0);
            builder.addVertex(0, height, 100).setUv(0, 1);
            builder.addVertex(width, height, 100).setUv(1, 1);
            builder.addVertex(width, 0, 100).setUv(1, 0);
            try (MeshData data = builder.buildOrThrow()) {
                commandEncoder.writeToBuffer(this.vertexBuffer.slice(), data.vertexBuffer());
                this.indexCount = data.drawState().indexCount();
            }
        }
    }

}
