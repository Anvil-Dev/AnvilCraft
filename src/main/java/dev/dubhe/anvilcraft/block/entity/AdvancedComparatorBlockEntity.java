package dev.dubhe.anvilcraft.block.entity;

import dev.anvilcraft.lib.v2.util.Util;
import dev.dubhe.anvilcraft.api.item.IDiskCloneable;
import dev.dubhe.anvilcraft.block.AdvancedComparatorBlock;
import dev.dubhe.anvilcraft.init.ModMenuTypes;
import dev.dubhe.anvilcraft.init.block.ModBlockEntities;
import dev.dubhe.anvilcraft.init.block.ModBlocks;
import dev.dubhe.anvilcraft.inventory.AdvancedComparatorMenu;
import lombok.Getter;
import lombok.Setter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.Mth;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

@Getter
@Setter
public class AdvancedComparatorBlockEntity extends BlockEntity implements MenuProvider, IDiskCloneable {
    protected Mode compareMode = Mode.HYSTERESIS;
    private State state = State.OUTPUT_LOW;
    protected boolean outputInvert = false;
    protected boolean redstoneControl = false;
    protected int highLimit = 10;
    protected int lowLimit = 5;
    private int highOutput = 15;
    private int lowOutput;
    // 信号查询使用结算后的强度，避免拖动滑块时提前改变同一刻内其他比较器采样的值。
    private int publishedOutput = -1;
    protected int inputtingSignal;

