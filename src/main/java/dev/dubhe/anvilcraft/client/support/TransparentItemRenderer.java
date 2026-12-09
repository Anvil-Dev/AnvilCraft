package dev.dubhe.anvilcraft.client.support;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.client.init.ModRenderPipelines;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.item.TrackingItemStackRenderState;
import net.minecraft.client.renderer.oit.OitStage;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.pipeline.variant.EntityRenderPipelineVariant;
import net.minecraft.client.renderer.pipeline.variant.ItemRenderPipelineVariant;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.gui.GuiItemRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3x2f;
import org.jspecify.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

/** 在物品顶点阶段应用透明度，保留原生闪光材质的混合规则。 */
public final class TransparentItemRenderer extends PictureInPictureRenderer<TransparentItemRenderer.State> {
    private final Map<RenderType, RenderType> translucentTypes = new LinkedHashMap<>();
    private float opacity = 1.0F;
    private final FeatureBufferInterceptor.Handler interceptor = new FeatureBufferInterceptor.Handler() {
        @Override
        public RenderType remapRenderType(RenderType original) {
            return TransparentItemRenderer.this.translucent(original);
        }

        @Override
        public VertexConsumer wrapConsumer(RenderType originalType, RenderType remappedType, VertexConsumer delegate) {
            if (originalType == SlotOverlay.TYPE) {
                return delegate;
            }
            return new OpacityConsumer(delegate, TransparentItemRenderer.this.opacity);
        }
    };

    public TransparentItemRenderer() {
        super();
    }

    public static void extract(ItemStack stack, GuiGraphicsExtractor graphics, int x, int y, float alpha) {
        extract(stack, graphics, x, y, alpha, 0);
    }

    public static void extract(ItemStack stack, GuiGraphicsExtractor graphics, int x, int y, float alpha, int slotOverlay) {
        if (stack.isEmpty()) return;
        var client = Minecraft.getInstance();
        var item = new TrackingItemStackRenderState();
        client.getItemModelResolver().updateForTopItem(item, stack, ItemDisplayContext.GUI, client.level, client.player, 0);
        if (stack.getItem() instanceof BlockItem
            && BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace().equals(AnvilCraft.MOD_ID)) {
            item.setOversizedInGui(true);
        }
        item.appendModelIdentityElement(ScaledGuiItemAtlases.OWNED_ITEM);
        GatewayGuiProjection.mark(item, new Matrix3x2f(graphics.pose()), x, y);
        var gui = new GuiItemRenderState(new Matrix3x2f(graphics.pose()), item, x, y, graphics.peekScissorStack());
        var bounds = gui.oversizedItemBounds();
        if (bounds == null) bounds = new ScreenRectangle(x, y, 16, 16);
        graphics.submitPictureInPictureRenderState(
            new State(gui, bounds.left(), bounds.top(), bounds.right(), bounds.bottom(), alpha, slotOverlay));
    }

    @Override
    public Class<State> getRenderStateClass() {
        return State.class;
    }

    @Override
    public void prepare(
        State renderState,
        GuiRenderState guiRenderState,
        FeatureRenderDispatcher featureRenderDispatcher,
        int guiScale
    ) {
        this.opacity = Math.clamp(renderState.alpha(), 0.0F, 1.0F);
        try (var ignored = FeatureBufferInterceptor.scoped(this.interceptor)) {
            super.prepare(renderState, guiRenderState, featureRenderDispatcher, guiScale);
        }
    }

    @Override
    protected void renderToTexture(State state, PoseStack pose, SubmitNodeCollector collector) {
        pose.scale(1, -1, -1);
        var gui = state.item();
        pose.translate((gui.x() + 8 - (state.x0() + state.x1()) / 2F) / 16F,
            ((state.y0() + state.y1()) / 2F - gui.y() - 8) / 16F, 0);
        var client = Minecraft.getInstance();
        client.gameRenderer.lighting().setupFor(gui.itemStackRenderState().usesBlockLight()
            ? Lighting.Entry.ITEMS_3D : Lighting.Entry.ITEMS_FLAT);
        gui.itemStackRenderState().submit(pose, collector, 15728880, OverlayTexture.NO_OVERLAY, 0);
        if (state.slotOverlay() != 0) {
            final int slotColor = state.slotOverlay();
            collector.submitCustomGeometry(pose, SlotOverlay.TYPE, (matrix, vertices) -> {
                // 源版物品位于 GUI z=150，槽位提示位于 z=0；保留深度遮挡而非在物品图像上涂色。
                float z = -150.0F / 16.0F;
                vertices.addVertex(matrix, -0.5F, -0.5F, z).setColor(slotColor);
                vertices.addVertex(matrix, 0.5F, -0.5F, z).setColor(slotColor);
                vertices.addVertex(matrix, 0.5F, 0.5F, z).setColor(slotColor);
                vertices.addVertex(matrix, -0.5F, 0.5F, z).setColor(slotColor);
            });
        }
    }

