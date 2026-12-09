package dev.dubhe.anvilcraft.client.renderer.mun;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.commands.RenderPassDescriptor;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderPassLayouts;
import net.minecraft.core.BlockPos;
import net.minecraft.data.AtlasIds;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 缓存模型网格并生成级联深度贴图，地形采样成本与遮挡模型复杂度无关。 */
public final class MunShadowMap implements AutoCloseable {
    private final Map<Long, ChunkMesh> chunks = new HashMap<>();
    private final Set<Long> invalidated = new HashSet<>();
    private final Set<Long> denied = new HashSet<>();
    private List<ChunkPos> updateOrder = List.of();
    private final List<BlockEntity> dynamicCandidates = new ArrayList<>();
    private final MunEntityShadows entities = new MunEntityShadows();
    private final MunShadowProgram program = new MunShadowProgram();
    private final Cascade[] cascades = {new Cascade(), new Cascade(), new Cascade()};
    private @Nullable MunShadowTarget target;
    private @Nullable ClientLevel level;
    private @Nullable MunLightingProfile profile;
    private @Nullable BuildJob building;
    private Vec3 renderOrigin = Vec3.ZERO;
    private Vec3 anchor = Vec3.ZERO;
    private int originX = Integer.MIN_VALUE;
    private int originY;
    private int originZ = Integer.MIN_VALUE;
    private int cacheVertices;
    private int cacheRadius;
    private int farRadius;
    private int readyCascades;
    private long geometryRevision;
    private boolean meshesPending = true;
    private long lastChunkCheck = Long.MIN_VALUE;
    private long lastDynamicScan = Long.MIN_VALUE;

    void prepare(
        ClientLevel level,
        Vec3 anchor,
        Vec3 renderOrigin,
        MunSolarLighting solar,
        float partialTick,
        MunLightingProfile profile
    ) {
        if (this.level != level || this.profile != profile) {
            this.close();
            this.level = level;
            this.profile = profile;
            this.originY = level.getMinY();
        }
        this.program.validate();
        if (this.target == null) {
            this.target = new MunShadowTarget(profile);
        }
        this.anchor = anchor;
        this.renderOrigin = renderOrigin;
        this.farRadius = Math.max(profile.distance(), Minecraft.getInstance().options.getEffectiveRenderDistance() * 16);
        int radius = this.farRadius + profile.cacheRadius() - profile.distance();
        int x = (((int) Math.floor(anchor.x)) & ~15) - radius;
        int z = (((int) Math.floor(anchor.z)) & ~15) - radius;
        if (x != this.originX || z != this.originZ || radius != this.cacheRadius) {
            this.cacheRadius = radius;
            this.moveWindow(x, z);
        }
        this.updateMeshes(level, profile);
        this.refreshDynamic(level, profile);
        this.entities.refresh(level, anchor, renderOrigin, partialTick, profile, this.dynamicCandidates);
        int ground = level.getHeight(Heightmap.Types.WORLD_SURFACE, (int) Math.floor(anchor.x), (int) Math.floor(anchor.z));
        // 高空时仍以地面为投影中心，避免太阳斜射把窗口从脚下的地形移走。
        Vec3 center = new Vec3(anchor.x, ground, anchor.z);
        this.render(solar, center, profile, level.getGameTime());
        this.readyCascades = profile.cascades();
    }

    private void moveWindow(int x, int z) {
        this.meshesPending = true;
        this.lastDynamicScan = Long.MIN_VALUE;
        this.originX = x;
        this.originZ = z;
        this.chunks.values().removeIf(data -> {
            if (this.contains(data.chunk.getPos())) return false;
            this.cacheVertices -= data.vertices();
            this.geometryRevision++;
            data.close();
            return true;
        });
        if (this.building != null && !this.contains(this.building.chunk.getPos())) {
            this.building.close();
            this.building = null;
        }
        this.invalidated.removeIf(key -> !this.contains(ChunkPos.unpack(key)));
        this.denied.clear();
        List<ChunkPos> order = new ArrayList<>();
        int side = this.cacheRadius / 8;
        for (int dz = 0; dz < side; dz++) {
            for (int dx = 0; dx < side; dx++) order.add(new ChunkPos((x >> 4) + dx, (z >> 4) + dz));
        }
        order.sort(Comparator.comparingDouble(this::distance));
        this.updateOrder = order;
    }

