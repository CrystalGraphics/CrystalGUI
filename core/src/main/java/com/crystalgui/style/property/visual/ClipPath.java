package com.crystalgui.style.property.visual;

import com.crystalgraphics.render.ui.svg.CgSvgPath;
import com.crystalgui.style.CssParsingUtil;
import java.util.ArrayList;
import java.util.List;
import com.crystalgui.style.property.visual.border.LengthPercent;

import javax.annotation.Nullable;

/**
 * CSS {@code clip-path}, the {@code inset()} shape: what of a box and everything it hosts is drawn, cut in from
 * each edge of its border box.
 *
 * <pre>{@code
 * .panel          { clip-path: inset(0 0 0 0 round 8px); transition: clip-path 250ms ease-out; }
 * .panel.__shut__ { clip-path: inset(0 0 50% 0 round 8px); }   // the bottom half cut away, corners kept
 * }</pre>
 *
 * <p>One to four values, in {@code margin}'s order: {@code inset(4px)}, {@code inset(0 10%)},
 * {@code inset(0 0 50%)}, {@code inset(1px 2px 3px 4px)}. Percentages are of the box's own height for top and
 * bottom and its width for the sides. {@code round <radius>} rounds the clip's four corners, so a rounded box cut
 * short keeps its corners at the cut; a percentage radius is of the clip's own width and height.</p>
 *
 * <ul>
 *   <li>Transitions component by component, but only between two {@code inset()}s whose units agree (a zero
 *       agrees with either); from {@code none} it snaps, so state both ends as insets.</li>
 *   <li>Clips painting only. Hit testing still sees the whole box, unlike the web's.</li>
 *   <li>The box's own stroked {@code outline} rings the clip rather than the box, with the clip's corners, so a
 *       panel revealed by its clip keeps its rim on every edge of what shows. The web's clips the outline away.</li>
 *   <li>One radius for all four corners; CSS's per-corner {@code round} lists are not read.</li>
 * </ul>
 *
 * @param top   null only on {@link #NONE}
 * @param round the corner radius, zero for square
 */
