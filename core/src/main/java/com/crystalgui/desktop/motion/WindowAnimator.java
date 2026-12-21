package com.crystalgui.desktop.motion;

import com.crystalgui.core.window.WindowState;
import com.crystalgui.desktop.Desktop;
import com.crystalgui.desktop.taskbar.Taskbar;
import com.crystalgui.desktop.window.WindowFrame;
import com.crystalgraphics.easing.CgEasings;
import com.crystalgraphics.easing.CgEasing;
import com.crystalgui.style.property.visual.border.LengthPercent;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIElement;
import org.joml.Vector2f;
import com.crystalgui.style.property.visual.transform.Transform;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.core.signal.Connection;
import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.property.StylePropertyRegistry;
import java.util.Arrays;

import javax.annotation.Nullable;

/**
 * The open, close, minimise and maximise animations — CrystalOS's window transitions.
 *
 * <h3>Transform and opacity, never layout</h3>
 *
 * <p>Every one of these animates {@code transform} and {@code opacity} and nothing else, which is not a
 * shortcut — it is what a compositor does. DWM, Quartz and Mutter all animate a window's <em>surface</em>:
 * the window is drawn once and the result is scaled and slid about. {@link Transform} is layout-free by
 * construction here (Taffy never sees it), so a window flying into the taskbar reflows nothing and its
 * contents are not re-measured sixty times a second. Animating {@code left}/{@code top}/{@code width}/
 * {@code height} instead would draw the same picture and re-run layout for the whole window to do it,
 * which for a maximise — the moment a window is largest and holds the most — is the worst time to pay it.
 * A geometry change is therefore <b>FLIP</b>: let layout jump to the destination, apply the transform that
 * puts the window back where it was, and ease that away to nothing.</p>
 *
 * <h3>The numbers are GNOME Shell's, because they are the ones that are published</h3>
 *
 * <p>Ported from {@code gnome-shell/js/ui/windowManager.js} — durations, easing modes, scale factors and
 * pivots. <b>Shape only, no code</b>: GNOME Shell is GPL, so this follows the repository's rule for a
 * GPL reference exactly as {@code Rope} does for Zed's {@code SumTree}.</p>
 *
 * <p>A first pass used WinUI 3's {@code ControlNormalAnimationDuration} and the Fluent easing pair, and
 * it was reported as "doesn't look like native OS window animations" — correctly. Those are <b>control</b>
 * tokens: they govern a button's hover, not a window's flight, and DWM's own window timings are not
 * published anywhere. GNOME Shell is a production window manager whose constants are readable, so it is
 * the only honest thing to port. The differences are not cosmetic:</p>
 *
 * <ul>
 *   <li>A minimise is <b>400ms</b>, not 167. It is crossing the screen; a sixth of a second is not enough
 *       time to see something travel that far, so it reads as a disappearance.</li>
 *   <li>Everything decelerates. The Fluent guidance to ACCELERATE things that are leaving is right for a
 *       control getting out of the way, and a real window manager does the opposite for windows — an exit
 *       that speeds up is gone before the eye follows it.</li>
 *   <li>A close scales to <b>0.8</b>, not 0.92. At 0.92 the change is under the threshold where it reads
 *       as motion at all, which is exactly the "does nothing significant" report.</li>
 * </ul>
 *
 * <h3>Why the numbers are here rather than in the sheet</h3>
 *
 * <p>This <b>is</b> a deviation from "no timings in Java", and a considered one. That rule exists so a
 * theme can restyle a widget, and it earns its keep for geometry and colour. It does not fit here: these
 * are a platform motion specification rather than a look, and expressing them as CSS {@code transition}
 * declarations means the cascade also <em>acts</em> on them — which is exactly the mechanism that made
 * the first version of this animate backwards, snap and flicker. {@link WindowAnimation} carries the full
 * account. The control a theme actually wants is {@link Desktop#setAnimationsEnabled}, which is the
 * accessibility switch every desktop ships.</p>
 */
public final class WindowAnimator {

