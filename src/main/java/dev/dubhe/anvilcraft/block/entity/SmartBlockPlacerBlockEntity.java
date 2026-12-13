
package dev.dubhe.anvilcraft.block.entity;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.api.block.BlockPlacementRules;
import dev.dubhe.anvilcraft.api.event.SmartBlockPlacerFindPointerEvent;
import dev.dubhe.anvilcraft.api.item.IDiskCloneable;
import dev.dubhe.anvilcraft.api.itemhandler.IItemHandlerHolder;
import dev.dubhe.anvilcraft.api.pointer.ITargetPointer;
import dev.dubhe.anvilcraft.api.power.IPowerConsumer;
import dev.dubhe.anvilcraft.api.power.PowerGrid;
import dev.dubhe.anvilcraft.block.LensBlock;
import dev.dubhe.anvilcraft.block.SmartBlockPlacerBlock;
import dev.dubhe.anvilcraft.block.UseItemOnBlock;
import dev.dubhe.anvilcraft.block.placement.BlueprintMaterialBudget;
import dev.dubhe.anvilcraft.building.BlueprintMultiblocks;
import dev.dubhe.anvilcraft.building.PlacerGrid;
import dev.dubhe.anvilcraft.init.ModMenuTypes;
import dev.dubhe.anvilcraft.init.ModTargetPointers;
import dev.dubhe.anvilcraft.init.block.ModBlockEntities;
import dev.dubhe.anvilcraft.init.item.ModComponents;
import dev.dubhe.anvilcraft.init.item.ModItems;
import dev.dubhe.anvilcraft.inventory.SmartBlockPlacerMenu;
import dev.dubhe.anvilcraft.item.property.component.StructureDiskData;
import dev.dubhe.anvilcraft.util.AabbUtil;
import dev.dubhe.anvilcraft.util.BlockPlacementUtil;
import dev.dubhe.anvilcraft.util.BlockPlacementUtil.MultiblockPart;
import dev.dubhe.anvilcraft.util.BlockStateAndEntity;
import dev.dubhe.anvilcraft.util.StructureLoadUtil;
import dev.dubhe.anvilcraft.util.TriggerUtil;
import lombok.Getter;
import lombok.Setter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;

@Getter
@Setter
public class SmartBlockPlacerBlockEntity extends BlockEntity implements IPowerConsumer, MenuProvider, IDiskCloneable, IItemHandlerHolder {
    public static final int POSITION_GRID_SIZE = PlacerGrid.SIZE;
    public static final int POSITIONS_PER_LAYER = POSITION_GRID_SIZE * POSITION_GRID_SIZE;
    public static final int POSITION_COUNT = POSITION_GRID_SIZE * POSITIONS_PER_LAYER;
    private static final int POSITION_GRID_RADIUS = POSITION_GRID_SIZE / 2;
    private static final int POSITION_DISTANCE = 4;
    private static final int DEFAULT_PLACEMENT_INTERVAL = 20;
    // 一个放置周期内 PREPARE / EXTEND 的时长占比，剩下部分给 RESET
    private static final float PREPARE_FRACTION = 0.3f;
    private static final float EXTEND_FRACTION = 0.4f;

    private @Nullable PowerGrid grid;

    private OperationMode operation = OperationMode.PICKUP;
    private TargetMode target = TargetMode.POSITION;
    private BlueprintPlacementMode placement = BlueprintPlacementMode.SKIP;
    private ExecutionPhase phase = ExecutionPhase.IDLE;
    /**
     * 当前阶段的执行进度；<br>
     * 取值范围为 0 到 1
     */
    private float phaseProgress = 0.0F;
    /**
     * 当前阶段已经过的 tick 数；<br>
     * 阶段完成用整数 tick 判定，避免浮点累加误差让周期多出一 tick
     */
    private int phaseElapsedTicks = 0;
    /**
     * 一次放置动画的总时长（tick），服务端每 tick 与配置对齐后同步给客户端
     */
    private int animationTicks = DEFAULT_PLACEMENT_INTERVAL;
    private @Nullable ITargetPointer pointer;
    private int selectedLayer;
    private int selectionRevision;
    private int currentPlacementIndex;
    private final boolean[] layerPositions = new boolean[POSITION_COUNT];
    private StructureBlueprint blueprint = StructureBlueprint.empty();
    private @Nullable Either<ItemStack, BlockState> missingBlock;
    private @Nullable Either<ItemStack, BlockStateAndEntity> currentHeldBlock;
    private boolean loadingBlueprintInventory;
    /**
     * 穿梭（乒乓效应）进度：记录邻居放置器预期把方块搬回的位置，搬回时触发进度。<br>
     * 瞬态字段，不写入 NBT。
     */
    private @Nullable BlockPos expectedShuttleTarget;

