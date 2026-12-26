package com.crystalgui.style.sheet;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Every face the parsed stylesheets declare with {@code @font-face}, by family. A family declared here is one
 * {@code font-family} can name in any document, as an installed font can: name a mod's families so they cannot clash.
 *
 * <pre>{@code
 * StyleSheet.parse("@font-face { font-family: Runes; src: url(\"mymod:ui/fonts/Runes.ttf\"); }", "mymod:runes");
 * FontFaces.family("runes");        // the one face, whatever the case of the name
 * }</pre>
 *
 * <ul>
 *   <li>A stylesheet parsed again under the same name replaces its faces, so a reload drops the old ones. An unnamed
 *       sheet's faces stay for the run.</li>
 *   <li>{@link #version()} moves on every change; {@code FontFamilyCache} empties its caches when it does.</li>
 *   <li><b>Threads:</b> any; every method takes the class's lock.</li>
 * </ul>
 */
public final class FontFaces {

    // Threads: guarded by FontFaces.class
    private static final Map<Object, List<FontFaceRule>> BY_SHEET = new LinkedHashMap<>();
    private static volatile int version;

    private FontFaces() {
    }

    /** Puts {@code faces} in place of whatever the sheet {@code key} declared before; none removes them. */
    static synchronized void declare(Object key, List<FontFaceRule> faces) {
        List<FontFaceRule> before = faces.isEmpty() ? BY_SHEET.remove(key) : BY_SHEET.put(key, List.copyOf(faces));
        // The same faces again keep what was loaded for them
        if (!faces.equals(before == null ? List.of() : before)) version++;
    }

    /** Every face of {@code family}, in the order declared; empty when no sheet declares it. Case-insensitive. */
    public static synchronized List<FontFaceRule> family(String family) {
        String wanted = family.toLowerCase(Locale.ROOT);
        List<FontFaceRule> out = null;
        for (List<FontFaceRule> sheet : BY_SHEET.values()) {
            for (FontFaceRule face : sheet) {
                if (face.family().toLowerCase(Locale.ROOT).equals(wanted)) {
                    if (out == null) out = new ArrayList<>();
                    out.add(face);
                }
            }
        }
        return out == null ? List.of() : out;
    }

    /** Changes whenever a family's faces do. */
    public static int version() {
        return version;
    }
}
