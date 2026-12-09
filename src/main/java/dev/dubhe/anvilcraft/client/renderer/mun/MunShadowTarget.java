package dev.dubhe.anvilcraft.client.renderer.mun;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

/** Native RenderPearl packed cascade depth and integer transmission atlases for Mun shadows. */
final class MunShadowTarget implements AutoCloseable {
    private static final int DEPTH_USAGE = GpuTexture.USAGE_RENDER_ATTACHMENT | GpuTexture.USAGE_TEXTURE_BINDING;
    private static final int DEPTH_COPY_USAGE = DEPTH_USAGE | GpuTexture.USAGE_COPY_SRC | GpuTexture.USAGE_COPY_DST;

    private final int cascades;
    private final int atlasWidth;
    private final int atlasHeight;
    private final Rect[] rects;
    private final GpuTexture staticDepth;
    private final GpuTextureView staticDepthView;
    private @Nullable GpuTexture dynamicDepth;
    private @Nullable GpuTextureView dynamicDepthView;
    private @Nullable GpuTexture translucentDepth;
    private @Nullable GpuTextureView translucentDepthView;
    private @Nullable GpuTexture translucentColor;
    private @Nullable GpuTextureView translucentColorView;
    private @Nullable GpuTexture dummyDepth;
    private @Nullable GpuTextureView dummyDepthView;
    private @Nullable GpuTexture dummyTranslucent;
    private @Nullable GpuTextureView dummyTranslucentView;
    private boolean closed;

    MunShadowTarget(MunLightingProfile profile) {
        RenderSystem.assertOnRenderThread();
        GpuDevice device = RenderSystem.getDevice();
        int maxSize = device.getDeviceInfo().limits().maxTextureSize();
        this.cascades = Math.max(1, Math.min(3, profile.cascades()));
        int res0 = Math.min(profile.resolution(0), Math.max(1, maxSize / 2));
        int res1 = this.cascades > 1 ? Math.min(profile.resolution(1), Math.max(1, maxSize - res0)) : 0;
        int res2 = this.cascades > 2 ? Math.min(profile.resolution(2), Math.max(1, maxSize - res0)) : 0;
        this.atlasWidth = Math.max(1, res0 + res1);
        this.atlasHeight = Math.max(1, Math.max(res0, res1) + res2);
        this.rects = new Rect[]{
            new Rect(0, 0, res0),
            new Rect(res0, 0, res1),
            new Rect(0, Math.max(res0, res1), res2)
        };
        this.staticDepth = device.createTexture(
            () -> "Mun static shadow atlas",
            DEPTH_COPY_USAGE,
            GpuFormat.D32_FLOAT,
            this.atlasWidth,
            this.atlasHeight,
            1,
            1
        );
        this.staticDepthView = device.createTextureView(this.staticDepth);
        device.createCommandEncoder().clearDepthTexture(this.staticDepth, 1.0);
    }

    int atlasWidth() {
        return this.atlasWidth;
    }

    int atlasHeight() {
        return this.atlasHeight;
    }

    Rect rect(int index) {
        return index >= 0 && index < this.cascades ? this.rects[index] : Rect.EMPTY;
    }

    int resolution(int index) {
        return this.rect(index).size();
    }

    GpuTexture staticDepth() {
        this.checkOpen();
        return this.staticDepth;
    }

    GpuTextureView staticDepthView() {
        this.checkOpen();
        return this.staticDepthView;
    }

    GpuTexture dynamicDepth() {
        this.checkOpen();
        if (this.dynamicDepth == null) {
            GpuDevice device = RenderSystem.getDevice();
            this.dynamicDepth = device.createTexture(
                () -> "Mun dynamic shadow atlas",
                DEPTH_COPY_USAGE,
                GpuFormat.D32_FLOAT,
                this.atlasWidth,
                this.atlasHeight,
                1,
                1
            );
            this.dynamicDepthView = device.createTextureView(this.dynamicDepth);
            device.createCommandEncoder().clearDepthTexture(this.dynamicDepth, 1.0);
        }
        return this.dynamicDepth;
    }

    GpuTextureView dynamicDepthView() {
        this.dynamicDepth();
        return Objects.requireNonNull(this.dynamicDepthView);
    }

