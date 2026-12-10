package com.crystalgui.style;

import static org.junit.Assert.assertEquals;

import java.util.ArrayList;
import java.util.List;

import org.junit.After;
import org.junit.Test;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.style.transition.TransitionEngine;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/** {@code @keyframes} and {@code animation}, on a clock the test moves. */
public class KeyframeAnimationTest {

    private long now = 1_000_000_000L;
    private UIDocument document;
    private UIElement card;
    private final List<String> events = new ArrayList<>();

    private void play(String css) {
        TransitionEngine.timeSource(() -> now);
        document = new UIDocument();
        document.styles().addStylesheet(StyleSheet.parse(
                "@keyframes grow { from { width: 10px; } to { width: 30px; } }"
                        + " @keyframes mid { 50% { width: 50px; } }"
                        + " .card { height: 5px; width: 20px; align-self: flex-start; } " + css));
        card = new UIElement().addClass("card");
        card.onAnimation.connect(event -> events.add(event.name() + " " + event.phase()));
        document.append(card);
        document.update(200f, 200f);
    }

    private float at(double seconds) {
        now = 1_000_000_000L + (long) (seconds * 1e9);
        document.update(200f, 200f);
        return card.box().width();
    }

    @After
    public void restoreClock() {
        TransitionEngine.timeSource(System::nanoTime);
    }

    @Test
    public void itPlaysThenReturnsToTheCascade() {
        play(".card { animation: grow 2s linear; }");
        assertEquals(10f, at(0), 0.5f);
        assertEquals(20f, at(1), 0.5f);
        assertEquals(25f, at(1.5), 0.5f);
        assertEquals(20f, at(2.5), 0.5f);
        assertEquals(List.of("grow START", "grow END"), events);
    }

    @Test
    public void forwardsKeepsTheEndAndADelayWithBackwardsShowsTheStart() {
        play(".card { animation: grow 1s linear 1s both; }");
        assertEquals(10f, at(0.5), 0.5f);
        assertEquals(20f, at(1.5), 0.5f);
        assertEquals(30f, at(5), 0.5f);
    }

    @Test
    public void itLoopsAlternatesAndPauses() {
        play(".card { animation: grow 1s linear infinite alternate; } .card.stop { animation-play-state: paused; }");
        assertEquals(15f, at(0.25), 0.5f);
        assertEquals("back down on the second pass", 25f, at(1.25), 0.5f);
        card.addClass("stop");
        at(1.25);
        assertEquals("paused where it was", 25f, at(1.9), 0.5f);
        card.removeClass("stop");
        at(1.9);
        assertEquals(15f, at(2.4), 0.5f);
        assertEquals(List.of("grow START", "grow ITERATION"), events.subList(0, 2));
    }

    @Test
    public void aFrameLeftOutIsTheCascadesAndRemovingTheNameStops() {
        play(".card.on { animation: mid 2s linear; }");
        card.addClass("on");
        at(0);
        assertEquals(35f, at(0.5), 0.5f);
        assertEquals(50f, at(1), 0.5f);
        card.removeClass("on");
        assertEquals(20f, at(1.2), 0.5f);
    }
}
