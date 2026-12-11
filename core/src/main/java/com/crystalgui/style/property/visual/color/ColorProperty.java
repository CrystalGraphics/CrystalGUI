package com.crystalgui.style.property.visual.color;

import com.crystalgraphics.api.paint.CgColor;
import com.crystalgui.style.property.StyleProperty;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class ColorProperty extends StyleProperty<Integer> {
    public ColorProperty(String name, int initialValue) {
        super(name, Integer.class, initialValue,
                raw -> CurrentColorValue.names(raw) ? new CurrentColorValue(raw) : new ColorValue(raw));
        setAllowTransition(true);
        // PREMULTIPLIED, as CSS interpolates colours: fading to `transparent` (transparent BLACK) must only lose alpha. A straight
        // lerp darkens the colour on the way, so a highlight fading out looked like it snapped off while one fading in did not.
        setInterpolator(CgColor::lerpArgbPremultiplied);
    }

    /**
     * {@code #RRGGBB}, or {@code #AARRGGBB} when there is transparency to state.
     *
     * <p>The default writer is {@link String#valueOf}, which answers a colour as the signed integer it is
     * stored as — {@code -1535686}. That reads back (the parser takes a bare number), so nothing failed;
     * what it produced was a value no sheet would ever be written with, and an inspector row showing a
     * colour as a negative number.</p>
     */
    @Override
    public String write(Integer value) {
        if (value == null) return "";
        // #rrggbbaa puts alpha LAST, unlike our ARGB int -- the same asymmetry ColorValue's parser states.
        return (value >>> 24) == 0xFF
                ? String.format("#%06X", value & 0xFFFFFF)
                : String.format("#%08X", ((value & 0xFFFFFF) << 8) | (value >>> 24));
    }
}