package dev.dubhe.anvilcraft.item.tool.royal;

import dev.dubhe.anvilcraft.init.item.ModToolMaterials;
import net.minecraft.world.item.Item;

public class RoyalSteelAxeItem extends Item {
    public RoyalSteelAxeItem(Properties properties) {
        super(properties.axe(ModToolMaterials.ROYAL_STEEL, 5, -3.0F));
    }
}
