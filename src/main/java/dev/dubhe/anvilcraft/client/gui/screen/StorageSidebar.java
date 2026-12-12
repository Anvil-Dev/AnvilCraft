package dev.dubhe.anvilcraft.client.gui.screen;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.Lists;
import dev.anvilcraft.lib.v2.util.UnlimitedItemStack;
import dev.dubhe.anvilcraft.client.gui.component.SwitchableButton;
import dev.dubhe.anvilcraft.client.gui.component.TexturedButton;
import dev.dubhe.anvilcraft.client.gui.component.category.CategoryList;
import dev.dubhe.anvilcraft.client.rpc.SettingClientStub;
import dev.dubhe.anvilcraft.client.rpc.StorageClientStub;
import dev.dubhe.anvilcraft.constant.SharedTextures;
import dev.dubhe.anvilcraft.rpc.StorageServerStub;
import dev.dubhe.anvilcraft.saved.setting.StorageSetting;
import dev.dubhe.anvilcraft.saved.setting.mode.NbtDisplayMode;
import dev.dubhe.anvilcraft.saved.setting.mode.OrderMode;
import dev.dubhe.anvilcraft.saved.setting.mode.SearchMode;
import dev.dubhe.anvilcraft.saved.setting.mode.SortMode;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

/** 管理分类、搜索和排序控件，按当前显示设置过滤仓储列表。 */
final class StorageSidebar {
    private final StorageScreen screen;
    private static final Identifier SEARCH_CLEAR = SharedTextures.textureGui("misc/storage_station/search_clear");
    private static final Identifier SEARCH_RETENTION = SharedTextures.textureGui("misc/storage_station/search_retention");
    private static final Identifier SORT_COUNT = SharedTextures.textureGui("misc/storage_station/sort_by_number");
    private static final Identifier SORT_MOD = SharedTextures.textureGui("misc/storage_station/sort_by_mod");
    private static final Identifier SORT_NAME = SharedTextures.textureGui("misc/storage_station/sort_by_name");
    private static final Identifier SORT_COUNT_REVERSED = SharedTextures.textureGui("misc/storage_station/sort_by_number_reverse");
    private static final Identifier SORT_NAME_REVERSED = SharedTextures.textureGui("misc/storage_station/sort_by_name_reverse");
    private static final Identifier ORDER_SEQUENTIAL = SharedTextures.textureGui("misc/storage_station/sequential_order");
    private static final Identifier ORDER_REVERSE = SharedTextures.textureGui("misc/storage_station/reverse_order");
    private static final Identifier NBT_UNFOLD = SharedTextures.textureGui("misc/storage_station/nbt_unfold");
    private static final Identifier NBT_FOLD = SharedTextures.textureGui("misc/storage_station/nbt_fold");
    @Nullable EditBox search;
    @Nullable CategoryList categories;

    StorageSidebar(StorageScreen screen) {
        this.screen = screen;
    }

