package com.crystalgui.style;

import static org.junit.Assert.assertEquals;

import java.util.ArrayList;
import java.util.List;

import org.junit.After;
import org.junit.Test;

import com.crystalgui.style.animation.AnimationPhase;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.style.transition.TransitionEngine;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/** {@code animationcancel} and the four transition events, on a clock the test moves. */
public class AnimationEventsTest {

    private long now = 1_000_000_000L;
    private UIDocument document;
    private UIElement card;
    private final List<String> events = new ArrayList<>();

    private void play(String css) {
        TransitionEngine.timeSource(() -> now);
        document = new UIDocument();
        document.styles().addStylesheet(StyleSheet.parse(
                "@keyframes grow { from { width: 10px; } to { width: 30px; } }"
                        + " .card { height: 5px; width: 20px; align-self: flex-start; } " + css));
        card = new UIElement().addClass("card");
        card.onAnimation.connect(event -> events.add("animation " + event.name() + " " + event.phase()));
        card.onTransition.connect(event -> events.add("transition " + event.property() + " " + event.phase()));
        document.append(card);
        document.update(200f, 200f);
    }

    private void at(double seconds) {
        now = 1_000_000_000L + (long) (seconds * 1e9);
        document.update(200f, 200f);
    }

    @After
    public void restoreClock() {
        TransitionEngine.timeSource(System::nanoTime);
    }

    @Test
    public void takingAnAnimationAwayWhileItRunsCancelsIt() {
        play(".card.on { animation: grow 2s linear; }");
        card.addClass("on");
        at(0);
        at(1);
        card.removeClass("on");
        at(1.1);
        assertEquals(List.of("animation grow START", "animation grow CANCEL"), events);
    }

    @Test
    public void aFinishedAnimationIsNotCancelled() {
        play(".card.on { animation: grow 1s linear forwards; }");
        card.addClass("on");
        at(0);
        at(2);
        card.removeClass("on");
        at(2.1);
        assertEquals(List.of("animation grow START", "animation grow END"), events);
    }

    @Test
    public void aTransitionRunsStartsAndEnds() {
        play(".card { transition: width 1s linear 0.5s; } .card.on { width: 40px; }");
        card.addClass("on");
        at(0);
        assertEquals("created, its delay still running", List.of("transition width RUN"), events);
        at(0.6);
        at(1.6);
        assertEquals(List.of("transition width RUN", "transition width START", "transition width END"), events);
    }

    @Test
    public void aTransitionTurnedAroundIsCancelledAndRunsAgain() {
        play(".card { transition: width 1s linear; } .card.on { width: 40px; }");
        card.addClass("on");
        at(0);
        at(0.5);
        card.removeClass("on");
        at(0.6);
        assertEquals(List.of("transition width RUN", "transition width START", "transition width CANCEL",
                "transition width RUN", "transition width START"), events);
    }

    @Test
    public void anElementCanRemoveItselfWhenItsAnimationEnds() {
        play(".card { animation: grow 1s linear; } .other { animation: grow 3s linear; }");
        UIElement other = new UIElement().addClass("other");
        document.append(other);
        card.onAnimation.connect(event -> {
            if (event.phase() == AnimationPhase.END) card.removeSelf();
        });
        at(0);
        at(1.5);
        at(2);
        assertEquals(null, card.parent());
        assertEquals("the other element still animates", 23.3f, other.box().width(), 0.5f);
    }

    @Test
    public void theEndWaitsOutAnimationDelayEnd() {
        play(".card { animation: grow 1s linear forwards; animation-delay-end: 1s; }");
        at(0);
        at(1.5);
        assertEquals("the last frame is held through it", 30f, card.box().width(), 0.5f);
        assertEquals(List.of("animation grow START"), events);
        at(2.1);
        assertEquals(List.of("animation grow START", "animation grow END"), events);
    }

    @Test
    public void theAnimationShorthandResetsDelayEnd() {
        play(".card { animation-delay-end: 1s; } .card { animation: grow 1s; }");
        assertEquals(List.of("0s"), card.getStyle().getComputed(StylePropertyRegistry.ANIMATION_DELAY_END));
    }

    @Test
    public void aDiscretePropertyOnlyTransitionsWithAllowDiscrete() {
        play(".card { transition: display 1s linear; } .card.off { display: none; }");
        card.addClass("off");
        at(0);
        at(0.2);
        assertEquals("normal: it changed at once", null, card.box());
        card.removeClass("off");
        at(0.3);
        play(".card { transition: display 1s linear allow-discrete; } .card.off { display: none; }");
        card.addClass("off");
        at(0);
        at(0.2);
        assertEquals("allow-discrete: hiding waits for the end", 20f, card.box().width(), 0.5f);
        at(1.1);
        assertEquals(null, card.box());
    }

    @Test
    public void transitionBehaviorLaysOverTheShorthand() {
        play(".card { transition: display 1s linear; transition-behavior: allow-discrete; } .card.off { display: none; }");
        card.addClass("off");
        at(0);
        at(0.2);
        assertEquals(20f, card.box().width(), 0.5f);
    }
}
