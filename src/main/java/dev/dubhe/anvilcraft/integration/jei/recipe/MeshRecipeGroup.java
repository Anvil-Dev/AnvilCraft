package dev.dubhe.anvilcraft.integration.jei.recipe;

import com.google.common.collect.ArrayListMultimap;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.Multimap;
import dev.anvilcraft.lib.v2.util.NumberProviderUtil;
import dev.anvilcraft.lib.v2.util.predicate.ChanceItemStack;
import dev.anvilcraft.lib.v2.util.predicate.ItemIngredientPredicate;
import dev.dubhe.anvilcraft.init.recipe.ModRecipeTypes;
import dev.dubhe.anvilcraft.integration.jei.util.JeiRecipeUtil;
import dev.dubhe.anvilcraft.recipe.anvil.wrap.MeshRecipe;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.level.storage.loot.providers.number.ints.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProvider;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

public record MeshRecipeGroup(ItemIngredientPredicate ingredient, List<Result> results) {

    public static int maxRows;

    public static ImmutableList<MeshRecipeGroup> getAllRecipesGrouped() {
        MeshRecipeGroup.maxRows = 2;

        List<MeshRecipe> recipes = JeiRecipeUtil.getRecipesFromType(ModRecipeTypes.MESH.get());
        Multimap<ItemIngredientPredicate, MeshRecipe> ingredientGrouper = ArrayListMultimap.create();

        for (MeshRecipe recipe : recipes) {
            for (ItemIngredientPredicate ingredient : recipe.getInputItems()) {
                ingredientGrouper.put(ingredient, recipe);
            }
        }

        ImmutableList.Builder<MeshRecipeGroup> jeiRecipes = ImmutableList.builder();
        Comparator<Result> resultSorter = Comparator.comparingDouble(Result::expectedCount).reversed();

        for (ItemIngredientPredicate ingredient : ingredientGrouper.keySet()) {
            Collection<MeshRecipe> values = ingredientGrouper.get(ingredient);

            List<Result> results = new ArrayList<>(values.size());

            for (MeshRecipe recipe : values) {
                for (ChanceItemStack stack : recipe.getResultItems()) {
                    int resultCount = stack.count() instanceof ConstantValue(int value)
                        ? value
                        : 1;
                    results.add(new Result(stack.stack().withCount(resultCount), stack.count()));
                }
            }

            results.sort(resultSorter);

            jeiRecipes.add(new MeshRecipeGroup(ingredient, results));
            int rows = MeshRecipeGroup.rowsOf(results.size());
            if (rows > MeshRecipeGroup.maxRows) {
                MeshRecipeGroup.maxRows = rows;
            }
        }
        return jeiRecipes.build();
    }

    public static final int COLUMNS = 9;

    public static int rowsOf(int count) {
        return Math.max(1, Math.ceilDiv(count, MeshRecipeGroup.COLUMNS));
    }

    public int rows() {
        return MeshRecipeGroup.rowsOf(this.results.size());
    }

    public int columns(int row) {
        int count = this.results.size();
        int rows = this.rows();
        return count / rows + (row < count % rows ? 1 : 0);
    }

    public record Result(ItemStackTemplate item, ContextIntProvider provider, double expectedCount) {
        public Result(ItemStackTemplate item, ContextIntProvider provider) {
            this(item, provider, NumberProviderUtil.expected(provider));
        }
    }
}
