package dev.dubhe.anvilcraft.integration.jei.util;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.integration.jei.recipe.BreakDropRecipe;
import dev.dubhe.anvilcraft.integration.jei.recipe.BreakDropRecipe.DropEntry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.fml.ModList;
import net.neoforged.neoforgespi.locating.IModFile;
import org.jetbrains.annotations.Nullable;

import java.io.BufferedReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class LootDropReader {
    private static final String ITEM_ENTRY = "minecraft:item";
    private static final String CHANCE = "minecraft:random_chance";
    private static final String CHANCE_WITH_FORTUNE = "anvilcraft:random_chance_with_fortune";
    private static final String MATCH_TOOL = "minecraft:match_tool";
    private static final String INVERTED = "minecraft:inverted";
    private static final String SILK_TOUCH = "minecraft:silk_touch";
    private static final String SET_COUNT = "minecraft:set_count";

    private LootDropReader() {
    }

    public static @Nullable BreakDropRecipe read(Block block) {
        var modFileInfo = ModList.get().getModFileById(AnvilCraft.MOD_ID);
        if (modFileInfo == null) return null;
        IModFile modFile = modFileInfo.getFile();
        ResourceKey<LootTable> key = block.getLootTable();
        Path path = modFile.findResource(
            "data/" + key.location().getNamespace() + "/loot_table/" + key.location().getPath() + ".json"
        );
        if (!Files.exists(path)) return null;
        try (BufferedReader reader = Files.newBufferedReader(path)) {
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
            Condition poolCondition = readConditions(pool.getAsJsonArray("conditions"));
            JsonArray entries = pool.getAsJsonArray("entries");
            if (entries == null) continue;
            for (JsonElement entryElement : entries) {
                JsonObject entry = entryElement.getAsJsonObject();
                if (!entry.has("name") || !ITEM_ENTRY.equals(entry.get("type").getAsString())) continue;
                Condition condition = poolCondition.merge(readConditions(entry.getAsJsonArray("conditions")));
                if (condition.silkTouchOnly()) {
                    silkTouch = true;
                    continue;
                }
                Item item = readItem(entry.get("name").getAsString());
                drops.add(new DropEntry(
                    new ItemStack(item, readCount(entry.getAsJsonArray("functions"))),
                    condition.chance(),
                    condition.fortune()
                ));
            }
        }
        return new Parsed(drops, silkTouch);
    }

    private static Item readItem(String name) {
        ResourceLocation id = ResourceLocation.tryParse(name);
        return id == null ? null : BuiltInRegistries.ITEM.getOptional(id).orElse(null);
    }

    private static int readCount(@Nullable JsonArray functions) {
        int count = 1;
        if (functions == null) return count;
        for (JsonElement element : functions) {
            JsonObject function = element.getAsJsonObject();
            if (!SET_COUNT.equals(function.get("function").getAsString())) continue;
            JsonElement value = function.get("count");
            if (value != null && value.isJsonPrimitive()) count = value.getAsInt();
        }
        return count;
    }

    private static Condition readConditions(@Nullable JsonArray conditions) {
        Condition result = Condition.DEFAULT;
        if (conditions == null) return result;
        for (JsonElement element : conditions) {
            JsonObject condition = element.getAsJsonObject();
            String type = condition.get("condition").getAsString();
            switch (type) {
                case CHANCE -> result = result.withChance(condition.get("chance").getAsFloat());
                case CHANCE_WITH_FORTUNE -> result = result
                    .withChance(condition.get("unenchanted_chance").getAsFloat())
                    .withFortune();
                case MATCH_TOOL -> result = result.withSilkTouch(isSilkTouch(condition));
                case INVERTED -> {
                    JsonObject term = condition.getAsJsonObject("term");
                    if (term != null && MATCH_TOOL.equals(term.get("condition").getAsString())
                        && isSilkTouch(term)) {
                        result = result.withSilkTouch(false);
                    }
                }
                default -> {
                }
            }
        }
        return result;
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
