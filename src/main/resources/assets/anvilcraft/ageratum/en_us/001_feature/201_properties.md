---
navigation:
  title: "§6Properties"
  icon: "minecraft:enchanted_book"
---

# Properties

This page showcases all currently available special tool properties and their effects

# Reforging

- Comes from [Ember Metal Tools](../002_material/211_ember_metal.md)
- Tools can recover durability in high temperatures

| Block (Fluid) | Durability restored/gt |
|--------|----------|
| Fire      | 2        |
| Soul Fire    | 5        |
| Lava     | 10       |
| Lava Cauldron  | 10       |

# Merciless

- Comes from [Frost Metal Tools](../002_material/202_frost_metal.md)
- Weapons and tools with **Merciless** will have all enchantments disabled
- The levels of disabled enchantments are converted into attack damage and mining speed
  - Attack Damage: 2*√n + n/3
  - Mining Speed: n

# Multiphase

- Tools with this property will have two "phases"  
- Each phase stores its own name and enchantments, which do not conflict  
- You can switch between phases by pressing <key id="key.anvilcraft.switch_tool_mode"/>

<info>
## Multiple Wheels
For tools such as the <ref item="anvilcraft:transcendence_resonator"/> that have both a phase wheel and a tool mode wheel, scroll the mouse wheel to switch which wheel is selected
</info>

# Eternal

- Comes from [Transcendium Tools](../002_material/312_transcendium.md)
- Tools no longer consume durability, always remaining at full durability (also gains the vanilla Unbreakable tag as a safety measure)
- Tools are immune to fire, explosions, and cactus damage; will not fall into the void; slowly float upward in areas at 5 blocks bottommost of the world
- Tools dropped on the ground will never despawn over time

# Providence

- Comes from [Transcendium Tools](../002_material/312_transcendium.md)
- When a tool with **Providence** triggers an allowlisted enchantment, it has a 25% chance to trigger it again by default. That includes a 20% chance of one extra trigger and a 5% chance of two extra triggers, for up to three in total.
  - Currently supported enchantments: Fortune, Looting, Beheading, Thorns, Luck of the Sea, Disintegration
