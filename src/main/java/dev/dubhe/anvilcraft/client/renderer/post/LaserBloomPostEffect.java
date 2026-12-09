package dev.dubhe.anvilcraft.client.renderer.post;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.UniformType;
import com.mojang.renderpearl.api.textures.FilterMode;
import dev.dubhe.anvilcraft.AnvilCraft;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPassLayouts;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.event.GameShuttingDownEvent;
import org.joml.Vector4f;
import org.jspecify.annotations.Nullable;
import org.lwjgl.system.MemoryStack;

import java.util.Objects;
import java.util.Optional;

@EventBusSubscriber(modid = AnvilCraft.MOD_ID, value = Dist.CLIENT)
public final class LaserBloomPostEffect implements AutoCloseable {
    private static final RenderPipeline BLUR = RenderPipeline.builder()
        .withLocation(AnvilCraft.of("pipeline/laser_bloom_blur"))
        .withVertexShader("core/screentriangle")
        .withFragmentShader(AnvilCraft.of("core/laser_bloom_blur"))
        .withBindGroupLayout(BindGroupLayout.builder()
            .withUniform("DiffuseSampler", UniformType.COMBINED_IMAGE_SAMPLER)
            .withUniform("BlurDirection", UniformType.UNIFORM_BUFFER)
            .build())
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .withColorTargetState(ColorTargetState.DEFAULT)
        .withDepthStencilState(Optional.empty())
        .withCull(false)
        .build();
    private static final RenderPipeline APPLY = RenderPipeline.builder()
        .withLocation(AnvilCraft.of("pipeline/laser_bloom_apply"))
        .withVertexShader("core/screentriangle")
        .withFragmentShader(AnvilCraft.of("core/laser_bloom_apply"))
        .withBindGroupLayout(BindGroupLayout.builder()
            .withUniform("DiffuseSampler", UniformType.COMBINED_IMAGE_SAMPLER)
            .withUniform("BloomSampler", UniformType.COMBINED_IMAGE_SAMPLER)
            .build())
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .withColorTargetState(ColorTargetState.DEFAULT)
        .withDepthStencilState(Optional.empty())
        .withCull(false)
        .build();
    private static final LaserBloomPostEffect INSTANCE = new LaserBloomPostEffect();
    private @Nullable TextureTarget input;
    private @Nullable TextureTarget first;
    private @Nullable TextureTarget second;
    private @Nullable GpuBuffer horizontal;
    private @Nullable GpuBuffer vertical;
    private int targetOverrideDepth;
    private boolean dirty;

    private LaserBloomPostEffect() {
    }

    @SubscribeEvent
    public static void register(RegisterRenderPipelinesEvent event) {
        event.registerStaticPipeline(BLUR, RenderPassLayouts.COLOR_ONLY);
        event.registerStaticPipeline(APPLY, RenderPassLayouts.COLOR_ONLY);
    }

