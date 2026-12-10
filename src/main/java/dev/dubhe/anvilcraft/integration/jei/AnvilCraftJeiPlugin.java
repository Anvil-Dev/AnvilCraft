package dev.dubhe.anvilcraft.integration.jei;

import com.google.common.collect.ImmutableList;
import dev.anvilcraft.lib.v2.util.Lazy;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.client.gui.screen.BaseChuteScreen;
import dev.dubhe.anvilcraft.client.gui.screen.BatchCrafterScreen;
import dev.dubhe.anvilcraft.client.gui.screen.BatchCutterScreen;
import dev.dubhe.anvilcraft.client.gui.screen.ControlValveScreen;
import dev.dubhe.anvilcraft.client.gui.screen.FilterScreen;
import dev.dubhe.anvilcraft.client.gui.screen.ItemCollectorScreen;
import dev.dubhe.anvilcraft.client.gui.screen.ItemDetectorScreen;
import dev.dubhe.anvilcraft.client.gui.screen.JewelCraftingScreen;
import dev.dubhe.anvilcraft.client.gui.screen.StorageScreen;
import dev.dubhe.anvilcraft.client.gui.screen.StructureScannerScreen;
import dev.dubhe.anvilcraft.client.gui.screen.TradingStationScreen;
import dev.dubhe.anvilcraft.client.gui.screen.TranscendenceSmithingScreen;
import dev.dubhe.anvilcraft.init.block.ModBlocks;
import dev.dubhe.anvilcraft.init.item.ModItems;
import dev.dubhe.anvilcraft.integration.jei.category.AnvilCollisionCraftCategory;
import dev.dubhe.anvilcraft.integration.jei.category.AnvilonIrradiationCategory;
import dev.dubhe.anvilcraft.integration.jei.category.BeaconConversionCategory;
import dev.dubhe.anvilcraft.integration.jei.category.BreakDropCategory;
import dev.dubhe.anvilcraft.integration.jei.category.ChargerChargingCategory;
import dev.dubhe.anvilcraft.integration.jei.category.DecayCategory;
import dev.dubhe.anvilcraft.integration.jei.category.EnergyWeaponCategory;
import dev.dubhe.anvilcraft.integration.jei.category.FluidReactionCategory;
import dev.dubhe.anvilcraft.integration.jei.category.FrostSmithingCategory;
import dev.dubhe.anvilcraft.integration.jei.category.JewelCraftingCategory;
import dev.dubhe.anvilcraft.integration.jei.category.MineralFountainCategory;
import dev.dubhe.anvilcraft.integration.jei.category.MobTransformCategory;
import dev.dubhe.anvilcraft.integration.jei.category.MultipleToOneSmithingCategory;
import dev.dubhe.anvilcraft.integration.jei.category.PortalConversionCategory;
import dev.dubhe.anvilcraft.integration.jei.category.ProceduralProcessCategory;
import dev.dubhe.anvilcraft.integration.jei.category.SolidLiquidCategory;
import dev.dubhe.anvilcraft.integration.jei.category.UseItemOnBlockCategory;
import dev.dubhe.anvilcraft.integration.jei.category.anvil.BlockCompressCategory;
import dev.dubhe.anvilcraft.integration.jei.category.anvil.BlockCrushCategory;
import dev.dubhe.anvilcraft.integration.jei.category.anvil.BlockSmearCategory;
import dev.dubhe.anvilcraft.integration.jei.category.anvil.ItemCompressCategory;
import dev.dubhe.anvilcraft.integration.jei.category.anvil.ItemCrushCategory;
import dev.dubhe.anvilcraft.integration.jei.category.anvil.ItemInjectCategory;
import dev.dubhe.anvilcraft.integration.jei.category.anvil.MassInjectCategory;
import dev.dubhe.anvilcraft.integration.jei.category.anvil.MeshRecipeCategory;
import dev.dubhe.anvilcraft.integration.jei.category.anvil.SqueezingCategory;
import dev.dubhe.anvilcraft.integration.jei.category.anvil.StampingCategory;
import dev.dubhe.anvilcraft.integration.jei.category.anvil.UnpackCategory;
import dev.dubhe.anvilcraft.integration.jei.category.anvil.liquid.AbstractLiquidCategory;
import dev.dubhe.anvilcraft.integration.jei.category.anvil.liquid.FastCookingCategory;
import dev.dubhe.anvilcraft.integration.jei.category.anvil.liquid.NeutronIrradiationCategory;
import dev.dubhe.anvilcraft.integration.jei.category.anvil.liquid.SuperHeatingCategory;
import dev.dubhe.anvilcraft.integration.jei.category.anvil.liquid.TimeWarpCategory;
import dev.dubhe.anvilcraft.integration.jei.category.extension.CanningFoodExtension;
import dev.dubhe.anvilcraft.integration.jei.category.extension.PillRecipeExtension;
import dev.dubhe.anvilcraft.integration.jei.category.multiblock.MultiBlock4DCategory;
import dev.dubhe.anvilcraft.integration.jei.category.multiblock.MultiBlockConversionCategory;
import dev.dubhe.anvilcraft.integration.jei.category.multiblock.MultiBlockCraftingCategory;
import dev.dubhe.anvilcraft.integration.jei.handlers.GhostIngredientHandler;
import dev.dubhe.anvilcraft.integration.jei.handlers.SmithingTemplateGhostHandler;
import dev.dubhe.anvilcraft.integration.jei.recipe.AnvilonIrradiationRecipe;
import dev.dubhe.anvilcraft.integration.jei.recipe.BeaconConversionRecipe;
import dev.dubhe.anvilcraft.integration.jei.recipe.BreakDropRecipe;
import dev.dubhe.anvilcraft.integration.jei.recipe.DecayRecipe;
import dev.dubhe.anvilcraft.integration.jei.recipe.MeshRecipeGroup;
import dev.dubhe.anvilcraft.integration.jei.recipe.MineralFountainJeiRecipe;
import dev.dubhe.anvilcraft.integration.jei.recipe.MobTransformJeiRecipe;
import dev.dubhe.anvilcraft.integration.jei.recipe.UseItemOnBlockRecipe;
import dev.dubhe.anvilcraft.integration.jei.transfer.SmithingRecipeTransferHandler;
import dev.dubhe.anvilcraft.integration.jei.transfer.StructureScannerRecipeTransferHandler;
import dev.dubhe.anvilcraft.integration.jei.util.PocketGuiHandler;
import dev.dubhe.anvilcraft.recipe.CanningFoodRecipe;
import dev.dubhe.anvilcraft.recipe.ChargerChargingRecipe;
import dev.dubhe.anvilcraft.recipe.EnergyWeaponMakeRecipe;
import dev.dubhe.anvilcraft.recipe.FluidMixingRecipe;
import dev.dubhe.anvilcraft.recipe.JewelCraftingRecipe;
import dev.dubhe.anvilcraft.recipe.PillRecipe;
import dev.dubhe.anvilcraft.recipe.PortalConversionRecipe;
import dev.dubhe.anvilcraft.recipe.anvil.MassInjectRecipe;
import dev.dubhe.anvilcraft.recipe.anvil.collision.AnvilCollisionCraftRecipe;
import dev.dubhe.anvilcraft.recipe.anvil.procedural.ProceduralProcessRecipe;
import dev.dubhe.anvilcraft.recipe.anvil.wrap.BaseStampingRecipe;
import dev.dubhe.anvilcraft.recipe.anvil.wrap.BlockCompressRecipe;
import dev.dubhe.anvilcraft.recipe.anvil.wrap.BlockCrushRecipe;
import dev.dubhe.anvilcraft.recipe.anvil.wrap.BlockSmearRecipe;
import dev.dubhe.anvilcraft.recipe.anvil.wrap.FastCookingRecipe;
import dev.dubhe.anvilcraft.recipe.anvil.wrap.ItemCompressRecipe;
import dev.dubhe.anvilcraft.recipe.anvil.wrap.ItemCrushRecipe;
import dev.dubhe.anvilcraft.recipe.anvil.wrap.ItemInjectRecipe;
import dev.dubhe.anvilcraft.recipe.anvil.wrap.NeutronIrradiationRecipe;
import dev.dubhe.anvilcraft.recipe.anvil.wrap.SqueezingRecipe;
import dev.dubhe.anvilcraft.recipe.anvil.wrap.SuperHeatingRecipe;
import dev.dubhe.anvilcraft.recipe.anvil.wrap.TimeWarpRecipe;
import dev.dubhe.anvilcraft.recipe.anvil.wrap.UnpackRecipe;
import dev.dubhe.anvilcraft.recipe.multiblock.Multiblock4DRecipe;
import dev.dubhe.anvilcraft.recipe.multiblock.MultiblockConversionRecipe;
import dev.dubhe.anvilcraft.recipe.multiblock.MultiblockRecipe;
import dev.dubhe.anvilcraft.recipe.multiple.BaseMultipleToOneSmithingRecipe;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.gui.builder.IClickableIngredientFactory;
import mezz.jei.api.gui.handlers.IGlobalGuiHandler;
import mezz.jei.api.gui.handlers.IGuiProperties;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.helpers.IJeiHelpers;
import mezz.jei.api.recipe.types.IRecipeHolderType;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import mezz.jei.api.registration.IVanillaCategoryExtensionRegistration;
import mezz.jei.api.runtime.IClickableIngredient;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.ItemLike;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@JeiPlugin
public class AnvilCraftJeiPlugin implements IModPlugin {
    public static final Lazy<ImmutableList<ItemLike>> ANVIL_PROCESSING_CATALYSTS = new Lazy<>(() -> ImmutableList.of(
        Items.ANVIL,
        ModBlocks.ROYAL_ANVIL,
        ModBlocks.EMBER_ANVIL,
        ModBlocks.FROST_ANVIL,
        ModBlocks.TRANSCENDENCE_ANVIL,
        ModBlocks.SPECTRAL_ANVIL,
        ModBlocks.GIANT_ANVIL,
        ModItems.ANVIL_HAMMER,
        ModItems.ROYAL_ANVIL_HAMMER,
        ModItems.EMBER_ANVIL_HAMMER,
        ModItems.TRANSCENDENCE_ANVIL_HAMMER
    ));
    public static final ImmutableList<ItemLike> CAULDRON_CATALYSTS = ImmutableList.of(
        Items.CAULDRON,
        ModBlocks.FISH_TANK,
        ModBlocks.LARGE_CAULDRON
    );

