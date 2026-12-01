package com.crystalgui.style;

import com.crystalgui.style.property.StyleSlot;
import com.crystalgui.style.theme.ResolvedTheme;
import com.crystalgui.style.theme.ThemeSet;
import com.crystalgui.style.variable.DeferredValue;
import com.crystalgui.style.variable.StyleEnvironment;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * What an inspector shows about an element's variables: how a value that names one is written, and where each variable
 * it uses was set. It reads what the engine last did there, and works nothing out again.
 *
 * <pre>{@code
 * for (StyleSlot<?> slot : slots) row(slot.property().name, StyleInspection.written(element, slot));   // "var(--gold)"
 *
 * for (StyleInspection.Variable each : StyleInspection.variables(element)) {
 *     row(each.name(), each.value(), each.source());       // --gold, "#C9A15A", RULE
 * }
 * }</pre>
 *
 * <p>The document's thread, after it has styled the element. An element that never was uses none.</p>
 */
public final class StyleInspection {

    /** What gave a variable its value. */
    public enum Source {
        /** {@code UIElement.setVariable}, or the element's inline style. */
        INLINE,
        /** A stylesheet's rule. */
        RULE,
        /** The theme. */
        THEME,
        /** Nothing did. */
        NOWHERE
    }

    /**
     * A variable an element uses.
     *
     * @param value   its value there, or null when it has none
     * @param element where it was set, the element itself or one above it; the theme's is where the theme starts. Null
     *                for {@link Source#NOWHERE}
     * @param place   the rule's place in the cascade, for {@link StyleEngine#sheetIndexOf} and
     *                {@link StyleEngine#ruleOrderOf}; null for any other source
     */
    public record Variable(String name, @Nullable String value, Source source, @Nullable Styleable element,
                           @Nullable StyleSlot<?> place) {
    }

    private StyleInspection() {
    }

    /** How the value in {@code slot} on {@code element} is written, or null when it names no variable. */
    @Nullable
    public static String written(Styleable element, StyleSlot<?> slot) {
        ElementStyle style = element.getStyle();
        if (slot.origin() == StyleOrigin.INLINE) return style.inlineDeferredText(slot.property());
        if (style.applied == null) return null;
        for (StyleEngine.Matched each : style.applied.match().declarations()) {
            if (each.value() instanceof DeferredValue<?> value && each.slot().property() == slot.property()
                    && each.slot().origin() == slot.origin() && each.slot().sourceOrder() == slot.sourceOrder()) {
                return value.rawValue;
            }
        }
        return null;
    }

    /** Every variable that a value on {@code element} names, won or lost, and where each was set. */
    public static List<Variable> variables(Styleable element) {
        ElementStyle style = element.getStyle();
        Set<String> names = new LinkedHashSet<>();
        if (style.applied != null) {
            for (StyleEngine.Matched each : style.applied.match().declarations()) {
                if (each.value() instanceof DeferredValue<?> value) names.addAll(value.names());
            }
        }
        for (DeferredValue<?> value : style.inlineDeferredValues()) names.addAll(value.names());
        if (names.isEmpty()) return Collections.emptyList();
        List<Variable> out = new ArrayList<>();
        for (String name : names) out.add(find(element, name));
        return out;
    }

    private static Variable find(Styleable element, String name) {
        String value = element.getStyle().environment().get(name);
        for (Styleable at = element; at != null; at = at.inheritsFrom()) {
            ElementStyle style = at.getStyle();
            StyleEnvironment environment = style.environment();
            boolean themed = environment.theme().variables().defines(name);
            boolean top = at.inheritsFrom() == null;
            StyleEngine.Match match = style.applied == null ? null : style.applied.match();

            boolean important = match != null && match.important().contains(name);
            if (!important && style.inlineVariables().containsKey(name)) {
                return new Variable(name, value, Source.INLINE, at, null);
            }
            StyleSlot<?> place = match == null ? null : match.places().get(name);
            // At the top, the theme beats the user-agent sheet
            if (place != null && !(top && themed && place.origin() == StyleOrigin.USER_AGENT)) {
                return new Variable(name, value, Source.RULE, at, place);
            }
            if (themed && (top || startsTheme(at, environment.theme()))) {
                return new Variable(name, value, Source.THEME, at, null);
            }
        }
        return new Variable(name, value, Source.NOWHERE, null, null);
    }

    private static boolean startsTheme(Styleable element, ResolvedTheme theme) {
        return element.themeId() != null && ThemeSet.current().find(element.themeId()) == theme;
    }
}
