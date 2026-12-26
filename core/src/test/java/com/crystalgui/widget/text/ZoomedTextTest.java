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

    /** A box made to fit its text is rounded to whole pixels, and its last letter still has to be drawn on its line. */
    @Test
    public void aBoxRoundedNarrowerThanItsTextKeepsItOnOneLine() {
        document.styles().addStylesheet(StyleSheet.parse(".stage { align-items: flex-start; }"
                + " text { padding: 4px 18px; font-size: 17px; font-weight: bold; }"));
        for (int i = 0; i < 40; i++) {
            float zoom = 1f + i * 0.05f;
            document.styles().addStylesheet(StyleSheet.parse(".at" + i + " { zoom: " + zoom + "; margin-left: " + i * 0.3f + "px; }"));
            UIElement stage = new UIElement().addClass("stage");
            UIElement zoomed = new UIElement().addClass("at" + i);
            UIText text = new UIText("SALE");
            zoomed.append(text);
            stage.append(zoomed);
            document.append(stage);
            frame();
            assertEquals("at zoom " + zoom, text.widestLine(10_000f), text.widestLine(text.box().contentBoxWidth()), 0.01f);
            document.removeAll();
        }
    }

    /** A label centred in a padded pill, as a button made by hand: the pill fits it, so it stays on one line. */
    @Test
    public void aLabelCentredInABoxThatFitsItKeepsToOneLine() {
        document.styles().addStylesheet(StyleSheet.parse(".pill { align-self: flex-start; height: 36px; padding: 0 14px;"
                + " align-items: center; justify-content: center; } .pill text { font-size: 14px; font-weight: bold; }"));
        for (int i = 0; i < 40; i++) {
            float zoom = 1f + i * 0.05f;
            document.styles().addStylesheet(StyleSheet.parse(".at" + i + " { zoom: " + zoom + "; }"));
            UIElement zoomed = new UIElement().addClass("at" + i);
            UIElement pill = new UIElement().addClass("pill");
            UIText text = new UIText("+360 XP");
            pill.append(text);
            zoomed.append(pill);
            document.append(zoomed);
            frame();
            assertEquals("at zoom " + zoom, text.widestLine(10_000f), text.box().contentBoxWidth(), 1f);
            document.removeAll();
        }
    }
}
