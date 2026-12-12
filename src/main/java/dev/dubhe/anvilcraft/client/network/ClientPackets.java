package dev.dubhe.anvilcraft.client.network;

import com.google.common.collect.Lists;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.block.RedstoneWireClientPowerCache;
import dev.dubhe.anvilcraft.block.entity.IFilterBlockEntity;
import dev.dubhe.anvilcraft.block.entity.SpacetimeSupercomputerBlockEntity;
import dev.dubhe.anvilcraft.block.entity.StructureScannerBlockEntity;
import dev.dubhe.anvilcraft.client.building.BlueprintClientFiles;
import dev.dubhe.anvilcraft.client.building.BuildingRodClient;
import dev.dubhe.anvilcraft.client.building.BuildingRodItemRenderer;
import dev.dubhe.anvilcraft.client.building.BuildingRodObstructionHighlight;
import dev.dubhe.anvilcraft.client.event.BigRedButtonInputListener;
import dev.dubhe.anvilcraft.client.event.IonoCraftBackpackClientHandler;
import dev.dubhe.anvilcraft.client.event.QuenchedOutMusicHandler;
import dev.dubhe.anvilcraft.client.gui.screen.ActiveSilencerScreen;
import dev.dubhe.anvilcraft.client.gui.screen.BaseMachineScreen;
import dev.dubhe.anvilcraft.client.gui.screen.ControlValveScreen;
import dev.dubhe.anvilcraft.client.gui.screen.CreativeLaserScreen;
import dev.dubhe.anvilcraft.client.gui.screen.IFilterScreen;
import dev.dubhe.anvilcraft.client.gui.screen.RuinsScreen;
import dev.dubhe.anvilcraft.client.gui.screen.SliderScreen;
import dev.dubhe.anvilcraft.client.gui.screen.SpacetimeSupercomputerScreen;
import dev.dubhe.anvilcraft.client.gui.screen.StructureScannerScreen;
import dev.dubhe.anvilcraft.client.gui.screen.StructureToolScreen;
import dev.dubhe.anvilcraft.client.gui.screen.TeslaTowerScreen;
import dev.dubhe.anvilcraft.client.hud.EnergyWeaponUseHUD;
import dev.dubhe.anvilcraft.client.overseer.OverseerMapData;
import dev.dubhe.anvilcraft.client.renderer.item.EnergyWeaponFirstPersonRenderer;
import dev.dubhe.anvilcraft.client.support.AnvilParticleManager;
import dev.dubhe.anvilcraft.client.support.InspectionSupport;
import dev.dubhe.anvilcraft.client.support.MagnetAnvilAnimation;
import dev.dubhe.anvilcraft.client.support.OverworldLikeClientState;
import dev.dubhe.anvilcraft.client.support.PowerGridSupport;
import dev.dubhe.anvilcraft.client.support.ScreenShakeManager;
import dev.dubhe.anvilcraft.client.support.SeismicBounceManager;
import dev.dubhe.anvilcraft.client.support.StructureDiskPreviewSupport;
import dev.dubhe.anvilcraft.init.ModSoundEvents;
import dev.dubhe.anvilcraft.inventory.StructureScannerMenu;
import dev.dubhe.anvilcraft.item.weapon.EnergyWeaponReload;
import dev.dubhe.anvilcraft.network.BigRedButtonHoldPacket;
import dev.dubhe.anvilcraft.network.BuildingRodObstructionPacket;
import dev.dubhe.anvilcraft.network.BuildingRodResultPacket;
import dev.dubhe.anvilcraft.network.ChargeCollectorIncomingChargePacket;
import dev.dubhe.anvilcraft.network.ClientPacketHandlers;
import dev.dubhe.anvilcraft.network.ControlValveFilterItemPacket;
import dev.dubhe.anvilcraft.network.ControlValveFilterPacket;
import dev.dubhe.anvilcraft.network.ControlValveInitPacket;
import dev.dubhe.anvilcraft.network.CreativeLaserInitPacket;
import dev.dubhe.anvilcraft.network.EnergyWeaponReloadPacket;
import dev.dubhe.anvilcraft.network.GiantAnvilShockEffectPacket;
import dev.dubhe.anvilcraft.network.InspectionStateChangedPacket;
import dev.dubhe.anvilcraft.network.IonoCraftBackpackFlyingPacket;
import dev.dubhe.anvilcraft.network.MachineEnableFilterPacket;
import dev.dubhe.anvilcraft.network.MachineOutputDirectionPacket;
import dev.dubhe.anvilcraft.network.MagnetAnvilAnimationPacket;
import dev.dubhe.anvilcraft.network.MutedSoundSyncPacket;
import dev.dubhe.anvilcraft.network.OverseerSyncPacket;
import dev.dubhe.anvilcraft.network.OverworldLikeCollapsePacket;
import dev.dubhe.anvilcraft.network.OverworldLikeSkyStatePacket;
import dev.dubhe.anvilcraft.network.PowerGridRemovePacket;
import dev.dubhe.anvilcraft.network.PowerGridSyncChunkPacket;
import dev.dubhe.anvilcraft.network.PowerGridSyncPacket;
import dev.dubhe.anvilcraft.network.QuenchedOutMusicPacket;
import dev.dubhe.anvilcraft.network.RedstoneEmpEffectPacket;
import dev.dubhe.anvilcraft.network.RedstoneWirePowerSyncPacket;
import dev.dubhe.anvilcraft.network.ResonanceMiningEffectPacket;
import dev.dubhe.anvilcraft.network.RuinsEditScreenPacket;
import dev.dubhe.anvilcraft.network.ScreenShakePacket;
import dev.dubhe.anvilcraft.network.ScreenShakePacket.ShakeType;
import dev.dubhe.anvilcraft.network.SliderInitPacket;
import dev.dubhe.anvilcraft.network.SlotDisableChangePacket;
import dev.dubhe.anvilcraft.network.SlotFilterChangePacket;
import dev.dubhe.anvilcraft.network.SlotFilterMaxStackSizeChangePacket;
import dev.dubhe.anvilcraft.network.SpacetimeSupercomputerBlockEntitySyncPacket;
import dev.dubhe.anvilcraft.network.StructureDataSyncPacket;
import dev.dubhe.anvilcraft.network.StructurePreviewResponsePacket;
import dev.dubhe.anvilcraft.network.StructureScannerFileResultPacket;
import dev.dubhe.anvilcraft.network.StructureScannerRangeSyncPacket;
import dev.dubhe.anvilcraft.network.StructureScannerStatusPacket;
import dev.dubhe.anvilcraft.network.TeslaFilterSyncPacket;
import dev.dubhe.anvilcraft.network.WeaponChargeProgressPacket;
import it.unimi.dsi.fastutil.Pair;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.SectionPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

