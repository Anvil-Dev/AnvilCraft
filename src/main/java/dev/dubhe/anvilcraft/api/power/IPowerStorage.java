package dev.dubhe.anvilcraft.api.power;

import dev.anvilcraft.lib.v2.power.PowerNode;

/// 储电
public interface IPowerStorage extends IPowerProducer, IPowerConsumer, PowerNode.Storage {
    /// 输入电量
    ///
    /// @param power 输入值
    /// @return 无法输入的值
    @Override
    int insert(int power);

    /// 获取电量
    ///
    /// @param power 想要获取的值
    /// @return 实际获取的值
    @Override
    int extract(int power);

    /// 获取已存储的电量
    ///
    /// @return 电量值
    int getPowerAmount();

    /// 获取储电容量
    ///
    /// @return 储电容量
    int getCapacity();

    @Override
    default PowerComponentType getComponentType() {
        return PowerComponentType.STORAGE;
    }

    @Override
    default PowerComponentInfo toPowerComponentInfo() {
        return new PowerComponentInfo(
            this.getPos(),
            0,
            0,
            this.getPowerAmount(),
            this.getCapacity(),
            this.getRange(),
            this.getShape(),
            PowerComponentType.STORAGE
        );
    }
}
