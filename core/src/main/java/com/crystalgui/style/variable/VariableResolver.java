package com.crystalgui.style.variable;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Works out the variables one element defines, in terms of each other and of those it inherits.
 *
 * <pre>{@code
 * Map<String, VarText> defined = Map.of("--a", VarText.parse("var(--b)"), "--b", VarText.parse("4px"));
 * VariableResolver.resolve(defined, inherited::get, theme::get);    // --a and --b are both "4px"
 * }</pre>
 *
 * <ul>
 *   <li>Every name in a cycle is invalid, whatever fallbacks it has. A name that only refers to one uses its own.</li>
 *   <li>{@code initial} leaves a variable with no value; {@code inherit} and {@code unset} take the inherited one, and {@code revert} the theme's.</li>
 * </ul>
 *
 * <p>Ported from Blink: the cycle test is {@code CascadeResolver} ({@code cascade_resolver.cc}), and the order of the
 * rest is {@code StyleCascade::ResolveCustomProperty} ({@code style_cascade.cc}), both BSD-3-Clause.</p>
 */
final class VariableResolver implements VarText.Lookup {

    /** Names resolved inside each other, where a longer chain is invalid rather than a stack overflow. */
    private static final int MAX_DEPTH = 256;

    private static final int NONE = Integer.MAX_VALUE;

    private final Map<String, VarText> defined;
    private final VarText.Lookup inherited;
    /** What {@code revert} goes back to: the theme's. */
    private final VarText.Lookup theme;
    private final Map<String, String> resolved = new HashMap<>();

    /** The names being resolved, outermost first, and the part of it found to be a cycle. */
    private final List<String> stack = new ArrayList<>();
    private int cycleStart = NONE;
    private int cycleEnd = NONE;

    private VariableResolver(Map<String, VarText> defined, VarText.Lookup inherited, VarText.Lookup theme) {
        this.defined = defined;
        this.inherited = inherited;
        this.theme = theme;
    }

    /** Each defined name's value, null for an invalid one. */
    static Map<String, String> resolve(Map<String, VarText> defined, VarText.Lookup inherited, VarText.Lookup theme) {
        VariableResolver resolver = new VariableResolver(defined, inherited, theme);
        for (String name : defined.keySet()) resolver.get(name);
        return resolver.resolved;
    }

    @Override
    @Nullable
    public String get(String name) {
        VarText text = defined.get(name);
        if (text == null) return inherited.get(name);
        int resolving = stack.indexOf(name);
        if (resolving >= 0) {
            cycleStart = Math.min(cycleStart, resolving);
            cycleEnd = stack.size();
            return null;
        }
        if (resolved.containsKey(name)) return resolved.get(name);
        // Not recorded: it is too deep only from here
        if (stack.size() >= MAX_DEPTH) return null;

        stack.add(name);
        String value = text.substitute(this);
        if (stopped()) value = null;
        stack.remove(stack.size() - 1);
        if (cycleEnd != NONE) cycleEnd = Math.min(cycleEnd, stack.size());
        if (cycleEnd <= cycleStart) cycleStart = cycleEnd = NONE;

        if (value != null) value = keyword(name, value);
        resolved.put(name, value);
        return value;
    }

    /** Whether the innermost name being resolved is in a cycle. */
    @Override
    public boolean stopped() {
        return stack.size() > cycleStart && stack.size() <= cycleEnd;
    }

    /** {@code value}, unless it is one of the words that mean another. */
    @Nullable
    private String keyword(String name, String value) {
        if (value.length() > 12) return value;
        switch (value.trim().toLowerCase(Locale.ROOT)) {
            case "initial": return null;
            case "inherit": case "unset": return inherited.get(name);
            case "revert": case "revert-layer": return theme.get(name);
            default: return value;
        }
    }
}
