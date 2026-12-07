---
navigation:
  title: "Overseer"
  icon: "anvilcraft:overseer"
items:
  - anvilcraft:overseer
---

# Overseer
<recipe id="anvilcraft:overseer"/>

# Function

- When players leave their base, chunk unloading can easily cause machines to break
- <ref item="anvilcraft:overseer"/> can maintain chunk loading within a certain range
- Build a beacon-like base underneath it to activate the overseer
- Beacon base blocks such as blocks of iron and gold can activate the overseer, but they only activate it and cannot load chunks
- Replace them with advanced metal blocks such as royal steel and frost metal to make the base load chunks
- The chunk the overseer is in is always loaded. Using it as the origin, the blocks on the top layer of the base decide the loading behavior of the chunk at the matching relative position


|             Block type | Loading behavior                                                  |
|-----------------------:|:------------------------------------------------------------------|
|            Royal Steel | Generates *random ticks*                                          |
|            Frost Metal | No *random ticks*                                                 |
| Ember Metal, Netherite | Generates *random ticks*, allows *fire spread*                    |
|      Multiphase Matter | No *random ticks*, allows *fire spread*                           |
|           Transcendium | No *random ticks*, allows *natural spawning and spawner spawning* |

<structure id="../../structures/overseer.nbt"/>
