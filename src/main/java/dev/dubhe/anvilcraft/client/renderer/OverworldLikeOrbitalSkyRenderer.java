package dev.dubhe.anvilcraft.client.renderer;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.math.Axis;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.block.entity.celestial.CelestialTravelManager;
import dev.dubhe.anvilcraft.client.AnvilCraftClient;
import dev.dubhe.anvilcraft.client.init.ModRenderPipelines;
import dev.dubhe.anvilcraft.client.init.ModRenderTypes;
import dev.dubhe.anvilcraft.client.renderer.blockentity.CFARenderer;
import dev.dubhe.anvilcraft.client.support.OverworldLikeClientState;
import dev.dubhe.anvilcraft.saved.OverworldLikeWorldState;
import dev.dubhe.anvilcraft.worldgen.OverworldLikeOrbitMath;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.event.GameShuttingDownEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Generation-global orbital models drawn at the end of SkyRenderer#render. */
@EventBusSubscriber(modid = AnvilCraft.MOD_ID, value = Dist.CLIENT)
public final class OverworldLikeOrbitalSkyRenderer {
    private static @Nullable Frame currentFrame;
    private static @Nullable BlockStateModel cachedInner;
    private static @Nullable BlockStateModel cachedMiddle;
    private static List<BakedQuad> innerQuads = List.of();
    private static List<BakedQuad> middleQuads = List.of();
    private static @Nullable GpuBuffer vertexBuffer;
    private static int vertexCapacity;
    private static int preparedVertexBytes;
    private static int preparedIndexCount;

    private OverworldLikeOrbitalSkyRenderer() {
    }

    @SubscribeEvent
    public static void extract(ExtractLevelRenderStateEvent event) {
        currentFrame = null;
        var level = event.getLevel();
        boolean overworldLike = CelestialTravelManager.isOverworldLike(level.dimension());
        if (overworldLike) {
            float multiplier = OverworldLikeClientState.environmentColorMultiplier(level);
            var state = event.getRenderState();
            state.skyRenderState.skyColor = ARGB.scaleRGB(state.skyRenderState.skyColor, multiplier);
            state.cloudColor = ARGB.scaleRGB(state.cloudColor, multiplier);
        }
        if (!AnvilCraftClient.CONFIG.graphics.renderOverworldLikeSkyRings) return;
        if (!overworldLike && !CelestialTravelManager.VOID_PLANET_LEVEL.equals(level.dimension())) return;
        if (overworldLike && (!OverworldLikeClientState.isInitialized()
            || OverworldLikeClientState.phase() == OverworldLikeWorldState.Phase.RESET_PENDING)) {
            return;
        }
        var minecraft = Minecraft.getInstance();
        var models = minecraft.getModelManager();
        var inner = models.getStandaloneModel(CFARenderer.RING4);
        var middle = models.getStandaloneModel(CFARenderer.RING5);
        if (inner == null || middle == null) return;
        if (inner != cachedInner || middle != cachedMiddle) {
            innerQuads = quads(inner);
            middleQuads = quads(middle);
            cachedInner = inner;
            cachedMiddle = middle;
        }
        long time = level.getGameTime();
        float partialTick = event.getDeltaTracker().getGameTimeDeltaPartialTick(minecraft.isPaused());
        long epoch = overworldLike ? OverworldLikeClientState.orbitEpochGameTime() : 0;
        long seed = overworldLike ? OverworldLikeClientState.visualSeed() : 0;
        float eclipse = overworldLike ? OverworldLikeClientState.eclipseFactor(level) : 0;
        float collapse = overworldLike ? OverworldLikeClientState.collapseProgress() : 0;
        currentFrame = new Frame(
            (float) OverworldLikeOrbitMath.ringPose(6, time, partialTick, epoch, seed).outerRotation(),
            (float) OverworldLikeOrbitMath.ringPose(5, time, partialTick, epoch, seed).middleRotation(),
            (float) OverworldLikeOrbitMath.ringPose(4, time, partialTick, epoch, seed).innerRotation(),
            0.34F + eclipse * 0.22F + collapse * 0.44F, innerQuads, middleQuads);
    }

    private static List<BakedQuad> quads(BlockStateModel model) {
        List<BlockStateModelPart> parts = new ArrayList<>();
        model.collectParts(BlockAndTintGetter.EMPTY, BlockPos.ZERO, Blocks.AIR.defaultBlockState(),
            RandomSource.create(42), parts);
        List<BakedQuad> quads = new ArrayList<>();
        for (BlockStateModelPart part : parts) {
            for (Direction direction : Direction.values()) quads.addAll(part.getQuads(direction));
            quads.addAll(part.getQuads(null));
        }
        return List.copyOf(quads);
    }

