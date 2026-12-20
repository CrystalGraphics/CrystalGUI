package com.crystalgui.style.transition;

import com.crystalgui.style.ElementStyle;
import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.AnimationRange;
import com.crystalgui.style.animation.AnimationTimeline;
import com.crystalgui.style.animation.AnimationTrigger;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.KeyframeEffect;
import javax.annotation.Nullable;
import com.crystalgui.style.property.IValueInterpolator;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.style.property.layout.dimension.CalcSize;
import dev.vfyjxf.taffy.style.TaffyDimension;
import com.crystalgui.style.property.Shorthands;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.Styleable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.LongSupplier;

/**
 * Drives CSS-{@code transition}-style state animations: shadows a property's cascade winner with an
 * interpolated ANIMATION-origin value (see {@link com.crystalgui.style.ElementStyle}) until the
 * transition completes, then lets the real winner take back over.
 */
public final class TransitionEngine {

    /** What transitions are timed by. */
    private static volatile LongSupplier time = System::nanoTime;

    /**
     * Times every transition by {@code nanos} instead of the wall, for the rest of the process: a capture that moves
     * time itself. Give it before a transition starts, or one under way jumps.
     *
     * <pre>{@code
     * TransitionEngine.timeSource(() -> (long) (CgFrameClock.seconds() * 1e9));   // the frame's own time
     * }</pre>
     */
    public static void timeSource(LongSupplier nanos) {
        time = nanos;
    }
    /** The clock transitions and animations are timed by. */
    public static long now() {
        return time.getAsLong();
    }

    private final Map<Styleable, Map<StyleProperty<?>, ActiveTransition<?>>> active = new HashMap<>();
    /** The transitions whose delay is over: they have sent {@code transitionstart}. */
    private final Set<ActiveTransition<?>> begun = Collections.newSetFromMap(new IdentityHashMap<>());
    /** Events a tick reached, sent once it is over: a listener may remove the element it is told of. */
    private final List<Pending> pending = new ArrayList<>();

    /** What Java did to one transition's clock: where it is, whether it is held, and how fast it runs. */
    private static final class Control {
        /** The transition's own clock reading at the real time {@code since}. */
        long base, since;
        long pausedAt = -1;
        double rate = 1;
    }

    private final Map<ActiveTransition<?>, Control> controls = new IdentityHashMap<>();
    private final Map<ActiveTransition<?>, Animation> handles = new IdentityHashMap<>();
    private final List<Animation> polled = new ArrayList<>();

    /** The clock {@code t} is on: the real one, unless Java paused, seeked or sped it. */
    private long clock(ActiveTransition<?> t, long now) {
        if (controls.isEmpty()) return now;
        Control c = controls.get(t);
        if (c == null) return now;
        long ref = c.pausedAt >= 0 ? c.pausedAt : now;
        return c.base + (long) ((ref - c.since) * c.rate);
    }

    private Control control(ActiveTransition<?> t, long now) {
        Control c = controls.get(t);
        if (c == null) {
            c = new Control();
            c.since = now;
            c.base = now;
            controls.put(t, c);
        }
        return c;
    }

    /** The transitions running on {@code element}, as {@link Animation}s, by property name: the web's order. */
    public List<Animation> animationsOf(Styleable element) {
        var byProperty = active.get(element);
        if (byProperty == null || byProperty.isEmpty()) return List.of();
        List<StyleProperty<?>> properties = new ArrayList<>(byProperty.keySet());
        properties.sort(java.util.Comparator.comparing(property -> property.name));
        List<Animation> out = new ArrayList<>(properties.size());
        for (StyleProperty<?> property : properties) {
            ActiveTransition<?> one = byProperty.get(property);
            Animation handle = handles.get(one);
            if (handle == null) {
                Backend backend = new Backend(element, property, one);
                handle = new Animation(backend);
                backend.owner = handle;
                handles.put(one, handle);
            }
            out.add(handle);
        }
        return out;
    }

    /** What an {@link Animation} asks of one transition. */
    private final class Backend implements Animation.Backend {
        private final Styleable element;
        private final StyleProperty<?> property;
        private ActiveTransition<?> one;
        private boolean cancelled;
        private KeyframeEffect effect;
        /** The {@link Animation} this is the backend of. */
        Animation owner;

        Backend(Styleable element, StyleProperty<?> property, ActiveTransition<?> one) {
            this.element = element;
            this.property = property;
            this.one = one;
        }

        @Override
        public Styleable target() {
            return element;
        }

        @Override
        public Animation.Origin origin() {
            return Animation.Origin.CSS_TRANSITION;
        }

