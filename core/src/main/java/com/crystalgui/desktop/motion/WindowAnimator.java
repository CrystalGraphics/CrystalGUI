package com.crystalgui.desktop.motion;

import com.crystalgui.core.signal.Connection;
import com.crystalgui.desktop.Desktop;
import com.crystalgui.desktop.taskbar.Taskbar;
import com.crystalgui.desktop.window.WindowFrame;
import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIElement;
import org.joml.Vector2f;

import javax.annotation.Nullable;
import java.util.Arrays;
import java.util.Locale;

/**
 * Plays a window's motions: open, close, minimise and restore, the hand-over's cross-fade, and its rect changing. What
 * each looks like is the desktop's sheet ({@code window:state(opening)} and the rest in {@code desktop/window-motion.css}); this
 * decides which plays, aims a minimise at the window's taskbar button, and handles a gesture interrupting another.
 *
 * <pre>{@code
 * WindowAnimator animator = new WindowAnimator(frame);
 * animator.playOpen();                       // grows in from its centre as it fades in
 * animator.playMinimize(frame::hide);        // flies toward its button, then hides
 * animator.playRestore();                    // mid-minimise, the flight turns back where it is
 * }</pre>
 *
 * <ul>
 *   <li>Each motion is a state the window holds while it plays ({@link UIElement#playState}); its continuation runs
 *       when the sheet's animations end, then the state goes, so a hide detaches the window before it shows at rest.</li>
 *   <li>With {@link #setEnabled} off, every continuation runs at once and nothing plays: off includes the waiting.</li>
 *   <li>A new motion stops the running one without its continuation.</li>
 * </ul>
 */
public final class WindowAnimator {

    /** The states it plays, which {@code desktop/window-motion.css} animates. */
    public static final String OPENING = "opening", CLOSING = "closing", LEAVING = "leaving", MINIMISING = "minimising",
            RESTORING = "restoring", FADING_OUT = "fading-out";

    /** How far toward the button a minimise travels before it is gone: Windows' does not dock, it fades heading there. */
    private static final float MINIMIZE_REACH = 0.55f;
    /** How small a minimise ends up when there is no taskbar button to aim at. @see #aimAtTaskbar */
    private static final float MINIMIZE_FALLBACK_SCALE = 0.02f;

    /**
     * Whether window animations play at all. @see Desktop#setAnimationsEnabled
     * <p>When off, every {@code play*} below writes nothing and runs its continuation synchronously, so a caller never
     * waits a frame for a window that, as far as anyone can see, is not animating.</p>
     */
    private static volatile boolean enabled = true;

    public static void setEnabled(boolean value) {
        enabled = value;
    }

    public static boolean isEnabled() {
        return enabled;
    }

    private final WindowFrame frame;

    /** The motion playing, its state and what follows it; null between motions. */
    @Nullable
    private Connection playing;
    @Nullable
    private String state;
    @Nullable
    private Runnable then;
    /** Whether {@link #playing} is still before its end. */
    private boolean flying;
    /** Whether it stays at its end once over: a window leaving with the desktop, until {@link #releaseLeave}. */
    private boolean holding;

    public WindowAnimator(WindowFrame frame) {
        this.frame = frame;
    }

    /** Whether an animation is playing on this window right now. */
    public boolean isPlaying() {
        return flying || shrinking != null || reshaping != null && !reshaping.isOver();
    }

    // ── Open and close ──────────────────────────────────────────────────────────────────────────

    /** The window arrives: grows into place from its own centre as it fades in, Fluent's entrance. */
    public void playOpen() {
        play(OPENING, null, false);
    }

    /** The window fades out where it stands, over whatever is beneath it, then {@code then}: a starting window handing over. */
    public void playFadeOut(Runnable then) {
        play(FADING_OUT, then, false);
    }

    /**
     * The window leaves, shrinking as it fades, then {@code then}: the real hide or destroy, which must wait, since a
     * detached window paints nothing and one torn down on the press would animate an empty screen.
     */
    public void playClose(Runnable then) {
        play(CLOSING, then, false);
    }

