package dev.dubhe.anvilcraft.item.tool.royal;

import dev.dubhe.anvilcraft.init.item.ModToolMaterials;
import net.minecraft.world.item.Item;

public class RoyalSteelShovelItem extends Item {
    public RoyalSteelShovelItem(Properties properties) {
        super(properties.shovel(ModToolMaterials.ROYAL_STEEL, 1.5F, -3.0F));
    }
}