public record ClipPath(@Nullable LengthPercent top, @Nullable LengthPercent right,
                       @Nullable LengthPercent bottom, @Nullable LengthPercent left, LengthPercent round,
                       @Nullable Ellipse ellipse, @Nullable Polygon polygon, Reading reading) {

    /** What the four lengths say: {@code inset()}'s distances from each side, or {@code rect()}'s or {@code xywh()}'s. */
    public enum Reading {
        INSET, RECT, XYWH
    }

    /** {@code polygon()}: its corners as {@code x, y} pairs against the box, and its fill rule. */
    public record Polygon(boolean evenOdd, List<LengthPercent> corners, List<Integer> outlines, @Nullable String path) {

        /** One outline, as {@code polygon()} is. */
        public Polygon(boolean evenOdd, List<LengthPercent> corners) {
            this(evenOdd, corners, List.of(0), null);
        }

        /** Where outline {@code i} ends in {@link #corners}: where the next begins. */
        public int end(int i) {
            return i + 1 < outlines.size() ? outlines.get(i + 1) : corners.size();
        }

        /** The corners in pixels over a {@code width x height} box, as {@code x0, y0, x1, y1, ...}. */
        public float[] resolve(float width, float height) {
            float[] out = new float[corners.size()];
            for (int i = 0; i < out.length; i++) out[i] = corners.get(i).resolve(i % 2 == 0 ? width : height);
            return out;
        }

        /** Whether {@code (x, y)} is inside, over a {@code width x height} box, by the fill rule. */
        public boolean contains(float x, float y, float width, float height) {
            float[] p = resolve(width, height);
            int winding = 0;
            for (int outline = 0; outline < outlines.size(); outline++) {
                int from = outlines.get(outline), to = end(outline);
                for (int i = from; i < to; i += 2) {
                    int next = i + 2 < to ? i + 2 : from;
                    float x0 = p[i], y0 = p[i + 1], x1 = p[next], y1 = p[next + 1];
                    if (y0 <= y == y1 <= y) continue;
                    if (x0 + (y - y0) / (y1 - y0) * (x1 - x0) > x) winding += y1 > y0 ? 1 : -1;
                }
            }
            return evenOdd ? (winding & 1) != 0 : winding != 0;
        }
    }

    /**
     * {@code circle()} or {@code ellipse()}: a centre and a radius each way. A null radius is the distance to the
     * closest side, or the farthest where {@code farthestX}/{@code farthestY} say so.
     */
    public record Ellipse(boolean circle, @Nullable LengthPercent radiusX, @Nullable LengthPercent radiusY,
                          boolean farthestX, boolean farthestY, LengthPercent centreX, LengthPercent centreY) {
    }

    /** {@code none}: nothing clipped. */
    public static final ClipPath NONE = new ClipPath(null, null, null, null, LengthPercent.ZERO, null, null, Reading.INSET);

    public static ClipPath inset(LengthPercent top, LengthPercent right, LengthPercent bottom, LengthPercent left) {
        return inset(top, right, bottom, left, LengthPercent.ZERO);
    }

    public static ClipPath inset(LengthPercent top, LengthPercent right, LengthPercent bottom, LengthPercent left,
                                 LengthPercent round) {
        return new ClipPath(top, right, bottom, left, round, null, null, Reading.INSET);
    }

    /**
     * {@code rect()}: {@code top} and {@code bottom} measured down from the top edge, {@code right} and {@code left}
     * across from the left one. {@code xywh()} is read as {@code xywh(left top right bottom)}: a corner, then a size.
     */
    public static ClipPath edges(Reading reading, LengthPercent top, LengthPercent right, LengthPercent bottom,
                                 LengthPercent left, LengthPercent round) {
        return new ClipPath(top, right, bottom, left, round, null, null, reading);
    }

    public static ClipPath ellipse(Ellipse ellipse) {
        return new ClipPath(null, null, null, null, LengthPercent.ZERO, ellipse, null, Reading.INSET);
    }

    public static ClipPath polygon(Polygon polygon) {
        return new ClipPath(null, null, null, null, LengthPercent.ZERO, null, polygon, Reading.INSET);
    }

    public boolean isNone() {
        return top == null && ellipse == null && polygon == null;
    }

    /** {@code none} or {@code inset(<length-percentage>{1,4} [round <length-percentage>])}, or null otherwise. */
    @Nullable
    public static ClipPath parse(String raw) {
        String written = raw.trim();
        // Before lowercasing: a path's commands mean different things in each case
        if (written.regionMatches(true, 0, "path(", 0, 5) && written.endsWith(")")) {
            return outline(written.substring(5, written.length() - 1));
        }
        String text = written.toLowerCase();
        if (text.equals("none")) return NONE;
        if (text.startsWith("circle(") && text.endsWith(")")) return round(true, text.substring(7, text.length() - 1));
        if (text.startsWith("ellipse(") && text.endsWith(")")) return round(false, text.substring(8, text.length() - 1));
        if (text.startsWith("polygon(") && text.endsWith(")")) return corners(text.substring(8, text.length() - 1));
        Reading reading = text.startsWith("inset(") ? Reading.INSET : text.startsWith("rect(") ? Reading.RECT
                : text.startsWith("xywh(") ? Reading.XYWH : null;
        if (reading == null || !text.endsWith(")")) return null;
        String body = text.substring(text.indexOf('(') + 1, text.length() - 1).trim();
        LengthPercent round = LengthPercent.ZERO;
        int at = body.indexOf("round");
        if (at >= 0) {
            round = LengthPercent.parse(body.substring(at + "round".length()));
            if (round == null) return null;
            body = body.substring(0, at).trim();
        }
        String[] parts = words(body);
        if (parts.length == 0 || parts.length > 4 || reading != Reading.INSET && parts.length != 4) return null;
        LengthPercent[] values = new LengthPercent[parts.length];
        for (int i = 0; i < parts.length; i++) {
            // `rect()`'s `auto` is that edge of the box: top and left at 0, right and bottom at the far side
            values[i] = reading == Reading.RECT && parts[i].equals("auto")
                    ? LengthPercent.percent(i == 1 || i == 2 ? 1f : 0f) : LengthPercent.parse(parts[i]);
            if (values[i] == null) return null;
        }
        LengthPercent top = values[0];
        LengthPercent right = parts.length > 1 ? values[1] : top;
        LengthPercent bottom = parts.length > 2 ? values[2] : top;
        LengthPercent left = parts.length > 3 ? values[3] : right;
        // `xywh()` is written x, y, width, height
        if (reading == Reading.XYWH) return edges(reading, values[1], values[2], values[3], values[0], round);
        return edges(reading, top, right, bottom, left, round);
    }

    /** {@code text} split at its spaces, those inside a {@code calc()} aside. */
    private static String[] words(String text) {
        return CssParsingUtil.splitFunctionList(text.trim()).toArray(new String[0]);
    }

    /** {@code [nonzero | evenodd,] "<SVG path data>"}, in pixels from the box's top left. */
    @Nullable
    private static ClipPath outline(String body) {
        int quote = body.indexOf('"') >= 0 ? body.indexOf('"') : body.indexOf('\'');
        if (quote < 0 || !body.trim().endsWith(String.valueOf(body.charAt(quote)))) return null;
        String before = body.substring(0, quote).replace(",", "").trim().toLowerCase();
        if (!before.isEmpty() && !before.equals("evenodd") && !before.equals("nonzero")) return null;
        String data = body.substring(quote + 1, body.lastIndexOf(body.charAt(quote)));
        List<LengthPercent> corners = new ArrayList<>();
        List<Integer> outlines = new ArrayList<>();
        for (CgSvgPath.Polyline line : CgSvgPath.parse(data)) {
            if (line.points().size() < 2) continue;
            outlines.add(corners.size());
            for (float[] point : line.points()) {
                corners.add(LengthPercent.px(point[0]));
                corners.add(LengthPercent.px(point[1]));
            }
        }
        return corners.isEmpty() ? null : polygon(new Polygon(before.equals("evenodd"), List.copyOf(corners),
                List.copyOf(outlines), data));
    }

    /** {@code [nonzero | evenodd,] <x> <y>, <x> <y>, ...}. */
    @Nullable
    private static ClipPath corners(String body) {
        List<String> parts = CssParsingUtil.splitTopLevelCommas(body);
        if (parts.isEmpty()) return null;
        int first = 0;
        boolean evenOdd = parts.get(0).trim().equals("evenodd");
        if (evenOdd || parts.get(0).trim().equals("nonzero")) first = 1;
        List<LengthPercent> corners = new ArrayList<>();
        for (int i = first; i < parts.size(); i++) {
            String[] pair = words(parts.get(i));
            if (pair.length != 2) return null;
            for (String each : pair) {
                LengthPercent length = LengthPercent.parse(each);
                if (length == null) return null;
                corners.add(length);
            }
        }
        return corners.isEmpty() ? null : polygon(new Polygon(evenOdd, List.copyOf(corners)));
    }

    /** {@code [<radius> [<radius>]] [at <position>]}, a radius a length, a percentage or a side keyword. */
    @Nullable
    private static ClipPath round(boolean circle, String body) {
        String[] words = words(body);
        int at = 0;
        while (at < words.length && !words[at].equals("at")) at++;
        if (at != 0 && at != (circle ? 1 : 2)) return null;
        LengthPercent[] radius = new LengthPercent[2];
        boolean[] farthest = new boolean[2];
        for (int i = 0; i < at; i++) {
            if (words[i].equals("farthest-side")) farthest[i] = true;
            else if (!words[i].equals("closest-side")) {
                radius[i] = LengthPercent.parse(words[i]);
                if (radius[i] == null || radius[i].value < 0f) return null;
            }
        }
        if (circle) {
            radius[1] = radius[0];
            farthest[1] = farthest[0];
        }
        LengthPercent x = LengthPercent.percent(0.5f), y = LengthPercent.percent(0.5f);
        if (at < words.length) {
            int given = words.length - at - 1;
            if (given < 1 || given > 2) return null;
            String first = words[at + 1], second = given == 2 ? words[at + 2] : "center";
            // `top` or `bottom` first names the other axis
            if (first.equals("top") || first.equals("bottom") || second.equals("left") || second.equals("right")) {
                String swap = first;
                first = second;
                second = swap;
            }
            x = side(first, "left", "right");
            y = side(second, "top", "bottom");
            if (x == null || y == null) return null;
        }
        return ellipse(new Ellipse(circle, radius[0], radius[1], farthest[0], farthest[1], x, y));
    }

    @Nullable
    private static LengthPercent side(String word, String start, String end) {
        if (word.equals(start)) return LengthPercent.percent(0f);
        if (word.equals(end)) return LengthPercent.percent(1f);
        if (word.equals("center")) return LengthPercent.percent(0.5f);
        return LengthPercent.parse(word);
    }

    private static String radius(@Nullable LengthPercent length, boolean farthest) {
        return length != null ? length.toString() : farthest ? "farthest-side" : "closest-side";
    }

    @Override
    public String toString() {
        if (isNone()) return "none";
        if (polygon != null && polygon.path() != null) {
            return (polygon.evenOdd() ? "path(evenodd, \"" : "path(\"") + polygon.path() + "\")";
        }
        if (polygon != null) {
            StringBuilder out = new StringBuilder(polygon.evenOdd() ? "polygon(evenodd, " : "polygon(");
            List<LengthPercent> p = polygon.corners();
            for (int i = 0; i < p.size(); i += 2) {
                if (i > 0) out.append(", ");
                out.append(p.get(i)).append(' ').append(p.get(i + 1));
            }
            return out.append(')').toString();
        }
        if (ellipse != null) {
            String radii = radius(ellipse.radiusX(), ellipse.farthestX())
                    + (ellipse.circle() ? "" : " " + radius(ellipse.radiusY(), ellipse.farthestY()));
            return (ellipse.circle() ? "circle(" : "ellipse(") + radii + " at " + ellipse.centreX() + " "
                    + ellipse.centreY() + ")";
        }
        String corners = round.value == 0f ? "" : " round " + round;
        return switch (reading) {
            case INSET -> "inset(" + top + " " + right + " " + bottom + " " + left + corners + ")";
            case RECT -> "rect(" + top + " " + right + " " + bottom + " " + left + corners + ")";
            case XYWH -> "xywh(" + left + " " + top + " " + right + " " + bottom + corners + ")";
        };
    }
}
