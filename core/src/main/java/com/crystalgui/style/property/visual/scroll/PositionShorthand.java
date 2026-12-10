package com.crystalgui.style.property.visual.scroll;

import com.crystalgui.style.property.Shorthand;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.style.sheet.StyleRule;

import java.util.List;

/**
 * CSS {@code position}, whose {@code sticky} is a second meaning on top of how the box is laid out.
 *
 * <pre>{@code
 * .heading { position: sticky; top: 0; }   // scrolls, then stays at the top while its section is in view
 * .badge   { position: absolute; right: 4px; }
 * }</pre>
 */
public final class PositionShorthand implements Shorthand {

    @Override
    public String name() {
        return "position";
    }

    @Override
    public List<StyleProperty<?>> longhands() {
        return List.of(LayoutProperties.POSITION, StylePropertyRegistry.POSITION_STICKY);
    }

    @Override
    public boolean expand(List<StyleRule.Declaration> out, String value, boolean important) {
        boolean sticky = value.trim().equalsIgnoreCase("sticky");
        StyleRule.Declaration laid = Shorthand.declaration(LayoutProperties.POSITION, sticky ? "relative" : value, important);
        if (laid.value().compute() == null) return false;
        out.add(laid);
        out.add(Shorthand.declaration(StylePropertyRegistry.POSITION_STICKY, sticky ? "sticky" : "none", important));
        return true;
    }
}
