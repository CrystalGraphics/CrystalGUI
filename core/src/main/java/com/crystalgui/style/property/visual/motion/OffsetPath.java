package com.crystalgui.style.property.visual.motion;

import com.crystalgui.style.CssAngle;
import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.property.visual.ClipPath;
import com.crystalgui.style.property.visual.DrawableAlign;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Locale;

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
 * <p>{@code url()} is refused: it names an SVG shape, and the tree has none.</p>
 *
 * @param shape  a {@code clip-path} shape or box, or null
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
        if (lower.startsWith("ray(") && lower.endsWith(")")) {
            Ray ray = ray(lower.substring(4, lower.length() - 1));
            return ray == null ? null : new OffsetPath(text, null, false, ray);
        }
        ClipPath shape = ClipPath.parse(text);
        if (shape == null || shape.isNone()) return null;
        return new OffsetPath(text, shape, lower.contains(" at ") || lower.contains("(at "), null);
    }

    @Nullable
    private static Ray ray(String body) {
        Float degrees = null;
        Size size = null;
        boolean contain = false;
        List<String> words = CssParsingUtil.splitTopLevelSpaces(body.trim());
        for (int i = 0; i < words.size(); i++) {
            String word = words.get(i);
            if (word.equals("at")) {
                DrawableAlign at = DrawableAlign.Value.background(String.join(" ", words.subList(i + 1, words.size())));
                return at == null || degrees == null ? null
                        : new Ray(degrees, size == null ? Size.CLOSEST_SIDE : size, contain, at);
            }
            Size named = size(word);
            if (named != null) {
                if (size != null) return null;
                size = named;
            } else if (word.equals("contain")) {
                if (contain) return null;
                contain = true;
            } else {
                if (degrees != null) return null;
                degrees = CssAngle.parseDegrees(word);
                if (degrees == null) return null;
            }
        }
        return degrees == null ? null : new Ray(degrees, size == null ? Size.CLOSEST_SIDE : size, contain, null);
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
