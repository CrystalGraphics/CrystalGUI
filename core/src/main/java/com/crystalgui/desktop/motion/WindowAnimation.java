package com.crystalgui.desktop.motion;

import com.crystalgraphics.easing.CgEasing;
import com.crystalgui.core.signal.Connection;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.border.LengthPercent;
import com.crystalgui.style.transition.ActiveTransition;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.service.FrameScheduler;
import com.crystalgui.ui.service.CompositorAnimation;
import com.crystalgui.style.property.visual.transform.Transform;

import javax.annotation.Nullable;

import java.util.function.BooleanSupplier;

/**
 * One window animation, driven imperatively — the {@code AnimationController} shape.
 *
 * <h3>Why this does not go through the cascade</h3>
 *
 * <p>The first version of this drove everything with CSS {@code transition}s, and it accumulated four
 * distinct failure modes from a single root: a compositor animation changes several properties that must
 * move <em>together</em>, and the cascade resolves them independently. Every one of them was silent.</p>
 *
 * <ul>
 *   <li>{@code transition} is itself a property, resolved in the same pass as the properties it governs —
 *       so lifting a suppression and changing a value in one frame could resolve the value first, find
 *       {@code transition: none}, and apply it instantly. Stable resolution order made that happen every
 *       time, so the whole feature simply read as unwired.</li>
 *   <li>A value written at {@code INLINE} to end one animation permanently outranks a stylesheet class
 *       used to start the next, so a window that had once been maximised could never animate closed
 *       again.</li>
 *   <li>{@code transform-origin} is not interpolable and must be pinned for an animation's whole life.
 *       Reset in the same write that was being transitioned, the mapping eased about the centre when it
 *       had been computed about the corner — which is what a chopped, flickering maximise looks like.</li>
 *   <li>Completion could only be discovered by polling, so the teardown an animation guards was always
 *       a few frames late or early.</li>
 * </ul>
 *
 * <p>None of that is the cascade being bad at its job. It is the wrong instrument: declarative state is
 * for what a thing looks like at rest, and this is a timeline. Every real compositor separates the two —
 * Core FrameScheduler's {@code CABasicAnimation}, Android's {@code ValueAnimator}, Flutter's
 * {@code AnimationController} — and each is the same object: from, to, duration, curve, a per-frame tick
 * and a completion callback. This is that, and nothing more.</p>
 *
 * <h3>It borrows the engine's interpolator rather than reimplementing one</h3>
 *
 * <p>{@link ActiveTransition} already holds the from/to/duration/easing maths, and
 * {@code StyleProperty}'s interpolators already know how to lerp a {@link Transform} by CSS's
 * list-matching rule. What is not reused is the part that caused the trouble — the cascade deciding
 * <em>whether</em> to animate. So this is a port of the engine's own machinery into a driver that runs
 * it directly.</p>
 *
 * <h3>The BOX, which is what makes it invisible to the cascade</h3>
 *
 * <p>Transform, opacity and transform-origin are written through {@link com.crystalgui.ui.box.Box}'s
 * compositor overrides — "above the cascade's; null withdraws it. Layout-free." The old engine had no
 * such channel and wrote ANIMATION-origin slots instead, which bought the same property (that origin
 * sits above {@code IMPORTANT}, and the cascade's diff ignores it, so the writes can neither start a
 * transition nor fight a sheet) at two costs this does not pay: the slot write deliberately bypasses
 * {@code putCandidate}, so the pose cache had to be poked by hand or the whole animation ran
 * invisibly, and the origin was a fourth slot that could outlive its animation.</p>
 *
 * <p>Ending is a {@code null} on each, never a resting value. An {@code INLINE} cleanup written to end
 * one animation permanently outranks the class used to start the next — a window that had once been
 * maximised could never animate closed again, which is one of the four ways the cascade-driven version
 * failed silently.</p>
 */
public final class WindowAnimation implements WindowMotion {

    private final UIElement target;

