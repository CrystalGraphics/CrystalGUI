package com.crystalgui.style.property.visual.text;

import com.crystalgui.style.property.StyleValue;

import java.util.Locale;

/**
 * Parses CSS {@code font-weight}: the keywords {@code normal} (400) and {@code bold} (700), or a number from 1 to 1000,
 * as CSS Fonts 4 allows, decimals included.
 *
 * <p>Out-of-range numbers are refused rather than clamped. {@code font-weight: 1200} is a mistake, not a request for
 * something very bold, and clamping would hide it: the value throws, which {@link StyleValue#compute()} turns into a
 * warning and a {@code null}, so the declaration is skipped.</p>
 */
public final class FontWeightValue extends StyleValue<FontWeight> {

    public FontWeightValue(String rawValue) {
        super(rawValue);
    }

    @Override
    protected FontWeight doCompute(String raw) {
        String trimmed = raw.trim().toLowerCase(Locale.ROOT);
        switch (trimmed) {
            case "normal": return FontWeight.NORMAL;
            case "bold": return FontWeight.BOLD;
            default: break;
        }
        float numeric = Float.parseFloat(trimmed);
        if (!(numeric >= 1f && numeric <= 1000f)) {
            throw new IllegalArgumentException("font-weight is from 1 to 1000: " + raw);
        }
        return FontWeight.of(numeric);
    }
}
