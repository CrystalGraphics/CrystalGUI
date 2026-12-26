package com.crystalgui.style.sheet;

import java.util.Set;
import java.util.TreeSet;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Every face the parsed stylesheets declare with {@code @font-face}, by family. A family belongs to the documents its
 * sheet is added to; a sheet added to none declares it for every document ({@link PageDeclarations}).
 *
 * <pre>{@code
 * StyleSheet.parse("@font-face { font-family: Runes; src: url(\"mymod:ui/fonts/Runes.ttf\"); }", "mymod:runes");
 * FontFaces.family("runes");        // the one face, whatever the case of the name
 * }</pre>
 *
 * <ul>
 *   <li>A stylesheet parsed again under the same name replaces its faces, so a reload drops the old ones. An unnamed
 *       sheet's faces stay for the run.</li>
 *   <li>{@link #version()} moves on every change. {@link #replaced()} moves when faces already declared change, and
 *       {@code FontFamilyCache} empties its caches then.</li>
 *   <li><b>Threads:</b> any; every method takes the class's lock.</li>
 * </ul>
 */
public final class FontFaces {

    // Threads: guarded by FontFaces.class
    private static final Map<Object, List<FontFaceRule>> BY_SHEET = new LinkedHashMap<>();
    private static volatile int version, replaced;
    // Threads: replaced whole under the class's lock, read by any
    private static volatile Set<String> families = Set.of();

    private FontFaces() {
    }

    /** Puts {@code faces} in place of whatever the sheet {@code key} declared before; none removes them. */
    static synchronized void declare(Object key, List<FontFaceRule> faces) {
        List<FontFaceRule> before = faces.isEmpty() ? BY_SHEET.remove(key) : BY_SHEET.put(key, List.copyOf(faces));
        // The same faces again keep what was loaded for them
        if (!faces.equals(before == null ? List.of() : before)) {
            version++;
            if (before != null) replaced++;
            Set<String> declared = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
            BY_SHEET.values().forEach(sheet -> sheet.forEach(face -> declared.add(face.family())));
            families = declared;
        }
    }

    /** Every face of {@code family}, in the order declared; empty when no sheet declares it. Case-insensitive. */
    public static List<FontFaceRule> family(String family) {
        // Most names are installed fonts and files, asked for on every resolve
        return families.contains(family) ? declared(family) : List.of();
    }

    private static synchronized List<FontFaceRule> declared(String family) {
        String wanted = family.toLowerCase(Locale.ROOT);
        List<FontFaceRule> out = null;
        for (Map.Entry<Object, List<FontFaceRule>> sheet : BY_SHEET.entrySet()) {
            for (FontFaceRule face : sheet.getValue()) {
                if (face.family().toLowerCase(Locale.ROOT).equals(wanted) && PageDeclarations.sees(sheet.getKey())) {
                    if (out == null) out = new ArrayList<>();
                    out.add(face);
                }
            }
        }
        return out == null ? List.of() : out;
    }

    /** Changes when a sheet's faces are changed or dropped, not when another declares more. */
    public static int replaced() {
        return replaced;
    }

    /** Changes whenever a family's faces do. */
    public static int version() {
        return version;
    }
}
