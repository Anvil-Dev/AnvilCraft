package dev.dubhe.anvilcraft.integration.jei.category.anvil;

import dev.anvilcraft.lib.v2.util.predicate.ChanceItemStack;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.client.support.RenderSupport;
import dev.dubhe.anvilcraft.init.block.ModBlocks;
import dev.dubhe.anvilcraft.init.recipe.ModRecipeTypes;
import dev.dubhe.anvilcraft.integration.jei.AnvilCraftJeiPlugin;
import dev.dubhe.anvilcraft.integration.jei.drawable.DrawableBlockStateIcon;
import dev.dubhe.anvilcraft.integration.jei.util.JeiCauldronUtil;
import dev.dubhe.anvilcraft.integration.jei.util.JeiItemUtil;
import dev.dubhe.anvilcraft.integration.jei.util.JeiRecipeUtil;
import dev.dubhe.anvilcraft.integration.jei.util.JeiRenderHelper;
import dev.dubhe.anvilcraft.integration.jei.util.JeiSlotUtil;
import dev.dubhe.anvilcraft.recipe.anvil.wrap.ItemCompressRecipe;
import mezz.jei.api.gui.ITickTimer;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Blocks;

import java.util.List;

public class ItemCompressCategory extends AbstractProgressCategory<ItemCompressRecipe> {
    private final ITickTimer containerTimer;

    public ItemCompressCategory(IGuiHelper helper) {
        super(
            helper,
            DrawableBlockStateIcon.alternatingDown(
                Blocks.ANVIL.defaultBlockState(),
                Blocks.CAULDRON.defaultBlockState(),
                ModBlocks.FISH_TANK.getDefaultState()
            ),
            Component.translatable("gui.anvilcraft.category.item_compress")
        );
        // 炼药锅能做的事鱼缸都能做，每秒轮换一次提示两种容器都可用
        this.containerTimer = helper.createTickTimer(40, 1, false);
    }

    @Override
    public RecipeType<RecipeHolder<ItemCompressRecipe>> getRecipeType() {
        return AnvilCraftJeiPlugin.ITEM_COMPRESS;
    }

    @Override
    public void setRecipe(
        IRecipeLayoutBuilder builder,
        RecipeHolder<ItemCompressRecipe> recipeHolder,
        IFocusGroup focuses
    ) {
        ItemCompressRecipe recipe = recipeHolder.value();
        JeiItemUtil.addDefaultInputSlots(builder, recipe.getInputItems());
        JeiItemUtil.addDefaultOutputSlots(builder, recipe.getResultItems());
    }

    @Override
    public void draw(
        RecipeHolder<ItemCompressRecipe> recipeHolder,
        IRecipeSlotsView recipeSlotsView,
        GuiGraphics guiGraphics,
        double mouseX,
        double mouseY
    ) {
        final ItemCompressRecipe recipe = recipeHolder.value();
        float anvilYOffset = JeiRenderHelper.getAnvilAnimationOffset(timer);
        RenderSupport.renderBlock(
            guiGraphics,
            Blocks.ANVIL.defaultBlockState(),
            81,
            22 + anvilYOffset,
            20,
            12,
            RenderSupport.SINGLE_BLOCK
        );
        RenderSupport.renderBlock(
            guiGraphics,
            JeiCauldronUtil.smallContainer(List.of(), this.containerTimer.getValue() != 0),
            81,
            40,
            10,
            12,
            RenderSupport.SINGLE_BLOCK
        );

        arrowIn.draw(guiGraphics, 54, 30);
        arrowOut.draw(guiGraphics, 92, 29);

        JeiSlotUtil.drawDefaultInputSlots(guiGraphics, slotDefault, recipe.getInputItems().size());
        List<ChanceItemStack> results = recipe.getResultItems();
        JeiSlotUtil.drawDefaultOutputSlots(
            guiGraphics,
            JeiRecipeUtil.outputSlotFor(results, slotDefault, slotProbability),
            results.size()
        );
    }

    /**
     * 注册物品压缩类别的配方及由世界内配方转换的超电容展示配方。
     *
     * @param registration JEI 配方注册器
     */
    public static void registerRecipes(IRecipeRegistration registration) {
        var recipes = JeiRecipeUtil.getRecipeHoldersFromType(ModRecipeTypes.ITEM_COMPRESS_TYPE.get());
        var connection = Minecraft.getInstance().getConnection();
        if (connection != null) {
            connection.getRecipeManager().byKey(AnvilCraft.of("item_compress/supercapacitor"))
                .flatMap(ItemCompressDisplay::fromWorldRecipe)
                .ifPresent(recipes::add);
        }
        registration.addRecipes(AnvilCraftJeiPlugin.ITEM_COMPRESS, recipes);
    }

    public static void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        AnvilCraftJeiPlugin.addAnvilCauldronCatalysts(registration, AnvilCraftJeiPlugin.ITEM_COMPRESS);
    }
}
