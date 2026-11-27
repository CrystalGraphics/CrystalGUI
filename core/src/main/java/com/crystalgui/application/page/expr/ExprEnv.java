package com.crystalgui.application.page.expr;

import java.util.List;
import java.util.Locale;

/**
 * What an expression reads: the names a page gives it, and how it reads a member of a value the page owns. A page's
 * bindings implement it, recording each name read so the binding re-runs only when one of them changes.
 *
 * <pre>{@code
 * ExprEnv env = new ExprEnv() {
 *     public Object name(String name) { return name.equals("gold") ? 12L : ExprEnv.UNDEFINED; }
 *     public String translate(String key, List<Object> args) { return key; }
 *     public Locale locale() { return Locale.ROOT; }
 * };
 * Object answer = Expr.parse("gold * 2").eval(env);     // 24L
 * }</pre>
 *
 * <ul>
 *   <li>A name the page does not define answers {@link #UNDEFINED}, which is the error {@code no_such_field}.</li>
 *   <li>Values are {@code Long}, {@code Double}, {@code String}, {@code Boolean}, null, lists and maps; anything else a
 *       page owns (a widget) is read through {@link #member}.</li>
 * </ul>
 */
public interface ExprEnv {

    /** What a name or member the page does not define answers. */
    Object UNDEFINED = new Object() {
        @Override
        public String toString() {
            return "undefined";
        }
    };

    /** The value of the top-level name {@code name}, or {@link #UNDEFINED}. */
    Object name(String name);

    /** {@code target.name} where {@code target} is a value the page owns, such as a widget; {@link #UNDEFINED} for none. */
    default Object member(Object target, String name) {
        return UNDEFINED;
    }

    /** {@code t(key, args…)}: the player's text for {@code key}, its arguments in place. */
    String translate(String key, List<Object> args);

    /** The player's locale, for {@code num(x)}. */
    Locale locale();
}
