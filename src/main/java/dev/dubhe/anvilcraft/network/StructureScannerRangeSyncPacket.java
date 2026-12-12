package dev.dubhe.anvilcraft.network;

import dev.anvilcraft.lib.v2.network.packet.IClientboundPacket;
import dev.anvilcraft.lib.v2.network.packet.IPacket;
import dev.dubhe.anvilcraft.AnvilCraft;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.player.Player;

public record StructureScannerRangeSyncPacket(int rangeX, int rangeY, int rangeZ) implements IClientboundPacket {
    public static final Type<StructureScannerRangeSyncPacket> TYPE = IPacket.type(
        AnvilCraft.of("structure_scanner_range_sync")
    );
    public static final StreamCodec<ByteBuf, StructureScannerRangeSyncPacket> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.INT,
        StructureScannerRangeSyncPacket::rangeX,
        ByteBufCodecs.INT,
        StructureScannerRangeSyncPacket::rangeY,
        ByteBufCodecs.INT,
        StructureScannerRangeSyncPacket::rangeZ,
        StructureScannerRangeSyncPacket::new
    );

    @Override
    public Type<StructureScannerRangeSyncPacket> type() {
        return StructureScannerRangeSyncPacket.TYPE;
    }

    @Override
    public void handleOnClient(Player player) {
        ClientPacketHandlers.get().handle(this, player);
    }
}
