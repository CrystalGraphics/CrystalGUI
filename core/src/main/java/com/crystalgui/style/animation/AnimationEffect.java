package com.crystalgui.style.animation;

import org.jetbrains.annotations.Nullable;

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
    GroupEffect parent;

    AnimationEffect(EffectTiming timing) {
        this.timing = timing;
    }

    void attach(Runnable changed, LongSupplier localTime) {
        this.changed = changed;
        this.localTime = localTime;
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

    /** Where the effect is: the numbers the web's {@code getComputedTiming()} has. Times are milliseconds. */
    public record Computed(double endTime, double activeDuration, @Nullable Double localTime, @Nullable Double progress,
                           @Nullable Double currentIteration) {
    }

    public Computed computedTiming() {
        double duration = iterationDuration();
        double active = EffectTiming.active(duration, timing.iterations());
        Double local = localTime == null || localTime.getAsLong() == AnimationEngine.UNRESOLVED ? null
                : localTime.getAsLong() / 1e6;
        Double progress = null, iteration = null;
        if (local != null && local >= timing.delay()) {
            double elapsed = local - timing.delay();
            double overall = duration <= 0 ? timing.iterations() : Math.min(elapsed, active) / duration;
            double begun = overall + timing.iterationStart();
            double whole = Math.floor(begun);
            if (elapsed >= active && !Double.isInfinite(active) && begun > 0 && begun == whole) whole -= 1;
            iteration = whole;
            progress = Math.max(0, Math.min(1, begun - whole));
        }
        return new Computed(endTime(), active, local, progress, iteration);
    }
}
