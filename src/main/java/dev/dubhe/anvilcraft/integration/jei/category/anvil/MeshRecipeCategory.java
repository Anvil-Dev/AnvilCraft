package dev.dubhe.anvilcraft.integration.jei.category.anvil;

import dev.dubhe.anvilcraft.client.support.RenderSupport;
import dev.dubhe.anvilcraft.init.block.ModBlocks;
import dev.dubhe.anvilcraft.integration.jei.AnvilCraftJeiPlugin;
import dev.dubhe.anvilcraft.integration.jei.drawable.DrawableBlockStateIcon;
import dev.dubhe.anvilcraft.integration.jei.recipe.MeshRecipeGroup;
import dev.dubhe.anvilcraft.integration.jei.util.JeiRecipeUtil;
import dev.dubhe.anvilcraft.integration.jei.util.JeiRenderHelper;
import mezz.jei.api.gui.ITickTimer;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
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
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Blocks;
import org.jetbrains.annotations.Nullable;

public class MeshRecipeCategory implements IRecipeCategory<MeshRecipeGroup> {
    public static final int WIDTH = 162;
    public static final int ROW_START = 44;

    private final IDrawable slotDefault;
    private final IDrawable slotProbability;
    private final IDrawable icon;
    private final Component title;
    private final ITickTimer timer;

    private final IDrawable arrowIn;

    public MeshRecipeCategory(IGuiHelper helper) {
        this.slotDefault = JeiRenderHelper.getSlotDefault(helper);
        this.slotProbability = JeiRenderHelper.getSlotProbability(helper);
        this.icon = DrawableBlockStateIcon.alternatingDown(
            Blocks.ANVIL.defaultBlockState(),
            Blocks.SCAFFOLDING.defaultBlockState(),
            ModBlocks.SIFTING_TABLE.getDefaultState()
        );
        this.title = Component.translatable("gui.anvilcraft.category.mesh");
        this.timer = helper.createTickTimer(30, 60, true);

        this.arrowIn = JeiRenderHelper.getArrowInput(helper);
    }

    @Override
    public RecipeType<MeshRecipeGroup> getRecipeType() {
        return AnvilCraftJeiPlugin.MESH;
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
        return ROW_START + MeshRecipeGroup.maxRows * 18;
    }

    @Override
    public @Nullable IDrawable getIcon() {
        return this.icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, MeshRecipeGroup recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 37, 14).addIngredients(Ingredient.of(recipe.ingredient().getItems()));

        int columns = MeshRecipeCategory.columnsOf(recipe.results().size());
        int offsetX = this.gridOffsetX(columns);
        for (int i = 0; i < recipe.results().size(); i++) {
            MeshRecipeGroup.Result result = recipe.results().get(i);
            IRecipeSlotBuilder slot = builder.addSlot(
                RecipeIngredientRole.OUTPUT,
                1 + offsetX + (i % columns) * 18,
                1 + ROW_START + 18 * (i / columns)
            ).addItemStack(result.item());
            JeiRecipeUtil.addTooltips(slot, result.item().getCount(), result.provider());
        }
    }

    public static int columnsOf(int count) {
        return Math.min(MeshRecipeGroup.COLUMNS, Math.max(1, count));
    }

    private int gridOffsetX(int columns) {
        return (WIDTH - columns * 18) / 2;
    }

    @Override
    public void draw(
        MeshRecipeGroup recipe,
        IRecipeSlotsView recipeSlotsView,
        GuiGraphics guiGraphics,
        double mouseX,
        double mouseY) {
        float anvilYOffset = JeiRenderHelper.getAnvilAnimationOffset(this.timer);
        RenderSupport.renderBlock(
            guiGraphics,
            Blocks.ANVIL.defaultBlockState(),
            81,
            12 + anvilYOffset,
            20,
            12,
            RenderSupport.SINGLE_BLOCK);
        RenderSupport.renderBlock(
            guiGraphics,
            JeiRenderHelper.alternatingState(
                Blocks.SCAFFOLDING.defaultBlockState(),
                ModBlocks.SIFTING_TABLE.getDefaultState()
            ),
            81,
            30,
            10,
            12,
            RenderSupport.SINGLE_BLOCK);

        this.arrowIn.draw(guiGraphics, 55, 17);
        this.slotDefault.draw(guiGraphics, 36, 13);

        int columns = MeshRecipeCategory.columnsOf(recipe.results().size());
        int offsetX = this.gridOffsetX(columns);
        for (int i = 0; i < recipe.results().size(); i++) {
            this.slotProbability.draw(guiGraphics, offsetX + (i % columns) * 18, ROW_START + (i / columns) * 18);
        }
    }

    public static void registerRecipes(IRecipeRegistration registration) {
        registration.addRecipes(AnvilCraftJeiPlugin.MESH, MeshRecipeGroup.getAllRecipesGrouped());
    }

    public static void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        AnvilCraftJeiPlugin.addAnvilProcessingCatalysts(registration, AnvilCraftJeiPlugin.MESH);
        registration.addRecipeCatalyst(new ItemStack(Items.SCAFFOLDING), AnvilCraftJeiPlugin.MESH);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.SIFTING_TABLE), AnvilCraftJeiPlugin.MESH);
    }
}
