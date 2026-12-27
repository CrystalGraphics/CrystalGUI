package com.crystalgui.style;

import static org.junit.Assert.assertEquals;

import java.util.Arrays;

import org.junit.Test;

import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/** {@code interpolate-size: allow-keywords}: a size transitions to and from the keyword's size. */
public class IntrinsicTransitionTest {

    private long now = 1_000_000_000L;
    private UIDocument document;
    private UIElement card;

    private void play(String css) {
        document = new UIDocument();
        document.timeline().virtualClock(() -> now);
        document.styles().addStylesheet(StyleSheet.parse(
                ".card { height: 5px; width: 20px; align-self: flex-start; transition: height 1s linear; } "
                        + ".kid { height: 40px; width: 10px; } .kid.tall { height: 100px; } " + css));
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

    /** Keyframes reach a keyword's size through {@code calc-size()}: the two calculations mixed, under one basis. */
    @Test
    public void anAnimationOpensToWhatAutoComesTo() {
        play(".card { height: auto; transition: none; }");
        card.animate(Arrays.asList(Keyframe.at(0).set("height", "0px"), Keyframe.at(1).set("height", "calc-size(auto, size)")),
                EffectTiming.of(1000));
        at(0);
        assertEquals("halfway to the contents' 40px", 20f, at(0.5), 1f);
        card.children().get(0).addClass("tall");
        assertEquals("and to what they come to as they change", 75f, at(0.75), 1f);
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
    public void aChangeInsideWhileItOpensIsMeasuredAgain() {
        play(".card { interpolate-size: allow-keywords; } .card.open { height: auto; }");
        card.addClass("open");
        at(0);
        assertEquals(22.5f, at(0.5), 1f);
        card.children().get(0).addClass("tall");
        assertEquals("a child that grew", 62f, at(0.6), 1f);
        card.append(new UIElement().addClass("kid"));
        assertEquals("a child that came", 99.5f, at(0.7), 1f);
        card.remove(card.children().get(1));
        assertEquals("and one that went", 81f, at(0.8), 1f);
    }

    @Test
    public void whileOnlyTheCalculationMovesItIsLaidOutOnce() {
        play(".card { interpolate-size: allow-keywords; } .card.open { height: auto; }");
        card.addClass("open");
        at(0);
        at(0.3);
        int before = document.boxes().layoutPasses();
        at(0.4);
        assertEquals(1, document.boxes().layoutPasses() - before);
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

    @Test
    public void calcSizeIsWhatItsKeywordComesToWorkedOut() {
        play(".card { height: calc-size(auto, size + 10px); }");
        assertEquals("the contents' 40px and 10 more", 50f, at(0), 0.5f);
        play(".card { height: calc-size(auto, size * 2); }");
        assertEquals(80f, at(0), 0.5f);
        play(".card { height: calc-size(10px, size * 3); }");
        assertEquals("a length for a basis comes to a length", 30f, at(0), 0.5f);
    }

    @Test
    public void aCalcSizeChangesWithItsContents() {
        play(".card { height: calc-size(auto, size + 10px); } .kid.tall { height: 100px; }");
        assertEquals(50f, at(0), 0.5f);
        card.children().get(0).addClass("tall");
        assertEquals("measured again", 110f, at(0.1), 0.5f);
    }

    @Test
    public void aCalcSizeTransitionsWithoutInterpolateSize() {
        play(".card.open { height: calc-size(auto, size + 10px); }");
        card.addClass("open");
        at(0);
        assertEquals(5f, at(0), 0.5f);
        assertEquals(27.5f, at(0.5), 1f);
        assertEquals(50f, at(1.2), 0.5f);
    }
}
