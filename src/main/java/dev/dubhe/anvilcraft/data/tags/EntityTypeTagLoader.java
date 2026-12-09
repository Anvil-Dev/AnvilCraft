package dev.dubhe.anvilcraft.data.tags;

import dev.anvilcraft.lib.v2.registrum.providers.RegistrumTagsProvider;
import dev.dubhe.anvilcraft.init.entity.ModEntities;
import dev.dubhe.anvilcraft.init.entity.ModEntityTypeTags;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;

public class EntityTypeTagLoader {
    @SuppressWarnings("deprecation")
    private static Identifier findId(EntityType<?> entityType) {
        return entityType.builtInRegistryHolder().key().identifier();
    }

    /// 初始化实体类型标签
    ///
    /// @param provider 提供器
    public static void init(RegistrumTagsProvider<EntityType<?>> provider) {
        provider.rawBuilder(ModEntityTypeTags.AMULET_VALID)
            .addOptionalTag(ModEntityTypeTags.EMERALD_AMULET_VALID.location())
            .addOptionalTag(ModEntityTypeTags.SAPPHIRE_AMULET_VALID.location())
            .addOptionalTag(ModEntityTypeTags.ANVIL_AMULET_VALID.location())
            .addOptionalTag(ModEntityTypeTags.ARMADILLO_AMULET_VALID.location())
            .addOptionalTag(ModEntityTypeTags.CAT_AMULET_VALID.location())
            .addOptionalTag(ModEntityTypeTags.DOG_AMULET_VALID.location())
            .addOptionalTag(ModEntityTypeTags.SILENCE_AMULET_VALID.location());

        provider.rawBuilder(ModEntityTypeTags.EMERALD_AMULET_VALID)
            .addElement(EntityTypeTagLoader.findId(EntityTypes.IRON_GOLEM))
            .addTag(EntityTypeTags.ILLAGER.location());

        provider.rawBuilder(ModEntityTypeTags.SAPPHIRE_AMULET_VALID)
            .addElement(EntityTypeTagLoader.findId(EntityTypes.GUARDIAN))
            .addElement(EntityTypeTagLoader.findId(EntityTypes.ELDER_GUARDIAN));

        provider.rawBuilder(ModEntityTypeTags.ANVIL_AMULET_VALID)
            .addElement(EntityTypeTagLoader.findId(EntityTypes.FALLING_BLOCK))
            .addElement(ModEntities.FALLING_GIANT_ANVIL.getId());

        provider.rawBuilder(ModEntityTypeTags.ARMADILLO_AMULET_VALID)
            .addElement(EntityTypes.SPIDER.builtInRegistryHolder().key().identifier())
            .addElement(EntityTypes.CAVE_SPIDER.builtInRegistryHolder().key().identifier());
        provider.rawBuilder(ModEntityTypeTags.CAT_AMULET_VALID)
            .addElement(EntityTypeTagLoader.findId(EntityTypes.CREEPER))
            .addElement(EntityTypeTagLoader.findId(EntityTypes.PHANTOM));

        provider.rawBuilder(ModEntityTypeTags.DOG_AMULET_VALID)
            .addTag(EntityTypeTags.SKELETONS.location());

        provider.rawBuilder(ModEntityTypeTags.SILENCE_AMULET_VALID)
            .addElement(EntityTypeTagLoader.findId(EntityTypes.WARDEN));

        provider.rawBuilder(ModEntityTypeTags.FALLING_GIANT_ANVIL_DAMAGE_IMMUNE)
            .addTag(EntityTypeTags.FALL_DAMAGE_IMMUNE.location());
    }
}
