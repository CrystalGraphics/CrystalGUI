package com.crystalgui.style.animation;

import com.crystalgraphics.easing.CgEasing;
import com.crystalgui.style.CssLength;
import com.crystalgui.style.Styleable;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StyleValue;
import com.crystalgui.style.property.FontRelative;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleRule;
import com.crystalgui.style.transition.TransitionEngine;
import com.crystalgui.style.variable.DeferredValue;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;

/**
 * Plays CSS {@code animation}s: each frame, every property an element's {@code @keyframes} name is shown at its place
 * between two of them, over the cascade, on the clock transitions run by. A later animation in the list wins a property
 * two of them name.
 *
 * <ul>
 *   <li>A frame that leaves a property out takes it from the cascade at 0% and 100%.</li>
 *   <li>The timing function eases each interval between two frames, as CSS does, not the whole iteration.</li>
 *   <li>{@code animation-composition: add} and {@code accumulate} put an animation's value on top of what is under it,
 *       for numbers, lengths, colours and transforms; anything else replaces.</li>
 *   <li>With an {@link AnimationTimeline} the progress is the timeline's, and duration and delay are not read.</li>
 * </ul>
 */
public final class AnimationEngine {

    private static final Set<StyleProperty<?>> READ = new HashSet<>(Arrays.asList(
            StylePropertyRegistry.ANIMATION_NAME, StylePropertyRegistry.ANIMATION_DURATION,
            StylePropertyRegistry.ANIMATION_TIMING_FUNCTION, StylePropertyRegistry.ANIMATION_DELAY,
            StylePropertyRegistry.ANIMATION_DELAY_END,
            StylePropertyRegistry.ANIMATION_ITERATION_COUNT, StylePropertyRegistry.ANIMATION_DIRECTION,
            StylePropertyRegistry.ANIMATION_FILL_MODE, StylePropertyRegistry.ANIMATION_PLAY_STATE,
            StylePropertyRegistry.ANIMATION_TIMELINE, StylePropertyRegistry.ANIMATION_RANGE_START,
            StylePropertyRegistry.ANIMATION_RANGE_END, StylePropertyRegistry.ANIMATION_COMPOSITION,
            StylePropertyRegistry.ANIMATION_TRIGGER));

    private static final class Running {
        AnimationSpec spec;
        Keyframes frames;
        /** Every property the frames name, once each. */
        StyleProperty<?>[] named;
        long start;
        /** When it was paused, or -1 while it runs. */
        long pausedAt = -1;
        /** Whole iterations begun, -1 before the delay is over. */
        long iteration = -1;
        boolean ended;
        /** A triggered animation's own position: nanoseconds in, which way it runs, and when it was last moved. */
        long held, moved;
        int direction;
        boolean triggered, active;
        /** Where it was last sampled: what it shows is a function of this alone. @see #position */
        double position = Double.NaN;
        /** The frames with each range-placed one at its offset now, or null where none is. */
        Keyframes resolved;
    }

    private static final class Animated {
        final List<Running> running = new ArrayList<>();
        /** Its styles were read again since it was last sampled. */
        boolean stale = true;
        /** It names an animation that has no {@code @keyframes}, which a stylesheet may still bring. */
        boolean waiting;
        /** What is on the element now, by property, so a still frame writes nothing. */
        final Map<StyleProperty<?>, Object> shown = new HashMap<>();
    }

    private final Map<Styleable, Animated> active = new IdentityHashMap<>();
    private final Set<Styleable> changed = new LinkedHashSet<>();
    private final Function<String, Keyframes> keyframes;
    /** What one element's animations come to this frame: a property and its value at the same index. Reused. */
    private final List<StyleProperty<?>> sampled = new ArrayList<>();
    private final List<Object> sampledValues = new ArrayList<>();

    public AnimationEngine(Function<String, Keyframes> keyframes) {
        this.keyframes = keyframes;
    }

    /** Whether an animation is made from {@code property}, so a change to it has to reach {@link #changed}. */
    public static boolean reads(StyleProperty<?> property) {
        return READ.contains(property);
    }

