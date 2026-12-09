package dev.dubhe.anvilcraft.inventory;

import dev.anvilcraft.lib.v2.util.ListUtil;
import dev.dubhe.anvilcraft.init.ModMenuTypes;
import dev.dubhe.anvilcraft.init.block.ModBlocks;
import dev.dubhe.anvilcraft.init.item.ModComponents;
import dev.dubhe.anvilcraft.util.CompatUtil;
import dev.dubhe.anvilcraft.util.EnchantmentData;
import lombok.Getter;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.util.Mth;
import net.minecraft.util.Prediction;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;

public class EmberGrindstoneMenu extends AbstractContainerMenu {
    private final Container tool;
    private final Container book;
    private final Container resultBook;
    private final ContainerLevelAccess access;

    @Getter
    private int selectedIndex = -1;
    @Getter
    private final List<EnchantmentData> enchantments = new CopyOnWriteArrayList<>();

    public EmberGrindstoneMenu(MenuType<EmberGrindstoneMenu> type, int containerId, Inventory playerInventory) {
        this(type, containerId, playerInventory, ContainerLevelAccess.NULL);
    }

    public EmberGrindstoneMenu(int containerId, Inventory playerInventory, ContainerLevelAccess access) {
        this(ModMenuTypes.EMBER_GRINDSTONE.get(), containerId, playerInventory, access);
    }

    /// 皇家砂轮菜单
    ///
    /// @param type            菜单类型
    /// @param containerId     容器id
    /// @param playerInventory 背包
    /// @param access          检查
    public EmberGrindstoneMenu(
        MenuType<EmberGrindstoneMenu> type, int containerId, Inventory playerInventory, ContainerLevelAccess access
    ) {
        super(type, containerId);
        this.tool = new SimpleContainer(1) {
            public void setChanged() {
                super.setChanged();
                EmberGrindstoneMenu.this.slotsChanged(this);
            }
        };
        this.book = new SimpleContainer(1) {
            public void setChanged() {
                super.setChanged();
                EmberGrindstoneMenu.this.slotsChanged(this);
            }
        };
        this.resultBook = new ResultContainer();
        this.access = access;
        this.addSlot(new Slot(this.tool, 0, 25, 24, Slot.Section.INPUT) {
            public boolean mayPlace(ItemStack stack) {
                return stack.isDamageableItem() || stack.is(Items.ENCHANTED_BOOK) || stack.isEnchanted();
            }

            public void set(ItemStack stack) {
                super.set(stack);
                EmberGrindstoneMenu.this.refreshEnchantments();
            }
        });
        this.addSlot(new Slot(this.book, 0, 25, 42, Slot.Section.SECOND_INPUT) {
            public boolean mayPlace(ItemStack stack) {
                return stack.is(Items.BOOK);
            }
        });
        this.addSlot(new Slot(this.resultBook, 0, 145, 34, Slot.Section.RESULT) {
            public boolean mayPlace(ItemStack stack) {
                return false;
            }

            @Override
            public boolean mayPickup(Player player) {
                return player.isCreative() || player.experienceLevel >= EmberGrindstoneMenu.this.getCost();
            }

            public void onTake(Player player, ItemStack stack) {
                if (!EmberGrindstoneMenu.this.hasSelectedEnchantment()) return;
                if (!player.level().isClientSide()) {
                    player.onEnchantmentPerformed(stack, EmberGrindstoneMenu.this.getCost());
                }

                player.playSound(SoundEvents.GRINDSTONE_USE);

                ItemStack toolItem = EmberGrindstoneMenu.this.tool.getItem(0);
                EnchantmentData data = EmberGrindstoneMenu.this.getSelectedEnchantment().orElseThrow();
                ItemEnchantments.Mutable enchantments = new ItemEnchantments.Mutable(
                    toolItem.getOrDefault(data.type(), ItemEnchantments.EMPTY)
                );
                enchantments.removeIf(holder -> holder.equals(data.enchantment()));
                toolItem.set(data.type(), enchantments.toImmutable());
                toolItem.set(
                    DataComponents.REPAIR_COST,
                    AnvilMenu.calculateIncreasedRepairCost(toolItem.getOrDefault(DataComponents.REPAIR_COST, 0))
                );
                EmberGrindstoneMenu.this.tool.setItem(0, toolItem);
                EmberGrindstoneMenu.this.refreshEnchantments();

                ItemStack bookItem = EmberGrindstoneMenu.this.book.getItem(0);
                bookItem.shrink(1);
                EmberGrindstoneMenu.this.book.setItem(0, bookItem);

                EmberGrindstoneMenu.this.selectedIndex = -1;

                EmberGrindstoneMenu.this.resultBook.setItem(0, ItemStack.EMPTY);
            }
        });
        int i;
        for (i = 0; i < 3; ++i) {
            for (int j = 0; j < 9; ++j) {
                this.addSlot(new Slot(playerInventory, j + i * 9 + 9, 8 + j * 18, 84 + i * 18, Slot.Section.INVENTORY));
            }
        }

        for (i = 0; i < 9; ++i) {
            this.addSlot(new Slot(playerInventory, i, 8 + i * 18, 142, Slot.Section.HOTBAR));
        }
    }