        @Override
        public String name() {
            return property.name;
        }

        @Override
        public long now() {
            return time.getAsLong();
        }

        /** The real time the clock is read at: where it was held, or now. */
        private long ref(Control c) {
            return c != null && c.pausedAt >= 0 ? c.pausedAt : now();
        }

        @Override
        public long timeNanos() {
            return clock(one, now()) - one.startNanos();
        }

        @Override
        public void seekNanos(long nanos) {
            Control c = control(one, now());
            c.base = one.startNanos() + nanos;
            c.since = ref(c);
        }

        @Override
        public boolean paused() {
            Control c = controls.get(one);
            return c != null && c.pausedAt >= 0;
        }

        @Override
        public void pause() {
            Control c = control(one, now());
            if (c.pausedAt < 0) c.pausedAt = now();
        }

        @Override
        public void resume() {
            Control c = controls.get(one);
            if (c == null || c.pausedAt < 0) return;
            c.base = clock(one, now());
            c.since = now();
            c.pausedAt = -1;
        }

        @Override
        public double rate() {
            Control c = controls.get(one);
            return c == null ? 1 : c.rate;
        }

        @Override
        public void rate(double rate) {
            Control c = control(one, now());
            c.base = clock(one, now());
            c.since = ref(c);
            c.rate = rate;
        }

        @Override
        public long endNanos() {
            return one.delayNanos() + one.durationNanos();
        }

        @Override
        public boolean cancelled() {
            return cancelled;
        }

        @Override
        public void cancel() {
            cancelled = true;
            var byProperty = active.get(element);
            if (byProperty == null || byProperty.get(property) != one) return;
            byProperty.remove(property);
            TransitionEngine.this.cancelled(element, property, one);
            element.getStyle().endAnimationSlot(property);
            if (byProperty.isEmpty()) active.remove(element);
        }

        @SuppressWarnings({"unchecked", "rawtypes"})
        @Override
        public void restart() {
            cancelled = false;
            ActiveTransition made = new ActiveTransition(property, one.fromValue(), one.toValue(), now(), one.delayNanos(),
                    one.durationNanos(), one.easing(), one.material());
            handles.remove(one);
            one = made;
            handles.put(made, owner);
            active.computeIfAbsent(element, e -> new HashMap<>()).put(property, made);
            element.getStyle().startAnimationSlot((StyleProperty) property, made.fromValue(), 0);
            element.transitionEvent(property.name, TransitionPhase.RUN);
        }

        @Override
        public boolean replaced() {
            return false;
        }

        @SuppressWarnings({"unchecked", "rawtypes"})
        @Override
        public void commit() {
            Object value = one.currentValue(clock(one, now()));
            element.getStyle().getGeneralGroup().setInline((StyleProperty) property, value);
        }

        @SuppressWarnings({"unchecked", "rawtypes"})
        @Override
        public KeyframeEffect effect() {
            if (effect == null) {
                List<com.crystalgui.style.animation.Keyframe> frames = new ArrayList<>();
                frames.add(com.crystalgui.style.animation.Keyframe.at(0).set((StyleProperty) property, one.fromValue()));
                frames.add(com.crystalgui.style.animation.Keyframe.at(1).set((StyleProperty) property, one.toValue()));
                effect = new KeyframeEffect(element, frames, new EffectTiming(one.delayNanos() / 1e6, 0,
                        EffectTiming.Fill.BACKWARDS, 0, 1, one.durationNanos() / 1e6, EffectTiming.Direction.NORMAL, one.easing()));
            }
            return effect;
        }

        @Override
        public AnimationTimeline timeline() {
            return AnimationTimeline.AUTO;
        }

        @Override
        public AnimationRange range() {
            return AnimationRange.NORMAL;
        }

        @Override
        public void range(AnimationRange range) {
            throw new UnsupportedOperationException("a transition runs on the document's clock, which has no range");
        }

        @Override
        public void trigger(AnimationTrigger trigger) {
            throw new UnsupportedOperationException("a transition is started by its style change, not by a trigger");
        }
    }

    /** Size transitions to a keyword, waiting for a layout to say how big the keyword is. */
    private final Map<ActiveTransition<?>, Request> awaiting = new IdentityHashMap<>();

    /** {@code property} of {@code element} is to become {@code keyword}: how many pixels is that? */
    public record Request(Styleable element, StyleProperty<?> property, TaffyDimension keyword) {
    }

    private record Ends(TaffyDimension from, boolean pending) {
    }

    /** Whether a layout has sizes to measure for transitions. */
    public boolean hasRequests() {
        return !awaiting.isEmpty();
    }

