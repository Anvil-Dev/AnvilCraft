package dev.dubhe.anvilcraft.inventory;

import dev.dubhe.anvilcraft.block.entity.StructureScannerBlockEntity;
import dev.dubhe.anvilcraft.building.StructureSnapshot;
import dev.dubhe.anvilcraft.init.block.ModBlocks;
import dev.dubhe.anvilcraft.init.item.ModItems;
import dev.dubhe.anvilcraft.inventory.component.StructureDiskOnlySlot;
import dev.dubhe.anvilcraft.network.StructureScannerFilePacket;
import dev.dubhe.anvilcraft.saved.BlueprintAdministrators;
import dev.dubhe.anvilcraft.util.StructureFileTransfer;
import lombok.Getter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.util.Objects;

public class StructureScannerMenu extends AbstractContainerMenu {

    @Getter
    private final StructureScannerBlockEntity blockEntity;
    private final Level level;
    @Nullable private ImportedStructure importedStructure;
    @Getter
    @Nullable private ImportedStructure replacementUndo;
    private @Nullable StructureFileTransfer upload;
    private boolean canUpload;

    public boolean canUpload() {
        return this.canUpload;
    }

    public byte[] receiveUpload(StructureScannerFilePacket packet) throws IOException {
        if (packet.offset() == 0) this.upload = new StructureFileTransfer(packet.id(), packet.name(), packet.total());
        if (this.upload == null) throw new IOException("No blueprint upload in progress");
        try {
            if (!this.upload.append(packet.id(), packet.name(), packet.total(), packet.offset(), packet.bytes())) return new byte[0];
            byte[] bytes = this.upload.finish();
            this.upload = null;
            return bytes;
        } catch (IOException exception) {
            this.upload = null;
            throw exception;
        }
    }

    /** 扫描结果扩出选区时，保留快照相对原扫描范围的位置。 */
    public record ImportedStructure(String name, StructureSnapshot snapshot, BlockPos previewOffset, Vec3i previewSize) {
    }

    public @Nullable ImportedStructure getImportedStructure() {
        return this.importedStructure;
    }

    public void setImportedStructure(String name, StructureSnapshot snapshot) {
        this.setImportedStructure(name, snapshot, BlockPos.ZERO, snapshot.size());
    }

    public void setImportedStructure(String name, StructureSnapshot snapshot, BlockPos previewOffset, Vec3i previewSize) {
        this.importedStructure = new ImportedStructure(name, snapshot, previewOffset, previewSize);
        this.replacementUndo = null;
    }

    public void setReplacementUndo(@Nullable ImportedStructure replacementUndo) {
        this.replacementUndo = replacementUndo;
    }

    public void clearImportedStructure() {
        this.importedStructure = null;
        this.replacementUndo = null;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        this.clearImportedStructure();
        this.upload = null;
    }

    public StructureScannerMenu(@Nullable MenuType<?> menuType, int containerId, Inventory inventory, FriendlyByteBuf extraData) {
        this(menuType, containerId, inventory, Objects.requireNonNull(
            inventory.player.level().getBlockEntity(extraData.readBlockPos())));
    }

