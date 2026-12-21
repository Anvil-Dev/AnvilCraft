package dev.dubhe.anvilcraft.block.workstation;

import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.block.ProcessingTableBlock;
import dev.dubhe.anvilcraft.block.entity.SiftingTableBlockEntity;
import dev.dubhe.anvilcraft.init.block.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * 过筛台：在台面上放置原料，铁砧砸落时执行过筛配方。
 */
public class SiftingTableBlock extends ProcessingTableBlock {
    public static final Identifier SIEVE_DROP = AnvilCraft.of("sieve");

    public SiftingTableBlock(Properties properties) {
        super(properties);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return ModBlockEntities.SIFTING_TABLE.create(pos, state);
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        BlockEntity entity = params.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        params.withDynamicDrop(SIEVE_DROP, drop -> drop.accept(
            entity instanceof SiftingTableBlockEntity table ? table.copySieve() : new ItemStack(Items.SCAFFOLDING)
        ));
        return super.getDrops(state, params);
    }
}
