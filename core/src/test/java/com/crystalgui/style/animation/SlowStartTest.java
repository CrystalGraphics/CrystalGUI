package com.crystalgui.style.animation;

import com.crystalgui.ui.dom.UIElement;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;

/** A slow frame must not eat the start of an animation. */
public class SlowStartTest {

    private static final long MS = 1_000_000L;

    private long now = 1000 * MS;

    @Test
    public void aSlowFirstFrameDoesNotSkipTheStart() {
        AnimationEngine engine = new AnimationEngine(name -> null, () -> now).holdSlowStarts(() -> true);
        UIElement shown = new UIElement();
        Animation fade = engine.animate(shown, new KeyframeEffect(shown, List.of(), EffectTiming.of(1000)));
        engine.tick();
        advance(engine, 300);
        assertEquals(1000 / 30.0, fade.currentTime(), 0.01);
        advance(engine, 50);
        advance(engine, 50);
        assertEquals(100, fade.currentTime(), 0.1);
        // Under way, it keeps the clock's time
        advance(engine, 200);
        assertEquals(300, fade.currentTime(), 0.1);
    }

    private void advance(AnimationEngine engine, long ms) {
        now += ms * MS;
        engine.tick();
    }
}