    private double distance(ChunkPos pos) {
        double x = pos.getMiddleBlockX() - this.anchor.x;
        double z = pos.getMiddleBlockZ() - this.anchor.z;
        return x * x + z * z;
    }

    private void updateMeshes(ClientLevel level, MunLightingProfile profile) {
        if (!this.meshesPending && this.building == null && this.invalidated.isEmpty()) return;
        if (this.lastChunkCheck != level.getGameTime()) this.checkLoadedChunks(level);
        if (this.building != null && this.invalidated.contains(this.building.chunk.getPos().pack())) {
            this.building.close();
            this.building = null;
        }
        long deadline = System.nanoTime() + profile.buildBudgetNanos();
        do {
            if (this.building == null) {
                ChunkPos next = this.nextChunk(level);
                if (next == null) {
                    this.meshesPending = false;
                    this.invalidated.clear();
                    return;
                }
                LevelChunk chunk = level.getChunkSource().getChunk(next.x(), next.z(), ChunkStatus.FULL, false);
                if (chunk == null) return;
                this.invalidated.remove(next.pack());
                this.building = new BuildJob(chunk, level.getHeight(), profile.chunkVertices(), profile.translucentShadows());
            }
            if (this.building.step(level, this.originY)) {
                this.admit(this.building.finish(), profile);
                this.building.close();
                this.building = null;
            }
        } while (System.nanoTime() < deadline);
    }

    private void checkLoadedChunks(ClientLevel level) {
        this.lastChunkCheck = level.getGameTime();
        this.chunks.values().removeIf(data -> {
            if (level.getChunkSource().getChunk(data.chunk.getPos().x(), data.chunk.getPos().z(), ChunkStatus.FULL, false) == data.chunk) {
                return false;
            }
            this.cacheVertices -= data.vertices();
            this.geometryRevision++;
            data.close();
            this.lastDynamicScan = Long.MIN_VALUE;
            return true;
        });
        if (this.building != null && level.getChunkSource().getChunk(
            this.building.chunk.getPos().x(), this.building.chunk.getPos().z(), ChunkStatus.FULL, false
        ) != this.building.chunk) {
            this.building.close();
            this.building = null;
        }
    }

    @Nullable
    private ChunkPos nextChunk(ClientLevel level) {
        for (ChunkPos pos : this.updateOrder) {
            if (this.invalidated.contains(pos.pack())
                && level.getChunkSource().getChunk(pos.x(), pos.z(), ChunkStatus.FULL, false) != null) return pos;
        }
        for (ChunkPos pos : this.updateOrder) {
            if (this.denied.contains(pos.pack())) continue;
            if (!this.chunks.containsKey(pos.pack()) || this.invalidated.contains(pos.pack())) {
                if (level.getChunkSource().getChunk(pos.x(), pos.z(), ChunkStatus.FULL, false) != null) return pos;
            }
        }
        return null;
    }

    private void admit(ChunkMesh mesh, MunLightingProfile profile) {
        long key = mesh.chunk.getPos().pack();
        ChunkMesh old = this.chunks.get(key);
        int additional = mesh.vertices() - (old == null ? 0 : old.vertices());
        if (this.cacheVertices + additional > profile.cacheVertices()) {
            List<ChunkMesh> farthest = new ArrayList<>(this.chunks.values());
            farthest.sort(Comparator.comparingDouble((ChunkMesh value) -> this.distance(value.chunk.getPos())).reversed());
            for (ChunkMesh candidate : farthest) {
                if (this.distance(candidate.chunk.getPos()) <= this.distance(mesh.chunk.getPos())) break;
                this.chunks.remove(candidate.chunk.getPos().pack());
                this.denied.add(candidate.chunk.getPos().pack());
                this.cacheVertices -= candidate.vertices();
                this.geometryRevision++;
                candidate.close();
                if (this.cacheVertices + additional <= profile.cacheVertices()) break;
            }
        }
        if (this.cacheVertices + additional > profile.cacheVertices()) {
            this.denied.add(key);
            mesh.close();
            return;
        }
        if (old != null) old.close();
        this.chunks.put(key, mesh);
        this.geometryRevision++;
        this.cacheVertices += additional;
        this.lastDynamicScan = Long.MIN_VALUE;
    }

