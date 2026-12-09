package dev.dubhe.anvilcraft.util;

import dev.dubhe.anvilcraft.AnvilCraft;
import dev.dubhe.anvilcraft.building.BlueprintNormalizer;
import dev.dubhe.anvilcraft.building.BlueprintPlacement;
import dev.dubhe.anvilcraft.building.ConstructionBlueprintException;
import dev.dubhe.anvilcraft.building.LitematicaImporter;
import dev.dubhe.anvilcraft.building.StructureBlueprintEdit;
import dev.dubhe.anvilcraft.building.StructureSnapshot;
import dev.dubhe.anvilcraft.building.StructureSnapshotCodec;
import dev.dubhe.anvilcraft.init.item.ModComponents;
import dev.dubhe.anvilcraft.init.item.ModItems;
import dev.dubhe.anvilcraft.inventory.StructureScannerMenu;
import dev.dubhe.anvilcraft.item.property.component.StoredItem;
import dev.dubhe.anvilcraft.item.property.component.StructureDiskData;
import dev.dubhe.anvilcraft.network.StructureScannerEditPacket;
import dev.dubhe.anvilcraft.network.StructureScannerFilePacket;
import dev.dubhe.anvilcraft.network.StructureScannerFileResultPacket;
import dev.dubhe.anvilcraft.saved.BlueprintAdministrators;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.StringTag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.neoforged.neoforge.network.PacketDistributor;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Locale;
import java.util.UUID;

public final class StructureScannerFiles {
    public static void handle(ServerPlayer player, StructureScannerMenu menu, StructureScannerFilePacket packet) {
        try {
            switch (packet.action()) {
                case LIST -> {
                    ListTag files = new ListTag();
                    StructureBlueprintFiles.list(player.level().getServer()).forEach(name -> files.add(StringTag.valueOf(name)));
                    CompoundTag tag = new CompoundTag();
                    tag.put("files", files);
                    sendFile(player, packet.id(), compress(tag));
                }
                case IMPORT -> {
                    byte[] preview = importBlueprint(player, menu, packet.name());
                    menu.broadcastChanges();
                    sendFile(player, packet.id(), preview);
                }
                case RECIPE -> {
                    Identifier id = Identifier.parse(packet.name());
                    var recipe = player.level().getServer().getRecipeManager().recipeMap().byKey(ResourceKey.create(Registries.RECIPE, id));
                    if (recipe == null) throw new IllegalArgumentException("Recipe is unavailable");
                    StructureSnapshot snapshot = StructureScannerRecipes.snapshot(recipe.value());
                    byte[] preview = stageImport(player, menu, StructureSnapshotCodec.write(snapshot),
                        StructureScannerRecipes.fileName(id));
                    menu.broadcastChanges();
                    sendFile(player, packet.id(), preview);
                }
                case EXPORT -> {
                    byte[] bytes = compress(exportStructure(player, menu));
                    String exported = StructureBlueprintFiles.write(player.level().getServer(), packet.name(), bytes);
                    boolean localPlayer = player.level().getServer().isSingleplayer()
                        && player.level().getServer().isSingleplayerOwner(player.nameAndId());
                    sendFile(player, packet.id(), localPlayer ? exported.getBytes(StandardCharsets.UTF_8) : bytes);
                }
                case UPLOAD -> {
                    if (!BlueprintAdministrators.canUpload(player)) throw new IOException("Blueprint upload is not permitted");
                    if (!StructureFileTransfer.isSafeName(packet.name()) || packet.name().lastIndexOf('.') <= 0) {
                        throw new IOException("Invalid file name");
                    }
                    byte[] bytes = menu.receiveUpload(packet);
                    if (bytes.length == 0) return;
                    CompoundTag tag = readTag(bytes);
                    StructureSnapshot snapshot = parseImport(player, tag, packet.name());
                    String name = packet.name().substring(0, packet.name().lastIndexOf('.')) + ".nbt";
                    String uploaded = StructureBlueprintFiles.write(
                        player.level().getServer(), name, compress(StructureSnapshotCodec.write(snapshot)));
                    sendFile(player, packet.id(), uploaded.getBytes(StandardCharsets.UTF_8));
                }
                default -> throw new IOException("Unsupported blueprint action");
            }
        } catch (IOException | ConstructionBlueprintException | RuntimeException exception) {
            AnvilCraft.LOGGER.warn("Structure scanner file operation failed: {}", packet.name(), exception);
            String message = exception.getMessage();
            if (message == null) message = "Invalid structure file";
            PacketDistributor.sendToPlayer(player, new StructureScannerFileResultPacket(packet.id(),
                message.substring(0, Math.min(message.length(), 512)), 0, 0, new byte[0]));
        }
    }

