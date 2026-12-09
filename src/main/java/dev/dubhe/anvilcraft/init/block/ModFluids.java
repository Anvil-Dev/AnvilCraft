package dev.dubhe.anvilcraft.init.block;

import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.block.fluid.MeltGemFluid;
import dev.dubhe.anvilcraft.block.state.Color;
import dev.dubhe.anvilcraft.fluid.CementFluid;
import dev.dubhe.anvilcraft.fluid.GasFluid;
import dev.dubhe.anvilcraft.fluid.HoneyFluid;
import dev.dubhe.anvilcraft.fluid.LiquidEnchantmentFluid;
import dev.dubhe.anvilcraft.fluid.PowderSnowFluid;
import dev.dubhe.anvilcraft.fluid.PrimordialMatterFluid;
import dev.dubhe.anvilcraft.fluid.WaterMovementFlowingFluid;
import dev.dubhe.anvilcraft.init.item.ModItems;
import dev.dubhe.anvilcraft.util.ColorUtil;
import dev.dubhe.anvilcraft.util.LiquidEnchantmentClientFluidTypeExtension;
import dev.dubhe.anvilcraft.util.ModClientFluidTypeExtensionImpl;
import it.unimi.dsi.fastutil.objects.Object2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectMap;
import net.minecraft.core.registries.Registries;
import net.minecraft.references.BlockItemIds;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.CommonColors;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidInteractionRegistry;
import net.neoforged.neoforge.fluids.FluidInteractionRegistry.InteractionInformation;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.RegisterEvent;

