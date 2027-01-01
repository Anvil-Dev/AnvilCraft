package dev.dubhe.anvilcraft.client.renderer.item;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.api.item.IExtraItemDisplay;
import dev.dubhe.anvilcraft.client.building.BuildingRodItemRenderer;
import dev.dubhe.anvilcraft.init.item.ModItems;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

import java.util.HashSet;
import java.util.Set;

public class ItemInHandRendererManager extends AbstractItemInHandRenderer {
    private final Set<AbstractItemInHandRenderer> renderers = new HashSet<>();
    public final CrabClawItemInHandRenderer crabClawItemRenderer;
    public final ExtraItemDisplayRenderer extraItemRenderer;

    public ItemInHandRendererManager(ItemModelResolver resolver, IItemRenderer renderer) {
        super(resolver, renderer);
        this.crabClawItemRenderer = new CrabClawItemInHandRenderer(resolver, renderer);
        this.renderers.add(this.crabClawItemRenderer);
        this.extraItemRenderer = new ExtraItemDisplayRenderer(resolver, renderer);
        this.renderers.add(this.extraItemRenderer);
    }

    @Override
    public void setMainHandItem(ItemStack mainHandItem) {
        this.renderers.forEach(renderer -> renderer.setMainHandItem(mainHandItem));
        super.setMainHandItem(mainHandItem);
    }

    @Override
    public void setOffHandItem(ItemStack offHandItem) {
        this.renderers.forEach(renderer -> renderer.setOffHandItem(offHandItem));
        super.setOffHandItem(offHandItem);
    }

    public boolean render(
        AbstractClientPlayer player,
        float partialTicks,
        float pitch,
        InteractionHand hand,
        float swingProgress,
        ItemStack stack,
        float equippedProgress,
        PoseStack poseStack,
        SubmitNodeCollector collector,
        int lightCoords
    ) {
        if (AnvilCraft.CLIENT_CONFIG.graphics.renderCrabClawInMainHand) {
            if (hand == InteractionHand.MAIN_HAND && BuildingRodItemRenderer.usesToolClaw(player)) {
                this.crabClawItemRenderer.setOffHandItem(ModItems.CRAB_CLAW.asStack());
                try {
                    if (this.crabClawItemRenderer.render(player, partialTicks, pitch, hand, swingProgress, stack,
                        equippedProgress, poseStack, collector, lightCoords)) {
                        return true;
                    }
                } finally {
                    this.crabClawItemRenderer.setOffHandItem(this.offHandItem);
                }
            }
            if (this.offHandItem.is(ModItems.CRAB_CLAW.get())
                    && !this.mainHandItem.is(ModItems.CRAB_CLAW.get())
            ) {
                if (this.crabClawItemRenderer.render(
                    player,
                    partialTicks,
                    pitch,
                    hand,
                    swingProgress,
                    stack,
                    equippedProgress,
                    poseStack,
                    collector,
                    lightCoords
                )) {
                    return true;
                }
            }
        }
        if (stack.getItem() instanceof IExtraItemDisplay) {
            return this.extraItemRenderer.render(
                player,
                partialTicks,
                pitch,
                hand,
                swingProgress,
                stack,
                equippedProgress,
                poseStack,
                collector,
                lightCoords
            );
        }
        return false;
    }
}
