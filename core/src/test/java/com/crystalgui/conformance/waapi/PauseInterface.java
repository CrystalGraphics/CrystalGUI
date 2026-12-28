package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.Animation.PlayState;
import com.crystalgui.style.animation.EffectTiming;

final class PauseInterface extends WaapiPage {

    PauseInterface() {
        super("web-animations/interfaces/Animation/pause.html");
        test("pause() a running animation", () -> {
            Animation animation = animate(createDiv(), 1000 * SEC);
            double previous = animation.currentTime();
            ready(animation);
            frames(1);
            assertTrue(animation.currentTime() >= previous);
            animation.pause();
            ready(animation);
            previous = animation.currentTime();
            frames(1);
            assertTime(previous, animation.currentTime());
        });
        test("pause() from idle", () -> {
            Animation animation = animate(createDiv(), 1000 * SEC);
            animation.cancel();
            animation.pause();
            assertTime(0, animation.currentTime());
            assertNull(animation.startTime());
            assertEquals(PlayState.PAUSED, animation.playState());
            assertTrue(animation.pending());
            ready(animation);
            assertFalse(animation.pending());
            assertTime(0, animation.currentTime());
        });
        test("pause() from idle with a negative playbackRate", () -> {
            Animation animation = animate(createDiv(), 1000 * SEC);
            animation.cancel();
            animation.playbackRate(-1);
            animation.pause();
            assertTime(1000 * SEC, animation.currentTime());
            ready(animation);
            assertTime(1000 * SEC, animation.currentTime());
        });
        test("pause() from idle with a negative playbackRate and endless effect", () -> {
            Animation animation = animate(createDiv(), EffectTiming.of(1000 * SEC).iterations(Double.POSITIVE_INFINITY));
            animation.cancel();
            animation.playbackRate(-1);
            assertInvalidState(animation::pause);
        });
        test("pause() on a finished animation", () -> {
            Animation animation = animate(createDiv(), 1000 * SEC);
            ready(animation);
            animation.finish();
            animation.pause();
            ready(animation);
            assertTime(1000 * SEC, animation.currentTime());
        });
    }
}
