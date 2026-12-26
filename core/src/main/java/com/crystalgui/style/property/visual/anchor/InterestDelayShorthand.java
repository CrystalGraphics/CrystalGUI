package com.crystalgui.style.property.visual.anchor;

import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.property.Shorthand;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleRule;

import java.util.List;

/**
 * CSS {@code interest-delay}: the start delay, then the end delay; one value is both.
 *
 * <pre>{@code
 * button.help { interest-delay: 0s 400ms; }   // the tip shows at once, and lingers
 * }</pre>
 */
public final class InterestDelayShorthand implements Shorthand {

    @Override
    public String name() {
        return "interest-delay";
    }

    @Override
    public List<StyleProperty<?>> longhands() {
        return List.of(StylePropertyRegistry.INTEREST_DELAY_START, StylePropertyRegistry.INTEREST_DELAY_END);
    }

    @Override
    public boolean expand(List<StyleRule.Declaration> out, String value, boolean important) {
        List<String> words = CssParsingUtil.splitTopLevelSpaces(value.trim());
        if (words.isEmpty() || words.size() > 2) return false;
        StyleRule.Declaration start = Shorthand.declaration(StylePropertyRegistry.INTEREST_DELAY_START, words.get(0), important);
        StyleRule.Declaration end = Shorthand.declaration(StylePropertyRegistry.INTEREST_DELAY_END,
                words.get(words.size() - 1), important);
        if (start.value().compute() == null || end.value().compute() == null) return false;
        out.add(start);
        out.add(end);
        return true;
    }
}
