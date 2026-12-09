package dev.dubhe.anvilcraft.item.tool.amethyst;

import dev.dubhe.anvilcraft.init.item.ModToolMaterials;
import net.minecraft.world.item.Item;

public class AmethystShovelItem extends Item {
    public AmethystShovelItem(Properties properties) {
        super(properties.shovel(ModToolMaterials.AMETHYST, 1.5F, -3.0F));
    }
}
