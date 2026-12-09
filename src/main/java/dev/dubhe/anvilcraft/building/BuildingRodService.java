package dev.dubhe.anvilcraft.building;

import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.block.RedstoneWireBlock;
import dev.dubhe.anvilcraft.block.RedstoneWireNetworkManager;
import dev.dubhe.anvilcraft.block.UseItemOnBlock;
import dev.dubhe.anvilcraft.block.cake.LargeCakeBlock;
import dev.dubhe.anvilcraft.block.entity.TradingStationBlockEntity;
import dev.dubhe.anvilcraft.block.laser.LensBlock;
import dev.dubhe.anvilcraft.building.BuildingPlan.Cell;
import dev.dubhe.anvilcraft.building.BuildingPlan.Group;
import dev.dubhe.anvilcraft.entity.CauldronOutletEntity;
import dev.dubhe.anvilcraft.entity.FallingSpectralBlockEntity;
import dev.dubhe.anvilcraft.entity.MagnetizedNodeEntity;
import dev.dubhe.anvilcraft.entity.SlidingBlockEntity;
import dev.dubhe.anvilcraft.init.block.ModBlocks;
import dev.dubhe.anvilcraft.init.item.ModComponents;
import dev.dubhe.anvilcraft.init.item.ModItems;
import dev.dubhe.anvilcraft.item.BuildingRodItem;
import dev.dubhe.anvilcraft.item.block.LargeCakeBlockItem;
import dev.dubhe.anvilcraft.network.BuildingRodResultPacket;
import dev.dubhe.anvilcraft.util.StructureLoadUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Prediction;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.CommandBlockEntity;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;

public final class BuildingRodService {
    private static final Map<ServerPlayer, Selection> SELECTIONS = new WeakHashMap<>();
    private static final Map<ServerPlayer, Confirmation> CONFIRMATIONS = new WeakHashMap<>();

    private record Confirmation(ResourceKey<Level> dimension, ItemStack disk, ItemStack rod, List<Cell> cells,
                                List<CompoundTag> entities, List<ItemStack> materials, boolean partial, long expiresAt) {
        boolean matches(
            ServerPlayer player, List<Cell> planned, List<EntityBuildAdapter.Planned> plannedEntities,
            List<ItemStack> supplied, boolean allowPartial
        ) {
            if (this.dimension != player.level().dimension() || this.rod != BuildingRodItem.heldRod(player)
                || this.partial != allowPartial || player.level().getGameTime() > this.expiresAt
                || !ItemStack.isSameItemSameComponents(this.disk, BuildingRodItem.material(player))
                || this.cells.size() != planned.size() || this.entities.size() != plannedEntities.size()
                || this.materials.size() != supplied.size()) return false;
            for (int i = 0; i < planned.size(); i++) {
                Cell expected = this.cells.get(i);
                Cell current = planned.get(i);
                if (!expected.pos().equals(current.pos()) || !expected.state().equals(current.state())
                    || !sameConfig(expected.config(), current.config())
                    || expected.contents().size() != current.contents().size()) return false;
                for (int slot = 0; slot < expected.contents().size(); slot++) {
                    var first = expected.contents().get(slot);
                    var second = current.contents().get(slot);
                    if (first.slot() != second.slot() || !ItemStack.matches(first.stack(), second.stack())) return false;
                }
            }
            for (int i = 0; i < plannedEntities.size(); i++) {
                if (!this.entities.get(i).equals(plannedEntities.get(i).entityNbt())) return false;
            }
            for (int i = 0; i < supplied.size(); i++) {
                if (!ItemStack.matches(this.materials.get(i), supplied.get(i))) return false;
            }
            return true;
        }

        private static boolean sameConfig(CompoundTag expected, CompoundTag current) {
            if (expected.equals(current)) return true;
            return BlueprintRuntimeData.stripped(expected).equals(BlueprintRuntimeData.stripped(current));
        }
    }

    private record Selection(BlockPos first, Direction face, @Nullable BlockHitResult hit,
                             ResourceKey<Level> dimension, ItemStack material, long seed) {
    }

    public static void start(ServerPlayer player, BlockPos first, Direction face, @Nullable BlockHitResult hit) {
        start(player, first, face, hit, 0);
    }

    public static void start(ServerPlayer player, BlockPos first, Direction face, @Nullable BlockHitResult hit, long seed) {
        SELECTIONS.remove(player);
        if (!BuildingRodItem.isHeld(player) || !withinReach(player, first, 0) || !canModify(player, first)) return;
        if (hit != null && (!withinReach(player, hit.getBlockPos(), 1)
            || !Double.isFinite(hit.getLocation().lengthSqr())
            || player.getEyePosition().distanceToSqr(hit.getLocation()) > Math.pow(player.blockInteractionRange() + 1, 2))) {
            return;
        }
        SELECTIONS.put(player, new Selection(first.immutable(), face, hit, player.level().dimension(),
            BuildingRodItem.material(player).copyWithCount(1), seed));
    }

    private BuildingRodService() {
    }

