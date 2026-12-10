package com.crystalgui.ui.box;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/** {@code position: sticky}: a heading that stays at the top while its own section is in view. */
public class StickyTest extends UiDocumentTestBase {

    private UIElement view, heading, second;

    /** Two sections of a 20px heading and 100px of rows, in an 80px view. */
    private void build(String css) {
        document.styles().addStylesheet(StyleSheet.parse(".view { width: 100px; height: 80px; flex-direction: column;"
                + " overflow: hidden; scroll-behavior: auto; overflow-anchor: none; }"
                + " .section { flex-direction: column; width: 100px; }"
                + " .heading { position: sticky; top: 0; height: 20px; } .rows { height: 100px; } " + css));
        view = new UIElement().addClass("view");
        for (int i = 0; i < 2; i++) {
            UIElement section = new UIElement().addClass("section");
            UIElement title = new UIElement().addClass("heading");
            section.append(title);
            section.append(new UIElement().addClass("rows"));
            view.append(section);
            if (i == 0) heading = title;
            else second = title;
        }
        document.append(view);
        frame();
    }

    private float top(UIElement element) {
        document.boxes().composeIfDirty();
        return Box.originIn(element.box(), view.box()).y;
    }

    @Test
    public void itStaysAtTheTopUntilItsSectionEnds() {
        build("");
        view.scrollTo(0f, 50f);
        assertEquals(0f, top(heading), 0.5f);
        view.scrollTo(0f, 110f);                        // 10px of the first section is left, less than the heading
        assertEquals(-10f, top(heading), 0.5f);
        assertEquals(10f, top(second), 0.5f);
        view.scrollTo(0f, 0f);
        assertEquals(0f, top(heading), 0.5f);
    }

    @Test
    public void aBottomInsetHoldsItAtTheBottom() {
        build(".section { flex-direction: column-reverse; } .heading { top: auto; bottom: 5px; }");
        assertEquals(55f, top(heading), 0.5f);          // laid out at 100, held to 80 - 20 - 5
        assertEquals(120f, top(second), 0.5f);          // pulled up to where its section starts, and no further
    }

    @Test
    public void itDoesNotMoveWithoutAnInset() {
        build(".heading { top: auto; }");
        view.scrollTo(0f, 50f);
        assertEquals(-50f, top(heading), 0.5f);
    }
}
