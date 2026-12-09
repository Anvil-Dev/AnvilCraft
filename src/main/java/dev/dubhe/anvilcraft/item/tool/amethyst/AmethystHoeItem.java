package dev.dubhe.anvilcraft.item.tool.amethyst;

import dev.dubhe.anvilcraft.init.item.ModToolMaterials;
import net.minecraft.world.item.Item;

public class AmethystHoeItem extends Item {
    public AmethystHoeItem(Properties properties) {
        super(properties.hoe(ModToolMaterials.AMETHYST, -1.0F, -2.0F));
    }
}