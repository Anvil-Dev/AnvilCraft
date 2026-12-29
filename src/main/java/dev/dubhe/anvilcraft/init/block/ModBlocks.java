package dev.dubhe.anvilcraft.init.block;

import dev.anvilcraft.lib.v2.registrum.providers.loot.RegistrumBlockLootTables;
import dev.anvilcraft.lib.v2.registrum.util.entry.BlockEntry;
import dev.anvilcraft.lib.v2.util.nullness.NonNullFunction;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.api.power.IPowerComponent.Switch;
import dev.dubhe.anvilcraft.block.AccelerationRingBlock;
import dev.dubhe.anvilcraft.block.ActiveSilencerBlock;
import dev.dubhe.anvilcraft.block.AdvancedComparatorBlock;
import dev.dubhe.anvilcraft.block.AmberBlock;
import dev.dubhe.anvilcraft.block.AncientSeaReefBlock;
import dev.dubhe.anvilcraft.block.ArrowBlock;
import dev.dubhe.anvilcraft.block.AutoEnchantingTableBlock;
import dev.dubhe.anvilcraft.block.BerryCakeBlock;
import dev.dubhe.anvilcraft.block.BerryCreamBlock;
import dev.dubhe.anvilcraft.block.BigRedButtonBlock;
import dev.dubhe.anvilcraft.block.BlackHoleBlock;
import dev.dubhe.anvilcraft.block.BlockComparatorBlock;
import dev.dubhe.anvilcraft.block.BlockDevourerBlock;
import dev.dubhe.anvilcraft.block.BlockPlacerBlock;
import dev.dubhe.anvilcraft.block.BurningHeaterBlock;
import dev.dubhe.anvilcraft.block.CakeBaseBlock;
import dev.dubhe.anvilcraft.block.CakeBlock;
import dev.dubhe.anvilcraft.block.CelestialBackGateBlock;
import dev.dubhe.anvilcraft.block.CementCauldronBlock;
import dev.dubhe.anvilcraft.block.ChargeCollectorBlock;
import dev.dubhe.anvilcraft.block.ChargerBlock;
import dev.dubhe.anvilcraft.block.ChocolateCakeBlock;
import dev.dubhe.anvilcraft.block.ChocolateCreamBlock;
import dev.dubhe.anvilcraft.block.ChuteBlock;
import dev.dubhe.anvilcraft.block.ConfinementChamberBlock;
import dev.dubhe.anvilcraft.block.ControllableSandBlock;
import dev.dubhe.anvilcraft.block.CookieBlock;
import dev.dubhe.anvilcraft.block.CookiePillarBlock;
import dev.dubhe.anvilcraft.block.CorruptedBeaconBlock;
import dev.dubhe.anvilcraft.block.CrabTrapBlock;
import dev.dubhe.anvilcraft.block.CreamBlock;
import dev.dubhe.anvilcraft.block.CreativeCrateBlock;
import dev.dubhe.anvilcraft.block.CreativeFluidTankBlock;
import dev.dubhe.anvilcraft.block.CreativeGeneratorBlock;
import dev.dubhe.anvilcraft.block.CreativeLaserBlock;
import dev.dubhe.anvilcraft.block.CrushingTableBlock;
import dev.dubhe.anvilcraft.block.CursedGoldBlock;
import dev.dubhe.anvilcraft.block.DeflectionRingBlock;
import dev.dubhe.anvilcraft.block.DischargerBlock;
import dev.dubhe.anvilcraft.block.EmberAnvilBlock;
import dev.dubhe.anvilcraft.block.EmberGrindstoneBlock;
import dev.dubhe.anvilcraft.block.EmberMetalBlock;
import dev.dubhe.anvilcraft.block.EmberMetalPillarBlock;
import dev.dubhe.anvilcraft.block.EmberMetalSlabBlock;
import dev.dubhe.anvilcraft.block.EmberMetalStairBlock;
import dev.dubhe.anvilcraft.block.EmberSmithingTableBlock;
import dev.dubhe.anvilcraft.block.EnchantedGoldBlock;
import dev.dubhe.anvilcraft.block.EndDustBlock;
import dev.dubhe.anvilcraft.block.ExcitedStateVoidMatterBlock;
import dev.dubhe.anvilcraft.block.ExpCollectorBlock;
import dev.dubhe.anvilcraft.block.ExpFluidBlock;
import dev.dubhe.anvilcraft.block.ExpFluidCauldronBlock;
import dev.dubhe.anvilcraft.block.FeCollectorBlock;
import dev.dubhe.anvilcraft.block.FerriteCoreMagnetBlock;
import dev.dubhe.anvilcraft.block.FireCauldronBlock;
import dev.dubhe.anvilcraft.block.FishTankBlock;
import dev.dubhe.anvilcraft.block.FlintBlock;
import dev.dubhe.anvilcraft.block.FluidTankBlock;
import dev.dubhe.anvilcraft.block.FrostAnvilBlock;
import dev.dubhe.anvilcraft.block.FrostGrindstoneBlock;
import dev.dubhe.anvilcraft.block.FrostMetalBlock;
import dev.dubhe.anvilcraft.block.FrostMetalPillarBlock;
import dev.dubhe.anvilcraft.block.FrostMetalSlabBlock;
import dev.dubhe.anvilcraft.block.FrostMetalStairBlock;
import dev.dubhe.anvilcraft.block.FrostSmithingTableBlock;
import dev.dubhe.anvilcraft.block.GiantAnvilBlock;
import dev.dubhe.anvilcraft.block.GiantMonolithCoreBlock;
import dev.dubhe.anvilcraft.block.GunpowderBlock;
import dev.dubhe.anvilcraft.block.HeatCollectorBlock;
import dev.dubhe.anvilcraft.block.HeaterBlock;
import dev.dubhe.anvilcraft.block.HeavyIronBeamBlock;
import dev.dubhe.anvilcraft.block.HeavyIronDoorBlock;
import dev.dubhe.anvilcraft.block.HeavyIronPlateBlock;
import dev.dubhe.anvilcraft.block.HeavyIronTrapdoorBlock;
import dev.dubhe.anvilcraft.block.HeavyIronWallBlock;
import dev.dubhe.anvilcraft.block.HeliostatsBlock;
import dev.dubhe.anvilcraft.block.HollowMagnetBlock;
import dev.dubhe.anvilcraft.block.HoneyCakeBlock;
import dev.dubhe.anvilcraft.block.HoneyCauldronBlock;
import dev.dubhe.anvilcraft.block.HoneyCreamBlock;
import dev.dubhe.anvilcraft.block.HypercubeBlock;
import dev.dubhe.anvilcraft.block.HyperdimensionUploaderBlock;
import dev.dubhe.anvilcraft.block.ImpactPileBlock;
import dev.dubhe.anvilcraft.block.InductionLightBlock;
import dev.dubhe.anvilcraft.block.InfiniteCollectorBlock;
import dev.dubhe.anvilcraft.block.InstructBlock;
import dev.dubhe.anvilcraft.block.ItemCollectorBlock;
import dev.dubhe.anvilcraft.block.ItemDetectorBlock;
import dev.dubhe.anvilcraft.block.ItemSplitterBlock;
import dev.dubhe.anvilcraft.block.JewelCraftingTable;
import dev.dubhe.anvilcraft.block.LargeCakeBlock;
import dev.dubhe.anvilcraft.block.LargeCauldronBlock;
import dev.dubhe.anvilcraft.block.LargeFluidTankBlock;
import dev.dubhe.anvilcraft.block.LargeLaserBlock;
import dev.dubhe.anvilcraft.block.LaserReceiverBlock;
import dev.dubhe.anvilcraft.block.LavaCauldronBlock;
import dev.dubhe.anvilcraft.block.LensBlock;
import dev.dubhe.anvilcraft.block.LevitationPowderBlock;
import dev.dubhe.anvilcraft.block.LoadMonitorBlock;
import dev.dubhe.anvilcraft.block.MagnetBlock;
import dev.dubhe.anvilcraft.block.MagneticChuteBlock;
import dev.dubhe.anvilcraft.block.MagnetoElectricCoreBlock;
import dev.dubhe.anvilcraft.block.MassEnergyInverterBlock;
import dev.dubhe.anvilcraft.block.MatchaCakeBlock;
import dev.dubhe.anvilcraft.block.MatchaCreamBlock;
import dev.dubhe.anvilcraft.block.MeltGemCauldron;
import dev.dubhe.anvilcraft.block.MengerSpongeBlock;
import dev.dubhe.anvilcraft.block.MilkCauldronBlock;
import dev.dubhe.anvilcraft.block.MineralFountainBlock;
import dev.dubhe.anvilcraft.block.MobAmberBlock;
import dev.dubhe.anvilcraft.block.MonolithBlock;
import dev.dubhe.anvilcraft.block.MonolithCoreBlock;
import dev.dubhe.anvilcraft.block.MonolithLineBlock;
import dev.dubhe.anvilcraft.block.NegativeMatterBlock;
import dev.dubhe.anvilcraft.block.NeoforgeBlock;
import dev.dubhe.anvilcraft.block.NeutronIrradiatorBlock;
import dev.dubhe.anvilcraft.block.ObsidianCauldron;
import dev.dubhe.anvilcraft.block.OilCauldronBlock;
import dev.dubhe.anvilcraft.block.OverflowChuteBlock;
import dev.dubhe.anvilcraft.block.OverseerBlock;
import dev.dubhe.anvilcraft.block.PiezoelectricCrystalBlock;
import dev.dubhe.anvilcraft.block.PlasmaJetsBlock;
import dev.dubhe.anvilcraft.block.PowerConverterBigBlock;
import dev.dubhe.anvilcraft.block.PowerConverterExtremelyBigBlock;
import dev.dubhe.anvilcraft.block.PowerConverterMiddleBlock;
import dev.dubhe.anvilcraft.block.PowerConverterSmallBlock;
import dev.dubhe.anvilcraft.block.PowerConverterSuperBigBlock;
import dev.dubhe.anvilcraft.block.PropelPistonBlock;
import dev.dubhe.anvilcraft.block.PulseGeneratorBlock;
import dev.dubhe.anvilcraft.block.RadioactiveBlock;
import dev.dubhe.anvilcraft.block.RedstoneDiceBlock;
import dev.dubhe.anvilcraft.block.RedstoneWireBlock;
import dev.dubhe.anvilcraft.block.ReinforcedConcreteBlock;
import dev.dubhe.anvilcraft.block.RemoteTransmissionPoleBlock;
import dev.dubhe.anvilcraft.block.ResentfulAmberBlock;
import dev.dubhe.anvilcraft.block.ResinBlock;
import dev.dubhe.anvilcraft.block.RottenFleshBlock;
import dev.dubhe.anvilcraft.block.RoyalAnvilBlock;
import dev.dubhe.anvilcraft.block.RoyalGrindstoneBlock;
import dev.dubhe.anvilcraft.block.RoyalSmithingTableBlock;
import dev.dubhe.anvilcraft.block.RubyLaserBlock;
import dev.dubhe.anvilcraft.block.RubyPrismBlock;
import dev.dubhe.anvilcraft.block.RuinsBlock;
import dev.dubhe.anvilcraft.block.SiftingTableBlock;
import dev.dubhe.anvilcraft.block.SimpleChuteBlock;
import dev.dubhe.anvilcraft.block.SimpleConfinementAnvilonBlock;
import dev.dubhe.anvilcraft.block.SimpleMagneticChuteBlock;
import dev.dubhe.anvilcraft.block.SingularityCrystalBlock;
import dev.dubhe.anvilcraft.block.SmartBlockPlacerBlock;
import dev.dubhe.anvilcraft.block.SpaceOvercompressorBlock;
import dev.dubhe.anvilcraft.block.SpacetimeSupercomputerBlock;
import dev.dubhe.anvilcraft.block.SpectralAnvilBlock;
import dev.dubhe.anvilcraft.block.StampingPlatformBlock;
import dev.dubhe.anvilcraft.block.StepEffectBlock;
import dev.dubhe.anvilcraft.block.StepEffectSlabBlock;
import dev.dubhe.anvilcraft.block.StepEffectStairBlock;
import dev.dubhe.anvilcraft.block.StorageFluidPortBlock;
import dev.dubhe.anvilcraft.block.StoragePortBlock;
import dev.dubhe.anvilcraft.block.StoragePortConsolidatorBlock;
import dev.dubhe.anvilcraft.block.StructureScannerBlock;
import dev.dubhe.anvilcraft.block.SugarBlock;
import dev.dubhe.anvilcraft.block.TeslaTowerBlock;
import dev.dubhe.anvilcraft.block.TradingStationBlock;
import dev.dubhe.anvilcraft.block.TranscendenceAnvilBlock;
import dev.dubhe.anvilcraft.block.TranscendenceGrindstoneBlock;
import dev.dubhe.anvilcraft.block.TranscendenceSmithingTableBlock;
import dev.dubhe.anvilcraft.block.TranscendiumBlock;
import dev.dubhe.anvilcraft.block.TransmissionPoleBlock;
import dev.dubhe.anvilcraft.block.TransparentCraftingTableBlock;
import dev.dubhe.anvilcraft.block.UnpackingTableBlock;
import dev.dubhe.anvilcraft.block.VoidEnergyCollectorBlock;
import dev.dubhe.anvilcraft.block.VoidMatterBlock;
import dev.dubhe.anvilcraft.block.WhiteHoleBlock;
import dev.dubhe.anvilcraft.block.WipBlock;
import dev.dubhe.anvilcraft.block.batch.BaseBatchCraftingBlock;
import dev.dubhe.anvilcraft.block.batch.BatchCrafterBlock;
import dev.dubhe.anvilcraft.block.batch.BatchCutterBlock;
import dev.dubhe.anvilcraft.block.cfa.CelestialForgingAnvilAmplifierBlock;
import dev.dubhe.anvilcraft.block.cfa.CelestialForgingAnvilBlock;
import dev.dubhe.anvilcraft.block.cfa.CelestialForgingAnvilPortalBlock;
import dev.dubhe.anvilcraft.block.cfa.interfaces.CelestialForgingAnvilFluidInterfaceBlock;
import dev.dubhe.anvilcraft.block.cfa.interfaces.CelestialForgingAnvilInterfacePlaceholderBlock;
import dev.dubhe.anvilcraft.block.cfa.interfaces.CelestialForgingAnvilLaserInterfaceBlock;
import dev.dubhe.anvilcraft.block.cfa.interfaces.CelestialForgingAnvilLogisticsInterfaceBlock;
import dev.dubhe.anvilcraft.block.cfa.item.CelestialForgingAnvilAmplifierBlockItem;
import dev.dubhe.anvilcraft.block.cfa.item.CelestialForgingAnvilBlockItem;
import dev.dubhe.anvilcraft.block.cfa.item.CelestialForgingAnvilInterfaceBlockItem;
import dev.dubhe.anvilcraft.block.cfa.item.CelestialForgingAnvilPortalBlockItem;
import dev.dubhe.anvilcraft.block.container.storage.CrateBlock;
import dev.dubhe.anvilcraft.block.container.storage.HyperdimensionStorageStationBlock;
import dev.dubhe.anvilcraft.block.container.storage.LargeCrateBlock;
import dev.dubhe.anvilcraft.block.container.storage.ShulkerContainerBlock;
import dev.dubhe.anvilcraft.block.fluid.ControlValveBlock;
import dev.dubhe.anvilcraft.block.fluid.DrainBlock;
import dev.dubhe.anvilcraft.block.fluid.PipeCornerBlock;
import dev.dubhe.anvilcraft.block.fluid.PipeNodeBlock;
import dev.dubhe.anvilcraft.block.fluid.PipeStraightBlock;
import dev.dubhe.anvilcraft.block.fluid.PumpBlock;
import dev.dubhe.anvilcraft.block.heatable.GlowingBlock;
import dev.dubhe.anvilcraft.block.heatable.HeatedBlock;
import dev.dubhe.anvilcraft.block.heatable.IncandescentBlock;
import dev.dubhe.anvilcraft.block.heatable.NormalBlock;
import dev.dubhe.anvilcraft.block.heatable.OverheatedEmberMetalBlock;
import dev.dubhe.anvilcraft.block.heatable.RedhotBlock;
import dev.dubhe.anvilcraft.block.item.ChuteBlockItem;
import dev.dubhe.anvilcraft.block.item.ConfinementChamberItem;
import dev.dubhe.anvilcraft.block.item.CreativeCrateBlockItem;
import dev.dubhe.anvilcraft.block.item.CreativeFluidTankBlockItem;
import dev.dubhe.anvilcraft.block.item.CursedBlockItem;
import dev.dubhe.anvilcraft.block.item.EnchantedGoldBlockItem;
import dev.dubhe.anvilcraft.block.item.EndDustBlockItem;
import dev.dubhe.anvilcraft.block.item.FishTankBlockItem;
import dev.dubhe.anvilcraft.block.item.FlexibleMultiPartBlockItem;
import dev.dubhe.anvilcraft.block.item.FluidTankBlockItem;
import dev.dubhe.anvilcraft.block.item.FrostMetalBlockItem;
import dev.dubhe.anvilcraft.block.item.HasMobBlockItem;
import dev.dubhe.anvilcraft.block.item.HeatCollectorBlockItem;
import dev.dubhe.anvilcraft.block.item.HeatableBlockItem;
import dev.dubhe.anvilcraft.block.item.HeavyIronPlateBlockItem;
import dev.dubhe.anvilcraft.block.item.HeliostatsItem;
import dev.dubhe.anvilcraft.block.item.HyperdimensionStorageStationBlockItem;
import dev.dubhe.anvilcraft.block.item.InfiniteCollectorBlockItem;
import dev.dubhe.anvilcraft.block.item.LargeCakeBlockItem;
import dev.dubhe.anvilcraft.block.item.LargeCrateBlockItem;
import dev.dubhe.anvilcraft.block.item.LargeFluidTankBlockItem;
import dev.dubhe.anvilcraft.block.item.LevitationBlockItem;
import dev.dubhe.anvilcraft.block.item.MengerSpongeBlockItem;
import dev.dubhe.anvilcraft.block.item.MultiphaseMatterBlockItem;
import dev.dubhe.anvilcraft.block.item.PlaceInWaterBlockItem;
import dev.dubhe.anvilcraft.block.item.RadiationBlockItem;
import dev.dubhe.anvilcraft.block.item.RedstoneWireBlockItem;
import dev.dubhe.anvilcraft.block.item.ResinBlockItem;
import dev.dubhe.anvilcraft.block.item.RuinsBlockItem;
import dev.dubhe.anvilcraft.block.item.ShulkerContainerBlockItem;
import dev.dubhe.anvilcraft.block.item.SimpleMultiPartBlockItem;
import dev.dubhe.anvilcraft.block.item.SmartBlockPlacerBlockItem;
import dev.dubhe.anvilcraft.block.item.StorageFluidPortBlockItem;
import dev.dubhe.anvilcraft.block.item.StoragePortBlockItem;
import dev.dubhe.anvilcraft.block.item.SuperHeavyBlockItem;
import dev.dubhe.anvilcraft.block.item.TradingStationBlockItem;
import dev.dubhe.anvilcraft.block.multipart.FlexibleMultiPartBlock;
import dev.dubhe.anvilcraft.block.multipart.SimpleMultiPartBlock;
import dev.dubhe.anvilcraft.block.plate.EntityCountPressurePlateBlock;
import dev.dubhe.anvilcraft.block.plate.EntityTypePressurePlateBlock;
import dev.dubhe.anvilcraft.block.plate.FireImmunePressurePlateBlock;
import dev.dubhe.anvilcraft.block.plate.HealthPercentPressurePlateBlock;
import dev.dubhe.anvilcraft.block.plate.ItemDurabilityPressurePlateBlock;
import dev.dubhe.anvilcraft.block.plate.PlayerHungerPressurePlateBlock;
import dev.dubhe.anvilcraft.block.plate.PlayerInHandItemDurabilityPressurePlateBlock;
import dev.dubhe.anvilcraft.block.plate.PlayerInventoryPressurePlateBlock;
import dev.dubhe.anvilcraft.block.plate.PowerLevelPressurePlateBlock;
import dev.dubhe.anvilcraft.block.plate.TimeCountedPressurePlateBlock;
import dev.dubhe.anvilcraft.block.sliding.ActivatorSlidingRailBlock;
import dev.dubhe.anvilcraft.block.sliding.DetectorSlidingRailBlock;
import dev.dubhe.anvilcraft.block.sliding.PoweredSlidingRailBlock;
import dev.dubhe.anvilcraft.block.sliding.SlidingRailBlock;
import dev.dubhe.anvilcraft.block.sliding.SlidingRailStopBlock;
import dev.dubhe.anvilcraft.block.state.Color;
import dev.dubhe.anvilcraft.block.state.Cube3x3PartHalf;
import dev.dubhe.anvilcraft.block.state.DirectionCube3x3PartHalf;
import dev.dubhe.anvilcraft.block.state.FragmentationDegree;
import dev.dubhe.anvilcraft.block.state.Orientation;
import dev.dubhe.anvilcraft.block.state.Vertical3PartHalf;
import dev.dubhe.anvilcraft.block.state.Vertical4PartHalf;
import dev.dubhe.anvilcraft.data.generator.PipeBlockStateGenerator;
import dev.dubhe.anvilcraft.data.generator.RedstoneWireBlockStateGenerator;
import dev.dubhe.anvilcraft.data.recipe.RegistrumBlockRecipeLoader;
import dev.dubhe.anvilcraft.init.item.ModComponents;
import dev.dubhe.anvilcraft.init.item.ModItemTags;
import dev.dubhe.anvilcraft.init.item.ModItems;
import dev.dubhe.anvilcraft.item.SingularityCrystalItem;
import dev.dubhe.anvilcraft.item.TeslaTowerItem;
import dev.dubhe.anvilcraft.item.property.component.Eternal;
import dev.dubhe.anvilcraft.item.property.component.StorageRef;
import dev.dubhe.anvilcraft.item.property.component.StoredItem;
import dev.dubhe.anvilcraft.loot.conditions.RandomChanceWithFortuneCondition;
import dev.dubhe.anvilcraft.util.DangerUtil;
import dev.dubhe.anvilcraft.util.DataGenUtil;
import dev.dubhe.anvilcraft.util.registrater.ModelProviderUtil;
import dev.dubhe.anvilcraft.util.registrater.PropertiesProviderUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ColorRGBA;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.Unbreakable;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.LevelBasedValue;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ColoredFallingBlock;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StainedGlassBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.DynamicLoot;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.CopyComponentsFunction;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.Tags;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;

import static dev.dubhe.anvilcraft.AnvilCraft.REGISTRUM;
import static dev.dubhe.anvilcraft.api.power.IPowerComponent.OVERLOAD;
import static dev.dubhe.anvilcraft.api.power.IPowerComponent.SWITCH;

@SuppressWarnings({"unused", "CodeBlock2Expr"})
public class ModBlocks {
    public static final BlockEntry<GiantAnvilBlock> GIANT_ANVIL = REGISTRUM.block("giant_anvil", GiantAnvilBlock::new)
        .initialProperties(() -> Blocks.ANVIL)
        .properties(p -> p.mapColor(MapColor.COLOR_GRAY))
        .properties(properties -> properties
            .noOcclusion()
            .isValidSpawn(Blocks::never)
            .strength(4.0F)
            .sound(GiantAnvilBlock.SOUND_TYPE)
            .explosionResistance(1200)
            .isViewBlocking(ModBlocks::never))
        .loot(SimpleMultiPartBlock::loot)
        .item(SimpleMultiPartBlockItem<Cube3x3PartHalf>::new)
        .properties(properties -> properties.stacksTo(16))
        .build()
        .blockstate(DataGenUtil::noExtraModelOrState)
        .tag(ModBlockTags.GIANT_ANVIL, BlockTags.MINEABLE_WITH_PICKAXE)
        .register();

    public static final BlockEntry<? extends Block> MAGNET_BLOCK = REGISTRUM.block("magnet_block", MagnetBlock::new)
        .lang("Block of Magnet")
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(p -> p.mapColor(MapColor.COLOR_GRAY))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .item()
        .tag(Tags.Items.STORAGE_BLOCKS, ModItemTags.STORAGE_BLOCKS_MAGNET)
        .build()
        .tag(
            BlockTags.MINEABLE_WITH_PICKAXE,
            ModBlockTags.MAGNET,
            BlockTags.NEEDS_STONE_TOOL,
            Tags.Blocks.STORAGE_BLOCKS,
            ModBlockTags.STORAGE_BLOCKS_MAGNET
        )
        .recipe(RegistrumBlockRecipeLoader::magnetBlock)
        .register();