    // ── The motion spec: gnome-shell/js/ui/windowManager.js, then TUNED BY EYE ───────────────────
    //
    // GNOME's own constants were ported verbatim because DWM publishes none of its numbers, which makes
    // GNOME the only production window manager whose timings can honestly be cited. That argument
    // settles where to START and not where to end up: GNOME is tuning a full-screen desktop on a
    // compositor with motion blur, while these windows live INSIDE an application and are opened,
    // minimised and closed far more often than a desktop's are. Once the frame pacing was fixed they
    // read as sluggish, which is a judgement only watching them can make.
    //
    // The result is NOT a uniform scale, and the shape of what survived is the interesting part. An
    // arrival and a departure came down hardest (150 -> 125), a minimise less (400 -> 350), and a shape
    // change did not move at all -- it is the one gesture that REFLOWS rather than travelling, so its
    // duration is paying for something the others are not. A uniform 75% was tried first and was wrong
    // in exactly that place.
    //
    // The GNOME source value is kept on each line below, so the distance from the reference stays
    // legible rather than being quietly forgotten.

    /**
     * A window arriving: Fluent's entrance, as WinUI's {@code ContentDialog} plays it ({@code ControlNormalAnimationDuration},
     * 250 ms, for the scale; {@code ControlFasterAnimationDuration}, 83 ms linear, for the fade).
     */
    private static final long SHOW_NANOS = 350L * 1_000_000L;

    /** @see #SHOW_NANOS */
    private static final long SHOW_FADE_NANOS = 120L * 1_000_000L;
    /** A starting window fades out this long: from 100 ms in to 560 ms, where its mark's growth ends. */
    private static final long TAKEOVER_NANOS = 460L * 1_000_000L;

    /** {@code DESTROY_WINDOW_ANIMATION_TIME} (150ms) — a window closing. */
    private static final long DESTROY_NANOS = 200L * 1_000_000L;

    /** {@code MINIMIZE_WINDOW_ANIMATION_TIME} (400ms) — a window crossing the screen to the taskbar, and back. */
    private static final long MINIMIZE_NANOS = 450L * 1_000_000L;

    /** A restore fades in over this, well before its flight lands. */
    private static final long RESTORE_FADE_NANOS = 330L * 1_000_000L;

    /**
     * A restore's flight: gentle off the button, long settle into place. Quad's first frame already covered a
     * tenth of the way, which reads as a jump.
     */
    private static final CgEasing FLIGHT = CgEasings.cubicBezier(0.3, 0.0, 0.15, 1.0);

    /** A minimise is shorter than a restore: it travels half the way and is gone. */
    private static final long DEPARTURE_NANOS = 220L * 1_000_000L;

    /** A minimise fades evenly over its flight. */
    private static final CgEasing FLIGHT_FADE = CgEasings.LINEAR;

    /** How far toward the button a minimise travels before it is gone: Windows' does not dock, it fades heading there. */
    private static final float MINIMIZE_REACH = 0.55f;


    /** {@code WINDOW_ANIMATION_TIME} (250ms — unchanged) — a window changing SHAPE: maximise, restore-down. */
    private static final long SIZE_NANOS = 250L * 1_000_000L;

    /**
     * Fluent's "fast out, slow in", {@code cubic-bezier(0, 0, 0, 1)}: what Windows gives anything entering the scene,
     * met by "extreme friction" as it arrives. From WinUI's {@code ControlFastOutSlowInKeySpline}.
     */
    private static final CgEasing ARRIVING = CgEasings.cubicBezier(0.0, 0.0, 0.0, 1.0);

    /**
     * {@code EASE_OUT_QUAD} — a close, a size change, and (deviating from GNOME) a minimise.
     *
     * <h4>Why the minimise does not use {@code OUT_EXPO}, which is what GNOME gives it</h4>
     *
     * <p>Because peak velocity is what makes individual frames visible, and expo's is <b>6.93×</b> its
     * average against quad's 2×. Over 400ms at 60Hz that puts 25% of the journey in the first frame and
     * 44% by the second — and a minimise is the one animation crossing a large part of the screen, so
     * those fractions are ~100px and ~75px of displacement between consecutive frames. Far enough apart
     * that the eye resolves them as separate positions instead of motion, which is exactly how it was
     * reported: "still choppy, I can see its individual frames", while the close and the maximise
     * beside it — both on quad — read as smooth.</p>
     *
     * <p>The curve is mathematically smooth either way; what the eye samples is the STEP SIZE. Expo
     * survives on a compositor with motion blur and vsync-aligned presentation, and over the short
     * scale-only distance an opening window travels, which is why it is kept there.</p>
     */
    private static final CgEasing MOVING = CgEasings.OUT_QUAD;

