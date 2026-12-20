package com.crystalgui.style.animation;

import com.crystalgraphics.easing.CgEasing;
import com.crystalgraphics.easing.CgEasings;
import com.crystalgui.style.Styleable;
import com.crystalgui.style.property.Shorthand;
import com.crystalgui.style.property.Shorthands;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.StyleValue;
import com.crystalgui.style.sheet.StyleRule;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.LongSupplier;

/**
 * What an animation does to an element: a list of keyframes over a timing, as the web's {@code KeyframeEffect}.
 *
 * <pre>{@code
 * KeyframeEffect effect = new KeyframeEffect(card, List.of(
 *         Keyframe.at(0).set("opacity", "0"), Keyframe.at(1).set("opacity", "1")), EffectTiming.of(300));
 * Animation fade = card.animate(effect);                   // or card.animate(keyframes, timing) for both at once
 * effect.updateTiming(effect.timing().iterations(2));      // changes the animation that is playing it
 * }</pre>
 *
 * <p>A keyframe that leaves a property out takes the element's own value at the ends. An animation's effect, for a CSS
 * animation or transition too, answers {@link #keyframes} and {@link #timing} for what is playing.</p>
 */
public final class KeyframeEffect {

    private final Styleable target;
    private List<Keyframe> keyframes;
    private EffectTiming timing;
    private Composite composite = Composite.REPLACE;
    private Keyframes compiled;
    /** Told after a change, so the animation playing this takes it; set by the engine. */
    @Nullable
    private Runnable changed;
    @Nullable
    private LongSupplier localTime;

    public KeyframeEffect(Styleable target, List<Keyframe> keyframes, EffectTiming timing) {
        this.target = target;
        this.keyframes = new ArrayList<>(keyframes);
        this.timing = timing;
        this.compiled = compile(this.keyframes, composite);
    }

    /** An effect over frames already read from {@code @keyframes}: what a CSS animation has. */
    static KeyframeEffect over(Styleable target, Keyframes frames, EffectTiming timing) {
        KeyframeEffect out = new KeyframeEffect(target, List.of(), timing);
        out.compiled = frames;
        out.keyframes = null;
        return out;
    }

    void attach(Runnable changed, LongSupplier localTime) {
        this.changed = changed;
        this.localTime = localTime;
    }

    public Styleable target() {
        return target;
    }

    /** Always null: pseudo-elements are animated by their own CSS. */
    @Nullable
    public String pseudoElement() {
        return null;
    }

    public Composite composite() {
        return composite;
    }

    public void composite(Composite value) {
        this.composite = value;
        if (keyframes != null) this.compiled = compile(keyframes, value);
        if (changed != null) changed.run();
    }

    public EffectTiming timing() {
        return timing;
    }

    /** Changes the timing, and the animation playing this takes it from now on. */
    public void updateTiming(EffectTiming value) {
        this.timing = value;
        if (changed != null) changed.run();
    }

    /** The keyframes, offsets filled in, as the web's {@code getKeyframes()} answers them. */
    public List<Keyframe> keyframes() {
        if (keyframes != null) return List.copyOf(keyframes);
        List<Keyframe> out = new ArrayList<>(compiled.frames().size());
        for (Keyframes.Frame frame : compiled.frames()) {
            Keyframe each = Keyframe.at(frame.offset());
            if (frame.easing() != null) each.easing(frame.easing());
            if (frame.composition() != null) each.composite(Composite.valueOf(frame.composition().toUpperCase(java.util.Locale.ROOT)));
            for (StyleRule.Declaration declaration : frame.declarations()) {
                each.set(declaration.property().name, declaration.value().rawValue);
            }
            out.add(each);
        }
        return out;
    }

    /** Replaces the keyframes; the animation playing this takes them from now on. */
    public void keyframes(List<Keyframe> value) {
        this.keyframes = new ArrayList<>(value);
        this.compiled = compile(keyframes, composite);
        if (changed != null) changed.run();
    }

    Keyframes compiled() {
        return compiled;
    }

    /** Where the effect is: the numbers the web's {@code getComputedTiming()} has. Times are milliseconds. */
    public record Computed(double endTime, double activeDuration, @Nullable Double localTime, @Nullable Double progress,
                           @Nullable Double currentIteration) {
    }

    public Computed computedTiming() {
        double duration = Double.isNaN(timing.duration()) ? 0 : timing.duration();
        double active = duration * timing.iterations();
        Double local = localTime == null ? null : localTime.getAsLong() / 1e6;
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
        return new Computed(timing.endTime(), active, local, progress, iteration);
    }

    // ── compiling ───────────────────────────────────────────────────────────────────────────────────────────────

    /** The engine's frames for {@code keyframes}: offsets spread, values parsed, in order. */
    private static Keyframes compile(List<Keyframe> keyframes, Composite composite) {
        int count = keyframes.size();
        double[] offsets = new double[count];
        Double[] given = new Double[count];
        double last = 0;
        for (int i = 0; i < count; i++) {
            given[i] = keyframes.get(i).offset();
            if (given[i] != null) {
                if (given[i] < last) throw new IllegalArgumentException("keyframe offsets must not go down: " + given[i] + " after " + last);
                last = given[i];
            }
        }
        // The first and last default to 0 and 1; the rest between spread evenly
        if (count > 0 && given[0] == null) given[0] = count == 1 ? 1d : 0d;
        if (count > 1 && given[count - 1] == null) given[count - 1] = 1d;
        for (int i = 0; i < count; i++) {
            if (given[i] != null) {
                offsets[i] = given[i];
                continue;
            }
            int from = i - 1, to = i + 1;
            while (given[to] == null) to++;
            offsets[i] = given[from] + (given[to] - given[from]) * (i - from) / (to - from);
            given[i] = offsets[i];
        }
        List<Keyframes.Frame> out = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            Keyframe each = keyframes.get(i);
            List<StyleRule.Declaration> declarations = new ArrayList<>();
            each.text().forEach((name, value) -> declare(declarations, name, value));
            each.typed().forEach((property, value) -> declarations.add(typed(property, value)));
            String mode = each.composite() == null ? null : each.composite().name().toLowerCase(java.util.Locale.ROOT);
            CgEasing easing = each.easing() == null ? CgEasings.LINEAR : each.easing();
            out.add(new Keyframes.Frame((float) offsets[i], List.copyOf(declarations), easing, mode, null));
        }
        out.sort(Comparator.comparingDouble(Keyframes.Frame::offset));
        return new Keyframes("", List.copyOf(out));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static StyleRule.Declaration typed(StyleProperty property, Object value) {
        return new StyleRule.Declaration(property, StyleValue.of(property.write(value), value), false);
    }

    private static void declare(List<StyleRule.Declaration> into, String name, String value) {
        Shorthand shorthand = Shorthands.byName(name);
        if (shorthand != null) {
            if (!shorthand.expand(into, value, false)) throw new IllegalArgumentException("'" + value + "' is no " + name);
            return;
        }
        StyleProperty<?> property = StylePropertyRegistry.byName(name);
        if (property == null) throw new IllegalArgumentException("no CSS property '" + name + "'");
        StyleRule.Declaration made = Shorthand.declaration(property, value, false);
        if (made.value().compute() == null) throw new IllegalArgumentException("'" + value + "' is no " + name);
        into.add(made);
    }
}
