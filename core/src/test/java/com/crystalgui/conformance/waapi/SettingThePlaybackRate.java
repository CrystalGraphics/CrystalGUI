package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;


import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.Animation.PlayState;
import com.crystalgui.style.animation.EffectTiming;

final class SettingThePlaybackRate extends WaapiPage {

    SettingThePlaybackRate() {
        super("web-animations/timing-model/animations/setting-the-playback-rate-of-an-animation.html");
        test("The playback rate affects the rate of progress of the current time", () -> {
            Animation animation = hundred();
            animation.playbackRate(2);
            ready(animation);
            double at = animation.currentTime(), timeline = timelineTime();
            frames(1);
            assertEquals((timelineTime() - timeline) * animation.playbackRate(), animation.currentTime() - at, 0.001);
        });
        test("Setting the playback rate while play-pending preserves the current time", () -> {
            Animation animation = hundred();
            animation.currentTime(50 * SEC);
            animation.playbackRate(2);
            assertTime(50 * SEC, animation.currentTime());
        });
        test("Setting the playback rate while playing preserves the current time", () -> {
            Animation animation = hundred();
            animation.currentTime(50 * SEC);
            ready(animation);
            animation.playbackRate(2);
            assertTrue(animation.currentTime() >= 50 * SEC);
            assertTrue(animation.currentTime() < 100 * SEC);
        });
        test("Setting the playback rate should clear any pending playback rate", () -> {
            Animation animation = hundred();
            animation.currentTime(50 * SEC);
            animation.updatePlaybackRate(2);
            animation.playbackRate(1);
            ready(animation);
            assertEquals(1, animation.playbackRate(), 0);
        });
        test("Setting the playback rate while paused preserves the current time and state", () -> {
            Animation animation = hundred();
            animation.currentTime(50 * SEC);
            animation.pause();
            ready(animation);
            animation.playbackRate(2);
            assertEquals(PlayState.PAUSED, animation.playState());
            assertTime(50 * SEC, animation.currentTime());
        });
        test("Setting the playback rate while finished preserves the current time", () -> {
            Animation animation = hundred();
            animation.currentTime(150 * SEC);
            ready(animation);
            animation.playbackRate(2);
            assertEquals(PlayState.FINISHED, animation.playState());
            assertTime(150 * SEC, animation.currentTime());
        });
        test("Reversing the playback rate while finished restarts the animation", () -> {
            Animation animation = hundred();
            animation.currentTime(150 * SEC);
            ready(animation);
            assertEquals(PlayState.FINISHED, animation.playState());
            animation.playbackRate(-1);
            assertEquals(PlayState.RUNNING, animation.playState());
            assertTime(150 * SEC, animation.currentTime());
            frames(2);
            assertTrue(animation.currentTime() < 150 * SEC);
        });
        test("Setting a zero playback rate while running preserves the current time", () -> {
            Animation animation = hundred();
            ready(animation);
            animation.currentTime(50 * SEC);
            animation.playbackRate(0);
            assertEquals(PlayState.RUNNING, animation.playState());
            frames(2);
            assertTime(50 * SEC, animation.currentTime());
        });
    }

    private Animation hundred() {
        return animate(createDiv(), 100 * SEC);
    }
}
