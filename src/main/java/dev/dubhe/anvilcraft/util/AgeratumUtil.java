package dev.dubhe.anvilcraft.util;

import dev.anvilcraft.lib.v2.util.predicate.BlockStatePredicate;
import dev.anvilcraft.lib.v2.util.predicate.ChanceBlockState;
import dev.anvilcraft.lib.v2.util.predicate.ChanceItemStack;
import dev.anvilcraft.lib.v2.util.predicate.ItemIngredientPredicate;
import dev.anvilcraft.lib.v2.util.predicate.WeightedChanceBlockStates;
import dev.anvilcraft.resource.ageratum.Ageratum;
import dev.anvilcraft.resource.ageratum.client.feat.markdown.MDRenderContext;
import dev.anvilcraft.resource.ageratum.util.RecipeUtil;
import dev.dubhe.anvilcraft.block.multipart.IMultiPartBlockModelHolder;
import dev.dubhe.anvilcraft.client.support.RenderSupport;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.providers.number.ints.BinomialDistributionGenerator;
import net.minecraft.world.level.storage.loot.providers.number.ints.ConstantValue;
import org.joml.Matrix3x2fStack;

import java.util.List;
import java.util.Optional;

public class AgeratumUtil {
    public static final int SLOT_SIZE = 19;
    public static final int BLOCK_SIZE = 16;
    public static final int BLOCK_HEIGHT = 14;
    public static final int BLOCK_TOOLTIP_SIZE = 20;
    public static final Identifier SLOT = Ageratum.location("textures/gui/component/slot.png");
    public static final Identifier ARROW = Ageratum.location("textures/gui/component/arrow.png");

    public static void renderText(GuiGraphicsExtractor g, Component text, int x, int y) {
        AgeratumUtil.renderText(g, text, x, y, 0.8f);
    }

    public static void renderText(GuiGraphicsExtractor g, Component text, int x, int y, float scale) {
        Matrix3x2fStack pose = g.pose();
        pose.pushMatrix();
        pose.translate(x, y);
        pose.scale(scale, scale);
        g.text(
            Minecraft.getInstance().font,
            text,
            0, 0, 0xFF000000, false
        );

        pose.popMatrix();
    }

    public static void renderArrow(GuiGraphicsExtractor g, int x, int y) {
        AgeratumUtil.renderArrow(g, x, y, 0);
    }

    public static void renderArrow(GuiGraphicsExtractor g, int x, int y, float rotation) {
        Matrix3x2fStack pose = g.pose();
        pose.pushMatrix();
        pose.translate(x + 16, y + 16);
        pose.rotate((float) Math.toRadians(rotation));
        g.blit(GuiPipeline.TEXTURED, AgeratumUtil.ARROW, -16, -16, 0, 0, 32, 32, 32, 32);
        pose.popMatrix();
    }

    public static void renderBlock(
        MDRenderContext context,
        BlockStatePredicate blockStatePredicate,
        float mouseX,
        float mouseY,
        int x,
        int y
    ) {
        List<BlockState> inputBlockState = blockStatePredicate.constructStatesForRender();
        BlockState inputBlockRenderedState = inputBlockState.get(
            RecipeUtil.getDisplayIndex(inputBlockState.size())
        );
        AgeratumUtil.renderBlock(context, inputBlockRenderedState, mouseX, mouseY, x, y);
    }

    public static void renderBlock(
        MDRenderContext context,
        WeightedChanceBlockStates chanceBlockState,
        float mouseX,
        float mouseY,
        int x,
        int y
    ) {
        List<WeightedChanceBlockStates.Entry> results = chanceBlockState.states();
        WeightedChanceBlockStates.Entry result = results.get(RecipeUtil.getDisplayIndex(results.size()));
        AgeratumUtil.renderBlock(context, result.state().state(), mouseX, mouseY, x, y);
    }

