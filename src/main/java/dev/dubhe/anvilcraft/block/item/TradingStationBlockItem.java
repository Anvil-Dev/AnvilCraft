package dev.dubhe.anvilcraft.block.item;

import dev.dubhe.anvilcraft.block.TradingStationBlock;
import dev.dubhe.anvilcraft.block.entity.TradingStationBlockEntity;
import dev.dubhe.anvilcraft.block.state.DirectionVertical2PartHalf;
import dev.dubhe.anvilcraft.init.block.ModBlockEntities;
import dev.dubhe.anvilcraft.item.block.FlexibleMultiPartBlockItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import org.jspecify.annotations.Nullable;

import java.util.Optional;

public class TradingStationBlockItem extends FlexibleMultiPartBlockItem<
    DirectionVertical2PartHalf,
    EnumProperty<Direction>,
    Direction
> {
    public TradingStationBlockItem(TradingStationBlock block, Properties properties) {
        super(block, properties);
    }

    @Override
    public void onBlockPlacedBy(
        BlockPlaceContext context,
        Level level,
        BlockPos pos,
        BlockState state,
        @Nullable Player player,
        ItemStack stack
    ) {
        super.onBlockPlacedBy(context, level, pos, state, player, stack);
        if (player == null) return;
        Optional<TradingStationBlockEntity> be = level.getBlockEntity(pos, ModBlockEntities.TRADING_STATION.get());
        if (be.isEmpty()) return;
        be.get().setOwner(player.getGameProfile().id());
    }
}