    public static final IRecipeType<MeshRecipeGroup> MESH = createRecipeType("mesh", MeshRecipeGroup.class);
    public static final IRecipeType<BeaconConversionRecipe> BEACON_CONVERSION =
        createRecipeType("beacon_conversion", BeaconConversionRecipe.class);
    public static final IRecipeType<AnvilonIrradiationRecipe> ANVILON_IRRADIATION =
        createRecipeType("anvilon_irradiation", AnvilonIrradiationRecipe.class);
    public static final IRecipeType<BreakDropRecipe> BREAK_DROP =
        createRecipeType("break_drop", BreakDropRecipe.class);
    public static final IRecipeType<UseItemOnBlockRecipe> USE_ITEM_ON_BLOCK =
        createRecipeType("use_item_on_block", UseItemOnBlockRecipe.class);
    public static final IRecipeType<DecayRecipe> DECAY = createRecipeType("decay", DecayRecipe.class);

    public static final IRecipeHolderType<BlockCompressRecipe> BLOCK_COMPRESS = createHolderType("block_compress");
    public static final IRecipeHolderType<BlockCrushRecipe> BLOCK_CRUSH = createHolderType("block_crush");
    public static final IRecipeHolderType<BlockSmearRecipe> BLOCK_SMEAR = createHolderType("block_smear");
    public static final IRecipeHolderType<ItemCrushRecipe> ITEM_CRUSH = createHolderType("item_crush");
    public static final IRecipeHolderType<ItemInjectRecipe> ITEM_INJECT = createHolderType("item_inject");
    public static final IRecipeHolderType<MassInjectRecipe> MASS_INJECT = createHolderType("mass_inject");
    public static final IRecipeHolderType<ItemCompressRecipe> ITEM_COMPRESS = createHolderType("item_compress");
    public static final IRecipeHolderType<UnpackRecipe> UNPACK = createHolderType("unpack");
    public static final IRecipeHolderType<FastCookingRecipe> FAST_COOKING = createHolderType("fast_cooking");
    public static final IRecipeHolderType<BaseStampingRecipe<?>> STAMPING = createHolderType("stamping");
    public static final IRecipeHolderType<SuperHeatingRecipe> SUPER_HEATING = createHolderType("super_heating");
    public static final IRecipeHolderType<SqueezingRecipe> SQUEEZING = createHolderType("squeezing");
    public static final IRecipeHolderType<FluidMixingRecipe> SOLID_LIQUID = createHolderType("solid_liquid");
    public static final IRecipeHolderType<FluidMixingRecipe> FLUID_REACTION = createHolderType("fluid_reaction");
    public static final IRecipeHolderType<TimeWarpRecipe> TIME_WARP = createHolderType("time_warp");
    public static final IRecipeHolderType<NeutronIrradiationRecipe> NEUTRON_IRRADIATION = createHolderType("neutron_irradiation");