    public AdvancedComparatorBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlockEntities.ADVANCED_COMPARATOR.get(), pos, blockState);
    }

    private AdvancedComparatorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState blockState) {
        super(type, pos, blockState);
    }

    public static AdvancedComparatorBlockEntity createBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState blockState) {
        return new AdvancedComparatorBlockEntity(type, pos, blockState);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag compoundTag = new CompoundTag();
        this.saveAdditional(compoundTag, registries);
        return compoundTag;
    }

    @Override
    public void saveToItem(ItemStack stack, HolderLookup.Provider registries) {
        CompoundTag data = this.constructDataNbt();
        CompoundTag wrapped = new CompoundTag();
        wrapped.put("ExtraData", data);
        BlockItem.setBlockEntityData(stack, this.getType(), wrapped);
        stack.applyComponents(this.collectComponents());
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        CompoundTag data = this.constructDataNbt();
        data.putInt("InputSignal", this.inputtingSignal);
        data.putInt("PublishedOutput", this.getPublishedOutput());
        data.putBoolean("ComparisonHigh", this.state == State.OUTPUT_HIGH);
        tag.put("ExtraData", data);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        CompoundTag data = tag.getCompound("ExtraData");
        this.readDataNbt(data);
        this.inputtingSignal = data.getInt("InputSignal");
        BlockState blockState = this.getBlockState();
        int legacyOutput = blockState.getValue(AdvancedComparatorBlock.MODE) == Mode.WINDOW
            ? readOutput(data, "PublishedWindowOutput", this.highOutput) : 15;
        boolean powered = blockState.getValue(AdvancedComparatorBlock.POWERED);
        this.publishedOutput = powered ? Mth.clamp(readOutput(data, "PublishedOutput", legacyOutput), 0, 15) : 0;
        // 可调输出强度使指示灯无法区分比较结果，旧存档从指示灯和反相设置恢复迟滞记忆。
        boolean high = data.contains("ComparisonHigh") ? data.getBoolean("ComparisonHigh") : powered != this.outputInvert;
        this.state = high ? State.OUTPUT_HIGH : State.OUTPUT_LOW;
    }

    public CompoundTag constructDataNbt() {
        CompoundTag data = new CompoundTag();
        data.putByte("CompareMode", this.compareMode.index());
        data.putBoolean("OutputMode", this.outputInvert);
        data.putBoolean("RedstoneControl", this.redstoneControl);
        data.putInt("HighLimit", this.highLimit);
        data.putInt("LowLimit", this.lowLimit);
        data.putInt("HighOutput", this.highOutput);
        data.putInt("LowOutput", this.lowOutput);
        return data;
    }

    public AdvancedComparatorBlockEntity readDataNbt(CompoundTag data) {
        this.compareMode = Mode.fromIndex(data.getByte("CompareMode"));
        this.outputInvert = data.getBoolean("OutputMode");
        this.redstoneControl = data.getBoolean("RedstoneControl");
        this.highLimit = Mth.clamp(data.getInt("HighLimit"), 0, 15);
        this.lowLimit = Mth.clamp(data.getInt("LowLimit"), 0, 15);
        this.setHighOutput(readOutput(data, "HighOutput", readOutput(data, "WindowOutput", 15)));
        this.setLowOutput(data.getInt("LowOutput"));
        return this;
    }

    private static int readOutput(CompoundTag data, String key, int fallback) {
        return data.contains(key, Tag.TAG_ANY_NUMERIC) ? data.getInt(key) : fallback;
    }

    @Override
    public void storeDiskData(CompoundTag tag) {
        tag.put("Data", this.constructDataNbt());
    }

    @Override
    public void applyDiskData(CompoundTag data) {
        this.readDataNbt(data.getCompound("Data"));
        Level level = this.getLevel();
        if (level == null) {
            return;
        }
        Util.castSafely(this.getBlockState().getBlock(), AdvancedComparatorBlock.class)
            .ifPresent(block -> block.update(level, this.getBlockPos()));
    }

    public int getPublishedOutput() {
        if (this.publishedOutput >= 0) {
            return this.publishedOutput;
        }
        return this.getBlockState().getValue(AdvancedComparatorBlock.POWERED) ? this.getTargetOutput() : 0;
    }

    public int getTargetOutput() {
        if (this.isOutputting()) {
            return this.highOutput;
        }
        return this.compareMode == Mode.HYSTERESIS ? this.lowOutput : 0;
    }

    public void setLowOutput(int strength) {
        this.lowOutput = Mth.clamp(strength, 0, this.highOutput);
    }

    public void setHighOutput(int strength) {
        this.highOutput = Mth.clamp(strength, 0, 15);
        this.lowOutput = Math.min(this.lowOutput, this.highOutput);
    }

    public boolean isOutputting() {
        return this.state == AdvancedComparatorBlockEntity.State.OUTPUT_HIGH != this.outputInvert;
    }

    public void updateInputtingSignal(Level level, BlockPos pos, BlockState state) {
        int signal = AdvancedComparatorBlock.getInputSignal(level, pos, state);
        this.inputtingSignal = Mth.clamp(signal, 0, 15);
        if (this.isRedstoneControl()) {
            this.highLimit = AdvancedComparatorBlock.getAlternateSignal(level, pos, state, true);
            this.lowLimit = AdvancedComparatorBlock.getAlternateSignal(level, pos, state, false);
        }
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (this.level == null) {
            return;
        }
        this.updateInputtingSignal(this.level, this.getBlockPos(), this.getBlockState());
        this.level.scheduleTick(this.getBlockPos(), ModBlocks.ADVANCED_COMPARATOR.get(), 1);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.anvilcraft.advanced_comparator");
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        if (player.level().getBlockEntity(getBlockPos()) instanceof AdvancedComparatorBlockEntity blockEntity) {
            return new AdvancedComparatorMenu(ModMenuTypes.ADVANCED_COMPARATOR.get(), containerId, inventory, blockEntity);
        }
        return null;
    }

    @Override
    public void writeClientSideData(AbstractContainerMenu menu, RegistryFriendlyByteBuf buffer) {
        buffer.writeBlockPos(this.getBlockPos());
        buffer.writeNbt(this.constructDataNbt());
    }

    public void notifyMoved() {
        this.state = State.OUTPUT_LOW;
    }

    public enum State {
        OUTPUT_LOW, OUTPUT_HIGH
    }

    public enum Mode implements StringRepresentable {
        HYSTERESIS, WINDOW;

        public byte index() {
            return (byte) this.ordinal();
        }

        public static Mode fromIndex(int index) {
            return values()[index];
        }

        @Override
        public String getSerializedName() {
            return this.name().toLowerCase();
        }
    }
}
