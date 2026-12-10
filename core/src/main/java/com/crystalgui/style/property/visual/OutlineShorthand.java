package com.crystalgui.style.property.visual;

import com.crystalgui.style.property.Shorthand;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.visual.border.BorderShorthand;
import com.crystalgui.style.sheet.StyleRule;

import java.util.List;

import static com.crystalgui.style.property.StylePropertyRegistry.*;

/**
 * CSS {@code outline: <width> || <style> || <color>}: a stroke ring that follows {@code border-radius}.
 *
 * <pre>
 *   outline: 2px solid #4488ff;
 *   outline: solid;                    3px, in currentcolor
 *   outline: 2px #4488ff;              draws nothing: the style's initial is none, as in CSS
 *   outline: none;
 * </pre>
 *
 * <p>Every omitted part is reset, and so is every {@code outline-image-*} longhand: a picture as the outline is
 * {@code outline-image}'s. {@code outline-offset} is never touched.</p>
 */
public final class OutlineShorthand implements Shorthand {

    @Override
    public String name() {
        return "outline";
    }

    @Override
    public List<StyleProperty<?>> longhands() {
        return List.of(OUTLINE_IMAGE_SOURCE, OUTLINE_IMAGE_SLICE, OUTLINE_IMAGE_WIDTH, OUTLINE_IMAGE_REPEAT,
                OUTLINE_WIDTH, OUTLINE_STYLE, OUTLINE_COLOR);
    }

    @Override
    public boolean expand(List<StyleRule.Declaration> out, String value, boolean important) {
        BorderShorthand.Line line = BorderShorthand.Line.parse(value, OutlineStyle.class);
        if (line == null) return false;
        out.add(Shorthand.initial(OUTLINE_IMAGE_SOURCE, important));
        resetImageLayout(out, important);
        out.add(Shorthand.declaration(OUTLINE_WIDTH, line.width() != null ? line.width() : "3px", important));
        out.add(line.style() != null ? Shorthand.declaration(OUTLINE_STYLE, line.style(), important)
                : Shorthand.initial(OUTLINE_STYLE, important));
        out.add(line.color() != null ? Shorthand.declaration(OUTLINE_COLOR, line.color(), important)
                : Shorthand.initial(OUTLINE_COLOR, important));
        return true;
    }

    private static void resetImageLayout(List<StyleRule.Declaration> out, boolean important) {
        out.add(Shorthand.initial(OUTLINE_IMAGE_SLICE, important));
        out.add(Shorthand.initial(OUTLINE_IMAGE_WIDTH, important));
        out.add(Shorthand.initial(OUTLINE_IMAGE_REPEAT, important));
    }
}
