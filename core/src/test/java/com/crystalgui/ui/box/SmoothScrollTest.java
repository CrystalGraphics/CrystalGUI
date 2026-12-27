package com.crystalgui.ui.box;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;
import org.junit.Test;

/**
 * A smooth scroll eases in and out, and a notch that arrives before it lands sends it on at the speed it had: a wheel
 * spun notch after notch scrolls without stopping between them, as Chromium's does.
 */
public class SmoothScrollTest extends UiDocumentTestBase {

    private UIElement list() {
        document.styles().addStylesheet(StyleSheet.parse(".list { width: 100px; height: 100px; overflow: hidden;"
                + " scroll-behavior: smooth; scroll-duration: 0.3s; } .row { width: 100px; height: 3000px; }"));
        UIElement list = new UIElement().addClass("list");
        list.append(new UIElement().addClass("row"));
        document.append(list);
        frame();
        return list;
    }

    @Test
    public void aWheelSpunNotchAfterNotchNeverStalls() {
        UIElement list = list();
        float last = list.scrollTop(), before = 0;
        for (int notch = 0; notch < 10; notch++) {
            list.scrollBy(0, 100);
            for (int f = 0; f < 4; f++) {
                frame();
                float step = list.scrollTop() - last;
                last = list.scrollTop();
                // Started again from rest at each notch, an ease-in-out would all but stop on the frame after it
                if (notch > 0 && f == 0) {
                    assertTrue("notch " + notch + " slowed it from " + before + " to " + step + " px a frame",
                            step >= 0.9f * before);
                }
                before = step;
            }
        }
        assertTrue("it got going: " + before, before > 20);
    }

    @Test
    public void theNotchesAddUpToWhereItLands() {
        UIElement list = list();
        for (int notch = 0; notch < 10; notch++) {
            list.scrollBy(0, 100);
            frame();
        }
        for (int f = 0; f < 40; f++) frame();
        assertEquals(1000f, list.scrollTop(), 0.5f);
    }

    @Test
    public void somethingElseScrollingItTakesOver() {
        UIElement list = list();
        list.scrollBy(0, 300);
        frame();
        frame();
        list.box().setScroll(0f, 40f);     // a thumb dragged, say
        for (int f = 0; f < 40; f++) frame();
        assertEquals("the smooth scroll gave way", 40f, list.scrollTop(), 0f);
    }

    /** Far behind the wheel it hurries, and it never runs past the end to come back. */
    @Test
    public void aLongWayBehindItTakesHalfTheTime() {
        UIElement list = list();
        list.scrollBy(0, 1000);
        float last = 0f;
        for (int f = 0; f < 11; f++) {
            frame();
            assertTrue("it went back from " + last + " to " + list.scrollTop(), list.scrollTop() >= last);
            last = list.scrollTop();
        }
        assertEquals("in 0.15 s of its 0.3", 1000f, last, 0.5f);
    }
}
