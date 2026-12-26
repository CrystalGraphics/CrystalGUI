package com.crystalgui.style;

import static org.junit.Assert.assertEquals;

import java.util.List;

import org.junit.Test;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/** One time a frame, the document's own: its pause and playback rate, and a test's clock for it alone. */
public class DocumentTimelineTest {

    private long now = 1_000_000_000L;

    private UIDocument document(String css) {
        UIDocument document = new UIDocument();
        document.timeline().virtualClock(() -> now);
        document.styles().addStylesheet(StyleSheet.parse(
                ".card { height: 5px; width: 20px; align-self: flex-start; transition: width 1s linear; } "
                        + ".card.wide { width: 120px; } " + css));
        return document;
    }

    private static UIElement card(UIDocument document) {
        UIElement card = new UIElement().addClass("card");
        document.append(card);
        document.update(400f, 400f);
        return card;
    }

    private void at(double seconds, UIDocument... documents) {
        now = 1_000_000_000L + (long) (seconds * 1e9);
        for (UIDocument each : documents) each.update(400f, 400f);
    }

    private static Animation grow(UIElement card) {
        return card.animate(List.of(Keyframe.at(0).set("height", "10px"), Keyframe.at(1).set("height", "30px")),
                EffectTiming.of(1000));
    }

    @Test
    public void twoAnimationsStartedInOneFrameShareTheirStartTime() {
        UIDocument document = document("");
        UIElement a = card(document), b = card(document);
        Animation first = grow(a);
        now += 3_000_000L;   // the wall moves on between the two calls; the document's frame does not
        Animation second = grow(b);
        assertEquals(first.startTime(), second.startTime());
    }

    @Test
    public void pausingTheDocumentHoldsEveryMotion() {
        UIDocument document = document("");
        UIElement card = card(document);
        card.addClass("wide");
        at(0, document);
        at(0.5, document);
        assertEquals(70f, card.box().width(), 1f);
        document.timeline().pause();
        at(2, document);
        assertEquals("held where the pause found it", 70f, card.box().width(), 1f);
        document.timeline().play();
        at(2.25, document);
        assertEquals("and on from there", 95f, card.box().width(), 1f);
    }

    @Test
    public void aSlowerPlaybackRateSlowsEveryMotion() {
        UIDocument document = document("");
        UIElement card = card(document);
        document.timeline().playbackRate(0.5);
        card.addClass("wide");
        at(0, document);
        at(1, document);
        assertEquals("a second of the frame clock is half of one here", 70f, card.box().width(), 1f);
    }

    @Test
    public void eachDocumentKeepsItsOwnTime() {
        UIDocument slow = document(""), fast = document("");
        UIElement slowCard = card(slow), fastCard = card(fast);
        slow.timeline().playbackRate(0.25);
        slowCard.addClass("wide");
        fastCard.addClass("wide");
        at(0, slow, fast);
        at(0.5, slow, fast);
        assertEquals(70f, fastCard.box().width(), 1f);
        assertEquals(32.5f, slowCard.box().width(), 1f);
    }
}
