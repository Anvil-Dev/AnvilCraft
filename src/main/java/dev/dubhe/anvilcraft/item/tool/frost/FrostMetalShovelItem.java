package dev.dubhe.anvilcraft.item.tool.frost;

import dev.dubhe.anvilcraft.init.item.ModComponents;
import dev.dubhe.anvilcraft.init.item.ModToolMaterials;
import dev.dubhe.anvilcraft.item.property.component.Merciless;
import net.minecraft.world.item.Item;

public class FrostMetalShovelItem extends Item {
    public FrostMetalShovelItem(Properties properties) {
        super(
            properties.shovel(ModToolMaterials.FROST_METAL, 5, -3F)
                .component(ModComponents.MERCILESS, Merciless.DEFAULT)
        );
    }
}
