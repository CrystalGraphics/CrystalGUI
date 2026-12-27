package com.crystalgui.style.property.visual.text;

import com.crystalgui.style.CssLength;

import javax.annotation.Nullable;
import java.util.Locale;

/**
 * CSS {@code text-decoration-inset: <length>{1,2} | auto}: how much shorter than its text a line is at its start and
 * end. {@code auto} leaves a small gap, so two underlined words side by side read apart.
 */
public record DecorationInset(float start, float end, boolean auto) {

    public static final DecorationInset NONE = new DecorationInset(0f, 0f, false);

    @Nullable
    public static DecorationInset parse(String raw) {
        String text = raw.trim().toLowerCase(Locale.ROOT);
        if (text.equals("auto")) return new DecorationInset(1f, 1f, true);
        String[] words = text.split("\\s+");
        if (words.length > 2) return null;
        float[] out = new float[2];
        for (int i = 0; i < words.length; i++) {
            CssLength length = CssLength.parse(words[i]);
            if (length == null || length.unit() != CssLength.Unit.PX) return null;
            out[i] = length.value();
        }
        return new DecorationInset(out[0], words.length == 2 ? out[1] : out[0], false);
    }

    /** Partway between two insets; {@code auto} counts as the 1px it is drawn as. */
    public static DecorationInset interpolate(DecorationInset from, DecorationInset to, float t) {
        if (t == 0f || from.equals(to)) return from;
        if (t == 1f) return to;
        return new DecorationInset(from.start + (to.start - from.start) * t, from.end + (to.end - from.end) * t, false);
    }

    @Override
    public String toString() {
        return auto ? "auto" : start == end ? start + "px" : start + "px " + end + "px";
    }
}
