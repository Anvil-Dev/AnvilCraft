package dev.dubhe.anvilcraft.integration.atlas;

import dev.dubhe.anvilcraft.client.overseer.OverseerMapStyle;
import dev.dubhe.map.api.territory.BorderStyle;
import dev.dubhe.map.api.territory.TerritoryGroup;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Set;

/**
 * 监督者区块加载范围在袖里舆图上的覆层数据对象；关闭领地标签、进出提示与坐标栏展示。
 */
public record OverseerAtlasTerritory(
    String territoryId,
    ResourceKey<Level> dimension,
    Set<ChunkPos> chunks,
    Component displayName,
    int themeColorRgb,
    float fillOpacity,
    BorderStyle borderStyle,
    List<Component> tooltip
) implements TerritoryGroup {
    private static final float FILL_OPACITY = 0x55 / 255f;
    private static final int BORDER_ALPHA = 0xDD << 24;
    private static final int Z_ORDER = 10;

    public static OverseerAtlasTerritory of(ResourceKey<Level> dimension, int flags, Set<ChunkPos> chunks) {
        int rgb = OverseerMapStyle.color(flags) & 0xFFFFFF;
        String id = "anvilcraft:overseer/" + dimension.identifier() + "/" + flags;
        return new OverseerAtlasTerritory(
            id,
            dimension,
            Set.copyOf(chunks),
            Component.translatable("map.anvilcraft.overseer.loaded"),
            rgb,
            FILL_OPACITY,
            new BorderStyle(BORDER_ALPHA | rgb, 1f, false),
            List.of(OverseerMapStyle.tooltip(flags))
        );
    }

    @Override
    public int zOrder() {
        return Z_ORDER;
    }

    @Override
    public boolean showMapLabel() {
        return false;
    }

    @Override
    public boolean notifyBoundaryCrossing() {
        return false;
    }

    @Override
    public boolean showInLocationBar() {
        return false;
    }

    @Override
    public boolean showDisplayNameInTooltip() {
        return false;
    }
}