public class ModFluids {
    public static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, AnvilCraft.MOD_ID);

    public static final DeferredHolder<Fluid, BaseFlowingFluid> EXP_FLUID = ModFluids.FLUIDS.register(
        "exp_fluid",
        () -> new WaterMovementFlowingFluid(
            Fluid.Properties.of()
                .descriptionId("block.anvilcraft.exp_fluid")
                .bucketItem(ModItems.EXP_BUCKET.getKey())
                .drag(0.8F)
                .fallDistanceMultiplier(0.0F)
                .supportsBoating(true)
                .explosionResistance(100.0F)
                .soundEvent(SoundEvents.BUCKET_FILL)
                .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY),
            ModBlocks.EXP_FLUID,
            60,
            2,
            3,
            0.01
        )
    );

    public static final DeferredHolder<Fluid, BaseFlowingFluid> OIL = ModFluids.FLUIDS.register(
        "oil",
        () -> new WaterMovementFlowingFluid(
            Fluid.Properties.of()
                .descriptionId("block.anvilcraft.oil")
                .bucketItem(ModItems.OIL_BUCKET.getKey())
                .drag(0.8F)
                .fallDistanceMultiplier(0.0F)
                .supportsBoating(true)
                .explosionResistance(100.0F)
                .soundEvent(SoundEvents.BUCKET_FILL)
                .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)
                .sound(SoundActions.FLUID_VAPORIZE, SoundEvents.FIRE_EXTINGUISH),
            ModBlocks.OIL,
            10,
            3,
            BaseFlowingFluid.DEFAULT_DROP_OFF,
            0.0
        )
    );

    public static final DeferredHolder<Fluid, GasFluid> HYDROGEN = ModFluids.FLUIDS.register(
        "hydrogen",
        () -> ModFluids.gasFluid("hydrogen", ModItems.HYDROGEN_BUCKET.getKey())
    );

    public static final DeferredHolder<Fluid, GasFluid> OXYGEN = ModFluids.FLUIDS.register(
        "oxygen",
        () -> ModFluids.gasFluid("oxygen", ModItems.OXYGEN_BUCKET.getKey())
    );

    public static final DeferredHolder<Fluid, GasFluid> HELIUM = ModFluids.FLUIDS.register(
        "helium",
        () -> ModFluids.gasFluid("helium", ModItems.HELIUM_BUCKET.getKey())
    );

    public static final DeferredHolder<Fluid, GasFluid> DEUTERIUM = ModFluids.FLUIDS.register(
        "deuterium",
        () -> ModFluids.gasFluid("deuterium", ModItems.DEUTERIUM_BUCKET.getKey())
    );

    public static final DeferredHolder<Fluid, GasFluid> XENON = ModFluids.FLUIDS.register(
        "xenon",
        () -> ModFluids.gasFluid("xenon", ModItems.XENON_BUCKET.getKey())
    );

    public static final DeferredHolder<Fluid, GasFluid> KRYPTON = ModFluids.FLUIDS.register(
        "krypton",
        () -> ModFluids.gasFluid("krypton", ModItems.KRYPTON_BUCKET.getKey())
    );

    private static GasFluid gasFluid(String name, ResourceKey<Item> bucket) {
        return new GasFluid(
            Fluid.Properties.of()
                .descriptionId("block.anvilcraft." + name)
                .bucketItem(bucket)
                .fallDistanceMultiplier(0.0F)
                .explosionResistance(100.0F)
                .soundEvent(SoundEvents.BUCKET_FILL)
                .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)
        );
    }

    public static final Object2ObjectMap<Color, DeferredHolder<Fluid, FlowingFluid>> SOURCE_CEMENTS =
        ModFluids.registerAllSourceCement();

    private static Object2ObjectMap<Color, DeferredHolder<Fluid, FlowingFluid>> registerAllSourceCement() {
        Object2ObjectMap<Color, DeferredHolder<Fluid, FlowingFluid>> map = new Object2ObjectLinkedOpenHashMap<>();
        for (Color color : Color.values()) {
            var holder = ModFluids.registerSourceCement(color);
            map.put(color, holder);
        }
        return map;
    }

    private static DeferredHolder<Fluid, FlowingFluid> registerSourceCement(Color color) {
        return ModFluids.FLUIDS.register(
            "%s_cement".formatted(color),
            () -> new CementFluid(
                Fluid.Properties.of()
                    .descriptionId("block.anvilcraft.%s_cement".formatted(color))
                    .bucketItem(ModItems.CEMENT_BUCKETS.get(color).getKey())
                    .drag(0.8F)
                    .fallDistanceMultiplier(0.0F)
                    .canExtinguish(true)
                    .supportsBoating(true)
                    .explosionResistance(100.0F)
                    .randomTicking()
                    .soundEvent(SoundEvents.BUCKET_FILL)
                    .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)
                    .sound(SoundActions.FLUID_VAPORIZE, SoundEvents.FIRE_EXTINGUISH),
                ModBlocks.CEMENTS.get(color),
                color
            )
        );
    }

    public static final DeferredHolder<Fluid, MeltGemFluid> MELT_GEM = ModFluids.FLUIDS.register(
        "melt_gem",
        () -> new MeltGemFluid(
            Fluid.Properties.of()
                .descriptionId("block.anvilcraft.melt_gem")
                .bucketItem(ModItems.MELT_GEM_BUCKET.getKey())
                .drag(0.5F)
                .canDrown(false)
                .pathType(PathType.LAVA)
                .adjacentPathType(null)
                .lightEmission(15)
                .explosionResistance(100.0F)
                .soundEvent(SoundEvents.BUCKET_FILL_LAVA)
                .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY_LAVA),
            ModBlocks.MELT_GEM
        )
    );

    public static final DeferredHolder<Fluid, HoneyFluid> HONEY = ModFluids.FLUIDS.register(
        "honey",
        () -> new HoneyFluid(
            Fluid.Properties.of()
                .descriptionId("block.anvilcraft.honey")
                .explosionResistance(100.0F)
                .soundEvent(SoundEvents.BOTTLE_FILL)
                .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BOTTLE_EMPTY)
        )
    );

    public static final DeferredHolder<Fluid, PrimordialMatterFluid> PRIMORDIAL_MATTER = ModFluids.FLUIDS.register(
        "primordial_matter",
        () -> new PrimordialMatterFluid(
            Fluid.Properties.of()
                .descriptionId("block.anvilcraft.primordial_matter")
                .bucketItem(ModItems.PRIMORDIAL_MATTER_BUCKET.getKey())
                .explosionResistance(100.0F)
                .soundEvent(SoundEvents.BUCKET_FILL)
                .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)
        )
    );

    public static final DeferredHolder<Fluid, LiquidEnchantmentFluid> LIQUID_ENCHANTMENT = ModFluids.FLUIDS.register(
        "liquid_enchantment",
        () -> new LiquidEnchantmentFluid(
            Fluid.Properties.of()
                .descriptionId("block.anvilcraft.liquid_enchantment")
                .explosionResistance(100.0F)
                .soundEvent(SoundEvents.BUCKET_FILL)
                .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)
        )
    );

    public static final DeferredHolder<Fluid, PowderSnowFluid> POWDER_SNOW = DeferredHolder.create(
        Registries.FLUID,
        Identifier.withDefaultNamespace("powder_snow")
    );

    public static void register(IEventBus eventBus) {
        ModFluids.FLUIDS.register(eventBus);
    }

    public static final Block[] FLOWING_MELT_GEM_CONVERTIBLE = {
        Blocks.DIORITE,
        Blocks.GRANITE,
        Blocks.ANDESITE
    };

    public static void registerFluidInteractions(FMLCommonSetupEvent ignored) {
        FluidInteractionRegistry.addInteraction(
            ModFluids.MELT_GEM.get(),
            new InteractionInformation(
                (level, _, relativePos, _) -> level.getFluidState(relativePos).getType() == Fluids.WATER,
                (level, currentPos, _, _) -> {
                    Block block;
                    if (level.getFluidState(currentPos).isSource()) {
                        block = ModBlocks.CHROMATIC_STONE.get();
                    } else {
                        block = ModFluids.FLOWING_MELT_GEM_CONVERTIBLE[level.getRandom().nextInt(3)];
                    }
                    level.setBlockAndUpdate(
                        currentPos,
                        EventHooks.fireFluidPlaceBlockEvent(level, currentPos, currentPos, block.defaultBlockState())
                    );
                    level.levelEvent(1501, currentPos, 0);
                }
            )
        );
    }

    public static void registerVanilla(RegisterEvent event) {
        event.register(Registries.FLUID, helper -> helper.register(
            ModFluids.POWDER_SNOW.getId(),
            new PowderSnowFluid(
                Fluid.Properties.of()
                    .descriptionId(Blocks.POWDER_SNOW.getDescriptionId())
                    .bucketItem(BlockItemIds.POWDER_SNOW.item())
                    .explosionResistance(0.25F)
                    .soundEvent(SoundEvents.BUCKET_FILL_POWDER_SNOW)
                    .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY_POWDER_SNOW)
            )
        ));
    }

    public static void onRegisterFluidType(RegisterClientExtensionsEvent e) {
        e.registerFluid(new ModClientFluidTypeExtensionImpl(0xC1E8A9, 1.0F), ModFluids.EXP_FLUID);
        e.registerFluid(new ModClientFluidTypeExtensionImpl(0x1B061F, 1.0F), ModFluids.OIL);
        for (Color color : Color.values()) {
            e.registerFluid(
                new ModClientFluidTypeExtensionImpl(
                    ColorUtil.mulValue(CommonColors.TEXTURE_TINT_COLORS.pick(color.color()), 0.6F),
                    1.0F
                ),
                ModFluids.SOURCE_CEMENTS.get(color)
            );
        }
        e.registerFluid(new ModClientFluidTypeExtensionImpl(0xB7EEDE, 2.0F), ModFluids.MELT_GEM);
        e.registerFluid(new ModClientFluidTypeExtensionImpl(0xFFB82E, 2.0F), ModFluids.HONEY);
        e.registerFluid(new ModClientFluidTypeExtensionImpl(0xE6CFFF, 0.5F), ModFluids.PRIMORDIAL_MATTER);
        e.registerFluid(new ModClientFluidTypeExtensionImpl(0xC9E4F7, 2.0F), ModFluids.HYDROGEN);
        e.registerFluid(new ModClientFluidTypeExtensionImpl(0x9CCCF8, 2.0F), ModFluids.OXYGEN);
        e.registerFluid(new ModClientFluidTypeExtensionImpl(0xF0C8E0, 2.0F), ModFluids.HELIUM);
        e.registerFluid(new ModClientFluidTypeExtensionImpl(0xA8E8DC, 2.0F), ModFluids.DEUTERIUM);
        e.registerFluid(new ModClientFluidTypeExtensionImpl(0xC9C2F0, 2.0F), ModFluids.XENON);
        e.registerFluid(new ModClientFluidTypeExtensionImpl(0xB0E8A8, 2.0F), ModFluids.KRYPTON);

        e.registerFluid(
            new LiquidEnchantmentClientFluidTypeExtension(),
            ModFluids.LIQUID_ENCHANTMENT
        );
        e.registerFluid(new ModClientFluidTypeExtensionImpl(), ModFluids.POWDER_SNOW);
    }
}
