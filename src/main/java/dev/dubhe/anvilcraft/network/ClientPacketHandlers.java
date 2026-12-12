package dev.dubhe.anvilcraft.network;

import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

/** 提供仅使用通用数据类型的收包入口，让专用服务端注册编解码器时无需加载客户端实现。 */
public abstract class ClientPacketHandlers {
    private static volatile @Nullable ClientPacketHandlers instance;

    protected static void register(ClientPacketHandlers handlers) {
        instance = handlers;
    }

    static ClientPacketHandlers get() {
        return Objects.requireNonNull(instance, "Client packet handlers are not registered");
    }

    protected abstract void handle(BigRedButtonHoldPacket packet);

    protected abstract void handle(BuildingRodObstructionPacket packet, Player player);

    protected abstract void handle(BuildingRodResultPacket packet);

    protected abstract void handle(ChargeCollectorIncomingChargePacket packet, Player player);

    protected abstract void handle(ControlValveFilterItemPacket packet);

    protected abstract void handle(ControlValveFilterPacket packet);

    protected abstract void handle(ControlValveInitPacket packet);

    protected abstract void handle(CreativeLaserInitPacket packet);

    protected abstract void handle(EnergyWeaponReloadPacket packet, Player player);

    protected abstract void handle(GiantAnvilShockEffectPacket packet, Player player);

    protected abstract void handle(InspectionStateChangedPacket packet);

    protected abstract void handle(IonoCraftBackpackFlyingPacket packet);

    protected abstract void handle(MachineEnableFilterPacket packet);

    protected abstract void handle(MachineOutputDirectionPacket packet);

    protected abstract void handle(MagnetAnvilAnimationPacket packet);

    protected abstract void handle(MutedSoundSyncPacket packet);

    protected abstract void handle(OverseerSyncPacket packet);

    protected abstract void handle(OverworldLikeCollapsePacket packet);

    protected abstract void handle(OverworldLikeSkyStatePacket packet);

    protected abstract void handle(PowerGridRemovePacket packet);

    protected abstract void handle(PowerGridSyncChunkPacket packet);

    protected abstract void handle(PowerGridSyncPacket packet);

    protected abstract void handle(QuenchedOutMusicPacket packet);

    protected abstract void handle(RedstoneEmpEffectPacket packet, Player player);

    protected abstract void handle(RedstoneWirePowerSyncPacket packet, Player player);

    protected abstract void handle(ResonanceMiningEffectPacket packet);

    protected abstract void handle(RuinsEditScreenPacket packet);

    protected abstract void handle(ScreenShakePacket packet);

    protected abstract void handle(SliderInitPacket packet);

    protected abstract void handle(SlotDisableChangePacket packet);

    protected abstract void handle(SlotFilterChangePacket packet);

    protected abstract void handle(SlotFilterMaxStackSizeChangePacket packet);

    protected abstract void handle(SpacetimeSupercomputerBlockEntitySyncPacket packet, Player player);

    protected abstract void handle(StructureDataSyncPacket packet);

    protected abstract void handle(StructurePreviewResponsePacket packet);

    protected abstract void handle(StructureScannerFileResultPacket packet);

    protected abstract void handle(StructureScannerRangeSyncPacket packet, Player player);

    protected abstract void handle(StructureScannerStatusPacket packet);

    protected abstract void handle(TeslaFilterSyncPacket packet);

    protected abstract void handle(WeaponChargeProgressPacket packet);
}
