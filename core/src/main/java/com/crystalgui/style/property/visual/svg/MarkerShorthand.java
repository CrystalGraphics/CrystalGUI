package com.crystalgui.style.property.visual.svg;

import java.util.List;

import com.crystalgui.style.property.Shorthand;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.sheet.StyleRule;

/**
 * {@code marker}: one {@code none} or {@code url(#id)} for {@code marker-start}, {@code marker-mid} and {@code marker-end}.
 *
 * <pre>{@code
 * path { marker: url(#arrow); }
 * }</pre>
 */
public final class MarkerShorthand implements Shorthand {

    @Override
    public String name() {
        return "marker";
    }

    @Override
    public List<StyleProperty<?>> longhands() {
        return List.of(SvgProperties.MARKER_START, SvgProperties.MARKER_MID, SvgProperties.MARKER_END);
    }

    @Override
    public boolean expand(List<StyleRule.Declaration> out, String value, boolean important) {
        for (StyleProperty<?> longhand : longhands()) {
            StyleRule.Declaration declaration = Shorthand.declaration(longhand, value.trim(), important);
            if (declaration.value().compute() == null) return false;
            out.add(declaration);
        }
        return true;
    }
}
