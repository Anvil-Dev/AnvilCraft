package dev.dubhe.anvilcraft.client.renderer.item;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.block.item.CheckValveItem;
import dev.dubhe.anvilcraft.client.support.ProcessingModelShape;
import dev.dubhe.anvilcraft.init.block.ModBlocks;
import dev.dubhe.anvilcraft.item.block.PipeBlockItem;
import dev.dubhe.anvilcraft.item.tool.HeavyHalberdItem;
import dev.dubhe.anvilcraft.item.tool.HeavyHalberdMode;
import dev.dubhe.anvilcraft.item.tool.ResonatorItem;
import dev.dubhe.anvilcraft.item.weapon.EnergyWeaponItem;
import dev.dubhe.anvilcraft.mixin.accessor.BuildingRodItemLayerAccessor;
import dev.dubhe.anvilcraft.mixin.client.ItemStackRenderStateAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.dispatch.BlockModelRotation;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.cuboid.ItemTransforms;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.standalone.SimpleUnbakedStandaloneModel;
import net.neoforged.neoforge.client.model.standalone.StandaloneModelKey;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class CrabClawItemInHandRenderer extends AbstractItemInHandRenderer {
    public static final StandaloneModelKey<HoldingModel> HOLDING_ITEM = new StandaloneModelKey<>(() -> "AnvilCraft: Crab Claw Item");
    public static final StandaloneModelKey<HoldingModel> HOLDING_BLOCK = new StandaloneModelKey<>(() -> "AnvilCraft: Crab Claw Block");
    public static final StandaloneModelKey<HoldingModel> HOLDING_BLOCK_SLAB = new StandaloneModelKey<>(() -> "AnvilCraft: Crab Claw Slab");
    public static final StandaloneModelKey<HoldingModel> HOLDING_BLOCK_PANEL =
        new StandaloneModelKey<>(() -> "AnvilCraft: Crab Claw Panel");
    private static final float PANEL_MAX_HEIGHT = 0.4F;
    private static final float SLAB_MAX_HEIGHT = 0.625F;
    /** 重戟锤模式向右的偏移（缩放前） */
    private static final float MACE_HOLD_X = 0.03F;
    /** 重戟锤模式向上的偏移（缩放前） */
    private static final float MACE_HOLD_Y = 0.08F;
    /**
     * 重戟锤模式向后的偏移（缩放前）。<br>
     * +Z 指向玩家，故该值越大模型越靠后。
     */
    private static final float MACE_HOLD_Z = 0.14F;
    /** 重戟剑模式向右的偏移（缩放前） */
    private static final float SWORD_HOLD_X = 0.05F;
    /** 重戟剑模式向上的偏移（缩放前） */
    private static final float SWORD_HOLD_Y = 0.17F;
    /**
     * 重戟剑模式向后的偏移（缩放前）。<br>
     * +Z 指向玩家，故该值越大模型越靠后。
     */
    private static final float SWORD_HOLD_Z = 0.1F;
    /**
     * 原版矛在蟹钳上的向左偏移（缩放前）。<br>
     * 原版矛使用扁平的 in-hand 模型，与三叉戟模型差异大，沿用三叉戟的左移量会偏到钳口外，故单独取更小的值。
     */
    private static final float VANILLA_SPEAR_HOLD_X = -0.1F;
    /**
     * 投掷蓄力时戟柄的竖直修正（缩放前）。<br>
     * 蓄力动作会把戟柄抬高，向下压回钳口才能保持握持。
     */
    private static final float THROW_HALBERD_DROP = -0.08F;
    /** 重戟三叉戟模式与长矛模式在蟹钳上的向左偏移（缩放前） */
    private static final float HALBERD_THRUST_HOLD_X = -0.2F;
    /**
     * 重戟三叉戟模式与长矛模式在蟹钳上的向后偏移（缩放前）。<br>
     * +Z 指向玩家，故该值越大模型越靠后。
     */
    private static final float HALBERD_THRUST_HOLD_Z = 0.15F;
    /// 共振器各模式在蟹钳上的向上偏移（缩放前），对齐重戟锤模式的钳口握持位置
    private static final float RESONATOR_HOLD_Y = 0.12F;
    /// 共振器各模式在蟹钳上的向前修正（缩放前），+Z 指向玩家
    private static final float RESONATOR_HOLD_Z = -0.01F;
    private final ModelState modelState = new ModelState();
    private List<Object> cachedModels = List.of();
    private float cachedHeight;
    private @Nullable BlockState cachedHeightState;

    protected CrabClawItemInHandRenderer(ItemModelResolver resolver, IItemRenderer renderer) {
        super(resolver, renderer);
    }

    public static void registerModels(ModelEvent.RegisterStandalone event) {
        registerModel(event, HOLDING_ITEM, "crab_claw_holding_item");
        registerModel(event, HOLDING_BLOCK, "crab_claw_holding_block");
        registerModel(event, HOLDING_BLOCK_SLAB, "crab_claw_holding_block_slab");
        registerModel(event, HOLDING_BLOCK_PANEL, "crab_claw_holding_block_panel");
    }

    private static void registerModel(ModelEvent.RegisterStandalone event, StandaloneModelKey<HoldingModel> key, String name) {
        event.register(key, new SimpleUnbakedStandaloneModel<>(AnvilCraft.of("item/" + name), (model, baker, debugName) ->
            new HoldingModel(
                ItemQuads.split(model.bakeTopGeometry(model.getTopTextureSlots(), baker, BlockModelRotation.IDENTITY).getAll()),
                model.getTopTransforms()
            )));
    }

    private float modelHeight(@Nullable BlockState state) {
        if (!this.cachedModels.equals(this.modelState.models) || state != this.cachedHeightState) {
            this.cachedModels = List.copyOf(this.modelState.models);
            this.cachedHeightState = state;
            float minimum = Float.POSITIVE_INFINITY;
            float maximum = Float.NEGATIVE_INFINITY;
            ItemStackRenderState renderState = this.modelState;
            for (var layer : ((ItemStackRenderStateAccessor) renderState).anvilcraft$getLayers()) {
                var quads = ((BuildingRodItemLayerAccessor) layer).anvilcraft$getQuads();
                if (quads == null) continue;
                for (var quad : quads.all()) {
                    for (int vertex = 0; vertex < 4; vertex++) {
                        float y = quad.position(vertex).y();
                        minimum = Math.min(minimum, y);
                        maximum = Math.max(maximum, y);
                    }
                }
            }
            this.cachedHeight = Float.isFinite(minimum) ? Math.max(0, maximum - minimum) : 0;
        }
        return this.cachedHeight;
    }

    private static boolean isBlockLikeItem(ItemStack stack) {
        return stack.getItem() instanceof BlockItem || stack.getItem() instanceof PipeBlockItem
            || stack.getItem() instanceof CheckValveItem;
    }

    private static boolean isSpearLike(ItemStack stack) {
        return stack.getUseAnimation() == ItemUseAnimation.TRIDENT || stack.getUseAnimation() == ItemUseAnimation.SPEAR
            || isHalberdThrustMode(stack);
    }

    /**
     * 是否为重戟的三叉戟或长矛模式。<br>
     * 两种模式的第一人称模型位置已统一，蟹钳里共用同一组偏移。
     */
    private static boolean isHalberdThrustMode(ItemStack stack) {
        if (!(stack.getItem() instanceof HeavyHalberdItem)) return false;
        HeavyHalberdMode mode = HeavyHalberdItem.getMode(stack);
        return mode == HeavyHalberdMode.TRIDENT || mode == HeavyHalberdMode.SPEAR;
    }

    private static boolean isThrowingSpear(AbstractClientPlayer player, ItemStack stack, InteractionHand hand) {
        return stack.getUseAnimation() == ItemUseAnimation.TRIDENT && player.isUsingItem()
            && player.getUseItemRemainingTicks() > 0 && player.getUsedItemHand() == hand;
    }

    /**
     * 是否为原版矛。<br>
     * 重戟同样带 {@code minecraft:spears} 标签，必须排除重戟，才能只调整原版矛的握持位置。
     */
    private static boolean isVanillaSpear(ItemStack stack) {
        return stack.is(ItemTags.SPEARS) && !(stack.getItem() instanceof HeavyHalberdItem);
    }

    /**
     * 是否为重戟的锤模式。<br>
     * 锤模式与长矛模式同属重戟，但两者的第一人称显示位置不同，需要各自的后移量。
     */
    private static boolean isMaceMode(ItemStack stack) {
        return stack.getItem() instanceof HeavyHalberdItem && HeavyHalberdItem.getMode(stack) == HeavyHalberdMode.MACE;
    }

    /**
     * 是否为重戟的剑模式。<br>
     * 剑模式使用格挡动画，第一人称显示位置与长矛、锤模式都不同，需要单独的偏移。
     */
    private static boolean isSwordMode(ItemStack stack) {
        return stack.getItem() instanceof HeavyHalberdItem && HeavyHalberdItem.getMode(stack) == HeavyHalberdMode.SWORD;
    }

    @Override
    public boolean render(
        AbstractClientPlayer player, float partialTicks, float pitch, InteractionHand hand, float swingProgress,
        ItemStack stack, float equippedProgress, PoseStack pose, SubmitNodeCollector collector, int light
    ) {
        if (hand == InteractionHand.OFF_HAND) {
            pose.popPose();
            return true;
        }
        boolean left = player.getMainArm() == HumanoidArm.LEFT;
        final int sign = left ? -1 : 1;
        if (this.mainHandItem.isEmpty()) {
            this.renderItem(player, this.offHandItem,
                left ? ItemDisplayContext.FIRST_PERSON_LEFT_HAND : ItemDisplayContext.FIRST_PERSON_RIGHT_HAND, pose, collector, light);
            return false;
        }
        if (stack.getItem() instanceof EnergyWeaponItem || stack.is(ModBlocks.CELESTIAL_FORGING_ANVIL.asItem())) return false;
        this.itemModelResolver.updateForTopItem(this.modelState, this.mainHandItem, ItemDisplayContext.NONE, player.level(), player, 0);
        boolean block = this.modelState.isThreeDimensional() && isBlockLikeItem(this.mainHandItem);
        BlockState state = this.mainHandItem.getItem() instanceof BlockItem item ? item.getBlock().defaultBlockState() : null;
        float height = this.modelHeight(state);
        boolean panel = block && height > 0 && height <= PANEL_MAX_HEIGHT;
        boolean slab = block && height > 0 && !panel && height <= SLAB_MAX_HEIGHT;
        var key = !block ? HOLDING_ITEM : panel ? HOLDING_BLOCK_PANEL : slab ? HOLDING_BLOCK_SLAB : HOLDING_BLOCK;
        switch (stack.getUseAnimation()) {
            case EAT, DRINK -> {
                if (player.isUsingItem() && player.getUseItemRemainingTicks() > 0 && player.getUsedItemHand() == hand) {
                    pose.translate(0, -0.25F, 0.05F);
                }
            }
            case NONE, SPEAR, TRIDENT -> {
            }
            case BLOCK -> {
                // 重戟剑模式沿用蟹钳持握姿态；盾牌等其它格挡物品交还原版渲染，避免套用蟹钳模型
                if (!(stack.getItem() instanceof HeavyHalberdItem)) return false;
            }
            case CROSSBOW -> {
                // 共振器自动模式沿用蟹钳持握姿态；弩等其它物品交还原版渲染
                if (!(stack.getItem() instanceof ResonatorItem)) return false;
            }
            default -> {
                return false;
            }
        }
        if (stack.getItem() instanceof FishingRodItem) return false;
        var holding = Minecraft.getInstance().getModelManager().getStandaloneModel(key);
        var holdingTransform = holding.transforms().getTransform(ItemDisplayContext.FIRST_PERSON_RIGHT_HAND);
        pose.pushPose();
        if (isThrowingSpear(player, stack, hand)) {
            // 绕蟹钳自身位置翻转，避免绕手部原点旋转时钳口被甩低、脱离戟柄
            float pivotX = holdingTransform.translation().x() * sign;
            float pivotY = holdingTransform.translation().y();
            float pivotZ = holdingTransform.translation().z();
            pose.translate(pivotX, pivotY, pivotZ);
            pose.rotateDegrees(Axis.XP, 90 * sign);
            pose.translate(-pivotX, -pivotY, -pivotZ);
        }
        holdingTransform.apply(left, pose.last());
        collector.submitItem(pose, ItemDisplayContext.FIRST_PERSON_RIGHT_HAND, light, OverlayTexture.NO_OVERLAY, 0,
            new int[0], holding.quads(),
            this.offHandItem.hasFoil() ? ItemStackRenderState.FoilType.STANDARD : ItemStackRenderState.FoilType.NONE);
        pose.popPose();
        if (block) {
            pose.rotateDegrees(Axis.YP, 60 * sign);
            pose.rotateDegrees(Axis.XP, panel ? 45 : 25);
            pose.scale(0.5F, 0.5F, 0.5F);
            pose.translate(0.25F * sign, panel ? 0.2F : 0.4F, panel ? -0.35F : -0.1F);
        } else {
            pose.rotateDegrees(Axis.ZP, 5 * sign);
            pose.scale(0.75F, 0.75F, 0.75F);
            pose.translate(0, 0.45F, 0.02F);
            if (stack.getItem() instanceof MaceItem) {
                pose.rotateDegrees(Axis.YP, -10 * sign);
                pose.translate(0.08F * sign, -0.1F, 0);
            }
            if (isMaceMode(stack)) pose.translate(MACE_HOLD_X * sign, MACE_HOLD_Y, MACE_HOLD_Z);
            if (isSwordMode(stack)) pose.translate(SWORD_HOLD_X * sign, SWORD_HOLD_Y, SWORD_HOLD_Z);
            if (stack.getItem() instanceof ResonatorItem) pose.translate(0, RESONATOR_HOLD_Y, RESONATOR_HOLD_Z);
            if (isSpearLike(stack)) {
                if (isVanillaSpear(stack)) {
                    pose.translate(VANILLA_SPEAR_HOLD_X * sign, 0, 0.07F);
                } else if (isHalberdThrustMode(stack)) {
                    pose.translate(HALBERD_THRUST_HOLD_X * sign, 0, HALBERD_THRUST_HOLD_Z);
                } else {
                    pose.translate(-0.23F * sign, 0, 0.07F);
                }
            }
            if (isThrowingSpear(player, stack, hand)) pose.translate(0, THROW_HALBERD_DROP, 0);
        }
        return false;
    }

    public record HoldingModel(ItemQuads quads, ItemTransforms transforms) {
    }

    private static final class ModelState extends ItemStackRenderState {
        private final List<Object> models = new ArrayList<>();
        private boolean knownGeometry;
        private boolean threeDimensional;

        @Override
        public void clear() {
            super.clear();
            this.models.clear();
            this.knownGeometry = false;
            this.threeDimensional = false;
        }

        @Override
        public void appendModelIdentityElement(Object element) {
            this.models.add(element);
            if (!this.knownGeometry && element instanceof ProcessingModelShape shape) {
                this.knownGeometry = true;
                this.threeDimensional = shape.anvilcraft$isThreeDimensional();
            }
        }

        private boolean isThreeDimensional() {
            return !this.isEmpty() && (this.knownGeometry ? this.threeDimensional : this.usesBlockLight());
        }
    }
}
