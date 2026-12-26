package com.crystalgui.style.property.visual.motion;

import com.crystalgui.style.property.visual.DrawableAlign;

import javax.annotation.Nullable;
import java.util.Locale;

/**
 * A point for {@code offset-position} ({@code normal | auto | <position>}) or {@code offset-anchor}
 * ({@code auto | <position>}).
 *
 * @param at the position, or null for a keyword
 */
public record OffsetPoint(@Nullable DrawableAlign at, boolean auto) {

    /** {@code offset-position}'s initial: the middle of the containing block. */
    public static final OffsetPoint NORMAL = new OffsetPoint(null, false);
    /** The element's own: its place for {@code offset-position}, its {@code transform-origin} for the anchor. */
    public static final OffsetPoint AUTO = new OffsetPoint(null, true);

    /** {@code offset-position}'s values. */
    @Nullable
    public static OffsetPoint position(String raw) {
        return raw.trim().equalsIgnoreCase("normal") ? NORMAL : anchor(raw);
    }

    /** {@code offset-anchor}'s values. */
    @Nullable
    public static OffsetPoint anchor(String raw) {
        String text = raw.trim().toLowerCase(Locale.ROOT);
        if (text.equals("auto")) return AUTO;
        DrawableAlign at = new DrawableAlign.Value(text).compute();
        return at == null ? null : new OffsetPoint(at, false);
    }

    @Override
    public String toString() {
        return at != null ? DrawableAlign.write(at) : auto ? "auto" : "normal";
    }

    /** Partway between two places. {@code auto} and {@code normal} change halfway. */
    public static OffsetPoint interpolate(OffsetPoint from, OffsetPoint to, float t) {
        if (from.at == null || to.at == null) return t < 0.5f ? from : to;
        return new OffsetPoint(DrawableAlign.interpolate(from.at, to.at, t), false);
    }
}