    public static final IRecipeHolderType<Multiblock4DRecipe> MULTIBLOCK_4D = createHolderType("4d_multiblock");
    public static final IRecipeHolderType<MultiblockRecipe> MULTIBLOCK_CRAFTING = createHolderType("multiblock");
    public static final IRecipeHolderType<MultiblockConversionRecipe> MULTIBLOCK_CONVERSION = createHolderType("multiblock_conversion");

    public static final IRecipeHolderType<JewelCraftingRecipe> JEWEL_CRAFTING = createHolderType("jewel_crafting");
    public static final IRecipeHolderType<ChargerChargingRecipe> CHARGER_CHARGING = createHolderType("charger_charging");
    public static final IRecipeHolderType<BaseMultipleToOneSmithingRecipe> MULTIPLE_TO_ONE_SMITHING = createHolderType(
        "multiple_to_one_smithing"
    );
    public static final IRecipeType<FrostSmithingCategory.Display> FROST_SMITHING
        = createRecipeType("frost_smithing", FrostSmithingCategory.Display.class);
    public static final IRecipeHolderType<PortalConversionRecipe> PORTAL_CONVERSION = createHolderType("portal_conversion");

    public static final IRecipeType<MobTransformJeiRecipe> MOB_TRANSFORM =
        createRecipeType("mob_transform", MobTransformJeiRecipe.class);

