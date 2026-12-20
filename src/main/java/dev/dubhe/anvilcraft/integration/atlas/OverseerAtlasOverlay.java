package dev.dubhe.anvilcraft.integration.atlas;

import dev.dubhe.anvilcraft.client.overseer.OverseerMapData;
import dev.dubhe.map.api.territory.AtlasTerritory;
import dev.dubhe.map.api.territory.TerritoryOverlayApi;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * 同步监督者加载区块至袖里舆图客户端覆层注册表，仅移除本类注册的覆层 ID。
 */
public final class OverseerAtlasOverlay {
    private static final Map<ResourceKey<Level>, Set<String>> REGISTERED_IDS = new HashMap<>();

    private OverseerAtlasOverlay() {
    }

    public static void syncDimension(ResourceKey<Level> dimension) {
        TerritoryOverlayApi api = AtlasTerritory.client();
        Map<Integer, Set<ChunkPos>> grouped = OverseerMapData.chunksByFlags(dimension);
        Set<String> previousIds = REGISTERED_IDS.getOrDefault(dimension, Set.of());
        Set<String> nextIds = new HashSet<>();
        grouped.forEach((flags, chunks) -> {
            if (chunks.isEmpty()) {
                return;
            }
            OverseerAtlasTerritory territory = OverseerAtlasTerritory.of(dimension, flags, chunks);
            nextIds.add(territory.territoryId());
            api.upsertTerritory(territory);
        });
        for (String oldId : previousIds) {
            if (!nextIds.contains(oldId)) {
                api.removeTerritory(oldId);
            }
        }
        if (nextIds.isEmpty()) {
            REGISTERED_IDS.remove(dimension);
        } else {
            REGISTERED_IDS.put(dimension, nextIds);
        }
    }

    public static void syncAll(Set<ResourceKey<Level>> activeDimensions) {
        Set<ResourceKey<Level>> dimensions = new HashSet<>(REGISTERED_IDS.keySet());
        dimensions.addAll(activeDimensions);
        for (ResourceKey<Level> dimension : dimensions) {
            syncDimension(dimension);
        }
    }

    public static void clear() {
        TerritoryOverlayApi api = AtlasTerritory.client();
        for (Set<String> ids : REGISTERED_IDS.values()) {
            for (String id : ids) {
                api.removeTerritory(id);
            }
        }
        REGISTERED_IDS.clear();
    }
}
