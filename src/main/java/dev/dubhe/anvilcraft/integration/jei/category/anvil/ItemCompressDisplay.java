package dev.dubhe.anvilcraft.integration.jei.category.anvil;

import dev.anvilcraft.lib.v2.recipe.InWorldRecipe;
import dev.anvilcraft.lib.v2.recipe.init.recipe.LibRecipeTypes;
import dev.anvilcraft.lib.v2.recipe.outcome.ChooseOneOutcome;
import dev.anvilcraft.lib.v2.recipe.outcome.IRecipeOutcome;
import dev.anvilcraft.lib.v2.recipe.outcome.SpawnItem;
import dev.anvilcraft.lib.v2.recipe.predicate.item.HasItemIngredient;
import dev.anvilcraft.lib.v2.util.predicate.ChanceItemStack;
import dev.anvilcraft.lib.v2.util.predicate.ItemIngredientPredicate;
import dev.dubhe.anvilcraft.init.recipe.ModRecipeTriggers;
import dev.dubhe.anvilcraft.recipe.anvil.predicate.block.HasCauldron;
import dev.dubhe.anvilcraft.recipe.anvil.wrap.ItemCompressRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.storage.loot.providers.number.BinomialDistributionGenerator;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

final class ItemCompressDisplay {
    private ItemCompressDisplay() {
    }

    static Optional<RecipeHolder<ItemCompressRecipe>> fromWorldRecipe(RecipeHolder<?> holder) {
        if (!(holder.value() instanceof InWorldRecipe recipe) || recipe.getType() != LibRecipeTypes.IN_WORLD_RECIPE.get()
            || recipe.trigger() != ModRecipeTriggers.ON_ANVIL_FALL_ON.get()
            || recipe.nonConflicting().stream().noneMatch(HasCauldron.class::isInstance)) {
            return Optional.empty();
        }
        List<ItemIngredientPredicate> inputs = new ArrayList<>();
        for (var predicate : recipe.conflicting()) {
            if (!(predicate instanceof HasItemIngredient ingredient)) {
                return Optional.empty();
            }
            inputs.add(ingredient.getItem());
        }
        List<ChanceItemStack> outputs = new ArrayList<>();
        for (var outcome : recipe.outcomes()) {
            if (!collectOutputs(outcome, 1, outputs)) {
                return Optional.empty();
            }
        }
        if (inputs.isEmpty() || outputs.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new RecipeHolder<>(holder.id(), new ItemCompressRecipe(inputs, outputs)));
    }

    private static boolean collectOutputs(IRecipeOutcome<?> outcome, float chance, List<ChanceItemStack> outputs) {
        if (outcome instanceof SpawnItem spawn) {
            if (chance == 1) {
                outputs.add(ChanceItemStack.of(spawn.item(), spawn.count()));
                return true;
            }
            if (!(spawn.count() instanceof ConstantValue count)
                || count.value() <= 0) {
                return false;
            }
            int amount = (int) count.value();
            if (amount <= 0) {
                return false;
            }
            // 分支只抽取一次，命中时整组物品一起产出。
            var stack = spawn.item().copyWithCount(amount);
            outputs.add(new ChanceItemStack(stack, BinomialDistributionGenerator.binomial(1, chance)));
            return true;
        }
        if (!(outcome instanceof ChooseOneOutcome choice)) {
            return true;
        }
        if (!(choice.chance() instanceof ConstantValue probability)) {
            return false;
        }
        // 爆炸等非物品分支也参与抽取，必须计入总权重。
        float total = 0;
        for (var entry : choice.choices()) {
            if (!(entry.weight() instanceof ConstantValue weight)) {
                return false;
            }
            total += weight.value();
        }
        if (total <= 0) {
            return false;
        }
        for (var entry : choice.choices()) {
            float weight = ((ConstantValue) entry.weight()).value();
            float branchChance = chance * probability.value() * weight / total;
            if (branchChance > 0 && !collectOutputs(entry.outcome(), branchChance, outputs)) {
                return false;
            }
        }
        return true;
    }
}
