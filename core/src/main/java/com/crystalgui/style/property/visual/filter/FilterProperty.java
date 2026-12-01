package com.crystalgui.style.property.visual.filter;

import com.crystalgui.style.CssComments;
import com.crystalgui.style.property.FontRelative;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StyleValue;

import javax.annotation.Nullable;

/**
 * The {@code filter} property: a {@link FilterList}, transitioned function by function.
 *
 * <pre>
 *   .card       { filter: grayscale(1); transition: filter 0.2s; }
 *   .card:hover { filter: none; }              (its colour comes back over 0.2 seconds)
 * </pre>
 */
public final class FilterProperty extends StyleProperty<FilterList> {

    public FilterProperty(String name) {
        super(name, FilterList.class, FilterList.NONE, Value::new);
        setAllowTransition(true);
        setInterpolator(FilterList::interpolate);
        setWriter(FilterParser::write);
    }

    /** Parsed once and resolved per element, since a blur or a shadow may be in {@code em}. */
    private static final class Value extends StyleValue<FilterList> implements FontRelative<FilterList> {

        @Nullable
        private final FilterParser.Parsed parsed;

        Value(String raw) {
            super(raw);
            parsed = FilterParser.parse(CssComments.has(raw) ? CssComments.strip(raw) : raw);
        }

        @Override
        protected @Nullable FilterList doCompute(String raw) {
            return parsed == null ? null : parsed.resolve(REFERENCE_FONT_SIZE);
        }

        @Override
        public boolean isFontRelative() {
            return parsed != null && parsed.isFontRelative();
        }

        @Override
        public FilterList resolveAgainst(float fontSize) {
            return parsed.resolve(fontSize);
        }
    }
}
