package dev.dubhe.anvilcraft.client.gui.screen.cfa;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.dubhe.anvilcraft.api.rendering.BlockStateModelTessellateState;
import dev.dubhe.anvilcraft.block.entity.celestial.CelestialBodyClass;
import dev.dubhe.anvilcraft.block.entity.celestial.CelestialBodyData;
import dev.dubhe.anvilcraft.block.entity.celestial.GiantPlanetData;
import dev.dubhe.anvilcraft.block.entity.celestial.RingType;
import dev.dubhe.anvilcraft.block.entity.celestial.RockyPlanetData;
import dev.dubhe.anvilcraft.block.entity.celestial.SpecialCelestialBodyData;
import dev.dubhe.anvilcraft.block.entity.celestial.StarData;
import dev.dubhe.anvilcraft.client.init.ModRenderPipelines;
import dev.dubhe.anvilcraft.client.init.ModRenderTypes;
import dev.dubhe.anvilcraft.client.renderer.blockentity.CFARenderer;
import dev.dubhe.anvilcraft.client.renderer.blockentity.celestial.CelestialBodyRenderer;
import dev.dubhe.anvilcraft.client.renderer.blockentity.celestial.CelestialBodyTextureBakery;
import dev.dubhe.anvilcraft.client.renderer.blockentity.celestial.CelestialModelGeometry;
import dev.dubhe.anvilcraft.client.renderer.blockentity.celestial.CelestialShellRenderer;
import dev.dubhe.anvilcraft.client.renderer.blockentity.celestial.StellarEmissionRenderer;
import dev.dubhe.anvilcraft.client.support.GatewayGuiProjection;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.model.object.skull.SkullModelBase;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderBuffers;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.blockentity.SkullBlockRenderer;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SkullBlock;
import net.neoforged.neoforge.client.model.standalone.StandaloneModelKey;
import org.joml.Matrix3x2f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * 锻星砧界面的画中画渲染器，用于绘制真实天体和巨构模型。
 */
public final class CfaPreviewPipRenderer extends PictureInPictureRenderer<CfaPreviewPipRenderer.State> {
    private static final float UI_AXIAL_TILT = 25.0f;
    private final @Nullable SkullModelBase playerHeadModel;

    public CfaPreviewPipRenderer(MultiBufferSource.BufferSource bufferSource) {
        super(bufferSource);
        this.playerHeadModel = SkullBlockRenderer.createModel(
            Minecraft.getInstance().getEntityModels(),
            SkullBlock.Types.PLAYER
        );
    }

    @Override
    public Class<State> getRenderStateClass() {
        return State.class;
    }

    @Override
    protected void renderToTexture(State state, PoseStack poseStack) {
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.gameRenderer.getLighting().setupFor(Lighting.Entry.ENTITY_IN_UI);

        SubmitNodeStorage nodes = new SubmitNodeStorage();
        switch (state.content()) {
            case BodyContent body -> {
                poseStack.translate(-((state.x1() - state.x0()) % 2) / (2.0F * state.scale()),
                    -((state.y1() - state.y0()) % 2) / (2.0F * state.scale()), 0);
                this.submitBody(body, poseStack, nodes, new Vector3f(
                    -(state.x0() + (state.x1() - state.x0()) / 2),
                    -(state.y0() + (state.y1() - state.y0()) / 2), -100).normalize(), state);
            }
            case ModelContent model -> this.submitModelPreview(model, poseStack, nodes);
        }
        this.renderSubmittedFeatures(minecraft, nodes);
    }

    private void submitModelPreview(ModelContent content, PoseStack poseStack, SubmitNodeCollector collector) {
        // PIP 基类已经翻转 Z 轴，此处与原版物品预览保持一致，恢复模型的正确朝向和绕序。
        poseStack.scale(1.0f, -1.0f, -1.0f);
        poseStack.mulPose(Axis.XP.rotationDegrees(30.0f));
        poseStack.mulPose(Axis.YP.rotationDegrees(content.rotationDegrees()));
        // 束星环模型以原点为几何中心，不能按普通方块模型平移半格。
        this.submitStandalone(content.model(), false, content.seed(), poseStack, collector, true);
    }

