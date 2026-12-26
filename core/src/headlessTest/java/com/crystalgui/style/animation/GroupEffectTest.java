package com.crystalgui.style.animation;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.junit.Before;
import org.junit.Test;

import com.crystalgraphics.easing.CgEasings;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/**
 * Web Animations Level 2's group effects: a child's time is its group's transformed time less its start in the group
 * (§2.4.3, §2.8.2), a group's children start together (§2.9.2), a sequence's one after another (§2.9.4.1), and a group
 * clips them to its active interval (§2.9.1).
 */
public class GroupEffectTest {

    private long now = 1_000_000_000L;
    private final UIDocument document = new UIDocument();
    private UIElement a, b;

    @Before
    public void lay() {
        document.timeline().virtualClock(() -> now);
        a = new UIElement();
        b = new UIElement();
        document.append(a, b);
        frame(0);
    }

    private void frame(long millis) {
        now += millis * 1_000_000L;
        document.frame(millis / 1000f, 300f, 200f);
    }

    private static KeyframeEffect fade(UIElement on, EffectTiming timing) {
        return new KeyframeEffect(on, List.of(Keyframe.at(0).set("opacity", "0"), Keyframe.at(1).set("opacity", "1")),
                timing);
    }

    private static float opacity(UIElement on) {
        return on.computedStyle().get(StylePropertyRegistry.OPACITY);
    }

    /** Plays it and lets its pending start take its frame. */
    private Animation play(GroupEffect group) {
        Animation animation = new Animation(group, AnimationTimeline.AUTO);
        animation.play();
        frame(0);
        return animation;
    }

    @Test
    public void aGroupsChildrenStartTogetherEachFromItsDelay() {
        GroupEffect group = new GroupEffect(List.of(fade(a, EffectTiming.of(1000)),
                fade(b, EffectTiming.of(1000).delay(500))), EffectTiming.auto());
        assertEquals("auto lasts to its last child's end", 1500, group.iterationDuration(), 0);
        play(group);
        frame(500);
        assertEquals(0.5f, opacity(a), 0.01f);
        assertEquals("b's delay is just over", 0f, opacity(b), 0.01f);
        frame(500);
        assertEquals(0.5f, opacity(b), 0.01f);
    }

    @Test
    public void aSequencesChildrenPlayOneAfterAnother() {
        SequenceEffect sequence = new SequenceEffect(List.of(fade(a, EffectTiming.of(1000).endDelay(200)),
                fade(b, EffectTiming.of(1000))), EffectTiming.auto());
        assertEquals("the sum of their lengths, end delays in", 2200, sequence.iterationDuration(), 0);
        assertEquals(1200, sequence.startOf(sequence.children().get(1)), 0);
        play(sequence);
        frame(600);
        assertEquals(0.6f, opacity(a), 0.01f);
        assertEquals("b not yet: no fill before it", 1f, opacity(b), 0.01f);
        frame(1100);
        assertEquals(0.5f, opacity(b), 0.01f);
    }

    @Test
    public void aGroupsIterationsReplayItsChildren() {
        GroupEffect group = new GroupEffect(List.of(fade(a, EffectTiming.of(1000))), EffectTiming.auto().iterations(2));
        play(group);
        frame(1250);
        assertEquals("a quarter into the second time round", 0.25f, opacity(a), 0.01f);
    }

    @Test
    public void aReversedGroupRunsItsChildrenBackwards() {
        GroupEffect group = new GroupEffect(List.of(fade(a, EffectTiming.of(1000))),
                EffectTiming.auto().direction(EffectTiming.Direction.REVERSE));
        play(group);
        frame(250);
        assertEquals(0.75f, opacity(a), 0.01f);
    }

    @Test
    public void aShorterGroupCutsItsChildrenOff() {
        GroupEffect group = new GroupEffect(List.of(fade(a, EffectTiming.of(1000))), EffectTiming.of(400));
        play(group);
        frame(300);
        assertEquals(0.3f, opacity(a), 0.01f);
        frame(200);
        assertEquals("past the group's end with nothing held: its own value", 1f, opacity(a), 0.01f);
    }

    @Test
    public void pausingAndSeekingTheGroupMovesEveryChild() {
        GroupEffect group = new GroupEffect(List.of(fade(a, EffectTiming.of(1000)), fade(b, EffectTiming.of(500))),
                EffectTiming.auto());
        Animation animation = play(group);
        animation.pause();
        animation.currentTime(250);
        frame(16);
        frame(500);
        assertEquals(0.25f, opacity(a), 0.01f);
        assertEquals(0.5f, opacity(b), 0.01f);
        assertSame("one animation, listed on each element", animation, a.getAnimations().get(0));
        assertSame(animation, b.getAnimations().get(0));
    }

    @Test
    public void aGroupNests() {
        SequenceEffect inner = new SequenceEffect(List.of(fade(a, EffectTiming.of(400)), fade(b, EffectTiming.of(400))),
                EffectTiming.auto());
        GroupEffect outer = new GroupEffect(List.of(inner), EffectTiming.auto().delay(200));
        assertEquals(800, outer.iterationDuration(), 0);
        play(outer);
        frame(800);
        assertEquals("200 delay, then a, then 200 into b", 0.5f, opacity(b), 0.01f);
    }