    public static final IRecipeHolderType<AnvilCollisionCraftRecipe> ANVIL_COLLISION = createHolderType("anvil_collision");
    public static final IRecipeHolderType<ProceduralProcessRecipe> PROCEDURAL_PROCESS = createHolderType("procedural_process");
    public static final IRecipeHolderType<EnergyWeaponMakeRecipe> ENERGY_WEAPON = createHolderType("energy_weapon");
    public static final IRecipeType<MineralFountainJeiRecipe> MINERAL_FOUNTAIN =
        createRecipeType("mineral_fountain", MineralFountainJeiRecipe.class);

    private final List<AbstractLiquidCategory<?>> liquidCategories = new ArrayList<>();

    @Override
    public Identifier getPluginUid() {
        return AnvilCraft.of("jei_plugin");
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        MeshRecipeCategory.registerRecipes(registration);
        BlockCompressCategory.registerRecipes(registration);
        BlockCrushCategory.registerRecipes(registration);
        BlockSmearCategory.registerRecipes(registration);
        ItemCrushCategory.registerRecipes(registration);
        SqueezingCategory.registerRecipes(registration);
        ItemInjectCategory.registerRecipes(registration);
        MassInjectCategory.registerRecipes(registration);
        ItemCompressCategory.registerRecipes(registration);
        UnpackCategory.registerRecipes(registration);
        FastCookingCategory.registerRecipes(registration);
        StampingCategory.registerRecipes(registration);
        SuperHeatingCategory.registerRecipes(registration);
        SolidLiquidCategory.registerRecipes(registration);
        FluidReactionCategory.registerRecipes(registration);
        TimeWarpCategory.registerRecipes(registration);
        NeutronIrradiationCategory.registerRecipes(registration);
        MultiBlockCraftingCategory.registerRecipes(registration);
        MultiBlock4DCategory.registerRecipes(registration);
        MultiBlockConversionCategory.registerRecipes(registration);
        JewelCraftingCategory.registerRecipes(registration);
        PortalConversionCategory.registerRecipes(registration);
        BeaconConversionCategory.registerRecipes(registration);
        AnvilonIrradiationCategory.registerRecipes(registration);
        BreakDropCategory.registerRecipes(registration);
        UseItemOnBlockCategory.registerRecipes(registration);
        DecayCategory.registerRecipes(registration);
        ChargerChargingCategory.registerRecipes(registration);
        MultipleToOneSmithingCategory.registerRecipes(registration);
        FrostSmithingCategory.registerRecipes(registration);
        MobTransformCategory.registerRecipes(registration);
        AnvilCollisionCraftCategory.registerRecipes(registration);
        ProceduralProcessCategory.registerRecipes(registration);
        EnergyWeaponCategory.registerRecipes(registration);
        MineralFountainCategory.registerRecipes(registration);
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        MeshRecipeCategory.registerRecipeCatalysts(registration);
        BlockCompressCategory.registerRecipeCatalysts(registration);
        BlockCrushCategory.registerRecipeCatalysts(registration);
        BlockSmearCategory.registerRecipeCatalysts(registration);
        ItemCrushCategory.registerRecipeCatalysts(registration);
        SqueezingCategory.registerRecipeCatalysts(registration);
        ItemInjectCategory.registerRecipeCatalysts(registration);
        MassInjectCategory.registerRecipeCatalysts(registration);
        ItemCompressCategory.registerRecipeCatalysts(registration);
        UnpackCategory.registerRecipeCatalysts(registration);
        StampingCategory.registerRecipeCatalysts(registration);
        this.liquidCategories.forEach(cat -> cat.registerRecipeCatalysts(registration));
        SolidLiquidCategory.registerRecipeCatalysts(registration);
        FluidReactionCategory.registerRecipeCatalysts(registration);
        MultiBlockCraftingCategory.registerRecipeCatalysts(registration);
        MultiBlock4DCategory.registerRecipeCatalysts(registration);
        MultiBlockConversionCategory.registerRecipeCatalysts(registration);
        JewelCraftingCategory.registerRecipeCatalysts(registration);
        PortalConversionCategory.registerRecipeCatalysts(registration);
        BeaconConversionCategory.registerRecipeCatalysts(registration);
        AnvilonIrradiationCategory.registerRecipeCatalysts(registration);
        BreakDropCategory.registerRecipeCatalysts(registration);
        DecayCategory.registerRecipeCatalysts(registration);
        ChargerChargingCategory.registerRecipeCatalysts(registration);
        MultipleToOneSmithingCategory.registerRecipeCatalysts(registration);
        FrostSmithingCategory.registerRecipeCatalysts(registration);
        MobTransformCategory.registerRecipeCatalysts(registration);
        AnvilCollisionCraftCategory.registerRecipeCatalysts(registration);
        ProceduralProcessCategory.registerRecipeCatalysts(registration);
        EnergyWeaponCategory.registerRecipeCatalysts(registration);
        MineralFountainCategory.registerRecipeCatalysts(registration);

        registration.addCraftingStation(RecipeTypes.CRAFTING, new ItemStack(ModBlocks.BATCH_CRAFTER));

        registration.addCraftingStation(RecipeTypes.ANVIL, new ItemStack(ModBlocks.ROYAL_ANVIL));
        registration.addCraftingStation(RecipeTypes.ANVIL, new ItemStack(ModBlocks.EMBER_ANVIL));
        registration.addCraftingStation(RecipeTypes.ANVIL, new ItemStack(ModBlocks.GIANT_ANVIL));
        registration.addCraftingStation(RecipeTypes.ANVIL, new ItemStack(ModBlocks.SPECTRAL_ANVIL));

        registration.addCraftingStation(RecipeTypes.SMITHING, new ItemStack(ModBlocks.ROYAL_SMITHING_TABLE));
        registration.addCraftingStation(RecipeTypes.SMITHING, new ItemStack(ModBlocks.TRANSCENDENCE_SMITHING_TABLE));
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IJeiHelpers jeiHelpers = registration.getJeiHelpers();
        IGuiHelper guiHelper = jeiHelpers.getGuiHelper();

        // JEI 重载（退出存档后再次进入）会复用插件实例，不清空会重复注册炼药锅类分类。
        this.liquidCategories.clear();
        registration.addRecipeCategories(new MeshRecipeCategory(guiHelper));
        registration.addRecipeCategories(new BlockCompressCategory(guiHelper));
        registration.addRecipeCategories(new BlockCrushCategory(guiHelper));
        registration.addRecipeCategories(new BlockSmearCategory(guiHelper));
        registration.addRecipeCategories(new ItemCrushCategory(guiHelper));
        registration.addRecipeCategories(new SqueezingCategory(guiHelper));
        registration.addRecipeCategories(new ItemInjectCategory(guiHelper));
        registration.addRecipeCategories(new MassInjectCategory(guiHelper));
        registration.addRecipeCategories(new ItemCompressCategory(guiHelper));
        registration.addRecipeCategories(new UnpackCategory(guiHelper));
        this.liquidCategories.add(new FastCookingCategory(guiHelper));
        registration.addRecipeCategories(new StampingCategory(guiHelper));
        this.liquidCategories.add(new SuperHeatingCategory(guiHelper));
        registration.addRecipeCategories(new SolidLiquidCategory(guiHelper));
        registration.addRecipeCategories(new FluidReactionCategory(guiHelper));
        this.liquidCategories.add(new TimeWarpCategory(guiHelper));
        this.liquidCategories.add(new NeutronIrradiationCategory(guiHelper));
        this.liquidCategories.forEach(registration::addRecipeCategories);
        registration.addRecipeCategories(new MultiBlockCraftingCategory(guiHelper));
        registration.addRecipeCategories(new MultiBlock4DCategory(guiHelper));
        registration.addRecipeCategories(new MultiBlockConversionCategory(guiHelper));
        registration.addRecipeCategories(new JewelCraftingCategory(guiHelper));
        registration.addRecipeCategories(new PortalConversionCategory(guiHelper));
        registration.addRecipeCategories(new BeaconConversionCategory(guiHelper));
        registration.addRecipeCategories(new AnvilonIrradiationCategory(guiHelper));
        registration.addRecipeCategories(new BreakDropCategory(guiHelper));
        registration.addRecipeCategories(new UseItemOnBlockCategory(guiHelper));
        registration.addRecipeCategories(new DecayCategory(guiHelper));
        registration.addRecipeCategories(new ChargerChargingCategory(guiHelper));
        registration.addRecipeCategories(new MultipleToOneSmithingCategory(guiHelper));
        registration.addRecipeCategories(new FrostSmithingCategory(guiHelper));
        registration.addRecipeCategories(new MobTransformCategory(guiHelper));
        registration.addRecipeCategories(new AnvilCollisionCraftCategory(guiHelper));
        registration.addRecipeCategories(new ProceduralProcessCategory(guiHelper));
        registration.addRecipeCategories(new EnergyWeaponCategory(guiHelper));
        registration.addRecipeCategories(new MineralFountainCategory(guiHelper));
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
        StorageJeiSupport.onRuntimeAvailable(jeiRuntime);
    }

