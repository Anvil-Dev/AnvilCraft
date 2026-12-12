package dev.dubhe.anvilcraft.client.support;

import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.block.entity.HeliostatsBlockEntity;
import dev.dubhe.anvilcraft.client.renderer.blockentity.HeliostatsBeam;
import dev.dubhe.anvilcraft.network.HeliostatsIrradiationPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jspecify.annotations.Nullable;

/** 隔离定日镜的本地玩家查询、照射目标同步与光束渲染。 */
public final class HeliostatsClient {
    private HeliostatsClient() {
    }

    public static @Nullable Player player() {
        return Minecraft.getInstance().player;
    }

    public static void update(HeliostatsBlockEntity mirror) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.getConnection() == null || client.level != mirror.getLevel()) {
            return;
        }
        if (mirror.getIrritatePos() == null) {
            ClientPacketDistributor.sendToServer(new HeliostatsIrradiationPacket(mirror.getBlockPos(), null));
        } else if (mirror.getWorkResult().isWorking() && AnvilCraft.CLIENT_CONFIG.graphics.heliostatsBeam) {
            HeliostatsBeam.track(mirror);
        }
    }
}
