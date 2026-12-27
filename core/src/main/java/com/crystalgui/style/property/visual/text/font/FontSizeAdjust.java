package com.crystalgui.style.property.visual.text.font;

import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

/**
 * CSS {@code font-size-adjust}: sizes text by one of the font's own measures, so that a fallback font reads as large as
 * the one it stands in for.
 *
 * <pre>{@code
 * font-size-adjust: 0.5;              // the x-height is half the font size, whatever the font
 * font-size-adjust: cap-height 0.7;
 * }</pre>
 *
 * @param metric {@code ex-height}, {@code cap-height}, {@code ch-width}, {@code ic-width} or {@code ic-height}
 * @param value  the metric as a fraction of the font size; NaN for {@code none} and {@code from-font}, which leave the
 *               first font as it is
 */
public record FontSizeAdjust(String css, String metric, float value) {

    public static final FontSizeAdjust NONE = new FontSizeAdjust("none", "ex-height", Float.NaN);

    private static final List<String> METRICS = List.of("ex-height", "cap-height", "ch-width", "ic-width", "ic-height");

    /** Whether the measure is to be the first font's own: {@code from-font}, not yet a number. */
    public boolean fromFont() {
        return css.endsWith("from-font");
    }

    /** This with {@code from-font} as {@code ratio}, what an element's own first font measures. */
    public FontSizeAdjust measured(float ratio) {
        float rounded = Math.round(ratio * 10000f) / 10000f;
        String number = rounded == Math.rint(rounded) ? String.valueOf((int) rounded) : String.valueOf(rounded);
        return new FontSizeAdjust(css.replace("from-font", number), metric, rounded);
    }

    @Override
    public String toString() {
        return css;
    }

    @Nullable
    public static FontSizeAdjust parse(String raw) {
        String text = raw.trim().toLowerCase(Locale.ROOT);
        if (text.equals("none")) return NONE;
        String[] words = text.split("\\s+");
        String metric = "ex-height";
        if (words.length == 2) {
            if (!METRICS.contains(words[0])) return null;
            metric = words[0];
        } else if (words.length != 1) {
            return null;
        }
        String number = words[words.length - 1];
        String prefix = metric.equals("ex-height") ? "" : metric + " ";
        if (number.equals("from-font")) return new FontSizeAdjust(prefix + number, metric, Float.NaN);
        if (!number.matches("\\+?(\\d+(\\.\\d+)?|\\.\\d+)")) return null;
        float value = Float.parseFloat(number);
        return new FontSizeAdjust(prefix + (value == Math.rint(value) ? String.valueOf((int) value) : String.valueOf(value)),
                metric, value);
    }

    /** Partway between two adjustments of one metric; any other pair changes halfway. */
    public static FontSizeAdjust interpolate(FontSizeAdjust from, FontSizeAdjust to, float t) {
        if (!from.metric().equals(to.metric()) || Float.isNaN(from.value()) || Float.isNaN(to.value())) {
            return t < 0.5f ? from : to;
        }
        float value = Math.max(0f, from.value() + (to.value() - from.value()) * t);
        return FontSizeAdjust.parse(from.metric() + " " + String.format(Locale.ROOT, "%.6f", value));
    }
}
