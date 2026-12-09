package dev.dubhe.anvilcraft.mixin;

import dev.dubhe.anvilcraft.init.ModCriterionTriggers;
import dev.dubhe.anvilcraft.util.PlayerUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.core.dispenser.FillBucketDispenseBehavior;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.cow.AbstractCow;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(FillBucketDispenseBehavior.class)
abstract class DispenseItemEmptyBucketBehaviorMixin {
    @Inject(
        method = "execute(Lnet/minecraft/core/dispenser/BlockSource;Lnet/minecraft/world/item/ItemStack;)"
                 + "Lnet/minecraft/core/dispenser/DispenseBehavior$DispenseResult;",
        at = @At("RETURN"),
        cancellable = true
    )
    public void takeMilkFromCow(
        BlockSource source,
        ItemStack dispensed,
        CallbackInfoReturnable<DispenseBehavior.DispenseResult> cir
    ) {
        if (cir.getReturnValue().shouldStop()) return;
        BlockPos blockPos = source.pos().relative(source.state().getValue(DispenserBlock.FACING));
        ServerLevel level = source.level();
        List<AbstractCow> cows = level.getEntities(
                EntityTypeTest.forClass(AbstractCow.class),
                new AABB(blockPos),
                e -> e.isAlive() && !e.isBaby()
            )
            .stream()
            .toList();
        List<Goat> goats =
            level.getEntities(EntityTypeTest.forClass(Goat.class), new AABB(blockPos), Entity::isAlive).stream()
                .toList();
        if (cows.isEmpty() && goats.isEmpty()) return;
        level.gameEvent(null, GameEvent.FLUID_PICKUP, blockPos);
        Item item = Items.MILK_BUCKET;
        if (!level.isClientSide()) {
            for (ServerPlayer player : PlayerUtil.searchPlayerByPos(level, blockPos, 5)) {
                ModCriterionTriggers.MILK.get().trigger(player);
            }
        }
        cir.setReturnValue(DispenseBehavior.consumeWithRemainder(source, dispensed, new ItemStack(item)));
    }
}
