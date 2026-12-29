package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import java.util.function.UnaryOperator;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;

final class PhasesAndStates extends WaapiPage {

    PhasesAndStates() {
        super("web-animations/timing-model/animation-effects/phases-and-states.html");
        test("Phase calculation for a simple animation effect", () -> {
            Animation animation = timed(EffectTiming.of(1));
            phase(animation, "before", -1);
            phase(animation, "active", 0);
            phase(animation, "after", 1);
        });
        test("Phase calculation for an animation effect with a positive start delay", () -> {
            Animation animation = timed(EffectTiming.auto().duration(1).delay(1));
            phase(animation, "before", 0);
            phase(animation, "active", 1);
            phase(animation, "after", 2);
        });
        test("Phase calculation for an animation effect with a negative start delay", () -> {
            Animation animation = timed(EffectTiming.auto().duration(1).delay(-1));
            phase(animation, "before", -2);
            phase(animation, "before", -1);
            phase(animation, "after", 0);
        });
        test("Phase calculation for an animation effect with a positive end delay", () -> {
            Animation animation = timed(EffectTiming.auto().duration(1).endDelay(1));
            phase(animation, "before", -1);
            phase(animation, "active", 0);
            phase(animation, "after", 1);
            phase(animation, "after", 2);
        });
        test("Phase calculation for an animation effect with a negative end delay lesser in magnitude than the active duration", () -> {
            Animation animation = timed(EffectTiming.auto().duration(2).endDelay(-1));
            phase(animation, "before", -1);
            phase(animation, "active", 0);
            phase(animation, "active", 0.9);
            phase(animation, "after", 1);
        });
        test("Phase calculation for an animation effect with a negative end delay equal in magnitude to the active duration", () -> {
            Animation animation = timed(EffectTiming.auto().duration(1).endDelay(-1));
            phase(animation, "before", -1);
            phase(animation, "after", 0);
            phase(animation, "after", 1);
        });
        test("Phase calculation for an animation effect with a negative end delay greater in magnitude than the active duration", () -> {
            Animation animation = timed(EffectTiming.auto().duration(1).endDelay(-2));
            phase(animation, "before", -2);
            phase(animation, "before", -1);
            phase(animation, "after", 0);
        });
        test("Phase calculation for an animation effect with a positive start delay and a negative end delay lesser in magnitude than the active duration", () -> {
            Animation animation = timed(EffectTiming.auto().duration(2).delay(1).endDelay(-1));
            phase(animation, "before", 0);
            phase(animation, "active", 1);
            phase(animation, "after", 2);
        });
        test("Phase calculation for an animation effect with a negative start delay and a negative end delay equal in magnitude to the active duration", () -> {
            Animation animation = timed(EffectTiming.auto().duration(1).delay(-1).endDelay(-1));
            phase(animation, "before", -2);
            phase(animation, "before", -1);
            phase(animation, "after", 0);
        });
        test("Phase calculation for an animation effect with a negative start delay and a negative end delay equal greater in magnitude than the active duration", () -> {
            Animation animation = timed(EffectTiming.auto().duration(1).delay(-1).endDelay(-2));
            phase(animation, "before", -3);
            phase(animation, "before", -2);
            phase(animation, "before", -1);
            phase(animation, "after", 0);
        });
        test("Phase calculation for a simple animation effect with negative playback rate", () -> {
            Animation animation = timed(EffectTiming.of(1));
            animation.playbackRate(-1);
            phase(animation, "before", -1);
            phase(animation, "before", 0);
            phase(animation, "active", 1);
            phase(animation, "after", 2);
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

    /** {@code assert_phase_at_time}: the fill decides which phases show a progress. */
    private static void phase(Animation animation, String phase, double time) {
        animation.currentTime(time);
        EffectTiming.Fill was = animation.effect().timing().fill();
        update(animation, t -> t.fill(EffectTiming.Fill.NONE));
        if (phase.equals("active")) {
            assertNotNull(phase + " at " + time, progress(animation));
        } else {
            assertNull(phase + " at " + time, progress(animation));
            update(animation, t -> t.fill(phase.equals("before") ? EffectTiming.Fill.BACKWARDS : EffectTiming.Fill.FORWARDS));
            assertNotNull(phase + " filled at " + time, progress(animation));
        }
        update(animation, t -> t.fill(was));
    }
}
