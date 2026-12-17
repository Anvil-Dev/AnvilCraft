package dev.dubhe.anvilcraft.api.fluid.network;

import dev.dubhe.anvilcraft.api.fluid.InfiniteFluidSource;
import dev.dubhe.anvilcraft.block.entity.fluid.GlassPipeBlockEntity;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;

/**
 * 流体管道网络的全局管理器（每服务器一个）。
 *
 * <h3>缓存 + 脏标记</h3>
 * 管道拓扑很少变，故网络对象<b>缓存复用</b>：只有拓扑/端点/势场变化时才重扫。
 * 变化通过 {@link #markDirty} 标记（管道放置/破坏/推动/邻居变、泵工作翻转、容器增删）。
 * 端点的流体量每 tick 变但结构不变——直接每 tick 复用缓存网络做分配即可。
 *
 * <h3>pos→网络索引</h3>
 * 缓存时建 {@code partIndex}（管道位置→所属网络），tick 时直接遍历缓存网络，
 * 免去"逐容器找相邻管道 + flood-fill 去重"的探测开销。
 *
 * <h3>空闲降频</h3>
 * 网络连续 {@value #IDLE_THRESHOLD} tick 无流体转移则视为空闲，改为每
 * {@value #IDLE_INTERVAL} tick 才分配一次；一旦发生转移立即恢复每 tick。
 */
public final class FluidNetworkManager {
    public static final FluidNetworkManager INSTANCE = new FluidNetworkManager();

    /** 连续无转移达到此 tick 数则进入空闲降频 */
    public static final int IDLE_THRESHOLD = 1200;
    /** 空闲网络的分配间隔（tick） */
    public static final int IDLE_INTERVAL = 20;

    private final Map<Level, LevelData> byLevel = Collections.synchronizedMap(new HashMap<>());

    private FluidNetworkManager() {
    }

    /** 每个世界的网络缓存与容器登记。 */
    private static final class LevelData {
        final Set<BlockPos> containers = Collections.synchronizedSet(new HashSet<>());
        List<FluidPipeNetwork> networks = new ArrayList<>();
        final Map<BlockPos, FluidPipeNetwork> partIndex = new HashMap<>();
        boolean dirty = true;
        /**
         * 已登记容器所在的区块，以及曾被建入 {@code partIndex} 的管道部件所在的区块。
         * 区块事件只针对这些区块置脏，玩家穿越没有管网内容的区域时不会重扫，网络的空闲计数也不会被清零。
         * 键只增不减：未加载区块里的管道不参与重建时的扫描，键要保留到它重新加载；
         * 管网内容已被拆除的区块保留键，只会让它的加载和卸载多一次重扫。
         */
        final LongSet networkChunks = new LongOpenHashSet();
        /** 候选位置分批等待一轮，避免持续加载阻塞已有网络。 */
        final Set<BlockPos> pendingContainers = new HashSet<>();
        Set<BlockPos> readyContainers = new HashSet<>();
    }

    private LevelData data(Level level) {
        return this.byLevel.computeIfAbsent(level, k -> new LevelData());
    }

    // ---- 容器登记（自有容器生命周期与服务端方块实体事件共同调用） ----

    /**
     * 容器加载时注册。管道部件不注册（它们无 BlockEntity）。
     *
     * <p>重复注册也置脏：缓存网络持有扫描时解析出的处理器对象，同一位置登记不变时容器实例仍可能变化，
     * 例如流体罐车进入已有容器的位置，或离开后位置仍被其他容器占用。</p>
     */
    public void addContainer(Level level, BlockPos pos) {
        if (level.isClientSide()) {
            return;
        }
        LevelData d = this.data(level);
        d.pendingContainers.remove(pos);
        d.readyContainers.remove(pos);
        d.containers.add(pos.immutable());
        d.dirty = true;
    }

    /**
     * 登记刚加载的方块实体候选位置，并把容器检测与网络重建延后一轮。
     *
     * <p>能力查询可能通过多方块代理同步请求其他区块，因此加载回调中不能检测能力。
     * 重建时会剔除非容器；延后一轮也可等待首次 tick 完成流体处理器初始化。</p>
     */
    public void addContainerAfterLoad(Level level, BlockPos pos) {
        if (level.isClientSide()) {
            return;
        }
        LevelData d = this.data(level);
        d.readyContainers.remove(pos);
        d.pendingContainers.add(pos.immutable());
    }

