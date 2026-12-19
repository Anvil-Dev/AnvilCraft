package dev.dubhe.anvilcraft.init.block;

import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.block.state.Color;
import dev.dubhe.anvilcraft.util.LiquidEnchantmentClientFluidTypeExtension;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.TypedInstance;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterFluidModelsEvent;
import net.neoforged.neoforge.client.fluid.FluidTintSource;
import net.neoforged.neoforge.client.fluid.FluidTintSources;

@EventBusSubscriber(modid = AnvilCraft.MOD_ID, value = Dist.CLIENT)
public class ClientModFluidModels {
    @SubscribeEvent
    public static void registerFluidModel(RegisterFluidModelsEvent event) {
        FluidTintSource tint = FluidTintSources.constant(0xFFFFFFFF);
        var enchantmentColors = new LiquidEnchantmentClientFluidTypeExtension();
        FluidTintSource enchantmentTint = new FluidTintSource() {
            @Override
            public int color(FluidState state) {
                return 0xFFFFFFFF;
            }

            @Override
            public <T extends TypedInstance<Fluid> & DataComponentGetter> int colorAsStack(T stack) {
                return enchantmentColors.getTintColor(stack);
            }
        };
        event.register(
            ModFluids.LIQUID_ENCHANTMENT,
            new FluidModel.Unbaked(
                new Material(AnvilCraft.of("block/liquid_enchantment")),
                new Material(AnvilCraft.of("block/liquid_enchantment")),
                null,
                enchantmentTint
            )
        );
        event.register(
            ModFluids.EXP_FLUID,
            new FluidModel.Unbaked(
                new Material(AnvilCraft.of("block/exp_fluid")),
                new Material(AnvilCraft.of("block/exp_fluid_flow")),
                null,
                tint
            )
        );
        event.register(
            ModFluids.OIL,
            new FluidModel.Unbaked(
                new Material(AnvilCraft.of("block/oil")),
                new Material(AnvilCraft.of("block/oil_flow")),
                null,
                tint
            )
        );
        for (Color color : Color.values()) {
            event.register(
                ModFluids.SOURCE_CEMENTS.get(color),
                new FluidModel.Unbaked(
                    new Material(AnvilCraft.of("block/%s_cement".formatted(color))),
                    new Material(AnvilCraft.of("block/%s_cement".formatted(color))),
                    null,
                    tint
                )
            );
        }
        event.register(
            ModFluids.MELT_GEM,
            new FluidModel.Unbaked(
                new Material(AnvilCraft.of("block/melt_gem")),
                new Material(AnvilCraft.of("block/melt_gem_flow")),
                null,
                tint
            )
        );
        event.register(
            ModFluids.POWDER_SNOW,
            new FluidModel.Unbaked(
                new Material(Identifier.withDefaultNamespace("block/powder_snow")),
                new Material(Identifier.withDefaultNamespace("block/powder_snow")),
                null,
                tint
            )
        );
        event.register(
            ModFluids.HONEY,
            new FluidModel.Unbaked(
                new Material(Identifier.withDefaultNamespace("block/honey_block_top")),
                new Material(Identifier.withDefaultNamespace("block/honey_block_top")),
                null,
                tint
            )
        );
        event.register(
            ModFluids.HYDROGEN,
            new FluidModel.Unbaked(
                new Material(Identifier.withDefaultNamespace("block/water_still")),
                new Material(Identifier.withDefaultNamespace("block/water_flow")),
                null,
                FluidTintSources.constant(0xFFC9E4F7)
            )
        );
        event.register(
            ModFluids.OXYGEN,
            new FluidModel.Unbaked(
                new Material(Identifier.withDefaultNamespace("block/water_still")),
                new Material(Identifier.withDefaultNamespace("block/water_flow")),
                null,
                FluidTintSources.constant(0xFF9CCCF8)
            )
        );
        event.register(
            ModFluids.HELIUM,
            new FluidModel.Unbaked(
                new Material(Identifier.withDefaultNamespace("block/water_still")),
                new Material(Identifier.withDefaultNamespace("block/water_flow")),
                null,
                FluidTintSources.constant(0xFFF0C8E0)
            )
        );
        event.register(
            ModFluids.DEUTERIUM,
            new FluidModel.Unbaked(
                new Material(Identifier.withDefaultNamespace("block/water_still")),
                new Material(Identifier.withDefaultNamespace("block/water_flow")),
                null,
                FluidTintSources.constant(0xFFA8E8DC)
            )
        );
        event.register(
            ModFluids.XENON,
            new FluidModel.Unbaked(
                new Material(Identifier.withDefaultNamespace("block/water_still")),
                new Material(Identifier.withDefaultNamespace("block/water_flow")),
                null,
                FluidTintSources.constant(0xFFC9C2F0)
            )
        );
        event.register(
            ModFluids.KRYPTON,
            new FluidModel.Unbaked(
                new Material(Identifier.withDefaultNamespace("block/water_still")),
                new Material(Identifier.withDefaultNamespace("block/water_flow")),
                null,
                FluidTintSources.constant(0xFFB0E8A8)
            )
        );
        event.register(
            ModFluids.PRIMORDIAL_MATTER,
            new FluidModel.Unbaked(
                new Material(Identifier.withDefaultNamespace("block/water_still")),
                new Material(Identifier.withDefaultNamespace("block/water_flow")),
                null,
                FluidTintSources.constant(0xFFE6CFFF)
            )
        );
    }
}
