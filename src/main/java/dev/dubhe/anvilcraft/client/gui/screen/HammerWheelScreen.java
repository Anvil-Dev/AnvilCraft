package dev.dubhe.anvilcraft.client.gui.screen;

import dev.anvilcraft.lib.v2.wheel.api.WheelMenuModel;
import dev.anvilcraft.lib.v2.wheel.api.WheelOpenMode;
import dev.anvilcraft.lib.v2.wheel.client.gui.component.WheelWidget;
import dev.anvilcraft.lib.v2.wheel.client.gui.screen.WheelScreen;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.api.hammer.IHasHammerEffect;
import dev.dubhe.anvilcraft.client.support.HammerPreviewState;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.Objects;

/** 锤子轮盘在翻页和窗口缩放后保留预览，关闭时恢复目标方块的模型。 */
public final class HammerWheelScreen extends WheelScreen implements IHasHammerEffect {
    private final HammerPreviewState preview;
    private final BlockPos target;

    public HammerWheelScreen(WheelMenuModel menu, HammerPreviewState preview) {
        super(menu, WheelOpenMode.HOLD);
        this.preview = preview;
        this.target = Objects.requireNonNull(menu.focusTarget());
    }

    @Override
    protected int initialEntryIndex() {
        return this.preview.currentIndex();
    }

    @Override
    protected WheelWidget createWheelWidget(List<WheelWidget.RawSection> sections) {
        float availableRadius = Math.min(this.width * 0.38f, this.height * 0.405f);
        float scale = Math.min(AnvilCraft.CLIENT_CONFIG.ui.anvilHammerWheelScale, availableRadius / 122);
        return new WheelWidget(0, 0, this.width, this.height, 43 * scale, 122 * scale, scale, sections, Math.round(15 * scale));
    }

    @Override
    protected void init() {
        super.init();
        this.preview.begin();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        if (this.isClosing()) {
            return;
        }
        if (!this.preview.isValid()) {
            this.onClose();
            return;
        }
        this.preview.select(this.selectedEntryIndex());
    }

    @Override
    public void removed() {
        this.preview.end();
        super.removed();
    }

    @Override
    public boolean shouldRender() {
        return this.preview.shouldRender();
    }

    @Override
    public boolean shouldSkipRebuildBlock() {
        return this.preview.shouldSkipRebuildBlock();
    }

    @Override
    public BlockPos renderingBlockPos() {
        return this.preview.renderingBlockPos();
    }

    @Override
    public BlockPos hiddenBlockPos() {
        return this.preview.hiddenBlockPos();
    }

    @Override
    public BlockPos axisBlockPos() {
        return this.target;
    }

    @Override
    public BlockState renderingBlockState() {
        return this.preview.renderingBlockState();
    }

    @Override
    public RenderType renderType() {
        return this.preview.renderType();
    }
}
