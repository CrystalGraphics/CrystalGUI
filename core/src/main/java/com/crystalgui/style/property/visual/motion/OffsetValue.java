package com.crystalgui.style.property.visual.motion;

import com.crystalgui.style.property.FontRelative;
import com.crystalgui.style.property.StyleValue;

import javax.annotation.Nullable;
import java.util.function.Function;

/** An {@code offset-*} value that may hold {@code em}: parsed again at each font size. */
public final class OffsetValue<T> extends StyleValue<T> implements FontRelative<T> {

    private final String written;
    private final Function<String, T> read;

    public OffsetValue(String raw, Function<String, T> read) {
        super(raw);
        this.written = raw;
        this.read = read;
    }

    @Override
    protected @Nullable T doCompute(String raw) {
        return read.apply(FontRelative.inPixels(raw, REFERENCE_FONT_SIZE));
    }

    @Override
    public boolean isFontRelative() {
        return FontRelative.mentionsEm(written);
    }

    @Override
    public T resolveAgainst(float fontSize) {
        return read.apply(FontRelative.inPixels(written, fontSize));
    }
}
