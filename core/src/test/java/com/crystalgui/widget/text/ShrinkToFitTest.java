package com.crystalgui.widget.text;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/** {@code max-content-sizing: shrink-to-fit}: a fit-content box is as wide as its widest wrapped line. */
public class ShrinkToFitTest extends UiDocumentTestBase {

    private static final String TEXT = "Feed the wolves at the lake before the long night falls over the hills";

    private UIElement box(String css) {
        document.removeAll();
        document.styles().addStylesheet(StyleSheet.parse(".o { width: fit-content; max-width: 200px; " + css + " } .o text { font-size: 16px; }"));
        UIElement o = new UIElement().addClass("o");
        UIText text = new UIText(TEXT);
        o.append(text);
        document.append(o);
        document.update(600, 600);
        return o;
    }

    @Test
    public void autoFillsTheRoomTheTextWrappedIn() {
        assertEquals(200f, box("").box().width(), 0.5f);
    }

    @Test
    public void shrinkToFitIsAsWideAsTheWidestLine() {
        float plainHeight = box("").box().height();
        UIElement o = box("max-content-sizing: shrink-to-fit;");
        UIText text = (UIText) o.children().get(0);
        float widest = text.widestLine(200f);
        assertTrue("narrower than the room: " + o.box().width(), o.box().width() < 199.5f);
        assertEquals(widest, o.box().width(), 0.75f);
        // The lines are as they were: the same height as the unshrunk box
        assertEquals(plainHeight, o.box().height(), 0.5f);
    }

    @Test
    public void aBoxWithAFixedWidthIsLeftAlone() {
        document.removeAll();
        document.styles().addStylesheet(StyleSheet.parse(".f { width: 180px; max-content-sizing: shrink-to-fit; } .f text { font-size: 16px; }"));
        UIElement f = new UIElement().addClass("f");
        f.append(new UIText(TEXT));
        document.append(f);
        document.update(600, 600);
        assertEquals(180f, f.box().width(), 0.5f);
    }
}
