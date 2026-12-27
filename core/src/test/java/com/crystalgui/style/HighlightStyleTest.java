package com.crystalgui.style;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.border.LengthPercent;
import com.crystalgui.style.property.visual.border.BorderRadiusProperties;
import com.crystalgui.style.property.visual.text.TextDecorationLine;
import org.junit.Test;

import java.util.Map;
import java.util.Set;

/** Highlights over the same words combine property by property, and the lines of each are drawn. */
public class HighlightStyleTest {

    @Test
    public void whatTheOneOnTopLeavesUnsaidIsTheOneBelows() {
        HighlightStyle below = new HighlightStyle(Map.of(StylePropertyRegistry.COLOR, 0xFF112233, StylePropertyRegistry.BACKGROUND_COLOR, 0xFF000000,
                BorderRadiusProperties.TOP_LEFT_X, LengthPercent.px(4f), BorderRadiusProperties.TOP_LEFT_Y, LengthPercent.px(4f),
                StylePropertyRegistry.TEXT_DECORATION_LINE, Set.of(TextDecorationLine.UNDERLINE)));
        HighlightStyle struck = new HighlightStyle(Map.of(StylePropertyRegistry.TEXT_DECORATION_LINE, Set.of(TextDecorationLine.LINE_THROUGH)));
        HighlightStyle both = struck.over(below);
        assertEquals(0xFF112233, both.color(0));
        assertEquals(Set.of(TextDecorationLine.UNDERLINE, TextDecorationLine.LINE_THROUGH), both.decorations());

        HighlightStyle found = new HighlightStyle(Map.of(StylePropertyRegistry.BACKGROUND_COLOR, 0xFFFFFF00));
        assertEquals(0xFFFFFF00, found.over(below).backgroundColor());
        assertNull("its band is its own shape", found.over(below).cornerRadii(20f, 20f));
        assertSame(below, HighlightStyle.EMPTY.over(below));
    }
}
