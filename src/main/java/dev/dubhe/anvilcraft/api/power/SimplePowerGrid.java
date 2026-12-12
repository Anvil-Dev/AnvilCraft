package dev.dubhe.anvilcraft.api.power;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import lombok.AccessLevel;
import lombok.Getter;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.phys.AABB;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/** 电网同步快照。组件列表保留同一位置的不同功能，按坐标查询时返回首个组件。 */
@Getter
public class SimplePowerGrid {
    public static final Codec<SimplePowerGrid> CODEC = RecordCodecBuilder.create(ins -> ins.group(
        Codec.INT.fieldOf("hash").forGetter(o -> o.id),
        Codec.STRING.fieldOf("level").forGetter(o -> o.level),
        BlockPos.CODEC.fieldOf("pos").forGetter(o -> o.pos),
        PowerComponentInfo.CODEC.listOf().fieldOf("powerComponentInfoList").forGetter(it -> it.powerComponentInfoList),
        Codec.INT.fieldOf("generate").forGetter(o -> o.generate),
        Codec.INT.fieldOf("consume").forGetter(o -> o.consume),
        Codec.BOOL.optionalFieldOf("infinitePower", false).forGetter(o -> o.infinitePower)
    ).apply(ins, SimplePowerGrid::new));
    public static final StreamCodec<FriendlyByteBuf, SimplePowerGrid> STREAM_CODEC = StreamCodec.of(
        SimplePowerGrid::encode,
        SimplePowerGrid::decode
    );

    private final int id;
    private final String level;
    private final BlockPos pos;
    private final List<BlockPos> blocks;
    private final List<PowerComponentInfo> powerComponentInfoList;
    @Getter(AccessLevel.NONE)
    private final Map<BlockPos, PowerComponentInfo> componentInfoByPos;
    private final int generate;
    private final int consume;
    private final boolean infinitePower;

    public SimplePowerGrid(
        int id,
        String level,
        BlockPos pos,
        List<PowerComponentInfo> powerComponentInfoList,
        int generate,
        int consume,
        boolean infinitePower
    ) {
        this.pos = pos.immutable();
        this.level = level;
        this.id = id;
        this.generate = generate;
        this.consume = consume;
        this.infinitePower = infinitePower;
        this.powerComponentInfoList = List.copyOf(powerComponentInfoList);
        this.componentInfoByPos = HashMap.newHashMap(powerComponentInfoList.size());
        for (PowerComponentInfo info : powerComponentInfoList) {
            this.componentInfoByPos.putIfAbsent(info.pos().immutable(), info);
        }
        this.blocks = powerComponentInfoList.stream().map(PowerComponentInfo::pos).toList();
    }

    public SimplePowerGrid(PowerGrid grid) {
        this(grid.hashCode(), grid.getLevel().dimension().identifier().toString(), Objects.requireNonNull(grid.getPos()),
            components(grid), grid.getGenerate(), grid.getConsume(), grid.isHasInfinitePower());
    }

    private static List<PowerComponentInfo> components(PowerGrid grid) {
        Set<IPowerComponent> powerComponents = new HashSet<>();
        powerComponents.addAll(grid.storages);
        powerComponents.addAll(grid.producers);
        powerComponents.addAll(grid.consumers);
        powerComponents.addAll(grid.transmitters);
        return powerComponents.stream().map(IPowerComponent::toPowerComponentInfo).toList();
    }

    public static SimplePowerGrid decode(FriendlyByteBuf buf) {
        CompoundTag tag = Objects.requireNonNull(buf.readNbt());
        return SimplePowerGrid.CODEC.decode(NbtOps.INSTANCE, Objects.requireNonNull(tag.get("data")))
            .getOrThrow()
            .getFirst();
    }

    public static void encode(FriendlyByteBuf buf, SimplePowerGrid grid) {
        Tag tag = SimplePowerGrid.CODEC.encodeStart(NbtOps.INSTANCE, grid).getOrThrow();
        CompoundTag data = new CompoundTag();
        data.put("data", tag);
        buf.writeNbt(data);
    }

    public boolean collideFast(AABB aabb) {
        for (PowerComponentInfo it : this.powerComponentInfoList) {
            if (new AABB(it.pos()).inflate(it.range()).intersects(aabb)) {
                return true;
            }
        }
        return false;
    }

    /// 获得指定坐标的电网元件信息
    public Optional<PowerComponentInfo> getInfoForPos(BlockPos pos) {
        return Optional.ofNullable(this.componentInfoByPos.get(pos));
    }

    public boolean isOverloaded() {
        return this.getConsume() > this.getGenerate();
    }
}
