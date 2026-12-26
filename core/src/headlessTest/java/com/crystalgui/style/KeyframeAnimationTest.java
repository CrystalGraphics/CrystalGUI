package com.crystalgui.style;

import static org.junit.Assert.assertEquals;

import java.util.ArrayList;
import java.util.List;

import dev.vfyjxf.taffy.style.TaffyDisplay;
import org.junit.Test;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/** {@code @keyframes} and {@code animation}, on a clock the test moves. */
public class KeyframeAnimationTest {

    private long now = 1_000_000_000L;
    private UIDocument document;
    private UIElement card;
    private final List<String> events = new ArrayList<>();

    private void play(String css) {
        document = new UIDocument();
        document.timeline().virtualClock(() -> now);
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

    /** A keyframe's value names a variable: it resolves on the element it plays on, as any declaration's does. */
    @Test
    public void aKeyframeReadsTheElementsVariables() {
        play(".card { --wide: 50px; animation: wide 2s linear; } @keyframes wide { from { width: 10px; } to { width: var(--wide); } }");
        assertEquals(10f, at(0), 0.5f);
        assertEquals("halfway to the variable's 50px", 30f, at(1), 0.5f);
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

    /** css-animations: display none ends an element's animations, and showing it again starts them from the beginning. */
    @Test
    public void itStartsAgainWhenShownAgain() {
        play(".card { animation: grow 2s linear; } .card.gone { display: none; }");
        assertEquals(20f, at(1), 0.5f);
        at(3);
        card.addClass("gone");
        hiddenAt(4);
        card.removeClass("gone");
        assertEquals(10f, at(5), 0.5f);
        assertEquals(20f, at(6), 0.5f);
        assertEquals(20f, at(8), 0.5f);
        assertEquals(List.of("grow START", "grow END", "grow START", "grow END"), events);
    }

    /** The same for one that is hidden by what it is inside. */
    @Test
    public void itStartsAgainWhenItsContainerIsShownAgain() {
        play(".card { animation: grow 2s linear infinite; } .gone { display: none; }");
        UIElement holder = new UIElement();
        card.removeSelf();
        holder.append(card);
        document.append(holder);
        assertEquals(10f, at(1), 0.5f);
        assertEquals(20f, at(2), 0.5f);
        holder.addClass("gone");
        hiddenAt(2.5);
        holder.removeClass("gone");
        assertEquals("from the beginning, not where it left off", 10f, at(3.7), 0.5f);
    }

    /** One that keeps its element displayed plays as the element is hidden, then lets it go. */
    @Test
    public void oneThatMovesDisplayPlaysOnTheWayOut() {
        play(".card.gone { display: none; animation: leave 2s linear; }"
                + " @keyframes leave { from { display: flex; width: 20px; } to { display: flex; width: 40px; } }");
        card.addClass("gone");
        hiddenAt(1);
        assertEquals("still shown halfway", 30f, at(2), 0.5f);
        hiddenAt(3.5);
        assertEquals(TaffyDisplay.NONE, card.getStyle().getComputed(LayoutProperties.DISPLAY));
        assertEquals(List.of("leave START", "leave END"), events);
    }

    /** As {@link #at}, for a moment when the card has no box. */
    private void hiddenAt(double seconds) {
        now = 1_000_000_000L + (long) (seconds * 1e9);
        document.update(200f, 200f);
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

    /** Saving a stylesheet while it plays: each edit shows on the animation that is already running. */
    @Test
    public void anEditedStylesheetReachesARunningAnimation() {
        String frames = "@keyframes slide { from { width: 0px; } to { width: 100px; } }";
        StyleSheet sheet = StyleSheet.parse(frames + " .card { animation: slide 4s infinite; }");
        play("");
        document.styles().addStylesheet(sheet);
        at(0);
        assertEquals("ease", 80.2f, at(2), 0.5f);
        StyleSheet linear = StyleSheet.parse(frames + " .card { animation: slide 4s linear infinite; }");
        document.styles().replaceStylesheet(sheet, linear);
        at(2);
        assertEquals("its timing function alone", 50f, at(2), 0.5f);
        StyleSheet further = StyleSheet.parse(frames.replace("100px", "60px") + " .card { animation: slide 4s linear infinite; }");
        document.styles().replaceStylesheet(linear, further);
        at(2);
        assertEquals("its keyframes alone", 30f, at(2), 0.5f);
        StyleSheet misspelled = StyleSheet.parse(frames.replace("slide", "glide") + " .card { animation: slide 4s linear infinite; }");
        document.styles().replaceStylesheet(further, misspelled);
        at(2);
        assertEquals("no keyframes of that name", 20f, at(2), 0.5f);
        document.styles().replaceStylesheet(misspelled, linear);
        at(2);
        assertEquals("the name put right", 50f, at(4), 0.5f);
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

    /** What the log names when no {@code @keyframes} has an animation's name. */
    @Test
    public void aMisspelledNameIsPlacedInItsStylesheet() {
        play("\n.card { animation: rse 1s; }");
        String place = document.styles().placeOfAnimation(card, "rse");
        assertEquals(true, place.contains(".card { animation }"));
        assertEquals(null, document.styles().placeOfAnimation(card, "rise"));
    }
}
