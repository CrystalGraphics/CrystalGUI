package com.crystalgui.style;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import com.crystalgui.style.animation.AnimationRange;
import com.crystalgui.style.animation.AnimationTimeline;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.style.transition.TransitionEngine;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/** CSS scroll-driven animations and {@code animation-composition}. A list 100px high over 300px of content. */
public class ScrollDrivenAnimationTest {

    private UIDocument document;
    private UIElement list, card, bar;

    private void lay(String css) {
        document = new UIDocument();
        document.styles().addStylesheet(StyleSheet.parse(
                "@keyframes grow { from { width: 10px; } to { width: 110px; } }"
                        + " .list { width: 100px; height: 100px; overflow: auto; }"
                        + " .space { height: 140px; } .card { height: 20px; width: 50px; align-self: flex-start; }"
                        + " .bar { height: 5px; width: 20px; align-self: flex-start; } " + css));
        list = new UIElement().addClass("list");
        card = new UIElement().addClass("card");
        bar = new UIElement().addClass("bar");
        list.append(new UIElement().addClass("space"));
        list.append(card);
        list.append(new UIElement().addClass("space"));
        document.append(list);
        document.append(bar);
        frame();
    }

    private void frame() {
        document.update(200f, 400f);
        document.update(200f, 400f);
    }

    private void scroll(float top) {
        list.scrollTo(0f, top);
        frame();
    }

    @Test
    public void scrollFollowsTheNearestScroller() {
        lay(".card { animation: grow linear; animation-timeline: scroll(); }");
        assertEquals(10f, card.box().width(), 0.5f);
        scroll(100f);
        assertEquals(60f, card.box().width(), 0.5f);
        scroll(200f);
        assertEquals(110f, card.box().width(), 0.5f);
    }

    /** The card is 140px down: it enters at offset 40, is whole from 60 to 140, and has left at 160. */
    @Test
    public void viewFollowsTheElementThroughTheScrollport() {
        lay(".card { animation: grow linear both; animation-timeline: view(); }");
        scroll(40f);
        assertEquals(10f, card.box().width(), 0.5f);
        scroll(100f);
        assertEquals(60f, card.box().width(), 0.5f);
        lay(".card { animation: grow linear both; animation-timeline: view(); animation-range: entry; }");
        scroll(50f);
        assertEquals(60f, card.box().width(), 0.5f);
        scroll(120f);
        assertEquals(110f, card.box().width(), 0.5f);
    }

    @Test
    public void aNamedTimelineReachesOutThroughItsScope() {
        lay("document, * { } .list { scroll-timeline: --list; }"
                + " .bar { animation: grow linear; animation-timeline: --list; }");
        assertEquals("not in scope yet", 20f, bar.box().width(), 0.5f);
        document.styles().addStylesheet(StyleSheet.parse(":root { timeline-scope: --list; }"));
        scroll(100f);
        assertEquals(60f, bar.box().width(), 0.5f);
    }

    @Test
    public void additiveAnimationsSitOnTheCascade() {
        lay(".bar { animation: grow linear; animation-timeline: --list; animation-composition: add; }"
                + " :root { timeline-scope: --list; } .list { scroll-timeline-name: --list; }");
        scroll(100f);
        assertEquals(80f, bar.box().width(), 0.5f);
    }

    /** The card is whole in the list from offset 60 to 140. */
    @Test
    public void aTriggerPlaysForwardsAsItComesIntoViewAndBackAsItLeaves() {
        long[] now = {1_000_000_000L};
        TransitionEngine.timeSource(() -> now[0]);
        try {
            lay(".card { timeline-trigger: --seen view() contain; animation: grow 1s linear both;"
                    + " animation-trigger: --seen play-forwards play-backwards; }");
            now[0] += 500_000_000L;
            frame();
            assertEquals("waiting, at its first frame", 10f, card.box().width(), 0.5f);
            scroll(100f);
            now[0] += 500_000_000L;
            frame();
            assertEquals(60f, card.box().width(), 0.5f);
            now[0] += 2_000_000_000L;
            frame();
            assertEquals(110f, card.box().width(), 0.5f);
            scroll(0f);
            now[0] += 250_000_000L;
            frame();
            assertEquals(85f, card.box().width(), 0.5f);
        } finally {
            TransitionEngine.timeSource(System::nanoTime);
        }
    }

    /** {@code none}, and a shorter list, are the other end's functions doing nothing. */
    @Test
    public void aTransformBlendsFromNothing() {
        lay("@keyframes move { from { transform: translateX(-80px); } }"
                + " .card { animation: move linear; animation-timeline: scroll(); }");
        scroll(50f);
        assertEquals("translate(-60.0px, 0.0px)",
                card.computedStyle().get(StylePropertyRegistry.TRANSFORM).toString().replace("px,", "px,"));
    }

    @Test
    public void theGrammarIsTheWebs() {
        assertNull(AnimationTimeline.parse("view(root)"));
        assertNull(AnimationTimeline.parse("scroll(block block)"));
        assertNull(AnimationRange.Edge.parse("entry exit"));
        assertEquals(AnimationTimeline.Axis.X, AnimationTimeline.parse("scroll(x root)").axis());
    }

    /** A keyframe named for a range of the view timeline sits where that range falls: here `entry 100%` is offset 60. */
    @Test
    public void aKeyframeCanBeNamedForATimelineRange() {
        lay("@keyframes k { from { width: 10px; } entry 100% { width: 50px; } to { width: 110px; } }"
                + " .card { animation: k linear; animation-timeline: view(); }");
        scroll(40f);
        assertEquals(10f, card.box().width(), 0.5f);
        scroll(60f);
        assertEquals("the entry range is over", 50f, card.box().width(), 0.5f);
        scroll(110f);
        assertEquals("half way from there to the end", 80f, card.box().width(), 0.5f);
        scroll(160f);
        assertEquals(110f, card.box().width(), 0.5f);
    }
}
