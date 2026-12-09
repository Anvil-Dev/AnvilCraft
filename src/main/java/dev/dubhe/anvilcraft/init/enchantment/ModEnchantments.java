package dev.dubhe.anvilcraft.init.enchantment;

import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.enchantment.FellingEffect;
import dev.dubhe.anvilcraft.enchantment.HarvestLeftClickEffect;
import dev.dubhe.anvilcraft.enchantment.HarvestRightClickEffect;
import dev.dubhe.anvilcraft.enchantment.InRangeModifyEffect;
import dev.dubhe.anvilcraft.init.item.ModItemTags;
import net.minecraft.advancements.predicates.ItemPredicate;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.LevelBasedValue;
import net.minecraft.world.item.enchantment.effects.AllOf;
import net.minecraft.world.item.enchantment.effects.MultiplyValue;
import net.minecraft.world.item.enchantment.effects.SetValue;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.predicates.MatchTool;

public class ModEnchantments {

    public static final ResourceKey<Enchantment> FELLING_KEY = ModEnchantments.key("felling");
    public static final ResourceKey<Enchantment> HARVEST_KEY = ModEnchantments.key("harvest");
    public static final ResourceKey<Enchantment> BEHEADING_KEY = ModEnchantments.key("beheading");
    public static final ResourceKey<Enchantment> SMELTING_KEY = ModEnchantments.key("smelting");
    public static final ResourceKey<Enchantment> DISINTEGRATION_KEY = ModEnchantments.key("disintegration");

    public static ResourceKey<Enchantment> key(String name) {
        return ResourceKey.create(Registries.ENCHANTMENT, AnvilCraft.of(name));
    }

    public static void bootstrap(BootstrapContext<Enchantment> context) {
        HolderGetter<DamageType> damageTypeHolderGetter = context.lookup(Registries.DAMAGE_TYPE);
        HolderGetter<Enchantment> enchantmentHolderGetter = context.lookup(Registries.ENCHANTMENT);
        HolderGetter<Item> itemHolderGetter = context.lookup(Registries.ITEM);
        HolderGetter<Block> blockHolderGetter = context.lookup(Registries.BLOCK);
        ModEnchantments.register(
            context,
            ModEnchantments.FELLING_KEY,
            Enchantment.enchantment(
                Enchantment.definition(
                    itemHolderGetter.getOrThrow(ItemTags.AXES),
                    5,
                    3,
                    Enchantment.dynamicCost(1, 10),
                    Enchantment.dynamicCost(15, 10),
                    2,
                    EquipmentSlotGroup.MAINHAND
                )
            ).withEffect(
                ModEnchantmentEffectComponents.POST_BREAK_BLOCK,
                new FellingEffect(5),
                MatchTool.toolMatches(
                    ItemPredicate.Builder.item()
                        .of(itemHolderGetter, ItemTags.AXES)
                )
            )
        );
        ModEnchantments.register(
            context,
            ModEnchantments.HARVEST_KEY,
            Enchantment.enchantment(
                Enchantment.definition(
                    itemHolderGetter.getOrThrow(ItemTags.HOES),
                    5,
                    3,
                    Enchantment.dynamicCost(1, 10),
                    Enchantment.dynamicCost(15, 10),
                    2,
                    EquipmentSlotGroup.MAINHAND
                )
            ).withEffect(
                ModEnchantmentEffectComponents.USE_ON_BLOCK,
                new HarvestRightClickEffect(5),
                MatchTool.toolMatches(ItemPredicate.Builder.item().of(itemHolderGetter, ItemTags.HOES))
            ).withEffect(
                ModEnchantmentEffectComponents.POST_BREAK_BLOCK,
                new HarvestLeftClickEffect(5),
                MatchTool.toolMatches(ItemPredicate.Builder.item().of(itemHolderGetter, ItemTags.HOES))
            )
        );
        ModEnchantments.register(
            context,
            ModEnchantments.BEHEADING_KEY,
            Enchantment.enchantment(
                Enchantment.definition(
                    itemHolderGetter.getOrThrow(ModItemTags.SWORD_ENCHANTABLE),
                    5,
                    3,
                    Enchantment.dynamicCost(1, 10),
                    Enchantment.dynamicCost(15, 10),
                    2,
                    EquipmentSlotGroup.MAINHAND
                )
            )
        );
        ModEnchantments.register(
            context,
            ModEnchantments.SMELTING_KEY,
            Enchantment.enchantment(
                Enchantment.definition(
                    itemHolderGetter.getOrThrow(ModItemTags.SMELTING_SUPPORTED),
                    5,
                    5,
                    Enchantment.dynamicCost(1, 10),
                    Enchantment.dynamicCost(15, 10),
                    2,
                    EquipmentSlotGroup.MAINHAND
                )
            )
        );
        ModEnchantments.register(
            context,
            ModEnchantments.DISINTEGRATION_KEY,
            Enchantment.enchantment(
                Enchantment.definition(
                    itemHolderGetter.getOrThrow(ModItemTags.DISINTEGRATION_SUPPORTED),
                    5,
                    1,
                    Enchantment.constantCost(1),
                    Enchantment.constantCost(15),
                    2,
                    EquipmentSlotGroup.MAINHAND
                )
            ).withEffect(
                EnchantmentEffectComponents.BLOCK_EXPERIENCE,
                AllOf.valueEffects(
                    InRangeModifyEffect.min(1, new MultiplyValue(new LevelBasedValue.Constant(4))),
                    InRangeModifyEffect.max(0, new SetValue(new LevelBasedValue.Constant(1)))
                )
            ).withEffect(
                EnchantmentEffectComponents.MOB_EXPERIENCE,
                AllOf.valueEffects(
                    InRangeModifyEffect.min(1, new MultiplyValue(new LevelBasedValue.Constant(4))),
                    InRangeModifyEffect.max(0, new SetValue(new LevelBasedValue.Constant(1)))
                )
            )
        );
    }

    public static void register(
        BootstrapContext<Enchantment> context, ResourceKey<Enchantment> key, Enchantment.Builder builder) {
        context.register(key, builder.build(key.identifier()));
    }
}
