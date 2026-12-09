package dev.dubhe.anvilcraft.client.hud;

import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.item.tool.AnvilHammerItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;

public final class AnvilHammerUseHUD {
    private AnvilHammerUseHUD() {
    }

    public static void render(GuiGraphicsExtractor graphics) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.gui.hud.isHidden() || minecraft.gui.screen() != null) return;
        LocalPlayer player = minecraft.player;
        if (player == null || !player.isUsingItem()) return;
        if (!(player.getUseItem().getItem() instanceof AnvilHammerItem)) return;

        float partialTick = graphics.deltaTracker().getGameTimeDeltaPartialTick(minecraft.isPaused());
        int remainingTicks = player.getUseItemRemainingTicks();
        float progress = Math.clamp(
            (AnvilCraft.CONFIG.equipment.portableAnvilUseTicks - remainingTicks + partialTick)
            / AnvilCraft.CONFIG.equipment.portableAnvilUseTicks,
            0.0F,
            1.0F
        );
        if (progress <= 0.0F) return;

        AttackIndicatorProgressHUD.render(graphics, progress);
    }
}
