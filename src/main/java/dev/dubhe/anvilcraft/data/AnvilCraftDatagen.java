package dev.dubhe.anvilcraft.data;

import dev.anvilcraft.lib.v2.integration.IntegrationHook;
import dev.anvilcraft.lib.v2.multiblock.init.LibRegistries;
import dev.anvilcraft.lib.v2.registrum.providers.ProviderType;
import dev.anvilcraft.lib.v2.registrum.providers.RegistrumDatapackProvider;
import dev.anvilcraft.lib.v2.registrum.providers.RegistrumReloadableDatapackProvider;
import dev.anvilcraft.lib.v2.registrum.providers.generators.RegistrumRecipeProvider;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.data.advancement.ModAdvancementsHandler;
import dev.dubhe.anvilcraft.data.lang.LangHandler;
import dev.dubhe.anvilcraft.data.provider.ModBlockPlacementRuleProvider;
import dev.dubhe.anvilcraft.data.provider.ModDataMapProvider;
import dev.dubhe.anvilcraft.data.provider.ModLootModifierProvider;
import dev.dubhe.anvilcraft.data.provider.ModLootTableProvider;
import dev.dubhe.anvilcraft.data.provider.ModParticleDescriptionProvider;
import dev.dubhe.anvilcraft.data.provider.ModSoundDefinitionsProvider;
import dev.dubhe.anvilcraft.data.recipe.RecipeHandler;
import dev.dubhe.anvilcraft.data.tags.TagsHandler;
import dev.dubhe.anvilcraft.init.block.ModBlockSoundSets;
import dev.dubhe.anvilcraft.init.block.ModMultiblockDefinitions;
import dev.dubhe.anvilcraft.init.enchantment.ModEnchantments;
import dev.dubhe.anvilcraft.init.entity.ModDamageTypes;
import dev.dubhe.anvilcraft.init.entity.ModTradeSets;
import dev.dubhe.anvilcraft.init.entity.ModVillagerTrades;
import dev.dubhe.anvilcraft.init.item.ModAmuletDefinitions;
import dev.dubhe.anvilcraft.init.recipe.ModMathFunctions;
import dev.dubhe.anvilcraft.init.registry.ModRegistryKeys;
import dev.dubhe.anvilcraft.init.storage.ModCategories;
import net.minecraft.advancements.predicates.ItemPredicate;
import net.minecraft.advancements.triggers.Criterion;
import net.minecraft.advancements.triggers.InventoryChangeTrigger;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Util;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.data.event.GatherDataEvent;

import java.util.concurrent.CompletableFuture;

import static dev.dubhe.anvilcraft.AnvilCraft.REGISTRUM;

@EventBusSubscriber(modid = AnvilCraft.MOD_ID)
public class AnvilCraftDatagen {
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void gatherData(GatherDataEvent.Client event) {
        CompletableFuture<HolderLookup.Provider> worldLookup = REGISTRUM.getDataProvider(ProviderType.DYNAMIC)
            .map(RegistrumDatapackProvider::getFilledProvider)
            .orElseGet(() -> CompletableFuture.supplyAsync(VanillaRegistries::createWorldLookup, Util.backgroundExecutor()));
        CompletableFuture<HolderLookup.Provider> reloadableLookup = REGISTRUM.getDataProvider(ProviderType.RELOADABLE_DYNAMIC)
            .map(RegistrumReloadableDatapackProvider::getFilledProvider)
            .orElseGet(event::registries);

        event.addProvider(ModParticleDescriptionProvider::new);
        event.addProvider(ModSoundDefinitionsProvider::new);
        event.addProvider(output -> ModLootTableProvider.create(output, worldLookup, reloadableLookup));
        event.addProvider(output -> new ModLootModifierProvider(output, reloadableLookup));
        event.addProvider(ModBlockPlacementRuleProvider::new);
        event.addProvider(ModDataMapProvider::new);

        IntegrationHook.setEvent(event);
        AnvilCraft.getINTEGRATION_MANAGER().loadAllClientDataIntegrations();
    }

