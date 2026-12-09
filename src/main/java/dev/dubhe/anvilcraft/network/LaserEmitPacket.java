package dev.dubhe.anvilcraft.network;

import dev.anvilcraft.lib.v2.network.packet.IClientboundPacket;
import dev.anvilcraft.lib.v2.network.packet.IPacket;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.block.entity.BaseLaserBlockEntity;
import dev.dubhe.anvilcraft.block.entity.CelestialForgingAnvilLaserInterfaceBlockEntity;
import dev.dubhe.anvilcraft.block.entity.CelestialForgingAnvilPortalBlockEntity;
import dev.dubhe.anvilcraft.block.entity.CreativeLaserBlockEntity;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

import java.util.Optional;

public record LaserEmitPacket(int level, BlockPos laserPos, @Nullable BlockPos irradiatePos, boolean gamma) implements IClientboundPacket {
    public static final Type<LaserEmitPacket> TYPE = IPacket.type(AnvilCraft.of("laser_emit"));
    public static final StreamCodec<ByteBuf, LaserEmitPacket> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT,
        LaserEmitPacket::level,
        BlockPos.STREAM_CODEC,
        LaserEmitPacket::laserPos,
        ByteBufCodecs.optional(BlockPos.STREAM_CODEC),
        LaserEmitPacket::irradiatePosOptional,
        ByteBufCodecs.BOOL,
        LaserEmitPacket::gamma,
        LaserEmitPacket::new
    );

    @SuppressWarnings("OptionalUsedAsFieldOrParameterType")
    private LaserEmitPacket(int level, BlockPos laserPos, Optional<BlockPos> irradiatePos, boolean gamma) {
        this(level, laserPos, irradiatePos.orElse(null), gamma);
    }

    private Optional<BlockPos> irradiatePosOptional() {
        return Optional.ofNullable(this.irradiatePos);
    }

    @Override
    public Type<LaserEmitPacket> type() {
        return LaserEmitPacket.TYPE;
    }

    @Override
    public void handleOnClient(Player player) {
        if (!(player.level().getBlockEntity(this.laserPos) instanceof BaseLaserBlockEntity laser)) return;
        laser.clientUpdateComponents(this.level, this.gamma);
        if (this.gamma && laser instanceof CelestialForgingAnvilLaserInterfaceBlockEntity cfaLaser) {
            cfaLaser.clientUpdateGamma(this.irradiatePos, this.level);
        } else if (this.gamma && laser instanceof CelestialForgingAnvilPortalBlockEntity portal) {
            portal.clientUpdateGamma(this.irradiatePos, this.level);
        } else if (this.gamma && laser instanceof CreativeLaserBlockEntity creativeLaser) {
            creativeLaser.clientUpdateGamma(this.irradiatePos, this.level);
        } else {
            laser.clientUpdate(this.irradiatePos, this.level);
        }
        BlockState state = player.level().getBlockState(this.laserPos);
        player.level().sendBlockUpdated(this.laserPos, state, state, Block.UPDATE_ALL);
    }
}
