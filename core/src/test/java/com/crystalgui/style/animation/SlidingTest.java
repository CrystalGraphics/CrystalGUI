package com.crystalgui.style.animation;

import com.crystalgui.ui.dom.UIElement;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** What the document moves itself is sliding while it moves, and no longer. */
public class SlidingTest {

    private static final long MS = 1_000_000L;

    private long now = 1000 * MS;
    private final AnimationEngine engine = new AnimationEngine(name -> null, () -> now);
    private final UIElement shown = new UIElement();

    @Test
    public void aMovingElementSlidesUntilItsAnimationEnds() {
        animate("translate", "0px 0px", "10px 0px", EffectTiming.of(200));
        advance(50);
        assertTrue(engine.sliding(shown));
        advance(200);
        assertFalse(engine.sliding(shown));
    }

    @Test
    public void oneMovingAlongAPathSlides() {
        animate("offset-distance", "0%", "100%", EffectTiming.of(200));
        advance(50);
        assertTrue(engine.sliding(shown));
    }

    @Test
    public void oneHeldAtItsEndDoesNotSlide() {
        animate("translate", "0px 0px", "10px 0px", EffectTiming.of(200).fill(EffectTiming.Fill.BOTH));
        advance(50);
        advance(200);
        assertFalse(engine.sliding(shown));
    }

    @Test
    public void aFadeDoesNotSlide() {
        animate("opacity", "0", "1", EffectTiming.of(200));
        advance(50);
        assertFalse(engine.sliding(shown));
    }

    private void animate(String property, String from, String to, EffectTiming timing) {
        List<Keyframe> frames = List.of(Keyframe.at(0).set(property, from), Keyframe.at(1).set(property, to));
        engine.animate(shown, new KeyframeEffect(shown, frames, timing));
        engine.tick();
    }

    private void advance(long ms) {
        now += ms * MS;
        engine.tick();
    }
}
