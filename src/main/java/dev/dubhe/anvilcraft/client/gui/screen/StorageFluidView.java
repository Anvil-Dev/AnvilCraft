package dev.dubhe.anvilcraft.client.gui.screen;

import dev.anvilcraft.lib.v2.util.MathUtil;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.client.support.FluidRenderHelper;
import dev.dubhe.anvilcraft.rpc.StorageServerStub;
import dev.dubhe.anvilcraft.util.FluidAmountUtil;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import net.neoforged.neoforge.fluids.FluidInstance;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** 将仓储流体映射到虚拟槽位，处理槽位命中、图标和容器提示。 */
final class StorageFluidView {
    private final StorageScreen screen;
    List<StorageServerStub.FluidEntry> fluids = List.of();

    StorageFluidView(StorageScreen screen) {
        this.screen = screen;
    }

    void extractSlot(GuiGraphicsExtractor graphics, int mouseX, int mouseY, int slot, int x, int y, boolean hovered) {
        StorageServerStub.@Nullable FluidEntry entry = this.getFluidSlot(slot);
        if (entry != null) {
            StorageFluidView.renderFluidIcon(graphics, this.screen.contentFont(), entry, x, y);
            if (hovered) {
                List<Component> fluidLines = new ArrayList<>();
                fluidLines.add(entry.icon().getHoverName());
                fluidLines.add(Component.translatable("screen.anvilcraft.storage.fluid_amount",
                    FluidAmountUtil.formatExactAmount(entry.amount())));
                // 手持容器时补上取液提示，免得玩家不知道这里能直接灌
                if (StorageServerStub.carriedHasFluidSpace(this.screen.carried)) {
                    Component button = Component.translatable("key.mouse.left");
                    fluidLines.add(Component.translatable("tooltip.anvilcraft.storage.container.take", button));
                    fluidLines.add(Component.translatable("tooltip.anvilcraft.storage.container.take_all", button));
                }
                graphics.setTooltipForNextFrame(this.screen.contentFont(),
                    fluidLines.stream().map(Component::getVisualOrderText).toList(), mouseX, mouseY);
            }
        }
        if (hovered) {
            StorageScreen.drawSlotHighlight(graphics, x, y, true);
        }
    }

    @Nullable FluidStack getFluidUnderMouse(double mouseX, double mouseY) {
        @Nullable Integer slot = this.getFluidSlotAt(mouseX, mouseY);
        if (slot == null) {
            return null;
        }
        StorageServerStub.@Nullable FluidEntry entry = this.getFluidSlot(slot);
        return entry == null || entry.icon().isEmpty() ? null : entry.icon().copyWithAmount(FluidInstance.BUCKET_VOLUME);
    }

    @Nullable Integer getFluidSlotAt(double mouseX, double mouseY) {
        int firstOrderIndex = this.screen.storageList.scrollRow * StorageScreen.STORAGE_COLUMNS;
        for (int displayIndex = 0; displayIndex < StorageScreen.VISIBLE_STORAGE_SLOTS; displayIndex++) {
            int orderIndex = firstOrderIndex + displayIndex;
            if (orderIndex >= this.screen.storageList.displayOrder.size()) {
                break;
            }
            int x = this.screen.sx(StorageScreen.STORAGE_X)
                + displayIndex % StorageScreen.STORAGE_COLUMNS * StorageScreen.SLOT_SIZE;
            int y = this.screen.top + StorageScreen.STORAGE_Y
                + displayIndex / StorageScreen.STORAGE_COLUMNS * StorageScreen.SLOT_SIZE;
            if (MathUtil.isInRange(mouseX, mouseY, x - 2, y - 2, x + 17, y + 17)) {
                int slot = this.screen.storageList.displayOrder.getInt(orderIndex);
                return slot >= StorageScreen.FLUID_SLOT_BASE ? slot : null;
            }
        }
        return null;
    }

    StorageServerStub.@Nullable FluidEntry getFluidSlot(int slot) {
        int index = slot - StorageScreen.FLUID_SLOT_BASE;
        return index >= 0 && index < this.fluids.size() ? this.fluids.get(index) : null;
    }

    /**
     * 把新出现的流体补进显示顺序。
     *
     * <p>流体伪槽位只在首次全量快照里写进 {@code order}，之后新增的流体若只更新
     * {@code fluids}，{@link #appendFluidSlots} 会因为 {@code order} 里没有该槽位而跳过，
     * 表现为按住 Shift 连续倒液时界面要等下一次整体重排才显示。</p>
     */
    void appendMissingFluidSlots() {
        for (int fluid = 0; fluid < this.fluids.size(); fluid++) {
            int slot = StorageScreen.FLUID_SLOT_BASE + fluid;
            if (!this.screen.storageList.order.contains(slot)) {
                this.screen.storageList.order.add(slot);
            }
            if (!this.screen.storageList.displayOrder.contains(slot)) {
                this.screen.storageList.displayOrder.add(slot);
            }
        }
    }

    IntList appendFluidSlots(IntList itemsOnly) {
        if (this.fluids.isEmpty()) {
            return itemsOnly;
        }
        IntArrayList result = new IntArrayList(itemsOnly.size() + this.fluids.size());
        result.addAll(itemsOnly);
        for (int index = 0; index < this.fluids.size(); index++) {
            int slot = StorageScreen.FLUID_SLOT_BASE + index;
            if (this.screen.storageList.order.contains(slot)) {
                result.add(slot);
            }
        }
        return result;
    }

    static void renderFluidIcon(GuiGraphicsExtractor graphics, Font font, StorageServerStub.FluidEntry entry, int x, int y) {
        var models = Minecraft.getInstance().getModelManager().getFluidStateModelSet();
        var model = FluidRenderHelper.getModel(models, entry.icon().getFluid());
        var tint = model.fluidTintSource();
        int color = tint == null ? -1 : tint.colorAsStack(entry.icon());
        graphics.blitSprite(GuiPipeline.TEXTURED, model.stillMaterial().sprite(), x, y, 16, 16, ARGB.opaque(color));
        Component amount = Component.literal(FluidAmountUtil.formatAmount(entry.amount()))
            .withStyle(style -> style.withFont(StorageScreen.SLOT_FONT));
        StorageScreen.renderSlotCount(graphics, font, amount, entry.amount() == 0 ? 0xFFFFAA00 : -1, x, y);
    }

    int fluidPourButton() {
        return AnvilCraft.CLIENT_CONFIG.controls.invertFluidPortBucketActions ? 1 : 0;
    }
}
