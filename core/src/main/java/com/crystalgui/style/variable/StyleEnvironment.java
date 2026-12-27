package com.crystalgui.style.variable;

import com.crystalgui.style.theme.ResolvedTheme;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * The theme an element is in, and the variables it has: the theme's, under those that rules defined on it or above
 * it. Immutable, and the parent's own instance for an element that changes neither, which is nearly all of them.
 *
 * <pre>{@code
 * StyleEnvironment root = StyleEnvironment.of(theme).atThemeRoot(Map.of("--gold", VarText.parse("#C9A15A")), Set.of());
 * StyleEnvironment rare = root.with(Map.of("--gold", VarText.parse("#9B6CFF")));
 * rare.get("--gold");     // "#9B6CFF"
 *
 * // An element inside it with a theme of its own
 * rare.enter(light).theme();     // light
 * }</pre>
 *
 * <p>Values are stored worked out: {@code --a: var(--b)} is {@code --b}'s value where it is defined, and an element
 * below that redefines {@code --b} still inherits the old {@code --a}. Blink's {@code StyleInheritedVariables} keeps
 * one copy-on-write map; here the large part is the theme's, shared, and what rules define is small enough to copy.</p>
 */
public final class StyleEnvironment {

    public static final StyleEnvironment EMPTY = new StyleEnvironment(ResolvedTheme.NONE, Collections.emptyMap());

    private final ResolvedTheme theme;
    private final VariableTable table;
    /** What rules defined, over the theme. A null value is a variable with none, which hides the theme's. */
    private final Map<String, String> own;
    private final int hash;

    private StyleEnvironment(ResolvedTheme theme, Map<String, String> own) {
        this.theme = theme;
        this.table = theme.variables();
        this.own = own;
        this.hash = 31 * System.identityHashCode(theme) + own.hashCode();
    }

    /** {@code theme}, with its variables and no others. */
    public static StyleEnvironment of(ResolvedTheme theme) {
        return theme == ResolvedTheme.NONE ? EMPTY : new StyleEnvironment(theme, Collections.emptyMap());
    }

    /** The variable's value, or null when it has none here. */
    @Nullable
    public String get(String name) {
        // The same instance every VarText names, so no string compare on the way to a variable
        if (name == VarText.SCHEME) {
            // What `color-scheme` set, else the theme's own side
            String set = own.isEmpty() ? null : own.get(name);
            return "light".equals(set) || "dark".equals(set) ? set : theme.isLight() ? "light" : "dark";
        }
        if (!own.isEmpty()) {
            String value = own.get(name);
            if (value != null || own.containsKey(name)) return value;
        }
        return table.get(name);
    }

    /**
     * Whether {@code color-scheme} asks for the dark system colours: {@code dark}, or {@code light dark} in a dark theme.
     * A theme alone does not, so {@code CanvasText} is black where no sheet names a scheme, as on the web.
     */
    public boolean darkScheme() {
        String set = own.isEmpty() ? null : own.get(VarText.SCHEME);
        return "dark".equals(set) || "either".equals(set) && !theme.isLight();
    }

    /** The theme the element is in. Its own variables are the theme's, whatever a rule made of them since. */
    public ResolvedTheme theme() {
        return theme;
    }

    /**
     * This inside an element that starts {@code theme}. The theme is nearer than anything above, so what was defined
     * there for one of its names is gone; a name it does not have keeps its value.
     */
    public StyleEnvironment enter(ResolvedTheme theme) {
        VariableTable entered = theme.variables();
        Map<String, String> kept = new HashMap<>();
        for (Map.Entry<String, String> each : own.entrySet()) {
            if (!entered.defines(each.getKey())) kept.put(each.getKey(), each.getValue());
        }
        return kept.isEmpty() ? of(theme) : new StyleEnvironment(theme, kept);
    }

    /** This, for an element whose rules define {@code defined}; this instance when that changes no value. */
    public StyleEnvironment with(Map<String, VarText> defined) {
        return defined.isEmpty() ? this : and(VariableResolver.resolve(defined, this::get, table::get));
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
            if (table.defines(name)) all.remove(name);
        }
        Set<String> changed = new HashSet<>(all.keySet());
        for (String name : table.dependents(changed)) all.put(name, table.definition(name));
        return with(all);
    }

    /** {@code text} with each {@code var()} in it worked out here, or null where one comes to nothing. */
    @Nullable
    public String work(String text) {
        if (!VarText.mayReference(text)) return text;
        return VariableResolver.resolve(Collections.singletonMap("--", VarText.parse(text)), this::get, table::get).get("--");
    }

    /** This with {@code values} over it, worked out already: what animations show of the element's variables. */
    public StyleEnvironment showing(Map<String, String> values) {
        return values.isEmpty() ? this : and(values);
    }

    /** This, with {@code name} having no value; this instance when it has none. */
    public StyleEnvironment without(String name) {
        return and(Collections.singletonMap(name, null));
    }

    private StyleEnvironment and(Map<String, String> values) {
        Map<String, String> next = null;
        for (Map.Entry<String, String> each : values.entrySet()) {
            // What was set, not the theme's side get() answers: `dark` in a dark theme still says something
            String had = each.getKey().equals(VarText.SCHEME) ? own.get(VarText.SCHEME) : get(each.getKey());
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
        return "StyleEnvironment" + own + " over " + theme;
    }
}
