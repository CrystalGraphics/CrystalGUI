package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.Animation.PlayState;
import com.crystalgui.style.animation.AnimationTimeline;

final class SeamlesslyUpdatingThePlaybackRate extends WaapiPage {

    SeamlesslyUpdatingThePlaybackRate() {
        super("web-animations/timing-model/animations/seamlessly-updating-the-playback-rate-of-an-animation.html");
        test("Updating the playback rate maintains the current time", () -> {
            Animation animation = hundred();
            ready(animation);
            animation.currentTime(50 * SEC);
            animation.updatePlaybackRate(0.5);
            ready(animation);
            assertTrue(animation.currentTime() >= 50 * SEC);
            animation.updatePlaybackRate(2);
            ready(animation);
            assertTrue(animation.currentTime() < 100 * SEC);
        });
        test("Updating the playback rate to zero on a running animation maintains the current time", () -> {
            Animation animation = hundred();
            ready(animation);
            animation.currentTime(50 * SEC);
            animation.updatePlaybackRate(0);
            ready(animation);
            assertEquals(0, animation.playbackRate(), 0);
            double held = animation.currentTime();
            assertTrue(held >= 50 * SEC);
            frames(2);
            assertTime(held, animation.currentTime());
        });
        test("Updating the playback rate while running makes the animation pending", () -> {
            Animation animation = hundred();
            ready(animation);
            assertFalse(animation.pending());
            animation.updatePlaybackRate(2);
            assertTrue(animation.pending());
        });
        test("Updating the playback rate on a play-pending animation maintains the current time", () -> {
            Animation animation = hundred();
            animation.currentTime(50 * SEC);
            assertTrue(animation.pending());
            animation.updatePlaybackRate(0.5);
            assertTime(50 * SEC, animation.currentTime());
            ready(animation);
            assertTrue(animation.currentTime() >= 50 * SEC);
        });
        test("Updating the playback rate on a pause-pending animation maintains the current time", () -> {
            Animation animation = hundred();
            animation.currentTime(50 * SEC);
            ready(animation);
            animation.pause();
            animation.updatePlaybackRate(0.5);
            assertTrue(animation.currentTime() >= 50 * SEC);
        });
        test("If a pending playback rate is set multiple times, the latest wins", () -> {
            Animation animation = hundred();
            animation.updatePlaybackRate(2);
            animation.updatePlaybackRate(3);
            animation.updatePlaybackRate(4);
            assertEquals(1, animation.playbackRate(), 0);
            ready(animation);
            assertEquals(4, animation.playbackRate(), 0);
        });
        test("In the idle state, the playback rate is applied immediately", () -> {
            Animation animation = hundred();
            animation.cancel();
            animation.updatePlaybackRate(2);
            assertEquals(2, animation.playbackRate(), 0);
            assertFalse(animation.pending());
        });
        test("In the paused state, the playback rate is applied immediately", () -> {
            Animation animation = hundred();
            animation.pause();
            ready(animation);
            animation.updatePlaybackRate(2);
            assertEquals(2, animation.playbackRate(), 0);
            assertFalse(animation.pending());
        });
        test("Updating the playback rate on a finished animation maintains the current time", () -> {
            Animation animation = hundred();
            animation.finish();
            assertTime(100 * SEC, animation.currentTime());
            assertFalse(animation.pending());
            animation.updatePlaybackRate(2);
            assertEquals(2, animation.playbackRate(), 0);
            assertTime(100 * SEC, animation.currentTime());
            assertFalse(animation.pending());
        });
        test("Updating the playback rate to zero on a finished animation maintains the current time", () -> {
            Animation animation = hundred();
            animation.finish();
            assertTime(100 * SEC, animation.currentTime());
            assertFalse(animation.pending());
            animation.updatePlaybackRate(0);
            assertEquals(0, animation.playbackRate(), 0);
            assertTime(100 * SEC, animation.currentTime());
            assertFalse(animation.pending());
        });
        test("Updating the playback rate to zero on a finished animation sets the start time to the timeline time", () -> {
            Animation animation = hundred();
            animation.finish();
            assertFalse(animation.pending());
            animation.updatePlaybackRate(0);
            assertEquals(0, animation.playbackRate(), 0);
            assertTime(timelineTime(), animation.startTime());
        });
        test("Updating the negative playback rate with the unresolved current time and a positive infinite associated effect end should not throw an exception", () -> {
            Animation animation = hundred();
            ready(animation);
            animation.timeline(AnimationTimeline.parse("none"));
            animation.startTime(0.0);
            assertNull(animation.currentTime());
            assertEquals(PlayState.RUNNING, animation.playState());
            animation.effect().updateTiming(animation.effect().timing().endDelay(1e38));
            animation.updatePlaybackRate(-1);
            assertEquals(-1, animation.playbackRate(), 0);
            assertFalse(animation.pending());
        });
    }

    private Animation hundred() {
        return animate(createDiv(), 100 * SEC);
    }
}
