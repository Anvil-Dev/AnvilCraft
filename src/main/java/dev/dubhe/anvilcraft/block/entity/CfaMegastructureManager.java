package dev.dubhe.anvilcraft.block.entity;

import com.mojang.serialization.Codec;
import dev.dubhe.anvilcraft.util.TriggerUtil;
import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.api.power.PowerComponentType;
import dev.dubhe.anvilcraft.block.entity.celestial.CelestialRefactorOption;
import dev.dubhe.anvilcraft.block.entity.celestial.CelestialRefactorRegistry;
import dev.dubhe.anvilcraft.block.entity.celestial.Megastructure;
import dev.dubhe.anvilcraft.block.entity.celestial.SpecialCelestialBodyData;
import dev.dubhe.anvilcraft.block.entity.megastructure.AcceleratorHandler;
import dev.dubhe.anvilcraft.block.entity.megastructure.IMegastructureHandler;
import dev.dubhe.anvilcraft.block.entity.megastructure.WormholeStabilizerHandler;
import dev.dubhe.anvilcraft.init.ModMegastructures;
import dev.dubhe.anvilcraft.init.registry.ModRegistries;
import lombok.Getter;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

public class CfaMegastructureManager {
    private static final Codec<Map<Identifier, ItemStack>> MATERIALS_CODEC = Codec.unboundedMap(Identifier.CODEC, ItemStack.OPTIONAL_CODEC);
    private final Map<Identifier, ItemStack> builtMaterials = new LinkedHashMap<>();
    private @Nullable Identifier activeMegastructureId;
    private int legacyActiveMegastructureIndex = -1;
    private @Nullable String legacyActiveMegastructureName;
    private int legacyActiveMegastructureRing = -1;

    private final Map<Identifier, IMegastructureHandler> handlers = new LinkedHashMap<>();
    @Getter
    private final AcceleratorHandler acceleratorHandler;

    public CfaMegastructureManager() {
        for (Megastructure megastructure : ModRegistries.MEGASTRUCTURE) {
            IMegastructureHandler previous = this.handlers.put(megastructure.id(), megastructure.createHandler());
            if (previous != null) {
                throw new IllegalStateException("Duplicate megastructure handler: " + megastructure.id());
            }
        }
        IMegastructureHandler accelerator = this.handlers.get(ModMegastructures.STELLAR_EVOLUTION_ACCELERATOR.getId());
        if (!(accelerator instanceof AcceleratorHandler handler)) {
            throw new IllegalStateException("Stellar evolution accelerator handler was not registered");
        }
        this.acceleratorHandler = handler;
    }

    public boolean hasActiveMegastructure() {
        return this.activeMegastructureId != null
            || this.legacyActiveMegastructureName != null
            || this.legacyActiveMegastructureIndex >= 0;
    }

    public @Nullable Identifier getActiveId(CelestialForgingAnvilBlockEntity be) {
        this.resolveLegacyIdentity(be);
        return this.activeMegastructureId;
    }

    @Nullable
    public IMegastructureHandler getActiveHandler(CelestialForgingAnvilBlockEntity be) {
        Identifier id = this.getActiveId(be);
        return id == null ? null : this.handlers.get(id);
    }

    @Nullable
    public CelestialRefactorOption getActiveOption(CelestialForgingAnvilBlockEntity be) {
        Identifier id = this.getActiveId(be);
        if (id == null) return null;
        return CelestialRefactorRegistry.getOption(
            id,
            be.getCelestialBodyData(),
            be.isAmplify(),
            be.getPlanetaryResourceSet()
        );
    }

    @Nullable
    @SuppressWarnings("unchecked")
    public <T extends IMegastructureHandler> T findHandler(Class<T> type) {
        for (IMegastructureHandler handler : this.handlers.values()) {
            if (type.isInstance(handler)) return (T) handler;
        }
        return null;
    }

    public WormholeStabilizerHandler getWormholeHandler() {
        return Objects.requireNonNull(
            this.findHandler(WormholeStabilizerHandler.class), "Wormhole handler was not registered"
        );
    }

