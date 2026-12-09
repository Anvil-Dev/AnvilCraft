package dev.dubhe.anvilcraft.item.tool.royal;

import dev.dubhe.anvilcraft.init.item.ModToolMaterials;
import net.minecraft.world.item.Item;

public class RoyalSteelHoeItem extends Item {
    public RoyalSteelHoeItem(Properties properties) {
        super(properties.hoe(ModToolMaterials.ROYAL_STEEL, -3F, 0F));
    }
}
