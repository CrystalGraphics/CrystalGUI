package com.crystalgui.widget.composite;

import java.util.Locale;

/**
 * How well a name answers what was typed, for a list that puts the best match first.
 *
 * <pre>{@code
 * NameMatch.rank("Frame Profiler", "fra");      // 0: it starts with it
 * NameMatch.rank("Frame Profiler", "prof");     // 1: a later word does
 * NameMatch.rank("Frame Profiler", "filer");    // 2: it is in there
 * NameMatch.rank("Frame Profiler", "xyz");      // NameMatch.NONE
 * }</pre>
 */
public final class NameMatch {

    public static final int NONE = 3;

    /** Lowest best, ignoring case. Everything matches nothing typed. */
    public static int rank(String name, String typed) {
        String in = name.toLowerCase(Locale.ROOT), query = typed.toLowerCase(Locale.ROOT);
        if (in.startsWith(query)) return 0;
        if (in.contains(" " + query)) return 1;
        return in.contains(query) ? 2 : NONE;
    }

    private NameMatch() {
    }
}
