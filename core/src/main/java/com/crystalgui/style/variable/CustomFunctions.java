package com.crystalgui.style.variable;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import javax.annotation.Nullable;

/**
 * The {@code @function} rules of every sheet, by name: a sheet declares its own when it parses, replacing what it
 * declared before, and a later sheet's function of a name wins.
 *
 * Threads: any; every method takes the class's lock.
 */
public final class CustomFunctions {

    // Threads: guarded by CustomFunctions.class
    private static final Map<Object, Map<String, CustomFunction>> BY_SHEET = new LinkedHashMap<>();
    // Threads: confined to the thread that is evaluating; the functions being evaluated, to refuse a cycle
    private static final ThreadLocal<java.util.ArrayDeque<String>> ACTIVE = ThreadLocal.withInitial(java.util.ArrayDeque::new);
    /** The deepest chain of calls. */
    private static final int MAX_DEPTH = 64;

    private CustomFunctions() {
    }

    /** Puts {@code functions} in place of whatever the sheet {@code key} declared before; none removes them. */
    public static synchronized void declare(Object key, List<CustomFunction> functions) {
        if (functions.isEmpty()) {
            BY_SHEET.remove(key);
            return;
        }
        Map<String, CustomFunction> named = new LinkedHashMap<>();
        for (CustomFunction each : functions) named.put(each.name().toLowerCase(Locale.ROOT), each);
        BY_SHEET.put(key, named);
    }

    /** The function called {@code name}, or null. */
    @Nullable
    public static synchronized CustomFunction find(String name) {
        CustomFunction found = null;
        String lower = name.toLowerCase(Locale.ROOT);
        for (Map<String, CustomFunction> sheet : BY_SHEET.values()) {
            CustomFunction each = sheet.get(lower);
            if (each != null) found = each;
        }
        return found;
    }

    /** The variables the function reads of the element, none for one that is not declared yet. */
    static Set<String> free(String name) {
        CustomFunction function = find(name);
        return function == null ? Set.of() : function.free();
    }

    /** {@code name(arguments)}, or null when nothing is declared by it, the call is invalid or it calls itself. */
    @Nullable
    static String call(String name, List<String> arguments, VarText.Lookup lookup) {
        CustomFunction function = find(name);
        if (function == null) return null;
        java.util.ArrayDeque<String> active = ACTIVE.get();
        String key = function.name().toLowerCase(Locale.ROOT);
        if (active.contains(key) || active.size() >= MAX_DEPTH) return null;
        active.push(key);
        try {
            return function.evaluate(arguments, lookup);
        } finally {
            active.pop();
        }
    }
}
