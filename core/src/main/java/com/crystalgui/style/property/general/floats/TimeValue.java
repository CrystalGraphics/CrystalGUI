package com.crystalgui.style.property.general.floats;

import com.crystalgui.style.property.StyleValue;

import java.util.Locale;

/** A CSS {@code <time>} that isn't negative, in seconds: {@code 2s}, {@code 500ms}. A bare number is refused. */
public class TimeValue extends StyleValue<Float> {

    public TimeValue(String rawValue) {
        super(rawValue);
    }

    @Override
    protected Float doCompute(String raw) {
        String text = raw.trim().toLowerCase(Locale.ROOT);
        boolean millis = text.endsWith("ms");
        if (!millis && !text.endsWith("s")) throw new IllegalArgumentException("a time needs s or ms: " + raw);
        float value = Float.parseFloat(text.substring(0, text.length() - (millis ? 2 : 1)));
        if (!(value >= 0f) || Float.isInfinite(value)) throw new IllegalArgumentException("not a time: " + raw);
        return millis ? value / 1000f : value;
    }
}
