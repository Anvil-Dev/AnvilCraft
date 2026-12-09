package dev.dubhe.anvilcraft;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.anvilcraft.lib.v2.config.ConfigManager;
import dev.anvilcraft.lib.v2.integration.IntegrationHook;
import dev.anvilcraft.lib.v2.integration.IntegrationManager;
import dev.anvilcraft.lib.v2.network.register.NetworkRegistrar;
import dev.anvilcraft.lib.v2.registrum.Registrum;
import dev.anvilcraft.lib.v2.util.Util;
import dev.dubhe.anvilcraft.api.teslatower.TeslaFilter;
import dev.dubhe.anvilcraft.config.AnvilCraftClientConfig;
import dev.dubhe.anvilcraft.config.AnvilCraftServerConfig;
import dev.dubhe.anvilcraft.data.AnvilCraftDatagen;
import dev.dubhe.anvilcraft.dfu.AnvilCraftDfu;
import dev.dubhe.anvilcraft.init.ModAttachments;
import dev.dubhe.anvilcraft.init.ModAttributes;
import dev.dubhe.anvilcraft.init.ModBiomeSources;
import dev.dubhe.anvilcraft.init.ModBlockPlacementFallbacks;
import dev.dubhe.anvilcraft.init.ModCriterionTriggers;
import dev.dubhe.anvilcraft.init.ModDataAttachments;
import dev.dubhe.anvilcraft.init.ModDensityFunctionTypes;
import dev.dubhe.anvilcraft.init.ModDispenserBehavior;
import dev.dubhe.anvilcraft.init.ModInspections;
import dev.dubhe.anvilcraft.init.ModMegastructures;
import dev.dubhe.anvilcraft.init.ModMenuTypes;
import dev.dubhe.anvilcraft.init.ModMobEffects;
import dev.dubhe.anvilcraft.init.ModParticles;
import dev.dubhe.anvilcraft.init.ModSoundEvents;
import dev.dubhe.anvilcraft.init.ModStats;
import dev.dubhe.anvilcraft.init.ModTargetPointers;
import dev.dubhe.anvilcraft.init.ModTicketTypes;
import dev.dubhe.anvilcraft.init.block.ModBlockEntities;
import dev.dubhe.anvilcraft.init.block.ModBlocks;
import dev.dubhe.anvilcraft.init.block.ModFluids;
import dev.dubhe.anvilcraft.init.command.ModCommands;
import dev.dubhe.anvilcraft.init.enchantment.ModEnchantmentEffectComponents;
import dev.dubhe.anvilcraft.init.enchantment.ModEnchantmentEffects;
import dev.dubhe.anvilcraft.init.entity.ModEntities;
import dev.dubhe.anvilcraft.init.entity.ModEntitySubPredicates;
import dev.dubhe.anvilcraft.init.entity.ModVillagers;
import dev.dubhe.anvilcraft.init.item.ModAmuletDefinitionTypes;
import dev.dubhe.anvilcraft.init.item.ModAmulets;
import dev.dubhe.anvilcraft.init.item.ModComponents;
import dev.dubhe.anvilcraft.init.item.ModConsumeEffects;
import dev.dubhe.anvilcraft.init.item.ModCustomDataComponents;
import dev.dubhe.anvilcraft.init.item.ModDataComponentPredicates;
import dev.dubhe.anvilcraft.init.item.ModFoodItems;
import dev.dubhe.anvilcraft.init.item.ModItemGroups;
import dev.dubhe.anvilcraft.init.item.ModItems;
import dev.dubhe.anvilcraft.init.loot.ModLootContextParamSets;
import dev.dubhe.anvilcraft.init.loot.ModLootItemFunctions;
import dev.dubhe.anvilcraft.init.loot.ModLootModifiers;
import dev.dubhe.anvilcraft.init.recipe.ModRecipeInits;
import dev.dubhe.anvilcraft.init.recipe.ModRecipeSerializers;
import dev.dubhe.anvilcraft.init.recipe.ModRecipeTypes;
import dev.dubhe.anvilcraft.init.recipe.ModResultModifierTypes;
import dev.dubhe.anvilcraft.init.storage.ModCategoryTypes;
import dev.dubhe.anvilcraft.item.utility.DiskItem;
import dev.dubhe.anvilcraft.mixin.invoker.BaseMappedRegistryInvoker;
import lombok.Getter;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLLoadCompleteEvent;
import net.neoforged.fml.loading.progress.StartupNotificationManager;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(AnvilCraft.MOD_ID)
public class AnvilCraft {
    public static final String NETWORK_VERSION = "3";
    public static final String MOD_ID = "anvilcraft";
    public static final String MOD_NAME = "AnvilCraft";
    public static final Logger LOGGER = LoggerFactory.getLogger(AnvilCraft.MOD_NAME);
    public static final Gson GSON = new GsonBuilder().disableHtmlEscaping().setPrettyPrinting().create();
    public static @Nullable IEventBus MOD_BUS = null;
    public static final AnvilCraftServerConfig CONFIG = ConfigManager.register(AnvilCraft.MOD_ID, AnvilCraftServerConfig::new);
    public static final AnvilCraftClientConfig CLIENT_CONFIG = ConfigManager.register(AnvilCraft.MOD_ID, AnvilCraftClientConfig::new);

    @Getter
    private static final IntegrationManager INTEGRATION_MANAGER = new IntegrationManager(AnvilCraft.MOD_ID);

