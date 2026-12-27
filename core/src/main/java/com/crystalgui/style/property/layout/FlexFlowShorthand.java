package com.crystalgui.style.property.layout;

import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.property.Shorthand;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.sheet.StyleRule;

import java.util.List;
import java.util.Locale;

/** {@code flex-flow: row wrap}: the direction and the wrapping, either first, either left out. */
public final class FlexFlowShorthand implements Shorthand {

    @Override
    public String name() {
        return "flex-flow";
    }

    @Override
    public List<StyleProperty<?>> longhands() {
        return List.of(LayoutProperties.FLEX_DIRECTION, LayoutProperties.FLEX_WRAP);
    }

    @Override
    public boolean expand(List<StyleRule.Declaration> out, String value, boolean important) {
        String direction = null, wrap = null, before = null;
        List<String> words = CssParsingUtil.splitTopLevelSpaces(value);
        for (String word : words) {
            String lower = word.toLowerCase(Locale.ROOT);
            if (lower.startsWith("row") || lower.startsWith("column")) {
                if (direction != null) return false;
                direction = lower;
            } else {
                // `balance` is a second word of the wrapping; the property refuses what doesn't go together
                if (wrap != null && !lower.equals("balance") && !wrap.equals("balance")) return false;
                // Its two words stand together
                if (wrap != null && before.equals(direction)) return false;
                wrap = wrap == null ? lower : wrap + " " + lower;
            }
            before = lower;
        }
        if (words.isEmpty()) return false;
        // Left out, the direction is the element's starting one: a column in an app, a row with web defaults
        out.add(direction == null ? Shorthand.initial(LayoutProperties.FLEX_DIRECTION, important)
                : Shorthand.declaration(LayoutProperties.FLEX_DIRECTION, direction, important));
        out.add(Shorthand.declaration(LayoutProperties.FLEX_WRAP, wrap == null ? "nowrap" : wrap, important));
        return true;
    }
}
