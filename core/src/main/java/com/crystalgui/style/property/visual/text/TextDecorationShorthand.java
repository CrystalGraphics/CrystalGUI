package com.crystalgui.style.property.visual.text;

import com.crystalgui.style.property.visual.text.DecorationLengthValue;
import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.property.Shorthand;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleRule;

import java.util.List;
import java.util.Locale;

/**
 * {@code text-decoration: underline red}: the lines and their colour, in either order. A decoration is one solid line
 * at the font's own thickness, so no style or thickness is taken.
 */
public final class TextDecorationShorthand implements Shorthand {

    @Override
    public String name() {
        return "text-decoration";
    }

    @Override
    public List<StyleProperty<?>> longhands() {
        return List.of(StylePropertyRegistry.TEXT_DECORATION_LINE, StylePropertyRegistry.TEXT_DECORATION_COLOR,
                StylePropertyRegistry.TEXT_DECORATION_THICKNESS, StylePropertyRegistry.TEXT_DECORATION_STYLE);
    }

    @Override
    public boolean expand(List<StyleRule.Declaration> out, String value, boolean important) {
        StringBuilder lines = new StringBuilder();
        String colour = null, thickness = null, style = null;
        boolean after = false;
        for (String word : CssParsingUtil.splitTopLevelSpaces(value)) {
            boolean line = switch (word.toLowerCase(Locale.ROOT)) {
                case "none", "underline", "overline", "line-through", "blink", "spelling-error", "grammar-error" -> true;
                default -> false;
            };
            // The lines are written together
            if (line && after) return false;
            after = !line && !lines.isEmpty();
            switch (word.toLowerCase(Locale.ROOT)) {
                case "none", "underline", "overline", "line-through", "blink", "spelling-error", "grammar-error" -> lines.append(lines.isEmpty() ? "" : " ").append(word);
                case "solid", "double", "dotted", "dashed", "wavy" -> {
                    if (style != null) return false;
                    style = word;
                }
                default -> {
                    if (new DecorationLengthValue(word, true).compute() != null) {
                        if (thickness != null) return false;
                        thickness = word;
                        continue;
                    }
                    if (colour != null) return false;
                    colour = word;
                }
            }
        }
        if (lines.isEmpty() && colour == null && thickness == null && style == null) return false;
        StyleRule.Declaration painted = Shorthand.declaration(StylePropertyRegistry.TEXT_DECORATION_COLOR,
                colour == null ? "currentcolor" : colour, important);
        StyleRule.Declaration drawn = Shorthand.declaration(StylePropertyRegistry.TEXT_DECORATION_LINE,
                lines.isEmpty() ? "none" : lines.toString(), important);
        if (painted.value().compute() == null || drawn.value().compute() == null) return false;
        out.add(drawn);
        out.add(painted);
        out.add(Shorthand.declaration(StylePropertyRegistry.TEXT_DECORATION_THICKNESS,
                thickness == null ? "auto" : thickness, important));
        out.add(Shorthand.declaration(StylePropertyRegistry.TEXT_DECORATION_STYLE,
                style == null ? "solid" : style, important));
        return true;
    }
}
