package com.crystalgui.style.property.visual.table;

import com.crystalgui.style.CssLength;
import com.crystalgui.style.CssParsingUtil;

import javax.annotation.Nullable;
import java.util.List;

/** CSS {@code border-spacing}: the gap between cells, across then down; one length is both. */
public record BorderSpacing(CssLength x, CssLength y) {

    public static final BorderSpacing NONE = new BorderSpacing(CssLength.parse("0"), CssLength.parse("0"));

    @Nullable
    public static BorderSpacing parse(String raw) {
        List<String> words = CssParsingUtil.splitTopLevelSpaces(raw.trim());
        if (words.isEmpty() || words.size() > 2) return null;
        CssLength x = CssLength.parse(words.get(0));
        CssLength y = words.size() == 2 ? CssLength.parse(words.get(1)) : x;
        return x == null || y == null || refused(x) || refused(y) ? null : new BorderSpacing(x, y);
    }

    private static boolean refused(CssLength length) {
        return length.unit() == CssLength.Unit.PERCENT || length.value() < 0f;
    }

    public String css() {
        return word(x) + " " + word(y);
    }

    private static String word(CssLength length) {
        float value = length.value();
        String number = value == (long) value ? Long.toString((long) value) : Float.toString(value);
        return number + (length.unit() == CssLength.Unit.EM ? "em" : "px");
    }

    /** Partway between two spacings, each axis as {@link CssLength#interpolate}. */
    public static BorderSpacing interpolate(BorderSpacing from, BorderSpacing to, float t) {
        return new BorderSpacing(CssLength.interpolate(from.x, to.x, t), CssLength.interpolate(from.y, to.y, t));
    }
}
