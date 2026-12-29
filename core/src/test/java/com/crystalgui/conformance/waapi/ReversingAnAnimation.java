package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.List;
import java.util.concurrent.CompletionStage;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.Animation.PlayState;
import com.crystalgui.style.animation.AnimationTimeline;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.style.animation.EffectTiming;

final class ReversingAnAnimation extends WaapiPage {

    ReversingAnAnimation() {
        super("web-animations/timing-model/animations/reversing-an-animation.html");
        test("Reversing an animation inverts the playback rate", () -> {
            Animation animation = forEver();
            ready(animation);
            frames(1);
            assertTrue(animation.currentTime() >= 0);
            animation.currentTime(50 * SEC);
            double rate = animation.playbackRate();
            animation.reverse();
            assertEquals(rate, animation.playbackRate(), 0);
            ready(animation);
            assertEquals(-rate, animation.playbackRate(), 0);
        });
        test("Reversing an animation plays a pausing animation", () -> {
            Animation animation = forEver();
            animation.currentTime(50 * SEC);
            animation.pause();
            ready(animation);
            animation.reverse();
            ready(animation);
            assertEquals(PlayState.RUNNING, animation.playState());
        });
        test("Reversing an animation maintains the same current time", () -> {
            Animation animation = hundred();
            animation.currentTime(50 * SEC);
            animation.reverse();
            assertTime(50 * SEC, animation.currentTime());
        });
        test("Reversing an animation does not cause it to leave the pending state", () -> {
            Animation animation = animate(createDiv(), EffectTiming.of(200 * SEC).delay(-100 * SEC));
            assertTrue(animation.pending());
            animation.reverse();
            assertTrue(animation.pending());
        });
        test("Reversing an animation does not cause it to resolve the ready promise", () -> {
            Animation animation = animate(createDiv(), EffectTiming.of(200 * SEC).delay(-100 * SEC));
            CompletionStage<Animation> ready = animation.ready();
            animation.reverse();
            assertFalse(ready.toCompletableFuture().isDone());
        });
        test("reverse() should start playing from the animation effect end if the playbackRate > 0 and the currentTime > effect end", () -> {
            Animation animation = hundred();
            animation.currentTime(200 * SEC);
            animation.reverse();
            assertTime(100 * SEC, animation.currentTime());
        });
        test("Reversing an animation when playbackRate > 0 and currentTime < 0 should make it play from the end", () -> {
            Animation animation = hundred();
            animation.currentTime(-200 * SEC);
            animation.reverse();
            assertTime(100 * SEC, animation.currentTime());
        });
        test("Reversing an animation when playbackRate < 0 and currentTime < 0 should make it play from the start", () -> {
            Animation animation = hundred();
            animation.playbackRate(-1);
            animation.currentTime(-200 * SEC);
            animation.reverse();
            assertTime(0, animation.currentTime());
        });
        test("Reversing an animation when playbackRate < 0 and currentTime > effect end should make it play from the start", () -> {
            Animation animation = hundred();
            animation.playbackRate(-1);
            animation.currentTime(200 * SEC);
            animation.reverse();
            assertTime(0, animation.currentTime());
        });
        test("Reversing an animation when playbackRate > 0 and currentTime < 0 and the target effect end is positive infinity should throw an exception", () -> {
            Animation animation = forEver();
            animation.currentTime(-200 * SEC);
            assertInvalidState(animation::reverse);
        });
        test("When reversing throws an exception, the playback rate remains unchanged", () -> {
            Animation animation = forEver();
            animation.currentTime(-200 * SEC);
            try {
                animation.reverse();
            } catch (IllegalStateException expected) {
                // The rate is what is asked about
            }
            assertEquals(1, animation.playbackRate(), 0);
            ready(animation);
            assertEquals(1, animation.playbackRate(), 0);
        });
        test("Reversing animation when playbackRate = 0 and currentTime < 0 and the target effect end is positive infinity should NOT throw an exception", () -> {
            Animation animation = forEver();
            animation.currentTime(-200 * SEC);
            animation.playbackRate(0);
            animation.reverse();
        });
        test("Reversing an animation when playbackRate < 0 and currentTime < 0 and the target effect end is positive infinity should make it play from the start", () -> {
            Animation animation = forEver();
            animation.playbackRate(-1);
            animation.currentTime(-200 * SEC);
            animation.reverse();
            assertTime(0, animation.currentTime());
        });
        test("Reversing when when playbackRate == 0 should preserve the current time and playback rate", () -> {
            Animation animation = hundred();
            animation.playbackRate(0);
            animation.currentTime(50 * SEC);
            animation.reverse();
            ready(animation);
            assertEquals(0, animation.playbackRate(), 0);
            assertTime(50 * SEC, animation.currentTime());
        });
        test("Reversing an idle animation from starts playing the animation", () -> {
            Animation animation = idle(createDiv(), EffectTiming.of(100 * SEC));
            assertNull(animation.currentTime());
            animation.reverse();
            assertTime(100 * SEC, animation.currentTime());
        });
        test("Reversing an animation without an active timeline throws an InvalidStateError", () -> {
            Animation animation = new Animation(new KeyframeEffect(createDiv(), List.of(), EffectTiming.of(100 * SEC)),
                    AnimationTimeline.parse("none"));
            assertInvalidState(animation::reverse);
        });
        test("Reversing should use the negative pending playback rate", () -> {
            Animation animation = hundred();
            ready(animation);
            animation.updatePlaybackRate(2);
            animation.reverse();
            ready(animation);
            assertEquals(-2, animation.playbackRate(), 0);
        });
        test("When reversing fails, it should restore any previous pending playback rate", () -> {
            Animation animation = forEver();
            animation.currentTime(-200 * SEC);
            ready(animation);
            animation.updatePlaybackRate(2);
            assertInvalidState(animation::reverse);
            assertEquals(1, animation.playbackRate(), 0);
            ready(animation);
            assertEquals(2, animation.playbackRate(), 0);
        });
    }

    /** {@code createDiv(t).animate(null, 100 * MS_PER_SEC)}. */
    private Animation hundred() {
        return animate(createDiv(), 100 * SEC);
    }

    private Animation forEver() {
        return animate(createDiv(), EffectTiming.of(100 * SEC).iterations(Double.POSITIVE_INFINITY));
    }
}
