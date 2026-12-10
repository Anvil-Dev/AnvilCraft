---
navigation:
  title: "§2建筑杖"
  icon: "anvilcraft:building_rod"
items:
  - anvilcraft:building_rod
---

# 建筑杖

<recipe id="anvilcraft:building_rod"/>

- 可通过<ref item="anvilcraft:capacitor"/>或<ref item="anvilcraft:charger"/>充能，最多存储 8 MFE
- 随身携带时，无论是否拥有能量，使玩家的方块和实体触及距离均 +3

# 填充模式

<row halign="center">

<item id="anvilcraft:building_rod"/>
<item id="minecraft:dirt"/>

</row>

一只手持有<ref item="anvilcraft:building_rod"/>，另一只手持有*方块*时启用

- 按下右键确认第一个位置；继续按住右键并在另一位置松开以确认第二个位置，然后尝试用另一只手中的方块填充所选长方体区域
- 每放置一个方块消耗 100 FE，最多放置 4,096 个方块

<info>
选择第二个位置时，按住 Ctrl 可固定投影距离，在空中选择位置
</info>

<info>
放置水等无限流体时，一次最多只会消耗两桶水
</info>

## 放置特性

- 自动使用玩家物品栏和携带的容器中的物品和流体
- 材料不足时会取消放置，不会只放置一部分
- 单次最多放置 4,096 个方块

# 蓝图模式

<row halign="center">

<item id="anvilcraft:building_rod"/>
<item id="anvilcraft:structure_disk"/>

</row>

一只手持有<ref item="anvilcraft:building_rod"/>，另一只手持有**已录入结构的**<ref item="anvilcraft:structure_disk"/>时启用

- 材料不足时会取消放置，不会只放置一部分；但按住 Shift 放置时，可以只放置材料充足的部分

<info>
蓝图缺少材料时，若随身携带书，会在书中生成材料列表
</info>

<info>
如果不喜欢按键调整，可以在设置（config）里设为滚轮调整
</info>


# 额外特性

<tip>
填充大量方块时，即使电量不足以填充所有方块，也会完成本次填充。这是正常现象，不是 bug
</tip>

<tip>
按 Ctrl+Z 可撤回上一次放置
</tip>