    void ensureTranslucent(MunShadowProgram program, CommandEncoder encoder) {
        this.checkOpen();
        if (this.translucentColor == null) {
            GpuDevice device = RenderSystem.getDevice();
            this.translucentColor = device.createTexture(
                () -> "Mun translucent shadow atlas",
                DEPTH_USAGE,
                GpuFormat.RG32_UINT,
                this.atlasWidth,
                this.atlasHeight,
                1,
                1
            );
            this.translucentColorView = device.createTextureView(this.translucentColor);
            this.translucentDepth = device.createTexture(
                () -> "Mun translucent shadow depth",
                DEPTH_USAGE,
                GpuFormat.D32_FLOAT,
                this.atlasWidth,
                this.atlasHeight,
                1,
                1
            );
            this.translucentDepthView = device.createTextureView(this.translucentDepth);
            program.clearTranslucent(
                encoder,
                this.translucentColorView,
                this.translucentDepthView,
                0,
                0,
                this.atlasWidth,
                this.atlasHeight
            );
        }
    }

    GpuTextureView translucentColorView() {
        this.checkOpen();
        return Objects.requireNonNull(this.translucentColorView);
    }

    GpuTextureView translucentDepthView() {
        this.checkOpen();
        return Objects.requireNonNull(this.translucentDepthView);
    }

    GpuTextureView dummyDepthView(CommandEncoder encoder) {
        this.checkOpen();
        if (this.dummyDepth == null) {
            GpuDevice device = RenderSystem.getDevice();
            this.dummyDepth = device.createTexture(
                () -> "Mun dummy shadow depth",
                DEPTH_USAGE,
                GpuFormat.D32_FLOAT,
                1,
                1,
                1,
                1
            );
            this.dummyDepthView = device.createTextureView(this.dummyDepth);
            encoder.clearDepthTexture(this.dummyDepth, 1.0);
        }
        return Objects.requireNonNull(this.dummyDepthView);
    }

    GpuTextureView dummyTranslucentView(MunShadowProgram program, CommandEncoder encoder) {
        this.checkOpen();
        if (this.dummyTranslucent == null) {
            GpuDevice device = RenderSystem.getDevice();
            GpuTextureView depth = this.dummyDepthView(encoder);
            this.dummyTranslucent = device.createTexture(
                () -> "Mun dummy translucent shadow",
                DEPTH_USAGE,
                GpuFormat.RG32_UINT,
                1,
                1,
                1,
                1
            );
            this.dummyTranslucentView = device.createTextureView(this.dummyTranslucent);
            program.clearTranslucent(encoder, this.dummyTranslucentView, depth, 0, 0, 1, 1);
        }
        return Objects.requireNonNull(this.dummyTranslucentView);
    }

    private void checkOpen() {
        if (this.closed) {
            throw new IllegalStateException("Mun shadow target is closed");
        }
    }

    @Override
    public void close() {
        if (this.closed) {
            return;
        }
        this.closed = true;
        this.staticDepthView.close();
        this.staticDepth.close();
        if (this.dynamicDepthView != null) {
            this.dynamicDepthView.close();
        }
        if (this.dynamicDepth != null) {
            this.dynamicDepth.close();
        }
        if (this.translucentDepthView != null) {
            this.translucentDepthView.close();
        }
        if (this.translucentDepth != null) {
            this.translucentDepth.close();
        }
        if (this.translucentColorView != null) {
            this.translucentColorView.close();
        }
        if (this.translucentColor != null) {
            this.translucentColor.close();
        }
        if (this.dummyDepthView != null) {
            this.dummyDepthView.close();
        }
        if (this.dummyDepth != null) {
            this.dummyDepth.close();
        }
        if (this.dummyTranslucentView != null) {
            this.dummyTranslucentView.close();
        }
        if (this.dummyTranslucent != null) {
            this.dummyTranslucent.close();
        }
        this.dynamicDepthView = null;
        this.dynamicDepth = null;
        this.translucentDepthView = null;
        this.translucentDepth = null;
        this.translucentColorView = null;
        this.translucentColor = null;
        this.dummyDepthView = null;
        this.dummyDepth = null;
        this.dummyTranslucentView = null;
        this.dummyTranslucent = null;
    }

    record Rect(int x, int y, int size) {
        static final Rect EMPTY = new Rect(0, 0, 0);
    }
}
