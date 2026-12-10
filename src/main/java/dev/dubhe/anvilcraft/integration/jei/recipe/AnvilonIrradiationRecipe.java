package dev.dubhe.anvilcraft.integration.jei.recipe;

import dev.dubhe.anvilcraft.block.state.IrradiatorType;
import dev.dubhe.anvilcraft.block.workstation.NeutronIrradiatorBlock;
import dev.dubhe.anvilcraft.init.block.ModBlocks;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public record AnvilonIrradiationRecipe(Block anvilon, IrradiatorType type) {
    public BlockState typedIrradiator() {
        return ModBlocks.NEUTRON_IRRADIATOR.get()
            .defaultBlockState()
            .setValue(NeutronIrradiatorBlock.TYPE, this.type);
    }

    public Component typeName() {
        return Component.translatable(
            "tooltip.anvilcraft.wip_block.jade.irradiation_type." + this.type.getSerializedName()
        );
    }
}
