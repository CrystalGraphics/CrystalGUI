package com.crystalgui.ui;

import javax.annotation.Nullable;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgraphics.world.placement.CgPlacement;
import com.crystalgraphics.media.audio.sound.CgSoundClass;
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

    /* Where a document with no place of its own sounds from: a desktop hung on a wall */
    private static volatile CgPlacement unplaced;

    private ThemeSounds() {
    }

    /** Where documents with no place of their own sound from; null, as it starts, for in the player's ears. */
    public static void unplacedAt(@Nullable CgPlacement at) {
        unplaced = at;
    }

    /**
     * A widget's sound by id: in the player's ears on a screen, from the panel for one in the world.
     *
     * <pre>{@code
     * ThemeSounds.sound(this, "button_click");
     * }</pre>
     */
    public static void sound(UIElement at, String id) {
        UIDocument document = at.document();
        CgPlacement from = document == null ? null : document.soundsAt();
        if (from == null) from = unplaced;
        if (from == null) CgSounds.play2D(id);
        else CgSounds.playAt(id, CgSoundClass.UI, from.x(), from.y(), from.z(), 1f, 1f);
    }

    /** Plays what {@code variable} names where {@code at} is. */
    public static void play(UIElement at, String variable) {
        String value = at.variable(variable);
        if (value == null) return;
        for (String named : value.split(",")) {
            if (played(at, unquoted(named.trim()))) return;
        }
    }

    private static boolean played(UIElement at, String named) {
        switch (named) {
            case "system-pin" -> {
                return CgSystemSounds.pin(true);
            }
            case "system-unpin" -> {
                return CgSystemSounds.pin(false);
            }
            case "system-alert" -> CgSystemSounds.alert();
            case "none", "" -> { }
            default -> sound(at, named);
        }
        return true;
    }

    private static String unquoted(String named) {
        boolean quoted = named.length() > 1 && (named.charAt(0) == '"' || named.charAt(0) == '\'');
        return quoted ? named.substring(1, named.length() - 1) : named;
    }
}
