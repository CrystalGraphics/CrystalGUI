package com.crystalgui.style.property;

import javax.annotation.Nullable;
import java.util.function.Function;

/**
 * A value that may hold {@code em} lengths among other words: its parser only ever reads pixels, the {@code em}s
 * rewritten against the element's font size.
 *
 * <pre>{@code
 * create("tab-size", TabSize.class, TabSize.INITIAL, raw -> new FontRelativeValue<>(raw, TabSize::parse));
 * }</pre>
 */
public final class FontRelativeValue<T> extends StyleValue<T> implements FontRelative<T> {

    private final Function<String, T> parser;
    private final boolean relative;

    public FontRelativeValue(String raw, Function<String, T> parser) {
        super(raw);
        this.parser = parser;
        this.relative = FontRelative.mentionsEm(raw);
    }

    @Override
    @Nullable
    protected T doCompute(String raw) {
        return parser.apply(relative ? FontRelative.inPixels(raw, REFERENCE_FONT_SIZE) : raw);
    }

    @Override
    public boolean isFontRelative() {
        return relative;
    }

    @Override
    public T resolveAgainst(float fontSize) {
        return parser.apply(FontRelative.inPixels(rawValue, fontSize));
    }
}
