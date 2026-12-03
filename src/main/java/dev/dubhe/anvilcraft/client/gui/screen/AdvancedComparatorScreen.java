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
        int slider1OffsetY = this.isInSlider(mouseX, mouseY, this.slider1X, this.sliderY) ? 11 : 0;
        guiGraphics.blit(SLIDER, this.slider1X, this.sliderY, 0, slider1OffsetY, 7, 11, 7, 22);
        int slider2OffsetY = this.isInSlider(mouseX, mouseY, this.slider2X, this.sliderY) ? 11 : 0;
        guiGraphics.blit(SLIDER, this.slider2X, this.sliderY, 0, slider2OffsetY, 7, 11, 7, 22);
        PoseStack pose = guiGraphics.pose();
        pose.pushPose();
        pose.scale(0.5F, 0.5F, 1);
        String pos1 = String.valueOf(this.slider1Pos);
        int width1 = this.minecraft.font.width(pos1);
        guiGraphics.drawString(this.minecraft.font, pos1, this.slider1X * 2 + 8 - width1 / 2, this.sliderY * 2 + 8, 0xFF404040, false);
        String pos2 = String.valueOf(this.slider2Pos);
        int width2 = this.minecraft.font.width(pos2);
        guiGraphics.drawString(this.minecraft.font, pos2, this.slider2X * 2 + 8 - width2 / 2, this.sliderY * 2 + 8, 0xFF404040, false);
        pose.popPose();

        int lowX = Math.min(this.slider1X, this.slider2X) + 3;
        int highX = Math.max(this.slider1X, this.slider2X) + 3;
        boolean window = this.menu.getCompareMode() == AdvancedComparatorBlockEntity.Mode.WINDOW;
        if (window) {
            this.drawWindow(guiGraphics, lowX, highX);
        } else {
            this.drawHysteresis(guiGraphics, lowX, highX);
        }
        int low = this.menu.getLowOutput();
        int high = this.menu.getHighOutput();
        OutputControl hover = this.draggingOutput != OutputControl.NONE ? this.draggingOutput : this.hitOutput(mouseX, mouseY, false);
        if (!window && high != low) {
            this.drawArrow(guiGraphics, low, hover == OutputControl.LOW);
        }
        this.drawArrow(guiGraphics, high, hover == OutputControl.HIGH || (high == low && hover != OutputControl.NONE));
    }

    private void drawWindow(GuiGraphics graphics, int lowX, int highX) {
        int bottom = this.sliderY - 1;
        int y = this.outputY(this.menu.getHighOutput());
        graphics.fill(lowX, y, lowX + 1, bottom + 1, INACTIVE_COLOR);
        graphics.fill(highX, y, highX + 1, bottom + 1, INACTIVE_COLOR);
        boolean invert = this.menu.isOutputInvert();
        if (!invert) {
            drawHorizontalGuide(graphics, this.axisX(), lowX, y, ACTIVE_COLOR);
        }
        int outside = invert ? y : bottom;
        int outsideColor = invert ? ACTIVE_COLOR : INACTIVE_COLOR;
        graphics.fill(this.axisX(), outside, lowX + 1, outside + 1, outsideColor);
        graphics.fill(highX, outside, this.leftPos + GRAPH_RIGHT, outside + 1, outsideColor);
        int inside = invert ? bottom : y;
        graphics.fill(lowX, inside, highX + 1, inside + 1, invert ? INACTIVE_COLOR : ACTIVE_COLOR);
    }

    private void drawHysteresis(GuiGraphics graphics, int lowX, int highX) {
        boolean invert = this.menu.isOutputInvert();
        int highY = this.outputY(this.menu.getHighOutput());
        int lowY = this.outputY(this.menu.getLowOutput());
        int rightY = invert ? lowY : highY;
        drawHorizontalGuide(graphics, this.axisX(), lowX, rightY, invert ? INACTIVE_COLOR : ACTIVE_COLOR);
        int bottom = this.sliderY - 1;
        drawVerticalGuide(graphics, lowX, lowY, bottom, invert ? INACTIVE_COLOR : ACTIVE_COLOR);
        drawVerticalGuide(graphics, highX, lowY, bottom, invert ? ACTIVE_COLOR : INACTIVE_COLOR);
        graphics.fill(lowX, highY, lowX + 1, lowY + 1, invert ? INACTIVE_COLOR : ACTIVE_COLOR);
        graphics.fill(highX, highY, highX + 1, lowY + 1, invert ? ACTIVE_COLOR : INACTIVE_COLOR);
        int leftY = invert ? highY : lowY;
        graphics.fill(this.axisX(), leftY, highX + 1, leftY + 1, invert ? ACTIVE_COLOR : INACTIVE_COLOR);
        graphics.fill(lowX, rightY, this.leftPos + GRAPH_RIGHT, rightY + 1, invert ? INACTIVE_COLOR : ACTIVE_COLOR);
    }

    private int axisX() {
        return this.sliderMin + 3;
    }

    private int outputY(int strength) {
        return this.sliderY - 1 - strength * GRID;
    }

    private static void drawHorizontalGuide(GuiGraphics graphics, int left, int end, int y, int color) {
        for (int x = left; x < end; x += 4) {
            graphics.fill(x, y, Math.min(x + 2, end), y + 1, color);
        }
    }

    private static void drawVerticalGuide(GuiGraphics graphics, int x, int end, int bottom, int color) {
        for (int y = bottom; y > end; y -= 4) {
            graphics.fill(x, Math.max(y - 1, end + 1), x + 1, y + 1, color);
        }
    }

    private void drawArrow(GuiGraphics graphics, int strength, boolean hover) {
        int axis = this.axisX();
        int y = this.outputY(strength);
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(axis, y - 3, 0);
        pose.mulPose(Axis.ZP.rotation((float) (Math.PI / 2)));
        graphics.blit(SLIDER, 0, 0, 0, hover ? 11 : 0, 7, 11, 7, 22);
        pose.popPose();
        pose.pushPose();
        pose.scale(0.5f, 0.5f, 1);
        String value = String.valueOf(strength);
        graphics.drawString(this.font, value, (axis - 7) * 2 - this.font.width(value) / 2, y * 2 - 3, 0xFF404040, false);
        pose.popPose();
    }

    private OutputControl hitOutput(double x, double y, boolean includeTrack) {
        int axis = this.axisX();
        if (x < axis - 11 || x >= axis || y < this.outputY(15) - 3 || y >= this.outputY(0) + 4
            || this.isInSlider(x, y, this.slider1X, this.sliderY) || this.isInSlider(x, y, this.slider2X, this.sliderY)) {
            return OutputControl.NONE;
        }
        int highY = this.outputY(this.menu.getHighOutput());
        int lowY = this.outputY(this.menu.getLowOutput());
        int handleY = highY;
        OutputControl control = OutputControl.HIGH;
        if (this.menu.getCompareMode() == AdvancedComparatorBlockEntity.Mode.HYSTERESIS) {
            if (lowY == highY) {
                control = OutputControl.BOTH;
            } else if (Math.abs(y - lowY) < Math.abs(y - highY)) {
                handleY = lowY;
                control = OutputControl.LOW;
            }
        }
        return includeTrack || (y >= handleY - 3 && y < handleY + 4) ? control : OutputControl.NONE;
    }

    private void dragOutput(double mouseY) {
        int strength = Math.clamp(Math.round((this.sliderY - 1 - mouseY + this.outputGrabOffset) / GRID), 0, 15);
        if (this.draggingOutput == OutputControl.BOTH) {
            int shared = this.menu.getHighOutput();
            if (strength == shared) {
                return;
            }
            this.draggingOutput = strength > shared ? OutputControl.HIGH : OutputControl.LOW;
        }
        if (this.draggingOutput == OutputControl.LOW) {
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
                int strength = this.draggingOutput == OutputControl.LOW ? this.menu.getLowOutput() : this.menu.getHighOutput();
                int y = this.outputY(strength);
                this.outputGrabOffset = this.hitOutput(mouseX, mouseY, false) == this.draggingOutput ? mouseY - y : 0;
                this.dragOutput(mouseY);
                return true;
            }
            boolean low = this.isInSlider(mouseX, mouseY, this.slider1X, this.sliderY);
            boolean high = this.isInSlider(mouseX, mouseY, this.slider2X, this.sliderY);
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
        NONE, LOW, HIGH, BOTH
    }
}
