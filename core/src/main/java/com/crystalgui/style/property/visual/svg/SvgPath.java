package com.crystalgui.style.property.visual.svg;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.annotation.Nullable;

import com.crystalgraphics.api.vector.CgFillRule;
import com.crystalgraphics.api.vector.CgVectorPath;
import com.crystalgraphics.svg.parse.SvgPathData;
import com.crystalgui.style.property.visual.text.CssStrings;

/**
 * {@code d}'s value: {@code none}, or {@code path("M10 10 L90 90")} with its fill rule as the first argument when it
 * is not nonzero.
 *
 * <pre>{@code
 * d: path("M10 80 C 40 10, 65 10, 95 80 S 150 150, 180 80");
 * d: path(evenodd, "M0 0 H100 V100 H0 Z M25 25 H75 V75 H25 Z");
 * }</pre>
 *
 * @param path the shape, in the element's own coordinates; empty for {@code none}
 * @param data the path data as written, kept so the value writes itself back
 */
public record SvgPath(CgVectorPath path, String data, CgFillRule rule) {

    public static final SvgPath NONE = new SvgPath(CgVectorPath.EMPTY, "", CgFillRule.NON_ZERO);

    /** What {@code raw} says, or null where it is neither {@code none} nor a {@code path()} that reads. */
    @Nullable
    public static SvgPath parse(String raw) {
        String text = raw.trim();
        if (text.equalsIgnoreCase("none")) return NONE;
        if (!text.toLowerCase(Locale.ROOT).startsWith("path(") || !text.endsWith(")")) return null;
        String inside = text.substring(5, text.length() - 1).trim();
        CgFillRule rule = CgFillRule.NON_ZERO;
        String lower = inside.toLowerCase(Locale.ROOT);
        for (String word : new String[] {"nonzero", "evenodd"}) {
            if (lower.startsWith(word)) {
                rule = word.equals("evenodd") ? CgFillRule.EVEN_ODD : CgFillRule.NON_ZERO;
                inside = inside.substring(word.length()).trim();
                if (!inside.startsWith(",")) return null;
                inside = inside.substring(1).trim();
                break;
            }
        }
        if (inside.isEmpty() || inside.charAt(0) != '"' && inside.charAt(0) != '\'') return null;
        StringBuilder data = new StringBuilder();
        if (CssStrings.read(inside, 1, inside.charAt(0), data) != inside.length()) return null;
        return new SvgPath(SvgPathData.parse(data.toString()).fillRule(rule), data.toString(), rule);
    }

    private static final Pattern TOKEN = Pattern.compile("[A-DF-Za-df-z]|[+-]?(?:\\d+\\.?\\d*|\\.\\d+)(?:[eE][+-]?\\d+)?");

    /**
     * {@code t} of the way from {@code from} to {@code to}: two paths with the same commands in the same order morph, number
     * by number, as CSS mixes {@code d}; any other pair switches halfway.
     */
    public static SvgPath interpolate(SvgPath from, SvgPath to, float t) {
        Matcher a = TOKEN.matcher(from.data), b = TOKEN.matcher(to.data);
        StringBuilder mixed = new StringBuilder();
        while (a.find()) {
            if (!b.find()) return t < 0.5f ? from : to;
            String x = a.group(), y = b.group();
            boolean command = Character.isLetter(x.charAt(0));
            if (command != Character.isLetter(y.charAt(0)) || command && !x.equals(y)) return t < 0.5f ? from : to;
            if (mixed.length() > 0) mixed.append(' ');
            if (command) {
                mixed.append(x);
            } else {
                float u = Float.parseFloat(x), v = Float.parseFloat(y);
                mixed.append(u + (v - u) * t);
            }
        }
        if (b.find() || mixed.length() == 0) return t < 0.5f ? from : to;
        String data = mixed.toString();
        return new SvgPath(SvgPathData.parse(data).fillRule(from.rule), data, from.rule);
    }

    /** As a sheet writes it. */
    public String css() {
        if (data.isEmpty()) return "none";
        return "path(" + (rule == CgFillRule.EVEN_ODD ? "evenodd, " : "") + CssStrings.write(data) + ")";
    }
}
