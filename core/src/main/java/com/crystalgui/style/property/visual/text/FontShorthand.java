package com.crystalgui.style.property.visual.text;

import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.property.Shorthand;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleRule;

import java.util.List;
import java.util.Locale;

/**
 * {@code font: italic bold 16px/1.5 "Minecraft", sans-serif}: style and weight first, in any order, then the size,
 * its line height after a slash, and the family list. What is left out goes back to its initial value.
 */
public final class FontShorthand implements Shorthand {

    @Override
    public String name() {
        return "font";
    }

    @Override
    public List<StyleProperty<?>> longhands() {
        return List.of(StylePropertyRegistry.FONT_STYLE, StylePropertyRegistry.FONT_WEIGHT,
                StylePropertyRegistry.FONT_VARIANT_CAPS, StylePropertyRegistry.FONT_WIDTH,
                StylePropertyRegistry.FONT_SIZE, StylePropertyRegistry.LINE_HEIGHT, StylePropertyRegistry.FONT_FAMILY);
    }

    @Override
    public boolean expand(List<StyleRule.Declaration> out, String value, boolean important) {
        List<String> words = CssParsingUtil.splitTopLevelSpaces(value.replaceAll("\\s*/\\s*", "/"));
        String style = null, weight = null, caps = null, width = null;
        int at = 0, normals = 0;
        for (; at < words.size(); at++) {
            String word = words.get(at).toLowerCase(Locale.ROOT);
            if (word.equals("normal")) {
                normals++;
            } else if (word.equals("italic") || word.equals("oblique")) {
                if (style != null) return false;
                style = word;
            } else if (word.equals("bold") || word.equals("bolder") || word.equals("lighter") || word.matches("[1-9]00")) {
                if (weight != null) return false;
                weight = word;
            } else if (word.equals("small-caps")) {
                if (caps != null) return false;
                caps = word;
            } else if (word.endsWith("-condensed") || word.endsWith("-expanded") || word.equals("condensed")
                    || word.equals("expanded")) {
                if (width != null) return false;
                width = word;
            } else {
                break;
            }
        }
        // Each of the four before the size is said once, and `normal` fills only what is left unsaid
        int said = (style == null ? 0 : 1) + (weight == null ? 0 : 1) + (caps == null ? 0 : 1) + (width == null ? 0 : 1);
        if (said + normals > 4) return false;
        if (at >= words.size() - 1) return false;
        String size = words.get(at);
        String height = "normal";
        int slash = size.indexOf('/');
        if (slash >= 0) {
            height = size.substring(slash + 1);
            size = size.substring(0, slash);
        }
        String family = String.join(" ", words.subList(at + 1, words.size()));
        List<StyleRule.Declaration> made = List.of(
                Shorthand.declaration(StylePropertyRegistry.FONT_STYLE, style == null ? "normal" : style, important),
                Shorthand.declaration(StylePropertyRegistry.FONT_WEIGHT, weight == null ? "normal" : weight, important),
                Shorthand.declaration(StylePropertyRegistry.FONT_VARIANT_CAPS, caps == null ? "normal" : caps, important),
                Shorthand.declaration(StylePropertyRegistry.FONT_WIDTH, width == null ? "normal" : width, important),
                Shorthand.declaration(StylePropertyRegistry.FONT_SIZE, size, important),
                Shorthand.declaration(StylePropertyRegistry.LINE_HEIGHT, height, important),
                Shorthand.declaration(StylePropertyRegistry.FONT_FAMILY, family, important));
        for (StyleRule.Declaration each : made) {
            if (each.value().compute() == null) return false;
        }
        out.addAll(made);
        return true;
    }
}