    public static long volume(BlockPos first, BlockPos last) {
        return (Math.abs((long) first.getX() - last.getX()) + 1)
            * (Math.abs((long) first.getY() - last.getY()) + 1)
            * (Math.abs((long) first.getZ() - last.getZ()) + 1);
    }

    public static void box(ServerPlayer player, BlockPos first, BlockPos last, Direction face) {
        box(player, first, last, face, null);
    }

    public static void box(ServerPlayer player, BlockPos first, BlockPos last, Direction face, @Nullable BlockHitResult hit) {
        box(player, first, last, face, hit, 0);
    }

    public static void box(ServerPlayer player, BlockPos first, BlockPos last, Direction face, @Nullable BlockHitResult hit, long seed) {
        ItemStack held = BuildingRodItem.material(player);
        if (!BuildingRodItem.isHeld(player) || !BuildingRodItem.isPlacementMaterial(held)) return;
        Selection selection = SELECTIONS.remove(player);
        if (!withinReach(player, last, 0)) return;
        final BlockHitResult endHit = selection != null ? hit : null;
        if (selection != null) {
            if (!selection.first().equals(first) || selection.dimension() != player.level().dimension()
                || !ItemStack.isSameItemSameComponents(selection.material(), held)) return;
            face = selection.face();
            hit = selection.hit();
            seed = selection.seed();
        } else {
            if (!withinReach(player, first, 0)) return;
            if (hit != null && (!withinReach(player, hit.getBlockPos(), 1)
                || !Double.isFinite(hit.getLocation().lengthSqr())
                || player.getEyePosition().distanceToSqr(hit.getLocation()) > Math.pow(player.blockInteractionRange() + 1, 2))) {
                return;
            }
        }
        if (volume(first, last) > AnvilCraft.CONFIG.equipment.buildingRodMaxBlocks) {
            message(player, "too_many");
            return;
        }
        if (!(held.getItem() instanceof BlockItem) && !held.is(ModItems.FILTER)) {
            BuildingRodFluids.place(player, first, last, seed);
            return;
        }
        List<Group> groups = held.is(ModItems.FILTER) ? BuildingRodPattern.plan(player, held, first, last, face, seed)
            : planBlocks(player, held, first, last, face, hit, endHit);
        if (groups == null) {
            message(player, "blocked");
            return;
        }
        commit(player, groups, seed);
    }

    public static List<Cell> preview(Player player, BlockPos first, BlockPos last, Direction face, @Nullable BlockHitResult hit) {
        return preview(player, first, last, face, hit, null, 0);
    }

    public static List<Cell> preview(Player player, BlockPos first, BlockPos last, Direction face,
                                     @Nullable BlockHitResult hit, long seed) {
        return preview(player, first, last, face, hit, null, seed);
    }

    public static List<Cell> preview(Player player, BlockPos first, BlockPos last, Direction face,
                                     @Nullable BlockHitResult hit, @Nullable BlockHitResult endHit, long seed) {
        ItemStack held = BuildingRodItem.material(player);
        if (!BuildingRodItem.isPlacementMaterial(held)
            || volume(first, last) > AnvilCraft.CONFIG.equipment.buildingRodMaxBlocks) return List.of();
        if (!(held.getItem() instanceof BlockItem) && !held.is(ModItems.FILTER)) {
            return BuildingRodFluids.preview(player, first, last);
        }
        List<Group> groups = held.is(ModItems.FILTER) ? BuildingRodPattern.plan(player, held, first, last, face, seed)
            : planBlocks(player, held, first, last, face, hit, endHit);
        return groups == null ? List.of() : groups.stream().flatMap(group -> group.cells.stream()).toList();
    }

    @Nullable
    static List<Group> planBlocks(Player player, ItemStack held, BlockPos first, BlockPos last,
                                 Direction face, @Nullable BlockHitResult hit, @Nullable BlockHitResult endHit) {
        return BuildingBlockPlanner.planBlocks(player, held, first, last, face, hit, endHit);
    }

    public static List<Cell> singlePlacement(UseOnContext use) {
        return BuildingBlockPlanner.singlePlacement(use);
    }

    public static void blueprint(ServerPlayer player, BlockPos anchor, Rotation rotation, Mirror mirror, boolean partial) {
        blueprints(player, anchor, anchor, rotation, mirror, partial);
    }

