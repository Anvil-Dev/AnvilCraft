package dev.dubhe.anvilcraft.client.gui.screen;

import dev.dubhe.anvilcraft.client.gui.component.TextWidget;
import dev.dubhe.anvilcraft.util.WatchableCyclingValue;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/** 让数字显示框和输入框与同一行的加减按钮共用调节逻辑。 */
abstract class NumberInputScreen<T extends AbstractContainerMenu> extends AbstractContainerScreen<T> {
    private final Map<AbstractWidget, IntConsumer> numberFields = new LinkedHashMap<>();

    protected NumberInputScreen(T menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    protected NumberInputScreen(T menu, Inventory inventory, Component title, int width, int height) {
        super(menu, inventory, title, width, height);
    }

    @Override
    protected void init() {
        super.init();
        this.numberFields.clear();
    }

    protected IntConsumer bindNumber(AbstractWidget field, IntConsumer change) {
        IntConsumer step = direction -> {
            if (!ScreenEditing.isReadOnly()) {
                change.accept(direction);
            }
        };
        this.numberFields.put(field, step);
        return step;
    }

    protected IntConsumer addNumber(int x, int y, IntSupplier value, IntConsumer change) {
        var field = this.addRenderableWidget(new TextWidget(x, y, 20, 8, this.font,
            () -> Component.literal(Integer.toString(value.getAsInt()))));
        return this.bindNumber(field, change);
    }

    protected IntConsumer addNumber(int x, int y, WatchableCyclingValue<Integer> value) {
        return this.addNumber(x, y, value::get, step -> {
            if (step > 0) {
                value.next();
            } else {
                value.previous();
            }
            value.notifyServer();
        });
    }

    @Override
    public final boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY != 0) {
            for (var entry : this.numberFields.entrySet()) {
                AbstractWidget field = entry.getKey();
                if (field.isVisible() && field.getRectangle().containsPoint(Mth.floor(mouseX), Mth.floor(mouseY))) {
                    entry.getValue().accept(scrollY > 0 ? 1 : -1);
                    return true;
                }
            }
        }
        return this.scrollOutsideNumbers(mouseX, mouseY, scrollX, scrollY);
    }

    protected boolean scrollOutsideNumbers(double mouseX, double mouseY, double scrollX, double scrollY) {
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }
}
