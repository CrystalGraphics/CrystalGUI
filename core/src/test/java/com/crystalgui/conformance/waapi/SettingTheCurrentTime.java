package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;


import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.Animation.PlayState;
import com.crystalgui.style.animation.EffectTiming;

final class SettingTheCurrentTime extends WaapiPage {

    SettingTheCurrentTime() {
        super("web-animations/timing-model/animations/setting-the-current-time-of-an-animation.html");
        test("Setting the current time of a pausing animation applies a pending playback rate", () -> {
            Animation anim = hundred();
            ready(anim);
            anim.pause();
            assertTrue(anim.pending());
            assertEquals(PlayState.PAUSED, anim.playState());
            anim.updatePlaybackRate(2);
            assertEquals(1, anim.playbackRate(), 0);
            anim.currentTime(50 * SEC);
            assertEquals(2, anim.playbackRate(), 0);
            assertFalse(anim.pending());
            assertTime(50 * SEC, anim.currentTime());
        });
        test("Setting the current time after the end with a positive playback rate", () -> {
            Animation anim = hundred();
            ready(anim);
            anim.currentTime(200 * SEC);
            assertEquals(PlayState.FINISHED, anim.playState());
            assertTime(200 * SEC, anim.currentTime());
        });
        test("Setting a negative current time with a positive playback rate", () -> {
            Animation anim = hundred();
            ready(anim);
            anim.currentTime(-100 * SEC);
            assertEquals(PlayState.RUNNING, anim.playState());
            assertTime(-100 * SEC, anim.currentTime());
            frames(2);
            assertTrue(anim.currentTime() > -100 * SEC);
        });
        test("Setting the current time after the end with a negative playback rate", () -> {
            Animation anim = hundred();
            anim.updatePlaybackRate(-1);
            ready(anim);
            anim.currentTime(200 * SEC);
            assertEquals(PlayState.RUNNING, anim.playState());
            assertTime(200 * SEC, anim.currentTime());
            frames(2);
            assertTrue(anim.currentTime() < 200 * SEC);
        });
        test("Setting a negative current time with a negative playback rate", () -> {
            Animation anim = hundred();
            anim.updatePlaybackRate(-1);
            ready(anim);
            anim.currentTime(-100 * SEC);
            assertEquals(PlayState.FINISHED, anim.playState());
            assertTime(-100 * SEC, anim.currentTime());
        });
        test("Setting the current time on an animation with a zero playback rate", () -> {
            Animation anim = hundred();
            anim.updatePlaybackRate(0);
            ready(anim);
            anim.currentTime(200 * SEC);
            assertEquals(PlayState.RUNNING, anim.playState());
            assertTime(200 * SEC, anim.currentTime());
            frames(2);
            assertTime(200 * SEC, anim.currentTime());
            anim.currentTime(-200 * SEC);
            assertEquals(PlayState.RUNNING, anim.playState());
            assertTime(-200 * SEC, anim.currentTime());
            frames(2);
            assertTime(-200 * SEC, anim.currentTime());
        });
        leaveOut("Setting the current time of a pending animation to unresolved does not throw a TypeError");
        leaveOut("Setting the current time of a playing animation to unresolved throws a TypeError");
        leaveOut("Setting the current time of a paused animation to unresolved throws a TypeError");
        leaveOut("Validate different value types that can be used to set current time");
    }

    private Animation hundred() {
        return animate(createDiv(), 100 * SEC);
    }
}
