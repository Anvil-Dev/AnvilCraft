package dev.dubhe.anvilcraft.client.renderer.item;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.client.renderer.entity.WeaponBeamRenderer;
import dev.dubhe.anvilcraft.init.item.ModItems;
import dev.dubhe.anvilcraft.item.weapon.CorruptedBeaconActivatorItem;
import dev.dubhe.anvilcraft.item.weapon.EnergyWeaponItem;
import dev.dubhe.anvilcraft.item.weapon.EnergyWeaponReload;
import dev.dubhe.anvilcraft.item.weapon.LaserGunItem;
import dev.dubhe.anvilcraft.item.weapon.TeslaGunItem;
import dev.dubhe.anvilcraft.util.WeaponRaycastUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;

@EventBusSubscriber(modid = AnvilCraft.MOD_ID, value = Dist.CLIENT)
public final class EnergyWeaponFirstPersonRenderer {
    private static final Matrix4f WORLD_PROJECTION = new Matrix4f();
    private static final Matrix4f WORLD_VIEW = new Matrix4f();
    private static final Matrix4f HAND_PROJECTION = new Matrix4f();
    private static final Matrix4f HAND_VIEW = new Matrix4f();
    private static final Vector3f BEAM_START = new Vector3f();
    private static final Vector3f BEAM_END = new Vector3f();
    private static final Vector3f[] HOLD_START = {new Vector3f(), new Vector3f()};
    private static final Vector3f HOLD_END = new Vector3f();
    private static final EnergyWeaponDrawAnimation[] DRAW_ANIMATIONS = {
        new EnergyWeaponDrawAnimation(), new EnergyWeaponDrawAnimation()
    };
    private static boolean holdingProjectionReady;
    private static float beamFrame = -1;
    private static InteractionHand beamHand = InteractionHand.MAIN_HAND;
    private static ItemStack reloadWeapon = ItemStack.EMPTY;
    private static ItemStack reloadCapacitor = ItemStack.EMPTY;
    private static int reloadTicks;
    private static int reloadSlot = -1;
    private static double reloadAnimationTicks;
    private static long reloadLastFrame;
    private static float reloadAttackBlend;

    private EnergyWeaponFirstPersonRenderer() {
    }

    public static void updateReload(ItemStack weapon, ItemStack capacitor, int ticks, int slot) {
        final boolean starting = reloadWeapon.isEmpty() || ticks == 0 || reloadSlot != slot;
        reloadWeapon = weapon;
        reloadCapacitor = capacitor;
        reloadTicks = ticks;
        reloadSlot = slot;
        reloadAnimationTicks = ticks;
        reloadLastFrame = Util.getMillis();
        if (starting) {
            Minecraft minecraft = Minecraft.getInstance();
            InteractionHand hand = slot == Inventory.SLOT_OFFHAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
            reloadAttackBlend = minecraft.player != null && attackRequested(minecraft.player, hand) ? 1 : 0;
        }
    }

