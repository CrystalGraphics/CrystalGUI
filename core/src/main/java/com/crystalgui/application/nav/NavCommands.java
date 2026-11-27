package com.crystalgui.application.nav;

import com.crystalgui.core.command.Command;
import com.crystalgui.core.command.Commands;

/**
 * Back and Forward as commands, so their keys are the keymap's: rebound there, they move with the binding.
 *
 * <pre>{@code
 * Commands.process().run(NavCommands.BACK);      // as Escape, Alt+Left and mouse 4 do
 * }</pre>
 *
 * <ul>
 *   <li>Each moves the innermost navigator over the focus that can move, outward.</li>
 *   <li>Enabled only when one can: at a root with no dialog, Escape falls through to the host, and a screen closes.</li>
 *   <li>Escape goes back and never forward; Backspace never navigates.</li>
 * </ul>
 */
public final class NavCommands {

    public static final String BACK = "nav.back";
    public static final String FORWARD = "nav.forward";

    private static volatile boolean registered;

    private NavCommands() {
    }

    /** Idempotent: the navigator registers them as it is first made. */
    public static void register() {
        if (registered) return;
        synchronized (NavCommands.class) {
            if (registered) return;
            registered = true;
            Commands registry = Commands.process();
            registry.register(Command.of(BACK, "Back")
                    .binding("Alt+Left", "Escape")
                    .enabledWhereData(data -> {
                        Navigator nav = data.get(Navigator.DATA_KEY);
                        return nav != null && nav.anyCanGoBack();
                    })
                    .runWithData(data -> {
                        Navigator nav = data.get(Navigator.DATA_KEY);
                        if (nav != null) nav.innermostBack();
                    }));
            registry.register(Command.of(FORWARD, "Forward")
                    .binding("Alt+Right")
                    .enabledWhereData(data -> {
                        Navigator nav = data.get(Navigator.DATA_KEY);
                        return nav != null && nav.anyCanGoForward();
                    })
                    .runWithData(data -> {
                        Navigator nav = data.get(Navigator.DATA_KEY);
                        if (nav != null) nav.innermostForward();
                    }));
        }
    }
}
