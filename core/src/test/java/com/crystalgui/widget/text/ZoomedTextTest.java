package com.crystalgui.widget.text;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/** A zoomed element's text takes one line wherever it would unzoomed. */
public class ZoomedTextTest extends UiDocumentTestBase {

    @Test
    public void aZoomedElementInARowDoesNotWrapMidWord() {
        document.styles().addStylesheet(StyleSheet.parse(".row { flex-direction: row; align-items: flex-start; width: 600px; }"
                + " .z1 { zoom: 1.1; } .z2 { zoom: 1.25; } .z3 { zoom: 1.5; } .z4 { zoom: 1.75; } .z5 { zoom: 0.9; }"));
        float line = 0f;
        for (int i = 0; i <= 5; i++) {
            UIElement row = new UIElement().addClass("row");
            UIElement zoomed = new UIElement().addClass("z" + i);
            UIText text = new UIText("Wonderful wolves");
            zoomed.append(text);
            row.append(zoomed);
            document.append(row);
            frame();
            if (i == 0) line = text.box().height();
            float zoom = new float[]{1f, 1.1f, 1.25f, 1.5f, 1.75f, 0.9f}[i];
            assertEquals("one line at zoom " + zoom + " " + zoomed.box().width(), line, text.box().height(), line / 2f);
            document.removeAll();
        }
    }
}
