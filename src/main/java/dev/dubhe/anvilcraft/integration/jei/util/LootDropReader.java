package dev.dubhe.anvilcraft.integration.jei.util;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.dubhe.anvilcraft.integration.jei.recipe.BreakDropRecipe;
import dev.dubhe.anvilcraft.integration.jei.recipe.BreakDropRecipe.DropEntry;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.LootTable;
import org.jspecify.annotations.Nullable;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class LootDropReader {
    private static final String ITEM_ENTRY = "minecraft:item";
    private static final String CHANCE = "minecraft:random_chance";
    private static final String TABLE_BONUS = "minecraft:table_bonus";
    private static final String MATCH_TOOL = "minecraft:match_tool";
    private static final String CAN_SILK_TOUCH = "minecraft:tool/can_silk_touch";
    private static final String SILK_TOUCH = "minecraft:silk_touch";
    private static final String SET_COUNT = "minecraft:set_count";

    private LootDropReader() {
    }

    public static @Nullable BreakDropRecipe read(Block block) {
        Optional<ResourceKey<LootTable>> lootTable = block.getLootTable();
        if (lootTable.isEmpty()) return null;
        Identifier tableId = lootTable.get().identifier();
        String path = "/data/" + tableId.getNamespace() + "/loot_table/" + tableId.getPath() + ".json";
        try (InputStream stream = LootDropReader.class.getResourceAsStream(path)) {
            if (stream == null) return null;
            BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
            JsonObject table = JsonParser.parseReader(reader).getAsJsonObject();
            Parsed parsed = readDrops(table);
            return new BreakDropRecipe(block, parsed.silkTouch(), parsed.drops());
        } catch (Exception exception) {
            return null;
        }
    }

    private static Parsed readDrops(JsonObject table) {
        List<DropEntry> drops = new ArrayList<>();
        boolean silkTouch = false;
        JsonArray pools = table.getAsJsonArray("pools");
        if (pools == null) return new Parsed(drops, false);
        for (JsonElement poolElement : pools) {
            JsonObject pool = poolElement.getAsJsonObject();
            Condition poolCondition = readCondition(pool.get("condition"));
            JsonArray entries = pool.getAsJsonArray("entries");
            if (entries == null) continue;
            for (JsonElement entryElement : entries) {
                JsonObject entry = entryElement.getAsJsonObject();
                if (!entry.has("name") || !ITEM_ENTRY.equals(entry.get("type").getAsString())) continue;
                Condition condition = poolCondition.merge(readCondition(entry.get("condition")));
                if (condition.silkTouchOnly()) {
                    silkTouch = true;
                    continue;
                }
                Item item = readItem(entry.get("name").getAsString());
                drops.add(new DropEntry(
                    new ItemStack(item, readCount(entry.getAsJsonObject("modifier"))),
                    condition.chance(),
                    condition.fortune()
                ));
            }
        }
        return new Parsed(drops, silkTouch);
    }

    private static Item readItem(String name) {
        Identifier id = Identifier.tryParse(name);
        if (id == null) return null;
        return BuiltInRegistries.ITEM.get(id).map(Holder.Reference::value).orElse(null);
    }

    private static int readCount(@Nullable JsonObject modifier) {
        if (modifier == null || !SET_COUNT.equals(modifier.get("type").getAsString())) {
            return 1;
        }
        JsonElement count = modifier.get("count");
        return count.isJsonPrimitive() ? count.getAsInt() : 1;
    }

    private static Condition readCondition(@Nullable JsonElement element) {
        if (element == null) {
            return Condition.DEFAULT;
        }
        if (element.isJsonPrimitive()) {
            return Condition.DEFAULT.withSilkTouch(CAN_SILK_TOUCH.equals(element.getAsString()));
        }
        JsonObject condition = element.getAsJsonObject();
        return switch (condition.get("type").getAsString()) {
            case CHANCE -> Condition.DEFAULT.withChance(condition.get("chance").getAsFloat());
            case TABLE_BONUS -> {
                Condition bonus = Condition.DEFAULT.withChance(condition.getAsJsonArray("chances").get(0).getAsFloat());
                yield "minecraft:fortune".equals(condition.get("enchantment").getAsString()) ? bonus.withFortune() : bonus;
            }
            case MATCH_TOOL -> Condition.DEFAULT.withSilkTouch(isSilkTouch(condition));
            default -> Condition.DEFAULT;
        };
    }

    private static boolean isSilkTouch(JsonObject matchTool) {
        JsonObject predicate = matchTool.getAsJsonObject("predicate");
        if (predicate == null) return false;
        JsonObject predicates = predicate.getAsJsonObject("predicates");
        if (predicates == null) return false;
        JsonArray enchantments = predicates.getAsJsonArray("minecraft:enchantments");
        if (enchantments == null) return false;
        for (JsonElement element : enchantments) {
            JsonObject enchantment = element.getAsJsonObject();
            if (enchantment.has("enchantments")
                && SILK_TOUCH.equals(enchantment.get("enchantments").getAsString())) {
                return true;
            }
        }
        return false;
    }

    private record Parsed(List<DropEntry> drops, boolean silkTouch) {
    }

    private record Condition(float chance, boolean fortune, boolean silkTouchOnly) {
        private static final Condition DEFAULT = new Condition(1.0F, false, false);

        private Condition withChance(float value) {
            return new Condition(this.chance * value, this.fortune, this.silkTouchOnly);
        }

        private Condition withFortune() {
            return new Condition(this.chance, true, this.silkTouchOnly);
        }

        private Condition withSilkTouch(boolean value) {
            return new Condition(this.chance, this.fortune, value);
        }

        private Condition merge(Condition other) {
            return new Condition(
                this.chance * other.chance,
                this.fortune || other.fortune,
                this.silkTouchOnly || other.silkTouchOnly
            );
        }
    }
}
