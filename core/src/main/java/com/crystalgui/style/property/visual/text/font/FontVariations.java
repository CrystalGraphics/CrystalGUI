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
                        .append(value == Math.rint(value) && Math.abs(value) < 1e9f ? String.valueOf(value.intValue())
                                : value.toString()));
                return new FontVariations(css.toString(), Map.copyOf(axes));
            }
            if (raw.charAt(at) != ',') return null;
            at++;
        }
        return null;
    }

    /** {@code over}'s settings added to {@code under}'s of the same axes; other sets take {@code over}. */
    public static FontVariations add(FontVariations under, FontVariations over) {
        if (under.axes.isEmpty() || !under.axes.keySet().equals(over.axes.keySet())) return over;
        StringBuilder css = new StringBuilder();
        Matcher found = SETTING.matcher(under.css);
        for (int at = 0; found.region(at, under.css.length()).lookingAt(); at = found.end() + 1) {
            String tag = found.group(2);
            css.append(css.isEmpty() ? "\"" : ", \"").append(tag).append("\" ").append(under.axes.get(tag) + over.axes.get(tag));
            if (found.end() >= under.css.length()) break;
        }
        FontVariations sum = parse(css.toString());
        return sum != null ? sum : over;
    }

    /** Partway between two settings of the same axes, in {@code from}'s order; other sets change halfway. */
    public static FontVariations interpolate(FontVariations from, FontVariations to, float t) {
        if (from.axes.isEmpty() || !from.axes.keySet().equals(to.axes.keySet())) return t < 0.5f ? from : to;
        StringBuilder css = new StringBuilder();
        Matcher found = SETTING.matcher(from.css);
        for (int at = 0; found.region(at, from.css.length()).lookingAt(); at = found.end() + 1) {
            String tag = found.group(2);
            float a = from.axes.get(tag), b = to.axes.get(tag);
            // In doubles and held to a float, so an easing run far past an end stays a number
            double mixed = Math.max(-Float.MAX_VALUE, Math.min(Float.MAX_VALUE, a + ((double) b - a) * t));
            css.append(css.isEmpty() ? "\"" : ", \"").append(tag).append("\" ").append((float) mixed);
            if (found.end() >= from.css.length()) break;
        }
        FontVariations mixed = parse(css.toString());
        return mixed != null ? mixed : t < 0.5f ? from : to;
    }
}
