package com.crystalgui.style.theme;

import com.crystalgraphics.util.io.CgIO;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.core.async.UiSequence;
import com.crystalgui.core.settings.Preferences;
import com.crystalgui.core.signal.Connection;
import com.crystalgui.style.StyleContext;
import com.crystalgui.style.StyleEngine;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.style.variable.VariableTable;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * The theme, the editor scheme and the token overrides in force for every document, and the one place that turns them
 * into a {@link StyleContext}.
 *
 * <pre>{@code
 * // A host, for each document it builds: the sheets, and what the player chose
 * UiThemeManager themes = UiThemeManager.getInstance();
 * themes.installInto(document.styles());
 * themes.followPreferences();
 *
 * // What the player chooses, kept and put in force by the line above
 * Preferences.update(p -> p.with(Preferences.THEME, "mymod:midnight"));
 *
 * // A theme for now, kept nowhere: until the player chooses another
 * themes.setTheme("mymod:midnight");
 * }</pre>
 *
 * <p>The stack is {@link StyleSheet#DEFAULT} → {@link StyleContext#THEME} → {@link StyleContext#SCHEME} → the
 * document's own sheets. A switch merges the variables of the inheritance chain (root-first) and the scheme, works
 * them out once, and publishes them with the chain's override rules; nothing is rewritten in place and no document is
 * told to restyle. A document resolves what its elements already matched again: no rule is matched, unless the theme
 * has rules of its own.</p>
 *
 * <p>Following the player's choice, showing it once its theme is registered, and reloading the theme in use are ported
 * from VS Code's {@code workbenchThemeService.ts} ({@code restoreColorTheme}, {@code installRegistryListeners},
 * {@code reloadCurrentColorTheme}), MIT.</p>
 *
 * <p>Easy to get wrong: a sheet is unthemed. A value that names a {@code var()}, read from a sheet and not from an
 * element, is what its fallbacks come to.</p>
 */
public final class UiThemeManager {

    /** The theme in force until the player chooses one, or while the one they chose is not registered. */
    public static final String DEFAULT_THEME = "crystalgui:crystal-dark";
    /** As {@link #DEFAULT_THEME}, for the editor scheme: the one drawn to match it. */
    public static final String DEFAULT_SCHEME = "crystalgui:islands-dark";

    private static final String BASE_TABLE = "crystalgui:ui/themes/base.css";

    private static final UiThemeManager INSTANCE = new UiThemeManager();

    public static UiThemeManager getInstance() {
        return INSTANCE;
    }

    /** The theme or the scheme: what is in force for it, and the choice that put it there. */
    private static final class Axis {
        final UiTheme.Role role;
        final String byDefault;
        @Nullable
        UiTheme active;
        /** Whether something put {@link #active} there, null included, so the default no longer does. */
        boolean decided;
        /** The player's choice in force, or last in force: only another choice replaces a {@link #setTheme} since. */
        @Nullable
        String restored;
        /** A choice nothing registered, already logged. */
        @Nullable
        private String awaited;

        Axis(UiTheme.Role role, String byDefault) {
            this.role = role;
            this.byDefault = byDefault;
        }

        @Nullable
        UiTheme find(@Nullable String id) {
            UiTheme found = id == null ? null : ThemeRegistry.get(id);
            return found != null && found.role() == role ? found : null;
        }

        /** What is in force, as it is registered now. One no longer registered stays: never unthemed mid-edit. */
        void reread() {
            UiTheme now = active == null ? null : find(active.id());
            if (now != null) active = now;
        }

        /** Puts {@code chosen} in force, unless it already was; the default where there is no such theme. */
        void restore(@Nullable String chosen) {
            UiTheme wanted = find(chosen);
            if (wanted != null) {
                if (!wanted.id().equals(restored)) active = wanted;
                decided = true;
                restored = wanted.id();
                awaited = null;
                return;
            }
            if (!decided || restored != null && !restored.equals(chosen)) active = find(byDefault);
            decided = true;
            restored = null;
            if (chosen != null && !chosen.equals(awaited)) {
                CrystalGuiCore.LOGGER.warn("UiThemeManager: the chosen {} '{}' is not registered, and shows once it is",
                        role.name().toLowerCase(Locale.ROOT), chosen);
            }
            awaited = chosen;
        }

