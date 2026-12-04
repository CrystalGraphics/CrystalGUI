package com.crystalgui.style.sheet;

import com.crystalgraphics.util.io.CgIO;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.style.theme.ThemeSet;
import com.crystalgui.style.StyleOrigin;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.List;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Named stylesheet lookup by resource path — {@code StyleSheetRegistry.of("namespace:path")},
 * mirroring CrystalGraphics' {@code CgSpriteSheet}'s lazy-load shape. One
 * CSS file per path, at {@code assets/{namespace}/ui/styles/{path}.css}. A resource pack supplies a
 * theme simply by shipping a file at that path — no separate registration call needed.
 */
public final class StyleSheetRegistry {

    /** The key {@link StyleSheet#DEFAULT} is built from — named so the two cannot drift apart. */
    static final String DEFAULT_SHEET = "crystalgui:default";

    /**
     * The user-agent sheet's parts, in concatenation order — <b>the one manifest</b>, read by
     * {@link #fetchSource} and by {@code StyleGovernanceTest}, so the build fails if a part is
     * renamed without both following.
     *
     * <p>default.css was split at its own section boundaries once it passed 6,000 lines
     * (plan/style-overhaul.md step 8) — a pure move, contiguous by construction so rule order across the
     * parts is exactly the old file's order. <b>Order here is load-bearing</b> the same way order
     * within a file is: equal-specificity ties fall to source order, and the concatenation IS the
     * source ({@code :disabled} after {@code :hover} being the classic casualty of a reorder).</p>
     */
    public static final List<String> DEFAULT_SHEET_PARTS = List.of(
            "crystalgui:ua/fonts",
            "crystalgui:ua/core",
            "crystalgui:ua/widgets",
            "crystalgui:ua/editor",
            "crystalgui:ua/overlays",
            "crystalgui:ua/config-kit",
            "crystalgui:ua/inspector",
            "crystalgui:ua/graph",
            "crystalgui:ua/workbench",
            "crystalgui:ua/panels",
            "crystalgui:ua/search",
            "crystalgui:ua/samples",
            "crystalgui:ua/uibuilder",
            "crystalgui:ua/profiler",
            "crystalgui:ua/vfxlab",
            "crystalgui:ua/cues",
            "crystalgui:ua/game",
            "crystalgui:ua/gallery",
            "crystalgui:ua/scene",
            // LAST, and deliberately: CrystalOS's window chrome contains widgets from every part above
            // it, so an equal-specificity tie between a frame's own rule and something inside the frame
            // resolves in favour of the frame. Nothing depends on that today -- every rule in the part is
            // tag- or child-scoped -- but `dialog .__close__` records what an accidental tie costs.
            "crystalgui:ua/desktop"
    );
    
    private static final ConcurrentHashMap<String, StyleSheet> CACHE = new ConcurrentHashMap<>();

    private StyleSheetRegistry() {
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

    /**
     * The source text behind a registry key — one file for everything except {@link #DEFAULT_SHEET},
     * which is the concatenation of {@link #DEFAULT_SHEET_PARTS} in manifest order.
     *
     * <p>A missing <em>part</em> warns and is skipped rather than blanking the whole sheet: every file
     * in the manifest is another chance for a packaging slip, and all-but-one of a user-agent sheet
     * keeps most of the UI functional while the log names what is gone — where an empty sheet lays
     * every widget out at 0x0 and points at nothing. (Counted "nine" until CrystalOS added a tenth,
     * which is the kind of number not worth restating in prose.)</p>
     */
    @Nullable
    static StyleSheet.Source sourceOf(String namespacedPath) {
        if (!DEFAULT_SHEET.equals(namespacedPath)) {
            String css = CgIO.loadSource(toResourcePath(namespacedPath));
            return css == null ? null : StyleSheet.Source.of(css, namespacedPath, toResourcePath(namespacedPath));
        }
        StringBuilder joined = new StringBuilder();
        TreeMap<Integer, String> names = new TreeMap<>(), files = new TreeMap<>();
        int line = 1;
        for (String part : DEFAULT_SHEET_PARTS) {
            String css = CgIO.loadSource(toResourcePath(part));
            if (css == null) {
                CrystalGuiCore.LOGGER.warn("StyleSheetRegistry: user-agent part '{}' is missing", part);
                continue;
            }
            names.put(line, part);
            files.put(line, toResourcePath(part));
            joined.append(css).append('\n');
            for (int i = 0; i < css.length(); i++) {
                if (css.charAt(i) == '\n') line++;
            }
            line++;
        }
        return names.isEmpty() ? null : new StyleSheet.Source(joined.toString(), names, files);
    }

    /**
     * Re-reads every stylesheet loaded so far, <b>in place</b> — the hot-reload entry point.
     *
     * <p>Every sheet keeps its identity, so this reaches every window that has already registered one
     * without any of them re-registering.</p>
     *
     * <p><b>{@link StyleSheet#DEFAULT} needs refilling separately, and that is easy to get wrong.</b> It
     * looks like the cached {@code crystalgui:default} instance — {@code loadUserAgentSheet} does fetch it
     * from here — but it returns a <em>copy</em> of those rules at {@link com.crystalgui.style.StyleOrigin
     * #USER_AGENT}, because the cache holds sheets at the ordinary author origin. So refilling the cache
     * alone leaves the user-agent sheet on its original rules, and a reload would appear to work for every
     * theme while silently ignoring edits to {@code default.css} — the one file this is most often pointed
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
        rereadUserAgent();
        // Every document adopts the sheets' new text at its next frame.
        ThemeSet.PUBLISHED.update(ThemeSet::renewed);
        CrystalGuiCore.LOGGER.info("StyleSheetRegistry.reloadAll: re-read {} of {} stylesheet(s)",
                reloaded, CACHE.size());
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
        boolean userAgent = false;
        for (String part : DEFAULT_SHEET_PARTS) userAgent |= toResourcePath(part).equals(assetId);
        boolean reloaded = userAgent && rereadUserAgent();
        for (var entry : CACHE.entrySet()) {
            String key = entry.getKey();
            if (DEFAULT_SHEET.equals(key) ? userAgent
                    : toResourcePath(key).equals(assetId) || entry.getValue().imports(assetId)) {
                reloaded |= reread(key, entry.getValue());
            }
        }
        if (reloaded) ThemeSet.PUBLISHED.update(ThemeSet::renewed);
        return reloaded;
    }

    private static boolean reread(String key, StyleSheet sheet) {
        StyleSheet.Source css = sourceOf(key);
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
