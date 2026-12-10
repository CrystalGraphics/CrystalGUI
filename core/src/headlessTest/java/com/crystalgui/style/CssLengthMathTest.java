package com.crystalgui.style;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/** Absolute units, and {@code calc()}, {@code min()}, {@code max()} and {@code clamp()} of one unit. */
public class CssLengthMathTest {

    private static String read(String text) {
        CssLength length = CssLength.parse(text);
        return length == null ? null : length.toString();
    }

    @Test
    public void theyComeToOneLength() {
        assertEquals("16px", read("12pt"));
        assertEquals("96px", read("1in"));
        assertEquals("32px", read("calc(16px * 2)"));
        assertEquals("26px", read("calc(2px + 3 * (4px + 4px))"));
        assertEquals("25%", read("calc(100% / 4)"));
        assertEquals("1.5em", read("calc(2em - 0.5em)"));
        assertEquals("4px", read("min(9px, 3pt, 12px)"));
        assertEquals("9px", read("max(2px, 9px)"));
        assertEquals("9px", read("clamp(4px, 20px, 9px)"));
        assertEquals("-4px", read("calc(0px - 4px)"));
    }

    @Test
    public void whatCannotBeAddedIsNoLength() {
        assertNull(read("calc(100% - 8px)"));
        assertNull(read("calc(2px * 2px)"));
        assertNull(read("calc(2px / 0)"));
        assertNull(read("calc(4px -2px)"));
        assertNull(read("calc(4)"));
        assertNull(read("calc(4px"));
        assertNull(read("3foo"));
    }

    @Test
    public void aSheetTakesThem() {
        UIDocument document = new UIDocument();
        document.styles().addStylesheet(StyleSheet.parse(
                ".c { width: calc(20px * 3); height: max(4px, 12pt); margin: calc(2px + 3px) 0; align-self: flex-start; }"));
        UIElement card = new UIElement().addClass("c");
        document.append(card);
        document.update(300f, 300f);
        assertEquals(60f, card.box().width(), 0.5f);
        assertEquals(16f, card.box().height(), 0.5f);
        assertEquals(5f, card.box().y(), 0.5f);
    }

    @Test
    public void aVariableCanBeATerm() {
        UIDocument document = new UIDocument();
        document.styles().addStylesheet(StyleSheet.parse(".c { --space: 12px; width: calc(var(--space) * 3); height: 4px;"
                + " align-self: flex-start; }"));
        UIElement card = new UIElement().addClass("c");
        document.append(card);
        document.update(300f, 300f);
        assertEquals(36f, card.box().width(), 0.5f);
    }
}
