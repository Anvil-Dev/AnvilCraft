package dev.dubhe.anvilcraft.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.client.building.BuildingRodItemRenderer;
import dev.dubhe.anvilcraft.client.event.BigRedButtonInputListener;
import dev.dubhe.anvilcraft.client.renderer.item.ItemInHandRendererManager;
import dev.dubhe.anvilcraft.init.item.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FirstPersonHandsAndItemsRenderer.class)
abstract class ItemInHandRendererMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    @Unique
    private ItemInHandRendererManager anvilcraft$manager = null;

    @Unique
    private final ItemStackRenderState anvilcraft$scratchItemState = new ItemStackRenderState();

    @ModifyExpressionValue(
        method = "submitHandsWithItems",
        at = @At(
            value = "FIELD",
            target = "Lnet/minecraft/client/renderer/state/level/FirstPersonHandsAndItemsRenderState$HandRenderSelection;renderOffHand:Z"
        )
    )
    private boolean anvilcraft$showOffhandRod(boolean original) {
        var player = this.minecraft.player;
        return original || player != null && player.getOffhandItem().is(ModItems.BUILDING_ROD);
    }

    @Unique
    private void anvilcraft$submitItem(
        LivingEntity entity,
        ItemStack stack,
        ItemDisplayContext context,
        PoseStack pose,
        SubmitNodeCollector collector,
        int light
    ) {
        boolean left = context.leftHand();
        boolean offhand = left != (entity.getMainArm() == HumanoidArm.LEFT);
        if (BuildingRodItemRenderer.hideHand(entity, offhand ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND)) {
            return;
        }
        if (stack.is(ModItems.BUILDING_ROD)) {
            BuildingRodItemRenderer.renderHeld(entity, stack, context, left, pose, collector, light);
            return;
        }
        this.anvilcraft$scratchItemState.clear();
        this.minecraft.getItemModelResolver().updateForTopItem(
            this.anvilcraft$scratchItemState,
            stack,
            context,
            entity.level(),
            entity,
            entity.getId() + context.ordinal()
        );
        this.anvilcraft$scratchItemState.submit(pose, collector, light, OverlayTexture.NO_OVERLAY, 0);
    }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void init(Minecraft minecraft, CallbackInfo ci) {
        this.anvilcraft$manager = new ItemInHandRendererManager(minecraft.getItemModelResolver(), this::anvilcraft$submitItem);
    }

    @WrapMethod(method = "submitArmWithItem")
    private void anvilcraft$holdButtonHand(
        PlayerRenderState playerState,
        FirstPersonHandsAndItemsRenderState state,
        float partialTicks,
        float rotX,
        InteractionHand hand,
        float attack,
        ItemStack itemStack,
        float inverseArmHeight,
        PoseStack poseStack,
        SubmitNodeCollector collector,
        int lightCoords,
        Operation<Void> original
    ) {
        if (!BigRedButtonInputListener.isHoldingButtonHand(hand)) {
            original.call(
                playerState, state, partialTicks, rotX, hand, attack, itemStack, inverseArmHeight, poseStack, collector, lightCoords
            );
            return;
        }
        float heldAttack = BigRedButtonInputListener.getHandSwingProgress(hand, partialTicks, attack);
        var avatarState = playerState.avatarRenderState;
        if (avatarState == null) {
            original.call(
                playerState, state, partialTicks, rotX, hand, heldAttack, itemStack, inverseArmHeight, poseStack, collector, lightCoords
            );
            return;
        }
        var previousSwing = avatarState.currentSwing;
        avatarState.currentSwing = BigRedButtonInputListener.getHeldSwingDescription();
        try {
            original.call(
                playerState, state, partialTicks, rotX, hand, heldAttack, itemStack, inverseArmHeight, poseStack, collector, lightCoords
            );
        } finally {
            avatarState.currentSwing = previousSwing;
        }
    }

    @WrapOperation(
        method = "submitArmWithItem",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;isEmpty()Z",
            ordinal = 0
        )
    )
    private boolean isEmpty(
        ItemStack instance,
        Operation<Boolean> original,
        @Local(argsOnly = true) FirstPersonHandsAndItemsRenderState state
    ) {
        if (AnvilCraft.CLIENT_CONFIG.graphics.renderCrabClawInMainHand) {
            if (state.offHandItem.is(ModItems.CRAB_CLAW.get())) {
                return false;
            }
            var player = this.minecraft.player;
            if (player != null && BuildingRodItemRenderer.usesToolClaw(player)) {
                return false;
            }
        }
        return original.call(instance);
    }

    @Inject(
        method = "submitArmWithItem",
        at = @At(
            value = "INVOKE",
            ordinal = 1,
            target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;"
                + "submit("
                + "Lcom/mojang/blaze3d/vertex/PoseStack;"
                + "Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"
        ),
        cancellable = true
    )
    private void submitArmWithItem(
        PlayerRenderState playerState,
        FirstPersonHandsAndItemsRenderState state,
        float partialTicks,
        float rotX,
        InteractionHand hand,
        float attack,
        ItemStack itemStack,
        float inverseArmHeight,
        PoseStack poseStack,
        SubmitNodeCollector submitNodeCollector,
        int lightCoords,
        CallbackInfo ci
    ) {
        var player = this.minecraft.player;
        if (this.anvilcraft$manager == null || player == null) {
            return;
        }
        if (BuildingRodItemRenderer.hideHand(player, hand)) {
            poseStack.popPose();
            ci.cancel();
            return;
        }
        if (itemStack.is(ModItems.BUILDING_ROD)) {
            boolean left = (hand == InteractionHand.MAIN_HAND ? player.getMainArm()
                : player.getMainArm().getOpposite()) == HumanoidArm.LEFT;
            BuildingRodItemRenderer.renderHeld(
                player,
                itemStack,
                left ? ItemDisplayContext.FIRST_PERSON_LEFT_HAND : ItemDisplayContext.FIRST_PERSON_RIGHT_HAND,
                left,
                poseStack,
                submitNodeCollector,
                lightCoords
            );
            poseStack.popPose();
            ci.cancel();
            return;
        }
        this.anvilcraft$manager.setMainHandItem(state.mainHandItem);
        this.anvilcraft$manager.setOffHandItem(state.offHandItem);
        boolean rendered = this.anvilcraft$manager.render(
            player,
            partialTicks,
            rotX,
            hand,
            attack,
            itemStack,
            inverseArmHeight,
            poseStack,
            submitNodeCollector,
            lightCoords
        );
        if (rendered) {
            ci.cancel();
        }
    }
}
