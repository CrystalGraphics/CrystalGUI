package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.List;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.AnimationTimeline;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.KeyframeEffect;

final class OverallProgress extends WaapiPage {

    OverallProgress() {
        super("web-animations/interfaces/Animation/overallProgress.html");
        test("overallProgress of a newly created animation without an effect is unresolved", () -> {
            Animation animation = Animation.idle(createDiv());
            animation.effect(null);
            animation.startTime(timelineTime());
            assertTime(0, animation.currentTime());
            assertNull(animation.overallProgress());
        });
        test("overallProgress of an animation whose currentTime is unresolved is unresolved.", () -> {
            Animation animation = new Animation(new KeyframeEffect(createDiv(), List.of(), EffectTiming.auto()),
                    AnimationTimeline.parse("none"));
            assertNull(animation.currentTime());
            assertNull(animation.overallProgress());
        });
        test("overallProgress of an animation whose effect's endTime is zero is zero if its currentTime is negative.", () -> {
            Animation animation = new Animation(new KeyframeEffect(createDiv(), List.of(), EffectTiming.of(0)),
                    AnimationTimeline.AUTO);
            animation.startTime(timelineTime() + 20 * SEC);
            assertTrue(animation.currentTime() < 0);
            assertEquals(0, animation.overallProgress(), 0.01);
        });
        test("overallProgress of an animation whose effect's endTime is zero is one if its currentTime is non-negative.", () -> {
            Animation animation = new Animation(new KeyframeEffect(createDiv(), List.of(), EffectTiming.of(0)),
                    AnimationTimeline.AUTO);
            animation.startTime(timelineTime());
            assertTime(0, animation.currentTime());
            assertEquals(1, animation.overallProgress(), 0.01);
            animation.startTime(timelineTime() - 20 * SEC);
            assertTrue(animation.currentTime() > 0);
            assertEquals(1, animation.overallProgress(), 0.01);
        });
        test("overallProgress of an animation whose effect's endTime is infinity is zero.", () -> {
            Animation animation = new Animation(new KeyframeEffect(createDiv(), List.of(), EffectTiming.of(Double.POSITIVE_INFINITY)),
                    AnimationTimeline.AUTO);
            animation.startTime(timelineTime() - 20 * SEC);
            assertTrue(animation.currentTime() > 0);
            assertEquals(0, animation.overallProgress(), 0.01);
        });
        test("overallProgress of an animation is calculated by currentTime / effect endTime.", () -> {
            Animation animation = new Animation(new KeyframeEffect(createDiv(), List.of(), EffectTiming.of(200 * SEC)),
                    AnimationTimeline.AUTO);
            animation.playbackRate(2);
            animation.startTime(timelineTime() - 50 * SEC);
            assertTime(100 * SEC, animation.currentTime());
            assertEquals(0.5, animation.overallProgress(), 0.01);
            animation.startTime(timelineTime() - 100 * SEC);
            assertTime(200 * SEC, animation.currentTime());
            assertEquals(1, animation.overallProgress(), 0.01);
            animation.startTime(timelineTime() - 150 * SEC);
            assertTime(300 * SEC, animation.currentTime());
            assertEquals(1, animation.overallProgress(), 0.01);
        });
    }
}
