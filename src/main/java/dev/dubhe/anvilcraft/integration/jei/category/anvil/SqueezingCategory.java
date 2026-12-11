package dev.dubhe.anvilcraft.integration.jei.category.anvil;

import dev.anvilcraft.lib.v2.util.predicate.BlockStatePredicate;
import dev.anvilcraft.lib.v2.util.predicate.ChanceBlockState;
import dev.anvilcraft.lib.v2.util.predicate.ChanceItemStack;
import dev.dubhe.anvilcraft.client.support.RenderSupport;
import dev.dubhe.anvilcraft.init.recipe.ModRecipeTypes;
import dev.dubhe.anvilcraft.integration.jei.AnvilCraftJeiPlugin;
import dev.dubhe.anvilcraft.integration.jei.util.JeiBlockIngredientUtil;
import dev.dubhe.anvilcraft.integration.jei.util.JeiCauldronUtil;
import dev.dubhe.anvilcraft.integration.jei.util.JeiFluidUtil;
import dev.dubhe.anvilcraft.integration.jei.util.JeiRecipeUtil;
import dev.dubhe.anvilcraft.integration.jei.util.JeiRenderHelper;
import dev.dubhe.anvilcraft.integration.jei.util.JeiSlotUtil;
import dev.dubhe.anvilcraft.recipe.anvil.wrap.SqueezingRecipe;
import dev.dubhe.anvilcraft.recipe.component.HasCauldronSimple;
import dev.dubhe.anvilcraft.util.TooltipUtil;
import mezz.jei.api.gui.ITickTimer;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * 挤压配方类别 - 使用 3D 方块渲染展示输入/输出方块，流体使用 JEI 流体格子展示。
 */
public class SqueezingCategory implements IRecipeCategory<RecipeHolder<SqueezingRecipe>> {
    private static final String INPUT_BLOCK = "input_block";
    private static final String OUTPUT_BLOCK = "output_block";
    private static final String OUTPUT_FLUID = "output_fluid";

    public static final int WIDTH = 162;
    public static final int HEIGHT = 64;
    public static final int OUTPUT_BLOCK_X = 100;
    public static final int OUTPUT_BLOCK_Y = 22;
    public static final int FLUID_X = 125;
    public static final int FLUID_Y = 26;

    private final IDrawable slotDefault;
    private final IDrawable slotProbability;
    private final IDrawable arrowDefault;
    private final IDrawable icon;
    private final ITickTimer timer;
    private final ITickTimer containerTimer;
    private final Component title;

    public SqueezingCategory(IGuiHelper helper) {
        this.arrowDefault = JeiRenderHelper.getArrowDefault(helper);
        this.slotDefault = JeiRenderHelper.getSlotDefault(helper);
        this.slotProbability = JeiRenderHelper.getSlotProbability(helper);
        this.icon = helper.createDrawableItemStack(new ItemStack(Items.ANVIL));
        this.title = Component.translatable("gui.anvilcraft.category.squeezing");
        this.timer = helper.createTickTimer(30, 60, true);
        // 炼药锅与鱼缸都能承接这些流体，每秒轮换一次提示两种容器都可用
        this.containerTimer = helper.createTickTimer(40, 1, false);
    }

