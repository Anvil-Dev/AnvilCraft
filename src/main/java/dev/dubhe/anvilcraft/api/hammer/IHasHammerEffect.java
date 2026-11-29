package dev.dubhe.anvilcraft.api.hammer;

import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

public interface IHasHammerEffect {
    boolean shouldRender();

    boolean shouldSkipRebuildBlock();

    BlockPos renderingBlockPos();

    default BlockPos hiddenBlockPos() {
        return this.renderingBlockPos();
    }

    /** 多方块模型可以从另一个部件开始渲染，选向坐标轴应固定在命中的部件上。 */
    default BlockPos axisBlockPos() {
        return this.renderingBlockPos();
    }

    BlockState renderingBlockState();

    RenderType renderType();
}
