package dev.dubhe.anvilcraft.data.recipe;

import dev.anvilcraft.lib.v2.registrum.providers.generators.RegistrumRecipeProvider;

public class RecipeHandler {
    public static void init(RegistrumRecipeProvider provider) {
        new StonecuttingRecipeLoader(provider);
        new ShapedRecipeLoader(provider);

        BlockCrushRecipeLoader.init(provider);
        ItemCrushRecipeLoader.init(provider);
        UnpackRecipeLoader.init(provider);
        BlockCompressRecipeLoader.init(provider);
        ItemCompressRecipeLoader.init(provider);
        MeshRecipeLoader.init(provider);
        StampingRecipeLoader.init(provider);
        SuperHeatingRecipeLoader.init(provider);
        NeutronIrradiationRecipeLoader.init(provider);
        TimeWarpRecipeLoader.init(provider);
        BlockSmearRecipeLoader.init(provider);
        FastCookingRecipeLoader.init(provider);
        SolidLiquidRecipeLoader.init(provider);
        FluidMixingRecipeLoader.init(provider);
        LaserHitRecipeLoader.init(provider);
        ItemInjectRecipeLoader.init(provider);
        MassInjectRecipeLoader.init(provider);
        SqueezingRecipeLoader.init(provider);
        MultiBlockRecipeLoader.init(provider);
        MultiBlockConversionRecipeLoader.init(provider);
        MobTransformRecipeLoader.init(provider);
        MobTransformWithItemRecipeLoader.init(provider);
        ConcreteRecipeLoader.init(provider);
        MineralFountainRecipeLoader.init(provider);
        VanillaRecipesLoader.init(provider);
        JewelCraftingRecipeLoader.init(provider);
        SpecialCraftingRecipeLoader.init(provider);
        ChargerChargingRecipeLoader.init(provider);
        AnvilCollisionCraftRecipeLoader.init(provider);
        MultipleToOneSmithingRecipeLoader.init(provider);
        PermutationRecipeLoader.init(provider);
        DeformationRecipeLoader.init(provider);
        EnergyWeaponMakeRecipeLoader.init(provider);
        PortalConversionRecipeLoader.init(provider);
        PlanetResourceRecipeLoader.init(provider);
        SpecialCelestialBodyRecipeLoader.init(provider);
        TempleDemandRecipeLoader.init(provider);
        ProceduralProcessRecipeLoader.init(provider);
    }
}
