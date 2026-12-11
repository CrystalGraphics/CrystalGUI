package com.crystalgui.style.property.visual.text.font;

import com.crystalgui.style.property.Shorthand;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleRule;

import java.util.List;
import java.util.Locale;

/** CSS {@code font-synthesis}: {@code none}, or which of {@code weight style small-caps position} may be faked. */
public final class FontSynthesisShorthand implements Shorthand {

    private static final String[] WORDS = {"weight", "style", "small-caps", "position"};

    @Override
    public String name() {
        return "font-synthesis";
    }

    @Override
    public List<StyleProperty<?>> longhands() {
        return List.of(StylePropertyRegistry.FONT_SYNTHESIS_WEIGHT, StylePropertyRegistry.FONT_SYNTHESIS_STYLE,
                StylePropertyRegistry.FONT_SYNTHESIS_SMALL_CAPS, StylePropertyRegistry.FONT_SYNTHESIS_POSITION);
    }

    @Override
    public boolean expand(List<StyleRule.Declaration> out, String value, boolean important) {
        String text = value.trim().toLowerCase(Locale.ROOT);
        boolean[] on = new boolean[WORDS.length];
        if (!text.equals("none")) {
            for (String word : text.split("\\s+")) {
                int at = List.of(WORDS).indexOf(word);
                if (at < 0 || on[at]) return false;
                on[at] = true;
            }
        }
        List<StyleProperty<?>> longhands = longhands();
        for (int i = 0; i < WORDS.length; i++) {
            out.add(Shorthand.declaration(longhands.get(i), on[i] ? "auto" : "none", important));
        }
        return true;
    }
}