    /**
     * The window goes with the desktop closing: its close, played while it stays open, then {@code then}. It stays gone
     * until {@link #releaseLeave} or its next motion, so the frames before the screen closes do not show it.
     */
    public void playLeave(Runnable then) {
        play(LEAVING, then, true);
    }

    /** Back at rest after {@link #playLeave}, at once: the desktop opened again before anything else played. */
    public void releaseLeave() {
        if (holding) cancelCurrent();
    }

    // ── Minimise and restore ────────────────────────────────────────────────────────────────────

    /**
     * The window flies toward its taskbar button and fades, then {@code then}: a minimise says where the window went,
     * which a fade alone does not. With nothing to measure it closes instead.
     */
    public void playMinimize(Runnable then) {
        if (!enabled || !aimAtTaskbar()) {
            playClose(then);
            return;
        }
        play(MINIMISING, then, false);
    }

    /**
     * The window grows back out of its taskbar button. Mid-minimise, the flight turns back from where it is, as an
     * interrupted gesture does on every desktop, rather than starting again from the button.
     */
    public void playRestore() {
        if (flying && MINIMISING.equals(state)) {
            then = null;
            for (Animation each : frame.getAnimations()) {
                if (each.animationName() != null) each.reverse();
            }
            return;
        }
        if (!enabled || !aimAtTaskbar()) {
            playOpen();
            return;
        }
        play(RESTORING, null, false);
    }

    /**
     * Writes where a minimise flies to as {@code --window-minimise-x}, {@code -y}, {@code -sx} and {@code -sy}: the
     * translate and scale that lay the window {@link #MINIMIZE_REACH} of the way over its taskbar button, or toward the
     * middle of the taskbar's edge when it has none, as GNOME aims a window with no icon geometry. False with nothing to
     * measure: no desktop, or a window never laid out.
     */
    private boolean aimAtTaskbar() {
        // The remembered box: a restore asks this a frame before its reattached node is laid out. @see WindowFrame#boxX()
        float selfW = frame.boxWidth(), selfH = frame.boxHeight();
        if (selfW <= 0f || selfH <= 0f) return false;
        UIElement area = frame.parentElement();
        Box space = area == null ? null : area.box();
        UIElement entry = taskbarEntry();
        Box to = entry == null ? null : entry.box();
        // An entry with no box yet (the strip hidden, or laid out later than the press) falls through to the strip
        if (to != null && space != null && to.width() > 0f && to.height() > 0f) {
            // Into the frame's own space: an entry lives in the strip, a frame in the work area
            Vector2f origin = Box.originIn(to, space);
            aim(origin.x - frame.boxX(), origin.y - frame.boxY(), to.width() / selfW, to.height() / selfH);
            return true;
        }
        Desktop desktop = frame.desktop();
        Box layer = desktop == null ? null : desktop.windowLayer().box();
        if (layer == null || layer.width() <= 0f || layer.height() <= 0f) return false;
        aim(layer.width() / 2f - frame.boxX(), layer.height() - frame.boxY(), MINIMIZE_FALLBACK_SCALE, MINIMIZE_FALLBACK_SCALE);
        return true;
    }

    private void aim(float dx, float dy, float sx, float sy) {
        frame.setVariable("--window-minimise-x", px(dx * MINIMIZE_REACH));
        frame.setVariable("--window-minimise-y", px(dy * MINIMIZE_REACH));
        frame.setVariable("--window-minimise-sx", number(1f + (sx - 1f) * MINIMIZE_REACH));
        frame.setVariable("--window-minimise-sy", number(1f + (sy - 1f) * MINIMIZE_REACH));
    }

    private static String px(float value) {
        return String.format(Locale.ROOT, "%.3fpx", value);
    }

    private static String number(float value) {
        return String.format(Locale.ROOT, "%.5f", value);
    }

    /**
     * The button this window flies to: its own, else its owner's (a tool window has no entry and goes where its owner
     * goes), else null.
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

    /** A rect being taken through a view transition, while it plays. @see #playResize */
    @Nullable
    private WindowGeometryTransition.Handle reshaping;
    /** A size shrinking under a drag, while it plays. @see #playShrink */
    @Nullable
    private Animation shrinking;

