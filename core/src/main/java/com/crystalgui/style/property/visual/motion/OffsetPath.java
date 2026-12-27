package com.crystalgui.style.property.visual.motion;

import com.crystalgui.style.CssAngle;
import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.property.visual.ClipPath;
import com.crystalgui.style.property.visual.ClipPathProperty;
import com.crystalgui.style.property.visual.DrawableAlign;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * CSS {@code offset-path}: the line an element is placed along, measured in its containing block.
 *
 * <pre>{@code
 * offset-path: ray(45deg farthest-side);
 * offset-path: circle(60px);                      round offset-position, from 3 o'clock
 * offset-path: path('M 0 0 C 40 80 160 80 200 0');
 * offset-path: inset(10px round 8px) content-box;
 * }</pre>
 *
 * <p>{@code url()} names an SVG shape, and the tree has none: it is kept as written and is no path.</p>
 *
 * @param shape  a {@code clip-path} shape or box, or null; beside a ray, the box it is measured in
 * @param placed whether a circle or ellipse says where its centre is; otherwise {@code offset-position} does
 * @param ray    {@code ray()}, or null
 */
public record OffsetPath(String written, @Nullable ClipPath shape, boolean placed, @Nullable Ray ray) {

    /** {@code none}. */
    public static final OffsetPath NONE = new OffsetPath("none", null, false, null);

    /** How far a ray goes: to a side or a corner of the containing block, or to the side it points at. */
    public enum Size {
        CLOSEST_SIDE, CLOSEST_CORNER, FARTHEST_SIDE, FARTHEST_CORNER, SIDES
    }

    /**
     * @param degrees clockwise from straight up
     * @param contain shortens it so the element stays inside
     * @param at      where it starts, or null for {@code offset-position}
     */
    public record Ray(float degrees, Size size, boolean contain, @Nullable DrawableAlign at) {
    }

    public boolean isNone() {
        return shape == null && ray == null;
    }

    @Nullable
    public static OffsetPath parse(String raw) {
        String text = raw.trim();
        String lower = text.toLowerCase(Locale.ROOT);
        if (lower.equals("none")) return NONE;
        if (lower.matches("url\\([^()]*\\)")) return new OffsetPath(text, null, false, null);
        if (lower.contains("ray(")) {
            Ray ray = null;
            ClipPath box = null;
            for (String part : CssParsingUtil.splitTopLevelSpaces(lower)) {
                if (part.startsWith("ray(") && part.endsWith(")") && ray == null) {
                    ray = ray(part.substring(4, part.length() - 1));
                    if (ray == null) return null;
                } else {
                    ClipPath named = ClipPath.parse(part);
                    if (box != null || named == null || !named.ownsBox()) return null;
                    box = named;
                }
            }
            return ray == null ? null : new OffsetPath(written(ray, box), box, false, ray);
        }
        // path() here is its data alone: there is no inside to a line
        if (lower.startsWith("path(") && !lower.substring(5).trim().startsWith("\"") && !lower.substring(5).trim().startsWith("'")) {
            return null;
        }
        ClipPath shape = ClipPath.parse(text);
        if (shape == null || shape.isNone()) return null;
        // Where it is measured anyway, so naming it says nothing
        if (!shape.ownsBox() && shape.box() == ClipPath.GeometryBox.BORDER_BOX) shape = shape.in(null);
        boolean placed = lower.contains(" at ") || lower.contains("(at ");
        return new OffsetPath(written(shape, placed), shape, placed, null);
    }

