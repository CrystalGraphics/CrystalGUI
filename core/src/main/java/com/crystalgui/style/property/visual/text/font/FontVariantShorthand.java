package com.crystalgui.style.property.visual.text.font;

import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.property.Shorthand;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleRule;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * CSS {@code font-variant}: {@code normal}, {@code none}, or any of the variant longhands' keywords together.
 *
 * <pre>{@code
 * font-variant: small-caps tabular-nums;
 * font-variant: none;                       // no ligatures, everything else normal
 * }</pre>
 */
public final class FontVariantShorthand implements Shorthand {

    @Override
    public String name() {
        return "font-variant";
    }

    @Override
    public List<StyleProperty<?>> longhands() {
        return List.of(StylePropertyRegistry.FONT_VARIANT_LIGATURES, StylePropertyRegistry.FONT_VARIANT_CAPS,
                StylePropertyRegistry.FONT_VARIANT_NUMERIC, StylePropertyRegistry.FONT_VARIANT_EAST_ASIAN,
                StylePropertyRegistry.FONT_VARIANT_POSITION, StylePropertyRegistry.FONT_VARIANT_ALTERNATES,
                StylePropertyRegistry.FONT_VARIANT_EMOJI);
    }

    @Override
    public boolean expand(List<StyleRule.Declaration> out, String value, boolean important) {
        String whole = value.trim().toLowerCase(Locale.ROOT);
        List<StyleProperty<?>> longhands = longhands();
        String[] parts = new String[longhands.size()];
        if (whole.equals("none")) {
            parts[0] = "none";
        } else if (!whole.equals("normal")) {
            for (String word : CssParsingUtil.splitTopLevelSpaces(value)) {
                // `normal` and `none` stand alone
                if (word.equalsIgnoreCase("normal") || word.equalsIgnoreCase("none")) return false;
                int taken = -1;
                for (int i = 0; i < longhands.size() && taken < 0; i++) {
                    String joined = parts[i] == null ? word : parts[i] + " " + word;
                    if (Shorthand.declaration(longhands.get(i), joined, important).value().compute() != null) {
                        parts[i] = joined;
                        taken = i;
                    }
                }
                if (taken < 0) return false;
            }
        }
        List<StyleRule.Declaration> made = new ArrayList<>();
        for (int i = 0; i < longhands.size(); i++) {
            made.add(Shorthand.declaration(longhands.get(i), parts[i] == null ? "normal" : parts[i], important));
        }
        out.addAll(made);
        return true;
    }
}
