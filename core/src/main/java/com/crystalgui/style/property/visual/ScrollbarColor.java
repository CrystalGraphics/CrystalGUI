package com.crystalgui.style.property.visual;

import com.crystalgui.style.property.visual.color.StyleColor;
import com.crystalgraphics.api.paint.CgColor;
import com.crystalgui.style.property.StyleValue;
import com.crystalgui.style.property.visual.color.ColorValue;
import com.crystalgui.style.CssParsingUtil;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * CSS {@code scrollbar-color}: the thumb's colour and the track's, or {@link #AUTO} for the theme's.
 *
 * <pre>{@code
 * .chat { scrollbar-color: gold #1b140c; }
 * .hint { scrollbar-color: currentcolor transparent; }   // the thumb follows the text's colour
 * }</pre>
 */
public record ScrollbarColor(boolean auto, StyleColor thumb, StyleColor track) {

    public static final ScrollbarColor AUTO = new ScrollbarColor(true, StyleColor.TRANSPARENT, StyleColor.TRANSPARENT);

    @Nullable
    public static ScrollbarColor parse(String raw) {
        String text = raw.trim();
        if (text.equalsIgnoreCase("auto")) return AUTO;
        List<String> parts = CssParsingUtil.splitTopLevelSpaces(text);
        if (parts.size() != 2) return null;
        StyleColor thumb = color(parts.get(0)), track = color(parts.get(1));
        return thumb == null || track == null ? null : new ScrollbarColor(false, thumb, track);
    }

    /** Partway between two pairs of colours; {@code auto} has nothing between it and a pair, and changes halfway. */
    public static ScrollbarColor interpolate(ScrollbarColor from, ScrollbarColor to, float t) {
        if (from.auto || to.auto) return t < 0.5f ? from : to;
        return new ScrollbarColor(false, StyleColor.lerp(from.thumb, to.thumb, t), StyleColor.lerp(from.track, to.track, t));
    }

    /** One pair added to another, as {@link StyleColor#add}; {@code over} where either has no colours to add. */
    public static ScrollbarColor add(ScrollbarColor under, ScrollbarColor over) {
        if (under.auto || over.auto) return over;
        StyleColor thumb = StyleColor.add(under.thumb, over.thumb), track = StyleColor.add(under.track, over.track);
        return thumb == null || track == null ? over : new ScrollbarColor(false, thumb, track);
    }

    @Nullable
    private static StyleColor color(String text) {
        if (text.equalsIgnoreCase("currentcolor")) return StyleColor.CURRENT;
        Integer argb = ColorValue.parseCssColor(text);
        return argb == null ? null : StyleColor.of(argb);
    }

    @Override
    public String toString() {
        return auto ? "auto" : text(thumb) + " " + text(track);
    }

    private static String text(StyleColor color) {
        return color.isCurrentColor() ? "currentcolor" : CgColor.toHex(color.resolve(0));
    }

    public static final class Value extends StyleValue<ScrollbarColor> {
        public Value(String raw) {
            super(raw);
        }

        @Override
        @Nullable
        protected ScrollbarColor doCompute(String raw) {
            return ScrollbarColor.parse(raw);
        }
    }
}
