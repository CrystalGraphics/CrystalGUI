package com.crystalgui.style.property.visual.column;

import java.util.List;
import java.util.Locale;

import com.crystalgui.style.property.Shorthand;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.sheet.StyleRule;

/**
 * CSS 2's {@code page-break-before}, {@code page-break-after} and {@code page-break-inside}, which the web reads as
 * {@code break-before}, {@code break-after} and {@code break-inside}. There are no pages here, so a forced page break
 * ({@code always}, {@code left}, {@code right}, {@code recto}, {@code verso}) is a forced break of the columns.
 *
 * <pre>{@code
 * .chapter { page-break-before: always; }   // break-before: always
 * }</pre>
 */
public final class PageBreakShorthand implements Shorthand {

    private final String name;
    private final StyleProperty<?> target;
    private final boolean inside;

    public PageBreakShorthand(String name, StyleProperty<?> target, boolean inside) {
        this.name = name;
        this.target = target;
        this.inside = inside;
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public List<StyleProperty<?>> longhands() {
        return List.of(target);
    }

    @Override
    public boolean expand(List<StyleRule.Declaration> out, String value, boolean important) {
        String word = value.trim().toLowerCase(Locale.ROOT);
        String mapped = switch (word) {
            case "auto", "avoid" -> word;
            case "always", "left", "right", "recto", "verso" -> inside ? null : "always";
            default -> null;
        };
        if (mapped == null) return false;
        StyleRule.Declaration declaration = Shorthand.declaration(target, mapped, important);
        if (declaration.value().compute() == null) return false;
        out.add(declaration);
        return true;
    }
}
