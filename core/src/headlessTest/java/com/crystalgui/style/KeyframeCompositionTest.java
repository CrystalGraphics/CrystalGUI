package com.crystalgui.style;

import static org.junit.Assert.assertEquals;

import org.junit.After;
import org.junit.Test;

import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.filter.FilterList;
import com.crystalgui.style.property.visual.transform.Transform;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.style.transition.TransitionEngine;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/** A keyframe's own {@code animation-timing-function} and {@code animation-composition}, and what composition combines. */
public class KeyframeCompositionTest {

    private long now = 1_000_000_000L;
    private UIDocument document;
    private UIElement card;

    private void play(String css) {
        TransitionEngine.timeSource(() -> now);
        document = new UIDocument();
        document.styles().addStylesheet(StyleSheet.parse(
                ".card { height: 5px; width: 20px; align-self: flex-start; } " + css));
        card = new UIElement().addClass("card");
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
    public void aKeyframesTimingFunctionEasesTheIntervalItStarts() {
        play("@keyframes e { from { width: 0px; animation-timing-function: steps(2, jump-end); }"
                + " 50% { width: 100px; } to { width: 100px; } } .card { animation: e 2s linear; }");
        at(0.4);
        assertEquals("40% of the interval, in the first step", 0f, card.box().width(), 0.5f);
        at(0.6);
        assertEquals("60% of the interval, in the second", 50f, card.box().width(), 0.5f);
    }

    @Test
    public void aKeyframesCompositionComposesJustItsOwnValue() {
        play("@keyframes c { from { width: 10px; animation-composition: add; }"
                + " to { width: 10px; animation-composition: replace; } } .card { animation: c 1s linear; }");
        at(0);
        assertEquals("20 + 10", 30f, card.box().width(), 0.5f);
        at(0.5);
        assertEquals(20f, card.box().width(), 0.5f);
    }

    @Test
    public void accumulateCombinesTransformItemsAddJoinsThem() {
        String frames = "@keyframes s { from { transform: scale(3); } to { transform: scale(3); } }";
        play(frames + " .card { transform: scale(2); animation: s 1s linear; animation-composition: accumulate; }");
        at(0.5);
        assertEquals("scale(2) and scale(3) accumulate to scale(4)", 1, transform().ops().size());
        assertEquals(4f, transform().ops().get(0).fx(), 0.01f);
        play(frames + " .card { transform: scale(2); animation: s 1s linear; animation-composition: add; }");
        at(0.5);
        assertEquals("add joins them", 2, transform().ops().size());
    }

    @Test
    public void accumulateAndAddWorkOnFilters() {
        String frames = "@keyframes f { from { filter: brightness(1.2); } to { filter: brightness(1.2); } }";
        play(frames + " .card { filter: brightness(1.5); animation: f 1s linear; animation-composition: accumulate; }");
        at(0.5);
        FilterList accumulated = card.getStyle().getComputed(StylePropertyRegistry.FILTER);
        assertEquals(1, accumulated.size());
        assertEquals(1.7f, accumulated.get(0).amount(), 0.01f);
        play(frames + " .card { filter: brightness(1.5); animation: f 1s linear; animation-composition: add; }");
        at(0.5);
        assertEquals(2, card.getStyle().getComputed(StylePropertyRegistry.FILTER).size());
    }

    private Transform transform() {
        return card.getStyle().getComputed(StylePropertyRegistry.TRANSFORM);
    }
}