    public static void blueprints(
        ServerPlayer player, BlockPos anchor, BlockPos last, Rotation rotation, Mirror mirror, boolean partial
    ) {
        if (!BuildingRodItem.isHeld(player) || !BuildingRodItem.material(player).is(ModItems.STRUCTURE_DISK)) return;
        var disk = BuildingRodItem.material(player).get(ModComponents.STRUCTURE_DISK_DATA);
        if (disk == null || !withinReach(player, anchor, 26) || !withinReach(player, last, 26)) return;
        CompoundTag tag = StructureLoadUtil.readStructureFileOnServer(player.level(), disk.file());
        if (tag == null) return;
        try {
            StructureSnapshot snapshot = BlueprintNormalizer.load(tag, player.registryAccess(), disk.direction(), disk.upsideDown());
            if (!partial && !player.isCreative()
                && snapshot.blocks().stream().anyMatch(entry -> snapshot.stateOf(entry).is(ModBlocks.WIP_BLOCK))) {
                message(player, "wip_block");
                return;
            }
            BlueprintPlacement placement = new BlueprintPlacement(anchor, rotation, mirror);
            List<BlueprintPlacement> placements = placement.tile(snapshot, last);
            if (placements.isEmpty()) {
                message(player, "too_many");
                return;
            }
            List<Group> allGroups = new ArrayList<>();
            List<Group> deferredGroups = new ArrayList<>();
            Map<BlockPos, BlockState> declared = new LinkedHashMap<>();
            List<BlueprintTicks.Entry> ticks = new ArrayList<>();
            for (BlueprintPlacement copy : placements) {
                snapshot.ticks().forEach(tick -> ticks.add(tick.at(copy.worldOf(tick.pos()))));
                if (!planBlueprint(player, snapshot, copy, allGroups, deferredGroups, declared, partial)) return;
            }
            if (!deferredGroups.isEmpty()) {
                allGroups.sort(Comparator.comparing(group -> group.multipart != null));
                allGroups.addAll(deferredGroups);
            }
            var undoBounds = placements.getFirst().bounds(snapshot.size());
            undoBounds.encapsulate(placements.getLast().bounds(snapshot.size()));
            boolean complete = commit(player, allGroups, partial, true, declared, ticks, undoBounds, 0);
            if (complete) PacketDistributor.sendToPlayer(player, new BuildingRodResultPacket(true));
        } catch (ConstructionBlueprintException | IllegalArgumentException exception) {
            message(player, "invalid_structure");
        }
    }

    private record BlueprintBlock(BlueprintMultiblocks.PlacedBlock entry, @Nullable Group multipart) {
    }

