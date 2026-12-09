package dev.dubhe.anvilcraft.client.renderer.mun;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.BlendFactor;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.UniformType;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import dev.dubhe.anvilcraft.AnvilCraft;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPassLayouts;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.jspecify.annotations.Nullable;
import org.lwjgl.system.MemoryStack;

import java.nio.ByteBuffer;
import java.util.Objects;
import java.util.Optional;

@EventBusSubscriber(modid = AnvilCraft.MOD_ID, value = Dist.CLIENT)
final class MunPostProcessing implements AutoCloseable {
    private static final RenderPipeline FILTER = RenderPipeline.builder()
        .withLocation(AnvilCraft.of("pipeline/mun_post_filter"))
        .withVertexShader("core/screentriangle")
        .withFragmentShader(AnvilCraft.of("core/mun/mun_post"))
        .withBindGroupLayout(BindGroupLayout.builder()
            .withUniform("Sampler0", UniformType.COMBINED_IMAGE_SAMPLER)
            .withUniform("Sampler1", UniformType.COMBINED_IMAGE_SAMPLER)
            .withUniform("MunPost", UniformType.UNIFORM_BUFFER)
            .build())
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .withColorTargetState(ColorTargetState.DEFAULT)
        .withDepthStencilState(Optional.empty())
        .withCull(false)
        .build();
    private static final RenderPipeline COMBINE = FILTER.toBuilder()
        .withLocation(AnvilCraft.of("pipeline/mun_post_combine"))
        .withColorTargetState(new ColorTargetState(new BlendFunction(
            BlendFactor.ONE, BlendFactor.SRC_ALPHA, BlendFactor.ZERO, BlendFactor.ONE
        )))
        .build();
    private @Nullable TextureTarget first;
    private @Nullable TextureTarget second;
    private @Nullable GpuBuffer uniforms;

    @SubscribeEvent
    public static void register(RegisterRenderPipelinesEvent event) {
        event.registerStaticPipeline(FILTER, RenderPassLayouts.COLOR_ONLY);
        event.registerStaticPipeline(COMBINE, RenderPassLayouts.COLOR_ONLY);
    }

    void validate() {
        var subpass = RenderPassLayouts.COLOR_ONLY.subpass(0);
        if (RenderSystem.getCompiledPipelineNullable(FILTER, subpass) == null
            || RenderSystem.getCompiledPipelineNullable(COMBINE, subpass) == null) {
            throw new IllegalStateException("Mun post-processing shader did not compile");
        }
    }

    void render(Matrix4fc projection, MunLightingProfile profile, boolean ambientOcclusion) {
        var main = Minecraft.getInstance().gameRenderer.mainRenderTarget();
        int width = Math.max(1, main.width / profile.effectDownsample());
        int height = Math.max(1, main.height / profile.effectDownsample());
        if (this.first == null || this.second == null || this.first.width != width || this.first.height != height) {
            this.close();
            this.first = new TextureTarget("Mun effects first", width, height, GpuFormat.RGBA8_UNORM, null);
            this.second = new TextureTarget("Mun effects second", width, height, GpuFormat.RGBA8_UNORM, null);
            this.uniforms = RenderSystem.getDevice().createBuffer(
                () -> "Mun post uniforms",
                GpuBuffer.USAGE_COPY_DST | GpuBuffer.USAGE_UNIFORM,
                128
            );
        }
        var color = Objects.requireNonNull(main.getColorTextureView());
        var depth = Objects.requireNonNull(main.getDepthTextureView());
        var first = Objects.requireNonNull(this.first.getColorTextureView());
        var second = Objects.requireNonNull(this.second.getColorTextureView());
        try (var stack = MemoryStack.stackPush()) {
            var data = stack.malloc(128);
            new Matrix4f(projection).invert().get(0, data);
            data.putFloat(64, projection.m00()).putFloat(68, projection.m11())
                .putFloat(72, 1.0F / main.width).putFloat(76, 1.0F / main.height);
            data.putFloat(80, 1.0F / width).putFloat(84, 1.0F / height).putFloat(88, 0).putFloat(92, 0);
            data.putFloat(96, 0).putFloat(100, ambientOcclusion ? profile.aoSamples() : 0)
                .putFloat(104, profile.aoRadius()).putFloat(108, profile.aoStrength());
            data.putFloat(112, profile.glareStrength()).putFloat(116, 1)
                .putFloat(120, RenderSystem.getDevice().getDeviceInfo().isZZeroToOne() ? 1 : 0).putFloat(124, 0);
            this.draw(data, color, depth, first, FILTER);
            data.putFloat(96, 1).putFloat(88, 1);
            this.draw(data, first, depth, second, FILTER);
            data.putFloat(88, 0).putFloat(92, 1);
            this.draw(data, second, depth, first, FILTER);
            data.putFloat(96, 2);
            this.draw(data, first, depth, color, COMBINE);
        }
    }

    private void draw(
        ByteBuffer data,
        GpuTextureView color,
        GpuTextureView depth,
        GpuTextureView output,
        RenderPipeline pipeline
    ) {
        var encoder = RenderSystem.getDevice().createCommandEncoder();
        var uniforms = Objects.requireNonNull(this.uniforms);
        encoder.writeToBuffer(uniforms.slice(), data);
        var sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
        var depthSampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
        try (var pass = encoder.createRenderPass(
            () -> "Mun surface effects",
            RenderPassLayouts.COLOR_ONLY,
            output,
            Optional.empty()
        )) {
            pass.setPipeline(RenderSystem.getCompiledPipeline(pipeline, pass.activeSubpass()));
            pass.setUniform("MunPost", uniforms);
            pass.setUniform("Sampler0", color, sampler);
            pass.setUniform("Sampler1", depth, depthSampler);
            pass.draw(3, 1, 0, 0);
        }
    }

    @Override
    public void close() {
        if (this.first != null) {
            this.first.destroyBuffers();
        }
        if (this.second != null) {
            this.second.destroyBuffers();
        }
        if (this.uniforms != null) {
            this.uniforms.close();
        }
        this.first = null;
        this.second = null;
        this.uniforms = null;
    }
}
