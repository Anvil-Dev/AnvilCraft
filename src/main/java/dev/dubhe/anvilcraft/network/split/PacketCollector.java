package dev.dubhe.anvilcraft.network.split;

import io.netty.buffer.Unpooled;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.common.extensions.ICommonPacketListener;
import net.neoforged.neoforge.network.connection.ConnectionType;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.NetworkRegistry;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class PacketCollector {
    private static final Map<UUID, PacketCollector> COLLECTORS = new ConcurrentHashMap<>();
    private final Identifier typeId;
    private final byte[] @Nullable [] received;
    private int remaining;

    private final RegistryAccess registryAccess;
    private final ICommonPacketListener listener;
    private final ConnectionProtocol protocol;
    private final PacketFlow flow;

    public PacketCollector(
        int total,
        Identifier typeId,
        RegistryAccess registryAccess,
        ICommonPacketListener listener,
        ConnectionProtocol protocol,
        PacketFlow flow
    ) {
        this.typeId = typeId;
        this.received = new byte[total][];
        this.remaining = total;
        this.registryAccess = registryAccess;
        this.listener = listener;
        this.protocol = protocol;
        this.flow = flow;
    }

    static void header(PacketSplitter.SplitPacketHeader header, IPayloadContext ctx) {
        if (header.total() <= 0) {
            return;
        }
        PacketCollector.COLLECTORS.put(
            header.id(),
            new PacketCollector(header.total(), header.typeId(), ctx.player().registryAccess(), ctx.listener(), ctx.protocol(), ctx.flow())
        );
    }

    static void body(PacketSplitter.SplitPacketBody body, IPayloadContext ctx) {
        @Nullable PacketCollector collector = COLLECTORS.get(body.id());
        if (collector == null || collector.listener != ctx.listener() || !collector.accept(body)) {
            return;
        }
        // 在分派前移除，迟到的重复分片不能再次执行已完成的操作。
        if (COLLECTORS.remove(body.id(), collector)) {
            collector.constructAndLoadPacket(ctx);
        }
    }

    private synchronized boolean accept(PacketSplitter.SplitPacketBody body) {
        int index = body.index();
        if (index < 0 || index >= this.received.length || this.received[index] != null) {
            return false;
        }
        this.received[index] = body.data();
        this.remaining--;
        return this.remaining == 0;
    }

    private void constructAndLoadPacket(IPayloadContext ctx) {
        var codec = Objects.requireNonNull(
            NetworkRegistry.getCodec(this.typeId, this.protocol, this.flow),
            () -> "Unknown split payload " + this.typeId
        );
        RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), this.registryAccess, ConnectionType.NEOFORGE);
        try {
            for (byte @Nullable [] bytes : this.received) {
                buf.writeBytes(Objects.requireNonNull(bytes));
            }
            ctx.handle(codec.decode(buf));
        } finally {
            buf.release();
        }
    }
}