    private boolean isLandingMode(CelestialForgingAnvilBlockEntity be) {
        return be.isAmplifierPresent()
            && be.getCelestialBodyData() instanceof SpecialCelestialBodyData special
            && special.landing() != null;
    }

    private boolean isActiveOptionSupported(CelestialForgingAnvilBlockEntity be) {
        CelestialRefactorOption option = this.getActiveOption(be);
        return option != null && CelestialRefactorRegistry.isRingSupported(option.ring(), be.isAmplify());
    }

    public void serverTick(CelestialForgingAnvilBlockEntity be) {
        if (this.isLandingMode(be)) {
            this.clearAllLaserRequirements(be);
            return;
        }
        if (this.hasActiveMegastructure()) {
            IMegastructureHandler active = this.getActiveHandler(be);
            boolean activeSupported = active != null && this.isActiveOptionSupported(be);
            if (activeSupported) {
                active.serverTick(be);
                this.syncLaserRequirements(be);
            } else {
                if (active != null) {
                    active.onPause(be);
                }
                this.clearAllLaserRequirements(be);
            }
        }
        for (Megastructure megastructure : ModRegistries.MEGASTRUCTURE) {
            if (!megastructure.auxiliary()) continue;
            IMegastructureHandler handler = this.handlers.get(megastructure.id());
            if (handler != null) {
                handler.serverTick(be);
            }
        }
    }

    public void syncLaserRequirements(CelestialForgingAnvilBlockEntity be) {
        IMegastructureHandler active = this.getActiveHandler(be);
        if (active == null || this.isLandingMode(be) || !this.isActiveOptionSupported(be)) {
            this.clearAllLaserRequirements(be);
            return;
        }
        var lasers = CfaInterfaceScanner.findLaserInterfaces(be.getLevel(), be.getBlockPos());
        IMegastructureHandler.LaserRequirement requirement = active.getLaserRequirement();
        for (var laser : lasers) {
            laser.setLaserRequirement(requirement.level(), requirement.gamma());
        }
    }

    private void clearAllLaserRequirements(CelestialForgingAnvilBlockEntity be) {
        var lasers = CfaInterfaceScanner.findLaserInterfaces(be.getLevel(), be.getBlockPos());
        for (var laser : lasers) {
            laser.setLaserRequirement(0, false);
        }
    }

    private void synchronizeRegistryHandlers() {
        for (Megastructure definition : ModRegistries.MEGASTRUCTURE) {
            if (!this.handlers.containsKey(definition.id())) {
                this.handlers.put(definition.id(), definition.createHandler());
            }
        }
    }

    public boolean canBuild(CelestialRefactorOption option, CelestialForgingAnvilBlockEntity be) {
        this.synchronizeRegistryHandlers();
        if (!be.isLocked() || be.isSearching() || be.isAcceleratorActive() || be.getCelestialBodyData() == null) {
            return false;
        }
        boolean currentOption = be.getClientVisibleOptions().stream()
            .anyMatch(candidate -> candidate.id().equals(option.id()) && candidate.ring() == option.ring());
        if (!currentOption) return false;
        IMegastructureHandler handler = this.handlers.get(option.id());
        if (handler == null) return false;
        if (option.auxiliary()) {
            return !handler.isAuxiliaryActive(be) && !this.isRingOccupied(option.ring(), be);
        }
        return !this.hasActiveMegastructure()
            && this.getActiveAuxiliaryOptionForRing(be, option.ring()) == null;
    }

    private boolean isRingOccupied(int ring, CelestialForgingAnvilBlockEntity be) {
        CelestialRefactorOption primary = this.getActiveOption(be);
        return (primary != null && primary.ring() == ring)
            || this.getActiveAuxiliaryOptionForRing(be, ring) != null;
    }

