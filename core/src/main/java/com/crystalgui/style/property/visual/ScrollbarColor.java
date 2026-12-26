package com.crystalgui.style.property.visual;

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
 * }</pre>
 */
public record ScrollbarColor(boolean auto, int thumb, int track) {

    public static final ScrollbarColor AUTO = new ScrollbarColor(true, 0, 0);

    @Nullable
    public static ScrollbarColor parse(String raw) {
        String text = raw.trim();
        if (text.equalsIgnoreCase("auto")) return AUTO;
        List<String> parts = CssParsingUtil.splitTopLevelSpaces(text);
        if (parts.size() != 2) return null;
        Integer thumb = ColorValue.parseCssColor(parts.get(0)), track = ColorValue.parseCssColor(parts.get(1));
        return thumb == null || track == null ? null : new ScrollbarColor(false, thumb, track);
    }

    @Override
    public String toString() {
        return auto ? "auto" : CgColor.toHex(thumb) + " " + CgColor.toHex(track);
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
