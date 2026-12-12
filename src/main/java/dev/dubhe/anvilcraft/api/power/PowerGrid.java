package dev.dubhe.anvilcraft.api.power;

import dev.anvilcraft.lib.v2.power.PowerNetworks;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.network.PowerGridRemovePacket;
import dev.dubhe.anvilcraft.network.PowerGridSyncChunkPacket;
import lombok.Getter;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/// 电网
@SuppressWarnings("unused")
public class PowerGrid implements PowerNetworks.Grid<IPowerComponent, PowerGrid> {
    public static boolean isServerClosing = false;
    public static final PowerGridManager MANAGER = new PowerGridManager();
    /**
     * 电网逻辑的运行间隔（tick），同时是能量记账单位；运行时读取配置。
     */

    public static int gridInterval() {
        return AnvilCraft.CONFIG.machines.powerGridTick;
    }

    @Getter
    public boolean markedRemoval = false;

    private boolean changed = true;

    private final PowerGridState state = new PowerGridState();
    @Getter
    private final Set<DynamicPowerComponent> dynamicComponents = Collections.synchronizedSet(new HashSet<>());

    public int getGenerate() {
        return Math.clamp(this.state.balance.generated(), 0, Integer.MAX_VALUE);
    }

    public int getConsume() {
        return Math.clamp(this.state.balance.consumed(), 0, Integer.MAX_VALUE);
    }

    public boolean isHasInfinitePower() {
        return this.state.balance.infinite();
    }

    public Set<IPowerComponent> getComponents() {
        return this.state.topology.nodes();
    }

    public @Nullable FastShape getShape() {
        return this.pos == null ? null : this.state.area;
    }

    @Getter
    private @Nullable BlockPos pos = null;

    @Getter
    private final Level level;

    public PowerGrid(Level level) {
        this.level = level;
    }

    static {
        ConnectivityChecker.register(new FastCollisionConnectivityChecker());
    }

    @Override
    public void attach(IPowerComponent component) {
        this.add(component);
    }

    public void update(boolean forced) {
        if (forced || this.changed) {
            PowerGridSyncChunkPacket.send(this);
        }
    }

    public int getComponentCount() {
        return this.getComponents().size();
    }

    @Override
    public boolean isEmpty() {
        return this.getComponentCount() <= 0;
    }

    /// 获取电网中的剩余电量
    ///
    /// @return 剩余电量，可为负值
    public int getRemaining() {
        return Math.clamp(this.state.balance.remaining(), Integer.MIN_VALUE, Integer.MAX_VALUE);
    }

    public void markChanged() {
        this.changed = true;
    }

    /// 总电力刻
    public static void tickGrid() {
        PowerGrid.MANAGER.tick();
    }

    /// 电力刻
    @Override
    public void tick() {
        if (this.level.getGameTime() % PowerGrid.gridInterval() != 0) return;
        if (this.markedRemoval) {
            return;
        }
        if (this.state.refresh(this, true)) {
            return;
        }
        this.gridTick();
        this.update(false);
        this.changed = false;
    }

    private void gridTick() {
        this.getComponents().forEach(IPowerComponent::gridTick);
        this.dynamicComponents.forEach(DynamicPowerComponent::gridTick);
    }

    public boolean flush() {
        return this.state.refresh(this, false);
    }

    public boolean inRangeFast(Vec3 pos) {
        return this.state.area.inRange(pos);
    }

    public boolean collideFast(AABB box) {
        return this.state.area.intersects(box);
    }

    /// 是否正常工作（未过载）
    public boolean isWorking() {
        return this.state.balance.working();
    }

    /// 增加电力元件
    ///
    /// @param components 元件
    public void add(IPowerComponent... components) {
        for (IPowerComponent component : components) {
            if (!component.isValidNode() || !this.state.topology.add(component)) {
                continue;
            }
            component.setGrid(this);
            if (this.pos == null) {
                this.pos = component.getPos().immutable();
            }
        }
        this.flush();
        this.changed = true;
    }

    public void notifyLeaving(DynamicPowerComponent component) {
        this.dynamicComponents.remove(component);
    }

    public void notifyEntering(DynamicPowerComponent component) {
        this.dynamicComponents.add(component);
    }

    /// 移除电网元件
    ///
    /// @param components 元件
    public static void removeComponent(IPowerComponent... components) {
        try {
            if (PowerGrid.isServerClosing) {
                return;
            }
            Map<PowerGrid, List<IPowerComponent>> byGrid = new HashMap<>();
            for (IPowerComponent component : components) {
                @Nullable PowerGrid grid = component.getGrid();
                if (grid != null) {
                    byGrid.computeIfAbsent(grid, ignored -> new ArrayList<>()).add(component);
                }
            }
            byGrid.forEach((grid, nodes) -> grid.remove(nodes.toArray(IPowerComponent[]::new)));
        } catch (Exception e) {
            AnvilCraft.LOGGER.error(e.getMessage(), e);
        }
    }

