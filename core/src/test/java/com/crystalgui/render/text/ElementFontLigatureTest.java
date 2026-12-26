package com.crystalgui.render.text;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import com.crystalgraphics.api.text.CgFontFeature;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.widget.text.UIText;

public class ElementFontLigatureTest extends UiDocumentTestBase {

    @Test
    public void letterSpacingTurnsLigaturesOff() {
        document.styles().addStylesheet(StyleSheet.parse("#spaced { letter-spacing: 2px; }"));
        UIText plain = new UIText("office"), spaced = new UIText("office");
        spaced.setId("spaced");
        document.append(plain);
        document.append(spaced);
        frame();
        CgFontFeature liga = new CgFontFeature("liga", 0);
        ElementFont font = new ElementFont();
        assertEquals(false, font.family(plain).settings().features().contains(liga));
        assertEquals(true, font.family(spaced).settings().features().contains(liga));
    }
}