    public static void prepare() {
        preparedIndexCount = 0;
        preparedVertexBytes = 0;
        Frame frame = currentFrame;
        if (frame == null) return;
        var type = ModRenderTypes.OVERWORLD_LIKE_SKY_RING;
        try (ByteBufferBuilder memory = new ByteBufferBuilder(8192)) {
            final BufferBuilder vertices = new BufferBuilder(memory, PrimitiveTopology.QUADS, type.format());
            PoseStack pose = new PoseStack();
            float skyScale = AnvilCraft.CLIENT_CONFIG.graphics.overworldLikeSkyRingScale;
            pose.scale(skyScale, skyScale, skyScale);
            pose.rotateDegrees(Axis.YP, -frame.outer);
            pose.rotateDegrees(Axis.XP, 14.5108F);
            pose.rotateDegrees(Axis.YP, -3.8411F);
            pose.rotateDegrees(Axis.ZP, 14.5109F);
            pose.rotateDegrees(Axis.XP, 90 + frame.middle);
            renderModel(pose, vertices, frame.middleQuads, frame.brightness * 0.92F);
            pose.rotateDegrees(Axis.ZP, frame.inner);
            renderModel(pose, vertices, frame.innerQuads, frame.brightness * 0.86F);
            try (MeshData mesh = vertices.build()) {
                if (mesh == null) return;
                int bytes = mesh.vertexBuffer().remaining();
                if (bytes <= 0) return;
                if (vertexBuffer == null || bytes > vertexCapacity) {
                    if (vertexBuffer != null) vertexBuffer.close();
                    vertexCapacity = Math.max(vertexCapacity * 2, bytes);
                    vertexBuffer = RenderSystem.getDevice().createBuffer(() -> "AnvilCraft orbital sky rings",
                        GpuBuffer.USAGE_COPY_DST | GpuBuffer.USAGE_VERTEX, vertexCapacity);
                }
                RenderSystem.getDevice().createCommandEncoder().writeToBuffer(vertexBuffer.slice(0, bytes), mesh.vertexBuffer());
                preparedVertexBytes = bytes;
                preparedIndexCount = mesh.drawState().indexCount();
                if (preparedIndexCount > 0) {
                    RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS).getBuffer(preparedIndexCount);
                }
            }
        }
    }

    public static void render(RenderPass renderPass) {
        if (preparedIndexCount <= 0 || vertexBuffer == null || currentFrame == null) return;
        renderPass.setPipeline(RenderSystem.getCompiledPipeline(ModRenderPipelines.OVERWORLD_LIKE_SKY_RING, renderPass.activeSubpass()));
        RenderSystem.bindDefaultUniforms(renderPass);
        var transforms = RenderSystem.getDynamicUniforms().writeTransform(
            RenderSystem.getModelViewMatrixCopy(),
            new Vector4f(1),
            new Vector3f(),
            new Matrix4f()
        );
        renderPass.setUniform("DynamicTransforms", transforms);
        var client = Minecraft.getInstance();
        var textures = ModRenderTypes.OVERWORLD_LIKE_SKY_RING.state.prepareTextures(
            client.getTextureManager(),
            RenderSystem.getSamplerCache(),
            client.gameRenderer.overlayTexture().getTextureView(),
            client.gameRenderer.lightmap()
        );
        for (var texture : textures) {
            renderPass.setUniform(texture.name(), texture.textureView(), texture.sampler());
        }
        renderPass.setVertexBuffer(0, vertexBuffer.slice(0, preparedVertexBytes));
        var sequential = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
        renderPass.setIndexBuffer(sequential.getBuffer(), sequential.type());
        renderPass.drawIndexed(preparedIndexCount, 1, 0, 0, 0);
    }

    private static void renderModel(PoseStack pose, BufferBuilder vertices, List<BakedQuad> quads, float brightness) {
        QuadInstance instance = new QuadInstance();
        int tint = ARGB.colorFromFloat(1, brightness, brightness, brightness);
        for (BakedQuad quad : quads) {
            instance.setColor(quad.materialInfo().tintIndex() != -1 ? tint : -1);
            vertices.putBakedQuad(pose.last(), quad, instance);
        }
    }

    private static void closeBuffers() {
        currentFrame = null;
        preparedIndexCount = 0;
        preparedVertexBytes = 0;
        if (vertexBuffer != null) {
            vertexBuffer.close();
            vertexBuffer = null;
        }
        vertexCapacity = 0;
    }

    @SubscribeEvent
    public static void reload(ModelEvent.BakingCompleted event) {
        Minecraft.getInstance().execute(() -> {
            cachedInner = null;
            cachedMiddle = null;
            innerQuads = List.of();
            middleQuads = List.of();
            closeBuffers();
        });
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        closeBuffers();
    }

    @SubscribeEvent
    public static void shutdown(GameShuttingDownEvent event) {
        closeBuffers();
    }

    private record Frame(float outer, float middle, float inner, float brightness,
                         List<BakedQuad> innerQuads, List<BakedQuad> middleQuads) {
    }
}
