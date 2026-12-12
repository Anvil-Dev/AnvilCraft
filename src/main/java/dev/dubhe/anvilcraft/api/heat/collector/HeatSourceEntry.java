package dev.dubhe.anvilcraft.api.heat.collector;

import dev.anvilcraft.lib.v2.heat.HeatCollection;
import lombok.Getter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.Function;

/** 为集热器提供热量与热源方块转化规则。 */
@Getter
public abstract class HeatSourceEntry implements HeatCollection.Fuel {
    private final int charge;

    public HeatSourceEntry(int charge) {
        this.charge = charge;
    }

    public abstract int accepts(BlockState state);

    public abstract BlockState transform(BlockState state);

    public int timeToTransform() {
        return 40;
    }

    public static HeatSourceEntry predicate(
        int charge,
        java.util.function.Predicate<BlockState> predicate,
        Function<BlockState, BlockState> transformer
    ) {
        return new Predicate(charge, predicate, transformer);
    }

    public static HeatSourceEntry predicateAlways(
        int charge,
        java.util.function.Predicate<BlockState> predicate
    ) {
        return new Predicate(charge, predicate, Function.identity());
    }

    public static HeatSourceEntry simple(int charge, Block input, Block output) {
        return new Simple(charge, input, output);
    }

    /// not really forever
    public static HeatSourceEntry forever(int charge, Block block) {
        return new Always(charge, block);
    }

    static class Predicate extends HeatSourceEntry {
        private final java.util.function.Predicate<BlockState> input;
        private final Function<BlockState, BlockState> transformer;

        public Predicate(
            int charge,
            java.util.function.Predicate<BlockState> input,
            Function<BlockState, BlockState> transformer
        ) {
            super(charge);
            this.input = input;
            this.transformer = transformer;
        }

        @Override
        public int accepts(BlockState state) {
            if (!this.input.test(state)) return 0;
            return this.getCharge();
        }

        @Override
        public BlockState transform(BlockState state) {
            return this.transformer.apply(state);
        }
    }

    static class Simple extends HeatSourceEntry {
        private final Block input;
        private final Block output;

        public Simple(int charge, Block input, Block output) {
            super(charge);
            this.input = input;
            this.output = output;
        }

        @Override
        public int accepts(BlockState state) {
            return state.is(this.input) ? this.getCharge() : 0;
        }

        @Override
        public BlockState transform(BlockState state) {
            return this.output.defaultBlockState();
        }
    }

    static class Always extends HeatSourceEntry {
        private final Block input;

        public Always(int charge, Block input) {
            super(charge);
            this.input = input;
        }

        @Override
        public int accepts(BlockState state) {
            return state.is(this.input) ? this.getCharge() : 0;
        }

        @Override
        public BlockState transform(BlockState state) {
            return this.input.defaultBlockState();
        }

        @Override
        public int timeToTransform() {
            return Integer.MAX_VALUE;
        }
    }
}
