package com.campus.eats.support;

import java.util.Arrays;
import java.util.List;

/** 逗号分隔字符串与列表互转（商家标签 / 服务 / 优惠）。 */
public final class Texts {

    private Texts() {
    }

    public static List<String> split(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        return Arrays.stream(text.split(",")).map(String::trim).filter(item -> !item.isEmpty()).toList();
    }

    public static String join(List<String> values) {
        return values == null || values.isEmpty() ? "" : String.join(",", values);
    }
}