    public static final Registrum REGISTRUM = Registrum.create(AnvilCraft.MOD_ID).defaultCreativeTab((ResourceKey<CreativeModeTab>) null);

    public AnvilCraft(IEventBus modEventBus, ModContainer modContainer) {
        AnvilCraft.MOD_BUS = modEventBus;
        NeoForgeMod.enableMilkFluid();
        ModAttachments.register(modEventBus);
        ModAttributes.register(modEventBus);
        ModItemGroups.register(modEventBus);
        ModBlocks.register();
        ModFluids.register(modEventBus);
        ModEntities.register();
        ModItems.register();
        ModFoodItems.register();
        ModBlockEntities.register();
        ModMenuTypes.register();
        ModMegastructures.register(modEventBus);
        ModBiomeSources.register(modEventBus);
        ModDensityFunctionTypes.register(modEventBus);
        ModTargetPointers.register(modEventBus);
        ModTicketTypes.register(modEventBus);
        ModComponents.register(modEventBus);
        ModVillagers.register(modEventBus);
        ModRecipeSerializers.register(modEventBus);
        ModRecipeTypes.register(modEventBus);
        ModDataAttachments.register(modEventBus);
        ModParticles.register(modEventBus);
        ModSoundEvents.register(modEventBus);
        ModMobEffects.register(modEventBus);
        ModInspections.initialize();
        ModDataComponentPredicates.initialize(modEventBus);

        ModCriterionTriggers.register(modEventBus);
        ModLootContextParamSets.register(modEventBus);
        ModEnchantmentEffectComponents.register(modEventBus);
        ModEnchantmentEffects.register(modEventBus);
        ModLootItemFunctions.register(modEventBus);
        ModLootModifiers.register(modEventBus);
        TeslaFilter.init();
        ModAmulets.register(modEventBus);
        ModAmuletDefinitionTypes.register(modEventBus);
        ModCategoryTypes.register(modEventBus);
        ModConsumeEffects.register(modEventBus);
        ModEntitySubPredicates.register(modEventBus);
        ModStats.register(modEventBus);
        ModDispenserBehavior.DISPENSE_BEHAVIOR_TYPES.register(modEventBus);

        // datagen
        AnvilCraftDatagen.init();

        AnvilCraft.registerEvents(modEventBus);
        StartupNotificationManager.addModMessage("[AnvilCraft] Loading Integrations");
        IntegrationHook.setModEventBus(modEventBus);
        IntegrationHook.setModContainer(modContainer);
        AnvilCraft.INTEGRATION_MANAGER.compileContent();
        AnvilCraft.INTEGRATION_MANAGER.loadAllIntegrations();
        AnvilCraftDfu.constructAndOptimize();
        ModRecipeInits.init(modEventBus);

        ModResultModifierTypes.register(modEventBus);
        ModCustomDataComponents.register(modEventBus);

        StartupNotificationManager.addModMessage("[AnvilCraft] Ciallo~");
        AnvilCraft.LOGGER.info("Ciallo～(∠・ω< )⌒★");
        AnvilCraft.LOGGER.info("let's 0721");
    }

    private static void registerEvents(IEventBus eventBus) {
        NeoForge.EVENT_BUS.addListener(AnvilCraft::registerCommand);
        NeoForge.EVENT_BUS.addListener(DiskItem::onBlockPlaced);

        eventBus.addListener(AnvilCraft::registerPayload);
        eventBus.addListener(AnvilCraft::loadComplete);
        eventBus.addListener(EventPriority.LOWEST, ModDispenserBehavior::onModifyDefaultComponents);
        eventBus.addListener(ModFluids::registerFluidInteractions);
        eventBus.addListener(ModFluids::registerVanilla);
        eventBus.addListener(ModItems::registerAliases);
    }

    public static Identifier of(String path) {
        return Identifier.fromNamespaceAndPath(AnvilCraft.MOD_ID, path);
    }

    public static Identifier advancement(String path) {
        return AnvilCraft.of("anvilcraft/" + path);
    }

    public static String recipe(String path) {
        return AnvilCraft.MOD_ID + ':' + path;
    }

    public static void registerCommand(RegisterCommandsEvent event) {
        ModCommands.register(event.getDispatcher());
    }

    public static void registerPayload(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(NETWORK_VERSION);
        NetworkRegistrar.register(registrar, AnvilCraft.MOD_ID);
    }

    public static void loadComplete(FMLLoadCompleteEvent event) {
        event.enqueueWork(() -> {
            ModBlockPlacementFallbacks.register();
            if (Util.isLoaded("apothic_enchanting")) {
                AnvilCraft.LOGGER.info(
                    "Apothic Enchanting found. Set royalAnvilBeyondMaxLevel, "
                    + "emberAnvilBeyondMaxLevel and transcendenceAnvilBeyondMaxLevel to true."
                );
                AnvilCraft.CONFIG.equipment.royalAnvilBeyondMaxLevel = true;
                AnvilCraft.CONFIG.equipment.emberAnvilBeyondMaxLevel = true;
                AnvilCraft.CONFIG.equipment.transcendenceAnvilBeyondMaxLevel = true;
            }
            Util.<BaseMappedRegistryInvoker>cast(BuiltInRegistries.DATA_COMPONENT_PREDICATE_TYPE).invokeSetSync(true);
        });
    }
}
