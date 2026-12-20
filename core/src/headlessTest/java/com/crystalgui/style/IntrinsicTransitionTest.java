package com.crystalgui.style;

import static org.junit.Assert.assertEquals;

import org.junit.After;
import org.junit.Test;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.style.transition.TransitionEngine;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/** {@code interpolate-size: allow-keywords}: a size transitions to and from the keyword's size. */
public class IntrinsicTransitionTest {

    private long now = 1_000_000_000L;
    private UIDocument document;
    private UIElement card;

    private void play(String css) {
        TransitionEngine.timeSource(() -> now);
        document = new UIDocument();
        document.styles().addStylesheet(StyleSheet.parse(
                ".card { height: 5px; width: 20px; align-self: flex-start; transition: height 1s linear; } "
                        + ".kid { height: 40px; width: 10px; } " + css));
        card = new UIElement().addClass("card");
        card.append(new UIElement().addClass("kid"));
        document.append(card);
        document.update(200f, 200f);
    }

    private float at(double seconds) {
        now = 1_000_000_000L + (long) (seconds * 1e9);
        document.update(200f, 200f);
        return card.box().height();
    }

    @After
    public void restoreClock() {
        TransitionEngine.timeSource(System::nanoTime);
    }

    @Test
    public void aSizeGrowsToWhatAutoComesTo() {
        play(".card { interpolate-size: allow-keywords; } .card.open { height: auto; }");
        card.addClass("open");
        at(0);
        assertEquals("still at its start while auto is measured", 5f, at(0), 0.5f);
        assertEquals(22.5f, at(0.5), 1f);
        assertEquals("auto, once it is done", 40f, at(1.2), 0.5f);
    }

    @Test
    public void aSizeShrinksFromWhatAutoWas() {
        play(".card { interpolate-size: allow-keywords; height: auto; } .card.shut { height: 0px; }");
        assertEquals(40f, at(0), 0.5f);
        card.addClass("shut");
        at(0);
        assertEquals(20f, at(0.5), 1f);
        assertEquals(0f, at(1.2), 0.5f);
    }

    @Test
    public void withoutAllowKeywordsAutoSnaps() {
        play(".card.open { height: auto; }");
        card.addClass("open");
        at(0);
        assertEquals(40f, at(0.2), 0.5f);
    }
}
