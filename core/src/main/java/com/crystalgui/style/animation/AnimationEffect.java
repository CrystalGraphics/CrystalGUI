package com.crystalgui.style.animation;

import com.crystalgraphics.easing.CgEasing;
import com.crystalgraphics.easing.CgStepsEasing;
import com.crystalgui.style.transition.CssTimingFunction;
import org.jetbrains.annotations.Nullable;

import java.util.function.DoubleSupplier;
import java.util.function.LongSupplier;

/**
 * What an animation plays, with its timing: a {@link KeyframeEffect} on one element, or a {@link GroupEffect} of others
 * timed together. The web's {@code AnimationEffect}.
 *
 * <pre>{@code
 * AnimationEffect effect = animation.effect();
 * effect.updateTiming(effect.timing().delay(200));          // any effect: its timing
 * if (effect instanceof KeyframeEffect frames) frames.keyframes(List.of(Keyframe.at(1).set("opacity", "0")));
 * }</pre>
 *
 * <ul>
 *   <li>An effect inside a group takes its time from the group: {@link #parent()} is that group.</li>
 *   <li>A duration of {@code auto} ({@link EffectTiming#auto()}) is a group's children's length, and 0 for keyframes.</li>
 * </ul>
 */
public abstract class AnimationEffect {

    EffectTiming timing;
    /** Told after a change, so the animation playing this takes it; set by the engine. */
    @Nullable
    Runnable changed;
    @Nullable
    private LongSupplier localTime;
    @Nullable
    private DoubleSupplier rate;
    @Nullable
    GroupEffect parent;

    AnimationEffect(EffectTiming timing) {
        this.timing = timing;
    }

    void attach(Runnable changed, LongSupplier localTime, DoubleSupplier rate) {
        this.changed = changed;
        this.localTime = localTime;
        this.rate = rate;
    }

    /** Tells whatever plays it, and the group it is in, that it changed. */
    void fireChanged() {
        if (changed != null) changed.run();
        if (parent != null) parent.fireChanged();
    }

    public EffectTiming timing() {
        return timing;
    }

    /** Changes the timing, and the animation playing this takes it from now on. */
    public void updateTiming(EffectTiming value) {
        this.timing = value;
        fireChanged();
    }

    /** The group it is in, which times it, or null. */
    /** What the style now says it is, which is nobody's change to hear of. */
    void follow(EffectTiming value) {
        this.timing = value;
    }

    @Nullable
    public GroupEffect parent() {
        return parent;
    }

    /** Its iteration duration where its timing says {@code auto}: a group's children's length, 0 for keyframes. */
    abstract double intrinsicDuration();

    /** One iteration's length in milliseconds, {@code auto} resolved. */
    double iterationDuration() {
        return Double.isNaN(timing.duration()) ? intrinsicDuration() : timing.duration();
    }

    /** Its whole length in milliseconds, delays included, as the web's end time: never below 0. */
    double endTime() {
        double active = EffectTiming.active(iterationDuration(), timing.iterations());
        if (Double.isNaN(active)) active = 0;
        return Math.max(0, timing.delay() + active + timing.endDelay());
    }

    /**
     * Where the effect is: the web's {@code getComputedTiming()}. Times are milliseconds.
     *
     * <pre>{@code
     * AnimationEffect.Computed now = effect.computedTiming();
     * if (now.progress() != null) glow(now.progress());      // null while it has no effect
     * double lasts = now.timing().duration();                // auto worked out
     * }</pre>
     *
     * @param progress         how far through this play, its direction and easing applied: what its keyframes are read
     *                         at. Null before its start or past its end unless its fill holds it, and until it plays
     * @param currentIteration which play it is on, the first 0; null when {@code progress} is
     * @param timing           {@link #timing()} with its autos worked out
     */
    public record Computed(double endTime, double activeDuration, @Nullable Double localTime, @Nullable Double progress,
                           @Nullable Double currentIteration, EffectTiming timing) {
    }

    public Computed computedTiming() {
        double duration = iterationDuration();
        double active = EffectTiming.active(duration, timing.iterations());
        double end = endTime();
        EffectTiming.Fill fill = timing.fill() == EffectTiming.Fill.AUTO ? EffectTiming.Fill.NONE : timing.fill();
        EffectTiming resolved = timing.fill(fill).duration(duration);
        Double local = localTime == null || localTime.getAsLong() == AnimationEngine.UNRESOLVED ? null
                : localTime.getAsLong() / 1e6;
        if (local == null) return new Computed(end, active, null, null, null, resolved);

        boolean backwards = rate != null && rate.getAsDouble() < 0;
        double starts = Math.max(Math.min(timing.delay(), end), 0);
        double ends = Math.max(Math.min(timing.delay() + active, end), 0);
        boolean before = local < starts || backwards && local == starts;
        boolean after = !before && (local > ends || !backwards && local == ends);
        boolean held = before ? fill == EffectTiming.Fill.BACKWARDS || fill == EffectTiming.Fill.BOTH
                : !after || fill == EffectTiming.Fill.FORWARDS || fill == EffectTiming.Fill.BOTH;
        if (!held) return new Computed(end, active, local, null, null, resolved);

        double into = local - timing.delay();
        double activeTime = before ? Math.max(into, 0) : after ? Math.max(Math.min(into, active), 0) : into;
        double overall = (duration == 0 ? before ? 0 : timing.iterations() : activeTime / duration)
                + timing.iterationStart();
        double simple = Double.isInfinite(overall) ? timing.iterationStart() % 1 : overall % 1;
        if (simple == 0 && !before && activeTime == active && timing.iterations() != 0) simple = 1;
        double iteration = after && Double.isInfinite(timing.iterations()) ? Double.POSITIVE_INFINITY
                : simple == 1 ? Math.floor(overall) - 1 : Math.floor(overall);

        boolean reversed = switch (timing.direction()) {
            case NORMAL -> false;
            case REVERSE -> true;
            // An endless count of plays counts as an even one
            case ALTERNATE -> !Double.isInfinite(iteration) && iteration % 2 != 0;
            case ALTERNATE_REVERSE -> Double.isInfinite(iteration) || iteration % 2 == 0;
        };
        double directed = reversed ? 1 - simple : simple;
        boolean notBegun = before && !reversed || after && reversed;
        return new Computed(end, active, local, eased(timing.easing(), directed, notBegun), iteration, resolved);
    }

    /** {@code easing} at {@code at}; a {@code steps()} not yet begun has not made its jump there. */
    static double eased(CgEasing easing, double at, boolean notBegun) {
        CgEasing curve = easing instanceof CssTimingFunction written ? written.curve() : easing;
        return curve instanceof CgStepsEasing steps ? steps.ease(at, notBegun) : curve.ease(at);
    }
}
