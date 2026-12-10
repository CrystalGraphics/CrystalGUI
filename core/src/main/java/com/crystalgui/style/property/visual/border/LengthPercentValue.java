package com.crystalgui.style.property.visual.border;

import com.crystalgui.style.property.FontRelative;
import com.crystalgui.style.property.StyleValue;

import javax.annotation.Nullable;

public class LengthPercentValue extends StyleValue<LengthPercent> implements FontRelative<LengthPercent> {

    private final float emMultiple;

    public LengthPercentValue(String rawValue) {
        super(rawValue);
        emMultiple = FontRelative.multipleIn(rawValue);
    }

    @Override
    public boolean isFontRelative() {
        return !Float.isNaN(emMultiple);
    }

    @Override
    public LengthPercent resolveAgainst(float fontSize) {
        return LengthPercent.px(emMultiple * fontSize);
    }

    @Override
    protected @Nullable LengthPercent doCompute(String rawValue) {
        return isFontRelative() ? resolveAgainst(REFERENCE_FONT_SIZE) : LengthPercent.parse(rawValue);
    }
}
