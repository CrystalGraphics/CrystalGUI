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
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.KeyframeEffect;

final class SettingTheStartTime extends WaapiPage {

    SettingTheStartTime() {
        super("web-animations/timing-model/animations/setting-the-start-time-of-an-animation.html");
        test("Setting the start time of an animation without an active timeline", () -> {
            Animation animation = stopped(none());
            assertNull(animation.currentTime());
            assertNull(animation.startTime());
            animation.currentTime(1000);
            assertTime(1000, animation.currentTime());
            assertNull(animation.startTime());
            animation.startTime(1000.0);
            assertTime(1000, animation.startTime());
            assertNull(animation.currentTime());
            animation.startTime(null);
            assertNull(animation.startTime());
            assertNull(animation.currentTime());
        });
        test("Setting an unresolved start time an animation without an active timeline does not clear the current time", () -> {
            Animation animation = stopped(none());
            assertNull(animation.currentTime());
            animation.currentTime(1000);
            assertTime(1000, animation.currentTime());
            assertNull(animation.startTime());
            animation.startTime(null);
            assertNull(animation.startTime());
            assertTime(1000, animation.currentTime());
        });
        test("Setting the start time clears the hold time", () -> {
            Animation animation = stopped(AnimationTimeline.AUTO);
            animation.currentTime(1000);
            assertTime(1000, animation.currentTime());
            animation.startTime(timelineTime() - 2000);
            assertTime(2000, animation.currentTime());
            assertEquals(PlayState.RUNNING, animation.playState());
        });
        test("Setting an unresolved start time sets the hold time", () -> {
            Animation animation = stopped(AnimationTimeline.AUTO);
            animation.startTime(timelineTime() - 1000);
            assertEquals(PlayState.RUNNING, animation.playState());
            assertTime(1000, animation.currentTime());
            animation.startTime(null);
            assertTime(1000, animation.currentTime());
            assertEquals(PlayState.PAUSED, animation.playState());
        });
        test("Setting the start time resolves a pending ready promise", () -> {
            Animation animation = stopped(AnimationTimeline.AUTO);
            animation.play();
            assertTrue(animation.pending() && animation.playState() == PlayState.RUNNING);
            CompletionStage<Animation> ready = animation.ready();
            animation.startTime(timelineTime());
            assertTrue(done(ready));
        });
        test("Setting the start time resolves a pending pause task", () -> {
            Animation animation = stopped(AnimationTimeline.AUTO);
            animation.startTime(timelineTime());
            animation.pause();
            assertTrue(animation.pending() && animation.playState() == PlayState.PAUSED);
            CompletionStage<Animation> ready = animation.ready();
            animation.startTime(null);
            assertTrue(done(ready));
        });
        test("Setting an unresolved start time on a play-pending animation makes it paused", () -> {
            Animation animation = stopped(AnimationTimeline.AUTO);
            animation.play();
            assertTrue(animation.pending());
            assertEquals(PlayState.RUNNING, animation.playState());
            assertNull(animation.startTime());
            animation.startTime(null);
            assertFalse(animation.pending());
            assertEquals(PlayState.PAUSED, animation.playState());
        });
        test("Setting the start time updates the finished state", () -> {
            Animation animation = stopped(AnimationTimeline.AUTO);
            animation.startTime(timelineTime() - 110 * SEC);
            assertEquals(PlayState.FINISHED, animation.playState());
            assertTrue(animation.currentTime() > animation.effect().computedTiming().endTime());
            double held = animation.currentTime();
            frames(1);
            assertTime(held, animation.currentTime());
        });
        test("Setting the start time of a play-pending animation applies a pending playback rate", () -> {
            Animation anim = hundred();
            assertTrue(anim.pending());
            assertEquals(PlayState.RUNNING, anim.playState());
            anim.updatePlaybackRate(2);
            assertEquals(1, anim.playbackRate(), 0);
            assertTrue(anim.pending());
            anim.startTime(timelineTime() - 25 * SEC);
            assertEquals(2, anim.playbackRate(), 0);
            assertFalse(anim.pending());
            assertTime(timelineTime() - 25 * SEC, anim.startTime());
            assertTime(50 * SEC, anim.currentTime());
        });
        test("Setting the start time of a playing animation applies a pending playback rate", () -> {
            Animation anim = hundred();
            ready(anim);
            anim.updatePlaybackRate(2);
            assertEquals(1, anim.playbackRate(), 0);
            assertTrue(anim.pending());
            anim.startTime(timelineTime() - 25 * SEC);
            assertEquals(2, anim.playbackRate(), 0);
            assertFalse(anim.pending());
            assertTime(timelineTime() - 25 * SEC, anim.startTime());
            assertTime(50 * SEC, anim.currentTime());
        });
        test("Setting the start time on a running animation updates the play state", () -> {
            Animation anim = hundred();
            ready(anim);
            anim.startTime(-200 * SEC);
            assertEquals(PlayState.FINISHED, anim.playState());
            assertTime(timelineTime() + 200 * SEC, anim.currentTime());
        });
        test("Setting the start time on a reverse running animation updates the play state", () -> {
            Animation anim = hundred();
            ready(anim);
            anim.currentTime(100 * SEC);
            assertEquals(PlayState.FINISHED, anim.playState());
            anim.playbackRate(-1);
            assertEquals(PlayState.RUNNING, anim.playState());
            anim.startTime(-200 * SEC);
            assertEquals(PlayState.FINISHED, anim.playState());
            assertTime(-timelineTime() - 200 * SEC, anim.currentTime());
        });
        leaveOut("Validate different value types that can be used to set start time");
    }

    /** {@code new Animation(new KeyframeEffect(createDiv(t), null, 100 * MS_PER_SEC), timeline)}. */
    private Animation stopped(AnimationTimeline timeline) {
        return new Animation(new KeyframeEffect(createDiv(), List.of(), EffectTiming.of(100 * SEC)), timeline);
    }

    private static AnimationTimeline none() {
        return AnimationTimeline.parse("none");
    }

    private Animation hundred() {
        return animate(createDiv(), 100 * SEC);
    }
}
