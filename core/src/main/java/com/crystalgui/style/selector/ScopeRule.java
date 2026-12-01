package com.crystalgui.style.selector;

import org.jetbrains.annotations.Nullable;

/**
 * One {@code @scope (start) to (limits)}. The rules inside it are only for elements at or below a root, and not at or
 * below a limit. {@link SelectorMatcher#distance} finds the nearest root that a rule matches from.
 *
 * <pre>{@code
 * // @scope (.card) to (.content) { ... }
 * new ScopeRule(null, SelectorList.parse(".card", false), SelectorList.parse(".content", true));
 * }</pre>
 *
 * @param outer  the {@code @scope} this one is in, whose root its {@code start} is read from
 * @param start  what chooses a root, or null for the one the sheet itself has
 * @param limits what ends the scope, read from each root; null for nothing
 */
public record ScopeRule(@Nullable ScopeRule outer, @Nullable SelectorList start, @Nullable SelectorList limits) {
}
