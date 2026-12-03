package dev.dubhe.anvilcraft.mixin;

import dev.anvilcraft.lib.v2.util.Util;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.api.block.IBrokenCrystalsBudding;
import dev.dubhe.anvilcraft.api.injection.block.IBuddingAmethystBlockExtension;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BuddingAmethystBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

import java.util.function.BiConsumer;

@SuppressWarnings("UnqualifiedStaticUsage") // 防止 Mixin 错误
@Mixin(BuddingAmethystBlock.class)
public class BuddingAmethystBlockMixin implements IBuddingAmethystBlockExtension {
    @Shadow
    @Final
    private static Direction[] DIRECTIONS;

    @Override
    public void anvilcraft$tryGrowBuds(Level level, BlockPos pos, BlockState state) {
        BuddingAmethystBlock thiz = Util.cast(this);
        if (!thiz.equals(Blocks.BUDDING_AMETHYST)) {
            if (level instanceof ServerLevel serverLevel) {
                for (int i = 0; i < AnvilCraft.CONFIG.world.brokenCrystalsRipenTimes; i++) {
                    if (!state.isRandomlyTicking()) continue;
                    state.randomTick(serverLevel, pos, level.getRandom());
                    BlockState stateNew = serverLevel.getBlockState(pos);
                    if (!state.is(stateNew.getBlock())) {
                        return;
                    }
                    state = stateNew;
                }
            }
            return;
        }

        IBrokenCrystalsBudding.anvilcraft$tryGrowBuds(
            level,
            pos,
            DIRECTIONS,
            AmethystClusterBlock.FACING,
            Blocks.SMALL_AMETHYST_BUD,
            Blocks.MEDIUM_AMETHYST_BUD,
            Blocks.LARGE_AMETHYST_BUD,
            Blocks.AMETHYST_CLUSTER
        );
    }

    @Override
    public void anvilcraft$tryBreakClusters(Level level, BlockPos pos, BlockState state, BiConsumer<BlockPos, BlockState> breaker) {
        BuddingAmethystBlock thiz = Util.cast(this);
        if (!thiz.equals(Blocks.BUDDING_AMETHYST)) {
            return;
        }

        IBrokenCrystalsBudding.anvilcraft$tryBreakClusters(
            level,
            pos,
            breaker,
            DIRECTIONS,
            AmethystClusterBlock.FACING,
            Blocks.AMETHYST_CLUSTER
        );
    }
}
