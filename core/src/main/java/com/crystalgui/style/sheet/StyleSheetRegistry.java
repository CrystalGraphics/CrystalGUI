package com.crystalgui.style.sheet;

import com.crystalgraphics.util.io.CgIO;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.style.theme.ThemeSet;
import com.crystalgui.style.StyleOrigin;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/**
 * Named stylesheet lookup by resource path — {@code StyleSheetRegistry.of("namespace:path")},
 * mirroring CrystalGraphics' {@code CgSpriteSheet}'s lazy-load shape. One
 * CSS file per path, at {@code assets/{namespace}/ui/styles/{path}.css}. A resource pack supplies a
 * theme simply by shipping a file at that path — no separate registration call needed.
 *
 * <pre>{@code
 * StyleSheet panel = StyleSheetRegistry.of("mymod:panel");      // assets/mymod/ui/styles/panel.css
 * StyleSheet sky = StyleSheetRegistry.of("@orrery:orrery");     // an editor project's src/main/resources/ui/styles/orrery.css
 * }</pre>
 */
public final class StyleSheetRegistry {

    /**
     * The key of {@link StyleSheet#DEFAULT}: {@code ui/styles/crystal.css}, which holds no rules of its own. It imports
     * one file for each component, in order.
     */
    static final String DEFAULT_SHEET = "crystalgui:crystal";
    
    private static final ConcurrentHashMap<String, StyleSheet> CACHE = new ConcurrentHashMap<>();

    /** Sheets that are not under {@code ui/styles/}, by their file. */
    private static final ConcurrentHashMap<String, StyleSheet> FILES = new ConcurrentHashMap<>();

    private StyleSheetRegistry() {
    }

    /**
     * The sheet made from the file {@code assetId}, wherever it is: read once by {@code parse}, and again in place when the
     * file is saved, as those of {@link #of} are.
     *
     * <pre>{@code
     * StyleSheet tags = StyleSheetRegistry.file("mymod:html/tags.css", css -> HtmlView.sheet(css, "mymod:html/tags.css"));
     * }</pre>
     */
    public static StyleSheet file(String assetId, Function<String, StyleSheet> parse) {
        return FILES.computeIfAbsent(assetId, id -> {
            String css = CgIO.loadSource(id);
            if (css == null) CrystalGuiCore.LOGGER.warn("StyleSheetRegistry: no stylesheet at '{}'", id);
            return parse.apply(css == null ? "" : css);
        });
    }

    /** Returns the parsed stylesheet for {@code namespacedPath}, or an empty (no-op) stylesheet if
     * missing/malformed — never {@code null}. A missing file is NOT cached (a
     * {@code computeIfAbsent} that answers null stores nothing), so it's retried on the
     * next call rather than staying permanently empty once the owning resource pack loads. */
    public static StyleSheet of(String namespacedPath) {
        StyleSheet sheet = CACHE.computeIfAbsent(namespacedPath, StyleSheetRegistry::load);
        return sheet != null ? sheet : StyleSheet.parse("", namespacedPath);
    }

    private static StyleSheet load(String namespacedPath) {
        StyleSheet.Source css = sourceOf(namespacedPath);
        if (css == null) {
            CrystalGuiCore.LOGGER.warn("StyleSheetRegistry: no stylesheet found for '{}'", namespacedPath);
            return null;
        }
        try {
            return StyleSheet.parse(css, StyleOrigin.STYLESHEET);
        } catch (Exception e) {
            CrystalGuiCore.LOGGER.warn("StyleSheetRegistry: failed to parse '{}': {}", namespacedPath, e.getMessage());
            return null;
        }
    }

    /** Every sheet read so far, which is every sheet a document is likely to install. */
    public static Collection<StyleSheet> loaded() {
        return List.copyOf(CACHE.values());
    }

    /** The text of the file {@code namespacedPath} names, or null when there is none. */
    @Nullable
    static StyleSheet.Source sourceOf(String namespacedPath) {
        String file = toResourcePath(namespacedPath);
        String css = CgIO.loadSource(file);
        return css == null ? null : StyleSheet.Source.of(css, namespacedPath, file);
    }

