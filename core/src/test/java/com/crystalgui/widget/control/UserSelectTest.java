package com.crystalgui.widget.control;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/** What a drag selects in a text box under each {@code user-select}. */
public class UserSelectTest extends UiDocumentTestBase {

    /** A drag along a field inside an element declaring {@code value}; how many characters it selected. */
    private int dragged(String value) {
        document.styles().addStylesheet(StyleSheet.parse(".wrap { " + value + " } textfield { width: 200px; height: 24px; }"));
        UIElement wrap = new UIElement().addClass("wrap");
        TextField field = new TextField();
        field.setText("abcdefghijklmnop");
        wrap.append(field);
        document.append(wrap);
        frame();
        press(10f, 12f);
        frame();
        move(80f, 12f);
        frame();
        release(80f, 12f);
        frame();
        return field.getSelectedText().length();
    }

    @Test
    public void aDragSelectsSomeOfItNormally() {
        int some = dragged("");
        assertEquals(true, some > 0 && some < 16);
    }

    @Test
    public void noneSelectsNothing() {
        assertEquals(0, dragged("user-select: none;"));
    }

    @Test
    public void allSelectsEverythingAndIsInherited() {
        assertEquals(16, dragged("user-select: all;"));
    }
}
