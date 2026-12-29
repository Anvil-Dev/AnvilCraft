package dev.dubhe.anvilcraft.integration.jei.util;

import com.google.common.collect.ImmutableList;
import dev.anvilcraft.lib.v2.util.NumberProviderUtil;
import dev.anvilcraft.lib.v2.util.predicate.BlockStatePredicate;
import dev.anvilcraft.lib.v2.util.predicate.ChanceBlockState;
import dev.anvilcraft.lib.v2.util.predicate.ChanceItemStack;
import dev.dubhe.anvilcraft.recipe.sync.RecipesRecord;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.storage.loot.providers.number.floats.ContextFloatProvider;
import net.minecraft.world.level.storage.loot.providers.number.ints.BinomialDistributionGenerator;
import net.minecraft.world.level.storage.loot.providers.number.ints.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProvider;
import net.minecraft.world.level.storage.loot.providers.number.ints.UniformGenerator;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;

public class JeiRecipeUtil {
    private static final DecimalFormat FORMATTER = new DecimalFormat();

    public static <I extends RecipeInput, T extends Recipe<I>> List<T> getRecipesFromType(RecipeType<T> recipeType) {
        List<T> recipes = new ArrayList<>();
        for (RecipeHolder<T> holder : RecipesRecord.CLIENTSIDE.byType(recipeType)) {
            recipes.add(holder.value());
        }
        return recipes;
    }

    public static <I extends RecipeInput, T extends Recipe<I>> List<RecipeHolder<T>> getRecipeHoldersFromType(RecipeType<T> recipeType) {
        return new ArrayList<>(RecipesRecord.CLIENTSIDE.byType(recipeType));
    }

    public static void addInvisibleInput(IRecipeLayoutBuilder builder, BlockStatePredicate predicate) {
        JeiRecipeUtil.addInvisibleIngredients(builder, RecipeIngredientRole.INPUT, predicate);
    }

    public static void addInvisibleInputs(IRecipeLayoutBuilder builder, Iterable<BlockStatePredicate> predicates) {
        for (BlockStatePredicate predicate : predicates) {
            JeiRecipeUtil.addInvisibleIngredients(builder, RecipeIngredientRole.INPUT, predicate);
        }
    }

    public static void addInvisibleOutput(IRecipeLayoutBuilder builder, ChanceBlockState state) {
        JeiRecipeUtil.addInvisibleIngredients(builder, RecipeIngredientRole.OUTPUT, state);
    }

    public static void addInvisibleIngredients(IRecipeLayoutBuilder builder, RecipeIngredientRole role, BlockStatePredicate predicate) {
        builder.addInvisibleIngredients(role).addItemStacks(
            predicate.getBlocks().stream().map(holder -> new ItemStack(holder.value())).toList()
        );
    }

    public static void addInvisibleIngredients(IRecipeLayoutBuilder builder, RecipeIngredientRole role, ChanceBlockState state) {
        builder.addInvisibleIngredients(role).add(state.state().getBlock());
    }

    public static List<Component> getTooltips(ContextFloatProvider provider) {
        ImmutableList.Builder<Component> tooltipLines = new ImmutableList.Builder<>();

        if (provider instanceof net.minecraft.world.level.storage.loot.providers.number.floats.ConstantValue constant) {
            float value = constant.value();
            if (value != 1) {
                tooltipLines.add(Component.translatable(
                    "gui.anvilcraft.category.chance",
                    JeiRecipeUtil.FORMATTER.format(value * 100)
                ).withStyle(ChatFormatting.GRAY));
            }
        } else {
            double val = NumberProviderUtil.expected(provider);
            if (val != -1) {
                JeiRecipeUtil.addAvgOutput(tooltipLines, val);
                if (provider instanceof net.minecraft.world.level.storage.loot.providers.number.floats.UniformGenerator) {
                    JeiRecipeUtil.addMinMax(tooltipLines, JeiRecipeUtil.getMin(provider), JeiRecipeUtil.getMax(provider));
                }
            }
        }

        return tooltipLines.build();
    }

    public static List<Component> getTooltips(ContextIntProvider provider) {
        ImmutableList.Builder<Component> tooltipLines = new ImmutableList.Builder<>();

        if (provider instanceof BinomialDistributionGenerator(Holder<ContextIntProvider> n, Holder<ContextFloatProvider> p)) {
            if (n.value() instanceof ConstantValue(int value) && value == 1) {
                String chance = JeiRecipeUtil.FORMATTER.format(NumberProviderUtil.expected(p.value()) * 100);
                tooltipLines.add(Component.translatable("gui.anvilcraft.category.chance", chance).withStyle(ChatFormatting.GRAY));
            } else {
                JeiRecipeUtil.addAvgOutput(tooltipLines, NumberProviderUtil.expected(provider));
            }
            JeiRecipeUtil.addMinMax(tooltipLines, 0, JeiRecipeUtil.getMax(n.value()));
        } else if (provider.getClass() != ConstantValue.class) {
            double val = NumberProviderUtil.expected(provider);
            if (val != -1) {
                JeiRecipeUtil.addAvgOutput(tooltipLines, val);
                if (provider instanceof UniformGenerator) {
                    JeiRecipeUtil.addMinMax(tooltipLines, JeiRecipeUtil.getMin(provider), JeiRecipeUtil.getMax(provider));
                }
            }
        } else {
            ConstantValue constant = (ConstantValue) provider;
            int value = constant.value();
            if (value != 1) {
                tooltipLines.add(Component.translatable(
                    "gui.anvilcraft.category.chance",
                    JeiRecipeUtil.FORMATTER.format(value * 100L)
                ).withStyle(ChatFormatting.GRAY));
            }
        }

        return tooltipLines.build();
    }