    @SubscribeEvent
    public static void gatherData(GatherDataEvent.Server event) {
        CompletableFuture<HolderLookup.Provider> worldLookup = CompletableFuture.supplyAsync(
            VanillaRegistries::createWorldLookup,
            Util.backgroundExecutor()
        );
        CompletableFuture<HolderLookup.Provider> lookupProvider = event.registries();

        event.addProvider(output -> ModLootTableProvider.create(output, worldLookup, lookupProvider));
        event.addProvider(output -> new ModLootModifierProvider(output, lookupProvider));
        event.addProvider(ModBlockPlacementRuleProvider::new);
        event.addProvider(ModDataMapProvider::new);

        IntegrationHook.setEvent(event);
        AnvilCraft.getINTEGRATION_MANAGER().loadAllServerDataIntegrations();
    }

    /// 初始化生成器
    public static void init() {
        var genInit = REGISTRUM.getDataGenInitializer();
        genInit.add(Registries.BLOCK_SOUND_SET, ModBlockSoundSets::bootstrap);
        genInit.add(Registries.ENCHANTMENT, ModEnchantments::bootstrap);
        genInit.add(Registries.DAMAGE_TYPE, ModDamageTypes::bootstrap);
        genInit.add(Registries.VILLAGER_TRADE, ModVillagerTrades::bootstrap);
        genInit.add(Registries.TRADE_SET, ModTradeSets::bootstrap);
        genInit.add(LibRegistries.DEFINITIONS_KEY, ModMultiblockDefinitions::bootstrap);
        genInit.add(dev.anvilcraft.lib.v2.math.init.LibRegistries.FUNCTION_KEY, ModMathFunctions::bootstrap);
        genInit.add(ModRegistryKeys.AMULET_DEF, ModAmuletDefinitions::bootstrap);
        genInit.add(ModRegistryKeys.CATEGORY, ModCategories::bootstrap);

        REGISTRUM.addDataGenerator(ProviderType.ITEM_TAGS, TagsHandler::initItem);
        REGISTRUM.addDataGenerator(ProviderType.BLOCK_TAGS, TagsHandler::initBlock);
        REGISTRUM.addDataGenerator(ProviderType.FLUID_TAGS, TagsHandler::initFluid);
        REGISTRUM.addDataGenerator(ProviderType.ENCHANTMENT_TAGS, TagsHandler::initEnchantment);
        REGISTRUM.addDataGenerator(ProviderType.DAMAGE_TYPE_TAGS, TagsHandler::initDamageType);
        REGISTRUM.addDataGenerator(ProviderType.ENTITY_TAGS, TagsHandler::initEntityType);
        REGISTRUM.addDataGenerator(ProviderType.LANG, LangHandler::init);
        REGISTRUM.addDataGenerator(ProviderType.RECIPE, RecipeHandler::init);
        REGISTRUM.addDataGenerator(ProviderType.ADVANCEMENT, ModAdvancementsHandler::init);
        REGISTRUM.addDataGenerator(
            ProviderType.registerDynamicTag("tags/point_of_interest_type", "poi_type", Registries.POINT_OF_INTEREST_TYPE),
            TagsHandler::initPoiType
        );
        var villagerTradeTags = ProviderType.registerDynamicTag("tags/villager_trade", "villager_trade", Registries.VILLAGER_TRADE);
        genInit.addDependency(villagerTradeTags, ProviderType.DYNAMIC);
        REGISTRUM.addDataGenerator(villagerTradeTags, TagsHandler::initVillagerTrade);
    }

    public static Criterion<InventoryChangeTrigger.TriggerInstance> has(HolderGetter<Item> lookup, ItemLike itemLike) {
        return RegistrumRecipeProvider.inventoryTrigger(ItemPredicate.Builder.item().of(lookup, itemLike));
    }

    public static Criterion<InventoryChangeTrigger.TriggerInstance> has(HolderGetter<Item> lookup, TagKey<Item> tag) {
        return RegistrumRecipeProvider.inventoryTrigger(ItemPredicate.Builder.item().of(lookup, tag));
    }

    public static String hasItem(TagKey<Item> item) {
        return "has_" + item.location().getPath();
    }

    public static String hasItem(ItemLike item) {
        return "has_" + BuiltInRegistries.ITEM.getKey(item.asItem()).getPath();
    }
}