    private ItemStack createResult() {
        if (this.hasSelectedEnchantment()
            && !this.getSlot(0).getItem().isEmpty()
            && !this.getSlot(1).getItem().isEmpty()
        ) {
            return EnchantmentHelper.createBook(this.getSelectedEnchantment().orElseThrow().toEnchantmentInst());
        } else {
            return ItemStack.EMPTY;
        }
    }

    private void refreshEnchantments() {
        ItemStack input = this.getSlot(0).getItem();
        this.enchantments.clear();
        this.addEnchantments(
            input,
            DataComponents.ENCHANTMENTS,
            DataComponents.STORED_ENCHANTMENTS,
            ModComponents.DISABLED_ENCHANTMENTS,
            ModComponents.MERCILESS_ENCHANTMENTS
        );
        for (DataComponentType<ItemEnchantments> type : CompatUtil.ENCHANTMENTS_TYPES) {
            this.addEnchantments(input, type);
        }
        this.enchantments.sort(EnchantmentData::compareTo);
    }

    private void addEnchantments(ItemStack input, DataComponentType<ItemEnchantments> type) {
        for (var entry : input.getOrDefault(type, ItemEnchantments.EMPTY).entrySet()) {
            Holder<Enchantment> enchantment = entry.getKey();
            if (enchantment.is(EnchantmentTags.CURSE)) continue;
            this.enchantments.add(new EnchantmentData(type, enchantment, entry.getIntValue()));
        }
    }

    @SafeVarargs
    @SuppressWarnings("SameParameterValue")
    private void addEnchantments(ItemStack input, DataComponentType<ItemEnchantments>... types) {
        for (DataComponentType<ItemEnchantments> type : types) {
            this.addEnchantments(input, type);
        }
    }

    public int getCost() {
        ItemStack input = this.getSlot(0).getItem();
        Optional<EnchantmentData> dataOp = this.getSelectedEnchantment();
        if (dataOp.isEmpty()) return 0;
        EnchantmentData data = dataOp.get();
        int repairCost = input.getOrDefault(DataComponents.REPAIR_COST, 0);
        int anvilCost = data.enchantment().value().getAnvilCost();
        return Math.clamp(
            (long) anvilCost * data.level() * input.getCount() + repairCost,
            0, Integer.MAX_VALUE
        );
    }

    @Override
    public void slotsChanged(Container container) {
        super.slotsChanged(container);
        if (this.getSlot(0).getItem().isEmpty()) this.setSelectedEnchantment(-1);
        this.getSlot(2).set(this.createResult());
    }

    public void setSelectedEnchantment(int index) {
        this.selectedIndex = index;
        this.getSlot(2).set(this.createResult());
    }

    public boolean hasSelectedEnchantment() {
        int selected = this.getSelectedIndex();
        return selected != -1 && selected < this.enchantments.size();
    }

