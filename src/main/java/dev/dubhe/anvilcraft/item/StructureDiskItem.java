package dev.dubhe.anvilcraft.item;

import dev.dubhe.anvilcraft.client.renderer.item.CustomRenderItemClientExtension;
import dev.dubhe.anvilcraft.client.renderer.item.DiskItemRenderer;
import dev.dubhe.anvilcraft.init.item.ModComponents;
import dev.dubhe.anvilcraft.item.property.component.StructureDiskData;
import dev.dubhe.anvilcraft.util.StructureLoadUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

import java.util.List;
import java.util.function.Consumer;

/**
 * 结构磁盘物品
 * 在tooltip中显示保存的结构名称
 */
public class StructureDiskItem extends Item {

    public StructureDiskItem(Properties properties) {
        super(properties);
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    @SuppressWarnings("removal")
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(CustomRenderItemClientExtension.of(DiskItemRenderer.getInstance()));
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);

        // 从 NBT 中读取结构信息并显示在 tooltip 中
        StructureDiskData structureDiskData = stack.get(ModComponents.STRUCTURE_DISK_DATA);
        if (structureDiskData != null) {
            tooltipComponents.add(Component.translatable("item.anvilcraft.structure_disk.structure", structureDiskData.name()));
            int sizeX = structureDiskData.sizeX();
            int sizeY = structureDiskData.sizeY();
            int sizeZ = structureDiskData.sizeZ();
            tooltipComponents.add(Component.translatable("item.anvilcraft.structure_disk.size", sizeX, sizeY, sizeZ));

            var fits = StructureLoadUtil.fitsPlacer(context.level(), structureDiskData);
            if (fits.isEmpty()) {
                return;
            }
            if (fits.get()) {
                tooltipComponents.add(Component.translatable("item.anvilcraft.structure_disk.fit_placer")
                    .withStyle(net.minecraft.ChatFormatting.GREEN));
            } else {
                tooltipComponents.add(Component.translatable("item.anvilcraft.structure_disk.targets_out_of_range")
                    .withStyle(net.minecraft.ChatFormatting.RED));
            }
        }
    }
}
