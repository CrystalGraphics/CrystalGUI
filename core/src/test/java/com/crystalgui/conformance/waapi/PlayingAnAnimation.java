package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.concurrent.CompletionStage;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.Animation.PlayState;
import com.crystalgui.style.animation.EffectTiming;

final class PlayingAnAnimation extends WaapiPage {

    PlayingAnAnimation() {
        super("web-animations/timing-model/animations/playing-an-animation.html");
        test("Playing a running animation leaves the current time unchanged", () -> {
            Animation animation = hundred();
            animation.currentTime(SEC);
            assertTime(SEC, animation.currentTime());
            animation.play();
            assertTime(SEC, animation.currentTime());
        });
        test("Playing a finished animation seeks back to the start", () -> {
            Animation animation = hundred();
            animation.finish();
            assertTime(100 * SEC, animation.currentTime());
            animation.play();
            assertTime(0, animation.currentTime());
        });
        test("Playing a finished and reversed animation seeks to end", () -> {
            Animation animation = hundred();
            animation.playbackRate(-1);
            animation.currentTime(0);
            assertTime(0, animation.currentTime());
            animation.play();
            assertTime(100 * SEC, animation.currentTime());
        });
        test("Playing a pause-pending but previously finished animation seeks back to to the start", () -> {
            Animation animation = hundred();
            animation.finish();
            animation.pause();
            animation.play();
            ready(animation);
            assertTrue(animation.currentTime() < 100 * SEC);
        });
        test("Playing a finished animation clears the start time", () -> {
            Animation animation = hundred();
            animation.finish();
            ready(animation);
            animation.play();
            assertNull(animation.startTime());
        });
        test("The ready promise should be replaced if the animation is not already pending", () -> {
            Animation animation = hundred();
            animation.cancel();
            CompletionStage<Animation> ready = animation.ready();
            animation.play();
            assertNotSame(ready, animation.ready());
        });
        test("A pending ready promise should be resolved and not replaced when the animation enters the running state", () -> {
            Animation animation = hundred();
            CompletionStage<Animation> ready = animation.ready();
            ready(animation);
            assertTrue(done(ready));
            assertSame(ready, animation.ready());
        });
        test("Resuming an animation from paused calculates start time from hold time", () -> {
            Animation animation = hundred();
            animation.currentTime(50 * SEC);
            ready(animation);
            animation.pause();
            ready(animation);
            double hold = animation.currentTime();
            animation.play();
            ready(animation);
            assertTrue(animation.startTime() <= timelineTime() - hold + 0.001);
        });
        test("If a pause operation is interrupted, the ready promise is reused", () -> {
            Animation animation = hundred();
            ready(animation);
            animation.pause();
            assertTrue(animation.pending());
            CompletionStage<Animation> pausing = animation.ready();
            animation.play();
            assertTrue(animation.pending());
            assertSame(pausing, animation.ready());
            ready(animation);
            assertFalse(animation.pending());
            assertEquals(PlayState.RUNNING, animation.playState());
        });
        test("A pending playback rate is used when determining auto-rewind behavior", () -> {
            Animation animation = hundred();
            animation.currentTime(-100 * SEC);
            ready(animation);
            animation.updatePlaybackRate(-1);
            assertTrue(animation.pending());
            assertEquals(1, animation.playbackRate(), 0);
            animation.play();
            assertTime(100 * SEC, animation.currentTime());
        });
        test("Playing a canceled animation sets the start time", () -> {
            Animation animation = hundred();
            animation.cancel();
            assertNull(animation.startTime());
            double played = timelineTime();
            animation.play();
            assertTrue(animation.pending());
            ready(animation);
            assertFalse(animation.pending());
            assertTrue(animation.startTime() >= played - 0.001);
        });
        test("Playing a canceled animation backwards sets the start time", () -> {
            Animation animation = hundred();
            animation.playbackRate(-1);
            animation.cancel();
            assertNull(animation.startTime());
            double played = timelineTime();
            animation.play();
            assertTrue(animation.pending());
            ready(animation);
            assertFalse(animation.pending());
            assertTrue(animation.startTime() >= played + 100 * SEC - 0.001);
        });
        test("Resuming a paused animation after enough time has elapsed that it would have ended if playing remains running", () -> {
            Animation main = animate(createDiv(), 100);
            main.pause();
            main.currentTime(50);
            Animation support = animate(createDiv(), 100);
            frames(10);
            assertTrue(done(support.finished()));
            main.play();
            ready(main);
            assertEquals(PlayState.RUNNING, main.playState());
        });
    }

    /** {@code createDiv(t).animate(null, 100 * MS_PER_SEC)}. */
    private Animation hundred() {
        return animate(createDiv(), 100 * SEC);
    }
}
