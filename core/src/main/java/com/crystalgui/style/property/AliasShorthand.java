package com.crystalgui.style.property;

import com.crystalgui.style.sheet.StyleRule;

import java.util.List;

/**
 * Another name for one longhand: the web's legacy spelling of a property this engine writes by CSS's name.
 *
 * <pre>
 *   mask-image: url(x.png);            mask: url(x.png)
 * </pre>
 */
public record AliasShorthand(String name, StyleProperty<?> longhand) implements Shorthand {

    @Override
    public List<StyleProperty<?>> longhands() {
        return List.of(longhand);
    }

    @Override
    public boolean expand(List<StyleRule.Declaration> out, String value, boolean important) {
        // The old name takes a count of lines alone, where line-clamp also takes what replaces the rest
        if (name.equals("-webkit-line-clamp") && !value.trim().matches("(?i)none|[^\\s\"']+|[a-z]+\\(.*\\)")) return false;
        StyleRule.Declaration made = Shorthand.declaration(longhand, value, important);
        // What the longhand would refuse under its own name is refused under this one
        if (made.value().compute() == null) return false;
        out.add(made);
        return true;
    }
}
