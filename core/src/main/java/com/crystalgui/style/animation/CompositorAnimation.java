package com.crystalgui.style.animation;

import com.crystalgraphics.easing.CgEasing;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.transform.Transform;
import com.crystalgui.style.Styleable;
import org.jetbrains.annotations.Nullable;

import java.util.concurrent.atomic.AtomicLong;

/**
 * One animation the compositor plays: a picture of an animation the engine promoted, which the render thread samples
 * at each present by the same timing the document samples by. The engine makes it, and makes a new one whenever the
 * animation changes; nobody builds one by hand.
 *
 * <pre>{@code
 * long at = mapping.at(DocumentTimeline.hostNanos());   // the document's time at this present
 * flight.startAt(at);                                   // a pending start resolves here, once
 * Transform moved = flight.transformAt(at);
 * float faded = flight.opacityAt(at);
 * }</pre>
 *
 * <ul>
 *   <li>Immutable but for its start, which the render thread writes once while it is pending, then moves on past
 *       stalls ({@link #skip}).</li>
 *   <li>Only {@code transform}, {@code translate}, {@code rotate}, {@code scale} and {@code opacity}: a promoted
 *       animation moves nothing else.</li>
 *   <li>Times are the document's, in nanoseconds.</li>
 * </ul>
 */
public final class CompositorAnimation {

    /**
     * One property's keyframes, resolved for the element when the picture was made, and the element's own value, shown
     * where the animation has no effect. A property the animation does not move has no keyframes.
     */
    record Track(StyleProperty<?> property, float[] offsets, Object[] values, @Nullable CgEasing[] easings, Object base) {

        static Track held(StyleProperty<?> property, Object base) {
            return new Track(property, new float[0], new Object[0], null, base);
        }

        /** Its value {@code at} through the keyframes, each interval eased by its own easing or {@code easing}. */
        @SuppressWarnings({"unchecked", "rawtypes"})
        Object at(double at, CgEasing easing) {
            if (values.length == 0 || Double.isNaN(at)) return base;
            // As AnimationEngine.between, over values already resolved: the last frame at or before, the first after
            int from = 0;
            for (int i = 0; i < offsets.length; i++) {
                if (offsets[i] <= at) from = i;
            }
            int last = offsets.length - 1;
            if (at >= 1 && offsets[last] >= 1f) return values[last];
            int to = Math.min(from + 1, last);
            if (offsets[to] <= offsets[from]) return values[to];
            CgEasing curve = easings != null && easings[from] != null ? easings[from] : easing;
            float local = (float) curve.ease(Math.max(0, Math.min(1, (at - offsets[from]) / (offsets[to] - offsets[from]))));
            return ((StyleProperty) property).getInterpolator().interpolate(values[from], values[to], local);
        }
    }

    /** A transition's property, two values and carried speeds, copied from the engine's state when the picture was made. */
    record Transition(StyleProperty<?> property, Object from, Object to, @Nullable AnimationEngine.Carry[] carries) {
    }

    static final long PENDING = Long.MIN_VALUE;
    /** At most this many stalls are given back to one animation. */
    static final int MAX_SKIPS = 60;

    private final Styleable target;
    private final AnimationSpec spec;
    @Nullable
    private final Transition transition;
    private final double rate;
    private final Track transform, translate, rotate, scale, opacity;
    private final AtomicLong start;
    /** Stalls given back so far; render thread. @see #skip */
    private int skips;
    /** The picture of the same animation this one replaces, until {@link #catchUp} takes its start. */
    @Nullable
    private volatile CompositorAnimation replaces;

    CompositorAnimation(Styleable target, AnimationSpec spec, @Nullable Transition transition, long start, double rate,
                        Track transform, Track translate, Track rotate, Track scale, Track opacity) {
        this.target = target;
        this.spec = spec;
        this.transition = transition;
        this.start = new AtomicLong(start);
        this.rate = rate;
        this.transform = transform;
        this.translate = translate;
        this.rotate = rotate;
        this.scale = scale;
        this.opacity = opacity;
    }

    /** The element whose box it plays on. */
    public Styleable target() {
        return target;
    }

    /** When it started, in the document's nanoseconds; {@link Long#MIN_VALUE} while it waits for a present. */
    public long startNanos() {
        return start.get();
    }

    /** Waiting for the present of the frame that carries it, which starts it. */
    public boolean pending() {
        return start.get() == PENDING;
    }

