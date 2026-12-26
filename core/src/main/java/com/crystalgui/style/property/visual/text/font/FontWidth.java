package com.crystalgui.style.property.visual.text.font;

import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.Map;

/**
 * CSS {@code font-width} (once {@code font-stretch}): how condensed or expanded the face is, as a percentage of normal.
 * It moves a variable font's {@code wdth} axis.
 *
 * <pre>{@code
 * font-width: condensed;   // 75%
 * font-width: 112.5%;      // semi-expanded
 * }</pre>
 */
public final class FontWidth {

    private FontWidth() {
    }

    private static final Map<String, Float> KEYWORDS = Map.of("ultra-condensed", 50f, "extra-condensed", 62.5f,
            "condensed", 75f, "semi-condensed", 87.5f, "normal", 100f, "semi-expanded", 112.5f, "expanded", 125f,
            "extra-expanded", 150f, "ultra-expanded", 200f);

    /** The percentage, or null for what CSS refuses. */
    @Nullable
    public static Float parse(String raw) {
        String text = raw.trim().toLowerCase(Locale.ROOT);
        Float keyword = KEYWORDS.get(text);
        if (keyword != null) return keyword;
        if (!text.matches("\\+?(\\d+(\\.\\d+)?|\\.\\d+)%")) return null;
        return Float.parseFloat(text.substring(0, text.length() - 1));
    }
}
