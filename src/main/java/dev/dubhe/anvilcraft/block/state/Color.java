package dev.dubhe.anvilcraft.block.state;

import com.mojang.serialization.Codec;
import lombok.Getter;
import lombok.experimental.Accessors;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

@Accessors(fluent = true)
public enum Color implements StringRepresentable {
    WHITE("white", Items.DYE.white(), DyeColor.WHITE),
    LIGHT_GRAY("light_gray", Items.DYE.lightGray(), DyeColor.LIGHT_GRAY),
    GRAY("gray", Items.DYE.gray(), DyeColor.GRAY),
    BLACK("black", Items.DYE.black(), DyeColor.BLACK),
    BROWN("brown", Items.DYE.brown(), DyeColor.BROWN),
    RED("red", Items.DYE.red(), DyeColor.RED),
    ORANGE("orange", Items.DYE.orange(), DyeColor.ORANGE),
    YELLOW("yellow", Items.DYE.yellow(), DyeColor.YELLOW),
    LIME("lime", Items.DYE.lime(), DyeColor.LIME),
    GREEN("green", Items.DYE.green(), DyeColor.GREEN),
    CYAN("cyan", Items.DYE.cyan(), DyeColor.CYAN),
    LIGHT_BLUE("light_blue", Items.DYE.lightBlue(), DyeColor.LIGHT_BLUE),
    BLUE("blue", Items.DYE.blue(), DyeColor.BLUE),
    PURPLE("purple", Items.DYE.purple(), DyeColor.PURPLE),
    MAGENTA("magenta", Items.DYE.magenta(), DyeColor.MAGENTA),
    PINK("pink", Items.DYE.pink(), DyeColor.PINK);

    private final String name;

    @Getter
    private final Item dyeItem;

    @Getter
    private final DyeColor color;

    public static final Codec<Color> CODEC = StringRepresentable.fromValues(Color::values);

    Color(String name, Item dyeItem, DyeColor color) {
        this.name = name;
        this.dyeItem = dyeItem;
        this.color = color;
    }

    public String toString() {
        return this.name;
    }

    @Override
    public String getSerializedName() {
        return this.name;
    }

    @Nullable
    public static Color getColorByDyeItem(Item dyeItem) {
        if (dyeItem == Items.DYE.black()) {
            return Color.BLACK;
        } else if (dyeItem == Items.DYE.blue()) {
            return Color.BLUE;
        } else if (dyeItem == Items.DYE.brown()) {
            return Color.BROWN;
        } else if (dyeItem == Items.DYE.cyan()) {
            return Color.CYAN;
        } else if (dyeItem == Items.DYE.gray()) {
            return Color.GRAY;
        } else if (dyeItem == Items.DYE.green()) {
            return Color.GREEN;
        } else if (dyeItem == Items.DYE.lightBlue()) {
            return Color.LIGHT_BLUE;
        } else if (dyeItem == Items.DYE.lightGray()) {
            return Color.LIGHT_GRAY;
        } else if (dyeItem == Items.DYE.lime()) {
            return Color.LIME;
        } else if (dyeItem == Items.DYE.magenta()) {
            return Color.MAGENTA;
        } else if (dyeItem == Items.DYE.orange()) {
            return Color.ORANGE;
        } else if (dyeItem == Items.DYE.pink()) {
            return Color.PINK;
        } else if (dyeItem == Items.DYE.purple()) {
            return Color.PURPLE;
        } else if (dyeItem == Items.DYE.red()) {
            return Color.RED;
        } else if (dyeItem == Items.DYE.white()) {
            return Color.WHITE;
        } else if (dyeItem == Items.DYE.yellow()) {
            return Color.YELLOW;
        } else {
            return null;
        }
    }

    public static Color getColorByIndex(int index) {
        Color[] values = Color.values();
        if (index >= 0 && index < values.length) {
            return values[index];
        }
        return values[0];
    }
}