    public @Nullable CelestialRefactorOption getActiveAuxiliaryOptionForRing(
        CelestialForgingAnvilBlockEntity be,
        int ring
    ) {
        this.synchronizeRegistryHandlers();
        boolean acceleratorVisited = false;
        for (Megastructure definition : ModRegistries.MEGASTRUCTURE) {
            if (!definition.auxiliary()) continue;
            IMegastructureHandler handler = this.handlers.get(definition.id());
            if (handler == null || !handler.isAuxiliaryActive(be)) continue;
            acceleratorVisited |= handler == this.acceleratorHandler;
            CelestialRefactorOption option = CelestialRefactorRegistry.getOption(
                definition.id(),
                be.getCelestialBodyData(),
                be.isAmplify(),
                be.getPlanetaryResourceSet()
            );
            if (option != null && option.ring() == ring) return option;
        }
        if (!acceleratorVisited && this.acceleratorHandler.isAuxiliaryActive(be)) {
            CelestialRefactorOption option = CelestialRefactorRegistry.getOption(
                ModMegastructures.STELLAR_EVOLUTION_ACCELERATOR.getId(),
                be.getCelestialBodyData(),
                be.isAmplify(),
                be.getPlanetaryResourceSet()
            );
            if (option != null && option.ring() == ring) return option;
        }
        return null;
    }

    public void unload(CelestialForgingAnvilBlockEntity be) {
        this.synchronizeRegistryHandlers();
        for (IMegastructureHandler handler : this.handlers.values()) {
            handler.onUnload(be);
        }
    }

    public void buildMegastructure(CelestialRefactorOption option, CelestialForgingAnvilBlockEntity be) {
        if (!this.canBuild(option, be)) return;
        this.builtMaterials.put(option.id(), option.material().copyWithCount(option.materialCount()));
        IMegastructureHandler handler = this.handlers.get(option.id());
        if (option.auxiliary()) {
            if (handler != null) {
                handler.onBuild(be);
            }
            return;
        }
        if (this.hasActiveMegastructure()) return;
        this.activeMegastructureId = option.id();
        this.clearLegacyIdentity();
        if (handler != null) {
            handler.onBuild(be);
        }
        if (option.megastructure().startsWith("dyson_sphere") && be.getLevel() != null) {
            TriggerUtil.dysonSphere(be.getLevel(), be.getBlockPos());
        }
    }

    public void clearMegastructure(CelestialForgingAnvilBlockEntity be) {
        this.builtMaterials.remove(this.getActiveId(be));
        if (this.hasActiveMegastructure()) {
            IMegastructureHandler handler = this.getActiveHandler(be);
            if (handler != null) {
                handler.onClear(be);
            }
        }
        this.activeMegastructureId = null;
        this.clearLegacyIdentity();
        this.clearAllLaserRequirements(be);
    }

    public void clearOtherMegastructures(CelestialForgingAnvilBlockEntity be) {
        IMegastructureHandler active = this.getActiveHandler(be);
        if (active != null && active != this.acceleratorHandler) {
            this.builtMaterials.remove(this.activeMegastructureId);
            active.onClear(be);
            this.activeMegastructureId = null;
            this.clearLegacyIdentity();
        } else if (active == null && this.hasActiveMegastructure()) {
            this.builtMaterials.remove(this.activeMegastructureId);
            this.activeMegastructureId = null;
            this.clearLegacyIdentity();
        }
        for (Megastructure definition : ModRegistries.MEGASTRUCTURE) {
            if (!definition.auxiliary()) continue;
            IMegastructureHandler handler = this.handlers.get(definition.id());
            if (handler != null && handler != this.acceleratorHandler && handler.isAuxiliaryActive(be)) {
                this.builtMaterials.remove(definition.id());
                handler.onClear(be);
            }
        }
        this.clearAllLaserRequirements(be);
    }

    public void clearAuxiliaryMegastructures(CelestialForgingAnvilBlockEntity be) {
        boolean acceleratorCleared = false;
        for (Megastructure definition : ModRegistries.MEGASTRUCTURE) {
            if (!definition.auxiliary()) continue;
            IMegastructureHandler handler = this.handlers.get(definition.id());
            this.builtMaterials.remove(definition.id());
            if (handler != null && handler.isAuxiliaryActive(be)) {
                handler.onClear(be);
                acceleratorCleared |= handler == this.acceleratorHandler;
            }
        }
        if (!acceleratorCleared && this.acceleratorHandler.isAuxiliaryActive(be)) {
            this.builtMaterials.remove(ModMegastructures.STELLAR_EVOLUTION_ACCELERATOR.getId());
            this.acceleratorHandler.onClear(be);
        }
    }

