package dev.dubhe.anvilcraft.block.entity;

import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.block.GiantMonolithCoreBlock;
import dev.dubhe.anvilcraft.block.MonolithLineBlock;
import dev.dubhe.anvilcraft.block.state.Cube3x3PartHalf;
import dev.dubhe.anvilcraft.block.state.GiantAnvilCube;
import dev.dubhe.anvilcraft.block.workstation.GiantAnvilBlock;
import dev.dubhe.anvilcraft.init.block.ModBlocks;
import lombok.Getter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

import java.util.UUID;

public class MonolithCoreBlockEntity extends BlockEntity {

    @Getter
    private BlockState offering = Blocks.AIR.defaultBlockState();
    private long offeringStart;
    @Getter
    private int lineHeight;
    private ItemStack pendingReward = ItemStack.EMPTY;
    @Nullable
    private UUID offeringPlayer;

    public MonolithCoreBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public static boolean acceptsOffering(ItemStack stack, boolean giant) {
        if (giant) return stack.is(ModBlocks.GIANT_ANVIL.asItem());
        return stack.is(Items.ANVIL) || stack.is(Items.CHIPPED_ANVIL) || stack.is(Items.DAMAGED_ANVIL)
            || stack.is(ModBlocks.SPECTRAL_ANVIL.asItem()) || stack.is(ModBlocks.NEOFORGE.asItem())
            || stack.is(ModBlocks.ROYAL_ANVIL.asItem()) || stack.is(ModBlocks.FROST_ANVIL.asItem())
            || stack.is(ModBlocks.EMBER_ANVIL.asItem()) || stack.is(ModBlocks.TRANSCENDENCE_ANVIL.asItem());
    }

    public boolean beginOffering(ItemStack stack, Player player, ItemStack reward) {
        if (!(this.level instanceof ServerLevel serverLevel) || this.isCoolingDown()) return false;
        if (!acceptsOffering(stack, this.isGiant())) return false;
        this.tick();
        this.offering = Block.byItem(stack.getItem()).defaultBlockState();
        if (this.isGiant()) {
            this.offering = this.offering.setValue(GiantAnvilBlock.HALF, Cube3x3PartHalf.MID_CENTER)
                .setValue(GiantAnvilBlock.CUBE, GiantAnvilCube.CENTER);
        }
        this.pendingReward = reward.copy();
        this.offeringPlayer = player.getUUID();
        this.offeringStart = serverLevel.getGameTime();
        this.lineHeight = 0;
        BlockPos.MutableBlockPos line = this.worldPosition.above(this.isGiant() ? 2 : 1).mutable();
        Block lineBlock = this.isGiant() ? ModBlocks.GIANT_MONOLITH_LINE.get() : ModBlocks.MONOLITH_LINE.get();
        while (serverLevel.hasChunkAt(line) && line.getY() <= serverLevel.getMaxY()) {
            BlockState state = serverLevel.getBlockState(line);
            if (!state.is(lineBlock) || state.getValue(MonolithLineBlock.AXIS) != this.getAxis()) break;
            this.lineHeight++;
            line.move(Direction.UP);
        }
        this.setChanged();
        serverLevel.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
        return true;
    }

    public void tick() {
        if (!(this.level instanceof ServerLevel serverLevel) || this.pendingReward.isEmpty() || this.isCoolingDown()) return;
        final Player player = this.offeringPlayer == null ? null : serverLevel.getPlayerByUUID(this.offeringPlayer);
        final ItemStack reward = this.pendingReward;
        this.pendingReward = ItemStack.EMPTY;
        this.offeringPlayer = null;
        this.setChanged();
        if (player == null) {
            Block.popResource(serverLevel, this.worldPosition.above(this.isGiant() ? 2 : 1), reward);
        } else if (!player.addItem(reward)) {
            player.drop(reward, false, Prediction.SERVER_ONLY);
        }
    }

    public boolean isGiant() {
        return this.getBlockState().is(ModBlocks.GIANT_MONOLITH_CORE.get());
    }

    public Direction.Axis getAxis() {
        return this.getBlockState().getValue(this.isGiant() ? GiantMonolithCoreBlock.AXIS : MonolithLineBlock.AXIS);
    }

    public float getAnimationAge(float partialTick) {
        if (this.level == null || this.offering.isAir()) return AnvilCraft.CONFIG.world.monolithOfferingTicks;
        return Math.max(0, this.level.getGameTime() - this.offeringStart + partialTick);
    }

    public boolean isCoolingDown() {
        return this.getAnimationAge(0) < AnvilCraft.CONFIG.world.monolithOfferingTicks;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (this.offering.isAir()) return;
        output.store("Offering", BlockState.CODEC, this.offering);
        output.putLong("OfferingStart", this.offeringStart);
        output.putInt("LineHeight", this.lineHeight);
        if (!this.pendingReward.isEmpty()) output.store("PendingReward", ItemStack.CODEC, this.pendingReward);
        if (this.offeringPlayer != null) output.store("OfferingPlayer", UUIDUtil.CODEC, this.offeringPlayer);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.offering = input.read("Offering", BlockState.CODEC).orElse(Blocks.AIR.defaultBlockState());
        this.offeringStart = input.getLongOr("OfferingStart", 0);
        this.lineHeight = Math.max(0, input.getIntOr("LineHeight", 0));
        this.pendingReward = input.read("PendingReward", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        this.offeringPlayer = input.read("OfferingPlayer", UUIDUtil.CODEC).orElse(null);
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        return this.saveWithoutMetadata(registries);
    }

    @Override
    public void onDataPacket(Connection connection, ValueInput input) {
        super.onDataPacket(connection, input);
        if (this.level == null || !this.level.isClientSide()) return;
        // Legacy chunks may gain their first core block entity only when this packet arrives.
        BlockState state = this.getBlockState();
        this.level.sendBlockUpdated(this.worldPosition, state, state, Block.UPDATE_CLIENTS);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

}