    public static final BlockEntry<? extends Block> HOLLOW_MAGNET_BLOCK = REGISTRUM.block("hollow_magnet_block", HollowMagnetBlock::new)
        .lang("Hollowed Block of Magnet")
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(p -> p.mapColor(MapColor.COLOR_GRAY))
        .properties(properties -> properties.isValidSpawn(Blocks::never))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .simpleItem()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, ModBlockTags.MAGNET, BlockTags.NEEDS_STONE_TOOL)
        .recipe(RegistrumBlockRecipeLoader::hollowMagnetBlock)
        .register();

    public static final BlockEntry<? extends Block> FERRITE_CORE_MAGNET_BLOCK = REGISTRUM.block(
            "ferrite_core_magnet_block",
            FerriteCoreMagnetBlock::new
        )
        .lang("Ferrite-Cored Block of Magnet")
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(BlockBehaviour.Properties::randomTicks)
        .blockstate(DataGenUtil::noExtraModelOrState)
        .simpleItem()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, ModBlockTags.MAGNET, BlockTags.NEEDS_STONE_TOOL)
        .recipe(RegistrumBlockRecipeLoader::ferriteCoreMagnetBlock)
        .register();

    public static final BlockEntry<? extends Block> STAMPING_PLATFORM = REGISTRUM.block("stamping_platform", StampingPlatformBlock::new)
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(p -> p.mapColor(MapColor.COLOR_GRAY))
        .lang("Processing Table - Stamping")
        .properties(properties -> properties.isValidSpawn(Blocks::never))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .item()
        .model((context, provider) -> provider.withExistingParent(
            context.getName(),
            AnvilCraft.of("block/processing_table")
        ))
        .build()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .recipe(RegistrumBlockRecipeLoader::stampingPlatform)
        .register();

    public static final BlockEntry<? extends Block> CRUSHING_TABLE = REGISTRUM.block("crushing_table", CrushingTableBlock::new)
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .lang("Processing Table - Crushing")
        .properties(properties -> properties.isValidSpawn(Blocks::never))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .loot((tables, block) -> tables.add(block, LootTable.lootTable()
            .withPool(tables.applyExplosionCondition(block, LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1.0f))
                .add(LootItem.lootTableItem(ModBlocks.STAMPING_PLATFORM))))
            .withPool(tables.applyExplosionCondition(block, LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1.0f))
                .add(LootItem.lootTableItem(Items.GRINDSTONE))))))
        .item()
        .model((context, provider) -> provider.withExistingParent(
            context.getName(),
            AnvilCraft.of("block/processing_table_crushing")
        ))
        .build()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .register();

    public static final BlockEntry<SiftingTableBlock> SIFTING_TABLE = REGISTRUM.block("sifting_table", SiftingTableBlock::new)
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(p -> p.mapColor(MapColor.WOOD))
        .lang("Processing Table - Sifting")
        .properties(properties -> properties.isValidSpawn(Blocks::never))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .loot((tables, block) -> tables.add(block, LootTable.lootTable()
            .withPool(tables.applyExplosionCondition(block, LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1.0f))
                .add(LootItem.lootTableItem(ModBlocks.STAMPING_PLATFORM))))
            .withPool(tables.applyExplosionCondition(block, LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1.0f))
                .add(DynamicLoot.dynamicEntry(SiftingTableBlock.SIEVE_DROP))))))
        .item()
        .properties(p -> p.component(ModComponents.SIEVE, new StoredItem(new ItemStack(Items.SCAFFOLDING))))
        .model((context, provider) -> provider.withExistingParent(
            context.getName(),
            AnvilCraft.of("block/processing_table_sifting")
        ))
        .build()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .register();

    public static final BlockEntry<UnpackingTableBlock> UNPACKING_TABLE = REGISTRUM.block("unpacking_table", UnpackingTableBlock::new)
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .lang("Processing Table - Unpacking")
        .properties(properties -> properties.isValidSpawn(Blocks::never))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .loot((tables, block) -> tables.add(block, LootTable.lootTable()
            .withPool(tables.applyExplosionCondition(block, LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1.0f))
                .add(LootItem.lootTableItem(ModBlocks.STAMPING_PLATFORM))))
            .withPool(tables.applyExplosionCondition(block, LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1.0f))
                .add(LootItem.lootTableItem(Items.IRON_TRAPDOOR))))))
        .item()
        .model((context, provider) -> provider.withExistingParent(
            context.getName(),
            AnvilCraft.of("block/processing_table_unpacking")
        ))
        .build()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .register();

    public static final BlockEntry<FishTankBlock> FISH_TANK = REGISTRUM.block("fish_tank", FishTankBlock::new)
        .initialProperties(() -> Blocks.CAULDRON)
        .blockstate(DataGenUtil::noExtraModelOrState)
        .item(FishTankBlockItem::new)
        .build()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.CAULDRONS)
        .recipe(RegistrumBlockRecipeLoader::fishTank)
        .register();

    public static final BlockEntry<FluidTankBlock> FLUID_TANK = REGISTRUM.block("fluid_tank", FluidTankBlock::new)
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(properties -> properties.noOcclusion().isValidSpawn(Blocks::never))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .item(FluidTankBlockItem::new)
        .properties(properties -> properties.component(DataComponents.BLOCK_ENTITY_DATA, CustomData.EMPTY))
        .build()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .recipe(RegistrumBlockRecipeLoader::fluidTank)
        .register();

    public static final BlockEntry<LargeFluidTankBlock> LARGE_FLUID_TANK = REGISTRUM.block(
            "large_fluid_tank",
            LargeFluidTankBlock::new
        )
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(properties -> properties
            .isSuffocating(ModBlocks::never)
            .noOcclusion()
            .isValidSpawn(Blocks::never)
            .isViewBlocking(ModBlocks::never))
        .loot(SimpleMultiPartBlock::loot)
        .item(LargeFluidTankBlockItem::new)
        .properties(properties -> properties
            .stacksTo(16)
            .component(DataComponents.BLOCK_ENTITY_DATA, CustomData.EMPTY))
        .build()
        .blockstate(DataGenUtil::noExtraModelOrState)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .register();

    public static final BlockEntry<LargeCauldronBlock> LARGE_CAULDRON = REGISTRUM.block(
            "large_cauldron",
            LargeCauldronBlock::new
        )
        .lang("Large Cauldron")
        .initialProperties(() -> Blocks.CAULDRON)
        .properties(properties -> properties
            .forceSolidOn()
            .noOcclusion()
            .isValidSpawn(Blocks::never)
            .explosionResistance(1200f)
            .isViewBlocking(ModBlocks::never))
        .loot(SimpleMultiPartBlock::loot)
        .item(LargeCauldronBlock.Item::new)
        .properties(properties -> properties.stacksTo(16))
        .build()
        .blockstate(DataGenUtil::noExtraModelOrState)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.CAULDRONS)
        .register();

    public static final BlockEntry<DrainBlock> DRAIN = REGISTRUM.block("drain", DrainBlock::new)
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .lang("Drain")
        .properties(properties -> properties.noOcclusion().sound(SoundType.METAL))
        .blockstate(DataGenUtil::simple)
        .simpleItem()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .register();

    public static final BlockEntry<PumpBlock> PUMP = REGISTRUM.block("pump", PumpBlock::new)
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(properties -> properties.noOcclusion().sound(SoundType.METAL))
        .blockstate((ctx, provider) -> {
            provider.getVariantBuilder(ctx.get()).forAllStates(state -> {
                boolean powered = state.getValue(PumpBlock.POWERED);
                boolean overload = state.getValue(PumpBlock.OVERLOAD);
                Orientation orientation = state.getValue(PumpBlock.ORIENTATION);

                String modelName;
                if (overload) {
                    modelName = "block/pump_overload";
                } else if (powered) {
                    modelName = "block/pump_off";
                } else {
                    modelName = "block/pump_base";
                }

                var model = provider.models().getExistingFile(AnvilCraft.of(modelName));

                return ConfiguredModel.builder()
                    .modelFile(model)
                    .rotationX((int) -orientation.getXRotation())
                    .rotationY((int) orientation.getYRotation())
                    .build();
            });
        })
        .simpleItem()
        .recipe(RegistrumBlockRecipeLoader::pump)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.ENCHANTMENT_POWER_TRANSMITTER)
        .register();

    public static final BlockEntry<ControlValveBlock> CONTROL_VALVE = REGISTRUM.block("control_valve", ControlValveBlock::new)
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .lang("Control Valve")
        .properties(properties -> properties.noOcclusion().sound(SoundType.METAL))
        .blockstate((ctx, provider) -> {
            var model = provider.models().getExistingFile(AnvilCraft.of("block/control_valve"));
            provider.getVariantBuilder(ctx.get()).forAllStates(state -> {
                Direction.Axis axis = state.getValue(ControlValveBlock.AXIS);
                int rotX = axis == Direction.Axis.Y ? 90 : 0;
                int rotY = axis == Direction.Axis.X ? 90 : 0;
                return ConfiguredModel.builder()
                    .modelFile(model)
                    .rotationX(rotX)
                    .rotationY(rotY)
                    .build();
            });
        })
        .item()
        .model((ctx, provider) ->
            provider.withExistingParent(provider.name(ctx), AnvilCraft.of("block/control_valve_item")))
        .build()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.ENCHANTMENT_POWER_TRANSMITTER)
        .register();

    public static final BlockEntry<PipeStraightBlock> PIPE_STRAIGHT = REGISTRUM.block("pipe_straight", PipeStraightBlock::new)
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(properties -> properties.noOcclusion().sound(SoundType.METAL))
        .blockstate(PipeBlockStateGenerator::pipeStraightBlock)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.ENCHANTMENT_POWER_TRANSMITTER)
        .register();

    public static final BlockEntry<PipeCornerBlock> PIPE_CORNER = REGISTRUM.block("pipe_corner", PipeCornerBlock::new)
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(properties -> properties.noOcclusion().sound(SoundType.METAL))
        .blockstate(PipeBlockStateGenerator::pipeCornerBlock)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.ENCHANTMENT_POWER_TRANSMITTER)
        .register();

    public static final BlockEntry<PipeNodeBlock> PIPE_NODE = REGISTRUM.block("pipe_node", PipeNodeBlock::new)
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(properties -> properties.noOcclusion().sound(SoundType.METAL))
        .blockstate(PipeBlockStateGenerator::pipeNodeBlock)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.ENCHANTMENT_POWER_TRANSMITTER)
        .register();

    public static final BlockEntry<PipeStraightBlock> GLASS_PIPE_STRAIGHT = REGISTRUM
        .block("glass_pipe_straight", properties -> new PipeStraightBlock(properties, true))
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .lang("Glass Pipe Straight")
        .properties(properties -> properties.noOcclusion().sound(SoundType.METAL))
        .blockstate(PipeBlockStateGenerator::glassPipeStraightBlock)
        .loot((tables, block) -> tables.dropOther(block, ModItems.PIPE))
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.ENCHANTMENT_POWER_TRANSMITTER)
        .register();

    public static final BlockEntry<PipeCornerBlock> GLASS_PIPE_CORNER = REGISTRUM
        .block("glass_pipe_corner", properties -> new PipeCornerBlock(properties, true))
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .lang("Glass Pipe Corner")
        .properties(properties -> properties.noOcclusion().sound(SoundType.METAL))
        .blockstate(PipeBlockStateGenerator::glassPipeCornerBlock)
        .loot((tables, block) -> tables.dropOther(block, ModItems.PIPE))
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.ENCHANTMENT_POWER_TRANSMITTER)
        .register();

    public static final BlockEntry<PipeNodeBlock> GLASS_PIPE_NODE = REGISTRUM
        .block("glass_pipe_node", properties -> new PipeNodeBlock(properties, true))
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .lang("Glass Pipe Node")
        .properties(properties -> properties.noOcclusion().sound(SoundType.METAL))
        .blockstate(PipeBlockStateGenerator::glassPipeNodeBlock)
        .loot((tables, block) -> tables.dropOther(block, ModItems.PIPE))
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.ENCHANTMENT_POWER_TRANSMITTER)
        .register();

    public static final BlockEntry<? extends Block> CORRUPTED_BEACON = REGISTRUM.block("corrupted_beacon", CorruptedBeaconBlock::new)
        .initialProperties(() -> Blocks.BEACON)
        .properties(p -> p.mapColor(MapColor.COLOR_PURPLE))
        .properties(properties -> properties.isValidSpawn(Blocks::never))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .simpleItem()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .register();

    public static final BlockEntry<? extends Block> NEUTRON_IRRADIATOR = REGISTRUM.block("neutron_irradiator", NeutronIrradiatorBlock::new)
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .blockstate(DataGenUtil::noExtraModelOrState)
        .properties(properties -> properties.strength(50.0f, 1200f).lightLevel(state -> 7).emissiveRendering(ModBlocks::always))
        .recipe(RegistrumBlockRecipeLoader::neutronIrradiator)
        .tag(BlockTags.WITHER_IMMUNE, BlockTags.DRAGON_IMMUNE, BlockTags.MINEABLE_WITH_PICKAXE)
        .item()
        .properties(Item.Properties::fireResistant)
        .build()
        .register();

    public static final BlockEntry<? extends SpectralAnvilBlock> SPECTRAL_ANVIL = REGISTRUM.block(
            "spectral_anvil",
            SpectralAnvilBlock::new
        )
        .initialProperties(() -> Blocks.GLASS)
        .properties(properties -> properties.mapColor(MapColor.TERRACOTTA_BLUE)
            .isValidSpawn(Blocks::never)
            .requiresCorrectToolForDrops()
            .strength(5.0F, 1200.0F)
            .sound(SoundType.ANVIL))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .item()
        .tag(ItemTags.ANVIL)
        .build()
        .tag(BlockTags.ANVIL, ModBlockTags.NON_MAGNETIC, ModBlockTags.CANT_BROKEN_ANVIL, BlockTags.MINEABLE_WITH_PICKAXE)
        .register();

    public static final BlockEntry<NeoforgeBlock> NEOFORGE = REGISTRUM
        .block("neoforge", NeoforgeBlock::new)
        .initialProperties(() -> Blocks.CAKE)
        .properties(p -> p.mapColor(MapColor.COLOR_ORANGE))
        .lang("NeoForge")
        .blockstate(DataGenUtil::noExtraModelOrState)
        .item()
        .tag(ItemTags.ANVIL)
        .build()
        .tag(BlockTags.ANVIL, ModBlockTags.NON_MAGNETIC, ModBlockTags.CANT_BROKEN_ANVIL)
        .recipe(RegistrumBlockRecipeLoader::neoforge)
        .register();

    public static final BlockEntry<? extends Block> ROYAL_ANVIL = REGISTRUM.block("royal_anvil", RoyalAnvilBlock::new)
        .recipe(RegistrumBlockRecipeLoader::royalAnvil)
        .initialProperties(() -> Blocks.ANVIL)
        .properties(properties -> properties.isValidSpawn(Blocks::never).strength(5.0f, 1200f))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .item()
        .tag(ItemTags.ANVIL)
        .build()
        .tag(BlockTags.ANVIL, ModBlockTags.CANT_BROKEN_ANVIL, BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.NEEDS_IRON_TOOL)
        .register();

    public static final BlockEntry<? extends Block> ROYAL_GRINDSTONE = REGISTRUM.block("royal_grindstone", RoyalGrindstoneBlock::new)
        .recipe(RegistrumBlockRecipeLoader::royalGrindstone)
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(properties -> properties.isValidSpawn(Blocks::never).strength(5.0f, 1200f))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .simpleItem()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.NEEDS_IRON_TOOL)
        .register();

    public static final BlockEntry<? extends Block> ROYAL_SMITHING_TABLE = REGISTRUM.block(
            "royal_smithing_table",
            RoyalSmithingTableBlock::new
        )
        .recipe(RegistrumBlockRecipeLoader::royalSmithingTable)
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(properties -> properties.strength(5.0f, 1200f))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .simpleItem()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.NEEDS_IRON_TOOL)
        .register();

    public static final BlockEntry<FrostAnvilBlock> FROST_ANVIL = REGISTRUM
        .block("frost_anvil", FrostAnvilBlock::new)
        .recipe(RegistrumBlockRecipeLoader::frostAnvil)
        .initialProperties(() -> Blocks.ANVIL)
        .properties(p -> p.mapColor(MapColor.CLAY))
        .tag(
            BlockTags.ANVIL,
            ModBlockTags.CANT_BROKEN_ANVIL,
            BlockTags.MINEABLE_WITH_PICKAXE,
            BlockTags.NEEDS_DIAMOND_TOOL
        )
        .properties(properties -> properties
            .isValidSpawn(Blocks::never)
            .lightLevel(state -> 9)
            .noOcclusion()
            .emissiveRendering(ModBlocks::always)
            .strength(50.0f, 1200f)
        )
        .blockstate(DataGenUtil::noExtraModelOrState)
        .item()
        .tag(ItemTags.ANVIL)
        .build()
        .register();

    public static final BlockEntry<FrostGrindstoneBlock> FROST_GRINDSTONE = REGISTRUM
        .block("frost_grindstone", FrostGrindstoneBlock::new)
        .recipe(RegistrumBlockRecipeLoader::frostGrindstone)
        .tag(
            BlockTags.MINEABLE_WITH_PICKAXE,
            BlockTags.NEEDS_DIAMOND_TOOL
        )
        .initialProperties(() -> Blocks.NETHERITE_BLOCK)
        .properties(p -> p.mapColor(MapColor.CLAY))
        .properties(properties -> properties.lightLevel(state -> 9).noOcclusion().emissiveRendering(ModBlocks::always))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .simpleItem()
        .register();

    public static final BlockEntry<AutoEnchantingTableBlock> AUTO_ENCHANTING_TABLE = REGISTRUM
        .block("auto_enchanting_table", AutoEnchantingTableBlock::new)
        .recipe(RegistrumBlockRecipeLoader::autoEnchantingTable)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .initialProperties(() -> Blocks.ENCHANTING_TABLE)
        .properties(p -> p.mapColor(MapColor.COLOR_CYAN))
        .properties(properties -> properties.noOcclusion().isValidSpawn(Blocks::never))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .simpleItem()
        .register();

    public static final BlockEntry<FrostSmithingTableBlock> FROST_SMITHING_TABLE = REGISTRUM
        .block("frost_smithing_table", FrostSmithingTableBlock::new)
        .recipe(RegistrumBlockRecipeLoader::frostSmithingTable)
        .tag(
            BlockTags.MINEABLE_WITH_PICKAXE,
            BlockTags.NEEDS_DIAMOND_TOOL
        )
        .initialProperties(() -> Blocks.NETHERITE_BLOCK)
        .properties(p -> p.mapColor(MapColor.CLAY))
        .properties(properties -> properties.lightLevel(state -> 9).noOcclusion().emissiveRendering(ModBlocks::always))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .simpleItem()
        .register();

    public static final BlockEntry<EmberAnvilBlock> EMBER_ANVIL = REGISTRUM.block("ember_anvil", EmberAnvilBlock::new)
        .recipe(RegistrumBlockRecipeLoader::emberAnvil)
        .initialProperties(() -> Blocks.ANVIL)
        .properties(p -> p.mapColor(MapColor.TERRACOTTA_YELLOW))
        .tag(
            BlockTags.WITHER_IMMUNE,
            BlockTags.DRAGON_IMMUNE,
            BlockTags.ANVIL,
            ModBlockTags.CANT_BROKEN_ANVIL,
            BlockTags.MINEABLE_WITH_PICKAXE,
            BlockTags.NEEDS_DIAMOND_TOOL
        )
        .properties(properties -> properties
            .isValidSpawn(Blocks::never)
            .lightLevel(state -> 9)
            .noOcclusion()
            .emissiveRendering(ModBlocks::always)
            .strength(50.0f, 1200f)
        )
        .blockstate(DataGenUtil::noExtraModelOrState)
        .item()
        .properties(Item.Properties::fireResistant)
        .tag(ItemTags.ANVIL, ModItemTags.AUTO_ENCHANTING_TABLE_PRIMERS)
        .build()
        .register();

    public static final BlockEntry<EmberGrindstoneBlock> EMBER_GRINDSTONE = REGISTRUM.block("ember_grindstone", EmberGrindstoneBlock::new)
        .recipe(RegistrumBlockRecipeLoader::emberGrindstone)
        .tag(BlockTags.WITHER_IMMUNE, BlockTags.DRAGON_IMMUNE, BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.NEEDS_DIAMOND_TOOL)
        .initialProperties(() -> Blocks.NETHERITE_BLOCK)
        .properties(p -> p.mapColor(MapColor.TERRACOTTA_YELLOW))
        .properties(properties -> properties.lightLevel(state -> 9).noOcclusion().emissiveRendering(ModBlocks::always))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .item()
        .properties(Item.Properties::fireResistant)
        .build()
        .register();

    public static final BlockEntry<EmberSmithingTableBlock> EMBER_SMITHING_TABLE = REGISTRUM.block(
            "ember_smithing_table",
            EmberSmithingTableBlock::new
        )
        .recipe(RegistrumBlockRecipeLoader::emberSmithingTable)
        .tag(BlockTags.WITHER_IMMUNE, BlockTags.DRAGON_IMMUNE, BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.NEEDS_DIAMOND_TOOL)
        .initialProperties(() -> Blocks.NETHERITE_BLOCK)
        .properties(p -> p.mapColor(MapColor.TERRACOTTA_YELLOW))
        .properties(properties -> properties.lightLevel(state -> 9).noOcclusion().emissiveRendering(ModBlocks::always))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .item()
        .properties(Item.Properties::fireResistant)
        .build()
        .register();

    public static final BlockEntry<TranscendenceAnvilBlock> TRANSCENDENCE_ANVIL = REGISTRUM.block(
            "transcendence_anvil",
            TranscendenceAnvilBlock::new
        )
        .initialProperties(() -> Blocks.ANVIL)
        .properties(p -> p.mapColor(MapColor.COLOR_PURPLE))
        .tag(
            BlockTags.WITHER_IMMUNE,
            BlockTags.DRAGON_IMMUNE,
            BlockTags.ANVIL,
            ModBlockTags.CANT_BROKEN_ANVIL,
            BlockTags.MINEABLE_WITH_PICKAXE,
            BlockTags.NEEDS_DIAMOND_TOOL,
            ModBlockTags.COLLISION_IMMUNE
        )
        .properties(properties -> properties
            .isValidSpawn(Blocks::never)
            .lightLevel(state -> 9)
            .noOcclusion()
            .emissiveRendering(ModBlocks::always)
            .strength(50.0f, 1200f)
        )
        .blockstate(DataGenUtil::noExtraModelOrState)
        .item()
        .properties(properties -> properties
            .fireResistant()
            .rarity(Rarity.EPIC)
            .component(ModComponents.ETERNAL, Eternal.INSTANCE)
            .component(DataComponents.UNBREAKABLE, new Unbreakable(true))
        )
        .tag(ItemTags.ANVIL, ModItemTags.EXPLOSION_PROOF, ModItemTags.AUTO_ENCHANTING_TABLE_PRIMERS)
        .build()
        .register();

    public static final BlockEntry<TranscendenceGrindstoneBlock> TRANSCENDENCE_GRINDSTONE = REGISTRUM.block(
            "transcendence_grindstone",
            TranscendenceGrindstoneBlock::new
        )
        .initialProperties(() -> Blocks.NETHERITE_BLOCK)
        .properties(p -> p.mapColor(MapColor.COLOR_PURPLE))
        .tag(
            BlockTags.WITHER_IMMUNE,
            BlockTags.DRAGON_IMMUNE,
            BlockTags.MINEABLE_WITH_PICKAXE,
            BlockTags.NEEDS_DIAMOND_TOOL,
            ModBlockTags.COLLISION_IMMUNE
        )
        .properties(properties -> properties
            .lightLevel(state -> 9)
            .noOcclusion()
            .emissiveRendering(ModBlocks::always)
            .strength(50.0f, 1200f)
        )
        .blockstate(DataGenUtil::noExtraModelOrState)
        .item()
        .properties(properties -> properties
            .fireResistant()
            .rarity(Rarity.EPIC)
            .component(ModComponents.ETERNAL, Eternal.INSTANCE)
            .component(DataComponents.UNBREAKABLE, new Unbreakable(true))
        )
        .tag(ModItemTags.EXPLOSION_PROOF)
        .build()
        .register();

    public static final BlockEntry<TranscendenceSmithingTableBlock> TRANSCENDENCE_SMITHING_TABLE = REGISTRUM.block(
            "transcendence_smithing_table",
            TranscendenceSmithingTableBlock::new
        )
        .lang("Transcendence Smithing Table")
        .initialProperties(() -> Blocks.NETHERITE_BLOCK)
        .properties(p -> p.mapColor(MapColor.COLOR_PURPLE))
        .tag(
            BlockTags.WITHER_IMMUNE,
            BlockTags.DRAGON_IMMUNE,
            BlockTags.MINEABLE_WITH_PICKAXE,
            BlockTags.NEEDS_DIAMOND_TOOL,
            ModBlockTags.COLLISION_IMMUNE
        )
        .properties(properties -> properties
            .lightLevel(state -> 9)
            .noOcclusion()
            .emissiveRendering(ModBlocks::always)
            .strength(50.0f, 1200f)
        )
        .blockstate(DataGenUtil::noExtraModelOrState)
        .item()
        .properties(properties -> properties
            .fireResistant()
            .rarity(Rarity.EPIC)
            .component(ModComponents.ETERNAL, Eternal.INSTANCE)
            .component(DataComponents.UNBREAKABLE, new Unbreakable(true))
        )
        .tag(ModItemTags.EXPLOSION_PROOF)
        .build()
        .register();

    public static final BlockEntry<? extends Block> BURNING_HEATER = REGISTRUM.block("burning_heater", BurningHeaterBlock::new)
        .lang("Burning Heater")
        .initialProperties(ModBlocks.MAGNET_BLOCK)
        .properties(p -> p.mapColor(MapColor.COLOR_BROWN))
        .properties(properties -> properties.isValidSpawn(Blocks::never)
            .lightLevel(state -> state.getValue(BurningHeaterBlock.LEVEL) > 0 ? 15 : 0))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .item()
        .build()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .register();

    public static final BlockEntry<? extends Block> HEATER = REGISTRUM.block("heater", HeaterBlock::new)
        .initialProperties(ModBlocks.MAGNET_BLOCK)
        .lang("Electric Heater")
        .properties(properties -> properties.isValidSpawn(Blocks::never)
            .noOcclusion()
            .lightLevel(state -> state.getValue(OVERLOAD) || state.getValue(BlockStateProperties.POWERED) ? 0 : 15))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .item()
        .build()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .recipe(RegistrumBlockRecipeLoader::heater)
        .register();

    public static final BlockEntry<TransmissionPoleBlock> TRANSMISSION_POLE = REGISTRUM.block(
            "transmission_pole",
            TransmissionPoleBlock::new
        )
        .initialProperties(ModBlocks.MAGNET_BLOCK)
        .properties(p -> p.mapColor(MapColor.TERRACOTTA_LIGHT_GRAY))
        .properties(properties -> properties.isValidSpawn(Blocks::never).noOcclusion().lightLevel(state -> {
            if (state.getValue(TransmissionPoleBlock.HALF) != Vertical3PartHalf.TOP) return 0;
            if (state.getValue(SWITCH) == Switch.OFF) return 0;
            if (state.getValue(OVERLOAD)) return 6;
            return 15;
        }))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .item(SimpleMultiPartBlockItem<Vertical3PartHalf>::new)
        .model(DataGenUtil::noExtraModelOrState)
        .build()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .recipe(RegistrumBlockRecipeLoader::transmissionPole)
        .loot(SimpleMultiPartBlock::loot)
        .register();

    public static final BlockEntry<? extends Block> REMOTE_TRANSMISSION_POLE = REGISTRUM.block(
            "remote_transmission_pole",
            RemoteTransmissionPoleBlock::new
        )
        .initialProperties(ModBlocks.MAGNET_BLOCK)
        .properties(p -> p.mapColor(MapColor.STONE))
        .loot(SimpleMultiPartBlock::loot)
        .properties(properties -> properties.isValidSpawn(Blocks::never).noOcclusion().lightLevel(state -> {
            if (state.getValue(RemoteTransmissionPoleBlock.HALF) != Vertical4PartHalf.TOP) return 0;
            if (state.getValue(SWITCH) == Switch.OFF) return 0;
            if (state.getValue(OVERLOAD)) return 6;
            return 15;
        }))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .item(SimpleMultiPartBlockItem<Vertical4PartHalf>::new)
        .model(DataGenUtil::noExtraModelOrState)
        .build()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .recipe(RegistrumBlockRecipeLoader::remoteTransmissionPole)
        .register();

    public static final BlockEntry<TeslaTowerBlock> TESLA_TOWER = REGISTRUM.block("tesla_tower", TeslaTowerBlock::new)
        .initialProperties(ModBlocks.MAGNET_BLOCK)
        .properties(p -> p.mapColor(MapColor.WOOD))
        .loot(SimpleMultiPartBlock::loot)
        .properties(properties -> properties.isValidSpawn(Blocks::never).noOcclusion().lightLevel(state -> {
            if (state.getValue(TeslaTowerBlock.HALF) != Vertical4PartHalf.TOP) return 0;
            if (state.getValue(SWITCH) == Switch.OFF) return 0;
            if (state.getValue(OVERLOAD)) return 6;
            return 15;
        }))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .item(TeslaTowerItem::new)
        .model((ctx, provider) -> {
            provider.blockItem(ctx, "_overall");
        })
        .build()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .recipe(RegistrumBlockRecipeLoader::teslaTower)
        .register();

    public static final BlockEntry<InductionLightBlock> INDUCTION_LIGHT = REGISTRUM.block("induction_light", InductionLightBlock::new)
        .initialProperties(ModBlocks.MAGNET_BLOCK)
        .properties(p -> p.mapColor(MapColor.COLOR_LIGHT_GRAY))
        .properties(properties -> properties.noOcclusion().isValidSpawn(Blocks::never).lightLevel(state -> {
            if (state.getValue(InductionLightBlock.POWERED)) return 0;
            if (state.getValue(InductionLightBlock.OVERLOAD)) return 7;
            return 15;
        }))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .simpleItem()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .recipe(RegistrumBlockRecipeLoader::inductionLight)
        .register();

    public static final BlockEntry<ChargeCollectorBlock> CHARGE_COLLECTOR = REGISTRUM.block("charge_collector", ChargeCollectorBlock::new)
        .simpleItem()
        .properties(BlockBehaviour.Properties::noOcclusion)
        .blockstate(DataGenUtil::noExtraModelOrState)
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .recipe(RegistrumBlockRecipeLoader::chargeCollector)
        .register();

    public static final BlockEntry<HeatCollectorBlock> HEAT_COLLECTOR = REGISTRUM.block("heat_collector", HeatCollectorBlock::new)
        .item(HeatCollectorBlockItem::new)
        .build()
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(properties -> properties.noOcclusion().isValidSpawn(Blocks::never))
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .blockstate(DataGenUtil::noExtraModelOrState)
        .recipe(RegistrumBlockRecipeLoader::heatCollector)
        .register();

    public static final BlockEntry<InfiniteCollectorBlock> INFINITE_COLLECTOR =
        REGISTRUM.block("infinite_collector", InfiniteCollectorBlock::new)
            .initialProperties(() -> Blocks.NETHERITE_BLOCK)
            .properties(p -> p.mapColor(MapColor.COLOR_PURPLE))
            .properties(properties -> properties
                .noOcclusion()
                .isValidSpawn(Blocks::never)
                .lightLevel(state -> 7)
                .emissiveRendering(ModBlocks::always)
                .strength(50.0F, 1200.0F)
            )
            .tag(
                BlockTags.MINEABLE_WITH_PICKAXE,
                BlockTags.WITHER_IMMUNE,
                BlockTags.DRAGON_IMMUNE,
                Tags.Blocks.NEEDS_NETHERITE_TOOL,
                ModBlockTags.COLLISION_IMMUNE
            )
            .blockstate(DataGenUtil::noExtraModelOrState)
            .item(InfiniteCollectorBlockItem::new)
            .properties(properties -> properties.fireResistant().rarity(Rarity.EPIC)
                .component(ModComponents.ETERNAL, Eternal.INSTANCE)
                .component(DataComponents.UNBREAKABLE, new Unbreakable(true)))
            .tag(ModItemTags.EXPLOSION_PROOF)
            .build()
            .recipe(RegistrumBlockRecipeLoader::infiniteCollector)
            .register();

    public static final BlockEntry<VoidEnergyCollectorBlock> VOID_ENERGY_COLLECTOR = REGISTRUM.block(
            "void_energy_collector",
            VoidEnergyCollectorBlock::new
        )
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(properties -> properties.noOcclusion().isValidSpawn(Blocks::never).explosionResistance(1200f))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .simpleItem()
        .recipe(RegistrumBlockRecipeLoader::voidEnergyCollector)
        .register();

    public static final BlockEntry<FeCollectorBlock> FE_COLLECTOR = REGISTRUM.block("fe_collector", FeCollectorBlock::new)
        .simpleItem()
        .properties(BlockBehaviour.Properties::noOcclusion)
        .lang("FE Collector")
        .blockstate((ctx, provider) -> {
            var model = provider.models().getExistingFile(AnvilCraft.of("block/fe_collector_base"));
            provider.getVariantBuilder(ctx.get()).forAllStates(state -> {
                int y = state.getValue(BlockStateProperties.HORIZONTAL_AXIS) == Direction.Axis.X ? 0 : 90;
                return ConfiguredModel.builder().modelFile(model).rotationY(y).build();
            });
        })
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .recipe(RegistrumBlockRecipeLoader::feCollector)
        .register();

    public static final BlockEntry<HeliostatsBlock> HELIOSTATS = REGISTRUM.block("heliostats", HeliostatsBlock::new)
        .initialProperties(() -> Blocks.GLASS)
        .properties(p -> p.mapColor(MapColor.METAL))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .defaultLoot()
        .item(HeliostatsItem::new)
        .model((a, b) -> {
        })
        .build()
        .recipe(RegistrumBlockRecipeLoader::heliostats)
        .register();

    public static final BlockEntry<LoadMonitorBlock> LOAD_MONITOR = REGISTRUM.block("load_monitor", LoadMonitorBlock::new)
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(properties -> properties.isValidSpawn(Blocks::never).lightLevel(state -> {
            if (state.getValue(OVERLOAD)) {
                return 6;
            } else {
                return 15;
            }
        }).noOcclusion())
        .blockstate(DataGenUtil::noExtraModelOrState)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .item()
        .model((ctx, provider) -> provider.blockItem(ctx, "_0"))
        .build()
        .recipe(RegistrumBlockRecipeLoader::loadMonitor)
        .register();

    public static final BlockEntry<PowerConverterSmallBlock> POWER_CONVERTER_SMALL = REGISTRUM.block(
            "power_converter_small",
            PowerConverterSmallBlock::new
        )
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(properties -> properties.isValidSpawn(Blocks::never).lightLevel(state -> {
            if (state.getValue(OVERLOAD) || state.getValue(BlockStateProperties.POWERED)) {
                return 6;
            } else {
                return 15;
            }
        }))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .tag(ModBlockTags.POWER_CONVERTER)
        .recipe(RegistrumBlockRecipeLoader::powerConverterSmall)
        .item()
        .model((ctx, provider) -> provider.blockItem(ctx))
        .tag(ModItemTags.POWER_CONVERTER)
        .build()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .register();

    public static final BlockEntry<PowerConverterMiddleBlock> POWER_CONVERTER_MIDDLE = REGISTRUM.block(
            "power_converter_middle",
            PowerConverterMiddleBlock::new
        )
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(properties -> properties.isValidSpawn(Blocks::never).lightLevel(state -> {
            if (state.getValue(OVERLOAD) || state.getValue(BlockStateProperties.POWERED)) {
                return 6;
            } else {
                return 15;
            }
        }))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .tag(ModBlockTags.POWER_CONVERTER)
        .recipe(RegistrumBlockRecipeLoader::powerConverterMiddle)
        .item()
        .model((ctx, provider) -> provider.blockItem(ctx))
        .tag(ModItemTags.POWER_CONVERTER)
        .build()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .register();

    public static final BlockEntry<PowerConverterBigBlock> POWER_CONVERTER_BIG = REGISTRUM.block(
            "power_converter_big",
            PowerConverterBigBlock::new
        )
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(properties -> properties.isValidSpawn(Blocks::never).lightLevel(state -> {
            if (state.getValue(OVERLOAD) || state.getValue(BlockStateProperties.POWERED)) {
                return 6;
            } else {
                return 15;
            }
        }))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .tag(ModBlockTags.POWER_CONVERTER)
        .recipe(RegistrumBlockRecipeLoader::powerConverterBig)
        .item()
        .model((ctx, provider) -> provider.blockItem(ctx))
        .tag(ModItemTags.POWER_CONVERTER)
        .build()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .register();

    public static final BlockEntry<PowerConverterSuperBigBlock> POWER_CONVERTER_SUPER_BIG = REGISTRUM.block(
            "power_converter_super_big",
            PowerConverterSuperBigBlock::new
        )
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(properties -> properties.isValidSpawn(Blocks::never).lightLevel(state -> {
            if (state.getValue(OVERLOAD) || state.getValue(BlockStateProperties.POWERED)) {
                return 6;
            } else {
                return 15;
            }
        }))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .tag(ModBlockTags.POWER_CONVERTER)
        .recipe(RegistrumBlockRecipeLoader::powerConverterSuperBig)
        .item()
        .model((ctx, provider) -> provider.blockItem(ctx))
        .tag(ModItemTags.POWER_CONVERTER)
        .build()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .register();

    public static final BlockEntry<PowerConverterExtremelyBigBlock> POWER_CONVERTER_EXTREMELY_BIG = REGISTRUM.block(
            "power_converter_extremely_big",
            PowerConverterExtremelyBigBlock::new
        )
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(properties -> properties.isValidSpawn(Blocks::never).lightLevel(state -> {
            if (state.getValue(OVERLOAD) || state.getValue(BlockStateProperties.POWERED)) {
                return 6;
            } else {
                return 15;
            }
        }))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .tag(ModBlockTags.POWER_CONVERTER)
        .recipe(RegistrumBlockRecipeLoader::powerConverterExtremelyBig)
        .item()
        .model((ctx, provider) -> provider.blockItem(ctx))
        .tag(ModItemTags.POWER_CONVERTER)
        .build()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .register();

    public static final BlockEntry<PiezoelectricCrystalBlock> PIEZOELECTRIC_CRYSTAL = REGISTRUM.block(
            "piezoelectric_crystal",
            PiezoelectricCrystalBlock::new
        )
        .simpleItem()
        .blockstate(DataGenUtil::noExtraModelOrState)
        .initialProperties(() -> Blocks.GLASS)
        .properties(BlockBehaviour.Properties::noOcclusion)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .recipe(RegistrumBlockRecipeLoader::piezoelectricCrystal)
        .register();

    public static final BlockEntry<? extends Block> BATCH_CRAFTER = REGISTRUM.block("batch_crafter", BatchCrafterBlock::new)
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(properties -> properties.noOcclusion().isValidSpawn(Blocks::never))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .recipe(RegistrumBlockRecipeLoader::batchCrafter)
        .simpleItem()
        .onRegister(block -> BaseBatchCraftingBlock.registerBatchCrafting(() -> block))
        .register();

    public static final BlockEntry<? extends Block> BATCH_CUTTER = REGISTRUM.block("batch_cutter", BatchCutterBlock::new)
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(properties -> properties.noOcclusion().isValidSpawn(Blocks::never))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .recipe(RegistrumBlockRecipeLoader::batchCutter)
        .simpleItem()
        .onRegister(block -> BaseBatchCraftingBlock.registerBatchCrafting(() -> block))
        .register();

    public static final BlockEntry<ItemCollectorBlock> ITEM_COLLECTOR = REGISTRUM.block("item_collector", ItemCollectorBlock::new)
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(p -> p.mapColor(MapColor.COLOR_GRAY))
        .properties(properties -> properties.isValidSpawn(Blocks::never).explosionResistance(15F))
        .simpleItem()
        .blockstate(DataGenUtil::noExtraModelOrState)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .recipe(RegistrumBlockRecipeLoader::itemCollector)
        .register();

    public static final BlockEntry<ExpCollectorBlock> EXP_COLLECTOR = REGISTRUM
        .block("exp_collector", ExpCollectorBlock::new)
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .lang("EXP Collector")
        .properties(properties -> properties
            .noOcclusion()
            .isValidSpawn(Blocks::never)
        )
        .simpleItem()
        .blockstate(DataGenUtil::noExtraModelOrState)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .recipe(RegistrumBlockRecipeLoader::expCollectorBlock)
        .register();

    public static final BlockEntry<ChargerBlock> CHARGER = REGISTRUM.block("charger", ChargerBlock::new)
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(properties -> properties.noOcclusion().isValidSpawn(Blocks::never))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .simpleItem()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .recipe(RegistrumBlockRecipeLoader::charger)
        .register();

    public static final BlockEntry<DischargerBlock> DISCHARGER = REGISTRUM.block("discharger", DischargerBlock::new)
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(properties -> properties.noOcclusion().isValidSpawn(Blocks::never))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .simpleItem()
        .blockstate(DataGenUtil::noExtraModelOrState)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .recipe(RegistrumBlockRecipeLoader::discharger)
        .register();

    public static final BlockEntry<BlockDevourerBlock> BLOCK_DEVOURER = REGISTRUM.block("block_devourer", BlockDevourerBlock::new)
        .item()
        .properties(properties -> properties.fireResistant().rarity(Rarity.UNCOMMON))
        .build()
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(properties -> properties.noOcclusion().isValidSpawn(Blocks::never).explosionResistance(1200f))
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .blockstate(DataGenUtil::noExtraModelOrState)
        .recipe(RegistrumBlockRecipeLoader::blockDevourer)
        .register();

    public static final BlockEntry<BlockPlacerBlock> BLOCK_PLACER = REGISTRUM.block("block_placer", BlockPlacerBlock::new)
        .simpleItem()
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(properties -> properties.noOcclusion().isValidSpawn(Blocks::never).explosionResistance(15F))
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .blockstate(DataGenUtil::noExtraModelOrState)
        .recipe(RegistrumBlockRecipeLoader::blockPlacer)
        .register();

    public static final BlockEntry<SmartBlockPlacerBlock> SMART_BLOCK_PLACER = REGISTRUM
        .block("smart_block_placer", SmartBlockPlacerBlock::new)
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(p -> p.mapColor(MapColor.COLOR_GRAY))
        .properties(properties -> properties.strength(1.5F, 6.0F).noOcclusion())
        .blockstate((ctx, provider) -> {
            provider.getVariantBuilder(ctx.get()).forAllStates(state -> {
                Direction facing = state.getValue(HorizontalDirectionalBlock.FACING);
                boolean upsideDown = state.getValue(SmartBlockPlacerBlock.UPSIDE_DOWN);
                boolean powered = state.getValue(SmartBlockPlacerBlock.POWERED);
                boolean overload = state.getValue(SmartBlockPlacerBlock.OVERLOAD);

                // 根据状态选择模型
                String modelName;
                if (overload) {
                    modelName = "block/smart_block_placer_bottom_overload";
                } else if (!powered) {
                    modelName = "block/smart_block_placer_bottom";
                } else {
                    modelName = "block/smart_block_placer_bottom_off";
                }

                var model = provider.models().getExistingFile(AnvilCraft.of(modelName));

                int rotation = switch (facing) {
                    case EAST -> 90;
                    case SOUTH -> 180;
                    case WEST -> 270;
                    default -> 0;
                };

                // 倒挂时，需要额外旋转180度来修正模型翻转
                if (upsideDown) {
                    rotation = (rotation + 180) % 360;
                }

                return ConfiguredModel.builder()
                    .modelFile(model)
                    .rotationX(upsideDown ? 180 : 0)
                    .rotationY(rotation)
                    .build();
            });
        })
        .item(SmartBlockPlacerBlockItem::new)
        .build()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .recipe(RegistrumBlockRecipeLoader::smartBlockPlacer)
        .register();

    public static final BlockEntry<? extends StructureScannerBlock> STRUCTURE_SCANNER = REGISTRUM
        .block("structure_scanner", StructureScannerBlock::new)
        .lang("Structure Scanner")
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(properties -> properties.noOcclusion().isValidSpawn(Blocks::never))
        .blockstate((ctx, provider) -> {
            var model = provider.models().getExistingFile(AnvilCraft.of("block/structure_scanner"));
            provider.getVariantBuilder(ctx.get()).forAllStates(state -> {
                Direction facing = state.getValue(HorizontalDirectionalBlock.FACING);
                boolean upsideDown = state.getValue(StructureScannerBlock.UPSIDE_DOWN);

                int rotation = switch (facing) {
                    case EAST -> 90;
                    case SOUTH -> 180;
                    case WEST -> 270;
                    default -> 0;
                };

                if (upsideDown) rotation = (rotation + 180) % 360;

                return ConfiguredModel.builder()
                    .modelFile(model)
                    .rotationX(upsideDown ? 180 : 0)
                    .rotationY(rotation)
                    .build();
            });
        })
        .simpleItem()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.NEEDS_IRON_TOOL)
        .recipe(RegistrumBlockRecipeLoader::structureScanner)
        .register();

    public static final BlockEntry<RubyLaserBlock> RUBY_LASER = REGISTRUM.block("ruby_laser", RubyLaserBlock::new)
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(properties -> properties.lightLevel(it -> {
            if (it.getValue(RubyLaserBlock.SWITCH) == Switch.ON) {
                return 15;
            } else {
                return 0;
            }
        }))
        .recipe(RegistrumBlockRecipeLoader::rubyLaser)
        .properties(BlockBehaviour.Properties::noOcclusion)
        .blockstate(DataGenUtil::noExtraModelOrState)
        .simpleItem()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .register();

    public static final BlockEntry<LargeLaserBlock> LARGE_LASER = REGISTRUM
        .block("large_laser", LargeLaserBlock::new)
        .initialProperties(ModBlocks.RUBY_LASER::get)
        .properties(properties -> properties
            .forceSolidOn()
            .isSuffocating(ModBlocks::never)
            .noOcclusion()
            .isValidSpawn(Blocks::never)
            .isViewBlocking(ModBlocks::never))
        .loot(FlexibleMultiPartBlock::loot)
        .item(FlexibleMultiPartBlockItem<DirectionCube3x3PartHalf, DirectionProperty, Direction>::new)
        .properties(properties -> properties.stacksTo(16))
        .build()
        .blockstate(DataGenUtil::noExtraModelOrState)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .register();

    public static final BlockEntry<RubyPrismBlock> RUBY_PRISM = REGISTRUM.block("ruby_prism", RubyPrismBlock::new)
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(properties -> properties.noOcclusion().isValidSpawn(Blocks::never))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .recipe(RegistrumBlockRecipeLoader::rubyPrism)
        .simpleItem()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .register();

    public static final BlockEntry<LensBlock> LENS = REGISTRUM.block("lens", LensBlock::new)
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(properties -> properties.noOcclusion().isValidSpawn(Blocks::never).isViewBlocking(ModBlocks::never))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .simpleItem()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .recipe(RegistrumBlockRecipeLoader::lens)
        .register();

    public static final BlockEntry<LaserReceiverBlock> LASER_RECEIVER = REGISTRUM.block("laser_receiver", LaserReceiverBlock::new)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .blockstate(DataGenUtil::noExtraModelOrState)
        .initialProperties(ModBlocks.RUBY_PRISM::get)
        .properties(properties -> properties.noOcclusion()
            .isValidSpawn(Blocks::never)
            .isRedstoneConductor(ModBlocks::never)
            .requiresCorrectToolForDrops()
            .lightLevel((blockState) -> blockState.getValue(LaserReceiverBlock.ACTIVE) ? 15 : 0))
        .recipe(RegistrumBlockRecipeLoader::laserReceiver)
        .simpleItem()
        .register();

    public static final BlockEntry<ActiveSilencerBlock> ACTIVE_SILENCER = REGISTRUM.block("active_silencer", ActiveSilencerBlock::new)
        .simpleItem()
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(properties -> properties.noOcclusion().isValidSpawn(Blocks::never))
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .blockstate(DataGenUtil::noExtraModelOrState)
        .recipe(RegistrumBlockRecipeLoader::activeSilencer)
        .register();

    public static final BlockEntry<BlockComparatorBlock> BLOCK_COMPARATOR = REGISTRUM.block("block_comparator", BlockComparatorBlock::new)
        .initialProperties(() -> Blocks.OBSERVER)
        .properties(properties -> properties.noOcclusion().isValidSpawn(Blocks::never).explosionResistance(6.0F))
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .recipe(RegistrumBlockRecipeLoader::blockComparator)
        .blockstate(DataGenUtil::noExtraModelOrState)
        .simpleItem()
        .register();

    public static final BlockEntry<ItemDetectorBlock> ITEM_DETECTOR = REGISTRUM.block("item_detector", ItemDetectorBlock::new)
        .initialProperties(() -> Blocks.DAYLIGHT_DETECTOR)
        .properties(p -> p.mapColor(MapColor.COLOR_GRAY))
        .properties(properties -> properties.noOcclusion().isValidSpawn(Blocks::never))
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .recipe(RegistrumBlockRecipeLoader::itemDetector)
        .blockstate((ctx, provider) -> provider.getVariantBuilder(ctx.get()).forAllStates(state ->
            DataGenUtil.mountedRedstone(provider, state,
                ctx.getId().withPrefix("block/").withSuffix(state.getValue(ItemDetectorBlock.POWERED) ? "_on" : ""))))
        .simpleItem()
        .register();

    public static final BlockEntry<RedstoneDiceBlock> REDSTONE_DICE = REGISTRUM.block("redstone_dice", RedstoneDiceBlock::new)
        .properties(p -> p.mapColor(MapColor.COLOR_LIGHT_GRAY))
        .properties(properties -> properties.strength(0.5f).sound(SoundType.METAL).noOcclusion())
        .blockstate((ctx, provider) -> provider.simpleBlock(ctx.get(),
            provider.models().getExistingFile(ctx.getId().withPrefix("block/").withSuffix("_base"))))
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .item()
        .model((ctx, provider) -> provider.withExistingParent(ctx.getName(), AnvilCraft.of("block/redstone_dice")))
        .build()
        .recipe(RegistrumBlockRecipeLoader::redstoneDice)
        .register();

    public static final BlockEntry<BigRedButtonBlock> BIG_RED_BUTTON = REGISTRUM.block("big_red_button", BigRedButtonBlock::new)
        .properties(p -> p.mapColor(MapColor.COLOR_RED))
        .properties(properties -> properties.strength(0.5f).sound(SoundType.METAL).noOcclusion())
        .blockstate((ctx, provider) -> {
            ModelFile base = provider.models().getExistingFile(ctx.getId().withPrefix("block/").withSuffix("_base"));
            provider.getVariantBuilder(ctx.get()).forAllStatesExcept(state -> {
                Direction facing = state.getValue(BigRedButtonBlock.FACING);
                int x = facing == Direction.UP ? 0 : facing == Direction.DOWN ? 180 : 90;
                int y = facing.getAxis().isVertical() ? 0 : (int) facing.toYRot() + 180;
                return ConfiguredModel.builder().modelFile(base).rotationX(x).rotationY(y % 360).build();
            }, BigRedButtonBlock.PRESSED);
        })
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, ModBlockTags.ANVIL_HAMMER_DENYLIST)
        .simpleItem()
        .recipe(RegistrumBlockRecipeLoader::bigRedButton)
        .register();

    public static final BlockEntry<PulseGeneratorBlock> PULSE_GENERATOR = REGISTRUM.block("pulse_generator", PulseGeneratorBlock::new)
        .properties(properties -> properties.strength(3.0F, 3.5F).sound(SoundType.STONE).noOcclusion())
        .blockstate((ctx, provider) -> provider.getVariantBuilder(ctx.get()).forAllStates(state ->
            DataGenUtil.mountedRedstone(provider, state,
                ctx.getId().withPrefix("block/").withSuffix(state.getValue(PulseGeneratorBlock.POWERED) ? "_on" : ""))))
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .simpleItem()
        .recipe(RegistrumBlockRecipeLoader::pulseGenerator)
        .register();

    public static final BlockEntry<AdvancedComparatorBlock> ADVANCED_COMPARATOR = REGISTRUM.block(
            "advanced_comparator",
            AdvancedComparatorBlock::new
        )
        .properties(properties -> properties.strength(3.0F, 3.5F).sound(SoundType.STONE).noOcclusion())
        .blockstate((ctx, provider) -> provider.getVariantBuilder(ctx.get()).forAllStatesExcept(state -> {
            String model = state.getValue(AdvancedComparatorBlock.MODE).getSerializedName() + "_comparator"
                + (state.getValue(AdvancedComparatorBlock.INPUT) ? "_in" : "")
                + (state.getValue(AdvancedComparatorBlock.POWERED) ? "_out" : "");
            return DataGenUtil.mountedRedstone(provider, state, AnvilCraft.of("block/" + model));
        }, AdvancedComparatorBlock.POWER))
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .simpleItem()
        .recipe(RegistrumBlockRecipeLoader::advancedComparator)
        .register();

    public static final BlockEntry<PropelPistonBlock> PROPEL_PISTON = REGISTRUM.block("propel_piston", PropelPistonBlock::new)
        .properties(properties -> {
            return properties.mapColor(MapColor.TERRACOTTA_WHITE).requiresCorrectToolForDrops().strength(1.5f).noOcclusion();
        })
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .blockstate(DataGenUtil::noExtraModelOrState)
        .loot((tables, block) -> {
            tables.add(
                block,
                LootTable.lootTable()
                    .withPool(LootPool.lootPool()
                        .setRolls(ConstantValue.exactly(1.0f))
                        .add(LootItem.lootTableItem(ModBlocks.PROPEL_PISTON))
                        .apply(CopyComponentsFunction.copyComponents(CopyComponentsFunction.Source.BLOCK_ENTITY)
                            .include(ModComponents.STORED_ENERGY)))
            );
        })
        .recipe(RegistrumBlockRecipeLoader::propelPiston)
        .simpleItem()
        .register();

    public static final BlockEntry<OverseerBlock> OVERSEER_BLOCK = REGISTRUM.block("overseer", OverseerBlock::new)
        .initialProperties(() -> Blocks.OBSIDIAN)
        .properties(properties -> properties.noOcclusion().isValidSpawn(Blocks::never))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .loot(SimpleMultiPartBlock::loot)
        .item(SimpleMultiPartBlockItem<Vertical3PartHalf>::new)
        .model(DataGenUtil::noExtraModelOrState)
        .build()
        .recipe(RegistrumBlockRecipeLoader::overseerBlock)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .register();

    public static final BlockEntry<JewelCraftingTable> JEWEL_CRAFTING_TABLE = REGISTRUM.block(
            "jewelcrafting_table",
            JewelCraftingTable::new
        )
        .initialProperties(() -> Blocks.STONE)
        .properties(BlockBehaviour.Properties::noOcclusion)
        .blockstate(DataGenUtil::noExtraModelOrState)
        .item()
        .tag(Tags.Items.VILLAGER_JOB_SITES)
        .build()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, Tags.Blocks.VILLAGER_JOB_SITES)
        .lang("Jewel Crafting Table")
        .recipe(RegistrumBlockRecipeLoader::jewelCraftingTable)
        .register();

    public static final BlockEntry<TradingStationBlock> TRADING_STATION = REGISTRUM.block("trading_station", TradingStationBlock::new)
        .initialProperties(() -> Blocks.OAK_PLANKS)
        .properties(properties -> properties.isValidSpawn(Blocks::never))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .loot(FlexibleMultiPartBlock::loot)
        .tag(BlockTags.MINEABLE_WITH_AXE)
        .item(TradingStationBlockItem::new)
        .build()
        .recipe(RegistrumBlockRecipeLoader::tradingStation)
        .register();

    public static final BlockEntry<TransparentCraftingTableBlock> TRANSPARENT_CRAFTING_TABLE = REGISTRUM.block(
            "transparent_crafting_table",
            TransparentCraftingTableBlock::new
        )
        .properties(properties -> properties.mapColor(MapColor.COLOR_PURPLE).strength(1.5F, 3).sound(SoundType.AMETHYST).noOcclusion())
        .blockstate(DataGenUtil::noExtraModelOrState)
        .item()
        .tag(Tags.Items.PLAYER_WORKSTATIONS_CRAFTING_TABLES)
        .build()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, Tags.Blocks.PLAYER_WORKSTATIONS_CRAFTING_TABLES)
        .recipe(RegistrumBlockRecipeLoader::transparentCraftingTable)
        .register();

    public static final BlockEntry<SpaceOvercompressorBlock> SPACE_OVERCOMPRESSOR = REGISTRUM.block(
            "space_overcompressor",
            SpaceOvercompressorBlock::new
        )
        .initialProperties(() -> Blocks.SHULKER_BOX)
        .properties(properties -> properties.isValidSpawn(Blocks::never).noOcclusion().pushReaction(PushReaction.NORMAL))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .item()
        .properties(properties -> properties.stacksTo(16))
        .model((ctx, provider) -> provider.blockItem(ctx))
        .build()
        .register();

    public static final BlockEntry<MassEnergyInverterBlock> MASS_ENERGY_INVERTER = REGISTRUM.block(
            "mass_energy_inverter",
            MassEnergyInverterBlock::new
        )
        .initialProperties(() -> Blocks.NETHERITE_BLOCK)
        .properties(properties -> properties.isValidSpawn(Blocks::never).noOcclusion())
        .blockstate(DataGenUtil::simple)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .item()
        .properties(properties -> properties.rarity(Rarity.EPIC))
        .model((ctx, provider) -> provider.blockItem(ctx))
        .build()
        .register();

    public static final BlockEntry<MengerSpongeBlock> MENGER_SPONGE = REGISTRUM.block("menger_sponge", MengerSpongeBlock::new)
        .initialProperties(() -> Blocks.SPONGE)
        .properties(properties -> properties.noOcclusion().isValidSpawn(Blocks::never))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .tag(BlockTags.MINEABLE_WITH_HOE)
        .item(MengerSpongeBlockItem::new)
        .build()
        .register();

    public static final BlockEntry<CrateBlock> CRATE = REGISTRUM
        .block("crate", CrateBlock::new)
        .initialProperties(() -> Blocks.OAK_PLANKS)
        .properties(properties -> properties
            .noOcclusion()
            .isValidSpawn(ModBlocks::never)
        )
        .item()
        .properties(properties -> properties
            .component(ModComponents.STORAGE, StorageRef.crate())
        )
        .build()
        .blockstate(DataGenUtil::noExtraModelOrState)
        .tag(BlockTags.MINEABLE_WITH_AXE)
        .register();

    public static final BlockEntry<LargeCrateBlock> LARGE_CRATE = REGISTRUM
        .block("large_crate", LargeCrateBlock::new)
        .initialProperties(() -> Blocks.OAK_PLANKS)
        .loot(SimpleMultiPartBlock::loot)
        .properties(properties -> properties
            .noOcclusion()
            .isValidSpawn(ModBlocks::never)
        )
        .item(LargeCrateBlockItem::new)
        .properties(properties -> properties
            .stacksTo(16)
            .component(ModComponents.STORAGE, StorageRef.largeCrate())
        )
        .build()
        .blockstate(DataGenUtil::noExtraModelOrState)
        .tag(BlockTags.MINEABLE_WITH_AXE)
        .register();

    public static final BlockEntry<ShulkerContainerBlock> SHULKER_CONTAINER = REGISTRUM
        .block("shulker_container", ShulkerContainerBlock::new)
        .initialProperties(() -> Blocks.NETHERITE_BLOCK)
        .loot(ShulkerContainerBlock::loot)
        .properties(properties -> properties
            .noOcclusion()
            .explosionResistance(1200)
            .isValidSpawn(ModBlocks::never)
            .requiresCorrectToolForDrops()
        )
        .item(ShulkerContainerBlockItem::new)
        .properties(properties -> properties
            .fireResistant()
            .stacksTo(1)
            .component(ModComponents.STORAGE, StorageRef.shulkerContainer())
        )
        .tag(ModItemTags.EXPLOSION_PROOF)
        .build()
        .blockstate(DataGenUtil::noExtraModelOrState)
        .tag(BlockTags.NEEDS_DIAMOND_TOOL, BlockTags.MINEABLE_WITH_PICKAXE)
        .register();

    public static final BlockEntry<HyperdimensionStorageStationBlock> HYPERDIMENSION_STORAGE_STATION = REGISTRUM
        .block("hyperdimension_storage_station", HyperdimensionStorageStationBlock::new)
        .initialProperties(() -> Blocks.NETHERITE_BLOCK)
        .loot(HyperdimensionStorageStationBlock::loot)
        .properties(properties -> properties
            .noOcclusion()
            .lightLevel(HyperdimensionStorageStationBlock::getLightLevel)
            .emissiveRendering(ModBlocks::always)
            .explosionResistance(1200)
            .isValidSpawn(ModBlocks::never)
            .requiresCorrectToolForDrops()
        )
        .item(HyperdimensionStorageStationBlockItem::new)
        .properties(properties -> properties
            .fireResistant()
            .stacksTo(1)
            .component(ModComponents.STORAGE, StorageRef.hyperdimension())
        )
        .tag(ModItemTags.EXPLOSION_PROOF)
        .model(DataGenUtil::noExtraModelOrState)
        .build()
        .blockstate(DataGenUtil::noExtraModelOrState)
        .tag(ModBlockTags.NEEDS_EMBER_TOOL, BlockTags.MINEABLE_WITH_PICKAXE)
        .register();

    public static final BlockEntry<HyperdimensionUploaderBlock> HYPERDIMENSION_UPLOADER = REGISTRUM
        .block("hyperdimension_uploader", HyperdimensionUploaderBlock::new)
        .initialProperties(() -> Blocks.NETHERITE_BLOCK)
        .properties(properties -> properties
            .noOcclusion()
            .lightLevel(state -> 8)
            .emissiveRendering(ModBlocks::always)
            .explosionResistance(1200)
            .isValidSpawn(ModBlocks::never)
            .requiresCorrectToolForDrops())
        .item()
        .properties(properties -> properties
            .fireResistant()
            .stacksTo(1)
            .rarity(Rarity.EPIC))
        .tag(ModItemTags.EXPLOSION_PROOF)
        .build()
        .blockstate(DataGenUtil::simple)
        .tag(
            BlockTags.MINEABLE_WITH_PICKAXE,
            BlockTags.DRAGON_IMMUNE,
            BlockTags.WITHER_IMMUNE,
            ModBlockTags.NEEDS_TRANSCENDIUM_TOOL
        )
        .register();

    public static final BlockEntry<StoragePortBlock> STORAGE_PORT = REGISTRUM
        .block("storage_port", StoragePortBlock::new)
        .initialProperties(() -> Blocks.SHULKER_BOX)
        .properties(properties -> properties
            .noOcclusion()
            .isValidSpawn(ModBlocks::never)
            .requiresCorrectToolForDrops())
        .item(StoragePortBlockItem::new)
        .build()
        .blockstate(DataGenUtil::storagePort)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .register();

    public static final BlockEntry<StorageFluidPortBlock> STORAGE_FLUID_PORT = REGISTRUM
        .block("storage_fluid_port", StorageFluidPortBlock::new)
        .initialProperties(() -> Blocks.SHULKER_BOX)
        .properties(properties -> properties
            .noOcclusion()
            .isValidSpawn(ModBlocks::never)
            .requiresCorrectToolForDrops())
        .item(StorageFluidPortBlockItem::new)
        .build()
        .blockstate(DataGenUtil::storagePort)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .register();

    public static final BlockEntry<StoragePortConsolidatorBlock> STORAGE_PORT_CONSOLIDATOR = REGISTRUM
        .block("storage_port_consolidator", StoragePortConsolidatorBlock::new)
        .initialProperties(() -> Blocks.SHULKER_BOX)
        .properties(properties -> properties
            .noOcclusion()
            .isValidSpawn(ModBlocks::never)
            .requiresCorrectToolForDrops())
        .item()
        .build()
        .blockstate(DataGenUtil::storagePort)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .register();

    public static final BlockEntry<? extends Block> CHUTE = REGISTRUM.block("chute", ChuteBlock::new)
        .initialProperties(() -> Blocks.END_STONE)
        .properties(p -> p.mapColor(MapColor.COLOR_GRAY))
        .properties(properties -> properties.sound(net.minecraft.world.level.block.SoundType.METAL))
        .properties(properties -> properties.explosionResistance(6F).noOcclusion().isValidSpawn(Blocks::never))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .item(ChuteBlockItem::new)
        .onRegister(blockItem -> Item.BY_BLOCK.put(ModBlocks.SIMPLE_CHUTE.get(), blockItem))
        .build()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.ENCHANTMENT_POWER_TRANSMITTER)
        .recipe(RegistrumBlockRecipeLoader::chute)
        .register();

    public static final BlockEntry<MagneticChuteBlock> MAGNETIC_CHUTE = REGISTRUM.block("magnetic_chute", MagneticChuteBlock::new)
        .initialProperties(ModBlocks.CHUTE)
        .properties(p -> p.mapColor(MapColor.COLOR_GRAY))
        .properties(properties -> properties.noOcclusion().isValidSpawn(Blocks::never))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .item(ChuteBlockItem::new)
        .build()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.ENCHANTMENT_POWER_TRANSMITTER)
        .recipe(RegistrumBlockRecipeLoader::magneticChute)
        .register();

    public static final BlockEntry<OverflowChuteBlock> OVERFLOW_CHUTE = REGISTRUM.block(
            "overflow_chute",
            OverflowChuteBlock::new
        )
        .initialProperties(ModBlocks.MAGNETIC_CHUTE)
        .properties(properties -> properties.noOcclusion().isValidSpawn(Blocks::never))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .item(ChuteBlockItem::new)
        .build()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.ENCHANTMENT_POWER_TRANSMITTER)
        .recipe(RegistrumBlockRecipeLoader::overflowChute)
        .register();

    public static final BlockEntry<SimpleChuteBlock> SIMPLE_CHUTE = REGISTRUM.block("simple_chute", SimpleChuteBlock::new)
        .initialProperties(() -> Blocks.END_STONE)
        .properties(p -> p.mapColor(MapColor.COLOR_GRAY))
        .properties(properties -> properties.sound(net.minecraft.world.level.block.SoundType.METAL))
        .properties(properties -> properties.explosionResistance(6F).noOcclusion().isValidSpawn(Blocks::never))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .loot((tables, block) -> tables.dropOther(block, ModBlocks.CHUTE))
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.ENCHANTMENT_POWER_TRANSMITTER)
        .register();

    public static final BlockEntry<SimpleMagneticChuteBlock> SIMPLE_MAGNETIC_CHUTE = REGISTRUM.block(
            "simple_magnetic_chute",
            SimpleMagneticChuteBlock::new
        )
        .initialProperties(() -> Blocks.END_STONE)
        .properties(p -> p.mapColor(MapColor.COLOR_GRAY))
        .properties(properties -> properties.sound(net.minecraft.world.level.block.SoundType.METAL))
        .properties(properties -> properties.explosionResistance(6F).noOcclusion().isValidSpawn(Blocks::never))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .loot((tables, block) -> tables.dropOther(block, ModBlocks.MAGNETIC_CHUTE))
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.ENCHANTMENT_POWER_TRANSMITTER)
        .register();

    public static final BlockEntry<ItemSplitterBlock> ITEM_SPLITTER = REGISTRUM.block("item_splitter", ItemSplitterBlock::new)
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(p -> p.mapColor(MapColor.COLOR_GRAY))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .item(ChuteBlockItem::new)
        .build()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .recipe(RegistrumBlockRecipeLoader::itemSplitter)
        .register();

    public static final BlockEntry<ImpactPileBlock> IMPACT_PILE = REGISTRUM.block("impact_pile", ImpactPileBlock::new)
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(p -> p.mapColor(MapColor.DEEPSLATE))
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.NEEDS_DIAMOND_TOOL)
        .blockstate((context, provider) -> provider.simpleBlock(context.get(), DangerUtil.genConfiguredModel("block/impact_pile").get()))
        .recipe(RegistrumBlockRecipeLoader::impactPile)
        .item()
        .properties(Item.Properties::fireResistant)
        .build()
        .register();

    public static final BlockEntry<MineralFountainBlock> MINERAL_FOUNTAIN = REGISTRUM.block("mineral_fountain", MineralFountainBlock::new)
        .initialProperties(() -> Blocks.REINFORCED_DEEPSLATE)
        .properties(properties -> properties.noLootTable().isValidSpawn(Blocks::never))
        .simpleItem()
        .blockstate((context, provider) -> provider.simpleBlock(
            context.get(),
            DangerUtil.genConfiguredModel("block/mineral_fountain").get()
        ))
        .register();

    public static BlockEntry<SlidingRailBlock> SLIDING_RAIL = REGISTRUM.block("sliding_rail", SlidingRailBlock::new)
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(it -> it.noOcclusion().isValidSpawn(Blocks::never).mapColor(MapColor.COLOR_LIGHT_BLUE))
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, ModBlockTags.SLIDING_RAILS)
        .blockstate((ctx, provider) -> {
            provider.getVariantBuilder(ctx.get()).forAllStates(blockState -> switch (blockState.getValue(SlidingRailBlock.AXIS)) {
                case X -> new ConfiguredModel[]{
                    ConfiguredModel.builder().modelFile(DangerUtil.genModModelFile("block/sliding_rail").get()).rotationY(90).buildLast()
                };
                case Z -> DangerUtil.genConfiguredModel("block/sliding_rail").get();
                case Y -> DangerUtil.genConfiguredModel("block/sliding_rail_cross").get();
            });
        })
        .item()
        .model((ctx, provider) -> provider.blockItem(ctx))
        .build()
        .recipe(RegistrumBlockRecipeLoader::slidingRail)
        .register();

    public static BlockEntry<PoweredSlidingRailBlock> POWERED_SLIDING_RAIL = REGISTRUM.block(
            "powered_sliding_rail",
            PoweredSlidingRailBlock::new
        )
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(it -> it.noOcclusion().isValidSpawn(Blocks::never).mapColor(MapColor.COLOR_LIGHT_BLUE))
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, ModBlockTags.SLIDING_RAILS)
        .blockstate(DataGenUtil::noExtraModelOrState)
        .item()
        .model((ctx, provider) -> provider.blockItem(ctx))
        .build()
        .recipe(RegistrumBlockRecipeLoader::poweredSlidingRail)
        .register();

    public static BlockEntry<ActivatorSlidingRailBlock> ACTIVATOR_SLIDING_RAIL = REGISTRUM.block(
            "activator_sliding_rail",
            ActivatorSlidingRailBlock::new
        )
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(it -> it.noOcclusion().isValidSpawn(Blocks::never).mapColor(MapColor.COLOR_LIGHT_BLUE))
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, ModBlockTags.SLIDING_RAILS)
        .blockstate(DataGenUtil::noExtraModelOrState)
        .item()
        .model((ctx, provider) -> provider.blockItem(ctx))
        .build()
        .recipe(RegistrumBlockRecipeLoader::activatorSlidingRail)
        .register();

    public static BlockEntry<DetectorSlidingRailBlock> DETECTOR_SLIDING_RAIL = REGISTRUM.block(
            "detector_sliding_rail",
            DetectorSlidingRailBlock::new
        )
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(it -> it.mapColor(MapColor.COLOR_LIGHT_BLUE).noOcclusion().isValidSpawn(Blocks::never))
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, ModBlockTags.SLIDING_RAILS)
        .blockstate(DataGenUtil::noExtraModelOrState)
        .item()
        .model((ctx, provider) -> provider.blockItem(ctx))
        .build()
        .recipe(RegistrumBlockRecipeLoader::detectorSlidingRail)
        .register();

    public static BlockEntry<SlidingRailStopBlock> SLIDING_RAIL_STOP = REGISTRUM.block("sliding_rail_stop", SlidingRailStopBlock::new)
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(it -> it.noOcclusion().isValidSpawn(Blocks::never).mapColor(MapColor.COLOR_GRAY))
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .blockstate((ctx, provider) -> {
            provider.simpleBlock(ctx.get(), DangerUtil.genModModelFile("block/sliding_rail_stop").get());
        })
        .item()
        .model((ctx, provider) -> provider.blockItem(ctx))
        .build()
        .recipe(RegistrumBlockRecipeLoader::slidingRailStop)
        .register();

    public static final BlockEntry<AccelerationRingBlock> ACCELERATION_RING = REGISTRUM.block(
            "acceleration_ring",
            AccelerationRingBlock::new
        )
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .loot(FlexibleMultiPartBlock::loot)
        .properties(it -> it.isSuffocating(ModBlocks::never).noOcclusion().isValidSpawn(Blocks::never).explosionResistance(1200))
        .item(FlexibleMultiPartBlockItem<DirectionCube3x3PartHalf, DirectionProperty, Direction>::new)
        .properties(properties -> properties.stacksTo(16))
        .build()
        .blockstate(DataGenUtil::noExtraModelOrState)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .register();

    public static final BlockEntry<DeflectionRingBlock> DEFLECTION_RING = REGISTRUM.block("deflection_ring", DeflectionRingBlock::new)
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .loot(FlexibleMultiPartBlock::loot)
        .properties(it -> it.isSuffocating(ModBlocks::never).noOcclusion().isValidSpawn(Blocks::never).explosionResistance(1200))
        .item(FlexibleMultiPartBlockItem<DirectionCube3x3PartHalf, DirectionProperty, Direction>::new)
        .properties(properties -> properties.stacksTo(16))
        .build()
        .blockstate(DataGenUtil::noExtraModelOrState)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .register();

    public static final BlockEntry<SpacetimeSupercomputerBlock> SPACETIME_SUPERCOMPUTER = REGISTRUM
        .block("spacetime_supercomputer", SpacetimeSupercomputerBlock::new)
        .initialProperties(() -> Blocks.NETHERITE_BLOCK)
        .properties(properties -> properties
            .noOcclusion()
            .explosionResistance(1200)
            .isValidSpawn(Blocks::never)
            .isSuffocating(ModBlocks::never))
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.NEEDS_DIAMOND_TOOL)
        .blockstate(DataGenUtil::simple)
        .item()
        .properties(properties -> properties.rarity(Rarity.EPIC))
        .build()
        .register();

    public static final BlockEntry<CelestialForgingAnvilBlock> CELESTIAL_FORGING_ANVIL = REGISTRUM
        .block("celestial_forging_anvil", CelestialForgingAnvilBlock::new)
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(p -> p.mapColor(MapColor.TERRACOTTA_BLUE))
        .properties(properties -> properties
            .isSuffocating(ModBlocks::never)
            .isViewBlocking(ModBlocks::never)
            .noOcclusion()
            .isValidSpawn(Blocks::never)
            .explosionResistance(1200)
            .emissiveRendering(ModBlocks::always))
        .loot(SimpleMultiPartBlock::loot)
        .tag((BlockTags.MINEABLE_WITH_PICKAXE), BlockTags.WITHER_IMMUNE, BlockTags.DRAGON_IMMUNE, ModBlockTags.COLLISION_IMMUNE)
        .item(CelestialForgingAnvilBlockItem::new)
        .properties(properties -> properties.stacksTo(1).rarity(Rarity.EPIC)
            .component(ModComponents.ETERNAL, Eternal.INSTANCE))
        .tag(ItemTags.HEAD_ARMOR_ENCHANTABLE, ItemTags.EQUIPPABLE_ENCHANTABLE, ItemTags.VANISHING_ENCHANTABLE)
        .model((ctx, provider) -> provider.withExistingParent(ctx.getName(), AnvilCraft.of("block/celestial_forging_anvil"))
            .transforms()
            .transform(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND).rotation(0, 45, 0).translation(0, -1.5f, 0).scale(0.2f).end()
            .transform(ItemDisplayContext.THIRD_PERSON_LEFT_HAND).rotation(0, 45, 0).translation(0, -1.5f, 0).scale(0.2f).end()
            .transform(ItemDisplayContext.FIRST_PERSON_RIGHT_HAND).rotation(0, 25, 0).translation(0, 1.6f, 0).scale(0.2f).end()
            .transform(ItemDisplayContext.FIRST_PERSON_LEFT_HAND).rotation(0, 25, 0).translation(0, 1.6f, 0).scale(0.2f).end()
            .transform(ItemDisplayContext.HEAD).translation(0, 8.8f, 0).scale(0.3f).end()
            .end())
        .build()
        .blockstate(DataGenUtil::noExtraModelOrState)
        .register();

    public static final BlockEntry<CelestialForgingAnvilAmplifierBlock> CELESTIAL_FORGING_ANVIL_AMPLIFIER = REGISTRUM
        .block("celestial_forging_anvil_amplifier", CelestialForgingAnvilAmplifierBlock::new)
        .recipe(RegistrumBlockRecipeLoader::cfaAmplifier)
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(p -> p.mapColor(MapColor.TERRACOTTA_BLUE))
        .loot(FlexibleMultiPartBlock::loot)
        .properties(properties -> properties
            .isSuffocating(ModBlocks::never)
            .noOcclusion()
            .isValidSpawn(Blocks::never)
            .explosionResistance(1200)
            .pushReaction(PushReaction.BLOCK)
            .emissiveRendering(ModBlocks::always))
        .item(CelestialForgingAnvilAmplifierBlockItem::new)
        .properties(properties -> properties.stacksTo(16).rarity(Rarity.EPIC)
            .component(ModComponents.ETERNAL, Eternal.INSTANCE)
            .component(DataComponents.UNBREAKABLE, new Unbreakable(true)))
        .build()
        .blockstate(DataGenUtil::noExtraModelOrState)
        .tag((BlockTags.MINEABLE_WITH_PICKAXE), BlockTags.WITHER_IMMUNE, BlockTags.DRAGON_IMMUNE)
        .register();

    public static final BlockEntry<CelestialForgingAnvilLogisticsInterfaceBlock> CELESTIAL_FORGING_ANVIL_LOGISTICS_INTERFACE = REGISTRUM
        .block("celestial_forging_anvil_logistics_interface", CelestialForgingAnvilLogisticsInterfaceBlock::new)
        .recipe(RegistrumBlockRecipeLoader::cfaLogisticsInterface)
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(p -> p.mapColor(MapColor.TERRACOTTA_BLUE))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .properties(properties -> properties
            .isSuffocating(ModBlocks::never)
            .noOcclusion()
            .isValidSpawn(Blocks::never)
            .explosionResistance(1200)
            .emissiveRendering(ModBlocks::always))
        .item(CelestialForgingAnvilInterfaceBlockItem::new)
        .properties(properties -> properties.rarity(Rarity.EPIC))
        .build()
        .tag((BlockTags.MINEABLE_WITH_PICKAXE), BlockTags.WITHER_IMMUNE, BlockTags.DRAGON_IMMUNE)
        .register();

    public static final BlockEntry<CelestialForgingAnvilFluidInterfaceBlock> CELESTIAL_FORGING_ANVIL_FLUID_INTERFACE = REGISTRUM
        .block("celestial_forging_anvil_fluid_interface", CelestialForgingAnvilFluidInterfaceBlock::new)
        .recipe(RegistrumBlockRecipeLoader::cfaFluidInterface)
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(p -> p.mapColor(MapColor.TERRACOTTA_BLUE))
        .blockstate(DataGenUtil::horizontalFacingWithActive)
        .properties(properties -> properties
            .isSuffocating(ModBlocks::never)
            .noOcclusion()
            .isValidSpawn(Blocks::never)
            .explosionResistance(1200)
            .emissiveRendering(ModBlocks::always))
        .item(CelestialForgingAnvilInterfaceBlockItem::new)
        .properties(properties -> properties.rarity(Rarity.EPIC))
        .build()
        .tag((BlockTags.MINEABLE_WITH_PICKAXE), BlockTags.WITHER_IMMUNE, BlockTags.DRAGON_IMMUNE)
        .register();

    public static final BlockEntry<CelestialForgingAnvilLaserInterfaceBlock> CELESTIAL_FORGING_ANVIL_LASER_INTERFACE = REGISTRUM
        .block("celestial_forging_anvil_laser_interface", CelestialForgingAnvilLaserInterfaceBlock::new)
        .recipe(RegistrumBlockRecipeLoader::cfaLaserInterface)
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(p -> p.mapColor(MapColor.TERRACOTTA_BLUE))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .properties(properties -> properties
            .isSuffocating(ModBlocks::never)
            .noOcclusion()
            .isValidSpawn(Blocks::never)
            .explosionResistance(1200)
            .emissiveRendering(ModBlocks::always))
        .item(CelestialForgingAnvilInterfaceBlockItem::new)
        .properties(properties -> properties.rarity(Rarity.EPIC))
        .build()
        .tag((BlockTags.MINEABLE_WITH_PICKAXE), BlockTags.WITHER_IMMUNE)
        .register();

    public static final BlockEntry<CelestialForgingAnvilInterfacePlaceholderBlock> CELESTIAL_FORGING_ANVIL_INTERFACE_PLACEHOLDER = REGISTRUM
        .block("celestial_forging_anvil_interface_placeholder", CelestialForgingAnvilInterfacePlaceholderBlock::new)
        .recipe(RegistrumBlockRecipeLoader::cfaInterfacePlaceholder)
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(p -> p.mapColor(MapColor.TERRACOTTA_BLUE))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .properties(properties -> properties
            .isSuffocating(ModBlocks::never)
            .noOcclusion()
            .isValidSpawn(Blocks::never)
            .explosionResistance(1200)
            .emissiveRendering(ModBlocks::always))
        .item(CelestialForgingAnvilInterfaceBlockItem::new)
        .properties(properties -> properties.rarity(Rarity.EPIC))
        .build()
        .tag((BlockTags.MINEABLE_WITH_PICKAXE), BlockTags.WITHER_IMMUNE, BlockTags.DRAGON_IMMUNE)
        .register();

    public static final BlockEntry<CelestialForgingAnvilPortalBlock> CELESTIAL_FORGING_ANVIL_PORTAL = REGISTRUM
        .block("celestial_forging_anvil_portal", CelestialForgingAnvilPortalBlock::new)
        .lang("Celestial Forging Anvil Portal")
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(p -> p.mapColor(MapColor.TERRACOTTA_BLUE))
        .loot(FlexibleMultiPartBlock::loot)
        .properties(properties -> properties
            .noOcclusion()
            .isValidSpawn(Blocks::never)
            .explosionResistance(1200)
            .emissiveRendering(ModBlocks::always))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.WITHER_IMMUNE, BlockTags.DRAGON_IMMUNE, ModBlockTags.COLLISION_IMMUNE)
        .item(CelestialForgingAnvilPortalBlockItem::new)
        .model((ctx, provider) -> provider.withExistingParent(ctx.getName(), AnvilCraft.of("block/celestial_forging_anvil_gate")))
        .properties(properties -> properties.rarity(Rarity.EPIC)
            .component(ModComponents.ETERNAL, Eternal.INSTANCE)
            .component(DataComponents.UNBREAKABLE, new Unbreakable(true)))
        .build()
        .recipe(RegistrumBlockRecipeLoader::celestialForgingAnvilPortal)
        .register();

    public static final BlockEntry<CelestialBackGateBlock> CELESTIAL_BACK_GATE = REGISTRUM
        .block("celestial_back_gate", CelestialBackGateBlock::new)
        .lang("Celestial Back Gate")
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(p -> p.mapColor(MapColor.TERRACOTTA_BLUE))
        .properties(properties -> properties
            .noOcclusion()
            .noCollission()
            .isViewBlocking(ModBlocks::never)
            .isValidSpawn(Blocks::never)
            .strength(-1.0F, 3600000.0F)
            .pushReaction(PushReaction.BLOCK)
            .emissiveRendering(ModBlocks::always)
            .noLootTable())
        .blockstate(DataGenUtil::noExtraModelOrState)
        .tag(BlockTags.WITHER_IMMUNE, BlockTags.DRAGON_IMMUNE, ModBlockTags.COLLISION_IMMUNE)
        .register();

    public static final BlockEntry<MagnetoElectricCoreBlock> MAGNETO_ELECTRIC_CORE_BLOCK = REGISTRUM.block(
            "magnetoelectric_core",
            MagnetoElectricCoreBlock::new
        )
        .initialProperties(() -> Blocks.COPPER_BLOCK)
        .properties(properties -> properties.lightLevel((blockState) -> 6).noOcclusion().isValidSpawn(Blocks::never))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .simpleItem()
        .recipe(RegistrumBlockRecipeLoader::magnetoElectricCoreBlock)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.NEEDS_STONE_TOOL)
        .register();

    public static final BlockEntry<CrabTrapBlock> CRAB_TRAP = REGISTRUM.block("crab_trap", CrabTrapBlock::new)
        .properties(p -> p.mapColor(MapColor.WOOD))
        .properties(properties -> properties.sound(SoundType.SCAFFOLDING).strength(2))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .properties(BlockBehaviour.Properties::noOcclusion)
        .item(PlaceInWaterBlockItem::new)
        .build()
        .tag(BlockTags.MINEABLE_WITH_AXE)
        .recipe(RegistrumBlockRecipeLoader::crabTrap)
        .register();

    public static final BlockEntry<PlasmaJetsBlock> PLASMA_JETS = REGISTRUM.block("plasma_jets", PlasmaJetsBlock::new)
        .properties(properties -> properties.lightLevel(state -> 16)
            .emissiveRendering(ModBlocks::never)
            .isViewBlocking(ModBlocks::never)
            .isValidSpawn(ModBlocks::never)
            .isRedstoneConductor(ModBlocks::never)
            .noTerrainParticles()
            .replaceable()
            .noCollission()
            .strength(-1.0F, 3600000.0F)
            .noLootTable())
        .blockstate(DataGenUtil::onlyState)
        .register();

    public static final BlockEntry<? extends Block> ROYAL_STEEL_BLOCK = REGISTRUM.block("royal_steel_block", Block::new)
        .lang("Block of Royal Steel")
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(properties -> properties.strength(5.0f, 1200f))
        .item()
        .tag(Tags.Items.STORAGE_BLOCKS)
        .build()
        .tag(
            BlockTags.MINEABLE_WITH_PICKAXE,
            BlockTags.NEEDS_IRON_TOOL,
            BlockTags.BEACON_BASE_BLOCKS,
            ModBlockTags.OVERSEER_BASE,
            Tags.Blocks.STORAGE_BLOCKS,
            ModBlockTags.HAMMER_REMOVABLE
        )
        .recipe(RegistrumBlockRecipeLoader::royalSteelBlock)
        .register();

    public static final BlockEntry<? extends Block> SMOOTH_ROYAL_STEEL_BLOCK = REGISTRUM.block("smooth_royal_steel_block", Block::new)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.NEEDS_IRON_TOOL, ModBlockTags.OVERSEER_BASE, ModBlockTags.HAMMER_REMOVABLE)
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(properties -> properties.strength(5.0f, 1200f))
        .simpleItem()
        .recipe(RegistrumBlockRecipeLoader::smoothRoyalSteelBlock)
        .register();

    public static final BlockEntry<? extends Block> CUT_ROYAL_STEEL_BLOCK = REGISTRUM.block("cut_royal_steel_block", Block::new)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.NEEDS_IRON_TOOL, ModBlockTags.OVERSEER_BASE, ModBlockTags.HAMMER_REMOVABLE)
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(properties -> properties.strength(5.0f, 1200f))
        .simpleItem()
        .recipe(RegistrumBlockRecipeLoader::cutRoyalSteelBlock)
        .register();

    public static final BlockEntry<? extends Block> CUT_ROYAL_STEEL_PILLAR = REGISTRUM.block(
            "cut_royal_steel_pillar",
            RotatedPillarBlock::new
        )
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.NEEDS_IRON_TOOL, ModBlockTags.OVERSEER_BASE, ModBlockTags.HAMMER_REMOVABLE)
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(properties -> properties.strength(5.0f, 1200f))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .simpleItem()
        .recipe(RegistrumBlockRecipeLoader::cutRoyalSteelPillar)
        .register();

    public static final BlockEntry<? extends Block> CUT_ROYAL_STEEL_SLAB = REGISTRUM.block("cut_royal_steel_slab", SlabBlock::new)
        .tag(
            BlockTags.MINEABLE_WITH_PICKAXE,
            BlockTags.NEEDS_IRON_TOOL,
            BlockTags.SLABS,
            ModBlockTags.OVERSEER_BASE,
            ModBlockTags.HAMMER_REMOVABLE
        )
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(properties -> properties.strength(5.0f, 1200f))
        .blockstate((ctx, provider) -> provider.slabBlock(
            ctx.get(),
            AnvilCraft.of("block/cut_royal_steel_block"),
            AnvilCraft.of("block/cut_royal_steel_block")
        ))
        .item()
        .tag(ItemTags.SLABS)
        .build()
        .loot((tables, block) -> tables.add(block, tables.createSlabItemTable(block)))
        .recipe(RegistrumBlockRecipeLoader::cutRoyalSteelSlab)
        .register();

    public static final BlockEntry<? extends Block> CUT_ROYAL_STEEL_STAIRS = REGISTRUM.block(
            "cut_royal_steel_stairs",
            properties -> new StairBlock(ModBlocks.CUT_ROYAL_STEEL_BLOCK.getDefaultState(), properties)
        )
        .tag(
            BlockTags.MINEABLE_WITH_PICKAXE,
            BlockTags.NEEDS_IRON_TOOL,
            BlockTags.STAIRS,
            ModBlockTags.OVERSEER_BASE,
            ModBlockTags.HAMMER_REMOVABLE
        )
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(properties -> properties.strength(5.0f, 1200f))
        .blockstate((ctx, provider) -> provider.stairsBlock(ctx.get(), AnvilCraft.of("block/cut_royal_steel_block")))
        .item()
        .tag(ItemTags.STAIRS)
        .build()
        .recipe(RegistrumBlockRecipeLoader::cutRoyalSteelStairs)
        .register();

    public static final BlockEntry<FrostMetalBlock> FROST_METAL_BLOCK = REGISTRUM.block(
            "frost_metal_block",
            FrostMetalBlock::new
        )
        .lang("Block of Frost Metal")
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(
            properties -> properties
                .lightLevel(state -> 9)
                .noOcclusion()
                .emissiveRendering(ModBlocks::always)
                .explosionResistance(1200)
        )
        .tag(
            BlockTags.BEACON_BASE_BLOCKS,
            BlockTags.MINEABLE_WITH_PICKAXE,
            BlockTags.NEEDS_IRON_TOOL,
            ModBlockTags.OVERSEER_BASE,
            Tags.Blocks.STORAGE_BLOCKS,
            ModBlockTags.STORAGE_BLOCKS_FROST_METAL
        )
        .blockstate((context, provider) -> provider.simpleBlock(
            context.get(),
            DangerUtil.genConfiguredModel("block/frost_metal_block").get()
        ))
        .item(FrostMetalBlockItem::new)
        .tag(Tags.Items.STORAGE_BLOCKS, ModItemTags.STORAGE_BLOCKS_FROST_METAL, ModItemTags.EXPLOSION_PROOF)
        .build()
        .recipe(RegistrumBlockRecipeLoader::frostMetalBlock)
        .defaultLoot()
        .register();

    public static final BlockEntry<FrostMetalBlock> CUT_FROST_METAL_BLOCK = REGISTRUM.block(
            "cut_frost_metal_block",
            FrostMetalBlock::new
        )
        .tag(
            BlockTags.MINEABLE_WITH_PICKAXE,
            BlockTags.NEEDS_IRON_TOOL,
            ModBlockTags.OVERSEER_BASE
        )
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(
            properties -> properties
                .lightLevel(state -> 9)
                .noOcclusion()
                .emissiveRendering(ModBlocks::always)
                .explosionResistance(1200)
        )
        .blockstate((context, provider) -> provider.simpleBlock(
            context.get(),
            DangerUtil.genConfiguredModel("block/cut_frost_metal_block").get()
        ))
        .item()
        .tag(ModItemTags.EXPLOSION_PROOF)
        .build()
        .recipe(RegistrumBlockRecipeLoader::cutFrostMetalBlock)
        .defaultLoot()
        .register();

    public static final BlockEntry<FrostMetalPillarBlock> CUT_FROST_METAL_PILLAR = REGISTRUM.block(
            "cut_frost_metal_pillar",
            FrostMetalPillarBlock::new
        )
        .tag(
            BlockTags.MINEABLE_WITH_PICKAXE,
            BlockTags.NEEDS_IRON_TOOL,
            ModBlockTags.OVERSEER_BASE
        )
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(
            properties -> properties
                .lightLevel(state -> 9)
                .noOcclusion()
                .emissiveRendering(ModBlocks::always)
                .explosionResistance(1200)
        )
        .blockstate(DataGenUtil::noExtraModelOrState)
        .item()
        .tag(ModItemTags.EXPLOSION_PROOF)
        .build()
        .recipe(RegistrumBlockRecipeLoader::cutFrostMetalPillar)
        .defaultLoot()
        .register();

    public static final BlockEntry<FrostMetalSlabBlock> CUT_FROST_METAL_SLAB = REGISTRUM.block(
            "cut_frost_metal_slab",
            FrostMetalSlabBlock::new
        )
        .tag(
            BlockTags.MINEABLE_WITH_PICKAXE,
            BlockTags.NEEDS_IRON_TOOL,
            BlockTags.SLABS,
            ModBlockTags.OVERSEER_BASE
        )
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(
            properties -> properties
                .lightLevel(state -> 9)
                .noOcclusion()
                .emissiveRendering(ModBlocks::always)
                .explosionResistance(1200)
        )
        .blockstate(DataGenUtil::noExtraModelOrState)
        .item()
        .tag(ItemTags.SLABS, ModItemTags.EXPLOSION_PROOF)
        .build()
        .recipe(RegistrumBlockRecipeLoader::cutFrostMetalSlab)
        .loot((tables, block) -> tables.add(block, tables.createSlabItemTable(block)))
        .register();

    public static final BlockEntry<FrostMetalStairBlock> CUT_FROST_METAL_STAIRS = REGISTRUM.block(
            "cut_frost_metal_stairs",
            properties -> new FrostMetalStairBlock(ModBlocks.CUT_FROST_METAL_BLOCK.getDefaultState(), properties)
        )
        .tag(
            BlockTags.MINEABLE_WITH_PICKAXE,
            BlockTags.NEEDS_IRON_TOOL,
            BlockTags.STAIRS,
            ModBlockTags.OVERSEER_BASE
        )
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(
            properties -> properties
                .lightLevel(state -> 9)
                .noOcclusion()
                .emissiveRendering(ModBlocks::always)
                .explosionResistance(1200)
        )
        .blockstate(DataGenUtil::noExtraModelOrState)
        .item()
        .tag(ItemTags.STAIRS, ModItemTags.EXPLOSION_PROOF)
        .build()
        .recipe(RegistrumBlockRecipeLoader::cutFrostMetalStairs)
        .register();

    public static final BlockEntry<Block> FROST_DECO_BLOCK = REGISTRUM
        .block("frost_deco_block", Block::new)
        .initialProperties(() -> Blocks.STONE)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .simpleItem()
        .register();

    public static final BlockEntry<StainedGlassBlock> FROST_DECO_OUTLINE = REGISTRUM
        .block("frost_deco_outline", properties -> new StainedGlassBlock(DyeColor.WHITE, properties))
        .properties(properties -> properties.noOcclusion().lightLevel((state) -> 10).emissiveRendering(ModBlocks::always))
        .initialProperties(() -> Blocks.STONE)
        .properties(p -> p.mapColor(MapColor.QUARTZ))
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .blockstate(DataGenUtil::noExtraModelOrState)
        .simpleItem()
        .register();

    public static final BlockEntry<EmberMetalBlock> EMBER_METAL_BLOCK = REGISTRUM.block(
            "ember_metal_block",
            properties -> new EmberMetalBlock(properties, false)
        )
        .lang("Block of Ember Metal")
        .initialProperties(() -> Blocks.NETHERITE_BLOCK)
        .properties(p -> p.mapColor(MapColor.TERRACOTTA_YELLOW))
        .properties(properties -> properties.lightLevel(state -> 9).noOcclusion().emissiveRendering(ModBlocks::always))
        .tag(
            BlockTags.BEACON_BASE_BLOCKS,
            BlockTags.MINEABLE_WITH_PICKAXE,
            BlockTags.NEEDS_DIAMOND_TOOL,
            BlockTags.WITHER_IMMUNE,
            BlockTags.DRAGON_IMMUNE,
            Tags.Blocks.STORAGE_BLOCKS,
            ModBlockTags.HEATABLE_BLOCKS
        )
        .blockstate((context, provider) -> provider.simpleBlock(
            context.get(),
            DangerUtil.genConfiguredModel("block/ember_metal_block").get()
        ))
        .item()
        .properties(Item.Properties::fireResistant)
        .tag(Tags.Items.STORAGE_BLOCKS, ModItemTags.HEATABLE_BLOCKS)
        .build()
        .recipe(RegistrumBlockRecipeLoader::emberMetalBlock)
        .defaultLoot()
        .register();

    public static final BlockEntry<EmberMetalBlock> CUT_EMBER_METAL_BLOCK = REGISTRUM.block(
            "cut_ember_metal_block",
            properties -> new EmberMetalBlock(properties, true)
        )
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.NEEDS_DIAMOND_TOOL, BlockTags.WITHER_IMMUNE, BlockTags.DRAGON_IMMUNE)
        .initialProperties(() -> Blocks.NETHERITE_BLOCK)
        .properties(p -> p.mapColor(MapColor.TERRACOTTA_YELLOW))
        .properties(properties -> properties.lightLevel(state -> 9).noOcclusion().emissiveRendering(ModBlocks::always))
        .blockstate((context, provider) -> provider.simpleBlock(
            context.get(),
            DangerUtil.genConfiguredModel("block/cut_ember_metal_block").get()
        ))
        .item()
        .properties(Item.Properties::fireResistant)
        .build()
        .recipe(RegistrumBlockRecipeLoader::cutEmberMetalBlock)
        .defaultLoot()
        .register();

    public static final BlockEntry<? extends Block> CUT_EMBER_METAL_PILLAR = REGISTRUM.block(
            "cut_ember_metal_pillar",
            EmberMetalPillarBlock::new
        )
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.NEEDS_DIAMOND_TOOL, BlockTags.WITHER_IMMUNE, BlockTags.DRAGON_IMMUNE)
        .initialProperties(() -> Blocks.NETHERITE_BLOCK)
        .properties(p -> p.mapColor(MapColor.TERRACOTTA_YELLOW))
        .properties(properties -> properties.lightLevel(state -> 9).noOcclusion().emissiveRendering(ModBlocks::always))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .item()
        .properties(Item.Properties::fireResistant)
        .build()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .recipe(RegistrumBlockRecipeLoader::cutEmberMetalPillar)
        .register();

    public static final BlockEntry<EmberMetalSlabBlock> CUT_EMBER_METAL_SLAB = REGISTRUM.block(
            "cut_ember_metal_slab",
            EmberMetalSlabBlock::new
        )
        .tag(
            BlockTags.MINEABLE_WITH_PICKAXE,
            BlockTags.NEEDS_DIAMOND_TOOL,
            BlockTags.SLABS,
            BlockTags.WITHER_IMMUNE,
            BlockTags.DRAGON_IMMUNE
        )
        .initialProperties(() -> Blocks.NETHERITE_BLOCK)
        .properties(p -> p.mapColor(MapColor.TERRACOTTA_YELLOW))
        .properties(properties -> properties.lightLevel(state -> 9).noOcclusion().emissiveRendering(ModBlocks::always))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .item()
        .properties(Item.Properties::fireResistant)
        .tag(ItemTags.SLABS)
        .build()
        .loot((tables, block) -> tables.add(block, tables.createSlabItemTable(block)))
        .recipe(RegistrumBlockRecipeLoader::cutEmberMetalSlab)
        .register();

    public static final BlockEntry<EmberMetalStairBlock> CUT_EMBER_METAL_STAIRS = REGISTRUM.block(
            "cut_ember_metal_stairs",
            properties -> new EmberMetalStairBlock(ModBlocks.CUT_EMBER_METAL_BLOCK.getDefaultState(), properties)
        )
        .tag(
            BlockTags.MINEABLE_WITH_PICKAXE,
            BlockTags.NEEDS_DIAMOND_TOOL,
            BlockTags.STAIRS,
            BlockTags.WITHER_IMMUNE,
            BlockTags.DRAGON_IMMUNE
        )
        .initialProperties(() -> Blocks.NETHERITE_BLOCK)
        .properties(p -> p.mapColor(MapColor.TERRACOTTA_YELLOW))
        .properties(properties -> properties.lightLevel(state -> 9).noOcclusion().emissiveRendering(ModBlocks::always))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .item()
        .properties(Item.Properties::fireResistant)
        .tag(ItemTags.STAIRS)
        .build()
        .recipe(RegistrumBlockRecipeLoader::cutEmberMetalStairs)
        .register();

    public static final BlockEntry<Block> EMBER_DECO_BLOCK = REGISTRUM
        .block("ember_deco_block", Block::new)
        .initialProperties(() -> Blocks.STONE)
        .properties(p -> p.mapColor(MapColor.TERRACOTTA_BLACK))
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .simpleItem()
        .register();

    public static final BlockEntry<StainedGlassBlock> EMBER_DECO_OUTLINE = REGISTRUM
        .block("ember_deco_outline", properties -> new StainedGlassBlock(DyeColor.YELLOW, properties))
        .properties(properties -> properties.noOcclusion().lightLevel((state) -> 10).emissiveRendering(ModBlocks::always))
        .initialProperties(() -> Blocks.STONE)
        .properties(p -> p.mapColor(MapColor.GOLD))
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .blockstate(DataGenUtil::noExtraModelOrState)
        .simpleItem()
        .register();

    public static final BlockEntry<TranscendiumBlock> TRANSCENDIUM_BLOCK = REGISTRUM.block("transcendium_block", TranscendiumBlock::new)
        .lang("Block of Transcendium")
        .initialProperties(() -> Blocks.NETHERITE_BLOCK)
        .properties(p -> p.mapColor(MapColor.COLOR_PURPLE))
        .properties(properties -> properties.lightLevel(state -> 7).noOcclusion().emissiveRendering(ModBlocks::always))
        .tag(
            BlockTags.BEACON_BASE_BLOCKS,
            BlockTags.MINEABLE_WITH_PICKAXE,
            Tags.Blocks.NEEDS_NETHERITE_TOOL,
            BlockTags.WITHER_IMMUNE,
            BlockTags.DRAGON_IMMUNE,
            BlockTags.ENCHANTMENT_POWER_PROVIDER,
            Tags.Blocks.STORAGE_BLOCKS,
            ModBlockTags.STORAGE_BLOCKS_TRANSCENDIUM,
            ModBlockTags.COLLISION_IMMUNE
        )
        .blockstate((context, provider) -> provider.simpleBlock(
            context.get(),
            DangerUtil.genConfiguredModel("block/transcendium_block").get()
        ))
        .item()
        .properties(properties -> properties.fireResistant().rarity(Rarity.EPIC))
        .tag(ModItemTags.EXPLOSION_PROOF, Tags.Items.STORAGE_BLOCKS, ModItemTags.STORAGE_BLOCKS_TRANSCENDIUM)
        .build()
        .recipe(RegistrumBlockRecipeLoader::transcendiumBlock)
        .register();

    public static final BlockEntry<Block> TRANSCENDENCE_DECO_BLOCK = REGISTRUM
        .block("transcendence_deco_block", Block::new)
        .initialProperties(() -> Blocks.STONE)
        .properties(p -> p.mapColor(MapColor.COLOR_BLACK))
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .simpleItem()
        .register();

    public static final BlockEntry<StainedGlassBlock> TRANSCENDENCE_DECO_OUTLINE = REGISTRUM
        .block("transcendence_deco_outline", properties -> new StainedGlassBlock(DyeColor.PURPLE, properties))
        .properties(properties -> properties.noOcclusion().lightLevel((state) -> 10).emissiveRendering(ModBlocks::always))
        .initialProperties(() -> Blocks.STONE)
        .properties(p -> p.mapColor(MapColor.COLOR_MAGENTA))
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .blockstate(DataGenUtil::noExtraModelOrState)
        .simpleItem()
        .register();

    public static final BlockEntry<? extends Block> HEAVY_IRON_BLOCK = REGISTRUM.block("heavy_iron_block", Block::new)
        .initialProperties(() -> Blocks.NETHERITE_BLOCK)
        .properties(p -> p.mapColor(MapColor.COLOR_GRAY))
        .properties(properties -> properties.noOcclusion().strength(5.0f, 1200f))
        .blockstate((context, provider) -> provider.simpleBlock(
            context.get(),
            DangerUtil.genConfiguredModel("block/heavy_iron_block").get()
        ))
        .simpleItem()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.NEEDS_IRON_TOOL)
        .recipe(RegistrumBlockRecipeLoader::heavyIronBlock)
        .register();

    public static final BlockEntry<? extends Block> POLISHED_HEAVY_IRON_BLOCK = REGISTRUM.block("polished_heavy_iron_block", Block::new)
        .initialProperties(() -> Blocks.NETHERITE_BLOCK)
        .properties(p -> p.mapColor(MapColor.COLOR_GRAY))
        .properties(properties -> properties.strength(5.0f, 1200f))
        .simpleItem()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.NEEDS_IRON_TOOL)
        .recipe(RegistrumBlockRecipeLoader::polishedHeavyIronBlock)
        .register();

    public static final BlockEntry<? extends Block> POLISHED_HEAVY_IRON_SLAB = REGISTRUM.block("polished_heavy_iron_slab", SlabBlock::new)
        .initialProperties(() -> Blocks.NETHERITE_BLOCK)
        .properties(p -> p.mapColor(MapColor.COLOR_GRAY))
        .properties(properties -> properties.strength(5.0f, 1200f))
        .blockstate((ctx, provider) -> provider.slabBlock(
            ctx.get(),
            AnvilCraft.of("block/polished_heavy_iron_block"),
            AnvilCraft.of("block/polished_heavy_iron_block")
        ))
        .item()
        .tag(ItemTags.SLABS)
        .build()
        .loot((tables, block) -> tables.add(block, tables.createSlabItemTable(block)))
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.NEEDS_IRON_TOOL, BlockTags.SLABS)
        .recipe(RegistrumBlockRecipeLoader::polishedHeavyIronSlab)
        .register();

    public static final BlockEntry<? extends Block> POLISHED_HEAVY_IRON_STAIRS = REGISTRUM.block(
            "polished_heavy_iron_stairs",
            properties -> new StairBlock(ModBlocks.POLISHED_HEAVY_IRON_BLOCK.getDefaultState(), properties)
        )
        .initialProperties(() -> Blocks.NETHERITE_BLOCK)
        .properties(p -> p.mapColor(MapColor.COLOR_GRAY))
        .properties(properties -> properties.strength(5.0f, 1200f))
        .blockstate((ctx, provider) -> provider.stairsBlock(ctx.get(), AnvilCraft.of("block/polished_heavy_iron_block")))
        .item()
        .tag(ItemTags.STAIRS)
        .build()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.NEEDS_IRON_TOOL, BlockTags.STAIRS)
        .recipe(RegistrumBlockRecipeLoader::polishedHeavyIronStairs)
        .register();

    public static final BlockEntry<? extends Block> CUT_HEAVY_IRON_BLOCK = REGISTRUM.block("cut_heavy_iron_block", Block::new)
        .initialProperties(() -> Blocks.NETHERITE_BLOCK)
        .properties(p -> p.mapColor(MapColor.COLOR_GRAY))
        .properties(properties -> properties.strength(5.0f, 1200f))
        .simpleItem()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.NEEDS_IRON_TOOL)
        .recipe(RegistrumBlockRecipeLoader::cutHeavyIronBlock)
        .register();

    public static final BlockEntry<? extends Block> CUT_HEAVY_IRON_SLAB = REGISTRUM.block("cut_heavy_iron_slab", SlabBlock::new)
        .initialProperties(() -> Blocks.NETHERITE_BLOCK)
        .properties(p -> p.mapColor(MapColor.COLOR_GRAY))
        .properties(properties -> properties.strength(5.0f, 1200f))
        .blockstate((ctx, provider) -> provider.slabBlock(
            ctx.get(),
            AnvilCraft.of("block/cut_heavy_iron_block"),
            AnvilCraft.of("block/cut_heavy_iron_block")
        ))
        .item()
        .tag(ItemTags.SLABS)
        .build()
        .loot((tables, block) -> tables.add(block, tables.createSlabItemTable(block)))
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.NEEDS_IRON_TOOL, BlockTags.SLABS)
        .recipe(RegistrumBlockRecipeLoader::cutHeavyIronSlab)
        .register();

    public static final BlockEntry<? extends Block> CUT_HEAVY_IRON_STAIRS = REGISTRUM.block(
            "cut_heavy_iron_stairs",
            properties -> new StairBlock(ModBlocks.CUT_HEAVY_IRON_BLOCK.getDefaultState(), properties)
        )
        .initialProperties(() -> Blocks.NETHERITE_BLOCK)
        .properties(p -> p.mapColor(MapColor.COLOR_GRAY))
        .properties(properties -> properties.strength(5.0f, 1200f))
        .blockstate((ctx, provider) -> provider.stairsBlock(ctx.get(), AnvilCraft.of("block/cut_heavy_iron_block")))
        .item()
        .tag(ItemTags.STAIRS)
        .build()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.NEEDS_IRON_TOOL, BlockTags.STAIRS)
        .recipe(RegistrumBlockRecipeLoader::cutHeavyIronStairs)
        .register();

    public static final BlockEntry<? extends Block> HEAVY_IRON_PLATE = REGISTRUM.block("heavy_iron_plate", HeavyIronPlateBlock::new)
        .initialProperties(() -> Blocks.NETHERITE_BLOCK)
        .properties(p -> p.mapColor(MapColor.COLOR_GRAY))
        .properties(properties -> properties.strength(5.0f, 1200f))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .item(HeavyIronPlateBlockItem::new).build()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.NEEDS_IRON_TOOL)
        .recipe(RegistrumBlockRecipeLoader::heavyIronPlate)
        .register();

    public static final BlockEntry<? extends Block> HEAVY_IRON_COLUMN = REGISTRUM.block("heavy_iron_column", Block::new)
        .initialProperties(() -> Blocks.NETHERITE_BLOCK)
        .properties(p -> p.mapColor(MapColor.COLOR_GRAY))
        .properties(properties -> properties.strength(5.0f, 1200f))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .simpleItem()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.NEEDS_IRON_TOOL)
        .recipe(RegistrumBlockRecipeLoader::heavyIronColumn)
        .register();

    public static final BlockEntry<? extends Block> HEAVY_IRON_BEAM = REGISTRUM.block("heavy_iron_beam", HeavyIronBeamBlock::new)
        .initialProperties(() -> Blocks.NETHERITE_BLOCK)
        .properties(p -> p.mapColor(MapColor.COLOR_GRAY))
        .properties(properties -> properties.strength(5.0f, 1200f))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .item()
        .model(DataGenUtil::noExtraModelOrState)
        .build()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.NEEDS_IRON_TOOL)
        .recipe(RegistrumBlockRecipeLoader::heavyIronBeam)
        .register();

    public static final BlockEntry<HeavyIronWallBlock> HEAVY_IRON_WALL = REGISTRUM.block("heavy_iron_wall", HeavyIronWallBlock::new)
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(p -> p.mapColor(MapColor.COLOR_GRAY))
        .properties(properties -> properties.strength(5.0f, 1200f).noOcclusion())
        .blockstate(DataGenUtil::noExtraModelOrState)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.NEEDS_IRON_TOOL, BlockTags.WALLS)
        .recipe(RegistrumBlockRecipeLoader::heavyIronWall)
        .item()
        .tag(ItemTags.WALLS)
        .model((ctx, provide) -> provide.wallInventory("heavy_iron_wall", AnvilCraft.of("block/heavy_iron_wall")))
        .build()
        .register();

    public static final BlockEntry<HeavyIronDoorBlock> HEAVY_IRON_DOOR = REGISTRUM.block("heavy_iron_door", HeavyIronDoorBlock::new)
        .initialProperties(() -> Blocks.IRON_DOOR)
        .properties(p -> p.mapColor(MapColor.COLOR_GRAY))
        .properties(properties -> properties.strength(5.0f, 1200f))
        .loot((l, b) -> {
            l.add(b, l.createDoorTable(b));
        })
        .blockstate(DataGenUtil::noExtraModelOrState)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.NEEDS_IRON_TOOL, BlockTags.DOORS)
        .recipe(RegistrumBlockRecipeLoader::heavyIronDoor)
        .item()
        .tag(ItemTags.DOORS)
        .model((ctx, prov) -> {
            prov.generated(ctx);
        })
        .build()
        .register();

    public static final BlockEntry<HeavyIronTrapdoorBlock> HEAVY_IRON_TRAPDOOR = REGISTRUM.block(
            "heavy_iron_trapdoor",
            HeavyIronTrapdoorBlock::new
        )
        .initialProperties(() -> Blocks.IRON_TRAPDOOR)
        .properties(p -> p.mapColor(MapColor.COLOR_GRAY))
        .properties(properties -> properties.strength(5.0f, 1200f))
        .defaultLoot()
        .blockstate(DataGenUtil::noExtraModelOrState)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.NEEDS_IRON_TOOL, BlockTags.TRAPDOORS)
        .recipe(RegistrumBlockRecipeLoader::heavyIronTrapdoor)
        .item()
        .tag(ItemTags.TRAPDOORS)
        .model((c, p) -> {
            p.blockItem(c, "_bottom");
        })
        .build()
        .register();

    public static final BlockEntry<CursedGoldBlock> CURSED_GOLD_BLOCK = REGISTRUM.block("cursed_gold_block", CursedGoldBlock::new)
        .lang("Block of Cursed Gold")
        .initialProperties(() -> Blocks.GOLD_BLOCK)
        .properties(p -> p.mapColor(MapColor.COLOR_ORANGE))
        .item(CursedBlockItem::new)
        .tag(ItemTags.PIGLIN_LOVED, Tags.Items.STORAGE_BLOCKS)
        .build()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.NEEDS_IRON_TOOL, BlockTags.BEACON_BASE_BLOCKS)
        .recipe(RegistrumBlockRecipeLoader::cursedGoldBlock)
        .register();

    public static final
    BlockEntry<EnchantedGoldBlock> ENCHANTED_GOLD_BLOCK = REGISTRUM
        .block("enchanted_gold_block", EnchantedGoldBlock::new)
        .lang("Block of Enchanted Gold")
        .initialProperties(() -> Blocks.GOLD_BLOCK)
        .item(EnchantedGoldBlockItem::new)
        .tag(ItemTags.PIGLIN_LOVED, Tags.Items.STORAGE_BLOCKS, ModItemTags.ENCHANTED_GOLD)
        .build()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.NEEDS_IRON_TOOL, BlockTags.BEACON_BASE_BLOCKS)
        .recipe(RegistrumBlockRecipeLoader::enchantedGoldBlock)
        .register();

    public static final BlockEntry<? extends Block> ZINC_BLOCK = REGISTRUM.block("zinc_block", Block::new)
        .lang("Block of Zinc")
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.BEACON_BASE_BLOCKS, Tags.Blocks.STORAGE_BLOCKS, ModBlockTags.STORAGE_BLOCKS_ZINC)
        .item()
        .tag(ModItemTags.STORAGE_BLOCKS_ZINC, Tags.Items.STORAGE_BLOCKS)
        .build()
        .recipe(RegistrumBlockRecipeLoader::zincBlock)
        .register();

    public static final BlockEntry<? extends Block> TIN_BLOCK = REGISTRUM.block("tin_block", Block::new)
        .lang("Block of Tin")
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.BEACON_BASE_BLOCKS, Tags.Blocks.STORAGE_BLOCKS, ModBlockTags.STORAGE_BLOCKS_TIN)
        .item()
        .tag(ModItemTags.STORAGE_BLOCKS_TIN, Tags.Items.STORAGE_BLOCKS)
        .build()
        .recipe(RegistrumBlockRecipeLoader::tinBlock)
        .register();

    public static final BlockEntry<? extends Block> TITANIUM_BLOCK = REGISTRUM.block("titanium_block", Block::new)
        .lang("Block of Titanium")
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .tag(
            BlockTags.MINEABLE_WITH_PICKAXE,
            BlockTags.BEACON_BASE_BLOCKS,
            Tags.Blocks.STORAGE_BLOCKS,
            ModBlockTags.STORAGE_BLOCKS_TITANIUM
        )
        .item()
        .tag(ModItemTags.STORAGE_BLOCKS_TITANIUM, Tags.Items.STORAGE_BLOCKS)
        .build()
        .recipe(RegistrumBlockRecipeLoader::titaniumBlock)
        .register();

    public static final BlockEntry<NormalBlock> TUNGSTEN_BLOCK = REGISTRUM.block("tungsten_block", NormalBlock::new)
        .lang("Block of Tungsten")
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .item()
        .properties(Item.Properties::fireResistant)
        .tag(ModItemTags.STORAGE_BLOCKS_TUNGSTEN, Tags.Items.STORAGE_BLOCKS, ModItemTags.HEATABLE_BLOCKS)
        .build()
        .tag(
            BlockTags.MINEABLE_WITH_PICKAXE,
            BlockTags.BEACON_BASE_BLOCKS,
            Tags.Blocks.STORAGE_BLOCKS,
            ModBlockTags.STORAGE_BLOCKS_TUNGSTEN,
            ModBlockTags.HEATABLE_BLOCKS
        )
        .recipe(RegistrumBlockRecipeLoader::tungstenBlock)
        .register();

    public static final BlockEntry<? extends Block> LEAD_BLOCK = REGISTRUM.block("lead_block", Block::new)
        .lang("Block of Lead")
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(p -> p.mapColor(MapColor.COLOR_GRAY))
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.BEACON_BASE_BLOCKS, Tags.Blocks.STORAGE_BLOCKS, ModBlockTags.STORAGE_BLOCKS_LEAD)
        .item()
        .tag(ModItemTags.STORAGE_BLOCKS_LEAD, Tags.Items.STORAGE_BLOCKS)
        .build()
        .recipe(RegistrumBlockRecipeLoader::leadBlock)
        .register();

    public static final BlockEntry<? extends Block> SILVER_BLOCK = REGISTRUM.block("silver_block", Block::new)
        .lang("Block of Silver")
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.BEACON_BASE_BLOCKS, Tags.Blocks.STORAGE_BLOCKS, ModBlockTags.STORAGE_BLOCKS_SILVER)
        .item()
        .tag(ModItemTags.STORAGE_BLOCKS_SILVER, Tags.Items.STORAGE_BLOCKS)
        .build()
        .recipe(RegistrumBlockRecipeLoader::silverBlock)
        .register();

    public static final BlockEntry<? extends Block> URANIUM_BLOCK = REGISTRUM
        .block("uranium_block", properties -> new RadioactiveBlock(properties, false))
        .lang("Block of Uranium")
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(p -> p.mapColor(MapColor.COLOR_GREEN))
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.BEACON_BASE_BLOCKS, Tags.Blocks.STORAGE_BLOCKS, ModBlockTags.STORAGE_BLOCKS_URANIUM)
        .item(RadiationBlockItem::new)
        .tag(ModItemTags.STORAGE_BLOCKS_URANIUM, Tags.Items.STORAGE_BLOCKS, ModItemTags.RADIATIONS)
        .build()
        .recipe(RegistrumBlockRecipeLoader::uraniumBlock)
        .register();

    public static final BlockEntry<? extends Block> PLUTONIUM_BLOCK = REGISTRUM
        .block("plutonium_block", properties -> new RadioactiveBlock(properties, true))
        .lang("Block of Plutonium")
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .tag(
            BlockTags.MINEABLE_WITH_PICKAXE,
            BlockTags.BEACON_BASE_BLOCKS,
            Tags.Blocks.STORAGE_BLOCKS,
            ModBlockTags.STORAGE_BLOCKS_PLUTONIUM
        )
        .item(RadiationBlockItem::new)
        .tag(ModItemTags.STORAGE_BLOCKS_PLUTONIUM, Tags.Items.STORAGE_BLOCKS, ModItemTags.RADIATIONS)
        .build()
        .recipe(RegistrumBlockRecipeLoader::plutoniumBlock)
        .register();

    public static final BlockEntry<? extends Block> BRONZE_BLOCK = REGISTRUM.block("bronze_block", Block::new)
        .lang("Block of Bronze")
        .initialProperties(() -> Blocks.COPPER_BLOCK)
        .properties(p -> p.mapColor(MapColor.TERRACOTTA_LIGHT_GRAY))
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.BEACON_BASE_BLOCKS, Tags.Blocks.STORAGE_BLOCKS, ModBlockTags.STORAGE_BLOCKS_BRONZE)
        .item()
        .tag(ModItemTags.STORAGE_BLOCKS_BRONZE, Tags.Items.STORAGE_BLOCKS)
        .build()
        .register();

    public static final BlockEntry<? extends Block> CUT_BRONZE_BLOCK = REGISTRUM
        .block("cut_bronze_block", Block::new)
        .lang("Cut Bronze")
        .initialProperties(ModBlocks.BRONZE_BLOCK::get)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .simpleItem()
        .register();

    public static final BlockEntry<? extends StairBlock> CUT_BRONZE_STAIRS = REGISTRUM
        .block("cut_bronze_stairs", properties -> new StairBlock(ModBlocks.CUT_BRONZE_BLOCK.getDefaultState(), properties))
        .initialProperties(ModBlocks.BRONZE_BLOCK::get)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .blockstate((ctx, provider) -> provider.stairsBlock(ctx.get(), AnvilCraft.of("block/cut_bronze_block")))
        .simpleItem()
        .register();

    public static final BlockEntry<? extends SlabBlock> CUT_BRONZE_SLAB = REGISTRUM
        .block("cut_bronze_slab", SlabBlock::new)
        .initialProperties(ModBlocks.BRONZE_BLOCK::get)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .blockstate((ctx, provider) -> {
            provider.slabBlock(ctx.get(), AnvilCraft.of("block/cut_bronze_block"), AnvilCraft.of("block/cut_bronze_block"));
        })
        .loot((tables, block) -> tables.add(block, tables.createSlabItemTable(block)))
        .simpleItem()
        .register();

    public static final BlockEntry<? extends RotatedPillarBlock> CUT_BRONZE_PILLAR = REGISTRUM
        .block("cut_bronze_pillar", RotatedPillarBlock::new)
        .initialProperties(ModBlocks.BRONZE_BLOCK::get)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .blockstate((ctx, provider) -> {
            provider.axisBlock(ctx.get(), AnvilCraft.of("block/cut_bronze_pillar"), AnvilCraft.of("block/cut_bronze_pillar_top"));
        })
        .simpleItem()
        .register();

    public static final BlockEntry<? extends Block> CHISELED_BRONZE_BLOCK = REGISTRUM
        .block("chiseled_bronze_block", Block::new)
        .initialProperties(ModBlocks.BRONZE_BLOCK::get)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .simpleItem()
        .register();

    public static final BlockEntry<? extends Block> BRASS_BLOCK = REGISTRUM.block("brass_block", Block::new)
        .lang("Block of Brass")
        .initialProperties(() -> Blocks.COPPER_BLOCK)
        .properties(p -> p.mapColor(MapColor.RAW_IRON))
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.BEACON_BASE_BLOCKS, Tags.Blocks.STORAGE_BLOCKS, ModBlockTags.STORAGE_BLOCKS_BRASS)
        .item()
        .tag(ModItemTags.STORAGE_BLOCKS_BRASS, Tags.Items.STORAGE_BLOCKS)
        .build()
        .register();

    public static final BlockEntry<? extends Block> CUT_BRASS_BLOCK = REGISTRUM
        .block("cut_brass_block", Block::new)
        .lang("Cut Brass")
        .initialProperties(ModBlocks.BRASS_BLOCK::get)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .simpleItem()
        .register();

    public static final BlockEntry<? extends StairBlock> CUT_BRASS_STAIRS = REGISTRUM
        .block("cut_brass_stairs", properties -> new StairBlock(ModBlocks.CUT_BRASS_BLOCK.getDefaultState(), properties))
        .initialProperties(ModBlocks.BRASS_BLOCK::get)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .blockstate((ctx, provider) -> provider.stairsBlock(ctx.get(), AnvilCraft.of("block/cut_brass_block")))
        .simpleItem()
        .register();

    public static final BlockEntry<? extends SlabBlock> CUT_BRASS_SLAB = REGISTRUM
        .block("cut_brass_slab", SlabBlock::new)
        .initialProperties(ModBlocks.BRASS_BLOCK::get)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .blockstate((ctx, provider) -> {
            provider.slabBlock(ctx.get(), AnvilCraft.of("block/cut_brass_block"), AnvilCraft.of("block/cut_brass_block"));
        })
        .loot((tables, block) -> tables.add(block, tables.createSlabItemTable(block)))
        .simpleItem()
        .register();

    public static final BlockEntry<? extends RotatedPillarBlock> CUT_BRASS_PILLAR = REGISTRUM
        .block("cut_brass_pillar", RotatedPillarBlock::new)
        .initialProperties(ModBlocks.BRASS_BLOCK::get)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .blockstate((ctx, provider) -> {
            provider.axisBlock(ctx.get(), AnvilCraft.of("block/cut_brass_pillar"), AnvilCraft.of("block/cut_brass_pillar_top"));
        })
        .simpleItem()
        .register();

    public static final BlockEntry<? extends Block> CHISELED_BRASS_BLOCK = REGISTRUM
        .block("chiseled_brass_block", Block::new)
        .initialProperties(ModBlocks.BRASS_BLOCK::get)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .simpleItem()
        .register();

    public static final BlockEntry<? extends Block> TOPAZ_BLOCK = REGISTRUM.block("topaz_block", Block::new)
        .lang("Block of Topaz")
        .initialProperties(() -> Blocks.EMERALD_BLOCK)
        .properties(p -> p.mapColor(MapColor.TERRACOTTA_YELLOW))
        .item()
        .tag(Tags.Items.STORAGE_BLOCKS, ModItemTags.STORAGE_BLOCKS_TOPAZ)
        .build()
        .tag(
            BlockTags.MINEABLE_WITH_PICKAXE,
            BlockTags.NEEDS_IRON_TOOL,
            BlockTags.BEACON_BASE_BLOCKS,
            Tags.Blocks.STORAGE_BLOCKS,
            ModBlockTags.STORAGE_BLOCKS_TOPAZ
        )
        .recipe(RegistrumBlockRecipeLoader::topazBlock)
        .register();

    public static final BlockEntry<? extends Block> RUBY_BLOCK = REGISTRUM.block("ruby_block", Block::new)
        .lang("Block of Ruby")
        .initialProperties(() -> Blocks.EMERALD_BLOCK)
        .properties(p -> p.mapColor(MapColor.COLOR_RED))
        .item()
        .tag(Tags.Items.STORAGE_BLOCKS, ModItemTags.STORAGE_BLOCKS_RUBY)
        .build()
        .tag(
            BlockTags.MINEABLE_WITH_PICKAXE,
            BlockTags.NEEDS_IRON_TOOL,
            BlockTags.BEACON_BASE_BLOCKS,
            Tags.Blocks.STORAGE_BLOCKS,
            ModBlockTags.STORAGE_BLOCKS_RUBY
        )
        .recipe(RegistrumBlockRecipeLoader::rubyBlock)
        .register();

    public static final BlockEntry<? extends Block> SAPPHIRE_BLOCK = REGISTRUM.block("sapphire_block", Block::new)
        .lang("Block of Sapphire")
        .initialProperties(() -> Blocks.EMERALD_BLOCK)
        .properties(p -> p.mapColor(MapColor.COLOR_BLUE))
        .item()
        .tag(Tags.Items.STORAGE_BLOCKS, ModItemTags.STORAGE_BLOCKS_SAPPHIRE)
        .build()
        .tag(
            BlockTags.MINEABLE_WITH_PICKAXE,
            BlockTags.NEEDS_IRON_TOOL,
            BlockTags.BEACON_BASE_BLOCKS,
            Tags.Blocks.STORAGE_BLOCKS,
            ModBlockTags.STORAGE_BLOCKS_SAPPHIRE
        )
        .recipe(RegistrumBlockRecipeLoader::sapphireBlock)
        .register();

    public static final BlockEntry<? extends Block> CHROMATIC_STONE = REGISTRUM.block("chromatic_stone", Block::new)
        .lang("Chromatic Stone")
        .initialProperties(() -> Blocks.EMERALD_BLOCK)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.NEEDS_IRON_TOOL)
        .simpleItem()
        .register();

    public static final BlockEntry<? extends Block> EXP_GEM_BLOCK = REGISTRUM.block("exp_gem_block", Block::new)
        .lang("Block of Experience Gem")
        .initialProperties(() -> Blocks.EMERALD_BLOCK)
        .properties(p -> p.mapColor(MapColor.COLOR_LIGHT_GREEN))
        .item()
        .tag(Tags.Items.STORAGE_BLOCKS, ModItemTags.STORAGE_BLOCKS_EXP_GEM)
        .build()
        .tag(
            BlockTags.MINEABLE_WITH_PICKAXE,
            BlockTags.NEEDS_IRON_TOOL,
            BlockTags.BEACON_BASE_BLOCKS,
            Tags.Blocks.STORAGE_BLOCKS,
            ModBlockTags.STORAGE_BLOCKS_EXP_GEM
        )
        .recipe(RegistrumBlockRecipeLoader::expGemBlock)
        .register();

    public static final BlockEntry<? extends Block> RESIN_BLOCK = REGISTRUM.block("resin_block", ResinBlock::new)
        .lang("Block of Resin")
        .initialProperties(() -> Blocks.SLIME_BLOCK)
        .properties(p -> p.mapColor(MapColor.SAND))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .properties(properties -> properties.sound(SoundType.HONEY_BLOCK))
        .item(ResinBlockItem::new)
        .tag(Tags.Items.STORAGE_BLOCKS, ModItemTags.STORAGE_BLOCKS_RESIN)
        .build()
        .tag(Tags.Blocks.STORAGE_BLOCKS, ModBlockTags.STORAGE_BLOCKS_RESIN)
        .recipe(RegistrumBlockRecipeLoader::resinBlock)
        .register();

    public static final BlockEntry<? extends Block> AMBER_BLOCK = REGISTRUM.block("amber_block", AmberBlock::new)
        .lang("Block of Amber")
        .initialProperties(() -> Blocks.EMERALD_BLOCK)
        .properties(p -> p.mapColor(MapColor.COLOR_ORANGE))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .properties(properties -> properties.noOcclusion().pushReaction(PushReaction.DESTROY))
        .item()
        .tag(Tags.Items.STORAGE_BLOCKS, ModItemTags.STORAGE_BLOCKS_AMBER)
        .build()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, Tags.Blocks.STORAGE_BLOCKS, ModBlockTags.STORAGE_BLOCKS_AMBER)
        .recipe(RegistrumBlockRecipeLoader::amberBlock)
        .register();

    public static final BlockEntry<MobAmberBlock> MOB_AMBER_BLOCK = REGISTRUM.block("mob_amber_block", MobAmberBlock::new)
        .lang("Block of Amber with Mob")
        .blockstate(DataGenUtil::noExtraModelOrState)
        .item(HasMobBlockItem::new)
        .build()
        .initialProperties(ModBlocks.AMBER_BLOCK)
        .loot((ctx, prov) -> {
            LootTable.Builder builder = LootTable.lootTable()
                .withPool(LootPool.lootPool()
                    .setRolls(ConstantValue.exactly(1.0f))
                    .add(LootItem.lootTableItem(ModBlocks.MOB_AMBER_BLOCK))
                    .apply(CopyComponentsFunction.copyComponents(CopyComponentsFunction.Source.BLOCK_ENTITY)
                        .include(ModComponents.SAVED_ENTITY)));
            ctx.add(prov, builder);
        })
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .register();

    public static final BlockEntry<ResentfulAmberBlock> RESENTFUL_AMBER_BLOCK = REGISTRUM.block(
            "resentful_amber_block",
            ResentfulAmberBlock::new
        )
        .lang("Resentful Block of Amber")
        .blockstate(DataGenUtil::noExtraModelOrState)
        .item(HasMobBlockItem::new)
        .build()
        .initialProperties(ModBlocks.AMBER_BLOCK)
        .loot((ctx, prov) -> {
            LootTable.Builder builder = LootTable.lootTable()
                .withPool(LootPool.lootPool()
                    .setRolls(ConstantValue.exactly(1.0f))
                    .add(LootItem.lootTableItem(ModBlocks.RESENTFUL_AMBER_BLOCK))
                    .apply(CopyComponentsFunction.copyComponents(CopyComponentsFunction.Source.BLOCK_ENTITY)
                        .include(ModComponents.SAVED_ENTITY)));
            ctx.add(prov, builder);
        })
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .register();
    public static final BlockEntry<? extends Block> TEMPERING_GLASS = REGISTRUM.block("tempering_glass", TransparentBlock::new)
        .initialProperties(() -> Blocks.GLASS)
        .lang("Royal Glass")
        .properties(properties -> properties.explosionResistance(1200.0f)
            .noOcclusion()
            .isValidSpawn(ModBlocks::never)
            .isRedstoneConductor(ModBlocks::never)
            .isSuffocating(ModBlocks::never)
            .isViewBlocking(ModBlocks::never))
        .blockstate((ctx, provider) -> {
            provider.simpleBlock(ctx.get());
            provider.models().cubeAll(ctx.getName(), provider.modLoc("block/" + ctx.getName())).renderType("translucent");
        })
        .item()
        .tag(Tags.Items.GLASS_BLOCKS)
        .build()
        .tag(Tags.Blocks.GLASS_BLOCKS)
        .register();

    public static final BlockEntry<? extends Block> FROST_GLASS = REGISTRUM.block("frost_glass", TransparentBlock::new)
        .initialProperties(() -> Blocks.GLASS)
        .properties(p -> p.mapColor(MapColor.TERRACOTTA_BLUE))
        .properties(properties -> properties.explosionResistance(1200)
            .noOcclusion()
            .isValidSpawn(ModBlocks::never)
            .isRedstoneConductor(ModBlocks::never)
            .isSuffocating(ModBlocks::never)
            .isViewBlocking(ModBlocks::never))
        .blockstate((ctx, provider) -> {
            provider.simpleBlock(ctx.get());
            provider.models().cubeAll(ctx.getName(), provider.modLoc("block/" + ctx.getName())).renderType("translucent");
        })
        .tag(Tags.Blocks.GLASS_BLOCKS)
        .item()
        .tag(Tags.Items.GLASS_BLOCKS)
        .build()
        .register();

    public static final BlockEntry<HypercubeBlock> HYPERCUBE = REGISTRUM.block("hypercube", HypercubeBlock::new)
        .initialProperties(() -> Blocks.GLASS)
        .properties(properties -> properties.explosionResistance(1200.0f)
            .noOcclusion()
            .isValidSpawn(ModBlocks::never)
            .isRedstoneConductor(ModBlocks::never)
            .isSuffocating(ModBlocks::never)
            .isViewBlocking(ModBlocks::never))
        .blockstate((ctx, provider) -> provider.getVariantBuilder(ctx.get())
            .partialState()
            .addModels(new ConfiguredModel(provider.models().getExistingFile(ctx.getId().withPrefix("block/")))))
        .simpleItem()
        .register();

    public static final BlockEntry<? extends Block> EMBER_GLASS = REGISTRUM.block("ember_glass", TransparentBlock::new)
        .initialProperties(() -> Blocks.GLASS)
        .properties(p -> p.mapColor(MapColor.TERRACOTTA_GRAY))
        .properties(properties -> properties.explosionResistance(1200)
            .noOcclusion()
            .isValidSpawn(ModBlocks::never)
            .isRedstoneConductor(ModBlocks::never)
            .isSuffocating(ModBlocks::never)
            .isViewBlocking(ModBlocks::never))
        .blockstate((ctx, provider) -> {
            provider.simpleBlock(ctx.get());
            provider.models().cubeAll(ctx.getName(), provider.modLoc("block/" + ctx.getName())).renderType("translucent");
        })
        .tag(BlockTags.WITHER_IMMUNE, BlockTags.DRAGON_IMMUNE, Tags.Blocks.GLASS_BLOCKS)
        .item()
        .properties(Item.Properties::fireResistant)
        .tag(Tags.Items.GLASS_BLOCKS)
        .build()
        .register();

    public static final BlockEntry<? extends Block> CINERITE = REGISTRUM.block(
            "cinerite",
            (b) -> new ColoredFallingBlock(new ColorRGBA(0xDEDEDE), b)
        )
        .initialProperties(() -> Blocks.SAND)
        .properties(p -> p.mapColor(MapColor.STONE))
        .simpleItem()
        .tag(BlockTags.MINEABLE_WITH_SHOVEL)
        .register();

    public static final BlockEntry<? extends Block> QUARTZ_SAND = REGISTRUM.block(
            "quartz_sand",
            (b) -> new ColoredFallingBlock(new ColorRGBA(0xFFFFCD), b)
        )
        .initialProperties(() -> Blocks.SAND)
        .simpleItem()
        .tag(BlockTags.MINEABLE_WITH_SHOVEL)
        .register();

    public static final BlockEntry<LevitationPowderBlock> LEVITATION_POWDER_BLOCK = REGISTRUM.block(
            "levitation_powder_block",
            LevitationPowderBlock::new
        )
        .lang("Block of Levitation Powder")
        .initialProperties(() -> Blocks.SAND)
        .item(LevitationBlockItem::new)
        .tag(ModItemTags.LEVITATIONALS)
        .recipe(RegistrumBlockRecipeLoader::levitationPowderBlock)
        .build()
        .tag(BlockTags.MINEABLE_WITH_SHOVEL, ModBlockTags.NEUTRONIUM_CANNOT_PASS_THROUGH)
        .register();

    public static final BlockEntry<ControllableSandBlock> CONTROLLABLE_SAND = REGISTRUM.block(
            "controllable_sand",
            ControllableSandBlock::new
        )
        .initialProperties(() -> Blocks.SAND)
        .properties(BlockBehaviour.Properties::noOcclusion)
        .blockstate((ctx, provider) -> provider.getVariantBuilder(ctx.get())
            .partialState()
            .addModels(new ConfiguredModel(provider.models().getExistingFile(ctx.getId().withPrefix("block/")))))
        .simpleItem()
        .recipe(RegistrumBlockRecipeLoader::controllableSand)
        .tag(BlockTags.MINEABLE_WITH_SHOVEL, ModBlockTags.NEUTRONIUM_CANNOT_PASS_THROUGH)
        .register();

    public static final BlockEntry<ColoredFallingBlock> NETHER_DUST = REGISTRUM.block(
            "nether_dust",
            (b) -> new ColoredFallingBlock(new ColorRGBA(0x8B0000), b)
        )
        .simpleItem()
        .initialProperties(() -> Blocks.BLACK_CONCRETE_POWDER)
        .tag(BlockTags.MINEABLE_WITH_SHOVEL)
        .register();

    public static final BlockEntry<EndDustBlock> END_DUST = REGISTRUM.block("end_dust", EndDustBlock::new)
        .properties(p -> p.mapColor(MapColor.SAND))
        .item(EndDustBlockItem::new)
        .build()
        .initialProperties(() -> Blocks.BLACK_CONCRETE_POWDER)
        .tag(BlockTags.MINEABLE_WITH_SHOVEL)
        .register();

    public static final BlockEntry<ArrowBlock> ARROW = REGISTRUM
        .block("arrow", ArrowBlock::new)
        .initialProperties(() -> Blocks.STONE)
        .properties(properties -> properties.noOcclusion().noCollission().lightLevel(bs -> 10))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .simpleItem()
        .register();

    public static final BlockEntry<InstructBlock> CHECK_MARK = REGISTRUM
        .block("check_mark", InstructBlock::new)
        .initialProperties(() -> Blocks.STONE)
        .properties(properties -> properties.noOcclusion().noCollission().lightLevel(bs -> 10))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .simpleItem()
        .register();

    public static final BlockEntry<InstructBlock> CROSS_MARK = REGISTRUM
        .block("cross_mark", InstructBlock::new)
        .initialProperties(() -> Blocks.STONE)
        .properties(properties -> properties.noOcclusion().noCollission().lightLevel(bs -> 10))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .simpleItem()
        .register();

    public static final BlockEntry<InstructBlock> EXCLAMATION_MARK = REGISTRUM
        .block("exclamation_mark", InstructBlock::new)
        .initialProperties(() -> Blocks.STONE)
        .properties(properties -> properties.noOcclusion().noCollission().lightLevel(bs -> 10))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .simpleItem()
        .register();

    public static final BlockEntry<InstructBlock> QUESTION_MARK = REGISTRUM
        .block("question_mark", InstructBlock::new)
        .initialProperties(() -> Blocks.STONE)
        .properties(properties -> properties.noOcclusion().noCollission().lightLevel(bs -> 10))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .simpleItem()
        .register();

    public static final BlockEntry<RuinsBlock> RUINS_BLOCK = REGISTRUM.block("ruins_block", RuinsBlock::new)
        .properties(properties -> properties.noOcclusion().dynamicShape()
            .isValidSpawn(ModBlocks::never)
            .isRedstoneConductor(ModBlocks::never)
            .isSuffocating(ModBlocks::never)
            .isViewBlocking(ModBlocks::never))
        .blockstate((context, provider) -> provider.simpleBlock(context.get(),
            provider.models().cubeAll("ruins_block", ResourceLocation.withDefaultNamespace("block/chiseled_stone_bricks"))))
        .loot((tables, block) -> tables.add(block, LootTable.lootTable()))
        .item(RuinsBlockItem::new)
        .model((context, provider) -> provider.getBuilder(context.getName())
            .parent(new ModelFile.UncheckedModelFile("minecraft:builtin/entity"))
            .transforms()
            .transform(ItemDisplayContext.GUI).rotation(30, 225, 0).scale(0.625f).end()
            .transform(ItemDisplayContext.GROUND).translation(0, 3, 0).scale(0.25f).end()
            .transform(ItemDisplayContext.FIXED).scale(0.5f).end()
            .transform(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND).rotation(75, 45, 0).translation(0, 2.5f, 0).scale(0.375f).end()
            .transform(ItemDisplayContext.FIRST_PERSON_RIGHT_HAND).rotation(0, 45, 0).scale(0.4f).end()
            .transform(ItemDisplayContext.FIRST_PERSON_LEFT_HAND).rotation(0, 225, 0).scale(0.4f).end()
            .end())
        .build()
        .register();

    public static final BlockEntry<WipBlock> WIP_BLOCK = REGISTRUM.block("wip_block", WipBlock::new)
        .properties(properties -> properties.noOcclusion()
            .lightLevel(bs -> 1)
            .isValidSpawn(ModBlocks::never)
            .isRedstoneConductor(ModBlocks::never)
            .isSuffocating(ModBlocks::never)
            .isViewBlocking(ModBlocks::never))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .register();

    public static final BlockEntry<CakeBaseBlock> CAKE_BASE_BLOCK = REGISTRUM.block("cake_base_block", CakeBaseBlock::new)
        .initialProperties(() -> Blocks.CAKE)
        .properties(p -> p.mapColor(MapColor.COLOR_ORANGE))
        .item()
        .tag(Tags.Items.FOODS, Tags.Items.FOODS_EDIBLE_WHEN_PLACED)
        .build()
        .tag(BlockTags.MINEABLE_WITH_SHOVEL)
        .register();

    public static final BlockEntry<CreamBlock> CREAM_BLOCK = REGISTRUM.block("cream_block", CreamBlock::new)
        .initialProperties(() -> Blocks.CAKE)
        .properties(p -> p.mapColor(MapColor.QUARTZ))
        .item()
        .tag(Tags.Items.FOODS, Tags.Items.FOODS_EDIBLE_WHEN_PLACED)
        .build()
        .tag(BlockTags.MINEABLE_WITH_SHOVEL)
        .register();

    public static final BlockEntry<BerryCreamBlock> BERRY_CREAM_BLOCK = REGISTRUM.block("berry_cream_block", BerryCreamBlock::new)
        .initialProperties(() -> Blocks.CAKE)
        .properties(p -> p.mapColor(MapColor.COLOR_PINK))
        .item()
        .tag(Tags.Items.FOODS, Tags.Items.FOODS_EDIBLE_WHEN_PLACED)
        .build()
        .tag(BlockTags.MINEABLE_WITH_SHOVEL)
        .register();

    public static final BlockEntry<ChocolateCreamBlock> CHOCOLATE_CREAM_BLOCK = REGISTRUM.block(
            "chocolate_cream_block",
            ChocolateCreamBlock::new
        )
        .initialProperties(() -> Blocks.CAKE)
        .properties(p -> p.mapColor(MapColor.COLOR_BROWN))
        .item()
        .tag(Tags.Items.FOODS, Tags.Items.FOODS_EDIBLE_WHEN_PLACED)
        .build()
        .tag(BlockTags.MINEABLE_WITH_SHOVEL)
        .register();

    public static final BlockEntry<CakeBlock> CAKE_BLOCK = REGISTRUM.block("cake_block", CakeBlock::new)
        .initialProperties(() -> Blocks.CAKE)
        .properties(p -> p.mapColor(MapColor.QUARTZ))
        .blockstate((context, provider) -> provider.simpleBlock(context.get(), DangerUtil.genConfiguredModel("block/cake_block").get()))
        .item()
        .tag(Tags.Items.FOODS, Tags.Items.FOODS_EDIBLE_WHEN_PLACED)
        .build()
        .tag(BlockTags.MINEABLE_WITH_SHOVEL)
        .register();

    public static final BlockEntry<BerryCakeBlock> BERRY_CAKE_BLOCK = REGISTRUM.block("berry_cake_block", BerryCakeBlock::new)
        .initialProperties(() -> Blocks.CAKE)
        .properties(p -> p.mapColor(MapColor.COLOR_PINK))
        .blockstate((context, provider) -> provider.simpleBlock(
            context.get(),
            DangerUtil.genConfiguredModel("block/berry_cake_block").get()
        ))
        .item()
        .tag(Tags.Items.FOODS, Tags.Items.FOODS_EDIBLE_WHEN_PLACED)
        .build()
        .tag(BlockTags.MINEABLE_WITH_SHOVEL)
        .register();

    public static final BlockEntry<ChocolateCakeBlock> CHOCOLATE_CAKE_BLOCK = REGISTRUM.block(
            "chocolate_cake_block",
            ChocolateCakeBlock::new
        )
        .initialProperties(() -> Blocks.CAKE)
        .properties(p -> p.mapColor(MapColor.COLOR_BROWN))
        .blockstate((context, provider) -> provider.simpleBlock(
            context.get(),
            DangerUtil.genConfiguredModel("block/chocolate_cake_block").get()
        ))
        .item()
        .tag(Tags.Items.FOODS, Tags.Items.FOODS_EDIBLE_WHEN_PLACED)
        .build()
        .tag(BlockTags.MINEABLE_WITH_SHOVEL)
        .register();

    public static final BlockEntry<LargeCakeBlock> LARGE_CAKE = REGISTRUM.block("large_cake", LargeCakeBlock::new)
        .initialProperties(() -> Blocks.CAKE)
        .properties(p -> p.mapColor(MapColor.QUARTZ))
        .properties(BlockBehaviour.Properties::noOcclusion)
        .blockstate(DataGenUtil::noExtraModelOrState)
        .loot((ctx, prov) -> {
            LootTable.Builder builder = LootTable.lootTable().setRandomSequence(ResourceLocation.withDefaultNamespace("blocks/large_cake"));
            ctx.add(prov, builder);
        })
        .item(LargeCakeBlockItem::new)
        .properties(properties -> properties.stacksTo(16))
        .tag(Tags.Items.FOODS, Tags.Items.FOODS_EDIBLE_WHEN_PLACED)
        .build()
        .register();

    public static final BlockEntry<HoneyCreamBlock> HONEY_CREAM_BLOCK = REGISTRUM.block(
            "honey_cream_block",
            HoneyCreamBlock::new
        )
        .initialProperties(() -> Blocks.CAKE)
        .properties(p -> p.mapColor(MapColor.SAND))
        .item()
        .tag(Tags.Items.FOODS, Tags.Items.FOODS_EDIBLE_WHEN_PLACED)
        .build()
        .tag(BlockTags.MINEABLE_WITH_SHOVEL)
        .register();

    public static final BlockEntry<HoneyCakeBlock> HONEY_CAKE_BLOCK = REGISTRUM.block(
            "honey_cake_block",
            HoneyCakeBlock::new
        )
        .initialProperties(() -> Blocks.CAKE)
        .properties(p -> p.mapColor(MapColor.SAND))
        .blockstate((context, provider) -> provider.simpleBlock(
            context.get(),
            DangerUtil.genConfiguredModel("block/honey_cake_block").get()
        ))
        .item()
        .tag(Tags.Items.FOODS, Tags.Items.FOODS_EDIBLE_WHEN_PLACED)
        .build()
        .tag(BlockTags.MINEABLE_WITH_SHOVEL)
        .register();

    public static final BlockEntry<MatchaCreamBlock> MATCHA_CREAM_BLOCK = REGISTRUM.block(
            "matcha_cream_block",
            MatchaCreamBlock::new
        )
        .initialProperties(() -> Blocks.CAKE)
        .properties(p -> p.mapColor(MapColor.COLOR_GREEN))
        .item()
        .tag(Tags.Items.FOODS, Tags.Items.FOODS_EDIBLE_WHEN_PLACED)
        .build()
        .tag(BlockTags.MINEABLE_WITH_SHOVEL)
        .register();

    public static final BlockEntry<MatchaCakeBlock> MATCHA_CAKE_BLOCK = REGISTRUM.block(
            "matcha_cake_block",
            MatchaCakeBlock::new
        )
        .initialProperties(() -> Blocks.CAKE)
        .properties(p -> p.mapColor(MapColor.COLOR_GREEN))
        .blockstate((context, provider) -> provider.simpleBlock(
            context.get(),
            DangerUtil.genConfiguredModel("block/matcha_cake_block").get()
        ))
        .item()
        .tag(Tags.Items.FOODS, Tags.Items.FOODS_EDIBLE_WHEN_PLACED)
        .build()
        .tag(BlockTags.MINEABLE_WITH_SHOVEL)
        .register();

    public static final BlockEntry<CookieBlock> COOKIE_BLOCK = REGISTRUM.block(
            "cookie_block",
            CookieBlock::new
        )
        .properties(properties -> properties
            .mapColor(MapColor.DIRT)
            .instrument(NoteBlockInstrument.BASEDRUM)
            .strength(0.4F)
            .sound(SoundType.NETHERRACK))
        .item()
        .build()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, Tags.Blocks.STORAGE_BLOCKS)
        .recipe(RegistrumBlockRecipeLoader::cookieBlock)
        .register();

    public static final BlockEntry<CookiePillarBlock> COOKIE_PILLAR = REGISTRUM.block(
            "cookie_pillar",
            CookiePillarBlock::new
        )
        .properties(properties -> properties
            .mapColor(MapColor.DIRT)
            .instrument(NoteBlockInstrument.BASEDRUM)
            .strength(0.4F)
            .sound(SoundType.NETHERRACK))
        .blockstate((context, provider) -> {
            var model = provider.models().getExistingFile(AnvilCraft.of("block/cookie_pillar"));
            provider.getVariantBuilder(context.get()).forAllStates(state -> {
                Direction.Axis axis = state.getValue(RotatedPillarBlock.AXIS);
                int rotationX = axis == Direction.Axis.Y ? 0 : 90;
                int rotationY = axis == Direction.Axis.X ? 90 : 0;
                return ConfiguredModel.builder()
                    .modelFile(model)
                    .rotationX(rotationX)
                    .rotationY(rotationY)
                    .build();
            });
        })
        .item()
        .build()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, Tags.Blocks.STORAGE_BLOCKS)
        .recipe(RegistrumBlockRecipeLoader::cookiePillar)
        .register();

    public static final BlockEntry<StepEffectBlock> CHOCOLATE_BLOCK = REGISTRUM.block(
            "chocolate_block",
            properties -> new StepEffectBlock(properties, StepEffectBlock::stepOnChocolateBlock)
        )
        .lang("Block of Chocolate")
        .initialProperties(() -> Blocks.STONE)
        .properties(p -> p.mapColor(MapColor.COLOR_BROWN))
        .item()
        .tag(Tags.Items.STORAGE_BLOCKS)
        .build()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, Tags.Blocks.STORAGE_BLOCKS)
        .recipe(RegistrumBlockRecipeLoader::chocolateBlock)
        .register();

    public static final BlockEntry<StepEffectBlock> BLACK_CHOCOLATE_BLOCK = REGISTRUM.block(
            "black_chocolate_block",
            properties -> new StepEffectBlock(properties, StepEffectBlock::stepOnBlackChocolateBlock)
        )
        .lang("Block of Black Chocolate")
        .initialProperties(() -> Blocks.STONE)
        .properties(p -> p.mapColor(MapColor.TERRACOTTA_BLACK))
        .item()
        .tag(Tags.Items.STORAGE_BLOCKS)
        .build()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, Tags.Blocks.STORAGE_BLOCKS)
        .recipe(RegistrumBlockRecipeLoader::blackChocolateBlock)
        .register();

    public static final BlockEntry<StepEffectBlock> WHITE_CHOCOLATE_BLOCK = REGISTRUM.block(
            "white_chocolate_block",
            properties -> new StepEffectBlock(properties, StepEffectBlock::stepOnWhiteChocolateBlock)
        )
        .lang("Block of White Chocolate")
        .initialProperties(() -> Blocks.STONE)
        .properties(p -> p.mapColor(MapColor.QUARTZ))
        .item()
        .tag(Tags.Items.STORAGE_BLOCKS)
        .build()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, Tags.Blocks.STORAGE_BLOCKS)
        .recipe(RegistrumBlockRecipeLoader::whiteChocolateBlock)
        .register();

    public static final BlockEntry<StepEffectBlock> BLACK_WHITE_CHOCOLATE_BLOCK = REGISTRUM.block(
            "black_white_chocolate_block",
            properties -> new StepEffectBlock(properties, StepEffectBlock::stepOnBlackWhiteChocolateBlock)
        )
        .lang("Block of Black and White Chocolate")
        .initialProperties(() -> Blocks.STONE)
        .blockstate((context, provider) -> provider.simpleBlock(
            context.get(),
            DangerUtil.genConfiguredModel("block/black_white_chocolate_block").get()
        ))
        .item()
        .tag(Tags.Items.STORAGE_BLOCKS)
        .build()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, Tags.Blocks.STORAGE_BLOCKS)
        .recipe(RegistrumBlockRecipeLoader::blackWhiteChocolateBlock)
        .register();

    public static final BlockEntry<StepEffectSlabBlock> CHOCOLATE_SLAB = REGISTRUM.block(
            "chocolate_slab",
            properties -> new StepEffectSlabBlock(properties, StepEffectBlock::stepOnChocolateBlock)
        )
        .initialProperties(() -> Blocks.STONE)
        .properties(p -> p.mapColor(MapColor.COLOR_BROWN))
        .item()
        .tag(ItemTags.SLABS)
        .build()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.SLABS)
        .blockstate((ctx, provider) -> {
            provider.slabBlock(ctx.get(), AnvilCraft.of("block/chocolate_block"), AnvilCraft.of("block/chocolate_block"));
        })
        .recipe(RegistrumBlockRecipeLoader::chocolateSlab)
        .loot((tables, block) -> tables.add(block, tables.createSlabItemTable(block)))
        .register();

    public static final BlockEntry<StepEffectSlabBlock> BLACK_CHOCOLATE_SLAB = REGISTRUM.block(
            "black_chocolate_slab",
            properties -> new StepEffectSlabBlock(properties, StepEffectBlock::stepOnBlackChocolateBlock)
        )
        .initialProperties(() -> Blocks.STONE)
        .properties(p -> p.mapColor(MapColor.TERRACOTTA_BLACK))
        .item()
        .tag(ItemTags.SLABS)
        .build()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.SLABS)
        .blockstate((ctx, provider) -> {
            provider.slabBlock(ctx.get(), AnvilCraft.of("block/black_chocolate_block"), AnvilCraft.of("block/black_chocolate_block"));
        })
        .recipe(RegistrumBlockRecipeLoader::blackChocolateSlab)
        .loot((tables, block) -> tables.add(block, tables.createSlabItemTable(block)))
        .register();

    public static final BlockEntry<StepEffectSlabBlock> WHITE_CHOCOLATE_SLAB = REGISTRUM.block(
            "white_chocolate_slab",
            properties -> new StepEffectSlabBlock(properties, StepEffectBlock::stepOnWhiteChocolateBlock)
        )
        .initialProperties(() -> Blocks.STONE)
        .properties(p -> p.mapColor(MapColor.QUARTZ))
        .item()
        .tag(ItemTags.SLABS)
        .build()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.SLABS)
        .blockstate((ctx, provider) -> {
            provider.slabBlock(ctx.get(), AnvilCraft.of("block/white_chocolate_block"), AnvilCraft.of("block/white_chocolate_block"));
        })
        .recipe(RegistrumBlockRecipeLoader::whiteChocolateSlab)
        .loot((tables, block) -> tables.add(block, tables.createSlabItemTable(block)))
        .register();

    public static final BlockEntry<StepEffectStairBlock> CHOCOLATE_STAIRS = REGISTRUM.block(
            "chocolate_stairs",
            properties -> new StepEffectStairBlock(
                ModBlocks.CHOCOLATE_BLOCK.getDefaultState(),
                properties,
                StepEffectBlock::stepOnChocolateBlock
            )
        )
        .initialProperties(() -> Blocks.STONE)
        .properties(p -> p.mapColor(MapColor.COLOR_BROWN))
        .item()
        .tag(ItemTags.STAIRS)
        .build()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.STAIRS)
        .blockstate((ctx, provider) -> {
            provider.stairsBlock(ctx.get(), AnvilCraft.of("block/chocolate_block"));
        })
        .recipe(RegistrumBlockRecipeLoader::chocolateStairs)
        .register();

    public static final BlockEntry<StepEffectStairBlock> BLACK_CHOCOLATE_STAIRS = REGISTRUM.block(
            "black_chocolate_stairs",
            properties -> new StepEffectStairBlock(
                ModBlocks.BLACK_CHOCOLATE_BLOCK.getDefaultState(),
                properties,
                StepEffectBlock::stepOnBlackChocolateBlock
            )
        )
        .initialProperties(() -> Blocks.STONE)
        .properties(p -> p.mapColor(MapColor.TERRACOTTA_BLACK))
        .item()
        .tag(ItemTags.STAIRS)
        .build()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.STAIRS)
        .blockstate((ctx, provider) -> {
            provider.stairsBlock(ctx.get(), AnvilCraft.of("block/black_chocolate_block"));
        })
        .recipe(RegistrumBlockRecipeLoader::blackChocolateStairs)
        .register();

    public static final BlockEntry<StepEffectStairBlock> WHITE_CHOCOLATE_STAIRS = REGISTRUM.block(
            "white_chocolate_stairs",
            properties -> new StepEffectStairBlock(
                ModBlocks.WHITE_CHOCOLATE_BLOCK.getDefaultState(),
                properties,
                StepEffectBlock::stepOnWhiteChocolateBlock
            )
        )
        .initialProperties(() -> Blocks.STONE)
        .properties(p -> p.mapColor(MapColor.QUARTZ))
        .item()
        .tag(ItemTags.STAIRS)
        .build()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.STAIRS)
        .blockstate((ctx, provider) -> {
            provider.stairsBlock(ctx.get(), AnvilCraft.of("block/white_chocolate_block"));
        })
        .recipe(RegistrumBlockRecipeLoader::whiteChocolateStairs)
        .register();

    public static final Map<Color, BlockEntry<ReinforcedConcreteBlock>> REINFORCED_CONCRETES;
    public static final Map<Color, BlockEntry<SlabBlock>> REINFORCED_CONCRETE_SLABS;
    public static final Map<Color, BlockEntry<StairBlock>> REINFORCED_CONCRETE_STAIRS;
    public static final Map<Color, BlockEntry<WallBlock>> REINFORCED_CONCRETE_WALLS;

    static {
        EnumMap<Color, BlockEntry<ReinforcedConcreteBlock>> full = new EnumMap<>(Color.class);
        EnumMap<Color, BlockEntry<SlabBlock>> slab = new EnumMap<>(Color.class);
        EnumMap<Color, BlockEntry<StairBlock>> stair = new EnumMap<>(Color.class);
        EnumMap<Color, BlockEntry<WallBlock>> wall = new EnumMap<>(Color.class);
        for (Color color : Color.values()) {
            var entryFull = ModBlocks.registerReinforcedConcreteBlock(color);
            full.put(color, entryFull);

            var entrySlab = ModBlocks.registerReinforcedConcreteSlabBlock(color, entryFull);
            slab.put(color, entrySlab);

            var entryStair = ModBlocks.registerReinforcedConcreteStairBlock(color, entryFull);
            stair.put(color, entryStair);

            var entryWall = ModBlocks.registerReinforcedConcreteWallBlock(color, entryFull);
            wall.put(color, entryWall);
        }
        REINFORCED_CONCRETES = Collections.unmodifiableMap(full);
        REINFORCED_CONCRETE_SLABS = Collections.unmodifiableMap(slab);
        REINFORCED_CONCRETE_STAIRS = Collections.unmodifiableMap(stair);
        REINFORCED_CONCRETE_WALLS = Collections.unmodifiableMap(wall);
    }

    private static BlockEntry<ReinforcedConcreteBlock> registerReinforcedConcreteBlock(Color color) {
        String id = color + "_reinforced_concrete";
        return REGISTRUM.block(id, ReinforcedConcreteBlock::new)
            .aliasFrom(AnvilCraft.of("reinforced_concrete_" + color))
            .initialProperties(() -> Blocks.TERRACOTTA)
            .properties(properties -> properties
                .mapColor(DyeColor.byName(color.getSerializedName(), DyeColor.GRAY))
                .destroyTime(2.0f).explosionResistance(15.0f))
            .item()
            .tag(ModItemTags.REINFORCED_CONCRETE, Tags.Items.DYED, ModItemTags.DYED_COLORS.get(color))
            .build()
            .blockstate((ctx, provider) -> {
                provider.models()
                    .getBuilder(id)
                    .parent(DangerUtil.genUncheckedModelFile("minecraft", "block/cube_all").get())
                    .texture("all", "block/" + id);
                provider.models()
                    .getBuilder(id + "_top")
                    .parent(DangerUtil.genUncheckedModelFile("minecraft", "block/cube_column").get())
                    .texture("end", "block/" + id)
                    .texture("side", "block/" + id + "_top");
                provider.models()
                    .getBuilder(id + "_bottom")
                    .parent(DangerUtil.genUncheckedModelFile("minecraft", "block/cube_column").get())
                    .texture("end", "block/" + id)
                    .texture("side", "block/" + id + "_bottom");
                provider.getVariantBuilder(ctx.get())
                    .forAllStates(blockState -> switch (blockState.getValue(ReinforcedConcreteBlock.HALF)) {
                        case TOP -> DangerUtil.genConfiguredModel("block/" + id + "_top").get();
                        case SINGLE -> DangerUtil.genConfiguredModel("block/" + id).get();
                        case BOTTOM -> DangerUtil.genConfiguredModel("block/" + id + "_bottom").get();
                    });
            })
            .tag(BlockTags.MINEABLE_WITH_PICKAXE, Tags.Blocks.DYED, ModBlockTags.DYED_COLORS.get(color))
            .register();
    }

    private static BlockEntry<SlabBlock> registerReinforcedConcreteSlabBlock(Color color, BlockEntry<ReinforcedConcreteBlock> parent) {
        return REGISTRUM.block(color + "_reinforced_concrete_slab", SlabBlock::new)
            .aliasFrom(AnvilCraft.of("reinforced_concrete_" + color + "_slab"))
            .initialProperties(() -> Blocks.TERRACOTTA)
            .properties(properties -> properties
                .mapColor(DyeColor.byName(color.getSerializedName(), DyeColor.GRAY))
                .destroyTime(2.0f).explosionResistance(15.0f))
            .item()
            .tag(ModItemTags.REINFORCED_CONCRETE, ItemTags.SLABS, Tags.Items.DYED, ModItemTags.DYED_COLORS.get(color))
            .build()
            .blockstate((ctx, provider) -> provider.slabBlock(
                ctx.get(),
                AnvilCraft.of("block/" + parent.getId().getPath()),
                AnvilCraft.of("block/" + parent.getId().getPath())
            ))
            .loot((tables, block) -> tables.add(block, tables.createSlabItemTable(block)))
            .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.SLABS, Tags.Blocks.DYED, ModBlockTags.DYED_COLORS.get(color))
            .recipe(RegistrumBlockRecipeLoader.reinforcedConcreteSlab(parent))
            .register();
    }

    private static BlockEntry<StairBlock> registerReinforcedConcreteStairBlock(Color color, BlockEntry<ReinforcedConcreteBlock> parent) {
        return REGISTRUM.block(
                color + "_reinforced_concrete_stairs",
                properties -> new StairBlock(parent.getDefaultState(), properties)
            )
            .aliasFrom(AnvilCraft.of("reinforced_concrete_" + color + "_stair"))
            .initialProperties(() -> Blocks.TERRACOTTA)
            .properties(properties -> properties
                .mapColor(DyeColor.byName(color.getSerializedName(), DyeColor.GRAY))
                .destroyTime(2.0f).explosionResistance(15.0f))
            .item()
            .tag(ModItemTags.REINFORCED_CONCRETE, ItemTags.STAIRS, Tags.Items.DYED, ModItemTags.DYED_COLORS.get(color))
            .build()
            .blockstate((ctx, provider) -> provider.stairsBlock(ctx.get(), parent.getId().withPrefix("block/")))
            .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.STAIRS, Tags.Blocks.DYED, ModBlockTags.DYED_COLORS.get(color))
            .recipe(RegistrumBlockRecipeLoader.reinforcedConcreteStair(parent))
            .register();
    }

    private static BlockEntry<WallBlock> registerReinforcedConcreteWallBlock(Color color, BlockEntry<ReinforcedConcreteBlock> parent) {
        return REGISTRUM.block(color + "_reinforced_concrete_wall", WallBlock::new)
            .aliasFrom(AnvilCraft.of("reinforced_concrete_" + color + "_wall"))
            .initialProperties(() -> Blocks.TERRACOTTA)
            .properties(properties -> properties
                .mapColor(DyeColor.byName(color.getSerializedName(), DyeColor.GRAY))
                .destroyTime(2.0f).explosionResistance(15.0f))
            .blockstate((ctx, provider) -> provider.wallBlock(ctx.get(), parent.getId().withPrefix("block/").withSuffix("_wall")))
            .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.WALLS, Tags.Blocks.DYED, ModBlockTags.DYED_COLORS.get(color))
            .recipe(RegistrumBlockRecipeLoader.reinforcedConcreteWall(parent))
            .item()
            .model((ctx, provide) -> provide.wallInventory(
                ctx.getName(),
                ctx.getId().withPrefix("block/")
            ))
            .tag(ModItemTags.REINFORCED_CONCRETE, ItemTags.WALLS, Tags.Items.DYED, ModItemTags.DYED_COLORS.get(color))
            .build()
            .register();
    }

    public static final BlockEntry<HeatedBlock> HEATED_NETHERITE_BLOCK = REGISTRUM.block("heated_netherite_block", HeatedBlock::new)
        .lang("Heated Block of Netherite")
        .initialProperties(() -> Blocks.NETHERITE_BLOCK)
        .properties(p -> p.mapColor(MapColor.TERRACOTTA_RED))
        .item(HeatableBlockItem::new)
        .properties(Item.Properties::fireResistant)
        .tag(ModItemTags.HEATABLE_BLOCKS)
        .build()
        .loot((tables, block) -> DataGenUtil.dropOtherAndSelfWhenSilkTouch(tables, block, Blocks.NETHERITE_BLOCK))
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.NEEDS_DIAMOND_TOOL, ModBlockTags.HEATABLE_BLOCKS, ModBlockTags.HEATED_BLOCKS)
        .register();

    public static final BlockEntry<HeatedBlock> HEATED_TUNGSTEN_BLOCK = REGISTRUM.block("heated_tungsten_block", HeatedBlock::new)
        .lang("Heated Block of Tungsten")
        .initialProperties(ModBlocks.TUNGSTEN_BLOCK)
        .properties(p -> p.mapColor(MapColor.TERRACOTTA_RED))
        .item(HeatableBlockItem::new)
        .properties(Item.Properties::fireResistant)
        .tag(ModItemTags.HEATABLE_BLOCKS)
        .build()
        .loot((tables, block) -> DataGenUtil.dropOtherAndSelfWhenSilkTouch(tables, block, ModBlocks.TUNGSTEN_BLOCK))
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, ModBlockTags.HEATABLE_BLOCKS, ModBlockTags.HEATED_BLOCKS)
        .register();

    public static final BlockEntry<RedhotBlock> REDHOT_NETHERITE_BLOCK = REGISTRUM.block("redhot_netherite_block", RedhotBlock::new)
        .lang("Redhot Block of Netherite")
        .initialProperties(() -> Blocks.NETHERITE_BLOCK)
        .properties(p -> p.mapColor(MapColor.FIRE))
        .properties(properties -> properties.lightLevel(it -> 3))
        .item(HeatableBlockItem::new)
        .properties(Item.Properties::fireResistant)
        .tag(ModItemTags.HEATABLE_BLOCKS)
        .build()
        .loot((tables, block) -> DataGenUtil.dropOtherAndSelfWhenSilkTouch(tables, block, ModBlocks.HEATED_NETHERITE_BLOCK))
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.NEEDS_DIAMOND_TOOL, ModBlockTags.HEATABLE_BLOCKS, ModBlockTags.REDHOT_BLOCKS)
        .register();

    public static final BlockEntry<RedhotBlock> REDHOT_TUNGSTEN_BLOCK = REGISTRUM.block("redhot_tungsten_block", RedhotBlock::new)
        .lang("Redhot Block of Tungsten")
        .initialProperties(ModBlocks.TUNGSTEN_BLOCK)
        .properties(p -> p.mapColor(MapColor.FIRE))
        .properties(properties -> properties.lightLevel(it -> 3))
        .item(HeatableBlockItem::new)
        .properties(Item.Properties::fireResistant)
        .tag(ModItemTags.HEATABLE_BLOCKS)
        .build()
        .loot((tables, block) -> DataGenUtil.dropOtherAndSelfWhenSilkTouch(tables, block, ModBlocks.HEATED_TUNGSTEN_BLOCK))
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, ModBlockTags.HEATABLE_BLOCKS, ModBlockTags.REDHOT_BLOCKS)
        .register();

    public static final BlockEntry<GlowingBlock> GLOWING_NETHERITE_BLOCK = REGISTRUM.block("glowing_netherite_block", GlowingBlock::new)
        .lang("Glowing Block of Netherite")
        .initialProperties(() -> Blocks.NETHERITE_BLOCK)
        .properties(p -> p.mapColor(MapColor.GOLD))
        .properties(properties -> properties.lightLevel(it -> 7))
        .item(HeatableBlockItem::new)
        .properties(Item.Properties::fireResistant)
        .tag(ModItemTags.HEATABLE_BLOCKS)
        .build()
        .loot((tables, block) -> DataGenUtil.dropOtherAndSelfWhenSilkTouch(tables, block, ModBlocks.REDHOT_NETHERITE_BLOCK))
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.NEEDS_DIAMOND_TOOL, ModBlockTags.HEATABLE_BLOCKS, ModBlockTags.GLOWING_BLOCKS)
        .register();

    public static final BlockEntry<GlowingBlock> GLOWING_TUNGSTEN_BLOCK = REGISTRUM.block("glowing_tungsten_block", GlowingBlock::new)
        .lang("Glowing Block of Tungsten")
        .initialProperties(ModBlocks.TUNGSTEN_BLOCK)
        .properties(p -> p.mapColor(MapColor.GOLD))
        .properties(properties -> properties.lightLevel(it -> 7))
        .item(HeatableBlockItem::new)
        .properties(Item.Properties::fireResistant)
        .tag(ModItemTags.HEATABLE_BLOCKS)
        .build()
        .loot((tables, block) -> DataGenUtil.dropOtherAndSelfWhenSilkTouch(tables, block, ModBlocks.REDHOT_TUNGSTEN_BLOCK))
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, ModBlockTags.HEATABLE_BLOCKS, ModBlockTags.GLOWING_BLOCKS)
        .register();

    public static final BlockEntry<IncandescentBlock> INCANDESCENT_NETHERITE_BLOCK = REGISTRUM.block(
            "incandescent_netherite_block",
            IncandescentBlock::new
        )
        .lang("Incandescent Block of Netherite")
        .initialProperties(() -> Blocks.NETHERITE_BLOCK)
        .properties(p -> p.mapColor(MapColor.QUARTZ))
        .properties(properties -> properties.lightLevel(it -> 15))
        .item(HeatableBlockItem::new)
        .properties(Item.Properties::fireResistant)
        .tag(ModItemTags.HEATABLE_BLOCKS)
        .build()
        .loot((tables, block) -> DataGenUtil.dropOtherAndSelfWhenSilkTouch(tables, block, ModBlocks.GLOWING_NETHERITE_BLOCK))
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.NEEDS_DIAMOND_TOOL, ModBlockTags.HEATABLE_BLOCKS, ModBlockTags.INCANDESCENT_BLOCKS)
        .register();

    public static final BlockEntry<IncandescentBlock> INCANDESCENT_TUNGSTEN_BLOCK = REGISTRUM.block(
            "incandescent_tungsten_block",
            IncandescentBlock::new
        )
        .lang("Incandescent Block of Tungsten")
        .initialProperties(ModBlocks.TUNGSTEN_BLOCK)
        .properties(p -> p.mapColor(MapColor.QUARTZ))
        .properties(properties -> properties.lightLevel(it -> 15))
        .item(HeatableBlockItem::new)
        .properties(Item.Properties::fireResistant)
        .tag(ModItemTags.HEATABLE_BLOCKS)
        .build()
        .loot((tables, block) -> DataGenUtil.dropOtherAndSelfWhenSilkTouch(tables, block, ModBlocks.GLOWING_TUNGSTEN_BLOCK))
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, ModBlockTags.HEATABLE_BLOCKS, ModBlockTags.INCANDESCENT_BLOCKS)
        .register();

    public static final BlockEntry<OverheatedEmberMetalBlock> OVERHEATED_EMBER_METAL_BLOCK = REGISTRUM.block(
            "overheated_ember_metal_block",
            OverheatedEmberMetalBlock::new
        )
        .lang("Overheated Block of Ember Metal")
        .initialProperties(ModBlocks.EMBER_METAL_BLOCK)
        .properties(p -> p.mapColor(MapColor.COLOR_LIGHT_BLUE))
        .blockstate((context, provider) -> provider.simpleBlock(
            context.get(),
            DangerUtil.genConfiguredModel("block/overheated_ember_metal_block").get()
        ))
        .item(HeatableBlockItem::new)
        .properties(Item.Properties::fireResistant)
        .tag(ModItemTags.HEATABLE_BLOCKS, ModItemTags.EXPLOSION_PROOF)
        .build()
        .loot((tables, block) -> DataGenUtil.dropOtherAndSelfWhenSilkTouch(tables, block, ModBlocks.EMBER_METAL_BLOCK))
        .tag(
            BlockTags.MINEABLE_WITH_PICKAXE,
            BlockTags.NEEDS_DIAMOND_TOOL,
            BlockTags.WITHER_IMMUNE,
            BlockTags.DRAGON_IMMUNE,
            ModBlockTags.HEATABLE_BLOCKS,
            ModBlockTags.OVERHEATED_BLOCKS
        )
        .register();

    public static final BlockEntry<Block> RAW_ZINC_BLOCK = REGISTRUM.block("raw_zinc_block", Block::new)
        .lang("Block of Raw Zinc")
        .initialProperties(() -> Blocks.RAW_IRON_BLOCK)
        .recipe(RegistrumBlockRecipeLoader::rawZincBlock)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, Tags.Blocks.STORAGE_BLOCKS, ModBlockTags.STORAGE_BLOCKS_RAW_ZINC)
        .item()
        .tag(ModItemTags.STORAGE_BLOCKS_RAW_ZINC, Tags.Items.STORAGE_BLOCKS)
        .build()
        .register();

    public static final BlockEntry<Block> RAW_TIN_BLOCK = REGISTRUM.block("raw_tin_block", Block::new)
        .lang("Block of Raw Tin")
        .initialProperties(() -> Blocks.RAW_IRON_BLOCK)
        .recipe(RegistrumBlockRecipeLoader::rawTinBlock)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, ModBlockTags.STORAGE_BLOCKS_RAW_TIN)
        .item()
        .tag(ModItemTags.STORAGE_BLOCKS_RAW_TIN, Tags.Items.STORAGE_BLOCKS)
        .build()
        .register();

    public static final BlockEntry<Block> RAW_TITANIUM_BLOCK = REGISTRUM.block("raw_titanium_block", Block::new)
        .lang("Block of Raw Titanium")
        .initialProperties(() -> Blocks.RAW_IRON_BLOCK)
        .properties(p -> p.mapColor(MapColor.COLOR_LIGHT_GRAY))
        .recipe(RegistrumBlockRecipeLoader::rawTitaniumBlock)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, ModBlockTags.STORAGE_BLOCKS_RAW_TITANIUM)
        .item()
        .tag(ModItemTags.STORAGE_BLOCKS_RAW_TITANIUM, Tags.Items.STORAGE_BLOCKS)
        .build()
        .register();

    public static final BlockEntry<Block> RAW_TUNGSTEN_BLOCK = REGISTRUM.block("raw_tungsten_block", Block::new)
        .lang("Block of Raw Tungsten")
        .initialProperties(() -> Blocks.RAW_IRON_BLOCK)
        .recipe(RegistrumBlockRecipeLoader::rawTungstenBlock)
        .item()
        .properties(Item.Properties::fireResistant)
        .tag(ModItemTags.STORAGE_BLOCKS_RAW_TUNGSTEN, Tags.Items.STORAGE_BLOCKS)
        .build()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, ModBlockTags.STORAGE_BLOCKS_RAW_TUNGSTEN)
        .register();

    public static final BlockEntry<Block> RAW_LEAD_BLOCK = REGISTRUM.block("raw_lead_block", Block::new)
        .lang("Block of Raw Lead")
        .initialProperties(() -> Blocks.RAW_IRON_BLOCK)
        .properties(p -> p.mapColor(MapColor.COLOR_LIGHT_GRAY))
        .recipe(RegistrumBlockRecipeLoader::rawLeadBlock)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, ModBlockTags.STORAGE_BLOCKS_RAW_LEAD)
        .item()
        .tag(ModItemTags.STORAGE_BLOCKS_RAW_LEAD, Tags.Items.STORAGE_BLOCKS)
        .build()
        .register();

    public static final BlockEntry<Block> RAW_SILVER_BLOCK = REGISTRUM.block("raw_silver_block", Block::new)
        .lang("Block of Raw Silver")
        .initialProperties(() -> Blocks.RAW_IRON_BLOCK)
        .properties(p -> p.mapColor(MapColor.COLOR_LIGHT_GRAY))
        .recipe(RegistrumBlockRecipeLoader::rawSilverBlock)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, ModBlockTags.STORAGE_BLOCKS_RAW_SILVER)
        .item()
        .tag(ModItemTags.STORAGE_BLOCKS_RAW_SILVER, Tags.Items.STORAGE_BLOCKS)
        .build()
        .register();

    public static final BlockEntry<Block> RAW_URANIUM_BLOCK = REGISTRUM.block("raw_uranium_block", Block::new)
        .lang("Block of Raw Uranium")
        .initialProperties(() -> Blocks.RAW_IRON_BLOCK)
        .properties(p -> p.mapColor(MapColor.COLOR_GREEN))
        .recipe(RegistrumBlockRecipeLoader::rawUraniumBlock)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, ModBlockTags.STORAGE_BLOCKS_RAW_URANIUM)
        .item(RadiationBlockItem::new)
        .tag(ModItemTags.STORAGE_BLOCKS_RAW_URANIUM, Tags.Items.STORAGE_BLOCKS, ModItemTags.RADIATIONS)
        .build()
        .register();

    public static final BlockEntry<Block> DEEPSLATE_ZINC_ORE = REGISTRUM.block("deepslate_zinc_ore", Block::new)
        .initialProperties(() -> Blocks.DEEPSLATE_IRON_ORE)
        .item()
        .tag(Tags.Items.ORES, ModItemTags.ZINC_ORES)
        .build()
        .loot((tables, block) -> tables.add(block, tables.createOreDrop(block, ModItems.RAW_ZINC.get())))
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, ModBlockTags.ORES_ZINC, Tags.Blocks.ORES, Tags.Blocks.ORES_IN_GROUND_DEEPSLATE)
        .register();

    public static final BlockEntry<Block> DEEPSLATE_TIN_ORE = REGISTRUM.block("deepslate_tin_ore", Block::new)
        .initialProperties(() -> Blocks.DEEPSLATE_IRON_ORE)
        .item()
        .tag(Tags.Items.ORES, ModItemTags.TIN_ORES)
        .build()
        .loot((tables, block) -> tables.add(block, tables.createOreDrop(block, ModItems.RAW_TIN.get())))
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, ModBlockTags.ORES_TIN, Tags.Blocks.ORES, Tags.Blocks.ORES_IN_GROUND_DEEPSLATE)
        .register();

    public static final BlockEntry<Block> DEEPSLATE_TITANIUM_ORE = REGISTRUM.block("deepslate_titanium_ore", Block::new)
        .initialProperties(() -> Blocks.DEEPSLATE_IRON_ORE)
        .item()
        .tag(Tags.Items.ORES, ModItemTags.TITANIUM_ORES)
        .build()
        .loot((tables, block) -> tables.add(block, tables.createOreDrop(block, ModItems.RAW_TITANIUM.get())))
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, ModBlockTags.ORES_TITANIUM, Tags.Blocks.ORES, Tags.Blocks.ORES_IN_GROUND_DEEPSLATE)
        .register();

    public static final BlockEntry<Block> DEEPSLATE_TUNGSTEN_ORE = REGISTRUM.block("deepslate_tungsten_ore", Block::new)
        .initialProperties(() -> Blocks.DEEPSLATE_IRON_ORE)
        .item()
        .tag(Tags.Items.ORES, ModItemTags.TUNGSTEN_ORES)
        .build()
        .loot((tables, block) -> tables.add(block, tables.createOreDrop(block, ModItems.RAW_TUNGSTEN.get())))
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, ModBlockTags.ORES_TUNGSTEN, Tags.Blocks.ORES, Tags.Blocks.ORES_IN_GROUND_DEEPSLATE)
        .register();

    public static final BlockEntry<Block> DEEPSLATE_LEAD_ORE = REGISTRUM.block("deepslate_lead_ore", Block::new)
        .initialProperties(() -> Blocks.DEEPSLATE_IRON_ORE)
        .item()
        .tag(Tags.Items.ORES, ModItemTags.LEAD_ORES)
        .build()
        .loot((tables, block) -> tables.add(block, tables.createOreDrop(block, ModItems.RAW_LEAD.get())))
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, ModBlockTags.ORES_LEAD, Tags.Blocks.ORES, Tags.Blocks.ORES_IN_GROUND_DEEPSLATE)
        .register();

    public static final BlockEntry<Block> DEEPSLATE_SILVER_ORE = REGISTRUM.block("deepslate_silver_ore", Block::new)
        .initialProperties(() -> Blocks.DEEPSLATE_IRON_ORE)
        .item()
        .tag(Tags.Items.ORES, ModItemTags.SILVER_ORES)
        .build()
        .loot((tables, block) -> tables.add(block, tables.createOreDrop(block, ModItems.RAW_SILVER.get())))
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, ModBlockTags.ORES_SILVER, Tags.Blocks.ORES, Tags.Blocks.ORES_IN_GROUND_DEEPSLATE)
        .register();

    public static final BlockEntry<Block> DEEPSLATE_URANIUM_ORE = REGISTRUM.block("deepslate_uranium_ore", Block::new)
        .initialProperties(() -> Blocks.DEEPSLATE_IRON_ORE)
        .item(RadiationBlockItem::new)
        .tag(Tags.Items.ORES, ModItemTags.URANIUM_ORES, ModItemTags.RADIATIONS)
        .build()
        .loot((tables, block) -> tables.add(block, tables.createOreDrop(block, ModItems.RAW_URANIUM.get())))
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, ModBlockTags.ORES_URANIUM, Tags.Blocks.ORES, Tags.Blocks.ORES_IN_GROUND_DEEPSLATE)
        .register();

    public static final BlockEntry<Block> VOID_STONE = REGISTRUM.block("void_stone", Block::new)
        .initialProperties(() -> Blocks.DIAMOND_BLOCK)
        .properties(p -> p.mapColor(MapColor.DEEPSLATE))
        .item()
        .tag(Tags.Items.ORES, ModItemTags.VOID_RESISTANT, ModItemTags.VOID_MATTER_ORES)
        .build()
        .loot((tables, block) -> tables.add(block, tables.createOreDrop(block, ModItems.VOID_MATTER.get())))
        .tag(
            BlockTags.MINEABLE_WITH_PICKAXE,
            BlockTags.NEEDS_DIAMOND_TOOL,
            ModBlockTags.ORES_VOID_MATTER,
            Tags.Blocks.ORES,
            Tags.Blocks.ORES_IN_GROUND_DEEPSLATE
        )
        .register();

    public static final BlockEntry<Block> EARTH_CORE_SHARD_ORE = REGISTRUM.block("earth_core_shard_ore", Block::new)
        .initialProperties(() -> Blocks.DIAMOND_BLOCK)
        .properties(p -> p.mapColor(MapColor.DEEPSLATE))
        .properties(properties -> properties.explosionResistance(1200))
        .item()
        .properties(Item.Properties::fireResistant)
        .tag(Tags.Items.ORES, ModItemTags.EARTH_CORE_SHARD_ORES)
        .build()
        .loot((tables, block) -> tables.add(block, tables.createOreDrop(block, ModItems.EARTH_CORE_SHARD.get())))
        .tag(
            BlockTags.MINEABLE_WITH_PICKAXE,
            BlockTags.NEEDS_DIAMOND_TOOL,
            ModBlockTags.ORES_EARTH_CORE_SHARD,
            Tags.Blocks.ORES,
            Tags.Blocks.ORES_IN_GROUND_DEEPSLATE
        )
        .register();

    public static final BlockEntry<Block> STURDY_DEEPSLATE = REGISTRUM.block("sturdy_deepslate", Block::new)
        .initialProperties(() -> Blocks.REINFORCED_DEEPSLATE)
        .properties(properties -> properties.noLootTable().pushReaction(PushReaction.BLOCK))
        .simpleItem()
        .loot((tables, block) -> {
        })
        .tag(BlockTags.WITHER_IMMUNE, BlockTags.DRAGON_IMMUNE)
        .register();

    public static final BlockEntry<VoidMatterBlock> VOID_MATTER_BLOCK = REGISTRUM.block("void_matter_block", VoidMatterBlock::new)
        .lang("Block of Void Matter")
        .initialProperties(() -> Blocks.DIAMOND_BLOCK)
        .properties(p -> p.mapColor(MapColor.COLOR_BLACK))
        .properties(BlockBehaviour.Properties::noOcclusion)
        .blockstate((context, provider) -> provider.simpleBlock(
            context.get(),
            DangerUtil.genConfiguredModel("block/void_matter_block").get()
        ))
        .recipe(RegistrumBlockRecipeLoader::voidMatterBlock)
        .item()
        .tag(ModItemTags.VOID_RESISTANT, ModItemTags.STORAGE_BLOCKS_VOID_MATTER, Tags.Items.STORAGE_BLOCKS)
        .build()
        .tag(
            BlockTags.MINEABLE_WITH_PICKAXE,
            BlockTags.NEEDS_DIAMOND_TOOL,
            ModBlockTags.STORAGE_BLOCKS_VOID_MATTER,
            Tags.Blocks.STORAGE_BLOCKS
        )
        .register();

    public static final BlockEntry<ExcitedStateVoidMatterBlock> EXCITED_STATE_VOID_MATTER_BLOCK = REGISTRUM
        .block("excited_state_void_matter_block", ExcitedStateVoidMatterBlock::new)
        .lang("Excited State Void Matter Block")
        .initialProperties(() -> Blocks.DIAMOND_BLOCK)
        .properties(p -> p.mapColor(MapColor.COLOR_BLACK))
        .properties(BlockBehaviour.Properties::noOcclusion)
        .blockstate((context, provider) -> provider.simpleBlock(
            context.get(),
            DangerUtil.genConfiguredModel("block/excited_state_void_matter_block").get()
        ))
        .recipe(RegistrumBlockRecipeLoader::excitedStateVoidMatterBlock)
        .item()
        .properties(properties -> properties.stacksTo(16)
            .component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true))
        .tag(ModItemTags.VOID_RESISTANT, Tags.Items.STORAGE_BLOCKS)
        .build()
        .tag(
            BlockTags.MINEABLE_WITH_PICKAXE,
            BlockTags.NEEDS_DIAMOND_TOOL,
            Tags.Blocks.STORAGE_BLOCKS
        )
        .register();

    public static final BlockEntry<Block> EARTH_CORE_SHARD_BLOCK = REGISTRUM.block("earth_core_shard_block", Block::new)
        .lang("Block of Earth Core Shard")
        .initialProperties(() -> Blocks.DIAMOND_BLOCK)
        .properties(p -> p.mapColor(MapColor.TERRACOTTA_RED))
        .properties(properties -> properties.explosionResistance(1200))
        .recipe(RegistrumBlockRecipeLoader::earthCoreShardBlock)
        .item()
        .properties(Item.Properties::fireResistant)
        .tag(ModItemTags.STORAGE_BLOCKS_EARTH_CORE_SHARD, Tags.Items.STORAGE_BLOCKS)
        .build()
        .tag(
            BlockTags.MINEABLE_WITH_PICKAXE,
            BlockTags.NEEDS_DIAMOND_TOOL,
            ModBlockTags.STORAGE_BLOCKS_EARTH_CORE_SHARD,
            Tags.Blocks.STORAGE_BLOCKS
        )
        .register();

    public static final BlockEntry<? extends Block> MULTIPHASE_MATTER_BLOCK = REGISTRUM
        .block("multiphase_matter_block", Block::new)
        .lang("Block of Multiphase Matter")
        .initialProperties(() -> Blocks.DIAMOND_BLOCK)
        .properties(p -> p.mapColor(MapColor.TERRACOTTA_LIGHT_GRAY))
        .blockstate((ctx, provider) -> provider.simpleBlock(
            ctx.get(),
            DangerUtil.genConfiguredModel("block/multiphase_matter_block").get()
        ))
        .item(MultiphaseMatterBlockItem::new)
        .properties(Item.Properties::fireResistant)
        .tag(Tags.Items.STORAGE_BLOCKS, ModItemTags.STORAGE_BLOCKS_MULTIPHASE_MATTER)
        .build()
        .tag(
            Tags.Blocks.STORAGE_BLOCKS,
            ModBlockTags.STORAGE_BLOCKS_MULTIPHASE_MATTER,
            BlockTags.NEEDS_DIAMOND_TOOL,
            BlockTags.MINEABLE_WITH_PICKAXE
        )
        .recipe(RegistrumBlockRecipeLoader::multiphaseMatterBlock)
        .register();

    public static final BlockEntry<NegativeMatterBlock> NEGATIVE_MATTER_BLOCK = REGISTRUM.block(
            "negative_matter_block",
            NegativeMatterBlock::new
        )
        .lang("Block of Negative Matter")
        .initialProperties(() -> Blocks.NETHERITE_BLOCK)
        .properties(p -> p.mapColor(MapColor.QUARTZ))
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.NEEDS_DIAMOND_TOOL, Tags.Blocks.STORAGE_BLOCKS)
        .properties(properties -> properties.lightLevel(state -> 7).noOcclusion().emissiveRendering(ModBlocks::always))
        .blockstate((context, provider) -> provider.simpleBlock(
            context.get(),
            DangerUtil.genConfiguredModel("block/negative_matter_block").get()
        ))
        .item()
        .initialProperties(Item.Properties::new)
        .tag(Tags.Items.STORAGE_BLOCKS)
        .build()
        .recipe(RegistrumBlockRecipeLoader::negativeMatterBlock)
        .defaultLoot()
        .register();

    public static final BlockEntry<LavaCauldronBlock> LAVA_CAULDRON = REGISTRUM.block("lava_cauldron", LavaCauldronBlock::new)
        .initialProperties(() -> Blocks.LAVA_CAULDRON)
        .properties(p -> p.mapColor(MapColor.COLOR_ORANGE))
        .properties(properties -> properties.lightLevel(blockState -> blockState.getValue(LavaCauldronBlock.LEVEL) * 4))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .loot((tables, block) -> tables.dropOther(block, Items.CAULDRON))
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.CAULDRONS)
        .onRegister(block -> Item.BY_BLOCK.put(block, Items.CAULDRON))
        .register();

    public static final BlockEntry<MeltGemCauldron> MELT_GEM_CAULDRON = REGISTRUM.block("melt_gem_cauldron", MeltGemCauldron::new)
        .initialProperties(() -> Blocks.CAULDRON)
        .properties(properties -> properties.lightLevel(s -> 15))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .loot((tables, block) -> tables.dropOther(block, Items.CAULDRON))
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.CAULDRONS)
        .onRegister(block -> Item.BY_BLOCK.put(block, Items.CAULDRON))
        .register();

    public static final BlockEntry<HoneyCauldronBlock> HONEY_CAULDRON = REGISTRUM.block("honey_cauldron", HoneyCauldronBlock::new)
        .initialProperties(() -> Blocks.CAULDRON)
        .properties(p -> p.mapColor(MapColor.PODZOL))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .loot((tables, block) -> tables.dropOther(block, Items.CAULDRON))
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.CAULDRONS)
        .onRegister(block -> Item.BY_BLOCK.put(block, Items.CAULDRON))
        .register();

    public static final BlockEntry<MilkCauldronBlock> MILK_CAULDRON = REGISTRUM.block("milk_cauldron", MilkCauldronBlock::new)
        .initialProperties(() -> Blocks.CAULDRON)
        .properties(p -> p.mapColor(MapColor.QUARTZ))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .loot((tables, block) -> tables.dropOther(block, Items.CAULDRON))
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.CAULDRONS)
        .onRegister(block -> Item.BY_BLOCK.put(block, Items.CAULDRON))
        .register();

    public static final BlockEntry<ObsidianCauldron> OBSIDIAN_CAULDRON = REGISTRUM.block("obsidian_cauldron", ObsidianCauldron::new)
        .initialProperties(() -> Blocks.OBSIDIAN)
        .properties(it -> it.pushReaction(PushReaction.BLOCK))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .loot((tables, block) -> tables.dropOther(block, Items.CAULDRON))
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.CAULDRONS)
        .onRegister(block -> Item.BY_BLOCK.put(block, Items.CAULDRON))
        .register();

    public static final BlockEntry<ExpFluidCauldronBlock> EXP_FLUID_CAULDRON = REGISTRUM
        .block("exp_fluid_cauldron", ExpFluidCauldronBlock::new)
        .initialProperties(() -> Blocks.CAULDRON)
        .properties(p -> p.mapColor(MapColor.COLOR_LIGHT_GREEN))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .lang("EXP Fluid Cauldron")
        .loot((tables, block) -> tables.dropOther(block, Items.CAULDRON))
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.CAULDRONS)
        .onRegister(block -> Item.BY_BLOCK.put(block, Items.CAULDRON))
        .register();

    public static final BlockEntry<OilCauldronBlock> OIL_CAULDRON = REGISTRUM.block("oil_cauldron", OilCauldronBlock::new)
        .initialProperties(() -> Blocks.CAULDRON)
        .properties(p -> p.mapColor(MapColor.COLOR_BLACK))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .loot((tables, block) -> tables.dropOther(block, Items.CAULDRON))
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.CAULDRONS)
        .onRegister(block -> Item.BY_BLOCK.put(block, Items.CAULDRON))
        .register();

    public static final BlockEntry<FireCauldronBlock> FIRE_CAULDRON = REGISTRUM.block("fire_cauldron", FireCauldronBlock::new)
        .initialProperties(() -> Blocks.CAULDRON)
        .properties(p -> p.mapColor(MapColor.COLOR_ORANGE))
        .properties(properties -> properties.lightLevel(state -> 15))
        .blockstate(DataGenUtil::noExtraModelOrState)
        .loot((tables, block) -> tables.dropOther(block, Items.CAULDRON))
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.CAULDRONS)
        .onRegister(block -> Item.BY_BLOCK.put(block, Items.CAULDRON))
        .register();

    public static final Map<Color, BlockEntry<CementCauldronBlock>> CEMENT_CAULDRONS;

    static {
        EnumMap<Color, BlockEntry<CementCauldronBlock>> map = new EnumMap<>(Color.class);
        for (Color color : Color.values()) {
            var entry = ModBlocks.registerCementCauldron(color);
            map.put(color, entry);
        }
        CEMENT_CAULDRONS = Collections.unmodifiableMap(map);
    }

    private static BlockEntry<CementCauldronBlock> registerCementCauldron(Color color) {
        return REGISTRUM.block("%s_cement_cauldron".formatted(color), properties -> new CementCauldronBlock(properties, color))
            .initialProperties(() -> Blocks.CAULDRON)
            .properties(p -> p.mapColor(DyeColor.byName(color.getSerializedName(), DyeColor.GRAY)))
            .blockstate((ctx, provider) -> {
                provider.simpleBlock(
                    ctx.get(),
                    provider.models()
                        .withExistingParent(ctx.getName(), provider.mcLoc("block/template_cauldron_full"))
                        .texture("bottom", provider.mcLoc("block/cauldron_bottom"))
                        .texture("inside", provider.mcLoc("block/cauldron_inner"))
                        .texture("side", provider.mcLoc("block/cauldron_side"))
                        .texture("top", provider.mcLoc("block/cauldron_top"))
                        .texture("particle", provider.mcLoc("block/cauldron_side"))
                        .texture("content", provider.modLoc("block/%s_cement".formatted(color)))
                );
            })
            .loot((tables, block) -> tables.dropOther(block, Items.CAULDRON))
            .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.CAULDRONS)
            .onRegister(block -> Item.BY_BLOCK.put(block, Items.CAULDRON))
            .register();
    }

    private static BlockEntry<? extends TimeCountedPressurePlateBlock> registerOtherCopperPressurePlate(
        String prefix,
        Block block,
        int tickCount
    ) {
        ResourceLocation location = BuiltInRegistries.BLOCK.getKey(block);
        String id = prefix + "copper" + "_pressure_plate";
        return REGISTRUM.block(id, properties -> new TimeCountedPressurePlateBlock(BlockSetType.IRON, properties, tickCount))
            .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.PRESSURE_PLATES)
            .initialProperties(() -> block)
            .properties(properties -> properties.forceSolidOn()
                .instrument(NoteBlockInstrument.BASS)
                .noCollission()
                .strength(0.5f)
                .pushReaction(PushReaction.DESTROY))
            .blockstate((ctx, provider) -> provider.pressurePlateBlock(
                ctx.get(),
                ResourceLocation.fromNamespaceAndPath(location.getNamespace(), "block/" + location.getPath())
            ))
            .item()
            .tag(ModItemTags.PLATES, ModItemTags.COPPER_PLATES)
            .build()
            .register();
    }

    @SuppressWarnings("SameParameterValue")
    private static BlockEntry<? extends PowerLevelPressurePlateBlock> registerPressurePlate(
        String type,
        Supplier<? extends Block> block,
        NonNullFunction<BlockBehaviour.Properties, ? extends PowerLevelPressurePlateBlock> plateBlockFactory,
        Item... ingredients
    ) {
        ResourceLocation location;
        if (block instanceof BlockEntry<? extends Block> entry) {
            location = entry.getId();
        } else {
            location = BuiltInRegistries.BLOCK.getKey(block.get());
        }
        String id = type + "_pressure_plate";
        return REGISTRUM.block(id, plateBlockFactory)
            .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.PRESSURE_PLATES)
            .initialProperties(block::get)
            .properties(properties -> properties.forceSolidOn()
                .instrument(NoteBlockInstrument.BASS)
                .noCollission()
                .strength(0.5f)
                .pushReaction(PushReaction.DESTROY))
            .blockstate((ctx, provider) -> DataGenUtil.powerLevelPressurePlate(
                provider,
                ctx.getId(),
                ctx.get(),
                ResourceLocation.fromNamespaceAndPath(location.getNamespace(), "block/" + location.getPath())
            ))
            .item()
            .tag(ModItemTags.PLATES, ModItemTags.bindC("plates/" + type))
            .build()
            .recipe(RegistrumBlockRecipeLoader.pressurePlateItems(id, ingredients))
            .register();
    }

    @SafeVarargs
    private static BlockEntry<? extends PowerLevelPressurePlateBlock> registerPressurePlate(
        String type,
        Supplier<? extends Block> block,
        NonNullFunction<BlockBehaviour.Properties, ? extends PowerLevelPressurePlateBlock> plateBlockFactory,
        TagKey<Item>... ingredients
    ) {
        ResourceLocation location;
        if (block instanceof BlockEntry<? extends Block> entry) {
            location = entry.getId();
        } else {
            location = BuiltInRegistries.BLOCK.getKey(block.get());
        }
        String id = type + "_pressure_plate";
        return REGISTRUM.block(id, plateBlockFactory)
            .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.PRESSURE_PLATES)
            .initialProperties(block::get)
            .properties(properties -> properties.forceSolidOn()
                .instrument(NoteBlockInstrument.BASS)
                .noCollission()
                .strength(0.5f)
                .pushReaction(PushReaction.DESTROY))
            .blockstate((ctx, provider) -> DataGenUtil.powerLevelPressurePlate(
                provider,
                ctx.getId(),
                ctx.get(),
                ResourceLocation.fromNamespaceAndPath(location.getNamespace(), "block/" + location.getPath())
            ))
            .item()
            .tag(ModItemTags.PLATES, ModItemTags.bindC("plates/" + type), ModItemTags.PLATES)
            .initialProperties(() -> type.equals("tungsten") ? new Item.Properties().fireResistant() : new Item.Properties())
            .build()
            .recipe(RegistrumBlockRecipeLoader.pressurePlateTags(id, ingredients))
            .register();
    }

    public static final BlockEntry<ExpFluidBlock> EXP_FLUID = REGISTRUM.block(
            "exp_fluid",
            properties -> new ExpFluidBlock(ModFluids.EXP_FLUID.get(), properties)
        )
        .properties(it -> it.mapColor(MapColor.COLOR_GREEN)
            .replaceable()
            .noCollission()
            .pushReaction(PushReaction.DESTROY)
            .noLootTable()
            .liquid()
            .sound(SoundType.EMPTY)
            .strength(100.0F))
        .lang("EXP Fluid")
        .blockstate(ModelProviderUtil::liquid)
        .register();

    public static final BlockEntry<LiquidBlock> OIL = REGISTRUM.block(
            "oil", properties -> new LiquidBlock(ModFluids.OIL.get(), properties))
        .properties(it -> it.mapColor(MapColor.TERRACOTTA_BLACK)
            .replaceable()
            .noCollission()
            .pushReaction(PushReaction.DESTROY)
            .noLootTable()
            .liquid()
            .sound(SoundType.EMPTY)
            .strength(100.0F))
        .blockstate(ModelProviderUtil::liquid)
        .register();

    public static final Map<Color, BlockEntry<LiquidBlock>> CEMENTS;

    static {
        EnumMap<Color, BlockEntry<LiquidBlock>> map = new EnumMap<>(Color.class);
        for (Color color : Color.values()) {
            var entry = ModBlocks.registerCementLiquidBlock(color);
            map.put(color, entry);
        }
        CEMENTS = Collections.unmodifiableMap(map);
    }

    private static BlockEntry<LiquidBlock> registerCementLiquidBlock(Color color) {
        return REGISTRUM.block("%s_cement".formatted(color), p -> new LiquidBlock(ModFluids.SOURCE_CEMENTS.get(color).get(), p))
            .properties(it -> it.mapColor(DyeColor.byName(color.getSerializedName(), DyeColor.GRAY))
                .replaceable()
                .noCollission()
                .pushReaction(PushReaction.DESTROY)
                .noLootTable()
                .liquid()
                .sound(SoundType.EMPTY)
                .strength(100.0F))
            .blockstate(ModelProviderUtil::liquid)
            .register();
    }

    public static BlockEntry<LiquidBlock> MELT_GEM = REGISTRUM
        .block("melt_gem", properties -> new LiquidBlock(ModFluids.MELT_GEM.get(), properties))
        .properties(it -> it.mapColor(MapColor.EMERALD)
            .lightLevel(s -> 15)
            .replaceable()
            .noCollission()
            .pushReaction(PushReaction.DESTROY)
            .noLootTable()
            .liquid()
            .sound(SoundType.EMPTY)
            .strength(100.0F))
        .blockstate(ModelProviderUtil::liquid)
        .register();

    public static BlockEntry<SimpleConfinementAnvilonBlock> CONFINED_TIME_ANVILON = REGISTRUM.block(
            "confined_time_anvilon",
            SimpleConfinementAnvilonBlock::new
        )
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.DRAGON_IMMUNE, BlockTags.WITHER_IMMUNE, ModBlockTags.COLLISION_IMMUNE)
        .properties(PropertiesProviderUtil::confinedAnvilon)
        .blockstate(DataGenUtil::simple)
        .item()
        .properties(properties -> properties.fireResistant().rarity(Rarity.EPIC))
        .tag(ModItemTags.EXPLOSION_PROOF)
        .build()
        .register();

    public static BlockEntry<SimpleConfinementAnvilonBlock> CONFINED_SPACE_ANVILON = REGISTRUM.block(
            "confined_space_anvilon",
            SimpleConfinementAnvilonBlock::new
        )
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.DRAGON_IMMUNE, BlockTags.WITHER_IMMUNE, ModBlockTags.COLLISION_IMMUNE)
        .properties(PropertiesProviderUtil::confinedAnvilon)
        .blockstate(DataGenUtil::simple)
        .item()
        .properties(properties -> properties.fireResistant().rarity(Rarity.EPIC))
        .tag(ModItemTags.EXPLOSION_PROOF)
        .build()
        .register();

    public static BlockEntry<SimpleConfinementAnvilonBlock> CONFINED_MASS_ANVILON = REGISTRUM.block(
            "confined_mass_anvilon",
            SimpleConfinementAnvilonBlock::new
        )
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.DRAGON_IMMUNE, BlockTags.WITHER_IMMUNE, ModBlockTags.COLLISION_IMMUNE)
        .properties(PropertiesProviderUtil::confinedAnvilon)
        .blockstate(DataGenUtil::simple)
        .item()
        .properties(properties -> properties.fireResistant().rarity(Rarity.EPIC))
        .tag(ModItemTags.EXPLOSION_PROOF)
        .build()
        .register();

    public static BlockEntry<SimpleConfinementAnvilonBlock> CONFINED_ENERGY_ANVILON = REGISTRUM.block(
            "confined_energy_anvilon",
            SimpleConfinementAnvilonBlock::new
        )
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.DRAGON_IMMUNE, BlockTags.WITHER_IMMUNE, ModBlockTags.COLLISION_IMMUNE)
        .properties(PropertiesProviderUtil::confinedAnvilon)
        .blockstate(DataGenUtil::simple)
        .item()
        .properties(properties -> properties.fireResistant().rarity(Rarity.EPIC))
        .tag(ModItemTags.EXPLOSION_PROOF)
        .build()
        .register();

    public static final BlockEntry<SimpleConfinementAnvilonBlock> CONFINED_NEUTRONIUM_INGOT_BLOCK = REGISTRUM.block(
            "confined_neutronium_ingot",
            SimpleConfinementAnvilonBlock::new
        )
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.DRAGON_IMMUNE, BlockTags.WITHER_IMMUNE, ModBlockTags.COLLISION_IMMUNE)
        .properties(PropertiesProviderUtil::confinedAnvilon)
        .blockstate(DataGenUtil::simple)
        .item(SuperHeavyBlockItem::new)
        .properties(properties -> properties.fireResistant().rarity(Rarity.EPIC).stacksTo(16))
        .tag(ModItemTags.EXPLOSION_PROOF)
        .build()
        .recipe(RegistrumBlockRecipeLoader::confinedNeutroniumIngotBlock)
        .register();

    public static BlockEntry<ConfinementChamberBlock> CONFINEMENT_CHAMBER = REGISTRUM.block(
            "confinement_chamber",
            ConfinementChamberBlock::new
        )
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.DRAGON_IMMUNE, BlockTags.WITHER_IMMUNE, ModBlockTags.COLLISION_IMMUNE)
        .loot(ModBlocks::confinementChamberLoot)
        .properties(PropertiesProviderUtil::confinedAnvilon)
        .blockstate(DataGenUtil::simple)
        .item(ConfinementChamberItem::new)
        .properties(properties -> properties.fireResistant().rarity(Rarity.EPIC))
        .tag(ModItemTags.EXPLOSION_PROOF)
        .build()
        .recipe(RegistrumBlockRecipeLoader::confinementChamber)
        .register();

    private static void confinementChamberLoot(RegistrumBlockLootTables tables, ConfinementChamberBlock block) {
        tables.add(block, LootTable.lootTable()
            .withPool(tables.applyExplosionCondition(block, LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1.0f))
                .add(LootItem.lootTableItem(block)
                         .apply(CopyComponentsFunction.copyComponents(CopyComponentsFunction.Source.BLOCK_ENTITY)
                                    .include(DataComponents.CONTAINER)))))
        );
    }

    public static final BlockEntry<SingularityCrystalBlock> SINGULARITY_CRYSTAL = REGISTRUM
        .block("singularity_crystal", SingularityCrystalBlock::new)
        .initialProperties(() -> ModBlocks.CONFINEMENT_CHAMBER.get())
        .blockstate(DataGenUtil::simple)
        .properties(properties -> properties.pushReaction(PushReaction.BLOCK)
            .lightLevel((state) -> 15)
            .noOcclusion()
            .strength(50F, 1200.0F)
            .requiresCorrectToolForDrops())
        .tag(
            BlockTags.MINEABLE_WITH_PICKAXE,
            BlockTags.WITHER_IMMUNE,
            ModBlockTags.NEEDS_TRANSCENDIUM_TOOL,
            ModBlockTags.COLLISION_IMMUNE
        )
        .item(SingularityCrystalItem::new)
        .properties(properties -> properties.fireResistant().stacksTo(1).rarity(Rarity.EPIC))
        .tag(ModItemTags.EXPLOSION_PROOF)
        .build()
        .recipe(RegistrumBlockRecipeLoader::singularityCrystal)
        .register();

    public static final BlockEntry<SugarBlock> SUGAR_BLOCK = REGISTRUM.block("sugar_block", SugarBlock::new)
        .initialProperties(() -> Blocks.LAPIS_BLOCK)
        .properties(p -> p.mapColor(MapColor.QUARTZ))
        .loot(SugarBlock::loot)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, ModBlockTags.STORAGE_BLOCKS_SUGAR, Tags.Blocks.STORAGE_BLOCKS)
        .blockstate((ctx, provider) -> {
            BlockModelBuilder sugarBlock = provider.models().cubeAll("sugar_block", AnvilCraft.of("block/sugar_block"));
            BlockModelBuilder sugarBlock1 = provider.models().cubeAll("sugar_block1", AnvilCraft.of("block/sugar_block_1"));
            BlockModelBuilder sugarBlock2 = provider.models().cubeAll("sugar_block2", AnvilCraft.of("block/sugar_block_2"));
            BlockModelBuilder sugarBlock3 = provider.models().cubeAll("sugar_block3", AnvilCraft.of("block/sugar_block_3"));
            provider.getVariantBuilder(ctx.get())
                .partialState()
                .with(SugarBlock.FRAGMENTATION_DEGREE, FragmentationDegree.ZERO)
                .modelForState()
                .modelFile(sugarBlock)
                .addModel()
                .partialState()
                .with(SugarBlock.FRAGMENTATION_DEGREE, FragmentationDegree.ONE)
                .modelForState()
                .modelFile(sugarBlock1)
                .addModel()
                .partialState()
                .with(SugarBlock.FRAGMENTATION_DEGREE, FragmentationDegree.TWO)
                .modelForState()
                .modelFile(sugarBlock2)
                .addModel()
                .partialState()
                .with(SugarBlock.FRAGMENTATION_DEGREE, FragmentationDegree.THREE)
                .modelForState()
                .modelFile(sugarBlock3)
                .addModel();
        })
        .item()
        .tag(ModItemTags.STORAGE_BLOCKS_SUGAR, Tags.Items.STORAGE_BLOCKS)
        .build()
        .recipe(RegistrumBlockRecipeLoader::sugarBlock)
        .register();

    public static final BlockEntry<GunpowderBlock> GUNPOWDER_BLOCK = REGISTRUM.block("gunpowder_block", GunpowderBlock::new)
        .initialProperties(() -> Blocks.LAPIS_BLOCK)
        .properties(p -> p.mapColor(MapColor.COLOR_LIGHT_GRAY))
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, ModBlockTags.STORAGE_BLOCKS_GUNPOWDER, Tags.Blocks.STORAGE_BLOCKS)
        .item()
        .tag(ModItemTags.STORAGE_BLOCKS_GUNPOWDER, Tags.Items.STORAGE_BLOCKS)
        .build()
        .recipe(RegistrumBlockRecipeLoader::gunpowderBlock)
        .register();

    public static final BlockEntry<RottenFleshBlock> ROTTEN_FLESH_BLOCK = REGISTRUM.block("rotten_flesh_block", RottenFleshBlock::new)
        .initialProperties(() -> Blocks.NETHER_WART_BLOCK)
        .tag(BlockTags.MINEABLE_WITH_HOE, ModBlockTags.STORAGE_BLOCKS_ROTTEN_FLESH, Tags.Blocks.STORAGE_BLOCKS)
        .item()
        .tag(ModItemTags.STORAGE_BLOCKS_ROTTEN_FLESH, Tags.Items.STORAGE_BLOCKS)
        .build()
        .recipe(RegistrumBlockRecipeLoader::rottenFleshBlock)
        .register();

    public static final BlockEntry<FlintBlock> FLINT_BLOCK = REGISTRUM.block("flint_block", FlintBlock::new)
        .initialProperties(() -> Blocks.QUARTZ_BLOCK)
        .properties(p -> p.mapColor(MapColor.DEEPSLATE))
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, ModBlockTags.STORAGE_BLOCKS_FLINT, Tags.Blocks.STORAGE_BLOCKS)
        .item()
        .tag(ModItemTags.STORAGE_BLOCKS_FLINT, Tags.Items.STORAGE_BLOCKS)
        .build()
        .recipe(RegistrumBlockRecipeLoader::flintBlock)
        .register();

    public static final BlockEntry<Block> POLISHED_FLINT_BLOCK = REGISTRUM.block("polished_flint_block", Block::new)
        .initialProperties(ModBlocks.FLINT_BLOCK::get)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .simpleItem()
        .recipe(RegistrumBlockRecipeLoader::polishedFlintBlock)
        .register();

    public static final BlockEntry<Block> CUT_FLINT_BLOCK = REGISTRUM.block("cut_flint_block", Block::new)
        .initialProperties(ModBlocks.FLINT_BLOCK::get)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .simpleItem()
        .recipe(RegistrumBlockRecipeLoader::cutFlintBlock)
        .register();

    public static final BlockEntry<SlabBlock> CUT_FLINT_SLAB_BLOCK = REGISTRUM.block("cut_flint_slab", SlabBlock::new)
        .initialProperties(ModBlocks.FLINT_BLOCK::get)
        .blockstate((ctx, provider) -> {
            provider.slabBlock(ctx.get(), AnvilCraft.of("block/cut_flint_block"), AnvilCraft.of("block/cut_flint_block"));
        })
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.SLABS)
        .item()
        .tag(ItemTags.SLABS)
        .build()
        .loot((tables, block) -> tables.add(block, tables.createSlabItemTable(block)))
        .recipe(RegistrumBlockRecipeLoader::cutFlintSlabBlock)
        .register();

    public static final BlockEntry<StairBlock> CUT_FLINT_STAIRS_BLOCK = REGISTRUM.block(
            "cut_flint_stairs",
            properties -> new StairBlock(ModBlocks.FLINT_BLOCK.getDefaultState(), properties)
        )
        .initialProperties(ModBlocks.FLINT_BLOCK::get)
        .blockstate((ctx, provider) -> {
            provider.stairsBlock(ctx.get(), AnvilCraft.of("block/cut_flint_block"));
        })
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.STAIRS)
        .item()
        .tag(ItemTags.STAIRS)
        .build()
        .recipe(RegistrumBlockRecipeLoader::cutFlintStairsBlock)
        .register();

    public static final BlockEntry<RotatedPillarBlock> CUT_FLINT_PILLAR_BLOCK = REGISTRUM.block(
            "cut_flint_pillar",
            RotatedPillarBlock::new
        )
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .simpleItem()
        .initialProperties(ModBlocks.FLINT_BLOCK::get)
        .blockstate((ctx, provider) -> {
            provider.axisBlock(ctx.get(), AnvilCraft.of("block/cut_flint_pillar"), AnvilCraft.of("block/cut_flint_pillar_top"));
        })
        .recipe(RegistrumBlockRecipeLoader::cutFlintPillarBlock)
        .register();

    public static final BlockEntry<RotatedPillarBlock> PLYWOOD_BLOCK = REGISTRUM
        .block("plywood", RotatedPillarBlock::new)
        .onRegister(block -> ((FireBlock) Blocks.FIRE).setFlammable(block, 5, 20))
        .initialProperties(() -> Blocks.OAK_PLANKS)
        .tag(BlockTags.MINEABLE_WITH_AXE, BlockTags.PLANKS)
        .blockstate((ctx, provider) -> {
            provider.axisBlock(ctx.get(), AnvilCraft.of("block/plywood_side"), AnvilCraft.of("block/plywood"));
        })
        .item()
        .tag(ItemTags.PLANKS)
        .build()
        .recipe(RegistrumBlockRecipeLoader::plywood)
        .register();

    public static final BlockEntry<? extends StairBlock> PLYWOOD_STAIRS = REGISTRUM
        .block("plywood_stairs", properties -> new StairBlock(ModBlocks.PLYWOOD_BLOCK.getDefaultState(), properties))
        .onRegister(block -> ((FireBlock) Blocks.FIRE).setFlammable(block, 5, 20))
        .initialProperties(ModBlocks.PLYWOOD_BLOCK::get)
        .tag(BlockTags.MINEABLE_WITH_AXE, BlockTags.STAIRS, BlockTags.WOODEN_STAIRS)
        .blockstate((ctx, provider) -> {
            provider.stairsBlock(
                ctx.get(),
                AnvilCraft.of("block/plywood_side"),
                AnvilCraft.of("block/plywood"),
                AnvilCraft.of("block/plywood")
            );
        })
        .item()
        .tag(ItemTags.STAIRS, ItemTags.WOODEN_STAIRS)
        .build()
        .register();

    public static final BlockEntry<? extends SlabBlock> PLYWOOD_SLAB = REGISTRUM
        .block("plywood_slab", SlabBlock::new)
        .onRegister(block -> ((FireBlock) Blocks.FIRE).setFlammable(block, 5, 20))
        .initialProperties(ModBlocks.PLYWOOD_BLOCK::get)
        .tag(BlockTags.MINEABLE_WITH_AXE, BlockTags.SLABS, BlockTags.WOODEN_SLABS)
        .blockstate((ctx, provider) -> {
            provider.slabBlock(
                ctx.get(),
                AnvilCraft.of("block/plywood"),
                AnvilCraft.of("block/plywood_side"),
                AnvilCraft.of("block/plywood"),
                AnvilCraft.of("block/plywood")
            );
        })
        .item()
        .tag(ItemTags.SLABS, ItemTags.WOODEN_SLABS)
        .build()
        .loot((tables, block) -> tables.add(block, tables.createSlabItemTable(block)))
        .register();

    public static final BlockEntry<AncientSeaReefBlock> ANCIENT_SEA_REEF = REGISTRUM
        .block("ancient_sea_reef", AncientSeaReefBlock::new)
        .initialProperties(() -> Blocks.STONE)
        .properties(properties -> properties
            .noOcclusion()
            .requiresCorrectToolForDrops()
            .isValidSpawn(ModBlocks::never)
            .isRedstoneConductor(ModBlocks::never)
            .isSuffocating(ModBlocks::never)
            .isViewBlocking(ModBlocks::never))
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .blockstate(DataGenUtil::simple)
        .simpleItem()
        .loot((tables, block) -> {
            var silkTouch = DataGenUtil.hasSilkTouch(tables.getRegistries());
            tables.add(
                block, LootTable.lootTable()
                    .withPool(LootPool.lootPool()
                        .setRolls(ConstantValue.exactly(1.0f))
                        .add(LootItem.lootTableItem(block))
                        .when(silkTouch))
                    .withPool(LootPool.lootPool()
                        .setRolls(ConstantValue.exactly(1.0f))
                        .add(LootItem.lootTableItem(Items.HEART_OF_THE_SEA))
                        .when(silkTouch.invert()))
                    .withPool(LootPool.lootPool()
                        .setRolls(ConstantValue.exactly(1.0f))
                        .add(LootItem.lootTableItem(Items.PRISMARINE_SHARD)
                            .apply(SetItemCountFunction.setCount(ConstantValue.exactly(4.0f))))
                        .when(silkTouch.invert()))
                    .withPool(LootPool.lootPool()
                        .setRolls(ConstantValue.exactly(1.0f))
                        .add(LootItem.lootTableItem(Items.PRISMARINE_CRYSTALS)
                            .apply(SetItemCountFunction.setCount(ConstantValue.exactly(4.0f))))
                        .when(silkTouch.invert()))
                    .withPool(LootPool.lootPool()
                        .setRolls(ConstantValue.exactly(1.0f))
                        .add(LootItem.lootTableItem(Items.TUBE_CORAL))
                        .when(silkTouch.invert()))
                    .withPool(LootPool.lootPool()
                        .setRolls(ConstantValue.exactly(1.0f))
                        .add(LootItem.lootTableItem(Items.BRAIN_CORAL))
                        .when(silkTouch.invert()))
                    .withPool(LootPool.lootPool()
                        .setRolls(ConstantValue.exactly(1.0f))
                        .add(LootItem.lootTableItem(Items.BUBBLE_CORAL))
                        .when(silkTouch.invert()))
                    .withPool(LootPool.lootPool()
                        .setRolls(ConstantValue.exactly(1.0f))
                        .add(LootItem.lootTableItem(Items.FIRE_CORAL))
                        .when(silkTouch.invert()))
                    .withPool(LootPool.lootPool()
                        .setRolls(ConstantValue.exactly(1.0f))
                        .add(LootItem.lootTableItem(Items.HORN_CORAL))
                        .when(silkTouch.invert()))
                    .withPool(LootPool.lootPool()
                        .setRolls(ConstantValue.exactly(1.0f))
                        .add(LootItem.lootTableItem(Items.HEART_OF_THE_SEA)
                            .when(() -> new RandomChanceWithFortuneCondition(
                                0.1f,
                                LevelBasedValue.perLevel(0.2f, 0.1f),
                                tables.getRegistries()
                                    .lookupOrThrow(Registries.ENCHANTMENT)
                                    .getOrThrow(Enchantments.FORTUNE)
                            )))
                        .when(silkTouch.invert()))
            );
        })
        .register();

    /** 可贴附六个面的无衰减红石导线。 */
    public static final BlockEntry<RedstoneWireBlock> REDSTONE_WIRE = REGISTRUM.block("redstone_wire", RedstoneWireBlock::new)
        .lang("Redstone Wire")
        .initialProperties(() -> Blocks.REDSTONE_WIRE)
        // 多部件模型会跨越方块表面，禁用遮挡剔除以免墙面和拐角部分被错误裁掉。
        .properties(BlockBehaviour.Properties::noOcclusion)
        .blockstate(RedstoneWireBlockStateGenerator::generate)
        .item(RedstoneWireBlockItem::new)
        // 物品使用独立的实体方块模型，避免默认 generated 模型把创造栏图标渲染成二维贴图。
        .model((ctx, provider) ->
            provider.withExistingParent(ctx.getName(), AnvilCraft.of("block/redstone_wire_item")))
        .build()
        .recipe(RegistrumBlockRecipeLoader::redstoneWire)
        .register();

    public static final BlockEntry<? extends TimeCountedPressurePlateBlock> COPPER_PRESSURE_PLATE = REGISTRUM.block(
            "copper_pressure_plate",
            properties -> new TimeCountedPressurePlateBlock(BlockSetType.IRON, properties, 10)
        )
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.PRESSURE_PLATES)
        .initialProperties(() -> Blocks.COPPER_BLOCK)
        .properties(properties -> properties.forceSolidOn()
            .instrument(NoteBlockInstrument.BASS)
            .noCollission()
            .strength(0.5f)
            .pushReaction(PushReaction.DESTROY))
        .blockstate((ctx, provider) -> provider.pressurePlateBlock(ctx.get(), ResourceLocation.withDefaultNamespace("block/copper_block")))
        .item()
        .tag(ModItemTags.PLATES, ModItemTags.COPPER_PLATES)
        .build()
        .recipe(RegistrumBlockRecipeLoader::copperPressurePlate)
        .register();

    public static final BlockEntry<? extends TimeCountedPressurePlateBlock> EXPOSED_COPPER_PRESSURE_PLATE =
        ModBlocks.registerOtherCopperPressurePlate("exposed_", Blocks.EXPOSED_COPPER, 20);
    public static final BlockEntry<? extends TimeCountedPressurePlateBlock> WEATHERED_COPPER_PRESSURE_PLATE =
        ModBlocks.registerOtherCopperPressurePlate("weathered_", Blocks.WEATHERED_COPPER, 40);
    public static final BlockEntry<? extends TimeCountedPressurePlateBlock> OXIDIZED_COPPER_PRESSURE_PLATE =
        ModBlocks.registerOtherCopperPressurePlate("oxidized_", Blocks.OXIDIZED_COPPER, 80);
    public static final BlockEntry<? extends PowerLevelPressurePlateBlock> TUNGSTEN_PRESSURE_PLATE = ModBlocks.registerPressurePlate(
        "tungsten",
        ModBlocks.TUNGSTEN_BLOCK,
        FireImmunePressurePlateBlock::new,
        ModItemTags.TUNGSTEN_INGOTS
    );
    public static final BlockEntry<? extends PowerLevelPressurePlateBlock> TITANIUM_PRESSURE_PLATE = ModBlocks.registerPressurePlate(
        "titanium",
        ModBlocks.TITANIUM_BLOCK,
        properties -> new ItemDurabilityPressurePlateBlock(properties, false),
        ModItemTags.TITANIUM_INGOTS
    );
    public static final BlockEntry<? extends PowerLevelPressurePlateBlock> ZINC_PRESSURE_PLATE = ModBlocks.registerPressurePlate(
        "zinc",
        ModBlocks.ZINC_BLOCK,
        properties -> new HealthPercentPressurePlateBlock(properties, false),
        ModItemTags.ZINC_INGOTS
    );
    public static final BlockEntry<? extends PowerLevelPressurePlateBlock> TIN_PRESSURE_PLATE = ModBlocks.registerPressurePlate(
        "tin",
        ModBlocks.TIN_BLOCK,
        properties -> new HealthPercentPressurePlateBlock(properties, true),
        ModItemTags.TIN_INGOTS
    );
    public static final BlockEntry<? extends PowerLevelPressurePlateBlock> LEAD_PRESSURE_PLATE = ModBlocks.registerPressurePlate(
        "lead",
        ModBlocks.LEAD_BLOCK,
        EntityTypePressurePlateBlock::new,
        ModItemTags.LEAD_INGOTS
    );
    public static final BlockEntry<? extends PowerLevelPressurePlateBlock> SILVER_PRESSURE_PLATE = ModBlocks.registerPressurePlate(
        "silver", ModBlocks.SILVER_BLOCK, properties -> new EntityCountPressurePlateBlock(
            properties,
            entity -> entity.getType().is(TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.withDefaultNamespace("undead")))
        ), ModItemTags.SILVER_INGOTS
    );
    public static final BlockEntry<? extends PowerLevelPressurePlateBlock> URANIUM_PRESSURE_PLATE = ModBlocks.registerPressurePlate(
        "uranium",
        ModBlocks.URANIUM_BLOCK,
        properties -> new ItemDurabilityPressurePlateBlock(properties, true),
        ModItemTags.URANIUM_INGOTS
    );
    public static final BlockEntry<? extends PowerLevelPressurePlateBlock> PLUTONIUM_PRESSURE_PLATE = ModBlocks.registerPressurePlate(
        "plutonium",
        ModBlocks.PLUTONIUM_BLOCK,
        PlayerInHandItemDurabilityPressurePlateBlock::new,
        ModItemTags.PLUTONIUM_INGOTS
    );
    public static final BlockEntry<? extends PowerLevelPressurePlateBlock> BRASS_PRESSURE_PLATE = ModBlocks.registerPressurePlate(
        "brass",
        ModBlocks.BRASS_BLOCK,
        PlayerInventoryPressurePlateBlock::new,
        ModItemTags.BRASS_INGOTS
    );
    public static final BlockEntry<? extends PowerLevelPressurePlateBlock> BRONZE_PRESSURE_PLATE = ModBlocks.registerPressurePlate(
        "bronze",
        ModBlocks.BRONZE_BLOCK,
        PlayerHungerPressurePlateBlock::new,
        ModItemTags.BRONZE_INGOTS
    );

    public static final BlockEntry<? extends Block> CREATIVE_GENERATOR = REGISTRUM.block("creative_generator", CreativeGeneratorBlock::new)
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(p -> p.mapColor(MapColor.COLOR_PURPLE))
        .properties(properties -> properties
            .explosionResistance(Float.MAX_VALUE)
            .isValidSpawn(Blocks::never)
            .noOcclusion())
        .blockstate(DataGenUtil::noExtraModelOrState)
        .item()
        .model(DataGenUtil::noExtraModelOrState)
        .properties(properties -> properties.rarity(Rarity.EPIC))
        .build()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .register();

    public static final BlockEntry<CreativeLaserBlock> CREATIVE_LASER = REGISTRUM.block("creative_laser", CreativeLaserBlock::new)
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(p -> p.mapColor(MapColor.COLOR_PURPLE))
        .properties(properties -> properties
            .explosionResistance(Float.MAX_VALUE)
            .isValidSpawn(Blocks::never)
            .noOcclusion())
        .blockstate(DataGenUtil::noExtraModelOrState)
        .item()
        .model(DataGenUtil::noExtraModelOrState)
        .properties(properties -> properties.rarity(Rarity.EPIC))
        .build()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .register();

    public static final BlockEntry<CreativeFluidTankBlock> CREATIVE_FLUID_TANK = REGISTRUM
        .block("creative_fluid_tank", CreativeFluidTankBlock::new)
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(properties -> properties
            .explosionResistance(Float.MAX_VALUE)
            .isValidSpawn(Blocks::never)
            .noOcclusion())
        .tag(BlockTags.NEEDS_IRON_TOOL, BlockTags.MINEABLE_WITH_PICKAXE)
        .blockstate(DataGenUtil::simple)
        .item(CreativeFluidTankBlockItem::new)
        .properties(properties -> properties.rarity(Rarity.EPIC))
        .build()
        .register();

    public static final BlockEntry<CreativeCrateBlock> CREATIVE_CRATE = REGISTRUM
        .block("creative_crate", CreativeCrateBlock::new)
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(properties -> properties
            .explosionResistance(Float.MAX_VALUE)
            .isValidSpawn(Blocks::never)
            .noOcclusion())
        .tag(BlockTags.NEEDS_IRON_TOOL, BlockTags.MINEABLE_WITH_PICKAXE)
        .blockstate(DataGenUtil::simple)
        .item(CreativeCrateBlockItem::new)
        .properties(properties -> properties.rarity(Rarity.EPIC))
        .build()
        .register();

    public static final BlockEntry<BlackHoleBlock> BLACK_HOLE = REGISTRUM.block("black_hole", BlackHoleBlock::new)
        .initialProperties(() -> Blocks.OBSIDIAN)
        .properties(properties -> properties.strength(10000.0F, 10000.0F).lightLevel(state -> 15).emissiveRendering(ModBlocks::always))
        .blockstate((ctx, provider) -> {
        })
        .item()
        .properties(properties -> properties.rarity(Rarity.EPIC))
        .build()
        .register();

    public static final BlockEntry<WhiteHoleBlock> WHITE_HOLE = REGISTRUM.block("white_hole", WhiteHoleBlock::new)
        .initialProperties(() -> Blocks.OBSIDIAN)
        .properties(p -> p.mapColor(MapColor.QUARTZ))
        .properties(properties -> properties.strength(10000.0F, 10000.0F).lightLevel(state -> 15).emissiveRendering(ModBlocks::always))
        .blockstate((ctx, provider) -> {
        })
        .item()
        .properties(properties -> properties.rarity(Rarity.EPIC))
        .build()
        .register();

    public static final BlockEntry<? extends Block> LUNAR_ROCK = REGISTRUM.block("lunar_rock", Block::new)
        .initialProperties(() -> Blocks.STONE)
        .lang("Mun Rock")
        // 随机纹理变种的 blockstate 与模型为手写资源（assets/anvilcraft/blockstates/lunar_rock.json），
        // 与原版草方块同机制：4 个纹理变种按方块位置随机显示
        .blockstate(DataGenUtil::noExtraModelOrState)
        .item()
        .model((ctx, provider) -> provider.withExistingParent(ctx.getName(), AnvilCraft.of("block/lunar_rock")))
        .build()
        .tag(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.NEEDS_STONE_TOOL)
        .register();

    public static final BlockEntry<? extends Block> LUNAR_SOIL = REGISTRUM.block("lunar_soil", Block::new)
        .initialProperties(() -> Blocks.DIRT)
        .properties(p -> p.mapColor(MapColor.DEEPSLATE))
        .lang("Mun Soil")
        .blockstate(DataGenUtil::noExtraModelOrState)
        .item()
        .model((ctx, provider) -> provider.withExistingParent(ctx.getName(), AnvilCraft.of("block/lunar_soil")))
        .build()
        .tag(BlockTags.MINEABLE_WITH_SHOVEL)
        .register();

    public static final BlockEntry<? extends Block> MONOLITH = REGISTRUM.block("monolith", MonolithBlock::new)
        .initialProperties(() -> Blocks.REINFORCED_DEEPSLATE)
        .properties(p -> p.mapColor(MapColor.COLOR_BLACK))
        .properties(properties -> properties.pushReaction(PushReaction.BLOCK))
        .tag(BlockTags.WITHER_IMMUNE, BlockTags.DRAGON_IMMUNE)
        .lang("Monolith")
        .blockstate(DataGenUtil::noExtraModelOrState)
        .loot((tables, block) -> tables.add(block, LootTable.lootTable()
            .withPool(tables.applyExplosionCondition(block, LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1.0F))
                .add(LootItem.lootTableItem(block))))
            .withPool(LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1.0F))
                .add(LootItem.lootTableItem(ModItems.LEGACY_ESSENCE.get())
                    .when(LootItemRandomChanceCondition.randomChance(0.05F))))))
        .item()
        .model((ctx, provider) -> provider.withExistingParent(ctx.getName(), AnvilCraft.of("block/monolith_inventory")))
        .build()
        .register();

    public static final BlockEntry<MonolithCoreBlock> MONOLITH_CORE = REGISTRUM.block("monolith_core", MonolithCoreBlock::new)
        .initialProperties(() -> Blocks.REINFORCED_DEEPSLATE)
        .properties(p -> p.mapColor(MapColor.SNOW))
        .properties(properties -> properties.pushReaction(PushReaction.BLOCK))
        .tag(BlockTags.WITHER_IMMUNE, BlockTags.DRAGON_IMMUNE)
        .properties(properties -> properties.lightLevel(state -> 10).noOcclusion())
        .lang("Monolith Core")
        .blockstate(DataGenUtil::noExtraModelOrState)
        .item()
        .model((ctx, provider) -> provider.withExistingParent(ctx.getName(), AnvilCraft.of("block/monolith_core")))
        .build()
        .recipe(RegistrumBlockRecipeLoader::monolithCore)
        .register();

    public static final BlockEntry<MonolithLineBlock> MONOLITH_LINE = REGISTRUM.block("monolith_line", MonolithLineBlock::new)
        .initialProperties(() -> Blocks.REINFORCED_DEEPSLATE)
        .properties(p -> p.mapColor(MapColor.COLOR_BLACK))
        .properties(properties -> properties.pushReaction(PushReaction.BLOCK))
        .tag(BlockTags.WITHER_IMMUNE, BlockTags.DRAGON_IMMUNE)
        .properties(properties -> properties.lightLevel(state -> 10).noOcclusion())
        .lang("Monolith Line")
        .blockstate(DataGenUtil::noExtraModelOrState)
        .item()
        .model((ctx, provider) -> provider.withExistingParent(ctx.getName(), AnvilCraft.of("block/monolith_line")))
        .build()
        .recipe(RegistrumBlockRecipeLoader::monolithLine)
        .register();

    public static final BlockEntry<GiantMonolithCoreBlock> GIANT_MONOLITH_CORE = REGISTRUM.block(
            "giant_monolith_core",
            GiantMonolithCoreBlock::new
        )
        .initialProperties(() -> Blocks.REINFORCED_DEEPSLATE)
        .properties(properties -> properties.pushReaction(PushReaction.BLOCK))
        .tag(BlockTags.WITHER_IMMUNE, BlockTags.DRAGON_IMMUNE)
        .loot(SimpleMultiPartBlock::loot)
        .properties(properties -> properties.lightLevel(state -> 10).noOcclusion().noCollission())
        .lang("Giant Monolith Core")
        .item(SimpleMultiPartBlockItem<Cube3x3PartHalf>::new)
        .properties(properties -> properties.stacksTo(16))
        .build()
        .blockstate(DataGenUtil::noExtraModelOrState)
        .register();

    public static final BlockEntry<MonolithLineBlock> GIANT_MONOLITH_LINE = REGISTRUM.block("giant_monolith_line", MonolithLineBlock::new)
        .initialProperties(() -> Blocks.REINFORCED_DEEPSLATE)
        .properties(p -> p.mapColor(MapColor.COLOR_BLACK))
        .properties(properties -> properties.pushReaction(PushReaction.BLOCK))
        .tag(BlockTags.WITHER_IMMUNE, BlockTags.DRAGON_IMMUNE)
        .properties(properties -> properties.lightLevel(state -> 10).noOcclusion().noCollission())
        .lang("Giant Monolith Line")
        .blockstate(DataGenUtil::noExtraModelOrState)
        .item()
        .model((ctx, provider) -> provider.withExistingParent(ctx.getName(), AnvilCraft.of("block/giant_monolith_line")))
        .build()
        .register();

    public static void register() {
    }

    public static boolean never(BlockState state, BlockGetter blockGetter, BlockPos pos, EntityType<?> entity) {
        return false;
    }

    public static boolean never(BlockState state, BlockGetter blockGetter, BlockPos pos) {
        return false;
    }

    public static boolean always(BlockState state, BlockGetter blockGetter, BlockPos pos) {
        return true;
    }
}
