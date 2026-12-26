package com.crystalgui.style.property;

import java.util.Locale;

/**
 * CSS's {@code thin}, {@code medium} and {@code thick}, as the pixels a browser draws them: 1, 3 and 5.
 *
 * <pre>{@code
 * property.parsing(LineWidthKeywords::reading);
 * }</pre>
 */
public final class LineWidthKeywords {

    /** {@code parser}, with a keyword given to it as its length. */
    public static <T> StyleProperty.ValueParser<T> reading(StyleProperty.ValueParser<T> parser) {
        return raw -> parser.parse(pixels(raw));
    }

    /** The length {@code raw} means if it is one of the three, else {@code raw}. */
    public static String pixels(String raw) {
        return switch (raw.trim().toLowerCase(Locale.ROOT)) {
            case "thin" -> "1px";
            case "medium" -> "3px";
            case "thick" -> "5px";
            default -> raw;
        };
    }

    private LineWidthKeywords() {
    }
}