    /**
     * Whether the thing being animated is still worth writing to.
     *
     * <p>A predicate rather than a state check, because the two consumers answer it differently: a
     * window is gone once it is {@code DESTROYED}, while a taskbar preview is gone once it has left the
     * tree. A ticker whose subject has died must stop, and registration is one-way by design.</p>
     */
    private final BooleanSupplier alive;

    private ActiveTransition<Transform> transform;
    private ActiveTransition<Float> opacity;

    /** @see #tickFrame — the clock is rebased on the first advance, the value is not. */
    private final Transform from;
    private final Transform to;
    private final float fromOpacity;
    private final float toOpacity;
    private final long durationNanos;
    private final CgEasing easing;
    private final long opacityNanos;
    private final CgEasing opacityEasing;
    private boolean clockStarted;
    private long virtualNow;
    private long lastRealNow;

    /**
     * The most an animation may be advanced by a single frame — three frames at 60Hz.
     *
     * <p>Long enough that ordinary jitter passes through untouched, short enough that one stalled frame
     * cannot swallow a whole gesture.</p>
     */
    private static final long MAX_STEP_NANOS = 50L * 1_000_000L;

    /** A gap longer than this is a stall, not a frame — nothing was presented across it. */
    private static final long STALL_NANOS = 100L * 1_000_000L;

    /** How long an animation will wait for the loop to settle before playing regardless. */
    private static final int MAX_STALLED_TICKS = 60;

    private int stalledTicks;
    @Nullable
    private final Runnable onDone;

    /** The point the transform is applied about, resolved per write. @see #write */
    private final LengthPercent originX;
    private final LengthPercent originY;
    private boolean over;

    /**
     * The same flight, played by the compositor when one presents the document: at the display's rate, whatever the
     * document's frames cost. The document then follows its clock. Null when nothing composites.
     */
    @Nullable
    private final CompositorAnimation compositor;
    @Nullable
    private final FrameScheduler playedBy;

    /**
     * Starts immediately — the first values are written here, not on the first tick.
     *
     * <p>A frame's gap between "the animation was asked for" and "the animation is showing its start
     * value" is a frame of the END state, which is a visible flash at the beginning of every gesture.
     * The ticker exists to advance it, not to begin it.</p>
     */
    WindowAnimation(UIElement target, BooleanSupplier alive, Transform from, Transform to,
                    float fromOpacity, float toOpacity, LengthPercent originX, LengthPercent originY,
                    long durationNanos, CgEasing easing, @Nullable Runnable onDone) {
        this(target, alive, from, to, fromOpacity, toOpacity, originX, originY, durationNanos, easing,
                durationNanos, easing, onDone);
    }

