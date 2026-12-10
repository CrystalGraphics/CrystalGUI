package com.crystalgui.style.property;

import org.jetbrains.annotations.Nullable;

/** A declaration that is a {@link CssWide} keyword: the cascade reads {@link #keyword()}, never a computed value. */
public final class CssWideValue<T> extends StyleValue<T> {

    private final CssWide keyword;

    public CssWideValue(CssWide keyword) {
        super(keyword.name().toLowerCase(java.util.Locale.ROOT));
        this.keyword = keyword;
    }

    public CssWide keyword() {
        return keyword;
    }

    @Override
    @Nullable
    protected T doCompute(String rawValue) {
        return null;
    }
}
