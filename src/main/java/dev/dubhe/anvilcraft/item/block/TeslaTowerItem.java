package dev.dubhe.anvilcraft.item.block;

import dev.dubhe.anvilcraft.block.entity.TeslaTowerBlockEntity;
import dev.dubhe.anvilcraft.block.multipart.SimpleMultiPartBlock;
import dev.dubhe.anvilcraft.block.state.Vertical4PartHalf;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

public class TeslaTowerItem extends SimpleMultiPartBlockItem<Vertical4PartHalf> {
    public TeslaTowerItem(SimpleMultiPartBlock<Vertical4PartHalf> block, Properties properties) {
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
        if (!(level.getBlockEntity(pos) instanceof TeslaTowerBlockEntity teslaTowerBlockEntity)) return;
        if (player == null) return;
        teslaTowerBlockEntity.initAllowList(player);
    }
}
