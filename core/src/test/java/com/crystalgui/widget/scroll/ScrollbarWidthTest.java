package com.crystalgui.widget.scroll;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/** {@code scrollbar-width}: bars as usual, narrow, or none, the view scrolling either way. */
public class ScrollbarWidthTest extends UiDocumentTestBase {

    @Test
    public void thinNarrowsTheBarAndNoneHidesIt() {
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        document.styles().addStylesheet(StyleSheet.parse("scrollerview { width: 200px; height: 100px; scroll-behavior: auto; }"
                + " .thin { scrollbar-width: thin; } .none { scrollbar-width: none; } .tall { height: 500px; width: 50px; }"));
        ScrollerView view = new ScrollerView();
        view.append(new UIElement().addClass("tall"));
        document.append(view);
        for (int i = 0; i < 3; i++) frame();
        assertNotNull(view.verticalScroller().box());
        float usual = view.verticalScroller().box().width();
        view.addClass("thin");
        for (int i = 0; i < 3; i++) frame();
        assertEquals(6f, view.verticalScroller().box().width(), 0.5f);
        view.removeClass("thin");
        for (int i = 0; i < 3; i++) frame();
        assertEquals(usual, view.verticalScroller().box().width(), 0.5f);
        view.addClass("none");
        for (int i = 0; i < 3; i++) frame();
        assertNull(view.verticalScroller().box());
        view.setScroll(0f, 40f);
        frame();
        assertEquals(40f, view.scrollTop(), 0.5f);
    }

    /** {@code scrollbar-color} paints the thumb, then the track, and {@code auto} gives the theme's back. */
    @Test
    public void theBarsTakeTheirColours() {
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        document.styles().addStylesheet(StyleSheet.parse("scrollerview { width: 200px; height: 100px; }"
                + " .gold { scrollbar-color: #ffd700 #102030; } .tall { height: 500px; width: 50px; }"));
        ScrollerView view = new ScrollerView();
        view.append(new UIElement().addClass("tall"));
        document.append(view);
        for (int i = 0; i < 3; i++) frame();
        int usual = view.verticalScroller().thumb().computedStyle().get(StylePropertyRegistry.BACKGROUND_COLOR);
        view.addClass("gold");
        for (int i = 0; i < 4; i++) frame();
        assertEquals(0xFFFFD700, (int) view.verticalScroller().thumb().computedStyle().get(StylePropertyRegistry.BACKGROUND_COLOR));
        assertEquals(0xFF102030, (int) view.verticalScroller().track().computedStyle().get(StylePropertyRegistry.BACKGROUND_COLOR));
        view.removeClass("gold");
        for (int i = 0; i < 4; i++) frame();
        assertEquals(usual, (int) view.verticalScroller().thumb().computedStyle().get(StylePropertyRegistry.BACKGROUND_COLOR));
    }
}
