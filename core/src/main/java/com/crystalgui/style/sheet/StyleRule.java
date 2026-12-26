package com.crystalgui.style.sheet;

import com.crystalgui.style.StyleOrigin;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StyleValue;
import com.crystalgui.style.selector.ScopeRule;
import com.crystalgui.style.selector.Selector;
import com.crystalgui.style.variable.VarText;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * One parsed {@code selector { declarations }} rule from a {@link StyleSheet}. A comma-separated
 * selector list in the source produces one {@code StyleRule} per selector, all sharing the same
 * declarations and {@code sourceOrder} — they were declared together, at the same position in the
 * sheet.
 *
 * @param variables the custom properties it defines, apart from the rest: they cascade by name, not by property
 * @param place     where it was written, for a warning
 * @param scope     the {@code @scope} it is in, or null
 */
public record StyleRule(Selector selector, List<Declaration> declarations, List<Variable> variables, int sourceOrder,
                        SourcePlace place, @Nullable ScopeRule scope, @Nullable String layer,
                        @Nullable String media) {

    /**
     * One {@code property: value} pair. {@code important} is tracked per-declaration — a trailing
     * {@code !important} on a single value routes only that declaration to
     * {@link StyleOrigin#IMPORTANT}, not the whole rule.
     */
    public record Declaration(StyleProperty<?> property, StyleValue<?> value, boolean important, boolean logical) {

        public Declaration(StyleProperty<?> property, StyleValue<?> value, boolean important) {
            this(property, value, important, false);
        }

        /**
         * This declaration as one written under a logical name: {@code property} is what it sets in horizontal text, left
         * to right, and each element turns it by its own writing mode and direction.
         */
        public Declaration asLogical() {
            return new Declaration(property, value, important, true);
        }
    }

    /** One {@code --name: value}. It cascades as a declaration does, and is inherited by everything inside. */
    public record Variable(String name, VarText value, boolean important) {}
}
