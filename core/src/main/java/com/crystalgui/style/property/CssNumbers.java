package com.crystalgui.style.property;


import com.crystalgui.style.property.StyleProperty.ValueParser;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * The forms CSS writes plain numbers in, for {@link StyleProperty#parsing}.
 *
 * <pre>{@code
 * OPACITY.parsing(CssNumbers::alpha);          // 0.5 or 50%, never 10px
 * ZOOM.parsing(CssNumbers::zoom);              // 1.5, 150% or normal
 * ASPECT_RATIO.parsing(CssNumbers::ratio);     // 16 / 9, 1.5 or auto
 * }</pre>
 */
public final class CssNumbers {

    private static final Pattern NUMBER = Pattern.compile("[+-]?(\\d+(\\.\\d+)?|\\.\\d+)([eE][+-]?\\d+)?");

    private static boolean number(String text) {
        return NUMBER.matcher(text).matches();
    }

    /** A number with no unit, and no bare trailing dot. */
    public static <T> ValueParser<T> plain(ValueParser<T> parser) {
        return raw -> number(raw.trim()) ? parser.parse(raw) : StyleValue.of(raw, null);
    }

    /** An opacity: a number or a percentage, held to 0 to 1 as CSS computes it. */
    public static <T> ValueParser<T> alpha(ValueParser<T> parser) {
        return raw -> {
            String text = raw.trim();
            if (text.endsWith("%") && number(text.substring(0, text.length() - 1))) {
                return parser.parse(clamped(Float.parseFloat(text.substring(0, text.length() - 1)) / 100f));
            }
            return number(text) ? parser.parse(clamped(Float.parseFloat(text))) : StyleValue.of(raw, null);
        };
    }

    private static String clamped(float alpha) {
        return String.valueOf(Math.max(0f, Math.min(1f, alpha)));
    }

    /** {@code zoom}: a number or a percentage, {@code normal} and 0 meaning 1, never negative. */
    public static <T> ValueParser<T> zoom(ValueParser<T> parser) {
        return raw -> {
            String text = raw.trim().toLowerCase(Locale.ROOT);
            if (text.equals("normal")) return parser.parse("1");
            boolean percent = text.endsWith("%");
            String digits = percent ? text.substring(0, text.length() - 1) : text;
            if (!number(digits)) return StyleValue.of(raw, null);
            float value = Float.parseFloat(digits) / (percent ? 100f : 1f);
            if (value < 0f) return StyleValue.of(raw, null);
            return parser.parse(String.valueOf(value == 0f ? 1f : value));
        };
    }

    /** {@code aspect-ratio}: {@code auto}, a number, or {@code width / height}, either with {@code auto} beside it. */
    public static <T> ValueParser<T> ratio(ValueParser<T> parser) {
        return raw -> {
            String text = raw.trim().toLowerCase(Locale.ROOT);
            // The float parser reads `auto` as NaN
            if (text.equals("auto")) return parser.parse("NaN");
            // `auto` beside a ratio is for a picture's own shape, which nothing here has: kept as the ratio's sign, since
            // one with it does not blend with one without
            boolean beside = text.startsWith("auto ") || text.endsWith(" auto");
            if (text.startsWith("auto ")) text = text.substring(5).trim();
            else if (text.endsWith(" auto")) text = text.substring(0, text.length() - 5).trim();
            String[] halves = text.split("/", -1);
            if (halves.length > 2) return StyleValue.of(raw, null);
            for (int i = 0; i < halves.length; i++) {
                halves[i] = halves[i].trim();
                if (!number(halves[i]) || Float.parseFloat(halves[i]) < 0f) return StyleValue.of(raw, null);
            }
            float width = Float.parseFloat(halves[0]), height = halves.length == 2 ? Float.parseFloat(halves[1]) : 1f;
            // A ratio with a side of nothing sizes nothing, which is `auto`
            return parser.parse(width == 0f || height == 0f ? "NaN" : String.valueOf(beside ? -width / height : width / height));
        };
    }

    private CssNumbers() {
    }

    /** How long two repeating lists run before both start again; neither may be empty. */
    public static int lcm(int a, int b) {
        int gcd = a;
        for (int rest = b; rest != 0; ) {
            int next = gcd % rest;
            gcd = rest;
            rest = next;
        }
        return a / gcd * b;
    }

    /** Partway between two numbers where NaN stands for {@code auto}, which changes halfway. */
    public static float blendAuto(float from, float to, float t) {
        if (Float.isNaN(from) || Float.isNaN(to)) return t < 0.5f ? from : to;
        return from + (to - from) * t;
    }

    /** Partway between two zooms; one that overshoots to nothing is 1, as a written 0 is. */
    public static float blendZoom(float from, float to, float t) {
        float zoom = from + (to - from) * t;
        return zoom > 0f ? zoom : 1f;
    }

    /** Ratios blend by their logarithms, as CSS does: halfway from 1:2 to 2:1 is 1:1. */
    public static float blendRatio(float from, float to, float t) {
        if (from < 0f && to < 0f) return -blendRatio(-from, -to, t);
        if (!(from > 0f && to > 0f)) return t < 0.5f ? from : to;
        return (float) (from * Math.pow(to / from, t));
    }
}
