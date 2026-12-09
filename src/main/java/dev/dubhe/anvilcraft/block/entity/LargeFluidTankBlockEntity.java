package dev.dubhe.anvilcraft.block.entity;

import com.mojang.serialization.Codec;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.api.fluid.FluidBottleInteraction;
import dev.dubhe.anvilcraft.api.fluid.IFluidResourceHandlerHolder;
import dev.dubhe.anvilcraft.api.fluid.network.FluidNetworkManager;
import dev.dubhe.anvilcraft.block.container.LargeFluidTankBlock;
import dev.dubhe.anvilcraft.block.state.Cube3x3PartHalf;
import dev.dubhe.anvilcraft.init.block.ModBlockEntities;
import dev.dubhe.anvilcraft.init.block.ModBlocks;
import dev.dubhe.anvilcraft.util.TankUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Vec3i;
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

import java.util.List;

public class LargeFluidTankBlockEntity extends BlockEntity implements IFluidResourceHandlerHolder {
    public static final int BASE_CAPACITY = 512 * FluidInstance.BUCKET_VOLUME;
    /**
     * 储罐被视为无限的容量阈值（mB），运行时读取配置。
     */

    public static int infinityThreshold() {
        return AnvilCraft.CONFIG.machines.fluidTankInfinityThreshold;
    }

    private static final int CHECK_INTERVAL = 100;

    private final MultiFluidTankHandler tank = new MultiFluidTankHandler(
        LargeFluidTankBlockEntity.BASE_CAPACITY,
        LargeFluidTankBlockEntity.infinityThreshold(),
        this::onTankChanged
    );
    private int tickCounter;

