package com.crystalgui.style.variable;

import com.crystalgui.core.CrystalGuiCore;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A theme's variables, defined in terms of each other and worked out once. Every element under the theme shares it.
 *
 * <pre>{@code
 * VariableTable theme = VariableTable.of(Map.of("--raised", "#333", "--button-bg", "var(--raised)"));
 * theme.get("--button-bg");                            // "#333"
 * theme.dependents(Set.of("--raised"));                // --button-bg
 * }</pre>
 *
 * <p>It stands for definitions on the element the theme starts at. So a rule there that redefines one name moves every
 * definition made from it, as it would if both were in one rule; below that element, the values are inherited and only
 * the name itself moves.</p>
 */
public final class VariableTable {

    public static final VariableTable EMPTY = new VariableTable(Collections.emptyMap(), Collections.emptyMap());

    private final Map<String, VarText> definitions;
    private final Map<String, String> values;
    /** Who names each variable directly, a name nothing here defines included. */
    private final Map<String, List<String>> namedBy = new HashMap<>();

    private VariableTable(Map<String, VarText> definitions, Map<String, String> values) {
        this.definitions = definitions;
        this.values = values;
        for (Map.Entry<String, VarText> each : definitions.entrySet()) {
            for (String named : each.getValue().names()) {
                namedBy.computeIfAbsent(named, k -> new ArrayList<>(2)).add(each.getKey());
            }
        }
    }

    /** As {@link #of(Map, boolean)}, for a dark theme. */
    public static VariableTable of(Map<String, String> definitions) {
        return of(definitions, false);
    }

    /**
     * {@code --name} to its text. One that is malformed, or that resolves to nothing, has no value.
     *
     * @param light whether the theme is a light one, which is the side its {@code light-dark()} takes
     */
    public static VariableTable of(Map<String, String> definitions, boolean light) {
        if (definitions.isEmpty()) return EMPTY;
        Map<String, VarText> read = new LinkedHashMap<>();
        for (Map.Entry<String, String> each : definitions.entrySet()) {
            VarText text = VarText.parse(each.getValue());
            if (text == null) {
                CrystalGuiCore.LOGGER.warn("Skipping the variable '{}': its value '{}' has a malformed var()",
                        each.getKey(), each.getValue());
            } else {
                read.put(each.getKey(), text);
            }
        }
        Map<String, String> resolved = VariableResolver.resolve(read,
                name -> name.equals(VarText.SCHEME) ? light ? "light" : "dark" : null, name -> null);
        Map<String, String> values = new LinkedHashMap<>();
        for (String name : read.keySet()) {
            String value = resolved.get(name);
            if (value != null) values.put(name, value);
        }
        return new VariableTable(Collections.unmodifiableMap(read), Collections.unmodifiableMap(values));
    }

    /** The variable's value, or null when it has none. */
    @Nullable
    public String get(String name) {
        return values.get(name);
    }

    /** Every variable that has a value. */
    public Map<String, String> values() {
        return values;
    }

    /** How the variable is written here, or null when it is not. */
    @Nullable
    public VarText definition(String name) {
        return definitions.get(name);
    }

    /** Whether this defines it, with or without a value. */
    public boolean defines(String name) {
        return definitions.containsKey(name);
    }

    /** Every definition made from one of {@code changed}, directly or through others; not {@code changed} itself. */
    public Set<String> dependents(Collection<String> changed) {
        Set<String> out = new LinkedHashSet<>();
        Deque<String> pending = new ArrayDeque<>(changed);
        while (!pending.isEmpty()) {
            for (String by : namedBy.getOrDefault(pending.poll(), Collections.emptyList())) {
                if (!changed.contains(by) && out.add(by)) pending.add(by);
            }
        }
        return out;
    }
}
