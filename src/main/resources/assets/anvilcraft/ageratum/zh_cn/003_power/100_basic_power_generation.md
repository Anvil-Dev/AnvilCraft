---
navigation:
  title: "§2基础发电"
  icon: "anvilcraft:charge_collector"
items:
  - anvilcraft:charge_collector
  - anvilcraft:piezoelectric_crystal
---

# 基础发电

<row halign="center">
<item id="anvilcraft:charge_collector"/>
<item id="anvilcraft:piezoelectric_crystal"/>
</row>

# <ref item="anvilcraft:charge_collector"/>

<recipe id="anvilcraft:charge_collector"/>

<ref item="anvilcraft:charge_collector"/>是发电设施的核心部件

## 功能

- 根据一段时间内收集到电荷数量发电，发电功率上限为 128kW
- 工作范围: 以自己为中心5x5x5

# 电荷

以下方块行为会产生电荷：

- <ref item="minecraft:anvil"/>砸到<ref item="anvilcraft:piezoelectric_crystal"/>（一般用这个）或<ref item="anvilcraft:sugar_block"/>
- 活塞推拉紧邻<ref item="minecraft:copper_block"/>的<ref item="anvilcraft:magnet_block"/>
- <ref item="minecraft:lightning_rod"/>被雷劈。

## 压电晶体生产电荷

<row halign="center">
<recipe id="anvilcraft:piezoelectric_crystal"/>
<recipe id="anvilcraft:piezoelectric_crystal_amethyst"/>
</row>

- <ref item="anvilcraft:piezoelectric_crystal"/>被<ref item="minecraft:anvil"/>砸时，可以产生电荷
- 根据**铁砧种类**和**下落高度**不同，产生电荷量各不相同，已在下表列出
- 将<ref item="anvilcraft:piezoelectric_crystal"/>竖向堆叠，可以增加产电荷的量。下方的<ref item="anvilcraft:piezoelectric_crystal"/>产生它上方<ref item="anvilcraft:piezoelectric_crystal"/>一半的电荷量，小数向下取整。

|                     铁砧种类                     | 高度=1 | 高度=2 | 高度=3 | 高度≥4 |
|:--------------------------------------------:|:-----|:-----|:-----|:-----|
|        <ref item="minecraft:anvil"/>         | 1    | 2    | 4    | 8    |
|     <ref item="anvilcraft:royal_anvil"/>     | 1    | 2    | 4    | 8    |
|     <ref item="anvilcraft:ember_anvil"/>     | 1    | 2    | 5    | 12   |
| <ref item="anvilcraft:transcendence_anvil"/> | 2    | 5    | 15   | 60   |

|                 铁砧种类                 | 高度=1 | 高度=2 | 高度=3 | 高度=4 | 高度=5 | 高度=6 | 高度=7 | 高度≥8 |
|:------------------------------------:|:-----|:-----|:-----|:-----|:-----|:-----|:-----|:-----|
| <ref item="anvilcraft:giant_anvil"/> | 1    | 2    | 3    | 4    | 5    | 6    | 7    | 8    |

<info>
<ref item="anvilcraft:spectral_anvil"/>的下落距离固定为 2 处理，始终产生 2 个电荷
</info>

<tip>
[机器示例](../009_machine/101_piezoelectric_crystal.md)
</tip>

## 摩擦生产电荷

<structure id="../../structures/triboelectric_power.nbt"/>

- <ref item="anvilcraft:magnet_block"/>被活塞推拉时，如果紧贴着<ref item="minecraft:copper_block"/>，就会产生*电荷*
- <ref item="minecraft:copper_block"/>的锈蚀程度会影响*电荷*产量，每次移动产生的*电荷*见下表

| 种类  | <ref item="minecraft:copper_block"/> | <ref item="minecraft:exposed_copper"/> | <ref item="minecraft:weathered_copper"/> | <ref item="minecraft:oxidized_copper"/> | 任何<ref item="minecraft:waxed_copper_block"/> |
|:---:|:-------------------------------------|:---------------------------------------|:-----------------------------------------|:----------------------------------------|:---------------------------------------------|
| 电荷量 | 1/4                                  | 1/8                                    | 1/16                                     | 0                                       | 0                                            |

## 收集雷电电荷

<ref item="minecraft:lightning_rod"/>被雷劈可以产生电荷。每次产生32个电荷。~~谁会用这种方法啊~~