    public StructureScannerMenu(@Nullable MenuType<?> menuType, int containerId, Inventory inventory, BlockEntity blockEntity) {
        super(menuType, containerId);
        this.blockEntity = (StructureScannerBlockEntity) blockEntity;
        this.level = inventory.player.level();
        this.addDataSlot(new DataSlot() {
            @Override
            public int get() {
                if (inventory.player instanceof ServerPlayer player) {
                    StructureScannerMenu.this.canUpload = BlueprintAdministrators.canUpload(player);
                }
                return StructureScannerMenu.this.canUpload ? 1 : 0;
            }

            @Override
            public void set(int value) {
                StructureScannerMenu.this.canUpload = value != 0;
            }
        });
        this.addDataSlot(new DataSlot() {
            @Override
            public int get() {
                return StructureScannerMenu.this.importedStructure == null ? 0 : 1;
            }

            @Override
            public void set(int value) {
                if (value == 0) StructureScannerMenu.this.clearImportedStructure();
            }
        });

        // 添加Structure Disk物品栏槽位（1个槽位）
        // Structure Scanner 不限制结构大小（支持最大 16x16x16，超过 5x5x5 会显示警告）
        int diskSlotX = 8;
        int diskSlotY = 112;
        this.addSlot(new StructureDiskOnlySlot(
            this.blockEntity.getDiskInventory(),
            0,
            diskSlotX,
            diskSlotY,
            false  // 不强制限制大小
        ));
        
        // 添加输出槽位（1个槽位）
        int outputSlotX = 8;
        int outputSlotY = 137;
        this.addSlot(new Slot(
            this.blockEntity.getOutputInventory(),
            0,
            outputSlotX,
            outputSlotY,
            Slot.Section.RESULT
        ) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false; // 禁止手动放入
            }
        });

        // 添加玩家物品栏（主物品栏3行9列）
        for (int row = 0; row < 3; ++row) {
            for (int col = 0; col < 9; ++col) {
                this.addSlot(new Slot(inventory, col + row * 9 + 9, 48 + col * 18, 119 + row * 18, Slot.Section.INVENTORY));
            }
        }

        // 添加快捷栏（1行9列）
        for (int col = 0; col < 9; ++col) {
            this.addSlot(new Slot(inventory, col, 48 + col * 18, 177, Slot.Section.HOTBAR));
        }
    }

    // Slot索引常量
    private static final int STRUCTURE_DISK_SLOT_COUNT = 1;                 // Structure Disk物品栏1个槽位
    private static final int OUTPUT_SLOT_COUNT = 1;                         // 输出槽位1个槽位
    private static final int PLAYER_INVENTORY_SLOT_COUNT = 27;  // 主物品栏3行9列
    private static final int HOTBAR_SLOT_COUNT = 9;             // 快捷栏1行9列
    private static final int VANILLA_SLOT_COUNT = StructureScannerMenu.PLAYER_INVENTORY_SLOT_COUNT + StructureScannerMenu.HOTBAR_SLOT_COUNT;
    private static final int TOTAL_SLOT_COUNT = StructureScannerMenu.STRUCTURE_DISK_SLOT_COUNT
                                                + StructureScannerMenu.OUTPUT_SLOT_COUNT
                                                + StructureScannerMenu.VANILLA_SLOT_COUNT;

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack itemstack = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot.hasItem()) {
            ItemStack originalStack = slot.getItem();
            itemstack = originalStack.copy();

            // Structure Disk槽位（索引0）或输出槽位（索引1）的物品移动到玩家物品栏
            if (index < StructureScannerMenu.STRUCTURE_DISK_SLOT_COUNT + StructureScannerMenu.OUTPUT_SLOT_COUNT) {
                if (!this.moveItemStackTo(
                    originalStack,
                    StructureScannerMenu.STRUCTURE_DISK_SLOT_COUNT + StructureScannerMenu.OUTPUT_SLOT_COUNT,
                    StructureScannerMenu.TOTAL_SLOT_COUNT,
                    false
                )) {
                    return ItemStack.EMPTY;
                }
            } else if (index < StructureScannerMenu.TOTAL_SLOT_COUNT) { // 玩家物品栏的物品移动
                if (originalStack.is(ModItems.STRUCTURE_DISK.get())) {
                    // Structure Disk尝试移动到Disk槽位
                    if (!this.moveItemStackTo(originalStack, 0, StructureScannerMenu.STRUCTURE_DISK_SLOT_COUNT, false)) {
                        return ItemStack.EMPTY;
                    }
                } else {
                    // 其他物品在玩家物品栏内部移动（主物品栏<->快捷栏）
                    int playerInventoryEnd = StructureScannerMenu.STRUCTURE_DISK_SLOT_COUNT
                                             + StructureScannerMenu.OUTPUT_SLOT_COUNT
                                             + StructureScannerMenu.PLAYER_INVENTORY_SLOT_COUNT;
                    
                    if (index >= playerInventoryEnd) {
                        // 从快捷栏移动到主物品栏
                        if (!this.moveItemStackTo(
                            originalStack,
                            StructureScannerMenu.STRUCTURE_DISK_SLOT_COUNT
                            + StructureScannerMenu.OUTPUT_SLOT_COUNT,
                            playerInventoryEnd,
                            false
                        )) {
                            return ItemStack.EMPTY;
                        }
                    } else {
                        // 从主物品栏移动到快捷栏
                        if (!this.moveItemStackTo(originalStack, playerInventoryEnd, StructureScannerMenu.TOTAL_SLOT_COUNT, false)) {
                            return ItemStack.EMPTY;
                        }
                    }
                }
            }

            if (originalStack.getCount() == 0) {
                slot.set(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
            slot.onTake(player, originalStack);
        }
        return itemstack;
    }

    @Override
    public boolean stillValid(Player player) {
        return AbstractContainerMenu.stillValid(
            ContainerLevelAccess.create(this.level, this.blockEntity.getBlockPos()),
            player,
            ModBlocks.STRUCTURE_SCANNER.get()
        );
    }
}
