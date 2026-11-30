package dev.dubhe.anvilcraft.client.gui.screen;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.dubhe.anvilcraft.block.entity.AdvancedComparatorBlockEntity;
import dev.dubhe.anvilcraft.client.gui.component.SwitchableButton;
import dev.dubhe.anvilcraft.constant.Constant;
import dev.dubhe.anvilcraft.constant.SharedTextures;
import dev.dubhe.anvilcraft.inventory.AdvancedComparatorMenu;
import dev.dubhe.anvilcraft.network.AdvancedComparatorUpdatePacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

public class AdvancedComparatorScreen extends AbstractContainerScreen<AdvancedComparatorMenu> {
    private static final ResourceLocation BACKGROUND = SharedTextures.bg("machine", "advanced_comparator");

    private static final ResourceLocation SLIDER = SharedTextures.textureGui("machine/advanced_comparator/slider");

    private final Minecraft minecraft;
    private static final int GRID = 6;
    private static final int GRAPH_LEFT = 42;
    private static final int GRAPH_RIGHT = 152;
    private static final int ACTIVE_COLOR = 0xFFFF0000;
    private static final int INACTIVE_COLOR = 0xFF990000;
    private int sliderY;
    private int sliderMax;
    private int sliderMin;
    private int slider1X;
    private int slider1Pos = 0;
    private int slider2X;
    private int slider2Pos = 0;
    private boolean scrolling1;
    private boolean scrolling2;
    private OutputControl draggingOutput = OutputControl.NONE;
    private double outputGrabOffset;
    private final AdvancedComparatorUpdatePacket initialSettings;

    public AdvancedComparatorScreen(AdvancedComparatorMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.minecraft = Minecraft.getInstance();
        this.imageHeight = 166;
        this.initialSettings = this.settings();
    }

    @Override
    public void onClose() {
        var settings = this.settings();
        if (!settings.equals(this.initialSettings)) {
            PacketDistributor.sendToServer(settings);
        }
        super.onClose();
    }

    private AdvancedComparatorUpdatePacket settings() {
        return new AdvancedComparatorUpdatePacket(
            this.menu.getCompareMode().index(),
            this.menu.isOutputInvert(),
            this.menu.isRedstoneControl(),
            this.menu.getHighLimit(),
            this.menu.getLowLimit(),
            this.menu.getHighOutput(),
            this.menu.getLowOutput()
        );
    }

    @Override
    protected void init() {
        super.init();
        this.clearWidgets();
        this.draggingOutput = OutputControl.NONE;
        this.titleLabelX = (this.imageWidth - this.font.width(this.title)) / 2;
        this.titleLabelY = Constant.SCREEN_TITLE_Y;
        SwitchableButton compareMode = new SwitchableButton(
            this.leftPos + 8,
            this.topPos + 24,
            16, 16,
            List.of(SharedTextures.BUTTON_HYSTERESIS, SharedTextures.BUTTON_WINDOW),
            16, 16, 32,
            (button, index) -> {
                this.draggingOutput = OutputControl.NONE;
                this.menu.setCompareMode((byte) index);
            },
            List.of(
                Component.translatable("screen.anvilcraft.button.compare_mode_hysteresis"),
                Component.translatable("screen.anvilcraft.button.compare_mode_window")
            )
        );
        SwitchableButton outputMode = new SwitchableButton(
            this.leftPos + 8,
            this.topPos + 42,
            16, 16,
            List.of(SharedTextures.BUTTON_REVERSE_OFF, SharedTextures.BUTTON_REVERSE_ON),
            16, 16, 32,
            (button, index) -> {
                this.draggingOutput = OutputControl.NONE;
                this.menu.setOutputInvert(index == 1);
            },
            List.of(
                Component.translatable("screen.anvilcraft.button.reverse_off"),
                Component.translatable("screen.anvilcraft.button.reverse")
            )
        );
        SwitchableButton redstoneControl = new SwitchableButton(
            this.leftPos + 8,
            this.topPos + 60,
            16, 16,
            List.of(SharedTextures.BUTTON_REDSTONE_CONTROL_OFF, SharedTextures.BUTTON_REDSTONE_CONTROL_ON),
            16, 16, 32,
            (button, index) -> this.menu.setRedstoneControl(index == 1),
            List.of(
                Component.translatable("screen.anvilcraft.button.redstone_control_off"),
                Component.translatable("screen.anvilcraft.button.redstone_control")
            )
        );
        compareMode.setCurrent(this.menu.getCompareMode().index());
        outputMode.setCurrent(this.menu.isOutputInvert() ? 1 : 0);
        redstoneControl.setCurrent(this.menu.isRedstoneControl() ? 1 : 0);
        this.sliderY = this.topPos + 132;
        this.sliderMin = this.leftPos + 46;
        this.sliderMax = this.sliderMin + 91;
        this.slider1Pos = this.menu.getLowLimit();
        this.slider1X = Math.clamp((long) this.slider1Pos * AdvancedComparatorScreen.GRID + this.sliderMin, this.sliderMin, this.sliderMax);
        this.slider2Pos = this.menu.getHighLimit();
        this.slider2X = Math.clamp((long) this.slider2Pos * AdvancedComparatorScreen.GRID + this.sliderMin, this.sliderMin, this.sliderMax);
        this.addRenderableWidget(compareMode);
        this.addRenderableWidget(outputMode);
        this.addRenderableWidget(redstoneControl);
    }

