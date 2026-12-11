package com.crystalgui.style;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.WebkitAxisProperties;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/** {@code -webkit-mask-position-x} and {@code -y} replace one axis of {@code mask-position}. */
public class WebkitMaskPositionTest extends UiDocumentTestBase {

    @Test
    public void oneAxisIsReadAndSetWhereWritten() {
        document.styles().addStylesheet(StyleSheet.parse(
                ".a { mask-position: left top; -webkit-mask-position-x: right 4px; } .b { mask-position: center; }"));
        UIElement a = new UIElement().addClass("a"), b = new UIElement().addClass("b");
        document.append(a);
        document.append(b);
        frame();
        var x = WebkitAxisProperties.WEBKIT_MASK_POSITION_X;
        assertTrue(a.computedStyle().isSet(x));
        assertEquals(1f, a.computedStyle().get(x).at(0).factor(), 0f);
        assertEquals(-4f, a.computedStyle().get(x).at(0).offset(), 0f);
        assertFalse(a.computedStyle().isSet(WebkitAxisProperties.WEBKIT_MASK_POSITION_Y));
        assertFalse(b.computedStyle().isSet(x));
        assertEquals(0f, a.computedStyle().get(StylePropertyRegistry.MASK_POSITION).at(0).xFactor(), 0f);
    }
}
