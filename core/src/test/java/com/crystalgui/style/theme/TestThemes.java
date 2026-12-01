package com.crystalgui.style.theme;

import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * Puts exactly these themes in force: no file, no base table, no preferences.
 *
 * <pre>{@code
 * UiTheme dark = TestThemes.theme("t:dark", "dark", "theme { --c: #111111; }");
 * TestThemes.publish(dark, TestThemes.theme("t:light", "light", "theme { --c: #EEEEEE; }"));   // dark is the player's
 * UiThemeManager.getInstance().resetForTesting();      // after the test
 * }</pre>
 */
public final class TestThemes {

    private TestThemes() {
    }

    /** @param kind as {@code @kind}, with any other header tags on lines after it */
    public static UiTheme theme(String id, String kind, String css) {
        return UiTheme.parse("/* @theme T\n * @id " + id + "\n * @kind " + kind + " */\n" + css);
    }

    public static UiTheme scheme(String id, String css) {
        return UiTheme.parse("/* @scheme S\n * @id " + id + "\n * @kind dark */\n" + css);
    }

    /** {@code player} is the player's theme, and registered with the others; null for none. */
    public static void publish(@Nullable UiTheme player, UiTheme... others) {
        publish(player, null, Map.of(), others);
    }

    public static void publish(@Nullable UiTheme player, @Nullable UiTheme scheme, Map<String, String> overrides,
                               UiTheme... others) {
        Map<String, UiTheme> registered = new HashMap<>();
        for (UiTheme other : others) registered.put(other.id(), other);
        if (player != null) registered.put(player.id(), player);
        if (scheme != null) registered.put(scheme.id(), scheme);
        ThemeSet.PUBLISHED.update(was -> was.with(registered, Map.of(), player, scheme, overrides));
    }
}
