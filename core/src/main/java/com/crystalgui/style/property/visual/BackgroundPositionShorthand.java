package com.crystalgui.style.property.visual;

import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.property.Shorthand;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleRule;

import java.util.List;
import java.util.StringJoiner;

/**
 * CSS {@code background-position}: {@code background-position-x} and {@code -y} at once, one position for each layer.
 *
 * <pre>{@code
 * background-position: right 8px bottom 8px;
 * background-position: center, left top;       // the first layer centred, the second in the corner
 * }</pre>
 */
public final class BackgroundPositionShorthand implements Shorthand {

    @Override
    public String name() {
        return "background-position";
    }

    @Override
    public List<StyleProperty<?>> longhands() {
        return List.of(StylePropertyRegistry.BACKGROUND_POSITION_X, StylePropertyRegistry.BACKGROUND_POSITION_Y);
    }

    @Override
    public boolean expand(List<StyleRule.Declaration> out, String value, boolean important) {
        StringJoiner across = new StringJoiner(", "), down = new StringJoiner(", ");
        for (String layer : CssParsingUtil.splitTopLevelCommas(value)) {
            DrawableAlign at = DrawableAlign.Value.background(layer.trim());
            if (at == null) return false;
            across.add(DrawableAlign.Axis.write(new DrawableAlign.Axis(at.xFactor(), at.xOffset()), true));
            down.add(DrawableAlign.Axis.write(new DrawableAlign.Axis(at.yFactor(), at.yOffset()), false));
        }
        out.add(Shorthand.declaration(StylePropertyRegistry.BACKGROUND_POSITION_X, across.toString(), important));
        out.add(Shorthand.declaration(StylePropertyRegistry.BACKGROUND_POSITION_Y, down.toString(), important));
        return true;
    }
}
