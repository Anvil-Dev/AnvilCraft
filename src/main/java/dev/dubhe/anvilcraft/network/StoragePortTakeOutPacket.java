package dev.dubhe.anvilcraft.network;

import dev.anvilcraft.lib.v2.network.packet.IPacket;
import dev.anvilcraft.lib.v2.network.packet.IServerboundPacket;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.block.entity.CreativeCrateBlockEntity;
import dev.dubhe.anvilcraft.block.logistics.storage.AbstractStoragePortBlock;
import dev.dubhe.anvilcraft.item.tool.AnvilHammerItem;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * 客户端左键仓储端口或创造板条箱时发送，取出由服务端执行
 * （仓储端口为取出 1 个，shift 时取出一组）。
 *
 * <p>取出完全在服务端执行（缓存与玩家背包均为权威数据），客户端不直接改动任何物品，
 * 避免幻影物品与快速点击刷物品。</p>
 */
public record StoragePortTakeOutPacket(BlockPos pos) implements IServerboundPacket {
    public static final Type<StoragePortTakeOutPacket> TYPE = IPacket.type(
        AnvilCraft.of("storage_port_take_out")
    );
    public static final StreamCodec<FriendlyByteBuf, StoragePortTakeOutPacket> STREAM_CODEC = StreamCodec.composite(
        BlockPos.STREAM_CODEC,
        StoragePortTakeOutPacket::pos,
        StoragePortTakeOutPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @Override
    public void handleOnServer(Player player) {
        if (player.getMainHandItem().getItem() instanceof AnvilHammerItem) {
            return;
        }
        if (player.distanceToSqr(Vec3.atCenterOf(this.pos)) > 64.0) {
            return;
        }
        if (player.isSpectator()) {
            return;
        }
        if (player.level().getBlockEntity(this.pos) instanceof CreativeCrateBlockEntity crate) {
            crate.onPlayerAttack(player);
            return;
        }
        if (!(player.level().getBlockState(this.pos).getBlock() instanceof AbstractStoragePortBlock portBlock)) {
            return;
        }
        portBlock.onLeftClick(player.level(), this.pos, player);
    }
}
