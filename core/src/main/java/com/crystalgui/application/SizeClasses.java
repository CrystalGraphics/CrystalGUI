package com.crystalgui.application;

import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIElement;

/**
 * The classes a host sets on an application's root so one sheet lays it out for where it shows: {@code .in-window},
 * {@code .in-screen} or {@code .in-hud} (a panel in the world and a framed game screen are {@code .in-window} too, since
 * they wear the window's frame), and {@code .compact} while its client box is narrower than the kind's
 * {@code compactBelow}.
 *
 * <pre>{@code
 * .trader { flex-direction: row; }
 * .trader.compact { flex-direction: column; }         // a narrow window, or a small game window
 * .trader.in-screen { background: none; }
 * }</pre>
 *
 * <ul>
 *   <li>The client box is an input to layout, so the class lands in the frame of the resize: the after-layout pass
 *       restyles and lays out once more, never in a loop.</li>
 *   <li>Called on the application's document thread.</li>
 * </ul>
 */
public final class SizeClasses {

    public static final String IN_WINDOW = "in-window";
    public static final String IN_SCREEN = "in-screen";
    public static final String IN_HUD = "in-hud";
    public static final String IN_WORLD = "in-world";
    public static final String COMPACT = "compact";

    private SizeClasses() {
    }

    /** Puts {@code root}'s classes for {@code presentation}, and keeps {@code .compact} with its client box. */
    public static void follow(UIElement root, Presentation presentation, boolean framed, float compactBelow) {
        root.toggleClass(IN_WINDOW, framed || presentation == Presentation.WINDOW || presentation == Presentation.WORLD);
        root.toggleClass(IN_SCREEN, presentation == Presentation.SCREEN);
        root.toggleClass(IN_HUD, presentation == Presentation.HUD);
        root.toggleClass(IN_WORLD, presentation == Presentation.WORLD);
        if (compactBelow <= 0f || root.document() == null) return;
        root.document().scheduler().afterLayout(root, delta -> {
            UIElement client = root.parentElement();
            Box box = client == null ? null : client.box();
            if (box != null) root.toggleClass(COMPACT, box.width() < compactBelow);
        });
    }
}
