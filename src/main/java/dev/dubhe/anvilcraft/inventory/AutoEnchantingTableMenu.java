package dev.dubhe.anvilcraft.inventory;

import dev.dubhe.anvilcraft.api.event.PrimerEnchantmentsEvent;
import dev.dubhe.anvilcraft.block.entity.AutoEnchantingTableBlockEntity;
import dev.dubhe.anvilcraft.init.block.ModBlocks;
import dev.dubhe.anvilcraft.util.EnchantmentData;
import it.unimi.dsi.fastutil.ints.IntArraySet;
import it.unimi.dsi.fastutil.ints.IntSet;
import lombok.Getter;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.transfer.item.ResourceHandlerSlot;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

public class AutoEnchantingTableMenu extends AbstractContainerMenu {
    @Getter
    private final AutoEnchantingTableBlockEntity blockEntity;
    private final Level level;
    @Getter
    private final Inventory inventory;

    @Getter
    private final IntSet selectedIndexes = new IntArraySet();
    @Getter
    private final List<EnchantmentData> enchantments = new CopyOnWriteArrayList<>();
    /// 上次广播时引物槽内容，用于检测自动化（管道/漏斗）更换引物
    private ItemStack lastPrimerStack = ItemStack.EMPTY;

    public AutoEnchantingTableMenu(
        @Nullable MenuType<?> menuType,
        int containerId,
        Inventory inventory,
        BlockEntity machine
    ) {
        super(menuType, containerId);
        this.blockEntity = (AutoEnchantingTableBlockEntity) machine;
        this.level = inventory.player.level();
        this.inventory = inventory;

        // 服务端记录 GUI 打开状态：引物模式下打开 GUI 暂停附魔
        if (!this.level.isClientSide()) {
            this.blockEntity.onMenuOpen();
        }

        // 输出槽只出不进，产物由玩家或自动化取走；输入槽与引物槽正常交互
        this.addSlot(new ResourceHandlerSlot(
            this.blockEntity.getItemHandler(), (slot, resource, count) -> {
                this.blockEntity.getItemHandler().set(slot, resource, count);
                this.refreshEnchantments();
            },
            AutoEnchantingTableBlockEntity.SLOT_INPUT,
            7,
            18,
            Slot.Section.INPUT
        ));
        this.addSlot(new ResourceHandlerSlot(
            this.blockEntity.getItemHandler(), (slot, resource, count) -> {
                this.blockEntity.getItemHandler().set(slot, resource, count);
                this.refreshEnchantments();
            },
            AutoEnchantingTableBlockEntity.SLOT_OUTPUT,
            7,
            52,
            Slot.Section.RESULT
        ) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });
        this.addSlot(new ResourceHandlerSlot(
            this.blockEntity.getItemHandler(), (slot, resource, count) -> {
                this.blockEntity.getItemHandler().set(slot, resource, count);
                this.refreshEnchantments();
            },
            AutoEnchantingTableBlockEntity.SLOT_PRIMER,
            27,
            18,
            Slot.Section.SECOND_INPUT
        ));

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18, Slot.Section.INVENTORY));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(inventory, col, 8 + col * 18, 142, Slot.Section.HOTBAR));
        }

        this.refreshEnchantments();
        this.lastPrimerStack = this.blockEntity.getItem(AutoEnchantingTableBlockEntity.SLOT_PRIMER).copy();
    }

    public AutoEnchantingTableMenu(
        @Nullable MenuType<?> menuType,
        int containerId,
        Inventory inventory,
        FriendlyByteBuf extraData
    ) {
        this(
            menuType, containerId, inventory,
            Objects.requireNonNull(inventory.player.level().getBlockEntity(extraData.readBlockPos()))
        );
    }

    private void refreshEnchantments() {
        this.enchantments.clear();
        ItemStack primer = this.blockEntity.getItem(AutoEnchantingTableBlockEntity.SLOT_PRIMER);
        if (!primer.isEmpty() && this.blockEntity.isAllowedPrimer(primer)) {
            PrimerEnchantmentsEvent event = new PrimerEnchantmentsEvent(this.level, primer);
            NeoForge.EVENT_BUS.post(event);
            for (Holder<Enchantment> holder : event.getEnchantments()) {
                this.enchantments.add(new EnchantmentData(
                    DataComponents.ENCHANTMENTS, holder, holder.value().getMaxLevel()));
            }
            this.enchantments.sort(EnchantmentData::compareTo);
        }
        // 根据方块实体记忆的具体附魔重建选中索引
        this.selectedIndexes.clear();
        for (int i = 0; i < this.enchantments.size(); i++) {
            if (this.blockEntity.isSelected(this.enchantments.get(i).enchantment())) {
                this.selectedIndexes.add(i);
            }
        }
    }

    @Override
    public void broadcastChanges() {
        if (!this.level.isClientSide()) {
            ItemStack primer = this.blockEntity.getItem(AutoEnchantingTableBlockEntity.SLOT_PRIMER);
            if (!ItemStack.matches(this.lastPrimerStack, primer)) {
                this.lastPrimerStack = primer.copy();
                this.refreshEnchantments();
            }
        }
        super.broadcastChanges();
    }

    public void select(int index) {
        if (index < 0 || index >= this.enchantments.size()) return;
        EnchantmentData data = this.enchantments.get(index);
        this.blockEntity.selectEnchantment(data.enchantment());
        this.selectedIndexes.add(index);
    }

    public void unselect(int index) {
        if (index < 0 || index >= this.enchantments.size()) return;
        EnchantmentData data = this.enchantments.get(index);
        this.blockEntity.unselectEnchantment(data.enchantment());
        this.selectedIndexes.remove(index);
    }

    public void setLiquidLevel(int level) {
        this.blockEntity.setLiquidLevel(level);
    }

    @Override
    public void slotsChanged(Container container) {
        super.slotsChanged(container);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack itemStack;
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack slotItem = slot.getItem();
        itemStack = slotItem.copy();
        if (index < 3) {
            // 三个槽位均可快速取回背包
            if (!slot.mayPickup(player)) return ItemStack.EMPTY;
            if (!this.moveItemStackTo(slotItem, 3, 39, true)) return ItemStack.EMPTY;
        } else {
            // 快速放入：按槽位顺序尝试输入槽与引物槽，输出槽 mayPlace 恒为 false 被跳过
            if (!this.moveItemStackTo(slotItem, 0, 3, false)) return ItemStack.EMPTY;
        }
        if (slotItem.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        if (slotItem.getCount() == itemStack.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, slotItem);
        return itemStack;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(
            ContainerLevelAccess.create(this.level, this.blockEntity.getBlockPos()),
            player,
            ModBlocks.AUTO_ENCHANTING_TABLE.get()
        );
    }

    @Override
    public void removed(Player player) {
        if (!this.level.isClientSide()) {
            this.blockEntity.onMenuClose();
        }
        super.removed(player);
    }
}
