package dev.dubhe.anvilcraft.item.tool.frost;

import dev.dubhe.anvilcraft.init.item.ModComponents;
import dev.dubhe.anvilcraft.init.item.ModToolMaterials;
import dev.dubhe.anvilcraft.item.property.component.Merciless;
import net.minecraft.world.item.Item;

public class FrostMetalHoeItem extends Item {
    public FrostMetalHoeItem(Properties properties) {
        super(properties.hoe(ModToolMaterials.FROST_METAL, 1, 0)
            .component(ModComponents.MERCILESS, Merciless.DEFAULT));
    }
}
