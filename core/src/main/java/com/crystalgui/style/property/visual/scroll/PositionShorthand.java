package com.crystalgui.style.property.visual.scroll;

import com.crystalgui.style.property.Shorthand;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.style.sheet.StyleRule;

import java.util.List;
import java.util.Locale;

/**
 * CSS {@code position}, whose {@code sticky} and {@code fixed} are a second meaning on top of how the box is laid out.
 *
 * <pre>{@code
 * .heading { position: sticky; top: 0; }   // scrolls, then stays at the top while its section is in view
 * .badge   { position: absolute; right: 4px; }
 * .toast   { position: fixed; right: 8px; bottom: 8px; }   // against the screen, whatever scrolls
 * }</pre>
 */
public final class PositionShorthand implements Shorthand {

    @Override
    public String name() {
        return "position";
    }

    @Override
    public List<StyleProperty<?>> longhands() {
        return List.of(LayoutProperties.POSITION, StylePropertyRegistry.POSITION_SCHEME);
    }

    @Override
    public boolean expand(List<StyleRule.Declaration> out, String value, boolean important) {
        String said = value.trim().toLowerCase(Locale.ROOT);
        String scheme = said.equals("sticky") || said.equals("fixed") || said.equals("static") ? said : "none";
        String box = scheme.equals("fixed") ? "absolute" : scheme.equals("none") ? value : "relative";
        StyleRule.Declaration laid = Shorthand.declaration(LayoutProperties.POSITION, box, important);
        if (laid.value().compute() == null) return false;
        out.add(laid);
        out.add(Shorthand.declaration(StylePropertyRegistry.POSITION_SCHEME, scheme, important));
        return true;
    }
}
