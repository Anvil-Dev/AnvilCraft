package dev.dubhe.anvilcraft.recipe.anvil.wrap;

import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.anvilcraft.lib.v2.util.predicate.BlockStatePredicate;
import dev.anvilcraft.lib.v2.util.predicate.ChanceBlockState;
import dev.anvilcraft.lib.v2.util.predicate.ChanceItemStack;
import dev.anvilcraft.lib.v2.util.predicate.ItemIngredientPredicate;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.init.recipe.ModRecipeTypes;
import dev.dubhe.anvilcraft.recipe.anvil.util.WrapUtils;
import dev.dubhe.anvilcraft.util.IdentifierUtil;
import lombok.Getter;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.Vec3i;
import net.minecraft.data.recipes.RecipeBuilder;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.function.Supplier;

/// 物品注入配方类
///
/// <p>该配方用于在铁砧下落时将物品注入到方块中，需要在铁砧下方放置特定方块作为注入目标</p>
@Getter
public class ItemInjectRecipe extends AbstractProcessRecipe<ItemInjectRecipe> {
    public static final RecipeSerializer<ItemInjectRecipe> SERIALIZER = new RecipeSerializer<>(
        RecordCodecBuilder.mapCodec(instance -> instance.group(
            ItemIngredientPredicate.CODEC
                .listOf()
                .optionalFieldOf("ingredients", List.of())
                .forGetter(ItemInjectRecipe::getInputItems),
            ChanceItemStack.CODEC
                .listOf()
                .optionalFieldOf("results", List.of())
                .forGetter(ItemInjectRecipe::getResultItems),
            BlockStatePredicate.CODEC
                .fieldOf("block_ingredient")
                .forGetter(ItemInjectRecipe::getFirstInputBlock),
            ChanceBlockState.CODEC.codec()
                .optionalFieldOf("block_result")
                .forGetter(recipe -> recipe.getResultBlocks().stream().findFirst())
        ).apply(instance, (ingredients, results, blockIngredient, blockResult) ->
            new ItemInjectRecipe(ingredients, results, blockIngredient, blockResult.orElse(null)))),
        StreamCodec.composite(
            ItemIngredientPredicate.STREAM_CODEC.apply(ByteBufCodecs.list()),
            ItemInjectRecipe::getInputItems,
            ChanceItemStack.STREAM_CODEC.apply(ByteBufCodecs.list()),
            ItemInjectRecipe::getResultItems,
            BlockStatePredicate.STREAM_CODEC,
            ItemInjectRecipe::getFirstInputBlock,
            ByteBufCodecs.optional(ChanceBlockState.STREAM_CODEC),
            recipe -> recipe.getResultBlocks().stream().findFirst(),
            (ingredients, results, blockIngredient, blockResult) ->
                new ItemInjectRecipe(ingredients, results, blockIngredient, blockResult.orElse(null))
        )
    );

    /// 构造一个物品注入配方
    ///
    /// @param itemIngredients 物品原料列表
    /// @param results         结果物品列表
    /// @param blockIngredient 方块原料谓词
    /// @param blockResult     方块结果
    public ItemInjectRecipe(
        List<ItemIngredientPredicate> itemIngredients,
        List<ChanceItemStack> results,
        BlockStatePredicate blockIngredient,
        @Nullable ChanceBlockState blockResult
    ) {
        super(
            new Property()
                .setItemInputOffset(Vec3.ZERO)
                .setInputItems(itemIngredients)
                .setItemOutputOffset(new Vec3(0.0, -1.0, 0.0))
                .setResultItems(results)
                .setBlockInputOffset(new Vec3i(0, -1, 0))
                .setInputBlocks(blockIngredient)
                .setBlockOutputOffset(new Vec3i(0, -1, 0))
                .setResultBlocks(blockResult == null ? List.of() : List.of(blockResult))
        );
    }

    @Override
    public RecipeType<ItemInjectRecipe> getType() {
        return ModRecipeTypes.ITEM_INJECT.get();
    }

    @Override
    public RecipeSerializer<ItemInjectRecipe> getSerializer() {
        return ItemInjectRecipe.SERIALIZER;
    }

    /// 创建一个构建器实例
    ///
    /// @return 构建器实例
    public static Builder builder() {
        return new Builder();
    }

    /// 物品注入配方构建器
    public static class Builder extends SimpleAbstractBuilder<ItemInjectRecipe, Builder> {
        /// 方块原料谓词构建器
        BlockStatePredicate.Builder blockIngredient = BlockStatePredicate.builder();

        /// 方块结果
        @Nullable ChanceBlockState blockResult = null;

        /// 设置输入方块
        ///
        /// @param block 输入方块
        ///
        /// @return 构建器实例
        public Builder inputBlock(Block block) {
            this.blockIngredient.of(block);
            return this;
        }

        /// 按标签匹配可注入的方块。
        public Builder inputBlock(HolderGetter<Block> blocks, TagKey<Block> tag) {
            this.blockIngredient.of(blocks, tag);
            return this;
        }

        /// 设置输入方块（供应器形式）
        ///
        /// @param block 输入方块供应器
        ///
        /// @return 构建器实例
        public Builder inputBlock(Supplier<? extends Block> block) {
            return this.inputBlock(block.get());
        }

        /// 设置结果方块
        ///
        /// @param block 结果方块
        ///
        /// @return 构建器实例
        public Builder resultBlock(Block block) {
            this.blockResult = new ChanceBlockState(block.defaultBlockState(), 1.0F);
            return this;
        }

        /// 设置结果方块（供应器形式）
        ///
        /// @param block 结果方块供应器
        ///
        /// @return 构建器实例
        public Builder resultBlock(Supplier<? extends Block> block) {
            return this.resultBlock(block.get());
        }

        @Override
        public String getType() {
            return "item_inject";
        }

        @Override
        public void validate(Identifier id) {
            if (this.itemIngredients.isEmpty()) {
                throw new IllegalArgumentException("Recipe ingredients must not be empty, RecipeId: " + id);
            }
            if (this.results.isEmpty() && this.blockResult == null) {
                throw new IllegalArgumentException("Recipe must have an item or block result, RecipeId: " + id);
            }
        }

        @Override
        protected ItemInjectRecipe of(List<ItemIngredientPredicate> itemIngredients, List<ChanceItemStack> results) {
            return new ItemInjectRecipe(itemIngredients, results, this.blockIngredient.build(), this.blockResult);
        }

        @Override
        public ItemStackTemplate getResult() {
            return this.blockResult == null ? super.getResult() : WrapUtils.getItem(this.blockResult);
        }

        @Override
        public Identifier getDefaultResultId() {
            if (!this.results.isEmpty()) {
                return IdentifierUtil.replaceNamespaceWhen(
                    RecipeBuilder.getDefaultRecipeId(this.results.getFirst().stack()).identifier(),
                    AnvilCraft.MOD_ID,
                    namespace -> namespace.equals(Identifier.DEFAULT_NAMESPACE)
                );
            } else if (this.blockResult != null) {
                return IdentifierUtil.replaceNamespaceWhen(
                    RecipeBuilder.getDefaultRecipeId(
                        new ItemStackTemplate(this.blockResult.state().getBlock().asItem())
                    ).identifier(),
                    AnvilCraft.MOD_ID,
                    namespace -> namespace.equals(Identifier.DEFAULT_NAMESPACE)
                );
            }
            return super.getDefaultResultId();
        }

        @Override
        protected Builder getThis() {
            return this;
        }
    }
}
