package com.crystalgui.style.property.visual;

import javax.annotation.Nullable;

import com.crystalgui.style.property.FontRelative;
import com.crystalgui.style.property.StyleValue;

/** {@code overflow-clip-margin}'s value, {@code em} included. */
public final class OverflowClipMarginValue extends StyleValue<OverflowClipMargin>
        implements FontRelative<OverflowClipMargin> {

    private final String written;

    public OverflowClipMarginValue(String raw) {
        super(raw);
        written = raw;
    }

    @Override
    protected @Nullable OverflowClipMargin doCompute(String raw) {
        return OverflowClipMargin.parse(FontRelative.inPixels(raw, REFERENCE_FONT_SIZE));
    }

    @Override
    public boolean isFontRelative() {
        return FontRelative.mentionsEm(written);
    }

    @Override
    public OverflowClipMargin resolveAgainst(float fontSize) {
        return OverflowClipMargin.parse(FontRelative.inPixels(written, fontSize));
    }
}