    public LargeFluidTankBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState blockState) {
        super(type, pos, blockState);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (this.level != null && !this.level.isClientSide()) {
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

    private void onTankChanged() {
        this.setChangedForAllParts();
        this.updateLightLevel();
        if (this.level != null) {
            this.level.sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), Block.UPDATE_ALL);
        }
    }

    private void setChangedForAllParts() {
        if (this.level == null) return;
        BlockPos pos = this.getBlockPos();
        BlockState state = this.getBlockState();
        if (!(state.getBlock() instanceof LargeFluidTankBlock block)) return;
        Vec3i baseOffset = block.getOffset(state);
        for (Cube3x3PartHalf part : block.getParts()) {
            BlockEntity blockEntity = this.level.getBlockEntity(pos.subtract(baseOffset).offset(part.getOffset()));
            if (blockEntity != null) blockEntity.setChanged();
        }
    }

    public void tick() {
        if (!this.isMainPart()) return;
        if (++this.tickCounter % LargeFluidTankBlockEntity.CHECK_INTERVAL == 0 && this.level != null && !this.level.isClientSide()) {
            boolean valid = TankUtil.isMengerStructure(this.level, this.getBlockPos(), 9);
            if (this.tank.isEnhanced() && !valid) {
                this.onUnformed();
            } else if (!this.tank.isEnhanced() && valid) {
                this.onFormed();
            }
        }
    }

    public void onFormed() {
        this.tank.setEnhanced(true);
    }

    public void onUnformed() {
        this.tank.setEnhanced(false);
    }

    private void updateLightLevel() {
        if (this.level == null) return;
        AuxiliaryLightManager manager = this.level.getAuxLightManager(this.getBlockPos());
        if (manager != null) manager.setLightAt(this.getBlockPos(), this.computeLightLevel());
    }

    private int computeLightLevel() {
        int lightLevel = 0;
        for (FluidStack stack : this.tank.copyFluids()) {
            lightLevel = Math.max(lightLevel, stack.getFluid().getLightEmission());
        }
        long renderCapacity = this.tank.isEnhanced()
            ? LargeFluidTankBlockEntity.infinityThreshold()
            : LargeFluidTankBlockEntity.BASE_CAPACITY;
        double fill = Math.min(1.0, (double) this.tank.getTotalAmount() / renderCapacity);
        return (int) Math.ceil(lightLevel * fill);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        this.tank.serialize(output.child("Tank"));
    }

    @Override
    protected void loadAdditional(ValueInput input) {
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
        this.getMainPart().tank.serializeForItem(output.child("Tank"));
    }

    public void saveToDrop(ItemStack stack, HolderLookup.Provider registries) {
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
        this.saveCustomOnly(output);
        this.removeComponentsFromTag(output);
        output.discard("Tank");
        this.getMainPart().tank.serializeForDrop(output.child("Tank"));
        BlockItem.setBlockEntityData(stack, this.getType(), output);
        stack.applyComponents(this.collectComponents());
    }

    public static boolean isEmptyItem(ItemStack stack, HolderLookup.Provider registries) {
        if (!stack.is(ModBlocks.LARGE_FLUID_TANK.asItem())) return false;
        return LargeFluidTankBlockEntity.readItemTank(stack, registries).getTotalAmount() == 0;
    }

    public static List<FluidStack> containedFluids(ItemStack stack, HolderLookup.Provider registries) {
        if (!stack.is(ModBlocks.LARGE_FLUID_TANK.asItem())) return List.of();
        return LargeFluidTankBlockEntity.readItemTank(stack, registries).copyFluids();
    }

    public static int remainingCapacity(ItemStack stack, HolderLookup.Provider registries) {
        if (!stack.is(ModBlocks.LARGE_FLUID_TANK.asItem())) return 0;
        long stored = LargeFluidTankBlockEntity.readItemTank(stack, registries).getTotalAmount();
        return (int) Math.max(0, BASE_CAPACITY - stored);
    }

    public static ItemStack fillItem(
        ItemStack stack,
        List<FluidStack> fluids,
        HolderLookup.Provider registries
    ) {
        if (fluids.isEmpty() || !LargeFluidTankBlockEntity.isEmptyItem(stack, registries)) return ItemStack.EMPTY;

        MultiFluidTankHandler itemTank = new MultiFluidTankHandler(
            LargeFluidTankBlockEntity.BASE_CAPACITY,
            LargeFluidTankBlockEntity.infinityThreshold(),
            () -> {}
        );
        try (Transaction transaction = Transaction.openRoot()) {
            for (FluidStack fluid : fluids) {
                if (fluid.isEmpty()) return ItemStack.EMPTY;
                int inserted = itemTank.insert(FluidResource.of(fluid), fluid.getAmount(), transaction);
                if (inserted != fluid.getAmount()) return ItemStack.EMPTY;
            }
            transaction.commit();
        }

        ItemStack result = stack.copyWithCount(1);
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
        itemTank.serializeForItem(output.child("Tank"));
        BlockItem.setBlockEntityData(result, ModBlockEntities.LARGE_FLUID_TANK.get(), output);
        return result;
    }

    /** 抽取单件储罐物品中的流体并更新物品；预留材料时应传入副本。 */
    public static int drainItem(ItemStack stack, FluidStack fluid, HolderLookup.Provider registries) {
        if (stack.getCount() != 1 || !stack.is(ModBlocks.LARGE_FLUID_TANK.asItem()) || fluid.isEmpty()) {
            return 0;
        }
        MultiFluidTankHandler itemTank = readItemTank(stack, registries);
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
        if (stack.getCount() != 1 || !stack.is(ModBlocks.LARGE_FLUID_TANK.asItem()) || fluid.isEmpty()) {
            return 0;
        }
        MultiFluidTankHandler itemTank = readItemTank(stack, registries);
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
     * 直接把物品里的流体列表改写为目标值。
     *
     * <p>纯数据写入，不开事务，原因同 {@link FluidTankBlockEntity#writeItemFluid}。</p>
     *
     * @param stack      大储罐物品（数量必须为 1）
     * @param fluids     目标内容物；空列表表示清空
     * @param registries 注册表
     */
    public static void writeItemFluids(
        ItemStack stack, List<FluidStack> fluids, HolderLookup.Provider registries
    ) {
        if (stack.getCount() != 1 || !stack.is(ModBlocks.LARGE_FLUID_TANK.asItem())) {
            return;
        }
        TypedEntityData<?> existing = stack.get(DataComponents.BLOCK_ENTITY_DATA);
        CompoundTag data = existing == null ? new CompoundTag() : existing.copyTagWithoutId();
        CompoundTag tank = data.getCompoundOrEmpty("Tank");
        boolean enhanced = tank.getBooleanOr("Enhanced", false);
        List<FluidStack> kept = fluids.stream().filter(fluid -> !fluid.isEmpty()).toList();
        data.remove("Tank");
        if (!kept.isEmpty()) {
            TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
            output.store("Fluids", FluidStack.OPTIONAL_CODEC.listOf(), kept);
            output.store("Infinite", Codec.BOOL.listOf(), kept.stream().map(fluid -> false).toList());
            output.putBoolean("Enhanced", enhanced);
            data.put("Tank", output.buildResult());
        }
        if (data.isEmpty()) {
            stack.remove(DataComponents.BLOCK_ENTITY_DATA);
        } else {
            stack.set(
                DataComponents.BLOCK_ENTITY_DATA,
                TypedEntityData.of(ModBlockEntities.LARGE_FLUID_TANK.get(), data)
            );
        }
    }

    private static void saveItemTank(ItemStack stack, MultiFluidTankHandler itemTank, HolderLookup.Provider registries) {
        TypedEntityData<?> existing = stack.get(DataComponents.BLOCK_ENTITY_DATA);
        CompoundTag data = existing == null ? new CompoundTag() : existing.copyTagWithoutId();
        data.remove("Tank");
        if (itemTank.getTotalAmount() > 0) {
            TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
            itemTank.serializeForItem(output);
            data.put("Tank", output.buildResult());
        }
        if (data.isEmpty()) {
            // 倒空的储罐要退回合成产物的状态，否则残留的方块实体数据会让它堆不上正常储罐
            stack.remove(DataComponents.BLOCK_ENTITY_DATA);
        } else {
            stack.set(DataComponents.BLOCK_ENTITY_DATA, TypedEntityData.of(ModBlockEntities.LARGE_FLUID_TANK.get(), data));
        }
    }

    private static MultiFluidTankHandler readItemTank(ItemStack stack, HolderLookup.Provider registries) {
        MultiFluidTankHandler itemTank = new MultiFluidTankHandler(
            LargeFluidTankBlockEntity.BASE_CAPACITY,
            LargeFluidTankBlockEntity.infinityThreshold(),
            () -> {}
        );
        itemTank.deserialize(TagValueInput.create(ProblemReporter.DISCARDING, registries, LargeFluidTankBlockEntity.getTankData(stack)));
        return itemTank;
    }

    private static CompoundTag getTankData(ItemStack stack) {
        TypedEntityData<?> data = stack.get(DataComponents.BLOCK_ENTITY_DATA);
        return data == null ? new CompoundTag() : data.copyTagWithoutId().getCompoundOrEmpty("Tank");
    }

    public boolean onPlayerUse(Player player, InteractionHand hand) {
        return this.onPlayerUse(player, hand, this.getFluidHandler());
    }

    public boolean onPlayerUse(Player player, InteractionHand hand, double hitY) {
        LargeFluidTankBlockEntity main = this.getMainPart();
        List<TankFluidLayer> layers = TankFluidLayer.of(main.tank.copyFluids(), main.tank.isEnhanced());
        FluidStack fluid = TankFluidLayer.atHeight(layers, hitY - main.getBlockPos().getY());
        return main.onPlayerUse(player, hand, main.tank.accessLayer(fluid));
    }

    private boolean onPlayerUse(Player player, InteractionHand hand, ResourceHandler<FluidResource> handler) {
        if (this.level != null
            && FluidBottleInteraction.tryInteract(player, hand, handler, this.level, this.getBlockPos())) {
            return true;
        }
        try (Transaction transaction = Transaction.openRoot()) {
            boolean success = FluidUtil.interactWithFluidHandler(player, hand, this.getBlockPos(), handler, transaction);
            if (success) transaction.commit();
            return success;
        }
    }

    public int getRedstoneSignal() {
        MultiFluidTankHandler mainTank = this.getMainPart().tank;
        long amount = mainTank.getTotalAmount();
        int capacity = mainTank.isEnhanced() ? LargeFluidTankBlockEntity.infinityThreshold() : LargeFluidTankBlockEntity.BASE_CAPACITY;
        int strength = amount == 0
            ? 0
            : (int) (Math.min(amount, capacity) * (Redstone.SIGNAL_MAX - 1) / capacity) + 1;
        return Math.clamp(strength, Redstone.SIGNAL_MIN, Redstone.SIGNAL_MAX);
    }

    @Override
    public ResourceHandler<FluidResource> getFluidHandler() {
        return this.getMainPart().tank;
    }

    public boolean isMainPart() {
        return ModBlocks.LARGE_FLUID_TANK.get().isMainPart(this.getBlockState());
    }

    private LargeFluidTankBlockEntity getMainPart() {
        LargeFluidTankBlock block = ModBlocks.LARGE_FLUID_TANK.get();
        BlockPos mainPartPos = block.getMainPartPos(this.getBlockPos(), this.getBlockState());
        if (this.level == null) return this;
        BlockEntity mainPart = this.level.getBlockEntity(mainPartPos);
        return mainPart instanceof LargeFluidTankBlockEntity mainTank ? mainTank : this;
    }

    public boolean isEnhanced() {
        return this.getMainPart().tank.isEnhanced();
    }

    public boolean isInfinite(FluidStack fluid) {
        return this.getMainPart().tank.isInfinite(fluid);
    }

    public boolean containsInfiniteFluid() {
        return this.getMainPart().tank.copyFluids().stream()
            .anyMatch(fluid -> fluid.getAmount() >= LargeFluidTankBlockEntity.infinityThreshold());
    }

    public List<FluidStack> getStoredFluids() {
        return this.getMainPart().tank.copyFluids();
    }
}
