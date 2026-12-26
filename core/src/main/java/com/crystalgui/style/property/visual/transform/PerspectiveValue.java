package com.crystalgui.style.property.visual.transform;

import com.crystalgui.style.property.FontRelative;
import com.crystalgui.style.property.StyleValue;
import com.crystalgui.style.property.visual.border.LengthPercent;

import javax.annotation.Nullable;

/** {@code perspective: none | <length>}, as pixels with 0 for none. */
public final class PerspectiveValue extends StyleValue<Float> implements FontRelative<Float> {

    private final String written;

    public PerspectiveValue(String raw) {
        super(raw);
        this.written = raw;
    }

    @Override
    protected @Nullable Float doCompute(String raw) {
        return read(FontRelative.inPixels(raw, REFERENCE_FONT_SIZE));
    }

    @Override
    public boolean isFontRelative() {
        return FontRelative.mentionsEm(written);
    }

    @Override
    public Float resolveAgainst(float fontSize) {
        return read(FontRelative.inPixels(written, fontSize));
    }

    private static @Nullable Float read(String raw) {
        if (raw.trim().equalsIgnoreCase("none")) return 0f;
        LengthPercent length = LengthPercent.parse(raw);
        // 0 is a perspective in CSS, as near as one can be
        return length == null || length.percent || length.value < 0f ? null : Math.max(1f, length.value);
    }

    /** Blended as nearness, so {@code none} is infinitely far. */
    public static float lerp(float from, float to, float t) {
        // Nothing lies between `none` and a length
        if (from == 0f || to == 0f) return t < 0.5f ? from : to;
        return Math.max(1f, from + (to - from) * t);
    }
}
