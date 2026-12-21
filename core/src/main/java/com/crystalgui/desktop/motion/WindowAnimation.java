package com.crystalgui.desktop.motion;

import com.crystalgraphics.easing.CgEasing;
import com.crystalgui.core.signal.Connection;
import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.border.LengthPercent;
import com.crystalgui.style.property.visual.transform.Transform;
import com.crystalgui.ui.dom.UIElement;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * One window animation that moves a window without reflowing it (open, close, minimise, restore): its transform and
 * opacity, played by the animation engine, which hands it to the compositor where one presents the desktop.
 *
 * <ul>
 *   <li>It pivots about the origin it is given, whatever the window's own {@code transform-origin}, and keeps it for
 *       its whole life: the origin is folded into the transform itself, so no non-interpolable origin is ever
 *       re-resolved mid-flight (what once eased a maximise about the centre having computed it about the corner).</li>
 *   <li>It writes no resting value: the end is held only until its continuation has run, then withdrawn, so the
 *       stylesheet's rest is never outranked by a copy of it.</li>
 *   <li>Its continuation runs before the withdrawal: a minimise's hide detaches the window first, so the frame after
 *       it never shows the window back at rest.</li>
 *   <li>It starts as the engine starts any animation: at the present of the frame carrying it where a compositor plays
 *       it, so a window's heavy first frame is not spent unseen.</li>
 * </ul>
 */
public final class WindowAnimation implements WindowMotion {

    private final UIElement target;

    /**
     * Whether the thing being animated is still worth writing to: a window is gone once {@code DESTROYED}, a taskbar
     * preview once it has left the tree.
     */
    private final BooleanSupplier alive;
    private final Transform from;
    private final Transform to;
    @Nullable
    private final Runnable onDone;
    private final List<Animation> playing = new ArrayList<>(2);
    private boolean over;
    /** Whether it stays at its end once over, until {@link #release}. */
    private boolean holds;

    WindowAnimation(UIElement target, BooleanSupplier alive, Transform from, Transform to,
                    float fromOpacity, float toOpacity, LengthPercent originX, LengthPercent originY,
                    long durationNanos, CgEasing easing, @Nullable Runnable onDone) {
        this(target, alive, from, to, fromOpacity, toOpacity, originX, originY, durationNanos, easing,
                durationNanos, easing, onDone);
    }

    /** As above, the opacity on a clock and curve of its own: a fade shorter than the motion, as Fluent's entrances. */
    WindowAnimation(UIElement target, BooleanSupplier alive, Transform from, Transform to,
                    float fromOpacity, float toOpacity, LengthPercent originX, LengthPercent originY,
                    long durationNanos, CgEasing easing, long opacityNanos, CgEasing opacityEasing,
                    @Nullable Runnable onDone) {
        this.target = target;
        this.alive = alive;
        this.from = from;
        this.to = to;
        this.onDone = onDone;
        Animation moved = null, faded = null;
        // Held at both ends: at its start before its first frame, at its end until its continuation has run
        if (!from.equals(to)) {
            moved = target.animate(Arrays.asList(
                    Keyframe.at(0).set(StylePropertyRegistry.TRANSFORM, about(from, originX, originY)),
                    Keyframe.at(1).set(StylePropertyRegistry.TRANSFORM, about(to, originX, originY))),
                    EffectTiming.of(durationNanos / 1e6).fill(EffectTiming.Fill.BOTH).easing(easing));
            playing.add(moved);
        }
        if (fromOpacity != toOpacity) {
            faded = target.animate(Arrays.asList(
                    Keyframe.at(0).set(StylePropertyRegistry.OPACITY, fromOpacity),
                    Keyframe.at(1).set(StylePropertyRegistry.OPACITY, toOpacity)),
                    EffectTiming.of(opacityNanos / 1e6).fill(EffectTiming.Fill.BOTH).easing(opacityEasing));
            playing.add(faded);
        }
        Animation last = faded != null && (moved == null || opacityNanos > durationNanos) ? faded : moved;
        // A cancel fails `finished`, so a cancelled animation never runs its continuation
        if (last != null) last.finished().thenRun(this::finish);
        else finish();
    }

    /**
     * {@code transform} about {@code (x, y)} of the box, whatever the element's own origin: {@code translate(o)},
     * {@code translate(-c)}, the transform, then back. Every op is a pure length or a pure percentage, and both ends of
     * a flight share the wrapping, so they interpolate op by op.
     */
    private Transform about(Transform transform, LengthPercent x, LengthPercent y) {
        // Not styled yet (a restore starts before its first style pass): CSS's initial origin, the centre
        LengthPercent cx = orCentre(target.getStyle().getComputed(StylePropertyRegistry.TRANSFORM_ORIGIN_X));
        LengthPercent cy = orCentre(target.getStyle().getComputed(StylePropertyRegistry.TRANSFORM_ORIGIN_Y));
        List<Transform.Op> ops = new ArrayList<>(transform.ops().size() + 4);
        ops.add(Transform.Op.translate(x, y));
        ops.add(Transform.Op.translate(negated(cx), negated(cy)));
        ops.addAll(transform.ops());
        ops.add(Transform.Op.translate(cx, cy));
        ops.add(Transform.Op.translate(negated(x), negated(y)));
        return Transform.of(ops);
    }

    private static LengthPercent orCentre(@Nullable LengthPercent origin) {
        return origin != null ? origin : LengthPercent.percent(0.5f);
    }

    /** {@code -value}: a pure length or a pure percentage, the only origins a window flight pivots about. */
    private static LengthPercent negated(LengthPercent value) {
        // A calc() of both, which no single op can undo, resolves differently at different sizes though not a percentage
        if (!value.percent && value.resolve(100f) != value.resolve(0f)) {
            throw new IllegalStateException("a window flight cannot pivot about a calc() origin: " + value);
        }
        return value.percent ? LengthPercent.percent(-value.value) : LengthPercent.px(-value.value);
    }

    /** Where this animation is going. The only observable of a motion whose whole point is its target. */
    Transform target() {
        return to;
    }

    /** Where it started. Paired with {@link #target()} so a test can check the two actually LERP. */
    Transform startValue() {
        return from;
    }

    /** Stops it once its window is gone; the engine plays every frame of it. */
    @Override
    public void frame(float deltaSeconds, Connection self) {
        if (!over && !alive.getAsBoolean()) cancel();
        if (over) self.disconnect();
    }

    /** Ends it early, leaving nothing behind and running no continuation: for a gesture that interrupts another. */
    @Override
    public void cancel() {
        if (over) return;
        over = true;
        withdraw();
    }

    /** Stays at its end once over, until {@link #release}: a window leaving the screen while it still shows. */
    WindowAnimation holdingEnd() {
        holds = true;
        return this;
    }

    /** Hands it back to the sheet, held or still playing, without its completion. */
    void release() {
        over = true;
        withdraw();
    }

    private void finish() {
        if (over) return;
        over = true;
        // The continuation first: a minimise's hide detaches the window, so withdrawing after it never shows it at rest
        if (onDone != null) onDone.run();
        if (!holds) withdraw();
    }

    private void withdraw() {
        for (Animation each : playing) each.cancel();
        playing.clear();
    }
}
