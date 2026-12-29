package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.List;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.Animation.PlayState;
import com.crystalgui.style.animation.AnimationTimeline;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.KeyframeEffect;

final class SettingTheTimeline extends WaapiPage {

    SettingTheTimeline() {
        super("web-animations/timing-model/animations/setting-the-timeline-of-an-animation.html");
        test("After setting timeline on paused animation it is still paused", () -> {
            Animation animation = stopped(none());
            animation.currentTime(50 * SEC);
            assertEquals(PlayState.PAUSED, animation.playState());
            animation.timeline(AnimationTimeline.AUTO);
            assertEquals(PlayState.PAUSED, animation.playState());
            assertTime(50 * SEC, animation.currentTime());
        });
        test("After setting timeline on animation paused outside active interval it is still paused", () -> {
            Animation animation = stopped(none());
            animation.currentTime(200 * SEC);
            assertEquals(PlayState.PAUSED, animation.playState());
            animation.timeline(AnimationTimeline.AUTO);
            assertEquals(PlayState.PAUSED, animation.playState());
            assertTime(200 * SEC, animation.currentTime());
        });
        test("After setting timeline on an idle animation without a start time it is still idle", () -> {
            Animation animation = stopped(none());
            assertEquals(PlayState.IDLE, animation.playState());
            animation.timeline(AnimationTimeline.AUTO);
            assertEquals(PlayState.IDLE, animation.playState());
        });
        test("After transitioning from a null timeline on an animation with a start time it is still running", () -> {
            Animation animation = stopped(none());
            animation.startTime(timelineTime());
            assertEquals(PlayState.RUNNING, animation.playState());
            animation.timeline(AnimationTimeline.AUTO);
            assertEquals(PlayState.RUNNING, animation.playState());
        });
        test("After transitioning from a null timeline on an animation with a sufficiently ancient start time it is finished", () -> {
            Animation animation = stopped(none());
            animation.startTime(timelineTime() - 200 * SEC);
            assertEquals(PlayState.RUNNING, animation.playState());
            animation.timeline(AnimationTimeline.AUTO);
            assertEquals(PlayState.FINISHED, animation.playState());
        });
        test("After setting timeline on a play-pending animation it begins playing after pending", () -> {
            Animation animation = stopped(none());
            animation.play();
            assertTrue(animation.pending() && animation.playState() == PlayState.RUNNING);
            animation.timeline(AnimationTimeline.AUTO);
            assertTrue(animation.pending() && animation.playState() == PlayState.RUNNING);
            ready(animation);
            assertTrue(!animation.pending() && animation.playState() == PlayState.RUNNING);
        });
        test("After setting timeline on a pause-pending animation it becomes paused after pending", () -> {
            Animation animation = stopped(none());
            animation.startTime(timelineTime());
            animation.pause();
            animation.timeline(none());
            assertTrue(animation.pending() && animation.playState() == PlayState.PAUSED);
            animation.timeline(AnimationTimeline.AUTO);
            assertTrue(animation.pending() && animation.playState() == PlayState.PAUSED);
            ready(animation);
            assertTrue(!animation.pending() && animation.playState() == PlayState.PAUSED);
        });
        test("After clearing timeline on paused animation it is still paused", () -> {
            Animation animation = stopped(AnimationTimeline.AUTO);
            animation.currentTime(50 * SEC);
            assertFalse(animation.pending());
            assertEquals(PlayState.PAUSED, animation.playState());
            animation.timeline(none());
            assertFalse(animation.pending());
            assertEquals(PlayState.PAUSED, animation.playState());
            assertTime(50 * SEC, animation.currentTime());
        });
        test("After clearing timeline on finished animation it is running", () -> {
            Animation animation = stopped(AnimationTimeline.AUTO);
            double start = timelineTime() - 200 * SEC;
            animation.startTime(start);
            assertEquals(PlayState.FINISHED, animation.playState());
            animation.timeline(none());
            assertEquals(PlayState.RUNNING, animation.playState());
            assertTime(start, animation.startTime());
        });
        test("After clearing timeline on running animation it is still running", () -> {
            Animation animation = stopped(AnimationTimeline.AUTO);
            double start = timelineTime() - 50 * SEC;
            animation.startTime(start);
            assertEquals(PlayState.RUNNING, animation.playState());
            animation.timeline(none());
            assertEquals(PlayState.RUNNING, animation.playState());
            assertTime(start, animation.startTime());
        });
        test("After clearing timeline on idle animation it is still idle", () -> {
            Animation animation = stopped(AnimationTimeline.AUTO);
            assertEquals(PlayState.IDLE, animation.playState());
            animation.timeline(none());
            assertEquals(PlayState.IDLE, animation.playState());
            assertNull(animation.startTime());
        });
        test("After clearing timeline on play-pending animation it is still pending", () -> {
            Animation animation = hundred();
            assertTrue(animation.pending() && animation.playState() == PlayState.RUNNING);
            animation.timeline(none());
            assertTrue(animation.pending() && animation.playState() == PlayState.RUNNING);
        });
        test("After clearing and re-setting timeline on play-pending animation it begins to play", () -> {
            Animation animation = hundred();
            animation.timeline(none());
            animation.timeline(AnimationTimeline.AUTO);
            assertTrue(animation.pending() && animation.playState() == PlayState.RUNNING);
            ready(animation);
            assertTrue(!animation.pending() && animation.playState() == PlayState.RUNNING);
        });
        test("After clearing timeline on a pause-pending animation it is still pending", () -> {
            Animation animation = stopped(AnimationTimeline.AUTO);
            animation.startTime(timelineTime());
            animation.pause();
            assertTrue(animation.pending() && animation.playState() == PlayState.PAUSED);
            animation.timeline(none());
            assertTrue(animation.pending() && animation.playState() == PlayState.PAUSED);
        });
        test("After clearing and re-setting timeline on a pause-pending animation it completes pausing", () -> {
            Animation animation = stopped(AnimationTimeline.AUTO);
            animation.startTime(timelineTime());
            animation.pause();
            animation.timeline(none());
            animation.timeline(AnimationTimeline.AUTO);
            assertTrue(animation.pending() && animation.playState() == PlayState.PAUSED);
            ready(animation);
            assertTrue(!animation.pending() && animation.playState() == PlayState.PAUSED);
        });
        test("After clearing and re-setting timeline on an animation in the middle of an aborted pause, it continues playing using the same start time", () -> {
            Animation animation = stopped(AnimationTimeline.AUTO);
            double start = timelineTime() - 50 * SEC;
            animation.startTime(start);
            animation.pause();
            animation.play();
            animation.timeline(none());
            animation.timeline(AnimationTimeline.AUTO);
            ready(animation);
            assertTime(start, animation.startTime());
        });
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
