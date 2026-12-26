package com.crystalgui.style.property;

import com.crystalgui.style.sheet.StyleRule;

import java.util.List;

/**
 * CSS {@code container}: a name, then optionally {@code /} and the type.
 *
 * <pre>
 *   container: sidebar / inline-size;
 * </pre>
 */
final class ContainerShorthand implements Shorthand {

    @Override
    public String name() {
        return "container";
    }

    @Override
    public List<StyleProperty<?>> longhands() {
        return List.of(StylePropertyRegistry.CONTAINER_NAME, StylePropertyRegistry.CONTAINER_TYPE);
    }

    @Override
    public boolean expand(List<StyleRule.Declaration> out, String value, boolean important) {
        String[] parts = value.split("/", -1);
        if (parts.length > 2 || parts[0].trim().isEmpty()) return false;
        StyleRule.Declaration type = Shorthand.declaration(StylePropertyRegistry.CONTAINER_TYPE,
                parts.length == 2 ? parts[1].trim() : "normal", important);
        StyleRule.Declaration name = Shorthand.declaration(StylePropertyRegistry.CONTAINER_NAME, parts[0].trim(), important);
        if (type.value().compute() == null || name.value().compute() == null) return false;
        out.add(name);
        out.add(type);
        return true;
    }
}