    /**
     * 容器移除时注销。
     *
     * <p>服务端的方块实体卸载事件对任意类型的方块实体都会调用本方法，未登记的位置也会进入这里。
     * 只有登记集合真的移除了该位置才置脏。候选集合里的位置尚未确认是容器，从未参与网络构建，
     * 只从候选集合移除时管网不变，因此不置脏。</p>
     */
    public void removeContainer(Level level, BlockPos pos) {
        if (level.isClientSide()) {
            return;
        }
        LevelData d = this.byLevel.get(level);
        if (d != null) {
            d.pendingContainers.remove(pos);
            d.readyContainers.remove(pos);
            if (d.containers.remove(pos)) {
                d.dirty = true;
            }
        }
    }

    /**
     * 查询本容器端点与同网最高其他端点之间的<b>等效高度差</b>。
     *
     * <p>仓储流体端口用它在停止抽入时把自身高度对齐到最高的供给方，从而真正止住进液：
     * 网络只在目标等效高度<b>严格低于</b>源时才转移（见 {@link FluidPipeNetwork} 的目标筛选中
     * 对等效高度的严格比较），高度相等即互不流动。</p>
     *
     * <p>取最高而非其它端点，是因为要止住的是「从上方进液」；对齐更高的容器同样能挡住
     * 所有更低的容器。</p>
     *
     * <p>返回<b>差值</b>而不是绝对高度：端点的 {@code effectiveHeight} 含累积扬程 phi，
     * 而 phi 以扫描种子为零点，种子从 {@code HashSet} 里任意选出——同一套结构换一次重扫，
     * phi 就可能整体平移一个泵扬程。调用方若拿到绝对高度再减去自身 Y，会漏算自己的
     * phi，误差恰为 {@code phi_self}，对齐后仍可能低 10 格而继续进液；相减则 phi 自行抵消，
     * 结果与种子、与多入口都无关。</p>
     *
     * @param level        世界
     * @param containerPos 本容器位置
     * @return 最高同网端点的等效高度减去本容器端点的等效高度；未接入管网、本容器不在网内
     *     或网内没有其他端点时为 {@code null}
     */
    public @Nullable Integer heightDeltaToHighestPeer(Level level, BlockPos containerPos) {
        if (level.isClientSide()) {
            return null;
        }
        LevelData d = this.byLevel.get(level);
        if (d == null) {
            return null;
        }
        FluidPipeNetwork network = networkAt(level, containerPos, d);
        if (network == null) {
            return null;
        }
        Integer self = null;
        Integer highestPeer = null;
        for (FluidEndpoint endpoint : network.getEndpoints()) {
            int height = endpoint.effectiveHeight();
            if (endpoint.containerPos().equals(containerPos)) {
                self = height;
                continue;
            }
            if (highestPeer == null || height > highestPeer) {
                highestPeer = height;
            }
        }
        if (self == null || highestPeer == null) {
            return null;
        }
        return highestPeer - self;
    }

    /**
     * 查同网内其他端点正在无限供给的流体。
     *
     * <p>仓储流体端口据此判断自己是否接入了无限储罐。仅接受实现了
     * {@link InfiniteFluidSource} 的处理器（创造储罐、小型/大型储罐），端口自身不实现该接口，
     * 因此端口之间不会互相维持无限状态。</p>
     *
     * @param level        世界
     * @param containerPos 发起查询的容器位置，自身端点会被跳过
     * @param preferred    优先匹配的流体；为空栈时接受任意无限源
     * @return 无限供给的流体；没有接入管网、网内没有无限源时为空栈
     */
    public FluidStack findInfiniteFluid(Level level, BlockPos containerPos, FluidStack preferred) {
        if (level.isClientSide()) {
            return FluidStack.EMPTY;
        }
        LevelData d = this.byLevel.get(level);
        if (d == null) {
            return FluidStack.EMPTY;
        }
        FluidPipeNetwork network = networkAt(level, containerPos, d);
        if (network == null) {
            return FluidStack.EMPTY;
        }
        FluidEndpoint self = null;
        for (FluidEndpoint endpoint : network.getEndpoints()) {
            if (endpoint.containerPos().equals(containerPos)) {
                self = endpoint;
                break;
            }
        }
        if (self == null) {
            return FluidStack.EMPTY;
        }
        FluidStack fallback = FluidStack.EMPTY;
        for (FluidEndpoint endpoint : network.getEndpoints()) {
            if (endpoint.containerPos().equals(containerPos)) {
                continue;
            }
            if (!(endpoint.handler() instanceof InfiniteFluidSource source)) {
                continue;
            }
            for (FluidStack fluid : source.getInfiniteFluids()) {
                if (fluid.isEmpty() || !network.canReach(endpoint, self, fluid)) {
                    continue;
                }
                if (preferred.isEmpty() || FluidStack.isSameFluidSameComponents(preferred, fluid)) {
                    return fluid;
                }
                if (fallback.isEmpty()) {
                    fallback = fluid;
                }
            }
        }
        return fallback;
    }

