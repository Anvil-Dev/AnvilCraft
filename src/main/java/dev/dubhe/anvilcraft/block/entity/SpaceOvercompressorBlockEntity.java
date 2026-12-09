package dev.dubhe.anvilcraft.block.entity;

import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.init.block.ModBlockEntities;
import dev.dubhe.anvilcraft.init.item.ModItems;
import dev.dubhe.anvilcraft.recipe.anvil.MassInjectRecipe;
import dev.dubhe.anvilcraft.util.AnvilUtil;
import lombok.Getter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;

import java.util.List;

@Getter
public class SpaceOvercompressorBlockEntity extends BlockEntity {

    public static long NEUTRONIUM_INGOT_MASS = 10_000_000;
    public static long DISPLAYED_MASS = SpaceOvercompressorBlockEntity.NEUTRONIUM_INGOT_MASS / 100;

    private long storedMass = 0;
    public SpaceOvercompressorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState blockState) {
        super(type, pos, blockState);
    }

    public SpaceOvercompressorBlockEntity(BlockPos pos, BlockState blockState) {
        this(ModBlockEntities.SPACE_OVERCOMPRESSOR.get(), pos, blockState);
    }

    public static SpaceOvercompressorBlockEntity createBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        return new SpaceOvercompressorBlockEntity(type, pos, state);
    }

    private final ItemStacksResourceHandler itemHandler = new ItemStacksResourceHandler(9);

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putLong("storedMass", this.storedMass);
    }

    @Override
    public void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.storedMass = input.getLongOr("storedMass", 0L);
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        CompoundTag compound = new CompoundTag();
        compound.putLong("storedMass", this.storedMass);
        return compound;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void setChanged() {
        Level level = this.level;
        if (level != null) {
            BlockState state = this.getBlockState();
            level.sendBlockUpdated(this.getBlockPos(), state, state, 2);
        }
        super.setChanged();
    }

    public void injectMass(long mass) {
        this.storedMass += mass;
        this.produceNeutronium();
        this.setChanged();
    }

    public void produceNeutronium() {
        Level level = this.level;
        if (level == null) return;
        BlockPos pos = this.getBlockPos();
        int produceCount = (int) Math.min(
            AnvilCraft.CONFIG.machines.spaceOvercompressorMaxOutputPerTime,
            this.storedMass / SpaceOvercompressorBlockEntity.NEUTRONIUM_INGOT_MASS);
        if (produceCount <= 0) return;
        this.storedMass -= produceCount * SpaceOvercompressorBlockEntity.NEUTRONIUM_INGOT_MASS;
        AnvilUtil.dropItems(
            List.of(ModItems.NEUTRONIUM_INGOT.asStack(produceCount)),
            level,
            Vec3.atCenterOf(pos.below())
        );
    }

    public Component displayStoredMass() {
        return MassInjectRecipe.displayMassValue(this.storedMass);
    }

}
