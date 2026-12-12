package dev.dubhe.anvilcraft.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.anvilcraft.lib.v2.integration.IntegrationHook;
import dev.anvilcraft.lib.v2.rendering.cachedber.pipeline.CachedBlockEntityRenderingPipeline;
import dev.anvilcraft.lib.v2.rendering.cachedber.renderer.CachedBlockEntityRenderDispatcher;
import dev.anvilcraft.lib.v2.rendering.foundation.FeatureRendering;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.client.building.BuildingRodPlacementAnimation;
import dev.dubhe.anvilcraft.client.init.ModCreativeVariantGroups;
import dev.dubhe.anvilcraft.client.init.ModModelLayers;
import dev.dubhe.anvilcraft.client.init.ModPostEffects;
import dev.dubhe.anvilcraft.client.init.ModRenderTypes;
import dev.dubhe.anvilcraft.client.particle.IonoCraftBackpackExhaustParticle;
import dev.dubhe.anvilcraft.client.particle.OverseerTrailParticle;
import dev.dubhe.anvilcraft.client.particle.PlasmaJetsParticle;
import dev.dubhe.anvilcraft.client.renderer.RenderState;
import dev.dubhe.anvilcraft.client.renderer.blockentity.CFARenderer;
import dev.dubhe.anvilcraft.client.renderer.item.CelestialAnvilItemExtensions;
import dev.dubhe.anvilcraft.client.renderer.item.ItemUseAnimationTransform;
import dev.dubhe.anvilcraft.client.renderer.item.decoration.TerminalInsertionDecoration;
import dev.dubhe.anvilcraft.client.renderer.item.decoration.WeatherproofChestplateDecoration;
import dev.dubhe.anvilcraft.client.renderer.laser.CachedLaserBlockEntityRenderer;
import dev.dubhe.anvilcraft.client.renderer.post.LaserBloomPostEffect;
import dev.dubhe.anvilcraft.client.support.HammerPreviewEntity;
import dev.dubhe.anvilcraft.client.support.HammerPreviewState;
import dev.dubhe.anvilcraft.client.support.InspectionSupport;
import dev.dubhe.anvilcraft.client.support.PillSelectorSupport;
import dev.dubhe.anvilcraft.client.support.StorageStructurePreview;
import dev.dubhe.anvilcraft.config.AnvilCraftClientConfig;
import dev.dubhe.anvilcraft.init.ModParticles;
import dev.dubhe.anvilcraft.init.block.ModBlockEntities;
import dev.dubhe.anvilcraft.init.block.ModBlocks;
import dev.dubhe.anvilcraft.init.block.ModFluids;
import dev.dubhe.anvilcraft.init.item.ModItems;
import dev.dubhe.anvilcraft.item.armor.EquipmentArmorItem;
import dev.dubhe.anvilcraft.item.armor.IonoCraftBackpackItem;
import dev.dubhe.anvilcraft.item.tool.HeavyHalberdItem;
import dev.dubhe.anvilcraft.item.tool.HeavyHalberdMode;
import dev.dubhe.anvilcraft.item.tool.ResonatorItem;
import dev.dubhe.anvilcraft.item.weapon.AnvilRailgunItem;
import dev.dubhe.anvilcraft.item.weapon.LaserGunItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.particle.FlyTowardsPositionParticle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleResources;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterItemDecorationsEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

@Mod(value = AnvilCraft.MOD_ID, dist = Dist.CLIENT)
@EventBusSubscriber(modid = AnvilCraft.MOD_ID, value = Dist.CLIENT)
public class AnvilCraftClient {
    public static IEventBus modEventBus = null;
    public static ModContainer modContainer = null;
    public static final AnvilCraftClientConfig CONFIG = AnvilCraft.CLIENT_CONFIG;
    public static PillSelectorSupport pillSelectorSupport = PillSelectorSupport.INSTANCE;