    /**
     * 取与某容器相邻的那张网络。
     *
     * <p>容器自身不在 {@code partIndex} 里（该索引只收管道部件），故从其六个相邻方向取
     * 第一个已建立索引的管道所属网络。</p>
     */
    private static @Nullable FluidPipeNetwork networkAt(Level level, BlockPos containerPos, LevelData d) {
        for (Direction direction : Direction.values()) {
            BlockPos neighbor = containerPos.relative(direction);
            FluidPipeNetwork network = d.partIndex.get(neighbor);
            if (network != null) {
                return network;
            }
        }
        return null;
    }

    /**
     * 标记某世界的网络缓存失效，下 tick 重扫。
     * 由管道方块放置/破坏/推动/邻居变、泵工作翻转等拓扑变化调用。
     */
    public void markDirty(Level level) {
        if (level.isClientSide()) {
            return;
        }
        this.data(level).dirty = true;
    }

    /**
     * 区块进入服务端内存时调用，区块涉及管网内容时重扫管网缓存。
     *
     * <p>网络缓存不持久化，并且持有扫描时解析出的处理器对象。通过能力检测登记的容器在区块重新加载后
     * 是新的方块实体实例，却不会经过 {@link #addContainer}，只有重扫才能把新实例纳入网络。
     * 扫描不读取未加载的区块，管道在这里断开；区块加载后重扫，网络才能重新接上。</p>
     *
     * @param level    区块所在的服务端世界
     * @param chunkPos 进入内存的区块
     */
    public void onChunkLoad(Level level, ChunkPos chunkPos) {
        if (level.isClientSide()) {
            return;
        }
        LevelData d = this.byLevel.get(level);
        if (d != null && touchesNetworkChunks(d, chunkPos)) {
            this.markDirty(level);
        }
    }

    /**
     * 区块离开服务端内存时调用，区块含管网内容时重扫管网缓存。
     *
     * <p>通过能力检测登记的容器在区块卸载时不会注销，缓存网络会继续持有已卸载方块实体的处理器。
     * 重扫会跳过未加载的位置，这些端点才会离开网络。</p>
     *
     * @param level    区块所在的服务端世界
     * @param chunkPos 离开内存的区块
     */
    public void onChunkUnload(Level level, ChunkPos chunkPos) {
        if (level.isClientSide()) {
            return;
        }
        LevelData d = this.byLevel.get(level);
        if (d != null && d.networkChunks.contains(chunkPos.toLong())) {
            this.markDirty(level);
        }
    }