    private void refreshDynamic(ClientLevel level, MunLightingProfile profile) {
        if (this.lastDynamicScan == level.getGameTime()) return;
        this.lastDynamicScan = level.getGameTime();
        this.dynamicCandidates.clear();
        // 独立于静态网格的构建进度，避免基地尚未入缓存时漏掉机器。
        int radius = (profile.dynamicDistance() + 15) / 16;
        ChunkPos center = ChunkPos.containing(BlockPos.containing(this.anchor));
        for (int z = center.z() - radius; z <= center.z() + radius; z++) {
            for (int x = center.x() - radius; x <= center.x() + radius; x++) {
                LevelChunk chunk = level.getChunkSource().getChunk(x, z, ChunkStatus.FULL, false);
                if (chunk == null) continue;
                for (BlockEntity entity : chunk.getBlockEntities().values()) {
                    if (entity.isRemoved() || !entity.getType().isValid(entity.getBlockState())) continue;
                    if (Minecraft.getInstance().getBlockEntityRenderDispatcher().getRenderer(entity) == null) continue;
                    if (MunEntityShadows.distance(entity, this.anchor)
                        > profile.dynamicDistance() * profile.dynamicDistance()) continue;
                    this.dynamicCandidates.add(entity);
                }
            }
        }
    }

