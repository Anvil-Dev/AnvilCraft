package dev.dubhe.anvilcraft.item.tool.amethyst;

import dev.dubhe.anvilcraft.init.item.ModToolMaterials;
import net.minecraft.world.item.Item;

public class AmethystAxeItem extends Item {
    public AmethystAxeItem(Properties properties) {
        super(properties.axe(ModToolMaterials.AMETHYST, 7.0F, -3.2F));
    }
}
