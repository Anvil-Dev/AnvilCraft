package dev.dubhe.anvilcraft.client.gui.component;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.List;

public class TriStateButton extends Button {
    private Identifier texture;
    private final int textureWidth;
    private final int textureHeight;
    private final int texYDiff;
    private List<Component> tooltips;
    private boolean selected;

    public TriStateButton(
        int x,
        int y,
        int width,
        int height,
        Identifier texture,
        int textureWidth,
        int textureHeight,
        OnPress onPress,
        List<Component> tooltips
    ) {
        super(x, y, width, height, Component.empty(), onPress, Button.DEFAULT_NARRATION);
        this.texture = texture;
        this.textureWidth = textureWidth;
        this.textureHeight = textureHeight;
        this.texYDiff = textureHeight / 3;
        this.tooltips = tooltips;
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
    }

    public boolean isSelected() {
        return this.selected;
    }

    public void setTooltips(List<Component> tooltips) {
        this.tooltips = tooltips;
    }

    public List<Component> getTooltips() {
        return this.tooltips;
    }

    public void setTexture(Identifier texture) {
        this.texture = texture;
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor graphics) {
        if (!this.visible) return;
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        this.isHovered = this.isMouseOver(mouseX, mouseY);
        int offsetV = 0;
        if (this.selected) {
            offsetV = this.texYDiff * 2;
        } else if (this.isHovered) {
            offsetV = this.texYDiff;
        }
        graphics.blit(
            GuiPipeline.TEXTURED,
            this.texture,
            this.getX(),
            this.getY(),
            0,
            offsetV,
            this.width,
            this.height,
            this.textureWidth,
            this.textureHeight
        );
        if (this.isHovered && !this.tooltips.isEmpty()) {
            graphics.setTooltipForNextFrame(
                this.tooltips.stream().map(Component::getVisualOrderText).toList(),
                mouseX,
                mouseY
            );
        }
    }
}
