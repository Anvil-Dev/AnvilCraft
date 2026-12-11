package dev.dubhe.anvilcraft.integration.jei.category.anvil;

import dev.anvilcraft.lib.v2.util.predicate.ChanceItemStack;
import dev.anvilcraft.lib.v2.util.predicate.ItemIngredientPredicate;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.client.support.RenderSupport;
import dev.dubhe.anvilcraft.init.block.ModBlocks;
import dev.dubhe.anvilcraft.init.item.ModDataComponentPredicates;
import dev.dubhe.anvilcraft.init.item.ModItems;
import dev.dubhe.anvilcraft.init.recipe.ModRecipeTypes;
import dev.dubhe.anvilcraft.integration.jei.AnvilCraftJeiPlugin;
import dev.dubhe.anvilcraft.integration.jei.drawable.DrawableBlockStateIcon;
import dev.dubhe.anvilcraft.integration.jei.util.JeiCauldronUtil;
import dev.dubhe.anvilcraft.integration.jei.util.JeiItemUtil;
import dev.dubhe.anvilcraft.integration.jei.util.JeiRecipeUtil;
import dev.dubhe.anvilcraft.integration.jei.util.JeiRenderHelper;
import dev.dubhe.anvilcraft.integration.jei.util.JeiSlotUtil;
import dev.dubhe.anvilcraft.item.property.predicate.ItemSavedEntityPredicate;
import dev.dubhe.anvilcraft.recipe.anvil.wrap.ItemCompressRecipe;
import dev.dubhe.anvilcraft.recipe.transform.NumericTagValuePredicate;
import mezz.jei.api.gui.ITickTimer;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.types.IRecipeHolderType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.advancements.predicates.DataComponentMatchers;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.component.DataComponentExactPredicate;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.Tags;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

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
    public IRecipeHolderType<ItemCompressRecipe> getRecipeType() {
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
        GuiGraphicsExtractor guiGraphics,
        double mouseX,
        double mouseY
    ) {
        final ItemCompressRecipe recipe = recipeHolder.value();
        float anvilYOffset = JeiRenderHelper.getAnvilAnimationOffset(this.timer);
        RenderSupport.renderBlockAt(
            guiGraphics,
            JeiCauldronUtil.smallContainer(List.of(), this.containerTimer.getValue() != 0),
            81,
            40,
            12
        );
        RenderSupport.renderBlockAt(guiGraphics, Blocks.ANVIL.defaultBlockState(), 81, 22 + anvilYOffset, 12);

        this.arrowIn.draw(guiGraphics, 54, 30);
        this.arrowOut.draw(guiGraphics, 92, 29);

        JeiSlotUtil.drawDefaultInputSlots(guiGraphics, this.slotDefault, recipe.getInputItems().size());
        List<ChanceItemStack> results = recipe.getResultItems();
        JeiSlotUtil.drawDefaultOutputSlots(
            guiGraphics,
            JeiRecipeUtil.outputSlotFor(results, this.slotDefault, this.slotProbability),
            results.size()
        );
    }

    public static void registerRecipes(IRecipeRegistration registration) {
        List<RecipeHolder<ItemCompressRecipe>> recipes = new ArrayList<>(
            JeiRecipeUtil.getRecipeHoldersFromType(ModRecipeTypes.ITEM_COMPRESS.get())
        );
        recipes.add(new RecipeHolder<>(
            ResourceKey.create(Registries.RECIPE, AnvilCraft.of("item_compress/supercapacitor")),
            specialSupercapacitorRecipe()
        ));
        registration.addRecipes(
            AnvilCraftJeiPlugin.ITEM_COMPRESS, recipes);
    }

    private static ItemCompressRecipe specialSupercapacitorRecipe() {
        ItemSavedEntityPredicate creeper = ItemSavedEntityPredicate.of(EntityTypes.CREEPER)
            .predicate(p -> p.compare(NumericTagValuePredicate.ValueFunction.GREATER_OR_EQUAL).lhs("powered").rhs(1));
        return ItemCompressRecipe.builder()
            .requires(BuiltInRegistries.ITEM, Tags.BlockItems.STORAGE_BLOCKS_COPPER.item(), 2)
            .requires(ItemIngredientPredicate.of(ModBlocks.RESIN_BLOCK.asItem())
                .hasComponents(new DataComponentMatchers(
                    DataComponentExactPredicate.builder().build(),
                    Map.of(ModDataComponentPredicates.SAVED_ENTITY.get(), creeper)
                ))
                .build())
            // 数据配方中充能超电容是 in_world 配方（铁砧落下 50% 概率爆炸 / 50% 产出），
            // 该 JEI 分类无法直接收集，这里以概率结果表达
            .result(ModItems.SUPER_CAPACITOR, 0.5f)
            .buildRecipe();
    }

    public static void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        AnvilCraftJeiPlugin.addAnvilCauldronCatalysts(registration, AnvilCraftJeiPlugin.ITEM_COMPRESS);
    }
}
