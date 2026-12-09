package dev.dubhe.anvilcraft.inventory.component;

import dev.anvilcraft.lib.v2.util.predicate.ItemIngredientPredicate;
import dev.dubhe.anvilcraft.item.utility.FilterItem;
import dev.dubhe.anvilcraft.util.RecipeUtil;
import lombok.Getter;
import lombok.Setter;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/// 可过滤槽位，允许设置自定义过滤器
///
/// <p>PS: 与{@link FilterItem 过滤器（物品）}无关</p>
@Getter
@Setter
public class FilteredSlot extends Slot {
    private ItemIngredientPredicate filter = RecipeUtil.EMPTY_ITEM_INGREDIENT;

    public FilteredSlot(Container container, int slot, int x, int y) {
        this(container, slot, x, y, Slot.Section.INPUT);
    }

    public FilteredSlot(Container container, int slot, int x, int y, Slot.Section section) {
        super(container, slot, x, y, section);
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return !this.isFilterEmpty() && this.filter.testIgnoreCount(stack);
    }

    @Override
    public int getMaxStackSize() {
        return this.isFilterEmpty() ? 1 : this.filter.count();
    }

    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    public boolean canCraft() {
        return this.isFilterEmpty() || this.filter.testCount(this.getItem().getCount());
    }

    public boolean isFilterEmpty() {
        return this.filter.equals(RecipeUtil.EMPTY_ITEM_INGREDIENT);
    }

    public void resetFilter() {
        this.filter = RecipeUtil.EMPTY_ITEM_INGREDIENT;
    }
}