    @Test
    public void whenTheGroupEndsItsChildrenGoAndItFinishes() {
        GroupEffect group = new GroupEffect(List.of(fade(a, EffectTiming.of(300)), fade(b, EffectTiming.of(600))),
                EffectTiming.auto());
        Animation animation = play(group);
        boolean[] done = {false};
        animation.finished().thenAccept(x -> done[0] = true);
        frame(400);
        assertEquals("a's own end does not take it off while its group plays", 1, a.getAnimations().size());
        frame(300);
        assertTrue(done[0]);
        assertTrue(a.getAnimations().isEmpty());
        assertTrue(b.getAnimations().isEmpty());
    }

    @Test
    public void aSpringOnTheGroupRunsAMidGroupChildPastItsPointAndBack() {
        // a runs 2 s inside a 1 s group, so the group's end is a's middle: the spring's overshoot carries a's time past
        // it and back, and a settles at 0.5
        GroupEffect group = new GroupEffect(List.of(fade(a, EffectTiming.of(2000))),
                EffectTiming.of(1000).easing(CgEasings.spring(0.6)).fill(EffectTiming.Fill.FORWARDS));
        play(group);
        float highest = 0f;
        for (int i = 0; i < 150; i++) {
            frame(10);
            highest = Math.max(highest, opacity(a));
        }
        assertTrue("past where it ends, " + highest, highest > 0.52f);
        assertEquals("and back there", 0.5f, opacity(a), 0.01f);
    }

    @Test
    public void aSpringOnTheGroupShowsAChildEndingWithItInItsAfterPhase() {
        // a fades out over the whole group under fill none: while the spring overshoots, a's time is past its end and
        // it shows its own opacity, 1, then comes back to its end, near 0, as the spring returns under 1
        GroupEffect group = new GroupEffect(List.of(new KeyframeEffect(a, List.of(Keyframe.at(0).set("opacity", "1"),
                Keyframe.at(1).set("opacity", "0")), EffectTiming.of(1000))),
                EffectTiming.auto().easing(CgEasings.spring(0.6)).fill(EffectTiming.Fill.FORWARDS));
        play(group);
        boolean near = false, blinked = false, cameBack = false;
        for (int i = 0; i < 150; i++) {
            frame(10);
            float shown = opacity(a);
            if (shown < 0.1f && !blinked) near = true;
            if (near && shown == 1f) blinked = true;
            if (blinked && shown < 0.1f) cameBack = true;
        }
        assertTrue("near its end first", near);
        assertTrue("past its end: its own value", blinked);
        assertTrue("and back to its end as the spring returns", cameBack);
        // The group's forwards fill holds only a child still playing: a, at its own end, has ended (Level 1, §4.7.2)
        assertEquals("over: its own value, its fill none", 1f, opacity(a), 0f);
    }

    @Test
    public void aGroupWaitsForItsFrameLikeAnyPlay() {
        GroupEffect group = new GroupEffect(List.of(fade(a, EffectTiming.of(1000))), EffectTiming.auto());
        Animation animation = new Animation(group, AnimationTimeline.AUTO);
        animation.play();
        assertTrue(animation.pending());
        frame(0);
        assertFalse(animation.pending());
        assertTrue(animation.ready().toCompletableFuture().isDone());
    }

    @Test
    public void reversedAfterItEndsItRunsEveryChildBackAndCanPlayAgain() {
        SequenceEffect sequence = new SequenceEffect(List.of(fade(a, EffectTiming.of(300)),
                fade(b, EffectTiming.of(400).fill(EffectTiming.Fill.FORWARDS))),
                EffectTiming.auto().fill(EffectTiming.Fill.FORWARDS));
        Animation animation = play(sequence);
        frame(800);
        assertEquals("held at its end", 1f, opacity(b), 0.01f);
        animation.reverse();
        frame(0);
        frame(200);
        assertEquals("b, half way back", 0.5f, opacity(b), 0.01f);
        frame(350);
        assertEquals("a, half way back", 0.5f, opacity(a), 0.02f);
        frame(400);
        assertEquals("back at the start: b shows nothing of its own", 1f, opacity(b), 0.01f);
        animation.reverse();
        frame(0);
        frame(150);
        assertEquals("forwards again", 0.5f, opacity(a), 0.01f);
    }

    /** A page that plays its scene from its constructor, before it is on the screen. */
    @Test
    public void aSceneOnElementsNotYetInTheDocumentPlaysOnceTheyAre() {
        UIElement page = new UIElement(), title = new UIElement(), stat = new UIElement();
        page.append(title, stat);
        EffectTiming half = EffectTiming.of(500).fill(EffectTiming.Fill.BOTH);
        Animation scene = new Animation(new SequenceEffect(List.of(fade(title, half),
                new GroupEffect(List.of(fade(stat, half)), EffectTiming.auto().fill(EffectTiming.Fill.BOTH))),
                EffectTiming.auto().fill(EffectTiming.Fill.BOTH)));
        scene.play();
        document.append(page);
        frame(0);
        frame(0);
        frame(250);
        assertEquals(0.5f, opacity(title), 0.05f);
        assertEquals("before its turn, at its first keyframe", 0f, opacity(stat), 0f);
        frame(500);
        assertEquals(0.5f, opacity(stat), 0.05f);
        frame(500);
        frame(0);
        assertEquals(Animation.PlayState.FINISHED, scene.playState());
        assertFalse(scene.pending());
    }
}