    /**
     * What a window grows from, about its own centre: Windows' window opening is a small grow and a fade, not an
     * unfold. Microsoft publishes no number for it; a ContentDialog's travel is 5% (it shrinks from 1.05), and this
     * is the same 5% growing.
     */
    private static final float SHOW_SCALE = 0.95f;

    /** What a window shrinks INTO when it closes — {@code scale (0.8, 0.8)} about its own centre. */
    private static final float DESTROY_SCALE = 0.8f;

    /** How small a minimise ends up when there is no taskbar button to aim at. @see #towardTaskbar */
    private static final float MINIMIZE_FALLBACK_SCALE = 0.02f;

    /**
     * Identity written as ONE SCALE, and identity written as a TRANSLATE then a SCALE.
     *
     * <p><b>Never {@link Transform#IDENTITY}, which is an EMPTY function list.</b> CSS interpolates two
     * transforms component-wise only when their function lists line up, and this engine implements that
     * rule exactly — {@code TransformProperty.interpolate} opens with {@code if (a.size() != b.size())
     * return snap(...)}, and {@code snap} is the binary rule: {@code t < 0.5 ? from : to}. An empty list
     * lines up with nothing, so every animation that used {@code IDENTITY} as its resting end did not
     * interpolate at all. It sat at its start value until the halfway point and jumped.</p>
     *
     * <p>Which is what "chopped, I can see the individual frames" was, and "the maximise does nothing
     * significant" (one jump), and — worst — "the minimise just fades in place": the travel happened at
     * {@code t = 0.5}, by which point {@code OUT_EXPO} had already taken opacity to about 0.03, so the
     * window was invisible before it moved. Independent of window size and content, and invisible to a
     * drag, which writes {@code left}/{@code top} rather than a transform. Every symptom, one cause.</p>
     *
     * <p>{@code TransformProperty}'s own javadoc says it: a mismatch "is one an author can always avoid
     * by writing both ends with the same functions, which is the standard advice for CSS transform
     * animations anyway". These are that, and every {@code play*} below pairs its endpoints.</p>
     */
    private static final Transform NEUTRAL_SCALE = Transform.scale(1f, 1f);

    private static final Transform NEUTRAL_MAPPING = Transform.of(
            Transform.Op.translate(LengthPercent.px(0f), LengthPercent.px(0f)),
            Transform.Op.scale(1f, 1f));

    private static final LengthPercent CORNER = LengthPercent.px(0f);
    private static final LengthPercent CENTRE = LengthPercent.percent(0.5f);

    // ── The switch ──────────────────────────────────────────────────────────────────────────────

    /**
     * Whether window animations play at all. @see Desktop#setAnimationsEnabled
     *
     * <p>When off, every {@code play*} below writes nothing and runs its continuation
     * <b>synchronously</b> — which is what makes the switch a real feature rather than a test hook. An
     * animation that merely finished instantly would still defer the hide or the destroy by a frame, so
     * every caller of {@code requestClose} would have to learn to wait for a window that, as far as the
     * user is concerned, is not animating. Off means off, including the waiting.</p>
     */
    private static volatile boolean enabled = true;

    public static void setEnabled(boolean value) {
        enabled = value;
    }

    public static boolean isEnabled() {
        return enabled;
    }

