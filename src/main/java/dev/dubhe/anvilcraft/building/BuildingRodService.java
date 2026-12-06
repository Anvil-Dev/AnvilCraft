package dev.dubhe.anvilcraft.building;

import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.block.LargeCakeBlock;
import dev.dubhe.anvilcraft.block.LensBlock;
import dev.dubhe.anvilcraft.block.RedstoneWireBlock;
import dev.dubhe.anvilcraft.block.RedstoneWireNetworkManager;
import dev.dubhe.anvilcraft.block.UseItemOnBlock;
import dev.dubhe.anvilcraft.block.cfa.CelestialForgingAnvilAmplifierBlock;
import dev.dubhe.anvilcraft.block.entity.TradingStationBlockEntity;
import dev.dubhe.anvilcraft.block.item.FlexibleMultiPartBlockItem;
import dev.dubhe.anvilcraft.block.item.LargeCakeBlockItem;
import dev.dubhe.anvilcraft.block.item.SimpleMultiPartBlockItem;
import dev.dubhe.anvilcraft.block.multipart.AbstractMultiPartBlock;
import dev.dubhe.anvilcraft.block.multipart.SimpleMultiPartBlock;
import dev.dubhe.anvilcraft.entity.CauldronOutletEntity;
import dev.dubhe.anvilcraft.entity.FallingSpectralBlockEntity;
import dev.dubhe.anvilcraft.entity.MagnetizedNodeEntity;
import dev.dubhe.anvilcraft.entity.SlidingBlockEntity;
import dev.dubhe.anvilcraft.init.block.ModBlocks;
import dev.dubhe.anvilcraft.init.item.ModComponents;
import dev.dubhe.anvilcraft.init.item.ModItems;
import dev.dubhe.anvilcraft.item.BuildingRodItem;
import dev.dubhe.anvilcraft.network.BuildingRodResultPacket;
import dev.dubhe.anvilcraft.util.StructureLoadUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.CommandBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;
import javax.annotation.Nullable;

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

    public record Cell(BlockPos pos, BlockState state, CompoundTag config, List<BlockEntityContentAdapter.SlotStack> contents)
        implements BuildingCommit.PlacedCell {
    }

    private record Multipart(List<BlueprintMultiblocks.PlacedBlock> parts, Group blocks) {
    }

    static final class Group {
        private @Nullable Multipart multipart;
        final List<Item> tools = new ArrayList<>();
        final List<BuildingMaterials.FluidPayment> fluidPayments = new ArrayList<>();
        int ignitions;
        int leads;
        boolean hammer;
        @Nullable EntityType<?> creature;
        final List<Cell> cells = new ArrayList<>();
        final List<ItemStack> materials = new ArrayList<>();
        final List<FluidStack> fluids = new ArrayList<>();
        final List<EntityBuildAdapter.Planned> entities = new ArrayList<>();
        final Map<BlockPos, ItemStack> blockMaterials = new LinkedHashMap<>();
        final List<ItemStack> returned = new ArrayList<>();
        boolean renewableWater;
        boolean separateContents;
        boolean componentMismatch;
        boolean missingContents;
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
        for (BlockPos pos : BlockPos.betweenClosed(first, last)) {
            if (!canModify(player, pos)) return null;
        }
        if (hit != null && !player.level().hasChunkAt(hit.getBlockPos())) return null;
        BlockItem item = (BlockItem) held.getItem();
        SlabType slabType = slabType(item, first, last, hit, endHit);
        if (slabType == null && first.equals(last) && !(item.getBlock() instanceof AbstractMultiPartBlock<?>)
            && !(item.getBlock() instanceof LargeCakeBlock)) {
            BlockHitResult click = hit == null ? new BlockHitResult(Vec3.atCenterOf(first), face, first, false) : hit;
            List<Cell> cells = singlePlacement(new UseOnContext(player.level(), player, BuildingRodItem.materialHand(player), held, click));
            if (cells.isEmpty()) return null;
            Group group = new Group();
            group.cells.addAll(cells);
            group.blockMaterials.put(cells.getFirst().pos(), held.copyWithCount(1));
            return List.of(group);
        }
        Block block = item.getBlock();
        if (block instanceof AbstractMultiPartBlock<?> || block instanceof LargeCakeBlock || block instanceof DoorBlock
            || block instanceof DoublePlantBlock || block instanceof BedBlock) {
            return tile(player, held, block, first, last, face);
        }
        List<Group> groups = new ArrayList<>();
        var level = player.level();
        BlockHitResult click = hit != null && corresponds(hit, first)
            ? hit : new BlockHitResult(Vec3.atCenterOf(first), face, first, false);
        for (BlockPos cursor : BlockPos.betweenClosed(first, last)) {
            BlockPos pos = cursor.immutable();
            BlockPlaceContext context = boxPlacementContext(player, held, first, pos, click, slabType);
            if (!context.canPlace()) continue;
            if (!canModify(player, pos)) {
                return null;
            }
            BlockState state = item.getBlock().getStateForPlacement(context);
            if (state == null) {
                return null;
            }
            if (slabType != null && !level.getBlockState(pos).is(block)) {
                state = state.setValue(BlockStateProperties.SLAB_TYPE, slabType);
                if (slabType == SlabType.DOUBLE) state = state.setValue(BlockStateProperties.WATERLOGGED, false);
            }
            Group group = new Group();
            addBoxCells(group, pos, state);
            int count = slabType == SlabType.DOUBLE && !level.getBlockState(pos).is(block) ? 2 : 1;
            group.blockMaterials.put(pos, held.copyWithCount(count));
            groups.add(group);
        }
        Map<BlockPos, Cell> planned = new LinkedHashMap<>();
        List<Group> unique = new ArrayList<>();
        for (Group group : groups) {
            if (planned.containsKey(group.cells.getFirst().pos())) continue;
            for (Cell cell : group.cells) {
                if (planned.containsKey(cell.pos()) || !canModify(player, cell.pos())
                    || !boxPlacementContext(player, held, first, cell.pos(), click, slabType).canPlace()) {
                    return null;
                }
                planned.put(cell.pos(), cell);
            }
            unique.add(group);
            if (planned.size() > AnvilCraft.CONFIG.equipment.buildingRodMaxBlocks) {
                return null;
            }
        }
        return unique;
    }

    private static BlockPlaceContext boxPlacementContext(
        Player player, ItemStack held, BlockPos first, BlockPos pos, BlockHitResult hit, @Nullable SlabType slabType
    ) {
        Vec3 location = hit.getLocation().add(Vec3.atLowerCornerOf(pos.subtract(first)));
        return new BlockPlaceContext(player, BuildingRodItem.materialHand(player), held,
            new BlockHitResult(location, hit.getDirection(), pos, false)) {
            {
                this.replaceClicked = hit.getBlockPos().equals(first);
            }

            @Override
            public BlockPos getClickedPos() {
                return this.getHitResult().getBlockPos();
            }

            @Override
            public boolean canPlace() {
                BlockState state = this.getLevel().getBlockState(this.getClickedPos());
                if (slabType != null && state.is(((BlockItem) held.getItem()).getBlock())) {
                    SlabType existing = state.getValue(BlockStateProperties.SLAB_TYPE);
                    return existing != SlabType.DOUBLE && existing != slabType;
                }
                return state.canBeReplaced(this);
            }
        };
    }

    @Nullable
    private static List<Group> tile(Player player, ItemStack held, Block block, BlockPos first, BlockPos last, Direction face) {
        BlockPlaceContext context = new BlockPlaceContext(player, BuildingRodItem.materialHand(player), held,
            new BlockHitResult(Vec3.atCenterOf(first), face, first, false));
        BlockState state = block instanceof SimpleMultiPartBlock<?> multipart
            ? multipart.getPlacementState(context) : block.getStateForPlacement(context);
        if (state == null) return null;
        Group template = new Group();
        addBoxCells(template, BlockPos.ZERO, state);
        int minX = template.cells.stream().mapToInt(cell -> cell.pos().getX()).min().orElse(0);
        int minY = template.cells.stream().mapToInt(cell -> cell.pos().getY()).min().orElse(0);
        int minZ = template.cells.stream().mapToInt(cell -> cell.pos().getZ()).min().orElse(0);
        int maxX = template.cells.stream().mapToInt(cell -> cell.pos().getX()).max().orElse(0);
        int maxY = template.cells.stream().mapToInt(cell -> cell.pos().getY()).max().orElse(0);
        int maxZ = template.cells.stream().mapToInt(cell -> cell.pos().getZ()).max().orElse(0);
        int width = maxX - minX + 1;
        int height = maxY - minY + 1;
        int depth = maxZ - minZ + 1;
        int countX = Math.abs(last.getX() - first.getX()) / width + 1;
        int countY = Math.abs(last.getY() - first.getY()) / height + 1;
        int countZ = Math.abs(last.getZ() - first.getZ()) / depth + 1;
        if ((long) countX * countY * countZ * template.cells.size() > AnvilCraft.CONFIG.equipment.buildingRodMaxBlocks) return null;
        int anchorX = face == Direction.EAST ? minX : face == Direction.WEST ? maxX : (minX + maxX) / 2;
        int anchorY = face == Direction.DOWN ? maxY : minY;
        int anchorZ = face == Direction.SOUTH ? minZ : face == Direction.NORTH ? maxZ : (minZ + maxZ) / 2;
        int signX = last.getX() >= first.getX() ? 1 : -1;
        int signY = last.getY() >= first.getY() ? 1 : -1;
        int signZ = last.getZ() >= first.getZ() ? 1 : -1;
        List<Group> groups = new ArrayList<>();
        for (int x = 0; x < countX; x++) {
            for (int y = 0; y < countY; y++) {
                for (int z = 0; z < countZ; z++) {
                    BlockPos origin = first.offset(x * width * signX - anchorX,
                        y * height * signY - anchorY, z * depth * signZ - anchorZ);
                    Group group = new Group();
                    for (Cell cell : template.cells) {
                        BlockPos pos = origin.offset(cell.pos());
                        if (!canModify(player, pos) || !player.level().getBlockState(pos).canBeReplaced()) {
                            return null;
                        }
                        group.cells.add(new Cell(pos, cell.state(), cell.config(), cell.contents()));
                    }
                    group.blockMaterials.put(group.cells.getFirst().pos(), held.copyWithCount(1));
                    groups.add(group);
                }
            }
        }
        return groups;
    }

    public static List<Cell> singlePlacement(UseOnContext use) {
        if (!(use.getItemInHand().getItem() instanceof BlockItem item) || use.getPlayer() == null) return List.of();
        List<Cell> cells = singleAttempt(item, use);
        if (!cells.isEmpty()) return cells;
        int distance;
        if (item instanceof SimpleMultiPartBlockItem<?> simple) {
            distance = simple.getMaxOffsetDistance(use.getClickedFace());
        } else if (item instanceof FlexibleMultiPartBlockItem<?, ?, ?> flexible) {
            BlockState state = flexible.getBlock().getPlacementState(new BlockPlaceContext(use));
            if (state == null) return List.of();
            distance = flexible.getMaxOffsetDistance(state, use.getClickedFace());
        } else {
            return List.of();
        }
        return singleAttempt(item, new UseOnContext(use.getLevel(), use.getPlayer(), use.getHand(), use.getItemInHand(),
            new BlockHitResult(use.getClickLocation().relative(use.getClickedFace(), distance), use.getClickedFace(),
                use.getClickedPos().relative(use.getClickedFace(), distance), false)));
    }

    private static List<Cell> singleAttempt(BlockItem item, UseOnContext use) {
        BlockPlaceContext context = item.updatePlacementContext(new BlockPlaceContext(use));
        if (context == null || !context.canPlace()) return List.of();
        if (item.getBlock() instanceof CelestialForgingAnvilAmplifierBlock amplifier) {
            BlockPos pos = context.getClickedPos();
            BlockPos snapped = amplifier.snapMainPos(context.getLevel(), pos);
            if (snapped != null && !snapped.equals(pos)) {
                context = new BlockPlaceContext(new UseOnContext(use.getLevel(), use.getPlayer(), use.getHand(), use.getItemInHand(),
                    new BlockHitResult(context.getClickLocation().add(Vec3.atLowerCornerOf(snapped.subtract(pos))),
                        context.getClickedFace(), snapped, false)));
            }
        }
        BlockState state = item instanceof LargeCakeBlockItem cake
            ? cake.getPlacementState(context) : item.getBlock().getStateForPlacement(context);
        if (state == null) return List.of();
        if (!item.canPlace(context, state)) {
            if (use.getPlayer() instanceof ServerPlayer player && BuildingRodItem.isHeld(player)) {
                BuildingRodObstructions.reject(player,
                    List.of(new Cell(context.getClickedPos(), state, new CompoundTag(), List.of())));
            }
            return List.of();
        }
        Group group = new Group();
        addBoxCells(group, context.getClickedPos(), state);
        for (Cell cell : group.cells) {
            Player player = use.getPlayer();
            if (player == null || !canModify(player, cell.pos())) return List.of();
            if (!cell.pos().equals(context.getClickedPos()) && !use.getLevel().getBlockState(cell.pos()).canBeReplaced()) return List.of();
        }
        return List.copyOf(group.cells);
    }

    private static void addBoxCells(Group group, BlockPos pos, BlockState state) {
        if (state.getBlock() instanceof LargeCakeBlock) {
            LargeCakeBlockItem.forEachPlacedBlock(pos, state,
                (partPos, partState) -> group.cells.add(new Cell(partPos, partState, new CompoundTag(), List.of())));
            return;
        }
        group.cells.add(new Cell(pos, state, new CompoundTag(), List.of()));
        if (state.getBlock() instanceof AbstractMultiPartBlock<?> multipart) {
            addMultipart(group, pos, state, multipart);
        } else if (state.getBlock() instanceof DoorBlock
            || state.getBlock() instanceof DoublePlantBlock) {
            group.cells.add(new Cell(pos.above(), state.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF,
                DoubleBlockHalf.UPPER), new CompoundTag(), List.of()));
        } else if (state.getBlock() instanceof BedBlock) {
            group.cells.add(new Cell(pos.relative(state.getValue(BlockStateProperties.HORIZONTAL_FACING)),
                state.setValue(BlockStateProperties.BED_PART, BedPart.HEAD),
                new CompoundTag(), List.of()));
        }
    }

    private static <P extends Enum<P>> void addMultipart(Group group, BlockPos pos, BlockState state, AbstractMultiPartBlock<P> block) {
        for (P part : block.getParts()) {
            if (part == state.getValue(block.getPart())) continue;
            group.cells.add(new Cell(pos.offset(block.offsetFrom(state, part)), block.placedState(part, state),
                new CompoundTag(), List.of()));
        }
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
        CompoundTag tag = StructureLoadUtil.readStructureFileOnServer(player.serverLevel(), disk.file());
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
        Map<BlockPos, BlockPos> portalCores = BlueprintIgnition.portalCores(declared);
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
                if (!"minecraft:piston".equals(source.getString("id")) || !Float.isFinite(source.getFloat("progress"))) {
                    throw new IllegalArgumentException("Invalid moving piston runtime data");
                }
                BlockState moved = NbtUtils.readBlockState(player.registryAccess().lookupOrThrow(Registries.BLOCK),
                    source.getCompound("blockState"));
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
                && player.level().getFluidState(pos).getType().isSame(Fluids.WATER);
            if (waterlogged && !existingWater || liquidSource || state.is(Blocks.BUBBLE_COLUMN)) {
                if (state.getFluidState().getType().isSame(Fluids.WATER)
                    && state.getFluidState().canConvertToSource(player.level(), pos)) {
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
            EntityType<?> type = EntityType.by(entry.nbt()).orElse(null);
            if (type == null || EntityBuildAdapters.isTransient(type)) continue;
            Entity probe = type.create(player.serverLevel());
            if (probe == null) {
                unsupported(player, type.getDescription());
                return false;
            }
            if (EntityBuildAdapters.isTransient(probe)) continue;
            if ((type == EntityType.COMMAND_BLOCK_MINECART || probe.onlyOpCanSetNbt()
                && !(probe instanceof FallingBlockEntity) && !(probe instanceof SlidingBlockEntity))
                && !player.canUseGameMasterBlocks()) {
                message(player, "blocked");
                return false;
            }
            CompoundTag transformed = BuildingEntityTransform.transform(entry, placement);
            BlueprintEntities.relocateMemories(transformed, entry, snapshot, placement, player.level().dimension().location().toString());
            var leashFence = BlueprintLeashes.attachment(transformed);
            if (leashFence.isPresent() && (!canModify(player, leashFence.get())
                || !declared.getOrDefault(leashFence.get(), player.level().getBlockState(leashFence.get())).is(BlockTags.FENCES))) {
                message(player, "blocked");
                return false;
            }
            if (!player.canUseGameMasterBlocks() && DynamicBuildingEntities.requiresOperator(transformed, player.serverLevel())) {
                message(player, "blocked");
                return false;
            }
            var position = transformed.getList("Pos", Tag.TAG_DOUBLE);
            Vec3 world = new Vec3(position.getDouble(0), position.getDouble(1), position.getDouble(2));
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
                : adapter.plan(player.serverLevel(), entry, transformed);
            if (plan.unsupported()) {
                unsupported(player, type.getDescription());
                return false;
            }
            plan = new EntityBuildAdapter.Planned(plan.material(), plan.returned(),
                BuildingEntityTransform.sanitize(probe, plan.entityNbt()), plan.contents(), plan.fluids(), false);
            if (transformed.contains("Motion", Tag.TAG_LIST)) {
                plan.entityNbt().put("Motion", transformed.getList("Motion", Tag.TAG_DOUBLE).copy());
            }
            BlueprintEntities.scope(plan.entityNbt(), entry.nbt(), identities);
            Group group = null;
            if (probe instanceof MagnetizedNodeEntity || probe instanceof CauldronOutletEntity) {
                BlockPos support = NbtUtils.readBlockPos(plan.entityNbt(),
                    probe instanceof MagnetizedNodeEntity ? "BlockPos" : "CauldronPos").orElseThrow();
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

    @Nullable
    private static SlabType slabType(BlockItem item, BlockPos first, BlockPos last,
                                     @Nullable BlockHitResult startHit, @Nullable BlockHitResult endHit) {
        if (!(item.getBlock() instanceof SlabBlock) || startHit == null || endHit == null) return null;
        if (!corresponds(startHit, first) || !corresponds(endHit, last)) return null;
        boolean startTop = topHalf(startHit, first);
        boolean endTop = topHalf(endHit, last);
        if (startTop != endTop) return SlabType.DOUBLE;
        return startTop ? SlabType.TOP : SlabType.BOTTOM;
    }

    private static boolean corresponds(BlockHitResult hit, BlockPos pos) {
        return hit.getBlockPos().equals(pos) || hit.getBlockPos().relative(hit.getDirection()).equals(pos);
    }

    private static boolean topHalf(BlockHitResult hit, BlockPos pos) {
        Direction face = hit.getDirection();
        if (face == Direction.DOWN) return true;
        if (face == Direction.UP) return false;
        return hit.getLocation().y - pos.getY() > 0.5;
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
        group.multipart = new Multipart(footprint, contents);
        group.separateContents = true;
        return group;
    }

    static int materialCount(BlockState state) {
        if (state.hasProperty(BlockStateProperties.SLAB_TYPE) && state.getValue(BlockStateProperties.SLAB_TYPE) == SlabType.DOUBLE) {
            return 2;
        }
        if (state.hasProperty(BlockStateProperties.LAYERS)) return state.getValue(BlockStateProperties.LAYERS);
        if (state.hasProperty(BlockStateProperties.CANDLES)) return state.getValue(BlockStateProperties.CANDLES);
        if (state.hasProperty(BlockStateProperties.PICKLES)) return state.getValue(BlockStateProperties.PICKLES);
        return 1;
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
        BuildingMaterials exactMaterials = new BuildingMaterials(player);
        boolean allowMismatch = groups.stream().anyMatch(group -> exactMaterials.reserve(group, false) == null);
        BuildingMaterials materials = new BuildingMaterials(player);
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
            ? new BuildingMaterials(player).missing(groups.stream()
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
            if (quiet) BuildingRodMaterialBook.give(player, new BuildingMaterials(player).missing(groups));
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
                        blockEntity.loadWithComponents(cell.config(), player.registryAccess());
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
                        blockEntity.loadWithComponents(
                            SignDecorationAdapter.sanitize(cell.state(), cell.config(), player.registryAccess()), player.registryAccess());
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
                    RedstoneWireNetworkManager.topologyChanged(player.serverLevel(), cell.pos());
                }
            }
            if (quiet) RedstoneWireNetworkManager.restoreBlueprint(player.serverLevel(), wires);
            for (var plan : entities) {
                Entity entity = EntityBuildAdapters.spawn(player.serverLevel(), new BuildingEntityOp(plan.entityNbt(), plan.returned()));
                if (entity != null) {
                    EntityBuildAdapters.insertContents(entity, plan.contents(), player.registryAccess());
                    spawned.add(Map.entry(entity, plan.entityNbt()));
                    undo.recordEntity(plan, entity);
                }
                if (!player.isCreative() && !plan.returned().isEmpty()) {
                    player.getInventory().placeItemBackInInventory(plan.returned().copy());
                }
            }
        };
        if (quiet) BuildingCommit.quietly(player.level(), place);
        else place.run();
        BlueprintEntities.link(spawned).forEach(undo::recordAuxiliary);
        undo.finish(player);
        if (quiet) BuildingCommit.activate(player.serverLevel(), finalCells, ticks);
        else BuildingCommit.activate(player.serverLevel(), finalCells);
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
        ServerPlayer player, Group group, Multipart multipart, Map<BlockPos, Cell> projected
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
            SoundType sound = state.getSoundType(level, cell.pos(), player);
            level.playSound(null, cell.pos(), sound.getPlaceSound(), SoundSource.BLOCKS,
                (sound.getVolume() + 1.0f) / 2.0f, sound.getPitch() * 0.8f);
        }
    }

    static void finishPlacement(ServerPlayer player, int blocks, long seed, List<BuildingRodResultPacket.Change> changes) {
        BuildingRodItem.consume(player, BuildingRodItem.heldRod(player), blocks);
        player.getInventory().setChanged();
        player.containerMenu.broadcastChanges();
        PacketDistributor.sendToPlayer(player, new BuildingRodResultPacket(false, ItemStack.EMPTY, seed, changes));
    }

    static boolean canModify(Player player, BlockPos pos) {
        return player.mayBuild() && player.level().isInWorldBounds(pos) && player.level().hasChunkAt(pos)
            && player.level().getWorldBorder().isWithinBounds(pos) && player.level().mayInteract(player, pos);
    }

    private static boolean withinReach(ServerPlayer player, BlockPos pos, int allowance) {
        return player.getEyePosition().distanceToSqr(Vec3.atCenterOf(pos)) <= Math.pow(player.blockInteractionRange() + allowance + 1, 2);
    }

    private static void unsupported(ServerPlayer player, Component type) {
        player.displayClientMessage(Component.translatable("message.anvilcraft.building_rod.unsupported_type", type), true);
    }

    public static void message(ServerPlayer player, String key) {
        player.displayClientMessage(Component.translatable("message.anvilcraft.building_rod." + key), true);
    }
}
