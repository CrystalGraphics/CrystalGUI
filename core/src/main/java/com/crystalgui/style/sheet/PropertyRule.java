package com.crystalgui.style.sheet;

import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.style.sheet.syntax.CssSyntax;
import com.crystalgui.style.variable.VarText;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * CSS {@code @property}: what a custom property is before anything sets it, and whether children inherit it.
 *
 * <pre>{@code
 * @property --accent { syntax: "<color>"; inherits: false; initial-value: gold; }
 * .card    { --accent: red; }            // this card alone: its children are back to gold
 * .card::before { color: var(--accent); }
 * }</pre>
 *
 * <ul>
 *   <li>{@code syntax} and {@code inherits} are needed, and {@code initial-value} unless the syntax is {@code "*"}.</li>
 *   <li>A value that is not of the syntax is refused where it is used: the property is what it would be with none set.</li>
 *   <li>One of a type that blends transitions and animates, as {@code VariableProperty}.</li>
 * </ul>
 *
 * @param initial null only for a {@code "*"} one with no initial value
 */
public record PropertyRule(String name, String syntax, boolean inherits, @Nullable VarText initial) {

    /** Empty, with a warning, for a rule CSS would ignore. */
    static Optional<PropertyRule> parse(String name, List<CssSyntax.Declaration> descriptors, SourcePlace place) {
        String syntax = null, inherits = null, initial = null;
        for (CssSyntax.Declaration each : descriptors) {
            switch (each.name().toLowerCase(Locale.ROOT)) {
                case "syntax" -> syntax = each.value().trim();
                case "inherits" -> inherits = each.value().trim().toLowerCase(Locale.ROOT);
                case "initial-value" -> initial = each.value().trim();
                default -> {
                }
            }
        }
        boolean quoted = syntax != null && syntax.length() > 1 && (syntax.charAt(0) == '"' || syntax.charAt(0) == '\'');
        if (!name.startsWith("--") || !quoted || !("true".equals(inherits) || "false".equals(inherits))) {
            return refused(name, place, "it needs a --name, a quoted syntax and inherits: true or false");
        }
        syntax = syntax.substring(1, syntax.length() - 1).trim();
        VarText value = initial == null ? null : VarText.parse(initial);
        // An initial value stands for itself, so it can name no other variable
        if (value == null ? !syntax.equals("*") : initial.contains("var(")) {
            return refused(name, place, "it needs an initial-value with no var() in it");
        }
        return Optional.of(new PropertyRule(name, syntax, inherits.equals("true"), value));
    }

    private static Optional<PropertyRule> refused(String name, SourcePlace place, String why) {
        CrystalGuiCore.LOGGER.warn("{} is skipped: {}", place.of("@property " + name), why);
        return Optional.empty();
    }
}
