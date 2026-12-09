package dev.dubhe.anvilcraft.client.renderer.mun;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.commands.RenderPassDescriptor;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPassLayout;
import com.mojang.renderpearl.api.pipeline.UniformType;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.worldgen.MunSkyMath;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPassLayouts;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;
import org.lwjgl.system.MemoryStack;

/** Native RenderPearl pipeline and uniform owner for Mun shadow maps. */
@EventBusSubscriber(modid = AnvilCraft.MOD_ID, value = Dist.CLIENT)
final class MunShadowProgram implements AutoCloseable {
    static final RenderPassLayout TRANSLUCENT_LAYOUT = RenderPassLayout.simple(
        "Mun Translucent Shadow",
        GpuFormat.RG32_UINT,
        GpuFormat.D32_FLOAT
    );
    private static final int GLOBAL_UBO_SIZE = 160;
    private static final int CHUNK_PUSH_SIZE = 32;
    private static final BindGroupLayout GLOBAL_LAYOUT = BindGroupLayout.builder()
        .withUniform("MunShadowGlobal", UniformType.UNIFORM_BUFFER)
        .build();
    private static final RenderPipeline OPAQUE = RenderPipeline.builder()
        .withLocation(AnvilCraft.of("pipeline/mun_shadow"))
        .withVertexShader(AnvilCraft.of("core/mun/mun_shadow"))
        .withFragmentShader(AnvilCraft.of("core/mun/mun_shadow"))
        .withBindGroupLayout(GLOBAL_LAYOUT)
        .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
        .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, true))
        .withPushConstantSize(CHUNK_PUSH_SIZE)
        .withCull(false)
        .build();
    private static final RenderPipeline TRANSLUCENT_OPAQUE = OPAQUE.toBuilder()
        .withLocation(AnvilCraft.of("pipeline/mun_shadow_opaque"))
        .withShaderDefine("MUN_SHADOW_OPAQUE_ONLY")
        .build();
    private static final RenderPipeline TRANSLUCENT = RenderPipeline.builder()
        .withLocation(AnvilCraft.of("pipeline/mun_translucent_shadow"))
        .withVertexShader(AnvilCraft.of("core/mun/mun_shadow"))
        .withFragmentShader(AnvilCraft.of("core/mun/mun_translucent_shadow"))
        .withBindGroupLayout(GLOBAL_LAYOUT)
        .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
        .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .withColorTargetState(ColorTargetState.DEFAULT)
        .withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, true))
        .withPushConstantSize(CHUNK_PUSH_SIZE)
        .withCull(false)
        .build();
    private static final RenderPipeline TRANSLUCENT_CLEAR = RenderPipeline.builder()
        .withLocation(AnvilCraft.of("pipeline/mun_translucent_shadow_clear"))
        .withVertexShader("core/screentriangle")
        .withFragmentShader(AnvilCraft.of("core/mun/mun_translucent_shadow_clear"))
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .withColorTargetState(ColorTargetState.DEFAULT)
        .withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS, false))
        .withCull(false)
        .build();

    private @Nullable GpuBuffer globalUniforms;

    @SubscribeEvent
    public static void register(RegisterRenderPipelinesEvent event) {
        event.registerStaticPipeline(OPAQUE, RenderPassLayouts.DEPTH_ONLY);
        event.registerStaticPipeline(TRANSLUCENT_OPAQUE, RenderPassLayouts.DEPTH_ONLY);
        event.registerStaticPipeline(TRANSLUCENT, TRANSLUCENT_LAYOUT);
        event.registerStaticPipeline(TRANSLUCENT_CLEAR, TRANSLUCENT_LAYOUT);
    }

    void validate() {
        var depthSubpass = RenderPassLayouts.DEPTH_ONLY.subpass(0);
        var translucentSubpass = TRANSLUCENT_LAYOUT.subpass(0);
        if (RenderSystem.getCompiledPipelineNullable(OPAQUE, depthSubpass) == null
            || RenderSystem.getCompiledPipelineNullable(TRANSLUCENT_OPAQUE, depthSubpass) == null
            || RenderSystem.getCompiledPipelineNullable(TRANSLUCENT, translucentSubpass) == null
            || RenderSystem.getCompiledPipelineNullable(TRANSLUCENT_CLEAR, translucentSubpass) == null) {
            throw new IllegalStateException("Mun shadow caster shader did not compile");
        }
    }

    GpuBuffer globalUniforms() {
        if (this.globalUniforms == null) {
            this.globalUniforms = RenderSystem.getDevice().createBuffer(
                () -> "Mun shadow global uniforms",
                GpuBuffer.USAGE_COPY_DST | GpuBuffer.USAGE_UNIFORM,
                GLOBAL_UBO_SIZE
            );
        }
        return this.globalUniforms;
    }

    void uploadGlobal(CommandEncoder encoder, MunSolarLighting solar, float span, int resolution) {
        GpuBuffer buffer = this.globalUniforms();
        try (MemoryStack stack = MemoryStack.stackPush()) {
            var solarData = stack.malloc(384);
            solar.write(solarData, Vec3.ZERO, 0);
            var ubo = stack.malloc(GLOBAL_UBO_SIZE);
            ubo.putFloat(0, solarData.getFloat(0))
                .putFloat(4, solarData.getFloat(4))
                .putFloat(8, solarData.getFloat(8))
                .putFloat(12, 0.0F);
            ubo.putFloat(16, 2.0F / span)
                .putFloat(20, -2.0F / MunShadowProjection.DEPTH)
                .putFloat(24, resolution / span)
                .putFloat(28, 0.0F);
            for (int index = 0; index < 8; index++) {
                int target = 32 + index * 16;
                int source = 48 + index * 16;
                ubo.putFloat(target, solarData.getFloat(source))
                    .putFloat(target + 4, solarData.getFloat(source + 4))
                    .putFloat(target + 8, 0.0F)
                    .putFloat(target + 12, 0.0F);
            }
            encoder.writeToBuffer(buffer.slice(), ubo);
        }
    }

    void pushChunk(RenderPass pass, Vec3 origin, Vector3fc offset) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            var chunk = stack.malloc(CHUNK_PUSH_SIZE);
            chunk.putFloat(0, (float) (origin.x / MunSkyMath.NEAR_SIDE_HALF_SIZE))
                .putFloat(4, (float) (origin.y - MunSolarLighting.REFERENCE_HEIGHT))
                .putFloat(8, (float) (origin.z / MunSkyMath.NEAR_SIDE_HALF_SIZE))
                .putFloat(12, 0.0F);
            chunk.putFloat(16, offset.x())
                .putFloat(20, offset.y())
                .putFloat(24, offset.z())
                .putFloat(28, 0.0F);
            pass.pushConstants(chunk);
        }
    }

    void clearTranslucent(
        CommandEncoder encoder,
        GpuTextureView colorView,
        GpuTextureView depthView,
        int x,
        int y,
        int width,
        int height
    ) {
        RenderPassDescriptor.Builder builder = RenderPassDescriptor.builder(() -> "Mun translucent shadow clear", TRANSLUCENT_LAYOUT);
        builder.withAttachment(colorView);
        builder.withAttachment(depthView, 1.0F);
        RenderPassDescriptor descriptor = builder.build(new RenderPass.RenderArea(x, y, width, height));
        try (RenderPass pass = encoder.createRenderPass(descriptor)) {
            pass.setViewport(x, y, width, height);
            pass.setPipeline(this.translucentClearPipeline(pass));
            pass.draw(3, 1, 0, 0);
        }
    }

    CompiledRenderPipeline opaquePipeline(RenderPass pass) {
        return RenderSystem.getCompiledPipeline(OPAQUE, pass.activeSubpass());
    }

    CompiledRenderPipeline translucentOpaquePipeline(RenderPass pass) {
        return RenderSystem.getCompiledPipeline(TRANSLUCENT_OPAQUE, pass.activeSubpass());
    }

    CompiledRenderPipeline translucentPipeline(RenderPass pass) {
        return RenderSystem.getCompiledPipeline(TRANSLUCENT, pass.activeSubpass());
    }

    CompiledRenderPipeline translucentClearPipeline(RenderPass pass) {
        return RenderSystem.getCompiledPipeline(TRANSLUCENT_CLEAR, pass.activeSubpass());
    }

    @Override
    public void close() {
        if (this.globalUniforms != null) {
            this.globalUniforms.close();
        }
        this.globalUniforms = null;
    }
}