    /**
     * Moves {@code on} from one transform to another and fades it, through the animation engine, which hands it to the
     * compositor where one presents the document: what a taskbar button's rise or the loading mark plays.
     *
     * <pre>{@code
     * Connection rise = WindowAnimator.fly(button, SUNK, RISEN, 0f, 1f, 320_000_000L, CgEasings.outBack(2.6),
     *         120_000_000L, CgEasings.LINEAR, 110_000_000L, false, () -> button.removeClass("rising"));
     * rise.disconnect();   // stops it, back at rest, and done is not run
     * }</pre>
     *
     * <ul>
     *   <li>Held at its start through {@code delayNanos}; with {@code holds}, held at its end until disconnected.</li>
     *   <li>The fade has its own time and curve; {@code done} runs when the longer of the two ends.</li>
     *   <li>Pivots about the element's {@code transform-origin}.</li>
     *   <li>{@link Connection#DISCONNECTED}, and nothing played, off a document or with window animations off.</li>
     * </ul>
     */
    public static Connection fly(UIElement on, Transform from, Transform to, float fromOpacity, float toOpacity,
                                 long nanos, CgEasing easing, long fadeNanos, CgEasing fade, long delayNanos,
                                 boolean holds, @Nullable Runnable done) {
        if (on.document() == null || !isEnabled()) return Connection.DISCONNECTED;
        EffectTiming.Fill fill = holds ? EffectTiming.Fill.BOTH : EffectTiming.Fill.BACKWARDS;
        double delay = delayNanos / 1e6;
        Animation move = from.equals(to) ? null : on.animate(Arrays.asList(
                Keyframe.at(0).set(StylePropertyRegistry.TRANSFORM, from), Keyframe.at(1).set(StylePropertyRegistry.TRANSFORM, to)),
                EffectTiming.of(nanos / 1e6).delay(delay).fill(fill).easing(easing));
        Animation faded = fromOpacity == toOpacity ? null : on.animate(Arrays.asList(
                Keyframe.at(0).set(StylePropertyRegistry.OPACITY, fromOpacity), Keyframe.at(1).set(StylePropertyRegistry.OPACITY, toOpacity)),
                EffectTiming.of(fadeNanos / 1e6).delay(delay).fill(fill).easing(fade));
        Animation last = faded != null && (move == null || fadeNanos > nanos) ? faded : move;
        if (last == null) {
            if (done != null) done.run();
            return Connection.DISCONNECTED;
        }
        // A cancel fails `finished`, so a stopped flight never runs what follows it
        if (done != null) last.finished().thenRun(done);
        return () -> {
            if (move != null) move.cancel();
            if (faded != null) faded.cancel();
        };
    }

    private final WindowFrame frame;

    /**
     * The animation currently running on this window, if any.
     *
     * <p>Cancelled before a new one starts. Maximise then immediately restore is the ordinary case, and
     * two drivers writing the same slot would trade frames with each other for as long as both ran.</p>
     */
    @Nullable
    private WindowMotion current;

    public WindowAnimator(WindowFrame frame) {
        this.frame = frame;
    }

    /** Whether an animation is playing on this window right now. */
    public boolean isPlaying() {
        return current != null;
    }

    /**
     * Where the running animation is headed, or null if none is.
     *
     * <p>Exists because a minimise's whole meaning is its destination, and nothing else about the frame
     * says what that is: the animation STARTS at identity and only reaches the taskbar 400ms later, so
     * neither the computed transform nor any frame of it can be asked "does this travel". It regressed
     * silently once — the fallback for a missing taskbar button was a plain fade — and this is the
     * observable that catches it coming back.</p>
     */
    @Nullable
    public Transform currentTarget() {
        return current instanceof WindowAnimation move ? move.target() : null;
    }

    /** Where the running animation started. @see WindowAnimation#startValue */
    @Nullable
    public Transform currentStart() {
        return current instanceof WindowAnimation move ? move.startValue() : null;
    }

    // ── Open and close ──────────────────────────────────────────────────────────────────────────

    /** The window arrives: grows into place from its own centre as it fades in, Fluent's entrance. */
    public void playOpen() {
        if (!enabled) return;
        start(Transform.scale(SHOW_SCALE), NEUTRAL_SCALE, 0f, 1f, CENTRE, CENTRE,
                SHOW_NANOS, ARRIVING, SHOW_FADE_NANOS, CgEasings.LINEAR, null);
    }

    /** The window fades in where it stands, over the time {@link #playFadeOut} takes: the two make a crossfade. */
    public void playFadeIn() {
        if (!enabled) return;
        start(NEUTRAL_SCALE, NEUTRAL_SCALE, 0f, 1f, CENTRE, CENTRE, TAKEOVER_NANOS, t -> t * t * (3.0 - 2.0 * t), null);
    }

    /**
     * The window fades out where it stands, over whatever is beneath it, then {@code then}: a starting window
     * handing over to its application's.
     */
    public void playFadeOut(Runnable then) {
        if (!enabled) {
            then.run();
            return;
        }
        start(NEUTRAL_SCALE, NEUTRAL_SCALE, 1f, 0f, CENTRE, CENTRE, TAKEOVER_NANOS, t -> t * t * (3.0 - 2.0 * t), then);
    }

    /**
     * The window leaves: down and out, then {@code then}.
     *
     * @param then what to actually do once it has finished — the real hide or destroy. Hiding is
     *             DETACHING here and a detached subtree paints nothing, so a window that tore itself
     *             down on the press would animate to an empty screen: perfectly correct, entirely
     *             invisible.
     */
    public void playClose(Runnable then) {
        if (!enabled) {
            then.run();
            return;
        }
        start(NEUTRAL_SCALE, Transform.scale(DESTROY_SCALE), 1f, 0f,
                CENTRE, CENTRE, DESTROY_NANOS, MOVING, then);
    }

