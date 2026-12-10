package com.crystalgui.widget.control;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;

/** {@code ::placeholder} styles a text field's hint without touching its text. */
public class PlaceholderStyleTest extends UiDocumentTestBase {

    @Test
    public void theHintTakesItsColour() {
        document.styles().addStylesheet(StyleSheet.parse("textfield { color: white; } textfield::placeholder { color: #ff0000; }"));
        TextField field = new TextField();
        field.setPlaceholder("Name your wolf");
        document.append(field);
        frame();
        assertEquals(0xFFFF0000, (int) document.styles().highlightStyle(field, "placeholder")
                .get(StylePropertyRegistry.COLOR, 0));
        assertEquals(0xFFFFFFFF, (int) field.computedStyle().get(StylePropertyRegistry.COLOR));
    }

    /** {@code ::selection} colours the highlight; without a rule it is {@code selection-color}. */
    @Test
    public void theSelectionTakesItsColour() {
        document.styles().addStylesheet(StyleSheet.parse(".red::selection { background-color: #ff0000; }"));
        TextField plain = new TextField();
        TextField red = new TextField();
        red.addClass("red");
        document.append(plain);
        document.append(red);
        frame();
        assertEquals(0xFF123456, plain.selectionFill(0xFF123456));
        assertEquals(0xFFFF0000, red.selectionFill(0xFF123456));
    }
}
