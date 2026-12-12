package dev.dubhe.anvilcraft.api.power;

import dev.anvilcraft.lib.v2.power.PowerNetworks;
import dev.dubhe.anvilcraft.network.PowerGridRemovePacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Collection;
import java.util.Set;

/** 通过世界级调度器校验延迟入网操作，并将电网变更同步给玩家。 */
public class PowerGridManager {
    private final PowerNetworks<IPowerComponent, PowerGrid> networks = new PowerNetworks<>(
        PowerGrid::new,
        grid -> PacketDistributor.sendToAllPlayers(new PowerGridRemovePacket(grid)),
        PowerGrid::syncToPlayer
    );

    public void addComponent(IPowerComponent component) {
        this.networks.enqueue(component);
    }

    public void remove(PowerGrid powerGrid) {
        powerGrid.markedRemoval = true;
    }

    public void addGrid(PowerGrid powerGrid) {
        this.networks.enqueueGrid(powerGrid);
    }

    public void removeAll(Collection<PowerGrid> powerGrids) {
        powerGrids.forEach(this::remove);
    }

    public void clear() {
        this.networks.clear();
    }

    /** 在卸载时丢弃该世界的待入网元件和拆网队列。 */
    public void unload(Level level) {
        this.networks.unload(level);
    }

    public void tick() {
        this.networks.tick();
    }

    public Set<PowerGrid> getGridSet(Level level) {
        return this.networks.grids(level);
    }

    public void onPlayerJoined(Level level, ServerPlayer player) {
        this.networks.onPlayerJoined(level, player);
    }
}
