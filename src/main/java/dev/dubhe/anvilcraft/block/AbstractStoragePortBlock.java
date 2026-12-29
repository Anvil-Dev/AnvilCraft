package dev.dubhe.anvilcraft.block;

import dev.dubhe.anvilcraft.api.IStoragePort;
import dev.dubhe.anvilcraft.api.hammer.IHammerRemovable;
import dev.dubhe.anvilcraft.api.storage.StoragePortTopologies;
import dev.dubhe.anvilcraft.block.container.storage.HyperdimensionStorageStationBlock;
import dev.dubhe.anvilcraft.block.state.StoragePortType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

import java.util.List;
import javax.annotation.Nullable;

/**
 * 仓储端口方块父类：把左右键行为重定向到 {@link IStoragePort} 的实现。
 *
 * <p>右键走原版方块交互入口，转发给 {@link IStoragePort#onRightClick}；左键没有原版方块入口
 * （挖掘在网络层被事件拦截），因此由 {@link #interceptsLeftClick} 判定是否拦截挖掘、
 * {@link #onLeftClick} 执行服务端行为，两者分别由左键事件与取出请求包调用。</p>
 *
 * <p>三个端口都没有容积以外的特殊交互，渲染形状统一为模型，故一并放在父类里。
 * 外观由 {@link #TYPE} 决定：连接的核心是潜影集装箱还是超维存储站，
 * 由各端口方块实体在重校验相连关系时用 {@link #refreshType} 刷新。</p>
 */
public abstract class AbstractStoragePortBlock extends BaseEntityBlock implements IHammerRemovable {
    /** 端口外观类型：连接的核心是潜影集装箱（sc）还是超维存储站（hd） */
    public static final EnumProperty<StoragePortType> TYPE = EnumProperty.create("type", StoragePortType.class);

    protected AbstractStoragePortBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(
            this.stateDefinition.any().setValue(AbstractStoragePortBlock.TYPE, StoragePortType.SHULKER_CONTAINER)
        );
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AbstractStoragePortBlock.TYPE);
    }

    /**
     * 按连通组件的核心刷新端口外观：唯一核心是超维存储站时显示 hd，其余情况显示 sc。
     *
     * <p>未连接核心、连接多个核心（连通组件接触多个核心时不工作）以及核心仍是潜影集装箱时
     * 都回到 sc。外观在服务端推导，经方块状态同步给客户端。</p>
     *
     * @param level 世界
     * @param pos   端口位置
     * @param core  连通组件接触到的唯一核心主方块坐标；没有核心或连接多个核心时为 null
     */
    public static void refreshType(Level level, BlockPos pos, @Nullable BlockPos core) {
        if (level.isClientSide) {
            return;
        }
        BlockState state = level.getBlockState(pos);
        if (!state.hasProperty(AbstractStoragePortBlock.TYPE)) {
            return;
        }
        StoragePortType type = core != null && level.getBlockState(core).getBlock() instanceof HyperdimensionStorageStationBlock
            ? StoragePortType.HYPERDIMENSION
            : StoragePortType.SHULKER_CONTAINER;
        if (state.getValue(AbstractStoragePortBlock.TYPE) != type) {
            level.setBlock(pos, state.setValue(AbstractStoragePortBlock.TYPE, type), Block.UPDATE_ALL);
        }
    }

    @Override
    protected ItemInteractionResult useItemOn(
        ItemStack stack,
        BlockState state,
        Level level,
        BlockPos pos,
        Player player,
        InteractionHand hand,
        BlockHitResult hitResult
    ) {
        if (hand != InteractionHand.MAIN_HAND) {
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (!(level.getBlockEntity(pos) instanceof IStoragePort port)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        List<IStoragePort> ports = port.interactionPorts(level);
        return port.onClick(ClickAction.SECONDARY, player, hand, ports)
            ? ItemInteractionResult.sidedSuccess(level.isClientSide())
            : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    /**
     * 该左键是否属于端口行为（拦截挖掘）。
     *
     * @param player 玩家
     * @param hit    左键命中点；无法取得时为 null
     * @return 是否拦截挖掘
     */
    public boolean interceptsLeftClick(Level level, BlockPos pos, Player player, @Nullable BlockHitResult hit) {
        return level.getBlockEntity(pos) instanceof IStoragePort port && port.interceptsLeftClick(player, hit);
    }

    /**
     * 执行端口的左键行为（仅服务端调用）。
     *
     * @return 是否已处理
     */
    public boolean onLeftClick(Level level, BlockPos pos, Player player) {
        if (!(level.getBlockEntity(pos) instanceof IStoragePort port)) {
            return false;
        }
        List<IStoragePort> ports = port.interactionPorts(level);
        return port.onClick(ClickAction.PRIMARY, player, InteractionHand.MAIN_HAND, ports);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!level.isClientSide && !state.is(oldState.getBlock())) {
            StoragePortTopologies.invalidate(level);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        super.onRemove(state, level, pos, newState, movedByPiston);
        if (!level.isClientSide && !state.is(newState.getBlock())) {
            StoragePortTopologies.invalidate(level);
        }
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }
}