        void clear() {
            active = null;
            decided = false;
            restored = null;
            awaited = null;
        }
    }

    private final Axis theme = new Axis(UiTheme.Role.THEME, DEFAULT_THEME);
    private final Axis scheme = new Axis(UiTheme.Role.SCHEME, DEFAULT_SCHEME);

    /** What a generation is built from: the same again builds nothing. A theme is compared by identity. */
    private record Inputs(Map<String, String> base, Chain chain, @Nullable UiTheme scheme,
                          Map<String, String> overrides) {
    }

    /** A theme and what it extends, root first, and what cut that short: told once, when a generation is built. */
    private record Chain(List<UiTheme> links, @Nullable String problem) {
    }

    /** What the last generation was built from; null to build the next whatever it is. */
    @Nullable
    private Inputs applied = new Inputs(Map.of(), new Chain(List.of(), null), null, Map.of());

    /** The player's choices, followed; null until a host asks. */
    @Nullable
    private Connection following;

    /**
     * The player's own values for theme variables, over whatever theme is active, so they stay through a theme switch:
     * VS Code's {@code workbench.colorCustomizations}. One that names a variable no theme has yet is kept for one
     * that will.
     */
    private Map<String, String> overrides = Map.of();

    private UiThemeManager() {
        ThemeRegistry.CHANGES.subscribe(UiSequence.services(), () -> reread(false));
    }

    /** The theme of the generation published last: what a document reads, which a switch still in flight has not reached. */
    @Nullable
    public String activeThemeId() {
        return StyleContext.current().themeId();
    }

    /** As {@link #activeThemeId()}, for the editor scheme. */
    @Nullable
    public String activeSchemeId() {
        return StyleContext.current().schemeId();
    }

    /**
     * Adds the canonical stack to {@code engine} — idempotent, so a host that already added
     * {@link StyleSheet#DEFAULT} itself is not double-registered. App sheets go on after this,
     * where the caller adds them as before.
     */
    public void installInto(StyleEngine engine) {
        List<StyleSheet> present = engine.getSheets();
        boolean added = !present.contains(StyleContext.THEME);
        if (!present.contains(StyleSheet.DEFAULT)) engine.addStylesheet(StyleSheet.DEFAULT);
        if (added) engine.addStylesheet(StyleContext.THEME);
        if (!present.contains(StyleContext.SCHEME)) engine.addStylesheet(StyleContext.SCHEME);
        if (added) {
            CrystalGuiCore.LOGGER.info("theme stack installed into a style engine (sheets now {})",
                    engine.getSheets().size());
        }
    }

    /**
     * Puts in force what the player chose in {@link Preferences}, now and whenever they choose again: the theme, the
     * scheme and their token overrides. A host calls it for each document, before the document's first frame; only the
     * first call starts following.
     *
     * <ul>
     *   <li>No choice leaves what {@link #setTheme} put in force, else {@link #DEFAULT_THEME} and
     *       {@link #DEFAULT_SCHEME}. A choice that is not registered counts as none until it is.</li>
     *   <li>A {@link #setTheme} made later stands until the player makes another choice.</li>
     *   <li>Registers the built-in themes. Threads as {@link #setTheme}: from a document it is built after this
     *       returns.</li>
     * </ul>
     */
    public void followPreferences() {
        ThemeRegistry.registerBuiltins();
        synchronized (this) {
            if (following == null) {
                following = Preferences.PUBLISHED.changes().subscribe(UiSequence.services(), () -> reread(false));
            }
        }
        reread(false);
    }

