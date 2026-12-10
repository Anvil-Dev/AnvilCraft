package dev.dubhe.anvilcraft.integration.jei.category;

import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.block.entity.NeutronIrradiatorBlockEntity;
import dev.dubhe.anvilcraft.client.support.RenderSupport;
import dev.dubhe.anvilcraft.init.block.ModBlocks;
import dev.dubhe.anvilcraft.integration.jei.AnvilCraftJeiPlugin;
import dev.dubhe.anvilcraft.integration.jei.drawable.DrawableBlockStateIcon;
import dev.dubhe.anvilcraft.integration.jei.recipe.AnvilonIrradiationRecipe;
import dev.dubhe.anvilcraft.integration.jei.util.JeiRenderHelper;
import dev.dubhe.anvilcraft.util.LevelLike;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public class AnvilonIrradiationCategory implements IRecipeCategory<AnvilonIrradiationRecipe> {
    public static final int WIDTH = 132;
    public static final int HEIGHT = 80;

    private static final BlockPos CENTER_POS = new BlockPos(1, 0, 1);
    private static final List<BlockPos> RING_POSITIONS = List.of(
        new BlockPos(0, 0, 0),
        new BlockPos(1, 0, 0),
        new BlockPos(2, 0, 0),
        new BlockPos(0, 0, 2),
        new BlockPos(1, 0, 2),
        new BlockPos(2, 0, 2),
        new BlockPos(0, 0, 1),
        new BlockPos(2, 0, 1)
    );
    private static final int PREVIEW_X = 40;
    private static final int PREVIEW_Y = 42;
    private static final float BLOCK_PIXELS = 15.0F;
    private static final float ROTATION_SPEED = 0.5F;
    private static final long SHUFFLE_INTERVAL_MS = 2000L;
    private static final int ARROW_X = 76;
    private static final int ARROW_Y = 32;
    private static final int OUTPUT_X = 110;
    private static final int OUTPUT_Y = 32;
    private static final int HIDDEN_SLOT_X = -10000;
    private static final int HIDDEN_SLOT_Y = -10000;

    private static final Component TOOLTIP_NOT_CONSUMED =
        Component.translatable("jei.anvilcraft.tooltip.not_consumed").withStyle(ChatFormatting.GOLD);

    private final IDrawable arrowDefault;
    private final IDrawable icon;
    private final Component title;
    private final Map<PreviewKey, LevelLike> previewCache = new HashMap<>();
    private long previewCycle = -1L;

    public AnvilonIrradiationCategory(IGuiHelper helper) {
        this.arrowDefault = JeiRenderHelper.getArrowDefault(helper);
        this.icon = new DrawableBlockStateIcon(
            ModBlocks.NEUTRON_IRRADIATOR.get().defaultBlockState(),
            ModBlocks.CONFINED_ENERGY_ANVILON.getDefaultState()
        );
        this.title = Component.translatable("gui.anvilcraft.category.anvilon_irradiation");
    }

    @Override
    public RecipeType<AnvilonIrradiationRecipe> getRecipeType() {
        return AnvilCraftJeiPlugin.ANVILON_IRRADIATION;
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
    public void setRecipe(IRecipeLayoutBuilder builder, AnvilonIrradiationRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, HIDDEN_SLOT_X, HIDDEN_SLOT_Y)
            .addItemStack(new ItemStack(recipe.anvilon()));
        builder.addSlot(RecipeIngredientRole.OUTPUT, HIDDEN_SLOT_X, HIDDEN_SLOT_Y)
            .addItemStack(new ItemStack(ModBlocks.NEUTRON_IRRADIATOR));
    }

    @Override
    public void draw(
        AnvilonIrradiationRecipe recipe,
        IRecipeSlotsView recipeSlotsView,
        GuiGraphics guiGraphics,
        double mouseX,
        double mouseY
    ) {
        long cycle = System.currentTimeMillis() / SHUFFLE_INTERVAL_MS;
        if (cycle != this.previewCycle) {
            this.previewCycle = cycle;
            this.previewCache.clear();
        }
        PreviewKey key = new PreviewKey(recipe.anvilon(), requiredAnvilons(), cycle);
        LevelLike preview = this.previewCache.computeIfAbsent(key, ignored -> this.createPreview(key));
        if (preview != null) {
            RenderSupport.renderLevelLike(
                preview,
                guiGraphics,
                PREVIEW_X,
                PREVIEW_Y,
                BLOCK_PIXELS * preview.horizontalSize() * Mth.SQRT_OF_TWO,
                ROTATION_SPEED
            );
        }
        this.arrowDefault.draw(guiGraphics, ARROW_X, ARROW_Y);
        RenderSupport.renderBlock(
            guiGraphics,
            recipe.typedIrradiator(),
            OUTPUT_X,
            OUTPUT_Y,
            10,
            18,
            RenderSupport.SINGLE_BLOCK
        );
    }

    @Override
    public void getTooltip(
        ITooltipBuilder tooltip,
        AnvilonIrradiationRecipe recipe,
        IRecipeSlotsView recipeSlotsView,
        double mouseX,
        double mouseY
    ) {
        if (mouseX >= OUTPUT_X - 14 && mouseX <= OUTPUT_X + 14
            && mouseY >= OUTPUT_Y - 20 && mouseY <= OUTPUT_Y + 18) {
            tooltip.add(recipe.typeName());
            return;
        }
        if (mouseX >= 4 && mouseX <= ARROW_X - 4 && mouseY >= 4 && mouseY <= HEIGHT - 4) {
            tooltip.add(
                Component.translatable("gui.anvilcraft.category.anvilon_irradiation.required", requiredAnvilons())
                    .withStyle(ChatFormatting.GOLD)
            );
            tooltip.add(TOOLTIP_NOT_CONSUMED);
        }
    }

    private static int requiredAnvilons() {
        return Mth.clamp(
            AnvilCraft.CONFIG.machines.neutronIrradiatorTypeThreshold,
            1,
            RING_POSITIONS.size()
        );
    }

    private @Nullable LevelLike createPreview(PreviewKey key) {
        if (Minecraft.getInstance().level == null) return null;
        LevelLike preview = new LevelLike(Minecraft.getInstance().level);
        List<BlockPos> positions = new ArrayList<>(RING_POSITIONS);
        Collections.shuffle(positions, new Random(key.cycle() * 31L + key.anvilon().hashCode()));
        for (int i = 0; i < key.count(); i++) {
            preview.setBlockState(positions.get(i), key.anvilon().defaultBlockState());
        }
        preview.setBlockState(CENTER_POS, ModBlocks.NEUTRON_IRRADIATOR.get().defaultBlockState());
        return preview;
    }

    public static void registerRecipes(IRecipeRegistration registration) {
        List<AnvilonIrradiationRecipe> recipes = NeutronIrradiatorBlockEntity.IRRADIATOR_TYPE_MAP.entrySet()
            .stream()
            .map(entry -> new AnvilonIrradiationRecipe(entry.getKey(), entry.getValue()))
            .toList();
        registration.addRecipes(AnvilCraftJeiPlugin.ANVILON_IRRADIATION, recipes);
    }

    public static void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(
            new ItemStack(ModBlocks.NEUTRON_IRRADIATOR),
            AnvilCraftJeiPlugin.ANVILON_IRRADIATION
        );
        for (Block anvilon : NeutronIrradiatorBlockEntity.IRRADIATOR_TYPE_MAP.keySet()) {
            registration.addRecipeCatalyst(new ItemStack(anvilon), AnvilCraftJeiPlugin.ANVILON_IRRADIATION);
        }
    }

    private record PreviewKey(Block anvilon, int count, long cycle) {
    }
}