    /** As above, the opacity on a clock of its own. @see CompositorAnimation */
    WindowAnimation(UIElement target, BooleanSupplier alive, Transform from, Transform to,
                    float fromOpacity, float toOpacity, LengthPercent originX, LengthPercent originY,
                    long durationNanos, CgEasing easing, long opacityNanos, CgEasing opacityEasing,
                    @Nullable Runnable onDone) {
        this.target = target;
        this.alive = alive;
        this.onDone = onDone;
        // THE VALUE STARTS HERE; THE CLOCK STARTS ON THE FIRST TICK. Both halves are load-bearing and
        // they pull in opposite directions.
        //
        // Stamping the clock here too assumes construction and the first frame are adjacent, which is
        // true for every gesture made WITH the game running and false for the one that matters most: a
        // host builds its screen and opens its first window outside the frame loop, and the editor is
        // then constructed, the workspace connected and shaders compiled before a frame is ever drawn.
        // By the first tick the whole 150ms had elapsed, so the animation completed on that tick having
        // rendered NOTHING -- `ticks=0 over 0ms` in the probe, and "it just opens instantly" on screen.
        // Every later gesture was fine, so it read as the open animation being broken rather than as a
        // clock that had run out before anyone looked at it.
        //
        // The start VALUE still cannot wait (see the javadoc above): a frame between "asked for" and
        // "showing its start value" is a frame of the END state.
        this.from = from;
        this.to = to;
        this.fromOpacity = fromOpacity;
        this.toOpacity = toOpacity;
        this.durationNanos = durationNanos;
        this.easing = easing;
        this.opacityNanos = opacityNanos;
        this.opacityEasing = opacityEasing;
        this.transform = new ActiveTransition<>(
                StylePropertyRegistry.TRANSFORM, from, to, System.nanoTime(), 0L, durationNanos, easing);
        this.opacity = new ActiveTransition<>(
                StylePropertyRegistry.OPACITY, fromOpacity, toOpacity, System.nanoTime(), 0L, opacityNanos, opacityEasing);

        // THE ORIGIN IS PINNED FOR THE WHOLE ANIMATION, and it is PER ANIMATION.
        //
        // A transform that MAPS ONE BOX ONTO ANOTHER -- the window's rect onto a taskbar button's, a
        // restored rect onto a maximised one -- is only expressible from a fixed corner, so those pass
        // the top-left. An open or a close is not a mapping but a gesture, and where it grows FROM is
        // the whole character of it: GNOME Shell opens a window from bottom-centre and closes it into
        // its own middle, and using one origin for both makes one of them wrong.
        //
        // Written on the same channel as everything else and dropped with it, so an origin cannot
        // outlive the animation that needed it and silently re-anchor an unrelated one later -- which is
        // exactly how the previous version came to ease a maximise about the centre having computed it
        // about the corner.
        this.originX = originX;
        this.originY = originY;
        UIDocument document = target.document();
        CompositorAnimation flight = new CompositorAnimation(target, from, to, fromOpacity, toOpacity,
                originX, originY, durationNanos, easing, opacityNanos, opacityEasing);
        // GLASS IS DRAWN IN PLACE, in no surface a compositor could fade: its flight is written to the box instead
        boolean glass = target.box() != null && target.box().hasBackdrop();
        boolean played = document != null && !glass && document.scheduler().playOnCompositor(flight);
        this.compositor = played ? flight : null;
        this.playedBy = played ? document.scheduler() : null;
        // PLAYED BY THE COMPOSITOR, the window is recorded at rest: the compositor applies the whole curve to one
        // picture of it, which it keeps for the flight. Overrides written here would change that picture every frame.
        if (played) clearSlots();
        else write(from, fromOpacity);
    }

    /** Where this animation is going. The only observable of a motion whose whole point is its target. */
    Transform target() {
        return transform.toValue();
    }

    /** Where it started. Paired with {@link #target()} so a test can check the two actually LERP. */
    Transform startValue() {
        return transform.fromValue();
    }

