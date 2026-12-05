package dev.dubhe.anvilcraft.event;

import dev.anvilcraft.lib.v2.integration.Integration;
import dev.anvilcraft.lib.v2.integration.IntegrationHook;
import dev.anvilcraft.resource.ageratum.Ageratum;
import dev.anvilcraft.resource.ageratum.client.registries.AgeratumRegistries;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.api.event.CheckIntegrationLoadedEvent;
import dev.dubhe.anvilcraft.api.event.GuideBookEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.neoforge.common.NeoForge;

@Integration("ageratum")
public class GuideEventListener {
    public static final String INDEX_FILE = "index";

    public void apply() {
        // 其他模组读取手册注册键时会创建全部注册表，而 Ageratum 1.0.0 只在客户端注册。
        // 内置版本改由公共入口注册后移除此分支。
        if (FMLLoader.getCurrent().getDist().isDedicatedServer()) {
            ModList.get().getModContainerById(Ageratum.MOD_ID)
                .filter(mod -> "1.0.0".equals(mod.getModInfo().getVersion().toString()))
                .ifPresent(mod -> AgeratumRegistries.register(IntegrationHook.getModEventBus()));
        }
        NeoForge.EVENT_BUS.register(GuideEventListener.class);
    }

    @SubscribeEvent
    public static void onHasGuide(GuideBookEvent.HasGuideBookEvent event) {
        event.hasGuideBook();
    }

    @SubscribeEvent
    public static void onHasGuide(CheckIntegrationLoadedEvent event) {
        if (event.getId().equals(AnvilCraft.MOD_ID)) {
            event.setLoaded();
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onOpenGuide(GuideBookEvent.OpenGuideBookEvent event) {
        Ageratum.openGuide(event.getPlayer(), AnvilCraft.of(GuideEventListener.INDEX_FILE));
        event.setCanceled(true);
    }
}