    /** The {@code @keyframes} may be other ones now: every animation looks its own up again at the next tick. */
    public void keyframesChanged() {
        changed.addAll(active.keySet());
    }

    /** {@code element}'s {@code animation-*} values may have changed: read at the next tick. */
    public void changed(Styleable element) {
        changed.add(element);
    }

    /** Whether any animation is running on the clock, or waiting out its delay: not paused, finished or scroll-driven. */
    public boolean isAnimating() {
        if (!changed.isEmpty()) return true;
        for (Animated each : active.values()) {
            for (Running one : each.running) {
                if (one.spec.trigger() != null) {
                    if (one.direction != 0) return true;
                } else if (!one.ended && one.pausedAt < 0 && one.spec.timeline().kind() == AnimationTimeline.Kind.AUTO) {
                    return true;
                }
            }
        }
        return false;
    }

    public void onElementDetached(Styleable element) {
        changed.remove(element);
        Animated gone = active.remove(element);
        if (gone == null) return;
        for (Running one : gone.running) cancelled(element, one);
        for (StyleProperty<?> property : gone.shown.keySet()) element.getStyle().endAnimationSlot(property);
    }

    public void tick() {
        long now = TransitionEngine.now();
        if (!changed.isEmpty()) {
            for (Styleable element : changed) read(element, now);
            changed.clear();
        }
        if (active.isEmpty()) return;
        var entries = active.entrySet().iterator();
        while (entries.hasNext()) {
            var entry = entries.next();
            apply(entry.getKey(), entry.getValue(), now);
            Animated animated = entry.getValue();
            if (animated.running.isEmpty() && animated.shown.isEmpty() && !animated.waiting) entries.remove();
        }
    }

    /** Keeps the animations still named, in their places, and starts the new ones. */
    private void read(Styleable element, long now) {
        List<AnimationSpec> specs = AnimationSpec.of(element.getStyle());
        Animated had = active.get(element);
        if (had == null && specs.isEmpty()) return;
        Animated animated = had == null ? new Animated() : had;
        List<Running> before = new ArrayList<>(animated.running);
        animated.running.clear();
        animated.waiting = false;
        for (AnimationSpec spec : specs) {
            Keyframes frames = keyframes.apply(spec.name());
            if (frames == null) {
                animated.waiting = true;
                continue;
            }
            Running one = null;
            for (int i = 0; i < before.size(); i++) {
                if (before.get(i).spec.name().equals(spec.name())) {
                    one = before.remove(i);
                    break;
                }
            }
            if (one == null) {
                one = new Running();
                one.start = now;
            }
            if (spec.paused() && one.pausedAt < 0) one.pausedAt = now;
            if (!spec.paused() && one.pausedAt >= 0) {
                one.start += now - one.pausedAt;
                one.pausedAt = -1;
            }
            one.spec = spec;
            if (one.frames != frames) one.named = named(frames);
            one.frames = frames;
            animated.running.add(one);
        }
        // What is no longer asked for was cancelled, unless it had finished: `animationcancel`
        for (Running gone : before) cancelled(element, gone);
        animated.stale = true;
        active.put(element, animated);
    }

    private static void cancelled(Styleable element, Running one) {
        if (!one.ended) element.animationEvent(one.spec.name(), AnimationPhase.CANCEL);
    }

    private static StyleProperty<?>[] named(Keyframes frames) {
        Set<StyleProperty<?>> named = new LinkedHashSet<>();
        for (Keyframes.Frame frame : frames.frames()) {
            for (StyleRule.Declaration declaration : frame.declarations()) named.add(declaration.property());
        }
        return named.toArray(new StyleProperty<?>[0]);
    }

