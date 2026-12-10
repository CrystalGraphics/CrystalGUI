package com.crystalgui.style.property.visual.text;

import com.crystalgui.style.property.Shorthand;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleRule;

import java.util.List;
import java.util.Locale;

/**
 * CSS {@code text-wrap}: {@code wrap} or {@code nowrap}, and how lines are shared out.
 *
 * <pre>
 *   text-wrap: balance;     text-wrap: nowrap;     text-wrap: wrap pretty;
 * </pre>
 *
 * <p>Writing {@code wrap} or {@code nowrap} sets {@code white-space} too; a style on its own leaves it.</p>
 */
public final class TextWrapShorthand implements Shorthand {

    @Override
    public String name() {
        return "text-wrap";
    }

    @Override
    public List<StyleProperty<?>> longhands() {
        return List.of(StylePropertyRegistry.WHITE_SPACE, StylePropertyRegistry.TEXT_WRAP_STYLE);
    }

    @Override
    public boolean expand(List<StyleRule.Declaration> out, String value, boolean important) {
        String mode = null, style = null;
        for (String word : value.trim().toLowerCase(Locale.ROOT).split("\\s+")) {
            switch (word) {
                case "wrap", "nowrap" -> {
                    if (mode != null) return false;
                    mode = word;
                }
                case "auto", "balance", "stable", "pretty" -> {
                    if (style != null) return false;
                    style = word;
                }
                default -> {
                    return false;
                }
            }
        }
        if (mode != null) {
            out.add(Shorthand.declaration(StylePropertyRegistry.WHITE_SPACE,
                    mode.equals("wrap") ? "normal" : "nowrap", important));
        }
        out.add(Shorthand.declaration(StylePropertyRegistry.TEXT_WRAP_STYLE, style == null ? "auto" : style, important));
        return true;
    }
}
