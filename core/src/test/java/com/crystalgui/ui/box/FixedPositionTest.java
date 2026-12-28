package com.crystalgui.ui.box;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;

import org.junit.Test;

import com.crystalgui.style.CssDefaults;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.UIElement;

/** {@code position: fixed}: against the screen, whatever scrolls or clips around it. */
public class FixedPositionTest extends UiDocumentTestBase {

    private UIElement panel, view, toast;

    /** A 100px scrolling view inside a panel at 50,40, with a toast inside the view. */
    private void build(String css) {
        document.styles().addStylesheet(StyleSheet.parse(".panel { position: absolute; left: 50px; top: 40px;"
                + " width: 200px; height: 150px; } .view { width: 100px; height: 100px; overflow: hidden;"
                + " scroll-behavior: auto; flex-direction: column; } .tall { height: 400px; flex-shrink: 0; }"
                + " .toast { position: fixed; left: 300px; top: 10px; width: 50%; height: 20px; } " + css));
        panel = new UIElement().addClass("panel");
        view = new UIElement().addClass("view");
        toast = new UIElement().addClass("toast");
        view.append(new UIElement().addClass("tall"));
        view.append(toast);
        panel.append(view);
        document.append(panel);
        frame();
    }

    private void assertAt(float x, float y) {
        document.boxes().composeIfDirty();
        assertEquals(x, toast.box().worldX(), 0.5f);
        assertEquals(y, toast.box().worldY(), 0.5f);
    }

    @Test
    public void itIsPlacedOnTheScreenAndNeverScrolls() {
        build("");
        assertAt(300f, 10f);
        assertEquals(document.box().width() / 2f, toast.box().width(), 0.5f);   // half the screen, not half the view
        view.scrollTo(0f, 100f);
        frame();
        assertAt(300f, 10f);
    }

    @Test
    public void itIsHitOutsideWhatClipsIt() {
        build("");
        assertSame(toast.box(), document.boxes().hitTest(305f, 15f));
    }

    @Test
    public void itTakesNoRoomInTheScroll() {
        build(".toast { top: 900px; }");
        assertEquals(300f, view.box().maxScrollTop(), 0.5f);
    }

    @Test
    public void aTransformedAncestorHoldsIt() {
        build(".panel { transform: translate(0px, 0px); }");
        assertAt(350f, 50f);
        assertEquals(100f, toast.box().width(), 0.5f);                          // half the panel
    }

    @Test
    public void itsStaticPlaceInsideAHeldAbsoluteBoxIsCountedOnce() {
        document.styles().addStylesheet(StyleSheet.parse(".rel { position: relative; margin-left: 50px; }"
                + " .mid { margin-left: 20px; } .abs { position: absolute; width: 100px; height: 50px; padding-left: 5px; }"
                + " .fix { position: fixed; width: 10px; height: 10px; }"));
        UIElement rel = new UIElement().addClass("rel"), mid = new UIElement().addClass("mid");
        UIElement abs = new UIElement().addClass("abs");
        toast = new UIElement().addClass("fix");
        abs.append(toast);
        mid.append(abs);
        rel.append(mid);
        rel.set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        document.append(rel);
        frame();
        assertAt(75f, 0f);
    }

    @Test
    public void becomingFixedAndBack() {
        build(".plain { position: absolute; }");
        toast.addClass("plain");
        frame();
        assertAt(350f, 50f);
        toast.removeClass("plain");
        frame();
        assertAt(300f, 10f);
        panel.addClass("held");
        document.styles().addStylesheet(StyleSheet.parse(".held { filter: blur(1px); }"));
        frame();
        assertAt(350f, 50f);
    }
}
