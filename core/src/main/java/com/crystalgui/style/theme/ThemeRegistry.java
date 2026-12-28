package com.crystalgui.style.theme;

import com.crystalgraphics.util.io.CgIO;
import com.crystalgui.CrystalGuiPlugin;
import com.crystalgui.CrystalGuiPlugins;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.core.async.Broadcast;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Every theme and editor colour scheme the process knows, by its declared {@code @id}.
 *
 * <p>A mod lists its themes in its {@link CrystalGuiPlugin}, and they're read on the client before the first
 * document's first frame:</p>
 *
 * <pre>{@code
 * add.theme("mymod:midnight").scheme("mymod:midnight");   // assets/mymod/ui/themes/, then ui/schemes/midnight.css
 * }</pre>
 *
 * <p>A theme that only exists once the game runs, such as one a player writes, is registered by name then:</p>
 *
 * <pre>{@code
 * ThemeRegistry.registerTheme("mymod:player-made");
 *
 * // A list of them, kept up to date
 * for (UiTheme theme : ThemeRegistry.themes()) rows.add(theme.id(), theme.displayName());
 * element.whileConnected(() -> ThemeRegistry.CHANGES.subscribe(this::rebuild));
 * }</pre>
 *
 * <ul>
 *   <li>Any thread, at any time. A theme the player chose, or an element was given, shows once it is registered.</li>
 *   <li>A file that does not parse is refused and the reason logged; the version before it stays. It is read again
 *       when it is saved in a dev run or on F3+T, so correcting it registers it, even the first time.</li>
 *   <li>Registering an id again replaces it. Where it is in use, by itself or through {@code @extends}, it shows.</li>
 *   <li>Nothing is found by scanning: a file is registered by name, as a scan is not the same on every loader.</li>
 *   <li>Listed in the order they were registered.</li>
 * </ul>
 */
public final class ThemeRegistry {

    /** Told the id of each theme or scheme registered or replaced, and of one whose file now declares another. */
    public static final Broadcast<String> CHANGES = Broadcast.create("themes");

    // Threads: synchronized, and iterated under its own lock.
    private static final Map<String, UiTheme> REGISTRY =
            Collections.synchronizedMap(new LinkedHashMap<>());

    /** What a file was registered as, and what it last held: null until it has parsed. */
    private record Origin(UiTheme.Role role, @Nullable UiTheme theme) {
    }

    /**
     * Every file registered by name, refused ones too, by its asset id ({@code mymod:ui/themes/midnight.css}): what a
     * reload reads again. Source text has no file, so it is never here.
     */
    // Threads: synchronized, and every read-then-write under its own lock.
    private static final Map<String, Origin> ORIGINS =
            Collections.synchronizedMap(new LinkedHashMap<>());

    private ThemeRegistry() {
    }

    /** Loads and registers a theme from {@code assets/{ns}/ui/themes/{path}.css}. False = refused, with the reason logged. */
    public static boolean registerTheme(String namespacedPath) {
        return registerAndShow(toAssetId(namespacedPath, "ui/themes/"), UiTheme.Role.THEME);
    }

    /** Loads and registers a scheme from {@code assets/{ns}/ui/schemes/{path}.css}. False = refused, with the reason logged. */
    public static boolean registerScheme(String namespacedPath) {
        return registerAndShow(toAssetId(namespacedPath, "ui/schemes/"), UiTheme.Role.SCHEME);
    }

    private static boolean registerAndShow(String assetId, UiTheme.Role role) {
        boolean registered = registerFile(assetId, role);
        if (registered) UiThemeManager.getInstance().registryChanged();
        return registered;
    }

    /** Registers from CSS text directly — the dev/test entry point. Role comes from the header. */
    public static boolean registerSource(String css) {
        UiTheme theme = parse(css, null, "<inline>");
        if (theme == null) return false;
        REGISTRY.put(theme.id(), theme);
        CHANGES.post(theme.id());
        UiThemeManager.getInstance().registryChanged();
        return true;
    }

    private static boolean builtinsRegistered;
    private static boolean listedRegistered;

    /**
     * Registers every theme and scheme a {@link CrystalGuiPlugin} listed, once. {@link UiThemeManager#followUserSettings}
     * calls it, so a host doesn't have to; a file that is missing or refused is logged, and the rest still register.
     */
    public static synchronized void registerListed() {
        if (listedRegistered) return;
        listedRegistered = true;
        boolean any = false;
        for (String theme : CrystalGuiPlugins.themes()) any |= registerFile(toAssetId(theme, "ui/themes/"), UiTheme.Role.THEME);
        for (String scheme : CrystalGuiPlugins.schemes()) any |= registerFile(toAssetId(scheme, "ui/schemes/"), UiTheme.Role.SCHEME);
        // ONCE, for all of them.
        if (any) UiThemeManager.getInstance().registryChanged();
    }

