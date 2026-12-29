package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import java.util.List;
import java.util.function.UnaryOperator;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.KeyframeEffect;

final class ActiveTime extends WaapiPage {

    ActiveTime() {
        super("web-animations/timing-model/animation-effects/active-time.html");
        test("Active time in before phase", () -> {
            for (EffectTiming.Fill fill : new EffectTiming.Fill[] {EffectTiming.Fill.NONE, EffectTiming.Fill.BACKWARDS,
                    EffectTiming.Fill.FORWARDS, EffectTiming.Fill.BOTH}) {
                Double expected = fill == EffectTiming.Fill.BACKWARDS || fill == EffectTiming.Fill.BOTH ? 0.0 : null;
                assertEquals(expected, progress(timed(EffectTiming.auto().delay(1).fill(fill))));
            }
        });
        test("Active time in active phase and no start delay is the local time", () -> {
            Animation animation = timed(EffectTiming.of(1000));
            animation.currentTime(500);
            assertTime(0.5, progress(animation));
        });
        test("Active time in active phase and positive start delay is the local time minus the start delay", () -> {
            Animation animation = timed(EffectTiming.of(1000).delay(500));
            animation.currentTime(1000);
            assertTime(0.5, progress(animation));
        });
        test("Active time in active phase and negative start delay is the local time minus the start delay", () -> {
            assertTime(0.5, progress(timed(EffectTiming.of(1000).delay(-500))));
        });
        test("Active time in after phase with no fill is unresolved", () -> {
            assertNull(progress(timed(EffectTiming.auto())));
        });
        test("Active time in after phase with backwards-only fill is unresolved", () -> {
            assertNull(progress(timed(EffectTiming.auto().fill(EffectTiming.Fill.BACKWARDS))));
        });
        test("Active time in after phase with forwards fill is the active duration", () -> {
            Animation animation = timed(EffectTiming.of(1000).iterations(2.3).delay(500).fill(EffectTiming.Fill.FORWARDS));
            animation.finish();
            assertTime(2, iteration(animation));
            assertTime(0.3, progress(animation));
        });
        test("Active time in after phase with forwards fill, zero-duration, and  infinite iteration count is the active duration", () -> {
            Animation animation = timed(EffectTiming.of(0).iterations(Double.POSITIVE_INFINITY).fill(EffectTiming.Fill.FORWARDS));
            animation.finish();
            assertTime(Double.POSITIVE_INFINITY, iteration(animation));
            assertTime(1, progress(animation));
        });
        test("Active time in after phase with forwards fill and positive end delay is the active duration", () -> {
            Animation animation = timed(EffectTiming.of(1000).iterations(2.3).delay(500).fill(EffectTiming.Fill.FORWARDS).endDelay(4000));
            animation.finish();
            assertTime(2, iteration(animation));
            assertTime(0.3, progress(animation));
        });
        test("Active time in after phase with forwards fill and negative end delay is the active duration + end delay", () -> {
            Animation animation = timed(EffectTiming.of(1000).iterations(2.3).delay(500).fill(EffectTiming.Fill.FORWARDS).endDelay(-800));
            animation.finish();
            assertTime(1, iteration(animation));
            assertTime(0.5, progress(animation));
        });
        test("Active time in after phase with forwards fill and negative end delay greater in magnitude than the active duration is zero", () -> {
            Animation animation = timed(EffectTiming.of(1000).iterations(2.3).delay(500).fill(EffectTiming.Fill.FORWARDS).endDelay(-2500));
            animation.finish();
            assertTime(0, iteration(animation));
            assertTime(0, progress(animation));
        });
        test("Active time in after phase with forwards fill and negative end delay greater in magnitude than the sum of the active duration and start delay is zero", () -> {
            Animation animation = timed(EffectTiming.of(1000).iterations(2.3).delay(500).fill(EffectTiming.Fill.FORWARDS).endDelay(-4000));
            animation.finish();
            assertTime(0, iteration(animation));
            assertTime(0, progress(animation));
        });
        test("Active time in after phase with 'both' fill is the active duration", () -> {
            Animation animation = timed(EffectTiming.of(1000).iterations(2.3).delay(500).fill(EffectTiming.Fill.BOTH));
            animation.finish();
            assertTime(2, iteration(animation));
            assertTime(0.3, progress(animation));
        });
        test("Active time when the local time is unresolved, is unresolved", () -> {
            assertNull(new KeyframeEffect(createDiv(), List.of(), EffectTiming.of(1)).computedTiming().progress());
        });
    }

    private Animation timed(EffectTiming timing) {
        return animate(createDiv(), timing);
    }

    private static Double progress(Animation animation) {
        return animation.effect().computedTiming().progress();
    }

    private static Double iteration(Animation animation) {
        return animation.effect().computedTiming().currentIteration();
    }

    private static void update(Animation animation, UnaryOperator<EffectTiming> change) {
        animation.effect().updateTiming(change.apply(animation.effect().timing()));
    }
}
