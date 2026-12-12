package dev.dubhe.anvilcraft.integration.jei.category;

import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.init.block.ModBlocks;
import dev.dubhe.anvilcraft.integration.jei.AnvilCraftJeiPlugin;
import dev.dubhe.anvilcraft.integration.jei.recipe.BreakDropRecipe;
import dev.dubhe.anvilcraft.integration.jei.recipe.BreakDropRecipe.DropEntry;
import dev.dubhe.anvilcraft.integration.jei.util.JeiRenderHelper;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BreakDropCategory implements IRecipeCategory<BreakDropRecipe> {
    public static final int WIDTH = 150;
    public static final int HEIGHT = 174;

    private static final int ROW = 18;

    private static final int TOOL_X = 14;
    private static final int BLOCK_SLOT_X = 14;
    private static final int ARROW_X = 46;
    private static final int DROP_SLOT_X = 78;
    private static final int GAP = 4;

    private static final Component SILK_TOUCH_TOOLTIP =
        Component.translatable("gui.anvilcraft.category.break_drop.silk_touch").withStyle(ChatFormatting.GOLD);
    private static final Component FORTUNE_TOOLTIP =
        Component.translatable("gui.anvilcraft.category.break_drop.fortune").withStyle(ChatFormatting.GOLD);

    private final IDrawable slotDefault;
    private final IDrawable arrowDefault;
    private final IDrawable icon;
    private final Component title;
    private final Map<Block, List<ItemStack>> toolCache = new HashMap<>();

    public BreakDropCategory(IGuiHelper helper) {
        this.slotDefault = JeiRenderHelper.getSlotDefault(helper);
        this.arrowDefault = JeiRenderHelper.getArrowDefault(helper);
        this.icon = helper.createDrawableItemLike(Items.DIAMOND_PICKAXE);
        this.title = Component.translatable("gui.anvilcraft.category.break_drop");
    }

    @Override
    public IRecipeType<BreakDropRecipe> getRecipeType() {
        return AnvilCraftJeiPlugin.BREAK_DROP;
    }

    @Override
    public Component getTitle() {
        return this.title;
    }

    @Override
    public int getWidth() {
        return WIDTH;
    }

    @Override
    public int getHeight() {
        return HEIGHT;
    }

    @Override
    public @Nullable IDrawable getIcon() {
        return this.icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, BreakDropRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.RENDER_ONLY, TOOL_X + 1, toolTop(recipe.drops().size()) + 1)
            .addItemStacks(this.tools(recipe.block()));
        builder.addSlot(RecipeIngredientRole.INPUT, BLOCK_SLOT_X + 1, blockTop(recipe.drops().size()) + 1)
            .addItemStack(new ItemStack(recipe.block()))
            .addRichTooltipCallback((slotView, tooltip) -> {
                if (recipe.silkTouchDrop()) tooltip.add(SILK_TOUCH_TOOLTIP);
            });
        int dropTop = dropTop(recipe.drops().size());
        for (int i = 0; i < recipe.drops().size(); i++) {
            DropEntry drop = recipe.drops().get(i);
            var slot = builder.addSlot(RecipeIngredientRole.OUTPUT, DROP_SLOT_X + 1, dropTop + ROW * i + 1)
                .addItemStack(drop.stack());
            if (drop.fortuneAffected()) {
                slot.addRichTooltipCallback((slotView, tooltip) -> tooltip.add(FORTUNE_TOOLTIP));
            }
        }
    }

    @Override
    public void draw(
        BreakDropRecipe recipe,
        IRecipeSlotsView recipeSlotsView,
        GuiGraphicsExtractor graphics,
        double mouseX,
        double mouseY
    ) {
        int toolTop = toolTop(recipe.drops().size());
        int blockTop = blockTop(recipe.drops().size());
        this.slotDefault.draw(graphics, TOOL_X, toolTop);
        this.slotDefault.draw(graphics, BLOCK_SLOT_X, blockTop);
        this.arrowDefault.draw(graphics, ARROW_X, blockTop + ROW / 2 - 5);
        int dropTop = dropTop(recipe.drops().size());
        for (int i = 0; i < recipe.drops().size(); i++) {
            this.slotDefault.draw(graphics, DROP_SLOT_X, dropTop + ROW * i);
            graphics.text(
                Minecraft.getInstance().font,
                chanceText(recipe.drops().get(i).chance()),
                DROP_SLOT_X + ROW + 4,
                dropTop + ROW * i + 5,
                0xFF404040,
                false
            );
        }
    }

    private static int dropTop(int count) {
        return (HEIGHT - count * ROW) / 2;
    }

    private static int toolTop(int count) {
        return dropTop(count) + count * ROW / 2 - (ROW * 2 + GAP) / 2;
    }

    private static int blockTop(int count) {
        return toolTop(count) + ROW + GAP;
    }

    private static String chanceText(float chance) {
        if (chance >= 1.0F) return "100%";
        return String.format("%.0f%%", chance * 100.0F);
    }

    private List<ItemStack> tools(Block block) {
        return this.toolCache.computeIfAbsent(block, this::findTools);
    }

    private List<ItemStack> findTools(Block block) {
        BlockState state = block.defaultBlockState();
        boolean requiresTool = state.requiresCorrectToolForDrops();
        List<ItemStack> result = new ArrayList<>();
        for (Item item : BuiltInRegistries.ITEM) {
            ItemStack stack = new ItemStack(item);
            if (!stack.is(ItemTags.PICKAXES)) continue;
            if (requiresTool && !stack.isCorrectToolForDrops(state)) continue;
            result.add(stack);
        }
        return result;
    }

    public static void registerRecipes(IRecipeRegistration registration) {
        if (!AnvilCraft.CLIENT_CONFIG.ui.enableJeiBlockDrops) return;
        registration.addRecipes(AnvilCraftJeiPlugin.BREAK_DROP, BreakDropRecipe.allRecipes());
    }

    public static void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        if (!AnvilCraft.CLIENT_CONFIG.ui.enableJeiBlockDrops) return;
        registration.addRecipeCatalyst(
            new ItemStack(ModBlocks.ANCIENT_SEA_REEF),
            AnvilCraftJeiPlugin.BREAK_DROP
        );
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.MONOLITH), AnvilCraftJeiPlugin.BREAK_DROP);
    }
}