    public static void edit(ServerPlayer player, StructureScannerMenu menu, StructureScannerEditPacket packet) {
        try {
            sendFile(player, packet.id(), editBlueprint(menu, packet));
        } catch (IOException | IllegalArgumentException exception) {
            AnvilCraft.LOGGER.warn("Structure scanner blueprint edit failed: {} at {}", packet.action(), packet.pos(), exception);
            String message = exception.getMessage() == null ? "Blueprint edit failed" : exception.getMessage();
            PacketDistributor.sendToPlayer(player, new StructureScannerFileResultPacket(packet.id(),
                message.substring(0, Math.min(message.length(), 512)), 0, 0, new byte[0]));
        }
    }

    /** 修改菜单中的蓝图并返回客户端需要的完整快照，校验失败时保留原蓝图与撤回记录。 */
    public static byte[] editBlueprint(StructureScannerMenu menu, StructureScannerEditPacket packet) throws IOException {
        var scanner = menu.getBlockEntity();
        var imported = menu.getImportedStructure();
        if (scanner.isScanning() || imported == null && !scanner.isScanComplete()) {
            throw new IllegalArgumentException("No completed blueprint to edit");
        }
        var captured = imported == null ? StructureSaveUtil.buildCachedSnapshot(scanner, scanner.getScannedBlocks()) : null;
        StructureSnapshot snapshot = captured == null ? imported.snapshot() : captured.snapshot();
        BlockPos previewOffset = imported == null ? BlockPos.ZERO : imported.previewOffset();
        Vec3i previewSize = imported == null
            ? new Vec3i(scanner.getRangeX().get(), scanner.getRangeY().get(), scanner.getRangeZ().get()) : imported.previewSize();
        String name = imported == null ? "structure" : imported.name();
        var undo = menu.getReplacementUndo();
        if (packet.action() == StructureScannerEditPacket.Action.UNDO) {
            if (undo == null) {
                throw new IllegalArgumentException("No blueprint replacement to undo");
            }
            snapshot = undo.snapshot();
            previewOffset = undo.previewOffset();
            previewSize = undo.previewSize();
            undo = null;
        } else if (packet.action() == StructureScannerEditPacket.Action.RESIZE) {
            if (imported == null) {
                throw new IllegalArgumentException("Only staged blueprints can be resized");
            }
            snapshot = StructureBlueprintEdit.resize(snapshot, previewSize, packet.pos(), previewOffset, scanner.isScannerUpsideDown());
            if (undo != null) {
                var resizedUndo = StructureBlueprintEdit.resize(undo.snapshot(), undo.previewSize(), packet.pos(),
                    undo.previewOffset(), scanner.isScannerUpsideDown());
                undo = new StructureScannerMenu.ImportedStructure(undo.name(), resizedUndo, BlockPos.ZERO, packet.pos());
            }
            previewOffset = BlockPos.ZERO;
            previewSize = packet.pos();
        } else {
            if (!(packet.replacement().getItem() instanceof BlockItem blockItem)) {
                throw new IllegalArgumentException("Replacement must be a block item");
            }
            var state = blockItem.getBlock().defaultBlockState();
            var properties = packet.replacement().get(DataComponents.BLOCK_STATE);
            if (properties != null) {
                state = properties.apply(state);
            }
            Rotation rotation = imported == null ? switch (scanner.getScanDirection()) {
                case SOUTH -> Rotation.CLOCKWISE_180;
                case WEST -> Rotation.CLOCKWISE_90;
                case EAST -> Rotation.COUNTERCLOCKWISE_90;
                default -> Rotation.NONE;
            } : Rotation.NONE;
            Rotation inverse = switch (rotation) {
                case CLOCKWISE_90 -> Rotation.COUNTERCLOCKWISE_90;
                case COUNTERCLOCKWISE_90 -> Rotation.CLOCKWISE_90;
                default -> rotation;
            };
            var previousSnapshot = snapshot;
            snapshot = StructureBlueprintEdit.replace(snapshot, packet.pos(), state.rotate(inverse),
                packet.action() == StructureScannerEditPacket.Action.REPLACE_ALL);
            boolean changed = snapshot != previousSnapshot;
            if (captured != null) {
                BlueprintPlacement transform = new BlueprintPlacement(BlockPos.ZERO, rotation, Mirror.NONE);
                var bounds = transform.bounds(snapshot.size());
                BlockPos anchor = switch (scanner.getScanDirection()) {
                    case SOUTH -> new BlockPos(previewSize.getX() - 1, 0, previewSize.getZ() - 1);
                    case WEST -> new BlockPos(previewSize.getX() - 1, 0, 0);
                    case EAST -> new BlockPos(0, 0, previewSize.getZ() - 1);
                    default -> BlockPos.ZERO;
                };
                previewOffset = anchor.subtract(transform.localOf(captured.offset()))
                    .offset(bounds.minX(), bounds.minY(), bounds.minZ());
                snapshot = StructureBlueprintEdit.rotate(snapshot, rotation);
                previousSnapshot = StructureBlueprintEdit.rotate(previousSnapshot, rotation);
            }
            if (changed) {
                undo = new StructureScannerMenu.ImportedStructure(name, previousSnapshot, previewOffset, previewSize);
            }
        }
        CompoundTag tag = StructureSnapshotCodec.write(snapshot);
        tag.putString("anvilcraft:edit_name", name);
        tag.putBoolean("anvilcraft:can_undo_replacement", undo != null);
        tag.store("anvilcraft:preview_offset", BlockPos.CODEC, previewOffset);
        tag.store(
            "anvilcraft:preview_size",
            BlockPos.CODEC,
            new BlockPos(previewSize.getX(), previewSize.getY(), previewSize.getZ())
        );
        final byte[] bytes = compress(tag);
        menu.setImportedStructure(name, snapshot, previewOffset, previewSize);
        menu.setReplacementUndo(undo);
        if (imported == null) {
            scanner.clearScan();
        }
        menu.broadcastChanges();
        return bytes;
    }