    /**
     * The window goes with the desktop closing: its close, played while it stays open, then {@code then}. It stays
     * gone until {@link #releaseLeave} or its next animation, so the frames before the screen closes do not show it.
     */
    public void playLeave(Runnable then) {
        if (!enabled) {
            then.run();
            return;
        }
        WindowAnimation leaving = start(NEUTRAL_SCALE, Transform.scale(DESTROY_SCALE), 1f, 0f,
                CENTRE, CENTRE, DESTROY_NANOS, MOVING, then);
        if (leaving != null) held = leaving.holdingEnd();
    }

    /** Back at rest after {@link #playLeave}, at once: the desktop opened again before anything else played. */
    public void releaseLeave() {
        if (held == current) current = null;
        releaseHeld();
    }

    /** A {@link #playLeave} still holding the window gone. */
    @Nullable
    private WindowAnimation held;

    private void releaseHeld() {
        if (held == null) return;
        held.release();
        held = null;
    }

    // ── Minimise and restore ────────────────────────────────────────────────────────────────────

    /**
     * The window shrinks into its taskbar button and disappears, then {@code then}.
     *
     * <p>Every desktop's, and the reason is not decoration: a minimise that merely fades says the window
     * has gone, while one that flies into the taskbar says <em>where</em> it went, which is the one thing
     * you need in order to get it back.</p>
     *
     * <p><b>Something to aim at is found in three steps</b>, because a minimise that does not travel is
     * not a minimise: this window's own button, then its <em>owner's</em> (a tool window has no entry by
     * design and goes where its owner goes — see {@link #taskbarEntry()}), then the bottom centre of the
     * work area, which is what GNOME does when there is no button at all. The plain close animation is
     * the last resort and means the geometry could not be measured — a detached window, or a desktop
     * mid-layout — rather than "there is no taskbar".</p>
     */
    public void playMinimize(Runnable then) {
        if (!enabled) {
            then.run();
            return;
        }
        // Its preview once minimised is its surface, drawn at rest whatever the flight does to the composite.
        Transform into = towardTaskbar();
        if (into == null) {
            playClose(then);
            return;
        }
        start(NEUTRAL_MAPPING, into, 1f, 0f, CORNER, CORNER, DEPARTURE_NANOS, MOVING,
                DEPARTURE_NANOS, FLIGHT_FADE, then);
    }

    /** The window grows back out of its taskbar button — {@link #playMinimize} reversed. */
    public void playRestore() {
        if (!enabled) return;
        Transform from = towardTaskbar();
        if (from == null) {
            playOpen();
            return;
        }
        start(from, NEUTRAL_MAPPING, 0f, 1f, CORNER, CORNER, MINIMIZE_NANOS, FLIGHT,
                RESTORE_FADE_NANOS, CgEasings.OUT_QUAD, null);
    }

    /**
     * Where a minimise flies to — the taskbar button if there is one, the strip itself if there is not.
     *
     * <p><b>A minimise that does not travel is not a minimise.</b> This used to fall through to the close
     * animation whenever there was no button to aim at, and the report was exactly that: "it doesn't move
     * towards the taskbar, it just fades out". GNOME hits the same case — a window with no icon geometry —
     * and does not give up on the movement either: it aims at a corner of the monitor at zero scale, so
     * the window still goes SOMEWHERE. The whole information content of the animation is where it went.</p>
     *
     * <p>Ours aims at the middle of the taskbar's bottom edge, because the strip is centred rather than
     * cornered. Null only when there is no desktop to measure at all, at which point a plain fade really
     * is all that is left.</p>
     */
    @Nullable
    private Transform towardTaskbar() {
        UIElement entry = taskbarEntry();
        Transform viaEntry = entry == null ? null : toward(entry);
        // FALLS THROUGH, rather than returning whatever `toward` answered. An entry can EXIST and still
        // have no box -- the strip hidden, or the button laid out on a later frame than the press -- and
        // returning its null went all the way back to the plain close animation. Reported as "it just
        // fades in place", which is exactly what a close looks like when you were expecting a minimise.
        if (viaEntry != null) return viaEntry;

        Desktop desktop = frame.desktop();
        if (desktop == null) return null;
        Box area = desktop.windowLayer().box();
        if (area == null || area.width() <= 0f || area.height() <= 0f) return null;
        // THE REMEMBERED BOX, not the live one -- a restore asks this a frame before its reattached
        // node has been laid out. @see WindowFrame#boxX()
        if (frame.boxWidth() <= 0f || frame.boxHeight() <= 0f) return null;
        // THE WORK AREA'S OWN TOP-LEFT IS (0,0) IN ITS OWN SPACE, so its origin is not in this at all.
        // The old accessor was absolute and had to be subtracted back off; `Box.x()` is the offset from
        // the HOST, and a frame is a child of this layer, so both terms are already in one space.
        // @see plan/engine-port.md 6.4
        return Transform.of(
                Transform.Op.translate(
                        LengthPercent.px((area.width() / 2f - frame.boxX()) * MINIMIZE_REACH),
                        LengthPercent.px((area.height() - frame.boxY()) * MINIMIZE_REACH)),
                Transform.Op.scale(reach(MINIMIZE_FALLBACK_SCALE), reach(MINIMIZE_FALLBACK_SCALE)));
    }

