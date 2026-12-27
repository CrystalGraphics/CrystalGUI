package com.crystalgui.style.property.visual.border;

import com.crystalgui.style.property.FontRelative;
import com.crystalgui.style.property.StyleValue;

import javax.annotation.Nullable;

public class LengthPercentValue extends StyleValue<LengthPercent> implements FontRelative<LengthPercent> {

    private final float emMultiple;

    private final boolean relative;

    public LengthPercentValue(String rawValue) {
        super(rawValue);
        emMultiple = FontRelative.multipleIn(rawValue);
        // Once: asked on every resolve, and mentionsEm runs a pattern
        relative = !Float.isNaN(emMultiple) || FontRelative.mentionsEm(rawValue);
    }

    @Override
    public boolean isFontRelative() {
        return relative;
    }

    @Override
    public LengthPercent resolveAgainst(float fontSize) {
        // An em inside calc() is put in pixels first
        return Float.isNaN(emMultiple) ? LengthPercent.parse(FontRelative.inPixels(rawValue, fontSize))
                : LengthPercent.px(emMultiple * fontSize);
    }

    @Override
    protected @Nullable LengthPercent doCompute(String rawValue) {
        return isFontRelative() ? resolveAgainst(REFERENCE_FONT_SIZE) : LengthPercent.parse(rawValue);
    }
}