    /** Starts it at {@code now} if it is waiting for a present. Render thread. */
    public void startAt(long now) {
        start.compareAndSet(PENDING, now);
    }

    /**
     * Gives back {@code nanos} nobody saw, a stall between presents, by moving its start on, never past {@code now}: it
     * plays over the frames that are shown. At most {@value #MAX_SKIPS} times, so a host that never settles still
     * finishes. Render thread; the document adopts the start ({@code AnimationEngine.followCompositor}).
     */
    public void skip(long nanos, long now) {
        if (nanos <= 0L || skips >= MAX_SKIPS) return;
        skips++;
        long was;
        do {
            was = start.get();
            if (was == PENDING) return;
        } while (!start.compareAndSet(was, was + Math.min(nanos, Math.max(0L, now - was))));
    }

    /** Made again from the document's start, which can lag what the compositor gave back on {@code old}. */
    void replacing(CompositorAnimation old) {
        replaces = old;
    }

    /**
     * Takes the later start of the pictures it replaces, so time a stall gave back on one survives the document
     * making it again. Render thread, before it is sampled.
     */
    public void catchUp() {
        CompositorAnimation old = replaces;
        if (old == null) return;
        replaces = null;
        for (; old != null; old = old.replaces) {
            long later = old.start.get();
            skips = Math.max(skips, old.skips);
            long was;
            do {
                was = start.get();
                if (was == PENDING || later == PENDING || later <= was) break;
            } while (!start.compareAndSet(was, later));
        }
    }

    /** Nanoseconds of its own time at the document's {@code now}: 0 while it is pending. */
    private long elapsed(long now) {
        long started = start.get();
        return started == PENDING ? 0 : (long) ((now - started) * rate);
    }

    /** Whether it has nothing left to show: past its end. */
    public boolean isFinished(long now) {
        if (pending()) return false;
        long end = transition != null ? spec.delay() + spec.duration() : AnimationEngine.endNanos(spec);
        return end != Long.MAX_VALUE && elapsed(now) >= end;
    }

    /** The box's whole transform at {@code now}: {@code translate}, {@code rotate}, {@code scale}, then {@code transform}. */
    public Transform transformAt(long now) {
        double at = at(now);
        return Transform.composed((Transform) value(transform, at), (Transform) value(translate, at),
                (Transform) value(rotate, at), (Transform) value(scale, at));
    }

    public float opacityAt(long now) {
        return (Float) value(opacity, at(now));
    }

    /** Where it is at {@code now}: a transition's progress, or a keyframe position after its effect easing; NaN for none. */
    private double at(long now) {
        long elapsed = elapsed(now);
        if (transition != null) return AnimationEngine.transitionProgress(spec, elapsed);
        double at = AnimationEngine.keyframeAt(spec, elapsed - spec.delay());
        return Double.isNaN(at) ? at
                : AnimationEngine.effectEased(spec, at, AnimationEngine.stepsBefore(spec, elapsed - spec.delay()));
    }

    private Object value(Track track, double at) {
        if (transition != null) {
            if (track.property() != transition.property()) return track.base();
            return AnimationEngine.transitionValue(transition.property(), transition.from(), transition.to(),
                    transition.carries(), spec.effectEasing(), at);
        }
        return track.at(at, spec.easing());
    }

    /** What a promoted animation may move. */
    /** The properties a compositor plays: Chromium's transform, its individual parts, and opacity. */
    public static final StyleProperty<?>[] COMPOSITABLE = {StylePropertyRegistry.TRANSFORM, StylePropertyRegistry.TRANSLATE,
            StylePropertyRegistry.ROTATE, StylePropertyRegistry.SCALE, StylePropertyRegistry.OPACITY};

    /** Whether a promoted animation may move {@code property}. */
    static boolean compositable(StyleProperty<?> property) {
        for (StyleProperty<?> each : COMPOSITABLE) {
            if (each == property) return true;
        }
        return false;
    }

    /**
     * Whether it moves the box's transform. Only what it moves is written: another animation may move the rest of the
     * same box.
     */
    public boolean movesTransform() {
        if (transition != null) return transition.property() != StylePropertyRegistry.OPACITY;
        return transform.values().length > 0 || translate.values().length > 0 || rotate.values().length > 0
                || scale.values().length > 0;
    }

    /** Whether it moves the box's opacity. @see #movesTransform */
    public boolean movesOpacity() {
        if (transition != null) return transition.property() == StylePropertyRegistry.OPACITY;
        return opacity.values().length > 0;
    }
}
