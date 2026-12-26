package com.crystalgui.style.property.visual.lanes;

import com.crystalgui.style.CssLength;

/**
 * CSS {@code fit-tolerance}: how much taller than the shortest lane another may be and still tie with it, for where
 * the next item goes. {@code normal} is {@code 1em}.
 *
 * <pre>{@code
 * fit-tolerance: 0;          // only the strictly shortest lane
 * fit-tolerance: 2em;        // lanes within two lines of the shortest tie
 * fit-tolerance: infinite;   // every lane ties: items go in order, round the lanes
 * }</pre>
 *
 * @param infinite every lane ties
 * @param length   the tolerance, or null for {@code normal}
 */
public record FitTolerance(boolean infinite, CssLength length) {

    public static final FitTolerance NORMAL = new FitTolerance(false, null);
    public static final FitTolerance INFINITE = new FitTolerance(true, null);

    /** {@code raw} read as a tolerance, or null: a negative length is refused. */
    public static FitTolerance parse(String raw) {
        String text = raw.trim();
        if (text.equalsIgnoreCase("normal")) return NORMAL;
        if (text.equalsIgnoreCase("infinite")) return INFINITE;
        CssLength length = CssLength.parse(text);
        return length == null || length.value() < 0f ? null : new FitTolerance(false, length);
    }

    /** The tolerance in the box's pixels, {@code font} the container's font size, {@code basis} its grid-axis content size. */
    public float pixels(float font, float basis) {
        if (infinite) return Float.POSITIVE_INFINITY;
        if (length == null) return font;
        return switch (length.unit()) {
            case EM -> length.value() * font;
            case PERCENT -> length.fraction() * basis;
            default -> length.value();
        };
    }

    @Override
    public String toString() {
        return infinite ? "infinite" : length == null ? "normal" : length.toString();
    }
}
