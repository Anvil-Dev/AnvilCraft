package dev.dubhe.anvilcraft.api.heat.collector;

import dev.anvilcraft.lib.v2.heat.HeatCollection;

/**
 * 热能收集器接口，用于统一处理热能收集逻辑。
 */
public interface IHeatCollector extends HeatCollection.Collector {
    boolean isCollectorWorking();
}
