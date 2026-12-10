package com.crystalgui.style;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.BorderShape;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/** {@code border-shape}: what it reads as, and that the element takes the pointer only inside it. */
public class BorderShapeTest extends UiDocumentTestBase {

    @Test
    public void theElementIsItsOuterShape() {
        document.styles().addStylesheet(StyleSheet.parse(".a { width: 100px; height: 100px;"
                + " border-shape: polygon(50% 0, 100% 50%, 50% 100%, 0 50%); }"));
        UIElement diamond = new UIElement().addClass("a");
        document.append(diamond);
        document.update(400, 300);
        assertSame(diamond, document.boxes().hitTest(50f, 50f).node());
        assertNotSame(diamond, document.boxes().hitTest(10f, 10f).node());
        assertTrue(diamond.box().hitShape().contains(50f, 5f));
        assertEquals(false, diamond.box().hitShape().contains(10f, 10f));
    }

    @Test
    public void oneOrTwoShapesAreRead() {
        BorderShape two = BorderShape.parse("circle(50%) inset(10px round 4px)");
        assertEquals(two, BorderShape.parse(StylePropertyRegistry.BORDER_SHAPE.write(two)));
        assertNull(BorderShape.parse("circle(50%) circle(30%) circle(10%)"));
        assertNull(BorderShape.parse("none circle(30%)"));
        assertTrue(BorderShape.parse("none").isNone());
    }
}
