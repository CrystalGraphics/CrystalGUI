package com.crystalgui.widget.text;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;

public class ZeroFontSizeTest extends UiDocumentTestBase {

    @Test
    public void textAtNoSizeTakesNoRoom() {
        document.styles().addStylesheet(StyleSheet.parse(".row { font-size: 0; }"));
        UIText text = new UIText("wolves");
        text.addClass("row");
        document.append(text);
        frame();
        assertEquals(0f, text.box().height(), 0.001f);
        assertEquals("", text.displayedText());
        text.removeClass("row");
        frame();
        assertEquals("wolves", text.displayedText());
    }
}