    /**
     * Activates a registered theme until the player chooses another; {@code null} deactivates (back to the unthemed
     * base). Not kept: what a player picks is written to {@link Preferences}. False, with the reason logged and the
     * previous theme left standing, for an unknown id or an id that names a scheme.
     *
     * <p>Called from a document, the next generation is built on the services sequence and the answer is only
     * that the switch was accepted; every document, the caller's included, shows it at its next frame. Called from
     * any other thread it is built before this returns.</p>
     */
    public boolean setTheme(@Nullable String id) {
        return activate(theme, id);
    }

    /** As {@link #setTheme}, for the editor colour scheme — the independent second axis. */
    public boolean setScheme(@Nullable String id) {
        return activate(scheme, id);
    }

    private boolean activate(Axis axis, @Nullable String id) {
        UiTheme wanted = axis.find(id);
        if (id != null && wanted == null) {
            CrystalGuiCore.LOGGER.warn("UiThemeManager: no registered {} '{}' — keeping the one in force",
                    axis.role.name().toLowerCase(Locale.ROOT), id);
            return false;
        }
        build(() -> {
            axis.active = wanted;
            axis.decided = true;
            apply();
        });
        return true;
    }

    /**
     * Runs a change to the state this class owns where it cannot race: on the services sequence when asked from a
     * document's, so a document never builds a generation for the others, and on the caller's own thread otherwise.
     */
    private void build(Runnable change) {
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

    /**
     * Deactivates both axes, drops the overrides, stops following the preferences and publishes the pristine
     * generation. Nothing calls this by itself: a theme is process-wide, so a test that applies one changes what every
     * later test in the JVM resolves {@code var(--x, fallback)} to, and a fixture that asserts on style resets it.
     */
    public void resetForTesting() {
        build(() -> {
            if (following != null) following.disconnect();
            following = null;
            theme.clear();
            scheme.clear();
            overrides = Map.of();
            applied = null;
            apply();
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
        reread(true);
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
        boolean base = BASE_TABLE.equals(assetId);
        if (!base && !ThemeRegistry.reload(assetId)) return false;
        reread(base);
        return true;
    }

    /** Takes the registry, the player's choices and, for {@code base}, the base table as they are now. */
    private void reread(boolean base) {
        build(() -> {
            if (base && baseTable != null) baseTable = readBaseTable(baseTable);
            theme.reread();
            scheme.reread();
            if (following != null) {
                Preferences chosen = Preferences.PUBLISHED.latest().value();
                theme.restore(chosen.theme());
                scheme.restore(chosen.scheme());
                overrides = Map.copyOf(chosen.tokenOverrides());
            }
            apply();
        });
    }

    /** Publishes the next generation, unless it would be the last one again. */
    private void apply() {
        // With nothing active the table stays empty: the sheets on their fallbacks, not a half-bound base.
        boolean anything = theme.active != null || scheme.active != null || !overrides.isEmpty();
        UiTheme activeTheme = theme.active;
        UiTheme activeScheme = scheme.active;
        Inputs inputs = new Inputs(anything ? baseTable() : Map.of(), inheritanceChain(activeTheme), activeScheme,
                overrides);
        if (inputs.equals(applied)) return;
        List<UiTheme> chain = inputs.chain().links();
        if (inputs.chain().problem() != null) CrystalGuiCore.LOGGER.warn("UiThemeManager: {}", inputs.chain().problem());

        // Merge order (later wins): base ← root ancestor ← … ← theme ← scheme ← the user's own overrides
        LinkedHashMap<String, String> merged = new LinkedHashMap<>(inputs.base());
        for (UiTheme link : chain) merged.putAll(link.variables());
        if (activeScheme != null) merged.putAll(activeScheme.variables());
        merged.putAll(overrides);

        VariableTable table = VariableTable.of(merged);

        // One parse over the concatenated chain, root-first — cross-link source order falls out of
        // the single parse instead of needing rules renumbered by hand.
        StringBuilder themeCss = new StringBuilder();
        for (UiTheme link : chain) themeCss.append(link.source()).append('\n');
        StyleSheet themeRules = StyleSheet.parseTheme(themeCss.toString(),
                activeTheme == null ? "no theme" : "the theme " + activeTheme.id());
        StyleSheet schemeRules = StyleSheet.parseTheme(activeScheme == null ? "" : activeScheme.source(),
                activeScheme == null ? "no scheme" : "the scheme " + activeScheme.id());
        // The file-type icons are DRAWINGS, not tinted glyphs: a filled multi-colour shape cannot be recoloured
        // for the opposite ground, so the set follows the theme's declared kind. Unthemed keeps the dark set.
        boolean light = activeTheme != null && activeTheme.kind() == UiTheme.Kind.LIGHT;

        String themeId = activeTheme == null ? null : activeTheme.id();
        String schemeId = activeScheme == null ? null : activeScheme.id();
        StyleContext next = new StyleContext(table, themeRules, schemeRules, themeId, schemeId, light).prepared();
        StyleContext.PUBLISHED.update(old -> next);
        applied = inputs;

        // ONE LINE PER SWAP: a swap has several parts that can each be fine while the screen does not change
        // (the theme resolved to nothing, the table came out empty, a sheet parsed to no rules), and from
        // outside they are indistinguishable. Seen across the loader seam, where sheets resolve through the
        // resource manager and a swap that works in the harness can do nothing.
        CrystalGuiCore.LOGGER.info("theme swap: theme={} scheme={} vars={} themeRules={} schemeRules={}",
                themeId, schemeId, merged.size(),
                themeRules.getRules().size(), schemeRules.getRules().size());
    }

    /** The component-token derivation table, {@code themes/base.css} — loaded once, lazily. Sits
     * UNDER every theme in the merge, which is what makes a theme a delta rather than a
     * restatement. Missing (a stripped-down consumer) degrades to empty: every engine sheet
     * carries fallbacks, so nothing breaks — themes just lose the derived defaults. */
    @Nullable
    private Map<String, String> baseTable;

    private Map<String, String> baseTable() {
        if (baseTable == null) baseTable = readBaseTable(Map.of());
        return baseTable;
    }

    private static Map<String, String> readBaseTable(Map<String, String> otherwise) {
        String css = CgIO.loadSource(BASE_TABLE);
        if (css != null) return Map.copyOf(StyleSheet.themeVariables(css));
        CrystalGuiCore.LOGGER.warn("UiThemeManager: themes/base.css not found — {}", otherwise.isEmpty()
                ? "component-token derivations unavailable" : "keeping the derivations already loaded");
        return otherwise;
    }

    /**
     * Root-first {@code @extends} chain. A missing parent warns and truncates there (the child
     * still applies); a cycle warns and stops at the repeat. Cross-role extension is refused the
     * same way — a theme extending a scheme is a wiring mistake, not a feature.
     */
    private static Chain inheritanceChain(@Nullable UiTheme leaf) {
        ArrayDeque<UiTheme> links = new ArrayDeque<>();
        Set<String> seen = new HashSet<>();
        UiTheme current = leaf;
        String problem = null;
        while (current != null) {
            if (!seen.add(current.id())) {
                problem = "'@extends' cycle at '" + current.id() + "' — stopping the chain there";
                break;
            }
            links.addFirst(current);
            String parentId = current.parentId();
            if (parentId == null) break;
            UiTheme parent = ThemeRegistry.get(parentId);
            if (parent == null) {
                problem = "'" + current.id() + "' extends unregistered '" + parentId + "' — treating it as a root";
                break;
            }
            if (parent.role() != leaf.role()) {
                problem = "'" + current.id() + "' extends '" + parentId + "' across roles (" + parent.role() + " vs "
                        + leaf.role() + ") — refusing the parent";
                break;
            }
            current = parent;
        }
        return new Chain(new ArrayList<>(links), problem);
    }
}
