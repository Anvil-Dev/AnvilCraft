package dev.dubhe.anvilcraft.integration.jei.util;

import dev.anvilcraft.lib.v2.util.predicate.ChanceItemStack;
import dev.anvilcraft.lib.v2.util.predicate.ItemIngredientPredicate;
import dev.dubhe.anvilcraft.init.block.ModBlocks;
import dev.dubhe.anvilcraft.init.item.ModComponents;
import dev.dubhe.anvilcraft.init.item.ModDataComponentPredicates;
import dev.dubhe.anvilcraft.item.property.component.SavedEntity;
import dev.dubhe.anvilcraft.item.property.predicate.ItemSavedEntityPredicate;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.level.storage.loot.providers.number.ints.ConstantValue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

public class JeiItemUtil {
    /**
     * 默认的居中位置
     */
    public static void addDefaultInputSlots(IRecipeLayoutBuilder builder, List<ItemIngredientPredicate> mergedIngredients) {
        JeiItemUtil.addInputSlots(builder, mergedIngredients, JeiSlotUtil.INPUT_X, JeiSlotUtil.DEFAULT_Y);
    }

    /**
     * 存在流体时物品位置向上偏移
     */
    public static void addItemInputSlots(IRecipeLayoutBuilder builder, List<ItemIngredientPredicate> mergedIngredients) {
        JeiItemUtil.addInputSlots(builder, mergedIngredients, JeiSlotUtil.INPUT_X, JeiSlotUtil.ITEM_Y);
    }

    public static void addInputSlots(
        IRecipeLayoutBuilder builder,
        List<ItemIngredientPredicate> mergedIngredients,
        int centerX,
        int centerY
    ) {
        JeiItemUtil.addSlots(
            mergedIngredients.size(), centerX, centerY,
            (x, y, i) -> JeiItemUtil.addSlotWithCount(builder, x, y, mergedIngredients.get(i))
        );
    }

    public static void addInputSlots(
        IRecipeLayoutBuilder builder,
        List<ItemIngredientPredicate> ingredients,
        List<ItemIngredientPredicate> catalysts,
        int centerX,
        int centerY
    ) {
        List<ItemIngredientPredicate> all = Stream.concat(ingredients.stream(), catalysts.stream()).toList();
        JeiItemUtil.addSlots(all.size(), centerX, centerY, (x, y, index) -> {
            boolean catalyst = index >= ingredients.size();
            RecipeIngredientRole role = catalyst ? RecipeIngredientRole.CRAFTING_STATION : RecipeIngredientRole.INPUT;
            IRecipeSlotBuilder slot = builder.addSlot(role, x, y);
            slot.addItemStacks(JeiItemUtil.displayStacks(all.get(index)));
            if (catalyst) {
                slot.addRichTooltipCallback((view, tooltip) -> tooltip.add(Component.translatable("gui.anvilcraft.category.catalyst")));
            }
        });
    }

    /**
     * 默认的居中位置
     */
    public static void addDefaultOutputSlots(IRecipeLayoutBuilder builder, List<ChanceItemStack> results) {
        JeiItemUtil.addOutputSlots(builder, results, JeiSlotUtil.OUTPUT_X, JeiSlotUtil.DEFAULT_Y);
    }

    /**
     * 存在流体时物品位置向上偏移
     */
    public static void addItemOutputSlots(IRecipeLayoutBuilder builder, List<ChanceItemStack> results) {
        JeiItemUtil.addOutputSlots(builder, results, JeiSlotUtil.OUTPUT_X, JeiSlotUtil.ITEM_Y);
    }

    public static void addOutputSlots(IRecipeLayoutBuilder builder, List<ChanceItemStack> results, int centerX, int centerY) {
        JeiItemUtil.addSlots(
            results.size(), centerX, centerY,
            (x, y, i) -> JeiItemUtil.addOutputSlot(builder, x, y, results.get(i))
        );
    }

    @FunctionalInterface
    private interface SlotPlacer {
        void place(int x, int y, int index);
    }

