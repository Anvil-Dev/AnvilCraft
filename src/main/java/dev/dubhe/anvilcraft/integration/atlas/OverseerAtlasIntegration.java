package dev.dubhe.anvilcraft.integration.atlas;

import dev.anvilcraft.lib.v2.integration.Integration;
import dev.anvilcraft.lib.v2.integration.IntegrationType;
import dev.dubhe.anvilcraft.client.overseer.OverseerMapData;
import dev.dubhe.anvilcraft.client.overseer.OverseerMapStyle;
import dev.dubhe.map.api.map.MinimapInfoLinesEvent;
import dev.dubhe.map.api.map.WorldMapContextMenuEvent;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.common.NeoForge;

/**
 * 袖里舆图客户端可选集成，通过公开事件接入世界地图右键显隐开关与小地图信息栏提示。
 */
@Integration(value = "aleeve_atlas", type = IntegrationType.CLIENT)
public class OverseerAtlasIntegration {
    public void applyClient() {
        NeoForge.EVENT_BUS.addListener(this::onWorldMapContextMenu);
        NeoForge.EVENT_BUS.addListener(this::onMinimapInfoLines);
    }

    private void onWorldMapContextMenu(WorldMapContextMenuEvent event) {
        boolean visible = OverseerMapData.isVisible();
        int chunkX = event.chunkPos().x();
        int chunkZ = event.chunkPos().z();
        if (visible && OverseerMapData.flags(event.dimension(), chunkX, chunkZ) < 0) {
            return;
        }
        String key = visible ? "map.anvilcraft.overseer.hide" : "map.anvilcraft.overseer.show";
        event.addAction(Component.translatable(key), () -> OverseerMapData.setVisible(!visible));
    }

    private void onMinimapInfoLines(MinimapInfoLinesEvent event) {
        int chunkX = event.chunkPos().x();
        int chunkZ = event.chunkPos().z();
        if (OverseerMapData.flags(event.dimension(), chunkX, chunkZ) < 0) {
            return;
        }
        event.addLines(OverseerMapStyle.tooltipLines(event.dimension(), chunkX, chunkZ, event.maxWidth()));
    }
}
