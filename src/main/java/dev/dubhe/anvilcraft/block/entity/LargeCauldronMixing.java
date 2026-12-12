package dev.dubhe.anvilcraft.block.entity;

import dev.dubhe.anvilcraft.api.event.LargeCauldronEvent;
import dev.dubhe.anvilcraft.api.fluid.LargeCauldronFluidHandler;
import dev.dubhe.anvilcraft.init.recipe.ModRecipeTypes;
import dev.dubhe.anvilcraft.recipe.FluidMixingRecipe;
import dev.dubhe.anvilcraft.recipe.sync.RecipesRecord;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** 在流体副本上匹配配方，全部物品产物能够入槽后才更新真实液层。 */
final class LargeCauldronMixing {
    private LargeCauldronMixing() {
    }

    static boolean process(LargeCauldronBlockEntity cauldron, ServerLevel level) {
        LargeCauldronFluidHandler fluids = cauldron.getFluids();
        List<FluidStack> stored = fluids.copyFluids();
        for (RecipeHolder<FluidMixingRecipe> holder : RecipesRecord.getRecipes(level).byType(ModRecipeTypes.FLUID_MIXING.get())) {
            FluidMixingRecipe recipe = holder.value();
            int batches = recipe.getMaximumBatches(stored);
            if (batches <= 0) {
                continue;
            }
            @Nullable List<FluidStack> mixed = recipe.consumesMaximum()
                ? findLargestFluidMixingResult(recipe, stored, batches)
                : simulateFluidMixing(recipe, stored, 1);
            if (mixed == null) {
                continue;
            }
            // 监听器可以替换产物。仅请求一次结果，避免预检和实际插入拿到不同的物品。
            List<ItemStack> outputs = new ArrayList<>();
            for (ItemStack stack : recipe.getItemResults()) {
                var event = new LargeCauldronEvent.MixingOutput(cauldron, stack.copy());
                outputs.add(NeoForge.EVENT_BUS.post(event).getResult());
            }
            if (!fluids.hasSameFluids(stored)) {
                return false;
            }
            if (insertAll(cauldron.getOutputHandler(), outputs)) {
                fluids.setFluids(mixed);
                return true;
            }
        }
        return false;
    }

    private static boolean insertAll(ResourceHandler<ItemResource> handler, List<ItemStack> outputs) {
        try (Transaction transaction = Transaction.openRoot()) {
            for (ItemStack stack : outputs) {
                if (stack.isEmpty()) {
                    continue;
                }
                int count = stack.getCount();
                if (handler.insert(ItemResource.of(stack), count, transaction) != count) {
                    return false;
                }
            }
            transaction.commit();
            return true;
        }
    }

    private static @Nullable List<FluidStack> findLargestFluidMixingResult(
        FluidMixingRecipe recipe,
        List<FluidStack> storedFluids,
        int maximumBatches
    ) {
        int low = 1;
        int high = maximumBatches;
        @Nullable List<FluidStack> best = null;
        while (low <= high) {
            int middle = low + (high - low) / 2;
            @Nullable List<FluidStack> candidate = simulateFluidMixing(recipe, storedFluids, middle);
            if (candidate == null) {
                high = middle - 1;
            } else {
                best = candidate;
                low = middle + 1;
            }
        }
        return best;
    }

    private static @Nullable List<FluidStack> simulateFluidMixing(
        FluidMixingRecipe recipe,
        List<FluidStack> storedFluids,
        int batches
    ) {
        var remainingFluids = recipe.consume(storedFluids, batches);
        var fluidResults = recipe.getFluidResults(batches);
        if (remainingFluids.isEmpty() || fluidResults.isEmpty()) {
            return null;
        }

        LargeCauldronFluidHandler simulatedFluids = new LargeCauldronFluidHandler(() -> {});
        simulatedFluids.setFluids(remainingFluids.get());
        for (FluidStack result : fluidResults.get()) {
            int filled = LargeCauldronBlockEntity.insertFluid(simulatedFluids, result);
            if (filled != result.getAmount()) {
                return null;
            }
        }
        return simulatedFluids.copyFluids();
    }
}
