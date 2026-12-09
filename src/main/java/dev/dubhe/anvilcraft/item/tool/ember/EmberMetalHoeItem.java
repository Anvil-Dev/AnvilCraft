package dev.dubhe.anvilcraft.item.tool.ember;

import dev.dubhe.anvilcraft.init.item.ModComponents;
import dev.dubhe.anvilcraft.init.item.ModToolMaterials;
import net.minecraft.util.Unit;
import net.minecraft.world.item.Item;

public class EmberMetalHoeItem extends Item {
    public EmberMetalHoeItem(Properties properties) {
        super(properties.hoe(ModToolMaterials.EMBER_METAL, -3, 0)
            .fireResistant()
            .component(ModComponents.FIRE_REFORGING, Unit.INSTANCE));
    }
}
