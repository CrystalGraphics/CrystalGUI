package com.crystalgui.style.animation;

import com.crystalgraphics.easing.CgEasing;
import com.crystalgui.style.CssLength;
import com.crystalgui.style.Styleable;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StyleValue;
import com.crystalgui.style.property.FontRelative;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleRule;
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
import java.util.function.LongSupplier;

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

    // Threads: filled once by the static initialiser
    private static final Set<StyleProperty<?>> READ = new HashSet<>(Arrays.asList(
            StylePropertyRegistry.ANIMATION_NAME, StylePropertyRegistry.ANIMATION_DURATION,
            StylePropertyRegistry.ANIMATION_TIMING_FUNCTION, StylePropertyRegistry.ANIMATION_DELAY,
            StylePropertyRegistry.ANIMATION_DELAY_END,
            StylePropertyRegistry.ANIMATION_ITERATION_COUNT, StylePropertyRegistry.ANIMATION_DIRECTION,
            StylePropertyRegistry.ANIMATION_FILL_MODE, StylePropertyRegistry.ANIMATION_PLAY_STATE,
            StylePropertyRegistry.ANIMATION_TIMELINE, StylePropertyRegistry.ANIMATION_RANGE_START,
            StylePropertyRegistry.ANIMATION_RANGE_END, StylePropertyRegistry.ANIMATION_COMPOSITION,
            StylePropertyRegistry.ANIMATION_TRIGGER));

    static final class Running {
        AnimationSpec spec;
        /** 1, or what {@code Animation.playbackRate} made it: time here runs this much faster. */
        double rate = 1;
        /** Made by {@code animate()}, not by the CSS: nothing the CSS says takes it away. */
        boolean scripted;
        /** Cancelled from Java: it stays so until it is played, or the CSS stops asking for it. */
        boolean cancelled;
        /** {@code play()} or {@code pause()} was called: {@code animation-play-state} no longer moves it. */
        boolean userPlayState;
        /** {@code updateTiming()} or {@code setKeyframes()} was called: the CSS no longer sets these. */
        boolean timingFrozen, framesFrozen;
        boolean persisted, replaced;
        Animation handle;
        KeyframeEffect effect;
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
        /** Cancelled from Java, and kept so the CSS asking for it again does not bring it back. */
        final List<Running> parked = new ArrayList<>();
        /** Its styles were read again since it was last sampled. */
        boolean stale = true;
        /** It names an animation that has no {@code @keyframes}, which a stylesheet may still bring. */
        boolean waiting;
        /** What is on the element now, by property, so a still frame writes nothing. */
        final Map<StyleProperty<?>, Object> shown = new HashMap<>();
        /** Its element was detached by a listener during this apply: nothing more is written to it. */
        boolean gone;
    }

    /** In {@link #tick()}'s loop over {@link #active}, which a listener may detach an element from. */
    private boolean ticking;

    private final Map<Styleable, Animated> active = new IdentityHashMap<>();
    private final Set<Styleable> changed = new LinkedHashSet<>();
    private final Function<String, Keyframes> keyframes;
    /** What one element's animations come to this frame: a property and its value at the same index. Reused. */
    private final List<StyleProperty<?>> sampled = new ArrayList<>();
    private final List<Object> sampledValues = new ArrayList<>();

    /** The document's time, in nanoseconds. */
    private final LongSupplier time;

    /** Animations of {@code keyframes} timed by {@code nanos}: its document's timeline ({@code DocumentTimeline::nanos}). */
    public AnimationEngine(Function<String, Keyframes> keyframes, LongSupplier nanos) {
        this.keyframes = keyframes;
        this.time = nanos;
    }

    // ── Animation objects ───────────────────────────────────────────────────────────────────────────────────────

    /**
     * Starts {@code effect} on {@code element}, as {@code element.animate()} does, and answers the animation that plays it.
     * It runs after the CSS animations, so it wins a property both move.
     */
    public Animation animate(Styleable element, KeyframeEffect effect) {
        return animate(element, effect, AnimationTimeline.AUTO);
    }

    /** As {@link #animate(Styleable, KeyframeEffect)}, its progress following {@code timeline}. */
    public Animation animate(Styleable element, KeyframeEffect effect, AnimationTimeline timeline) {
        Running one = new Running();
        one.scripted = true;
        one.effect = effect;
        one.frames = effect.compiled();
        one.named = named(one.frames);
        one.spec = specOf(effect.timing(), effect.composite()).withTimeline(timeline);
        one.start = time.getAsLong();
        Animated animated = active.computeIfAbsent(element, e -> new Animated());
        animated.running.add(one);
        animated.stale = true;
        attach(element, one, effect);
        one.handle = new Animation(new RunningBackend(element, one));
        return one.handle;
    }

    /** The animations on {@code element} in the web's order: its CSS animations, then those made from Java. */
    public List<Animation> animationsOf(Styleable element) {
        Animated animated = active.get(element);
        if (animated == null) return List.of();
        List<Animation> out = new ArrayList<>(animated.running.size());
        for (Running one : animated.running) {
            if (one.handle == null) one.handle = new Animation(new RunningBackend(element, one));
            out.add(one.handle);
        }
        return out;
    }

    private void attach(Styleable element, Running one, KeyframeEffect effect) {
        effect.attach(() -> {
            one.spec = specOf(effect.timing(), effect.composite(), one.spec);
            one.frames = effect.compiled();
            one.named = named(one.frames);
            one.timingFrozen = one.framesFrozen = true;
            Animated animated = active.get(element);
            if (animated != null) animated.stale = true;
        }, () -> cur(one, one.pausedAt >= 0 ? one.pausedAt : time.getAsLong()));
    }

    private static AnimationSpec specOf(EffectTiming t, Composite composite) {
        return specOf(t, composite, null);
    }

    /** The engine's spec for {@code t}; {@code base} keeps a CSS animation's name, timeline and trigger. */
    private static AnimationSpec specOf(EffectTiming t, Composite composite, @Nullable AnimationSpec base) {
        long duration = Double.isNaN(t.duration()) ? 0 : (long) (t.duration() * 1e6);
        boolean forwards = t.fill() == EffectTiming.Fill.FORWARDS || t.fill() == EffectTiming.Fill.BOTH;
        boolean backwards = t.fill() == EffectTiming.Fill.BACKWARDS || t.fill() == EffectTiming.Fill.BOTH;
        boolean reverse = t.direction() == EffectTiming.Direction.REVERSE || t.direction() == EffectTiming.Direction.ALTERNATE_REVERSE;
        boolean alternate = t.direction() == EffectTiming.Direction.ALTERNATE || t.direction() == EffectTiming.Direction.ALTERNATE_REVERSE;
        CgEasing effect = t.easing() == com.crystalgraphics.easing.CgEasings.LINEAR ? null : t.easing();
        return new AnimationSpec(base == null ? "" : base.name(), duration,
                base == null ? com.crystalgraphics.easing.CgEasings.LINEAR : base.easing(), effect, t.iterationStart(),
                (long) (t.delay() * 1e6), (long) (Math.max(0, t.endDelay()) * 1e6), t.iterations(), reverse, alternate,
                forwards, backwards, base != null && base.paused(),
                base == null ? AnimationTimeline.AUTO : base.timeline(), base == null ? AnimationRange.NORMAL : base.range(),
                composite.mode(), base == null ? null : base.trigger());
    }

    private static EffectTiming timingOf(AnimationSpec spec) {
        EffectTiming.Direction direction = spec.reverse()
                ? spec.alternate() ? EffectTiming.Direction.ALTERNATE_REVERSE : EffectTiming.Direction.REVERSE
                : spec.alternate() ? EffectTiming.Direction.ALTERNATE : EffectTiming.Direction.NORMAL;
        EffectTiming.Fill fill = spec.forwards() ? spec.backwards() ? EffectTiming.Fill.BOTH : EffectTiming.Fill.FORWARDS
                : spec.backwards() ? EffectTiming.Fill.BACKWARDS : EffectTiming.Fill.NONE;
        return new EffectTiming(spec.delay() / 1e6, spec.delayEnd() / 1e6, fill, spec.iterationStart(), spec.iterations(),
                spec.duration() / 1e6, direction,
                spec.effectEasing() == null ? com.crystalgraphics.easing.CgEasings.LINEAR : spec.effectEasing());
    }

    /** What an {@link Animation} asks of one running animation. */
    private final class RunningBackend implements Animation.Backend {
        private final Styleable element;
        private final Running one;

        RunningBackend(Styleable element, Running one) {
            this.element = element;
            this.one = one;
        }

        private Animated animated() {
            return active.computeIfAbsent(element, e -> new Animated());
        }

        private void stale() {
            Animated animated = active.get(element);
            if (animated != null) animated.stale = true;
        }

        /** Back in the element's list, where taking it off or its being over left it. */
        private void reinstate() {
            Animated animated = animated();
            animated.parked.remove(one);
            if (!animated.running.contains(one)) animated.running.add(one);
            one.replaced = false;
            animated.stale = true;
        }

        @Override
        public Styleable target() {
            return element;
        }

        @Override
        public Animation.Origin origin() {
            return one.scripted ? Animation.Origin.SCRIPT : Animation.Origin.CSS_ANIMATION;
        }

        @Override
        public String name() {
            return one.scripted ? null : one.spec.name();
        }

        @Override
        public long now() {
            return time.getAsLong();
        }

        @Override
        public long timeNanos() {
            return cur(one, one.pausedAt >= 0 ? one.pausedAt : now());
        }

        @Override
        public void seekNanos(long nanos) {
            long ref = one.pausedAt >= 0 ? one.pausedAt : now();
            one.start = ref - (long) (nanos / one.rate);
            stale();
        }

        @Override
        public boolean paused() {
            return one.pausedAt >= 0;
        }

        @Override
        public void pause() {
            one.userPlayState = true;
            if (one.pausedAt < 0) one.pausedAt = now();
            stale();
        }

        @Override
        public void resume() {
            one.userPlayState = true;
            if (one.pausedAt >= 0) {
                one.start += now() - one.pausedAt;
                one.pausedAt = -1;
            }
            if (one.replaced || one.cancelled) reinstate();
            stale();
        }

        @Override
        public double rate() {
            return one.rate;
        }

        @Override
        public void rate(double rate) {
            long time = timeNanos();
            one.rate = rate;
            long ref = one.pausedAt >= 0 ? one.pausedAt : now();
            one.start = ref - (long) (time / rate);
            stale();
        }

        @Override
        public long endNanos() {
            if (one.spec.timeline().kind() != AnimationTimeline.Kind.AUTO || one.spec.trigger() != null
                    || Double.isInfinite(one.spec.iterations())) {
                return Long.MAX_VALUE;
            }
            return one.spec.delay() + (long) (one.spec.duration() * one.spec.iterations()) + one.spec.delayEnd();
        }

        @Override
        public boolean cancelled() {
            return one.cancelled;
        }

        @Override
        public void cancel() {
            one.cancelled = true;
            Animated animated = animated();
            animated.running.remove(one);
            // A CSS animation is remembered so the CSS asking for it again does not bring it back
            if (!one.scripted) animated.parked.add(one);
            if (!one.ended) element.animationEvent(one.spec.name(), AnimationPhase.CANCEL);
            animated.stale = true;
        }

        @Override
        public void restart() {
            one.cancelled = false;
            one.start = now();
            one.pausedAt = -1;
            one.iteration = -1;
            one.ended = false;
            one.userPlayState = true;
            reinstate();
        }

        @Override
        public boolean replaced() {
            return one.replaced;
        }

        @SuppressWarnings({"unchecked", "rawtypes"})
        @Override
        public void commit() {
            Animated animated = active.get(element);
            if (animated == null) return;
            for (StyleProperty property : one.named) {
                Object value = animated.shown.get(property);
                if (value != null) element.getStyle().getGeneralGroup().setInline(property, value);
            }
        }

        @Override
        public KeyframeEffect effect() {
            if (one.effect == null) {
                one.effect = KeyframeEffect.over(element, one.frames, timingOf(one.spec));
                attach(element, one, one.effect);
            }
            return one.effect;
        }

        @Override
        public AnimationTimeline timeline() {
            return one.spec.timeline();
        }

        @Override
        public AnimationRange range() {
            return one.spec.range();
        }

        @Override
        public void range(AnimationRange range) {
            one.spec = one.spec.withRange(range);
            one.timingFrozen = true;
            stale();
        }

        @Override
        public void trigger(@Nullable AnimationTrigger trigger) {
            one.spec = one.spec.withTrigger(trigger);
            one.timingFrozen = true;
            one.triggered = false;
            one.active = false;
            one.held = 0;
            one.direction = 0;
            one.moved = now();
            stale();
        }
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
        // Mid-tick (an END listener removing its element) the loop's iterator drops the emptied entry instead
        Animated gone = ticking ? active.get(element) : active.remove(element);
        if (gone == null) return;
        gone.gone = true;
        gone.waiting = false;
        for (int i = 0; i < gone.running.size(); i++) {
            Running one = gone.running.get(i);
            cancelled(element, one);
            one.cancelled = true;
            if (one.handle != null) one.handle.cancelledByEngine();
        }
        gone.running.clear();
        gone.parked.clear();
        for (StyleProperty<?> property : gone.shown.keySet()) element.getStyle().endAnimationSlot(property);
        gone.shown.clear();
    }

    public void tick() {
        long now = time.getAsLong();
        if (!changed.isEmpty()) {
            for (Styleable element : changed) read(element, now);
            changed.clear();
        }
        if (active.isEmpty()) return;
        var entries = active.entrySet().iterator();
        ticking = true;
        try {
            while (entries.hasNext()) {
                var entry = entries.next();
                Animated animated = entry.getValue();
                apply(entry.getKey(), animated, now);
                if (animated.running.isEmpty() && animated.parked.isEmpty() && animated.shown.isEmpty() && !animated.waiting) entries.remove();
            }
        } finally {
            ticking = false;
        }
    }

    /** Keeps the animations still named, in their places, and starts the new ones. */
    private void read(Styleable element, long now) {
        List<AnimationSpec> specs = AnimationSpec.of(element.getStyle());
        Animated had = active.get(element);
        if (had == null && specs.isEmpty()) return;
        Animated animated = had == null ? new Animated() : had;
        List<Running> before = new ArrayList<>();
        List<Running> scripted = new ArrayList<>();
        for (Running each : animated.running) (each.scripted ? scripted : before).add(each);
        before.addAll(animated.parked);
        animated.parked.clear();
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
            if (!one.userPlayState) {
                if (spec.paused() && one.pausedAt < 0) one.pausedAt = now;
                if (!spec.paused() && one.pausedAt >= 0) {
                    one.start += now - one.pausedAt;
                    one.pausedAt = -1;
                }
            }
            if (!one.timingFrozen) one.spec = spec;
            if (!one.framesFrozen) {
                if (one.frames != frames) one.named = named(frames);
                one.frames = frames;
            }
            if (one.cancelled) animated.parked.add(one);
            else animated.running.add(one);
        }
        // What is no longer asked for was cancelled, unless it had finished: `animationcancel`
        for (Running gone : before) {
            if (gone.cancelled) continue;
            cancelled(element, gone);
            gone.cancelled = true;
            if (gone.handle != null) gone.handle.cancelledByEngine();
        }
        animated.running.addAll(scripted);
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
        animated.gone = false;
        for (int i = 0; i < animated.running.size(); i++) {
            Running one = animated.running.get(i);
            double position = position(element, one, one.pausedAt >= 0 ? one.pausedAt : now);
            still &= position == one.position;
            one.position = position;
        }
        if (animated.gone) return;
        // What is over and shows nothing, or that a later animation replaces, is taken off
        for (int i = animated.running.size() - 1; i >= 0; i--) {
            Running one = animated.running.get(i);
            if (one.persisted) continue;
            boolean over = one.scripted && one.ended && !one.spec.forwards();
            boolean was = one.replaced;
            one.replaced = over || replacedBy(animated, i);
            // A CSS animation is read again from the style, so it stays in the list and is only called replaced
            if (one.replaced && one.scripted) animated.running.remove(i);
            still &= was == one.replaced;
        }
        if (still && (animated.shown.isEmpty() || holds(element, animated))) {
            pollHandles(animated);
            return;
        }
        animated.stale = false;
        sampled.clear();
        sampledValues.clear();
        for (int i = 0; i < animated.running.size(); i++) {
            Running one = animated.running.get(i);
            sample(element, one, one.pausedAt >= 0 ? one.pausedAt : now);
        }
        pollHandles(animated);
        if (animated.gone) return;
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

    private static void pollHandles(Animated animated) {
        for (int i = 0; i < animated.running.size(); i++) {
            Animation handle = animated.running.get(i).handle;
            if (handle != null) handle.poll();
        }
        for (int i = 0; i < animated.parked.size(); i++) {
            Animation handle = animated.parked.get(i).handle;
            if (handle != null) handle.poll();
        }
    }

    /**
     * Whether a later animation holds every property of the one at {@code index}, which is over and holds its end: the
     * web's removal of a replaced animation.
     */
    private static boolean replacedBy(Animated animated, int index) {
        Running one = animated.running.get(index);
        if (!one.ended || !one.spec.forwards() || one.named.length == 0) return false;
        for (StyleProperty<?> property : one.named) {
            boolean held = false;
            for (int later = index + 1; later < animated.running.size() && !held; later++) {
                Running other = animated.running.get(later);
                held = other.spec.composition() == Composition.Mode.REPLACE && (other.ended ? other.spec.forwards() : other.iteration >= 0)
                        && Arrays.asList(other.named).contains(property);
            }
            if (!held) return false;
        }
        return true;
    }

    /** Nanoseconds into {@code one} at {@code ref}, its rate applied. */
    static long cur(Running one, long ref) {
        return (long) ((ref - one.start) * one.rate);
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
        long elapsed = cur(one, now) - spec.delay();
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
        long elapsed = spec.trigger() == null ? cur(one, now) - spec.delay() : one.held - spec.delay();
        // Not yet triggered: nothing, but for a backwards fill
        if (spec.trigger() != null && !one.triggered) elapsed = -1;
        double iterations = spec.iterations();
        if (elapsed < 0) {
            if (spec.backwards()) values(element, one, directed(spec, 0, 0));
            return;
        }
        double position = spec.duration() <= 0 ? iterations : elapsed / (double) spec.duration();
        double begun = position + spec.iterationStart();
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
                double total = iterations + spec.iterationStart();
                long last = Double.isInfinite(total) ? 0 : (long) Math.max(0, Math.ceil(total) - 1);
                values(element, one, directed(spec, last, total == 0 ? 0 : total - last));
            }
            return;
        }
        one.ended = false;
        long iteration = (long) begun;
        if (iteration > one.iteration) {
            one.iteration = iteration;
            element.animationEvent(spec.name(), AnimationPhase.ITERATION);
        }
        values(element, one, directed(spec, iteration, begun - iteration));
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
        TimelineTrigger object = spec.trigger().object();
        int state = object != null ? object.state(one.active, element) : element.triggerState(spec.trigger().name(), one.active);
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
        if (one.spec.effectEasing() != null) at = one.spec.effectEasing().ease(Math.max(0, Math.min(1, at)));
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
