package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.Animation.PlayState;
import com.crystalgui.style.animation.EffectTiming;

final class PlayStates extends WaapiPage {

    PlayStates() {
        super("web-animations/timing-model/animations/play-states.html");
        test("reports 'idle' for an animation with an unresolved current time and no pending tasks", () -> {
            Animation animation = idle(createDiv(), EffectTiming.of(100 * SEC));
            assertNull(animation.currentTime());
            assertEquals(PlayState.IDLE, animation.playState());
        });
        test("reports 'paused' for an animation with a pending pause task", () -> {
            Animation animation = animate(createDiv(), 100 * SEC);
            animation.pause();
            assertEquals(PlayState.PAUSED, animation.playState());
        });
        test("reports 'paused' for an animation with a resolved current time and unresolved start time", () -> {
            Animation animation = idle(createDiv(), EffectTiming.of(100 * SEC));
            animation.currentTime(0);
            assertNull(animation.startTime());
            assertEquals(PlayState.PAUSED, animation.playState());
        });
        test("reports 'running' for an animation with a resolved start time and current time", () -> {
            Animation animation = started();
            assertNotNull(animation.currentTime());
            assertEquals(PlayState.RUNNING, animation.playState());
        });
        test("reports 'finished' when playback rate > 0 and current time = target effect end", () -> {
            Animation animation = started();
            animation.currentTime(100 * SEC);
            assertEquals(PlayState.FINISHED, animation.playState());
        });
        test("reports 'running' when playback rate = 0 and current time = target effect end", () -> {
            Animation animation = started();
            animation.playbackRate(0);
            animation.currentTime(100 * SEC);
            assertEquals(PlayState.RUNNING, animation.playState());
        });
        test("reports 'running' when playback rate < 0 and current time = target effect end", () -> {
            Animation animation = started();
            animation.playbackRate(-1);
            animation.currentTime(100 * SEC);
            assertEquals(PlayState.RUNNING, animation.playState());
        });
        test("reports 'running' when playback rate > 0 and current time = 0", () -> {
            Animation animation = started();
            animation.currentTime(0);
            assertEquals(PlayState.RUNNING, animation.playState());
        });
        test("reports 'running' when playback rate = 0 and current time = 0", () -> {
            Animation animation = started();
            animation.playbackRate(0);
            animation.currentTime(0);
            assertEquals(PlayState.RUNNING, animation.playState());
        });
        test("reports 'finished' when playback rate < 0 and current time = 0", () -> {
            Animation animation = started();
            animation.playbackRate(-1);
            animation.currentTime(0);
            assertEquals(PlayState.FINISHED, animation.playState());
        });
        test("reports 'finished' when playback rate > 0 and current time = target effect end and there is a pending play task", () -> {
            Animation animation = animate(createDiv(), 0);
            assertNull(animation.startTime());
            assertEquals(PlayState.FINISHED, animation.playState());
        });
        test("reports 'running' when playback rate > 0 and current time < target effect end and there is a pending play task", () -> {
            Animation animation = animate(createDiv(), 100 * SEC);
            assertNull(animation.startTime());
            assertEquals(PlayState.RUNNING, animation.playState());
        });
        test("reports 'running' for a play-pending animation", () -> {
            Animation animation = animate(createDiv(), 100 * SEC);
            assertEquals(PlayState.RUNNING, animation.playState());
            assertTrue(animation.pending());
        });
        test("reports 'paused' for a pause-pending animation", () -> {
            Animation animation = animate(createDiv(), 100 * SEC);
            animation.pause();
            assertEquals(PlayState.PAUSED, animation.playState());
            assertTrue(animation.pending());
        });
        test("reports 'finished' for a finished-pending animation", () -> {
            Animation animation = animate(createDiv(), 0);
            assertEquals(PlayState.FINISHED, animation.playState());
            assertTrue(animation.pending());
        });
        test("reports the play state based on the pending playback rate", () -> {
            Animation animation = animate(createDiv(), 100 * SEC);
            animation.updatePlaybackRate(-1);
            animation.play();
            assertEquals(PlayState.RUNNING, animation.playState());
            assertTrue(animation.pending());
        });
    }

    private Animation started() {
        Animation animation = idle(createDiv(), EffectTiming.of(100 * SEC));
        animation.startTime(timelineTime());
        return animation;
    }
}