    private void apply(Styleable element, Animated animated, long now) {
        // Nothing moved since the last frame: nothing is worked out again
        boolean still = !animated.stale;
        for (int i = 0; i < animated.running.size(); i++) {
            Running one = animated.running.get(i);
            double position = position(element, one, one.pausedAt >= 0 ? one.pausedAt : now);
            still &= position == one.position;
            one.position = position;
        }
        if (still && (animated.shown.isEmpty() || holds(element, animated))) return;
        animated.stale = false;
        sampled.clear();
        sampledValues.clear();
        for (int i = 0; i < animated.running.size(); i++) {
            Running one = animated.running.get(i);
            sample(element, one, one.pausedAt >= 0 ? one.pausedAt : now);
        }
        // What no animation shows any more goes back to the cascade
        if (!animated.shown.isEmpty()) {
            var shown = animated.shown.entrySet().iterator();
            while (shown.hasNext()) {
                var had = shown.next();
                if (sampled.contains(had.getKey())) continue;
                shown.remove();
                element.getStyle().endAnimationSlot(had.getKey());
                notify(element, had.getKey(), had.getValue(), element.getStyle().getComputed(had.getKey()));
            }
        }
        for (int i = 0; i < sampled.size(); i++) {
            StyleProperty<?> property = sampled.get(i);
            Object value = sampledValues.get(i);
            // another writer of the slot, a transition, may have taken it since: write again then
            if (Objects.equals(animated.shown.get(property), value)
                    && Objects.equals(element.getStyle().getComputed(property), value)) continue;
            Object was = element.getStyle().getComputed(property);
            animated.shown.put(property, value);
            write(element, property, was, value);
        }
    }

    /** What {@code one} shows at {@code now}, as one number: its timeline's progress, or its own time. */
    private static double position(Styleable element, Running one, long now) {
        AnimationSpec spec = one.spec;
        if (spec.trigger() != null) {
            long held = triggered(element, one, now);
            return one.triggered ? held : -1;
        }
        if (spec.timeline().kind() != AnimationTimeline.Kind.AUTO) {
            double progress = element.timelineProgress(spec.timeline(), spec.range());
            return Double.isNaN(progress) ? -Double.MAX_VALUE : progress;
        }
        long elapsed = now - one.start - spec.delay();
        if (elapsed < 0) return -1;
        // Past its end it stays there
        return Math.min(elapsed, spec.duration() * spec.iterations() + spec.delayEnd());
    }

    /** Whether everything shown is still on the element: a transition may have taken a slot. */
    private static boolean holds(Styleable element, Animated animated) {
        for (Map.Entry<StyleProperty<?>, Object> shown : animated.shown.entrySet()) {
            if (!Objects.equals(element.getStyle().getComputed(shown.getKey()), shown.getValue())) return false;
        }
        return true;
    }

    @SuppressWarnings("unchecked")
    private static <T> void write(Styleable element, StyleProperty<T> property, Object was, Object value) {
        element.getStyle().tickAnimationSlot(property, (T) value, 0);
        element.computedChanged(property, (T) was, (T) value);
    }

    @SuppressWarnings("unchecked")
    private static <T> void notify(Styleable element, StyleProperty<T> property, Object was, Object now) {
        element.computedChanged(property, (T) was, (T) now);
    }

    /** {@code one} at {@code now}, into {@link #sampled}, and the events it reached since the last. */
    private void sample(Styleable element, Running one, long now) {
        AnimationSpec spec = one.spec;
        if (spec.timeline().kind() != AnimationTimeline.Kind.AUTO) {
            scrolled(element, one);
            return;
        }
        long elapsed = spec.trigger() == null ? now - one.start - spec.delay() : one.held - spec.delay();
        // Not yet triggered: nothing, but for a backwards fill
        if (spec.trigger() != null && !one.triggered) elapsed = -1;
        double iterations = spec.iterations();
        if (elapsed < 0) {
            if (spec.backwards()) values(element, one, directed(spec, 0, 0));
            return;
        }
        double position = spec.duration() <= 0 ? iterations : elapsed / (double) spec.duration();
        if (one.iteration < 0) {
            one.iteration = 0;
            element.animationEvent(spec.name(), AnimationPhase.START);
        }
        if (position >= iterations) {
            // The end event, and the animation being over, wait out `animation-delay-end`
            if (!one.ended && elapsed >= spec.duration() * iterations + spec.delayEnd()) {
                one.ended = true;
                element.animationEvent(spec.name(), AnimationPhase.END);
            }
            if (spec.forwards()) {
                // The end of the last iteration, part of one for a fractional count
                double last = Double.isInfinite(iterations) ? 0 : Math.max(0, Math.ceil(iterations) - 1);
                values(element, one, directed(spec, (long) last, iterations == 0 ? 0 : iterations - last));
            }
            return;
        }
        one.ended = false;
        long iteration = (long) position;
        if (iteration > one.iteration) {
            one.iteration = iteration;
            element.animationEvent(spec.name(), AnimationPhase.ITERATION);
        }
        values(element, one, directed(spec, iteration, position - iteration));
    }