    void init() {
        this.search = this.screen.addSectionWidget(new EditBox(
            this.screen.contentFont(),
            this.screen.sx(6),
            this.screen.top + 7,
            94,
            9,
            Component.translatable("screen.anvilcraft.storage.search.edit")
        ));
        this.search.setValue(this.screen.viewSettings().storage().getSearchContent());
        this.search.setBordered(false);
        this.search.setResponder(content -> {
            if (this.screen.preview != null) {
                return;
            }
            SettingClientStub.update(content);
            this.screen.storageList.reorder(false);
        });
        final SwitchableButton searchMode = this.screen.addSectionWidget(new SwitchableButton(
            this.screen.sx(2),
            this.screen.top + 23,
            24,
            20,
            ImmutableList.of(
                StorageSidebar.SEARCH_CLEAR,
                StorageSidebar.SEARCH_RETENTION
            ),
            20,
            24,
            40,
            (_, index) -> {
                SettingClientStub.update(SearchMode.values()[index]);
                this.screen.storageList.reorder();
            }
        ));
        List<Identifier> sortTextures = Lists.newArrayList(
            StorageSidebar.SORT_COUNT,
            StorageSidebar.SORT_MOD,
            StorageSidebar.SORT_NAME
        );
        final SwitchableButton sortMode = this.screen.addSectionWidget(new SwitchableButton(
            this.screen.sx(28),
            this.screen.top + 23,
            24,
            20,
            sortTextures,
            20,
            24,
            40,
            (_, index) -> {
                SettingClientStub.update(SortMode.values()[index]);
                this.screen.storageList.reorder();
            }
        ));
        final SwitchableButton orderMode = this.screen.addSectionWidget(new SwitchableButton(
            this.screen.sx(54),
            this.screen.top + 23,
            24,
            20,
            ImmutableList.of(
                StorageSidebar.ORDER_SEQUENTIAL,
                StorageSidebar.ORDER_REVERSE
            ),
            20,
            24,
            40,
            (_, index) -> {
                OrderMode mode = OrderMode.values()[index];
                SettingClientStub.update(mode);
                if (mode == OrderMode.SEQUENTIAL) {
                    sortTextures.set(0, StorageSidebar.SORT_COUNT);
                    sortTextures.set(2, StorageSidebar.SORT_NAME);
                } else {
                    sortTextures.set(0, StorageSidebar.SORT_COUNT_REVERSED);
                    sortTextures.set(2, StorageSidebar.SORT_NAME_REVERSED);
                }
                this.screen.storageList.reorder();
            }
        ));
        final SwitchableButton nbtMode = this.screen.addSectionWidget(new SwitchableButton(
            this.screen.sx(80),
            this.screen.top + 23,
            24,
            20,
            ImmutableList.of(
                StorageSidebar.NBT_UNFOLD,
                StorageSidebar.NBT_FOLD
            ),
            20,
            24,
            40,
            (_, index) -> {
                SettingClientStub.update(NbtDisplayMode.values()[index]);
                this.screen.storageList.reorder();
            }
        ));
        this.categories = this.screen.addSectionWidget(new CategoryList(
            this.screen.sx(7),
            this.screen.top + 49,
            this.screen.viewSettings(),
            _ -> SettingClientStub.update(SettingClientStub.listed().stream().toList())
                .thenRunAsync(this.screen.storageList::reorder, this.screen.callbackExecutor()),
            _ -> this.screen.getMinecraft().setScreenAndShow(new CategorySettingsScreen(this.screen.sourcePos, this.screen.displayTitle))
        ));
        this.screen.addSectionWidget(new TexturedButton(
            this.screen.sx(278),
            this.screen.top + 139,
            18,
            20,
            StorageScreen.PUT,
            20,
            18,
            40,
            _ -> this.screen.deposit(this.screen.fluidView.fluidPourButton() == 0, this.screen.getMinecraft().hasShiftDown())
        ));
        this.screen.addSectionWidget(new TexturedButton(
            this.screen.sx(278),
            this.screen.top + 161,
            18,
            20,
            StorageScreen.TAKE,
            20,
            18,
            40,
            _ -> StorageClientStub.take(this.screen.sourcePos).thenAcceptAsync(
                result -> {
                    if (result.changed()) {
                        this.screen.storageList.reorder(false);
                    }
                },
                this.screen.callbackExecutor()
            )
        ));

        if (this.screen.preview == null) {
            SettingClientStub.load().thenAcceptAsync(
                setting -> {
                    if (this.categories != null) {
                        this.categories.rebuild(setting);
                    }
                    StorageSetting storage = setting.storage();
                    if (this.screen.flipped != storage.isFlipped()) {
                        this.screen.refreshWidgets();
                        return;
                    }
                    Objects.requireNonNull(this.search).setValue(storage.getSearchContent());
                    searchMode.setCurrent(storage.getSearch().ordinal());
                    sortMode.setCurrent(storage.getSort().ordinal());
                    orderMode.setCurrent(storage.getOrder().ordinal());
                    nbtMode.setCurrent(storage.getNbtDisplay().ordinal());
                    if (storage.getOrder() == OrderMode.SEQUENTIAL) {
                        sortTextures.set(0, StorageSidebar.SORT_COUNT);
                        sortTextures.set(2, StorageSidebar.SORT_NAME);
                    } else {
                        sortTextures.set(0, StorageSidebar.SORT_COUNT_REVERSED);
                        sortTextures.set(2, StorageSidebar.SORT_NAME_REVERSED);
                    }
                    this.screen.storageList.reorder();
                },
                this.screen.callbackExecutor()
            );
        }
    }

    IntList applySearchFilter(IntList order) {
        String search = this.screen.viewSettings().storage().getSearchContent().strip().toLowerCase(Locale.ROOT);
        if (search.isEmpty() || search.charAt(0) == '@' || search.charAt(0) == '#') {
            return order;
        }
        IntArrayList filtered = new IntArrayList(order.size());
        for (int slot : order) {
            // 流体伪槽位按流体名称与 id path 过滤，不能当作空物品丢弃
            if (slot >= StorageScreen.FLUID_SLOT_BASE) {
                StorageServerStub.FluidEntry entry = this.screen.fluidView.getFluidSlot(slot);
                if (entry == null) {
                    continue;
                }
                FluidStack icon = entry.icon();
                String fluidName = icon.getHoverName().getString().toLowerCase(Locale.ROOT);
                String fluidIdPath = BuiltInRegistries.FLUID.getKey(icon.getFluid()).getPath();
                if (fluidName.contains(search) || fluidIdPath.contains(search)) {
                    filtered.add(slot);
                }
                continue;
            }
            UnlimitedItemStack stack = this.screen.storageList.getDisplayedStack(slot);
            if (stack.isEmpty()) {
                continue;
            }
            String name = stack.toStack().getHoverName().getString().toLowerCase(Locale.ROOT);
            String idPath = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
            if (name.contains(search) || idPath.contains(search)) {
                filtered.add(slot);
            }
        }
        return filtered;
    }
}