    public List<Request> requests() {
        return new ArrayList<>(awaiting.values());
    }

    /** The keyword of {@code request} came to {@code pixels}: the transition runs from where it is to there. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void resolve(Request request, float pixels) {
        var byProperty = active.get(request.element());
        if (byProperty == null) return;
        ActiveTransition old = (ActiveTransition) byProperty.get(request.property());
        if (old == null || awaiting.remove(old) == null) return;
        byProperty.put(request.property(), new ActiveTransition(request.property(), old.fromValue(),
                TaffyDimension.length(pixels), time.getAsLong(), old.delayNanos(), old.durationNanos(), old.easing()));
    }

    private static boolean keyword(TaffyDimension size) {
        if (CalcSize.is(size)) return true;
        TaffyDimension.Type type = size.getType();
        return type == TaffyDimension.Type.AUTO || type == TaffyDimension.Type.MIN_CONTENT
                || type == TaffyDimension.Type.MAX_CONTENT || type == TaffyDimension.Type.FIT_CONTENT;
    }

    /** What a size transition runs between with {@code interpolate-size: allow-keywords}, or null for the ordinary one. */
    @Nullable
    private static Ends intrinsicEnds(Styleable element, StyleProperty<?> property, Object from, Object to) {
        if (property != LayoutProperties.WIDTH && property != LayoutProperties.HEIGHT) return null;
        if (!(from instanceof TaffyDimension f) || !(to instanceof TaffyDimension t)) return null;
        boolean fromKeyword = keyword(f), toKeyword = keyword(t);
        if (!fromKeyword && !toKeyword) return null;
        // A calc-size() interpolates by itself; the words need `interpolate-size`
        boolean words = fromKeyword && !CalcSize.is(f) || toKeyword && !CalcSize.is(t);
        if (words && element.getStyle().getComputed(StylePropertyRegistry.INTERPOLATE_SIZE) != InterpolateSize.ALLOW_KEYWORDS) {
            return null;
        }
        if (!(fromKeyword || f.isLength()) || !(toKeyword || t.isLength())) return null;
        float pixels = fromKeyword ? element.measuredSize(property == LayoutProperties.WIDTH) : f.getValue();
        return Float.isNaN(pixels) ? null : new Ends(TaffyDimension.length(pixels), toKeyword);
    }

    private static boolean keywordAgainstNumber(Object from, Object to) {
        return from instanceof TaffyDimension f && to instanceof TaffyDimension t && f.getType() != t.getType()
                && (!numeric(f) || !numeric(t));
    }

    private static boolean numeric(TaffyDimension size) {
        if (CalcSize.is(size)) return false;
        return size.getType() == TaffyDimension.Type.LENGTH || size.getType() == TaffyDimension.Type.PERCENT
                || size.getType().name().equals("CALC");
    }

    private record Pending(Styleable element, String property, TransitionPhase phase) {
    }

    /**
     * Offered first refusal on every transition-eligible computed-value change (see
     * {@code ElementStyle}'s cascade-diff step). Returns {@code true} if it accepted the change and
     * will animate it in over subsequent {@link #tick} calls, {@code false} if the caller should
     * apply {@code toValue} immediately instead.
     */
    public <T> boolean tryStart(Styleable element, StyleProperty<T> property, T fromValue, T toValue) {
        // Nothing meaningful to interpolate to/from "unset" — decline and let the caller apply the
        // new value (or lack of one) immediately, same as it does for a property's first-ever
        // resolution. Most interpolators (primitive-boxed ones via auto-unboxing, object ones via
        // direct dereference) would NPE on a null argument otherwise. Cancel any stale in-flight
        // transition rather than leaving it to keep ticking toward a target the cascade abandoned.
        if (fromValue == null || toValue == null) {
            cancelIfActive(element, property);
            return false;
        }

        TransitionSpec spec = findApplicableSpec(element, property);
        // A property that cannot be blended changes at once unless the transition says `allow-discrete`
        boolean discrete = property.isDiscrete() || property.getInterpolator() == IValueInterpolator.BINARY;
        if (spec == null || spec.durationNanos() <= 0 || discrete && !spec.allowDiscrete()) {
            cancelIfActive(element, property);
            return false;
        }

        long now = time.getAsLong();
        T animateFrom = fromValue;
        // A keyword and a length do not blend: that is the discrete case, unless `interpolate-size` joins them
        if (!spec.allowDiscrete() && keywordAgainstNumber(fromValue, toValue)
                && intrinsicEnds(element, property, fromValue, toValue) == null) {
            cancelIfActive(element, property);
            return false;
        }

        var byProperty = active.get(element);
        if (byProperty != null) {
            @SuppressWarnings("unchecked")
            ActiveTransition<T> inFlight = (ActiveTransition<T>) byProperty.get(property);
            if (inFlight != null) {
                // Interrupt-and-retarget: animate from wherever it currently visually is, not from
                // the old resting value — matches real CSS transition behavior.
                animateFrom = awaiting.containsKey(inFlight) ? inFlight.fromValue() : inFlight.currentValue(now);
                cancelled(element, property, inFlight);
            }
        }

        Ends ends = intrinsicEnds(element, property, animateFrom, toValue);
        if (ends != null) animateFrom = (T) ends.from();
        var transition = new ActiveTransition<>(property, animateFrom, toValue, now, spec.delayNanos(), spec.durationNanos(),
                spec.easing(), drivenByMaterial(property) ? spec.material() : null);
        if (ends != null && ends.pending()) {
            awaiting.put(transition, new Request(element, property, (TaffyDimension) toValue));
        }
        active.computeIfAbsent(element, e -> new HashMap<>()).put(property, transition);
        element.getStyle().startAnimationSlot(property, animateFrom, 0);
        element.transitionEvent(property.name, TransitionPhase.RUN);
        return true;
    }

