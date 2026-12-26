package com.crystalgui.style.property.visual.text;

import com.crystalgui.style.CssLength;
import com.crystalgui.style.property.FontRelative;
import com.crystalgui.style.property.StyleValue;
import org.jetbrains.annotations.Nullable;

/**
 * {@code text-decoration-thickness} and {@code text-underline-offset}: a length, or {@code auto} (and for the
 * thickness, {@code from-font}), held as {@code NaN}, for the font's own.
 */
public final class DecorationLengthValue extends StyleValue<Float> implements FontRelative<Float> {

    public DecorationLengthValue(String raw) {
        super(raw);
    }

    @Override
    @Nullable
    protected Float doCompute(String raw) {
        String text = raw.trim();
        if (text.equalsIgnoreCase("auto") || text.equalsIgnoreCase("from-font")) return Float.NaN;
        CssLength length = CssLength.parse(text);
        if (length == null || length.unit() == CssLength.Unit.PERCENT) return null;
        return length.unit() == CssLength.Unit.EM ? length.value() * REFERENCE_FONT_SIZE : length.value();
    }

    @Override
    public boolean isFontRelative() {
        return !Float.isNaN(FontRelative.multipleIn(rawValue));
    }

    @Override
    public Float resolveAgainst(float fontSize) {
        return FontRelative.multipleIn(rawValue) * fontSize;
    }
}
