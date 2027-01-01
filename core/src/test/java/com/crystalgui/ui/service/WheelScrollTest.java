package com.crystalgui.ui.service;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;
import org.junit.Test;

public class WheelScrollTest extends UiDocumentTestBase {

    private static final String CSS = ".page { overflow: auto; width: 200px; height: 200px; }"
            + " .auto { overflow: auto; height: 100px; } .hidden { overflow: hidden; height: 100px; }"
            + " .row { height: 50px; flex-shrink: 0; }";

    /* A box of ten rows at the top of a page that scrolls too */
    private UIElement[] page(String kind) {
        document.styles().addStylesheet(StyleSheet.parse(CSS));
        UIElement page = new UIElement().addClass("page"), inner = new UIElement().addClass(kind);
        for (int i = 0; i < 10; i++) inner.append(new UIElement().addClass("row"));
        inner.layout(l -> l.flexShrink(0));
        page.append(inner);
        for (int i = 0; i < 10; i++) page.append(new UIElement().addClass("row"));
        document.append(page);
        for (int i = 0; i < 2; i++) document.frame(0.02f, 800, 600);
        return new UIElement[] {page, inner};
    }

    private void wheel() {
        document.input().consumeMouseEvent(new CgSystemInput.Mouse.Event(20, 20, 0, 0, -1, false, 1f, -1L));
        document.frame(0.02f, 800, 600);
    }

    /* Where each is gliding to: the glide itself runs on the wall clock */
    private static float aim(UIElement element) {
        return element.scrolled() ? element.scrollState().aimTop() : element.scrollTop();
    }

    @Test
    public void anOverflowAutoBoxTakesItAndKeepsItFromThePage() {
        UIElement[] at = page("auto");
        wheel();
        assertTrue("the box: " + aim(at[1]), aim(at[1]) > 0);
        assertEquals("the page", 0f, aim(at[0]), 0f);
    }

    @Test
    public void anOverflowHiddenBoxLetsItThrough() {
        UIElement[] at = page("hidden");
        wheel();
        assertEquals("the box", 0f, aim(at[1]), 0f);
        assertTrue("the page: " + aim(at[0]), aim(at[0]) > 0);
    }
}
