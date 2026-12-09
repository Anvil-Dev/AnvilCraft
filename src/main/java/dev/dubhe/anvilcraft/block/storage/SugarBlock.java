package dev.dubhe.anvilcraft.block.storage;

import dev.anvilcraft.lib.v2.registrum.providers.loot.RegistrumBlockLootTables;
import dev.dubhe.anvilcraft.api.chargecollector.ChargeCollectorManager;
import dev.dubhe.anvilcraft.block.state.FragmentationDegree;
import net.minecraft.advancements.predicates.StatePropertiesPredicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.predicates.MatchBlock;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;
import org.jspecify.annotations.Nullable;

public class SugarBlock extends Block {
    public static final EnumProperty<FragmentationDegree> FRAGMENTATION_DEGREE = EnumProperty.create(
        "fragmentation_degree",
        FragmentationDegree.class
    );

    public SugarBlock(Properties properties) {
        super(properties);
        this.stateDefinition.any().setValue(SugarBlock.FRAGMENTATION_DEGREE, FragmentationDegree.ZERO);
    }

    public static void loot(RegistrumBlockLootTables tables, Block block) {
        var blockLookup = tables.getRegistries().lookup(Registries.BLOCK);
        tables.add(block, LootTable.lootTable()
            .withPool(LootPool.lootPool()
                .setRolls(ContextIntProviders.exactly(1))
                .add(LootItem.lootTableItem(block)
                    .when(MatchBlock.blockMatches(
                        blockLookup,
                        block,
                        StatePropertiesPredicate.Builder.properties()
                            .hasProperty(SugarBlock.FRAGMENTATION_DEGREE, FragmentationDegree.ZERO)
                    ))
                    .otherwise(LootItem.lootTableItem(block)
                        .when(MatchBlock.blockMatches(
                            blockLookup,
                            block,
                            StatePropertiesPredicate.Builder.properties()
                                .hasProperty(SugarBlock.FRAGMENTATION_DEGREE, FragmentationDegree.ONE)
                        )))
                    .otherwise(LootItem.lootTableItem(block)
                        .when(MatchBlock.blockMatches(
                            blockLookup,
                            block,
                            StatePropertiesPredicate.Builder.properties()
                                .hasProperty(SugarBlock.FRAGMENTATION_DEGREE, FragmentationDegree.TWO)
                        )))
                    .otherwise(tables.applyExplosionCondition(block, LootItem.lootTableItem(Items.SUGAR)
                        .apply(SetItemCountFunction.setCount(ContextIntProviders.exactly(9)))
                        .when(MatchBlock.blockMatches(
                            blockLookup,
                            block,
                            StatePropertiesPredicate.Builder.properties()
                                .hasProperty(SugarBlock.FRAGMENTATION_DEGREE, FragmentationDegree.THREE)
                        ))))
                )));
    }

    public void onHit(Level level, BlockPos pos) {
        level.scheduleTick(pos, this, 4);
        ChargeCollectorManager.charge(1, level, pos);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        double chance = random.nextDouble();
        if (!level.isClientSide()) {
            if (state.getValue(SugarBlock.FRAGMENTATION_DEGREE) != FragmentationDegree.THREE) {
                if (chance <= 0.05) {
                    level.setBlockAndUpdate(
                        pos,
                        state.setValue(
                            SugarBlock.FRAGMENTATION_DEGREE,
                            state.getValue(SugarBlock.FRAGMENTATION_DEGREE).next()
                        )
                    );
                }
            } else {
                if (chance <= 0.05) {
                    level.destroyBlock(pos, true);
                }
            }
        }
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(SugarBlock.FRAGMENTATION_DEGREE, FragmentationDegree.ZERO);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SugarBlock.FRAGMENTATION_DEGREE);
    }
}