    /// 按数值提供器向 JEI 槽位附加数量与概率提示，单次命中默认按单个物品显示。
    ///
    /// @param slot JEI 槽位构建器
    /// @param count 最大数量
    /// @param provider 整数数值提供器
    public static void addTooltips(IRecipeSlotBuilder slot, int count, ContextIntProvider provider) {
        addTooltips(slot, count, provider, 1);
    }

    static void addTooltips(IRecipeSlotBuilder slot, int count, ContextIntProvider provider, int stackSize) {
        ImmutableList.Builder<Component> tooltipLines = new ImmutableList.Builder<>();

        if (provider instanceof BinomialDistributionGenerator(Holder<ContextIntProvider> n, Holder<ContextFloatProvider> p)) {
            if (n.value() instanceof ConstantValue(int value) && value == 1) {
                String chance = JeiRecipeUtil.FORMATTER.format(NumberProviderUtil.expected(p.value()) * 100);
                tooltipLines.add(Component.translatable("gui.anvilcraft.category.chance", chance)
                    .withStyle(ChatFormatting.GRAY));
                JeiRecipeUtil.addMinMax(tooltipLines, 0, stackSize);
            } else {
                JeiRecipeUtil.addAvgOutput(tooltipLines, count * NumberProviderUtil.expected(provider));
                JeiRecipeUtil.addMinMax(tooltipLines, 0, JeiRecipeUtil.getMax(n.value()));
            }
        } else if (provider.getClass() != ConstantValue.class) {
            double val = count * NumberProviderUtil.expected(provider);
            if (val != -1) {
                JeiRecipeUtil.addAvgOutput(tooltipLines, val);
                if (provider instanceof UniformGenerator) {
                    JeiRecipeUtil.addMinMax(tooltipLines, JeiRecipeUtil.getMin(provider), JeiRecipeUtil.getMax(provider));
                }
            }
        }

        slot.addRichTooltipCallback((slotView, tooltip) -> tooltip.addAll(tooltipLines.build()));
    }

    public static boolean isChance(List<ChanceItemStack> chanceItemStacks) {
        for (ChanceItemStack chanceItemStack : chanceItemStacks) {
            ContextIntProvider provider = chanceItemStack.count();
            if (provider instanceof BinomialDistributionGenerator) {
                return true;
            } else if (provider.getClass() != ConstantValue.class) {
                return true;
            }
        }
        return false;
    }

    /**
     * 单个产出是否为概率产出（非必定掉落）。
     *
     * <p>必定掉落指数量为 {@link ConstantValue}；二项分布或其他波动数量都视为概率产出。
     */
    public static boolean isChance(ChanceItemStack chanceItemStack) {
        ContextIntProvider provider = chanceItemStack.count();
        return provider instanceof BinomialDistributionGenerator || provider.getClass() != ConstantValue.class;
    }

    /**
     * 按产出逐个选择槽位样式：必定掉落用普通槽，概率掉落用虚影槽。
     *
     * <p>整组产出只要有一个带概率便全部画成虚影会误导玩家，故逐格判断。
     *
     * @param guaranteed 必定掉落使用的槽位贴图
     * @param chance     概率掉落使用的槽位贴图
     */
    public static IntFunction<IDrawable> outputSlotFor(
        List<ChanceItemStack> results,
        IDrawable guaranteed,
        IDrawable chance
    ) {
        return index -> isChance(results.get(index)) ? chance : guaranteed;
    }

    private static double getMin(ContextIntProvider provider) {
        return switch (provider) {
            case ConstantValue value -> value.value();
            case UniformGenerator uniform -> JeiRecipeUtil.getMin(uniform.min().value());
            default -> 0;
        };
    }

    private static double getMin(ContextFloatProvider provider) {
        return switch (provider) {
            case net.minecraft.world.level.storage.loot.providers.number.floats.ConstantValue value -> value.value();
            case net.minecraft.world.level.storage.loot.providers.number.floats.UniformGenerator uniform -> {
                yield JeiRecipeUtil.getMin(uniform.min().value());
            }
            default -> 0;
        };
    }

    private static double getMax(ContextIntProvider provider) {
        return switch (provider) {
            case ConstantValue value -> value.value();
            case UniformGenerator uniform -> JeiRecipeUtil.getMax(uniform.max().value());
            case BinomialDistributionGenerator binomial -> JeiRecipeUtil.getMax(binomial.n().value());
            default -> 0;
        };
    }

    private static double getMax(ContextFloatProvider provider) {
        return switch (provider) {
            case net.minecraft.world.level.storage.loot.providers.number.floats.ConstantValue value -> value.value();
            case net.minecraft.world.level.storage.loot.providers.number.floats.UniformGenerator uniform -> {
                yield JeiRecipeUtil.getMax(uniform.max().value());
            }
            default -> 0;
        };
    }

    private static void addAvgOutput(ImmutableList.Builder<Component> tooltipLines, double avgValue) {
        String avgOutput = JeiRecipeUtil.FORMATTER.format(avgValue);
        tooltipLines.add(Component.translatable("gui.anvilcraft.category.average_output", avgOutput)
            .withStyle(ChatFormatting.GRAY));
    }

    private static void addMinMax(ImmutableList.Builder<Component> tooltipLines, double min, double max) {
        String minOutput = JeiRecipeUtil.FORMATTER.format(min);
        String maxOutput = JeiRecipeUtil.FORMATTER.format(max);

        tooltipLines.add(Component.translatable("gui.anvilcraft.category.min_output", minOutput)
            .withStyle(ChatFormatting.GRAY));
        tooltipLines.add(Component.translatable("gui.anvilcraft.category.max_output", maxOutput)
            .withStyle(ChatFormatting.GRAY));
    }
}