    @Override
    public void frame(float deltaSeconds, Connection self) {
        if (over) { self.disconnect(); return; }
        // A TICKER WHOSE ELEMENT HAS LEFT THE TREE MUST STOP, and a destroyed window has no style to
        // write to. Registration is one-way by design, so nothing else will stop it.
        if (!alive.getAsBoolean()) {
            over = true;
            stopCompositor();
            { self.disconnect(); return; }
        }
        // A VIRTUAL CLOCK, ADVANCED BY CAPPED STEPS -- not wall time.
        //
        // An animation should advance by RENDERED time. Wall time is the same thing right up until the
        // frame loop stalls, and the first window of a session opens into the worst stall there is: the
        // editor is being constructed and its shaders compiled, so the probe measured two frames 154ms
        // APART for a 150ms animation. It completed on its second tick having drawn one frame, which on
        // screen is indistinguishable from no animation at all.
        //
        // Capping a step is the standard frame-loop guard (the same one that stops physics spiralling on
        // a slow frame) and it is the honest reading: nobody saw the 154ms, because nothing was drawn
        // during it, so charging the animation for it animates against time the user never observed.
        // A stall now costs the animation one capped step and it plays out over the frames that follow.
        long real = System.nanoTime();
        if (compositor != null) { if (!(followCompositor(real))) self.disconnect(); return; }
        long delta = lastRealNow == 0L ? 0L : real - lastRealNow;
        lastRealNow = real;

        if (!clockStarted) {
            // IT DOES NOT BEGIN UNTIL THE COMPOSITOR IS PRESENTING FRAMES.
            //
            // The first windows of a session open into the worst stall there is -- an editor being
            // constructed, shaders compiled, font atlases built -- and the harness measures the first two
            // gaps at 398ms and 282ms for a 150ms animation. Beginning there spends the whole gesture on
            // frames nobody saw: capping a step softened that to three visible frames, which still reads
            // as a jump rather than a motion.
            //
            // So it HOLDS at its start value (already written in the constructor, so there is nothing to
            // flash) until it sees one ordinary gap, then plays in full. Bounded, or a permanently slow
            // host would hold forever and never animate at all.
            if (delta == 0L || (delta > STALL_NANOS && stalledTicks++ < MAX_STALLED_TICKS)) {
                // RE-ASSERTED, not assumed. The line above used to return without writing, on the
                // stated grounds that the start value was "already written in the constructor, so
                // there is nothing to flash" -- true whenever the target has a box at that moment,
                // and a RESTORE is exactly when it does not: `show()` reattaches the frame and starts
                // the animation from an input handler, which is dispatched after layout, so the
                // constructor's write hit a null box and `write()` dropped it silently. The next
                // frame the box existed, this tick held without writing, and the window painted one
                // frame at full size and full opacity before the animation began -- measured, on the
                // frame after the box appears: `transform=none opacity=1.0`, then the real first
                // value on the frame after that.
                //
                // Re-asserting costs one comparison per held tick, and there is at most one hold in
                // an ordinary gesture.
                write(from, fromOpacity);
                return;
            }
            clockStarted = true;
            virtualNow = real;
            transform = new ActiveTransition<>(
                    StylePropertyRegistry.TRANSFORM, from, to, real, 0L, durationNanos, easing);
            opacity = new ActiveTransition<>(
                    StylePropertyRegistry.OPACITY, fromOpacity, toOpacity, real, 0L, opacityNanos, opacityEasing);
        } else if (delta > STALL_NANOS && stalledTicks++ < MAX_STALLED_TICKS) {
            // A STALL IS NOT A SLOW FRAME, IT IS NO FRAME -- so it advances the animation by nothing.
            //
            // The same rule that decides when to begin, applied for the rest of the run. Capping the
            // step instead still charged a 154ms gap 50ms of a 150ms gesture: a third of the animation
            // spent on a frame nobody saw, which on screen is one of the jumps this whole exercise is
            // about. Bounded by the same counter, so a host that never settles still finishes.
            return;
        } else {
            virtualNow += Math.min(delta, MAX_STEP_NANOS);
        }
        long now = virtualNow;
        Transform value = transform.currentValue(now);
        write(value, opacity.currentValue(now));

        if (!transform.isFinished(now) || !opacity.isFinished(now)) return;
        finish();
        { self.disconnect(); return; }
    }

    /**
     * A frame of a flight the compositor plays, which ends when the compositor's clock does: that starts when a frame
     * carrying the flight is first presented. The stall rules have nothing to do here -- the compositor draws every
     * frame of it, however long the document's take.
     */
    private boolean followCompositor(long now) {
        if (!compositor.isFinished(now)) return true;
        finish();
        return false;
    }

    /**
     * Ends it early, leaving nothing behind — for a gesture that interrupts another.
     *
     * <p>Maximise then immediately restore is the ordinary case, and two drivers writing the same slot
     * would trade frames with each other for as long as both ran. The completion callback does NOT fire:
     * a cancelled minimise must not go on to hide the window somebody has just re-shown.</p>
     */
    @Override
    public void cancel() {
        if (over) return;
        over = true;
        stopCompositor();
        clearSlots();
    }

    private void stopCompositor() {
        if (playedBy != null) playedBy.stopOnCompositor(compositor);
    }

