package com.crystalgui.style.theme;

import com.crystalgraphics.util.io.CgIO;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.core.async.UiSequence;
import com.crystalgui.core.settings.UserSettings;
import com.crystalgui.core.signal.Connection;
import com.crystalgui.style.StyleEngine;
import com.crystalgui.style.sheet.StyleSheet;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Publishes {@link ThemeSet}: the registered themes, and the theme, scheme and values the player chose.
 *
 * <pre>{@code
 * // A host, for each document it builds: the sheets, and what the player chose
 * UiThemeManager themes = UiThemeManager.getInstance();
 * themes.installInto(document.styles());
 * themes.followUserSettings();
 *
 * // What the player chooses, kept and put in force by the line above
 * UserSettings.update(p -> p.with(UserSettings.THEME, "mymod:midnight"));
 *
 * // A theme for one element and everything in it, whatever the player chose
 * board.setTheme("mymod:midnight");
 * }</pre>
 *
 * <p>The stack is {@link StyleSheet#DEFAULT} → {@link ThemeSet#THEME} → {@link ThemeSet#SCHEME} → the document's own
 * sheets. Nothing is rewritten in place and no document is told to restyle: each adopts the new generation at its next
 * frame, and resolves again only what is in a theme that changed. No rule is matched, unless a theme has its own.</p>
 *
 * <p>Following the player's choice, showing it once its theme is registered, and reloading the theme in use are ported
 * from VS Code's {@code workbenchThemeService.ts} ({@code restoreColorTheme}, {@code installRegistryListeners},
 * {@code reloadCurrentColorTheme}), MIT.</p>
 *
 * <p>Easy to get wrong: only the player's choice changes the whole game's theme, so code that wants its own sets it on
 * its own element.</p>
 */
public final class UiThemeManager {

    /** The theme in force until the player chooses one, or while the one they chose is not registered. */
    public static final String DEFAULT_THEME = "crystalgui:crystal-dark";
    /** As {@link #DEFAULT_THEME}, for the editor scheme: the one drawn to match it. */
    public static final String DEFAULT_SCHEME = "crystalgui:islands-dark";

    /** The two of the light kind: what a light theme, or a light scheme, that sets only some variables starts from. */
    static final String LIGHT_THEME = "crystalgui:crystal-light";
    static final String LIGHT_SCHEME = "crystalgui:islands-light";

    /** What every theme and every scheme starts from. */
    private static final List<String> BASE_TABLES = List.of("crystalgui:ui/themes/base.css", "crystalgui:ui/schemes/base.css");

    private static final UiThemeManager INSTANCE = new UiThemeManager();

    public static UiThemeManager getInstance() {
        return INSTANCE;
    }

    /** The player's theme or their scheme. */
    private static final class Choice {
        private final UiTheme.Role role;
        private final String byDefault;
        @Nullable
        private UiTheme inForce;
        /** A choice nothing registered, already logged. */
        @Nullable
        private String awaited;

        Choice(UiTheme.Role role, String byDefault) {
            this.role = role;
            this.byDefault = byDefault;
        }

        /** {@code chosen}, or the default where there is no such theme. */
        @Nullable
        UiTheme pick(@Nullable String chosen) {
            UiTheme wanted = chosen == null ? null : find(chosen);
            if (wanted == null && chosen != null && !chosen.equals(awaited)) {
                CrystalGuiCore.LOGGER.warn("UiThemeManager: the chosen {} '{}' is not registered, and shows once it is",
                        role.name().toLowerCase(Locale.ROOT), chosen);
            }
            awaited = wanted == null ? chosen : null;
            inForce = wanted == null ? find(byDefault) : wanted;
            return inForce;
        }

        /** As it is registered now. One in force that no longer is stays: never unthemed in the middle of an edit. */
        @Nullable
        private UiTheme find(String id) {
            UiTheme found = ThemeRegistry.get(id);
            if (found != null && found.role() == role) return found;
            return inForce != null && inForce.id().equals(id) ? inForce : null;
        }
    }

    private Choice theme = new Choice(UiTheme.Role.THEME, DEFAULT_THEME);
    private Choice scheme = new Choice(UiTheme.Role.SCHEME, DEFAULT_SCHEME);

    /** The player's choices, followed; null until a host asks, and no theme is theirs until then. */
    @Nullable
    private Connection following;

    /** The base tables, the derivations under every theme; null until the first theme is registered. */
    @Nullable
    private Map<String, String> base;

    private UiThemeManager() {
    }

    /** The player's theme, as documents read it: one only just chosen may not be in force yet. */
    @Nullable
    public String activeThemeId() {
        return ThemeSet.current().player().id();
    }

    /** As {@link #activeThemeId()}, for the editor scheme. */
    @Nullable
    public String activeSchemeId() {
        return ThemeSet.current().player().schemeId();
    }

    /**
     * Adds the canonical stack to {@code engine} — idempotent, so a host that already added
     * {@link StyleSheet#DEFAULT} itself is not double-registered. App sheets go on after this,
     * where the caller adds them as before.
     */
    public void installInto(StyleEngine engine) {
        List<StyleSheet> present = engine.getSheets();
        boolean added = !present.contains(ThemeSet.THEME);
        if (!present.contains(StyleSheet.DEFAULT)) engine.addStylesheet(StyleSheet.DEFAULT);
        if (added) engine.addStylesheet(ThemeSet.THEME);
        if (!present.contains(ThemeSet.SCHEME)) engine.addStylesheet(ThemeSet.SCHEME);
        if (added) {
            CrystalGuiCore.LOGGER.info("theme stack installed into a style engine (sheets now {})",
                    engine.getSheets().size());
        }
    }

