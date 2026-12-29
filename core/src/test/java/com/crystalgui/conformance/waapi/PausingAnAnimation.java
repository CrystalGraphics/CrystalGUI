package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.concurrent.CompletionStage;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.Animation.PlayState;
import com.crystalgui.style.animation.EffectTiming;

final class PausingAnAnimation extends WaapiPage {

    PausingAnAnimation() {
        super("web-animations/timing-model/animations/pausing-an-animation.html");
        test("Pausing clears the start time", () -> {
            Animation animation = hundred();
            ready(animation);
            Double before = animation.startTime();
            animation.pause();
            assertEquals(before, animation.startTime());
            ready(animation);
            assertNull(animation.startTime());
        });
        test("Aborting a pause preserves the start time", () -> {
            Animation animation = hundred();
            ready(animation);
            animation.pause();
            assertNotNull(animation.startTime());
            animation.play();
            assertNotNull(animation.startTime());
        });
        test("A pending ready promise should be resolved and not replaced when the animation is paused", () -> {
            Animation animation = hundred();
            CompletionStage<Animation> ready = animation.ready();
            animation.pause();
            ready(animation);
            assertTrue(done(ready));
            assertSame(ready, animation.ready());
            assertFalse(animation.pending());
        });
        test("A pause-pending animation maintains the current time when applying a pending playback rate", () -> {
            Animation animation = hundred();
            animation.currentTime(50 * SEC);
            ready(animation);
            animation.pause();
            animation.updatePlaybackRate(0.5);
            ready(animation);
            assertTrue(animation.currentTime() >= 50 * SEC);
        });
        test("The animation's current time remains fixed after pausing", () -> {
            Animation animation = hundred();
            ready(animation);
            animation.pause();
            ready(animation);
            Double paused = animation.currentTime();
            frame(16);
            assertEquals(paused, animation.currentTime());
        });
        test("Pausing a canceled animation sets the current time", () -> {
            Animation animation = hundred();
            CompletionStage<Animation> original = animation.ready();
            animation.cancel();
            assertNull(animation.startTime());
            assertNull(animation.currentTime());
            CompletionStage<Animation> ready = animation.ready();
            assertNotSame(original, ready);
            animation.pause();
            assertEquals(PlayState.PAUSED, animation.playState());
            assertTrue(animation.pending());
            ready(animation);
            assertFalse(animation.pending());
            assertNull(animation.startTime());
            assertTime(0, animation.currentTime());
        });
    }

    /** {@code createDiv(t).animate(null, 100 * MS_PER_SEC)}. */
    private Animation hundred() {
        return animate(createDiv(), 100 * SEC);
    }
}
