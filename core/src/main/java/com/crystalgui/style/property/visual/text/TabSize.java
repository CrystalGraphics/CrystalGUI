package com.crystalgui.style.property.visual.text;

import com.crystalgui.style.CssLength;

import javax.annotation.Nullable;

/**
 * CSS {@code tab-size: <integer> | <length>}: how far apart tab stops are, in spaces or pixels.
 *
 * @param spaces whether {@code value} counts spaces
 */
public record TabSize(float value, boolean spaces) {

    public static final TabSize INITIAL = new TabSize(8f, true);

    @Nullable
    public static TabSize parse(String raw) {
        String text = raw.trim();
        if (text.matches("[0-9]{0,6}\\.?[0-9]{1,6}")) return new TabSize(Float.parseFloat(text), true);
        CssLength length = CssLength.parse(text);
        if (length == null || length.unit() != CssLength.Unit.PX || length.value() < 0f) return null;
        return new TabSize(length.value(), false);
    }

    @Override
    public String toString() {
        if (!spaces) return value + "px";
        return value == (int) value ? String.valueOf((int) value) : String.valueOf(value);
    }

    /** Partway between two sizes, never below zero. A number of spaces and a length change halfway. */
    public static TabSize interpolate(TabSize from, TabSize to, float t) {
        if (from.spaces != to.spaces) return t < 0.5f ? from : to;
        return new TabSize(Math.max(0f, from.value + (to.value - from.value) * t), from.spaces);
    }
}
