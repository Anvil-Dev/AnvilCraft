---
navigation:
  title: "§6门格海绵"
  icon: "anvilcraft:menger_sponge"
items:
  - anvilcraft:menger_sponge
---

# 门格海绵

<item id="anvilcraft:menger_sponge"/>

具有无限表面积的海绵

## 获取

- 通过[多方块合成](210_giant_anvil.md#功能)获得

<tip>
建议[量产海绵](../008_recipe/002_sponge_gemmule.md)
</tip>

## 清除流体

<row halign="center">

<item id="minecraft:bucket"/>
<item id="minecraft:cauldron"/>
<item id="anvilcraft:fish_tank"/>

</row>

- 作为方块时，接触到流体时，可以吸收并销毁半径6格及以内的任何流体，且永不饱和
- 作为物品时可以清空炼药锅内的流体 (可通过发射器自动化)

## 对储罐的增幅

<row halign="center">

<item id="anvilcraft:fluid_tank"/>
<item id="anvilcraft:large_fluid_tank"/>

</row>

- 当<ref item="anvilcraft:fluid_tank"/>位于一个3x3x3<ref item="anvilcraft:menger_sponge"/>结构中心时，其容量变为12800B。流体装满后可无限输入与输出
- <ref item="anvilcraft:large_fluid_tank"/>通常可不限种类地存储总计512B流体。当其位于一个9x9x9<ref item="anvilcraft:menger_sponge"/>结构中心时，总容量不再受限；每种流体达到12800B后会分别进入无限状态，可无限输入与输出

<warning>
- 结构被破坏时退出无限状态，但**不会清除**因此超出容量的流体
- 储罐被破坏时，只会保留原本可容纳的流体量，超出部分**全部消失**
</warning>

### 结构的判断条件

将3x3x3（也可以是9x9x9甚至更大）的空间均分为27份。保证每个面最中心的那块和正方体最中心的那块是空气，另外20个块都满足<ref item="anvilcraft:menger_sponge"/>结构。

如果是1x1x1的空间，则要求此方块为<ref item="anvilcraft:menger_sponge"/>

<info>
游戏内判定时，<ref item="anvilcraft:menger_sponge"/>结构中的空气部分可以是其他方块，但不能是<ref item="anvilcraft:menger_sponge"/>
</info>

<structure id="../../structures/menger_sponge_struct.snbt"/>
