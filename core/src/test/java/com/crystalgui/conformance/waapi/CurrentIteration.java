package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import java.util.function.UnaryOperator;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.AnimationEffect;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;

final class CurrentIteration extends WaapiPage {

    CurrentIteration() {
        super("web-animations/timing-model/animation-effects/current-iteration.html");
        test("Test currentIteration during before and after phase when fill is none", () -> {
            Animation animation = animate(createDiv(), EffectTiming.auto().delay(1), Keyframe.at(0).set("opacity", "0"),
                    Keyframe.at(1).set("opacity", "1"));
            assertNull(iteration(animation));
            finished(animation);
            assertNull(iteration(animation));
        });
        test("Test zero iterations: iterations:0 iterationStart:0 duration:0 delay:1 fill:both", () -> {
            phases(EffectTiming.auto().iterations(0).iterationStart(0).duration(0).delay(1).fill(EffectTiming.Fill.BOTH), 1, true, 0, null, 0.0);
        });
        test("Test zero iterations: iterations:0 iterationStart:0 duration:100 delay:1 fill:both", () -> {
            phases(EffectTiming.auto().iterations(0).iterationStart(0).duration(100).delay(1).fill(EffectTiming.Fill.BOTH), 1, true, 0, null, 0.0);
        });
        test("Test zero iterations: iterations:0 iterationStart:0 duration:Infinity delay:1 fill:both", () -> {
            phases(EffectTiming.auto().iterations(0).iterationStart(0).duration(Double.POSITIVE_INFINITY).delay(1).fill(EffectTiming.Fill.BOTH), 1, true, 0, null, 0.0);
        });
        test("Test zero iterations: iterations:0 iterationStart:2.5 duration:0 delay:1 fill:both", () -> {
            phases(EffectTiming.auto().iterations(0).iterationStart(2.5).duration(0).delay(1).fill(EffectTiming.Fill.BOTH), 1, true, 2, null, 2.0);
        });
        test("Test zero iterations: iterations:0 iterationStart:2.5 duration:100 delay:1 fill:both", () -> {
            phases(EffectTiming.auto().iterations(0).iterationStart(2.5).duration(100).delay(1).fill(EffectTiming.Fill.BOTH), 1, true, 2, null, 2.0);
        });
        test("Test zero iterations: iterations:0 iterationStart:2.5 duration:Infinity delay:1 fill:both", () -> {
            phases(EffectTiming.auto().iterations(0).iterationStart(2.5).duration(Double.POSITIVE_INFINITY).delay(1).fill(EffectTiming.Fill.BOTH), 1, true, 2, null, 2.0);
        });
        test("Test zero iterations: iterations:0 iterationStart:3 duration:0 delay:1 fill:both", () -> {
            phases(EffectTiming.auto().iterations(0).iterationStart(3).duration(0).delay(1).fill(EffectTiming.Fill.BOTH), 1, true, 3, null, 3.0);
        });
        test("Test zero iterations: iterations:0 iterationStart:3 duration:100 delay:1 fill:both", () -> {
            phases(EffectTiming.auto().iterations(0).iterationStart(3).duration(100).delay(1).fill(EffectTiming.Fill.BOTH), 1, true, 3, null, 3.0);
        });
        test("Test zero iterations: iterations:0 iterationStart:3 duration:Infinity delay:1 fill:both", () -> {
            phases(EffectTiming.auto().iterations(0).iterationStart(3).duration(Double.POSITIVE_INFINITY).delay(1).fill(EffectTiming.Fill.BOTH), 1, true, 3, null, 3.0);
        });
        test("Test integer iterations: iterations:3 iterationStart:0 duration:0 delay:1 fill:both", () -> {
            phases(EffectTiming.auto().iterations(3).iterationStart(0).duration(0).delay(1).fill(EffectTiming.Fill.BOTH), 1, true, 0, null, 2.0);
        });
        test("Test integer iterations: iterations:3 iterationStart:0 duration:100 delay:1 fill:both", () -> {
            phases(EffectTiming.auto().iterations(3).iterationStart(0).duration(100).delay(1).fill(EffectTiming.Fill.BOTH), 1, true, 0, 0.0, 2.0);
        });
        test("Test integer iterations: iterations:3 iterationStart:0 duration:Infinity delay:1 fill:both", () -> {
            phases(EffectTiming.auto().iterations(3).iterationStart(0).duration(Double.POSITIVE_INFINITY).delay(1).fill(EffectTiming.Fill.BOTH), 1, true, 0, 0.0, null);
        });
        test("Test integer iterations: iterations:3 iterationStart:2.5 duration:0 delay:1 fill:both", () -> {
            phases(EffectTiming.auto().iterations(3).iterationStart(2.5).duration(0).delay(1).fill(EffectTiming.Fill.BOTH), 1, true, 2, null, 5.0);
        });
        test("Test integer iterations: iterations:3 iterationStart:2.5 duration:100 delay:1 fill:both", () -> {
            phases(EffectTiming.auto().iterations(3).iterationStart(2.5).duration(100).delay(1).fill(EffectTiming.Fill.BOTH), 1, true, 2, 2.0, 5.0);
        });
        test("Test integer iterations: iterations:3 iterationStart:2.5 duration:Infinity delay:1 fill:both", () -> {
            phases(EffectTiming.auto().iterations(3).iterationStart(2.5).duration(Double.POSITIVE_INFINITY).delay(1).fill(EffectTiming.Fill.BOTH), 1, true, 2, 2.0, null);
        });
        test("Test integer iterations: iterations:3 iterationStart:3 duration:0 delay:1 fill:both", () -> {
            phases(EffectTiming.auto().iterations(3).iterationStart(3).duration(0).delay(1).fill(EffectTiming.Fill.BOTH), 1, true, 3, null, 5.0);
        });
        test("Test integer iterations: iterations:3 iterationStart:3 duration:100 delay:1 fill:both", () -> {
            phases(EffectTiming.auto().iterations(3).iterationStart(3).duration(100).delay(1).fill(EffectTiming.Fill.BOTH), 1, true, 3, 3.0, 5.0);
        });
        test("Test integer iterations: iterations:3 iterationStart:3 duration:Infinity delay:1 fill:both", () -> {
            phases(EffectTiming.auto().iterations(3).iterationStart(3).duration(Double.POSITIVE_INFINITY).delay(1).fill(EffectTiming.Fill.BOTH), 1, true, 3, 3.0, null);
        });
        test("Test fractional iterations: iterations:3.5 iterationStart:0 duration:0 delay:1 fill:both", () -> {
            phases(EffectTiming.auto().iterations(3.5).iterationStart(0).duration(0).delay(1).fill(EffectTiming.Fill.BOTH), 1, true, 0, null, 3.0);
        });
        test("Test fractional iterations: iterations:3.5 iterationStart:0 duration:100 delay:1 fill:both", () -> {
            phases(EffectTiming.auto().iterations(3.5).iterationStart(0).duration(100).delay(1).fill(EffectTiming.Fill.BOTH), 1, true, 0, 0.0, 3.0);
        });
        test("Test fractional iterations: iterations:3.5 iterationStart:0 duration:Infinity delay:1 fill:both", () -> {
            phases(EffectTiming.auto().iterations(3.5).iterationStart(0).duration(Double.POSITIVE_INFINITY).delay(1).fill(EffectTiming.Fill.BOTH), 1, true, 0, 0.0, null);
        });
        test("Test fractional iterations: iterations:3.5 iterationStart:2.5 duration:0 delay:1 fill:both", () -> {
            phases(EffectTiming.auto().iterations(3.5).iterationStart(2.5).duration(0).delay(1).fill(EffectTiming.Fill.BOTH), 1, true, 2, null, 5.0);
        });
        test("Test fractional iterations: iterations:3.5 iterationStart:2.5 duration:100 delay:1 fill:both", () -> {
            phases(EffectTiming.auto().iterations(3.5).iterationStart(2.5).duration(100).delay(1).fill(EffectTiming.Fill.BOTH), 1, true, 2, 2.0, 5.0);
        });
        test("Test fractional iterations: iterations:3.5 iterationStart:2.5 duration:Infinity delay:1 fill:both", () -> {
            phases(EffectTiming.auto().iterations(3.5).iterationStart(2.5).duration(Double.POSITIVE_INFINITY).delay(1).fill(EffectTiming.Fill.BOTH), 1, true, 2, 2.0, null);
        });
        test("Test fractional iterations: iterations:3.5 iterationStart:3 duration:0 delay:1 fill:both", () -> {
            phases(EffectTiming.auto().iterations(3.5).iterationStart(3).duration(0).delay(1).fill(EffectTiming.Fill.BOTH), 1, true, 3, null, 6.0);
        });
        test("Test fractional iterations: iterations:3.5 iterationStart:3 duration:100 delay:1 fill:both", () -> {
            phases(EffectTiming.auto().iterations(3.5).iterationStart(3).duration(100).delay(1).fill(EffectTiming.Fill.BOTH), 1, true, 3, 3.0, 6.0);
        });
        test("Test fractional iterations: iterations:3.5 iterationStart:3 duration:Infinity delay:1 fill:both", () -> {
            phases(EffectTiming.auto().iterations(3.5).iterationStart(3).duration(Double.POSITIVE_INFINITY).delay(1).fill(EffectTiming.Fill.BOTH), 1, true, 3, 3.0, null);
        });
        test("Test infinity iterations: iterations:Infinity iterationStart:0 duration:0 delay:1 fill:both", () -> {
            phases(EffectTiming.auto().iterations(Double.POSITIVE_INFINITY).iterationStart(0).duration(0).delay(1).fill(EffectTiming.Fill.BOTH), 1, true, 0, null, Double.POSITIVE_INFINITY);
        });
        test("Test infinity iterations: iterations:Infinity iterationStart:0 duration:100 delay:1 fill:both", () -> {
            phases(EffectTiming.auto().iterations(Double.POSITIVE_INFINITY).iterationStart(0).duration(100).delay(1).fill(EffectTiming.Fill.BOTH), 1, true, 0, 0.0, null);
        });
        test("Test infinity iterations: iterations:Infinity iterationStart:0 duration:Infinity delay:1 fill:both", () -> {
            phases(EffectTiming.auto().iterations(Double.POSITIVE_INFINITY).iterationStart(0).duration(Double.POSITIVE_INFINITY).delay(1).fill(EffectTiming.Fill.BOTH), 1, true, 0, 0.0, null);
        });
        test("Test infinity iterations: iterations:Infinity iterationStart:2.5 duration:0 delay:1 fill:both", () -> {
            phases(EffectTiming.auto().iterations(Double.POSITIVE_INFINITY).iterationStart(2.5).duration(0).delay(1).fill(EffectTiming.Fill.BOTH), 1, true, 2, null, Double.POSITIVE_INFINITY);
        });
        test("Test infinity iterations: iterations:Infinity iterationStart:2.5 duration:100 delay:1 fill:both", () -> {
            phases(EffectTiming.auto().iterations(Double.POSITIVE_INFINITY).iterationStart(2.5).duration(100).delay(1).fill(EffectTiming.Fill.BOTH), 1, true, 2, 2.0, null);
        });
        test("Test infinity iterations: iterations:Infinity iterationStart:2.5 duration:Infinity delay:1 fill:both", () -> {
            phases(EffectTiming.auto().iterations(Double.POSITIVE_INFINITY).iterationStart(2.5).duration(Double.POSITIVE_INFINITY).delay(1).fill(EffectTiming.Fill.BOTH), 1, true, 2, 2.0, null);
        });
        test("Test infinity iterations: iterations:Infinity iterationStart:3 duration:0 delay:1 fill:both", () -> {
            phases(EffectTiming.auto().iterations(Double.POSITIVE_INFINITY).iterationStart(3).duration(0).delay(1).fill(EffectTiming.Fill.BOTH), 1, true, 3, null, Double.POSITIVE_INFINITY);
        });
        test("Test infinity iterations: iterations:Infinity iterationStart:3 duration:100 delay:1 fill:both", () -> {
            phases(EffectTiming.auto().iterations(Double.POSITIVE_INFINITY).iterationStart(3).duration(100).delay(1).fill(EffectTiming.Fill.BOTH), 1, true, 3, 3.0, null);
        });
        test("Test infinity iterations: iterations:Infinity iterationStart:3 duration:Infinity delay:1 fill:both", () -> {
            phases(EffectTiming.auto().iterations(Double.POSITIVE_INFINITY).iterationStart(3).duration(Double.POSITIVE_INFINITY).delay(1).fill(EffectTiming.Fill.BOTH), 1, true, 3, 3.0, null);
        });
        test("Test end delay: duration:100 delay:1 fill:both endDelay:50", () -> {
            phases(EffectTiming.auto().duration(100).delay(1).fill(EffectTiming.Fill.BOTH).endDelay(50), 1, true, 0, 0.0, 0.0);
        });
        test("Test end delay: duration:100 delay:1 fill:both endDelay:-50", () -> {
            phases(EffectTiming.auto().duration(100).delay(1).fill(EffectTiming.Fill.BOTH).endDelay(-50), 1, true, 0, 0.0, 0.0);
        });
        test("Test end delay: duration:100 delay:1 fill:both endDelay:-100", () -> {
            phases(EffectTiming.auto().duration(100).delay(1).fill(EffectTiming.Fill.BOTH).endDelay(-100), 1, true, 0, 0.0, 0.0);
        });
        test("Test end delay: duration:100 delay:1 fill:both endDelay:-200", () -> {
            phases(EffectTiming.auto().duration(100).delay(1).fill(EffectTiming.Fill.BOTH).endDelay(-200), 1, true, 0, 0.0, 0.0);
        });
        test("Test end delay: iterationStart:0.5 duration:100 delay:1 fill:both endDelay:50", () -> {
            phases(EffectTiming.auto().iterationStart(0.5).duration(100).delay(1).fill(EffectTiming.Fill.BOTH).endDelay(50), 1, true, 0, 0.0, 1.0);
        });
        test("Test end delay: iterationStart:0.5 duration:100 delay:1 fill:both endDelay:-50", () -> {
            phases(EffectTiming.auto().iterationStart(0.5).duration(100).delay(1).fill(EffectTiming.Fill.BOTH).endDelay(-50), 1, true, 0, 0.0, 1.0);
        });
        test("Test end delay: iterationStart:0.5 duration:100 delay:1 fill:both endDelay:-100", () -> {
            phases(EffectTiming.auto().iterationStart(0.5).duration(100).delay(1).fill(EffectTiming.Fill.BOTH).endDelay(-100), 1, true, 0, 0.0, 0.0);
        });
        test("Test end delay: iterations:2 duration:100 delay:1 fill:both endDelay:-100", () -> {
            phases(EffectTiming.auto().iterations(2).duration(100).delay(1).fill(EffectTiming.Fill.BOTH).endDelay(-100), 1, true, 0, 0.0, 1.0);
        });
        test("Test end delay: iterations:1 iterationStart:2 duration:100 delay:1 fill:both endDelay:-50", () -> {
            phases(EffectTiming.auto().iterations(1).iterationStart(2).duration(100).delay(1).fill(EffectTiming.Fill.BOTH).endDelay(-50), 1, true, 2, 2.0, 2.0);
        });
        test("Test end delay: iterations:1 iterationStart:2 duration:100 delay:1 fill:both endDelay:-100", () -> {
            phases(EffectTiming.auto().iterations(1).iterationStart(2).duration(100).delay(1).fill(EffectTiming.Fill.BOTH).endDelay(-100), 1, true, 2, 2.0, 2.0);
        });
        test("Test negative playback rate: duration:1 delay:1 fill:both playbackRate:-1", () -> {
            phases(EffectTiming.auto().duration(1).delay(1).fill(EffectTiming.Fill.BOTH), -1, true, 0, 0.0, 0.0);
        });
        test("Test negative playback rate: duration:1 delay:1 iterations:2 fill:both playbackRate:-1", () -> {
            phases(EffectTiming.auto().duration(1).delay(1).iterations(2).fill(EffectTiming.Fill.BOTH), -1, true, 0, 1.0, 1.0);
        });
        test("Test negative playback rate: duration:0 delay:1 fill:both playbackRate:-1", () -> {
            phases(EffectTiming.auto().duration(0).delay(1).fill(EffectTiming.Fill.BOTH), -1, true, 0, null, 0.0);
        });
        test("Test negative playback rate: duration:0 iterations:0 delay:1 fill:both playbackRate:-1", () -> {
            phases(EffectTiming.auto().duration(0).iterations(0).delay(1).fill(EffectTiming.Fill.BOTH), -1, true, 0, null, 0.0);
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

    /** {@code assert_computed_timing_for_each_phase}: before, at the active phase's boundary, after. */
    private void phases(EffectTiming timing, double rate, boolean iterations, double before, Double active, Double after) {
        Animation animation = animate(createDiv(), timing);
        animation.playbackRate(rate);
        AnimationEffect.Computed computed = animation.effect().computedTiming();
        double starts = Math.max(Math.min(computed.timing().delay(), computed.endTime()), 0);
        double ends = Math.max(Math.min(computed.timing().delay() + computed.activeDuration(), computed.endTime()), 0);
        animation.currentTime(rate >= 0 ? starts - 1 : starts);
        check(animation, iterations, before);
        if (computed.activeDuration() > 0) {
            animation.currentTime(rate >= 0 ? starts : ends);
            check(animation, iterations, active);
        }
        if (computed.activeDuration() != Double.POSITIVE_INFINITY) {
            animation.currentTime(rate >= 0 ? ends : ends + 1);
            check(animation, iterations, after);
        }
    }

    private static void check(Animation animation, boolean iterations, Double expected) {
        assertNotNull(expected);
        Double actual = iterations ? iteration(animation) : progress(animation);
        assertTime(expected, actual);
    }
}