    public void clearAllMegastructures(CelestialForgingAnvilBlockEntity be) {
        this.builtMaterials.clear();
        for (Megastructure megastructure : ModRegistries.MEGASTRUCTURE) {
            if (!megastructure.auxiliary()) continue;
            IMegastructureHandler handler = this.handlers.get(megastructure.id());
            if (handler != null) {
                handler.onClear(be);
            }
        }
        this.clearMegastructure(be);
    }

    public void refundBuiltMaterials(CelestialForgingAnvilBlockEntity be, Player player) {
        Identifier activeId = this.getActiveId(be);
        if (activeId != null) this.refundMaterials(activeId, player);
        this.synchronizeRegistryHandlers();
        for (Megastructure definition : ModRegistries.MEGASTRUCTURE) {
            IMegastructureHandler handler = this.handlers.get(definition.id());
            if (definition.auxiliary() && handler != null && handler.isAuxiliaryActive(be)) {
                this.refundMaterials(definition.id(), player);
            }
        }
    }

    public void discardBuiltMaterials(Identifier id) {
        this.builtMaterials.remove(id);
    }

    private void refundMaterials(Identifier id, Player player) {
        ItemStack materials = this.builtMaterials.get(id);
        if (materials == null) materials = CfaMegastructureManager.legacyMaterials(id);
        if (materials.isEmpty()) return;
        this.builtMaterials.put(id, ItemStack.EMPTY);
        ItemStack refund = materials.copyWithCount(materials.getCount() / 2);
        if (!refund.isEmpty() && !player.getInventory().add(refund)) player.drop(refund, false, Prediction.SERVER_ONLY);
    }

    private static ItemStack legacyMaterials(Identifier id) {
        if (!id.getNamespace().equals(AnvilCraft.MOD_ID)) return ItemStack.EMPTY;
        Megastructure definition = ModRegistries.MEGASTRUCTURE.getValue(id);
        if (definition == null) return ItemStack.EMPTY;
        int count = switch (id.getPath()) {
            case "planet_excavator", "planet_exctractor", "dyson_sphere_small" -> 16;
            case "eco_station", "temple" -> 64;
            case "monolith_deployer" -> 1;
            case "giant_planet_exctractor", "dyson_sphere_large" -> 32;
            case "dyson_sphere_brown_dwarf", "stellar_ring_collider", "penrose_sphere", "stellar_evolution_accelerator" -> 8;
            case "magnetar_coil", "wormhole_stabilizer" -> 4;
            case "matter_decompressor" -> 2;
            default -> 0;
        };
        return definition.material().copyWithCount(count);
    }

    public void saveAdditional(ValueOutput output) {
        if (!this.builtMaterials.isEmpty()) {
            output.store("builtMegastructureMaterials", MATERIALS_CODEC, this.builtMaterials);
        }
        if (this.activeMegastructureId != null) {
            output.putString("activeMegastructureId", this.activeMegastructureId.toString());
        }
        for (IMegastructureHandler handler : this.handlers.values()) {
            handler.saveAdditional(output);
        }
    }

    public void loadAdditional(ValueInput input) {
        this.builtMaterials.clear();
        this.builtMaterials.putAll(input.read("builtMegastructureMaterials", MATERIALS_CODEC).orElse(Map.of()));
        this.loadActiveIdentity(
            input.getStringOr("activeMegastructureId", ""),
            input.getStringOr("activeMegastructureName", ""),
            input.getIntOr("activeMegastructureRing", -1),
            input.getIntOr("activeMegastructure", -1)
        );
        for (IMegastructureHandler handler : this.handlers.values()) {
            handler.loadAdditional(input);
        }
    }

    public void writeUpdateTag(CompoundTag tag, HolderGetter.Provider registries) {
        if (this.activeMegastructureId != null) {
            tag.putString("activeMegastructureId", this.activeMegastructureId.toString());
        }
        for (IMegastructureHandler handler : this.handlers.values()) {
            handler.writeUpdateTag(tag, registries);
        }
    }

