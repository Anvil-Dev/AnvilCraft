package dev.dubhe.anvilcraft.api.power;

import dev.anvilcraft.lib.v2.power.PowerDispatch;
import dev.anvilcraft.lib.v2.power.PowerTopology;
import dev.dubhe.anvilcraft.block.entity.ChargerBlockEntity;
import dev.dubhe.anvilcraft.item.armor.WeatherproofChestplateItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.List;

/** 将砧艺的充电器、移动负载和装备充电规则接入电网结算。 */
final class PowerGridState {
    final FastShape area = new FastShape(List.of());
    final PowerTopology<IPowerComponent> topology = new PowerTopology<>(this.area);
    PowerDispatch.Balance balance = new PowerDispatch.Balance(0, 0, false);

    /** 元件失效时先处理拆网，由拆网后的各个子网分别结算。 */
    boolean refresh(PowerGrid grid, boolean exchange) {
        PowerDispatch dispatch = new PowerDispatch();
        for (IPowerComponent node : this.topology.nodes()) {
            if (!node.isValidNode()) {
                grid.remove(node);
                return true;
            }
            if (node instanceof ChargerBlockEntity charger && charger.isFeCharging()) {
                charger.refreshGridDemand(0);
                if (charger.getTimeLeft() > 0 && !charger.getBlockState().getValue(BlockStateProperties.POWERED)) {
                    dispatch.share(charger::refreshGridDemand);
                }
            } else {
                dispatch.include(node);
            }
        }

        for (DynamicPowerComponent mobile : List.copyOf(grid.getDynamicComponents())) {
            Entity owner = mobile.getOwner();
            if (owner.level() != grid.getLevel() || !this.area.intersects(mobile.boundingBox())) {
                mobile.switchTo(null);
                continue;
            }
            if (owner instanceof ServerPlayer player) {
                WeatherproofChestplateItem.clearGridDemand(mobile);
                if (WeatherproofChestplateItem.canChargeFromGrid(player)) {
                    dispatch.share(available -> WeatherproofChestplateItem.refreshGridDemand(player, available));
                }
            }
            dispatch.demand(mobile.getPowerConsumption());
        }

        PowerDispatch.Balance next = dispatch.balance();
        if (exchange) {
            next = dispatch.exchange(next);
        }
        if (!next.equals(this.balance)) {
            this.balance = next;
            grid.markChanged();
        }
        return false;
    }
}
