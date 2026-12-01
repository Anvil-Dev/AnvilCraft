package dev.dubhe.anvilcraft.recipe.anvil.builder;

import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.util.ResourceLocationUtil;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementRequirements;
import net.minecraft.advancements.AdvancementRewards;
import net.minecraft.advancements.Criterion;
import net.minecraft.advancements.critereon.RecipeUnlockedTrigger;
import net.minecraft.data.recipes.RecipeBuilder;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Recipe;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 抽象配方构建器类，用于构建各种类型的配方
 * 该类实现了 RecipeBuilder 接口，提供了构建配方的基本功能
 *
 * @param <T> 配方类型
 */
public abstract class AbstractRecipeBuilder<T extends Recipe<?>> implements RecipeBuilder {
    /**
     * 存储配方条件的映射表
     */
    protected final Map<String, Criterion<?>> criteria = new LinkedHashMap<>();

    /**
     * 添加解锁条件
     *
     * @param name      条件名称
     * @param criterion 条件
     * @return 配方构建器实例
     */
    @Override
    public RecipeBuilder unlockedBy(String name, Criterion<?> criterion) {
        this.criteria.put(name, criterion);
        return this;
    }

    /**
     * 设置配方组
     *
     * @param groupName 配方组名称
     * @return 配方构建器实例
     */
    @Override
    public RecipeBuilder group(@Nullable String groupName) {
        return this;
    }

    /**
     * 保存配方到指定位置
     *
     * @param output 配方输出
     * @param id 配方ID
     */
    @Override
    public void save(RecipeOutput output, ResourceLocation id) {
        this.validate(id);
        Advancement.Builder advancement = output
            .advancement()
            .addCriterion("has_the_recipe", RecipeUnlockedTrigger.unlocked(id))
            .rewards(AdvancementRewards.Builder.recipe(id))
            .requirements(AdvancementRequirements.Strategy.OR);
        this.criteria.forEach(advancement::addCriterion);
        T recipe = this.buildRecipe();
        output.accept(id, recipe, advancement.build(id.withPrefix("recipes/")));
    }

    /**
     * 保存配方到指定位置
     *
     * @param output 配方输出
     * @param id 配方ID的字符串形式
     */
    @Override
    public void save(RecipeOutput output, String id) {
        ResourceLocation defaultId = this.getDefaultResultId();
        ResourceLocation inputId = ResourceLocationUtil.parseWithAncAsDefault(id);
        if (inputId.equals(defaultId)) {
            throw new IllegalStateException("Recipe " + id + " should remove its 'save' argument as it is equal to default one");
        } else {
            this.save(output, inputId.withPrefix(this.getType() + "/"));
        }
    }

    /**
     * 保存配方
     *
     * @param output 配方输出
     */
    @Override
    public void save(RecipeOutput output) {
        this.save(output, this.getDefaultResultId().withPrefix(this.getType() + "/"));
    }

    /**
     * 保存配方到指定位置
     *
     * @param output 配方输出
     * @param namespace 配方 ID 的命名空间
     */
    public void saveWith(RecipeOutput output, String namespace) {
        ResourceLocation defaultId = this.getDefaultResultId();
        if (namespace.equals(defaultId.getNamespace())) {
            throw new IllegalStateException(
                "Recipe " + defaultId + " should replace its 'saveWith' with 'save(output)' as it is equal to default one"
            );
        } else {
            this.save(output, ResourceLocation.fromNamespaceAndPath(namespace, defaultId.getPath()).withPrefix(this.getType() + "/"));
        }
    }

    /**
     * 构建配方
     *
     * @return 配方实例
     */
    public abstract T buildRecipe();

    /**
     * 验证配方参数
     *
     * @param id 配方ID
     */
    public abstract void validate(ResourceLocation id);

    /**
     * 获取配方类型
     *
     * @return 配方类型
     */
    public abstract String getType();

    /**
     * 获取配方结果物品
     *
     * @return 配方结果物品
     */
    public abstract Item getResult();

    /**
     * 获取默认配方结果 ID
     *
     * <p>原版物品的结果 ID 会被替换为 AnvilCraft 命名空间，其他模组的物品保留原命名空间</p>
     *
     * @return 默认配方结果 ID
     */
    public ResourceLocation getDefaultResultId() {
        return ResourceLocationUtil.replaceNamespaceWhen(
            RecipeBuilder.getDefaultRecipeId(this.getResult()),
            AnvilCraft.MOD_ID,
            namespace -> namespace.equals(ResourceLocation.DEFAULT_NAMESPACE)
        );
    }
}