import java.util.concurrent.ThreadLocalRandom;

/** 在客户端主线程更新菜单、世界和特效。 */
@EventBusSubscriber(modid = AnvilCraft.MOD_ID, value = Dist.CLIENT)
public final class ClientPackets extends ClientPacketHandlers {
    private ClientPackets() {
    }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        register(new ClientPackets());
    }

    @Override
    protected void handle(BigRedButtonHoldPacket packet) {
        BigRedButtonInputListener.handleHoldResult(packet.pos(), packet.holdId(), packet.held());
    }

    @Override
    protected void handle(BuildingRodObstructionPacket packet, Player player) {
        BuildingRodObstructionHighlight.show(player.level(), packet.entities());
    }

    @Override
    protected void handle(BuildingRodResultPacket packet) {
        if (packet.complete()) {
            BuildingRodClient.cancel();
            Minecraft.getInstance().gui.hud.setOverlayMessage(
                Component.translatable("message.anvilcraft.building_rod.placed"), false);
        } else if (!packet.placed().isEmpty()) {
            BuildingRodItemRenderer.placedOffhand(packet.placed());
        } else {
            BuildingRodClient.placementConfirmed(packet.seed(), packet.changes());
            BuildingRodItemRenderer.placed();
        }
    }

    @Override
    protected void handle(ChargeCollectorIncomingChargePacket packet, Player player) {
        ClientLevel level = (ClientLevel) player.level();
        Vec3 srcPos = Vec3.atCenterOf(packet.srcPos());
        Vec3 dstPos = Vec3.atCenterOf(packet.dstPos());
        Vec3 offset = dstPos.subtract(srcPos);
        var random = ThreadLocalRandom.current();
        final double dRandom = Math.clamp(random.nextGaussian() + 1, 1, 1.5);
        level.addParticle(
            ParticleTypes.END_ROD,
            srcPos.x + Math.clamp(random.nextGaussian(), 0, 0.3),
            srcPos.y + Math.clamp(random.nextGaussian(), 0, 0.3),
            srcPos.z + Math.clamp(random.nextGaussian(), 0, 0.3),
            (offset.x / 20d) * dRandom,
            (offset.y / 20d) * dRandom,
            (offset.z / 20d) * dRandom
        );
    }

    @Override
    protected void handle(ControlValveFilterItemPacket packet) {
        if (Minecraft.getInstance().gui.screen() instanceof ControlValveScreen screen) {
            screen.setFilterItem(packet.filterItem());
        }
    }

    @Override
    protected void handle(ControlValveFilterPacket packet) {
        if (Minecraft.getInstance().gui.screen() instanceof ControlValveScreen screen) {
            screen.setFilter(packet.index(), packet.fluid());
        }
    }

    @Override
    protected void handle(ControlValveInitPacket packet) {
        if (Minecraft.getInstance().gui.screen() instanceof ControlValveScreen screen) {
            screen.setValue(packet.maxRate());
            screen.setFilter(0, packet.filter());
            screen.setFilterItem(packet.filterItem());
        }
    }

    @Override
    protected void handle(CreativeLaserInitPacket packet) {
        if (!(Minecraft.getInstance().gui.screen() instanceof CreativeLaserScreen screen)) {
            return;
        }
        screen.setValue(packet.level(), packet.lensType(), packet.gamma());
    }

    @Override
    protected void handle(EnergyWeaponReloadPacket packet, Player player) {
        if (packet.weapon().isEmpty()) {
            player.getPersistentData().remove(EnergyWeaponReload.CLIENT_SLOT);
        } else {
            player.getPersistentData().putInt(EnergyWeaponReload.CLIENT_SLOT, packet.slot());
        }
        EnergyWeaponFirstPersonRenderer.updateReload(packet.weapon(), packet.capacitor(), packet.ticks(), packet.slot());
    }

    @Override
    protected void handle(GiantAnvilShockEffectPacket packet, Player player) {
        if (AnvilCraft.CLIENT_CONFIG.effects.displayGiantAnvilShockBlockBounceAnimation) {
            SeismicBounceManager.getInstance().triggerShock(packet.centerPos(), packet.radius());
        }
        if (AnvilCraft.CLIENT_CONFIG.effects.displayGiantAnvilShockParticles) {
            AnvilParticleManager.giantAnvilShock((ClientLevel) player.level(), packet.centerPos(), packet.radius());
        }
        if (AnvilCraft.CLIENT_CONFIG.effects.playGiantAnvilShockSound) {
            var sound = packet.isResin() ? ModSoundEvents.GIANT_ANVIL_RESIN_SHOCK : ModSoundEvents.GIANT_ANVIL_SHOCK;
            player.level().playSound(player, packet.centerPos().above(2), sound.get(), SoundSource.BLOCKS,
                packet.isResin() ? 2 : 1.8f, packet.pitch());
        }
    }

    @Override
    protected void handle(InspectionStateChangedPacket packet) {
        InspectionSupport.INSTANCE.changeStateClient(packet.id(), packet.state());
    }

    @Override
    protected void handle(IonoCraftBackpackFlyingPacket packet) {
        IonoCraftBackpackClientHandler.onFlyingSync(packet.playerId(), packet.flying());
    }

    @Override
    protected void handle(MachineEnableFilterPacket packet) {
        if (Minecraft.getInstance().gui.screen() instanceof IFilterScreen<?> screen) {
            screen.setFilterEnabled(packet.filterEnabled());
            screen.flush();
        }
    }

    @Override
    protected void handle(MachineOutputDirectionPacket packet) {
        if (!(Minecraft.getInstance().gui.screen() instanceof BaseMachineScreen<?> screen)) {
            return;
        }
        if (screen.getDirectionButton() == null) {
            return;
        }
        screen.getDirectionButton().setDirection(packet.direction());
    }

    @Override
    protected void handle(MagnetAnvilAnimationPacket packet) {
        MagnetAnvilAnimation.start(packet.start(), packet.end(), packet.state(), packet.requiresMagnet());
    }

    @Override
    protected void handle(MutedSoundSyncPacket packet) {
        if (!(Minecraft.getInstance().gui.screen() instanceof ActiveSilencerScreen screen)) {
            return;
        }
        screen.handleSync(packet.sounds());
    }

    @Override
    protected void handle(OverseerSyncPacket packet) {
        OverseerMapData.update(packet);
    }

    @Override
    protected void handle(OverworldLikeCollapsePacket packet) {
        OverworldLikeClientState.beginCollapse(packet.elapsedTicks());
    }

    @Override
    protected void handle(OverworldLikeSkyStatePacket packet) {
        OverworldLikeClientState.update(packet.generation(), packet.visualSeed(), packet.orbitEpochGameTime(), packet.phase());
    }

    @Override
    protected void handle(PowerGridRemovePacket packet) {
        PowerGridSupport.removeGrid(packet.grid());
    }

    @Override
    protected void handle(PowerGridSyncChunkPacket packet) {
        PowerGridSupport.mergeSyncChunk(packet);
    }

    @Override
    protected void handle(PowerGridSyncPacket packet) {
        PowerGridSupport.acceptGrid(packet.grid());
    }

    @Override
    protected void handle(QuenchedOutMusicPacket packet) {
        if (packet.start()) {
            QuenchedOutMusicHandler.start(packet.pos());
        } else {
            QuenchedOutMusicHandler.stop(packet.pos());
        }
    }

    @Override
    protected void handle(RedstoneEmpEffectPacket packet, Player player) {
        if (!AnvilCraft.CLIENT_CONFIG.effects.displayRedstoneEmpParticles) {
            return;
        }
        AnvilParticleManager.redstoneEmp((ClientLevel) player.level(), packet.centerPos(), packet.radius(), packet.affectedTorches());
    }

    @Override
    protected void handle(RedstoneWirePowerSyncPacket packet, Player player) {
        if (!player.level().isClientSide()) {
            return;
        }
        var dirtySections = RedstoneWireClientPowerCache.apply(player.level(), packet);
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.level != player.level()) {
            return;
        }
        for (long section : dirtySections) {
            int sx = SectionPos.x(section);
            int sy = SectionPos.y(section);
            int sz = SectionPos.z(section);
            minecraft.level.setSectionRangeDirty(sx, sy, sz, sx, sy, sz);
        }
    }

    @Override
    protected void handle(ResonanceMiningEffectPacket packet) {
        if (packet.durationTicks() > 0) {
            SeismicBounceManager.getInstance().startResonance(packet.pos(), packet.durationTicks());
        } else {
            SeismicBounceManager.getInstance().stopResonance(packet.pos());
        }
    }

    @Override
    protected void handle(RuinsEditScreenPacket packet) {
        RuinsScreen.open(packet.pos(), packet.drops(), packet.fragile(), packet.suggestions());
    }

    @Override
    protected void handle(ScreenShakePacket packet) {
        ShakeType[] types = ShakeType.values();
        if (packet.shakeOrdinal() < 0 || packet.shakeOrdinal() >= types.length) {
            return;
        }
        ScreenShakeManager.getInstance().trigger(
            new Vec3(packet.x(), packet.y(), packet.z()), packet.radius(), types[packet.shakeOrdinal()]);
    }

    @Override
    protected void handle(SliderInitPacket packet) {
        if (!(Minecraft.getInstance().gui.screen() instanceof SliderScreen screen)) {
            return;
        }
        screen.setValue(packet.value());
    }

    @Override
    protected void handle(SlotDisableChangePacket packet) {
        if (!(Minecraft.getInstance().gui.screen() instanceof IFilterScreen<?> screen)) {
            return;
        }
        screen.setSlotDisabled(packet.index(), packet.state());
    }

    @Override
    protected void handle(SlotFilterChangePacket packet) {
        if (!(Minecraft.getInstance().gui.screen() instanceof IFilterScreen<?> screen)) {
            return;
        }
        screen.setFilter(packet.index(), packet.filter());
    }

    @Override
    protected void handle(SlotFilterMaxStackSizeChangePacket packet) {
        if (!(Minecraft.getInstance().gui.screen() instanceof IFilterScreen<?> screen)) {
            return;
        }
        IFilterBlockEntity filter = screen.getFilterMenu().getFilterBlockEntity();
        filter.setSlotLimit(packet.index(), packet.maxStackSize());
    }

    @Override
    protected void handle(SpacetimeSupercomputerBlockEntitySyncPacket packet, Player player) {
        if (player.level().getBlockEntity(packet.pos()) instanceof SpacetimeSupercomputerBlockEntity
            && Minecraft.getInstance().gui.screen() instanceof SpacetimeSupercomputerScreen screen) {
            screen.updateGui();
        }
    }

    @Override
    protected void handle(StructureDataSyncPacket packet) {
        if (Minecraft.getInstance().gui.screen() instanceof StructureToolScreen structureToolScreen) {
            structureToolScreen.setStructureData(packet.structureData());
        }
    }

    @Override
    protected void handle(StructurePreviewResponsePacket packet) {
        StructureDiskPreviewSupport.receiveStructureData(packet.structureUuid(), packet.structureData());
    }

    @Override
    protected void handle(StructureScannerFileResultPacket packet) {
        BlueprintClientFiles.receive(packet);
    }

    @Override
    protected void handle(StructureScannerRangeSyncPacket packet, Player player) {
        if (Minecraft.getInstance().gui.screen() == null) {
            return;
        }

        if (player.containerMenu instanceof StructureScannerMenu menu) {
            StructureScannerBlockEntity blockEntity = menu.getBlockEntity();

            blockEntity.getRangeX().fromIndex(packet.rangeX());
            blockEntity.getRangeY().fromIndex(packet.rangeY());
            blockEntity.getRangeZ().fromIndex(packet.rangeZ());
        }
    }

    @Override
    protected void handle(StructureScannerStatusPacket packet) {
        if (Minecraft.getInstance().gui.screen() instanceof StructureScannerScreen screen
            && screen.getMenu().containerId == packet.containerId()) {
            screen.showStatus(packet.message());
        }
    }

    @Override
    protected void handle(TeslaFilterSyncPacket packet) {
        if (!(Minecraft.getInstance().gui.screen() instanceof TeslaTowerScreen screen)) {
            return;
        }
        screen.handleSync(Lists.transform(packet.filters(), data -> Pair.of(data.filter(), data.extra())));
    }

    @Override
    protected void handle(WeaponChargeProgressPacket packet) {
        EnergyWeaponUseHUD.update(packet);
    }
}
