package dev.dubhe.anvilcraft.block.entity;

import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.api.fluid.FluidBottleInteraction;
import dev.dubhe.anvilcraft.api.fluid.IFluidResourceHandlerHolder;
import dev.dubhe.anvilcraft.api.fluid.network.FluidNetworkManager;
import dev.dubhe.anvilcraft.block.container.FluidTankBlock;
import dev.dubhe.anvilcraft.init.block.ModBlockEntities;
import dev.dubhe.anvilcraft.init.block.ModBlocks;
import dev.dubhe.anvilcraft.util.TankUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.redstone.Redstone;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.common.world.AuxiliaryLightManager;
import net.neoforged.neoforge.fluids.FluidInstance;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.fluid.FluidUtil;
import net.neoforged.neoforge.transfer.transaction.Transaction;

public class FluidTankBlockEntity extends BlockEntity implements IFluidResourceHandlerHolder {
    public static final int BASE_CAPACITY = 16 * FluidInstance.BUCKET_VOLUME;
    /**
     * 储罐被视为无限的容量阈值（mB），运行时读取配置。
     */

    public static int infinityThreshold() {
        return AnvilCraft.CONFIG.machines.fluidTankInfinityThreshold;
    }

    private static final int CHECK_INTERVAL = 100;

    private final SingleFluidTankHandler tank = new SingleFluidTankHandler(
        FluidTankBlockEntity.BASE_CAPACITY,
        FluidTankBlockEntity.infinityThreshold(),
        this::onTankChanged
    );
    private int tickCounter;

