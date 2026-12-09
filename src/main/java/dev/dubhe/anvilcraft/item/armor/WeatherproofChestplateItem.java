package dev.dubhe.anvilcraft.item.armor;

import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.api.item.ICapacitorChargeable;
import dev.dubhe.anvilcraft.api.item.IFullCapacitor;
import dev.dubhe.anvilcraft.api.power.DynamicPowerComponent;
import dev.dubhe.anvilcraft.api.power.IDynamicPowerComponentHolder;
import dev.dubhe.anvilcraft.api.power.PowerGrid;
import dev.dubhe.anvilcraft.init.item.ModComponents;
import dev.dubhe.anvilcraft.inventory.PocketInventory;
import dev.dubhe.anvilcraft.item.property.component.StoredEnergy;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.item.ItemStack;

public class WeatherproofChestplateItem extends IonoCraftBackpackItem implements ICapacitorChargeable {

    /** 能量上限，运行时读取配置。 */
    public static int maxEnergy() {
        return AnvilCraft.CONFIG.equipment.weatherproofChestplateMaxEnergy;
    }

    /** 每个飞行刻消耗的能量，运行时读取配置。 */
    public static int flightConsumption() {
        return AnvilCraft.CONFIG.equipment.weatherproofChestplateFlightConsumption;
    }

    /** 每千瓦电力换算的能量，随飞行消耗推导。 */
    private static int gridEnergyPerKw() {
        return 24 * flightConsumption() / 64;
    }

    private static final DynamicPowerComponent.PowerConsumption[] CHARGING_POWER = {
        new DynamicPowerComponent.PowerConsumption(64), new DynamicPowerComponent.PowerConsumption(128),
        new DynamicPowerComponent.PowerConsumption(256), new DynamicPowerComponent.PowerConsumption(512)
    };

    public WeatherproofChestplateItem(Properties properties) {
        super(properties.component(ModComponents.STORED_ENERGY, StoredEnergy.EMPTY), true);
    }

    public ItemStack creativeStack() {
        ItemStack stack = this.getDefaultInstance();
        stack.set(ModComponents.STORED_ENERGY, new StoredEnergy(maxEnergy()));
        return stack;
    }

    public static int getEnergyStored(ItemStack stack) {
        return Math.clamp(stack.getOrDefault(ModComponents.STORED_ENERGY, StoredEnergy.EMPTY).value(), 0, maxEnergy());
    }

    public static boolean canFly(ItemStack stack) {
        return getEnergyStored(stack) >= flightConsumption();
    }

    @Override
    public boolean canAccept(ItemStack stack, IFullCapacitor capacitor, ItemStack capacitorStack, boolean force) {
        return force || getEnergyStored(stack) <= flightConsumption();
    }

    @Override
    public boolean charge(ItemStack stack, IFullCapacitor capacitor, ItemStack capacitorStack) {
        return this.canAccept(stack, capacitor, capacitorStack, false) && this.chargeForce(stack, capacitor, capacitorStack);
    }

    public static void clearGridDemand(DynamicPowerComponent component) {
        for (DynamicPowerComponent.PowerConsumption demand : CHARGING_POWER) {
            component.getPowerConsumptions().remove(demand);
        }
    }

    /** 仅将当前需要补充能量的胸甲计入电网充电功率分配。 */
    public static boolean canChargeFromGrid(ServerPlayer player) {
        ItemStack stack = getByPlayer(player);
        PowerGrid grid = IDynamicPowerComponentHolder.of(player).anvilcraft$getPowerComponent().getPowerGrid();
        return stack.getItem() instanceof WeatherproofChestplateItem && grid != null && player.isAlive()
            && !player.isCreative() && !player.isSpectator() && getEnergyStored(stack) < maxEnergy();
    }

    public static int refreshGridDemand(ServerPlayer player, long available) {
        if (!canChargeFromGrid(player)) {
            return 0;
        }
        DynamicPowerComponent component = IDynamicPowerComponentHolder.of(player).anvilcraft$getPowerComponent();
        for (int index = CHARGING_POWER.length - 1; index >= 0; index--) {
            if (available < CHARGING_POWER[index].amount()) continue;
            component.getPowerConsumptions().add(CHARGING_POWER[index]);
            return CHARGING_POWER[index].amount();
        }
        return 0;
    }

    private static void chargeFromGrid(ServerPlayer player, ItemStack stack) {
        if (player.level().getGameTime() % PowerGrid.gridInterval() != 0) return;
        DynamicPowerComponent component = IDynamicPowerComponentHolder.of(player).anvilcraft$getPowerComponent();
        PowerGrid grid = component.getPowerGrid();
        if (grid == null || !grid.isWorking()) return;
        for (DynamicPowerComponent.PowerConsumption demand : CHARGING_POWER) {
            if (!component.getPowerConsumptions().contains(demand) || grid.getGenerate() < demand.amount()) continue;
            int energy = Math.min(maxEnergy(), getEnergyStored(stack) + demand.amount() * gridEnergyPerKw());
            stack.set(ModComponents.STORED_ENERGY, new StoredEnergy(energy));
            break;
        }
    }

    public static void tickEnergy(ServerPlayer player) {
        ItemStack stack = getByPlayer(player);
        if (!(stack.getItem() instanceof WeatherproofChestplateItem armor) || !player.isAlive()
            || player.isCreative() || player.isSpectator()) return;
        if (player.getAbilities().flying) {
            stack.set(ModComponents.STORED_ENERGY, new StoredEnergy(Math.max(0, getEnergyStored(stack) - flightConsumption())));
        }
        chargeFromGrid(player, stack);
        if (getEnergyStored(stack) > flightConsumption()) return;
        for (ItemStack source : PocketInventory.carriedItems(player)) {
            if (source.isEmpty() || !(source.getItem() instanceof IFullCapacitor capacitor)) continue;
            if (!armor.charge(stack, capacitor, source.copy())) continue;
            ItemStack empty = capacitor.getEmpty(source);
            armor.onCharged(stack, capacitor, source.copy());
            source.shrink(1);
            player.getInventory().placeItemBackInInventory(empty, Prediction.SERVER_ONLY);
            break;
        }
    }
}
