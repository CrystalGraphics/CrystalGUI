package com.crystalgui.widget.text;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/** {@code letter-spacing} widens a label by its length for each character, in pixels or {@code em}. */
public class LetterSpacingTest extends UiDocumentTestBase {

    @Test
    public void eachCharacterIsSpaced() {
        document.styles().addStylesheet(StyleSheet.parse(".row { flex-direction: row; align-items: flex-start;"
                + " font-size: 20px; } .wide { letter-spacing: 3px; } .em { letter-spacing: 0.5em; }"));
        UIElement row = new UIElement().addClass("row");
        UIText text = new UIText("wolf");
        row.append(text);
        document.append(row);
        frame();
        float plain = text.box().width();
        text.addClass("wide");
        frame();
        assertEquals(plain + 12f, text.box().width(), 1f);
        text.removeClass("wide");
        text.addClass("em");
        frame();
        float size = text.computedStyle().get(com.crystalgui.style.property.StylePropertyRegistry.FONT_SIZE);
        assertEquals(plain + 4f * 0.5f * size, text.box().width(), 1f);
    }
}
