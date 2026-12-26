package com.crystalgui.style.animation;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.junit.Before;
import org.junit.Test;

import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/** A {@link SequenceTimeline}: its animations show the moment a sequence's playhead is at, however it moves. */
public class SequenceTimelineTest {

    private long now = 1_000_000_000L;
    private double playhead;
    private final UIDocument document = new UIDocument();
    private UIElement hud, a, b;
    private SequenceTimeline sequence;

    @Before
    public void lay() {
        document.timeline().virtualClock(() -> now);
        hud = new UIElement();
        a = new UIElement();
        b = new UIElement();
        hud.append(a, b);
        document.append(hud);
        sequence = new SequenceTimeline(hud, () -> playhead);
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

    @Test
    public void anAnimationOnItShowsThePlayheadsMoment() {
        Animation shown = a.animate(fade(a, EffectTiming.of(1000).delay(2000)), sequence);
        assertTrue(sequence.following().contains(shown));
        playhead = 2.5;
        frame(16);
        assertEquals("its delay is where in the sequence it starts", 0.5f, opacity(a), 0.01f);
        frame(500);
        assertEquals("the document's time moving does not move it", 0.5f, opacity(a), 0.01f);
    }

    @Test
    public void rewindingTheSequenceTakesItBack() {
        a.animate(fade(a, EffectTiming.of(1000)), sequence);
        playhead = 0.8;
        frame(16);
        assertEquals(0.8f, opacity(a), 0.01f);
        playhead = 0.2;
        frame(16);
        assertEquals(0.2f, opacity(a), 0.01f);
    }

    @Test
    public void aGroupFollowsItAsOne() {
        SequenceEffect cues = new SequenceEffect(List.of(fade(a, EffectTiming.of(500)), fade(b, EffectTiming.of(500))),
                EffectTiming.auto());
        sequence.follow(new Animation(cues, AnimationTimeline.AUTO));
        playhead = 0.75;
        frame(16);
        assertEquals(1f, opacity(a), 0.01f);
        assertEquals("the second cue, halfway", 0.5f, opacity(b), 0.01f);
    }

    @Test
    public void letGoItStaysWhereThePlayheadLeftIt() {
        Animation shown = a.animate(fade(a, EffectTiming.of(1000)), sequence);
        playhead = 0.4;
        frame(16);
        sequence.unfollow(shown);
        playhead = 0.9;
        frame(16);
        assertEquals(0.4f, opacity(a), 0.01f);
        assertFalse(sequence.following().contains(shown));
    }

    @Test
    public void itsTimeIsThePlayheadInMilliseconds() {
        playhead = 1.25;
        assertEquals(1250, sequence.currentTime(), 0);
        assertEquals(null, sequence.duration());
    }

    @Test
    public void followedBeforeItsTreeIsInADocumentItTakesHoldOnceItIs() {
        UIElement later = new UIElement();
        UIElement c = new UIElement();
        later.append(c);
        SequenceTimeline cue = new SequenceTimeline(later, () -> playhead);
        Animation shown = cue.follow(new Animation(fade(c, EffectTiming.of(1000)), AnimationTimeline.AUTO));
        playhead = 0.3;
        document.append(later);
        frame(16);
        frame(16);
        assertEquals(0.3f, opacity(c), 0.01f);
        assertTrue(cue.following().contains(shown));
    }
}