    /**
     * The transform that lays this window over {@code target}'s box — a translate and a scale.
     *
     * <p><b>The target is CONVERTED into the frame's own space, and this used to say they were
     * already comparable.</b> They were: the old accessor accumulated through every ancestor, so a
     * taskbar entry's origin and a window's origin were both absolute. {@code Box.x()} is the offset
     * from the HOST's border-box origin, and an entry lives in the strip while a frame lives in the
     * work area — so the raw subtraction is now two different spaces, and wrong by however far along
     * the desktop the strip happens to sit. {@link Box#originIn} carries the intervening transforms
     * and scrolls too, which a subtraction never did. @see plan/engine-port.md 6.4</p>
     *
     * <p>Composed translate-then-scale, read against the top-left corner, which
     * {@link WindowAnimation} pins for the animation's whole life.</p>
     */
    @Nullable
    private Transform toward(@Nullable UIElement target) {
        if (target == null) return null;
        Box to = target.box();
        UIElement area = frame.parentElement();
        Box space = area == null ? null : area.box();
        if (to == null || space == null) return null;
        // THE REMEMBERED BOX. @see WindowFrame#boxX()
        float selfW = frame.boxWidth();
        float selfH = frame.boxHeight();
        if (selfW <= 0f || selfH <= 0f) return null;
        if (to.width() <= 0f || to.height() <= 0f) return null;
        Vector2f origin = Box.originIn(to, space);
        return Transform.of(
                Transform.Op.translate(
                        LengthPercent.px((origin.x - frame.boxX()) * MINIMIZE_REACH),
                        LengthPercent.px((origin.y - frame.boxY()) * MINIMIZE_REACH)),
                Transform.Op.scale(reach(to.width() / selfW), reach(to.height() / selfH)));
    }

    /** A scale partway from 1 to {@code full}, by {@link #MINIMIZE_REACH}. */
    private static float reach(float full) {
        return 1f + (full - 1f) * MINIMIZE_REACH;
    }

    /**
     * The button this window flies to, or null when there is none to fly to.
     *
     * <h3>A window with no button of its own aims at its OWNER's</h3>
     *
     * <p>Which is the tool-window case, and it is not a fallback so much as the truthful answer. A tool
     * window has no taskbar entry by design ({@code WS_EX_TOOLWINDOW}), and it is minimised only as part
     * of its owner going away — so the place it went is exactly the place the owner went. Flying there
     * says so; the plain shrink-and-fade {@link #playMinimize} would otherwise fall back to says only
     * that it stopped existing.</p>
     *
     * <p>It fixes the return trip in the same stroke, because {@link #playRestore} reads this too: the
     * panels grow back out of the same button the window does.</p>
     *
     * <p>Still null for a window that has no entry and no owner with one — a policy-hidden window, or a
     * desktop with the strip off. Flying at a button that is not there would send it into a corner for
     * no reason.</p>
     */
    @Nullable
    private UIElement taskbarEntry() {
        Desktop desktop = frame.desktop();
        if (desktop == null) return null;
        Taskbar taskbar = desktop.taskbar();
        if (taskbar == null) return null;
        for (WindowFrame walk = frame; walk != null; walk = walk.ownerWindow()) {
            UIElement entry = taskbar.entryFor(walk);
            if (entry != null) return entry;
        }
        return null;
    }

