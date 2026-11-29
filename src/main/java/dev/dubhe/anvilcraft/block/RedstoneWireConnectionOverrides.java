package dev.dubhe.anvilcraft.block;

import dev.dubhe.anvilcraft.AnvilCraft;
import it.unimi.dsi.fastutil.longs.Long2ShortMap;
import it.unimi.dsi.fastutil.longs.Long2ShortOpenHashMap;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** 仅保存玩家手动编辑过的红石导线端口。 */
final class RedstoneWireConnectionOverrides extends SavedData {
    private static final String DATA_NAME = AnvilCraft.MOD_ID + "_redstone_wire_connections";
    private static final String WIRES_KEY = "Wires";
    private static final String POS_KEY = "Pos";
    private static final String FLAGS_KEY = "Flags";
    private static final int DIRECTION_MASK = 0x0F;
    private static final int HIDDEN_SHIFT = 4;
    private static final int EXTENDED_SHIFT = 8;
    private static final int RETRACTED_SHIFT = 12;

    private static final Factory<RedstoneWireConnectionOverrides> FACTORY = new Factory<>(
        RedstoneWireConnectionOverrides::new,
        RedstoneWireConnectionOverrides::load
    );

    /** 每四位分别记录强制显示、隐藏、伸出和收回的端口。 */
    private final Long2ShortOpenHashMap entries = new Long2ShortOpenHashMap();

    private RedstoneWireConnectionOverrides() {
    }

    static RedstoneWireConnectionOverrides get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
    }

    private static RedstoneWireConnectionOverrides load(CompoundTag root, HolderLookup.Provider registries) {
        RedstoneWireConnectionOverrides result = new RedstoneWireConnectionOverrides();
        ListTag wires = root.getList(WIRES_KEY, Tag.TAG_COMPOUND);
        for (int index = 0; index < wires.size(); index++) {
            CompoundTag wire = wires.getCompound(index);
            // 旧版端口只占一个字节，按无符号值读取可保留第四个隐藏端口。
            short flags = wire.contains(FLAGS_KEY, Tag.TAG_BYTE)
                ? (short) Byte.toUnsignedInt(wire.getByte(FLAGS_KEY))
                : wire.getShort(FLAGS_KEY);
            if (flags != 0) {
                result.entries.put(wire.getLong(POS_KEY), flags);
            }
        }
        return result;
    }

    int forcedMask(long pos) {
        return this.entries.get(pos) & DIRECTION_MASK;
    }

    int hiddenMask(long pos) {
        return this.entries.get(pos) >>> HIDDEN_SHIFT & DIRECTION_MASK;
    }

    int extendedMask(long pos) {
        return this.entries.get(pos) >>> EXTENDED_SHIFT & DIRECTION_MASK;
    }

    int retractedMask(long pos) {
        return this.entries.get(pos) >>> RETRACTED_SHIFT & DIRECTION_MASK;
    }

    void setCorner(long pos, int index, RedstoneWireBlock.ConnectionType type) {
        int extended = 1 << (index + EXTENDED_SHIFT);
        int retracted = 1 << (index + RETRACTED_SHIFT);
        int flags = this.entries.get(pos) & ~(extended | retracted);
        if (type.isPinned()) {
            flags |= extended;
        } else if (type == RedstoneWireBlock.ConnectionType.SIDE) {
            flags |= retracted;
        }
        this.setFlags(pos, flags);
    }

    boolean setForcedMask(long pos, int mask) {
        int flags = this.entries.get(pos);
        return this.setFlags(pos, (flags & ~DIRECTION_MASK) | (mask & DIRECTION_MASK));
    }

    boolean setHidden(long pos, int index, boolean hidden) {
        int flags = this.entries.get(pos);
        int bit = 1 << (index + HIDDEN_SHIFT);
        if (hidden) {
            flags &= ~(1 << (index + EXTENDED_SHIFT));
            flags &= ~(1 << (index + RETRACTED_SHIFT));
        }
        return this.setFlags(pos, hidden ? flags | bit : flags & ~bit);
    }

    void clear(long pos) {
        if (this.entries.remove(pos) != 0) {
            this.setDirty();
        }
    }

    private boolean setFlags(long pos, int flags) {
        short value = (short) flags;
        short previous;
        if (value == 0) {
            previous = this.entries.remove(pos);
        } else {
            previous = this.entries.put(pos, value);
        }
        if (previous == value) {
            return false;
        }
        this.setDirty();
        return true;
    }

    @Override
    public CompoundTag save(CompoundTag root, HolderLookup.Provider registries) {
        ListTag wires = new ListTag();
        for (Long2ShortMap.Entry entry : this.entries.long2ShortEntrySet()) {
            CompoundTag wire = new CompoundTag();
            wire.putLong(POS_KEY, entry.getLongKey());
            wire.putShort(FLAGS_KEY, entry.getShortValue());
            wires.add(wire);
        }
        root.put(WIRES_KEY, wires);
        return root;
    }
}
