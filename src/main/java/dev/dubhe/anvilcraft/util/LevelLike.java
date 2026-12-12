package dev.dubhe.anvilcraft.util;

import dev.dubhe.anvilcraft.building.BlueprintBlockConfiguration;
import dev.dubhe.anvilcraft.building.BlueprintBlockEntities;
import dev.dubhe.anvilcraft.building.BlueprintMultiblocks;
import dev.dubhe.anvilcraft.building.BlueprintPlacement;
import dev.dubhe.anvilcraft.building.BuildingEntityTransform;
import dev.dubhe.anvilcraft.building.EntityBuildAdapters;
import dev.dubhe.anvilcraft.building.StructureSnapshot;
import lombok.Getter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

public class LevelLike implements BlockAndTintGetter {
    @Getter
    private long revision;
    private final Map<BlockPos, BlockState> blocks = new HashMap<>();
    private final Map<BlockPos, BlockEntity> blockEntities = new HashMap<>();
    private final Map<BlockPos, CompoundTag> blockEntityData = new HashMap<>();
    private final ClientLevel parent;
    @Getter
    private final List<Entity> entities = new ArrayList<>();
    private final Set<BlockPos> alwaysRendered = new HashSet<>();

    @Getter
    private int currentVisibleLayer = 0;

    @Getter
    private boolean allLayersVisible = true;

    public LevelLike(ClientLevel parent) {
        this.parent = parent;
    }

    public void addBlueprint(StructureSnapshot snapshot, BlueprintPlacement placement) {
        this.revision++;
        BlockPos sourceOrigin = BlueprintBlockConfiguration.sourceOrigin(snapshot);
        for (var block : BlueprintMultiblocks.expand(snapshot, placement, -1)) {
            var data = block.nbt().map(tag -> {
                var transformed = tag.copy();
                BlueprintBlockConfiguration.transform(transformed, placement, sourceOrigin);
                return transformed;
            }).orElse(null);
            this.alwaysRendered.remove(block.pos());
            this.storeBlockEntityData(block.pos(), data);
            BlockEntity entity = BlueprintBlockEntities.create(this.parent, block.pos(), block.state(), data);
            this.blocks.put(block.pos().immutable(), block.state());
            this.blockEntities.remove(block.pos());
            if (entity != null) this.blockEntities.put(block.pos().immutable(), entity);
        }
        for (var entry : snapshot.entities()) {
            EntityBuildAdapters.create(BuildingEntityTransform.transform(entry, placement), this.parent)
                .filter(entity -> !EntityBuildAdapters.isTransient(entity)).ifPresent(this.entities::add);
        }
    }

    public AABB getRenderBounds() {
        AABB bounds = new AABB(BlockPos.ZERO);
        for (BlockPos pos : this.blocks.keySet()) bounds = bounds.minmax(new AABB(pos));
        for (Entity entity : this.entities) bounds = bounds.minmax(entity.getBoundingBox());
        return bounds;
    }

    public Optional<BlockPos> getMinPos() {
        int minX = Integer.MAX_VALUE;
        int minY = Integer.MAX_VALUE;
        int minZ = Integer.MAX_VALUE;
        boolean hasAny = false;
        for (BlockPos pos : this.blocks.keySet()) {
            hasAny = true;
            minX = Math.min(minX, pos.getX());
            minY = Math.min(minY, pos.getY());
            minZ = Math.min(minZ, pos.getZ());
        }
        for (BlockPos pos : this.blockEntities.keySet()) {
            hasAny = true;
            minX = Math.min(minX, pos.getX());
            minY = Math.min(minY, pos.getY());
            minZ = Math.min(minZ, pos.getZ());
        }
        return hasAny ? Optional.of(new BlockPos(minX, minY, minZ)) : Optional.empty();
    }

    public Optional<BlockPos> getMaxPos() {
        int maxX = Integer.MIN_VALUE;
        int maxY = Integer.MIN_VALUE;
        int maxZ = Integer.MIN_VALUE;
        boolean hasAny = false;
        for (BlockPos pos : this.blocks.keySet()) {
            hasAny = true;
            maxX = Math.max(maxX, pos.getX());
            maxY = Math.max(maxY, pos.getY());
            maxZ = Math.max(maxZ, pos.getZ());
        }
        for (BlockPos pos : this.blockEntities.keySet()) {
            hasAny = true;
            maxX = Math.max(maxX, pos.getX());
            maxY = Math.max(maxY, pos.getY());
            maxZ = Math.max(maxZ, pos.getZ());
        }
        return hasAny ? Optional.of(new BlockPos(maxX, maxY, maxZ)) : Optional.empty();
    }

    public int horizontalSize() {
        if (this.blocks.isEmpty()) {
            return 0;
        }
        BlockPos min = this.getMinPos().orElseThrow();
        BlockPos max = this.getMaxPos().orElseThrow();
        int width = Math.max(0, max.getX()) - Math.min(0, min.getX()) + 1;
        int depth = Math.max(0, max.getZ()) - Math.min(0, min.getZ()) + 1;
        return Math.max(width, depth);
    }

    public int verticalSize() {
        return this.blocks.isEmpty() ? 0 : this.lastLayer() - this.firstLayer() + 1;
    }

    private int firstLayer() {
        return Math.min(0, this.getMinPos().orElse(BlockPos.ZERO).getY());
    }

    private int lastLayer() {
        return Math.max(0, this.getMaxPos().orElse(BlockPos.ZERO).getY());
    }

