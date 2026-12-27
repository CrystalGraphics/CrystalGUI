package com.crystalgui.style.property.visual.border.image;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.jetbrains.annotations.Nullable;

import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.property.StyleValue;
import com.crystalgui.style.property.visual.border.LengthPercent;

/**
 * CSS {@code border-image-width} and {@code border-image-outset}: a length for each side.
 *
 * <pre>{@code
 * border-image-width: 1;            // each side's own border width, once
 * border-image-width: 12px 2 auto;  // a length; twice the border; the slice's own size
 * border-image-outset: 4px;         // drawn 4px beyond the border box
 * }</pre>
 *
 * <ul>
 *   <li>A bare number is that many times the side's border width, so it draws nothing where there is no border.</li>
 *   <li>{@code border-image-outset} takes no percentage and no {@code auto}.</li>
 * </ul>
 */
public record BorderImageSides(Side top, Side right, Side bottom, Side left) {

    public enum Kind { NUMBER, LENGTH, PERCENT, AUTO }

    /**
     * One side: {@code value} is the multiple, the pixels or the fraction, by its kind. A percentage can have
     * {@code pixels} added to it, as part-way between a percentage and a length.
     */
    public record Side(Kind kind, float value, float pixels) {

        public Side(Kind kind, float value) {
            this(kind, value, 0f);
        }

        /**
         * In pixels.
         *
         * @param border the side's border width, for a number
         * @param extent the border image area's length across this side, for a percentage
         * @param slice  the slice's size, for {@code auto}
         */
        public float resolve(float border, float extent, float slice) {
            return switch (kind) {
                case NUMBER -> value * border;
                case LENGTH -> value;
                case PERCENT -> Math.max(0f, value * extent + pixels);
                case AUTO -> slice;
            };
        }

        String write() {
            return switch (kind) {
                case NUMBER -> number(value);
                case LENGTH -> number(value) + "px";
                case PERCENT -> pixels == 0f ? number(value * 100f) + "%"
                        : "calc(" + number(value * 100f) + "% + " + number(pixels) + "px)";
                case AUTO -> "auto";
            };
        }

        @Nullable
        private static Side parse(String token, boolean outset) {
            if (token.equals("auto")) return outset ? null : new Side(Kind.AUTO, 0f);
            Float number = parseNumber(token);
            if (number != null) return number < 0f ? null : new Side(Kind.NUMBER, number);
            LengthPercent length = LengthPercent.parse(token);
            if (length != null && length.isCalc() && !outset) {
                float none = length.resolve(0f);
                return new Side(Kind.PERCENT, length.resolve(1f) - none, none);
            }
            if (length == null || length.value < 0f || length.percent && outset) return null;
            return new Side(length.percent ? Kind.PERCENT : Kind.LENGTH, length.value);
        }
    }

    public static final BorderImageSides WIDTH = all(new Side(Kind.NUMBER, 1f));
    public static final BorderImageSides OUTSET = all(new Side(Kind.NUMBER, 0f));

    public static BorderImageSides all(Side side) {
        return new BorderImageSides(side, side, side, side);
    }

    /** One to four sides, as CSS expands them; null for anything else. */
    @Nullable
    public static BorderImageSides parse(String raw, boolean outset) {
        List<Side> sides = new ArrayList<>(4);
        for (String token : CssParsingUtil.splitTopLevelSpaces(raw.trim().toLowerCase(Locale.ROOT))) {
            Side side = Side.parse(token, outset);
            if (side == null || sides.size() == 4) return null;
            sides.add(side);
        }
        if (sides.isEmpty()) return null;
        return new BorderImageSides(sides.get(0), edge(sides, 1), edge(sides, 2), edge(sides, 3));
    }

    public String write() {
        return top.write() + " " + right.write() + " " + bottom.write() + " " + left.write();
    }

    /** CSS's expansion of a one-to-four list: right from top, bottom from top, left from right. */
    static <T> T edge(List<T> values, int side) {
        if (side < values.size()) return values.get(side);
        return side == 3 && values.size() > 1 ? values.get(1) : values.get(0);
    }

    @Nullable
    static Float parseNumber(String token) {
        if (token.isEmpty()) return null;
        for (int i = 0; i < token.length(); i++) {
            char c = token.charAt(i);
            if ((c < '0' || c > '9') && c != '.' && !(i == 0 && (c == '+' || c == '-'))) return null;
        }
        try {
            return Float.parseFloat(token);
        } catch (NumberFormatException notOne) {
            return null;
        }
    }

    static String number(float value) {
        return value == Math.rint(value) ? Integer.toString((int) value) : Float.toString(value);
    }

    public static final class Width extends StyleValue<BorderImageSides> {

        public Width(String raw) {
            super(raw);
        }

        @Override
        protected @Nullable BorderImageSides doCompute(String raw) {
            return BorderImageSides.parse(raw, false);
        }
    }

    public static final class Outset extends StyleValue<BorderImageSides> {

        public Outset(String raw) {
            super(raw);
        }

        @Override
        protected @Nullable BorderImageSides doCompute(String raw) {
            return BorderImageSides.parse(raw, true);
        }
    }

    /** Partway between two, side by side. Every side must keep its kind, or the whole value changes halfway. */
    public static BorderImageSides interpolate(BorderImageSides from, BorderImageSides to, float t) {
        if (!blends(from.top(), to.top()) || !blends(from.right(), to.right()) || !blends(from.bottom(), to.bottom())
                || !blends(from.left(), to.left())) {
            return t < 0.5f ? from : to;
        }
        return new BorderImageSides(between(from.top(), to.top(), t), between(from.right(), to.right(), t),
                between(from.bottom(), to.bottom(), t), between(from.left(), to.left(), t));
    }

    private static boolean blends(Side from, Side to) {
        return from.kind() == to.kind() || measured(from.kind()) && measured(to.kind());
    }

    private static boolean measured(Kind kind) {
        return kind == Kind.LENGTH || kind == Kind.PERCENT;
    }

    private static Side between(Side from, Side to, float t) {
        if (from.kind() == to.kind() && from.pixels() == 0f && to.pixels() == 0f) {
            return new Side(from.kind(), Math.max(0f, mix(from.value(), to.value(), t)));
        }
        // A length is all pixels, a percentage its share and whatever was added
        float share = mix(from.kind() == Kind.PERCENT ? from.value() : 0f, to.kind() == Kind.PERCENT ? to.value() : 0f, t);
        float pixels = mix(from.kind() == Kind.LENGTH ? from.value() : from.pixels(),
                to.kind() == Kind.LENGTH ? to.value() : to.pixels(), t);
        return new Side(Kind.PERCENT, share, pixels);
    }

    private static float mix(float from, float to, float t) {
        return from + (to - from) * t;
    }
}
