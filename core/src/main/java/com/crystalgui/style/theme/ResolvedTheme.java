package com.crystalgui.style.theme;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.style.variable.VariableTable;
import org.jetbrains.annotations.Nullable;

/**
 * A theme and the editor scheme beside it, ready for elements to use: every variable worked out, and the rules either
 * adds. Immutable, and shared by every element and document in it.
 *
 * <pre>{@code
 * ResolvedTheme theme = ThemeSet.current().player();
 * theme.id();                              // "crystalgui:crystal-dark"
 * theme.variables().get("--accent");       // "#3574F0"
 * if (theme.isLight()) useDarkLogo();
 * }</pre>
 *
 * <p>Themes built from the same files and the same player's values are one instance, in later generations of
 * {@link ThemeSet} too. So comparing two with {@code ==} tells whether anything about a theme changed.</p>
 */
public final class ResolvedTheme {

    /** No theme and no variables, for a value worked out away from any document. A document has {@link ThemeSet#player()}. */
    public static final ResolvedTheme NONE = new ResolvedTheme(null, null, VariableTable.EMPTY, null, null);

    @Nullable
    private final UiTheme theme;
    @Nullable
    private final UiTheme scheme;
    private final VariableTable variables;
    @Nullable
    private final StyleSheet rules;
    @Nullable
    private final StyleSheet schemeRules;

    ResolvedTheme(@Nullable UiTheme theme, @Nullable UiTheme scheme, VariableTable variables,
                  @Nullable StyleSheet rules, @Nullable StyleSheet schemeRules) {
        this.theme = theme;
        this.scheme = scheme;
        this.variables = variables;
        this.rules = rules;
        this.schemeRules = schemeRules;
    }

    /** The theme's id, or null when there is only a scheme or the player's own values. */
    @Nullable
    public String id() {
        return theme == null ? null : theme.id();
    }

    /** The editor scheme's id, or null without one. */
    @Nullable
    public String schemeId() {
        return scheme == null ? null : scheme.id();
    }

    /** Whether it draws on a light ground, which decides the drawing of an icon that has two. */
    public boolean isLight() {
        return theme != null && theme.kind() == UiTheme.Kind.LIGHT;
    }

    /** Whether it is a high-contrast theme: chosen by the player, it is used everywhere. */
    public boolean isHighContrast() {
        return theme != null && theme.kind() == UiTheme.Kind.HIGH_CONTRAST;
    }

    /** The theme's variables, the scheme's and the player's own, worked out together. */
    public VariableTable variables() {
        return variables;
    }

    /** The rules the theme and what it extends add, or null for none. They apply only to elements in this theme. */
    @Nullable
    public StyleSheet rules() {
        return rules;
    }

    /** As {@link #rules()}, for the editor scheme. */
    @Nullable
    public StyleSheet schemeRules() {
        return schemeRules;
    }

    @Override
    public String toString() {
        return "ResolvedTheme(" + id() + ", " + schemeId() + ")";
    }
}
