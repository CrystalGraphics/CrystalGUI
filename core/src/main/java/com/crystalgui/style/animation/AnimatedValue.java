package com.crystalgui.style.animation;

import com.crystalgraphics.easing.CgCubicBezier;
import com.crystalgraphics.easing.CgEasing;
import com.crystalgraphics.easing.CgEasings;
import com.crystalgraphics.easing.CgSmoothing;
import com.crystalgraphics.easing.CgSpringEasing;
import com.crystalgui.core.signal.Connection;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;

/**
 * A number, or a few, that moves toward a target on its document's time and keeps its speed when it is sent somewhere
 * else: for what moves but is not style, such as a smooth scroll, a camera or a drawer's progress. Mirrors Compose's
 * {@code Animatable}.
 *
 * <pre>{@code
 * // A camera's x and y, eased to where it is told
 * AnimatedValue look = new AnimatedValue(view, value -> view.lookAt(value.value(0), value.value(1)), 0, 0);
 * look.animateTo(0.4, CgEasings.EASE_IN_OUT, 120, 80);
 * look.animateTo(0.4, CgEasings.EASE_IN_OUT, 300, 80);   // sent on before it arrives: it keeps its speed
 * }</pre>
 *
 * A spring runs each number on its own, carrying each one's speed, and ends when every number is within
 * {@link #threshold} of its target:
 *
 * <pre>{@code
 * AnimatedValue drawer = new AnimatedValue(panel, value -> panel.setTranslateX(value.value()), 0);
 * drawer.threshold(0.5f);                                    // pixels: half of one is close enough to stop
 * drawer.snapTo(dragged);                                    // following the pointer
 * drawer.withVelocity(releaseSpeed).animateTo(AnimatedValue.SPRING, 0);   // let go: springs shut from the hand's speed
 * }</pre>
 *
 * <ul>
 *   <li>The listener runs every frame it moves, and once more at its end; {@link Listener#ended} says whether it
 *       arrived.</li>
 *   <li>A timed curve that is a cubic Bézier, as every {@code ease} is, keeps the speed it was sent on with by changing
 *       its starting slope, as Chromium's smooth scroll does across wheel notches; {@code linear} and {@code steps()}
 *       start from where it is at their own speed.</li>
 *   <li>Its owner's document gives it its time, so it pauses and slows with the document. With no document it jumps
 *       to its target.</li>
 *   <li>It stops when its owner leaves the tree, its speed gone and {@link Listener#ended} told it did not arrive.</li>
 * </ul>
 */
public final class AnimatedValue {

    /** Compose's default spring: no bounce, a medium stiffness. */
    public static final CgSpringEasing SPRING = CgSpringEasing.physics(1, 1500, 2 * Math.sqrt(1500), 0);

    /** Hears each value it takes. */
    public interface Listener {
        void changed(AnimatedValue value);

        /** It came to rest: {@code arrived} at its target, or stopped where it was. */
        default void ended(AnimatedValue value, boolean arrived) {
        }
    }

    private final UIElement owner;
    private final Listener listener;
    private final float[] value, velocity, from, to;
    private final double[] carried;
    private float threshold = 0.01f;

    private boolean spring;
    private double stiffness, damping, seconds;
    private CgEasing curve = CgEasings.LINEAR;
    private long startNanos;
    private double endSeconds;
    @Nullable
    private Connection frames;
    @Nullable
    private float[] nextVelocity;

    /**
     * @param owner    whose document times it; it stops when the owner leaves the tree
     * @param listener what each value is written to
     * @param initial  its starting values, one for each number it holds
     */
    public AnimatedValue(UIElement owner, Listener listener, float... initial) {
        if (initial.length == 0) throw new IllegalArgumentException("an AnimatedValue holds at least one number");
        this.owner = owner;
        this.listener = listener;
        this.value = initial.clone();
        this.to = initial.clone();
        this.velocity = new float[initial.length];
        this.from = new float[initial.length];
        this.carried = new double[initial.length];
        // Its owner leaving ends it where it is, as Compose's scope ending cancels its animation: the scheduler drops
        // the frames, so this is what says so and lets go of the speed
        owner.whileConnected(() -> () -> {
            if (frames == null) return;
            frames = null;
            Arrays.fill(velocity, 0f);
            listener.ended(this, false);
        });
    }

    /** How close to its target each number must be, and how slow, for a spring to stop: Compose's visibility threshold. */
    public AnimatedValue threshold(float threshold) {
        this.threshold = threshold;
        return this;
    }

    /** How many numbers it holds. */
    public int size() {
        return value.length;
    }

    public float value() {
        return value[0];
    }

    public float value(int component) {
        return value[component];
    }

    /** How fast that number is moving, in its units a second. */
    public float velocity(int component) {
        return velocity[component];
    }

    public float target(int component) {
        return to[component];
    }

    public boolean isRunning() {
        return frames != null && frames.isConnected();
    }

    /**
     * The speed, a second for each number, the next {@link #animateTo} starts with instead of the one it has: a
     * gesture's speed as it lets go. Any other start keeps the speed it has, so the motion stays smooth.
     */
    public AnimatedValue withVelocity(float... perSecond) {
        if (perSecond.length != value.length) throw new IllegalArgumentException("one speed for each number");
        nextVelocity = perSecond.clone();
        return this;
    }

