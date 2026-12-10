package com.crystalgui.ui.box;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/** {@code overflow-anchor}: what is on screen stays put when something above it changes size. */
public class ScrollAnchoringTest extends UiDocumentTestBase {

    private UIElement view;

    /** Ten 20px rows in a 60px view, scrolled to the sixth. */
    private void build(String css) {
        document.styles().addStylesheet(StyleSheet.parse(".view { width: 100px; height: 60px; flex-direction: column;"
                + " overflow: hidden; scroll-behavior: auto; } .row { height: 20px; width: 100px; }"
                + " .tall { height: 50px; } " + css));
        view = new UIElement().addClass("view");
        for (int i = 0; i < 10; i++) view.append(new UIElement().addClass("row"));
        document.append(view);
        frame();
        view.scrollTo(0f, 100f);
        frame();
    }

    @Test
    public void growthAboveIsScrolledAway() {
        build("");
        view.composedChildren().get(0).addClass("tall");
        frame();
        assertEquals(130f, view.scrollTop(), 0.5f);
    }

    @Test
    public void movingTheAnchorItselfIsNotUndone() {
        build(".pushed { margin-top: 10px; }");
        view.composedChildren().get(5).addClass("pushed");     // the first row in view
        frame();
        assertEquals(100f, view.scrollTop(), 0.5f);
    }

    @Test
    public void rowsAddedAboveKeepTheViewStill() {
        build("");
        view.insertAt(0, new UIElement().addClass("row"));
        frame();
        assertEquals(120f, view.scrollTop(), 0.5f);
    }

    @Test
    public void noneLeavesTheOffsetAlone() {
        build(".view { overflow-anchor: none; }");
        view.insertAt(0, new UIElement().addClass("row"));
        frame();
        assertEquals(100f, view.scrollTop(), 0.5f);
    }

    @Test
    public void atTheTopNewRowsAreSeen() {
        build("");
        view.scrollTo(0f, 0f);
        frame();
        view.insertAt(0, new UIElement().addClass("row"));
        frame();
        assertEquals(0f, view.scrollTop(), 0.5f);
    }
}
