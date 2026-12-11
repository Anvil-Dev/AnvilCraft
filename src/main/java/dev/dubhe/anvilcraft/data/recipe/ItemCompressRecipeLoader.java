package dev.dubhe.anvilcraft.data.recipe;

import dev.anvilcraft.lib.v2.recipe.data.advancement.predicate.item.NotPredicate;
import dev.anvilcraft.lib.v2.recipe.init.LibDataComponentPredicates;
import dev.anvilcraft.lib.v2.recipe.outcome.ProduceExplosion;
import dev.anvilcraft.lib.v2.recipe.outcome.SpawnItem;
import dev.anvilcraft.lib.v2.registrum.providers.generators.RegistrumRecipeProvider;
import dev.anvilcraft.lib.v2.util.predicate.ItemIngredientPredicate;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.init.block.ModBlocks;
import dev.dubhe.anvilcraft.init.item.ModDataComponentPredicates;
import dev.dubhe.anvilcraft.init.item.ModFoodItems;
import dev.dubhe.anvilcraft.init.item.ModItemTags;
import dev.dubhe.anvilcraft.init.item.ModItems;
import dev.dubhe.anvilcraft.init.recipe.ModRecipeTriggers;
import dev.dubhe.anvilcraft.item.property.predicate.ItemSavedEntityPredicate;
import dev.dubhe.anvilcraft.recipe.anvil.builder.ExtendInWorldRecipeBuilder;
import dev.dubhe.anvilcraft.recipe.anvil.wrap.ItemCompressRecipe;
import dev.dubhe.anvilcraft.recipe.transform.NumericTagValuePredicate;
import net.minecraft.advancements.predicates.DataComponentMatchers;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.component.DataComponentExactPredicate;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.providers.number.floats.ConstantValue;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;

import java.util.Map;

public class ItemCompressRecipeLoader {
    public static void init(RegistrumRecipeProvider provider) {
        HolderGetter<Item> items = provider.getItems();
        ItemCompressRecipe.builder()
            .requires(items, Tags.Items.BONES, 3)
            .result(Items.BONE_BLOCK)
            .save(provider);

        ItemCompressRecipe.builder()
            .requires(items, ModItemTags.CREAM, 4)
            .requires(Items.SUGAR)
            .result(ModBlocks.CREAM_BLOCK)
            .priority(12)
            .save(provider);

        ItemCompressRecipe.builder()
            .requires(items, ModItemTags.CREAM, 4)
            .requires(Items.SUGAR)
            .requires(items, Tags.Items.FOODS_BERRY)
            .result(ModBlocks.BERRY_CREAM_BLOCK)
            .priority(13)
            .save(provider);

        ItemCompressRecipe.builder()
            .requires(items, ModItemTags.CREAM, 4)
            .requires(Items.SUGAR)
            .requires(ModFoodItems.CHOCOLATE)
            .result(ModBlocks.CHOCOLATE_CREAM_BLOCK)
            .priority(13)
            .save(provider);

        ItemCompressRecipe.builder()
            .requires(items, ModItemTags.CREAM, 4)
            .requires(Items.SUGAR)
            .requires(Items.AZALEA_LEAVES)
            .result(ModBlocks.MATCHA_CREAM_BLOCK)
            .priority(13)
            .save(provider);

        ItemCompressRecipe.builder()
            .requires(items, Tags.Items.FOODS_COOKIE, 9)
            .result(ModBlocks.COOKIE_BLOCK)
            .save(provider);

        ItemCompressRecipe.builder()
            .requires(Items.BAMBOO, 9)
            .result(Items.BAMBOO_BLOCK)
            .save(provider);

        ItemCompressRecipe.builder()
            .requires(items, Tags.BlockItems.STORAGE_BLOCKS_COPPER.item(), 2)
            .requires(
                ItemIngredientPredicate
                    .of(ModBlocks.RESIN_BLOCK.asItem())
                    .hasComponents(new DataComponentMatchers(
                        DataComponentExactPredicate.builder().build(),
                        Map.of(
                            ModDataComponentPredicates.SAVED_ENTITY.get(),
                            ItemSavedEntityPredicate.of(EntityTypes.CREEPER),
                            LibDataComponentPredicates.NOT.get(),
                            NotPredicate.of(
                                ModDataComponentPredicates.SAVED_ENTITY.get(),
                                ItemSavedEntityPredicate.of(EntityTypes.CREEPER)
                                    .predicate(
                                        b ->
                                            b.compare(NumericTagValuePredicate.ValueFunction.GREATER_OR_EQUAL)
                                                .lhs("powered")
                                                .rhs(1)
                                    )
                            )
                        )
                    ))
                    .build()
            )
            .result(ModItems.SUPER_CAPACITOR_EMPTY)
            .save(provider);

        ExtendInWorldRecipeBuilder.extendCompatible(ModRecipeTriggers.ON_ANVIL_FALL_ON)
            .hasItemIngredient(builder -> builder
                .of(items, Tags.BlockItems.STORAGE_BLOCKS_COPPER.item())
                .count(2)
                .offset(0.0, -0.375, 0.0)
                .range(0.75, 0.75, 0.75)
            )
            .hasItemIngredient(builder -> builder
                .of(ModBlocks.RESIN_BLOCK.asItem())
                .has(new DataComponentMatchers(
                    DataComponentExactPredicate.builder().build(),
                    Map.of(
                        ModDataComponentPredicates.SAVED_ENTITY.get(),
                        ItemSavedEntityPredicate.of(EntityTypes.CREEPER)
                            .predicate(
                                b ->
                                    b.compare(NumericTagValuePredicate.ValueFunction.GREATER_OR_EQUAL)
                                        .lhs("powered")
                                        .rhs(1)
                            )
                    )
                ))
                .offset(0.0, -0.375, 0.0)
                .range(0.75, 0.75, 0.75)
            )
            .hasCauldron(0, -1, 0)
            .chooseOne(builder -> builder
                .choice(
                    new ProduceExplosion(
                        new Vec3(0.0, -0.75, 0.0),
                        1F,
                        true,
                        Level.ExplosionInteraction.BLOCK,
                        // 同权重二选一已经包含50%概率了，这里的概率要填1.0
                        new ConstantValue(1F)
                    ),
                    0.5F
                )
                .choice(
                    SpawnItem.builder()
                        .item(new ItemStackTemplate(ModItems.SUPER_CAPACITOR))
                        .offset(new Vec3(0.0, -0.75, 0.0))
                        .build(),
                    0.5F
                )
            )
            .group("item_compress")
            .icon(new ItemStackTemplate(ModItems.SUPER_CAPACITOR))
            .save(provider, AnvilCraft.of("supercapacitor"));
    }
}
