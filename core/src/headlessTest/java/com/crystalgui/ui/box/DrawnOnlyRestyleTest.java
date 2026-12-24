package com.crystalgui.ui.box;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/** A restyle that only changes how a box is drawn lays nothing out, and one that can move a box still does. */
public class DrawnOnlyRestyleTest {

    private UIDocument document;
    private UIElement card;
    private UIElement inner;

    @Before
    public void open() {
        document = new UIDocument();
        document.styles().addStylesheet(StyleSheet.parse(".card { width: 100px; height: 40px; border: 2px solid black; }"
                + " .inner { width: 10px; height: 10px; }"
                + " .faded { opacity: 0.5; color: gold; background-color: red; border-color: blue; }"
                + " .moved { transform: translate(30px, 0px); }"
                + " .wide { width: 200px; opacity: 0.7; }"
                + " .pinned { position: fixed; left: 5px; top: 0px; }"));
        card = new UIElement().addClass("card");
        inner = new UIElement().addClass("inner");
        card.append(inner);
        document.append(card);
        document.update(400f, 400f);
    }

    private int passes(Runnable change) {
        int before = document.boxes().layoutPasses();
        change.run();
        document.update(400f, 400f);
        return document.boxes().layoutPasses() - before;
    }

    @Test
    public void coloursAndOpacityLayNothingOut() {
        assertEquals(0, passes(() -> card.addClass("faded")));
        assertEquals(0.5f, card.box().opacity(), 0f);
        assertEquals(0, passes(() -> card.removeClass("faded")));
        assertEquals(1f, card.box().opacity(), 0f);
    }

    @Test
    public void aTransformMovesItAndWhatIsInItWithNoLayout() {
        float before = inner.toLocal(0f, 0f).x();
        assertEquals(0, passes(() -> card.addClass("moved")));
        assertEquals(before - 30f, inner.toLocal(0f, 0f).x(), 0.01f);
    }

    @Test
    public void aSizeStillLaysOut() {
        assertTrue(passes(() -> card.addClass("wide")) > 0);
        assertEquals(200f, card.box().width(), 4.1f);
    }

    /** Skipping an opacity must not lose a size that came before it. */
    @Test
    public void aSizeThenAColourKeepsTheSize() {
        card.addClass("wide");
        document.update(400f, 400f);
        float wide = card.box().width();
        assertEquals(0, passes(() -> card.addClass("faded")));
        assertEquals(wide, card.box().width(), 0f);
        assertTrue(passes(() -> card.removeClass("wide")) > 0);
        assertEquals(100f, card.box().width(), 4.1f);
    }

    /** A transform makes a box what its fixed descendants are placed in, which is a layout matter. */
    @Test
    public void aTransformStillTakesItsFixedDescendants() {
        UIElement push = new UIElement();
        push.addClass("inner");
        document.insertAt(0, push);
        inner.addClass("pinned");
        document.update(400f, 400f);
        float viewport = inner.toLocal(0f, 0f).y();
        card.addClass("moved");
        document.update(400f, 400f);
        assertTrue("placed in the card now, below the one above it", inner.toLocal(0f, 0f).y() < viewport - 5f);
    }
}