    /**
     * Puts in force what the player chose in {@link UserSettings}, now and whenever they choose again: the theme, the
     * scheme and their own values for theme variables. A host calls it for each document, before the document's first
     * frame; only the first call starts following.
     *
     * <ul>
     *   <li>No choice is {@link #DEFAULT_THEME} and {@link #DEFAULT_SCHEME}. A choice that is not registered counts as
     *       none until it is.</li>
     *   <li>Their own values go over every theme, an element's own included. One for a variable no theme has yet is
     *       kept for one that will: VS Code's {@code workbench.colorCustomizations}.</li>
     *   <li>Registers the built-in themes, and those the plug-ins listed. Called from a document, it is built after this returns, on the services
     *       sequence; called from any other thread, before.</li>
     * </ul>
     */
    public void followUserSettings() {
        ThemeRegistry.registerBuiltins();
        ThemeRegistry.registerListed();
        synchronized (this) {
            if (following == null) {
                following = UserSettings.PUBLISHED.changes().subscribe(UiSequence.services(), () -> publish(false));
            }
        }
        publish(false);
    }

    /**
     * Stops following the settings and publishes no theme of the player's. Nothing calls this by itself: the
     * player's theme is process-wide, so a test that applies one changes what every later test in the JVM resolves
     * {@code var(--x, fallback)} to, and a fixture that asserts on style resets it.
     */
    public void resetForTesting() {
        onServices(() -> {
            if (following != null) following.disconnect();
            following = null;
            theme = new Choice(UiTheme.Role.THEME, DEFAULT_THEME);
            scheme = new Choice(UiTheme.Role.SCHEME, DEFAULT_SCHEME);
            publishNow();
        });
    }

    /**
     * Re-reads every registered theme file and shows what changed: what F3+T does, beside
     * {@code StyleEngine.reloadStylesheets()}, which reads the stylesheets and no theme.
     *
     * <p>A file that is missing or does not parse keeps the version before it.</p>
     *
     * @return how many theme files were read and accepted
     */
    public int reloadFromDisk() {
        int reloaded = ThemeRegistry.reloadAll();
        publish(true);
        return reloaded;
    }

    /**
     * Re-reads one theme or scheme file and shows it where it is in use: what saving the file does in a dev run.
     *
     * <pre>{@code
     * UiThemeManager.getInstance().reload("mymod:ui/themes/midnight.css");
     * }</pre>
     *
     * @return whether it was read and accepted; false for a file that is no registered theme's
     */
    public boolean reload(String assetId) {
        boolean isBase = BASE_TABLES.contains(assetId);
        if (!isBase && !ThemeRegistry.reload(assetId)) return false;
        publish(isBase);
        return true;
    }

    /** Takes the registry as it is now. {@link ThemeRegistry} calls it for each registration. */
    void registryChanged() {
        publish(false);
    }

    private void publish(boolean rereadBase) {
        onServices(() -> {
            if (rereadBase && base != null) base = readBase(base);
            publishNow();
        });
    }

    /**
     * Runs {@code change} where it cannot race: on the services sequence when asked from a document's, so a document
     * never builds a generation for the others, and on the caller's own thread otherwise.
     */
    private void onServices(Runnable change) {
        UiSequence from = UiSequence.current();
        if (from == null || from == UiSequence.services()) {
            synchronized (this) {
                change.run();
            }
            return;
        }
        UiSequence.services().execute(() -> {
            synchronized (this) {
                change.run();
            }
        });
    }

    /** Publishes the registry, the settings and the base table as they are now, if any is different. */
    private void publishNow() {
        Map<String, UiTheme> registered = ThemeRegistry.snapshot();
        if (base == null && !registered.isEmpty()) base = readBase(Map.of());
        Map<String, String> under = base == null ? Map.of() : base;
        if (following == null) {
            ThemeSet.PUBLISHED.update(was -> was.with(registered, under, null, null, Map.of()));
            return;
        }
        UserSettings chosen = UserSettings.PUBLISHED.latest().value();
        UiTheme chosenTheme = theme.pick(chosen.theme());
        UiTheme chosenScheme = scheme.pick(chosen.scheme());
        Map<String, String> overrides = Map.copyOf(chosen.tokenOverrides());
        ThemeSet.PUBLISHED.update(was -> was.with(registered, under, chosenTheme, chosenScheme, overrides));
    }

    /** The tables under every theme, which let one say only what differs. One that is missing leaves {@code otherwise}'s. */
    private static Map<String, String> readBase(Map<String, String> otherwise) {
        Map<String, String> read = new HashMap<>(otherwise);
        for (String table : BASE_TABLES) {
            String css = CgIO.loadSource(table);
            if (css == null) CrystalGuiCore.LOGGER.warn("UiThemeManager: {} not found", table);
            else read.putAll(StyleSheet.themeVariables(css));
        }
        return Map.copyOf(read);
    }

    /** What a document has while no theme is in force: the base tables, Crystal Dark and Islands Dark. */
    static Map<String, String> unthemedVariables() {
        Map<String, String> read = new HashMap<>(readBase(Map.of()));
        for (String file : List.of("crystalgui:ui/themes/crystal-dark.css", "crystalgui:ui/schemes/islands-dark.css")) {
            String css = CgIO.loadSource(file);
            if (css != null) read.putAll(StyleSheet.themeVariables(css));
        }
        return read;
    }
}
