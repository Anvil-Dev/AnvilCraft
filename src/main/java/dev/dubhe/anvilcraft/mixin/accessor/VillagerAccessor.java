package dev.dubhe.anvilcraft.mixin.accessor;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Villager.class)
public interface VillagerAccessor {
    @Invoker
    void invokeIncreaseMerchantCareer(ServerLevel level);

    @Invoker
    boolean invokeShouldIncreaseLevel();
}
