package com.crystalgui.gauntlet.studio;

import com.crystalgraphics.render.CgFrameClock;
import com.crystalgui.style.transition.TransitionEngine;

/**
 * The studio's time, which every document, transition and shader reads: it follows the wall, stands still, or moves by
 * an exact amount.
 *
 * <pre>{@code
 * StudioClock clock = new StudioClock();   // from here only the studio sets the time
 * clock.forward(3.0);                      // three seconds, QUICK a frame: transitions finish in a moment
 * clock.hold();                            // still: two frames differ only by what was still loading
 * clock.step(1.0 / 30.0);                  // one frame of a clip
 * }</pre>
 *
 * <ul>
 *   <li>{@link #frame} once a host frame, before anything else the studio does that frame.</li>
 *   <li>{@link CgFrameClock#set} lasts for the process, so this keeps setting it until the game quits.</li>
 * </ul>
 */
final class StudioClock {

    /** The longest step a document takes in one frame ({@code CgUiViewport.MAX_FRAME_SECONDS}). */
    static final double QUICK = 0.25;

    private double now = CgFrameClock.seconds();
    private boolean held;
    private double owed;

    StudioClock() {
        TransitionEngine.timeSource(() -> (long) (CgFrameClock.seconds() * 1e9));
    }

    /** Follows the wall. */
    void run() {
        held = false;
        owed = 0;
    }

    /** Stands still until told otherwise. */
    void hold() {
        held = true;
        owed = 0;
    }

    /** Stands still after moving {@code seconds} on, {@link #QUICK} a frame. */
    void forward(double seconds) {
        held = true;
        owed += seconds;
    }

    /** Stands still after moving exactly {@code seconds} on: in the next frame, or {@link #QUICK} a frame if it's longer. */
    void step(double seconds) {
        hold();
        owed = seconds;
    }

    /** Whether it stands still with nothing left to move. */
    boolean still() {
        return held && owed <= 0;
    }

    /** The next frame's time: {@code wall} is how long the last one took. */
    void frame(double wall) {
        if (!held) {
            now += wall;
        } else if (owed > 0) {
            double by = Math.min(owed, QUICK);
            owed -= by;
            now += by;
        }
        CgFrameClock.set(now);
    }
}
