package com.crystalgui.style.property;

import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * CSS's keywords that every property takes, and what {@code all} sets.
 *
 * <pre>{@code
 * .card text { color: initial; }   // the property's own initial value, whatever is above
 * .card text { margin: inherit; }  // the parent's, though margin does not inherit
 * .card text { color: unset; }     // inherit for a property that inherits, else initial
 * button     { all: revert; }      // back to the built-in styles
 * .card      { color: revert-layer; } // back to what the layers below say
 * }</pre>
 *
 * <ul>
 *   <li>{@code initial} is this engine's initial value, which for flex direction, shrink and box sizing is not a
 *       browser's.</li>
 *   <li>A transition does not start when only the parent's value changes under an {@code inherit}.</li>
 * </ul>
 */
public enum CssWide {
    INITIAL, INHERIT, UNSET, REVERT, REVERT_LAYER;

    /** The keyword {@code value} is, in any case, or null for an ordinary value. */
    @Nullable
    public static CssWide of(String value) {
        String text = value.trim();
        if (text.length() < 5 || text.length() > 12) return null;
        return switch (text.toLowerCase(Locale.ROOT)) {
            case "initial" -> INITIAL;
            case "inherit" -> INHERIT;
            case "unset" -> UNSET;
            case "revert" -> REVERT;
            case "revert-layer" -> REVERT_LAYER;
            default -> null;
        };
    }
}
