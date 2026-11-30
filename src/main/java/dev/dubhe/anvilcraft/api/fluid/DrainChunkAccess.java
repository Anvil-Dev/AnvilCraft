package dev.dubhe.anvilcraft.api.fluid;

import dev.dubhe.anvilcraft.init.ModTicketTypes;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** 排水口按读取位置移动区块加载窗口，防止搜索范围内的区块同时常驻。 */
public final class DrainChunkAccess {
    private static final int MAX_DISTANCE = 512;
    private static final int MAX_LOADED_CHUNKS = 8;
    private static final int MAX_PENDING_CHUNKS = 2;
    private static final Map<ServerLevel, Long2IntOpenHashMap> TICKET_USERS = new WeakHashMap<>();
    private static final Map<ServerLevel, Long2ObjectOpenHashMap<List<DrainChunkAccess>>> OBSERVERS = new WeakHashMap<>();
    private final BlockPos drainPos;
    private final long drainChunk;
    private final Long2ObjectOpenHashMap<BitSet> observed = new Long2ObjectOpenHashMap<>();
    private final LongLinkedOpenHashSet tickets = new LongLinkedOpenHashSet();
    private final LongOpenHashSet pending = new LongOpenHashSet();
    private long requestTick = Long.MIN_VALUE;
    private int requests;
    private @Nullable Fluid observedFluid;
    private long changes;
    private long changedPos;

    public DrainChunkAccess(BlockPos drainPos) {
        this.drainPos = drainPos.immutable();
        this.drainChunk = ChunkPos.pack(drainPos.getX() >> 4, drainPos.getZ() >> 4);
    }

    public void tick(ServerLevel level) {
        if (this.requestTick != level.getGameTime()) {
            this.requestTick = level.getGameTime();
            this.requests = 0;
        }
        this.pending.removeIf(key -> level.getChunkSource().getChunkNow(ChunkPos.getX(key), ChunkPos.getZ(key)) != null);
        if (level.getGameTime() % 20 == 0) {
            for (long pos : this.tickets) {
                this.keepLoaded(level, pos);
            }
        }
    }

    public void beginSearch(ServerLevel level, Fluid fluid) {
        this.release(level);
        this.observedFluid = fluid;
    }

    public boolean isValid() {
        return this.changes == 0;
    }

    /** 搜索只依赖实际读过的方格，区段内其他位置的流体更新不会改变已知通路。 */
    public static void onFluidChanged(Level level, BlockPos pos) {
        invalidate(level, pos, null, null);
    }

    public static void onFluidChanged(Level level, BlockPos pos, FluidState before, FluidState after) {
        if (before.isSource() != after.isSource() || !before.getType().isSame(after.getType())) {
            invalidate(level, pos, before.getType(), after.getType());
        }
    }

    private static void invalidate(Level level, BlockPos pos, @Nullable Fluid before, @Nullable Fluid after) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        var sections = OBSERVERS.get(serverLevel);
        if (sections == null) {
            return;
        }
        long key = SectionPos.asLong(pos);
        var drains = sections.get(key);
        if (drains != null) {
            for (DrainChunkAccess drain : drains) {
                if (drain.observedFluid != null && before != null && after != null
                    && !drain.observedFluid.isSame(before) && !drain.observedFluid.isSame(after)) {
                    continue;
                }
                if (drain.observed.get(key).get(SectionPos.sectionRelativePos(pos))) {
                    drain.changes++;
                    drain.changedPos = pos.asLong();
                }
            }
        }
    }

    public @Nullable BlockState read(ServerLevel level, BlockPos pos) {
        long dx = (long) pos.getX() - this.drainPos.getX();
        long dz = (long) pos.getZ() - this.drainPos.getZ();
        if (!level.isInValidBounds(pos) || dx * dx + dz * dz > (long) MAX_DISTANCE * MAX_DISTANCE) {
            return Blocks.AIR.defaultBlockState();
        }
        long key = ChunkPos.pack(pos.getX() >> 4, pos.getZ() >> 4);
        LevelChunk chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        if (chunk == null) {
            if (key == this.drainChunk || this.pending.contains(key)
                || this.pending.size() >= MAX_PENDING_CHUNKS || this.requests >= MAX_PENDING_CHUNKS) {
                return null;
            }
            this.requests++;
            this.pending.add(key);
            this.acquire(level, key);
            return null;
        }
        this.pending.remove(key);
        if (this.tickets.contains(key)) {
            this.tickets.addAndMoveToLast(key);
        }
        long section = SectionPos.asLong(pos);
        BitSet positions = this.observed.get(section);
        if (positions == null) {
            positions = new BitSet(4096);
            this.observed.put(section, positions);
            OBSERVERS.computeIfAbsent(level, ignored -> new Long2ObjectOpenHashMap<>())
                .computeIfAbsent(section, ignored -> new ArrayList<>(1)).add(this);
        }
        positions.set(SectionPos.sectionRelativePos(pos));
        return chunk.getBlockState(pos);
    }

    public boolean acceptRemoval(BlockPos pos) {
        if (this.changes != 1 || this.changedPos != pos.asLong()) {
            return false;
        }
        this.changes = 0;
        return true;
    }

    public void release(ServerLevel level) {
        for (long key : this.tickets) {
            this.releaseTicket(level, key);
        }
        this.tickets.clear();
        this.pending.clear();
        var sections = OBSERVERS.get(level);
        if (sections != null) {
            for (long key : this.observed.keySet()) {
                var drains = sections.get(key);
                drains.remove(this);
                if (drains.isEmpty()) {
                    sections.remove(key);
                }
            }
            if (sections.isEmpty()) {
                OBSERVERS.remove(level);
            }
        }
        this.observed.clear();
        this.observedFluid = null;
        this.changes = 0;
    }

    private void acquire(ServerLevel level, long key) {
        if (key == this.drainChunk || !this.tickets.addAndMoveToLast(key)) {
            return;
        }
        if (this.tickets.size() > MAX_LOADED_CHUNKS) {
            long oldest = this.tickets.removeFirstLong();
            this.pending.remove(oldest);
            this.releaseTicket(level, oldest);
        }
        TICKET_USERS.computeIfAbsent(level, ignored -> new Long2IntOpenHashMap()).addTo(key, 1);
        this.keepLoaded(level, key);
    }

    private void releaseTicket(ServerLevel level, long key) {
        Long2IntOpenHashMap users = TICKET_USERS.get(level);
        if (users != null && users.addTo(key, -1) == 1) {
            users.remove(key);
            level.getChunkSource().removeTicketWithRadius(ModTicketTypes.DRAIN.get(), ChunkPos.unpack(key), 0);
            if (users.isEmpty()) {
                TICKET_USERS.remove(level);
            }
        }
    }

    private void keepLoaded(ServerLevel level, long key) {
        // FULL 级别只允许读取目标区块，既不让自身区块保持 ticking，也不加载完整邻域。
        level.getChunkSource().addTicketWithRadius(ModTicketTypes.DRAIN.get(), ChunkPos.unpack(key), 0);
    }
}