    /**
     * Registers the engine's shipped themes and schemes, once — call from any host that offers a theme
     * picker; {@code CgUiStart} does, on a worker. Not automatic: a consumer embedding the engine with
     * its own themes should not find ours in the dropdown uninvited. {@link #reloadAll} re-reads them.
     */
    public static synchronized void registerBuiltins() {
        if (builtinsRegistered) return;
        builtinsRegistered = true;
        registerFile(toAssetId("crystalgui:crystal-dark", "ui/themes/"), UiTheme.Role.THEME);
        registerFile(toAssetId("crystalgui:crystal-light", "ui/themes/"), UiTheme.Role.THEME);
        // Islands first, because registration order is what a picker lists in and these are the pair the
        // shipped themes suggest. Dark+/Light+ stay registered rather than being replaced: they are what a
        // VS Code user recognises, and the whole point of the second axis is that the choice is theirs.
        registerFile(toAssetId("crystalgui:islands-dark", "ui/schemes/"), UiTheme.Role.SCHEME);
        registerFile(toAssetId("crystalgui:islands-light", "ui/schemes/"), UiTheme.Role.SCHEME);
        registerFile(toAssetId("crystalgui:dark-plus", "ui/schemes/"), UiTheme.Role.SCHEME);
        registerFile(toAssetId("crystalgui:light-plus", "ui/schemes/"), UiTheme.Role.SCHEME);
        // Last because it is the outlier: Islands and Dark+ both keep a page calm and colour by
        // category, Eclipse Dark colours nearly every identifier by KIND. Registered rather than
        // omitted for the same reason Dark+ is — the choice is the user's.
        registerFile(toAssetId("crystalgui:eclipse-dark", "ui/schemes/"), UiTheme.Role.SCHEME);
        // ONCE, for all seven.
        UiThemeManager.getInstance().registryChanged();
    }

    @Nullable
    public static UiTheme get(String id) {
        return REGISTRY.get(id);
    }

    /** Every registered UI theme, in registration order. */
    public static List<UiTheme> themes() {
        return byRole(UiTheme.Role.THEME);
    }

    /** Every registered editor colour scheme, in registration order. */
    public static List<UiTheme> schemes() {
        return byRole(UiTheme.Role.SCHEME);
    }

    /** Every theme and scheme by id, as they are now. */
    static Map<String, UiTheme> snapshot() {
        synchronized (REGISTRY) {
            return Map.copyOf(REGISTRY);
        }
    }

    public static synchronized void resetForTesting() {
        builtinsRegistered = false;
        listedRegistered = false;
        REGISTRY.clear();
        ORIGINS.clear();
        UiThemeManager.getInstance().registryChanged();
    }

    /**
     * Re-reads every file registered by name. A theme in use is not shown again until
     * {@link UiThemeManager#reloadFromDisk()}, which calls this, or the next registration.
     *
     * @return how many files were read and accepted
     */
    public static int reloadAll() {
        Map<String, Origin> origins;
        synchronized (ORIGINS) {
            origins = new LinkedHashMap<>(ORIGINS);
        }
        int reloaded = 0;
        for (var entry : origins.entrySet()) {
            if (registerFile(entry.getKey(), entry.getValue().role())) reloaded++;
        }
        CrystalGuiCore.LOGGER.info("ThemeRegistry.reloadAll: re-read {} of {} theme file(s)",
                reloaded, origins.size());
        return reloaded;
    }

    /**
     * Re-reads one file, as {@link #reloadAll} does them all.
     *
     * <pre>{@code
     * ThemeRegistry.reload("mymod:ui/themes/midnight.css");
     * }</pre>
     *
     * @return whether it was read and accepted; false for a file nothing registered
     */
    static boolean reload(String assetId) {
        Origin origin = ORIGINS.get(assetId);
        return origin != null && registerFile(assetId, origin.role());
    }

    private static List<UiTheme> byRole(UiTheme.Role role) {
        List<UiTheme> matching = new ArrayList<>();
        synchronized (REGISTRY) {
            for (UiTheme theme : REGISTRY.values()) {
                if (theme.role() == role) matching.add(theme);
            }
        }
        return matching;
    }

    private static boolean registerFile(String assetId, UiTheme.Role role) {
        ORIGINS.putIfAbsent(assetId, new Origin(role, null));
        String css = CgIO.loadSource(assetId);
        if (css == null) {
            CrystalGuiCore.LOGGER.warn("ThemeRegistry: no file at '{}'", assetId);
            return false;
        }
        UiTheme theme = parse(css, role, assetId);
        if (theme == null) return false;
        String renamed = null;
        synchronized (ORIGINS) {
            Origin before = ORIGINS.put(assetId, new Origin(role, theme));
            UiTheme was = before == null ? null : before.theme();
            // Only while it is still this file's: another registration may have taken the id since.
            if (was != null && !was.id().equals(theme.id()) && REGISTRY.remove(was.id(), was)) renamed = was.id();
            REGISTRY.put(theme.id(), theme);
        }
        if (renamed != null) CHANGES.post(renamed);
        CHANGES.post(theme.id());
        return true;
    }

    /** {@code css} as a theme, or null when it is refused, with the reason logged. */
    @Nullable
    private static UiTheme parse(String css, @Nullable UiTheme.Role expected, String origin) {
        UiTheme theme;
        try {
            theme = UiTheme.parse(css);
        } catch (Exception e) {
            CrystalGuiCore.LOGGER.warn("ThemeRegistry: refusing '{}' — {}", origin, e.getMessage());
            return null;
        }
        if (expected != null && theme.role() != expected) {
            CrystalGuiCore.LOGGER.warn("ThemeRegistry: refusing '{}' — declared a {} where a {} was expected",
                    origin, theme.role(), expected);
            return null;
        }
        return theme;
    }

    /** {@code "namespace:path"} → {@code "namespace:ui/themes/path.css"} (or {@code ui/schemes/}). */
    private static String toAssetId(String namespacedPath, String dir) {
        int colon = namespacedPath.indexOf(':');
        String namespace = colon < 0 ? "crystalgui" : namespacedPath.substring(0, colon);
        String path = colon < 0 ? namespacedPath : namespacedPath.substring(colon + 1);
        return namespace + ":" + dir + path + ".css";
    }
}
