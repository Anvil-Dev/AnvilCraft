package dev.dubhe.anvilcraft.recipe.generate;

import com.google.common.collect.HashBasedTable;
import com.google.common.collect.MultimapBuilder;
import com.google.common.collect.SetMultimap;
import com.google.common.collect.Table;
import dev.anvilcraft.lib.v2.util.predicate.ItemIngredientPredicate;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.recipe.anvil.wrap.MeshRecipe;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.AzaleaBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.SaplingBlock;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public class MeshRecipeGeneratingCache extends BaseGeneratingCache<MeshRecipe> {
    private static final Logger logger = BaseGeneratingCache.logger();

    private final SetMultimap<Item, Item> leavesAndSaplings = MultimapBuilder.hashKeys().hashSetValues().build();

    public MeshRecipeGeneratingCache(HolderLookup.Provider registries) {
        super(registries, "mesh", "mesh recipe");
        Table<Identifier, Item, List<Item>> treeIdAndLeavesAndSaplings = HashBasedTable.create();
        for (Holder<Item> holder : registries.lookupOrThrow(Registries.ITEM).listElements().toList()) {
            if (holder.value() instanceof BlockItem blockItem && blockItem.getBlock() instanceof LeavesBlock block) {
                Identifier leavesId = BuiltInRegistries.ITEM.getKey(blockItem);
                MeshRecipeGeneratingCache.logger.debug(
                    "Add a leaves block {} for generating mesh recipes", leavesId);
                treeIdAndLeavesAndSaplings.put(MeshRecipeGeneratingCache.getTreeId(block, leavesId), blockItem, new ArrayList<>());
            }
        }
        for (Holder<Item> holder : registries.lookupOrThrow(Registries.ITEM).listElements().toList()) {
            if (
                holder.value() instanceof BlockItem blockItem
                && (blockItem.getBlock() instanceof SaplingBlock || blockItem.getBlock() instanceof AzaleaBlock)
            ) {
                Identifier saplingId = BuiltInRegistries.ITEM.getKey(blockItem);
                MeshRecipeGeneratingCache.logger.debug(
                    "Add a sapling {} for generating mesh recipes", saplingId);
                Identifier treeId = MeshRecipeGeneratingCache.getTreeId(blockItem.getBlock(), saplingId);
                if (treeIdAndLeavesAndSaplings.containsRow(treeId)) {
                    treeIdAndLeavesAndSaplings.row(treeId).values().forEach(list -> list.add(blockItem));
                }
            }
        }
        for (Map<Item, List<Item>> leavesAndSaplings : treeIdAndLeavesAndSaplings.rowMap().values()) {
            leavesAndSaplings.forEach((leaves, saplings) -> {
                if (saplings.isEmpty()) return;
                this.leavesAndSaplings.putAll(leaves, saplings);
            });
        }
    }

    @Override
    public Optional<List<RecipeHolder<MeshRecipe>>> buildRecipes() {
        return this.buildRecipes(List.of());
    }

    /// 为没有独立过筛配方的树叶生成配方，保留数据包占用的配方标识符。
    ///
    /// @param existing 已注册的配方集合
    /// @return 待注册的生成配方列表；无待生成配方时返回空
    public Optional<List<RecipeHolder<MeshRecipe>>> buildRecipes(Collection<RecipeHolder<?>> existing) {
        if (this.leavesAndSaplings.isEmpty()) {
            return Optional.empty();
        }
        Set<Identifier> ids = new HashSet<>();
        List<ItemIngredientPredicate> inputs = new ArrayList<>();
        for (var holder : existing) {
            ids.add(holder.id().identifier());
            if (holder.value() instanceof MeshRecipe recipe && recipe.getInputItems().size() == 1) {
                inputs.add(recipe.getInputItems().getFirst());
            }
        }

        List<RecipeHolder<MeshRecipe>> recipeHolders = new ArrayList<>();

        for (Item leaves : this.leavesAndSaplings.keySet()) {
            Optional<ResourceKey<Item>> leavesKey = BuiltInRegistries.ITEM.getResourceKey(leaves);
            if (leavesKey.isEmpty()) {
                continue;
            }
            var leavesId = leavesKey.get().identifier();
            var newId = AnvilCraft.of("mesh/generated/%s/%s".formatted(leavesId.getNamespace(), leavesId.getPath()));
            var stack = leaves.getDefaultInstance();
            if (ids.contains(newId) || inputs.stream().anyMatch(input -> input.testIgnoreCount(stack))) {
                continue;
            }
            MeshRecipe.Builder recipeBuilder = MeshRecipe.builder()
                .requires(leaves)
                .result(leaves, 0.5F);
            for (Item sapling : this.leavesAndSaplings.get(leaves)) {
                recipeBuilder.result(sapling, 0.2F);
            }
            recipeHolders.add(new RecipeHolder<>(ResourceKey.create(Registries.RECIPE, newId), recipeBuilder.buildRecipe()));
        }

        return Optional.of(recipeHolders);
    }

    private static Identifier getTreeId(Block source, Identifier idFull) {
        int lastUnderscore = idFull.getPath().trim().lastIndexOf('_');
        if (lastUnderscore == -1 || (source instanceof BushBlock && !idFull.getPath().contains("sapling"))) return idFull;
        return idFull.withPath(idFull.getPath().trim().substring(0, lastUnderscore));
    }
}
