package com.crystalgui.desktop.motion;

import com.crystalgui.ui.service.FrameScheduler;

/**
 * One running window flight ({@link WindowAnimation}: open, close, minimise), as {@link WindowAnimator} holds it: it
 * ticks, disconnecting itself when it ends, and whatever gesture interrupts it cancels it. A window changing its rect
 * is a {@link WindowGeometryTransition} instead.
 */
public interface WindowMotion extends FrameScheduler.StoppingHook {

    /** Ends this animation early, without running its completion callback. */
    void cancel();
}