    public static void renderBlock(
        MDRenderContext context,
        ChanceBlockState chanceBlockState,
        float mouseX,
        float mouseY,
        int x,
        int y
    ) {
        AgeratumUtil.renderBlock(context, chanceBlockState.state(), mouseX, mouseY, x, y);
    }

    public static void renderBlock(MDRenderContext context, BlockState blockState, float mouseX, float mouseY, int x, int y) {
        BlockState modelState = IMultiPartBlockModelHolder.modelHolderState(blockState);
        RenderSupport.renderBlockAt(context.graphics(), modelState, x, y, AgeratumUtil.BLOCK_SIZE);
        AgeratumUtil.renderTooltip(context, modelState, mouseX, mouseY, x, y);
    }

    public static <T> void renderItems(
        MDRenderContext context,
        List<T> displaying,
        float mouseX,
        float mouseY,
        int startX,
        int startY
    ) {
        if (displaying.isEmpty()) return;

        int len = Math.max(1, (int) Math.ceil(Math.sqrt(displaying.size())));

        int offsetX = startX - (Math.min(len, displaying.size()) - 1) * AgeratumUtil.SLOT_SIZE / 2;
        int offsetY = startY - (displaying.size() - 1) / len * AgeratumUtil.SLOT_SIZE / 2;

        for (int i = 0; i < displaying.size(); i++) {
            T stack = displaying.get(i);
            int x = offsetX + (i % len) * AgeratumUtil.SLOT_SIZE;
            int y = offsetY + (i / len) * AgeratumUtil.SLOT_SIZE;
            switch (stack) {
                case ItemStack stack1 -> AgeratumUtil.renderItem(context, stack1, mouseX, mouseY, x, y);
                case Ingredient stack1 -> AgeratumUtil.renderItem(context, stack1, mouseX, mouseY, x, y);
                case ItemIngredientPredicate stack1 -> AgeratumUtil.renderItem(context, stack1, mouseX, mouseY, x, y);
                case ChanceItemStack stack1 -> AgeratumUtil.renderItem(context, stack1, mouseX, mouseY, x, y);
                case ItemStackTemplate stack1 -> AgeratumUtil.renderItem(context, stack1, mouseX, mouseY, x, y);
                default -> {
                }
            }
        }
    }

    public static void renderItem(MDRenderContext context, ItemStackTemplate displaying, float mouseX, float mouseY, int x, int y) {
        ItemStack stack = displaying.create();
        AgeratumUtil.renderItem(context, stack, mouseX, mouseY, x, y);
    }

    public static void renderItem(MDRenderContext context, ChanceItemStack displaying, float mouseX, float mouseY, int x, int y) {
        ItemStack stack = AgeratumUtil.getStack(displaying);
        AgeratumUtil.renderItem(context, stack, mouseX, mouseY, x, y);
    }

    public static void renderItem(MDRenderContext context, ItemIngredientPredicate displaying, float mouseX, float mouseY, int x, int y) {
        AgeratumUtil.renderSlot(context, x, y);
        AgeratumUtil.renderItemWithoutSlot(context, displaying, mouseX, mouseY, x, y);
    }

    public static void renderItem(MDRenderContext context, Ingredient displaying, float mouseX, float mouseY, int x, int y) {
        AgeratumUtil.renderItem(context, RecipeUtil.getDisplayItem(displaying), mouseX, mouseY, x, y);
    }

    public static void renderItem(MDRenderContext context, ItemStack displaying, float mouseX, float mouseY, int x, int y) {
        AgeratumUtil.renderSlot(context, x, y);
        AgeratumUtil.renderItemWithoutSlot(context, displaying, mouseX, mouseY, x, y);
    }

    private static void renderSlot(MDRenderContext context, int x, int y) {
        context.graphics().blit(GuiPipeline.TEXTURED, AgeratumUtil.SLOT, x - 8, y - 8, 0, 0, 32, 32, 32, 32);
    }

    public static void renderItemWithoutSlot(
        MDRenderContext context,
        ItemStackTemplate displaying,
        float mouseX,
        float mouseY,
        int x,
        int y
    ) {
        AgeratumUtil.renderItemWithoutSlot(context, displaying.create(), mouseX, mouseY, x, y);
    }

