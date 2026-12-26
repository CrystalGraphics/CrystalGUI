package com.crystalgui.widget.text;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;

/** {@code line-clamp} shows that many lines of a wrapped text, and no more. */
public class LineClampTest extends UiDocumentTestBase {

    @Test
    public void aClampedTextIsThatManyLinesTall() {
        document.styles().addStylesheet(StyleSheet.parse("text { width: 120px; font-size: 20px; line-height: 2; }"
                + " .two { line-clamp: 2; } .three { -webkit-line-clamp: 3; }"));
        UIText text = new UIText("Feed the wolves at the frozen lake before the long night falls on the valley");
        document.append(text);
        frame();
        float all = text.box().height();
        assertTrue("the test needs more than three lines", all > 130f);
        text.addClass("two");
        frame();
        assertEquals(80f, text.box().height(), 0.5f);
        text.removeClass("two");
        text.addClass("three");
        frame();
        assertEquals(120f, text.box().height(), 0.5f);
        text.removeClass("three");
        frame();
        assertEquals(all, text.box().height(), 0.5f);
    }

    /** A last line that is full gives up only the letters the ellipsis needs, never the whole line. */
    @Test
    public void aFullLastLineKeepsMostOfItsText() {
        document.styles().addStylesheet(StyleSheet.parse("text { font-size: 20px; line-height: 2; line-clamp: 1; }"));
        UIText text = new UIText("wolveswolveswolveswolves howl");
        document.append(text);
        frame();
        float whole = text.box().width();
        document.styles().addStylesheet(StyleSheet.parse("text { width: " + (int) (whole * 0.6f) + "px; }"));
        frame();
        assertTrue("letters before the ellipsis", text.offsetAt(whole * 0.3f, 20f) >= 8);
    }
}
