package dev.dubhe.anvilcraft.client.event;

import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.client.AnvilCraftClient;
import dev.dubhe.anvilcraft.init.ModDataAttachments;
import dev.dubhe.anvilcraft.init.ModParticles;
import dev.dubhe.anvilcraft.item.armor.IonoCraftBackpackItem;
import dev.dubhe.anvilcraft.network.IonoCraftBackpackToggleDescentPacket;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jspecify.annotations.Nullable;

import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 飘升机背包客户端处理器 — 负责飞行时的排气粒子效果。
 * 粒子位置跟随玩家身体模型（yBodyRot）旋转，与背包引擎模型实际位置一致。
 */
@EventBusSubscriber(modid = AnvilCraft.MOD_ID, value = Dist.CLIENT)
public class IonoCraftBackpackClientHandler {
    private static @Nullable Player inputPlayer;
    private static boolean jumpWasDown;
    private static int lastJumpTick = -1;

    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        Player player = event.getEntity();
        boolean jumpDown = event.getInput().keyPresses.jump();
        if (inputPlayer != player) {
            inputPlayer = player;
            jumpWasDown = jumpDown;
            lastJumpTick = -1;
        }
        boolean pressed = jumpDown && !jumpWasDown;
        jumpWasDown = jumpDown;
        if (Minecraft.getInstance().gui.screen() != null || player.onGround() || !player.isAlive()
            || player.isCreative() || player.isSpectator()
            || !player.getData(ModDataAttachments.IONOCRAFT_DESCENT_AVAILABLE)) {
            lastJumpTick = -1;
            return;
        }
        if (!pressed) return;
        if (lastJumpTick >= 0 && player.tickCount - lastJumpTick < 7) {
            lastJumpTick = -1;
            ClientPacketDistributor.sendToServer(new IonoCraftBackpackToggleDescentPacket());
        } else {
            lastJumpTick = player.tickCount;
        }
    }

    private static final double SIDE_OFFSET = 0.3;
    private static final double BACK_OFFSET = 0.45;
    private static final double Y_OFFSET = 1.1;

    /** 服务器同步的正在用背包飞行的玩家 entityId 集合 */
    private static final Set<Integer> SYNCED_FLYING_PLAYERS = Collections.newSetFromMap(new ConcurrentHashMap<>());
    /** 上一个 level 引用，用于检测世界切换/断连并清理飞行集合 */
    private static @Nullable ClientLevel lastLevel;

    /**
     * 由 {@code IonoCraftBackpackFlyingPacket} 在客户端调用，记录服务器同步的飞行状态。
     */
    public static void onFlyingSync(int playerId, boolean flying) {
        if (flying) {
            IonoCraftBackpackClientHandler.SYNCED_FLYING_PLAYERS.add(playerId);
        } else {
            IonoCraftBackpackClientHandler.SYNCED_FLYING_PLAYERS.remove(playerId);
        }
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            inputPlayer = null;
            jumpWasDown = false;
            lastJumpTick = -1;
            SYNCED_FLYING_PLAYERS.clear();
            lastLevel = null;
            return;
        }
        if (minecraft.isPaused()) return;
        if (!AnvilCraftClient.CONFIG.effects.displayIonocraftBackpackExhaustParticles) return;

        ClientLevel level = minecraft.level;
        // 世界切换或重连时清空旧的飞行状态集合，防止内存泄漏
        if (IonoCraftBackpackClientHandler.lastLevel != level) {
            IonoCraftBackpackClientHandler.lastLevel = level;
            IonoCraftBackpackClientHandler.SYNCED_FLYING_PLAYERS.clear();
        }
        LocalPlayer localPlayer = minecraft.player;
        boolean firstPerson = minecraft.options.getCameraType() == CameraType.FIRST_PERSON;

        for (Player player : level.players()) {
            // 自己的背包：第一人称时不显示粒子
            if (player == localPlayer && firstPerson) continue;

            if (player.isCreative() || player.isSpectator()) continue;

            ItemStack backpack = IonoCraftBackpackItem.getByPlayer(player);
            if (backpack.isEmpty()) continue;

            // 本地玩家用精确 abilities；远程玩家用服务器同步的精确状态
            boolean flying = player == localPlayer
                ? player.getAbilities().flying
                : IonoCraftBackpackClientHandler.SYNCED_FLYING_PLAYERS.contains(player.getId());
            if (!flying) continue;

            IonoCraftBackpackClientHandler.spawnExhaustParticles(level, player, player.getRandom());
        }
    }

    private static void spawnExhaustParticles(ClientLevel level, Player player, RandomSource random) {
        float yawRad = (float) Math.toRadians(player.yBodyRot);
        double cosYaw = Math.cos(yawRad);
        double sinYaw = Math.sin(yawRad);

        double backZ = -cosYaw;

        double[][] exhausts = {
            {IonoCraftBackpackClientHandler.SIDE_OFFSET, IonoCraftBackpackClientHandler.BACK_OFFSET},
            {-IonoCraftBackpackClientHandler.SIDE_OFFSET, IonoCraftBackpackClientHandler.BACK_OFFSET}
        };

        for (double[] exhaust : exhausts) {
            double sideComp = exhaust[0];
            double backComp = exhaust[1];

            double worldX = player.getX() + sideComp * (-cosYaw) + backComp * sinYaw;
            double worldZ = player.getZ() + sideComp * (-sinYaw) + backComp * backZ;
            double worldY = player.getY() + IonoCraftBackpackClientHandler.Y_OFFSET;

            double velX = random.nextGaussian() * 0.02;
            double velY = -0.3 - random.nextFloat() * 0.3;
            double velZ = random.nextGaussian() * 0.02;

            for (int i = 0; i < 2; i++) {
                level.addParticle(
                    ModParticles.IONOCRAFT_BACKPACK_EXHAUST.get(),
                    true,
                    false,
                    worldX + random.nextGaussian() * 0.08,
                    worldY + random.nextGaussian() * 0.05,
                    worldZ + random.nextGaussian() * 0.08,
                    velX, velY, velZ
                );
            }
        }
    }
}
