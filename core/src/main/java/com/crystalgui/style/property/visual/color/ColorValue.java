package com.crystalgui.style.property.visual.color;

import com.crystalgraphics.api.paint.CgColor;
import com.crystalgui.style.property.StyleValue;

/**
 * A CSS {@code <color>} declaration, and the one parser for that syntax: every style property, every
 * value that embeds a colour and the SVG renderer read colours here.
 *
 * <pre>{@code
 * ColorValue.parseCssColor("#4cf");                  // 0xFF44CCFF
 * ColorValue.parseCssColor("rgb(255 0 0 / 50%)");    // 0x80FF0000
 * ColorValue.parseCssColor("gold");                  // 0xFFFFD700
 * ColorValue.parseCssColor("hsl(51 100% 50%)");      // gold again; oklab() and oklch() work too
 * ColorValue.parseCssColor("-1");                    // null: CSS has no integer colour
 * ColorValue.parseColor("-1");                       // 0xFFFFFFFF: a colour PROPERTY also takes ARGB literals
 * }</pre>
 *
 * <p>Easy to get wrong: a grammar where a bare number means something else, such as a shadow's lengths,
 * must use {@link #parseCssColor}, or its {@code 0} reads as a transparent colour. And {@code currentcolor}
 * is not an ARGB colour; a property that takes it holds a {@link StyleColor} ({@link StyleColorProperty}).</p>
 */
public class ColorValue extends StyleValue<Integer> {

    public ColorValue(String rawValue) {
        super(rawValue);
    }

    /** Whether {@code token} is a CSS {@code <color>}, {@code currentcolor} included. For shorthands sorting their parts. */
    public static boolean isColor(String token) {
        return token.trim().equalsIgnoreCase("currentcolor") || parseCssColor(token) != null;
    }

    @Override
    protected Integer doCompute(String rawValue) {
        return parseColor(rawValue);
    }

    /**
     * A colour property's value, straight ARGB: a CSS {@code <color>}, or a decimal ARGB literal such as
     * {@code -1} for opaque white. Null when it is neither.
     */
    public static Integer parseColor(String value) {
        Integer css = parseCssColor(value);
        if (css != null || value == null) return css;
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException notAColour) {
            return null;
        }
    }

    /**
     * A CSS {@code <color>}, straight ARGB, or null when {@code value} is not one: hex, {@code rgb()}, {@code hsl()},
     * {@code oklab()}, {@code oklch()}, a named colour or {@code transparent}. CrystalGraphics' {@link CgColor#cssArgb}
     * reads it; a colour outside sRGB, such as a vivid {@code oklch()}, is clamped.
     */
    public static Integer parseCssColor(String value) {
        if (value == null || value.trim().isEmpty()) return null;
        try {
            return CgColor.cssArgb(value);
        } catch (IllegalArgumentException | ArrayIndexOutOfBoundsException notAColour) {
            return null;
        }
    }
}