    /** The images a transition's {@code material()} can change one into another. */
    private static boolean drivenByMaterial(StyleProperty<?> property) {
        return property == StylePropertyRegistry.BACKGROUND_IMAGE || property == StylePropertyRegistry.OVERLAY
                || property == StylePropertyRegistry.OUTLINE_IMAGE_SOURCE || property == StylePropertyRegistry.MASK_IMAGE;
    }

    /**
     * Cancels and cleans up any in-flight transition for {@code (element, property)} that
     * {@link #tryStart} is declining to continue — otherwise the stale ANIMATION-origin candidate
     * would keep shadowing the real cascade winner (blocking it from ever being displayed or
     * notified) until its own unrelated duration happened to elapse, or forever if nothing ever
     * ticks it again.
     */
    private <T> void cancelIfActive(Styleable element, StyleProperty<T> property) {
        var byProperty = active.get(element);
        if (byProperty == null) return;
        ActiveTransition<?> removed = byProperty.remove(property);
        if (removed != null) {
            cancelled(element, property, removed);
            element.getStyle().endAnimationSlot(property);
            if (byProperty.isEmpty()) active.remove(element);
        }
    }

    private void cancelled(Styleable element, StyleProperty<?> property, ActiveTransition<?> one) {
        begun.remove(one);
        awaiting.remove(one);
        controls.remove(one);
        Animation handle = handles.remove(one);
        if (handle != null) handle.cancelledByEngine();
        element.transitionEvent(property.name, TransitionPhase.CANCEL);
    }

    @SuppressWarnings("unchecked")
    private <T> TransitionSpec findApplicableSpec(Styleable element, StyleProperty<T> property) {
        ElementStyle style = element.getStyle();
        List<TransitionSpec> specs = TransitionSpec.overlay(style.getComputed(StylePropertyRegistry.TRANSITION),
                style.getComputed(StylePropertyRegistry.TRANSITION_PROPERTY),
                style.getComputed(StylePropertyRegistry.TRANSITION_DURATION),
                style.getComputed(StylePropertyRegistry.TRANSITION_TIMING_FUNCTION),
                style.getComputed(StylePropertyRegistry.TRANSITION_DELAY),
                style.getComputed(StylePropertyRegistry.TRANSITION_BEHAVIOR));
        if (specs.isEmpty()) return null;
        TransitionSpec fallbackAll = null;
        for (var spec : specs) {
            if (spec.propertyNameOrAll().equals(property.name)) return spec;
            // `transition: margin` animates the four margin longhands, as CSS does for a shorthand.
            if (Shorthands.covers(spec.propertyNameOrAll(), property)) return spec;
            if (spec.propertyNameOrAll().equals(TransitionSpec.ALL)) fallbackAll = spec;
        }
        return fallbackAll;
    }

