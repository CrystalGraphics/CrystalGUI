package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import java.util.function.UnaryOperator;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.ui.dom.UIElement;

final class TransformedProgress extends WaapiPage {

    TransformedProgress() {
        super("web-animations/timing-model/time-transformations/transformed-progress.html");
        test("Transformed progress for step-start function", () -> {
            Animation animation = timed(EffectTiming.of(1000).fill(EffectTiming.Fill.FORWARDS).easing("step-start"));
            for (int time = 0; time <= 1000; time += 250) {
                animation.currentTime(time);
                assertEquals(stepStart(1, time / 1000.0), progress(animation), 0.01);
            }
        });
        test("Transformed progress for steps(1, start) function", () -> {
            Animation animation = timed(EffectTiming.of(1000).fill(EffectTiming.Fill.FORWARDS).easing("steps(1, start)"));
            for (int time = 0; time <= 1000; time += 250) {
                animation.currentTime(time);
                assertEquals(stepStart(1, time / 1000.0), progress(animation), 0.01);
            }
        });
        test("Transformed progress for steps(2, start) function", () -> {
            Animation animation = timed(EffectTiming.of(1000).fill(EffectTiming.Fill.FORWARDS).easing("steps(2, start)"));
            for (int time = 0; time <= 1000; time += 250) {
                animation.currentTime(time);
                assertEquals(stepStart(2, time / 1000.0), progress(animation), 0.01);
            }
        });
        test("Transformed progress for step-end function", () -> {
            Animation animation = timed(EffectTiming.of(1000).fill(EffectTiming.Fill.FORWARDS).easing("step-end"));
            for (int time = 0; time <= 1000; time += 250) {
                animation.currentTime(time);
                assertEquals(stepEnd(1, time / 1000.0), progress(animation), 0.01);
            }
        });
        test("Transformed progress for steps(1) function", () -> {
            Animation animation = timed(EffectTiming.of(1000).fill(EffectTiming.Fill.FORWARDS).easing("steps(1)"));
            for (int time = 0; time <= 1000; time += 250) {
                animation.currentTime(time);
                assertEquals(stepEnd(1, time / 1000.0), progress(animation), 0.01);
            }
        });
        test("Transformed progress for steps(1, end) function", () -> {
            Animation animation = timed(EffectTiming.of(1000).fill(EffectTiming.Fill.FORWARDS).easing("steps(1, end)"));
            for (int time = 0; time <= 1000; time += 250) {
                animation.currentTime(time);
                assertEquals(stepEnd(1, time / 1000.0), progress(animation), 0.01);
            }
        });
        test("Transformed progress for steps(2, end) function", () -> {
            Animation animation = timed(EffectTiming.of(1000).fill(EffectTiming.Fill.FORWARDS).easing("steps(2, end)"));
            for (int time = 0; time <= 1000; time += 250) {
                animation.currentTime(time);
                assertEquals(stepEnd(2, time / 1000.0), progress(animation), 0.01);
            }
        });
        test("Transformed progress for easing function which produces values greater than 1", () -> {
            Animation animation = timed(EffectTiming.of(1000).fill(EffectTiming.Fill.FORWARDS).easing("cubic-bezier(0, 1.5, 1, 1.5)"));
            for (int time = 0; time <= 1000; time += 250) {
                animation.currentTime(time);
                assertEquals(bezier(0, 1.5, 1, 1.5, time / 1000.0), progress(animation), 0.01);
            }
        });
        test("Transformed progress for easing function which produces values less than 1", () -> {
            Animation animation = timed(EffectTiming.of(1000).fill(EffectTiming.Fill.FORWARDS).easing("cubic-bezier(0, -0.5, 1, -0.5)"));
            for (int time = 0; time <= 1000; time += 250) {
                animation.currentTime(time);
                assertEquals(bezier(0, -0.5, 1, -0.5, time / 1000.0), progress(animation), 0.01);
            }
        });
        test("Test bounds point of step-start easing", () -> {
            Animation animation = timed(EffectTiming.auto().delay(1000).duration(1000).fill(EffectTiming.Fill.BOTH).easing("steps(2, start)"));
            at(animation, 0, 0);
            at(animation, 999, 0);
            at(animation, 1000, 0.5);
            at(animation, 1499, 0.5);
            at(animation, 1500, 1);
            at(animation, 2000, 1);
        });
        test("Test start bounds of step-start easing with no delay", () -> {
            Animation animation = timed(EffectTiming.auto().delay(0).duration(1000).fill(EffectTiming.Fill.BACKWARDS).easing("steps(1, start)"));
            at(animation, -1, 0);
            at(animation, 0, 1);
        });
        test("Test bounds point of step-start easing with reverse direction", () -> {
            Animation animation = timed(EffectTiming.auto().delay(1000).duration(1000).fill(EffectTiming.Fill.BOTH).direction(EffectTiming.Direction.REVERSE).easing("steps(2, start)"));
            at(animation, 0, 1);
            at(animation, 1001, 1);
            at(animation, 1500, 1);
            at(animation, 1501, 0.5);
            at(animation, 2000, 0);
            at(animation, 2500, 0);
        });
        test("Test bounds point of step-start easing with iterationStart not at a transition point", () -> {
            Animation animation = timed(EffectTiming.auto().delay(1000).duration(1000).fill(EffectTiming.Fill.BOTH).iterationStart(0.25).easing("steps(2, start)"));
            at(animation, 0, 0.5);
            at(animation, 999, 0.5);
            at(animation, 1000, 0.5);
            at(animation, 1249, 0.5);
            at(animation, 1250, 1);
            at(animation, 1749, 1);
            at(animation, 1750, 0.5);
            at(animation, 2000, 0.5);
            at(animation, 2500, 0.5);
        });
        test("Test bounds point of step-start easing with iterationStart and delay", () -> {
            Animation animation = timed(EffectTiming.auto().delay(1000).duration(1000).fill(EffectTiming.Fill.BOTH).iterationStart(0.5).easing("steps(2, start)"));
            at(animation, 0, 0.5);
            at(animation, 999, 0.5);
            at(animation, 1000, 1);
            at(animation, 1499, 1);
            at(animation, 1500, 0.5);
            at(animation, 2000, 1);
        });
        test("Test bounds point of step-start easing with iterationStart and reverse direction", () -> {
            Animation animation = timed(EffectTiming.auto().delay(1000).duration(1000).fill(EffectTiming.Fill.BOTH).iterationStart(0.5).direction(EffectTiming.Direction.REVERSE).easing("steps(2, start)"));
            at(animation, 0, 1);
            at(animation, 1000, 1);
            at(animation, 1001, 0.5);
            at(animation, 1499, 0.5);
            at(animation, 1500, 1);
            at(animation, 1999, 1);
            at(animation, 2000, 0.5);
            at(animation, 2500, 0.5);
        });
        test("Test bounds point of step(4, start) easing with iterationStart 0.75 and delay", () -> {
            Animation animation = timed(EffectTiming.auto().duration(1000).fill(EffectTiming.Fill.BOTH).delay(1000).iterationStart(0.75).easing("steps(4, start)"));
            at(animation, 0, 0.75);
            at(animation, 999, 0.75);
            at(animation, 1000, 1);
            at(animation, 2000, 1);
            at(animation, 2500, 1);
        });
        test("Test bounds point of step-start easing with alternate direction", () -> {
            Animation animation = timed(EffectTiming.auto().duration(1000).fill(EffectTiming.Fill.BOTH).delay(1000).iterations(2).iterationStart(1.5).direction(EffectTiming.Direction.ALTERNATE).easing("steps(2, start)"));
            at(animation, 0, 1);
            at(animation, 1000, 1);
            at(animation, 1001, 0.5);
            at(animation, 2999, 1);
            at(animation, 3000, 0.5);
            at(animation, 3500, 0.5);
        });
        test("Test bounds point of step-start easing with alternate-reverse direction", () -> {
            Animation animation = timed(EffectTiming.auto().duration(1000).fill(EffectTiming.Fill.BOTH).delay(1000).iterations(2).iterationStart(0.5).direction(EffectTiming.Direction.ALTERNATE_REVERSE).easing("steps(2, start)"));
            at(animation, 0, 1);
            at(animation, 1000, 1);
            at(animation, 1001, 0.5);
            at(animation, 2999, 1);
            at(animation, 3000, 0.5);
            at(animation, 3500, 0.5);
        });
        test("Test bounds point of step-end easing", () -> {
            Animation animation = timed(EffectTiming.auto().delay(1000).duration(1000).fill(EffectTiming.Fill.BOTH).easing("steps(2, end)"));
            at(animation, 0, 0);
            at(animation, 999, 0);
            at(animation, 1000, 0);
            at(animation, 1499, 0);
            at(animation, 1500, 0.5);
            at(animation, 2000, 1);
        });
        test("Test bounds point of step-end easing with iterationStart and delay", () -> {
            Animation animation = timed(EffectTiming.auto().duration(1000).fill(EffectTiming.Fill.BOTH).delay(1000).iterationStart(0.5).easing("steps(2, end)"));
            at(animation, 0, 0);
            at(animation, 999, 0);
            at(animation, 1000, 0.5);
            at(animation, 1499, 0.5);
            at(animation, 1500, 0);
            at(animation, 1999, 0);
            at(animation, 2000, 0.5);
            at(animation, 2500, 0.5);
        });
        test("Test bounds point of step-end easing with iterationStart not at a transition point", () -> {
            Animation animation = timed(EffectTiming.auto().delay(1000).duration(1000).fill(EffectTiming.Fill.BOTH).iterationStart(0.75).easing("steps(2, end)"));
            at(animation, 0, 0.5);
            at(animation, 999, 0.5);
            at(animation, 1000, 0.5);
            at(animation, 1249, 0.5);
            at(animation, 1250, 0);
            at(animation, 1749, 0);
            at(animation, 1750, 0.5);
            at(animation, 2000, 0.5);
            at(animation, 2500, 0.5);
        });
        test("Test bounds point of steps(jump-both) easing", () -> {
            Animation animation = timed(EffectTiming.auto().delay(1000).duration(1000).fill(EffectTiming.Fill.BOTH).easing("steps(2, jump-both)"));
            at(animation, 0, 0);
            at(animation, 999, 0);
            at(animation, 1000, 1.0 / 3);
            at(animation, 1499, 1.0 / 3);
            at(animation, 1500, 2.0 / 3);
            at(animation, 2000, 1);
        });
        test("Test bounds point of steps(jump-both) easing with iterationStart and delay", () -> {
            Animation animation = timed(EffectTiming.auto().duration(1000).fill(EffectTiming.Fill.BOTH).delay(1000).iterationStart(0.5).easing("steps(2, jump-both)"));
            at(animation, 0, 1.0 / 3);
            at(animation, 999, 1.0 / 3);
            at(animation, 1000, 2.0 / 3);
            at(animation, 1499, 2.0 / 3);
            at(animation, 1500, 1.0 / 3);
            at(animation, 1999, 1.0 / 3);
            at(animation, 2000, 2.0 / 3);
            at(animation, 2500, 2.0 / 3);
        });
        test("Test bounds point of steps(jump-both) easing with iterationStart not at a transition point", () -> {
            Animation animation = timed(EffectTiming.auto().delay(1000).duration(1000).fill(EffectTiming.Fill.BOTH).iterationStart(0.75).easing("steps(2, jump-both)"));
            at(animation, 0, 2.0 / 3);
            at(animation, 999, 2.0 / 3);
            at(animation, 1000, 2.0 / 3);
            at(animation, 1249, 2.0 / 3);
            at(animation, 1250, 1.0 / 3);
            at(animation, 1749, 1.0 / 3);
            at(animation, 1750, 2.0 / 3);
            at(animation, 2000, 2.0 / 3);
            at(animation, 2500, 2.0 / 3);
        });
        test("Test bounds point of steps(jump-none) easing", () -> {
            Animation animation = timed(EffectTiming.auto().delay(1000).duration(1000).fill(EffectTiming.Fill.BOTH).easing("steps(2, jump-none)"));
            at(animation, 0, 0);
            at(animation, 1000, 0);
            at(animation, 1499, 0);
            at(animation, 1500, 1);
            at(animation, 2000, 1);
        });
        test("Test bounds point of steps(jump-none) easing with iterationStart and delay", () -> {
            Animation animation = timed(EffectTiming.auto().duration(1000).fill(EffectTiming.Fill.BOTH).delay(1000).iterationStart(0.5).easing("steps(2, jump-none)"));
            at(animation, 0, 0);
            at(animation, 999, 0);
            at(animation, 1000, 1);
            at(animation, 1499, 1);
            at(animation, 1500, 0);
            at(animation, 1999, 0);
            at(animation, 2000, 1);
            at(animation, 2500, 1);
        });
        test("Test bounds point of steps(jump-none) easing with iterationStart not at a transition point", () -> {
            Animation animation = timed(EffectTiming.auto().delay(1000).duration(1000).fill(EffectTiming.Fill.BOTH).iterationStart(0.75).easing("steps(2, jump-none)"));
            at(animation, 0, 1);
            at(animation, 999, 1);
            at(animation, 1000, 1);
            at(animation, 1249, 1);
            at(animation, 1250, 0);
            at(animation, 1749, 0);
            at(animation, 1750, 1);
            at(animation, 2000, 1);
            at(animation, 2500, 1);
        });
        test("Test global timing function with values outside [0,1] with a step timing function on the keyframe", () -> {
            UIElement div = createDiv();
            Animation animation = animate(div, EffectTiming.of(1000).fill(EffectTiming.Fill.BOTH).easing("linear(-2, 2)"),
                    Keyframe.at(0).set("opacity", "0").easing("steps(1, start)"), Keyframe.at(1).set("opacity", "1"));
            animation.currentTime(0);
            assertTime(-2, progress(animation));
            assertEquals("0.0", opacity(div));
            animation.currentTime(500);
            assertTime(0, progress(animation));
            assertEquals("1.0", opacity(div));
            animation.currentTime(1000);
            assertTime(2, progress(animation));
            assertEquals("1.0", opacity(div));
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

    private static double stepStart(int steps, double x) {
        return Math.min(1, Math.floor(x * steps + 1) / steps);
    }

    private static double stepEnd(int steps, double x) {
        return Math.floor(x * steps) / steps;
    }

    /** The page's own solver: binary subdivision. */
    private static double bezier(double x1, double y1, double x2, double y2, double x) {
        double low = 0, high = 1, t = x;
        for (int i = 0; i < 30; i++) {
            t = (low + high) / 2;
            double u = 1 - t;
            if (3 * u * u * t * x1 + 3 * u * t * t * x2 + t * t * t < x) low = t;
            else high = t;
        }
        double u = 1 - t;
        return 3 * u * u * t * y1 + 3 * u * t * t * y2 + t * t * t;
    }

    private static void at(Animation animation, double time, double expected) {
        animation.currentTime(time);
        assertEquals("at " + time, expected, progress(animation), 1e-9);
    }

    private String opacity(UIElement element) {
        frame(0);
        return String.valueOf((Object) element.getStyle().getComputed(StylePropertyRegistry.byName("opacity")));
    }
}