    @Override
    public @Nullable BlockEntity getBlockEntity(BlockPos blockPos) {
        return this.isVisible(blockPos) ? this.blockEntities.get(blockPos) : null;
    }

    public void setBlockState(BlockPos pos, BlockState state) {
        // 扫描器会复用可变坐标，作为索引的键必须固定在当前格。
        BlockPos key = pos.immutable();
        this.revision++;
        this.blockEntities.remove(key);
        this.blockEntityData.remove(key);
        this.alwaysRendered.remove(key);
        this.blocks.put(key, state);
        if (state.getBlock() instanceof EntityBlock entityBlock) {
            @Nullable BlockEntity blockEntity = entityBlock.newBlockEntity(key, state);
            if (blockEntity == null || Minecraft.getInstance().getBlockEntityRenderDispatcher().getRenderer(blockEntity) == null) {
                return;
            }
            blockEntity.setLevel(this.parent);
            this.blockEntities.put(key, blockEntity);
        }
    }

    public void setBlockState(BlockPos pos, BlockState state, @Nullable CompoundTag data) {
        this.setBlockState(pos, state);
        if (data != null) {
            this.storeBlockEntityData(pos, data);
            BlockEntity entity = BlueprintBlockEntities.create(this.parent, pos, state, data.copy());
            if (entity != null) {
                this.blockEntities.put(pos.immutable(), entity);
            }
        }
    }

    /** 原始配置用于只读 GUI，避免渲染方块实体的加载回调改写数据。 */
    public @Nullable CompoundTag getBlockEntityData(BlockPos pos) {
        if (!this.isVisible(pos)) {
            return null;
        }
        @Nullable CompoundTag data = this.blockEntityData.get(pos);
        return data == null ? null : data.copy();
    }

    private void storeBlockEntityData(BlockPos pos, @Nullable CompoundTag data) {
        this.blockEntityData.remove(pos);
        if (data != null) {
            CompoundTag copy = data.copy();
            copy.putInt("x", pos.getX());
            copy.putInt("y", pos.getY());
            copy.putInt("z", pos.getZ());
            this.blockEntityData.put(pos.immutable(), copy);
        }
    }

    public void setCurrentVisibleLayer(int layer) {
        if (this.currentVisibleLayer != layer) {
            this.currentVisibleLayer = layer;
            this.revision++;
        }
    }

    public void setAllLayersVisible(boolean visible) {
        if (this.allLayersVisible != visible) {
            this.allLayersVisible = visible;
            this.revision++;
        }
    }

    public void setBlockStateAlwaysRender(BlockPos pos, BlockState state) {
        this.setBlockState(pos, state);
        this.alwaysRendered.add(pos.immutable());
    }

    private boolean isVisible(BlockPos pos) {
        return this.allLayersVisible || this.alwaysRendered.contains(pos) || pos.getY() == this.currentVisibleLayer;
    }

    @Override
    public BlockState getBlockState(BlockPos pos) {
        if (!this.isVisible(pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return this.blocks.getOrDefault(pos, Blocks.AIR.defaultBlockState());
    }

    @Override
    public FluidState getFluidState(BlockPos blockPos) {
        return this.getBlockState(blockPos).getFluidState();
    }

    // @Override
    // public float getShade(Direction direction, boolean b) {
    //     boolean flag = parent.effects().constantAmbientLight();
    //     if (!b) {
    //         return flag ? 0.9F : 1.0F;
    //     } else {
    //         return switch (direction) {
    //             case DOWN -> flag ? 0.9F : 0.5F;
    //             case UP -> flag ? 0.9F : 1.0F;
    //             case NORTH, SOUTH -> 0.8F;
    //             case WEST, EAST -> 0.6F;
    //         };
    //     }
    // }

    @Override
    public LevelLightEngine getLightEngine() {
        return LevelLightEngine.EMPTY;
    }

    // @Override
    // public int getBlockTint(BlockPos blockPos, ColorResolver colorResolver) {
    //     var plains = parent.registryAccess().registryOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS);
    //     return colorResolver.getColor(plains, blockPos.getX(), blockPos.getZ());
    // }

    @Override
    public int getHeight() {
        return 256;
    }

    @Override
    public int getMinY() {
        return -63;
    }

    @Override
    public int getBrightness(LightLayer type, BlockPos pos) {
        return 14;
    }

    @Override
    public int getRawBrightness(BlockPos pos, int amount) {
        return 14 - amount;
    }

    public void nextLayer() {
        this.setCurrentVisibleLayer(this.currentVisibleLayer >= this.lastLayer() ? this.firstLayer() : this.currentVisibleLayer + 1);
    }

    public void previousLayer() {
        this.setCurrentVisibleLayer(this.currentVisibleLayer <= this.firstLayer() ? this.lastLayer() : this.currentVisibleLayer - 1);
    }

    @Override
    public CardinalLighting cardinalLighting() {
        return CardinalLighting.DEFAULT;
    }

    @Override
    public int getBlockTint(BlockPos pos, ColorResolver color) {
        Biome value = Objects.requireNonNull(
            this.parent.registryAccess().lookupOrThrow(Registries.BIOME).getValue(Biomes.PLAINS)
        );
        return color.getColor(value, pos.getX(), pos.getZ());
    }

    public static class AirLevelLike extends LevelLike {

        public AirLevelLike(ClientLevel parent) {
            super(parent);
        }

        @Override
        public BlockState getBlockState(BlockPos pos) {
            return Blocks.AIR.defaultBlockState();
        }

        @Override
        public FluidState getFluidState(BlockPos blockPos) {
            return Fluids.EMPTY.defaultFluidState();
        }
    }
}