    /**
     * Whether anything on {@code element} is still animating — the DOM's {@code transitionend}, asked
     * rather than announced.
     *
     * <h3>Why a poll and not a callback</h3>
     *
     * <p>Every caller of this is already running a per-frame ticker for the thing it is waiting to do,
     * so a callback would add a subscription, a removal and a lifetime to get an answer a field read
     * gives. It also cannot go stale: a listener registered against a transition that is retargeted
     * mid-flight — which this engine explicitly supports — has to be re-registered or it fires for an
     * animation nobody is waiting on any more.</p>
     *
     * <p><b>What it is for:</b> an animation that something must OUTLIVE. A window may only detach or
     * destroy once its closing animation has finished playing, and the frame cannot simply wait the
     * duration, because durations live in the stylesheet and this codebase does not put timings in
     * Java. Asking the engine is the only way to honour both.</p>
     *
     * <p>False for an element with nothing running, which is also the honest answer when the property
     * was never transitionable, when the sheet declared no {@code transition} for it, and when the
     * transition has just finished. A caller waiting on one therefore acts on the next frame rather
     * than hanging — the correct failure direction, since the alternative is a window that never
     * closes because a theme removed an animation.</p>
     */
    public boolean isAnimating(Styleable element) {
        var byProperty = active.get(element);
        return byProperty != null && !byProperty.isEmpty();
    }

    /** Whether any element has a transition running, or waiting out its delay. */
    public boolean isAnimating() {
        return !active.isEmpty();
    }

    /** Advances every active transition. Called once per frame. */
    public void tick(float deltaSeconds) {
        if (active.isEmpty()) return;
        pending.clear();
        long now = time.getAsLong();

        polled.clear();
        var elementIterator = active.entrySet().iterator();
        while (elementIterator.hasNext()) {
            var elementEntry = elementIterator.next();
            Styleable element = elementEntry.getKey();
            var byProperty = elementEntry.getValue();

            var propertyIterator = byProperty.entrySet().iterator();
            while (propertyIterator.hasNext()) {
                var entry = propertyIterator.next();
                ActiveTransition<?> one = entry.getValue();
                long at = clock(one, now);
                tickOne(element, entry.getKey(), one, at);
                Animation handle = handles.isEmpty() ? null : handles.get(one);
                if (handle != null) polled.add(handle);
                // Played back to its start, it shows where it began and stays; only running forward ends it
                Control held = controls.isEmpty() ? null : controls.get(one);
                if (one.isFinished(at) && (held == null || held.rate > 0)) {
                    propertyIterator.remove();
                    controls.remove(one);
                    handles.remove(one);
                }
            }
            if (byProperty.isEmpty()) elementIterator.remove();
        }
        for (int i = 0; i < pending.size(); i++) {
            Pending one = pending.get(i);
            one.element.transitionEvent(one.property, one.phase);
        }
        pending.clear();
        for (int i = 0; i < polled.size(); i++) polled.get(i).poll();
        polled.clear();
    }

    @SuppressWarnings("unchecked")
    private <T> void tickOne(Styleable element, StyleProperty<?> propertyRaw, ActiveTransition<?> transitionRaw, long now) {
        StyleProperty<T> property = (StyleProperty<T>) propertyRaw;
        ActiveTransition<T> transition = (ActiveTransition<T>) transitionRaw;

        if (transition.startNanos() + transition.delayNanos() <= now && begun.add(transition)) {
            pending.add(new Pending(element, property.name, TransitionPhase.START));
        }
        // Waiting to learn what a keyword comes to: it stays where it started
        T interpolated = awaiting.containsKey(transition) ? transition.fromValue() : transition.currentValue(now);
        element.getStyle().tickAnimationSlot(property, interpolated, 0);
        // 'fromValue' as the notified old value is an approximation (the real previous tick's value
        // isn't tracked separately) — harmless, since every consumer of this notification (e.g. the
        // TaffyBridge layout listeners) applies newVal unconditionally rather than diffing oldVal.
        element.computedChanged(property, transition.fromValue(), interpolated);

        if (transition.isFinished(now)) {
            element.getStyle().endAnimationSlot(property);
            begun.remove(transition);
            awaiting.remove(transition);
            pending.add(new Pending(element, property.name, TransitionPhase.END));
        }
    }

    /**
     * Drops any active transitions owned by an element that just left the tree — and, critically,
     * removes their ANIMATION-origin candidates too. Just discarding the {@code active} tracking
     * entry (without calling {@code endAnimationSlot}) would orphan the candidate: it stays in
     * {@code ElementStyle.candidates} forever, permanently outranking every real value (ANIMATION is
     * the highest-priority origin) with no ticker left to ever finish or update it — a leak that
     * shows up as the element looking permanently stuck if it's ever reattached/reused.
     */
    public void onElementDetached(Styleable element) {
        var byProperty = active.remove(element);
        if (byProperty == null) return;
        for (var each : byProperty.entrySet()) {
            cancelled(element, each.getKey(), each.getValue());
            element.getStyle().endAnimationSlot(each.getKey());
        }
    }
}
