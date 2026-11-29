package dev.dubhe.anvilcraft.client.gui.screen;

import dev.dubhe.anvilcraft.client.gui.component.FluidDisplayWidget;
import dev.dubhe.anvilcraft.client.gui.component.TextWidget;
import dev.dubhe.anvilcraft.client.gui.component.Texture10xButton;
import dev.dubhe.anvilcraft.constant.SharedTextures;
import dev.dubhe.anvilcraft.inventory.ExpCollectorMenu;
import dev.dubhe.anvilcraft.network.ExpCollectorSyncPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.network.PacketDistributor;

@OnlyIn(Dist.CLIENT)
public class ExpCollectorScreen extends NumberInputScreen<ExpCollectorMenu> {
    private static final ResourceLocation BACKGROUND = SharedTextures.bg("machine", "exp_collector");
    private static final String TEXTURES_PREFIX = "machine/button_";

    public ExpCollectorScreen(ExpCollectorMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
    }

    @Override
    protected void init() {
        super.init();
        // range
        var range = this.addNumber(
            this.leftPos + 57, this.topPos + 24, this.menu.getBlockEntity().getRangeRadius()
        );
        // cooldown
        var cooldown = this.addNumber(
            this.leftPos + 57, this.topPos + 38, this.menu.getBlockEntity().getCooldown()
        );
        // power cost
        this.addRenderableWidget(
            new TextWidget(
                this.leftPos + 38,
                this.topPos + 51,
                20, 8,
                this.font,
                () -> Component.literal(String.valueOf(this.menu.getBlockEntity().getInputPower()))
            )
        );
        // range - +
        this.addRenderableWidget(
            new Texture10xButton(
                this.leftPos + 43,
                this.topPos + 23,
                TEXTURES_PREFIX + "minus",
                (ignore) -> Component.literal("Reduce Item Collect Range"),
                button -> range.accept(-1)
            )
        );
        this.addRenderableWidget(
            new Texture10xButton(
                this.leftPos + 81,
                this.topPos + 23,
                TEXTURES_PREFIX + "add",
                (ignore) -> Component.literal("Add Item Collect Range"),
                button -> range.accept(1)
            )
        );
        // cooldown - +
        this.addRenderableWidget(
            new Texture10xButton(
                this.leftPos + 43,
                this.topPos + 37,
                TEXTURES_PREFIX + "minus",
                (ignore) -> Component.literal("Reduce Item Collect Cooldown"),
                button -> cooldown.accept(-1)
            )
        );
        this.addRenderableWidget(
            new Texture10xButton(
                leftPos + 81,
                topPos + 37,
                TEXTURES_PREFIX + "add",
                (ignore) -> Component.literal("Add Item Collect Cooldown"),
                button -> cooldown.accept(1)
            )
        );
        // fluid display widget
        this.addRenderableWidget(
            new FluidDisplayWidget(
                this.leftPos + 94, this.topPos + 23,
                40, 40,
                this.menu.getBlockEntity().getFluidHandler(),
                (mouseX, mouseY, button) ->
                    PacketDistributor.sendToServer(new ExpCollectorSyncPacket(this.menu.getBlockEntity().getBlockPos()))
            )
        );
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        this.renderTooltip(guiGraphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        int x = (this.width - this.imageWidth) / 2;
        int y = (this.height - this.imageHeight) / 2;
        guiGraphics.blit(BACKGROUND, x, y, 0, 0, this.imageWidth, this.imageHeight);
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        int x = (this.imageWidth - this.font.width(this.title)) / 2;
        guiGraphics.drawString(this.font, this.title, x, 2, 4210752, false);
    }
}
