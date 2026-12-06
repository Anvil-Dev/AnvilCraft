package dev.dubhe.anvilcraft.building;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.regex.Pattern;

/** 在查询注册表前转换原版改名的条目，保留蓝图原文供缓存和导出使用。 */
final class BlueprintVanillaIds {
    private static final List<String> ATTRIBUTE_PREFIXES = List.of("generic.", "player.", "zombie.");
    private static final Pattern BOAT = Pattern.compile(
        "(oak|spruce|birch|jungle|acacia|dark_oak|mangrove|cherry|bamboo)(_chest)?_(boat|raft)"
    );

    private BlueprintVanillaIds() {
    }

    private static String vanillaPath(String id) {
        return id.startsWith("minecraft:") ? id.substring("minecraft:".length()) : id;
    }

    static String blockOrItem(String id) {
        return id.equals("minecraft:iron_chain") || id.equals("iron_chain") ? "minecraft:chain" : id;
    }

    static CompoundTag blockState(CompoundTag state) {
        String id = state.getString("Name");
        String target = blockOrItem(id);
        if (id.equals(target)) {
            return state;
        }
        CompoundTag copy = state.copy();
        copy.putString("Name", target);
        return copy;
    }

    static CompoundTag blockEntity(CompoundTag tag) {
        CompoundTag copy = tag.copy();
        convertContents(copy);
        return copy;
    }

    static CompoundTag entity(CompoundTag tag) {
        CompoundTag copy = tag.copy();
        convertEntityType(copy);
        convertContents(copy);
        return copy;
    }

    private static void convertEntityType(CompoundTag tag) {
        String id = vanillaPath(tag.getString("id"));
        var boat = BOAT.matcher(id);
        if (boat.matches() && boat.group(1).equals("bamboo") == boat.group(3).equals("raft")) {
            tag.putString("id", boat.group(2) == null ? "minecraft:boat" : "minecraft:chest_boat");
            tag.putString("Type", boat.group(1));
        } else if (id.equals("splash_potion") || id.equals("lingering_potion")) {
            CompoundTag item = tag.getCompound("Item");
            item.putString("id", "minecraft:" + id);
            tag.put("Item", item);
            tag.putString("id", "minecraft:potion");
        }
    }

    private static void convertContents(CompoundTag tag) {
        for (String key : tag.getAllKeys()) {
            // 自定义数据和文本中的同名字段不表示注册表条目。
            if (key.equals("minecraft:custom_data") || key.equals("minecraft:custom_name")
                || key.equals("minecraft:item_name") || key.equals("minecraft:lore") || key.equals("CustomName")) {
                continue;
            }
            convertNested(key, tag.get(key));
        }
    }

    private static void convertNested(String key, @Nullable Tag value) {
        if (value instanceof ListTag list) {
            for (Tag element : list) {
                convertNested(key, element);
            }
        } else if (value instanceof CompoundTag tag) {
            // 运输船和投掷药水的实体与物品可能同名，只有实体字段需要拆分或合并类型。
            switch (key) {
                case "Passengers", "entity", "minecraft:entity_data" -> convertEntityType(tag);
                case "attributes" -> {
                    convertAttribute(tag, "id");
                    return;
                }
                case "components" -> convertComponents(tag);
                case "Item", "item", "Items", "minecraft:container", "minecraft:bundle_contents",
                     "minecraft:charged_projectiles", "minecraft:use_remainder" -> renameChain(tag, "id");
                case "minecraft:attribute_modifiers", "minecraft:can_break", "minecraft:can_place_on", "minecraft:tool" -> {
                    return;
                }
                default -> {
                    if (tag.contains("count") || tag.contains("Count") || tag.contains("Slot") || tag.contains("components")) {
                        renameChain(tag, "id");
                    }
                    if (tag.contains("Properties") || key.endsWith("State") || key.endsWith("_state")) {
                        renameChain(tag, "Name");
                    }
                }
            }
            convertContents(tag);
        }
    }

    private static void convertComponents(CompoundTag components) {
        if (components.get("minecraft:tool") instanceof CompoundTag tool) {
            convertRules(tool.get("rules"));
        }
        for (String key : List.of("minecraft:can_break", "minecraft:can_place_on")) {
            convertRules(componentEntries(components, key, "predicates"));
        }
        if (componentEntries(components, "minecraft:attribute_modifiers", "modifiers") instanceof ListTag modifiers) {
            for (Tag entry : modifiers) {
                if (entry instanceof CompoundTag modifier) {
                    convertAttribute(modifier, "type");
                }
            }
        }
    }

    private static void convertRules(@Nullable Tag rules) {
        if (rules instanceof ListTag list) {
            for (Tag entry : list) {
                convertRules(entry);
            }
        } else if (rules instanceof CompoundTag rule) {
            if (rule.get("blocks") instanceof ListTag blocks) {
                for (int i = 0; i < blocks.size(); i++) {
                    String name = blocks.getString(i);
                    String target = blockOrItem(name);
                    if (!target.equals(name)) {
                        blocks.set(i, StringTag.valueOf(target));
                    }
                }
            } else {
                renameChain(rule, "blocks");
            }
        }
    }

    // 1.21 将显示选项与条目列表封装在同一组件中，26.1 使用独立的 tooltip_display。
    private static @Nullable Tag componentEntries(CompoundTag components, String key, String field) {
        Tag value = components.get(key);
        if (value == null) {
            return null;
        }
        if (value instanceof CompoundTag wrapped && wrapped.contains(field)) {
            return wrapped.get(field);
        }
        CompoundTag tooltip = components.getCompound("minecraft:tooltip_display");
        ListTag hidden = tooltip.getList("hidden_components", Tag.TAG_STRING);
        boolean hide = hidden.remove(StringTag.valueOf(key));
        if (hide && hidden.isEmpty()) {
            if (tooltip.getBoolean("hide_tooltip")) {
                components.put("minecraft:hide_tooltip", new CompoundTag());
            }
            components.remove("minecraft:tooltip_display");
        }
        if (hide || value instanceof ListTag && field.equals("predicates")) {
            CompoundTag wrapped = new CompoundTag();
            if (value instanceof CompoundTag predicate) {
                ListTag list = new ListTag();
                list.add(predicate);
                wrapped.put(field, list);
            } else {
                wrapped.put(field, value);
            }
            wrapped.putBoolean("show_in_tooltip", !hide);
            components.put(key, wrapped);
        }
        return value;
    }

    private static void renameChain(CompoundTag tag, String key) {
        String id = tag.getString(key);
        String target = blockOrItem(id);
        if (!id.equals(target)) {
            tag.putString(key, target);
        }
    }

    private static void convertAttribute(CompoundTag tag, String key) {
        ResourceLocation id = ResourceLocation.tryParse(tag.getString(key));
        if (id == null || !id.getNamespace().equals("minecraft") || BuiltInRegistries.ATTRIBUTE.containsKey(id)) {
            return;
        }
        for (String prefix : ATTRIBUTE_PREFIXES) {
            ResourceLocation target = ResourceLocation.withDefaultNamespace(prefix + id.getPath());
            if (BuiltInRegistries.ATTRIBUTE.containsKey(target)) {
                tag.putString(key, target.toString());
                return;
            }
        }
    }
}