    /**
     * Plays a window SHRINKING while a drag owns its position: tearing a maximised window loose.
     *
     * <pre>{@code
     * if (!animator.playShrink(w, h, restoreW, restoreH, this::applyRestoredSize)) applyRestoredSize();
     * }</pre>
     *
     * <p>Its size animates and its position does not: the pointer places it every frame, which a transition between
     * two fixed rects would fight. {@code settle} writes the resting size at once, and the animation plays over it.</p>
     *
     * @return false when it cannot play; the caller writes the size itself then
     */
    public boolean playShrink(float fromWidth, float fromHeight, float toWidth, float toHeight, Runnable settle) {
        if (!enabled) return false;
        if (fromWidth <= 0f || fromHeight <= 0f || toWidth <= 0f || toHeight <= 0f) return false;
        if (frame.document() == null) return false;
        cancelCurrent();
        settle.run();
        Animation started = frame.animate(Arrays.asList(
                        Keyframe.at(0).set("width", fromWidth + "px").set("height", fromHeight + "px"),
                        Keyframe.at(1).set("width", toWidth + "px").set("height", toHeight + "px")),
                reshapeTiming());
        shrinking = started;
        started.finished().thenRun(() -> {
            if (shrinking == started) shrinking = null;
        });
        return true;
    }

    /** As {@code desktop/window-motion.css} times a maximise, whose undoing this is. */
    private EffectTiming reshapeTiming() {
        EffectTiming curve = EffectTiming.of(frame, "--window-maximise-easing", "cubic-bezier(0.25, 0.46, 0.45, 0.94)");
        return EffectTiming.of(frame, "--window-maximise-time", "250ms").easing(curve.easing());
    }

    /**
     * Plays a window taking a new rect (maximise, restore, a snap): {@code settle} writes the rect, and a view transition
     * on the window's layer moves its picture there, so its contents are laid out once, at the end. @see
     * WindowGeometryTransition
     *
     * <pre>{@code
     * if (!animator.playResize(this::applyMaximizedRect)) applyMaximizedRect();
     * }</pre>
     *
     * @return false when it cannot play; the caller writes the rect itself then, which keeps animations-off synchronous
     */
    public boolean playResize(Runnable settle) {
        if (!enabled) return false;
        cancelCurrent();
        reshaping = WindowGeometryTransition.play(frame, settle, frame::isContentDrawn);
        return reshaping != null;
    }

    /** As {@link #playResize}, over the desktop: the window going above the taskbar, or back under it. */
    public boolean playOverDesktop(Runnable settle) {
        if (!enabled) return false;
        cancelCurrent();
        reshaping = WindowGeometryTransition.playOverDocument(frame, settle, frame::isContentDrawn);
        return reshaping != null;
    }

    // ── Driving ─────────────────────────────────────────────────────────────────────────────────

    /** Plays {@code motion}, stopping what was playing; {@code then} runs at its end, at once when nothing can play. */
    private void play(String motion, @Nullable Runnable then, boolean holds) {
        cancelCurrent();
        if (!enabled || frame.document() == null) {
            if (then != null) then.run();
            return;
        }
        this.state = motion;
        this.then = then;
        this.holding = holds;
        flying = true;
        playing = frame.playState(motion, this::landed);
    }

    /** Its end: what follows first, so a hide detaches the window before it shows at rest; then the state goes. */
    private void landed() {
        Connection landing = playing;
        Runnable follow = then;
        then = null;
        flying = false;
        if (follow != null) follow.run();
        // A motion started by what followed has taken over already
        if (holding || playing != landing) return;
        playing = null;
        state = null;
        if (landing != null) landing.disconnect();
    }

    /** Ends whatever is running from outside, leaving nothing behind and running no continuation. */
    public void cancel() {
        cancelCurrent();
    }

    /** Ends whatever was running, so two motions never write the same thing. */
    private void cancelCurrent() {
        if (reshaping != null) reshaping.cancel();
        reshaping = null;
        Animation was = shrinking;
        shrinking = null;
        if (was != null) was.cancel();
        Connection stopping = playing;
        playing = null;
        state = null;
        then = null;
        flying = false;
        holding = false;
        if (stopping != null) stopping.disconnect();
    }
}
