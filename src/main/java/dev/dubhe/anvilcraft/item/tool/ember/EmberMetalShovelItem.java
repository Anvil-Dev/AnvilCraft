package dev.dubhe.anvilcraft.item.tool.ember;

import dev.dubhe.anvilcraft.init.item.ModComponents;
import dev.dubhe.anvilcraft.init.item.ModToolMaterials;
import net.minecraft.util.Unit;
import net.minecraft.world.item.Item;

public class EmberMetalShovelItem extends Item {
    public EmberMetalShovelItem(Properties properties) {
        super(
            properties.shovel(ModToolMaterials.EMBER_METAL, 3, -3F)
                .fireResistant()
                .component(ModComponents.FIRE_REFORGING, Unit.INSTANCE)
        );
    }
}
