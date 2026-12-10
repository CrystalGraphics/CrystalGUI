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

    /** As CSS writes it: {@code left top}, {@code center}, {@code right center}, {@code right 4px top 30%}. */
    public static String write(DrawableAlign align) {
        if (align.xOffset == 0f && align.yOffset == 0f && isEdge(align.xFactor) && isEdge(align.yFactor)) {
            String x = align.xFactor == 0f ? "left" : align.xFactor == 1f ? "right" : "center";
            String y = align.yFactor == 0f ? "top" : align.yFactor == 1f ? "bottom" : "center";
            return x.equals(y) ? x : x + " " + y;
        }
        return side(align.xFactor, align.xOffset, "left", "right") + " " + side(align.yFactor, align.yOffset, "top", "bottom");
    }

    private static boolean isEdge(float factor) {
        return factor == 0f || factor == 0.5f || factor == 1f;
    }

    private static String side(float factor, float offset, String start, String end) {
        if (offset == 0f) return start + " " + factor * 100f + "%";
        return factor == 1f ? end + " " + -offset + "px" : start + " " + offset + "px";
    }

    /**
     * CSS {@code <position>}: one to four keywords, lengths or percentages.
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
            List<String> t = CssParsingUtil.splitTopLevelSpaces(raw.toLowerCase(Locale.ROOT));
            if (t.isEmpty() || t.size() > 4) return null;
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
