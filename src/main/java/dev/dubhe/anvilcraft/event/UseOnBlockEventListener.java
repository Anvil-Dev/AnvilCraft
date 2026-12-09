package dev.dubhe.anvilcraft.event;

import dev.dubhe.anvilcraft.util.ModEnchantmentHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.UseItemOnBlockEvent;

@EventBusSubscriber
public class UseOnBlockEventListener {
    @SubscribeEvent
    public static void onUseOnBlock(UseItemOnBlockEvent e) {
        if (e.getUsePhase() != UseItemOnBlockEvent.UsePhase.BLOCK) return;
        UseOnContext context = e.getUseOnContext();
        if (!context.getItemInHand().is(ItemTags.HOES)) return;
        if (context.getLevel().isClientSide()) return;
        Player player = context.getPlayer();
        if (player == null) return;
        ModEnchantmentHelper.onUseOnBlock(
            (ServerLevel) context.getLevel(),
            context.getItemInHand(),
            player,
            context.getHand().asEquipmentSlot(),
            Vec3.atCenterOf(context.getClickedPos()),
            context.getLevel().getBlockState(context.getClickedPos())
        );
    }
}