    public FluidTankBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState blockState) {
        super(type, pos, blockState);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (this.level != null && !this.level.isClientSide()) {
            this.refreshDispose();
            FluidNetworkManager.INSTANCE.addContainer(this.level, this.getBlockPos());
        }
    }

    @Override
    public void setRemoved() {
        if (this.level != null && !this.level.isClientSide()) {
            FluidNetworkManager.INSTANCE.removeContainer(this.level, this.getBlockPos());
        }
        super.setRemoved();
    }

    public void onFormed() {
        this.tank.setEnhanced(true);
    }

    public void onUnformed() {
        this.tank.setEnhanced(false);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, FluidTankBlockEntity entity) {
        if (level.isClientSide() || ++entity.tickCounter % FluidTankBlockEntity.CHECK_INTERVAL != 0) return;
        boolean valid = TankUtil.isMengerStructure(level, pos, 3);
        if (entity.tank.isEnhanced() && !valid) {
            entity.onUnformed();
        } else if (!entity.tank.isEnhanced() && valid) {
            entity.onFormed();
        }
    }

    private void onTankChanged() {
        this.setChanged();
        this.updateLightLevel();
        if (this.level != null) {
            this.level.sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), Block.UPDATE_ALL);
        }
    }

    private void updateLightLevel() {
        if (this.level == null) return;
        AuxiliaryLightManager manager = this.level.getAuxLightManager(this.getBlockPos());
        if (manager == null) return;
        FluidStack fluid = this.tank.getFluid();
        float fill = Math.min(1.0F, (float) this.tank.getFluidAmount() / this.tank.getCapacity());
        manager.setLightAt(this.getBlockPos(), (int) Math.ceil(fluid.getFluid().getLightEmission() * fill));
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        this.tank.serialize(output.child("Tank"));
    }

    @Override
    public void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.tank.deserialize(input.childOrEmpty("Tank"));
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
        this.tank.serialize(output);
        tag.put("Tank", output.buildResult());
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void removeComponentsFromTag(ValueOutput output) {
        super.removeComponentsFromTag(output);
        output.discard("Tank");
        this.tank.serializeForItem(output.child("Tank"));
    }

    public void saveToDrop(ItemStack stack, HolderLookup.Provider registries) {
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
        this.saveCustomOnly(output);
        this.removeComponentsFromTag(output);
        output.discard("Tank");
        this.tank.serializeForDrop(output.child("Tank"));
        BlockItem.setBlockEntityData(stack, this.getType(), output);
        stack.applyComponents(this.collectComponents());
    }

    public static boolean isEmptyItem(ItemStack stack, HolderLookup.Provider registries) {
        if (!stack.is(ModBlocks.FLUID_TANK.asItem())) return false;
        return FluidTankBlockEntity.readItemTank(stack, registries).getFluid().isEmpty();
    }

    public static FluidStack containedFluid(ItemStack stack, HolderLookup.Provider registries) {
        if (!stack.is(ModBlocks.FLUID_TANK.asItem())) return FluidStack.EMPTY;
        return FluidTankBlockEntity.readItemTank(stack, registries).getFluid();
    }

    public static int remainingCapacity(ItemStack stack, HolderLookup.Provider registries) {
        if (!stack.is(ModBlocks.FLUID_TANK.asItem())) return 0;
        return Math.max(0, BASE_CAPACITY - FluidTankBlockEntity.readItemTank(stack, registries).getFluidAmount());
    }

    public static ItemStack fillItem(ItemStack stack, FluidStack fluid, HolderLookup.Provider registries) {
        if (fluid.isEmpty() || !FluidTankBlockEntity.isEmptyItem(stack, registries)) return ItemStack.EMPTY;

        SingleFluidTankHandler itemTank = new SingleFluidTankHandler(
            FluidTankBlockEntity.BASE_CAPACITY,
            FluidTankBlockEntity.infinityThreshold(),
            () -> {}
        );
        try (Transaction transaction = Transaction.openRoot()) {
            int inserted = itemTank.insert(FluidResource.of(fluid), fluid.getAmount(), transaction);
            if (inserted != fluid.getAmount()) return ItemStack.EMPTY;
            transaction.commit();
        }

        ItemStack result = stack.copyWithCount(1);
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
        itemTank.serializeForItem(output.child("Tank"));
        BlockItem.setBlockEntityData(result, ModBlockEntities.FLUID_TANK.get(), output);
        return result;
    }

    /** 抽取单件储罐物品中的流体并更新物品；预留材料时应传入副本。 */
    public static int drainItem(ItemStack stack, FluidStack fluid, HolderLookup.Provider registries) {
        if (stack.getCount() != 1 || !stack.is(ModBlocks.FLUID_TANK.asItem()) || fluid.isEmpty()) {
            return 0;
        }
        SingleFluidTankHandler itemTank = readItemTank(stack, registries);
        int amount;
        try (Transaction transaction = Transaction.openRoot()) {
            amount = itemTank.extract(FluidResource.of(fluid), fluid.getAmount(), transaction);
            transaction.commit();
        }
        if (amount > 0) {
            saveItemTank(stack, itemTank, registries);
        }
        return amount;
    }

    /** 向单件储罐物品补充流体并更新物品，返回实际接收量。 */
    public static int insertIntoItem(ItemStack stack, FluidStack fluid, HolderLookup.Provider registries) {
        if (stack.getCount() != 1 || !stack.is(ModBlocks.FLUID_TANK.asItem()) || fluid.isEmpty()) {
            return 0;
        }
        SingleFluidTankHandler itemTank = readItemTank(stack, registries);
        int amount;
        try (Transaction transaction = Transaction.openRoot()) {
            amount = itemTank.insert(FluidResource.of(fluid), fluid.getAmount(), transaction);
            transaction.commit();
        }
        if (amount > 0) {
            saveItemTank(stack, itemTank, registries);
        }
        return amount;
    }

    /**
     * 直接把物品里的流体改写为目标值。
     *
     * <p>纯数据写入，不开事务：物品流体能力是在调用方的事务里执行的，
     * 这里再开根事务会触发 NeoForge 的「同一线程只能有一个根事务」。</p>
     *
     * @param stack      储罐物品（数量必须为 1）
     * @param fluid      目标内容物；空栈表示清空
     * @param registries 注册表
     */
    public static void writeItemFluid(ItemStack stack, FluidStack fluid, HolderLookup.Provider registries) {
        if (stack.getCount() != 1 || !stack.is(ModBlocks.FLUID_TANK.asItem())) {
            return;
        }
        TypedEntityData<?> existing = stack.get(DataComponents.BLOCK_ENTITY_DATA);
        CompoundTag data = existing == null ? new CompoundTag() : existing.copyTagWithoutId();
        CompoundTag tank = data.getCompoundOrEmpty("Tank");
        boolean enhanced = tank.getBooleanOr("Enhanced", false);
        data.remove("Tank");
        if (!fluid.isEmpty()) {
            TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
            output.store("Fluid", FluidStack.OPTIONAL_CODEC, fluid);
            output.putBoolean("Enhanced", enhanced);
            output.putBoolean("Infinite", tank.getBooleanOr("Infinite", false)
                && fluid.getAmount() == FluidTankBlockEntity.infinityThreshold());
            data.put("Tank", output.buildResult());
        }
        if (data.isEmpty()) {
            stack.remove(DataComponents.BLOCK_ENTITY_DATA);
        } else {
            stack.set(
                DataComponents.BLOCK_ENTITY_DATA,
                TypedEntityData.of(ModBlockEntities.FLUID_TANK.get(), data)
            );
        }
    }

    private static void saveItemTank(ItemStack stack, SingleFluidTankHandler itemTank, HolderLookup.Provider registries) {
        TypedEntityData<?> existing = stack.get(DataComponents.BLOCK_ENTITY_DATA);
        CompoundTag data = existing == null ? new CompoundTag() : existing.copyTagWithoutId();
        data.remove("Tank");
        if (itemTank.getFluidAmount() > 0) {
            TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
            itemTank.serializeForItem(output);
            data.put("Tank", output.buildResult());
        }
        if (data.isEmpty()) {
            // 倒空的储罐要退回合成产物的状态，否则残留的方块实体数据会让它堆不上正常储罐
            stack.remove(DataComponents.BLOCK_ENTITY_DATA);
        } else {
            stack.set(DataComponents.BLOCK_ENTITY_DATA, TypedEntityData.of(ModBlockEntities.FLUID_TANK.get(), data));
        }
    }

    private static SingleFluidTankHandler readItemTank(ItemStack stack, HolderLookup.Provider registries) {
        SingleFluidTankHandler itemTank = new SingleFluidTankHandler(
            FluidTankBlockEntity.BASE_CAPACITY,
            FluidTankBlockEntity.infinityThreshold(),
            () -> {}
        );
        itemTank.deserialize(TagValueInput.create(ProblemReporter.DISCARDING, registries, FluidTankBlockEntity.getTankData(stack)));
        return itemTank;
    }

    private static CompoundTag getTankData(ItemStack stack) {
        TypedEntityData<?> data = stack.get(DataComponents.BLOCK_ENTITY_DATA);
        return data == null ? new CompoundTag() : data.copyTagWithoutId().getCompoundOrEmpty("Tank");
    }

    public boolean onPlayerUse(Player player, InteractionHand hand) {
        if (this.level != null
            && FluidBottleInteraction.tryInteract(player, hand, this.getFluidHandler(), this.level, this.getBlockPos())) {
            return true;
        }
        try (Transaction transaction = Transaction.openRoot()) {
            boolean success = FluidUtil.interactWithFluidHandler(player, hand, this.getBlockPos(), this.getFluidHandler(), transaction);
            if (success) transaction.commit();
            return success;
        }
    }

    public int getRedstoneSignal() {
        int amount = this.tank.getFluidAmount();
        int capacity = this.tank.getCapacity();
        int strength = amount == 0 ? 0 : amount * (Redstone.SIGNAL_MAX - 1) / capacity + 1;
        return Math.clamp(strength, Redstone.SIGNAL_MIN, Redstone.SIGNAL_MAX);
    }

    @Override
    public ResourceHandler<FluidResource> getFluidHandler() {
        this.refreshDispose();
        return this.tank;
    }

    public void refreshDispose() {
        if (this.level == null || this.level.isClientSide()) return;
        this.tank.setDispose(FluidTankBlock.hasAdjacentMengerSponge(this.level, this.getBlockPos()));
    }

    public boolean isInfinite() {
        return this.tank.isInfinite();
    }

    public boolean containsInfiniteFluid() {
        return this.tank.getFluidAmount() >= FluidTankBlockEntity.infinityThreshold();
    }
}