    @Override
    public void onRuntimeUnavailable() {
        StorageJeiSupport.onRuntimeUnavailable();
    }

    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        StorageJeiSupport.registerRecipeTransferHandlers(registration);
        SmithingRecipeTransferHandler.register(registration);
        StructureScannerRecipeTransferHandler.register(registration);
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGhostIngredientHandler(TranscendenceSmithingScreen.class, new SmithingTemplateGhostHandler());
        registration.addGuiContainerHandler(InventoryScreen.class,
            new PocketGuiHandler<>());
        registration.addGuiContainerHandler(CreativeModeInventoryScreen.class,
            new PocketGuiHandler<>());
        registration.addGuiScreenHandler(
            StorageScreen.class,
            screen -> screen.width > 0 && screen.height > 0 ? new StorageGuiProperties(
                StorageScreen.class,
                screen.getLeftPos(),
                screen.getTopPos(),
                screen.getImageWidth(),
                screen.getImageHeight(),
                screen.width,
                screen.height
            ) : null
        );
        registration.addGlobalGuiHandler(new IGlobalGuiHandler() {
            @Override
            public Optional<? extends IClickableIngredient<?>> getClickableIngredientUnderMouse(
                IClickableIngredientFactory builder,
                double mouseX,
                double mouseY
            ) {
                if (!(Minecraft.getInstance().gui.screen() instanceof StorageScreen screen)) {
                    return Optional.empty();
                }
                ItemStack stack = screen.getItemUnderMouse(mouseX, mouseY);
                Rect2i area = screen.getItemArea(mouseX, mouseY);
                if (stack == null || stack.isEmpty() || area == null) {
                    return Optional.empty();
                }
                return builder.createBuilder(stack).buildWithArea(area);
            }
        });

