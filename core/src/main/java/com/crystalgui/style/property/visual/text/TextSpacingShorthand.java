package com.crystalgui.style.property.visual.text;

import java.util.List;

import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.property.Shorthand;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleRule;

/**
 * CSS {@code text-spacing}: {@code none}, {@code auto}, or {@code text-spacing-trim} and {@code text-autospace}, either
 * first and either left out.
 *
 * <pre>{@code
 * text-spacing: none;                          // space-all and no-autospace
 * text-spacing: space-first ideograph-alpha;   // both longhands
 * }</pre>
 */
public final class TextSpacingShorthand implements Shorthand {

    @Override
    public String name() {
        return "text-spacing";
    }

    @Override
    public List<StyleProperty<?>> longhands() {
        return List.of(StylePropertyRegistry.TEXT_SPACING_TRIM, StylePropertyRegistry.TEXT_AUTOSPACE);
    }

    @Override
    public boolean expand(List<StyleRule.Declaration> out, String value, boolean important) {
        String text = value.trim().toLowerCase(java.util.Locale.ROOT);
        if (text.equals("none")) return add(out, important, "space-all", "no-autospace");
        if (text.equals("auto")) return add(out, important, "normal", "normal");
        List<String> words = CssParsingUtil.splitTopLevelSpaces(text);
        // `auto` and `none` are the whole value or no part of it
        if (words.contains("auto") || words.contains("none")) return false;
        // The trim words come first or last, never between the autospace words
        for (int k = 0; k <= words.size(); k++) {
            String leading = String.join(" ", words.subList(0, k)), trailing = String.join(" ", words.subList(k, words.size()));
            for (String[] order : new String[][] {{leading, trailing}, {trailing, leading}}) {
                if (add(new java.util.ArrayList<>(), important, order[0].isEmpty() ? "normal" : order[0],
                        order[1].isEmpty() ? "normal" : order[1])
                        && !(order[0].isEmpty() && order[1].isEmpty())) {
                    return add(out, important, order[0].isEmpty() ? "normal" : order[0], order[1].isEmpty() ? "normal" : order[1]);
                }
            }
        }
        return false;
    }

    private static boolean add(List<StyleRule.Declaration> out, boolean important, String trim, String autospace) {
        StyleRule.Declaration trimmed = Shorthand.declaration(StylePropertyRegistry.TEXT_SPACING_TRIM, trim, important);
        StyleRule.Declaration spaced = Shorthand.declaration(StylePropertyRegistry.TEXT_AUTOSPACE, autospace, important);
        if (trimmed.value().compute() == null || spaced.value().compute() == null) return false;
        out.add(trimmed);
        out.add(spaced);
        return true;
    }
}
