package dev.dubhe.anvilcraft.init.loot;

import dev.dubhe.anvilcraft.AnvilCraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.context.ContextKeySet;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Consumer;

public class ModLootContextParamSets {
    private static final DeferredRegister<ContextKeySet> REGISTER = DeferredRegister.create(Registries.CONTEXT_KEY_SET, AnvilCraft.MOD_ID);

    public static final ContextKeySet USE_ON_ITEM = ModLootContextParamSets.register(
        "use_on_item",
        it -> it.required(LootContextParams.THIS_ENTITY)
            .required(LootContextParams.ORIGIN)
            .required(LootContextParams.BLOCK_STATE)
            .required(LootContextParams.TOOL)
            .required(LootContextParams.ENCHANTMENT_LEVEL)
    );

    public static final ContextKeySet POST_BREAK_BLOCK = ModLootContextParamSets.register(
        "post_break_block",
        it -> it.required(LootContextParams.THIS_ENTITY)
            .required(LootContextParams.ORIGIN)
            .required(LootContextParams.BLOCK_STATE)
            .required(LootContextParams.TOOL)
            .required(LootContextParams.ENCHANTMENT_LEVEL)
    );

    private static ContextKeySet register(String registryName, Consumer<ContextKeySet.Builder> builderConsumer) {
        ContextKeySet.Builder builder = new ContextKeySet.Builder();
        builderConsumer.accept(builder);
        ContextKeySet paramSet = builder.build();
        ModLootContextParamSets.REGISTER.register(registryName, () -> paramSet);
        return paramSet;
    }

    public static void register(IEventBus modEventBus) {
        ModLootContextParamSets.REGISTER.register(modEventBus);
    }
}
