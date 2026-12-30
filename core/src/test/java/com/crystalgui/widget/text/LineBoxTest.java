package com.crystalgui.widget.text;

import com.crystalgui.testsupport.ColumnBoxes;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/** {@code text-box} trims a text's box, and {@code vertical-align} places what a table cell holds. */
public class LineBoxTest extends UiDocumentTestBase {

    @Test
    public void trimmingTakesTheRoomAboveCapitalsAndBelowTheBaseline() {
        document.styles().addStylesheet(StyleSheet.parse("text { font-size: 20px; line-height: 2; align-self: flex-start; }"
                + " .cap { text-box: cap alphabetic; } .start { text-box: trim-start cap alphabetic; }"));
        UIText text = new UIText("HE");
        document.append(text);
        frame();
        float whole = text.box().height();
        assertEquals(40f, whole, 0.5f);
        text.addClass("start");
        frame();
        float started = text.box().height();
        text.removeClass("start");
        text.addClass("cap");
        frame();
        float both = text.box().height();
        // Capitals of a 20px sans are about 14px
        assertTrue(String.valueOf(both), both > 12f && both < 16f);
        assertTrue(started < whole && started > both);
    }

    @Test
    public void aCellPlacesItsContentByVerticalAlign() {
        ColumnBoxes.remove(document);
        document.styles().addStylesheet(StyleSheet.parse(".table { display: table; } .row { display: table-row; vertical-align: top; }"
                + " .cell { display: table-cell; width: 40px; vertical-align: inherit; } .tall { height: 60px; width: 10px; }"
                + " .low { height: 10px; width: 10px; } .middle { vertical-align: middle; }"
                + " .bottom { vertical-align: bottom; }"));
        UIElement table = element("table", document), row = element("row", table);
        element("tall", element("cell", row));
        UIElement middle = element("low", element("cell middle", row));
        UIElement bottom = element("low", element("cell bottom", row));
        UIElement top = element("low", element("cell", row));
        frame();
        assertEquals(0f, top.box().y(), 0.5f);
        assertEquals(25f, middle.box().y(), 0.5f);
        assertEquals(50f, bottom.box().y(), 0.5f);
        ((UIElement) top.parent().parent()).addClass("bottom");
        frame();
        assertEquals(50f, top.box().y(), 0.5f);
    }

    private static UIElement element(String classes, UIElement in) {
        UIElement made = new UIElement();
        for (String name : classes.split(" ")) made.addClass(name);
        in.append(made);
        return made;
    }
}