    @Override
    public RecipeType<RecipeHolder<SqueezingRecipe>> getRecipeType() {
        return AnvilCraftJeiPlugin.SQUEEZING;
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
    public void setRecipe(
        IRecipeLayoutBuilder builder, RecipeHolder<SqueezingRecipe> recipeHolder, IFocusGroup focuses) {
        SqueezingRecipe recipe = recipeHolder.value();

        if (!recipe.getInputBlocks().isEmpty()) {
            List<ItemStack> inputs = recipe.getInputBlocks().stream()
                .flatMap(input -> input.getBlocks().stream())
                .map(block -> new ItemStack(block.value()))
                .toList();
            JeiBlockIngredientUtil.addSlot(builder, RecipeIngredientRole.INPUT, INPUT_BLOCK, 40, 22, 18, 18, inputs);
        }

        if (hasBlockResult(recipe)) {
            List<ItemStack> outputs = recipe.getResultBlocks().stream()
                .map(result -> new ItemStack(result.state().getBlock()))
                .toList();
            JeiBlockIngredientUtil.addSlot(
                builder,
                RecipeIngredientRole.OUTPUT,
                OUTPUT_BLOCK,
                OUTPUT_BLOCK_X,
                OUTPUT_BLOCK_Y,
                20,
                18,
                outputs
            );
        }
        for (ChanceItemStack output : recipe.getResultItems()) {
            builder.addInvisibleIngredients(RecipeIngredientRole.OUTPUT)
                .addItemStack(output.stack().copyWithCount(output.getMaxCount()));
        }
        JeiFluidUtil.addOutputSlots(
            builder,
            OUTPUT_FLUID,
            fluidX(recipe),
            fluidY(recipe),
            16,
            16,
            recipe.getHasCauldron()
        );
    }

    @Override
    public void createRecipeExtras(
        IRecipeExtrasBuilder builder, RecipeHolder<SqueezingRecipe> recipeHolder, IFocusGroup focuses) {
        JeiBlockIngredientUtil.suppressHoverOverlays(builder);
    }

    @Override
    public void getTooltip(
        ITooltipBuilder tooltip,
        RecipeHolder<SqueezingRecipe> recipeHolder,
        IRecipeSlotsView recipeSlotsView,
        double mouseX,
        double mouseY
    ) {
        SqueezingRecipe recipe = recipeHolder.value();
        if (mouseX >= 40 && mouseX <= 58) {
            if (mouseY >= 20 && mouseY <= 38) {
                tooltip.addAll(TooltipUtil.tooltip(recipe.getInputBlocks().getFirst().constructStatesForRender().getFirst().getBlock()));
            }
        }
        if (mouseX >= 100 && mouseX <= 120) {
            if (mouseY >= 20 && mouseY <= 38) {
                if (!hasBlockResult(recipe)) return;
                List<ChanceBlockState> result = recipe.getResultBlocks();
                tooltip.addAll(
                    TooltipUtil.tooltip(result.get((int) ((System.currentTimeMillis() / 1000) % result.size())).state().getBlock())
                );
            }
        }
    }

    @Override
    public void draw(
        RecipeHolder<SqueezingRecipe> recipeHolder,
        IRecipeSlotsView recipeSlotsView,
        GuiGraphics guiGraphics,
        double mouseX,
        double mouseY
    ) {
        SqueezingRecipe recipe = recipeHolder.value();
        float anvilYOffset = JeiRenderHelper.getAnvilAnimationOffset(this.timer);
        RenderSupport.renderBlock(
            guiGraphics,
            getRenderedAnvilState(recipe),
            50,
            12 + anvilYOffset,
            20,
            12,
            RenderSupport.SINGLE_BLOCK
        );

        List<BlockState> input = new ArrayList<>();
        for (BlockStatePredicate predicate : recipe.getInputBlocks()) {
            input.addAll(predicate.constructStatesForRender());
        }
        if (input.isEmpty()) return;
        BlockState renderedState = JeiBlockIngredientUtil.getDisplayedState(recipeSlotsView, INPUT_BLOCK, input)
            .orElse(input.getFirst());
        RenderSupport.renderBlock(guiGraphics, renderedState, 50, 30, 10, 12, RenderSupport.SINGLE_BLOCK);
        RenderSupport.renderBlock(
            guiGraphics,
            JeiCauldronUtil.smallContainer(
                JeiCauldronUtil.containerFluids(recipe.getHasCauldron()),
                this.containerTimer.getValue() != 0
            ),
            50,
            40,
            0,
            12,
            RenderSupport.SINGLE_BLOCK
        );

        this.arrowDefault.draw(guiGraphics, 73, 28);

        HasCauldronSimple cauldronFluid = recipe.getHasCauldron();
        if (!cauldronFluid.transforms().isEmpty()) {
            IDrawable fluidSlot = cauldronFluid.chance() < 1.0f ? this.slotProbability : this.slotDefault;
            JeiSlotUtil.drawSlots(
                guiGraphics,
                fluidSlot,
                cauldronFluid.transforms().size(),
                fluidX(recipe) - 1,
                fluidY(recipe) - 1
            );
        }

        if (!hasBlockResult(recipe)) return;
        List<ChanceBlockState> result = recipe.getResultBlocks();
        List<BlockState> resultStates = result.stream().map(ChanceBlockState::state).toList();
        renderedState = JeiBlockIngredientUtil.getDisplayedState(recipeSlotsView, OUTPUT_BLOCK, resultStates)
            .orElse(resultStates.getFirst());
        RenderSupport.renderBlock(guiGraphics, renderedState, 110, 30, 10, 12, RenderSupport.SINGLE_BLOCK);
    }

    private static boolean hasBlockResult(SqueezingRecipe recipe) {
        return recipe.getResultBlocks().stream().anyMatch(result -> !result.state().isAir());
    }

    private static int fluidX(SqueezingRecipe recipe) {
        return hasBlockResult(recipe) ? FLUID_X : OUTPUT_BLOCK_X + 2;
    }

    private static int fluidY(SqueezingRecipe recipe) {
        return FLUID_Y;
    }

    private static BlockState getRenderedAnvilState(SqueezingRecipe recipe) {
        if (recipe.getHasAnvil().inverted()) {
            return Blocks.ANVIL.defaultBlockState();
        }
        List<BlockState> states = recipe.getHasAnvil().anvil().constructStatesForRender();
        if (states.isEmpty()) {
            return Blocks.ANVIL.defaultBlockState();
        }
        int index = (int) ((System.currentTimeMillis() / 1000) % states.size());
        return states.get(index);
    }

    public static void registerRecipes(IRecipeRegistration registration) {
        registration.addRecipes(
            AnvilCraftJeiPlugin.SQUEEZING,
            JeiRecipeUtil.getRecipeHoldersFromType(ModRecipeTypes.SQUEEZING_TYPE.get())
        );
    }

    public static void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        AnvilCraftJeiPlugin.addAnvilCauldronCatalysts(registration, AnvilCraftJeiPlugin.SQUEEZING);
    }
}