    public AnvilCraftClient(IEventBus modBus, ModContainer container) {
        AnvilCraftClient.modEventBus = modBus;
        AnvilCraftClient.modContainer = container;
        InspectionSupport.initializeClient();

        IntegrationHook.setModEventBus(modBus);
        IntegrationHook.setModContainer(container);
        AnvilCraft.getINTEGRATION_MANAGER().loadAllClientIntegrations();
    }

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        ModCreativeVariantGroups.register();
        event.enqueueWork(() -> {
            StorageStructurePreview.register();
            CachedBlockEntityRenderDispatcher.INSTANCE.registerExtractionExclusion(
                AnvilCraft.of("placement_preview"),
                entity -> !HammerPreviewEntity.isExtracting() && (BuildingRodPlacementAnimation.hidesBlock(entity.getBlockPos())
                    || HammerPreviewState.hidesBlockEntity(entity))
            );
            CachedBlockEntityRenderingPipeline.registerBloomTarget(
                ModRenderTypes.LASER_TRANSLUCENT_BLOOM, LaserBloomPostEffect::lineTarget
            );
            CachedBlockEntityRenderDispatcher.INSTANCE.registerRenderer(
                ModBlockEntities.CREATIVE_LASER.get(),
                new CachedLaserBlockEntityRenderer<>()
            );
            CachedBlockEntityRenderDispatcher.INSTANCE.registerRenderer(
                ModBlockEntities.RUBY_LASER.get(),
                new CachedLaserBlockEntityRenderer<>()
            );
            CachedBlockEntityRenderDispatcher.INSTANCE.registerRenderer(
                ModBlockEntities.RUBY_PRISM.get(),
                new CachedLaserBlockEntityRenderer<>()
            );
            CachedBlockEntityRenderDispatcher.INSTANCE.registerRenderer(
                ModBlockEntities.CELESTIAL_FORGING_ANVIL_LASER_INTERFACE.get(),
                new CachedLaserBlockEntityRenderer<>()
            );
            CachedBlockEntityRenderDispatcher.INSTANCE.registerRenderer(
                ModBlockEntities.CELESTIAL_FORGING_ANVIL_PORTAL.get(),
                new CachedLaserBlockEntityRenderer<>()
            );
            CachedBlockEntityRenderDispatcher.INSTANCE.registerRenderer(
                ModBlockEntities.LARGE_LASER.get(),
                new CachedLaserBlockEntityRenderer<>()
            );
            CachedBlockEntityRenderDispatcher.INSTANCE.registerRenderer(
                ModBlockEntities.LENS.get(),
                new CachedLaserBlockEntityRenderer<>()
            );
        });
    }

    @SubscribeEvent
    public static void registerClientExtensions(RegisterClientExtensionsEvent e) {
        e.registerItem(new CelestialAnvilItemExtensions(),
            ModBlocks.CELESTIAL_FORGING_ANVIL.asItem());
        ModFluids.onRegisterFluidType(e);
        ItemExtensionImpl itemExtensionInstance = new ItemExtensionImpl();
        e.registerItem(itemExtensionInstance, ModItems.IONOCRAFT_BACKPACK, ModItems.BREATHING_HELMET,
            ModItems.WEATHERPROOF_SPACESUIT_HELMET, ModItems.BUFFER_BOOTS, ModItems.WEATHERPROOF_SPACESUIT_BOOTS,
            ModItems.POCKETS_LEGGINGS, ModItems.WEATHERPROOF_SPACESUIT_LEGGINGS, ModItems.WEATHERPROOF_SPACESUIT_CHESTPLATE);
        e.registerItem(
            new EnergyWeaponExtensionImpl(),
            ModItems.ANVIL_RAILGUN,
            ModItems.CORRUPTED_BEACON_ACTIVATOR,
            ModItems.TESLA_GUN,
            ModItems.LASER_GUN
        );
        e.registerItem(
            new HeavyHalberdExtensionImpl(),
            ModItems.FROST_METAL_HEAVY_HALBERD,
            ModItems.EMBER_METAL_HEAVY_HALBERD,
            ModItems.TRANSCENDENCE_HEAVY_HALBERD
        );
        e.registerItem(new ResonatorExtensionImpl(),
            ModItems.TRANSCENDENCE_RESONATOR, ModItems.EMBER_METAL_RESONATOR, ModItems.FROST_METAL_RESONATOR);
    }

    @SubscribeEvent
    public static void registerCustomItemDecorations(RegisterItemDecorationsEvent e) {
        e.register(ModItems.WEATHERPROOF_SPACESUIT_CHESTPLATE.get(),
            new WeatherproofChestplateDecoration());
        var terminal = new TerminalInsertionDecoration();
        e.register(ModItems.LOCAL_TERMINAL, terminal);
        e.register(ModItems.SHULKER_TERMINAL, terminal);
        e.register(ModItems.HYPERDIMENSION_TERMINAL, terminal);
    }

    // 引力透镜需要同时扭曲光源和泛光，否则弯曲的光束旁会留下未变形的光晕。
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void on(RenderLevelStageEvent.AfterLevel event) {
        if (!RenderState.isLensEffectEnabled()) {
            return;
        }
        RenderTarget mainTarget = Minecraft.getInstance().gameRenderer.mainRenderTarget();
        if (ModPostEffects.getGravitationalLensPostEffect() == null) {
            return;
        }
        ModPostEffects.getGravitationalLensPostEffect().process(
            mainTarget.getColorTextureView(),
            mainTarget,
            mainTarget.width,
            mainTarget.height,
            event.getLevelRenderState()
        );
    }

    @SubscribeEvent
    public static void renderDeferredBeams(RenderLevelStageEvent.AfterLevel event) {
        if (!CFARenderer.hasDeferredTractorBeams()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        SubmitNodeStorage storage = new SubmitNodeStorage();
        var modelView = RenderSystem.getModelViewStack();
        modelView.pushMatrix().mul(event.getModelViewMatrix());
        try {
            CFARenderer.renderDeferredTractorBeams(
                new PoseStack(),
                storage,
                event.getLevelRenderState().cameraRenderState.pos
            );
            FeatureRendering.draw(
                mc.gameRenderer.featureRenderDispatcher(),
                storage,
                mc.gameRenderer.mainRenderTarget()
            );
        } finally {
            modelView.popMatrix();
        }
    }

    @SubscribeEvent
    public static void registerParticleProviders(RegisterEvent e) {
        e.register(ClientRegistries.PARTICLE_PROVIDER, helper -> {
            registerSpriteParticle(helper, ModParticles.PLASMA_JETS.get(), PlasmaJetsParticle.Provider::new);
            registerSpriteParticle(helper, ModParticles.ANVILON_ENERGY.get(), FlyTowardsPositionParticle.EnchantProvider::new);
            registerSpriteParticle(helper, ModParticles.ANVILON_MASS.get(), FlyTowardsPositionParticle.EnchantProvider::new);
            registerSpriteParticle(helper, ModParticles.ANVILON_SPACE.get(), FlyTowardsPositionParticle.EnchantProvider::new);
            registerSpriteParticle(helper, ModParticles.ANVILON_TIME.get(), FlyTowardsPositionParticle.EnchantProvider::new);
            registerSpriteParticle(
                helper,
                ModParticles.IONOCRAFT_BACKPACK_EXHAUST.get(),
                IonoCraftBackpackExhaustParticle.Provider::new
            );
            registerSpriteParticle(helper, ModParticles.OVERSEER_TRAIL.get(), OverseerTrailParticle.Provider::new);
        });
    }

    private static <T extends ParticleOptions> void registerSpriteParticle(
        RegisterEvent.RegisterHelper<ParticleProvider<?>> helper,
        ParticleType<T> type,
        ParticleResources.SpriteParticleRegistration<T> factory
    ) {
        helper.register(
            Objects.requireNonNull(BuiltInRegistries.PARTICLE_TYPE.getKey(type)),
            ParticleResources.instantiateSpriteParticleRegistration(type, factory)
        );
    }

    public static class ItemExtensionImpl implements IClientItemExtensions {
        @Override
        public Model<?> getHumanoidArmorModel(
            ItemStack itemStack, EquipmentClientInfo.LayerType layerType, Model original
        ) {
            if (itemStack.getItem() instanceof EquipmentArmorItem equipment) {
                return switch (equipment.getEquipmentSlot()) {
                    case CHEST -> ModModelLayers.getEquipmentChestModel(original);
                    case FEET -> ModModelLayers.getEquipmentBootsModel(original);
                    case LEGS -> ModModelLayers.getEquipmentLeggingsModel(original);
                    default -> ModModelLayers.getEquipmentHelmetModel(original);
                };
            }
            if (itemStack.is(ModItems.IONOCRAFT_BACKPACK)) {
                return Objects.requireNonNull(ModModelLayers.getIonocraftBackpackModel());
            }
            return IClientItemExtensions.super.getHumanoidArmorModel(itemStack, layerType, original);
        }

        @Override
        public @Nullable Identifier getArmorTexture(
            ItemStack itemStack,
            EquipmentClientInfo.LayerType type,
            EquipmentClientInfo.Layer layer,
            Identifier defaultId
        ) {
            if (itemStack.getItem() instanceof IonoCraftBackpackItem backpack) return backpack.getArmorTexture(itemStack, false);
            if (itemStack.getItem() instanceof EquipmentArmorItem armor) return armor.getArmorTexture();
            return IClientItemExtensions.super.getArmorTexture(itemStack, type, layer, defaultId);
        }
    }

    public static class EnergyWeaponExtensionImpl implements IClientItemExtensions {
        @Override
        public HumanoidModel.@Nullable ArmPose getArmPose(
            LivingEntity entity,
            InteractionHand hand,
            ItemStack stack
        ) {
            if (!entity.isUsingItem() || entity.getUseItem().getItem() != stack.getItem()) return null;
            if (stack.getItem() instanceof AnvilRailgunItem || stack.getItem() instanceof LaserGunItem) {
                return HumanoidModel.ArmPose.BOW_AND_ARROW;
            }
            return HumanoidModel.ArmPose.CROSSBOW_HOLD;
        }
    }

    public static class HeavyHalberdExtensionImpl implements IClientItemExtensions {
        @Override
        public HumanoidModel.@Nullable ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
            if (entity.getUsedItemHand() == hand && entity.getUseItemRemainingTicks() > 0) {
                return null;
            }
            return HeavyHalberdItem.getMode(stack) == HeavyHalberdMode.SPEAR
                ? HumanoidModel.ArmPose.SPEAR : HumanoidModel.ArmPose.ITEM;
        }

        @Override
        public boolean applyCustomHandTransform(
            PoseStack poseStack,
            PlayerRenderState player,
            HumanoidArm arm,
            ItemStack stack,
            float partialTick,
            float equipProgress,
            float swingProgress
        ) {
            if (!(stack.getItem() instanceof HeavyHalberdItem)
                || HeavyHalberdItem.getMode(stack) != HeavyHalberdMode.SWORD) {
                return false;
            }
            return ItemUseAnimationTransform.applySwordBlock(poseStack, player, arm, equipProgress);
        }
    }

    public static class ResonatorExtensionImpl implements IClientItemExtensions {
        @Override
        public boolean applyCustomHandTransform(
            PoseStack poseStack,
            PlayerRenderState player,
            HumanoidArm arm,
            ItemStack stack,
            float partialTick,
            float equipProgress,
            float swingProgress
        ) {
            return ItemUseAnimationTransform.applyCrossbowCharge(
                poseStack,
                player,
                arm,
                stack,
                partialTick,
                equipProgress,
                ((ResonatorItem) stack.getItem()).resonanceMiningTicks()
            );
        }
    }
}
