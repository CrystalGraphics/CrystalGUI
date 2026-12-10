package com.crystalgui.style.property.general.enums;

import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StyleValue;

public class EnumValue<T extends Enum<T>> extends StyleValue<T> {
    private final Class<T> clazz;

    public EnumValue(Class<T> clazz, String rawValue) {
        super(rawValue);
        this.clazz = clazz;
    }

    public static <T extends Enum<T>> StyleProperty.ValueParser<T> of(Class<T> clazz) {
        return raw -> new EnumValue<>(clazz, raw);
    }

    @Override
    protected T doCompute(String rawValue) {
        // The CSS spelling alone: FLEX_START is flex-start, in any case, and flex_start is nothing
        String keyword = rawValue.trim();
        for (var constant : clazz.getEnumConstants()) {
            if (constant.name().replace('_', '-').equalsIgnoreCase(keyword)) {
                return constant;
            }
        }
        return null;
    }
}