    private static void sendFile(ServerPlayer player, UUID id, byte[] bytes) {
        for (int offset = 0; offset < bytes.length; offset += StructureFileTransfer.CHUNK_BYTES) {
            byte[] chunk = Arrays.copyOfRange(bytes, offset, Math.min(offset + StructureFileTransfer.CHUNK_BYTES, bytes.length));
            PacketDistributor.sendToPlayer(player, new StructureScannerFileResultPacket(id, "", bytes.length, offset, chunk));
        }
    }

    private StructureScannerFiles() {
    }

    public static byte[] importBlueprint(ServerPlayer player, StructureScannerMenu menu, String name)
        throws IOException, ConstructionBlueprintException {
        byte[] bytes = StructureBlueprintFiles.read(player.level().getServer(), name);
        return stageImport(player, menu, readTag(bytes), name);
    }

    private static CompoundTag readTag(byte[] bytes) throws IOException {
        CompoundTag tag = bytes.length >= 2 && (bytes[0] & 255) == 31 && (bytes[1] & 255) == 139
            ? NbtIo.readCompressed(new ByteArrayInputStream(bytes), NbtAccounter.create(16L * 1024 * 1024))
            : NbtIo.read(new DataInputStream(new ByteArrayInputStream(bytes)), NbtAccounter.create(16L * 1024 * 1024));
        if (tag == null) throw new IOException("Empty structure file");
        return tag;
    }

    public static StructureSnapshot parseImport(ServerPlayer player, CompoundTag tag, String fileName)
        throws IOException, ConstructionBlueprintException {
        return parseImportResult(player, tag, fileName).snapshot();
    }

    private static BlueprintNormalizer.Result parseImportResult(ServerPlayer player, CompoundTag tag, String fileName)
        throws IOException, ConstructionBlueprintException {
        if (!StructureFileTransfer.isSafeName(fileName)) throw new IOException("Invalid file name");
        if (LitematicaImporter.isLitematicFile(fileName)) {
            tag = LitematicaImporter.convert(tag).structureTag();
        } else if (!fileName.toLowerCase(Locale.ROOT).endsWith(".nbt")) {
            throw new IOException("Unsupported structure format");
        }
        CompoundTag updated = DataFixTypes.STRUCTURE.updateToCurrentVersion(player.level().getServer().getFixerUpper(), tag,
            NbtUtils.getDataVersion(tag, 500));
        StructureSnapshot snapshot = StructureSnapshotCodec.parse(updated, player.registryAccess()).snapshot();
        return BlueprintNormalizer.normalize(snapshot, tag.getBooleanOr("anvilcraft:world_coordinates", false));
    }