    public static void renderItemWithoutSlot(
        MDRenderContext context, Object2IntMap.Entry<Ingredient> displaying, float mouseX, float mouseY, int x, int y
    ) {
        AgeratumUtil.renderItemWithoutSlot(context,
            RecipeUtil.getDisplayItem(displaying.getKey()).copyWithCount(displaying.getIntValue()), mouseX, mouseY, x, y);
    }

    public static void renderItemWithoutSlot(MDRenderContext context, Ingredient displaying, float mouseX, float mouseY, int x, int y) {
        AgeratumUtil.renderItemWithoutSlot(context, RecipeUtil.getDisplayItem(displaying), mouseX, mouseY, x, y);
    }

    public static void renderItemWithoutSlot(
        MDRenderContext context,
        ItemIngredientPredicate displaying,
        float mouseX,
        float mouseY,
        int x,
        int y
    ) {
        ItemStack stack = displaying.getItems()[RecipeUtil.getDisplayIndex(displaying.getItems().length)].create();
        AgeratumUtil.renderItemWithoutSlot(context, stack, mouseX, mouseY, x, y);
    }

    public static void renderItemWithoutSlot(MDRenderContext context, ItemStack displaying, float mouseX, float mouseY, int x, int y) {
        GuiGraphicsExtractor g = context.graphics();
        g.item(displaying, x, y);
        g.itemDecorations(Minecraft.getInstance().font, displaying, x, y);
        AgeratumUtil.renderTooltip(context, displaying, x, y, mouseX, mouseY);
    }

    public static void renderTooltip(MDRenderContext context, BlockState state, float mouseX, float mouseY, int startX, int startY) {
        if (AgeratumUtil.isHoverBlock(startX, startY, mouseX, mouseY)) {
            context.tooltips().add(new MDRenderContext.Tooltip(TooltipUtil.tooltip(state.getBlock()), Optional.empty()));
        }
    }

    public static void renderTooltip(MDRenderContext context, ItemStack stack, int startX, int startY, float mouseX, float mouseY) {
        if (AgeratumUtil.isHoverItem(startX, startY, mouseX, mouseY)) {
            context.addTooltip(stack);
        }
    }

    public static boolean isHoverBlock(int startX, int startY, float mouseX, float mouseY) {
        return AgeratumUtil.isHover(
            startX - AgeratumUtil.BLOCK_TOOLTIP_SIZE / 2,
            startY - AgeratumUtil.BLOCK_TOOLTIP_SIZE / 3,
            AgeratumUtil.BLOCK_TOOLTIP_SIZE,
            AgeratumUtil.BLOCK_TOOLTIP_SIZE,
            mouseX,
            mouseY
        );
    }

    public static boolean isHoverItem(int startX, int startY, float mouseX, float mouseY) {
        return AgeratumUtil.isHover(startX, startY, 16, 16, mouseX, mouseY);
    }

    public static boolean isHover(int startX, int startY, int width, int height, float mouseX, float mouseY) {
        return mouseX >= startX && mouseX <= startX + width && mouseY >= startY && mouseY <= startY + height;
    }

    public static ItemStack getStack(ChanceItemStack stack) {
        ItemStack itemStack = stack.stack().create();
        if (stack.count() instanceof ConstantValue) {
            itemStack.setCount(stack.getMaxCount());
        } else if (stack.count() instanceof BinomialDistributionGenerator count
            && count.p().value() instanceof net.minecraft.world.level.storage.loot.providers.number.floats.ConstantValue constant
            && constant.value() == 1.0F) {
            itemStack.setCount(stack.getMaxCount());
        }
        return itemStack;
    }

    /**
     * 在计算方块在垂直方向上的位置时使用
     */
    public static int getRenderY(int starY, int idx) {
        return starY + idx * AgeratumUtil.BLOCK_HEIGHT;
    }
}