    private final ItemStackHandler blueprintItemHandler = new ItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            if (slot != 0 || !stack.is(ModItems.STRUCTURE_DISK.get())) {
                return false;
            }
            StructureDiskData data = stack.get(ModComponents.STRUCTURE_DISK_DATA);
            Level level = SmartBlockPlacerBlockEntity.this.level;
            // 客户端可能尚未收到预览，实际插入由服务端读取磁盘确认。
            return data != null && StructureLoadUtil.fitsPlacer(level, data).orElse(level != null && level.isClientSide());
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        protected void onContentsChanged(int slot) {
            super.onContentsChanged(slot);
            if (SmartBlockPlacerBlockEntity.this.loadingBlueprintInventory) {
                return;
            }
            // 客户端状态一律由服务端的方块更新包同步，本地重算会把刚同步到的
            // missingBlock 等字段清空：打开界面时 initializeContents 会逐个
            // slot.set(...)，进而触发本方法。首次放入磁盘后服务端还会再发一次
            // 更新因而看似正常，重开界面则不会，导致缺失方块提示消失。
            Level level = SmartBlockPlacerBlockEntity.this.level;
            if (level != null && level.isClientSide()) {
                return;
            }
            SmartBlockPlacerBlockEntity.this.onBlueprintItemChanged();
        }
    };

    private @Nullable BlockPos clientAnimationTargetPos;
    private boolean clientRetractSoundPlayed;

    // region Lifecycle and Target
    public SmartBlockPlacerBlockEntity(BlockPos pos, BlockState blockState) {
        this(ModBlockEntities.SMART_BLOCK_PLACER.get(), pos, blockState);
    }

    private SmartBlockPlacerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState blockState) {
        super(type, pos, blockState);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (this.level == null || this.level.isClientSide()) {
            return;
        }
        this.resetExecutionState();
        if (!this.blueprintItemHandler.getStackInSlot(0).isEmpty()) {
            this.onBlueprintItemChanged();
        }
    }

    private void resetExecutionState() {
        this.phase = ExecutionPhase.IDLE;
        this.phaseProgress = 0.0F;
        this.pointer = null;
        this.currentHeldBlock = null;
        this.clientAnimationTargetPos = null;
        this.clientRetractSoundPlayed = false;
    }

    public static SmartBlockPlacerBlockEntity createBlockEntity(
        BlockEntityType<?> type,
        BlockPos pos,
        BlockState blockState
    ) {
        return new SmartBlockPlacerBlockEntity(type, pos, blockState);
    }

    /**
     * 放置器指向取料位置的方向，即放置器朝向的反向
     */
    public Direction getFacing() {
        BlockState state = this.getBlockState();
        Direction facing = state.hasProperty(HorizontalDirectionalBlock.FACING)
            ? state.getValue(HorizontalDirectionalBlock.FACING)
            : Direction.NORTH;
        return facing.getOpposite();
    }

    /**
     * 取料位置：放置器背面相邻的方块
     */
    public BlockPos getSourcePos() {
        return this.getBlockPos().relative(this.getFacing());
    }

    /**
     * 重新在取料位置寻找目标；<br>
     * 当前目标仍然有效时保持不变
     *
     * @return 当前目标，取料位置没有可用目标时为 {@code null}
     */
    public @Nullable ITargetPointer refreshPointer(ServerLevel level) {
        int previousPlacementIndex = this.currentPlacementIndex;
        Either<ItemStack, BlockStateAndEntity> previousHeldBlock = this.currentHeldBlock;
        ITargetPointer found = this.findPointer(level);
        boolean changed = found != this.pointer || previousPlacementIndex != this.currentPlacementIndex;
        this.pointer = found;
        if (found == null) {
            this.currentHeldBlock = null;
        } else if (this.target == TargetMode.POSITION) {
            this.currentHeldBlock = found.getDisplayedBlock();
        }
        changed |= !heldBlocksMatch(previousHeldBlock, this.currentHeldBlock);
        if (changed) {
            this.setChanged();
            level.sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), 3);
        }
        return found;
    }

    /**
     * 在取料位置寻找可用的目标：<br>
     * {@link OperationMode#PICKUP} 搬运物品，优先取容器中的方块物品，其次取掉落物；<br>
     * {@link OperationMode#MOVE} 搬运方块本身
     */
    private @Nullable ITargetPointer findPointer(ServerLevel level) {
        if (this.target == TargetMode.POSITION) {
            if (this.selectNextPositionTarget(level) == null) {
                return null;
            }
            return this.findPointer(level, null);
        }

        if (this.placement == BlueprintPlacementMode.WAIT && this.operation == OperationMode.PICKUP
            && !this.hasBlueprintMaterials(level)) {
            return null;
        }

        for (int checked = 0; checked < POSITION_COUNT; checked++) {
            BlueprintTarget blueprintTarget = this.findNextBlueprintTarget(level);
            if (blueprintTarget == null) {
                return null;
            }
            ITargetPointer found = this.findPointer(level, blueprintTarget.state());
            if (found != null) {
                this.updateMissingBlock(level, null);
                this.currentHeldBlock = this.createHeldBlock(level, blueprintTarget.state());
                return found;
            }
            this.updateMissingBlock(level, this.createMissingBlock(level, blueprintTarget.state()));
            if (this.placement == BlueprintPlacementMode.WAIT) {
                return null;
            }
            this.advanceBlueprintIndex(blueprintTarget.orderIndex());
        }
        return null;
    }

    private @Nullable ITargetPointer findPointer(ServerLevel level, @Nullable BlockState requiredState) {
        if (
            this.pointer != null
            && this.pointer.isStillValid(level)
            && (requiredState == null || this.pointer.matches(level, requiredState))
        ) {
            return this.pointer;
        }
        SmartBlockPlacerFindPointerEvent event = NeoForge.EVENT_BUS.post(new SmartBlockPlacerFindPointerEvent(
            level,
            this.getSourcePos(),
            this.getFacing(),
            this.operation,
            this.target,
            this.phase,
            requiredState
        ));
        if (event.isCanceled()) {
            return null;
        }
        return event.getPointer();
    }

    private boolean hasBlueprintMaterials(ServerLevel level) {
        BlockPlacementUtil.BlueprintLayout layout = this.getBlueprintLayout();
        List<BlockState> required = new ArrayList<>();
        for (int order = 0; order < layout.orderCount(); order++) {
            var target = this.blueprintTarget(layout, order);
            if (target != null && !this.isBlueprintCellPlaced(level, layout, target.pos(), target.state())) {
                required.add(target.state());
            }
        }
        if (required.isEmpty()) {
            return true;
        }
        BlueprintMaterialBudget budget = new BlueprintMaterialBudget(level, this.getSourcePos(), this.getFacing());
        for (BlockState state : required) {
            if (!budget.reserve(state)) {
                this.updateMissingBlock(level, this.createDisplayedBlock(level, state));
                return false;
            }
        }
        return true;
    }

    // endregion

    // region Execution
    public void tickClient() {
        if (this.phase == ExecutionPhase.IDLE) {
            this.clientAnimationTargetPos = null;
            this.clientRetractSoundPlayed = false;
        }
        if (this.canOperate()) {
            this.advancePhaseProgress();
        }
    }

    public void tickServer(Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        this.animationTicks = getPlacementInterval();
        this.flushState(serverLevel, pos);
        if (!this.canOperate()) {
            return;
        }
        if (this.phase == ExecutionPhase.IDLE) {
            if (this.refreshPointer(serverLevel) != null) {
                this.startPrepare(serverLevel, pos);
            }
        } else if (this.phase == ExecutionPhase.PREPARE) {
            if (this.advancePhaseProgress()) {
                this.finishPrepare(serverLevel, pos);
            }
        } else if (this.phase == ExecutionPhase.EXTEND) {
            if (this.advancePhaseProgress()) {
                this.applyToTargetPosition(serverLevel);
                this.transitionToPhase(serverLevel, pos, ExecutionPhase.RESET);
                if (this.getPhaseDurationTicks() <= 0) {
                    // 收回阶段时长为 0 时当场结束，否则极短间隔会多出一 tick
                    this.transitionToPhase(serverLevel, pos, ExecutionPhase.IDLE);
                }
            }
        } else if (this.phase == ExecutionPhase.RESET) {
            if (this.advancePhaseProgress()) {
                this.transitionToPhase(serverLevel, pos, ExecutionPhase.IDLE);
            }
        }
    }

    private void finishPrepare(ServerLevel level, BlockPos pos) {
        if (!this.isCurrentTargetAvailable(level)) {
            this.skipCurrentTarget();
            this.pointer = null;
            this.currentHeldBlock = null;
            this.transitionToPhase(level, pos, ExecutionPhase.IDLE);
        } else if (this.refreshPointer(level) != null) {
            this.transitionToPhase(level, pos, ExecutionPhase.EXTEND);
        } else {
            this.transitionToPhase(level, pos, ExecutionPhase.IDLE);
        }
    }

    private boolean advancePhaseProgress() {
        int phaseDuration = this.getPhaseDurationTicks();
        this.phaseElapsedTicks++;
        if (phaseDuration <= 0) {
            this.phaseProgress = 1.0F;
            return true;
        }
        this.phaseProgress = Math.min((float) this.phaseElapsedTicks / phaseDuration, 1.0F);
        return this.phaseElapsedTicks >= phaseDuration;
    }

    /**
     * 一次放置周期的时长（tick），取自服务端配置
     */
    public static int getPlacementInterval() {
        return Math.clamp(AnvilCraft.CONFIG.machines.smartBlockPlacerInterval, 2, 200);
    }

    private int getAnimationInterval() {
        return Math.max(1, this.animationTicks);
    }

    /**
     * 给定放置间隔时一次完整动画的时长（tick）
     */
    private static int animationTicks(int interval) {
        return prepareTicks(interval) + extendTicks(interval) + resetTicks(interval);
    }

    private int prepareTicks() {
        return prepareTicks(this.getAnimationInterval());
    }

    private static int prepareTicks(int interval) {
        return Math.max(1, Math.round(Math.max(1, interval) * PREPARE_FRACTION));
    }

    private int extendTicks() {
        return extendTicks(this.getAnimationInterval());
    }

    private static int extendTicks(int interval) {
        return Math.max(1, Math.round(Math.max(1, interval) * EXTEND_FRACTION));
    }

    private int resetTicks() {
        return resetTicks(this.getAnimationInterval());
    }

    private static int resetTicks(int interval) {
        int clamped = Math.max(1, interval);
        return Math.max(0, clamped - prepareTicks(clamped) - extendTicks(clamped));
    }
    /**
     * 一次完整动画的时长（tick）
     */

    private int getAnimationDurationTicks() {
        return animationTicks(this.getAnimationInterval());
    }

    /**
     * 按当前配置的放置间隔计算给定基准功率下的耗电，最低为 1
     */
    public static int getInputPowerFor(int basePower) {
        int totalTicks = animationTicks(getPlacementInterval());
        return Math.max(1, Math.round(basePower * (float) DEFAULT_PLACEMENT_INTERVAL / totalTicks));
    }

    /**
     * 当前阶段在动画中的起始 tick
     */
    private int getPhaseStartTick() {
        return switch (this.phase) {
            case IDLE, PREPARE -> 0;
            case EXTEND -> this.prepareTicks();
            case RESET -> this.prepareTicks() + this.extendTicks();
        };
    }

    /**
     * 当前阶段的持续时长（tick）
     */
    private int getPhaseDurationTicks() {
        return switch (this.phase) {
            case IDLE -> 0;
            case PREPARE -> this.prepareTicks();
            case EXTEND -> this.extendTicks();
            case RESET -> this.resetTicks();
        };
    }

    /**
     * 由 IDLE 进入 PREPARE。<br>
     * IDLE 只是供客户端复位动画的标记状态，不额外占用一个 tick，
     * 因此这里把 PREPARE 的首个 tick 一并推进，保证连续放置间隔等于配置值。
     */
    private void startPrepare(ServerLevel level, BlockPos pos) {
        this.transitionToPhase(level, pos, ExecutionPhase.PREPARE);
        // 预置阶段只有 1 tick 时，入场推进即完成，需当场结算，否则会白占一 tick
        if (this.advancePhaseProgress()) {
            this.finishPrepare(level, pos);
        }
    }

    private void transitionToPhase(ServerLevel level, BlockPos pos, ExecutionPhase nextPhase) {
        this.phase = nextPhase;
        this.phaseProgress = 0.0F;
        this.phaseElapsedTicks = 0;
        this.setChanged();
        level.sendBlockUpdated(pos, this.getBlockState(), this.getBlockState(), 3);
    }
    // endregion

    // region Placement
    private void applyToTargetPosition(ServerLevel level) {
        if (this.target == TargetMode.BLUEPRINT) {
            this.applyToBlueprintPosition(level);
            return;
        }
        ITargetPointer pointer = this.pointer;
        if (pointer == null || !pointer.isStillValid(level)) {
            return;
        }
        List<BlockPos> positions = this.getOrderedPositionTargets();
        if (positions.isEmpty()) {
            return;
        }
        int index = Math.floorMod(this.currentPlacementIndex, positions.size());
        BlockPos targetPos = positions.get(index);
        if (!BlockPlacementUtil.isTargetAvailable(level, targetPos)) {
            this.advancePositionIndex(index, positions.size());
            return;
        }
        if (pointer.applyToPos(level, targetPos)) {
            this.checkShuttlePlacement(level, targetPos);
            this.resetPositionIndex();
        } else if (pointer.isStillValid(level)) {
            this.advancePositionIndex(index, positions.size());
        }
    }

    /**
     * 检测并触发穿梭（乒乓效应）进度：两个放置器来回搬运同一个方块。<br>
     * 命中判定条件：当前放置器刚放下的位置是邻居放置器的取料位，
     * 且当前放置器的取料位在邻居放置器已选的点位中。<br>
     * 命中后只在邻居上标记预期回程位置，等邻居把方块搬回来时才真正触发进度。
     */
    private void checkShuttlePlacement(ServerLevel level, BlockPos targetPos) {
        // 回程：邻居把方块搬回了本放置器的取料位
        if (targetPos.equals(this.expectedShuttleTarget)) {
            this.expectedShuttleTarget = null;
            TriggerUtil.placerShuttle(level, targetPos);
            return;
        }
        if (this.operation != OperationMode.MOVE) {
            return;
        }
        BlockPos mySource = this.getSourcePos();
        for (Direction direction : Direction.values()) {
            BlockPos neighborPos = targetPos.relative(direction);
            if (!(level.getBlockEntity(neighborPos) instanceof SmartBlockPlacerBlockEntity neighbor)) {
                continue;
            }
            if (neighbor.operation != OperationMode.MOVE
                || neighbor.target != TargetMode.POSITION
                || !neighbor.getSourcePos().equals(targetPos)) {
                continue;
            }
            if (neighbor.getOrderedPositionTargets().stream().anyMatch(mySource::equals)) {
                neighbor.expectedShuttleTarget = mySource;
                return;
            }
        }
    }

    private void applyToBlueprintPosition(ServerLevel level) {
        int expectedOrderIndex = this.currentPlacementIndex;
        BlueprintTarget blueprintTarget = this.findNextBlueprintTarget(level);
        ITargetPointer pointer = this.pointer;
        if (blueprintTarget == null || pointer == null || !pointer.isStillValid(level)) {
            return;
        }
        if (blueprintTarget.orderIndex() != expectedOrderIndex) {
            this.pointer = null;
            return;
        }
        if (!pointer.matches(level, blueprintTarget.state())) {
            this.pointer = null;
            return;
        }
        if (!BlockPlacementUtil.isTargetAvailable(level, blueprintTarget.pos())) {
            this.advanceBlueprintIndex(blueprintTarget.orderIndex());
            this.pointer = null;
            return;
        }
        BlockPlacementUtil.BlueprintLayout blueprintLayout = this.getBlueprintLayout();
        var partSnapshots = blueprintTarget.capture(level, blueprintLayout);
        if (!BlockPlacementUtil.areTargetsAvailable(level, partSnapshots)) {
            this.advanceBlueprintIndex(blueprintTarget.orderIndex());
            this.pointer = null;
            return;
        }
        if (pointer.applyToPos(level, blueprintTarget.pos(), blueprintTarget.state())) {
            if (BlockPlacementUtil.applyBlueprintStates(level, partSnapshots)) {
                this.advanceBlueprintIndex(blueprintTarget.orderIndex());
                this.updateMissingBlock(level, null);
            } else {
                this.updateMissingBlock(level, this.createDisplayedBlock(level, blueprintTarget.state()));
            }
            this.pointer = null;
            this.setChanged();
            return;
        }
        this.pointer = null;
        this.updateMissingBlock(level, this.createDisplayedBlock(level, blueprintTarget.state()));
        if (this.placement == BlueprintPlacementMode.SKIP) {
            this.advanceBlueprintIndex(blueprintTarget.orderIndex());
        }
        this.setChanged();
    }

    private @Nullable BlueprintTarget findNextBlueprintTarget(ServerLevel level) {
        BlockPlacementUtil.BlueprintLayout blueprintLayout = this.getBlueprintLayout();
        int orderCount = blueprintLayout.orderCount() + this.blueprint.deferredGroups().size();
        if (this.currentPlacementIndex >= orderCount) {
            this.currentPlacementIndex = 0;
            this.setChanged();
            return null;
        }
        while (this.currentPlacementIndex < orderCount) {
            int orderIndex = this.currentPlacementIndex;
            var target = this.blueprintTarget(blueprintLayout, orderIndex);
            if (target == null) {
                this.advanceBlueprintIndex(orderIndex);
                continue;
            }
            BlockPos targetPos = target.pos();
            BlockState requiredState = target.state();
            if (target.blockedGroup(level, blueprintLayout)) {
                this.advanceBlueprintIndex(orderIndex);
                continue;
            }
            BlockState worldState = level.getBlockState(targetPos);
            if (this.isBlueprintTargetPlaced(level, blueprintLayout, target)) {
                this.advanceBlueprintIndex(orderIndex);
                continue;
            }
            if (!worldState.canBeReplaced()) {
                this.updateMissingBlock(level, this.createDisplayedBlock(level, requiredState));
                if (this.placement == BlueprintPlacementMode.WAIT) {
                    return null;
                }
                this.advanceBlueprintIndex(orderIndex);
                continue;
            }
            if (!BlockPlacementUtil.isTargetUnobstructed(level, targetPos)) {
                this.advanceBlueprintIndex(orderIndex);
                continue;
            }
            return target;
        }
        this.currentPlacementIndex = 0;
        this.setChanged();
        return null;
    }

    private boolean isCurrentTargetAvailable(ServerLevel level) {
        if (this.target == TargetMode.BLUEPRINT) {
            BlockPlacementUtil.BlueprintLayout blueprintLayout = this.getBlueprintLayout();
            var target = this.blueprintTarget(blueprintLayout, this.currentPlacementIndex);
            return target != null && !this.isBlueprintTargetPlaced(level, blueprintLayout, target)
                && BlockPlacementUtil.isTargetAvailable(level, target.pos());
        }

        List<BlockPos> positions = this.getOrderedPositionTargets();
        if (positions.isEmpty()) {
            return false;
        }
        BlockPos targetPos = positions.get(Math.floorMod(this.currentPlacementIndex, positions.size()));
        return BlockPlacementUtil.isTargetAvailable(level, targetPos);
    }

    private void skipCurrentTarget() {
        if (this.target == TargetMode.BLUEPRINT) {
            this.advanceBlueprintIndex(this.currentPlacementIndex);
            return;
        }
        List<BlockPos> positions = this.getOrderedPositionTargets();
        if (!positions.isEmpty()) {
            int index = Math.floorMod(this.currentPlacementIndex, positions.size());
            this.advancePositionIndex(index, positions.size());
        }
    }

    private void advancePositionIndex(int index, int positionCount) {
        this.currentPlacementIndex = (index + 1) % positionCount;
        this.setChanged();
    }

    /**
     * 一次放置完成后把游标复位到选区开头；<br>
     * 下次选点重新从最左侧的可用点位开始扫描，保证整轮放置顺序稳定。
     */
    private void resetPositionIndex() {
        if (this.currentPlacementIndex == 0) {
            return;
        }
        this.currentPlacementIndex = 0;
        this.setChanged();
    }

    private void advanceBlueprintIndex(int orderIndex) {
        this.currentPlacementIndex = orderIndex + 1;
        this.setChanged();
    }

    private Either<ItemStack, BlockState> createMissingBlock(ServerLevel level, BlockState state) {
        ItemStack upgrade = UseItemOnBlock.materialFor(state);
        if (this.operation == OperationMode.PICKUP && state.getBlock() instanceof LensBlock && !upgrade.isEmpty()) {
            BlockState baseState = state.getBlock().defaultBlockState();
            ITargetPointer basePointer = ModTargetPointers.BLOCK_ITEM_HANDLER_ONLY_BLOCK_ITEM.get()
                .point(level, this.getSourcePos(), this.getFacing(), baseState);
            if (basePointer == null) {
                basePointer = ModTargetPointers.ITEM_ENTITY_ONLY_BLOCK_ITEM.get()
                    .point(level, this.getSourcePos(), this.getFacing(), baseState);
            }
            if (basePointer != null && !basePointer.matches(level, state)) {
                return Either.left(upgrade);
            }
        }
        return this.createDisplayedBlock(level, state);
    }

    private Either<ItemStack, BlockState> createDisplayedBlock(Level level, BlockState state) {
        if (this.operation == OperationMode.PICKUP) {
            ItemStack stack = BlockPlacementRules.getPrimaryPlacementItem(
                level.registryAccess(),
                state.getBlock().defaultBlockState()
            );
            if (stack == null) {
                // 未注册主放置物品时回退到方块自身的物品，保证同一模式下预览形式统一
                stack = new ItemStack(state.getBlock().asItem());
            }
            if (!stack.isEmpty()) {
                return Either.left(stack);
            }
        }
        return Either.right(state);
    }

    /**
     * 蓝图模式的持有方块取自蓝图要求的状态，方块实体则取自取料位置；<br>
     * 显示状态与源方块种类不一致时不附带方块实体
     */
    private Either<ItemStack, BlockStateAndEntity> createHeldBlock(Level level, BlockState state) {
        return this.createDisplayedBlock(level, state).mapRight(displayed ->
            new BlockStateAndEntity(displayed, this.getSourceBlockEntity(level, displayed))
        );
    }

    private @Nullable BlockEntity getSourceBlockEntity(Level level, BlockState displayedState) {
        BlockPos sourcePos = this.getSourcePos();
        if (!level.getBlockState(sourcePos).is(displayedState.getBlock())) {
            return null;
        }
        return level.getBlockEntity(sourcePos);
    }

    private void updateMissingBlock(ServerLevel level, @Nullable Either<ItemStack, BlockState> missingBlock) {
        if (this.placement == BlueprintPlacementMode.SKIP) {
            missingBlock = null;
        }
        if (displayedBlocksMatch(this.missingBlock, missingBlock)) {
            return;
        }
        this.missingBlock = missingBlock;
        this.setChanged();
        level.sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), 3);
    }

    private static boolean displayedBlocksMatch(
        @Nullable Either<ItemStack, BlockState> first,
        @Nullable Either<ItemStack, BlockState> second
    ) {
        if (first == null || second == null) {
            return first == second;
        }
        return Boolean.TRUE.equals(first.map(
            stack -> second.left().map(other -> ItemStack.matches(stack, other)).orElse(false),
            state -> second.right().map(state::equals).orElse(false)
        ));
    }

    private static boolean heldBlocksMatch(
        @Nullable Either<ItemStack, BlockStateAndEntity> first,
        @Nullable Either<ItemStack, BlockStateAndEntity> second
    ) {
        if (first == null || second == null) {
            return first == second;
        }
        return Boolean.TRUE.equals(first.map(
            stack -> second.left().map(other -> ItemStack.matches(stack, other)).orElse(false),
            held -> second.right().map(other -> held.state().equals(other.state()) && held.be() == other.be()).orElse(false)
        ));
    }
    // endregion

    // region Blueprint Placement
    /**
     * 放置范围的世界包围盒：蓝图模式为蓝图实际占用的范围，点位模式为固定的 5×5×5 网格。
     */
    public AABB getPlacementRangeBounds() {
        return this.getPlacementRangeBounds(this.getFacing().getOpposite(), this.isUpsideDown());
    }

    /**
     * 指定放置方向与倒挂状态下的放置范围包围盒；界面预览以朝北的方向计算。
     */
    public AABB getPlacementRangeBounds(Direction targetFacing, boolean upsideDown) {
        if (this.target == TargetMode.BLUEPRINT) {
            return this.getBlueprintLayout().getRangeBounds(targetFacing, upsideDown);
        }
        return positionModeRangeBounds(this.getBlockPos(), targetFacing, upsideDown);
    }

    /**
     * 点位模式的放置范围：以放置方向前方 {@link #POSITION_DISTANCE} 格为中心、边长 {@link #POSITION_GRID_SIZE} 的立方体。<br>
     * 不依赖方块实体，供渲染回退路径与预览共用。
     */
    public static AABB positionModeRangeBounds(BlockPos placerPos, Direction targetFacing, boolean upsideDown) {
        BlockPos basePos = placerPos.relative(targetFacing, POSITION_DISTANCE);
        int verticalOffset = upsideDown ? 1 - POSITION_GRID_SIZE : 0;
        return AabbUtil.createInclusive(
            basePos.offset(-POSITION_GRID_RADIUS, verticalOffset, -POSITION_GRID_RADIUS),
            basePos.offset(POSITION_GRID_RADIUS, verticalOffset + POSITION_GRID_SIZE - 1, POSITION_GRID_RADIUS)
        );
    }

    public BlockPos getBlueprintPosition(int storageIndex) {
        return this.getBlueprintLayout().getPosition(storageIndex);
    }

    public BlockPos getBlueprintPosition(int storageIndex, Direction targetFacing, boolean upsideDown) {
        return this.getBlueprintLayout().getPosition(storageIndex, targetFacing, upsideDown);
    }

    public BlockState getBlueprintStateForPlacement(int storageIndex) {
        return this.getBlueprintLayout().getState(storageIndex);
    }

    public BlockPlacementUtil.BlueprintLayout getBlueprintLayout() {
        Level level = this.getLevel();
        if (level == null) {
            throw new IllegalStateException("Smart Block Placer is not attached to a level");
        }
        ItemStack blueprintItem = this.blueprintItemHandler.getStackInSlot(0);
        StructureDiskData diskData = blueprintItem.get(ModComponents.STRUCTURE_DISK_DATA);
        Direction scannerFacing = diskData == null ? Direction.NORTH : diskData.direction();
        return new BlockPlacementUtil.BlueprintLayout(
            level,
            this.getBlockPos(),
            this.getFacing().getOpposite(),
            scannerFacing,
            diskData == null || diskData.autoRotate(),
            this.isUpsideDown(),
            POSITION_GRID_SIZE,
            POSITION_DISTANCE,
            this.blueprint.extent(),
            this.blueprint.states(),
            this.blueprint.outsideParts()
        );
    }

    private boolean isUpsideDown() {
        BlockState state = this.getBlockState();
        return state.hasProperty(SmartBlockPlacerBlock.UPSIDE_DOWN)
            && state.getValue(SmartBlockPlacerBlock.UPSIDE_DOWN);
    }

    private boolean isBlueprintCellPlaced(Level level, BlockPlacementUtil.BlueprintLayout layout, BlockPos pos, BlockState state) {
        return BlockPlacementUtil.isBlueprintStatePresent(level, pos, state) || this.coveredByGroup(level, layout, pos, 0);
    }

    private boolean isBlueprintTargetPlaced(Level level, BlockPlacementUtil.BlueprintLayout layout, BlueprintTarget target) {
        if (target.group().isEmpty()) {
            return this.isBlueprintCellPlaced(level, layout, target.pos(), target.state());
        }
        int nextGroup = target.orderIndex() - layout.orderCount() + 1;
        return groupPlaced(level, layout, target.group()) || target.group().stream()
            .anyMatch(part -> this.coveredByGroup(level, layout, layout.getPosition(part.gridPos()), nextGroup));
    }

    private static boolean groupPlaced(Level level, BlockPlacementUtil.BlueprintLayout layout, List<BlueprintPart> group) {
        return group.stream().allMatch(part -> {
            BlockPos pos = layout.getPosition(part.gridPos());
            return BlueprintMultiblocks.matchesPart(level.getBlockState(pos), layout.getState(pos, part.state()));
        });
    }

    private boolean coveredByGroup(Level level, BlockPlacementUtil.BlueprintLayout layout, BlockPos pos, int firstGroup) {
        var groups = this.blueprint.deferredGroups();
        if (firstGroup >= groups.size()) {
            return false;
        }
        // 可替换的方块在多方块放好后已被覆盖，后续轮次仍应将这一格算作完成。
        BlockState actual = level.getBlockState(pos);
        if (BlueprintMultiblocks.hasParts(actual)) {
            BlockPos corePos = BlueprintMultiblocks.core(pos, actual);
            for (int i = firstGroup; i < groups.size(); i++) {
                var group = groups.get(i);
                var core = group.getFirst();
                if (layout.getPosition(core.gridPos()).equals(corePos) && groupPlaced(level, layout, group)) {
                    return true;
                }
            }
        }
        return false;
    }

    private @Nullable BlueprintTarget blueprintTarget(BlockPlacementUtil.BlueprintLayout layout, int orderIndex) {
        int deferredIndex = orderIndex - layout.orderCount();
        if (deferredIndex >= 0) {
            if (deferredIndex >= this.blueprint.deferredGroups().size()) {
                return null;
            }
            var group = this.blueprint.deferredGroups().get(deferredIndex);
            var core = group.getFirst();
            BlockPos pos = layout.getPosition(core.gridPos());
            return new BlueprintTarget(orderIndex, pos, layout.getState(pos, core.state()), group);
        }
        int index = layout.getStorageIndexForOrder(orderIndex);
        BlockState storedState = this.blueprint.states()[index];
        if (!BlockPlacementUtil.isBlueprintTarget(storedState)) {
            return null;
        }
        for (var group : this.blueprint.deferredGroups()) {
            var core = group.getFirst();
            if (core.state() == storedState && blueprintIndex(core.gridPos()) == index) {
                return null;
            }
        }
        return new BlueprintTarget(orderIndex, layout.getPosition(index), layout.getState(index), List.of());
    }

    private record BlueprintTarget(int orderIndex, BlockPos pos, BlockState state, List<BlueprintPart> group) {
        private List<BlockPlacementUtil.BlueprintPartSnapshot> capture(Level level, BlockPlacementUtil.BlueprintLayout layout) {
            if (this.group.isEmpty()) {
                return layout.capturePartSnapshots(level, this.pos, this.state);
            }
            return this.group.stream().map(part -> {
                BlockPos worldPos = layout.getPosition(part.gridPos());
                return new BlockPlacementUtil.BlueprintPartSnapshot(worldPos, layout.getState(worldPos, part.state()),
                    level.getBlockState(worldPos));
            }).toList();
        }

        private boolean blockedGroup(Level level, BlockPlacementUtil.BlueprintLayout layout) {
            return !this.group.isEmpty() && this.group.stream()
                .anyMatch(part -> !BlockPlacementUtil.isTargetAvailable(level, layout.getPosition(part.gridPos())));
        }
    }

    /** 同一位置可先后放置两个不同部件，各组分别保存完整的坐标和状态。 */
    public record BlueprintPart(BlockPos gridPos, BlockState state) {
        private static final Codec<List<List<BlueprintPart>>> GROUPS_CODEC = RecordCodecBuilder.<BlueprintPart>create(instance ->
            instance.group(
                BlockPos.CODEC.fieldOf("pos").forGetter(BlueprintPart::gridPos),
                BlockState.CODEC.fieldOf("state").forGetter(BlueprintPart::state)
            ).apply(instance, BlueprintPart::new)
        ).listOf(1, Integer.MAX_VALUE).listOf();
    }

    /**
     * 蓝图内容与其自带的大小信息；extent 记录蓝图在存储网格中的占用范围，无需扫描方块推算。
     */
    public record StructureBlueprint(
        String name,
        BlockState[] states,
        boolean invalid,
        BlockPlacementUtil.BlueprintExtent extent,
        List<List<BlueprintPart>> deferredGroups,
        List<MultiblockPart> outsideParts
    ) {
        private static final Codec<List<MultiblockPart>> OUTSIDE_CODEC = RecordCodecBuilder.<MultiblockPart>create(instance ->
            instance.group(
                BlockPos.CODEC.fieldOf("pos").forGetter(MultiblockPart::pos),
                BlockState.CODEC.fieldOf("state").forGetter(MultiblockPart::state)
            ).apply(instance, MultiblockPart::new)
        ).listOf();

        public StructureBlueprint(String name, BlockState[] states, boolean invalid, BlockPlacementUtil.BlueprintExtent extent) {
            this(name, states, invalid, extent, List.of(), List.of());
        }

        private static StructureBlueprint empty() {
            BlockState[] states = new BlockState[POSITION_COUNT];
            Arrays.fill(states, Blocks.AIR.defaultBlockState());
            int center = POSITION_GRID_SIZE / 2;
            return new StructureBlueprint(
                "",
                states,
                false,
                BlockPlacementUtil.BlueprintExtent.fromSize(1, 1, 1, center, center, 0)
            );
        }
    }
    // endregion

    // region Position Selection
    private @Nullable BlockPos selectNextPositionTarget(ServerLevel level) {
        List<BlockPos> positions = this.getOrderedPositionTargets();
        for (int offset = 0; offset < positions.size(); offset++) {
            int index = Math.floorMod(this.currentPlacementIndex + offset, positions.size());
            BlockPos targetPos = positions.get(index);
            if (BlockPlacementUtil.isTargetAvailable(level, targetPos)) {
                if (this.currentPlacementIndex != index) {
                    this.currentPlacementIndex = index;
                    this.setChanged();
                }
                return targetPos;
            }
        }
        return null;
    }

    private List<BlockPos> getOrderedPositionTargets() {
        Direction targetFacing = this.getFacing().getOpposite();
        BlockPos basePos = this.getBlockPos().relative(targetFacing, POSITION_DISTANCE);
        BlockState state = this.getBlockState();
        boolean upsideDown = state.hasProperty(SmartBlockPlacerBlock.UPSIDE_DOWN)
            && state.getValue(SmartBlockPlacerBlock.UPSIDE_DOWN);
        return buildOrderedPositions(basePos, targetFacing, this.layerPositions, upsideDown);
    }

    /**
     * 构建 POSITION 模式的有序点位：从下到上、从远到近、从左往右。
     */
    public static List<BlockPos> buildOrderedPositions(
        BlockPos basePos,
        Direction facing,
        boolean[] layerPositions,
        boolean upsideDown
    ) {
        List<BlockPos> positions = new ArrayList<>();
        Direction right = facing.getClockWise();
        for (int layer = 0; layer < POSITION_GRID_SIZE; layer++) {
            int verticalOffset = upsideDown ? layer - POSITION_GRID_SIZE + 1 : layer;
            for (int row = 0; row < POSITION_GRID_SIZE; row++) {
                for (int column = 0; column < POSITION_GRID_SIZE; column++) {
                    int position = row * POSITION_GRID_SIZE + column;
                    if (!layerPositions[getPositionIndex(layer, position)]) {
                        continue;
                    }
                    positions.add(basePos.above(verticalOffset)
                        .relative(right, column - POSITION_GRID_RADIUS)
                        .relative(facing, POSITION_GRID_RADIUS - row));
                }
            }
        }
        return positions;
    }

    public void setSelectedLayer(int layer) {
        if (!isValidLayer(layer) || this.selectedLayer == layer) {
            return;
        }
        this.selectedLayer = layer;
        this.syncPositionSelection();
    }

    public void togglePosition(int layer, int position, boolean selected) {
        if (!isValidLayer(layer) || !isValidPosition(position)) {
            return;
        }
        int index = getPositionIndex(layer, position);
        if (this.layerPositions[index] == selected) {
            return;
        }
        this.layerPositions[index] = selected;
        this.currentPlacementIndex = 0;
        this.expectedShuttleTarget = null;
        this.syncPositionSelection();
    }

    private static boolean isValidLayer(int layer) {
        return layer >= 0 && layer < POSITION_GRID_SIZE;
    }

    private static boolean isValidPosition(int position) {
        return position >= 0 && position < POSITIONS_PER_LAYER;
    }

    public static int getPositionIndex(int layer, int position) {
        return layer * POSITIONS_PER_LAYER + position;
    }

    private void syncPositionSelection() {
        this.setChanged();
        Level level = this.getLevel();
        if (level != null) {
            if (!level.isClientSide()) {
                this.selectionRevision++;
            }
            level.sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), 3);
        }
    }

    private void savePositionSelection(CompoundTag tag) {
        tag.putInt("selectedLayer", this.selectedLayer);
        tag.putInt("currentPlacementIndex", this.currentPlacementIndex);
        byte[] storedPositions = new byte[POSITION_COUNT];
        for (int index = 0; index < POSITION_COUNT; index++) {
            storedPositions[index] = this.layerPositions[index] ? (byte) 1 : (byte) 0;
        }
        tag.putByteArray("layerPositions", storedPositions);
        tag.remove("positionMarks");
    }

    private void loadPositionSelection(CompoundTag tag) {
        int savedLayer = tag.getInt("selectedLayer");
        this.selectedLayer = isValidLayer(savedLayer) ? savedLayer : 0;
        this.currentPlacementIndex = Math.max(0, tag.getInt("currentPlacementIndex"));
        Arrays.fill(this.layerPositions, false);
        if (tag.contains("layerPositions", Tag.TAG_BYTE_ARRAY)) {
            this.loadPositionArray(tag.getByteArray("layerPositions"));
            return;
        }
        this.loadLegacyPositionSelection(tag);
    }

    private void loadPositionArray(byte[] storedPositions) {
        for (int index = 0; index < Math.min(POSITION_COUNT, storedPositions.length); index++) {
            this.layerPositions[index] = storedPositions[index] != 0;
        }
    }

    private void loadLegacyPositionSelection(CompoundTag tag) {
        if (tag.contains("positionMarks", Tag.TAG_BYTE_ARRAY)) {
            this.loadPositionArray(tag.getByteArray("positionMarks"));
            return;
        }
        if (!tag.contains("layerPositions", Tag.TAG_COMPOUND)) {
            return;
        }
        CompoundTag layersTag = tag.getCompound("layerPositions");
        for (int layer = 0; layer < POSITION_GRID_SIZE; layer++) {
            for (int position : layersTag.getIntArray("layer_" + layer)) {
                if (isValidPosition(position)) {
                    this.layerPositions[getPositionIndex(layer, position)] = true;
                }
            }
        }
    }
    // endregion

    // region Blueprint Data
    private void onBlueprintItemChanged() {
        ItemStack blueprint = this.blueprintItemHandler.getStackInSlot(0);
        this.target = blueprint.isEmpty() ? TargetMode.POSITION : TargetMode.BLUEPRINT;
        this.currentPlacementIndex = 0;
        this.pointer = null;
        this.missingBlock = null;
        this.currentHeldBlock = null;
        if (blueprint.isEmpty()) {
            this.clearBlueprint();
        } else if (this.level != null && !this.level.isClientSide()) {
            this.reloadBlueprintFromItem();
        }
        this.syncPositionSelection();
    }

    private void reloadBlueprintFromItem() {
        this.clearBlueprint();
        ItemStack blueprint = this.blueprintItemHandler.getStackInSlot(0);
        StructureDiskData diskData = blueprint.get(ModComponents.STRUCTURE_DISK_DATA);
        if (blueprint.isEmpty() || diskData == null || this.level == null) {
            this.blueprint = new StructureBlueprint(
                "", this.blueprint.states(), !blueprint.isEmpty(), this.blueprint.extent());
            return;
        }

        StructureLoadUtil.StructureData structure = StructureLoadUtil.loadStructureFromDisk(this.level, blueprint, this.isUpsideDown());
        if (structure == null || structure.isEmpty()) {
            this.blueprint = new StructureBlueprint(
                diskData.name(), this.blueprint.states(), true, this.blueprint.extent());
            return;
        }

        int width = structure.width;
        int depth = structure.depth;
        int height = structure.height;
        int columnOffset = (POSITION_GRID_SIZE - width) / 2;
        int rowOffset = (POSITION_GRID_SIZE - depth) / 2;
        List<MultiblockPart> outsideParts = new ArrayList<>();
        for (StructureLoadUtil.BlockPosition block : structure.blocks) {
            BlockPos pos = gridPosition(block, columnOffset + width, rowOffset + depth);
            int index = blueprintIndex(pos);
            if (index >= 0) {
                this.blueprint.states()[index] = block.state();
            } else {
                outsideParts.add(new MultiblockPart(pos, block.state()));
            }
        }
        var groups = structure.deferredGroups.stream().map(parts -> parts.stream()
            .map(part -> new BlueprintPart(gridPosition(part, columnOffset + width, rowOffset + depth), part.state())).toList())
            .filter(parts -> parts.stream().anyMatch(part -> blueprintIndex(part.gridPos()) >= 0)).toList();
        this.blueprint = new StructureBlueprint(
            diskData.name(),
            this.blueprint.states(),
            false,
            BlockPlacementUtil.BlueprintExtent.fromSize(
                width, depth, height, columnOffset, rowOffset, 0
            ),
            groups,
            List.copyOf(outsideParts)
        );
    }

    private static BlockPos gridPosition(StructureLoadUtil.BlockPosition block, int columnEnd, int rowEnd) {
        return new BlockPos(columnEnd - block.x() - 1, block.y(), rowEnd - block.z() - 1);
    }

    private static int blueprintIndex(BlockPos gridPos) {
        int column = gridPos.getX();
        int row = gridPos.getZ();
        if (!isValidLayer(gridPos.getY()) || column < 0 || column >= POSITION_GRID_SIZE || row < 0 || row >= POSITION_GRID_SIZE) {
            return -1;
        }
        return getPositionIndex(gridPos.getY(), row * POSITION_GRID_SIZE + column);
    }

    private void clearBlueprint() {
        this.blueprint = StructureBlueprint.empty();
    }

    private void saveBlueprintData(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag states = new ListTag();
        for (int index = 0; index < POSITION_COUNT; index++) {
            BlockState state = this.blueprint.states()[index];
            if (state.isAir()) {
                continue;
            }
            CompoundTag entry = new CompoundTag();
            entry.putInt("index", index);
            entry.put("state", NbtUtils.writeBlockState(state));
            states.add(entry);
        }
        tag.put("blueprintStates", states);
        if (!this.blueprint.deferredGroups().isEmpty()) {
            var ops = registries.createSerializationContext(NbtOps.INSTANCE);
            tag.put("deferredBlueprintGroups", BlueprintPart.GROUPS_CODEC.encodeStart(ops, this.blueprint.deferredGroups()).getOrThrow());
        }
        if (!this.blueprint.outsideParts().isEmpty()) {
            var ops = registries.createSerializationContext(NbtOps.INSTANCE);
            tag.put("outsideBlueprintParts", StructureBlueprint.OUTSIDE_CODEC.encodeStart(ops, this.blueprint.outsideParts()).getOrThrow());
        }
        tag.putString("loadedStructureName", this.blueprint.name());
        tag.putBoolean("invalidStructure", this.blueprint.invalid());
        tag.putIntArray("blueprintExtent", new int[]{
            this.blueprint.extent().minRow(),
            this.blueprint.extent().maxRow(),
            this.blueprint.extent().minColumn(),
            this.blueprint.extent().maxColumn(),
            this.blueprint.extent().maxLayer()
        });
        saveDisplayedBlock(tag, "missingBlock", this.missingBlock, registries);
        saveHeldBlock(tag, "currentHeldBlock", this.currentHeldBlock, registries);
    }

    private void loadBlueprintData(CompoundTag tag, HolderLookup.Provider registries) {
        BlockState[] blueprintStates = new BlockState[POSITION_COUNT];
        Arrays.fill(blueprintStates, Blocks.AIR.defaultBlockState());
        ListTag states = tag.getList("blueprintStates", Tag.TAG_COMPOUND);
        for (int listIndex = 0; listIndex < states.size(); listIndex++) {
            CompoundTag entry = states.getCompound(listIndex);
            int index = entry.getInt("index");
            if (index < 0 || index >= POSITION_COUNT || !entry.contains("state", Tag.TAG_COMPOUND)) {
                continue;
            }
            blueprintStates[index] = NbtUtils.readBlockState(
                registries.lookupOrThrow(Registries.BLOCK),
                entry.getCompound("state")
            );
        }
        this.blueprint = new StructureBlueprint(
            tag.getString("loadedStructureName"),
            blueprintStates,
            tag.getBoolean("invalidStructure"),
            loadBlueprintExtent(tag, blueprintStates),
            tag.contains("deferredBlueprintGroups", Tag.TAG_LIST)
                ? BlueprintPart.GROUPS_CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE),
                    tag.get("deferredBlueprintGroups")).result().orElse(List.of()) : List.of(),
            tag.contains("outsideBlueprintParts", Tag.TAG_LIST)
                ? StructureBlueprint.OUTSIDE_CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE),
                    tag.get("outsideBlueprintParts")).result().orElse(List.of()) : List.of()
        );
        this.missingBlock = loadDisplayedBlock(tag, "missingBlock", registries);
        if (this.missingBlock == null) {
            this.missingBlock = loadLegacyDisplayedBlock(tag, registries);
        }
        if (this.placement == BlueprintPlacementMode.SKIP) {
            this.missingBlock = null;
        }
        this.currentHeldBlock = loadHeldBlock(tag, "currentHeldBlock", this.getBlockPos(), registries);
    }

    /**
     * 读取蓝图占用范围；旧存档没有该字段时回退为扫描方块推算。
     */
    private static BlockPlacementUtil.BlueprintExtent loadBlueprintExtent(CompoundTag tag, BlockState[] states) {
        int[] stored = tag.getIntArray("blueprintExtent");
        if (stored.length != 5) {
            return BlockPlacementUtil.BlueprintExtent.of(states, POSITION_GRID_SIZE);
        }
        int minRow = stored[0];
        int maxRow = stored[1];
        int minColumn = stored[2];
        int maxColumn = stored[3];
        int maxLayer = stored[4];
        boolean valid = minRow >= 0 && minRow <= maxRow && maxRow < POSITION_GRID_SIZE
            && minColumn >= 0 && minColumn <= maxColumn && maxColumn < POSITION_GRID_SIZE
            && maxLayer >= 0 && maxLayer < POSITION_GRID_SIZE;
        return valid
            ? new BlockPlacementUtil.BlueprintExtent(minRow, maxRow, minColumn, maxColumn, maxLayer)
            : BlockPlacementUtil.BlueprintExtent.of(states, POSITION_GRID_SIZE);
    }

    private static void saveDisplayedBlock(
        CompoundTag tag,
        @SuppressWarnings("SameParameterValue")
        String key,
        @Nullable Either<ItemStack, BlockState> displayedBlock,
        HolderLookup.Provider registries
    ) {
        if (displayedBlock == null) {
            return;
        }
        CompoundTag displayedBlockTag = new CompoundTag();
        displayedBlock
            .ifLeft(stack -> displayedBlockTag.put("item", stack.save(registries)))
            .ifRight(state -> displayedBlockTag.put("state", NbtUtils.writeBlockState(state)));
        tag.put(key, displayedBlockTag);
    }

    /**
     * 方块形式的持有方块连同方块实体数据一起保存，物品形式仍只保存物品
     */
    private static void saveHeldBlock(
        CompoundTag tag,
        @SuppressWarnings("SameParameterValue")
        String key,
        @Nullable Either<ItemStack, BlockStateAndEntity> heldBlock,
        HolderLookup.Provider registries
    ) {
        if (heldBlock == null) {
            return;
        }
        CompoundTag heldBlockTag = new CompoundTag();
        heldBlock
            .ifLeft(stack -> heldBlockTag.put("item", stack.save(registries)))
            .ifRight(held -> {
                heldBlockTag.put("state", NbtUtils.writeBlockState(held.state()));
                BlockEntity be = held.be();
                if (be != null) {
                    heldBlockTag.put("blockEntity", be.saveWithId(registries));
                }
            });
        tag.put(key, heldBlockTag);
    }

    private static @Nullable Either<ItemStack, BlockState> loadDisplayedBlock(
        CompoundTag tag,
        String key,
        HolderLookup.Provider registries
    ) {
        if (!tag.contains(key, Tag.TAG_COMPOUND)) {
            return null;
        }
        CompoundTag displayedBlockTag = tag.getCompound(key);
        if (displayedBlockTag.contains("item", Tag.TAG_COMPOUND)) {
            ItemStack stack = ItemStack.parseOptional(registries, displayedBlockTag.getCompound("item"));
            return stack.isEmpty() ? null : Either.left(stack);
        }
        if (displayedBlockTag.contains("state", Tag.TAG_COMPOUND)) {
            return Either.right(NbtUtils.readBlockState(
                registries.lookupOrThrow(Registries.BLOCK),
                displayedBlockTag.getCompound("state")
            ));
        }
        return null;
    }

    private static @Nullable Either<ItemStack, BlockState> loadLegacyDisplayedBlock(CompoundTag tag, HolderLookup.Provider registries) {
        if (!tag.contains("missingBlockItem", Tag.TAG_COMPOUND)) {
            return null;
        }
        ItemStack stack = ItemStack.parseOptional(registries, tag.getCompound("missingBlockItem"));
        return stack.isEmpty() ? null : Either.left(stack);
    }

    /**
     * 读取持有方块并在 {@code blockEntityPos} 处重建方块实体；旧数据没有方块实体数据时方块实体为空
     */
    private static @Nullable Either<ItemStack, BlockStateAndEntity> loadHeldBlock(
        CompoundTag tag,
        @SuppressWarnings("SameParameterValue")
        String key,
        BlockPos blockEntityPos,
        HolderLookup.Provider registries
    ) {
        Either<ItemStack, BlockState> displayedBlock = loadDisplayedBlock(tag, key, registries);
        if (displayedBlock == null) {
            return null;
        }
        CompoundTag heldBlockTag = tag.getCompound(key);
        if (!heldBlockTag.contains("blockEntity", Tag.TAG_COMPOUND)) {
            return displayedBlock.mapRight(BlockStateAndEntity::new);
        }
        return displayedBlock.mapRight(state -> new BlockStateAndEntity(
            state,
            BlockEntity.loadStatic(blockEntityPos, state, heldBlockTag.getCompound("blockEntity"), registries)
        ));
    }
    // endregion

    // region State
    public boolean hasBlueprint() {
        for (BlockState state : this.blueprint.states()) {
            if (!state.isAir()) {
                return true;
            }
        }
        return false;
    }

    public boolean isPickupMode() {
        return this.operation == OperationMode.PICKUP;
    }

    public void setPickupMode(boolean pickupMode) {
        this.operation = pickupMode ? OperationMode.PICKUP : OperationMode.MOVE;
        this.pointer = null;
        this.missingBlock = null;
        this.currentHeldBlock = null;
        this.expectedShuttleTarget = null;
        this.syncPositionSelection();
    }

    public boolean isSkipMissingMode() {
        return this.placement == BlueprintPlacementMode.SKIP;
    }

    public void setSkipMissingMode(boolean skipMissingMode) {
        this.placement = skipMissingMode
            ? BlueprintPlacementMode.SKIP
            : BlueprintPlacementMode.WAIT;
        this.pointer = null;
        this.missingBlock = null;
        this.syncPositionSelection();
    }

    public @Nullable BlockPos getCurrentBlueprintTargetPosition() {
        Level level = this.getLevel();
        BlockPlacementUtil.BlueprintLayout blueprintLayout = this.getBlueprintLayout();
        int orderCount = blueprintLayout.orderCount() + this.blueprint.deferredGroups().size();
        for (int orderIndex = this.currentPlacementIndex; orderIndex < orderCount; orderIndex++) {
            var target = this.blueprintTarget(blueprintLayout, orderIndex);
            if (target == null) {
                continue;
            }
            BlockPos targetPos = target.pos();
            if (level != null) {
                BlockState requiredState = target.state();
                BlockState worldState = level.getBlockState(targetPos);
                if (this.isBlueprintTargetPlaced(level, blueprintLayout, target)
                    || !worldState.canBeReplaced()
                    || !BlockPlacementUtil.isTargetUnobstructed(level, targetPos)
                    || target.blockedGroup(level, blueprintLayout)) {
                    continue;
                }
            }
            return targetPos;
        }
        return null;
    }

    public int getComparatorOutput() {
        int total = 0;
        int placed = 0;
        Level level = this.getLevel();
        if (level == null) {
            return 0;
        }
        if (this.target == TargetMode.BLUEPRINT) {
            BlockPlacementUtil.BlueprintLayout blueprintLayout = this.getBlueprintLayout();
            for (int index = 0; index < POSITION_COUNT; index++) {
                if (this.blueprint.states()[index].isAir()) {
                    continue;
                }
                total++;
                BlockState requiredState = blueprintLayout.getState(index);
                if (this.isBlueprintCellPlaced(
                    level,
                    blueprintLayout,
                    blueprintLayout.getPosition(index),
                    requiredState
                )) {
                    placed++;
                }
            }
        } else {
            for (BlockPos pos : this.getOrderedPositionTargets()) {
                total++;
                if (!level.getBlockState(pos).canBeReplaced()) {
                    placed++;
                }
            }
        }
        return total == 0 ? 0 : Math.min(15, placed * 15 / total);
    }

    public boolean isAnimationActive() {
        return this.phase != ExecutionPhase.IDLE;
    }

    public float getAnimationProgress(float partialTick) {
        if (!this.isAnimationActive()) {
            return 0.0F;
        }
        int phaseDuration = this.getPhaseDurationTicks();
        float interpolatedPhaseProgress = this.phaseProgress;
        if (this.canOperate() && phaseDuration > 0) {
            interpolatedPhaseProgress = Math.min(
                interpolatedPhaseProgress + partialTick / phaseDuration,
                1.0F
            );
        }
        float elapsedTicks = this.getPhaseStartTick() + interpolatedPhaseProgress * phaseDuration;
        return Math.min(1.0F, elapsedTicks / this.getAnimationDurationTicks());
    }

    public boolean isOverloaded() {
        BlockState state = this.getCurrentBlockState();
        return state.hasProperty(SmartBlockPlacerBlock.OVERLOAD)
            && state.getValue(SmartBlockPlacerBlock.OVERLOAD);
    }

    public boolean isRedstoneLocked() {
        BlockState state = this.getCurrentBlockState();
        return state.hasProperty(SmartBlockPlacerBlock.POWERED)
            && state.getValue(SmartBlockPlacerBlock.POWERED);
    }

    public boolean canOperate() {
        return !this.isOverloaded() && !this.isRedstoneLocked();
    }

    private BlockState getCurrentBlockState() {
        return this.level == null ? this.getBlockState() : this.level.getBlockState(this.getBlockPos());
    }
    // endregion

    // region BlockEntity - Update
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        this.saveAdditional(tag, registries);
        tag.putInt("selectionRevision", this.selectionRevision);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
    // endregion

    // region BlockEntity - Save
    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        RegistryOps<Tag> ops = registries.createSerializationContext(NbtOps.INSTANCE);
        tag.put("operation", OperationMode.CODEC.encodeStart(ops, this.operation).getOrThrow());
        tag.put("target", TargetMode.CODEC.encodeStart(ops, this.target).getOrThrow());
        tag.put("placement", BlueprintPlacementMode.CODEC.encodeStart(ops, this.placement).getOrThrow());
        tag.put("phase", ExecutionPhase.CODEC.encodeStart(ops, this.phase).getOrThrow());
        tag.putFloat("progress", this.phaseProgress);
        tag.putInt("animationTicks", this.animationTicks);
        tag.put("blueprintInventory", this.blueprintItemHandler.serializeNBT(registries));
        this.savePositionSelection(tag);
        this.saveBlueprintData(tag, registries);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("selectionRevision")) {
            this.selectionRevision = tag.getInt("selectionRevision");
        }
        RegistryOps<Tag> ops = registries.createSerializationContext(NbtOps.INSTANCE);
        if (tag.contains("operation")) {
            this.operation = OperationMode.CODEC.parse(ops, tag.get("operation")).result().orElse(OperationMode.PICKUP);
        }
        if (tag.contains("target")) {
            this.target = TargetMode.CODEC.parse(ops, tag.get("target")).result().orElse(TargetMode.POSITION);
        }
        if (tag.contains("placement")) {
            this.placement = BlueprintPlacementMode.CODEC.parse(ops, tag.get("placement")).result().orElse(BlueprintPlacementMode.SKIP);
        }
        this.loadLegacyModeData(tag, ops);
        if (tag.contains("phase")) {
            this.phase = ExecutionPhase.CODEC.parse(ops, tag.get("phase")).result().orElse(ExecutionPhase.IDLE);
        }
        this.phaseProgress = tag.getFloat("progress");
        this.animationTicks = tag.contains("animationTicks") ? tag.getInt("animationTicks") : DEFAULT_PLACEMENT_INTERVAL;
        this.phaseElapsedTicks = Math.round(this.phaseProgress * this.getPhaseDurationTicks());
        this.loadBlueprintItem(tag, registries);
        this.loadPositionSelection(tag);
        this.loadBlueprintData(tag, registries);
        this.target = this.blueprintItemHandler.getStackInSlot(0).isEmpty()
            ? TargetMode.POSITION
            : TargetMode.BLUEPRINT;
        this.pointer = null;
    }

    private void loadBlueprintItem(CompoundTag tag, HolderLookup.Provider registries) {
        this.loadingBlueprintInventory = true;
        try {
            if (tag.contains("blueprintInventory", Tag.TAG_COMPOUND)) {
                CompoundTag inventory = tag.getCompound("blueprintInventory");
                // 蓝图规划合并默认库存后会同时保留两种格式，外来格式必须先于默认空库存读取。
                if (inventory.contains("stacks", Tag.TAG_LIST)) {
                    ItemStack item = loadLegacyBlueprintItem(inventory.getList("stacks", Tag.TAG_COMPOUND), registries);
                    this.blueprintItemHandler.setStackInSlot(0, item);
                } else {
                    this.blueprintItemHandler.deserializeNBT(registries, inventory);
                }
            } else {
                this.loadLegacyBlueprintItem(tag, registries);
            }
        } finally {
            this.loadingBlueprintInventory = false;
        }
    }

    private void loadLegacyModeData(CompoundTag tag, RegistryOps<Tag> ops) {
        if (!tag.contains("operation") && tag.contains("isPickupMode", Tag.TAG_BYTE)) {
            this.operation = tag.getBoolean("isPickupMode") ? OperationMode.PICKUP : OperationMode.MOVE;
        }
        if (tag.contains("placement")) {
            return;
        }
        if (tag.contains("blueprintPlacementMode")) {
            this.placement = BlueprintPlacementMode.CODEC.parse(ops, tag.get("blueprintPlacementMode"))
                .result().orElse(BlueprintPlacementMode.SKIP);
        } else if (tag.contains("isSkipMissingMode", Tag.TAG_BYTE)) {
            this.placement = tag.getBoolean("isSkipMissingMode")
                ? BlueprintPlacementMode.SKIP
                : BlueprintPlacementMode.WAIT;
        }
    }

    private void loadLegacyBlueprintItem(CompoundTag tag, HolderLookup.Provider registries) {
        ItemStack blueprintItem = ItemStack.EMPTY;
        if (tag.contains("diskInventory", Tag.TAG_COMPOUND)) {
            blueprintItem = ItemStack.parseOptional(registries, tag.getCompound("diskInventory"));
        } else if (tag.contains("diskInventory", Tag.TAG_LIST)) {
            blueprintItem = loadLegacyBlueprintItem(tag.getList("diskInventory", Tag.TAG_COMPOUND), registries);
        }
        if (blueprintItem.isEmpty() && tag.contains("Items", Tag.TAG_LIST)) {
            blueprintItem = loadLegacyBlueprintItem(tag.getList("Items", Tag.TAG_COMPOUND), registries);
        }
        if (blueprintItem.is(ModItems.STRUCTURE_DISK.get())) {
            this.blueprintItemHandler.setStackInSlot(0, blueprintItem);
        }
    }

    private static ItemStack loadLegacyBlueprintItem(ListTag items, HolderLookup.Provider registries) {
        for (int index = 0; index < items.size(); index++) {
            CompoundTag entry = items.getCompound(index);
            CompoundTag itemTag = entry.contains("Item", Tag.TAG_COMPOUND)
                ? entry.getCompound("Item")
                : entry;
            ItemStack stack = ItemStack.parseOptional(registries, itemTag);
            if (stack.is(ModItems.STRUCTURE_DISK.get())) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }
    // endregion

    // region IPowerConsumer
    @Override
    public int getInputPower() {
        // 耗电与放置速度成反比，基准为默认间隔 20 tick 时的功率
        return getInputPowerFor(this.target.getPower());
    }

    @Override
    public @Nullable Level getCurrentLevel() {
        return this.level;
    }

    @Override
    public BlockPos getPos() {
        return this.getBlockPos();
    }

    @Override
    public IItemHandler getItemHandler() {
        return this.blueprintItemHandler;
    }
    // endregion

    // region MenuProvider
    @Override
    public Component getDisplayName() {
        return Component.translatable("block.anvilcraft.smart_block_placer");
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new SmartBlockPlacerMenu(ModMenuTypes.SMART_BLOCK_PLACER.get(), containerId, inventory, this);
    }

    @Override
    public void writeClientSideData(AbstractContainerMenu menu, RegistryFriendlyByteBuf buffer) {
        buffer.writeBlockPos(this.getBlockPos());
    }
    // endregion

    // region IDiskCloneable
    @Override
    public void storeDiskData(CompoundTag tag) {
        if (this.getLevel() == null) {
            return;
        }
        RegistryOps<Tag> ops = this.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
        tag.put("operation", OperationMode.CODEC.encodeStart(ops, this.operation).getOrThrow());
        tag.put("target", TargetMode.CODEC.encodeStart(ops, this.target).getOrThrow());
        tag.put("placement", BlueprintPlacementMode.CODEC.encodeStart(ops, this.placement).getOrThrow());
        this.savePositionSelection(tag);
    }

    @Override
    public void applyDiskData(CompoundTag data) {
        if (this.getLevel() == null) {
            return;
        }
        RegistryOps<Tag> ops = this.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
        if (data.contains("operation")) {
            OperationMode.CODEC.parse(ops, data.get("operation")).result()
                .ifPresent(operation -> this.operation = operation);
        }
        if (data.contains("target")) {
            TargetMode.CODEC.parse(ops, data.get("target")).result()
                .ifPresent(target -> this.target = target);
        }
        if (data.contains("placement")) {
            BlueprintPlacementMode.CODEC.parse(ops, data.get("placement")).result()
                .ifPresent(placement -> this.placement = placement);
        }
        this.loadLegacyModeData(data, ops);
        if (this.placement == BlueprintPlacementMode.SKIP) {
            this.missingBlock = null;
        }
        this.loadPositionSelection(data);
        this.resetExecutionState();
        this.syncPositionSelection();
    }
    // endregion

    // region Modes
    public enum OperationMode implements StringRepresentable {
        PICKUP,
        MOVE,
        ;

        public static final Codec<OperationMode> CODEC = StringRepresentable.fromEnum(OperationMode::values);

        @Override
        public String getSerializedName() {
            return this.name().toLowerCase(Locale.ROOT);
        }
    }

    @Getter
    public enum TargetMode implements StringRepresentable {
        POSITION(16),
        BLUEPRINT(128),
        ;

        public static final Codec<TargetMode> CODEC = StringRepresentable.fromEnum(TargetMode::values);
        private final int power;

        TargetMode(int power) {
            this.power = power;
        }

        @Override
        public String getSerializedName() {
            return this.name().toLowerCase(Locale.ROOT);
        }
    }

    @Getter
    public enum BlueprintPlacementMode implements StringRepresentable {
        SKIP,
        WAIT,
        ;

        public static final Codec<BlueprintPlacementMode> CODEC = StringRepresentable.fromEnum(BlueprintPlacementMode::values);

        @Override
        public String getSerializedName() {
            return this.name().toLowerCase(Locale.ROOT);
        }
    }

    @Getter
    public enum ExecutionPhase implements StringRepresentable {
        IDLE,
        PREPARE,
        EXTEND,
        RESET,
        ;

        public static final Codec<ExecutionPhase> CODEC = StringRepresentable.fromEnum(ExecutionPhase::values);

        @Override
        public String getSerializedName() {
            return this.name().toLowerCase(Locale.ROOT);
        }
    }
    // endregion
}