    /**
     * Re-reads every stylesheet loaded so far, <b>in place</b> — the hot-reload entry point.
     *
     * <p>Every sheet keeps its identity, so this reaches every window that has already registered one
     * without any of them re-registering.</p>
     *
     * <p><b>{@link StyleSheet#DEFAULT} needs refilling separately, and that is easy to get wrong.</b> It
     * looks like the cached {@code crystalgui:crystal} instance — {@code loadUserAgentSheet} does fetch it
     * from here — but it returns a <em>copy</em> of those rules at {@link com.crystalgui.style.StyleOrigin
     * #USER_AGENT}, because the cache holds sheets at the ordinary author origin. So refilling the cache
     * alone leaves the user-agent sheet on its original rules, and a reload would appear to work for every
     * theme while silently ignoring edits to the built-in files — the one file this is most often pointed
     * at. Caught by {@code StyleSheetHotReloadTest}, which asserted the identity that does not hold.</p>
     *
     * <p><b>This only re-reads the files. It does not restyle anything</b> — a sheet does not know which
     * windows use it, and walking every window from here would make a global cache reach into per-window
     * state. Call {@code StyleEngine.invalidateAllMatches()} on each live window afterwards, which is the
     * same pairing {@code addStylesheet} does inline.</p>
     *
     * <p><b>A file that has gone missing or stopped parsing keeps its previous rules</b>, with a warning.
     * The alternative is emptying the sheet, and an empty user-agent sheet lays every widget out at 0x0 —
     * so a stray keystroke mid-save would blank the window and read as the reload being broken rather than
     * as the file being momentarily unreadable. Editors write files non-atomically; this will be pointed
     * at a file that is being saved.</p>
     *
     * @return how many sheets were re-read successfully
     */
    public static int reloadAll() {
        int reloaded = 0;
        for (var entry : CACHE.entrySet()) if (reread(entry.getKey(), entry.getValue())) reloaded++;
        for (var entry : FILES.entrySet()) if (refill(entry.getKey(), entry.getValue(), file(entry.getKey()))) reloaded++;
        rereadUserAgent();
        // Every document adopts the sheets' new text at its next frame.
        ThemeSet.PUBLISHED.update(ThemeSet::renewed);
        CrystalGuiCore.LOGGER.info("StyleSheetRegistry.reloadAll: re-read {} of {} stylesheet(s)",
                reloaded, CACHE.size() + FILES.size());
        return reloaded;
    }

    /**
     * Re-reads the loaded sheets made from one file, any mod's, as {@link #reloadAll} does them all.
     *
     * <pre>{@code
     * StyleSheetRegistry.reload("mymod:ui/styles/panel.css");      // what hot reload does as it is saved
     * }</pre>
     *
     * @return whether a sheet was; false for a file no loaded sheet is made from, or one that does not parse
     */
    public static boolean reload(String assetId) {
        boolean reloaded = isFrom(assetId, DEFAULT_SHEET, StyleSheet.DEFAULT) && rereadUserAgent();
        for (var entry : CACHE.entrySet()) {
            if (isFrom(assetId, entry.getKey(), entry.getValue())) reloaded |= reread(entry.getKey(), entry.getValue());
        }
        for (var entry : FILES.entrySet()) {
            if (entry.getKey().equals(assetId) || entry.getValue().imports(assetId)) {
                reloaded |= refill(entry.getKey(), entry.getValue(), file(entry.getKey()));
            }
        }
        if (reloaded) ThemeSet.PUBLISHED.update(ThemeSet::renewed);
        return reloaded;
    }

    private static boolean isFrom(String assetId, String key, StyleSheet sheet) {
        return toResourcePath(key).equals(assetId) || sheet.imports(assetId);
    }

    private static boolean reread(String key, StyleSheet sheet) {
        return refill(key, sheet, sourceOf(key));
    }

    private static StyleSheet.Source file(String assetId) {
        String css = CgIO.loadSource(assetId);
        return css == null ? null : StyleSheet.Source.of(css, assetId, assetId);
    }

    private static boolean refill(String key, StyleSheet sheet, @Nullable StyleSheet.Source css) {
        if (css == null) {
            CrystalGuiCore.LOGGER.warn("StyleSheetRegistry: '{}' is unreadable; keeping the rules already loaded", key);
            return false;
        }
        try {
            sheet.refill(css);
            return true;
        } catch (Exception e) {
            CrystalGuiCore.LOGGER.warn("StyleSheetRegistry: '{}' failed to parse ({}); keeping the previous rules",
                    key, e.getMessage());
            return false;
        }
    }

    // Apart from the cache
    private static boolean rereadUserAgent() {
        StyleSheet.Source ua = sourceOf(DEFAULT_SHEET);
        if (ua == null) return false;
        try {
            StyleSheet.DEFAULT.refill(ua);
            return true;
        } catch (Exception e) {
            CrystalGuiCore.LOGGER.warn("StyleSheetRegistry: the user-agent sheet failed to parse ({}); keeping the "
                    + "previous rules", e.getMessage());
            return false;
        }
    }

    /** {@code "namespace:path"} -> {@code "namespace:ui/styles/path.css"}. */
    static String toResourcePath(String namespacedPath) {
        int colon = namespacedPath.indexOf(':');
        String namespace = colon < 0 ? "crystalgui" : namespacedPath.substring(0, colon);
        String path = colon < 0 ? namespacedPath : namespacedPath.substring(colon + 1);
        return namespace + ":ui/styles/" + path + ".css";
    }
}
