package dev.dubhe.anvilcraft.api.heat;

import dev.anvilcraft.lib.v2.heat.HeatNetwork;
import dev.anvilcraft.lib.v2.util.Util;
import dev.dubhe.anvilcraft.api.power.PowerGrid;
import dev.dubhe.anvilcraft.block.entity.heatable.HeatableBlockEntity;
import dev.dubhe.anvilcraft.init.block.ModBlockTags;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** 按世界维护砧艺的热网，负责方块升降温和剩余加热时间。 */
public class HeaterManager {
    private static final Map<Level, HeaterManager> INSTANCES = new HashMap<>();

    private final Level level;
    private final HeatNetwork<HeatTierLine.Point> network = new HeatNetwork<>(HeatTierLine.Point::merge);

    public static HeaterManager getInstance(Level level) {
        if (level.isClientSide()) {
            return new HeaterManager(level);
        }
        return INSTANCES.computeIfAbsent(level, HeaterManager::new);
    }

    public HeaterManager(Level level) {
        this.level = level;
    }

    public static void addHeatableBlock(BlockPos pos, Level level) {
        if (!level.isClientSide()) {
            getInstance(level).network.track(pos);
        }
    }

    public static void addProducer(BlockPos pos, Level level, HeaterInfo<?> info) {
        if (!level.isClientSide()) {
            getInstance(level).network.add(pos, info);
        }
    }

    public static void removeProducer(BlockPos pos, Level level, HeaterInfo<?> info) {
        if (level.isClientSide()) {
            return;
        }
        @Nullable HeaterManager manager = INSTANCES.get(level);
        if (manager != null) {
            manager.network.remove(pos, info);
        }
    }

    /** 卸载时解除热网对世界和方块的引用，迟到的注销不会重新创建热网。 */
    public static void remove(Level level) {
        @Nullable HeaterManager manager = INSTANCES.remove(level);
        if (manager != null) {
            manager.network.clear();
        }
    }

    public static void clear() {
        INSTANCES.values().forEach(manager -> manager.network.clear());
        INSTANCES.clear();
    }

    public static void tickAll() {
        for (HeaterManager manager : List.copyOf(INSTANCES.values())) {
            Level level = manager.level;
            if (level.getGameTime() % PowerGrid.gridInterval() != 0) {
                continue;
            }
            if (level.tickRateManager().isFrozen() && !level.tickRateManager().isSteppingForward()) {
                continue;
            }
            manager.tick();
        }
    }

    public void tick() {
        this.network.tick(this.level, (pos, point) -> {
            BlockState state = this.level.getBlockState(pos);
            if (!state.is(ModBlockTags.HEATABLE_BLOCKS)) {
                return false;
            }
            this.tickHeatableBlock(pos, state, point);
            return true;
        });
    }

    private void tickHeatableBlock(BlockPos pos, BlockState heatableState, HeatTierLine.@Nullable Point point) {
        @Nullable HeatableBlockEntity heatable = Util.castSafely(this.level.getBlockEntity(pos), HeatableBlockEntity.class).orElse(null);
        Optional<Identifier> idOp = HeatRecorder.getId(this.level, pos, heatableState);
        if (idOp.isEmpty()) {
            return;
        }
        HeatTier tier = HeatRecorder.getTier(this.level, pos, heatableState)
            .orElseThrow(() -> new IllegalStateException("Unexpected non tier heatable block!"));
        HeatTier tierDelta = Optional.ofNullable(point).map(HeatTierLine.Point::tier).orElse(tier);
        int durationDelta = Optional.ofNullable(point).map(HeatTierLine.Point::duration).orElse(0);
        if (tierDelta.compareTo(tier) > 0) {
            Optional<Block> deltaBlockOp = HeatRecorder.getHeatableBlock(idOp.get(), tierDelta);
            if (deltaBlockOp.isEmpty()) {
                return;
            }
            Block deltaBlock = deltaBlockOp.get();
            this.level.setBlock(pos, deltaBlock.defaultBlockState(), Block.UPDATE_CLIENTS);
            if (!(deltaBlock instanceof EntityBlock deltaEntityBlock)) {
                return;
            }
            @Nullable BlockEntity deltaBlockEntity = deltaEntityBlock.newBlockEntity(pos, deltaBlock.defaultBlockState());
            if (!(deltaBlockEntity instanceof HeatableBlockEntity heatableEntity)) {
                return;
            }
            this.level.setBlockEntity(heatableEntity);
            this.level.updateNeighbourForOutputSignal(pos, deltaBlock);
            heatable = heatableEntity;
        } else if (tierDelta.compareTo(tier) < 0) {
            durationDelta = 0;
        }
        if (heatable == null) {
            return;
        }

        if (durationDelta == 0) {
            heatable.addDuration(-1);
        } else {
            heatable.addDurationInTick(durationDelta);
        }

        if (heatable.getDuration() <= 0) {
            Optional<BlockState> prevTierOp = heatable.getPrevTier(this.level, pos);
            if (prevTierOp.isEmpty()) {
                return;
            }
            BlockState prevState = prevTierOp.get();
            this.level.setBlock(pos, prevState, Block.UPDATE_CLIENTS);
            if (!(prevState.getBlock() instanceof EntityBlock)) {
                return;
            }
            @Nullable BlockEntity tierEntity = this.level.getBlockEntity(pos);
            if (!(tierEntity instanceof HeatableBlockEntity heatableEntity)) {
                return;
            }
            heatableEntity.addDuration(10);
            this.level.setBlockEntity(heatableEntity);
            this.level.updateNeighbourForOutputSignal(pos, prevState.getBlock());
        }
    }
}
