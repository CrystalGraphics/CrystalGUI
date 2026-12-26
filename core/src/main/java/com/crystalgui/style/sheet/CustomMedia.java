package com.crystalgui.style.sheet;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.annotation.Nullable;

/**
 * The {@code @custom-media} rules of every sheet, by name (Media Queries 5): a sheet names a query once, and any
 * {@code @media} asks it as {@code (--name)}. A sheet declares its own when it parses, replacing what it declared
 * before; a later sheet's rule of a name wins.
 *
 * <pre>{@code
 * @custom-media --narrow (max-width: 600px);
 * @custom-media --dark-and-narrow (prefers-color-scheme: dark) and (--narrow);
 * @custom-media --never false;
 * @media (--narrow) { .toolbar { display: none; } }
 * }</pre>
 *
 * <ul>
 *   <li>A name nothing declares, or one that refers to itself, answers false.</li>
 *   <li>{@code true} and {@code false} are the whole query.</li>
 * </ul>
 *
 * Threads: any; every method takes the class's lock.
 * <p>A name is seen by the documents its sheet is added to ({@link PageDeclarations}).</p>
 */
public final class CustomMedia {

    // Threads: guarded by CustomMedia.class
    private static final Map<Object, Map<String, String>> BY_SHEET = new LinkedHashMap<>();

    private CustomMedia() {
    }

    /** The name and the query of {@code @custom-media --name <query>;} (the text after the keyword), or null. */
    @Nullable
    static String[] parse(String afterKeyword) {
        String text = afterKeyword.trim();
        if (text.endsWith(";")) text = text.substring(0, text.length() - 1).trim();
        int space = 0;
        while (space < text.length() && !Character.isWhitespace(text.charAt(space))) space++;
        String name = text.substring(0, space);
        String query = text.substring(space).trim();
        if (!name.startsWith("--") || name.length() < 3 || query.isEmpty()) return null;
        return new String[] {name, query};
    }

    /** Puts {@code queries} (name to query) in place of whatever the sheet {@code key} declared before. */
    static synchronized void declare(Object key, Map<String, String> queries) {
        if (queries.isEmpty()) BY_SHEET.remove(key);
        else BY_SHEET.put(key, new LinkedHashMap<>(queries));
    }

    /** The query {@code name} stands for, or null where nothing declares it. */
    @Nullable
    static synchronized String query(String name) {
        String found = null;
        for (Map.Entry<Object, Map<String, String>> sheet : BY_SHEET.entrySet()) {
            String each = sheet.getValue().get(name.toLowerCase(Locale.ROOT));
            if (each != null && PageDeclarations.sees(sheet.getKey())) found = each;
        }
        return found;
    }

    /** Whether {@code (--name)} holds on {@code screen}. */
    static boolean holds(String name, MediaQuery.Screen screen, List<String> asking) {
        String query = query(name);
        if (query == null || asking.contains(name)) return false;
        String lower = query.trim().toLowerCase(Locale.ROOT);
        if (lower.equals("true")) return true;
        if (lower.equals("false")) return false;
        asking.add(name);
        try {
            return MediaQuery.holds(query, screen, asking);
        } finally {
            asking.remove(name);
        }
    }
}