    private static void addSlots(int size, int centerX, int centerY, SlotPlacer placer) {
        if (size == 0) return;
        int cols = (int) Math.ceil(Math.sqrt(size));
        int rows = Math.ceilDiv(size, cols);
        int startX = centerX - (cols - 1) * JeiSlotUtil.OFFSET / 2;
        int startY = centerY - (rows - 1) * JeiSlotUtil.OFFSET / 2;
        for (int i = 0; i < size; i++) {
            placer.place(startX + (i % cols) * JeiSlotUtil.OFFSET, startY + (i / cols) * JeiSlotUtil.OFFSET, i);
        }
    }

    /**
     * 原料缓存只包含精确组件。封存生物的条件需要转换成独立的展示物品，供图标和提示共同使用。
     */
    public static List<ItemStack> displayStacks(ItemIngredientPredicate input) {
        List<ItemStack> items = Arrays.stream(input.getItems()).map(ItemStackTemplate::create).toList();
        var predicate = input.components().partial().get(ModDataComponentPredicates.SAVED_ENTITY.get());
        if (!(predicate instanceof ItemSavedEntityPredicate saved)
            || input.components().exact().asPatch().isPatched(ModComponents.SAVED_ENTITY)) {
            return items;
        }
        List<EntityType<?>> types = saved.entities().isEmpty()
            ? List.of(saved.isMonster() ? EntityTypes.ZOMBIE : EntityTypes.COW)
            : saved.entities();
        List<ItemStack> samples = new ArrayList<>();
        for (ItemStack item : items) {
            for (EntityType<?> type : types) {
                boolean monster = !type.getCategory().isFriendly();
                if (saved.isMonster() && !monster) {
                    continue;
                }
                CompoundTag tag = new CompoundTag();
                if (type == EntityTypes.CREEPER) {
                    tag.putBoolean("powered", false);
                    if (saved.predicates().stream().anyMatch(p -> p.tagKeyPath().equals("powered") && !p.test(tag))) {
                        tag.putBoolean("powered", true);
                    }
                }
                ItemStack sample = item.copy();
                sample.set(ModComponents.SAVED_ENTITY, new SavedEntity(type, tag, monster));
                samples.add(sample);
            }
        }
        return samples;
    }

    public static void addSlotWithCount(IRecipeLayoutBuilder builder, int x, int y, ItemIngredientPredicate entry) {
        List<ItemStack> stacks = JeiItemUtil.displayStacks(entry);
        IRecipeSlotBuilder slot = builder.addSlot(RecipeIngredientRole.INPUT, x, y).addItemStacks(stacks);
        if (stacks.stream().anyMatch(stack -> stack.is(ModBlocks.RESIN_BLOCK.asItem()) && stack.has(ModComponents.SAVED_ENTITY))) {
            slot.addRichTooltipCallback((view, tooltip) -> view.getDisplayedItemStack().ifPresent(stack -> {
                SavedEntity entity = stack.get(ModComponents.SAVED_ENTITY);
                if (stack.is(ModBlocks.RESIN_BLOCK.asItem()) && entity != null
                    && entity.type() == EntityTypes.CREEPER) {
                    tooltip.add(Component.translatable(entity.tag().getBooleanOr("powered", false)
                        ? "gui.anvilcraft.category.item_compress.supercapacitor.resin"
                        : "gui.anvilcraft.category.item_compress.supercapacitor_empty.resin"));
                }
            }));
        }
    }

    /// 向 JEI 配方布局添加输出槽位并附加数量与概率提示。
    ///
    /// @param builder 配方布局构建器
    /// @param x 槽位横坐标
    /// @param y 槽位纵坐标
    /// @param stack 概率输出物品
    public static void addOutputSlot(IRecipeLayoutBuilder builder, int x, int y, ChanceItemStack stack) {
        ItemStackTemplate template = stack.stack();
        if (stack.count() instanceof ConstantValue) {
            template = template.withCount(stack.getMaxCount());
        }
        IRecipeSlotBuilder slot = builder.addSlot(RecipeIngredientRole.OUTPUT, x, y).add(template);
        JeiRecipeUtil.addTooltips(slot, stack.getMaxCount(), stack.count(), template.count());
    }
}