    public static void captureBeam(PoseStack poseStack, Vec3 end, float partialTick) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) return;
        Matrix4f projection = new Matrix4f(WORLD_PROJECTION)
            .mul(WORLD_VIEW).mul(poseStack.last().pose());
        projection.transformProject(new Vector3f(), BEAM_START);
        projection.transformProject(end.toVector3f(), BEAM_END);
        beamFrame = minecraft.player.tickCount + partialTick;
        beamHand = minecraft.player.getUsedItemHand();
    }

    public static void worldProjection(Matrix4fc projection) {
        WORLD_PROJECTION.set(projection);
        WORLD_VIEW.set(Minecraft.getInstance().gameRenderer.gameRenderState().levelRenderState.cameraRenderState.viewRotationMatrix);
    }

    public static void beginHand(CameraRenderState camera, Matrix4fc handProjection, Matrix4fc view) {
        HAND_PROJECTION.set(handProjection);
        HAND_VIEW.set(view);
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || !minecraft.options.getCameraType().isFirstPerson()) {
            holdingProjectionReady = false;
            return;
        }
        PoseStack pose = new PoseStack();
        pose.rotate(camera.orientation);
        if (minecraft.options.bobView().get()) WeaponBeamRenderer.counterViewBob(pose, camera);
        Matrix4f projection = new Matrix4f(WORLD_PROJECTION).mul(view).mul(pose.last().pose());
        for (HumanoidArm arm : HumanoidArm.values()) {
            float side = arm == HumanoidArm.RIGHT ? 1 : -1;
            projection.transformProject(new Vector3f(side * (float) WeaponRaycastUtil.MUZZLE_RIGHT_OFFSET,
                -(float) WeaponRaycastUtil.MUZZLE_DOWN_OFFSET, -(float) WeaponRaycastUtil.MUZZLE_FORWARD_OFFSET),
                HOLD_START[arm.ordinal()]);
        }
        projection.transformProject(new Vector3f(0, 0, -64), HOLD_END);
        holdingProjectionReady = true;
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        reloadWeapon = ItemStack.EMPTY;
        reloadCapacitor = ItemStack.EMPTY;
        beamFrame = -1;
        holdingProjectionReady = false;
        for (EnergyWeaponDrawAnimation animation : DRAW_ANIMATIONS) animation.reset();
    }

    public static boolean hasHoldingAnimation(ItemStack stack) {
        return stack.getItem() instanceof LaserGunItem || stack.getItem() instanceof CorruptedBeaconActivatorItem
            || stack.getItem() instanceof TeslaGunItem;
    }

    @SubscribeEvent
    public static void renderHand(RenderHandEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        AbstractClientPlayer player = minecraft.player;
        if (player == null || !player.isAlive() || player.isScoping()) return;
        DRAW_ANIMATIONS[InteractionHand.MAIN_HAND.ordinal()].observe(player.getMainHandItem(), player.getInventory().getSelectedSlot());
        DRAW_ANIMATIONS[InteractionHand.OFF_HAND.ordinal()].observe(player.getOffhandItem(), Inventory.SLOT_OFFHAND);
        final float lowered = DRAW_ANIMATIONS[event.getHand().ordinal()]
            .render(event.getItemStack(), event.getEquipProgress(), Util.getMillis(), minecraft.isPaused());
        if (!reloadWeapon.isEmpty() && !isReloadStillHeld(player)) {
            reloadWeapon = ItemStack.EMPTY;
            reloadCapacitor = ItemStack.EMPTY;
            player.getPersistentData().remove(EnergyWeaponReload.CLIENT_SLOT);
        }
        InteractionHand reloadHand = reloadSlot == Inventory.SLOT_OFFHAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        if (!reloadWeapon.isEmpty() && DRAW_ANIMATIONS[reloadHand.ordinal()].isReady(reloadWeapon)) {
            event.setCanceled(true);
            InteractionHand visibleHand = player.isUsingItem() ? player.getUsedItemHand() : InteractionHand.MAIN_HAND;
            if (event.getHand() == visibleHand) renderReload(event, player);
            return;
        }
        ItemStack stack = event.getItemStack();
        if (!hasHoldingAnimation(stack)) return;
        event.setCanceled(true);
        HumanoidArm arm = event.getHand() == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        cameraSpace(pose);
        pose.mulPose(EnergyWeaponReloadPose.drawing(lowered, arm == HumanoidArm.RIGHT ? 1 : -1));
        renderWeapon(event, player, stack, holdingPose(player, stack, event.getHand(), arm, event.getPartialTick()), arm);
        pose.popPose();
    }

    private static boolean isReloadStillHeld(AbstractClientPlayer player) {
        return (reloadSlot == Inventory.SLOT_OFFHAND || reloadSlot == player.getInventory().getSelectedSlot())
            && player.getInventory().getItem(reloadSlot).is(reloadWeapon.getItem());
    }

    private static Matrix4f holdingPose(
        AbstractClientPlayer player, ItemStack stack, InteractionHand hand, HumanoidArm arm, float partialTick
    ) {
        return holdingPose(player, stack, hand, arm, partialTick, 1.1F);
    }

    private static Matrix4f holdingPose(
        AbstractClientPlayer player, ItemStack stack, InteractionHand hand, HumanoidArm arm, float partialTick, float muzzleDepth
    ) {
        float side = arm == HumanoidArm.RIGHT ? 1 : -1;
        Vector3f muzzle = new Vector3f(side * 0.28F, -0.2F, -1.1F).mul(muzzleDepth / 1.1F);
        Vector3f target = new Vector3f(0, 0, -64);
        if (holdingProjectionReady) {
            muzzle = unprojectAtDepth(HOLD_START[arm.ordinal()], muzzleDepth);
            target = unprojectAtDepth(HOLD_END, 64);
        }
        boolean firing = player.isUsingItem() && player.getUsedItemHand() == hand
            && stack.getItem() instanceof EnergyWeaponItem weapon && weapon.canFire(player, stack);
        if (firing && beamHand == hand && Math.abs(beamFrame - (player.tickCount + partialTick)) < 0.001F) {
            muzzle = unprojectAtDepth(BEAM_START, muzzleDepth);
            target = unprojectAtDepth(BEAM_END, 64);
        }
        float elapsed = player.getTicksUsingItem() + partialTick;
        float roll = firing ? Mth.sin(elapsed * 0.65F) * 0.3F * Math.clamp(elapsed / 5, 0, 1) : 0;
        float muzzleZ = stack.getItem() instanceof CorruptedBeaconActivatorItem ? -4.75F : -5;
        return EnergyWeaponReloadPose.holding(muzzle, target, muzzleZ, roll);
    }

    private static void cameraSpace(PoseStack pose) {
        Matrix4f camera = HAND_VIEW.invert(new Matrix4f());
        pose.last().pose().set(camera);
        pose.last().normal().set(camera).invert().transpose();
    }

    private static Vector3f unprojectAtDepth(Vector3f projected, float depth) {
        Matrix4f projection = HAND_PROJECTION;
        Vector3f center = projection.transformProject(new Vector3f(0, 0, -depth));
        return projection.invert(new Matrix4f()).transformProject(new Vector3f(projected.x, projected.y, center.z));
    }

    private static void renderReload(RenderHandEvent event, AbstractClientPlayer player) {
        Minecraft minecraft = Minecraft.getInstance();
        InteractionHand hand = reloadSlot == Inventory.SLOT_OFFHAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        long now = Util.getMillis();
        float milliseconds = minecraft.isPaused() ? 0 : Math.clamp(now - reloadLastFrame, 0, 100);
        reloadAnimationTicks += milliseconds * player.level().tickRateManager().tickrate() / 1000;
        reloadAttackBlend = EnergyWeaponReloadPose.approachAttack(reloadAttackBlend, attackRequested(player, hand), milliseconds);
        reloadLastFrame = now;
        reloadAnimationTicks = Math.min(reloadAnimationTicks,
            reloadTicks < EnergyWeaponReload.CHARGE_TICK ? EnergyWeaponReload.CHARGE_TICK - 0.01 : EnergyWeaponReload.DURATION);
        float elapsed = (float) reloadAnimationTicks;
        HumanoidArm arm = hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        float side = arm == HumanoidArm.RIGHT ? 1 : -1;
        ItemStack heldWeapon = player.getItemInHand(hand);
        final Matrix4f holding = holdingPose(player, heldWeapon, hand, arm, event.getPartialTick());
        final Matrix4f attacking = holdingPose(player, heldWeapon, hand, arm, event.getPartialTick(),
            EnergyWeaponReloadPose.attackMuzzleDepth(elapsed));
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        cameraSpace(pose);
        pose.mulPose(EnergyWeaponReloadPose.drawing(DRAW_ANIMATIONS[hand.ordinal()].lowered(), side));
        Matrix4f weaponPose = EnergyWeaponReloadPose.weapon(holding, attacking, elapsed, side, reloadAttackBlend);
        renderWeapon(event, player, heldWeapon, weaponPose, arm);
        if (EnergyWeaponReloadPose.showsCapacitor(elapsed)) {
            boolean regular = reloadCapacitor.is(ModItems.CAPACITOR) || reloadCapacitor.is(ModItems.CAPACITOR_EMPTY);
            Matrix4f capacitorPose = EnergyWeaponReloadPose.capacitor(holding, attacking, elapsed, side, regular, reloadAttackBlend);
            pose.pushPose();
            pose.mulPose(capacitorPose);
            renderItem(reloadCapacitor, pose, event.getSubmitNodeCollector(), event.getPackedLight(), player);
            pose.popPose();
            renderArm(event, player, arm.getOpposite(), EnergyWeaponReloadPose.capacitorGrip(capacitorPose, side));
        }
        pose.popPose();
    }

    private static boolean attackRequested(AbstractClientPlayer player, InteractionHand hand) {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.gui.screen() == null && minecraft.options.keyUse.isDown()
            && (!player.isUsingItem() || player.getUsedItemHand() == hand);
    }

    private static void renderWeapon(
        RenderHandEvent event, AbstractClientPlayer player, ItemStack stack, Matrix4f weapon, HumanoidArm arm
    ) {
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.mulPose(weapon);
        renderItem(stack, pose, event.getSubmitNodeCollector(), event.getPackedLight(), player);
        pose.popPose();
        renderArm(event, player, arm, EnergyWeaponReloadPose.weaponGrip(weapon, arm == HumanoidArm.RIGHT ? 1 : -1));
    }

    private static void renderArm(RenderHandEvent event, AbstractClientPlayer player, HumanoidArm arm, Vector3f grip) {
        if (player.isInvisible()) return;
        float side = arm == HumanoidArm.RIGHT ? 1 : -1;
        EnergyWeaponArmRenderer.render(event.getPoseStack(), event.getSubmitNodeCollector(), event.getPackedLight(), player, arm,
            EnergyWeaponReloadPose.arm(grip, side));
    }

    private static void renderItem(ItemStack stack, PoseStack pose, SubmitNodeCollector collector, int light, AbstractClientPlayer player) {
        var state = new ItemStackRenderState();
        Minecraft.getInstance().getItemModelResolver().updateForTopItem(
            state, stack, ItemDisplayContext.NONE, player.level(), player, player.getId());
        state.submit(pose, collector, light, OverlayTexture.NO_OVERLAY, 0);
    }
}