    /** {@code t} of the way between two shapes or two rays, or whichever is nearer where there is nothing between. */
    public static OffsetPath interpolate(OffsetPath from, OffsetPath to, float t) {
        OffsetPath nearer = t < 0.5f ? from : to;
        if (!pairsUp(from, to)) return nearer;
        if (from.ray != null) {
            Ray a = from.ray, b = to.ray;
            DrawableAlign at = a.at() == null ? null : DrawableAlign.interpolate(a.at(), b.at(), t);
            Ray ray = new Ray(a.degrees() + (b.degrees() - a.degrees()) * t, a.size(), a.contain(), at);
            return new OffsetPath(written(ray, from.shape), from.shape, false, ray);
        }
        ClipPath shape = ClipPathProperty.interpolate(from.shape, to.shape, t);
        if (shape == from.shape) return from;
        if (shape == to.shape) return to;
        return new OffsetPath(written(shape, from.placed), shape, from.placed, null);
    }

    /** This ray turned {@code degrees} further, which is what adding one to another does; this must be a ray. */
    public OffsetPath turned(float degrees) {
        Ray more = new Ray(ray.degrees() + degrees, ray.size(), ray.contain(), ray.at());
        return new OffsetPath(written(more, shape), shape, false, more);
    }

    /** Whether there is anything between the two, their boxes aside. */
    public static boolean pairsUp(OffsetPath from, OffsetPath to) {
        if (from.ray != null || to.ray != null) {
            if (from.ray == null || to.ray == null) return false;
            Ray a = from.ray, b = to.ray;
            return a.size() == b.size() && a.contain() == b.contain() && (a.at() == null) == (b.at() == null)
                    && Objects.equals(from.shape, to.shape);
        }
        return from.shape != null && to.shape != null && from.placed == to.placed
                && ClipPathProperty.pairsUp(from.shape, to.shape);
    }

    private static String written(Ray ray, @Nullable ClipPath box) {
        StringBuilder out = new StringBuilder("ray(").append(ray.degrees()).append("deg ")
                .append(ray.size().name().toLowerCase(Locale.ROOT).replace('_', '-'));
        if (ray.contain()) out.append(" contain");
        if (ray.at() != null) out.append(" at ").append(DrawableAlign.write(ray.at()));
        out.append(')');
        if (box != null) out.append(' ').append(box);
        return out.toString();
    }

    /** A circle or ellipse that says no centre keeps saying none. */
    private static String written(ClipPath shape, boolean placed) {
        String text = shape.toString();
        if (placed || shape.ellipse() == null) return text;
        return text.substring(0, text.indexOf(" at ")) + text.substring(text.indexOf(')'));
    }

    @Nullable
    private static Ray ray(String body) {
        Float degrees = null;
        Size size = null;
        boolean contain = false;
        DrawableAlign at = null;
        List<String> words = CssParsingUtil.splitTopLevelSpaces(body.trim());
        for (int i = 0; i < words.size(); i++) {
            String word = words.get(i);
            Size named = size(word);
            if (named != null) {
                if (size != null) return null;
                size = named;
            } else if (word.equals("contain")) {
                if (contain) return null;
                contain = true;
            } else if (word.equals("at")) {
                int end = i + 1;
                while (end < words.size() && size(words.get(end)) == null && !words.get(end).equals("contain")
                        && !isAngle(words.get(end))) end++;
                if (at != null || end == i + 1) return null;
                at = new DrawableAlign.Value(String.join(" ", words.subList(i + 1, end))).compute();
                if (at == null) return null;
                i = end - 1;
            } else {
                if (degrees != null || !isAngle(word)) return null;
                degrees = CssAngle.parseDegrees(word);
            }
        }
        return degrees == null ? null : new Ray(degrees, size == null ? Size.CLOSEST_SIDE : size, contain, at);
    }

    /** An angle with its unit: a ray's bare 0 is not one. */
    private static boolean isAngle(String word) {
        return CssAngle.parseDegrees(word) != null && word.matches(".*[a-z]");
    }

    @Nullable
    private static Size size(String word) {
        for (Size each : Size.values()) {
            if (each.name().toLowerCase(Locale.ROOT).replace('_', '-').equals(word)) return each;
        }
        return null;
    }

    @Override
    public String toString() {
        return written;
    }
}
