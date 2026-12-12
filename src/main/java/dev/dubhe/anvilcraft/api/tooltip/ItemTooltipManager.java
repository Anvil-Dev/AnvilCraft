package dev.dubhe.anvilcraft.api.tooltip;

import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.block.entity.SmartBlockPlacerBlockEntity;
import dev.dubhe.anvilcraft.block.entity.SmartBlockPlacerBlockEntity.TargetMode;
import dev.dubhe.anvilcraft.block.power.converter.PowerConverterBigBlock;
import dev.dubhe.anvilcraft.block.power.converter.PowerConverterExtremelyBigBlock;
import dev.dubhe.anvilcraft.block.power.converter.PowerConverterMiddleBlock;
import dev.dubhe.anvilcraft.block.power.converter.PowerConverterSmallBlock;
import dev.dubhe.anvilcraft.block.power.converter.PowerConverterSuperBigBlock;
import dev.dubhe.anvilcraft.data.lang.ItemTooltipEntries;
import dev.dubhe.anvilcraft.init.block.ModBlocks;
import dev.dubhe.anvilcraft.init.item.ModItemTags;
import dev.dubhe.anvilcraft.init.item.ModItems;
import dev.dubhe.anvilcraft.util.UnitUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import org.jspecify.annotations.Nullable;

import java.util.AbstractMap;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;

/** 根据当前语言资源的普通和 Shift 提示键组装物品提示。 */
public class ItemTooltipManager {
    public static final Component SHIFT_TIP = Component.translatable(
        "tooltip.anvilcraft.press_key",
        Component.translatable("tooltip.anvilcraft.key", Component.translatable("key.keyboard.left.shift"))
            .withStyle(ChatFormatting.WHITE)
    ).withStyle(ChatFormatting.DARK_GRAY);
    private static final Map<Item, Object[]> NORMAL_ARGUMENTS = Map.of(
        ModBlocks.POWER_CONVERTER_SMALL.asItem(), new Object[]{PowerConverterSmallBlock.INPUT_TIME},
        ModBlocks.POWER_CONVERTER_MIDDLE.asItem(), new Object[]{PowerConverterMiddleBlock.INPUT_TIME},
        ModBlocks.POWER_CONVERTER_BIG.asItem(), new Object[]{PowerConverterBigBlock.INPUT_TIME},
        ModBlocks.POWER_CONVERTER_SUPER_BIG.asItem(), new Object[]{PowerConverterSuperBigBlock.INPUT_TIME},
        ModBlocks.POWER_CONVERTER_EXTREMELY_BIG.asItem(), new Object[]{PowerConverterExtremelyBigBlock.INPUT_TIME},
        ModItems.WEATHERPROOF_SPACESUIT_HELMET.get(), new Object[]{Component.translatable("effect.minecraft.night_vision")}
    );
    private static final Set<Item> VANILLA_ITEMS = Set.of(
        Items.CAMPFIRE, Items.GRINDSTONE, Items.HEAVY_WEIGHTED_PRESSURE_PLATE, Items.IRON_TRAPDOOR,
        Items.LIGHT_WEIGHTED_PRESSURE_PLATE, Items.SCAFFOLDING, Items.STONECUTTER
    );
    private static volatile Function<ItemStack, Optional<TooltipComponent>> storageTooltip = stack -> Optional.empty();

    private static volatile @Nullable Runnable clearStorageCache;

    /** 旧调用方可读取英文说明，渲染提示时不初始化这张表。 */
    public static final Map<Item, String> NEED_TOOLTIP_ITEMS = Collections.unmodifiableMap(new AbstractMap<>() {
        @Override
        public Set<Entry<Item, String>> entrySet() {
            return ItemTooltipEntries.all().entrySet();
        }

        @Override
        public boolean containsKey(@Nullable Object key) {
            return ItemTooltipEntries.all().containsKey(key);
        }

        @Override
        public @Nullable String get(@Nullable Object key) {
            return ItemTooltipEntries.all().get(key);
        }
    });

    public static Map<Item, String> getShiftMap() {
        return ItemTooltipEntries.details();
    }

    /** 仓储用量依赖当前连接，只有客户端提供查询和清理实现。 */
    public static void registerStorageTooltip(Function<ItemStack, Optional<TooltipComponent>> provider, Runnable clear) {
        storageTooltip = provider;
        clearStorageCache = clear;
    }

    public static void clearStorageTooltips() {
        @Nullable Runnable clear = clearStorageCache;
        if (clear != null) {
            clear.run();
        }
    }

    public static Optional<TooltipComponent> getStorageTooltip(ItemStack stack) {
        return storageTooltip.apply(stack);
    }

