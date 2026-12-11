package com.crystalgui.style.property.visual.text;

import com.crystalgui.style.property.StyleValue;

import java.util.Locale;

/**
 * Parses CSS {@code font-weight}: the keywords {@code normal} (400) and {@code bold} (700), or a number from 1 to 1000,
 * as CSS Fonts 4 allows, decimals included, and {@code bolder} and {@code lighter}, which the cascade resolves against
 * the weight the element inherits ({@link #against}).
 *
 * <p>Out-of-range numbers are refused rather than clamped. {@code font-weight: 1200} is a mistake, not a request for
 * something very bold, and clamping would hide it: the value throws, which {@link StyleValue#compute()} turns into a
 * warning and a {@code null}, so the declaration is skipped.</p>
 */
public final class FontWeightValue extends StyleValue<FontWeight> {

    public FontWeightValue(String rawValue) {
        super(rawValue);
    }

    /** Whether it is {@code bolder} or {@code lighter}, so each element works it out from its parent's weight. */
    public boolean isRelative() {
        return rawValue.trim().equalsIgnoreCase("bolder") || rawValue.trim().equalsIgnoreCase("lighter");
    }

    /** {@code bolder} or {@code lighter} of {@code inherited}, by CSS Fonts 4's table. */
    public FontWeight against(FontWeight inherited) {
        float w = inherited.value();
        if (rawValue.trim().equalsIgnoreCase("bolder")) {
            return w < 350f ? FontWeight.NORMAL : w < 550f ? FontWeight.BOLD : w < 900f ? FontWeight.of(900f) : inherited;
        }
        return w < 100f ? inherited : w < 550f ? FontWeight.of(100f) : w < 750f ? FontWeight.NORMAL : FontWeight.BOLD;
    }

    @Override
    protected FontWeight doCompute(String raw) {
        String trimmed = raw.trim().toLowerCase(Locale.ROOT);
        switch (trimmed) {
            case "normal": return FontWeight.NORMAL;
            case "bold": return FontWeight.BOLD;
            // Of the initial weight, where there is no element to inherit from
            case "bolder":
            case "lighter": return against(FontWeight.NORMAL);
            default: break;
        }
        float numeric = Float.parseFloat(trimmed);
        if (!(numeric >= 1f && numeric <= 1000f)) {
            throw new IllegalArgumentException("font-weight is from 1 to 1000: " + raw);
        }
        return FontWeight.of(numeric);
    }
}