    private void finish() {
        over = true;
        stopCompositor();
        // THE CONTINUATION FIRST, AND THE WITHDRAWAL ONLY IF THE WINDOW IS STILL ON SCREEN.
        //
        // A minimise's continuation is the hide, and hiding is DETACHING -- which does not reach the
        // box tree until the next sync. Clearing first therefore revealed exactly one frame of the
        // window at its RESTING position, full size and full opacity, immediately after it had
        // visibly flown into the taskbar and faded out. Measured: the last animated frame is
        // `scale(0.34, 0.13) opacity=0.00002`, and the next is `state=HIDDEN box=yes transform=none
        // opacity=1.0` -- a box that still exists, with nothing overriding it, so it paints.
        //
        // Reported as the window "flickering back to its main position" at the end of the gesture,
        // which is what it is: not a jump in the animation, whose values converge to within a tenth
        // of a pixel, but one frame of the thing the animation was hiding.
        //
        // Withdrawing is still right for an animation that LEAVES its window on screen -- a restore,
        // a maximise -- because the resting state is the stylesheet's and writing our own copy of it
        // is how the cascade-driven version came to have an INLINE identity transform outranking the
        // class meant to start the next gesture. A detached window needs none of that: its box is
        // destroyed and the overrides go with it.
        // HELD, its end goes on the box: a flight the compositor played wrote nothing there, and stopping it shows the
        // window at rest.
        if (holds) write(transform.toValue(), toOpacity);
        if (onDone != null) onDone.run();
        if (target.isConnected() && !holds) clearSlots();
    }

    /** Whether it stays at its end once over, until {@link #release}. */
    private boolean holds;

    /** Stays at its end once over, until {@link #release}: a window leaving the screen while it still shows. */
    WindowAnimation holdingEnd() {
        holds = true;
        return this;
    }

    /** Hands it back to the sheet, held or still playing, without its completion. */
    void release() {
        if (over) clearSlots();
        else cancel();
    }

    /**
     * Drops every slot this animation owned, revealing whatever the cascade says.
     *
     * <p>No end value is written, which is the point of animating on this origin: the resting state is
     * the stylesheet's business, and writing our own copy of it is how the previous version came to have
     * an {@code INLINE} identity transform outranking the class that was supposed to start the next
     * animation.</p>
     */
    /**
     * Withdraws the overrides, revealing whatever the cascade says.
     *
     * <p>{@code null} rather than a resting value, which is the whole point of the compositor channel:
     * an INLINE cleanup value written to end one animation outranks the class used to start the next,
     * and that is one of the four ways the cascade-driven version failed silently.</p>
     */
    private void clearSlots() {
        Box box = target.box();
        if (box == null) return;
        box.setTransform(null);
        box.setOpacity(null);
    }

    /**
     * Writes one frame, through the BOX rather than through the cascade.
     *
     * <p><b>The compositor channel, which is what {@code Box.setTransform} and {@code Box.setOpacity}
     * exist for</b> — "a compositor's transform, above the cascade's; null withdraws it. Layout-free."
     * The old engine had no such channel and wrote ANIMATION-origin slots instead, which meant this
     * class also had to tell {@code transform}'s own property listener that the value had moved: the
     * slot write deliberately bypasses {@code putCandidate}, so the pose cache and the hit-test chain
     * were never told and the whole thing ran invisibly. Neither the slot nor the notify has a
     * counterpart here — a box override dirties the transforms itself, and layout composes every
     * matrix from it, so paint and hit-testing cannot disagree.</p>
     */
    private void write(@Nullable Transform transform, @Nullable Float opacity) {
        Box box = target.box();
        if (box == null) return;
        box.setTransform(transform);
        box.setOpacity(opacity);
        // THE ORIGIN GOES WITH THE TRANSFORM, resolved against the box it is animating and pinned for
        // the animation's whole life. `transform-origin` is not interpolable, so an origin re-resolved
        // partway through changes what the same transform MEANS -- that is what eased a maximise about
        // the centre having computed it about the corner. @see Box#setTransformOrigin
        if (transform == null) {
            box.setTransformOrigin(null, null);
        } else {
            box.setTransformOrigin(originX.resolve(box.width()), originY.resolve(box.height()));
        }
    }

}
