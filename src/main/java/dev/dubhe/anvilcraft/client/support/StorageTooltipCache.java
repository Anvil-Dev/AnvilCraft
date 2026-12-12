package dev.dubhe.anvilcraft.client.support;

import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.api.tooltip.ItemTooltipManager;
import dev.dubhe.anvilcraft.client.rpc.StorageClientStub;
import dev.dubhe.anvilcraft.init.item.ModComponents;
import dev.dubhe.anvilcraft.inventory.tooltip.StorageTooltip;
import dev.dubhe.anvilcraft.item.property.component.StorageRef;
import dev.dubhe.anvilcraft.rpc.StorageServerStub;
import net.minecraft.client.Minecraft;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** 缓存当前连接的仓储用量，断开连接后丢弃旧请求的返回值。 */
@EventBusSubscriber(modid = AnvilCraft.MOD_ID, value = Dist.CLIENT)
public final class StorageTooltipCache {
    private static final Map<UUID, StorageServerStub.StorageUsage> STORAGE_USAGE = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> STORAGE_USAGE_TIMES = new ConcurrentHashMap<>();
    private static final Set<UUID> STORAGE_USAGE_PENDING = ConcurrentHashMap.newKeySet();
    private static final long STORAGE_USAGE_REFRESH_INTERVAL = 2000L;
    private static int storageUsageGeneration;

    private StorageTooltipCache() {
    }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        ItemTooltipManager.registerStorageTooltip(StorageTooltipCache::getStorageTooltip, StorageTooltipCache::clear);
    }

    private static Optional<TooltipComponent> getStorageTooltip(ItemStack stack) {
        @Nullable StorageRef ref = stack.get(ModComponents.STORAGE);
        if (ref == null || ref.id().isEmpty()) {
            return Optional.empty();
        }
        UUID storageId = ref.id().get();
        StorageServerStub.@Nullable StorageUsage usage = STORAGE_USAGE.get(storageId);
        if (System.currentTimeMillis() - STORAGE_USAGE_TIMES.getOrDefault(storageId, 0L) > STORAGE_USAGE_REFRESH_INTERVAL) {
            StorageTooltipCache.requestStorageUsage(storageId);
        }
        return usage == null || usage.typeLimit() < 0 ? Optional.empty()
            : Optional.of(new StorageTooltip(usage.usedTypes(), usage.typeLimit(), usage.types()));
    }

    private static void requestStorageUsage(UUID storageId) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || !STORAGE_USAGE_PENDING.add(storageId)) {
            return;
        }
        int generation = storageUsageGeneration;
        STORAGE_USAGE_TIMES.put(storageId, System.currentTimeMillis());
        StorageClientStub.loadUsage(storageId).whenCompleteAsync((usage, error) -> {
            if (generation != storageUsageGeneration) {
                return;
            }
            STORAGE_USAGE_PENDING.remove(storageId);
            if (error == null && usage != null && usage.typeLimit() >= 0) {
                STORAGE_USAGE.put(storageId, usage);
            }
        }, client);
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        clear();
    }

    private static void clear() {
        storageUsageGeneration++;
        STORAGE_USAGE.clear();
        STORAGE_USAGE_TIMES.clear();
        STORAGE_USAGE_PENDING.clear();
    }
}
