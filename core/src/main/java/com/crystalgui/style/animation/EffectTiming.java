package com.crystalgui.style.animation;

import com.crystalgraphics.easing.CgEasing;
import com.crystalgraphics.easing.CgEasings;
import com.crystalgraphics.easing.CgSpringEasing;

/**
 * The timing of an effect, as the web's {@code EffectTiming} has it. Times are milliseconds.
 *
 * <pre>{@code
 * EffectTiming timing = EffectTiming.of(400).iterations(3).direction(EffectTiming.Direction.ALTERNATE)
 *         .easing(CgEasings.LINEAR).fill(EffectTiming.Fill.FORWARDS);
 * }</pre>
 *
 * <p>Immutable: each setter answers a changed copy.</p>
 *
 * @param duration {@code NaN} for {@code auto}: 0 for a clock, the timeline's length for a scroll
 */
public record EffectTiming(double delay, double endDelay, Fill fill, double iterationStart, double iterations,
                           double duration, Direction direction, CgEasing easing) {

    public enum Fill { AUTO, NONE, FORWARDS, BACKWARDS, BOTH }

    public enum Direction { NORMAL, REVERSE, ALTERNATE, ALTERNATE_REVERSE }

    public EffectTiming {
        if (!(iterations >= 0)) throw new IllegalArgumentException("iterations " + iterations + " is below 0");
        if (!(iterationStart >= 0)) throw new IllegalArgumentException("iterationStart " + iterationStart + " is below 0");
        if (duration < 0) throw new IllegalArgumentException("duration " + duration + " is below 0");
        if (easing == null) throw new IllegalArgumentException("easing is null");
    }

    /** One iteration of {@code ms}, no delay, no fill, easing {@code linear}: what {@code animate(keyframes, ms)} means. */
    public static EffectTiming of(double ms) {
        return new EffectTiming(0, 0, Fill.AUTO, 0, 1, ms, Direction.NORMAL, CgEasings.LINEAR);
    }

    /**
     * One iteration that lasts as long as {@code spring} takes to settle, eased by it: a spring described by its
     * physics, or by a bounce and how long it seems to take, with no duration to choose.
     *
     * <pre>{@code
     * drawer.animate(frames, EffectTiming.spring(CgSpringEasing.physics(1, 170, 26, 0)));
     * card.animate(frames, EffectTiming.spring(CgSpringEasing.visual(0.2, 0.35, 0)).fill(EffectTiming.Fill.FORWARDS));
     * }</pre>
     *
     * A spring timed by its item ({@code CgEasings.spring(bounce)}) has no time of its own: give it a duration with
     * {@link #of} and {@link #easing} instead.
     *
     * @throws IllegalArgumentException for a spring with no time of its own
     */
    public static EffectTiming spring(CgSpringEasing spring) {
        double seconds = spring.seconds();
        if (Double.isNaN(seconds)) {
            throw new IllegalArgumentException(spring + " is timed by its item: use of(ms).easing(spring)");
        }
        return of(seconds * 1000).easing(spring);
    }

    /** The web's defaults, with {@code auto} for a duration. */
    public static EffectTiming auto() {
        return of(Double.NaN);
    }

    public EffectTiming delay(double ms) {
        return new EffectTiming(ms, endDelay, fill, iterationStart, iterations, duration, direction, easing);
    }

    public EffectTiming endDelay(double ms) {
        return new EffectTiming(delay, ms, fill, iterationStart, iterations, duration, direction, easing);
    }

    public EffectTiming fill(Fill value) {
        return new EffectTiming(delay, endDelay, value, iterationStart, iterations, duration, direction, easing);
    }

    public EffectTiming iterationStart(double value) {
        return new EffectTiming(delay, endDelay, fill, value, iterations, duration, direction, easing);
    }

    /** {@code Double.POSITIVE_INFINITY} for {@code Infinity}. */
    public EffectTiming iterations(double value) {
        return new EffectTiming(delay, endDelay, fill, iterationStart, value, duration, direction, easing);
    }

    public EffectTiming duration(double ms) {
        return new EffectTiming(delay, endDelay, fill, iterationStart, iterations, ms, direction, easing);
    }

    public EffectTiming direction(Direction value) {
        return new EffectTiming(delay, endDelay, fill, iterationStart, iterations, duration, value, easing);
    }

    public EffectTiming easing(CgEasing value) {
        return new EffectTiming(delay, endDelay, fill, iterationStart, iterations, duration, direction, value);
    }

    /** {@code delay + duration x iterations + endDelay}: when the effect is over. */
    public double endTime() {
        double active = Double.isNaN(duration) ? 0 : duration * iterations;
        return Math.max(0, delay + active + endDelay);
    }
}
