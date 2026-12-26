package com.crystalgui.style.sheet;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

import javax.annotation.Nullable;

/**
 * The {@code @location} rules of every sheet, by name: a path pattern an {@code @navigation} asks about as
 * {@code (at: --offers)}.
 *
 * <pre>{@code
 * @location --offers { pathname: "/offers/:index"; }
 * @navigation (at: --offers) { .title { color: gold; } }
 * }</pre>
 *
 * <p>A name is seen by the documents its sheet is added to ({@link PageDeclarations}).</p>
 *
 * Only {@code pathname} is read. Threads: any; every method takes the class's lock.
 */
public final class Locations {

    // Threads: guarded by Locations.class
    private static final Map<Object, Map<String, String>> BY_SHEET = new LinkedHashMap<>();

    private Locations() {
    }

    /** Puts {@code patterns} (name to path pattern) in place of whatever the sheet {@code key} declared before. */
    static synchronized void declare(Object key, Map<String, String> patterns) {
        if (patterns.isEmpty()) BY_SHEET.remove(key);
        else BY_SHEET.put(key, new LinkedHashMap<>(patterns));
    }

    /** The path pattern named {@code name}, or null. */
    @Nullable
    static synchronized String find(String name) {
        String found = null;
        for (Map.Entry<Object, Map<String, String>> sheet : BY_SHEET.entrySet()) {
            String each = sheet.getValue().get(name.toLowerCase(Locale.ROOT));
            if (each != null && PageDeclarations.sees(sheet.getKey())) found = each;
        }
        return found;
    }
}
