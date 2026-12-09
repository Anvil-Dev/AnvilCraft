package dev.dubhe.anvilcraft.client.building;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.anvilcraft.lib.v2.rendering.cachedber.renderer.CachedBlockEntityRenderDispatcher;
import dev.anvilcraft.lib.v2.rendering.foundation.FeatureRendering;
import dev.dubhe.anvilcraft.client.support.FeatureBufferInterceptor;
import dev.dubhe.anvilcraft.client.support.HammerPreviewEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.model.pipeline.VertexConsumerWrapper;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

final class BuildingRodGhostFeatures {
    private final SubmitNodeStorage nodes = new SubmitNodeStorage();
    private final Map<BlockEntity, BlockEntityRenderState> states = new IdentityHashMap<>();
    private int alpha;
    private boolean placed;
    private final FeatureBufferInterceptor.Handler handler = new FeatureBufferInterceptor.Handler() {
        @Override
        public RenderType remapRenderType(RenderType renderType) {
            return BuildingRodRenderTypes.ghost(renderType);
        }

        @Override
        public VertexConsumer wrapConsumer(RenderType originalType, RenderType remappedType, VertexConsumer delegate) {
            if (BuildingRodGhostFeatures.this.placed) {
                final int placedAlpha = BuildingRodGhostFeatures.this.alpha;
                return new VertexConsumerWrapper(delegate) {
                    @Override
                    public VertexConsumer setColor(int color) {
                        this.parent.setColor(ARGB.color(ARGB.alpha(color) * placedAlpha / 255, color));
                        return this;
                    }

                    @Override
                    public VertexConsumer setColor(int red, int green, int blue, int opacity) {
                        this.parent.setColor(red, green, blue, opacity * placedAlpha / 255);
                        return this;
                    }
                };
            }
            return new BuildingRodRenderer.GhostConsumer(delegate, null, BuildingRodGhostFeatures.this.alpha);
        }
    };

    BuildingRodGhostFeatures() {
    }

    void clear() {
        this.states.clear();
        FeatureRendering.clear(this.nodes);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    void render(
        List<BlockEntity> blockEntities, List<Entity> entities, PoseStack pose, CameraRenderState camera, Vec3 cameraPos, int alpha
    ) {
        var client = Minecraft.getInstance();
        this.alpha = alpha;
        this.placed = false;
        for (BlockEntity entity : blockEntities) {
            BlockEntityRenderer renderer = client.getBlockEntityRenderDispatcher().getRenderer(entity);
            pose.pushPose();
            try {
                BuildingRodRenderer.positionCell(pose, entity.getBlockPos());
                if (renderer != null) {
                    BlockEntityRenderState state = this.states.computeIfAbsent(entity, ignored -> renderer.createRenderState());
                    renderer.extractRenderState(entity, state, 0, cameraPos, null);
                    state.lightCoords = LightCoordsUtil.FULL_BRIGHT;
                    client.getBlockEntityRenderDispatcher().submit(state, pose, this.nodes, camera);
                }
                this.submitCached(entity, pose, camera, 0);
            } finally {
                pose.popPose();
            }
        }
        for (Entity entity : entities) {
            var state = client.getEntityRenderDispatcher().extractEntity(entity, 0);
            state.lightCoords = LightCoordsUtil.FULL_BRIGHT;
            client.getEntityRenderDispatcher().submit(state, camera, entity.getX(), entity.getY(), entity.getZ(), pose, this.nodes);
        }
        this.flush();
    }

    void submitPlaced(BlockEntity entity, PoseStack pose, CameraRenderState camera, float partialTick) {
        var client = Minecraft.getInstance();
        var dispatcher = client.getBlockEntityRenderDispatcher();
        var renderer = dispatcher.getRenderer(entity);
        if (renderer != null) {
            var state = renderer.createRenderState();
            renderer.extractRenderState(entity, state, partialTick, camera.pos, null);
            dispatcher.submit(state, pose, this.nodes, camera);
        }
        this.submitCached(entity, pose, camera, partialTick);
    }

    private void submitCached(BlockEntity entity, PoseStack pose, CameraRenderState camera, float partialTick) {
        var cached = HammerPreviewEntity.extractCached(entity, partialTick, Minecraft.getInstance().gameRenderer.mainCamera());
        if (cached != null) {
            CachedBlockEntityRenderDispatcher.INSTANCE.submit(cached, pose, this.nodes, camera);
        }
    }

    void drawPlaced(int alpha) {
        this.alpha = alpha;
        this.placed = true;
        this.flush();
    }

    void close() {
        this.clear();
    }

    private void flush() {
        var client = Minecraft.getInstance();
        try (var ignored = FeatureBufferInterceptor.scoped(this.handler)) {
            FeatureRendering.draw(client.gameRenderer.featureRenderDispatcher(), this.nodes, client.gameRenderer.mainRenderTarget());
        }
    }
}