    @Override
    public void resize(Minecraft minecraft, int width, int height) {
        this.init(minecraft, width, height);
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        guiGraphics.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, 4210752, false);
    }

    @Override
    protected void renderTooltip(GuiGraphics guiGraphics, int x, int y) {
        super.renderTooltip(guiGraphics, x, y);

    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        guiGraphics.blit(BACKGROUND, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight, 256, 256);
        int thresholdSliderY = this.thresholdSliderY();
        int slider1OffsetY = this.isInSlider(mouseX, mouseY, this.slider1X, thresholdSliderY) ? 11 : 0;
        guiGraphics.blit(SLIDER, this.slider1X, thresholdSliderY, 0, slider1OffsetY, 7, 11, 7, 22);
        int slider2OffsetY = this.isInSlider(mouseX, mouseY, this.slider2X, thresholdSliderY) ? 11 : 0;
        guiGraphics.blit(SLIDER, this.slider2X, thresholdSliderY, 0, slider2OffsetY, 7, 11, 7, 22);
        PoseStack pose = guiGraphics.pose();
        pose.pushPose();
        pose.scale(0.5F, 0.5F, 1);
        String pos1 = String.valueOf(this.slider1Pos);
        int width1 = this.minecraft.font.width(pos1);
        guiGraphics.drawString(this.minecraft.font, pos1, this.slider1X * 2 + 8 - width1 / 2, thresholdSliderY * 2 + 8, 0xFF404040, false);
        String pos2 = String.valueOf(this.slider2Pos);
        int width2 = this.minecraft.font.width(pos2);
        guiGraphics.drawString(this.minecraft.font, pos2, this.slider2X * 2 + 8 - width2 / 2, thresholdSliderY * 2 + 8, 0xFF404040, false);
        pose.popPose();

        int lowX = Math.min(this.slider1X, this.slider2X) + 3;
        int highX = Math.max(this.slider1X, this.slider2X) + 3;
        if (this.menu.getCompareMode() == AdvancedComparatorBlockEntity.Mode.WINDOW) {
            this.drawWindow(guiGraphics, lowX, highX);
            if (!this.menu.isOutputInvert()) {
                this.drawCenter(guiGraphics, mouseX, mouseY);
                return;
            }
        } else {
            this.drawHysteresis(guiGraphics, lowX, highX);
        }
        this.drawArrow(guiGraphics, OutputControl.LEFT, mouseX, mouseY);
        this.drawArrow(guiGraphics, OutputControl.RIGHT, mouseX, mouseY);
    }

    private void drawWindow(GuiGraphics graphics, int lowX, int highX) {
        int bottom = this.sliderY - 1;
        int y = this.controlY(OutputControl.CENTER);
        graphics.fill(lowX, y, lowX + 1, bottom + 1, INACTIVE_COLOR);
        graphics.fill(highX, y, highX + 1, bottom + 1, INACTIVE_COLOR);
        boolean invert = this.menu.isOutputInvert();
        int outside = invert ? y : bottom;
        int outsideColor = invert ? ACTIVE_COLOR : INACTIVE_COLOR;
        graphics.fill(this.leftPos + GRAPH_LEFT, outside, lowX + 1, outside + 1, outsideColor);
        graphics.fill(highX, outside, this.leftPos + GRAPH_RIGHT, outside + 1, outsideColor);
        int inside = invert ? bottom : y;
        graphics.fill(lowX, inside, highX + 1, inside + 1, invert ? INACTIVE_COLOR : ACTIVE_COLOR);
    }

    private void drawHysteresis(GuiGraphics graphics, int lowX, int highX) {
        int leftY = this.controlY(OutputControl.LEFT);
        int rightY = this.controlY(OutputControl.RIGHT);
        int top = Math.min(leftY, rightY);
        int end = Math.max(leftY, rightY) + 1;
        boolean invert = this.menu.isOutputInvert();
        graphics.fill(lowX, top, lowX + 1, end, invert ? INACTIVE_COLOR : ACTIVE_COLOR);
        graphics.fill(highX, top, highX + 1, end, invert ? ACTIVE_COLOR : INACTIVE_COLOR);
        graphics.fill(this.leftPos + GRAPH_LEFT, leftY, highX + 1, leftY + 1, invert ? ACTIVE_COLOR : INACTIVE_COLOR);
        graphics.fill(lowX, rightY, this.leftPos + GRAPH_RIGHT, rightY + 1, invert ? INACTIVE_COLOR : ACTIVE_COLOR);
    }

    private void drawCenter(GuiGraphics graphics, int mouseX, int mouseY) {
        int center = this.controlX(OutputControl.CENTER);
        int handleY = this.centerHandleY();
        boolean hover = this.draggingOutput == OutputControl.CENTER || this.hitOutput(mouseX, mouseY, false) == OutputControl.CENTER;
        graphics.fill(center - 2, handleY - 2, center + 3, handleY + 3, hover ? 0xFFFFFFFF : 0xFF402020);
        graphics.fill(center - 1, handleY - 1, center + 2, handleY + 2, hover ? ACTIVE_COLOR : 0xFFFF7777);
        if (hover) {
            String value = String.valueOf(this.menu.getHighOutput());
            int width = this.font.width(value);
            int labelX = Math.clamp(center - width / 2, this.leftPos + GRAPH_LEFT + 1, this.leftPos + GRAPH_RIGHT - width - 1);
            graphics.drawString(this.font, value, labelX, handleY - this.font.lineHeight - 3, 0xFFFFFFFF, true);
        }
    }

    private int controlX(OutputControl control) {
        return switch (control) {
            case LEFT -> this.leftPos + GRAPH_LEFT - 11;
            case RIGHT -> this.leftPos + GRAPH_RIGHT;
            case CENTER -> (this.slider1X + this.slider2X) / 2 + 3;
            case NONE -> throw new IllegalArgumentException();
        };
    }

    private boolean controlsLowOutput(OutputControl control) {
        return this.menu.getCompareMode() == AdvancedComparatorBlockEntity.Mode.HYSTERESIS
            && ((control == OutputControl.LEFT) != this.menu.isOutputInvert());
    }

    private int thresholdSliderY() {
        return this.menu.getCompareMode() == AdvancedComparatorBlockEntity.Mode.HYSTERESIS
            ? this.sliderY - this.menu.getLowOutput() * GRID : this.sliderY;
    }

    private int centerHandleY() {
        return Math.min(this.controlY(OutputControl.CENTER), this.sliderY - 3);
    }

    private int controlY(OutputControl control) {
        int output = this.controlsLowOutput(control) ? this.menu.getLowOutput() : this.menu.getHighOutput();
        return this.sliderY - 1 - output * GRID;
    }

    private void drawArrow(GuiGraphics graphics, OutputControl control, int mouseX, int mouseY) {
        PoseStack pose = graphics.pose();
        pose.pushPose();
        boolean left = control == OutputControl.LEFT;
        int x = this.controlX(control);
        int y = this.controlY(control);
        pose.translate(left ? x + 11 : x, left ? y - 3 : y + 4, 0);
        pose.mulPose(Axis.ZP.rotation((float) (left ? Math.PI / 2 : -Math.PI / 2)));
        boolean hover = this.draggingOutput == control || this.hitOutput(mouseX, mouseY, false) == control;
        graphics.blit(SLIDER, 0, 0, 0, hover ? 11 : 0, 7, 11, 7, 22);
        pose.popPose();
        pose.pushPose();
        pose.scale(0.5f, 0.5f, 1);
        String value = String.valueOf(this.controlsLowOutput(control) ? this.menu.getLowOutput() : this.menu.getHighOutput());
        graphics.drawString(this.font, value, (x + (left ? 4 : 7)) * 2 - this.font.width(value) / 2, y * 2 - 3, 0xFF404040, false);
        pose.popPose();
    }

    private OutputControl hitOutput(double x, double y, boolean includeTrack) {
        if (this.menu.getCompareMode() == AdvancedComparatorBlockEntity.Mode.WINDOW && !this.menu.isOutputInvert()) {
            int center = this.controlX(OutputControl.CENTER);
            int height = this.centerHandleY();
            if (x >= center - 3 && x < center + 4 && y >= height - 3 && y < Math.min(height + 4, this.sliderY)) {
                return OutputControl.CENTER;
            }
            return OutputControl.NONE;
        }
        OutputControl side = x < this.leftPos + GRAPH_LEFT ? OutputControl.LEFT : OutputControl.RIGHT;
        int bottom = this.sliderY - 1;
        int top = includeTrack ? bottom - 15 * GRID : this.controlY(side);
        int end = includeTrack ? bottom : top;
        int start = this.controlX(side);
        if (x >= start && x < start + 11 && y >= top - 3 && y < end + 4) {
            return side;
        }
        return OutputControl.NONE;
    }

    private void dragOutput(double mouseY) {
        int strength = Math.clamp(Math.round((this.sliderY - 1 - mouseY + this.outputGrabOffset) / GRID), 0, 15);
        if (this.controlsLowOutput(this.draggingOutput)) {
            this.menu.setLowOutput(strength);
        } else {
            this.menu.setHighOutput(strength);
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        return false;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            this.draggingOutput = this.hitOutput(mouseX, mouseY, true);
            if (this.draggingOutput != OutputControl.NONE) {
                int y = this.controlY(this.draggingOutput);
                this.outputGrabOffset = this.hitOutput(mouseX, mouseY, false) == this.draggingOutput ? mouseY - y : 0;
                this.dragOutput(mouseY);
                return true;
            }
            int thresholdSliderY = this.thresholdSliderY();
            boolean low = this.isInSlider(mouseX, mouseY, this.slider1X, thresholdSliderY);
            boolean high = this.isInSlider(mouseX, mouseY, this.slider2X, thresholdSliderY);
            if (!this.menu.isRedstoneControl() && (low || high)) {
                this.scrolling1 = low;
                this.scrolling2 = !low;
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (this.draggingOutput != OutputControl.NONE && button == 0) {
            this.dragOutput(mouseY);
            this.draggingOutput = OutputControl.NONE;
            return true;
        }
        this.scrolling1 = false;
        this.scrolling2 = false;
        this.menu.setHighLimit(Math.max(this.slider1Pos, this.slider2Pos));
        this.menu.setLowLimit(Math.min(this.slider1Pos, this.slider2Pos));
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (this.draggingOutput != OutputControl.NONE) {
            this.dragOutput(mouseY);
            return true;
        }
        if (this.scrolling1) {
            this.slider1Pos = Math.clamp((int) (mouseX - this.sliderMin) / GRID, 0, 15);
            this.slider1X = Math.clamp(
                (long) this.slider1Pos * AdvancedComparatorScreen.GRID + this.sliderMin,
                this.sliderMin,
                this.sliderMax
            );
            return true;
        } else if (this.scrolling2) {
            this.slider2Pos = Math.clamp((int) (mouseX - this.sliderMin) / GRID, 0, 15);
            this.slider2X = Math.clamp(
                (long) this.slider2Pos * AdvancedComparatorScreen.GRID + this.sliderMin,
                this.sliderMin,
                this.sliderMax
            );
            return true;
        } else {
            return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
        }
    }

    private boolean isInSlider(double mouseX, double mouseY, int sliderX, int sliderY) {
        return mouseX >= sliderX && mouseX < sliderX + 7 && mouseY >= sliderY && mouseY < sliderY + 11;
    }

    private enum OutputControl {
        NONE, LEFT, RIGHT, CENTER
    }
}