    public static void addTooltip(ItemStack stack, Consumer<Component> builder, TooltipFlag flags) {
        Item item = stack.getItem();
        Identifier id = BuiltInRegistries.ITEM.getKey(item);
        if (AnvilCraft.MOD_ID.equals(id.getNamespace()) || VANILLA_ITEMS.contains(item)) {
            addItemTooltip(item, builder, flags.hasShiftDown());
        }
        if (stack.is(ModItemTags.REINFORCED_CONCRETE)) {
            String key = "tooltip.%s.item.reinforced_concrete".formatted(id.getNamespace());
            if (!Language.getInstance().has(key)) {
                key = "tooltip.anvilcraft.item.reinforced_concrete";
            }
            builder.accept(Component.translatable(key).withStyle(ChatFormatting.GRAY));
        }
    }

    private static void addItemTooltip(Item item, Consumer<Component> builder, boolean shift) {
        Language language = Language.getInstance();
        boolean lens = item == ModBlocks.LENS.asItem();
        boolean detailed = lens || language.has(getTranslationKeyShift(item));
        if (shift && detailed) {
            if (lens) {
                builder.accept(Component.translatable("tooltip.anvilcraft.item.lens.royal").withColor(0x00FFBF));
                builder.accept(Component.translatable("tooltip.anvilcraft.item.lens.frost").withColor(0xB4F0F6));
                builder.accept(Component.translatable("tooltip.anvilcraft.item.lens.ember").withColor(0xFFAA00));
            } else {
                addShiftTooltip(builder, item);
            }
            return;
        }
        if (language.has(getTranslationKey(item))) {
            addNormalTooltip(builder, item);
        }
        if (detailed) {
            builder.accept(SHIFT_TIP);
        }
    }

    private static void addTranslatedTooltip(Consumer<Component> builder, String key, Object... arguments) {
        for (String line : Component.translatable(key, arguments).getString().split("\n")) {
            builder.accept(Component.literal(line).withStyle(ChatFormatting.GRAY));
        }
    }

    private static void addNormalTooltip(Consumer<Component> builder, Item item) {
        if (item == ModBlocks.INFINITE_COLLECTOR.asItem()) {
            int power = AnvilCraft.CONFIG.machines.infiniteCollectorBasePower;
            int diameter = 2 * AnvilCraft.CONFIG.machines.infiniteCollectorRange + 1;
            ItemTooltipManager.addTranslatedTooltip(builder, ItemTooltipManager.getTranslationKey(item),
                power, diameter, 3 * power, 8 * power, 20 * power);
            return;
        }
        ItemTooltipManager.addTranslatedTooltip(builder, ItemTooltipManager.getTranslationKey(item),
            item == ModBlocks.MASS_ENERGY_INVERTER.asItem()
                ? new Object[]{AnvilCraft.CONFIG.machines.massEnergyInverterPower}
                : ItemTooltipManager.NORMAL_ARGUMENTS.getOrDefault(item, new Object[0]));
    }

    private static void addShiftTooltip(Consumer<Component> builder, Item item) {
        if (item == ModItems.PILL_BOX.asItem()) {
            builder.accept(Component.translatable(
                ItemTooltipManager.getTranslationKeyShift(item),
                Component.keybind("key.anvilcraft.use_pill_box")
            ).withStyle(ChatFormatting.GRAY));
            return;
        }
        if (item == ModBlocks.SMART_BLOCK_PLACER.asItem()) {
            // 耗电随配置的放置间隔变化，这里按当前配置动态取值
            ItemTooltipManager.addTranslatedTooltip(builder, ItemTooltipManager.getTranslationKeyShift(item),
                UnitUtil.electricityUnit(
                    SmartBlockPlacerBlockEntity.getInputPowerFor(TargetMode.POSITION.getPower()),
                    false
                ),
                UnitUtil.electricityUnit(
                    SmartBlockPlacerBlockEntity.getInputPowerFor(TargetMode.BLUEPRINT.getPower()),
                    false
                ));
            return;
        }
        ItemTooltipManager.addTranslatedTooltip(builder, ItemTooltipManager.getTranslationKeyShift(item),
            item == ModBlocks.MASS_ENERGY_INVERTER.asItem()
                ? new Object[]{AnvilCraft.CONFIG.machines.massEnergyInverterMassPerTick}
                : new Object[0]);
    }

    public static String getTranslationKey(Item item) {
        if (item == ModBlocks.INFINITE_COLLECTOR.asItem()) {
            return "tooltip.anvilcraft.item.infinite_collector.generation";
        }
        Identifier key = BuiltInRegistries.ITEM.getKey(item);
        return "tooltip.%s.item.%s".formatted(key.getNamespace(), key.getPath());
    }

    public static String getTranslationKeyShift(Item item) {
        return ItemTooltipManager.getTranslationKey(item)
            + (item == ModBlocks.STORAGE_PORT.asItem() ? ".shift.direct_access" : ".shift");
    }
}
