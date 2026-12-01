package com.crystalgui.style.variable;

import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * The variables an element has: its theme's, under those that rules defined on it or above it. Immutable, and the
 * parent's own instance for an element that defines none, which is nearly all of them.
 *
 * <pre>{@code
 * StyleEnvironment root = StyleEnvironment.of(theme).atThemeRoot(Map.of("--gold", VarText.parse("#C9A15A")), Set.of());
 * StyleEnvironment rare = root.with(Map.of("--gold", VarText.parse("#9B6CFF")));
 * rare.get("--gold");     // "#9B6CFF"
 * }</pre>
 *
 * <p>Values are stored worked out: {@code --a: var(--b)} is {@code --b}'s value where it is defined, and an element
 * below that redefines {@code --b} still inherits the old {@code --a}. Blink's {@code StyleInheritedVariables} keeps
 * one copy-on-write map; here the large part is the theme's, shared, and what rules define is small enough to copy.</p>
 */
public final class StyleEnvironment {

    public static final StyleEnvironment EMPTY = new StyleEnvironment(VariableTable.EMPTY, Collections.emptyMap());

    private final VariableTable theme;
    /** What rules defined, over the theme. A null value is a variable with none, which hides the theme's. */
    private final Map<String, String> own;
    private final int hash;

    private StyleEnvironment(VariableTable theme, Map<String, String> own) {
        this.theme = theme;
        this.own = own;
        this.hash = 31 * System.identityHashCode(theme) + own.hashCode();
    }

    /** {@code theme}'s variables and no others. */
    public static StyleEnvironment of(VariableTable theme) {
        return theme == VariableTable.EMPTY ? EMPTY : new StyleEnvironment(theme, Collections.emptyMap());
    }

    /** The variable's value, or null when it has none here. */
    @Nullable
    public String get(String name) {
        if (!own.isEmpty()) {
            String value = own.get(name);
            if (value != null || own.containsKey(name)) return value;
        }
        return theme.get(name);
    }

    /** The theme's variables, whatever a rule made of them since. */
    public VariableTable theme() {
        return theme;
    }

    /** This, for an element whose rules define {@code defined}; this instance when that changes no value. */
    public StyleEnvironment with(Map<String, VarText> defined) {
        return defined.isEmpty() ? this : and(VariableResolver.resolve(defined, this::get));
    }

    /**
     * As {@link #with}, for the element the theme starts at, where its definitions are the element's own: one made
     * from a name in {@code defined} is worked out again.
     *
     * @param userAgent names in {@code defined} that only the user-agent sheet defines, which a theme's own beat
     */
    public StyleEnvironment atThemeRoot(Map<String, VarText> defined, Set<String> userAgent) {
        if (defined.isEmpty()) return this;
        Map<String, VarText> all = new HashMap<>(defined);
        for (String name : userAgent) {
            if (theme.defines(name)) all.remove(name);
        }
        Set<String> changed = new HashSet<>(all.keySet());
        for (String name : theme.dependents(changed)) all.put(name, theme.definition(name));
        return with(all);
    }

    private StyleEnvironment and(Map<String, String> values) {
        Map<String, String> next = null;
        for (Map.Entry<String, String> each : values.entrySet()) {
            String had = get(each.getKey());
            if (had == null ? each.getValue() == null : had.equals(each.getValue())) continue;
            if (next == null) next = new HashMap<>(own);
            next.put(each.getKey(), each.getValue());
        }
        return next == null ? this : new StyleEnvironment(theme, next);
    }

    /** The same theme and the same definitions. */
    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof StyleEnvironment)) return false;
        StyleEnvironment that = (StyleEnvironment) other;
        return hash == that.hash && theme == that.theme && own.equals(that.own);
    }

    @Override
    public int hashCode() {
        return hash;
    }

    @Override
    public String toString() {
        return "StyleEnvironment" + own + " over " + theme.values().size();
    }
}
