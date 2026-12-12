package dev.dubhe.anvilcraft.network.split;

import io.netty.buffer.Unpooled;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.network.connection.ConnectionType;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.NetworkRegistry;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Objects;
import java.util.UUID;

public class PacketCollector {
    private static final HashMap<UUID, PacketCollector> COLLECTORS = new HashMap<>();
    private final Identifier typeId;
    private final byte[] @Nullable [] received;
    private int remaining;

    private final RegistryAccess registryAccess;
    private final IPayloadContext context;

    private PacketCollector(PacketSplitter.SplitPacketHeader header, IPayloadContext context) {
        this.typeId = header.typeId();
        this.received = new byte[header.total()][];
        this.remaining = header.total();
        this.registryAccess = context.player().registryAccess();
        this.context = context;
    }

    static void header(PacketSplitter.SplitPacketHeader header, IPayloadContext ctx) {
        COLLECTORS.put(header.id(), new PacketCollector(header, ctx));
    }

    static void body(PacketSplitter.SplitPacketBody body) {
        @Nullable PacketCollector collector = COLLECTORS.get(body.id());
        int index = body.index();
        if (collector == null || index < 0 || index >= collector.received.length || collector.received[index] != null) {
            return;
        }
        collector.received[index] = body.data();
        collector.remaining--;
        if (collector.remaining != 0) {
            return;
        }
        COLLECTORS.remove(body.id());
        collector.constructAndLoadPacket();
    }

    private void constructAndLoadPacket() {
        var codec = Objects.requireNonNull(
            NetworkRegistry.getCodec(this.typeId, this.context.protocol(), this.context.flow()),
            () -> "Unknown split payload " + this.typeId
        );
        RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), this.registryAccess, ConnectionType.NEOFORGE);
        try {
            for (byte @Nullable [] bytes : this.received) {
                buf.writeBytes(Objects.requireNonNull(bytes));
            }
            this.context.handle(codec.decode(buf));
        } finally {
            buf.release();
        }
    }
}
