package com.crystalgui.ui;

import com.crystalgraphics.media.audio.CgSounds;
import com.crystalgraphics.platform.CgSystemSounds;
import com.crystalgui.ui.dom.UIElement;

/**
 * The sound a theme variable names, so a sheet chooses what an action sounds like.
 *
 * <pre>{@code
 * ThemeSounds.play(frame, "--window-pin-sound");
 * }</pre>
 * <pre>{@code
 * :root { --window-pin-sound: system-pin, "mymod:sounds/pin.ogg"; }   // the system's, else yours
 * :root { --window-pin-sound: "mymod:sounds/pin.ogg"; }               // yours everywhere
 * :root { --window-pin-sound: none; }
 * }</pre>
 *
 * <ul>
 *   <li>The system's names are {@code system-alert}, {@code system-pin} and {@code system-unpin}.</li>
 *   <li>A list is tried in order; only {@code system-pin} and {@code system-unpin} can have nothing to play.</li>
 *   <li>Silent where the variable is not set.</li>
 * </ul>
 */
public final class ThemeSounds {

    private ThemeSounds() {
    }

    /** Plays what {@code variable} names where {@code at} is. */
    public static void play(UIElement at, String variable) {
        String value = at.variable(variable);
        if (value == null) return;
        for (String named : value.split(",")) {
            if (played(unquoted(named.trim()))) return;
        }
    }

    private static boolean played(String named) {
        switch (named) {
            case "system-pin" -> {
                return CgSystemSounds.pin(true);
            }
            case "system-unpin" -> {
                return CgSystemSounds.pin(false);
            }
            case "system-alert" -> CgSystemSounds.alert();
            case "none", "" -> { }
            default -> CgSounds.play2D(named);
        }
        return true;
    }

    private static String unquoted(String named) {
        boolean quoted = named.length() > 1 && (named.charAt(0) == '"' || named.charAt(0) == '\'');
        return quoted ? named.substring(1, named.length() - 1) : named;
    }
}
