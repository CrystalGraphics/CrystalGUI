package com.crystalgui.style.property;

import com.crystalgui.style.sheet.StyleRule;

import java.util.List;

/**
 * Another name for one longhand: the web's legacy spelling of a property this engine writes by CSS's name.
 *
 * <pre>
 *   text-fill-color: transparent;      fill-color: transparent
 * </pre>
 */
public record AliasShorthand(String name, StyleProperty<?> longhand) implements Shorthand {

    @Override
    public List<StyleProperty<?>> longhands() {
        return List.of(longhand);
    }

    @Override
    public boolean expand(List<StyleRule.Declaration> out, String value, boolean important) {
        out.add(Shorthand.declaration(longhand, value, important));
        return true;
    }
}
