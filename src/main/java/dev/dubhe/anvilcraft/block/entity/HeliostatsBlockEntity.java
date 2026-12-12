package dev.dubhe.anvilcraft.block.entity;

import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.api.entity.fakeplayer.AnvilCraftFakePlayers;
import dev.dubhe.anvilcraft.api.heat.HeaterManager;
import dev.dubhe.anvilcraft.client.support.HeliostatsClient;
import dev.dubhe.anvilcraft.init.ModHeaterInfos;
import dev.dubhe.anvilcraft.init.block.ModBlocks;
import dev.dubhe.anvilcraft.init.item.ModComponents;
import dev.dubhe.anvilcraft.item.property.component.HeliostatsData;
import dev.dubhe.anvilcraft.util.Util;
import lombok.Getter;
import lombok.Setter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.HalfTransparentBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLLoader;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

public class HeliostatsBlockEntity extends BlockEntity {
    @Getter
    @Nullable
    private BlockPos irritatePos;

    @Getter
    @Setter
    private Vector3f normalVector3f = new Vector3f();

    @Getter
    @Setter
    private Vector3f irritateVector3f = new Vector3f();

    @Getter
    @Setter
    private WorkResult workResult = WorkResult.SUCCESS;

    private @Nullable BlockPos surfaceTarget;
    private boolean surfaceEnclosed;
    private Vec3 surface = Vec3.ZERO;