    /// 移除电力元件
    ///
    /// @param components 电力元件
    public void remove(IPowerComponent... components) {
        Set<IPowerComponent> removed = new HashSet<>();
        for (IPowerComponent component : components) {
            if (component.getGrid() == this && this.getComponents().contains(component)) {
                removed.add(component);
            }
        }
        // 同一批卸载的元件可能包含多个桥接点，必须在拆分前一并断开。
        for (IPowerComponent component : this.getComponents()) {
            if (!component.isValidNode()) {
                removed.add(component);
            }
        }
        if (removed.isEmpty()) {
            return;
        }
        List<Set<IPowerComponent>> groups = this.state.topology.remove(removed);
        removed.forEach(component -> component.setGrid(null));
        if (this.isEmpty()) {
            for (DynamicPowerComponent dynamicComponent : List.copyOf(this.dynamicComponents)) {
                dynamicComponent.switchTo(null);
            }
            this.markedRemoval = true;
            PacketDistributor.sendToAllPlayers(new PowerGridRemovePacket(this));
            return;
        }

        List<PowerGrid> affectedGrids = new ArrayList<>();
        affectedGrids.add(this);
        for (Set<IPowerComponent> group : groups) {
            group.forEach(component -> component.setGrid(null));
            PowerGrid split = new PowerGrid(this.level);
            split.add(group.toArray(IPowerComponent[]::new));
            if (!split.isEmpty() && !split.markedRemoval) {
                PowerGrid.MANAGER.addGrid(split);
                affectedGrids.add(split);
            }
        }
        this.pos = this.getComponents().iterator().next().getPos().immutable();
        this.reassignDynamicComponents(affectedGrids);
        for (PowerGrid grid : affectedGrids) {
            if (grid.isEmpty() || grid.markedRemoval || grid.flush()) {
                continue;
            }
            grid.changed = false;
            PowerGridSyncChunkPacket.sendToAllPlayers(grid);
        }
    }

    private void reassignDynamicComponents(List<PowerGrid> grids) {
        for (DynamicPowerComponent component : new ArrayList<>(this.dynamicComponents)) {
            @Nullable PowerGrid target = null;
            for (PowerGrid grid : grids) {
                if (grid.level == component.getOwner().level() && grid.collideFast(component.boundingBox())) {
                    target = grid;
                    break;
                }
            }
            component.switchTo(target);
        }
    }

    /// 将另一个电网合并至当前电网
    ///
    /// @param grid 电网
    @Override
    public void merge(PowerGrid grid) {
        this.add(grid.getComponents().toArray(IPowerComponent[]::new));
        for (DynamicPowerComponent component : new ArrayList<>(grid.dynamicComponents)) {
            component.switchTo(component.getOwner().level() == this.level ? this : null);
        }
        this.changed = true;
    }

    /// 判断元件是否在电网范围内
    ///
    /// @param component 元件
    /// @return 元件是否在电网范围内
    @Override
    public boolean isInRange(IPowerComponent component) {
        return ConnectivityChecker.check(this, component);
    }

    /// 增加电力元件
    ///
    /// @param components 元件
    public static void addComponent(IPowerComponent... components) {
        for (IPowerComponent component : components) {
            PowerGrid.MANAGER.addComponent(component);
        }
    }

    void syncToPlayer(ServerPlayer player) {
        PowerGridSyncChunkPacket.sendToPlayer(this, player);
    }

    public static Optional<PowerGrid> findPowerGridContains(Level level, Vec3 vec3) {
        Optional<PowerGrid> powerGrid = Optional.empty();
        for (PowerGrid it : PowerGrid.MANAGER.getGridSet(level)) {
            if (it.inRangeFast(vec3)) {
                return Optional.of(it);
            }
        }
        return Optional.empty();
    }

    public static Optional<PowerGrid> findPowerGridContains(Level level, AABB vec3) {
        Optional<PowerGrid> powerGrid = Optional.empty();
        for (PowerGrid it : PowerGrid.MANAGER.getGridSet(level)) {
            if (it.collideFast(vec3)) {
                return Optional.of(it);
            }
        }
        return Optional.empty();
    }

    /// 清空电网
    public static void clear() {
        PowerGrid.MANAGER.clear();
    }

}
