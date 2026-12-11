package com.crystalgui.style;

import java.util.List;
import com.crystalgui.style.property.StylePropertyRegistry;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.After;
import org.junit.Test;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.style.transition.TransitionEngine;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.dom.ViewTransition;

/** CSS view transitions with nothing painting: what moves, what the temporary elements are, and that they go. */
public class ViewTransitionTest {

    private long now = 1_000_000_000L;
    private final UIDocument document = new UIDocument();
    private UIElement card;

    private void lay(String css) {
        TransitionEngine.timeSource(() -> now);
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        document.styles().addStylesheet(StyleSheet.parse(
                ".card { width: 40px; height: 20px; align-self: flex-start; view-transition-name: card; } " + css));
        card = new UIElement().addClass("card");
        document.append(card);
        frame(0);
    }

    private void frame(long millis) {
        now += millis * 1_000_000L;
        document.frame(millis / 1000f, 300f, 200f);
    }

    /** Where the card is drawn, across. */
    private float shownX() {
        return card.box().localToWorld().m30();
    }

    @After
    public void restoreClock() {
        TransitionEngine.timeSource(System::nanoTime);
    }

    @Test
    public void aNamedElementSlidesFromWhereItWas() {
        lay("::view-transition-group(card) { animation-duration: 1s; animation-timing-function: linear; }");
        ViewTransition transition = document.startViewTransition(
                () -> card.getStyle().getLayoutGroup().marginLeft(100f));
        for (int i = 0; i < 3; i++) frame(1);
        assertEquals("still where it was on the frame of the update", 0f, shownX(), 1f);
        assertEquals("the old picture fades over the group's time", List.of("1s"), ((UIElement) document
                .querySelector("view-transition-old._vt-card")).computedStyle().get(StylePropertyRegistry.ANIMATION_DURATION));
        frame(500);
        assertEquals(50f, shownX(), 3f);
        frame(600);
        frame(1);
        assertEquals(100f, shownX(), 0.5f);
        assertEquals(true, transition.isFinished());
        assertNull(document.viewTransition());
        assertNull(document.querySelector("view-transition-group"));
    }

    private int tint() {
        return card.computedStyle().get(StylePropertyRegistry.BACKGROUND_COLOR);
    }

    @Test
    public void theDocumentMatchesActiveViewTransitionAndItsTypesWhileOneRuns() {
        lay(":root:active-view-transition .card { background-color: #ff0000; }"
                + " :root:active-view-transition-type(back, forwards) .card { background-color: #00ff00; }");
        document.startViewTransition(() -> { });
        frame(1);
        assertEquals(0xFFFF0000, tint());
        document.startViewTransition(() -> { }, "forwards");
        frame(1);
        assertEquals(0xFF00FF00, tint());
        document.viewTransition().skipTransition();
        frame(1);
        assertEquals(0, tint());
    }

    @Test
    public void matchElementFollowsAnElementWithNoNameOfItsOwn() {
        lay(".card { view-transition-name: match-element; }");
        document.startViewTransition(() -> card.getStyle().getLayoutGroup().marginLeft(100f));
        for (int i = 0; i < 3; i++) frame(1);
        assertEquals("still where it was on the frame of the update", 0f, shownX(), 1f);
    }

    @Test
    public void aSkippedTransitionStillUpdates() {
        lay("");
        document.startViewTransition(() -> card.getStyle().getLayoutGroup().marginLeft(100f)).skipTransition();
        frame(1);
        assertEquals(100f, shownX(), 0.5f);
    }
}
