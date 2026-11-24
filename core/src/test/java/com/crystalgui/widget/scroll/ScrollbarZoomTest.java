package com.crystalgui.widget.scroll;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIElement;

import dev.vfyjxf.taffy.style.FlexDirection;

/**
 * A scrollbar is the document's chrome, as a browser's native one: the same thickness on screen at every page zoom
 * (Blink's {@code ScrollbarThemeAura::ScrollbarThickness}, DIPs times the device scale), while the content it scrolls
 * zooms.
 */
public class ScrollbarZoomTest extends UiDocumentTestBase {

    @Test
    public void aScrollbarKeepsItsThicknessWhileTheContentZooms() {
        ScrollerView view = build();
        float bar = deviceWidth(view.verticalScroller());
        float row = deviceWidth(view.children().get(0));
        assertTrue("a vertical bar is showing", bar > 0f);

        document.styles().setZoom(1f, 3f);
        frame();
        view.refreshScrollers();
        frame();

        assertEquals("the bar keeps its device thickness", bar, deviceWidth(view.verticalScroller()), 0.5f);
        assertEquals("the content zooms", 3f * row, deviceWidth(view.children().get(0)), 0.5f);
    }

    private ScrollerView build() {
        ScrollerView view = new ScrollerView();
        view.layout(l -> l.width(120).height(100).flexDirection(FlexDirection.COLUMN));
        for (int i = 0; i < 8; i++) view.append(new UIElement().layout(l -> l.width(100).height(40)));
        UIElement root = new UIElement().layout(l -> l.width(400).height(300));
        root.append(view);
        document.append(root);
        document.styleEngine().addStylesheet(StyleSheet.DEFAULT);
        frame();
        view.refreshScrollers();
        frame();
        return view;
    }

    private static float deviceWidth(UIElement node) {
        Box box = node.box();
        return box == null ? 0f : box.width() * box.zoom();
    }
}