    private RenderType translucent(RenderType original) {
        if (original == SlotOverlay.TYPE
            || original.hasBlending()
            || (original.format() != DefaultVertexFormat.ENTITY && original.format() != DefaultVertexFormat.ENTITY_GLINT_SPECIAL)) {
            return original;
        }
        if (this.translucentTypes.size() >= 128) {
            this.translucentTypes.clear();
        }
        return this.translucentTypes.computeIfAbsent(original, type -> {
            var previous = type.state;
            boolean specialGlint = type.format() == DefaultVertexFormat.ENTITY_GLINT_SPECIAL;
            boolean hasGlint = specialGlint || FeatureBufferInterceptor.hasSampler(type.nonOitPipeline, "GlintSampler");
            Function<@Nullable OitStage, @Nullable RenderPipeline> provider = specialGlint
                ? stage -> RenderPipelines.item(
                    new RenderPipelines.ItemParameters(ItemRenderPipelineVariant.TRANSLUCENT_GLINT_SPECIAL, stage)
                )
                : hasGlint
                    ? stage -> RenderPipelines.item(new RenderPipelines.ItemParameters(ItemRenderPipelineVariant.TRANSLUCENT_GLINT, stage))
                    : type.nonOitPipeline.isCull()
                        ? stage -> RenderPipelines.entity(
                            new RenderPipelines.EntityParameters(EntityRenderPipelineVariant.TRANSLUCENT_CULL, stage)
                        )
                        : stage -> RenderPipelines.entity(
                            new RenderPipelines.EntityParameters(EntityRenderPipelineVariant.TRANSLUCENT, stage)
                        );
            RenderPipeline basePipeline = Objects.requireNonNull(provider.apply(null));
            var builder = RenderSetup.builder(provider)
                .useLightmap()
                .useOverlay()
                .sortOnUpload()
                .setLayeringTransform(previous.layeringTransform)
                .setTextureTransform(previous.textureTransform);
            previous.textures.forEach((name, binding) -> {
                if (FeatureBufferInterceptor.hasSampler(basePipeline, name)) {
                    builder.withTexture(name, binding.location(), binding.sampler());
                }
            });
            return RenderType.create("anvilcraft_gui_transparent_item", builder.createRenderSetup());
        });
    }

    @Override
    public void close() {
        this.translucentTypes.clear();
        super.close();
    }

    @Override
    protected float getTranslateY(int height, int guiScale) {
        return height / 2F;
    }

    @Override
    protected String getTextureLabel() {
        return "anvilcraft_transparent_item";
    }

    private record OpacityConsumer(VertexConsumer delegate, float opacity) implements VertexConsumer {
        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            this.delegate.addVertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer setColor(int color) {
            this.delegate.setColor(ARGB.color((int) (ARGB.alpha(color) * this.opacity), color));
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            this.delegate.setColor(red, green, blue, (int) (alpha * this.opacity));
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            this.delegate.setUv(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            this.delegate.setUv1(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            this.delegate.setUv2(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv3(float u, float v) {
            this.delegate.setUv3(u, v);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            this.delegate.setNormal(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer setLineWidth(float width) {
            this.delegate.setLineWidth(width);
            return this;
        }
    }

    private static final class SlotOverlay {
        private static final RenderType TYPE = RenderType.create("anvilcraft_slot_ghost_overlay",
            RenderSetup.nonOitBuilder(ModRenderPipelines.SLOT_GHOST_OVERLAY).createRenderSetup());
    }

    public record State(GuiItemRenderState item, int x0, int y0, int x1, int y1, float alpha, int slotOverlay)
        implements PictureInPictureRenderState {
        public State(GuiItemRenderState item, int x0, int y0, int x1, int y1, float alpha) {
            this(item, x0, y0, x1, y1, alpha, 0);
        }

        @Override
        public float scale() {
            return 16;
        }

        @Override
        public Matrix3x2f pose() {
            return this.item.pose();
        }

        @Override
        public @Nullable ScreenRectangle scissorArea() {
            return this.item.scissorArea();
        }

        @Override
        public @Nullable ScreenRectangle bounds() {
            return this.item.bounds();
        }
    }
}