    /** Springs to {@code target}: a spring with its own time ({@link CgSpringEasing#physics}, {@link #SPRING}). */
    public AnimatedValue animateTo(CgSpringEasing spring, float... target) {
        if (Double.isNaN(spring.seconds())) {
            throw new IllegalArgumentException(spring + " has no time of its own: use animateTo(seconds, spring, ...)");
        }
        return animateTo(spring.seconds(), spring, target);
    }

    /**
     * Moves to {@code target} over {@code seconds} by {@code easing}. A {@link CgSpringEasing} runs as a spring that
     * settles in about that time, each number on its own; anything else is one curve along the line to the target.
     */
    public AnimatedValue animateTo(double seconds, CgEasing easing, float... target) {
        if (target.length != value.length) throw new IllegalArgumentException("one target for each number");
        UIDocument document = owner.document();
        if (document == null) return snapTo(target);
        long now = document.timeline().nanos();
        if (isRunning()) sample(now);
        float[] speed = nextVelocity != null ? nextVelocity : velocity;
        nextVelocity = null;
        startNanos = now;
        System.arraycopy(value, 0, from, 0, value.length);
        System.arraycopy(target, 0, to, 0, value.length);
        if (easing instanceof CgSpringEasing given) {
            startSpring(given, seconds, speed);
        } else {
            startTimed(seconds, easing, speed);
        }
        if (endSeconds <= 0) {
            arrive();
            return this;
        }
        if (!isRunning()) frames = document.scheduler().every(owner, this::frame);
        return this;
    }

    // Compose's per-dimension spring: each number its own closed-form spring, ending when the last one settles
    private void startSpring(CgSpringEasing given, double seconds, float[] speed) {
        double w = given.angularFrequency(seconds);
        spring = true;
        stiffness = w * w;
        damping = 2 * given.dampingRatio() * w;
        endSeconds = 0;
        for (int i = 0; i < value.length; i++) {
            carried[i] = speed[i];
            double settle = CgSmoothing.springSettleTime(1, stiffness, damping, from[i] - to[i], speed[i], threshold,
                    threshold);
            endSeconds = Math.max(endSeconds, settle);
        }
    }

    // One curve along the line to the target. A Bézier keeps the speed it had along the line's longest side, as
    // Chromium's ScrollOffsetAnimationCurve::UpdateTarget does; the speed across the line is not kept
    private void startTimed(double seconds, CgEasing easing, float[] speed) {
        spring = false;
        this.seconds = Math.max(seconds, 1e-6);
        endSeconds = seconds;
        curve = easing;
        int longest = 0;
        for (int i = 1; i < value.length; i++) {
            if (Math.abs(to[i] - from[i]) > Math.abs(to[longest] - from[longest])) longest = i;
        }
        double distance = to[longest] - from[longest];
        if (distance == 0) {
            endSeconds = 0;
            return;
        }
        if (easing instanceof CgCubicBezier bezier && speed[longest] != 0) {
            curve = CgEasings.retarget(bezier, speed[longest] * Math.signum(distance), Math.abs(distance), this.seconds);
        }
    }

    /** Jumps to {@code values} and stops: Compose's {@code snapTo}. What follows a pointer calls each move. */
    public AnimatedValue snapTo(float... values) {
        if (values.length != value.length) throw new IllegalArgumentException("one value for each number");
        disconnect();
        System.arraycopy(values, 0, value, 0, value.length);
        System.arraycopy(values, 0, to, 0, value.length);
        Arrays.fill(velocity, 0f);
        listener.changed(this);
        return this;
    }

    /** Stops where it is, its speed gone: Compose's {@code stop}. */
    public void stop() {
        if (!isRunning()) return;
        disconnect();
        Arrays.fill(velocity, 0f);
        listener.ended(this, false);
    }

    /**
     * Moves everything by {@code by} without changing how it moves: the start, the target and where it is now. For a
     * scroll whose content moved under it, which carries on over the same distance.
     */
    public void shift(float... by) {
        for (int i = 0; i < value.length; i++) {
            from[i] += by[i];
            to[i] += by[i];
            value[i] += by[i];
        }
    }

    private void frame(float delta, Connection self) {
        UIDocument document = owner.document();
        if (document == null) return;
        long now = document.timeline().nanos();
        if ((now - startNanos) / 1e9 >= endSeconds) {
            arrive();
            return;
        }
        sample(now);
        listener.changed(this);
    }

    private void sample(long now) {
        double t = Math.max(0, (now - startNanos) / 1e9);
        if (spring) {
            for (int i = 0; i < value.length; i++) {
                double x0 = from[i] - to[i];
                value[i] = (float) (to[i] + CgSmoothing.springPosition(1, stiffness, damping, x0, carried[i], t));
                velocity[i] = (float) CgSmoothing.springVelocity(1, stiffness, damping, x0, carried[i], t);
            }
            return;
        }
        double p = Math.min(1, t / seconds);
        double eased = curve.ease(p), rate = curve.velocity(p) / seconds;
        for (int i = 0; i < value.length; i++) {
            float distance = to[i] - from[i];
            value[i] = (float) (from[i] + distance * eased);
            velocity[i] = (float) (distance * rate);
        }
    }

    private void arrive() {
        disconnect();
        System.arraycopy(to, 0, value, 0, value.length);
        Arrays.fill(velocity, 0f);
        listener.changed(this);
        listener.ended(this, true);
    }

    private void disconnect() {
        if (frames != null) frames.disconnect();
        frames = null;
    }
}
