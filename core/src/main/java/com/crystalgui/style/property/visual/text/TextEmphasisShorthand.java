package com.crystalgui.style.property.visual.text;

import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.property.Shorthand;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleRule;

import java.util.List;

/** CSS {@code text-emphasis: <style> || <colour>}. */
public final class TextEmphasisShorthand implements Shorthand {

    @Override
    public String name() {
        return "text-emphasis";
    }

    @Override
    public List<StyleProperty<?>> longhands() {
        return List.of(StylePropertyRegistry.TEXT_EMPHASIS_STYLE, StylePropertyRegistry.TEXT_EMPHASIS_COLOR);
    }

    @Override
    public boolean expand(List<StyleRule.Declaration> out, String value, boolean important) {
        StringBuilder style = new StringBuilder();
        String colour = null;
        for (String word : CssParsingUtil.splitTopLevelSpaces(value)) {
            if (TextEmphasis.Style.parse(word) != null) {
                style.append(style.isEmpty() ? "" : " ").append(word);
            } else if (colour == null) {
                colour = word;
            } else {
                return false;
            }
        }
        StyleRule.Declaration marks = Shorthand.declaration(StylePropertyRegistry.TEXT_EMPHASIS_STYLE,
                style.isEmpty() ? "none" : style.toString(), important);
        StyleRule.Declaration painted = Shorthand.declaration(StylePropertyRegistry.TEXT_EMPHASIS_COLOR,
                colour == null ? "currentcolor" : colour, important);
        if (marks.value().compute() == null || painted.value().compute() == null) return false;
        out.add(marks);
        out.add(painted);
        return true;
    }
}
