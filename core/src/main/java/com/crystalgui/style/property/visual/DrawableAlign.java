package com.crystalgui.style.property.visual;

import com.crystalgui.style.CssLength;
import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.property.StyleValue;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

/**
 * Where a fitted drawable sits within its layer box when it doesn't exactly fill it — CSS's
 * {@code <position>}: a share of the leftover space on each axis, plus pixels.
 *
 * <p>Inert under {@link DrawableFit#FILL} (nothing left over to distribute). Relevant for
 * {@code CONTAIN}/{@code NONE} (drawable smaller than the box) and {@code COVER} (larger — the
 * factors then choose which part overflows).</p>
 */
public record DrawableAlign(float xFactor, float xOffset, float yFactor, float yOffset) {

    public static final DrawableAlign TOP_LEFT = new DrawableAlign(0f, 0f, 0f, 0f);
    public static final DrawableAlign TOP = new DrawableAlign(0.5f, 0f, 0f, 0f);
    public static final DrawableAlign TOP_RIGHT = new DrawableAlign(1f, 0f, 0f, 0f);
    public static final DrawableAlign LEFT = new DrawableAlign(0f, 0f, 0.5f, 0f);
    /** CSS's own {@code object-position} default. */
    public static final DrawableAlign CENTER = new DrawableAlign(0.5f, 0f, 0.5f, 0f);
    public static final DrawableAlign RIGHT = new DrawableAlign(1f, 0f, 0.5f, 0f);
    public static final DrawableAlign BOTTOM_LEFT = new DrawableAlign(0f, 0f, 1f, 0f);
    public static final DrawableAlign BOTTOM = new DrawableAlign(0.5f, 0f, 1f, 0f);
    public static final DrawableAlign BOTTOM_RIGHT = new DrawableAlign(1f, 0f, 1f, 0f);

    private static final DrawableAlign[] NAMED =
            {TOP_LEFT, TOP, TOP_RIGHT, LEFT, CENTER, RIGHT, BOTTOM_LEFT, BOTTOM, BOTTOM_RIGHT};

    /** The place at these, one of the nine constants where it is one. */
    public static DrawableAlign of(float xFactor, float xOffset, float yFactor, float yOffset) {
        for (DrawableAlign a : NAMED) {
            if (a.xFactor == xFactor && a.xOffset == xOffset && a.yFactor == yFactor && a.yOffset == yOffset) return a;
        }
        return new DrawableAlign(xFactor, xOffset, yFactor, yOffset);
    }

    /**
     * One way's half of a position: a share of the leftover space plus pixels, as {@code background-position-x} and
     * {@code -y} hold it.
     *
     * <pre>{@code
     * background-position-x: right 8px;     // factor 1, offset -8
     * background-position-y: 25%;           // factor 0.25
     * }</pre>
     */
    public record Axis(float factor, float offset) {
        /** The left or top edge. */
        public static final Axis START = new Axis(0f, 0f);

        /** {@code center}, a side with how far in from it, or a length or percentage; null where {@code raw} is none. */
        @Nullable
        public static Axis parse(String raw, boolean across) {
            // `x-start` and its kin are the physical sides: layout is left to right and top to bottom
            String physical = raw.trim().toLowerCase(Locale.ROOT)
                    .replace(across ? "x-start" : "y-start", across ? "left" : "top")
                    .replace(across ? "x-end" : "y-end", across ? "right" : "bottom");
            List<String> t = CssParsingUtil.splitTopLevelSpaces(physical);
            if (t.isEmpty() || t.size() > 2) return null;
            float[] at = {Float.NaN, 0f, Float.NaN, 0f};
            int into = across ? 0 : 2;
            if (t.size() == 1) {
                return Value.axis(at, into, t.get(0)) ? new Axis(at[into], at[into + 1]) : null;
            }
            boolean far = t.get(0).equals(across ? "right" : "bottom");
            if (!far && !t.get(0).equals(across ? "left" : "top") || !Value.isLength(t.get(1))) return null;
            CssLength in = CssLength.parse(t.get(1));
            if (in.unit() == CssLength.Unit.PERCENT) return new Axis(far ? 1f - in.fraction() : in.fraction(), 0f);
            return new Axis(far ? 1f : 0f, far ? -in.value() : in.value());
        }

        public static String write(Axis axis, boolean across) {
            if (axis.offset == 0f) return percent(axis.factor);
            if (axis.factor == 1f) return (across ? "right " : "bottom ") + -axis.offset + "px";
            return axis.offset + "px";
        }
    }

    /** As CSS writes it: {@code left top}, {@code center}, {@code right center}, {@code right 4px top 30%}. */
    public static String write(DrawableAlign align) {
        if (align.xOffset == 0f && align.yOffset == 0f && isEdge(align.xFactor) && isEdge(align.yFactor)) {
            String x = align.xFactor == 0f ? "left" : align.xFactor == 1f ? "right" : "center";
            String y = align.yFactor == 0f ? "top" : align.yFactor == 1f ? "bottom" : "center";
            return x.equals(y) ? x : x + " " + y;
        }
        return side(align.xFactor, align.xOffset, "left", "right") + " " + side(align.yFactor, align.yOffset, "top", "bottom");
    }

