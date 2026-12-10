package com.crystalgui.style.property.visual.text;

import com.crystalgui.style.property.Shorthand;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleRule;

import java.util.List;
import java.util.Locale;

/**
 * CSS {@code text-wrap-mode}: whether lines wrap, which is what {@code white-space} holds here.
 *
 * <pre>{@code
 * .title { text-wrap-mode: nowrap; }      // one line
 * }</pre>
 */
public final class TextWrapModeShorthand implements Shorthand {

    @Override
    public String name() {
        return "text-wrap-mode";
    }

    @Override
    public List<StyleProperty<?>> longhands() {
        return List.of(StylePropertyRegistry.WHITE_SPACE);
    }

    @Override
    public boolean expand(List<StyleRule.Declaration> out, String value, boolean important) {
        String mode = value.trim().toLowerCase(Locale.ROOT);
        if (!mode.equals("wrap") && !mode.equals("nowrap")) return false;
        out.add(Shorthand.declaration(StylePropertyRegistry.WHITE_SPACE, mode.equals("wrap") ? "normal" : "nowrap", important));
        return true;
    }
}
