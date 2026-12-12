package dev.dubhe.anvilcraft.network;

import dev.anvilcraft.lib.v2.network.packet.IClientboundPacket;
import dev.anvilcraft.lib.v2.network.packet.IPacket;
import dev.dubhe.anvilcraft.AnvilCraft;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.player.Player;

public record ChargeCollectorIncomingChargePacket(BlockPos srcPos, BlockPos dstPos, double count) implements IClientboundPacket {
    public static final Type<ChargeCollectorIncomingChargePacket> TYPE = IPacket.type(AnvilCraft.of("incoming_charge"));
    public static final StreamCodec<ByteBuf, ChargeCollectorIncomingChargePacket> STREAM_CODEC = StreamCodec.composite(
        BlockPos.STREAM_CODEC,
        ChargeCollectorIncomingChargePacket::srcPos,
        BlockPos.STREAM_CODEC,
        ChargeCollectorIncomingChargePacket::dstPos,
        ByteBufCodecs.DOUBLE,
        ChargeCollectorIncomingChargePacket::count,
        ChargeCollectorIncomingChargePacket::new
    );

    @Override
    public Type<ChargeCollectorIncomingChargePacket> type() {
        return ChargeCollectorIncomingChargePacket.TYPE;
    }

    @Override
    public void handleOnClient(Player player) {
        ClientPacketHandlers.get().handle(this, player);
    }
}
