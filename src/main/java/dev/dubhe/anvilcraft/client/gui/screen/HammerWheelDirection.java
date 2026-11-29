package dev.dubhe.anvilcraft.client.gui.screen;

import dev.anvilcraft.lib.v2.wheel.api.WheelFocusSelection;
import dev.dubhe.anvilcraft.block.BlockComparatorBlock.FacingWithAxis;
import dev.dubhe.anvilcraft.block.MountedRedstone;
import dev.dubhe.anvilcraft.block.state.Orientation;
import dev.dubhe.anvilcraft.util.StateUtil;
import net.minecraft.core.Direction;
import net.minecraft.core.FrontAndTop;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.DiodeBlock;
import net.minecraft.world.level.block.ObserverBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Objects;

/** 同一输出方向可有多个安装面、比较轴或绕轴旋转角，选向时优先保留当前变体。 */
record HammerWheelDirection(Direction facing, boolean bidirectional, @Nullable Comparable<?> variant, @Nullable Component variantLabel) {
    static @Nullable WheelFocusSelection selection(List<BlockState> states, Property<?> property, BlockState initial) {
        if (states.isEmpty()) {
            return null;
        }
        List<HammerWheelDirection> directions = new ArrayList<>(states.size());
        for (BlockState state : states) {
            var direction = from(state, property);
            if (direction == null) {
                return null;
            }
            directions.add(direction);
        }
        var groups = new EnumMap<Direction, List<Integer>>(Direction.class);
        for (Direction facing : Direction.values()) {
            List<Integer> group = new ArrayList<>();
            for (int i = 0; i < directions.size(); i++) {
                if (directions.get(i).matches(facing)) {
                    group.add(i);
                }
            }
            groups.put(facing, group);
        }
        return new Selection(directions, groups, Math.max(0, states.indexOf(initial)));
    }

    private record Selection(List<HammerWheelDirection> directions, EnumMap<Direction, List<Integer>> groups, int initialIndex)
        implements WheelFocusSelection {
        @Override
        public int select(Direction direction, int currentIndex) {
            List<Integer> group = this.groups.get(direction);
            if (group.isEmpty()) {
                return -1;
            }
            int preferred = this.validIndex(currentIndex) ? currentIndex : this.initialIndex;
            if (group.contains(preferred)) {
                return preferred;
            }
            var selected = this.directions.get(preferred);
            for (int index : group) {
                if (Objects.equals(this.directions.get(index).variant, selected.variant)) {
                    return index;
                }
            }
            return group.getFirst();
        }

        @Override
        public int cycleVariant(int currentIndex, int step) {
            if (!this.validIndex(currentIndex)) {
                return currentIndex;
            }
            List<Integer> group = this.groups.get(this.directions.get(currentIndex).facing);
            return group.get(Math.floorMod((long) group.indexOf(currentIndex) + step, group.size()));
        }

        @Override
        public @Nullable Component variantLabel(int currentIndex) {
            if (!this.validIndex(currentIndex)) {
                return null;
            }
            var selected = this.directions.get(currentIndex);
            return this.groups.get(selected.facing).size() > 1 ? selected.variantLabel : null;
        }

        private boolean validIndex(int index) {
            return index >= 0 && index < this.directions.size();
        }
    }

    private boolean matches(Direction direction) {
        return this.facing == direction || this.bidirectional && this.facing.getAxis() == direction.getAxis();
    }

    private static @Nullable HammerWheelDirection from(BlockState state, Property<?> property) {
        Comparable<?> value = state.getValue(property);
        if (value instanceof Direction direction) {
            var page = StateUtil.hammerPageProperty(state, property);
            Direction facing = output(state, direction);
            if (page == null) {
                return new HammerWheelDirection(facing, false, null, null);
            }
            String kind = page == MountedRedstone.ATTACHMENT ? "attachment" : page == BlockStateProperties.HALF ? "half" : "inversion";
            return new HammerWheelDirection(facing, false, state.getValue(page), label(kind));
        }
        if (value instanceof Direction.Axis axis) {
            return new HammerWheelDirection(Direction.fromAxisAndDirection(axis, Direction.AxisDirection.POSITIVE), true, null, null);
        }
        if (value instanceof FacingWithAxis compound) {
            return new HammerWheelDirection(compound.getFacing().getOpposite(), false, compound.getAxis(), label("axis"));
        }
        if (value instanceof Orientation custom) {
            value = FrontAndTop.valueOf(custom.name());
        }
        if (value instanceof FrontAndTop orientation) {
            Direction front = orientation.front();
            Direction horizontal = front.getAxis() == Direction.Axis.Y ? orientation.top() : front;
            return new HammerWheelDirection(front, false, horizontal, label("rotation"));
        }
        return null;
    }

    private static Component label(String kind) {
        return Component.translatable("screen.anvilcraft.hammer.variant." + kind);
    }

    static Direction output(BlockState state, Direction direction) {
        if (state.getBlock() instanceof MountedRedstone) {
            return MountedRedstone.inputDirection(state).getOpposite();
        }
        if (state.getBlock() instanceof DiodeBlock || state.getBlock() instanceof ObserverBlock) {
            return direction.getOpposite();
        }
        return direction;
    }
}
