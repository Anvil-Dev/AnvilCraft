package dev.dubhe.anvilcraft.util;

import dev.dubhe.anvilcraft.AnvilCraft;
import net.minecraft.resources.Identifier;

import java.util.function.Predicate;

/// 标识符工具类
///
/// <p>提供以 AnvilCraft 命名空间作为默认值的解析与显示、以及按条件替换命名空间的工具方法</p>
public final class IdentifierUtil {
    private IdentifierUtil() {
    }

    /// 解析标识符，缺省命名空间或命名空间为空时使用 AnvilCraft
    ///
    /// @param raw 原始标识符字符串
    /// @return 解析后的标识符
    public static Identifier parseWithAncAsDefault(String raw) {
        int separator = raw.indexOf(Identifier.NAMESPACE_SEPARATOR);
        if (separator < 0) {
            return Identifier.fromNamespaceAndPath(AnvilCraft.MOD_ID, raw);
        }
        String path = raw.substring(separator + 1);
        if (separator == 0) {
            return Identifier.fromNamespaceAndPath(AnvilCraft.MOD_ID, path);
        }
        return Identifier.fromNamespaceAndPath(raw.substring(0, separator), path);
    }

    /// 将标识符转换为短字符串，AnvilCraft 命名空间省略
    ///
    /// @param location 标识符
    /// @return 短字符串形式
    public static String toShortStringWithAncAsDefault(Identifier location) {
        return location.getNamespace().equals(AnvilCraft.MOD_ID) ? location.getPath() : location.toString();
    }

    /// 当命名空间满足条件时替换为指定命名空间
    ///
    /// @param original  原标识符
    /// @param namespace 目标命名空间
    /// @param tester    命名空间判定条件
    /// @return 替换后的标识符；条件不满足时返回原标识符
    public static Identifier replaceNamespaceWhen(
        Identifier original,
        String namespace,
        Predicate<String> tester
    ) {
        if (!tester.test(original.getNamespace())) {
            return original;
        }
        return Identifier.fromNamespaceAndPath(namespace, original.getPath());
    }
}
