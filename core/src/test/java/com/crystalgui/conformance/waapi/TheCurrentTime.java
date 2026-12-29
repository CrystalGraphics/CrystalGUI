package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertNull;

import java.util.List;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.AnimationTimeline;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.KeyframeEffect;

final class TheCurrentTime extends WaapiPage {

    TheCurrentTime() {
        super("web-animations/timing-model/animations/the-current-time-of-an-animation.html");
        test("The current time returns the hold time when set", () -> {
            Animation animation = idle(createDiv(), EffectTiming.of(100 * SEC));
            animation.play();
            assertTime(0, animation.currentTime());
        });
        test("The current time is unresolved when there is no associated timeline (and no hold time is set)", () -> {
            Animation animation = new Animation(new KeyframeEffect(createDiv(), List.of(), EffectTiming.of(100 * SEC)),
                    AnimationTimeline.parse("none"));
            frame(16);
            assertNull(animation.currentTime());
        });
        test("The current time is unresolved when the start time is unresolved (and no hold time is set)", () -> {
            Animation animation = idle(createDiv(), EffectTiming.of(100 * SEC));
            animation.startTime(null);
            assertNull(animation.currentTime());
        });
        test("The current time is calculated from the timeline time, start time and playback rate", () -> {
            Animation animation = idle(createDiv(), EffectTiming.of(100 * SEC));
            animation.playbackRate(2);
            animation.startTime(timelineTime() - 25 * SEC);
            assertTime((timelineTime() - animation.startTime()) * animation.playbackRate(), animation.currentTime());
        });
        test("The current time does not progress if playback rate is 0", () -> {
            Animation animation = hundred();
            animation.playbackRate(0);
            ready(animation);
            frames(1);
            assertTime(0, animation.currentTime());
        });
    }

    private Animation hundred() {
        return animate(createDiv(), 100 * SEC);
    }
}
