package dev.dubhe.anvilcraft.init;

import com.mojang.serialization.Codec;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.api.amulet.AmuletRaffleProbability;
import dev.dubhe.anvilcraft.inventory.PocketInventory;
import dev.dubhe.anvilcraft.inventory.SmithingTemplateAdditions;
import dev.dubhe.anvilcraft.inventory.SmithingTemplateFavorites;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

public class ModDataAttachments {
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
        DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, AnvilCraft.MOD_ID);

    public static final Supplier<AttachmentType<AmuletRaffleProbability>> AMULET_RAFFLE_PROBABILITY =
        ModDataAttachments.ATTACHMENT_TYPES.register(
        "amulet_raffle_probability",
        () -> AttachmentType.builder(() -> AmuletRaffleProbability.EMPTY)
            .serialize(AmuletRaffleProbability.CODEC)
            .copyOnDeath()
            .build()
    );

    public static final Supplier<AttachmentType<Boolean>> ENCHANTED_GOLD_BARTER = ATTACHMENT_TYPES.register(
        "enchanted_gold_barter", () -> AttachmentType.builder(() -> false).build());

    public static final Supplier<AttachmentType<Boolean>> ZOMBIFICATED_BY_CURSE = ModDataAttachments.ATTACHMENT_TYPES.register(
        "zombificated_by_curse",
        () -> AttachmentType.builder(() -> false)
            .serialize(Codec.BOOL.fieldOf("zombificated_by_curse"))
            .build()
    );

    public static final Supplier<AttachmentType<SmithingTemplateAdditions>> SMITHING_TEMPLATE_ADDITIONS =
        ATTACHMENT_TYPES.register("smithing_template_additions",
            () -> AttachmentType.builder(() -> SmithingTemplateAdditions.EMPTY)
                .serialize(SmithingTemplateAdditions.CODEC).copyOnDeath().build());

    public static final Supplier<AttachmentType<SmithingTemplateFavorites>> SMITHING_TEMPLATE_FAVORITES =
        ModDataAttachments.ATTACHMENT_TYPES.register(
            "smithing_template_favorites",
            () -> AttachmentType.builder(() -> SmithingTemplateFavorites.EMPTY)
                .serialize(SmithingTemplateFavorites.CODEC)
                .copyOnDeath()
                .build()
        );

    public static final Supplier<AttachmentType<PocketInventory>> POCKETS = ATTACHMENT_TYPES.register(
        "pockets", () -> AttachmentType.builder(PocketInventory::new).serialize(PocketInventory.CODEC.fieldOf("items"))
            .copyOnDeath().sync((holder, player) -> holder == player, PocketInventory.STREAM_CODEC).build());

    public static final Supplier<AttachmentType<Boolean>> PROCESSING_TABLE_OUTPUT = ATTACHMENT_TYPES.register(
        "processing_table_output", () -> AttachmentType.builder(() -> false).build());

    public static final Supplier<AttachmentType<Vec3>> MAGNETIZED_ITEM_POSITION = ATTACHMENT_TYPES.register(
        "magnetized_item_position", () -> AttachmentType.builder(() -> Vec3.ZERO).sync(Vec3.STREAM_CODEC).build());

    public static final Supplier<AttachmentType<Double>> VOID_WALK_DISTANCE = ATTACHMENT_TYPES.register(
        "void_walk_distance", () -> AttachmentType.builder(() -> 0d).serialize(Codec.DOUBLE.fieldOf("distance")).copyOnDeath().build());

    public static final Supplier<AttachmentType<Vec3>> LAST_VOID_POSITION = ATTACHMENT_TYPES.register(
        "last_void_position", () -> AttachmentType.builder(() -> Vec3.ZERO).build());

    public static final Supplier<AttachmentType<Boolean>> IN_POWER_GRID = ATTACHMENT_TYPES.register(
        "in_power_grid", () -> AttachmentType.builder(() -> false).sync(ByteBufCodecs.BOOL).build());

    public static final Supplier<AttachmentType<Boolean>> POWER_GRID_OVERLOADED = ATTACHMENT_TYPES.register(
        "power_grid_overloaded", () -> AttachmentType.builder(() -> false).sync(ByteBufCodecs.BOOL).build());

    public static final Supplier<AttachmentType<Boolean>> IONOCRAFT_DESCENT_AVAILABLE = ATTACHMENT_TYPES.register(
        "ionocraft_descent_available", () -> AttachmentType.builder(() -> false)
            .sync((holder, player) -> holder == player, ByteBufCodecs.BOOL).build());

    public static void register(IEventBus eventBus) {
        ModDataAttachments.ATTACHMENT_TYPES.register(eventBus);
    }
}