    public HeliostatsBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState blockState) {
        super(type, pos, blockState);
    }

    private Vec3 getSurfaceVec3(Level level, BlockPos target) {
        // 镜面位置固定，但目标周围的遮挡可以在两次检测之间发生变化。
        boolean enclosed = !level.getBlockState(target.north()).isAir()
            && !level.getBlockState(target.south()).isAir()
            && !level.getBlockState(target.east()).isAir()
            && !level.getBlockState(target.west()).isAir();
        if (!Objects.equals(this.surfaceTarget, target) || this.surfaceEnclosed != enclosed) {
            this.surfaceTarget = target.immutable();
            this.surfaceEnclosed = enclosed;
            double dx = this.worldPosition.getX() - target.getX();
            double dz = this.worldPosition.getZ() - target.getZ();
            double distance = Math.max(Math.abs(dx), Math.abs(dz));
            this.surface = Vec3.atCenterOf(target);
            if (!enclosed && distance > 0) {
                double scale = 0.49 / distance;
                this.surface = this.surface.add(dx * scale, 0, dz * scale);
            }
        }
        return this.surface;
    }

    /// 设置照射坐标
    public boolean setIrritatePos(@Nullable BlockPos pos) {
        this.irritatePos = pos == null ? null : pos.immutable();
        this.setChanged();
        return this.validatePos(this.irritatePos).isWorking();
    }

    private WorkResult validatePos(@Nullable BlockPos irritatePos) {
        this.normalVector3f = new Vector3f();
        if (this.level == null) {
            return WorkResult.UNKNOWN;
        }
        if (irritatePos == null) {
            return WorkResult.UNSPECIFIED_IRRADIATION_BLOCK;
        }
        int maxDistance = AnvilCraft.CONFIG.machines.heliostatsMaxIrradiationDistance;
        if (Vec3.atCenterOf(this.getBlockPos()).distanceTo(Vec3.atCenterOf(irritatePos)) > maxDistance) {
            return WorkResult.TOO_FAR;
        }

        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int dy = 0; dy <= 1; dy++) {
                    if (dx == 0 && dz == 0 && dy == 0) {
                        continue;
                    }
                    if (dy == 0) {
                        BlockPos pos = this.getBlockPos().offset(dx, dy, dz);
                        if (this.level.getBlockState(pos).is(ModBlocks.HELIOSTATS)) {
                            return WorkResult.ADJACENT_HELIOSTATS;
                        }
                    }
                    if (dy == 1) {
                        BlockPos pos = this.getBlockPos().offset(dx, dy, dz);
                        BlockState bs = this.level.getBlockState(pos);
                        if (!bs.isAir() && !(bs.getBlock() instanceof HalfTransparentBlock)) {
                            return WorkResult.OBSCURED;
                        }
                    }
                }
            }
        }
        if (
            this.level.isRainingAt(this.getBlockPos().above())
            || this.level.getBrightness(LightLayer.SKY, this.getBlockPos().above()) != 15
        ) {
            return WorkResult.NO_SUN;
        }
        Vec3 irritateVec3 = this.getSurfaceVec3(this.level, irritatePos);
        Player player;
        if (this.level instanceof ServerLevel server) {
            player = AnvilCraftFakePlayers.getBlockPlacer().offerPlayer(server);
        } else if (this.level.isClientSide() && FMLLoader.getCurrent().getDist() == Dist.CLIENT) {
            player = HeliostatsClient.player();
            if (player == null) {
                return WorkResult.UNKNOWN;
            }
        } else {
            return WorkResult.UNKNOWN;
        }
        BlockHitResult blockHitResult;
        try {
            blockHitResult = this.level.clip(new ClipContext(
                Vec3.atCenterOf(this.getBlockPos()).add(0, 1.376F, 0),
                irritateVec3,
                ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE,
                player
            ));
        } finally {
            if (player instanceof ServerPlayer serverPlayer) {
                AnvilCraftFakePlayers.getBlockPlacer().disable(serverPlayer);
            }
        }
        if (!blockHitResult.getBlockPos().equals(irritatePos)) {
            return WorkResult.OBSCURED;
        }
        double sunAngle = Util.getSunAngle(this.level, Vec3.atBottomCenterOf(this.worldPosition));
        sunAngle = sunAngle - 270;
        if (sunAngle < 0) {
            sunAngle = sunAngle + 360;
        }
        sunAngle = Math.toRadians(sunAngle);
        if (sunAngle > Math.PI) {
            return WorkResult.NO_SUN;
        }
        Vector3f sunVector3f = new Vector3f((float) Math.cos(sunAngle), (float) Math.sin(sunAngle), 0).normalize();
        this.irritateVector3f = new Vector3f(
            (float) (irritateVec3.x - this.getBlockPos().getX()),
            (float) (irritateVec3.y - this.getBlockPos().getY()),
            (float) (irritateVec3.z - this.getBlockPos().getZ())
        ).normalize();
        this.normalVector3f = sunVector3f.add(this.irritateVector3f).div(2);
        if (this.normalVector3f.y < 0) {
            return WorkResult.NO_ROTATION_ANGLE;
        }
        return WorkResult.SUCCESS;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (this.irritatePos != null) {
            output.store("irritate_pos", BlockPos.CODEC, this.irritatePos);
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.irritatePos = input.read("irritate_pos", BlockPos.CODEC).orElse(null);
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        HeliostatsData data = components.get(ModComponents.HELIOSTATS_DATA);
        if (data == null) return;
        this.irritatePos = data.pos();
        this.setChanged();
    }

    public void tick() {
        if (this.level == null || this.level.getGameTime() % (AnvilCraft.CONFIG.machines.heliostatsDetectionInterval + 1) != 0) {
            return;
        }
        this.workResult = this.validatePos(this.irritatePos);
        if (this.level.isClientSide() && FMLLoader.getCurrent().getDist() == Dist.CLIENT) {
            HeliostatsClient.update(this);
        }
        if (this.workResult.isWorking()) {
            HeaterManager.addProducer(this.getBlockPos(), this.level, ModHeaterInfos.HELIOSTATS);
        } else {
            HeaterManager.removeProducer(this.getBlockPos(), this.level, ModHeaterInfos.HELIOSTATS);
        }
    }

    public enum WorkResult {
        SUCCESS(""),
        NO_ROTATION_ANGLE("tooltip.anvilcraft.heliostats.no_rotation_angle"),
        NO_SUN("tooltip.anvilcraft.heliostats.no_sun"),
        OBSCURED("tooltip.anvilcraft.heliostats.obscured"),
        ADJACENT_HELIOSTATS("tooltip.anvilcraft.heliostats.adjacent_heliostats"),
        TOO_FAR("tooltip.anvilcraft.heliostats.too_far"),
        UNSPECIFIED_IRRADIATION_BLOCK("tooltip.anvilcraft.heliostats.unspecified_irradiation_block"),
        UNKNOWN("tooltip.anvilcraft.heliostats.unknown");

        private final String key;

        WorkResult(String key) {
            this.key = key;
        }

        public String getTranslateKey() {
            return this.key;
        }

        public boolean isWorking() {
            return this == WorkResult.SUCCESS;
        }
    }
}