    private void submitBody(
        BodyContent content, PoseStack poseStack, SubmitNodeCollector collector, Vector3f atmosphereView, State state
    ) {
        CelestialBodyData body = content.body();
        // PIP 基类已经翻转 Z 轴，再翻转 Y/Z 可得到与界面坐标一致的正向天体。
        poseStack.scale(1.0f, -1.0f, -1.0f);
        if (body instanceof SpecialCelestialBodyData special && special.isErrorPlanet()) {
            poseStack.scale(0.25f, 0.25f, 0.25f);
        }
        if (body instanceof StarData star && star.bodyClass() == CelestialBodyClass.BLACK_HOLE) {
            poseStack.scale(1.5f, 1.5f, 1.5f);
        }
        float rotation = content.animationTick()
            * CelestialBodyData.getVisualRotationSpeed(body.rotationSpeed());
        poseStack.pushPose();
        poseStack.mulPose(Axis.XP.rotationDegrees(CfaPreviewPipRenderer.UI_AXIAL_TILT));
        poseStack.mulPose(Axis.YP.rotationDegrees(rotation));
        poseStack.translate(-0.5f, -0.5f, -0.5f);

        if (body instanceof SpecialCelestialBodyData gateway && gateway.usesEndGatewayModel()) {
            CelestialBodyRenderer.submitEndGatewayPreview(poseStack, collector, GatewayGuiProjection.pip(state));
        } else if (body instanceof SpecialCelestialBodyData special && special.needsCustomModel()) {
            if (special.isPlayerHead()) {
                this.submitPlayerHead(special, poseStack, collector);
            } else {
                this.submitComplexBody(special, content.seed(), poseStack, collector, atmosphereView);
            }
        } else if (body instanceof StarData star) {
            this.submitStar(star, content.seed(), poseStack, collector);
        } else {
            this.submitPlanet(body, poseStack, collector, atmosphereView);
        }
        poseStack.popPose();
        this.submitCelestialRing(body, rotation, poseStack, collector);
    }

    private void submitComplexBody(
        SpecialCelestialBodyData special,
        long seed,
        PoseStack poseStack,
        SubmitNodeCollector collector,
        Vector3f atmosphereView
    ) {
        StandaloneModelKey<BlockStateModel> model = CelestialBodyPreviewRenderer.resolveSpecialModel(special);
        if (special.isBlockEasterEgg()) {
            BlockStateModel baked = Minecraft.getInstance().getModelManager().getStandaloneModel(model);
            CelestialModelGeometry.fitToHead(poseStack, CelestialModelGeometry.modelBounds(baked));
        }
        this.submitStandalone(model, false, seed, poseStack, collector, true);
        if (special.atmosphereColor() != null) {
            this.submitAtmosphere(CelestialBodyRenderer.getAtmosphereColor(special.atmosphereColor()),
                poseStack, collector, atmosphereView);
        }
    }

    private void submitPlayerHead(
        SpecialCelestialBodyData special,
        PoseStack poseStack,
        SubmitNodeCollector collector
    ) {
        if (this.playerHeadModel == null || special.playerHeadProfile() == null) return;
        ResolvableProfile profile = ResolvableProfile.CODEC
            .parse(NbtOps.INSTANCE, special.playerHeadProfile())
            .result()
            .orElse(null);
        if (profile == null) return;

        poseStack.pushPose();
        poseStack.translate(0.5f, 0.25f, 0.5f);
        poseStack.scale(-1.0f, -1.0f, 1.0f);
        SkullBlockRenderer.submitSkull(
            0.0f,
            poseStack,
            collector,
            LightCoordsUtil.FULL_BRIGHT,
            this.playerHeadModel,
            Minecraft.getInstance().playerSkinRenderCache().getOrDefault(profile).renderType(),
            0,
            null
        );
        poseStack.popPose();
    }