    /** Moves a triggered animation to {@code now} and acts on its trigger: the nanoseconds it is in. */
    private static long triggered(Styleable element, Running one, long now) {
        AnimationSpec spec = one.spec;
        long total = Double.isInfinite(spec.iterations()) ? Long.MAX_VALUE
                : spec.delay() + (long) (spec.duration() * spec.iterations()) + spec.delayEnd();
        if (one.direction != 0 && !spec.paused()) {
            one.held = Math.max(0, Math.min(total, one.held + (now - one.moved) * one.direction));
            if (one.direction > 0 && one.held >= total || one.direction < 0 && one.held <= 0) one.direction = 0;
        }
        one.moved = now;
        int state = element.triggerState(spec.trigger().name(), one.active);
        if (state >= 0 && state == 1 != one.active) {
            one.active = state == 1;
            act(one, one.active ? spec.trigger().in() : spec.trigger().out(), total);
        }
        return one.held;
    }

    private static void act(Running one, AnimationTrigger.Action action, long total) {
        switch (action) {
            case NONE -> {
            }
            case PLAY, PLAY_FORWARDS -> one.direction = 1;
            case PLAY_ONCE -> one.direction = one.triggered ? one.direction : 1;
            case PLAY_BACKWARDS -> one.direction = -1;
            case PAUSE -> one.direction = 0;
            case RESET -> {
                one.held = 0;
                one.direction = 0;
                one.triggered = false;
                one.ended = false;
                one.iteration = -1;
                return;
            }
            case REPLAY -> {
                one.held = 0;
                one.direction = 1;
                one.ended = false;
                one.iteration = -1;
            }
        }
        if (action != AnimationTrigger.Action.NONE && action != AnimationTrigger.Action.PAUSE) one.triggered = true;
        // Finished one way and told to go the same way: from the start of that way
        if (action == AnimationTrigger.Action.PLAY && one.held >= total) one.held = 0;
    }

    /** {@code one} where its timeline is, its iterations spread over the range. */
    private void scrolled(Styleable element, Running one) {
        AnimationSpec spec = one.spec;
        if (spec.timeline().kind() == AnimationTimeline.Kind.NONE) return;
        one.resolved = one.frames.ranged() ? placed(element, one) : null;
        double progress = one.position;
        if (progress == -Double.MAX_VALUE) return;
        double iterations = Double.isInfinite(spec.iterations()) ? 1 : spec.iterations();
        if (progress < 0) {
            if (spec.backwards()) values(element, one, directed(spec, 0, 0));
            return;
        }
        if (one.iteration < 0) {
            one.iteration = 0;
            element.animationEvent(spec.name(), AnimationPhase.START);
        }
        if (progress > 1) {
            if (!one.ended) {
                one.ended = true;
                element.animationEvent(spec.name(), AnimationPhase.END);
            }
            if (!spec.forwards()) return;
            progress = 1;
        } else {
            one.ended = false;
        }
        double position = progress * iterations;
        long iteration = (long) Math.max(0, Math.min(Math.ceil(iterations) - 1, Math.floor(position)));
        values(element, one, directed(spec, iteration, position - iteration));
    }

    /** {@code one}'s frames, those named by a timeline range put where that range falls in the animation's, in order. */
    private static Keyframes placed(Styleable element, Running one) {
        List<Keyframes.Frame> out = new ArrayList<>(one.frames.frames().size());
        for (Keyframes.Frame frame : one.frames.frames()) {
            float offset = frame.offset();
            if (frame.phase() != null) {
                double at = element.edgeProgress(one.spec.timeline(), one.spec.range(),
                        new AnimationRange.Edge(frame.phase(), new CssLength(frame.offset() * 100f, CssLength.Unit.PERCENT)));
                // Where there is no timeline yet, the frame sits where the animation starts
                offset = Double.isNaN(at) ? 0f : (float) Math.max(0, Math.min(1, at));
            }
            out.add(new Keyframes.Frame(offset, frame.declarations(), frame.easing(), frame.composition(), null));
        }
        out.sort(java.util.Comparator.comparingDouble(Keyframes.Frame::offset));
        return new Keyframes(one.frames.name(), out);
    }

