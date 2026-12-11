package com.crystalgui.style.property.visual.text.font;

import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * CSS {@code font-variation-settings}: where to set a variable font's axes, by their four-letter tags.
 *
 * <pre>{@code
 * font-variation-settings: "wght" 550, "wdth" 80;
 * }</pre>
 *
 * <p>These win over {@code font-weight}, {@code font-width} and {@code font-optical-sizing}. An axis a font does not
 * have, or a value past its range, is skipped or held to the range.</p>
 */
public record FontVariations(String css, Map<String, Float> axes) {

    public static final FontVariations NORMAL = new FontVariations("normal", Map.of());

    private static final Pattern SETTING = Pattern.compile(
            "\\s*([\"'])([\\x20-\\x7e]{4})\\1\\s+([+-]?(?:\\d+(?:\\.\\d+)?|\\.\\d+)(?:[eE][+-]?\\d+)?)\\s*");

    @Override
    public String toString() {
        return css;
    }

    @Nullable
    public static FontVariations parse(String raw) {
        if (raw.trim().toLowerCase(Locale.ROOT).equals("normal")) return NORMAL;
        Map<String, Float> axes = new LinkedHashMap<>();
        Matcher found = SETTING.matcher(raw);
        int at = 0;
        while (found.region(at, raw.length()).lookingAt()) {
            axes.put(found.group(2), Float.parseFloat(found.group(3)));
            at = found.end();
            if (at == raw.length()) {
                StringBuilder css = new StringBuilder();
                axes.forEach((tag, value) -> css.append(css.isEmpty() ? "\"" : ", \"").append(tag).append("\" ")
                        .append(value == Math.rint(value) ? String.valueOf(value.intValue()) : value.toString()));
                return new FontVariations(css.toString(), Map.copyOf(axes));
            }
            if (raw.charAt(at) != ',') return null;
            at++;
        }
        return null;
    }
}