    private void submitStar(
        StarData star,
        long seed,
        PoseStack poseStack,
        SubmitNodeCollector collector
    ) {
        if (star.bodyClass() == CelestialBodyClass.BLACK_HOLE) {
            this.submitStandalone(CFARenderer.BODY_BLACK_HOLE, false, seed, poseStack, collector, true);
            return;
        }
        if (star.bodyClass() == CelestialBodyClass.NEUTRON_STAR) {
            this.submitStandalone(CFARenderer.BODY_NEUTRON_STAR, false, seed, poseStack, collector, true);
            if (star.rotationSpeed() < 5) {
                return;
            }
            poseStack.pushPose();
            poseStack.translate(0.5f, 0.5f, 0.5f);
            float magneticTilt = star.magneticFieldStrength() >= 5 ? 15.0f : 10.0f;
            poseStack.mulPose(Axis.XP.rotationDegrees(magneticTilt));
            poseStack.translate(-0.5f, -0.5f, -0.5f);
            this.submitStandalone(CFARenderer.BODY_NEUTRON_STAR_JET, true, seed, poseStack, collector, true);
            poseStack.popPose();
            return;
        }

        var model = new BlockStateModelTessellateState(CFARenderer.BODY_STAR, PreviewLayers.CUTOUT, false, false);
        if (StellarEmissionRenderer.submit(star, model, poseStack, collector, null, 0)) {
            return;
        }
        this.submitStandalone(CFARenderer.BODY_STAR, false, seed, poseStack, collector, true);
        final float[] color = CelestialBodyTextureBakery.starColor(star);
        poseStack.pushPose();
        poseStack.translate(0.5f, 0.5f, 0.5f);
        poseStack.scale(1.005f, 1.005f, 1.005f);
        poseStack.translate(-0.5f, -0.5f, -0.5f);
        CelestialShellRenderer.colorOverlay(poseStack, collector.order(1), color);
        poseStack.popPose();

        for (int i = 0; i < 10; i++) {
            float progress = i / 10.0f;
            float scale = 1.0f + progress * 0.6f;
            final float alpha = (1.2f - 1.125f * progress) / 10.0f;
            poseStack.pushPose();
            poseStack.translate(0.5f, 0.5f, 0.5f);
            poseStack.scale(scale, scale, scale);
            poseStack.translate(-0.5f, -0.5f, -0.5f);
            this.submitTranslucentCube(color, alpha, poseStack, collector);
            poseStack.popPose();
        }
    }

    private void submitPlanet(
        CelestialBodyData body,
        PoseStack poseStack,
        SubmitNodeCollector collector,
        Vector3f atmosphereView
    ) {
        Identifier texture = CelestialBodyTextureBakery.getOrBakeBody(body);
        if (texture != null) {
            collector.submitCustomGeometry(
                poseStack,
                ModRenderTypes.STAR_CUTOUT.apply(texture),
                (pose, consumer) -> CelestialBodyRenderer.renderPlanetBody(
                    pose,
                    consumer,
                    LightCoordsUtil.FULL_BRIGHT,
                    OverlayTexture.NO_OVERLAY
                )
            );
        }

        float[] atmosphere = null;
        if (body instanceof RockyPlanetData rocky && rocky.hasAtmosphere()) {
            atmosphere = CelestialBodyRenderer.getAtmosphereColor(rocky.temperature());
        } else if (body instanceof SpecialCelestialBodyData special && special.atmosphereColor() != null) {
            atmosphere = CelestialBodyRenderer.getAtmosphereColor(special.atmosphereColor());
        }
        if (atmosphere != null) {
            this.submitAtmosphere(atmosphere, poseStack, collector, atmosphereView);
        }

    }