        registration.addRecipeClickArea(
            JewelCraftingScreen.class,
            100,
            53,
            30,
            13,
            JEWEL_CRAFTING
        );

        registration.addGhostIngredientHandler(
            FilterScreen.class,
            new GhostIngredientHandler<>()
        );
        registration.addGhostIngredientHandler(
            BaseChuteScreen.class,
            new GhostIngredientHandler<>()
        );
        registration.addGhostIngredientHandler(
            BatchCutterScreen.class,
            new GhostIngredientHandler<>()
        );
        registration.addGhostIngredientHandler(
            BatchCrafterScreen.class,
            new GhostIngredientHandler<>()
        );
        registration.addGhostIngredientHandler(
            ItemDetectorScreen.class,
            new GhostIngredientHandler<>()
        );
        registration.addGhostIngredientHandler(
            ItemCollectorScreen.class,
            new GhostIngredientHandler<>()
        );
        registration.addGhostIngredientHandler(
            StructureScannerScreen.class,
            new GhostIngredientHandler<>()
        );
        registration.addGhostIngredientHandler(
            TradingStationScreen.class,
            new GhostIngredientHandler<>()
        );
        registration.addGhostIngredientHandler(
            ControlValveScreen.class,
            new GhostIngredientHandler<>()
        );
    }

    @Override
    public void registerVanillaCategoryExtensions(IVanillaCategoryExtensionRegistration registration) {
        registration.getCraftingCategory().addExtension(CanningFoodRecipe.class, CanningFoodExtension.INSTANCE);
        registration.getCraftingCategory().addExtension(PillRecipe.class, new PillRecipeExtension());
    }

    public static <T> IRecipeType<T> createRecipeType(String name, Class<T> clazz) {
        return IRecipeType.create(AnvilCraft.of(name), clazz);
    }

    public static <R extends Recipe<?>> IRecipeHolderType<R> createHolderType(String name) {
        return IRecipeHolderType.create(AnvilCraft.of(name));
    }

    public static void addAnvilProcessingCatalysts(IRecipeCatalystRegistration registration, IRecipeType<?> recipeType) {
        AnvilCraftJeiPlugin.ANVIL_PROCESSING_CATALYSTS.get().forEach(item -> registration.addCraftingStation(recipeType, item));
    }

    public static void addCauldronCatalysts(IRecipeCatalystRegistration registration, IRecipeType<?> recipeType) {
        AnvilCraftJeiPlugin.CAULDRON_CATALYSTS.forEach(item -> registration.addCraftingStation(recipeType, item));
    }

    public static void addAnvilCauldronCatalysts(
        IRecipeCatalystRegistration registration,
        IRecipeType<?> recipeType
    ) {
        addAnvilProcessingCatalysts(registration, recipeType);
        addCauldronCatalysts(registration, recipeType);
    }

    private record StorageGuiProperties(
        Class<? extends Screen> screenClass,
        int guiLeft,
        int guiTop,
        int guiXSize,
        int guiYSize,
        int screenWidth,
        int screenHeight
    ) implements IGuiProperties {
    }
}
