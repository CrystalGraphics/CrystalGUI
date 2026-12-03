package com.crystalgui.style.property.visual.text;

import com.crystalgui.style.property.StyleValue;

import java.util.Locale;

/**
 * Parses CSS {@code font-style}: {@code normal}, {@code italic}, {@code oblique}, or {@code oblique} and an angle in
 * {@code deg}, {@code rad}, {@code grad} or {@code turn}, from -90 to 90 degrees. Anything else is refused, so the
 * declaration is skipped with a warning.
 */
public final class FontStyleValue extends StyleValue<FontStyle> {

    public FontStyleValue(String rawValue) {
        super(rawValue);
    }

    @Override
    protected FontStyle doCompute(String raw) {
        String value = raw.trim().toLowerCase(Locale.ROOT);
        switch (value) {
            case "normal": return FontStyle.NORMAL;
            case "italic": return FontStyle.ITALIC;
            case "oblique": return FontStyle.OBLIQUE;
            default: break;
        }
        if (!value.startsWith("oblique ")) throw new IllegalArgumentException("font-style: unknown value " + raw);
        return FontStyle.oblique(degrees(value.substring("oblique ".length()).trim()));
    }

    /** An angle in {@code deg}, {@code rad}, {@code grad} or {@code turn}, or a bare {@code 0}, as degrees. */
    public static float degrees(String angle) {
        if (angle.endsWith("deg")) return number(angle, 3);
        if (angle.endsWith("grad")) return number(angle, 4) * 0.9f;
        if (angle.endsWith("rad")) return (float) Math.toDegrees(number(angle, 3));
        if (angle.endsWith("turn")) return number(angle, 4) * 360f;
        if (angle.equals("0")) return 0f;
        throw new IllegalArgumentException("font-style: an oblique angle needs a unit: " + angle);
    }

    private static float number(String angle, int unit) {
        return Float.parseFloat(angle.substring(0, angle.length() - unit).trim());
    }
}
