package dev.dubhe.anvilcraft.mixin.accessor;

import dev.anvilcraft.lib.v2.wheel.client.gui.component.WheelWidget;
import dev.anvilcraft.lib.v2.wheel.client.gui.screen.WheelScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/** 锤轮盘打开当前状态所在的页，并用砧库选中的条目更新世界预览。 */
@Mixin(value = WheelScreen.class, remap = false)
public interface WheelScreenAccessor {
    @Accessor("wheelWidget")
    WheelWidget anvilcraft$getWheelWidget();

    @Accessor("currentPageIndex")
    void anvilcraft$setPageIndex(int page);

    @Invoker("selectedEntryIndex")
    int anvilcraft$selectedEntryIndex();
}