    // ── Maximise and restore-down ───────────────────────────────────────────────────────────────

    /**
     * Animates a window between two rects by driving its LAYOUT, one frame at a time.
     *
     * <p>The one animation here that is not a transform, and {@link WindowGeometryAnimation} carries the
     * whole argument: a size change reflows the window's content, so a transform would show the
     * destination's layout at the source's geometry — a restore opening on a frame of 3x-magnified text.</p>
     *
     * @return whether an animation started. {@code false} means the caller must apply the final rect
     *         itself, which is what keeps the animations-off path synchronous.
     */
    /**
     * Plays a window SHRINKING while something else owns its position — a drag tearing a maximised
     * window loose.
     *
     * <p>The position is deliberately not animated and {@code geometryAnimating} is deliberately not
     * set, because the pointer owns where the window is for the whole of a drag. An ordinary restore
     * animates all four and blocks {@code applyPosition} for its duration, which is right when it is
     * travelling to a known rect and fatal here: the window flew to its stored position and ignored the
     * cursor, so the gesture had to snap instantly instead. Animating the size alone gives the shrink
     * back without taking the position away.</p>
     */
    public boolean playShrink(float fromWidth, float fromHeight, float toWidth, float toHeight, Runnable settle) {
        if (!enabled) return false;
        if (fromWidth <= 0f || fromHeight <= 0f || toWidth <= 0f || toHeight <= 0f) return false;
        UIDocument window = frame.document();
        if (window == null) return false;

        cancelCurrent();
        WindowGeometryAnimation animation = new WindowGeometryAnimation(frame, this::frameIsLive,
                0f, 0f, fromWidth, fromHeight, 0f, 0f, toWidth, toHeight,
                false, true, SIZE_NANOS, MOVING, () -> {
                    current = null;
                    settle.run();
                });
        current = animation;
        // AFTER LAYOUT, never before it -- which is what stopped a restore flickering.
        //
        // These animations write through `Box.setTransform`/`setOpacity`, and a box exists only after
        // layout has run. `show()` reattaches the frame and starts the animation from an input
        // handler, which `UIDocument.frame` dispatches AFTER this frame's layout -- so the reattached
        // window had no box at all, `write()` dropped its start value on the floor (it returns early
        // on a null box, silently), and the next frame's `every` hook ran BEFORE that frame's layout
        // and so found no box either. The window therefore painted once at its resting geometry
        // before anything moved: reported as "it opens exactly where it was with no animation, then
        // disappears and plays properly", which is a rest frame followed by the real thing.
        //
        // `afterLayout` is the hook for exactly this -- it is documented for anything positioned FROM
        // measured geometry, and `transform-origin` here is resolved against `box.width()`. It runs
        // after layout and before paint, so the first frame a window is back is the first frame of
        // its animation. It may not add a box, and this writes an override on one that exists.
        //
        // OWNED BY THE FRAME, which is the whole of hazard 1 in one line. The old ticker was
        // registered one-way and stopped only by returning false, so an animation whose window had
        // been detached went on running invisibly and completed against nothing. Ownership drops it
        // instead -- and a dropped hook does NOT run its completion, which is the same outcome
        // `cancel()` is documented to want ("a cancelled minimise must not go on to hide the window
        // somebody has just re-shown"). What a drop leaves behind is the ANIMATION-origin slots,
        // which `cancelCurrent()` clears on the next gesture; `show()` and every other entry point
        // here begin with it, so there is no route back on screen that skips the cleanup.
        // BEFORE layout, unlike a transform flight: it writes a rect and reads no geometry, so the frame lays
        // out once with it. After layout, every step laid the window out again, and again for the hover it moved.
        window.scheduler().every(frame, animation);
        return true;
    }

    public boolean playResize(float fromLeft, float fromTop, float fromWidth, float fromHeight,
                       float toLeft, float toTop, float toWidth, float toHeight, Runnable settle) {
        return playResize(fromLeft, fromTop, fromWidth, fromHeight, toLeft, toTop, toWidth, toHeight, null, settle);
    }