    public static byte[] stageImport(ServerPlayer player, StructureScannerMenu menu, CompoundTag tag, String fileName)
        throws IOException, ConstructionBlueprintException {
        var result = parseImportResult(player, tag, fileName);
        StructureSnapshot snapshot = result.snapshot();
        CompoundTag normalized = StructureSnapshotCodec.write(snapshot);
        normalized.putInt("anvilcraft:added_parts", result.added());
        normalized.putInt("anvilcraft:removed_parts", result.removed());
        byte[] preview = compress(normalized);
        menu.setImportedStructure(fileName.substring(0, fileName.lastIndexOf('.')), snapshot);
        var scanner = menu.getBlockEntity();
        if (scanner != null) scanner.clearScan();
        return preview;
    }

    public static boolean saveImportedStructure(
        ServerPlayer player, StructureScannerMenu menu, String name, boolean autoRotate, ItemStack marker
    ) throws IOException {
        var imported = menu.getImportedStructure();
        ItemStack input = menu.getSlot(0).getItem();
        if (imported == null || !input.is(ModItems.STRUCTURE_DISK) || menu.getSlot(1).hasItem()) return false;
        StructureSnapshot snapshot = imported.snapshot();
        CompoundTag canonical = StructureSnapshotCodec.write(snapshot);
        UUID id = UUID.randomUUID();
        String displayName = name.isBlank() ? imported.name() : name;
        String storedFile = StructureSaveUtil.createFileName(displayName, id);
        Path root = StructureDataPaths.structures(player.level().getServer());
        Files.createDirectories(root);
        NbtIo.writeCompressed(canonical, root.resolve(storedFile));
        ItemStack output = input.copyWithCount(1);
        output.set(ModComponents.STRUCTURE_DISK_DATA, new StructureDiskData(storedFile,
            displayName, id, Direction.NORTH,
            snapshot.size().getX(), snapshot.size().getY(), snapshot.size().getZ(), false, autoRotate));
        if (marker.isEmpty()) output.remove(ModComponents.DISPLAY_ITEM);
        else output.set(ModComponents.DISPLAY_ITEM, new StoredItem(marker.copyWithCount(1)));
        menu.getSlot(1).set(output);
        menu.getSlot(0).remove(1);
        menu.clearImportedStructure();
        return true;
    }

    private static byte[] compress(CompoundTag tag) throws IOException {
        ByteArrayOutputStream stream = new ByteArrayOutputStream();
        NbtIo.writeCompressed(tag, stream);
        byte[] bytes = stream.toByteArray();
        if (bytes.length > StructureFileTransfer.MAX_BYTES) throw new IOException("Structure file is too large");
        return bytes;
    }

    public static CompoundTag exportStructure(ServerPlayer player, StructureScannerMenu menu)
        throws IOException, ConstructionBlueprintException {
        var scanner = menu.getBlockEntity();
        if (scanner == null) throw new IOException("Scanner is unavailable");
        CompoundTag tag;
        boolean autoRotate = true;
        var imported = menu.getImportedStructure();
        if (imported != null) {
            tag = StructureSnapshotCodec.write(imported.snapshot());
            autoRotate = false;
        } else if (scanner.isScanComplete()) {
            tag = StructureSaveUtil.buildStructureNBT(scanner, scanner.getScannedBlocks());
        } else {
            ItemStack disk = menu.getSlot(1).hasItem() ? menu.getSlot(1).getItem() : menu.getSlot(0).getItem();
            StructureDiskData data = disk.get(ModComponents.STRUCTURE_DISK_DATA);
            if (data == null) throw new IOException("No recorded structure to export");
            autoRotate = data.autoRotate();
            tag = StructureLoadUtil.readStructureFileOnServer(player.level(), data.file());
            if (tag == null) throw new IOException("Structure file is missing");
            tag = StructureSnapshotCodec.write(BlueprintNormalizer.load(tag, player.registryAccess(), data.direction(), data.upsideDown()));
        }
        CompoundTag settings = new CompoundTag();
        settings.putBoolean("auto_rotate", autoRotate);
        tag.put("anvilcraft:blueprint", settings);
        return tag;
    }
}
