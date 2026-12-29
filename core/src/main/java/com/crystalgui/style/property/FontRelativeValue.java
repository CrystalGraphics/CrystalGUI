package com.crystalgui.style.property;

import com.crystalgui.style.FontUnits;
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
        this.relative = FontRelative.mentionsEm(raw) || FontUnits.measured(raw);
    }

    /** The same value written as {@code raw}: its {@code ex} and {@code ch} as {@code em} of one font. */
    public FontRelativeValue<T> written(String raw) {
        return new FontRelativeValue<>(raw, parser);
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
