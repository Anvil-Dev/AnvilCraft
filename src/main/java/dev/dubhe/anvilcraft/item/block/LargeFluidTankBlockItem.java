package dev.dubhe.anvilcraft.item.block;

import dev.dubhe.anvilcraft.api.tooltip.FluidTankItemTooltip;
import dev.dubhe.anvilcraft.block.container.LargeFluidTankBlock;
import dev.dubhe.anvilcraft.block.entity.LargeFluidTankBlockEntity;
import dev.dubhe.anvilcraft.block.state.Cube3x3PartHalf;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;

import java.util.Optional;

/// 大型流体储罐的物品形态，额外显示罐内流体
public class LargeFluidTankBlockItem extends SimpleMultiPartBlockItem<Cube3x3PartHalf> {
    public LargeFluidTankBlockItem(LargeFluidTankBlock block, Properties properties) {
        super(block, properties);
    }

    @Override
    public Optional<TooltipComponent> getTooltipImage(ItemStack stack) {
        return FluidTankItemTooltip.multiFluidTooltipImage(stack, LargeFluidTankBlockEntity.BASE_CAPACITY);
    }
}
