package dev.dubhe.anvilcraft.entity;

import dev.dubhe.anvilcraft.building.BuildingRodUndo;
import dev.dubhe.anvilcraft.init.entity.ModEntities;
import dev.dubhe.anvilcraft.util.PacketDistributingHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.DirectionalPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Fallable;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;

public class FloatingBlockEntity extends FallingBlockEntity {

    private boolean underCeiling = false;

    public FloatingBlockEntity(EntityType<? extends FallingBlockEntity> entityType, Level level) {
        super(entityType, level);
        this.setNoGravity(true);
        this.refreshDimensions();
    }

    private FloatingBlockEntity(Level level, double x, double y, double z, BlockState state) {
        this(ModEntities.FLOATING_BLOCK.get(), level);
        this.blockState = state;
        this.blocksBuilding = true;
        this.setPos(x, y, z);
        this.setDeltaMovement(Vec3.ZERO);
        this.xo = x;
        this.yo = y;
        this.zo = z;
        this.setStartPos(this.blockPosition());
    }

    @SuppressWarnings("UnusedReturnValue")
    public static FloatingBlockEntity floatBlock(Level level, BlockPos pos, BlockState blockState) {
        FloatingBlockEntity floatingBlockEntity = new FloatingBlockEntity(
            level,
            (double) pos.getX() + 0.5,
            pos.getY(),
            (double) pos.getZ() + 0.5,
            blockState.hasProperty(BlockStateProperties.WATERLOGGED)
                ? blockState.setValue(BlockStateProperties.WATERLOGGED, false)
                : blockState
        );
        level.setBlock(pos, blockState.getFluidState().createLegacyBlock(), 3);
        level.addFreshEntity(floatingBlockEntity);
        return floatingBlockEntity;
    }

    @Override
    public void tick() {
        if (this.blockState.isAir()) {
            this.discard();
        } else {
            Block block = this.blockState.getBlock();
            ++this.time;
            BlockPos blockPos = this.blockPosition();

            if (this.level().getFluidState(blockPos.above()).is(FluidTags.WATER) && !this.underCeiling) {
                this.setDeltaMovement(this.getDeltaMovement().add(0.0, 0.04, 0.0));
            } else {
                if (!this.level().isClientSide()) {
                    if (this.underCeiling) blockPos = blockPos.above();
                    BlockState blockState = this.level().getBlockState(blockPos);
                    this.setDeltaMovement(this.getDeltaMovement().multiply(0.7, -0.5, 0.7));
                    if (!blockState.is(Blocks.MOVING_PISTON)) {
                        if (!this.cancelDrop) {
                            boolean canBeReplaced = blockState.canBeReplaced(new DirectionalPlaceContext(
                                this.level(), blockPos, Direction.DOWN, ItemStack.EMPTY, Direction.UP));
                            boolean canSurvive = this.blockState.canSurvive(this.level(), blockPos);
                            if (canBeReplaced && canSurvive) {
                                if (
                                    this.blockState.hasProperty(BlockStateProperties.WATERLOGGED)
                                        && this.level().getFluidState(blockPos).isSourceOfType(Fluids.WATER)
                                ) {
                                    this.blockState = this.blockState.setValue(BlockStateProperties.WATERLOGGED, true);
                                }

                                BlockPos landingPos = blockPos;
                                if (BuildingRodUndo.placeFallingBlock(this, landingPos,
                                    () -> this.level().setBlock(landingPos, this.blockState, 3))) {
                                    PacketDistributingHelper.sendToPlayersTrackingEntity(
                                        this,
                                        new ClientboundBlockUpdatePacket(
                                            blockPos,
                                            this.level().getBlockState(blockPos)
                                        )
                                    );
                                    this.discard();
                                    if (block instanceof Fallable) {
                                        ((Fallable) block).onLand(this.level(), blockPos, this.blockState, blockState, this);
                                    }
                                } else if (
                                    !(this.level().getBlockState(blockPos).getBlock() instanceof Fallable)
                                        && this.position().y - Math.floor(this.position().y) < 0.5
                                        && this.dropItem && this.level().getServer().getGameRules().get(GameRules.ENTITY_DROPS)
                                ) {
                                    this.discard();
                                    this.callOnBrokenAfterFall(block, blockPos);
                                    this.spawnAtLocation((ServerLevel) this.level(), block);
                                }
                            } else {
                                this.discard();
                                if (this.dropItem && this.level().getServer().getGameRules().get(GameRules.ENTITY_DROPS)) {
                                    this.callOnBrokenAfterFall(block, blockPos);
                                    this.spawnAtLocation((ServerLevel) this.level(), block);
                                }
                            }
                        } else {
                            this.discard();
                            this.callOnBrokenAfterFall(block, blockPos);
                        }
                    }
                }
            }
            this.move(MoverType.SELF, this.getDeltaMovement());
            this.setDeltaMovement(this.getDeltaMovement().scale(0.98));
        }
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return EntityDimensions.scalable(0.98F, 0.98F);
    }

    @Override
    public void move(MoverType type, Vec3 pos) {
        super.move(type, pos);
        Vec3 vec3 = this.collide(pos);
        this.verticalCollision = pos.y != vec3.y;
        this.underCeiling = this.verticalCollision && pos.y > 0;
    }
}