    public void readUpdateTag(CompoundTag tag, HolderGetter.Provider registries) {
        this.loadActiveIdentity(
            tag.getStringOr("activeMegastructureId", ""),
            tag.getStringOr("activeMegastructureName", ""),
            tag.getIntOr("activeMegastructureRing", -1),
            tag.getIntOr("activeMegastructure", -1)
        );
        for (IMegastructureHandler handler : this.handlers.values()) {
            handler.readUpdateTag(tag, registries);
        }
    }

    public int getInputPower(CelestialForgingAnvilBlockEntity be) {
        if (this.isLandingMode(be)) {
            return 0;
        }
        IMegastructureHandler handler = this.getActiveHandler(be);
        return handler != null ? handler.getInputPower(be) : 0;
    }

    public int getOutputPower(CelestialForgingAnvilBlockEntity be) {
        if (this.isLandingMode(be)) {
            return 0;
        }
        IMegastructureHandler handler = this.getActiveHandler(be);
        return handler != null ? handler.getOutputPower(be) : 0;
    }

    /** Returns whether a Dyson sphere is supplying unlimited power during stellar acceleration. */
    public boolean isInfinitePower(CelestialForgingAnvilBlockEntity be) {
        if (!be.isAcceleratorActive() || be.getAcceleratorStage() != 1 || !be.isAmplifierPresent()) {
            return false;
        }
        Identifier id = this.getActiveId(be);
        return ModMegastructures.DYSON_SPHERE_SMALL.getId().equals(id)
            || ModMegastructures.DYSON_SPHERE_LARGE.getId().equals(id);
    }

    public PowerComponentType getComponentType(CelestialForgingAnvilBlockEntity be) {
        IMegastructureHandler handler = this.getActiveHandler(be);
        if (handler != null) return handler.getComponentType();
        return PowerComponentType.CONSUMER;
    }

    public void gridTick(CelestialForgingAnvilBlockEntity be) {
        if (this.isLandingMode(be)) {
            return;
        }
        IMegastructureHandler handler = this.getActiveHandler(be);
        if (handler != null) handler.gridTick(be);
        for (Megastructure megastructure : ModRegistries.MEGASTRUCTURE) {
            if (!megastructure.auxiliary()) continue;
            IMegastructureHandler auxiliary = this.handlers.get(megastructure.id());
            if (auxiliary != null) auxiliary.gridTick(be);
        }
    }

    private void resolveLegacyIdentity(CelestialForgingAnvilBlockEntity be) {
        if (this.activeMegastructureId != null) return;
        if (this.legacyActiveMegastructureName != null) {
            this.activeMegastructureId = CelestialRefactorRegistry.findLegacyId(
                this.legacyActiveMegastructureName,
                this.legacyActiveMegastructureRing,
                be.getCelestialBodyData(),
                be.isAmplify(),
                be.getPlanetaryResourceSet()
            );
        }
        if (this.activeMegastructureId == null && this.legacyActiveMegastructureIndex >= 0) {
            var options = CelestialRefactorRegistry.getOptions(
                be.getCelestialBodyData(),
                be.isAmplify(),
                be.getPlanetaryResourceSet()
            );
            if (this.legacyActiveMegastructureIndex < options.size()) {
                this.activeMegastructureId = options.get(this.legacyActiveMegastructureIndex).id();
            }
        }
        if (this.activeMegastructureId != null) {
            this.clearLegacyIdentity();
        }
    }

    private void loadActiveIdentity(String id, String legacyName, int legacyRing, int legacyIndex) {
        this.activeMegastructureId = id.isEmpty() ? null : Identifier.tryParse(id);
        if (this.activeMegastructureId != null) {
            this.clearLegacyIdentity();
            return;
        }
        this.legacyActiveMegastructureName = legacyName.isEmpty() ? null : legacyName;
        this.legacyActiveMegastructureRing = legacyRing;
        this.legacyActiveMegastructureIndex = legacyIndex;
    }

    private void clearLegacyIdentity() {
        this.legacyActiveMegastructureName = null;
        this.legacyActiveMegastructureRing = -1;
        this.legacyActiveMegastructureIndex = -1;
    }
}