    /** As above, the size ending at {@code toSizeOf}'s box as it is each frame. @see WindowGeometryAnimation#followSizeOf */
    public boolean playResize(float fromLeft, float fromTop, float fromWidth, float fromHeight,
                       float toLeft, float toTop, float toWidth, float toHeight, @Nullable UIElement toSizeOf,
                       Runnable settle) {
        if (!enabled) return false;
        if (fromWidth <= 0f || fromHeight <= 0f || toWidth <= 0f || toHeight <= 0f) return false;
        UIDocument window = frame.document();
        if (window == null) return false;

        cancelCurrent();
        // NOT a surface animation: a size change REFLOWS the content, so a photograph of the old layout
        // stretched to the new box is exactly the artefact this driver exists to avoid.
        WindowGeometryAnimation animation = new WindowGeometryAnimation(frame, this::frameIsLive,
                fromLeft, fromTop, fromWidth, fromHeight, toLeft, toTop, toWidth, toHeight,
                true, true, SIZE_NANOS, MOVING, () -> {
                    current = null;
                    settle.run();
                }).followSizeOf(toSizeOf);
        current = animation;
        // BEFORE layout, unlike a transform flight: it writes a rect and reads no geometry, so the frame lays
        // out once with it. After layout, every step laid the window out again, and again for the hover it moved.
        window.scheduler().every(frame, animation);
        return true;
    }

    // ── Driving ─────────────────────────────────────────────────────────────────────────────────

    /**
     * Replaces whatever was running with a new animation, and registers it.
     *
     * <p>Runs {@code then} immediately when the window is not in a tree: there is nothing to draw and
     * nothing to tick, and a continuation that never fired would strand a close forever.</p>
     */
    @Nullable
    private WindowAnimation start(Transform from, Transform to, float fromOpacity, float toOpacity,
                       LengthPercent originX, LengthPercent originY,
                       long durationNanos, CgEasing easing, @Nullable Runnable then) {
        return start(from, to, fromOpacity, toOpacity, originX, originY, durationNanos, easing, durationNanos, easing, then);
    }

    /** As above, the opacity on a clock of its own. */
    @Nullable
    private WindowAnimation start(Transform from, Transform to, float fromOpacity, float toOpacity,
                       LengthPercent originX, LengthPercent originY, long durationNanos, CgEasing easing,
                       long opacityNanos, CgEasing opacityEasing, @Nullable Runnable then) {
        cancelCurrent();
        releaseHeld();
        UIDocument window = frame.document();
        if (window == null) {
            if (then != null) then.run();
            return null;
        }
        // A WINDOW ANIMATES ITS LIVE CONTENTS, NOT A PHOTOGRAPH OF THEM -- measured, not assumed.
        //
        // Drawing a snapshot for the animation's duration is what a real compositor does, and it was
        // tried here to stop a fade re-rendering the whole window every frame. It bought NOTHING: the
        // same minimise measures 49 ticks at a mean 8ms gap either way, because the choppiness it was
        // meant to cure was never the layer FBO -- it was the clock, stamped at construction, advanced
        // on wall time and charged for stalled frames nobody ever saw. With that fixed the live path is
        // exactly as smooth, and the photograph was pure cost: it drew a visibly different window for
        // the length of every gesture, having produced a whitened one, a blank one and an invisible one
        // on the way there.
        //
        // A surface is what moves now (render-graph G7): its picture is drawn at rest, and the flight is its
        // composite's transform and opacity, so a minimise draws the window once.
        WindowAnimation animation = new WindowAnimation(frame, this::frameIsLive,
                from, to, fromOpacity, toOpacity,
                originX, originY, durationNanos, easing, opacityNanos, opacityEasing, () -> {
                    current = null;
                    if (then != null) then.run();
                });
        current = animation;
        window.scheduler().afterLayout(frame, animation);
        return animation;
    }

    /** A window stops being worth writing to once it is destroyed. @see WindowAnimation */
    private boolean frameIsLive() {
        return frame.state() != WindowState.DESTROYED;
    }

    /**
     * Ends whatever is running from outside — for a caller that must not wait for it.
     *
     * <p><b>A timeline's completion is unreachable by waiting</b>, because its clock advances on real
     * rendered time that never elapses across instant frames. Every ending in this class runs through
     * the same {@code cancel()}, so driving that is how a test reaches the teardown at all — which is
     * the standing rule the animation tests were written from.</p>
     */
    public void cancel() {
        cancelCurrent();
    }

    /** Ends whatever was running, so two drivers never write the same thing on alternate frames. */
    private void cancelCurrent() {
        if (current == null) return;
        current.cancel();
        current = null;
    }
}
