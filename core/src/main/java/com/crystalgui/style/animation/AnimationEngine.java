package com.crystalgui.style.animation;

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
 *   <li>{@code animation-composition} is not read: an animation replaces what is under it.</li>
 * </ul>
 */
public final class AnimationEngine {

    private static final class Running {
        AnimationSpec spec;
        Keyframes frames;
        long start;
        /** When it was paused, or -1 while it runs. */
        long pausedAt = -1;
        /** Whole iterations begun, -1 before the delay is over. */
        long iteration = -1;
        boolean ended;
    }

    private static final class Animated {
        final List<Running> running = new ArrayList<>();
        /** What is on the element now, by property, so a still frame writes nothing. */
        final Map<StyleProperty<?>, Object> shown = new HashMap<>();
    }

    private final Map<Styleable, Animated> active = new IdentityHashMap<>();
    private final Set<Styleable> changed = new LinkedHashSet<>();
    private final Function<String, Keyframes> keyframes;

    public AnimationEngine(Function<String, Keyframes> keyframes) {
        this.keyframes = keyframes;
    }

    /** {@code element}'s {@code animation-*} values may have changed: read at the next tick. */
    public void changed(Styleable element) {
        changed.add(element);
    }

    /** Whether any animation is running, or waiting out its delay: not one paused or finished. */
    public boolean isAnimating() {
        if (!changed.isEmpty()) return true;
        for (Animated each : active.values()) {
            for (Running one : each.running) {
                if (!one.ended && one.pausedAt < 0) return true;
            }
        }
        return false;
    }

    public void onElementDetached(Styleable element) {
        changed.remove(element);
        Animated gone = active.remove(element);
        if (gone == null) return;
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
            if (entry.getValue().running.isEmpty() && entry.getValue().shown.isEmpty()) entries.remove();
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
        for (AnimationSpec spec : specs) {
            Keyframes frames = keyframes.apply(spec.name());
            if (frames == null) continue;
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
            one.frames = frames;
            animated.running.add(one);
        }
        active.put(element, animated);
    }

    private void apply(Styleable element, Animated animated, long now) {
        Map<StyleProperty<?>, Object> values = new HashMap<>();
        for (Running one : animated.running) sample(element, one, one.pausedAt >= 0 ? one.pausedAt : now, values);
        Set<StyleProperty<?>> dropped = new HashSet<>(animated.shown.keySet());
        dropped.removeAll(values.keySet());
        for (StyleProperty<?> property : dropped) {
            Object was = animated.shown.remove(property);
            element.getStyle().endAnimationSlot(property);
            notify(element, property, was, element.getStyle().getComputed(property));
        }
        for (var value : values.entrySet()) {
            StyleProperty<?> property = value.getKey();
            // another writer of the slot, a transition, may have taken it since: write again then
            if (Objects.equals(animated.shown.get(property), value.getValue())
                    && Objects.equals(element.getStyle().getComputed(property), value.getValue())) continue;
            Object was = element.getStyle().getComputed(property);
            animated.shown.put(property, value.getValue());
            write(element, property, was, value.getValue());
        }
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

    /** {@code one} at {@code now}, into {@code out}, and the events it reached since the last. */
    private void sample(Styleable element, Running one, long now, Map<StyleProperty<?>, Object> out) {
        AnimationSpec spec = one.spec;
        long elapsed = now - one.start - spec.delay();
        double iterations = spec.iterations();
        if (elapsed < 0) {
            if (spec.backwards()) values(element, one.frames, spec, directed(spec, 0, 0), out);
            return;
        }
        double position = spec.duration() <= 0 ? iterations : elapsed / (double) spec.duration();
        if (one.iteration < 0) {
            one.iteration = 0;
            element.animationEvent(spec.name(), AnimationPhase.START);
        }
        if (position >= iterations) {
            if (!one.ended) {
                one.ended = true;
                element.animationEvent(spec.name(), AnimationPhase.END);
            }
            if (spec.forwards()) {
                // The end of the last iteration, part of one for a fractional count
                double last = Double.isInfinite(iterations) ? 0 : Math.max(0, Math.ceil(iterations) - 1);
                values(element, one.frames, spec, directed(spec, (long) last, iterations == 0 ? 0 : iterations - last), out);
            }
            return;
        }
        one.ended = false;
        long iteration = (long) position;
        if (iteration > one.iteration) {
            one.iteration = iteration;
            element.animationEvent(spec.name(), AnimationPhase.ITERATION);
        }
        values(element, one.frames, spec, directed(spec, iteration, position - iteration), out);
    }

    private static double directed(AnimationSpec spec, long iteration, double progress) {
        boolean backwards = spec.reverse() ^ (spec.alternate() && (iteration & 1) == 1);
        return backwards ? 1 - progress : progress;
    }

    private static void values(Styleable element, Keyframes frames, AnimationSpec spec, double at,
                               Map<StyleProperty<?>, Object> out) {
        Set<StyleProperty<?>> named = new LinkedHashSet<>();
        for (Keyframes.Frame frame : frames.frames()) {
            for (StyleRule.Declaration declaration : frame.declarations()) named.add(declaration.property());
        }
        for (StyleProperty<?> property : named) {
            Object value = between(element, frames, spec, property, at);
            if (value != null) out.put(property, value);
        }
    }

    @Nullable
    private static <T> T between(Styleable element, Keyframes frames, AnimationSpec spec, StyleProperty<T> property,
                                 double at) {
        float fromAt = 0, toAt = 1;
        T from = null, to = null;
        for (Keyframes.Frame frame : frames.frames()) {
            T value = declared(element, frame, property);
            if (value == null) continue;
            if (frame.offset() <= at) {
                from = value;
                fromAt = frame.offset();
            }
            // The first frame past `at`; at 1 itself, the frame at 1
            if (frame.offset() > at || frame.offset() >= 1f && at >= 1) {
                to = value;
                toAt = frame.offset();
                break;
            }
        }
        if (from == null) from = underlying(element, property);
        if (to == null) to = underlying(element, property);
        if (from == null || to == null) return from != null ? from : to;
        if (toAt <= fromAt) return to;
        float local = (float) spec.easing().ease(Math.max(0, Math.min(1, (at - fromAt) / (toAt - fromAt))));
        return property.getInterpolator().interpolate(from, to, local);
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
