package com.crystalgui.application;

import com.crystalgui.ui.dom.UIElement;

import javax.annotation.Nullable;

/**
 * Where one running application shows: a window on the desktop, the whole game window, or pinned over the game. The
 * runtime and an application name this, never the host's own types, so an application is written once for all three.
 *
 * <pre>{@code
 * ApplicationFrame frame = runtime.host().frameOf(app);    // where it shows now
 * if (frame.presentation() == Presentation.SCREEN) ...
 * frame.activate();                                        // shown, raised, focused
 * }</pre>
 *
 * <p>What every host gives the content, whichever it is: the content's portal, a popup layer, toasts, the loading and
 * fault views, the chrome slot ({@code WindowChrome}: a window's caption, a screen's top edge), the size classes on the
 * application's root ({@code .in-window}, {@code .in-screen}, {@code .in-hud}, and {@code .compact} below the kind's
 * {@code compactBelow}), and the host's gestures (a window's minimise and X, a screen's close).</p>
 *
 * <ul>
 *   <li>Closing the frame quits the application; switching it to another presentation does not.</li>
 *   <li>Every call is on the host's thread.</li>
 * </ul>
 */
public interface ApplicationFrame {

    /** Which host this is. */
    Presentation presentation();

    /** Brings it forward: shown if hidden, raised if behind, focused either way. */
    void activate();

    /** Ends it, as its own close gesture does; the application quits with it. */
    void close();

    /** Puts it away, kept: a window minimised, a screen closed without destroying it, a HUD toggled off. */
    void hide();

    /**
     * Lays the loading view over its content, or takes it off: shown while a state its kind holds has not arrived. The
     * kind's own view ({@code ApplicationKind.Builder.loadingView}), else the host's. A HUD shows none.
     */
    void showLoading(boolean loading);

    /** Says what the application is doing on its loading view, and how far it is or NaN; nothing while none shows. */
    default void loading(String doing, float progress) {
    }

    /**
     * Puts this frame in the theme {@code id}, null for the player's, with the content that is in the frame's own
     * document. Content in a document of its own has its theme there.
     */
    default void setTheme(@Nullable String id) {
    }

    /** Replaces what it shows with the fault view for {@code report}, which the player closes. */
    void showFault(FaultReport report);

    /** Whether it has been closed. */
    /**
     * Gives the application up to another frame: this one goes, and the application neither quits nor hears it was
     * hidden. The frame is not used again.
     */
    void leave();

    boolean isClosed();

    /**
     * What in its content spills past the space this frame gives it, so it scrolls; null when nothing does. On the
     * application's thread.
     */
    @Nullable
    UIElement overflowing();
}
