package dev.dubhe.anvilcraft.client.renderer.blockentity;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.dubhe.anvilcraft.block.entity.CreativeCrateBlockEntity;
import dev.dubhe.anvilcraft.client.renderer.CreativeCrateRenderUtil;
import dev.dubhe.anvilcraft.client.renderer.blockentity.state.CreativeCrateRenderState;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public class CreativeCrateRenderer implements BlockEntityRenderer<CreativeCrateBlockEntity, CreativeCrateRenderState> {
    private final ItemModelResolver resolver;
    private final MarkedItemRenderCache markerCache = new MarkedItemRenderCache();

    public CreativeCrateRenderer(BlockEntityRendererProvider.Context ctx) {
        this.resolver = ctx.itemModelResolver();
    }

    @Override
    public int getViewDistance() {
        return MarkedItemRenderCache.VIEW_DISTANCE;
    }

    @Override
    public CreativeCrateRenderState createRenderState() {
        return new CreativeCrateRenderState();
    }

    @Override
    public void extractRenderState(
        CreativeCrateBlockEntity be,
        CreativeCrateRenderState state,
        float partialTicks,
        Vec3 cameraPosition,
        ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress
    ) {
        BlockEntityRenderer.super.extractRenderState(be, state, partialTicks, cameraPosition, breakProgress);
        state.setItem(null);
        state.setVisibleFaces(0);
        Level level = be.getLevel();
        if (level == null) {
            return;
        }
        BlockPos pos = be.getBlockPos();
        ItemStack stack = be.getDisplayStack();
        if (stack.isEmpty()) {
            this.markerCache.evict(level, pos);
            return;
        }
        int visibleFaces = 0;
        for (int side = 0; side < 6; side++) {
            if (this.markerCache.isFaceVisible(
                level,
                pos,
                cameraPosition,
                CreativeCrateRenderUtil.faceDirection(side),
                MarkedItemRenderCache.MARKER_FACE_OFFSET,
                MarkedItemRenderCache.MARKER_BACKFACE_MARGIN
            )) {
                visibleFaces |= 1 << side;
            }
        }
        if (visibleFaces == 0) {
            return;
        }
        state.setItem(this.markerCache.resolve(level, pos, stack, this.resolver));
        state.setVisibleFaces(visibleFaces);
    }

    @Override
    public void submit(
        CreativeCrateRenderState state,
        PoseStack poseStack,
        SubmitNodeCollector submitNodeCollector,
        CameraRenderState camera
    ) {
        ItemStackRenderState item = state.getItem();
        if (item == null || state.getVisibleFaces() == 0) {
            return;
        }
        CreativeCrateRenderUtil.submit(
            item,
            poseStack,
            submitNodeCollector,
            state.lightCoords,
            OverlayTexture.NO_OVERLAY,
            0,
            state.getVisibleFaces()
        );
    }
}