    /** 独立提交天体环，避免主体的半格平移和大气层缩放污染天体环姿态。 */
    private void submitCelestialRing(
        CelestialBodyData body,
        float rotation,
        PoseStack poseStack,
        SubmitNodeCollector collector
    ) {
        if (body.ringType() == RingType.NONE) return;
        Identifier ringTexture = CelestialBodyTextureBakery.getOrBakeRing(body);
        if (ringTexture == null) return;

        float ringScale = 1.2F;
        poseStack.pushPose();
        poseStack.scale(ringScale, ringScale, ringScale);
        poseStack.mulPose(Axis.XP.rotationDegrees(CfaPreviewPipRenderer.UI_AXIAL_TILT));
        poseStack.mulPose(Axis.YP.rotationDegrees(rotation));
        poseStack.translate(-0.5f, -0.5f, -0.5f);
        collector.order(3).submitCustomGeometry(
            poseStack,
            ModRenderTypes.CELESTIAL_RING.apply(ringTexture),
            (pose, consumer) -> CelestialBodyRenderer.renderRing(
                pose,
                consumer,
                LightCoordsUtil.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY
            )
        );
        poseStack.popPose();
    }

    private void submitAtmosphere(
        float[] color,
        PoseStack poseStack,
        SubmitNodeCollector collector,
        Vector3f atmosphereView
    ) {
        poseStack.pushPose();
        poseStack.translate(0.5f, 0.5f, 0.5f);
        poseStack.scale(1.125f, 1.125f, 1.125f);
        poseStack.translate(-0.5f, -0.5f, -0.5f);
        CelestialShellRenderer.atmosphere(poseStack, collector.order(2), color, atmosphereView);
        poseStack.popPose();
    }

    private void submitTranslucentCube(
        float[] color,
        float alpha,
        PoseStack poseStack,
        SubmitNodeCollector collector
    ) {
        CelestialShellRenderer.translucent(poseStack, collector.order(2), color, alpha);
    }

    private void submitStandalone(
        StandaloneModelKey<BlockStateModel> modelKey,
        boolean translucent,
        long seed,
        PoseStack poseStack,
        SubmitNodeCollector collector,
        boolean fullBright
    ) {
        BlockStateModel model = Minecraft.getInstance().getModelManager().getStandaloneModel(modelKey);
        if (model == null) return;
        BlockModelRenderState renderState = new BlockModelRenderState();
        model.collectParts(
            BlockAndTintGetter.EMPTY,
            BlockPos.ZERO,
            Blocks.AIR.defaultBlockState(),
            RandomSource.create(seed),
            renderState.setupModel(new Matrix4f(), translucent)
        );
        if (fullBright) {
            renderState.submitModel(
                translucent ? PreviewLayers.TRANSLUCENT : PreviewLayers.CUTOUT,
                poseStack,
                collector,
                LightCoordsUtil.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY,
                0
            );
        } else {
            renderState.submit(
                poseStack,
                collector,
                LightCoordsUtil.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY,
                0
            );
        }
    }

    private void renderSubmittedFeatures(Minecraft minecraft, SubmitNodeStorage nodes) {
        RenderBuffers renderBuffers = minecraft.renderBuffers();
        GameRenderer gameRenderer = minecraft.gameRenderer;
        FeatureRenderDispatcher dispatcher = new FeatureRenderDispatcher(
            nodes,
            minecraft.getModelManager(),
            this.bufferSource,
            minecraft.getAtlasManager(),
            renderBuffers.outlineBufferSource(),
            renderBuffers.crumblingBufferSource(),
            minecraft.font,
            gameRenderer.getGameRenderState()
        );
        dispatcher.renderSolidFeatures();
        this.bufferSource.endBatch();
        dispatcher.renderTranslucentFeatures();
        this.bufferSource.endBatch();
        dispatcher.renderTranslucentParticles();
        nodes.clear();
        dispatcher.endFrame();
        dispatcher.close();
    }

    @Override
    protected float getTranslateY(int height, int guiScale) {
        return height / 2.0f;
    }

    @Override
    protected String getTextureLabel() {
        return "celestial forging anvil preview";
    }

    @Override
    public boolean canBeReusedFor(State state, int textureWidth, int textureHeight) {
        return false;
    }