    /**
     * 判断区块的加载是否可能改变网络缓存：区块本身含管网内容，或者某个水平相邻的区块含管网内容。
     * 管道只沿正交方向相连，扫描会停在未加载区块的边界上，该区块加载后需要重扫才能继续延伸。
     */
    private static boolean touchesNetworkChunks(LevelData d, ChunkPos chunkPos) {
        if (d.networkChunks.contains(chunkPos.toLong())) {
            return true;
        }
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            long neighbor = ChunkPos.asLong(chunkPos.x + direction.getStepX(), chunkPos.z + direction.getStepZ());
            if (d.networkChunks.contains(neighbor)) {
                return true;
            }
        }
        return false;
    }

    public void addAdjacentContainers(Level level, BlockPos pipePos) {
        if (level.isClientSide()) {
            return;
        }
        LevelData d = this.data(level);
        boolean changed = false;
        for (Direction dir : Direction.values()) {
            BlockPos pos = pipePos.relative(dir);
            if (!level.isLoaded(pos)) continue;
            if (FluidNetworkScanner.isContainer(level, pos)) {
                if (d.containers.add(pos.immutable())) changed = true;
            } else if (d.containers.remove(pos)) {
                changed = true;
            }
        }
        if (changed) {
            d.dirty = true;
        }
    }

    // ---- tick ----

    /** 每服务器 tick 调用：必要时重扫网络，然后按活跃度分配。 */
    public void tick() {
        synchronized (this.byLevel) {
            for (Map.Entry<Level, LevelData> entry : this.byLevel.entrySet()) {
                this.tickLevel(entry.getKey(), entry.getValue());
            }
        }
    }

    private void tickLevel(Level level, LevelData d) {
        // 遵守 /tick freeze（以及 sprint/step）：世界未正常运行时不推进流体
        if (!level.tickRateManager().runsNormally()) {
            return;
        }
        this.registerLoadedContainers(level, d);
        if (d.dirty) {
            this.rebuild(level, d);
            d.dirty = false;
        }
        long gameTime = level.getGameTime();
        for (FluidPipeNetwork network : d.networks) {
            // #4 空闲降频：连续 IDLE_THRESHOLD tick 无转移后，每 IDLE_INTERVAL tick 才分配一次
            if (network.getIdleTicks() >= IDLE_THRESHOLD && gameTime % IDLE_INTERVAL != 0) {
                continue;
            }
            network.tick();
            network.updateIdle();
        }
    }

    private void registerLoadedContainers(Level level, LevelData d) {
        Set<BlockPos> candidates = d.readyContainers;
        d.readyContainers = new HashSet<>(d.pendingContainers);
        d.pendingContainers.clear();
        for (BlockPos pos : candidates) {
            if (level.isLoaded(pos)
                && !FluidNetworkScanner.isPipePart(level.getBlockState(pos))
                && FluidNetworkScanner.isContainer(level, pos)
                && d.containers.add(pos)) {
                d.dirty = true;
            }
        }
    }

    /**
     * 重建某世界的全部网络缓存与 {@code partIndex}（#1/#2）。
     * 从每个已登记容器相邻的、尚未归入某张网络的管道部件出发 flood-fill；
     * 顺带剔除已失效（方块不在或不再是容器）的登记项。
     */
    private void rebuild(Level level, LevelData d) {
        // 重建前收集旧网络仍显示中的玻璃管道，供重建后迁移活跃状态或清除掉出网络者
        Set<BlockPos> oldActiveDisplays = new HashSet<>();
        for (FluidPipeNetwork network : d.networks) {
            oldActiveDisplays.addAll(network.activeDisplayPositions());
        }
        d.networks = new ArrayList<>();
        d.partIndex.clear();

        for (BlockPos containerPos : new HashSet<>(d.containers)) {
            if (!level.isLoaded(containerPos)) {
                continue; // 区块未加载：暂不处理，保留登记
            }
            if (FluidNetworkScanner.isPipePart(level.getBlockState(containerPos))
                || !FluidNetworkScanner.isContainer(level, containerPos)) {
                d.containers.remove(containerPos); // 已失效 → 注销
                continue;
            }
            // 同一容器可能在多个面各引出一条互不连通的管道支路：必须把每个相邻的未归网管道
            // 都作为种子扫一遍。只取第一个种子会让其余支路永远不成网络——既不参与流体分配，
            // 也不会被 updateGasDisplay 点亮（小储罐单方块六面引管时只有一面有表现即由此而来）。
            // 每次扫描会把整张网络写入 partIndex，因此下一轮只会返回仍未归网的支路，循环必然收敛。
            BlockPos seed;
            while ((seed = findUnindexedAdjacentPipe(level, containerPos, d.partIndex)) != null) {
                FluidPipeNetwork network = FluidNetworkScanner.scan(level, seed);
                if (network == null) {
                    break; // 种子校验失败：中止本容器的展开，避免死循环
                }
                d.networks.add(network);
                for (BlockPos part : network.getParts()) {
                    d.partIndex.put(part, network);
                    d.networkChunks.add(ChunkPos.asLong(part));
                }
            }
        }
        for (BlockPos containerPos : d.containers) {
            d.networkChunks.add(ChunkPos.asLong(containerPos));
        }

        // 活跃显示管道归属变化处理：
        // 仍属于某新网络 → 重新登记到该网络（继续由其每 tick 过期检测负责清除）；
        // 已不在任何网络 → 立即清除显示并同步客户端，避免流体残留在玻璃管道内。
        for (BlockPos pos : oldActiveDisplays) {
            FluidPipeNetwork network = d.partIndex.get(pos);
            if (network != null) {
                network.reacquireActiveDisplay(pos);
            } else if (level.getBlockEntity(pos) instanceof GlassPipeBlockEntity pipe) {
                pipe.clearDisplay();
            }
        }
    }

    /**
     * 在容器六个相邻方向找一个<b>尚未归入本次重建任何网络</b>的管道部件作为扫描种子。
     * 已在 {@code partIndex} 中的管道说明其网络已建好，跳过。
     */
    private static BlockPos findUnindexedAdjacentPipe(
        Level level, BlockPos containerPos, Map<BlockPos, FluidPipeNetwork> partIndex
    ) {
        for (Direction dir : Direction.values()) {
            BlockPos neighborPos = containerPos.relative(dir);
            if (partIndex.containsKey(neighborPos)) {
                continue;
            }
            if (!level.isLoaded(neighborPos)) {
                continue;
            }
            BlockState neighborState = level.getBlockState(neighborPos);
            if (FluidNetworkScanner.isPipePart(neighborState)) {
                return neighborPos;
            }
        }
        return null;
    }

    public void clear() {
        this.byLevel.clear();
    }
}
