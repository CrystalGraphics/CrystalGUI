package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.List;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.AnimationTimeline;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.KeyframeEffect;

final class StartTimeInterface extends WaapiPage {

    StartTimeInterface() {
        super("web-animations/interfaces/Animation/startTime.html");
        test("startTime of a newly created (idle) animation is unresolved", () -> {
            Animation animation = new Animation(new KeyframeEffect(createDiv(), List.of(), EffectTiming.auto()),
                    AnimationTimeline.AUTO);
            assertNull(animation.startTime());
        });
        test("startTime of a play-pending animation is unresolved", () -> {
            Animation animation = new Animation(new KeyframeEffect(createDiv(), List.of(), EffectTiming.auto()),
                    AnimationTimeline.AUTO);
            animation.play();
            assertNull(animation.startTime());
        });
        test("startTime of a pause-pending animation is unresolved", () -> {
            Animation animation = new Animation(new KeyframeEffect(createDiv(), List.of(), EffectTiming.auto()),
                    AnimationTimeline.AUTO);
            animation.pause();
            assertNull(animation.startTime());
        });
        test("startTime of a play-pending animation created using Element.animate shortcut is unresolved", () -> {
            assertNull(animate(createDiv(), EffectTiming.auto()).startTime());
        });
        test("startTime is resolved when running", () -> {
            Animation animation = plain();
            ready(animation);
            assertTrue(animation.startTime() >= 0);
        });
        test("startTime and currentTime are unresolved when animation is cancelled", () -> {
            Animation animation = plain();
            animation.cancel();
            assertNull(animation.startTime());
            assertNull(animation.currentTime());
        });
    }

    private Animation plain() {
        return animate(createDiv(), 100 * SEC);
    }
}
