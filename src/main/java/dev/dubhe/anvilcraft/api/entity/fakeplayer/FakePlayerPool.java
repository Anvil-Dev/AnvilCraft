package dev.dubhe.anvilcraft.api.entity.fakeplayer;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayDeque;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Queue;
import java.util.function.BiFunction;

/**
 * NeoForge 会缓存假玩家直到世界卸载，跨维度操作时需保留各世界的闲置实例。
 */
final class FakePlayerPool {
    private final BiFunction<ServerLevel, Integer, ServerPlayer> factory;
    private final Map<ServerLevel, Queue<ServerPlayer>> idle = new IdentityHashMap<>();
    private final Map<ServerPlayer, ServerLevel> active = new IdentityHashMap<>();

    FakePlayerPool(BiFunction<ServerLevel, Integer, ServerPlayer> factory) {
        this.factory = factory;
    }

    synchronized ServerPlayer acquire(ServerLevel level) {
        Queue<ServerPlayer> available = this.idle.computeIfAbsent(level, key -> new ArrayDeque<>());
        ServerPlayer player = available.poll();
        if (player == null) {
            player = this.factory.apply(level, this.active.size());
        }
        this.active.put(player, level);
        return player;
    }

    synchronized void release(ServerPlayer player) {
        ServerLevel level = this.active.remove(player);
        if (level != null) {
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            this.idle.get(level).offer(player);
        }
    }

    synchronized void clear(ServerLevel level) {
        this.idle.remove(level);
        this.active.entrySet().removeIf(entry -> {
            if (entry.getValue() != level) {
                return false;
            }
            entry.getKey().setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            return true;
        });
    }
}