    @SubscribeEvent
    public static void beginFrame(RenderFrameEvent.Pre event) {
        INSTANCE.dirty = false;
        INSTANCE.targetOverrideDepth = 0;
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void afterLevel(RenderLevelStageEvent.AfterLevel event) {
        INSTANCE.process();
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        INSTANCE.close();
    }

    @SubscribeEvent
    public static void shutdown(GameShuttingDownEvent event) {
        INSTANCE.close();
    }

    public static RenderTarget lineTarget() {
        INSTANCE.prepare();
        return Objects.requireNonNull(INSTANCE.input);
    }

    public static void beginTargetOverride() {
        INSTANCE.targetOverrideDepth++;
    }

    public static void endTargetOverride() {
        INSTANCE.targetOverrideDepth = Math.max(0, INSTANCE.targetOverrideDepth - 1);
    }

    public static boolean isTargetOverrideActive() {
        return INSTANCE.targetOverrideDepth > 0;
    }

    private void prepare() {
        final var main = Minecraft.getInstance().gameRenderer.mainRenderTarget();
        if (this.input == null || this.input.width != main.width || this.input.height != main.height) {
            this.releaseBuffers();
            this.input = new TextureTarget("Laser bloom input", main.width, main.height, GpuFormat.RGBA8_UNORM, GpuFormat.D32_FLOAT);
            this.first = new TextureTarget("Laser bloom first", main.width, main.height, GpuFormat.RGBA8_UNORM, null);
            this.second = new TextureTarget("Laser bloom second", main.width, main.height, GpuFormat.RGBA8_UNORM, null);
            this.horizontal = LaserBloomPostEffect.direction(1, 0);
            this.vertical = LaserBloomPostEffect.direction(0, 1);
        }
        if (!this.dirty) {
            RenderSystem.getDevice().createCommandEncoder().clearColorTexture(
                Objects.requireNonNull(this.input.getColorTexture()),
                new Vector4f()
            );
            this.input.copyDepthFrom(main);
            this.dirty = true;
        }
    }

    private static GpuBuffer direction(float x, float y) {
        try (var stack = MemoryStack.stackPush()) {
            var data = stack.calloc(16).putFloat(0, x).putFloat(4, y);
            return RenderSystem.getDevice().createBuffer(() -> "Laser blur direction", GpuBuffer.USAGE_UNIFORM, data);
        }
    }

    private void process() {
        if (!this.dirty) {
            return;
        }
        var input = Objects.requireNonNull(this.input);
        var first = Objects.requireNonNull(this.first);
        var second = Objects.requireNonNull(this.second);
        final var main = Minecraft.getInstance().gameRenderer.mainRenderTarget();
        LaserBloomPostEffect.draw(BLUR, input, null, first, this.horizontal);
        LaserBloomPostEffect.draw(BLUR, first, null, second, this.vertical);
        LaserBloomPostEffect.draw(BLUR, second, null, first, this.horizontal);
        LaserBloomPostEffect.draw(BLUR, first, null, second, this.vertical);
        LaserBloomPostEffect.draw(APPLY, main, second, first, null);
        RenderSystem.getDevice().createCommandEncoder().copyTextureToTexture(
            Objects.requireNonNull(first.getColorTexture()),
            Objects.requireNonNull(main.getColorTexture()),
            0, 0, 0, 0, 0, main.width, main.height
        );
        this.dirty = false;
    }

    private static void draw(
        RenderPipeline pipeline,
        RenderTarget source,
        @Nullable TextureTarget bloom,
        TextureTarget output,
        @Nullable GpuBuffer direction
    ) {
        var encoder = RenderSystem.getDevice().createCommandEncoder();
        var sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
        try (var pass = encoder.createRenderPass(
            () -> "AnvilCraft laser bloom",
            RenderPassLayouts.COLOR_ONLY,
            Objects.requireNonNull(output.getColorTextureView()),
            Optional.empty()
        )) {
            pass.setPipeline(RenderSystem.getCompiledPipeline(pipeline, pass.activeSubpass()));
            pass.setUniform("DiffuseSampler", Objects.requireNonNull(source.getColorTextureView()), sampler);
            if (bloom != null) {
                pass.setUniform("BloomSampler", Objects.requireNonNull(bloom.getColorTextureView()), sampler);
            }
            if (direction != null) {
                pass.setUniform("BlurDirection", direction);
            }
            pass.draw(3, 1, 0, 0);
        }
    }

    private void releaseBuffers() {
        if (this.input != null) {
            this.input.destroyBuffers();
        }
        if (this.first != null) {
            this.first.destroyBuffers();
        }
        if (this.second != null) {
            this.second.destroyBuffers();
        }
        if (this.horizontal != null) {
            this.horizontal.close();
        }
        if (this.vertical != null) {
            this.vertical.close();
        }
        this.input = null;
        this.first = null;
        this.second = null;
        this.horizontal = null;
        this.vertical = null;
        this.dirty = false;
    }

    @Override
    public void close() {
        this.releaseBuffers();
        this.targetOverrideDepth = 0;
    }
}