    @SuppressWarnings("checkstyle:VariableDeclarationUsageDistance")
    private static boolean planBlueprint(
        ServerPlayer player, StructureSnapshot snapshot, BlueprintPlacement placement,
        List<Group> allGroups, List<Group> deferredGroups, Map<BlockPos, BlockState> declared, boolean partial
    ) {
        final BlockPos sourceOrigin = BlueprintBlockConfiguration.sourceOrigin(snapshot);
        final Map<BlockPos, Group> groups = new LinkedHashMap<>();
        List<BlueprintMultiblocks.PlacedBlock> blueprint = BlueprintMultiblocks.expand(snapshot, placement, -1);
        if (partial) {
            blueprint = blueprint.stream().map(entry -> entry.state().is(ModBlocks.WIP_BLOCK)
                ? new BlueprintMultiblocks.PlacedBlock(entry.pos(), Blocks.AIR.defaultBlockState(), Optional.empty())
                : entry).toList();
        }
        blueprint.forEach(entry -> declared.put(entry.pos(), entry.state()));
        Map<BlockPos, BlockPos> cakeMaterials = new LinkedHashMap<>();
        for (var entry : blueprint) {
            if (entry.state().getBlock() instanceof LargeCakeBlock
                && !player.level().getBlockState(entry.pos()).equals(entry.state())) {
                cakeMaterials.putIfAbsent(LargeCakeBlockItem.origin(entry.pos(), entry.state()), entry.pos());
            }
        }
        Map<BlockPos, BlockPos> portalCores = BlueprintIgnition.portalCores(declared);
        Map<BlockPos, BlockPos> localPositions = new LinkedHashMap<>();
        snapshot.blocks().forEach(block -> localPositions.put(placement.worldOf(block.pos()), block.pos()));
        List<BlueprintBlock> blocks = new ArrayList<>();
        Map<BlockPos, Group> multipartSupports = new LinkedHashMap<>();
        for (var partialGroup : BlueprintMultiblocks.partialGroups(snapshot)) {
            Group group = multipartGroup(partialGroup.parts(), placement, blocks);
            deferredGroups.add(group);
            for (var part : partialGroup.parts()) {
                if (!partialGroup.replacementGroups().containsKey(part.pos())) {
                    multipartSupports.put(placement.worldOf(part.pos()), group);
                }
            }
            partialGroup.replacementGroups().forEach((seed, parts) -> {
                if (parts.size() > 1) {
                    Group replacement = multipartGroup(parts, placement, blocks);
                    allGroups.add(replacement);
                    multipartSupports.put(placement.worldOf(seed), replacement);
                }
            });
        }
        for (var entry : blueprint) {
            if (!multipartSupports.containsKey(entry.pos())) {
                blocks.add(new BlueprintBlock(entry, null));
            }
        }
        for (BlueprintBlock block : blocks) {
            var entry = block.entry();
            BlockState state = entry.state();
            if (OrdinaryBlockAdapter.mapping(state) == OrdinaryBlockAdapter.Mapping.AIR) continue;
            BlockPos pos = entry.pos();
            if (!canModify(player, pos)) {
                if (block.multipart() != null) {
                    continue;
                }
                message(player, "blocked");
                return false;
            }
            if (block.multipart() == null && player.level().getBlockState(pos).equals(state)) {
                continue;
            }
            if (block.multipart() == null && !player.level().getBlockState(pos).canBeReplaced()) {
                message(player, "blocked");
                return false;
            }
            BlockPos core = block.multipart() == null && state.getBlock() instanceof LargeCakeBlock
                ? cakeMaterials.get(LargeCakeBlockItem.origin(pos, state))
                : portalCores.getOrDefault(pos, BlueprintMultiblocks.core(pos, state));
            Group group = block.multipart() == null ? groups.computeIfAbsent(core, ignored -> new Group()) : block.multipart();
            group.separateContents = true;
            if (state.is(Blocks.MOVING_PISTON)) {
                CompoundTag source = entry.nbt().orElseThrow(() -> new IllegalArgumentException("Moving piston has no runtime data"));
                if (!"minecraft:piston".equals(source.getStringOr("id", "")) || !Float.isFinite(source.getFloatOr("progress", 0))) {
                    throw new IllegalArgumentException("Invalid moving piston runtime data");
                }
                BlockState moved = NbtUtils.readBlockState(player.registryAccess().lookupOrThrow(Registries.BLOCK),
                    source.getCompoundOrEmpty("blockState"));
                if (BuildingBlockMaterial.extract(moved, null, player.level()).requiresOperator() && !player.canUseGameMasterBlocks()) {
                    message(player, "blocked");
                    return false;
                }
                CompoundTag config = source.copy();
                BlueprintBlockConfiguration.transform(config, placement, sourceOrigin);
                group.cells.add(new Cell(pos, state, config, List.of()));
                if (!moved.is(Blocks.PISTON_HEAD)) {
                    ItemStack material = OrdinaryBlockAdapter.material(moved);
                    if (material.isEmpty() && !player.isCreative()) {
                        unsupported(player, state.getBlock().getName());
                        return false;
                    }
                    if (!material.isEmpty()) group.materials.add(material);
                    if (moved.getBlock() instanceof LensBlock) {
                        ItemStack glass = UseItemOnBlock.materialFor(moved);
                        if (!glass.isEmpty()) group.materials.add(glass);
                    }
                }
                continue;
            }
            if (BlueprintIgnition.isIgnition(state)) {
                group.cells.add(new Cell(pos, state, new CompoundTag(), List.of()));
                group.ignitions = 1;
                continue;
            }
            BuildingBlockMaterial blockMaterial = BuildingBlockMaterial.extract(state,
                entry.nbt().orElse(null), player.level());
            if (blockMaterial.requiresOperator() && !player.canUseGameMasterBlocks()) {
                message(player, "blocked");
                return false;
            }
            blockMaterial = blockMaterial.withConfiguration(state, blockMaterial.config(), player.registryAccess());
            BlueprintBlockConfiguration.transform(blockMaterial.config(), placement, sourceOrigin);
            BlueprintRuntimeData.restoreClock(blockMaterial.config(), snapshot,
                localPositions.getOrDefault(pos, BlockPos.ZERO), player.level().getGameTime());
            group.materials.addAll(BlueprintBlockConfiguration.materials(blockMaterial.config()));
            group.cells.add(new Cell(pos, state, blockMaterial.config(), blockMaterial.contents()));
            if (SignDecorationAdapter.isSign(state)) {
                var decoration = SignDecorationAdapter.extract(state, blockMaterial.config(), player.registryAccess());
                decoration.decorations().stream().map(SignDecorationAdapter.Decoration::material)
                    .filter(material -> !material.isEmpty()).forEach(group.materials::add);
            }
            boolean waterlogged = state.hasProperty(BlockStateProperties.WATERLOGGED)
                && state.getValue(BlockStateProperties.WATERLOGGED);
            boolean liquidSource = FluidBuildAdapter.isLiquidBlock(state) && state.getFluidState().isSource();
            boolean existingWater = player.level().getFluidState(pos).isSource()
                && player.level().getFluidState(pos).getType() == Fluids.WATER;
            if (waterlogged && !existingWater || liquidSource || state.is(Blocks.BUBBLE_COLUMN)) {
                if (player.level() instanceof ServerLevel serverLevel
                    && state.getFluidState().getType() == Fluids.WATER
                    && state.getFluidState().getType() instanceof FlowingFluid flowing
                    && EventHooks.canCreateFluidSource(flowing, serverLevel, pos, state)) {
                    group.renewableWater = true;
                } else {
                    group.fluids.add(waterlogged || state.is(Blocks.BUBBLE_COLUMN)
                        ? new FluidStack(Fluids.WATER, 1000) : FluidBuildAdapter.liquidOf(state));
                }
            }
            if (FluidBuildAdapter.isLiquidBlock(state) || state.is(Blocks.BUBBLE_COLUMN)) {
                continue;
            }
            if (FluidBuildAdapter.isFilledCauldron(state)) {
                group.materials.add(new ItemStack(Items.CAULDRON));
                group.fluids.add(FluidBuildAdapter.cauldronFluidOf(state));
                continue;
            }
            if (!core.equals(pos)) continue;
            group.materials.addAll(BlueprintSpecialBlocks.extra(state));
            ItemStack upgrade = UseItemOnBlock.materialFor(state);
            if (!upgrade.isEmpty()) group.materials.add(upgrade);
            ItemStack material = blockMaterial.stack().copyWithCount(materialCount(state));
            if (material.isEmpty() && !player.isCreative()) {
                unsupported(player, state.getBlock().getName());
                return false;
            }
            if (!material.isEmpty()) group.blockMaterials.put(pos, material);
        }
        for (var entry : groups.entrySet()) {
            if (entry.getValue().cells.stream().noneMatch(cell -> cell.pos().equals(entry.getKey()))
                && player.level().getBlockState(entry.getKey()).isAir()) {
                message(player, "invalid_structure");
                return false;
            }
        }
        allGroups.addAll(groups.values());
        var identities = BlueprintEntities.identities(snapshot, placement);
        for (var entry : snapshot.entities()) {
            EntityType<?> type = EntityBuildAdapters.typeOf(entry.nbt()).orElse(null);
            if (type == null || EntityBuildAdapters.isTransient(type)) continue;
            Entity probe = type.create(player.level(), EntitySpawnReason.LOAD);
            if (probe == null) {
                unsupported(player, type.getDescription());
                return false;
            }
            if (EntityBuildAdapters.isTransient(probe)) continue;
            if ((type == EntityTypes.COMMAND_BLOCK_MINECART || probe.getType().onlyOpCanSetNbt()
                && !(probe instanceof FallingBlockEntity) && !(probe instanceof SlidingBlockEntity))
                && !player.canUseGameMasterBlocks()) {
                message(player, "blocked");
                return false;
            }
            CompoundTag transformed = BuildingEntityTransform.transform(entry, placement);
            BlueprintEntities.relocateMemories(transformed, entry, snapshot, placement, player.level().dimension().identifier().toString());
            var leashFence = BlueprintLeashes.attachment(transformed);
            if (leashFence.isPresent() && (!canModify(player, leashFence.get())
                || !declared.getOrDefault(leashFence.get(), player.level().getBlockState(leashFence.get())).is(BlockTags.FENCES))) {
                message(player, "blocked");
                return false;
            }
            if (!player.canUseGameMasterBlocks() && DynamicBuildingEntities.requiresOperator(transformed, player.level())) {
                message(player, "blocked");
                return false;
            }
            var position = BlueprintNbt.list(transformed, "Pos", Tag.TAG_DOUBLE);
            Vec3 world = new Vec3(position.getDoubleOr(0, 0), position.getDoubleOr(1, 0), position.getDoubleOr(2, 0));
            if (!canModify(player, BlockPos.containing(world))) {
                message(player, "blocked");
                return false;
            }
            if (!player.level().getEntitiesOfClass(Entity.class, AABB.ofSize(world, 0.25, 0.25, 0.25),
                entity -> entity.getType() == type && entity.position().distanceToSqr(world) < 0.02).isEmpty()) {
                continue;
            }
            EntityBuildAdapter adapter = EntityBuildAdapters.find(probe, transformed).orElse(null);
            if (adapter == null) {
                unsupported(player, type.getDescription());
                return false;
            }
            var plan = probe instanceof Mob && !player.isCreative()
                ? new EntityBuildAdapter.Planned(ItemStack.EMPTY, ItemStack.EMPTY, transformed.copy(), List.of(), List.of(), false)
                : adapter.plan(player.level(), entry, transformed);
            if (plan.unsupported()) {
                unsupported(player, type.getDescription());
                return false;
            }
            plan = new EntityBuildAdapter.Planned(plan.material(), plan.returned(),
                BuildingEntityTransform.sanitize(probe, plan.entityNbt()), plan.contents(), plan.fluids(), false);
            if (transformed.get("Motion") instanceof ListTag) {
                plan.entityNbt().put("Motion", BlueprintNbt.list(transformed, "Motion", Tag.TAG_DOUBLE).copy());
            }
            BlueprintEntities.scope(plan.entityNbt(), entry.nbt(), identities);
            Group group = null;
            if (probe instanceof MagnetizedNodeEntity || probe instanceof CauldronOutletEntity) {
                String key = probe instanceof MagnetizedNodeEntity ? "block_pos" : "cauldron_pos";
                BlockPos support = plan.entityNbt().read(key, BlockPos.CODEC).orElseThrow();
                BlockState state = declared.get(support);
                if (state == null) {
                    message(player, "invalid_structure");
                    return false;
                }
                group = multipartSupports.getOrDefault(support, groups.get(BlueprintMultiblocks.core(support, state)));
            }
            if (group == null) {
                group = new Group();
                allGroups.add(group);
            }
            group.separateContents |= probe instanceof Container;
            ItemStack tool = adapter.requiredTool();
            if (!tool.isEmpty()) group.tools.add(tool.getItem());
            group.hammer |= adapter.requiresHammer();
            if (probe instanceof Leashable && BlueprintLeashes.hasLeash(plan.entityNbt())) group.leads = 1;
            if (probe instanceof Mob) group.creature = type;
            else if (probe instanceof FallingSpectralBlockEntity && plan.material().is(ModBlocks.SPECTRAL_ANVIL.asItem())) {
                group.tools.add(plan.material().getItem());
            } else group.materials.add(plan.material());
            if (!group.separateContents) {
                for (var content : plan.contents()) group.materials.add(content.stack());
            }
            for (var fluid : plan.fluids()) group.fluids.add(fluid.fluid());
            group.entities.add(plan);
        }
        return true;
    }

