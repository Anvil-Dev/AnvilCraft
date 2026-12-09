package dev.dubhe.anvilcraft.data.recipe;

import dev.anvilcraft.lib.v2.registrum.providers.generators.RegistrumRecipeProvider;
import dev.dubhe.anvilcraft.recipe.transform.MobTransformRecipe;
import dev.dubhe.anvilcraft.recipe.transform.NumericTagValuePredicate;
import dev.dubhe.anvilcraft.recipe.transform.TagModification;
import dev.dubhe.anvilcraft.recipe.transform.TransformOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityTypes;

public class MobTransformRecipeLoader {
    public static void init(RegistrumRecipeProvider provider) {
        MobTransformRecipe.from(EntityTypes.COW).to(EntityTypes.RAVAGER).save(provider);
        MobTransformRecipe.from(EntityTypes.PIG).to(EntityTypes.HOGLIN).save(provider);
        MobTransformRecipe.from(EntityTypes.GUARDIAN).to(EntityTypes.ELDER_GUARDIAN).save(provider);
        MobTransformRecipe.from(EntityTypes.PIGLIN).to(EntityTypes.PIGLIN_BRUTE).save(provider);
        MobTransformRecipe.from(EntityTypes.VILLAGER)
            .result(EntityTypes.PILLAGER, 0.3)
            .result(EntityTypes.VINDICATOR, 0.6)
            .result(EntityTypes.EVOKER, 0.1)
            .save(provider);
        MobTransformRecipe.from(EntityTypes.ALLAY).to(EntityTypes.VEX).save(provider);
        MobTransformRecipe.from(EntityTypes.BAT).to(EntityTypes.PHANTOM).save(provider);
        MobTransformRecipe.from(EntityTypes.HORSE)
            .result(EntityTypes.SKELETON_HORSE, 0.9)
            .result(EntityTypes.ZOMBIE_HORSE, 0.1)
            .save(provider);
        MobTransformRecipe.from(EntityTypes.IRON_GOLEM)
            .to(EntityTypes.WARDEN)
            .predicate(b -> b.compare(NumericTagValuePredicate.ValueFunction.EQUAL).lhs("PlayerCreated").rhs(0))
            .tagModification(b -> {
                CompoundTag tag = new CompoundTag();
                CompoundTag cooldownMemoryTag = new CompoundTag();
                cooldownMemoryTag.put("value", new CompoundTag());
                cooldownMemoryTag.putLong("ttl", 1200L);
                tag.put("minecraft:dig_cooldown", cooldownMemoryTag);
                b.path("Brain.memories").operation(TagModification.ModifyOperation.SET).value(tag);
            })
            .save(provider);
        MobTransformRecipe.from(EntityTypes.SKELETON)
            .result(EntityTypes.STRAY, 0.8)
            .result(EntityTypes.WITHER_SKELETON, 0.2)
            .save(provider);
        MobTransformRecipe.from(EntityTypes.ZOMBIE)
            .result(EntityTypes.HUSK, 0.5)
            .result(EntityTypes.DROWNED, 0.5)
            .option(TransformOptions.KEEP_INVENTORY)
            .save(provider);

    }
}
