package dev.dubhe.anvilcraft.client.renderer.mun;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;
import org.lwjgl.system.MemoryStack;

/** Uploads Mun shadow atlas descriptors and binds them through native RenderPass uniforms. */
final class MunShadowReceiver implements AutoCloseable {
    private static final int UNIFORM_SIZE = 464;
    private static final Matrix4f IDENTITY = new Matrix4f();

    final MunShadowMap map = new MunShadowMap();
    private final MunSolarLighting solar = new MunSolarLighting();
    private final MunShadowClock clock = new MunShadowClock();
    private @Nullable GpuBuffer uniforms;
    private @Nullable GpuTextureView depthView;
    private @Nullable GpuTextureView translucentView;
    private Vec3 origin = Vec3.ZERO;
    private Vec3 anchor = Vec3.ZERO;
    private boolean active;
    private boolean translucent;

    void begin(
        ClientLevel level,
        long time,
        double partialTime,
        float partialTick,
        Vec3 anchor,
        Vec3 origin,
        MunSolarLighting currentSolar,
        MunLightingProfile profile
    ) {
        this.end();
        this.origin = origin;
        this.anchor = anchor;
        this.translucent = profile.translucentShadows();
        this.clock.update(time, partialTime, currentSolar.direction(anchor.x, anchor.z).y());
        this.solar.update(this.clock.dayTime(), this.clock.partialTick(), origin);
        this.map.prepare(level, anchor, origin, this.solar, partialTick, profile);
        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        if (this.uniforms == null) {
            this.uniforms = RenderSystem.getDevice().createBuffer(
                () -> "Mun shadows uniforms",
                GpuBuffer.USAGE_COPY_DST | GpuBuffer.USAGE_UNIFORM,
                UNIFORM_SIZE
            );
        }
        this.depthView = this.map.depthAtlasView(encoder);
        this.translucentView = this.map.translucentAtlasView(encoder);
        int count = this.map.count();
        try (MemoryStack stack = MemoryStack.stackPush()) {
            var solarData = stack.malloc(384);
            this.solar.write(solarData, this.origin, 0);
            var ubo = stack.malloc(UNIFORM_SIZE);
            for (int index = 0; index < 3; index++) {
                (index < count ? this.map.matrix(index) : IDENTITY).get(index * 64, ubo);
                float span = index < count ? this.map.span(index) : 0.0F;
                int infoOffset = 192 + index * 16;
                ubo.putFloat(infoOffset, span * 0.5F)
                    .putFloat(infoOffset + 4, span / MunShadowProjection.DEPTH)
                    .putFloat(infoOffset + 8, 0.0F)
                    .putFloat(infoOffset + 12, 0.0F);
                MunShadowTarget.Rect rect = index < count ? this.map.rect(index) : MunShadowTarget.Rect.EMPTY;
                int rectOffset = 240 + index * 16;
                ubo.putInt(rectOffset, rect.x())
                    .putInt(rectOffset + 4, rect.y())
                    .putInt(rectOffset + 8, rect.size())
                    .putInt(rectOffset + 12, rect.size());
            }
            Vec3 relativeAnchor = this.anchor.subtract(this.origin);
            ubo.putFloat(288, (float) relativeAnchor.x)
                .putFloat(292, (float) relativeAnchor.y)
                .putFloat(296, (float) relativeAnchor.z)
                .putFloat(300, (float) count);
            ubo.putFloat(304, solarData.getFloat(0))
                .putFloat(308, solarData.getFloat(4))
                .putFloat(312, solarData.getFloat(8))
                .putFloat(316, this.translucent ? 1.0F : 0.0F);
            ubo.putFloat(320, solarData.getFloat(16))
                .putFloat(324, solarData.getFloat(20))
                .putFloat(328, solarData.getFloat(24))
                .putFloat(332, 0.0F);
            for (int index = 0; index < 8; index++) {
                int target = 336 + index * 16;
                int source = 48 + index * 16;
                ubo.putFloat(target, solarData.getFloat(source))
                    .putFloat(target + 4, solarData.getFloat(source + 4))
                    .putFloat(target + 8, 0.0F)
                    .putFloat(target + 12, 0.0F);
            }
            encoder.writeToBuffer(this.uniforms.slice(), ubo);
        }
        this.active = true;
    }

    void bind(RenderPass pass) {
        if (!this.active || this.uniforms == null || this.depthView == null || this.translucentView == null) {
            return;
        }
        GpuSampler sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
        pass.setUniform("MunShadows", this.uniforms);
        pass.setUniform("ShadowAtlas", this.depthView, sampler);
        pass.setUniform("TranslucentShadowAtlas", this.translucentView, sampler);
    }

    void end() {
        this.active = false;
    }

    @Override
    public void close() {
        this.end();
        this.map.close();
        this.clock.clear();
        if (this.uniforms != null) {
            this.uniforms.close();
        }
        this.uniforms = null;
        this.depthView = null;
        this.translucentView = null;
    }
}