    private static Group multipartGroup(
        List<BlueprintMultiblocks.PlacedBlock> parts, BlueprintPlacement placement, List<BlueprintBlock> blocks
    ) {
        Group group = new Group();
        Group contents = new Group();
        List<BlueprintMultiblocks.PlacedBlock> footprint = new ArrayList<>(parts.size());
        for (var part : parts) {
            var entry = new BlueprintMultiblocks.PlacedBlock(placement.worldOf(part.pos()), placement.stateOf(part.state()), part.nbt());
            footprint.add(entry);
            blocks.add(new BlueprintBlock(entry, contents));
        }
        group.multipart = new BuildingPlan.Multipart(footprint, contents);
        group.separateContents = true;
        return group;
    }

    static int materialCount(BlockState state) {
        return BuildingBlockMaterial.materialCount(state);
    }

    static boolean commit(ServerPlayer player, List<Group> groups, long seed) {
        return commit(player, groups, false, false, Map.of(), List.of(), null, seed);
    }

    private static boolean commit(
        ServerPlayer player, List<Group> groups, boolean partial, boolean quiet,
        Map<BlockPos, BlockState> declared, List<BlueprintTicks.Entry> ticks,
        @Nullable BoundingBox undoBounds, long seed
    ) {
        if (BuildingRodUndo.hasPendingRefund(player)) {
            message(player, "undo_partial");
            return false;
        }
        if (!quiet && groups.stream().mapToInt(group -> group.cells.size()).sum() > AnvilCraft.CONFIG.equipment.buildingRodMaxBlocks) {
            message(player, "too_many");
            return false;
        }
        if (BuildingRodObstructions.reject(player, groups.stream().filter(group -> group.multipart == null)
            .flatMap(group -> group.cells.stream()).toList())) {
            return false;
        }
        BuildingMaterials exactMaterials = new BuildingMaterials(player, BuildingRodItem.material(player));
        boolean allowMismatch = groups.stream().anyMatch(group -> exactMaterials.reserve(group, false) == null);
        BuildingMaterials materials = new BuildingMaterials(player, BuildingRodItem.material(player));
        List<Cell> cells = new ArrayList<>();
        List<EntityBuildAdapter.Planned> entities = new ArrayList<>();
        boolean missing = false;
        List<Group> placedGroups = new ArrayList<>();
        boolean hasMultipart = groups.stream().anyMatch(group -> group.multipart != null);
        Map<BlockPos, Cell> projected = new LinkedHashMap<>();
        Set<Group> blockedGroups = new HashSet<>();
        for (Group group : groups) {
            if (group.multipart != null && !planMultipart(player, group, group.multipart, projected)) {
                blockedGroups.add(group);
                continue;
            }
            boolean missingFence = group.entities.stream().map(entity -> BlueprintLeashes.attachment(entity.entityNbt()))
                .flatMap(Optional::stream).anyMatch(pos -> !player.level().getBlockState(pos).is(BlockTags.FENCES)
                    && cells.stream().noneMatch(cell -> cell.pos().equals(pos) && cell.state().is(BlockTags.FENCES)));
            Group allocated = missingFence ? null : materials.reserve(group, allowMismatch || group.multipart != null);
            if (allocated == null) {
                missing = true;
                continue;
            }
            placedGroups.add(allocated);
            cells.addAll(allocated.cells);
            if (hasMultipart) {
                allocated.cells.forEach(cell -> projected.put(cell.pos(), cell));
            }
            entities.addAll(allocated.entities);
        }
        if (!declared.isEmpty()) {
            Map<BlockPos, BlockState> available = new LinkedHashMap<>();
            declared.forEach((pos, state) -> {
                BlockState existing = player.level().getBlockState(pos);
                available.put(pos, existing.equals(state) ? state : Blocks.AIR.defaultBlockState());
            });
            cells.forEach(cell -> available.put(cell.pos(), cell.state()));
            var reached = BlueprintFluids.reachable(available);
            cells.removeIf(cell -> BlueprintFluids.isFlowing(cell.state()) && !reached.contains(cell.pos()));
            for (Group group : placedGroups) {
                group.cells.removeIf(cell -> BlueprintFluids.isFlowing(cell.state()) && !reached.contains(cell.pos()));
            }
            placedGroups.removeIf(group -> group.cells.isEmpty() && group.entities.isEmpty());
        }
        List<Component> shortages = missing && quiet
            ? new BuildingMaterials(player, BuildingRodItem.material(player)).missing(groups.stream()
                .filter(group -> !blockedGroups.contains(group)).toList()) : List.of();
        if (!blockedGroups.isEmpty()) {
            message(player, "blocked");
        }
        if (missing) {
            message(player, "missing_blocks");
            if (!partial) {
                BuildingRodMaterialBook.give(player, shortages);
                return false;
            }
        }
        if (cells.isEmpty() && entities.isEmpty()) {
            BuildingRodMaterialBook.give(player, shortages);
            return !missing && blockedGroups.isEmpty();
        }
        Confirmation previous = CONFIRMATIONS.remove(player);
        if (placedGroups.stream().anyMatch(group -> group.componentMismatch)) {
            List<ItemStack> supplied = new ArrayList<>();
            groups.forEach(group -> group.blockMaterials.values().forEach(stack -> supplied.add(stack.copy())));
            placedGroups.forEach(group -> group.materials.forEach(stack -> supplied.add(stack.copy())));
            if (previous == null || !previous.matches(player, cells, entities, supplied, partial)) {
                CONFIRMATIONS.put(player, new Confirmation(player.level().dimension(), BuildingRodItem.material(player).copy(),
                    BuildingRodItem.heldRod(player), List.copyOf(cells), entities.stream().map(plan -> plan.entityNbt().copy()).toList(),
                    supplied, partial, player.level().getGameTime() + 60));
                message(player, placedGroups.stream().anyMatch(group -> group.missingContents)
                    ? "contents_missing" : "component_mismatch");
                return false;
            }
        }
        for (Cell cell : cells) {
            if (EventHooks.onBlockPlace(player, BlockSnapshot.create(player.level().dimension(), player.level(), cell.pos()),
                Direction.UP)) {
                message(player, "blocked");
                return false;
            }
        }
        ItemStack rod = BuildingRodItem.heldRod(player);
        if (!BuildingRodItem.ready(player, rod)) return false;
        if (hasMultipart && undoBounds != null) {
            cells.forEach(cell -> undoBounds.encapsulate(cell.pos()));
        }
        final BuildingRodUndo undo = new BuildingRodUndo(player, placedGroups, undoBounds);
        if (!materials.consume()) {
            message(player, "missing_blocks");
            if (quiet) {
                BuildingRodMaterialBook.give(player, new BuildingMaterials(player, BuildingRodItem.material(player)).missing(groups));
            }
            return false;
        }
        Map<BlockPos, ItemStack> placedMaterials = new LinkedHashMap<>();
        placedGroups.forEach(group -> placedMaterials.putAll(group.blockMaterials));
        List<Map.Entry<Entity, CompoundTag>> spawned = new ArrayList<>();
        List<Cell> finalCells = hasMultipart ? cells.stream().filter(cell -> projected.get(cell.pos()) == cell).toList() : cells;
        Map<BlockPos, BlockState> beforeStates = new LinkedHashMap<>();
        if (!quiet) {
            for (Cell cell : cells) {
                beforeStates.put(cell.pos(), player.level().getBlockState(cell.pos()));
            }
        }
        Runnable place = () -> {
            for (Cell cell : cells) {
                BuildingCommit.set(player.level(), cell.pos(), cell.state());
            }
            for (Cell cell : finalCells) {
                BlockEntity blockEntity = player.level().getBlockEntity(cell.pos());
                if (blockEntity == null && cell.state().is(Blocks.MOVING_PISTON)) {
                    blockEntity = BlueprintBlockEntities.create(player.level(), cell.pos(), cell.state(), cell.config());
                    if (blockEntity != null) player.level().setBlockEntity(blockEntity);
                }
                if (blockEntity != null) {
                    if (!quiet && !cell.config().isEmpty() && !(blockEntity instanceof CommandBlockEntity)) {
                        blockEntity.loadWithComponents(
                            TagValueInput.create(ProblemReporter.DISCARDING, player.registryAccess(), cell.config()));
                    }
                    ItemStack supplied = placedMaterials.get(cell.pos());
                    if (supplied != null) {
                        BlockItem.updateCustomBlockEntityTag(player.level(), player, cell.pos(), supplied);
                        blockEntity.applyComponentsFromItemStack(supplied);
                    }
                    if (!quiet && blockEntity instanceof TradingStationBlockEntity station) {
                        station.setOwner(player.getUUID());
                    }
                    if (quiet && !SignDecorationAdapter.isSign(cell.state())) {
                        BlueprintBlockConfiguration.apply(blockEntity, cell.config(), player);
                    }
                    if (quiet && SignDecorationAdapter.isSign(cell.state())) {
                        blockEntity.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, player.registryAccess(),
                            SignDecorationAdapter.sanitize(cell.state(), cell.config(), player.registryAccess())));
                    }
                    BlockEntityContentAdapter.insert(blockEntity, cell.contents(), player.registryAccess());
                    if (quiet) BlueprintBlockConfiguration.afterContents(blockEntity, cell.config(), player);
                    blockEntity.setChanged();
                    player.level().sendBlockUpdated(cell.pos(), cell.state(), cell.state(), Block.UPDATE_CLIENTS);
                }
            }
            Map<BlockPos, BlockState> wires = new LinkedHashMap<>();
            for (Cell cell : finalCells) {
                if (!(cell.state().getBlock() instanceof RedstoneWireBlock)) continue;
                if (quiet) {
                    wires.put(cell.pos(), cell.state());
                } else {
                    RedstoneWireNetworkManager.topologyChanged(player.level(), cell.pos());
                }
            }
            if (quiet) RedstoneWireNetworkManager.restoreBlueprint(player.level(), wires);
            for (var plan : entities) {
                Entity entity = EntityBuildAdapters.spawn(player.level(), new BuildingEntityOp(plan.entityNbt(), plan.returned()));
                if (entity != null) {
                    EntityBuildAdapters.insertContents(entity, plan.contents(), player.registryAccess());
                    spawned.add(Map.entry(entity, plan.entityNbt()));
                    undo.recordEntity(plan, entity);
                }
                if (!player.isCreative() && !plan.returned().isEmpty()) {
                    player.getInventory().placeItemBackInInventory(plan.returned().copy(), Prediction.SERVER_ONLY);
                }
            }
        };
        if (quiet) BuildingCommit.quietly(player.level(), place);
        else place.run();
        BlueprintEntities.link(spawned).forEach(undo::recordAuxiliary);
        undo.finish(player);
        if (quiet) BuildingCommit.activate(player.level(), finalCells, ticks);
        else BuildingCommit.activate(player.level(), finalCells);
        BuildingRodMaterialBook.give(player, shortages);
        List<BuildingRodResultPacket.Change> changes = new ArrayList<>();
        beforeStates.forEach((pos, before) -> {
            var actual = player.level().getBlockState(pos);
            if (actual != before && !actual.isAir()) {
                changes.add(new BuildingRodResultPacket.Change(pos, actual));
            }
        });
        finishPlacement(player, cells.size(), seed, changes);
        if (quiet || !placedMaterials.isEmpty()) playPlacementSounds(player, cells, quiet);
        return !missing && blockedGroups.isEmpty();
    }

    private static boolean planMultipart(
        ServerPlayer player, Group group, BuildingPlan.Multipart multipart, Map<BlockPos, Cell> projected
    ) {
        boolean changed = false;
        boolean occupied = false;
        for (var part : multipart.parts()) {
            if (!canModify(player, part.pos())) {
                return false;
            }
            Cell planned = projected.get(part.pos());
            BlockState existing = planned == null ? player.level().getBlockState(part.pos()) : planned.state();
            occupied |= !existing.canBeReplaced();
            changed |= existing != part.state();
        }
        if (!changed) {
            return true;
        }
        if (occupied) {
            return false;
        }
        Group blocks = multipart.blocks();
        if (!BuildingRodObstructions.find(player.level(), blocks.cells, CollisionContext.of(player)).isEmpty()) {
            return false;
        }
        group.cells.addAll(blocks.cells);
        group.materials.addAll(blocks.materials);
        group.blockMaterials.putAll(blocks.blockMaterials);
        group.fluids.addAll(blocks.fluids);
        group.renewableWater |= blocks.renewableWater;
        return true;
    }

    private static void playPlacementSounds(ServerPlayer player, List<Cell> cells, boolean blueprint) {
        Level level = player.level();
        if (blueprint) {
            level.playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.PLAYERS, 1.0f, 1.0f);
            return;
        }
        Set<Block> sounded = new HashSet<>();
        for (Cell cell : cells) {
            BlockState state = cell.state();
            if (!sounded.add(state.getBlock())) continue;
            BlockSoundSet sound = state.getSounds(level, cell.pos(), player);
            sound.placeSound().ifPresent(
                placeSound -> level.playSound(
                    null,
                    cell.pos(),
                    placeSound,
                    SoundSource.BLOCKS,
                    (sound.volume() + 1.0f) / 2.0f,
                    sound.pitch() * 0.8f
                )
            );
        }
    }

    static void finishPlacement(ServerPlayer player, int blocks, long seed, List<BuildingRodResultPacket.Change> changes) {
        BuildingRodItem.consume(player, BuildingRodItem.heldRod(player), blocks);
        player.getInventory().setChanged();
        player.containerMenu.broadcastChanges();
        PacketDistributor.sendToPlayer(player, new BuildingRodResultPacket(false, ItemStack.EMPTY, seed, changes));
    }

    static boolean canModify(Player player, BlockPos pos) {
        return BuildingCommit.canModify(player, pos);
    }

    private static boolean withinReach(ServerPlayer player, BlockPos pos, int allowance) {
        return player.getEyePosition().distanceToSqr(Vec3.atCenterOf(pos)) <= Math.pow(player.blockInteractionRange() + allowance + 1, 2);
    }

    private static void unsupported(ServerPlayer player, Component type) {
        player.sendSystemMessage(Component.translatable("message.anvilcraft.building_rod.unsupported_type", type), true);
    }

    public static void message(ServerPlayer player, String key) {
        player.sendSystemMessage(Component.translatable("message.anvilcraft.building_rod." + key), true);
    }
}
