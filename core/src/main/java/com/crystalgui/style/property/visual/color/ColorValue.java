package com.crystalgui.style.property.visual.color;

import javax.annotation.Nullable;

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
 * }</pre>
 *
 * <p>Easy to get wrong: {@code currentcolor} is not an ARGB colour. A property whose initial value it is holds a
 * {@link StyleColor} ({@link StyleColorProperty}); any other colour property takes a {@link CurrentColorValue}.</p>
 */
public class ColorValue extends StyleValue<Integer> {

    public ColorValue(String rawValue) {
        super(rawValue);
    }

    private StyleColor finer;
    private boolean looked;

    /**
     * The colour as written, where the int has lost something of it: a {@code color()} or {@code lab()} form, which
     * blends in OKLab, or an alpha between two levels, as {@code rgb(0 0 0 / 50%)}. Null for every other colour.
     */
    @Nullable
    public StyleColor finer() {
        if (!looked) {
            looked = true;
            finer = finer(rawValue);
        }
        return finer;
    }

    @Nullable
    private static StyleColor finer(String raw) {
        // Hex and named colours are whole levels
        if (raw.indexOf('(') < 0) return null;
        Integer argb = parseCssColor(raw);
        if (argb == null) return null;
        StyleColor colour = StyleColor.written(raw, argb);
        double alpha = CgColor.css(raw).a() * 255.0;
        if (Math.abs(alpha - Math.rint(alpha)) < 1e-3 || alpha < 0 || alpha > 255) {
            return colour.modern() ? colour : null;
        }
        double scale = colour.alpha() == 0 ? 0 : alpha / colour.alpha();
        return new StyleColor(colour.red() * scale, colour.green() * scale, colour.blue() * scale, alpha, 0.0,
                colour.modern());
    }

    /** Whether {@code token} is a CSS {@code <color>}, {@code currentcolor} included. For shorthands sorting their parts. */
    public static boolean isColor(String token) {
        return token.trim().equalsIgnoreCase("currentcolor") || parseCssColor(token) != null;
    }

    @Override
    protected Integer doCompute(String rawValue) {
        return parseCssColor(rawValue);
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