    private void render(MunSolarLighting solar, Vec3 center, MunLightingProfile profile, long gameTime) {
        MunShadowTarget target = this.target;
        if (target == null) {
            return;
        }
        Vec3 projectedCenter = solar.project(center);
        boolean select = false;
        boolean hasDynamic = this.hasDynamic();
        boolean dirty = false;
        for (int index = 0; index < profile.cascades(); index++) {
            Cascade cascade = this.cascades[index];
            cascade.span = (index == 2 ? this.farRadius : profile.radius(index)) * 2;
            cascade.rect = target.rect(index);
            int resolution = cascade.rect.size();
            if (resolution <= 0) {
                cascade.dirty = false;
                cascade.dynamicDirty = false;
                cascade.translucentDirty = false;
                continue;
            }
            boolean moved = cascade.projection.update(projectedCenter, this.renderOrigin, cascade.span, resolution);
            cascade.dirty = moved || !cascade.rendered
                || cascade.geometryRevision != this.geometryRevision
                || cascade.solarRevision != solar.shadowRevision();
            select |= cascade.dirty;
        }
        if (select) {
            this.selectMeshes(solar, profile);
        }
        for (int index = 0; index < profile.cascades(); index++) {
            Cascade cascade = this.cascades[index];
            if (cascade.rect.size() <= 0) {
                continue;
            }
            cascade.dynamicDirty = hasDynamic;
            cascade.translucentDirty = profile.translucentShadows() && (!cascade.translucentInitialized
                || (cascade.translucentMeshes.isEmpty() ? !cascade.translucentEmpty
                    : cascade.dirty || cascade.translucentTick != gameTime));
            dirty |= cascade.dirty || cascade.dynamicDirty || cascade.translucentDirty;
        }
        if (!dirty) {
            return;
        }
        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        GpuSampler sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
        GpuTextureView atlasView = Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.BLOCKS)
            .getTexture().textureView();
        for (int index = 0; index < profile.cascades(); index++) {
            Cascade cascade = this.cascades[index];
            MunShadowTarget.Rect rect = cascade.rect;
            if (rect.size() <= 0) {
                continue;
            }
            RenderPass.RenderArea area = new RenderPass.RenderArea(rect.x(), rect.y(), rect.size(), rect.size());
            if (cascade.dirty) {
                this.program.uploadGlobal(encoder, solar, cascade.span, rect.size());
                RenderPassDescriptor.Builder builder = RenderPassDescriptor.builder(
                    () -> "Mun static shadow",
                    RenderPassLayouts.DEPTH_ONLY
                );
                builder.withAttachment(target.staticDepthView(), 1.0F);
                RenderPassDescriptor descriptor = builder.build(area);
                try (RenderPass pass = encoder.createRenderPass(descriptor)) {
                    pass.setViewport(rect.x(), rect.y(), rect.size(), rect.size());
                    pass.setPipeline(this.program.opaquePipeline(pass));
                    pass.setUniform("MunShadowGlobal", this.program.globalUniforms());
                    pass.setUniform("Sampler0", atlasView, sampler);
                    for (ChunkMesh chunk : cascade.opaqueMeshes) {
                        if (chunk.mesh == null) {
                            continue;
                        }
                        Vec3 origin = new Vec3(
                            chunk.chunk.getPos().getMinBlockX(),
                            this.originY,
                            chunk.chunk.getPos().getMinBlockZ()
                        );
                        this.program.pushChunk(pass, origin, cascade.projection.offset(origin));
                        chunk.mesh.draw(pass);
                    }
                    if (profile.translucentShadows() && !cascade.translucentMeshes.isEmpty()) {
                        pass.setPipeline(this.program.translucentOpaquePipeline(pass));
                        pass.setUniform("MunShadowGlobal", this.program.globalUniforms());
                        pass.setUniform("Sampler0", atlasView, sampler);
                        for (ChunkMesh chunk : cascade.translucentMeshes) {
                            if (chunk.translucent == null) {
                                continue;
                            }
                            Vec3 origin = new Vec3(
                                chunk.chunk.getPos().getMinBlockX(),
                                this.originY,
                                chunk.chunk.getPos().getMinBlockZ()
                            );
                            this.program.pushChunk(pass, origin, cascade.projection.offset(origin));
                            chunk.translucent.draw(pass);
                        }
                    }
                }
                cascade.rendered = true;
                cascade.geometryRevision = this.geometryRevision;
                cascade.solarRevision = solar.shadowRevision();
            }
            if (cascade.dynamicDirty) {
                encoder.copyTextureToTexture(
                    target.staticDepth(),
                    target.dynamicDepth(),
                    0,
                    rect.x(),
                    rect.y(),
                    rect.x(),
                    rect.y(),
                    rect.size(),
                    rect.size()
                );
                this.program.uploadGlobal(encoder, solar, cascade.span, rect.size());
                RenderPassDescriptor.Builder builder = RenderPassDescriptor.builder(
                    () -> "Mun dynamic shadow",
                    RenderPassLayouts.DEPTH_ONLY
                );
                builder.withAttachment(target.dynamicDepthView());
                RenderPassDescriptor descriptor = builder.build(area);
                try (RenderPass pass = encoder.createRenderPass(descriptor)) {
                    pass.setViewport(rect.x(), rect.y(), rect.size(), rect.size());
                    pass.setPipeline(this.program.opaquePipeline(pass));
                    pass.setUniform("MunShadowGlobal", this.program.globalUniforms());
                    this.program.pushChunk(pass, this.renderOrigin, cascade.projection.offset(this.renderOrigin));
                    this.entities.draw(pass, sampler);
                }
            }
            if (cascade.translucentDirty) {
                target.ensureTranslucent(this.program, encoder);
                if (!cascade.translucentMeshes.isEmpty()) {
                    this.program.uploadGlobal(encoder, solar, cascade.span, rect.size());
                }
                RenderPassDescriptor.Builder builder = RenderPassDescriptor.builder(
                    () -> "Mun translucent shadow",
                    MunShadowProgram.TRANSLUCENT_LAYOUT
                );
                builder.withAttachment(target.translucentColorView());
                builder.withAttachment(target.translucentDepthView(), 1.0F);
                RenderPassDescriptor descriptor = builder.build(area);
                try (RenderPass pass = encoder.createRenderPass(descriptor)) {
                    pass.setViewport(rect.x(), rect.y(), rect.size(), rect.size());
                    pass.setPipeline(this.program.translucentClearPipeline(pass));
                    pass.draw(3, 1, 0, 0);
                    if (!cascade.translucentMeshes.isEmpty()) {
                        pass.setPipeline(this.program.translucentPipeline(pass));
                        pass.setUniform("MunShadowGlobal", this.program.globalUniforms());
                        pass.setUniform("Sampler0", atlasView, sampler);
                        for (ChunkMesh chunk : cascade.translucentMeshes) {
                            if (chunk.translucent == null) {
                                continue;
                            }
                            Vec3 origin = new Vec3(
                                chunk.chunk.getPos().getMinBlockX(),
                                this.originY,
                                chunk.chunk.getPos().getMinBlockZ()
                            );
                            this.program.pushChunk(pass, origin, cascade.projection.offset(origin));
                            chunk.translucent.draw(pass);
                        }
                    }
                }
                cascade.translucentInitialized = true;
                cascade.translucentTick = gameTime;
                cascade.translucentEmpty = cascade.translucentMeshes.isEmpty();
            }
        }
    }

    private void selectMeshes(MunSolarLighting solar, MunLightingProfile profile) {
        for (int index = 0; index < profile.cascades(); index++) {
            Cascade cascade = this.cascades[index];
            if (!cascade.dirty) {
                continue;
            }
            cascade.opaqueMeshes.clear();
            cascade.translucentMeshes.clear();
        }
        for (ChunkMesh chunk : this.chunks.values()) {
            Vec3 origin = new Vec3(chunk.chunk.getPos().getMinBlockX(), this.originY, chunk.chunk.getPos().getMinBlockZ());
            AABB opaque = chunk.mesh == null ? null : solar.projectBounds(chunk.mesh.bounds().move(origin));
            AABB translucent = chunk.translucent == null ? null : solar.projectBounds(chunk.translucent.bounds().move(origin));
            for (int index = 0; index < profile.cascades(); index++) {
                Cascade cascade = this.cascades[index];
                if (!cascade.dirty) {
                    continue;
                }
                if (opaque != null && cascade.projection.intersects(opaque)) {
                    cascade.opaqueMeshes.add(chunk);
                }
                if (translucent != null && cascade.projection.intersects(translucent)) {
                    cascade.translucentMeshes.add(chunk);
                }
            }
        }
    }

    private boolean hasDynamic() {
        return !this.entities.isEmpty();
    }

    public void blockChanged(ClientLevel level, BlockPos pos, BlockState previous, BlockState state) {
        if (this.level != level) {
            return;
        }
        if (MunShadowMesh.fullCube(previous, level, pos) && MunShadowMesh.fullCube(state, level, pos)) {
            return;
        }
        this.chunkChanged(ChunkPos.containing(pos));
    }

    public void chunkChanged(ChunkPos pos) {
        if (this.level != null && this.contains(pos)) {
            this.meshesPending = true;
            this.lastChunkCheck = Long.MIN_VALUE;
            this.lastDynamicScan = Long.MIN_VALUE;
            this.invalidated.add(pos.pack());
            this.denied.remove(pos.pack());
        }
    }

    private boolean contains(ChunkPos pos) {
        int x = pos.getMinBlockX() - this.originX;
        int z = pos.getMinBlockZ() - this.originZ;
        return this.profile != null && x >= 0 && x < this.cacheRadius * 2 && z >= 0 && z < this.cacheRadius * 2;
    }

    public int count() {
        return this.readyCascades;
    }

    long geometryRevision() {
        return this.geometryRevision;
    }

    GpuTextureView depthAtlasView(CommandEncoder encoder) {
        if (this.target == null) {
            throw new IllegalStateException("Mun shadow target not initialized");
        }
        return this.hasDynamic() ? this.target.dynamicDepthView() : this.target.staticDepthView();
    }

    GpuTextureView translucentAtlasView(CommandEncoder encoder) {
        if (this.target == null) {
            throw new IllegalStateException("Mun shadow target not initialized");
        }
        if (this.profile != null && this.profile.translucentShadows()) {
            this.target.ensureTranslucent(this.program, encoder);
            return this.target.translucentColorView();
        }
        return this.target.dummyTranslucentView(this.program, encoder);
    }

    MunShadowTarget.Rect rect(int index) {
        return this.target == null ? MunShadowTarget.Rect.EMPTY : this.target.rect(index);
    }

    public Matrix4f matrix(int index) {
        return this.cascades[index].projection.matrix();
    }

    public float span(int index) {
        return this.cascades[index].span;
    }

    @Override
    public void close() {
        for (Cascade cascade : this.cascades) {
            cascade.rect = MunShadowTarget.Rect.EMPTY;
            cascade.rendered = false;
            cascade.translucentInitialized = false;
            cascade.translucentEmpty = true;
            cascade.opaqueMeshes.clear();
            cascade.translucentMeshes.clear();
        }
        if (this.target != null) {
            this.target.close();
        }
        this.target = null;
        this.program.close();
        if (this.building != null) {
            this.building.close();
        }
        this.building = null;
        this.entities.close();
        this.chunks.values().forEach(ChunkMesh::close);
        this.chunks.clear();
        this.invalidated.clear();
        this.denied.clear();
        this.updateOrder = List.of();
        this.level = null;
        this.profile = null;
        this.originX = Integer.MIN_VALUE;
        this.originZ = Integer.MIN_VALUE;
        this.cacheVertices = 0;
        this.cacheRadius = 0;
        this.farRadius = 0;
        this.readyCascades = 0;
        this.meshesPending = true;
        this.lastChunkCheck = Long.MIN_VALUE;
        this.lastDynamicScan = Long.MIN_VALUE;
        this.dynamicCandidates.clear();
        MunShadowMesh.clearCaches();
    }

    private static final class Cascade {
        private final MunShadowProjection projection = new MunShadowProjection();
        private final List<ChunkMesh> opaqueMeshes = new ArrayList<>();
        private final List<ChunkMesh> translucentMeshes = new ArrayList<>();
        private MunShadowTarget.Rect rect = MunShadowTarget.Rect.EMPTY;
        private float span;
        private long geometryRevision;
        private long solarRevision;
        private boolean rendered;
        private boolean dirty;
        private boolean dynamicDirty;
        private boolean translucentDirty;
        private boolean translucentInitialized;
        private boolean translucentEmpty = true;
        private long translucentTick;
    }

    private record ChunkMesh(LevelChunk chunk, @Nullable MunShadowMesh mesh, @Nullable MunShadowMesh translucent) implements AutoCloseable {
        int vertices() {
            return (this.mesh == null ? 0 : this.mesh.vertexCount()) + (this.translucent == null ? 0 : this.translucent.vertexCount());
        }

        @Override
        public void close() {
            if (this.mesh != null) this.mesh.close();
            if (this.translucent != null) this.translucent.close();
        }
    }

    private static final class BuildJob implements AutoCloseable {
        private final LevelChunk chunk;
        private final int height;
        private final int limit;
        private final boolean translucentShadows;
        private final int[] columns;
        private final List<BlockPos> models = new ArrayList<>();
        private final List<BlockPos> translucentModels = new ArrayList<>();
        private final List<BlockPos> fluids = new ArrayList<>();
        private int section;
        private int meshSlice;
        private int model;
        private int translucentModel;
        private int fluid;
        private MunShadowMesh.@Nullable Builder builder;
        private MunShadowMesh.@Nullable Builder translucentBuilder;

        private BuildJob(LevelChunk chunk, int height, int limit, boolean translucentShadows) {
            this.chunk = chunk;
            this.height = height;
            this.limit = limit;
            this.translucentShadows = translucentShadows;
            this.columns = new int[((height + 31) / 32) * 256];
        }

        boolean step(ClientLevel level, int originY) {
            if (this.section < this.chunk.getSections().length) {
                this.scan(level, originY, this.section++);
                return false;
            }
            if (this.builder == null) {
                this.builder = new MunShadowMesh.Builder(this.limit);
            }
            if (!this.builder.columns(this.columns, this.height, this.meshSlice++)) {
                return false;
            }
            if (this.model < this.models.size() && !this.builder.full()) {
                BlockPos pos = this.models.get(this.model++);
                BlockState state = level.getBlockState(pos);
                Vec3 offset = state.getOffset(pos).add(pos.getX() & 15, pos.getY() - originY, pos.getZ() & 15);
                this.builder.model(Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(state), state, pos, offset,
                    state.getLightDampening() >= 15, level, false);
                return false;
            }
            if (!this.translucentShadows || this.builder.full()) return true;
            if (this.translucentBuilder == null) this.translucentBuilder = new MunShadowMesh.Builder(this.builder.remainingVertices());
            if (this.translucentBuilder.full()) return true;
            if (this.translucentModel >= this.translucentModels.size()) {
                if (this.fluid >= this.fluids.size()) return true;
                BlockPos pos = this.fluids.get(this.fluid++);
                this.translucentBuilder.fluid(level, level.getBlockState(pos), pos, originY);
                return false;
            }
            BlockPos pos = this.translucentModels.get(this.translucentModel++);
            BlockState state = level.getBlockState(pos);
            Vec3 offset = state.getOffset(pos).add(pos.getX() & 15, pos.getY() - originY, pos.getZ() & 15);
            this.translucentBuilder.model(Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(state),
                state, pos, offset, false, level, true);
            return false;
        }

        private void scan(ClientLevel level, int originY, int index) {
            LevelChunkSection section = this.chunk.getSections()[index];
            if (section.hasOnlyAir()) return;
            if (!section.getStates().maybeHas(state -> !MunShadowMesh.fullCube(state, level, BlockPos.ZERO))) {
                int mask = 0xFFFF << ((index & 1) * 16);
                for (int column = 0; column < 256; column++) this.columns[(index >> 1) * 256 + column] |= mask;
                return;
            }
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            for (int y = 0; y < 16; y++) {
                int localY = index * 16 + y;
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        BlockState state = section.getBlockState(x, y, z);
                        if (state.isAir()) continue;
                        pos.set(this.chunk.getPos().getMinBlockX() + x, originY + localY, this.chunk.getPos().getMinBlockZ() + z);
                        if (this.translucentShadows) {
                            if (!state.getFluidState().isEmpty() && this.fluids.size() < this.limit / 64) this.fluids.add(pos.immutable());
                            if (MunShadowMesh.translucent(state, level, pos)) {
                                if (this.translucentModels.size() < this.limit / 64) this.translucentModels.add(pos.immutable());
                                continue;
                            }
                        }
                        if (!MunShadowMesh.castsShadow(state, level, pos)) continue;
                        if (MunShadowMesh.fullCube(state, level, pos)) {
                            this.columns[(localY >> 5) * 256 + z * 16 + x] |= 1 << (localY & 31);
                        } else if (state.getRenderShape() == RenderShape.MODEL && this.models.size() < this.limit / 64) {
                            this.models.add(pos.immutable());
                        }
                    }
                }
            }
        }

        ChunkMesh finish() {
            return new ChunkMesh(this.chunk, this.builder == null ? null : this.builder.finish(),
                this.translucentBuilder == null ? null : this.translucentBuilder.finish());
        }

        @Override
        public void close() {
            if (this.builder != null) this.builder.close();
            if (this.translucentBuilder != null) this.translucentBuilder.close();
        }
    }
}
