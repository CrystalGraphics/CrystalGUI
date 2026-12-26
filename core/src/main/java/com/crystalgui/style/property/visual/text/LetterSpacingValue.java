package com.crystalgui.style.property.visual.text;

import com.crystalgui.style.CssLength;
import com.crystalgui.style.property.FontRelative;
import com.crystalgui.style.property.StyleValue;
import org.jetbrains.annotations.Nullable;

/** CSS {@code letter-spacing}: {@code normal}, or a length added after each character, in pixels or {@code em}. */
public final class LetterSpacingValue extends StyleValue<Float> implements FontRelative<Float> {

    public LetterSpacingValue(String raw) {
        super(raw);
    }

    @Override
    @Nullable
    protected Float doCompute(String raw) {
        if (raw.trim().equalsIgnoreCase("normal")) return 0f;
        CssLength length = CssLength.parse(raw);
        if (length == null) return null;
        // A percentage is of the font size, as `em` is
        if (length.unit() == CssLength.Unit.PERCENT) return length.fraction() * REFERENCE_FONT_SIZE;
        return length.unit() == CssLength.Unit.EM ? length.value() * REFERENCE_FONT_SIZE : length.value();
    }

    @Override
    public boolean isFontRelative() {
        return rawValue.trim().endsWith("%") || !Float.isNaN(FontRelative.multipleIn(rawValue));
    }

    @Override
    public Float resolveAgainst(float fontSize) {
        float multiple = rawValue.trim().endsWith("%") ? CssLength.parse(rawValue).fraction()
                : FontRelative.multipleIn(rawValue);
        return multiple * fontSize;
    }
}
