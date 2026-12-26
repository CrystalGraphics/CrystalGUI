package com.crystalgui.style.variable;

import com.crystalgui.style.sheet.PageDeclarations;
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
 * <p>A name is seen by the documents its sheet is added to ({@link com.crystalgui.style.sheet.PageDeclarations}).</p>
 */
public final class CustomFunctions {

    // Threads: guarded by CustomFunctions.class
    private static final Map<Object, Map<String, CustomFunction>> BY_SHEET = new LinkedHashMap<>();
    // Threads: confined to the thread that is evaluating; the functions being evaluated, to refuse a cycle
    private static final ThreadLocal<java.util.ArrayDeque<String>> ACTIVE = ThreadLocal.withInitial(java.util.ArrayDeque::new);
    /** The deepest chain of calls. */
    private static final int MAX_DEPTH = 64;
    // Threads: confined to the thread that is evaluating; the functions found to be in a cycle, invalid when they end
    private static final ThreadLocal<java.util.Set<String>> CYCLES = ThreadLocal.withInitial(java.util.HashSet::new);
    // Threads: written under the class's lock, read by any
    private static volatile int version;

    /** A number that moves whenever a function is declared or dropped: what a text naming one is read again for. */
    public static int version() {
        return version;
    }

    private CustomFunctions() {
    }

    /** Puts {@code functions} in place of whatever the sheet {@code key} declared before; none removes them. */
    public static synchronized void declare(Object key, List<CustomFunction> functions) {
        if (functions.isEmpty()) {
            if (BY_SHEET.remove(key) != null) version++;
            return;
        }
        version++;
        Map<String, CustomFunction> named = new LinkedHashMap<>();
        for (CustomFunction each : functions) named.put(each.name().toLowerCase(Locale.ROOT), each);
        BY_SHEET.put(key, named);
    }

    /** The function called {@code name}, or null. */
    @Nullable
    public static synchronized CustomFunction find(String name) {
        CustomFunction found = null;
        String lower = name.toLowerCase(Locale.ROOT);
        for (Map.Entry<Object, Map<String, CustomFunction>> sheet : BY_SHEET.entrySet()) {
            CustomFunction each = sheet.getValue().get(lower);
            if (each != null && PageDeclarations.sees(sheet.getKey())) found = each;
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
        if (active.size() >= MAX_DEPTH) return null;
        if (active.contains(key)) {
            // Every function from the one called again, in, is in the cycle, and is invalid when it ends
            for (String each : active) {
                CYCLES.get().add(each);
                if (each.equals(key)) break;
            }
            return null;
        }
        active.push(key);
        try {
            String result = function.evaluate(arguments, lookup);
            return CYCLES.get().remove(key) ? null : result;
        } finally {
            active.pop();
        }
    }
}