    /** A share as CSS writes it, to a thousandth of a percent: {@code 0.3} is {@code 30.0%}, not {@code 30.000002%}. */
    private static String percent(float factor) {
        return Math.round(factor * 100000f) / 1000f + "%";
    }

    private static boolean isEdge(float factor) {
        return factor == 0f || factor == 0.5f || factor == 1f;
    }

    private static String side(float factor, float offset, String start, String end) {
        if (offset == 0f) return start + " " + percent(factor);
        return factor == 1f ? end + " " + -offset + "px" : start + " " + offset + "px";
    }

    /**
     * CSS {@code <position>}: one, two or four keywords, lengths or percentages. {@link #background} also takes the three
     * {@code background-position} alone allows.
     *
     * <pre>
     *   background-position: center;            background-position: 30% 10px;
     *   background-position: bottom left;       background-position: right 4px top 4px;
     * </pre>
     */
    public static final class Value extends StyleValue<DrawableAlign> {

        public Value(String raw) {
            super(raw);
        }

        @Override
        protected @Nullable DrawableAlign doCompute(String raw) {
            return read(raw, false);
        }

        /** CSS {@code <bg-position>}: {@code <position>}, and three values such as {@code left 4px top}. */
        @Nullable
        public static DrawableAlign background(String raw) {
            return read(raw, true);
        }

        @Nullable
        private static DrawableAlign read(String raw, boolean three) {
            List<String> t = CssParsingUtil.splitTopLevelSpaces(raw.toLowerCase(Locale.ROOT));
            if (t.isEmpty() || t.size() > 4 || t.size() == 3 && !three) return null;
            // Four is two sides, each with how far in from it
            if (t.size() == 4 && !(isLength(t.get(1)) && isLength(t.get(3)))) return null;
            // Across's share and pixels, then down's; a NaN share is one not yet said. A local: workers parse too
            float[] at = {Float.NaN, 0f, Float.NaN, 0f};
            if (t.size() <= 2 && (isLength(t.get(0)) || t.size() == 2 && isLength(t.get(1)))) {
                // With a length among two, the first is across and the second down
                if (!axis(at, 0, t.get(0)) || !axis(at, 2, t.size() == 2 ? t.get(1) : "center")) return null;
            } else if (!keywords(at, t)) {
                return null;
            }
            return DrawableAlign.of(Float.isNaN(at[0]) ? 0.5f : at[0], at[1], Float.isNaN(at[2]) ? 0.5f : at[2], at[3]);
        }

        /** Keywords in either order, each side one optionally followed by how far in from it. */
        private static boolean keywords(float[] at, List<String> t) {
            int centres = 0;
            for (int i = 0; i < t.size(); i++) {
                String word = t.get(i);
                if (word.equals("center")) {
                    centres++;
                    continue;
                }
                boolean across = word.equals("left") || word.equals("right");
                if (!across && !word.equals("top") && !word.equals("bottom")) return t.size() == 1 && axis(at, 0, word);
                int into = across ? 0 : 2;
                if (!Float.isNaN(at[into])) return false;
                boolean far = word.equals("right") || word.equals("bottom");
                float factor = far ? 1f : 0f, offset = 0f;
                if (t.size() > 2 && i + 1 < t.size() && isLength(t.get(i + 1))) {
                    CssLength in = CssLength.parse(t.get(++i));
                    if (in.unit() == CssLength.Unit.PERCENT) factor = far ? 1f - in.fraction() : in.fraction();
                    else offset = far ? -in.value() : in.value();
                }
                at[into] = factor;
                at[into + 1] = offset;
            }
            // A `center` takes whichever axis the sides left
            return centres <= (Float.isNaN(at[0]) ? 1 : 0) + (Float.isNaN(at[2]) ? 1 : 0);
        }

        private static boolean axis(float[] at, int into, String word) {
            String start = into == 0 ? "left" : "top", end = into == 0 ? "right" : "bottom";
            float factor, offset = 0f;
            if (word.equals(start)) factor = 0f;
            else if (word.equals(end)) factor = 1f;
            else if (word.equals("center")) factor = 0.5f;
            else {
                if (!isLength(word)) return false;
                CssLength length = CssLength.parse(word);
                factor = length.unit() == CssLength.Unit.PERCENT ? length.fraction() : 0f;
                offset = length.unit() == CssLength.Unit.PERCENT ? 0f : length.value();
            }
            at[into] = factor;
            at[into + 1] = offset;
            return true;
        }

        private static boolean isLength(String word) {
            CssLength length = CssLength.parse(word);
            return length != null && length.unit() != CssLength.Unit.EM;
        }
    }
}
