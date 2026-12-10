package com.crystalgui.style;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/** An {@code em} is the element's own font size, set by the same rule or another. */
public class EmAgainstOwnFontSizeTest extends UiDocumentTestBase {

    @Test
    public void theRulesOwnFontSizeMeasuresItsEms() {
        document.styles().addStylesheet(StyleSheet.parse(".pad { font-size: 10px; padding-left: 2em; width: 100px; height: 40px; }"));
        UIElement element = new UIElement().addClass("pad");
        document.append(element);
        frame();
        assertEquals(20f, element.box().padding().left, 0.5f);
    }
}
