package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.List;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.AnimationTimeline;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.KeyframeEffect;

final class PendingInterface extends WaapiPage {

    PendingInterface() {
        super("web-animations/interfaces/Animation/pending.html");
        test("reports true -> false when initially played", () -> {
            Animation animation = plain();
            assertTrue(animation.pending());
            ready(animation);
            assertFalse(animation.pending());
        });
        test("reports true -> false when paused", () -> {
            Animation animation = plain();
            animation.pause();
            assertTrue(animation.pending());
            ready(animation);
            assertFalse(animation.pending());
        });
        test("reports true -> true when played without a timeline", () -> {
            Animation animation = new Animation(new KeyframeEffect(createDiv(), List.of(), EffectTiming.of(100 * SEC)),
                    AnimationTimeline.parse("none"));
            animation.play();
            assertTrue(animation.pending());
            frames(2);
            assertTrue(animation.pending());
        });
        test("reports true -> true when paused without a timeline", () -> {
            Animation animation = new Animation(new KeyframeEffect(createDiv(), List.of(), EffectTiming.of(100 * SEC)),
                    AnimationTimeline.parse("none"));
            animation.pause();
            assertTrue(animation.pending());
            frames(2);
            assertTrue(animation.pending());
        });
    }

    private Animation plain() {
        return animate(createDiv(), 100 * SEC);
    }
}
