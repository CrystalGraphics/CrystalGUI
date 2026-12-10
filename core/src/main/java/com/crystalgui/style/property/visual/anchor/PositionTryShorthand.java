package com.crystalgui.style.property.visual.anchor;

import com.crystalgui.style.property.Shorthand;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleRule;

import java.util.List;
import java.util.Locale;

/**
 * CSS {@code position-try}: the order, then the fallbacks.
 *
 * <pre>{@code
 * .menu { position-area: bottom; position-try: most-height flip-block, flip-inline; }
 * }</pre>
 */
public final class PositionTryShorthand implements Shorthand {

    @Override
    public String name() {
        return "position-try";
    }

    @Override
    public List<StyleProperty<?>> longhands() {
        return List.of(StylePropertyRegistry.POSITION_TRY_ORDER, StylePropertyRegistry.POSITION_TRY_FALLBACKS);
    }

    @Override
    public boolean expand(List<StyleRule.Declaration> out, String value, boolean important) {
        String text = value.trim();
        String order = "normal";
        int space = text.indexOf(' ');
        String first = (space < 0 ? text : text.substring(0, space)).toLowerCase(Locale.ROOT);
        if (first.equals("normal") || first.startsWith("most-")) {
            order = first;
            text = space < 0 ? "none" : text.substring(space + 1).trim();
        }
        StyleRule.Declaration ordered = Shorthand.declaration(StylePropertyRegistry.POSITION_TRY_ORDER, order, important);
        StyleRule.Declaration tried = Shorthand.declaration(StylePropertyRegistry.POSITION_TRY_FALLBACKS, text, important);
        if (ordered.value().compute() == null || tried.value().compute() == null) return false;
        out.add(ordered);
        out.add(tried);
        return true;
    }
}
