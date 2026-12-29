package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import java.util.function.UnaryOperator;

import com.crystalgraphics.easing.CgEasing;
import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.AnimationEffect;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.transition.CssTimingFunction;

final class UpdateTiming extends WaapiPage {

    UpdateTiming() {
        super("web-animations/interfaces/AnimationEffect/updateTiming.html");
        test("Allows setting the delay to a positive number", () -> {
            Animation animation = timed(EffectTiming.of(100));
            update(animation, t -> t.delay(100));
            assertTime(100, animation.effect().timing().delay());
            assertTime(100, animation.effect().computedTiming().timing().delay());
        });
        test("Allows setting the delay to a negative number", () -> {
            Animation animation = timed(EffectTiming.of(100));
            update(animation, t -> t.delay(-100));
            assertTime(-100, animation.effect().timing().delay());
            assertTime(-100, animation.effect().computedTiming().timing().delay());
        });
        test("Allows setting the delay of an animation in progress: positive delay that causes the animation to be no longer in-effect", () -> {
            Animation animation = timed(EffectTiming.of(100));
            update(animation, t -> t.delay(100));
            assertNull(progress(animation));
            assertNull(iteration(animation));
        });
        test("Allows setting the delay of an animation in progress: negative delay that seeks into the active interval", () -> {
            Animation animation = timed(EffectTiming.of(100).fill(EffectTiming.Fill.BOTH));
            update(animation, t -> t.delay(-50));
            assertTime(0.5, progress(animation));
        });
        test("Allows setting the delay of an animation in progress: large negative delay that causes the animation to be finished", () -> {
            Animation animation = timed(EffectTiming.of(100).fill(EffectTiming.Fill.BOTH));
            update(animation, t -> t.delay(-100));
            assertTime(1, progress(animation));
            assertTime(0, iteration(animation));
        });
        test("Throws when setting invalid delay value: NaN", () -> {
            Animation animation = timed(EffectTiming.auto());
            assertThrows(IllegalArgumentException.class, () -> update(animation, t -> t.delay(Double.NaN)));
        });
        test("Throws when setting invalid delay value: Infinity", () -> {
            Animation animation = timed(EffectTiming.auto());
            assertThrows(IllegalArgumentException.class, () -> update(animation, t -> t.delay(Double.POSITIVE_INFINITY)));
        });
        test("Throws when setting invalid delay value: -Infinity", () -> {
            Animation animation = timed(EffectTiming.auto());
            assertThrows(IllegalArgumentException.class, () -> update(animation, t -> t.delay(Double.NEGATIVE_INFINITY)));
        });
        test("Allows setting the endDelay to a positive number", () -> {
            Animation animation = timed(EffectTiming.of(2000));
            update(animation, t -> t.endDelay(123.45));
            assertTime(123.45, animation.effect().timing().endDelay());
            assertTime(123.45, animation.effect().computedTiming().timing().endDelay());
        });
        test("Allows setting the endDelay to a negative number", () -> {
            Animation animation = timed(EffectTiming.of(2000));
            update(animation, t -> t.endDelay(-1000));
            assertTime(-1000, animation.effect().timing().endDelay());
            assertTime(-1000, animation.effect().computedTiming().timing().endDelay());
        });
        test("Throws when setting the endDelay to infinity", () -> {
            Animation animation = timed(EffectTiming.auto());
            assertThrows(IllegalArgumentException.class, () -> update(animation, t -> t.endDelay(Double.POSITIVE_INFINITY)));
        });
        test("Throws when setting the endDelay to negative infinity", () -> {
            Animation animation = timed(EffectTiming.auto());
            assertThrows(IllegalArgumentException.class, () -> update(animation, t -> t.endDelay(Double.NEGATIVE_INFINITY)));
        });
        test("Allows setting the fill to 'none'", () -> {
            Animation animation = timed(EffectTiming.of(100));
            update(animation, t -> t.fill(EffectTiming.Fill.NONE));
            assertEquals(EffectTiming.Fill.NONE, animation.effect().timing().fill());
            assertEquals(EffectTiming.Fill.NONE, animation.effect().computedTiming().timing().fill());
        });
        test("Allows setting the fill to 'forwards'", () -> {
            Animation animation = timed(EffectTiming.of(100));
            update(animation, t -> t.fill(EffectTiming.Fill.FORWARDS));
            assertEquals(EffectTiming.Fill.FORWARDS, animation.effect().timing().fill());
            assertEquals(EffectTiming.Fill.FORWARDS, animation.effect().computedTiming().timing().fill());
        });
        test("Allows setting the fill to 'backwards'", () -> {
            Animation animation = timed(EffectTiming.of(100));
            update(animation, t -> t.fill(EffectTiming.Fill.BACKWARDS));
            assertEquals(EffectTiming.Fill.BACKWARDS, animation.effect().timing().fill());
            assertEquals(EffectTiming.Fill.BACKWARDS, animation.effect().computedTiming().timing().fill());
        });
        test("Allows setting the fill to 'both'", () -> {
            Animation animation = timed(EffectTiming.of(100));
            update(animation, t -> t.fill(EffectTiming.Fill.BOTH));
            assertEquals(EffectTiming.Fill.BOTH, animation.effect().timing().fill());
            assertEquals(EffectTiming.Fill.BOTH, animation.effect().computedTiming().timing().fill());
        });
        test("Allows setting the iterationStart of an animation in progress: backwards-filling", () -> {
            Animation animation = timed(EffectTiming.of(100).iterationStart(0.2).fill(EffectTiming.Fill.BOTH).delay(1));
            update(animation, x -> x.iterationStart(2.5));
            assertTime(0.5, progress(animation));
            assertTime(2, iteration(animation));
        });
        test("Allows setting the iterationStart of an animation in progress: active phase", () -> {
            Animation animation = timed(EffectTiming.of(100).iterationStart(0.2).fill(EffectTiming.Fill.BOTH));
            update(animation, x -> x.iterationStart(2.5));
            assertTime(0.5, progress(animation));
            assertTime(2, iteration(animation));
        });
        test("Allows setting the iterationStart of an animation in progress: forwards-filling", () -> {
            Animation animation = timed(EffectTiming.of(100).iterationStart(0.2).fill(EffectTiming.Fill.BOTH));
            animation.finish();
            update(animation, x -> x.iterationStart(2.5));
            assertTime(0.5, progress(animation));
            assertTime(3, iteration(animation));
        });
        test("Throws when setting invalid iterationStart value: -1", () -> {
            Animation animation = timed(EffectTiming.auto());
            assertThrows(IllegalArgumentException.class, () -> update(animation, t -> t.iterationStart(-1)));
        });
        test("Throws when setting invalid iterationStart value: NaN", () -> {
            Animation animation = timed(EffectTiming.auto());
            assertThrows(IllegalArgumentException.class, () -> update(animation, t -> t.iterationStart(Double.NaN)));
        });
        test("Throws when setting invalid iterationStart value: Infinity", () -> {
            Animation animation = timed(EffectTiming.auto());
            assertThrows(IllegalArgumentException.class, () -> update(animation, t -> t.iterationStart(Double.POSITIVE_INFINITY)));
        });
        test("Throws when setting invalid iterationStart value: -Infinity", () -> {
            Animation animation = timed(EffectTiming.auto());
            assertThrows(IllegalArgumentException.class, () -> update(animation, t -> t.iterationStart(Double.NEGATIVE_INFINITY)));
        });
        test("Allows setting iterations to a double value", () -> {
            Animation animation = timed(EffectTiming.of(2000));
            update(animation, t -> t.iterations(2));
            assertTime(2, animation.effect().timing().iterations());
            assertTime(2, animation.effect().computedTiming().timing().iterations());
        });
        test("Allows setting iterations to infinity", () -> {
            Animation animation = timed(EffectTiming.of(2000));
            update(animation, t -> t.iterations(Double.POSITIVE_INFINITY));
            assertTime(Double.POSITIVE_INFINITY, animation.effect().timing().iterations());
            assertTime(Double.POSITIVE_INFINITY, animation.effect().computedTiming().timing().iterations());
        });
        test("Throws when setting invalid iterations value: -1", () -> {
            Animation animation = timed(EffectTiming.auto());
            assertThrows(IllegalArgumentException.class, () -> update(animation, t -> t.iterations(-1)));
        });
        test("Throws when setting invalid iterations value: -Infinity", () -> {
            Animation animation = timed(EffectTiming.auto());
            assertThrows(IllegalArgumentException.class, () -> update(animation, t -> t.iterations(Double.NEGATIVE_INFINITY)));
        });
        test("Throws when setting invalid iterations value: NaN", () -> {
            Animation animation = timed(EffectTiming.auto());
            assertThrows(IllegalArgumentException.class, () -> update(animation, t -> t.iterations(Double.NaN)));
        });
        test("Allows setting the iterations of an animation in progress", () -> {
            Animation animation = timed(EffectTiming.of(100000).fill(EffectTiming.Fill.BOTH));
            animation.finish();
            assertTime(1, progress(animation));
            assertTime(0, iteration(animation));
            update(animation, t -> t.iterations(2));
            assertTime(0, progress(animation));
            assertTime(1, iteration(animation));
            update(animation, t -> t.iterations(0));
            assertTime(0, progress(animation));
            assertTime(0, iteration(animation));
            update(animation, t -> t.iterations(Double.POSITIVE_INFINITY));
            assertTime(0, progress(animation));
            assertTime(1, iteration(animation));
        });
        test("Allows setting the duration to 123.45", () -> {
            Animation animation = timed(EffectTiming.of(2000));
            update(animation, t -> t.duration(123.45));
            assertEquals(123.45, animation.effect().timing().duration(), 0);
            assertTime(123.45, animation.effect().computedTiming().timing().duration());
        });
        test("Allows setting the duration to auto", () -> {
            Animation animation = timed(EffectTiming.of(2000));
            update(animation, t -> t.duration(Double.NaN));
            assertEquals(Double.NaN, animation.effect().timing().duration(), 0);
            assertTime(0, animation.effect().computedTiming().timing().duration());
        });
        test("Allows setting the duration to Infinity", () -> {
            Animation animation = timed(EffectTiming.of(2000));
            update(animation, t -> t.duration(Double.POSITIVE_INFINITY));
            assertEquals(Double.POSITIVE_INFINITY, animation.effect().timing().duration(), 0);
            assertTime(Double.POSITIVE_INFINITY, animation.effect().computedTiming().timing().duration());
        });
        test("Throws when setting invalid duration: -1", () -> {
            assertThrows(IllegalArgumentException.class, () -> timed(EffectTiming.auto().duration(-1)));
        });
        test("Throws when setting invalid duration: -Infinity", () -> {
            assertThrows(IllegalArgumentException.class, () -> timed(EffectTiming.auto().duration(Double.NEGATIVE_INFINITY)));
        });
        test("Allows setting the duration of an animation in progress", () -> {
            Animation animation = timed(EffectTiming.of(100000).fill(EffectTiming.Fill.BOTH));
            animation.finish();
            assertTime(1, progress(animation));
            update(animation, t -> t.duration(t.duration() * 2));
            assertTime(0.5, progress(animation));
            update(animation, t -> t.duration(0));
            assertTime(1, progress(animation));
            update(animation, t -> t.duration(Double.NaN));
            assertTime(1, progress(animation));
        });
        test("Allows setting the duration of an animation in progress such that the the start and current time do not change", () -> {
            Animation animation = timed(EffectTiming.of(100 * SEC));
            ready(animation);
            Double start = animation.startTime();
            double current = animation.currentTime();
            assertTime(100 * SEC, animation.effect().computedTiming().timing().duration());
            update(animation, t -> t.duration(200 * SEC));
            assertTime(200 * SEC, animation.effect().computedTiming().timing().duration());
            assertEquals(start, animation.startTime());
            assertTime(current, animation.currentTime());
        });
        test("Allows setting the direction to each of the possible keywords", () -> {
            Animation animation = timed(EffectTiming.of(2000));
            for (EffectTiming.Direction direction : EffectTiming.Direction.values()) {
                update(animation, t -> t.direction(direction));
                assertEquals(direction, animation.effect().timing().direction());
            }
        });
        test("Allows setting the direction of an animation in progress from 'normal' to 'reverse'", () -> {
            Animation animation = timed(EffectTiming.of(10000));
            animation.currentTime(7000);
            assertTime(0.7, progress(animation));
            update(animation, x -> x.direction(EffectTiming.Direction.REVERSE));
            assertTime(0.3, progress(animation));
        });
        test("Allows setting the direction of an animation in progress from 'normal' to 'reverse' while at start of active interval", () -> {
            Animation animation = timed(EffectTiming.of(10000));
            assertTime(0, progress(animation));
            update(animation, x -> x.direction(EffectTiming.Direction.REVERSE));
            assertTime(1, progress(animation));
        });
        test("Allows setting the direction of an animation in progress from 'normal' to 'reverse' while filling backwards", () -> {
            Animation animation = timed(EffectTiming.of(10000).delay(10000).fill(EffectTiming.Fill.BACKWARDS));
            assertTime(0, progress(animation));
            update(animation, x -> x.direction(EffectTiming.Direction.REVERSE));
            assertTime(1, progress(animation));
        });
        test("Allows setting the direction of an animation in progress from 'normal' to 'alternate'", () -> {
            Animation animation = timed(EffectTiming.of(10000).iterations(2));
            animation.currentTime(17000);
            assertTime(0.7, progress(animation));
            update(animation, x -> x.direction(EffectTiming.Direction.ALTERNATE));
            assertTime(0.3, progress(animation));
        });
        test("Allows setting the direction of an animation in progress from 'alternate' to 'alternate-reverse'", () -> {
            Animation animation = timed(EffectTiming.of(10000).iterations(2).direction(EffectTiming.Direction.ALTERNATE));
            animation.currentTime(17000);
            assertTime(0.3, progress(animation));
            update(animation, x -> x.direction(EffectTiming.Direction.ALTERNATE_REVERSE));
            assertTime(0.7, progress(animation));
        });
        test("Allows setting the easing to a step-start function", () -> {
            Animation animation = timed(EffectTiming.of(1000 * SEC).fill(EffectTiming.Fill.FORWARDS));
            update(animation, t -> t.easing("step-start"));
            assertEquals(curve(EffectTiming.auto().easing("steps(1, start)").easing()), curve(animation.effect().timing().easing()));
            for (int quarter = 0; quarter <= 4; quarter++) {
                animation.currentTime(quarter * 250 * SEC);
                assertEquals(stepStart(1, quarter / 4.0), progress(animation), 0.01);
            }
        });
        test("Allows setting the easing to a steps(1, start) function", () -> {
            Animation animation = timed(EffectTiming.of(1000 * SEC).fill(EffectTiming.Fill.FORWARDS));
            update(animation, t -> t.easing("steps(1, start)"));
            assertEquals(curve(EffectTiming.auto().easing("steps(1, start)").easing()), curve(animation.effect().timing().easing()));
            for (int quarter = 0; quarter <= 4; quarter++) {
                animation.currentTime(quarter * 250 * SEC);
                assertEquals(stepStart(1, quarter / 4.0), progress(animation), 0.01);
            }
        });
        test("Allows setting the easing to a steps(2, start) function", () -> {
            Animation animation = timed(EffectTiming.of(1000 * SEC).fill(EffectTiming.Fill.FORWARDS));
            update(animation, t -> t.easing("steps(2, start)"));
            assertEquals(curve(EffectTiming.auto().easing("steps(2, start)").easing()), curve(animation.effect().timing().easing()));
            for (int quarter = 0; quarter <= 4; quarter++) {
                animation.currentTime(quarter * 250 * SEC);
                assertEquals(stepStart(2, quarter / 4.0), progress(animation), 0.01);
            }
        });
        test("Allows setting the easing to a step-end function", () -> {
            Animation animation = timed(EffectTiming.of(1000 * SEC).fill(EffectTiming.Fill.FORWARDS));
            update(animation, t -> t.easing("step-end"));
            assertEquals(curve(EffectTiming.auto().easing("steps(1)").easing()), curve(animation.effect().timing().easing()));
            for (int quarter = 0; quarter <= 4; quarter++) {
                animation.currentTime(quarter * 250 * SEC);
                assertEquals(stepEnd(1, quarter / 4.0), progress(animation), 0.01);
            }
        });
        test("Allows setting the easing to a steps(1) function", () -> {
            Animation animation = timed(EffectTiming.of(1000 * SEC).fill(EffectTiming.Fill.FORWARDS));
            update(animation, t -> t.easing("steps(1)"));
            assertEquals(curve(EffectTiming.auto().easing("steps(1)").easing()), curve(animation.effect().timing().easing()));
            for (int quarter = 0; quarter <= 4; quarter++) {
                animation.currentTime(quarter * 250 * SEC);
                assertEquals(stepEnd(1, quarter / 4.0), progress(animation), 0.01);
            }
        });
        test("Allows setting the easing to a steps(1, end) function", () -> {
            Animation animation = timed(EffectTiming.of(1000 * SEC).fill(EffectTiming.Fill.FORWARDS));
            update(animation, t -> t.easing("steps(1, end)"));
            assertEquals(curve(EffectTiming.auto().easing("steps(1)").easing()), curve(animation.effect().timing().easing()));
            for (int quarter = 0; quarter <= 4; quarter++) {
                animation.currentTime(quarter * 250 * SEC);
                assertEquals(stepEnd(1, quarter / 4.0), progress(animation), 0.01);
            }
        });
        test("Allows setting the easing to a steps(2, end) function", () -> {
            Animation animation = timed(EffectTiming.of(1000 * SEC).fill(EffectTiming.Fill.FORWARDS));
            update(animation, t -> t.easing("steps(2, end)"));
            assertEquals(curve(EffectTiming.auto().easing("steps(2)").easing()), curve(animation.effect().timing().easing()));
            for (int quarter = 0; quarter <= 4; quarter++) {
                animation.currentTime(quarter * 250 * SEC);
                assertEquals(stepEnd(2, quarter / 4.0), progress(animation), 0.01);
            }
        });
        test("Allows setting the easing to a easing function which produces values greater than 1", () -> {
            Animation animation = timed(EffectTiming.of(1000 * SEC).fill(EffectTiming.Fill.FORWARDS));
            update(animation, t -> t.easing("cubic-bezier(0, 1.5, 1, 1.5)"));
            assertEquals(curve(EffectTiming.auto().easing("cubic-bezier(0, 1.5, 1, 1.5)").easing()), curve(animation.effect().timing().easing()));
            for (int quarter = 0; quarter <= 4; quarter++) {
                animation.currentTime(quarter * 250 * SEC);
                assertEquals(bezier(0, 1.5, 1, 1.5, quarter / 4.0), progress(animation), 0.01);
            }
        });
        test("Allows setting the easing to a easing function which produces values less than 1", () -> {
            Animation animation = timed(EffectTiming.of(1000 * SEC).fill(EffectTiming.Fill.FORWARDS));
            update(animation, t -> t.easing("cubic-bezier(0, -0.5, 1, -0.5)"));
            assertEquals(curve(EffectTiming.auto().easing("cubic-bezier(0, -0.5, 1, -0.5)").easing()), curve(animation.effect().timing().easing()));
            for (int quarter = 0; quarter <= 4; quarter++) {
                animation.currentTime(quarter * 250 * SEC);
                assertEquals(bezier(0, -0.5, 1, -0.5, quarter / 4.0), progress(animation), 0.01);
            }
        });
        test("Updates the specified value when setting the easing to 'ease'", () -> {
            Animation animation = timed(EffectTiming.auto());
            update(animation, t -> t.easing("ease"));
            assertEquals(EffectTiming.auto().easing("ease").easing(), animation.effect().timing().easing());
        });
        test("Updates the specified value when setting the easing to 'linear'", () -> {
            Animation animation = timed(EffectTiming.auto());
            update(animation, t -> t.easing("linear"));
            assertEquals(EffectTiming.auto().easing("linear").easing(), animation.effect().timing().easing());
        });
        test("Updates the specified value when setting the easing to 'ease-in'", () -> {
            Animation animation = timed(EffectTiming.auto());
            update(animation, t -> t.easing("ease-in"));
            assertEquals(EffectTiming.auto().easing("ease-in").easing(), animation.effect().timing().easing());
        });
        test("Updates the specified value when setting the easing to 'ease-out'", () -> {
            Animation animation = timed(EffectTiming.auto());
            update(animation, t -> t.easing("ease-out"));
            assertEquals(EffectTiming.auto().easing("ease-out").easing(), animation.effect().timing().easing());
        });
        test("Updates the specified value when setting the easing to 'ease-in-out'", () -> {
            Animation animation = timed(EffectTiming.auto());
            update(animation, t -> t.easing("ease-in-out"));
            assertEquals(EffectTiming.auto().easing("ease-in-out").easing(), animation.effect().timing().easing());
        });
        test("Updates the specified value when setting the easing to 'cubic-bezier(0.1, 5, 0.23, 0)'", () -> {
            Animation animation = timed(EffectTiming.auto());
            update(animation, t -> t.easing("cubic-bezier(0.1, 5, 0.23, 0)"));
            assertEquals(EffectTiming.auto().easing("cubic-bezier(0.1, 5, 0.23, 0)").easing(), animation.effect().timing().easing());
        });
        test("Updates the specified value when setting the easing to 'steps(3, start)'", () -> {
            Animation animation = timed(EffectTiming.auto());
            update(animation, t -> t.easing("steps(3, start)"));
            assertEquals(EffectTiming.auto().easing("steps(3, start)").easing(), animation.effect().timing().easing());
        });
        test("Updates the specified value when setting the easing to 'steps(3)'", () -> {
            Animation animation = timed(EffectTiming.auto());
            update(animation, t -> t.easing("steps(3)"));
            assertEquals(EffectTiming.auto().easing("steps(3)").easing(), animation.effect().timing().easing());
        });
        test("Allows setting the easing of an animation in progress", () -> {
            Animation animation = timed(EffectTiming.of(1000 * SEC).delay(1000 * SEC).fill(EffectTiming.Fill.BOTH).easing("steps(2, start)"));
            update(animation, t -> t.easing("steps(2, end)"));
            assertTime(0, progress(animation));
            animation.currentTime(1750 * SEC);
            assertTime(0.5, progress(animation));
            update(animation, t -> t.easing("steps(2, start)"));
            assertTime(1, progress(animation));
            animation.currentTime(2500 * SEC);
            update(animation, t -> t.easing("steps(2, end)"));
            assertTime(1, progress(animation));
        });
        leaveOut("Throws when setting invalid duration: NaN");
        leaveOut("Throws when setting invalid duration: \"abc\"");
        leaveOut("Throws when setting invalid duration: \"100\"");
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

    /** The web asserts the string it writes back; Java hands out the curve. */
    private static CgEasing curve(CgEasing easing) {
        return easing instanceof CssTimingFunction written ? written.curve() : easing;
    }
}