    private static double directed(AnimationSpec spec, long iteration, double progress) {
        boolean backwards = spec.reverse() ^ (spec.alternate() && (iteration & 1) == 1);
        return backwards ? 1 - progress : progress;
    }

    private void values(Styleable element, Running one, double at) {
        for (StyleProperty<?> property : one.named) {
            int had = sampled.indexOf(property);
            Object under = had < 0 ? underlying(element, property) : sampledValues.get(had);
            Object value = between(element, one.resolved != null ? one.resolved : one.frames, one.spec, property, at, under);
            if (value == null) continue;
            if (had < 0) {
                sampled.add(property);
                sampledValues.add(value);
            } else {
                sampledValues.set(had, value);       // a later animation wins
            }
        }
    }

    /**
     * {@code property} at {@code at} between the frames that set it. Each frame's value is composed with
     * {@code under} by that frame's {@code animation-composition} (the animation's own where it has none), and the
     * interval it starts eases by that frame's {@code animation-timing-function}.
     */
    @Nullable
    private static <T> T between(Styleable element, Keyframes frames, AnimationSpec spec, StyleProperty<T> property,
                                 double at, @Nullable Object under) {
        float fromAt = 0, toAt = 1;
        T from = null, to = null;
        Keyframes.Frame fromFrame = null;
        for (Keyframes.Frame frame : frames.frames()) {
            T value = declared(element, frame, property);
            if (value == null) continue;
            value = composed(spec, frame, property, under, value);
            if (frame.offset() <= at) {
                from = value;
                fromAt = frame.offset();
                fromFrame = frame;
            }
            // The first frame past `at`; at 1 itself, the frame at 1
            if (frame.offset() > at || frame.offset() >= 1f && at >= 1) {
                to = value;
                toAt = frame.offset();
                break;
            }
        }
        @SuppressWarnings("unchecked") T base = (T) under;
        if (from == null) from = base;
        if (to == null) to = base;
        if (from == null || to == null) return from != null ? from : to;
        if (toAt <= fromAt) return to;
        CgEasing easing = fromFrame != null && fromFrame.easing() != null ? fromFrame.easing() : spec.easing();
        float local = (float) easing.ease(Math.max(0, Math.min(1, (at - fromAt) / (toAt - fromAt))));
        return property.getInterpolator().interpolate(from, to, local);
    }

    @SuppressWarnings("unchecked")
    private static <T> T composed(AnimationSpec spec, Keyframes.Frame frame, StyleProperty<T> property,
                                  @Nullable Object under, T value) {
        Composition.Mode mode = frame.composition() == null ? spec.composition() : Composition.Mode.of(frame.composition());
        return mode == Composition.Mode.REPLACE ? value : (T) Composition.combine(mode, property, under, value);
    }

    private static <T> T underlying(Styleable element, StyleProperty<T> property) {
        return element.getStyle().getSettled(property);
    }

    @SuppressWarnings("unchecked")
    @Nullable
    private static <T> T declared(Styleable element, Keyframes.Frame frame, StyleProperty<T> property) {
        T found = null;
        for (StyleRule.Declaration declaration : frame.declarations()) {
            if (declaration.property() != property) continue;
            StyleValue<?> value = declaration.value();
            if (value instanceof DeferredValue<?> deferred) value = deferred.resolve(element.getStyle().environment());
            if (value == null) continue;
            if (value instanceof FontRelative<?> relative && relative.isFontRelative()) {
                Float size = element.getStyle().getComputed(StylePropertyRegistry.FONT_SIZE);
                if (size == null) continue;
                found = (T) relative.resolveAgainst(size);
            } else {
                found = (T) value.compute();
            }
        }
        return found;
    }
}
