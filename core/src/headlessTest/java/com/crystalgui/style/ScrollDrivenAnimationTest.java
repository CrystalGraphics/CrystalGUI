package com.crystalgui.style;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import com.crystalgui.style.animation.AnimationRange;
import com.crystalgui.style.animation.AnimationTimeline;
import java.util.List;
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

    private com.crystalgui.style.animation.KeyframeEffect grow(UIElement target, double ms) {
        return new com.crystalgui.style.animation.KeyframeEffect(target, java.util.List.of(
                com.crystalgui.style.animation.Keyframe.at(0).set("width", "10px"),
                com.crystalgui.style.animation.Keyframe.at(1).set("width", "110px")),
                com.crystalgui.style.animation.EffectTiming.of(ms));
    }

    /** A scroll timeline made from Java: progress follows how far the list is scrolled. */
    @Test
    public void aScrollTimelineFromJavaDrivesAnAnimate() {
        lay("");
        com.crystalgui.style.animation.ScrollTimeline timeline = new com.crystalgui.style.animation.ScrollTimeline(
                list, AnimationTimeline.Axis.BLOCK);
        card.animate(grow(card, 1), timeline);
        scroll(0f);
        assertEquals(10f, card.box().width(), 0.5f);
        scroll(100f);
        assertEquals(60f, card.box().width(), 0.5f);
        assertEquals(50.0, timeline.currentTime(), 0.5);
        assertEquals(100.0, timeline.duration(), 0.001);
    }

    @Test
    public void aViewTimelineFromJavaKnowsItsOffsetsAndDrivesAnimate() {
        lay("");
        com.crystalgui.style.animation.ViewTimeline timeline = new com.crystalgui.style.animation.ViewTimeline(
                card, AnimationTimeline.Axis.BLOCK, null, null);
        card.animate(grow(card, 1), timeline);
        scroll(100f);
        assertEquals(60f, card.box().width(), 0.5f);
        assertEquals(40.0, timeline.startOffset(), 0.5);
        assertEquals(160.0, timeline.endOffset(), 0.5);
        assertEquals(50.0, timeline.currentTime(), 0.5);
        com.crystalgui.style.animation.Animation animation = card.getAnimations().get(0);
        assertEquals(0.5, animation.overallProgress(), 0.01);
        animation.range(com.crystalgui.style.animation.AnimationRange.parse("entry"));
        scroll(50f);
        assertEquals("entry is 40 to 60: half way at 50", 60f, card.box().width(), 0.5f);
    }

    @Test
    public void aTriggerFromJavaPlaysItsAnimationWhileTheTimelineIsInItsRange() {
        lay("");
        long[] clock = {1_000_000_000L};
        TransitionEngine.timeSource(() -> clock[0]);
        try {
            com.crystalgui.style.animation.TimelineTrigger trigger = new com.crystalgui.style.animation.TimelineTrigger(
                    new com.crystalgui.style.animation.ScrollTimeline(list, AnimationTimeline.Axis.BLOCK),
                    com.crystalgui.style.animation.AnimationRange.parse("0px 50px"),
                    com.crystalgui.style.animation.AnimationRange.NORMAL);
            com.crystalgui.style.animation.KeyframeEffect effect = new com.crystalgui.style.animation.KeyframeEffect(
                    bar, java.util.List.of(
                    com.crystalgui.style.animation.Keyframe.at(0).set("width", "10px"),
                    com.crystalgui.style.animation.Keyframe.at(1).set("width", "110px")),
                    com.crystalgui.style.animation.EffectTiming.of(1000)
                            .fill(com.crystalgui.style.animation.EffectTiming.Fill.BOTH));
            com.crystalgui.style.animation.Animation animation = bar.animate(effect);
            trigger.addAnimation(animation, com.crystalgui.style.animation.AnimationTrigger.Action.PLAY_FORWARDS,
                    com.crystalgui.style.animation.AnimationTrigger.Action.PAUSE);
            assertEquals(List.of(animation), trigger.getAnimations());
            frame();
            clock[0] += 500_000_000L;
            frame();
            assertEquals("in range: it plays", 60f, bar.box().width(), 1f);
            scroll(100f);
            float held = bar.box().width();
            clock[0] += 400_000_000L;
            frame();
            assertEquals("out of range: it paused", held, bar.box().width(), 0.5f);
            trigger.removeAnimation(animation);
            assertEquals(List.of(), trigger.getAnimations());
        } finally {
            TransitionEngine.timeSource(System::nanoTime);
        }
    }

    @Test
    public void aDocumentTimelineCountsMillisecondsFromItsOrigin() {
        long[] clock = {5_000_000_000L};
        TransitionEngine.timeSource(() -> clock[0]);
        try {
            assertEquals(4500.0, new com.crystalgui.style.animation.DocumentTimeline(500).currentTime(), 0.001);
            assertEquals(null, new com.crystalgui.style.animation.DocumentTimeline().duration());
        } finally {
            TransitionEngine.timeSource(System::nanoTime);
        }
    }
}
