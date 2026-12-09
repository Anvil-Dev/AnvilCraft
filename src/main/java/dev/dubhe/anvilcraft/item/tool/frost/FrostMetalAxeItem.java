package dev.dubhe.anvilcraft.item.tool.frost;

import dev.dubhe.anvilcraft.init.item.ModComponents;
import dev.dubhe.anvilcraft.init.item.ModToolMaterials;
import dev.dubhe.anvilcraft.item.property.component.Merciless;
import net.minecraft.world.item.Item;

public class FrostMetalAxeItem extends Item {
    public FrostMetalAxeItem(Properties properties) {
        super(properties.axe(ModToolMaterials.FROST_METAL, 9, -3F)
            .component(ModComponents.MERCILESS, Merciless.DEFAULT));
    }
}
