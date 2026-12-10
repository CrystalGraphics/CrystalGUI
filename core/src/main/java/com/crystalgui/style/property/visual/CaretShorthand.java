package com.crystalgui.style.property.visual;

import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.property.Shorthand;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.visual.color.ColorValue;
import com.crystalgui.style.sheet.StyleRule;

import java.util.List;
import java.util.Locale;

import static com.crystalgui.style.property.StylePropertyRegistry.*;

/**
 * CSS {@code caret: <caret-color> || <caret-animation> || <caret-shape>}.
 *
 * <pre>
 *   caret: red block;
 *   caret: manual;          currentcolor, the control's own shape, no blink
 *   caret: auto;            all three initial
 * </pre>
 */
public final class CaretShorthand implements Shorthand {

    @Override
    public String name() {
        return "caret";
    }

    @Override
    public List<StyleProperty<?>> longhands() {
        return List.of(CARET_COLOR, CARET_ANIMATION, CARET_SHAPE);
    }

    @Override
    public boolean expand(List<StyleRule.Declaration> out, String value, boolean important) {
        String color = null, animation = null, shape = null;
        List<String> parts = CssParsingUtil.splitComponents(value.trim());
        if (parts.isEmpty() || parts.size() > 3) return false;
        for (String part : parts) {
            switch (part.toLowerCase(Locale.ROOT)) {
                case "auto" -> { }      // fits all three, and is each one's initial
                case "manual" -> {
                    if (animation != null) return false;
                    animation = part;
                }
                case "bar", "block", "underscore" -> {
                    if (shape != null) return false;
                    shape = part;
                }
                default -> {
                    if (color != null) return false;
                    if (!part.equalsIgnoreCase("currentcolor") && ColorValue.parseCssColor(part) == null) return false;
                    color = part;
                }
            }
        }
        out.add(color != null ? Shorthand.declaration(CARET_COLOR, color, important)
                : Shorthand.initial(CARET_COLOR, important));
        out.add(animation != null ? Shorthand.declaration(CARET_ANIMATION, animation, important)
                : Shorthand.initial(CARET_ANIMATION, important));
        out.add(shape != null ? Shorthand.declaration(CARET_SHAPE, shape, important)
                : Shorthand.initial(CARET_SHAPE, important));
        return true;
    }
}
