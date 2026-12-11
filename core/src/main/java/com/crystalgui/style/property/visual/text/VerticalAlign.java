package com.crystalgui.style.property.visual.text;

import com.crystalgui.style.CssLength;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.Set;

/**
 * CSS {@code vertical-align}: where a table cell's content sits, or how far text is moved off its baseline.
 *
 * <pre>{@code
 * td { vertical-align: middle; }
 * .exponent { vertical-align: super; }
 * .badge { vertical-align: 3px; }      // up; negative moves down
 * }</pre>
 *
 * @param keyword  the keyword, or null for a length
 * @param length   the length or percentage, null for a keyword
 */
public record VerticalAlign(@Nullable String keyword, @Nullable CssLength length) {

    public static final VerticalAlign BASELINE = new VerticalAlign("baseline", null);

    private static final Set<String> KEYWORDS =
            Set.of("baseline", "sub", "super", "text-top", "text-bottom", "middle", "top", "bottom");

    @Nullable
    public static VerticalAlign parse(String raw) {
        String text = raw.trim().toLowerCase(Locale.ROOT);
        if (KEYWORDS.contains(text)) return new VerticalAlign(text, null);
        CssLength length = CssLength.parse(text);
        return length == null ? null : new VerticalAlign(null, length);
    }

    /**
     * How far down text moves, in pixels, negative for up.
     *
     * @param percentOf what a percentage is of: the line's height
     */
    public float shift(float fontSize, float percentOf) {
        if (keyword != null) {
            return keyword.equals("super") ? -0.34f * fontSize : keyword.equals("sub") ? 0.2f * fontSize : 0f;
        }
        return switch (length.unit()) {
            case PERCENT -> -length.fraction() * percentOf;
            case EM -> -length.value() * fontSize;
            default -> -length.value();
        };
    }

    @Override
    public String toString() {
        return keyword != null ? keyword : length.toString();
    }
}
