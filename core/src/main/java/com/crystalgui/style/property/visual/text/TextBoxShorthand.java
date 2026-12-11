package com.crystalgui.style.property.visual.text;

import com.crystalgui.style.property.Shorthand;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleRule;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * CSS {@code text-box}: {@code normal}, or {@code text-box-trim} and {@code text-box-edge} together. An edge with no
 * trim means {@code trim-both}.
 */
public final class TextBoxShorthand implements Shorthand {

    @Override
    public String name() {
        return "text-box";
    }

    @Override
    public List<StyleProperty<?>> longhands() {
        return List.of(StylePropertyRegistry.TEXT_BOX_TRIM, StylePropertyRegistry.TEXT_BOX_EDGE);
    }

    @Override
    public boolean expand(List<StyleRule.Declaration> out, String value, boolean important) {
        String text = value.trim().toLowerCase(Locale.ROOT);
        String trim = "none", edge = "auto";
        if (!text.equals("normal")) {
            List<String> rest = new ArrayList<>(List.of(text.split("\\s+")));
            String named = null;
            for (int i = 0; i < rest.size(); i++) {
                String word = rest.get(i);
                if (word.equals("none") || word.startsWith("trim-")) {
                    // Before the edge or after it, never between its two words
                    if (named != null || i != 0 && i != rest.size() - 1) return false;
                    named = word;
                }
            }
            trim = named == null ? "trim-both" : named;
            rest.remove(named);
            if (!rest.isEmpty()) edge = String.join(" ", rest);
        }
        StyleRule.Declaration trimmed = Shorthand.declaration(StylePropertyRegistry.TEXT_BOX_TRIM, trim, important);
        StyleRule.Declaration edged = Shorthand.declaration(StylePropertyRegistry.TEXT_BOX_EDGE, edge, important);
        if (trimmed.value().compute() == null || edged.value().compute() == null) return false;
        out.add(trimmed);
        out.add(edged);
        return true;
    }
}
