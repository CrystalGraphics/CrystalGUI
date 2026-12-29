package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import java.util.List;

import com.crystalgui.style.animation.AnimationEffect;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.KeyframeEffect;

final class GetComputedTiming extends WaapiPage {

    GetComputedTiming() {
        super("web-animations/interfaces/AnimationEffect/getComputedTiming.html");
        test("values of getComputedTiming() when a KeyframeEffect is constructed without any KeyframeEffectOptions object", () -> {
            EffectTiming timing = new KeyframeEffect(createDiv(), List.of(), EffectTiming.auto()).computedTiming().timing();
            assertTime(0, timing.delay());
            assertTime(0, timing.endDelay());
            assertEquals(EffectTiming.Fill.NONE, timing.fill());
            assertTime(0, timing.iterationStart());
            assertTime(1, timing.iterations());
            assertTime(0, timing.duration());
            assertEquals(EffectTiming.Direction.NORMAL, timing.direction());
            assertEquals(EffectTiming.auto().easing("linear").easing(), timing.easing());
        });
        test("values of getComputedTiming() when a KeyframeEffect is constructed by an empty KeyframeEffectOptions object", () -> {
            EffectTiming timing = new KeyframeEffect(createDiv(), List.of(), EffectTiming.auto()).computedTiming().timing();
            assertTime(0, timing.delay());
            assertTime(0, timing.endDelay());
            assertEquals(EffectTiming.Fill.NONE, timing.fill());
            assertTime(0, timing.iterationStart());
            assertTime(1, timing.iterations());
            assertTime(0, timing.duration());
            assertEquals(EffectTiming.Direction.NORMAL, timing.direction());
            assertEquals(EffectTiming.auto().easing("linear").easing(), timing.easing());
        });
        test("values of getComputedTiming() when a KeyframeEffect is constructed by a normal KeyframeEffectOptions object", () -> {
            EffectTiming timing = new KeyframeEffect(createDiv(), List.of(), EffectTiming.auto().delay(1000).endDelay(2000).fill(EffectTiming.Fill.AUTO).iterationStart(0.5).iterations(5.5).direction(EffectTiming.Direction.ALTERNATE).easing("steps(2)")).computedTiming().timing();
            assertTime(1000, timing.delay());
            assertTime(2000, timing.endDelay());
            assertEquals(EffectTiming.Fill.NONE, timing.fill());
            assertTime(0.5, timing.iterationStart());
            assertTime(5.5, timing.iterations());
            assertTime(0, timing.duration());
            assertEquals(EffectTiming.Direction.ALTERNATE, timing.direction());
            assertEquals(EffectTiming.auto().easing("steps(2)").easing(), timing.easing());
        });
        test("values of getComputedTiming() when a KeyframeEffect is constructed by a double value", () -> {
            EffectTiming timing = new KeyframeEffect(createDiv(), List.of(), EffectTiming.of(3000)).computedTiming().timing();
            assertTime(0, timing.delay());
            assertTime(0, timing.endDelay());
            assertEquals(EffectTiming.Fill.NONE, timing.fill());
            assertTime(0, timing.iterationStart());
            assertTime(1, timing.iterations());
            assertTime(3000, timing.duration());
            assertEquals(EffectTiming.Direction.NORMAL, timing.direction());
            assertEquals(EffectTiming.auto().easing("linear").easing(), timing.easing());
        });
        test("values of getComputedTiming() when a KeyframeEffect is constructed by +Infinity", () -> {
            EffectTiming timing = new KeyframeEffect(createDiv(), List.of(), EffectTiming.of(Double.POSITIVE_INFINITY)).computedTiming().timing();
            assertTime(0, timing.delay());
            assertTime(0, timing.endDelay());
            assertEquals(EffectTiming.Fill.NONE, timing.fill());
            assertTime(0, timing.iterationStart());
            assertTime(1, timing.iterations());
            assertTime(Double.POSITIVE_INFINITY, timing.duration());
            assertEquals(EffectTiming.Direction.NORMAL, timing.direction());
            assertEquals(EffectTiming.auto().easing("linear").easing(), timing.easing());
        });
        test("values of getComputedTiming() when a KeyframeEffect is constructed by an Infinity duration", () -> {
            EffectTiming timing = new KeyframeEffect(createDiv(), List.of(), EffectTiming.auto().duration(Double.POSITIVE_INFINITY)).computedTiming().timing();
            assertTime(0, timing.delay());
            assertTime(0, timing.endDelay());
            assertEquals(EffectTiming.Fill.NONE, timing.fill());
            assertTime(0, timing.iterationStart());
            assertTime(1, timing.iterations());
            assertTime(Double.POSITIVE_INFINITY, timing.duration());
            assertEquals(EffectTiming.Direction.NORMAL, timing.direction());
            assertEquals(EffectTiming.auto().easing("linear").easing(), timing.easing());
        });
        test("values of getComputedTiming() when a KeyframeEffect is constructed by an auto duration", () -> {
            EffectTiming timing = new KeyframeEffect(createDiv(), List.of(), EffectTiming.auto()).computedTiming().timing();
            assertTime(0, timing.delay());
            assertTime(0, timing.endDelay());
            assertEquals(EffectTiming.Fill.NONE, timing.fill());
            assertTime(0, timing.iterationStart());
            assertTime(1, timing.iterations());
            assertTime(0, timing.duration());
            assertEquals(EffectTiming.Direction.NORMAL, timing.direction());
            assertEquals(EffectTiming.auto().easing("linear").easing(), timing.easing());
        });
        test("values of getComputedTiming() when a KeyframeEffect is constructed by an Infinity iterations", () -> {
            EffectTiming timing = new KeyframeEffect(createDiv(), List.of(), EffectTiming.auto().iterations(Double.POSITIVE_INFINITY)).computedTiming().timing();
            assertTime(0, timing.delay());
            assertTime(0, timing.endDelay());
            assertEquals(EffectTiming.Fill.NONE, timing.fill());
            assertTime(0, timing.iterationStart());
            assertTime(Double.POSITIVE_INFINITY, timing.iterations());
            assertTime(0, timing.duration());
            assertEquals(EffectTiming.Direction.NORMAL, timing.direction());
            assertEquals(EffectTiming.auto().easing("linear").easing(), timing.easing());
        });
        test("values of getComputedTiming() when a KeyframeEffect is constructed by an auto fill", () -> {
            EffectTiming timing = new KeyframeEffect(createDiv(), List.of(), EffectTiming.auto().fill(EffectTiming.Fill.AUTO)).computedTiming().timing();
            assertTime(0, timing.delay());
            assertTime(0, timing.endDelay());
            assertEquals(EffectTiming.Fill.NONE, timing.fill());
            assertTime(0, timing.iterationStart());
            assertTime(1, timing.iterations());
            assertTime(0, timing.duration());
            assertEquals(EffectTiming.Direction.NORMAL, timing.direction());
            assertEquals(EffectTiming.auto().easing("linear").easing(), timing.easing());
        });
        test("values of getComputedTiming() when a KeyframeEffect is constructed by a forwards fill", () -> {
            EffectTiming timing = new KeyframeEffect(createDiv(), List.of(), EffectTiming.auto().fill(EffectTiming.Fill.FORWARDS)).computedTiming().timing();
            assertTime(0, timing.delay());
            assertTime(0, timing.endDelay());
            assertEquals(EffectTiming.Fill.FORWARDS, timing.fill());
            assertTime(0, timing.iterationStart());
            assertTime(1, timing.iterations());
            assertTime(0, timing.duration());
            assertEquals(EffectTiming.Direction.NORMAL, timing.direction());
            assertEquals(EffectTiming.auto().easing("linear").easing(), timing.easing());
        });
        test("getComputedTiming().activeDuration for an empty KeyframeEffectOptions object", () -> {
            assertTime(0, new KeyframeEffect(createDiv(), List.of(), EffectTiming.auto()).computedTiming().activeDuration());
        });
        test("getComputedTiming().activeDuration for a non-zero duration and default iteration count", () -> {
            assertTime(1000, new KeyframeEffect(createDiv(), List.of(), EffectTiming.auto().duration(1000)).computedTiming().activeDuration());
        });
        test("getComputedTiming().activeDuration for a non-zero duration and integral iteration count", () -> {
            assertTime(7000, new KeyframeEffect(createDiv(), List.of(), EffectTiming.auto().duration(1000).iterations(7)).computedTiming().activeDuration());
        });
        test("getComputedTiming().activeDuration for a non-zero duration and fractional iteration count", () -> {
            assertTime(2500, new KeyframeEffect(createDiv(), List.of(), EffectTiming.auto().duration(1000).iterations(2.5)).computedTiming().activeDuration());
        });
        test("getComputedTiming().activeDuration for an non-zero duration and infinite iteration count", () -> {
            assertTime(Double.POSITIVE_INFINITY, new KeyframeEffect(createDiv(), List.of(), EffectTiming.auto().duration(1000).iterations(Double.POSITIVE_INFINITY)).computedTiming().activeDuration());
        });
        test("getComputedTiming().activeDuration for an non-zero duration and zero iteration count", () -> {
            assertTime(0, new KeyframeEffect(createDiv(), List.of(), EffectTiming.auto().duration(1000).iterations(0)).computedTiming().activeDuration());
        });
        test("getComputedTiming().activeDuration for a zero duration and default iteration count", () -> {
            assertTime(0, new KeyframeEffect(createDiv(), List.of(), EffectTiming.auto().duration(0)).computedTiming().activeDuration());
        });
        test("getComputedTiming().activeDuration for a zero duration and fractional iteration count", () -> {
            assertTime(0, new KeyframeEffect(createDiv(), List.of(), EffectTiming.auto().duration(0).iterations(2.5)).computedTiming().activeDuration());
        });
        test("getComputedTiming().activeDuration for a zero duration and infinite iteration count", () -> {
            assertTime(0, new KeyframeEffect(createDiv(), List.of(), EffectTiming.auto().duration(0).iterations(Double.POSITIVE_INFINITY)).computedTiming().activeDuration());
        });
        test("getComputedTiming().activeDuration for a zero duration and zero iteration count", () -> {
            assertTime(0, new KeyframeEffect(createDiv(), List.of(), EffectTiming.auto().duration(0).iterations(0)).computedTiming().activeDuration());
        });
        test("getComputedTiming().activeDuration for an infinite duration and default iteration count", () -> {
            assertTime(Double.POSITIVE_INFINITY, new KeyframeEffect(createDiv(), List.of(), EffectTiming.auto().duration(Double.POSITIVE_INFINITY)).computedTiming().activeDuration());
        });
        test("getComputedTiming().activeDuration for an infinite duration and zero iteration count", () -> {
            assertTime(0, new KeyframeEffect(createDiv(), List.of(), EffectTiming.auto().duration(Double.POSITIVE_INFINITY).iterations(0)).computedTiming().activeDuration());
        });
        test("getComputedTiming().activeDuration for an infinite duration and fractional iteration count", () -> {
            assertTime(Double.POSITIVE_INFINITY, new KeyframeEffect(createDiv(), List.of(), EffectTiming.auto().duration(Double.POSITIVE_INFINITY).iterations(2.5)).computedTiming().activeDuration());
        });
        test("getComputedTiming().activeDuration for an infinite duration and infinite iteration count", () -> {
            assertTime(Double.POSITIVE_INFINITY, new KeyframeEffect(createDiv(), List.of(), EffectTiming.auto().duration(Double.POSITIVE_INFINITY).iterations(Double.POSITIVE_INFINITY)).computedTiming().activeDuration());
        });
        test("getComputedTiming().endTime for an empty KeyframeEffectOptions object", () -> {
            assertTime(0, new KeyframeEffect(createDiv(), List.of(), EffectTiming.auto()).computedTiming().endTime());
        });
        test("getComputedTiming().endTime for a non-zero duration and default iteration count", () -> {
            assertTime(1000, new KeyframeEffect(createDiv(), List.of(), EffectTiming.auto().duration(1000)).computedTiming().endTime());
        });
        test("getComputedTiming().endTime for a non-zero duration and non-default iteration count", () -> {
            assertTime(2500, new KeyframeEffect(createDiv(), List.of(), EffectTiming.auto().duration(1000).iterations(2.5)).computedTiming().endTime());
        });
        test("getComputedTiming().endTime for a non-zero duration and non-zero delay", () -> {
            assertTime(2500, new KeyframeEffect(createDiv(), List.of(), EffectTiming.auto().duration(1000).delay(1500)).computedTiming().endTime());
        });
        test("getComputedTiming().endTime for a non-zero duration, non-zero delay and non-default iteration", () -> {
            assertTime(3500, new KeyframeEffect(createDiv(), List.of(), EffectTiming.auto().duration(1000).delay(1500).iterations(2)).computedTiming().endTime());
        });
        test("getComputedTiming().endTime for an infinite iteration count", () -> {
            assertTime(Double.POSITIVE_INFINITY, new KeyframeEffect(createDiv(), List.of(), EffectTiming.auto().duration(1000).iterations(Double.POSITIVE_INFINITY)).computedTiming().endTime());
        });
        test("getComputedTiming().endTime for an infinite duration", () -> {
            assertTime(Double.POSITIVE_INFINITY, new KeyframeEffect(createDiv(), List.of(), EffectTiming.auto().duration(Double.POSITIVE_INFINITY).iterations(10)).computedTiming().endTime());
        });
        test("getComputedTiming().endTime for an infinite duration and delay", () -> {
            assertTime(Double.POSITIVE_INFINITY, new KeyframeEffect(createDiv(), List.of(), EffectTiming.auto().duration(Double.POSITIVE_INFINITY).iterations(10).delay(1000)).computedTiming().endTime());
        });
        test("getComputedTiming().endTime for an infinite duration and negative delay", () -> {
            assertTime(Double.POSITIVE_INFINITY, new KeyframeEffect(createDiv(), List.of(), EffectTiming.auto().duration(Double.POSITIVE_INFINITY).iterations(10).delay(-1000)).computedTiming().endTime());
        });
        test("getComputedTiming().endTime for an non-zero duration and negative delay", () -> {
            assertTime(1000, new KeyframeEffect(createDiv(), List.of(), EffectTiming.auto().duration(1000).iterations(2).delay(-1000)).computedTiming().endTime());
        });
        test("getComputedTiming().endTime for an non-zero duration and negative delay greater than active duration", () -> {
            assertTime(0, new KeyframeEffect(createDiv(), List.of(), EffectTiming.auto().duration(1000).iterations(2).delay(-3000)).computedTiming().endTime());
        });
        test("getComputedTiming().endTime for a zero duration and negative delay", () -> {
            assertTime(0, new KeyframeEffect(createDiv(), List.of(), EffectTiming.auto().duration(0).iterations(2).delay(-1000)).computedTiming().endTime());
        });
        leaveOut("getComputedTiming().startTime for an empty KeyframeEffectOptions object");
        leaveOut("getComputedTiming().startTime for a non-zero duration and delay");
        leaveOut("getComputedTiming().startTime for a negative delay");
        leaveOut("getComputedTiming().startTime for a non-default iteration count and iterationStart");
        leaveOut("getComputedTiming().startTime for an infinite duration");
    }
}
