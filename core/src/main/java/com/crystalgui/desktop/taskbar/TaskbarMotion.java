package com.crystalgui.desktop.taskbar;

import com.crystalgui.core.signal.Connection;
import com.crystalgui.desktop.motion.WindowAnimator;
import com.crystalgui.ui.dom.UIElement;

import java.util.ArrayList;
import java.util.List;

/**
 * The bar coming on screen and leaving it. In: it slides up out of the screen's edge, the light along its top draws out
 * from the middle, and its buttons rise into it one after another, each popping a little past its size. Out: it slides
 * back down. Both slides are the auto-hide's.
 * What each looks like is the sheet's ({@code taskbar:state(entering)} and {@code :state(leaving-screen)} in
 * {@code desktop/taskbar.css}); this marks the buttons and their order on the way in.
 *
 * <pre>{@code
 * TaskbarMotion in = TaskbarMotion.enter(bar, buttons);                    // the start button first, then the entries
 * TaskbarMotion out = TaskbarMotion.leave(bar, false, () -> hide(bar));  // hide once off screen
 * in.stop();                                                               // everything back at rest, at once
 * }</pre>
 *
 * <ul>
 *   <li>Plays nothing with window animations off; {@code leave}'s {@code done} then runs at once.</li>
 *   <li>A stopped leave never runs its {@code done}: whoever stops it decides where the bar ends up.</li>
 *   <li>A leave that {@code holds} stays off screen once over, until stopped.</li>
 * </ul>
 */
final class TaskbarMotion {

    /** The bar's states while it plays. */
    static final String ENTERING = "entering", LEAVING = "leaving-screen", REVEALING = "revealing";

    private final List<UIElement> buttons;
    private Connection playing = Connection.DISCONNECTED;

    private TaskbarMotion(List<? extends UIElement> buttons) {
        this.buttons = new ArrayList<>(buttons);
    }

    /** {@code bar} slides in, its top light draws out from the middle, and {@code buttons} rise into it in their order. */
    static TaskbarMotion enter(UIElement bar, List<? extends UIElement> buttons) {
        return rise(bar, ENTERING, buttons);
    }

    /** As {@link #enter} for a bar already sliding back by itself: only its light and its buttons play. */
    static TaskbarMotion reveal(UIElement bar, List<? extends UIElement> buttons) {
        return rise(bar, REVEALING, buttons);
    }

    private static TaskbarMotion rise(UIElement bar, String state, List<? extends UIElement> buttons) {
        TaskbarMotion motion = new TaskbarMotion(buttons);
        if (!WindowAnimator.isEnabled()) return motion;
        for (int i = 0; i < motion.buttons.size(); i++) motion.mark(motion.buttons.get(i), "--taskbar-rise-index", i);
        // At rest once in: nothing to hold
        motion.playing = bar.playState(state, motion::stop);
        return motion;
    }

    /** {@code bar} slides down out of sight, then {@code done}; with {@code holds}, it stays there until stopped. */
    static TaskbarMotion leave(UIElement bar, boolean holds, Runnable done) {
        TaskbarMotion motion = new TaskbarMotion(List.of());
        if (!WindowAnimator.isEnabled()) {
            done.run();
            return motion;
        }
        motion.playing = bar.playState(LEAVING, () -> {
            done.run();
            if (!holds) motion.stop();
        });
        return motion;
    }

    /** A button that moves with the bar: a picture of its own while it does, and its place in the order. */
    private void mark(UIElement button, String index, int at) {
        button.setState(Taskbar.RISING_STATE, true);
        button.setVariable(index, String.valueOf(at));
    }

    /** Ends it now, everything at rest. */
    void stop() {
        playing.disconnect();
        playing = Connection.DISCONNECTED;
        for (UIElement button : buttons) button.setState(Taskbar.RISING_STATE, false);
        buttons.clear();
    }
}
