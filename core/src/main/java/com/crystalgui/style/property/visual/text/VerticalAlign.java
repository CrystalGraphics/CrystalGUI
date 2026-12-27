package com.crystalgui.style.property.visual.text;

import com.crystalgui.style.property.visual.border.LengthPercent;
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
 * .chip  { vertical-align: calc(10% + 1px); }
 * }</pre>
 *
 * @param keyword  the keyword, or null for a length
 * @param length   the length, percentage or {@code calc()}, null for a keyword; {@code em} is pixels by the time it is here
 */
public record VerticalAlign(@Nullable String keyword, @Nullable LengthPercent length) {

    public static final VerticalAlign BASELINE = new VerticalAlign("baseline", null);

    private static final Set<String> KEYWORDS =
            Set.of("baseline", "sub", "super", "text-top", "text-bottom", "middle", "top", "bottom",
                    // What an HTML picture's `align="middle"` is: its middle on the baseline itself
                    "-webkit-baseline-middle");

    @Nullable
    public static VerticalAlign parse(String raw) {
        String text = raw.trim().toLowerCase(Locale.ROOT);
        if (KEYWORDS.contains(text)) return new VerticalAlign(text, null);
        LengthPercent length = LengthPercent.parse(text);
        return length == null ? null : new VerticalAlign(null, length);
    }

    /** Two lengths blend; a keyword swaps halfway. */
    public static VerticalAlign interpolate(VerticalAlign from, VerticalAlign to, float t) {
        if (from.length == null || to.length == null) return t < 0.5f ? from : to;
        return new VerticalAlign(null, LengthPercent.lerp(from.length, to.length, t));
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
        return -length.resolve(percentOf);
    }

    @Override
    public String toString() {
        return keyword != null ? keyword : length.toString();
    }
}
