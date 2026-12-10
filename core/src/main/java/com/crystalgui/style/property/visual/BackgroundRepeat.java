package com.crystalgui.style.property.visual;

import java.util.Locale;

/**
 * CSS {@code background-repeat} and {@code mask-repeat}: whether an image smaller than the area is drawn again across it.
 *
 * <pre>
 *   background-repeat: repeat;      both ways, the initial
 *   background-repeat: repeat-x;    across only
 *   background-repeat: no-repeat;   once
 *   background-repeat: round;       both ways, resized so a whole number fits
 *   background-repeat: space;       both ways, whole copies with the gaps shared out between them
 * </pre>
 */
public enum BackgroundRepeat {
    REPEAT, REPEAT_X, REPEAT_Y, NO_REPEAT, ROUND, SPACE;

    /** CSS's two-word forms, across then down, as the one word they are; anything else as written. */
    public static String oneWord(String raw) {
        String[] words = raw.trim().toLowerCase(Locale.ROOT).split("\\s+");
        if (words.length != 2) return raw;
        if (words[0].equals(words[1])) return words[0];
        if (words[0].equals("repeat") && words[1].equals("no-repeat")) return "repeat-x";
        if (words[0].equals("no-repeat") && words[1].equals("repeat")) return "repeat-y";
        return raw;
    }

    public boolean across() {
        return this == REPEAT || this == REPEAT_X || this == ROUND || this == SPACE;
    }

    public boolean down() {
        return this == REPEAT || this == REPEAT_Y || this == ROUND || this == SPACE;
    }
}