    private Optional<EnchantmentData> getSelectedEnchantment() {
        return ListUtil.safelyGet(this.enchantments, this.getSelectedIndex());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack itemStack;
        Slot slot = this.slots.get(index);
        if (slot.hasItem()) {
            ItemStack clickedItem = slot.getItem();
            itemStack = clickedItem.copy();
            if (index >= 0 && index <= 2) {
                if (!this.moveItemStackTo(itemStack, 3, 39, false)) {
                    return ItemStack.EMPTY;
                } else {
                    if (index == 2) {
                        slot.onTake(player, clickedItem);
                        return ItemStack.EMPTY;
                    }
                    int surplus = clickedItem.getCount() - clickedItem.getMaxStackSize();
                    ItemStack stack = surplus > 0 ? clickedItem.copyWithCount(surplus) : ItemStack.EMPTY;
                    this.getSlot(index).setByPlayer(stack);
                }
            } else {
                ItemStack book;
                if (itemStack.isDamageableItem() || itemStack.is(Items.ENCHANTED_BOOK) || itemStack.isEnchanted()) {
                    if (!this.getSlot(0).hasItem()) {
                        this.getSlot(0).setByPlayer(itemStack);
                        this.getSlot(index).setByPlayer(ItemStack.EMPTY);
                    } else {
                        return ItemStack.EMPTY;
                    }
                } else if (itemStack.is(Items.BOOK)) {
                    if (!this.getSlot(1).hasItem()) {
                        this.getSlot(1).setByPlayer(itemStack);
                        this.getSlot(index).setByPlayer(ItemStack.EMPTY);
                    } else if (
                        (book = this.getSlot(1).getItem()).is(Items.BOOK)
                            && book.getCount() < book.getMaxStackSize()
                    ) {
                        int canSet = book.getMaxStackSize() - book.getCount();
                        canSet = Math.min(itemStack.getCount(), canSet);
                        book.grow(canSet);
                        itemStack.shrink(canSet);
                        this.getSlot(1).setByPlayer(book);
                        this.getSlot(index).setByPlayer(itemStack);
                    } else {
                        return ItemStack.EMPTY;
                    }
                }
            }
        }
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return AbstractContainerMenu.stillValid(this.access, player, ModBlocks.EMBER_GRINDSTONE.get());
    }

    /// 移除
    ///
    /// @param player 玩家
    public void removed(Player player) {
        super.removed(player);
        this.access.execute((_, _) -> {
            this.clearContainer(player, this.tool);
            this.clearContainer(player, this.book);
        });
    }

    protected void clearContainer(Player player, Container container) {
        int i;
        if (!player.isAlive() || player instanceof ServerPlayer && ((ServerPlayer) player).hasDisconnected()) {
            for (i = 0; i < container.getContainerSize(); ++i) {
                player.drop(container.removeItemNoUpdate(i), false, Prediction.SERVER_ONLY);
            }

        } else {
            for (i = 0; i < container.getContainerSize(); ++i) {
                Inventory inventory = player.getInventory();
                if (inventory.player instanceof ServerPlayer) {
                    inventory.placeItemBackInInventory(container.removeItemNoUpdate(i), Prediction.SERVER_ONLY);
                }
            }
        }
    }

    public int calculateMaxRowIndex() {
        return Mth.positiveCeilDiv(this.enchantments.size(), 3) - 2;
    }

    public int getRowIndexForScroll(float scrollOffs) {
        return Math.max((int) (scrollOffs * this.calculateMaxRowIndex()), 0);
    }

    public float getScrollForRowIndex(int rowIndex) {
        return Math.clamp((float) rowIndex / this.calculateMaxRowIndex(), 0.0F, 1.0F);
    }

    public float subtractInputFromScroll(float scrollOffs, double input) {
        return Math.clamp(scrollOffs - (float) (input / this.calculateMaxRowIndex()), 0.0F, 1.0F);
    }

    public boolean canScroll() {
        return this.enchantments.size() > 6;
    }
}
