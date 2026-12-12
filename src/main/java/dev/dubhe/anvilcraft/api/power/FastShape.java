package dev.dubhe.anvilcraft.api.power;

import dev.anvilcraft.lib.v2.power.PowerArea;
import net.minecraft.world.phys.AABB;

import java.util.List;

/** 保留原有电网覆盖范围的构造器和工厂入口。 */
public class FastShape extends PowerArea {
    public FastShape(List<AABB> shapes) {
        super(shapes);
    }

    public static FastShape create(List<AABB> shapes) {
        return new FastShape(shapes);
    }
}
