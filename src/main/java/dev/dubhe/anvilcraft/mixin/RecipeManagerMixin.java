package dev.dubhe.anvilcraft.mixin;

import dev.dubhe.anvilcraft.recipe.anvil.procedural.ProceduralProcessStepManager;
import dev.dubhe.anvilcraft.recipe.generate.JewelCraftingRecipeGeneratingCache;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.HashSet;

@Mixin(RecipeManager.class)
abstract class RecipeManagerMixin {
    @Shadow
    private RecipeMap recipes;

    @Unique
    private HolderLookup.Provider anvilcraft$registries;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void anvilcraft$captureRegistries(HolderLookup.Provider registries, CallbackInfo ci) {
        this.anvilcraft$registries = registries;
    }

    @Inject(method = "finalizeRecipeLoading", at = @At("HEAD"))
    private void appendJewelRecipes(FeatureFlagSet flags, CallbackInfo ci) {
        var values = new ArrayList<RecipeHolder<?>>(this.recipes.values());
        var ids = new HashSet<>(values.stream().map(RecipeHolder::id).toList());
        new JewelCraftingRecipeGeneratingCache(this.anvilcraft$registries, values).buildRecipes().ifPresent(generated -> {
            for (var recipe : generated) {
                if (ids.add(recipe.id())) values.add(recipe);
            }
        });
        this.recipes = RecipeMap.createClient(values);
    }

    @Inject(method = "finalizeRecipeLoading", at = @At("TAIL"))
    private void indexProceduralSteps(FeatureFlagSet flags, CallbackInfo ci) {
        // 首次加载与重载都会先绑定新标签，再完成配方加载，此时才能按步骤的方块标签建立索引。
        ProceduralProcessStepManager.initialize(this.recipes);
    }
}
