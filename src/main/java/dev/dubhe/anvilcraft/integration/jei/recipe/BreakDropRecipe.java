package dev.dubhe.anvilcraft.integration.jei.recipe;

import dev.dubhe.anvilcraft.init.block.ModBlocks;
import dev.dubhe.anvilcraft.integration.jei.util.LootDropReader;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.List;

public record BreakDropRecipe(Block block, boolean silkTouchDrop, List<DropEntry> drops) {
    public record DropEntry(ItemStack stack, float chance, boolean fortuneAffected) {
    }

    public static List<BreakDropRecipe> allRecipes() {
        List<BreakDropRecipe> recipes = new ArrayList<>();
        for (Block block : List.of(ModBlocks.ANCIENT_SEA_REEF.get(), ModBlocks.MONOLITH.get())) {
            BreakDropRecipe recipe = LootDropReader.read(block);
            if (recipe == null || recipe.drops().isEmpty()) continue;
            recipes.add(recipe);
        }
        return recipes;
    }
}
