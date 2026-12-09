package dev.dubhe.anvilcraft.item.block;

import dev.dubhe.anvilcraft.block.entity.ChutePlates;
import dev.dubhe.anvilcraft.util.BlockPlacementPicking;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;

public class HeavyIronPlateBlockItem extends BlockItem {
    public HeavyIronPlateBlockItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        if (context.isSecondaryUseActive() || !(level.getBlockEntity(pos) instanceof ChutePlates.Holder chute)) {
            return super.useOn(context);
        }
        if (context instanceof BlockPlacementPicking.PlacementRejection rejected && rejected.anvilcraft$isPlacementRejected()
            || !chute.getChutePlates().installPlate(context.getClickedFace())) {
            return InteractionResult.FAIL;
        }
        Player player = context.getPlayer();
        BlockState plate = this.getBlock().defaultBlockState();
        BlockSoundSet sound = plate.getSounds(level, pos, player);
        sound.placeSound().ifPresent(
            placeSound -> level.playSound(
                player,
                pos,
                placeSound,
                SoundSource.BLOCKS,
                (sound.volume() + 1.0F) / 2.0F,
                sound.pitch() * 0.8F
            )
        );
        level.gameEvent(GameEvent.BLOCK_PLACE, pos, GameEvent.Context.of(player, plate));
        context.getItemInHand().consume(1, player);
        return InteractionResult.SUCCESS;
    }
}
