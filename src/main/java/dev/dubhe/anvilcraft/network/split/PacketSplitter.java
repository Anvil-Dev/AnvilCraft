package dev.dubhe.anvilcraft.network.split;

import dev.anvilcraft.lib.v2.network.packet.IInsensitiveBiPacket;
import dev.dubhe.anvilcraft.AnvilCraft;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.connection.ConnectionType;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class PacketSplitter {
    public static final PacketSplitter INSTANCE = new PacketSplitter();
    private static final int DEFAULT_PART_SIZE = 1640;
    private final ExecutorService workThread = Executors.newFixedThreadPool(
        2,
        Thread.ofPlatform()
            .daemon(true)
            .name("AnvilCraft-PacketSplitter-", 1)
            .factory()
    );

    public PacketSplitter() {
    }

    public void shutdown() {
        this.workThread.shutdownNow();
    }

    public <T extends CustomPacketPayload> void split(
        final CustomPacketPayload.Type<T> type,
        final StreamCodec<? super FriendlyByteBuf, T> codec,
        final T payload,
        Consumer<CustomPacketPayload> sender
    ) {
        this.split(type, codec, payload, PacketSplitter.DEFAULT_PART_SIZE, sender);
    }

    public <T extends CustomPacketPayload> void split(
        final CustomPacketPayload.Type<T> type,
        final StreamCodec<? super FriendlyByteBuf, T> codec,
        final T payload,
        int partSize,
        Consumer<CustomPacketPayload> sender
    ) {
        this.split(type, codec, payload, partSize, sender, () -> new FriendlyByteBuf(Unpooled.buffer()));
    }

    public <T extends CustomPacketPayload> void split(
        final CustomPacketPayload.Type<T> type,
        final StreamCodec<RegistryFriendlyByteBuf, T> codec,
        final T payload,
        RegistryAccess registryAccess,
        Consumer<CustomPacketPayload> sender
    ) {
        this.split(type, codec, payload, PacketSplitter.DEFAULT_PART_SIZE, registryAccess, sender);
    }

    public <T extends CustomPacketPayload> void split(
        final CustomPacketPayload.Type<T> type,
        final StreamCodec<RegistryFriendlyByteBuf, T> codec,
        final T payload,
        int partSize,
        RegistryAccess registryAccess,
        Consumer<CustomPacketPayload> sender
    ) {
        this.split(type, codec, payload, partSize, sender,
            () -> new RegistryFriendlyByteBuf(Unpooled.buffer(), registryAccess, ConnectionType.NEOFORGE));
    }

    private <B extends FriendlyByteBuf, T extends CustomPacketPayload> void split(
        CustomPacketPayload.Type<T> type,
        StreamCodec<? super B, T> codec,
        T payload,
        int partSize,
        Consumer<CustomPacketPayload> sender,
        Supplier<B> buffers
    ) {
        if (partSize <= 0) {
            throw new IllegalArgumentException("Invalid packet part size: " + partSize);
        }
        this.workThread.execute(() -> {
            B buffer = buffers.get();
            try {
                codec.encode(buffer, payload);
                int size = buffer.readableBytes();
                if (size <= partSize) {
                    sender.accept(payload);
                    return;
                }
                UUID id = UUID.randomUUID();
                int total = Math.ceilDiv(size, partSize);
                sender.accept(new SplitPacketHeader(id, total, type.id()));
                for (int index = 0; index < total; index++) {
                    // 分片可能在原缓冲释放后才发送，必须持有各自的有效字节。
                    byte[] data = new byte[Math.min(buffer.readableBytes(), partSize)];
                    buffer.readBytes(data);
                    sender.accept(new SplitPacketBody(id, index, data));
                }
            } finally {
                buffer.release();
            }
        });
    }

    record SplitPacketHeader(UUID id, int total, Identifier typeId) implements IInsensitiveBiPacket {
        public static final Type<SplitPacketHeader> TYPE = new Type<>(AnvilCraft.of("split_packet_header"));
        public static final StreamCodec<ByteBuf, SplitPacketHeader> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC,
            SplitPacketHeader::id,
            ByteBufCodecs.VAR_INT,
            SplitPacketHeader::total,
            Identifier.STREAM_CODEC,
            SplitPacketHeader::typeId,
            SplitPacketHeader::new
        );

        @Override
        public Type<SplitPacketHeader> type() {
            return SplitPacketHeader.TYPE;
        }

        @Override
        public void bidirectionalHandler(IPayloadContext ctx) {
            PacketCollector.header(this, ctx);
        }

        @Override
        public void handleOnBothSide(Player player) {
        }
    }

    record SplitPacketBody(UUID id, int index, byte[] data) implements IInsensitiveBiPacket {
        public static final Type<SplitPacketBody> TYPE = new Type<>(AnvilCraft.of("split_packet_body"));
        public static final StreamCodec<ByteBuf, SplitPacketBody> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC,
            SplitPacketBody::id,
            ByteBufCodecs.VAR_INT,
            SplitPacketBody::index,
            ByteBufCodecs.BYTE_ARRAY,
            SplitPacketBody::data,
            SplitPacketBody::new
        );

        @Override
        public Type<SplitPacketBody> type() {
            return SplitPacketBody.TYPE;
        }

        @Override
        public void bidirectionalHandler(IPayloadContext ctx) {
            ctx.enqueueWork(() -> PacketCollector.body(this, ctx));
        }

        @Override
        public void handleOnBothSide(Player player) {
        }
    }
}
