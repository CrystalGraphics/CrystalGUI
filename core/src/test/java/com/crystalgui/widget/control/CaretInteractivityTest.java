package com.crystalgui.widget.control;

import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.CaretAnimation;
import com.crystalgui.style.property.visual.CaretShape;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** CSS {@code caret}, {@code caret-animation}, {@code caret-color: auto} and {@code interactivity}. */
public class CaretInteractivityTest extends UiDocumentTestBase {

    @Test
    public void theShorthandSetsAllThree() {
        UIElement element = new UIElement();
        element.addClass("a");
        document.styles().addStylesheet(StyleSheet.parse(".a { caret: block manual #ff0000; }"));
        document.append(element);
        frame();
        assertEquals(CaretShape.BLOCK, element.computedStyle().get(StylePropertyRegistry.CARET_SHAPE));
        assertEquals(CaretAnimation.MANUAL, element.computedStyle().get(StylePropertyRegistry.CARET_ANIMATION));
        assertEquals(0xFFFF0000, element.computedStyle().argb(StylePropertyRegistry.CARET_COLOR));
    }

    @Test
    public void aManualCaretDoesNotBlink() {
        document.styles().addStylesheet(StyleSheet.parse(".still { caret-animation: manual; caret-color: auto; }"));
        TextField blinking = new TextField();
        TextField still = new TextField();
        still.addClass("still");
        document.append(blinking);
        document.append(still);
        assertFalse(off(blinking));
        assertTrue("never off", off(still));
    }

    /** Whether the caret was never seen off over two seconds of focus. */
    private boolean off(TextField field) {
        document.focus().requestFocus(field);
        boolean always = true;
        for (int i = 0; i < 40; i++) {
            document.frame(0.05f, 800, 600);
            always &= field.isCaretVisible();
        }
        return always;
    }

    @Test
    public void inertFromASheetTakesNoFocusAndADescendantTakesItBack() {
        document.styles().addStylesheet(StyleSheet.parse(".off { interactivity: inert; } .back { interactivity: auto; }"));
        UIElement panel = new UIElement();
        panel.addClass("off");
        TextField inside = new TextField();
        TextField back = new TextField();
        back.addClass("back");
        panel.append(inside);
        panel.append(back);
        document.append(panel);
        frame();
        assertTrue(document.focus().isInert(inside));
        assertFalse(document.focus().focusable(inside));
        assertTrue(document.focus().focusable(back));
        panel.removeClass("off");
        frame();
        assertTrue(document.focus().focusable(inside));
    }
}