    private static final class PreviewLayers {
        private static final RenderType CUTOUT = RenderType.create("anvilcraft:cfa_preview_cutout",
            RenderSetup.builder(ModRenderPipelines.CFA_PREVIEW_CUTOUT)
                .withTexture("Sampler0", Sheets.BLOCKS_MAPPER.sheet()).useLightmap().createRenderSetup());
        private static final RenderType TRANSLUCENT = RenderType.create("anvilcraft:cfa_preview_translucent",
            RenderSetup.builder(ModRenderPipelines.CFA_PREVIEW_TRANSLUCENT)
                .withTexture("Sampler0", Sheets.BLOCKS_MAPPER.sheet(),
                    () -> RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST, true))
                .useLightmap().sortOnUpload().createRenderSetup());
    }

    /** 界面预览内容。 */
    public sealed interface Content permits BodyContent, ModelContent {
    }

    /** 天体预览内容。 */
    public record BodyContent(CelestialBodyData body, float animationTick, long seed) implements Content {
    }

    /** 独立方块模型预览内容。 */
    public record ModelContent(
        StandaloneModelKey<BlockStateModel> model,
        float rotationDegrees,
        long seed
    ) implements Content {
    }

    /**
     * 画中画渲染状态。
     */
    public record State(
        Content content,
        int x0,
        int y0,
        int x1,
        int y1,
        float scale,
        Matrix3x2f pose,
        @Nullable ScreenRectangle scissorArea,
        @Nullable ScreenRectangle bounds
    ) implements PictureInPictureRenderState {
        public State(
            Content content,
            int x0,
            int y0,
            int x1,
            int y1,
            float scale,
            Matrix3x2f pose,
            @Nullable ScreenRectangle scissorArea
        ) {
            this(
                content,
                x0,
                y0,
                x1,
                y1,
                scale,
                pose,
                scissorArea,
                PictureInPictureRenderState.getBounds(x0, y0, x1, y1, scissorArea)
            );
        }

        public static State body(
            GuiGraphicsExtractor graphics,
            CelestialBodyData body,
            float animationTick,
            long seed,
            int x,
            int y,
            int width,
            int height,
            float scale
        ) {
            int padX = 0;
            int padY = 0;
            if (body instanceof StarData star && star.bodyClass() == CelestialBodyClass.BLACK_HOLE) {
                var bounds = CelestialModelGeometry.modelBounds(
                    Minecraft.getInstance().getModelManager().getStandaloneModel(CFARenderer.BODY_BLACK_HOLE));
                var transform = new Matrix4f().rotateX((float) Math.toRadians(UI_AXIAL_TILT))
                    .rotateY((float) Math.toRadians(animationTick * CelestialBodyData.getVisualRotationSpeed(body.rotationSpeed())))
                    .scale(1.5F).translate(-0.5F, -0.5F, -0.5F);
                for (int corner = 0; corner < 8; corner++) {
                    var point = new Vector3f((float) ((corner & 1) == 0 ? bounds.minX : bounds.maxX),
                        (float) ((corner & 2) == 0 ? bounds.minY : bounds.maxY),
                        (float) ((corner & 4) == 0 ? bounds.minZ : bounds.maxZ)).mulPosition(transform);
                    padX = Math.max(padX, (int) Math.ceil(Math.abs(point.x) * scale + 1 - width / 2));
                    padY = Math.max(padY, (int) Math.ceil(Math.abs(point.y) * scale + 1 - height / 2));
                }
            }
            return new State(
                new BodyContent(body, animationTick, seed),
                x - padX,
                y - padY,
                x + width + padX,
                y + height + padY,
                scale,
                graphics.pose().get(new Matrix3x2f()),
                graphics.peekScissorStack()
            );
        }

        public static State model(
            GuiGraphicsExtractor graphics,
            StandaloneModelKey<BlockStateModel> model,
            float rotationDegrees,
            long seed,
            int x,
            int y,
            int width,
            int height,
            float scale
        ) {
            return new State(
                new ModelContent(model, rotationDegrees, seed),
                x,
                y,
                x + width,
                y + height,
                scale,
                graphics.pose().get(new Matrix3x2f()),
                graphics.peekScissorStack()
            );
        }
    }
}
