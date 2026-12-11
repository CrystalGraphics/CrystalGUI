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
        if (length == null || length.unit() == CssLength.Unit.PERCENT || length.value() < 0f) return null;
        float pixels = length.unit() == CssLength.Unit.EM ? length.value() * 16f : length.value();
        return new TabSize(pixels, false);
    }

    @Override
    public String toString() {
        if (!spaces) return value + "px";
        return value == (int) value ? String.valueOf((int) value) : String.valueOf(value);
    }
}
