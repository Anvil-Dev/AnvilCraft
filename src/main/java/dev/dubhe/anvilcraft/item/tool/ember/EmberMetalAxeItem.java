package dev.dubhe.anvilcraft.item.tool.ember;

import dev.dubhe.anvilcraft.init.item.ModComponents;
import dev.dubhe.anvilcraft.init.item.ModToolMaterials;
import net.minecraft.util.Unit;
import net.minecraft.world.item.Item;

public class EmberMetalAxeItem extends Item {
    public EmberMetalAxeItem(Properties properties) {
        super(properties.axe(ModToolMaterials.EMBER_METAL, 6, -3F)
            .fireResistant()
            .component(ModComponents.FIRE_REFORGING, Unit.INSTANCE));
    }
}
