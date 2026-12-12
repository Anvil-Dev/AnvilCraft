package dev.dubhe.anvilcraft.api.power;

import dev.dubhe.anvilcraft.network.PowerGridRemovePacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

public class PowerGridManager {
    private final Map<Level, Set<PowerGrid>> gridMap = Collections.synchronizedMap(new HashMap<>());
    private final LinkedBlockingQueue<Map.Entry<Level, IPowerComponent>> addQueue = new LinkedBlockingQueue<>();
    private final LinkedBlockingQueue<PowerGrid> gridAddQueue = new LinkedBlockingQueue<>();

    public PowerGridManager() {
    }

    public synchronized void addComponent(IPowerComponent component) {
        try {
            @Nullable Level level = component.getCurrentLevel();
            if (level == null) {
                return;
            }
            this.addQueue.offer(Map.entry(level, component), 500, TimeUnit.MICROSECONDS);
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
    }

    public synchronized void remove(PowerGrid powerGrid) {
        powerGrid.markedRemoval = true;
    }

    public synchronized void addGrid(PowerGrid powerGrid) {
        this.gridAddQueue.add(powerGrid);
    }

    @SuppressWarnings("unused")
    public synchronized void removeAll(Collection<PowerGrid> powerGrids) {
        powerGrids.forEach(this::remove);
    }

    public void clear() {
        this.gridMap.clear();
        this.addQueue.clear();
        this.gridAddQueue.clear();
    }

    public synchronized void tick() {
        this.addQueuedGrids();
        while (!this.addQueue.isEmpty()) {
            Map.Entry<Level, IPowerComponent> entry = this.addQueue.poll();
            if (entry == null) continue;
            IPowerComponent component = entry.getValue();
            Level level = entry.getKey();
            // 元件可能在排队期间被卸载或移到其他世界，旧请求不能再参与合网。
            if (component.getCurrentLevel() != level) {
                continue;
            }
            if (component instanceof BlockEntity entity && entity.isRemoved()) continue;
            if (component.getComponentType() == PowerComponentType.INVALID) continue;
            AtomicReference<PowerGrid> grid = new AtomicReference<>(null);
            Set<PowerGrid> grids = this.getGridSet(level);
            Set<PowerGrid> remove = Collections.synchronizedSet(new HashSet<>());
            grids.forEach(powerGrid -> {
                if (powerGrid.markedRemoval || !powerGrid.isInRange(component)) return;
                if (grid.get() == null) {
                    grid.set(powerGrid);
                } else {
                    grid.get().merge(powerGrid);
                    remove.add(powerGrid);
                    PacketDistributor.sendToAllPlayers(new PowerGridRemovePacket(powerGrid));
                }
            });
            grids.removeAll(remove);
            if (grid.get() == null) {
                grid.set(new PowerGrid(level));
            }
            grid.get().add(component);
            grids.add(grid.get());
        }
        for (Set<PowerGrid> grids : this.gridMap.values()) {
            Set<PowerGrid> remove = Collections.synchronizedSet(new HashSet<>());
            grids.forEach(powerGrid -> {
                if (powerGrid.isEmpty() || powerGrid.markedRemoval) {
                    remove.add(powerGrid);
                }
                powerGrid.tick();
            });
            grids.removeAll(remove);
        }
        this.addQueuedGrids();
    }

    private void addQueuedGrids() {
        PowerGrid powerGrid;
        while ((powerGrid = this.gridAddQueue.poll()) != null) {
            this.getGridSet(powerGrid.getLevel()).add(powerGrid);
        }
    }

    public Set<PowerGrid> getGridSet(Level level) {
        if (this.gridMap.containsKey(level)) {
            return this.gridMap.get(level);
        } else {
            Set<PowerGrid> grids = Collections.synchronizedSet(new HashSet<>());
            this.gridMap.put(level, grids);
            return grids;
        }
    }

    public void onPlayerJoined(Level level, ServerPlayer player) {
        Set<PowerGrid> grids = this.gridMap.get(level);
        if (grids == null) return;
        grids.forEach(it -> it.syncToPlayer(player));
    }
}
