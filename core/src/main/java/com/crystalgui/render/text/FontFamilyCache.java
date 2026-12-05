package com.crystalgui.render.text;

import com.crystalgraphics.storage.web.CgWebUrl;
import com.crystalgraphics.text.cache.CgFontRegistry;
import com.crystalgraphics.api.font.CgFont;
import com.crystalgraphics.api.font.CgFontFamily;
import com.crystalgraphics.api.font.CgFontCapabilities;
import com.crystalgraphics.api.font.CgFontFamilyGroup;
import com.crystalgraphics.api.font.CgFontSelection;
import com.crystalgraphics.api.font.CgFontSource;
import com.crystalgraphics.api.font.CgFontKey;
import com.crystalgraphics.api.font.CgFontStyle;
import com.crystalgraphics.api.font.CgGenericFamily;
import com.crystalgraphics.api.font.CgSystemFontFace;
import com.crystalgraphics.api.font.CgSystemFonts;
import com.crystalgraphics.text.font.CodePointCoverage;
import com.crystalgraphics.util.io.CgIO;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.style.sheet.FontFaceRule;
import com.crystalgui.style.sheet.FontFaces;

import javax.annotation.Nullable;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * Resolves a {@code font-family} stack and a pixel size into a {@link CgFontFamily}, cached.
 *
 * <p>An entry is one of four things, as in a browser:</p>
 * <pre>{@code
 * font-family: "Quest Serif",                   // a family a stylesheet declares with @font-face
 *              "crystalgui:JetBrainsMono.ttf",  // a resource path: has ':' or '/', or a font extension
 *              "Cascadia Code",                 // an installed family, by name
 *              monospace;                       // a generic family: what this platform means by it
 * }</pre>
 *
 * <p>A declared or installed family is all its faces, and a styled span's weight and slant choose among them
 * ({@link #resolveGroup}); a declared family wins over an installed one of the same name, as in a browser.</p>
 *
 * <p>A declared family with {@code unicode-range} faces is one face in several files, each loaded, and fetched, only
 * once text needs a character of its range.</p>
 *
 * <p>The first entry that loads is the primary and the rest supply glyphs it lacks. Anything none
 * of them covers comes from the installed fonts, per script, so 日本語 and العربية draw under a
 * Latin-only stack the way they do in any application — see {@link CgSystemFonts}.</p>
 *
 * <p>An {@code @font-face}'s {@code src} on the web is fetched and sanitised first. Until it lands, text draws in the
 * next entry; then the caches empty and it is laid out again. An entry itself never names a web address or an absolute
 * file path: one that does is skipped with a warning.</p>
 *
 * <ul>
 *   <li>Cached by {@code (stack, targetPx)}; {@code UIText} relies on getting the same instance back.</li>
 *   <li>{@code -Dcrystalgui.font.systemFonts=false} turns off names, generic families and the implicit
 *       fallback, leaving resource paths. The tests run that way, so no result depends on the machine.</li>
 *   <li>A stack where nothing loads draws in the platform's sans-serif; with system fonts off it throws.</li>
 *   <li><b>Threads:</b> any. The three caches are concurrent maps, and a family is built at most once in effect
 *       (a race builds it twice and one wins); the locale and system fonts are volatile, and a change of locale
 *       clears the caches. Every document's sequence reads it at once.</li>
 *   <li>A generic is recognised quoted or not — the parser drops quotes — so {@code "serif"} is the
 *       generic, not a font named serif.</li>
 * </ul>
 */
public final class FontFamilyCache {

    private static final Map<String, CgFontFamily> CACHE = new ConcurrentHashMap<>();
    private static final Map<String, CgFontFamilyGroup> GROUP_CACHE = new ConcurrentHashMap<>();
    /** Resource fonts unsized, by weight and path: every size is taken from one reading of the file. */
    private static final Map<String, Optional<CgFont>> RESOURCE_FONTS = new ConcurrentHashMap<>();
    private static final Map<FaceKey, Optional<CgFont>> DECLARED_FONTS = new ConcurrentHashMap<>();

    /** One {@code @font-face} rule's font at a size. */
    private record FaceKey(FontFaceRule rule, int targetPx) {
    }

    /** {@link FontFaces#version()} when the caches were last emptied for it. */
    private static volatile int facesVersion = FontFaces.version();

    private static volatile CgSystemFonts systemFonts =
            Boolean.parseBoolean(System.getProperty("crystalgui.font.systemFonts", "true")) ? CgSystemFonts.get() : null;

    private static volatile Locale locale = Locale.getDefault();

    private FontFamilyCache() {
    }

    /**
     * Where family names, generic families and the implicit fallback come from; {@code null} turns
     * all three off. Clears the cache; a family resolved before keeps the fonts it had.
     *
     * <pre>{@code
     * FontFamilyCache.useSystemFonts(CgSystemFonts.of(List.of(fontsDirectory)));   // a test's own "installed" fonts
     * }</pre>
     */
    public static void useSystemFonts(@Nullable CgSystemFonts fonts) {
        systemFonts = fonts;
        CACHE.clear();
        GROUP_CACHE.clear();
        DECLARED_FONTS.clear();
        generation++;
    }

    /**
     * Changes whenever the cache is emptied, so a caller keeping what {@link #resolve} answered can keep it
     * exactly as long as the cache would have.
     *
     * <pre>{@code
     * if (stack != heldStack || px != heldPx || FontFamilyCache.generation() != heldGeneration) held = resolve(stack, px);
     * }</pre>
     */
    public static int generation() {
        dropIfFacesChanged();
        return generation;
    }

    /** A web font landed: what was built while it was missing is built again. */
    private static synchronized void arrived() {
        CACHE.clear();
        GROUP_CACHE.clear();
        DECLARED_FONTS.clear();
        generation++;
    }

    /** Empties the caches when a stylesheet declared, changed or dropped an {@code @font-face}. */
    private static void dropIfFacesChanged() {
        int now = FontFaces.version();
        if (now == facesVersion) return;
        synchronized (FontFamilyCache.class) {
            if (now == facesVersion) return;
            CACHE.clear();
            GROUP_CACHE.clear();
            DECLARED_FONTS.clear();
            facesVersion = now;
            generation++;
        }
    }

    private static volatile int generation;

    /**
     * The language the player reads; the desktop's screen pushes the game's here when it changes. It decides
     * how a Han character nothing in the stack covers is drawn — Japanese, Simplified, Traditional or
     * Korean — when its own text does not say. A change clears the cache; the same locale again is free.
     *
     * <pre>{@code
     * FontFamilyCache.useLocale(Locale.forLanguageTag("ja-JP"));
     * }</pre>
     */
    public static void useLocale(@Nullable Locale newLocale) {
        if (newLocale == null || newLocale.equals(locale)) {
            return;
        }
        locale = newLocale;
        CACHE.clear();
        GROUP_CACHE.clear();
        DECLARED_FONTS.clear();
        generation++;
    }

    /** The family for {@code stack} at {@code targetPx}; throws only when no font at all can be found. */
    public static CgFontFamily resolve(List<String> stack, int targetPx) {
        if (stack == null || stack.isEmpty()) {
            throw new IllegalArgumentException("stack must not be null/empty");
        }
        dropIfFacesChanged();
        return CACHE.computeIfAbsent(key(stack, targetPx), ignored -> {
            CgFontFamily built = build(stack, targetPx, CgFontStyle.REGULAR);
            warm(built, targetPx);
            return built;
        });
    }

    /**
     * Queues printable ASCII for a face the moment it first enters play.
     *
     * <p><b>Warming from a cache miss here, rather than from a list of stylesheets, because this is the
     * one place that knows a face is about to be drawn.</b> {@code UiPaintWarmup.warmGlyphs} reads
     * faces out of {@code StyleSheet.DEFAULT} alone, so anything a THEME introduces — {@code ore.css}'s
     * {@code Minecraft.otf}, say — was never warmed at all, and neither was any face that only a
     * theme or an application sheet names. Switching themes therefore dropped to bitmap fallbacks for
     * every glyph and stayed there for seconds while msdfgen caught up, in both directions.</p>
     *
     * <p>Measured before this, opening one page with large text: 40 distance-field misses on the frame
     * it appeared, zero distance-field batches, and about 420 frames to converge — during which text
     * draws from the bitmap tier, which carries no distance field and therefore no
     * {@code text-stroke}.</p>
     *
     * <p>Cheap to call on every miss: a miss is once per {@code (stack, size)} for the life of the
     * process, and {@code warmAscii} is fire-and-forget. Re-warming a face already warmed at another
     * size collapses onto the same distance-field entries and is dropped by the executor's dedup —
     * which is only true since {@code CgGlyphGenerationJob} started keying on the atlas entry a job
     * writes rather than on which font instance asked for it.</p>
     */
    private static void warm(CgFontFamily family, int targetPx) {
        if (family == null) return;
        try {
            CgFontRegistry.get().warmAscii(family.getPrimaryFont(), targetPx);
        } catch (RuntimeException | LinkageError broken) {
            // A warm that fails costs latency, never correctness: every glyph it did not reach is
            // generated on demand exactly as it would have been. @see CgFontRegistry#warmAscii
            CrystalGuiCore.LOGGER.warn("FontFamilyCache: glyph warm failed for "
                    + family.getPrimaryFont().getLogicalName(), broken);
        }
    }

    /**
     * The same stack as a {@link CgFontFamilyGroup}, for styled text. Bold and italic use a real face
     * when the primary is an installed family that has one, loaded the first time a span is bold or
     * italic. A resource path names one face: a variable one, as the shipped IBM Plex Sans is, draws
     * every weight on its {@code wght} axis, and a static one has its bold and italic synthesised.
     *
     * <p>Cached under {@link #resolve}'s key — {@code UIText} memoises its shaped paragraph on reference
     * equality, so a group rebuilt per call would re-shape every frame.</p>
     */
    /**
     * The families installed on this machine, by name — what a {@code font-family} may name besides a resource path.
     *
     * <pre>{@code
     * ConfigDescriptor.text("font", "Font").suggestions(FontFamilyCache::installedFamilies);
     * }</pre>
     *
     * <p>Empty when system fonts are off ({@code -Dcrystalgui.font.systemFonts=false}). The first call scans the
     * font directories; later ones read the index.</p>
     */
    public static List<String> installedFamilies() {
        CgSystemFonts fonts = systemFonts;
        return fonts == null ? List.of() : fonts.families();
    }

    public static CgFontFamilyGroup resolveGroup(List<String> stack, int targetPx) {
        dropIfFacesChanged();
        CgFontFamily regular = resolve(stack, targetPx);
        return GROUP_CACHE.computeIfAbsent(key(stack, targetPx), ignored -> group(stack, targetPx, regular));
    }

    /** The faces of the stack's first entry that draws, each with the rest of the stack behind it. */
    private static CgFontFamilyGroup group(List<String> stack, int targetPx, CgFontFamily regular) {
        CgSystemFonts fonts = systemFonts;
        for (int i = 0; i < stack.size(); i++) {
            String entry = stack.get(i);
            List<String> rest = stack.subList(i + 1, stack.size());
            List<FontFaceRule> declared = FontFaces.family(entry);
            if (!declared.isEmpty()) {
                List<CgFontFamilyGroup.Face> faces = new ArrayList<>();
                if (ranged(declared)) {
                    // Rules of one weight and style are one face between them
                    Set<CgFontCapabilities> seen = new HashSet<>();
                    for (FontFaceRule rule : declared) {
                        if (!seen.add(rule.capabilities())) continue;
                        faces.add(CgFontFamilyGroup.Face.lazy(rule.capabilities(), rule.italic(), () -> behind(
                                segments(declared, rule.capabilities(), targetPx, fonts), rest, targetPx,
                                styleOf(rule.capabilities()), fonts)));
                    }
                } else {
                    for (FontFaceRule rule : declared) {
                        faces.add(CgFontFamilyGroup.Face.lazy(rule.capabilities(), rule.italic(), () -> {
                            CgFont font = declaredFont(rule, targetPx, fonts);
                            return font == null ? null : behind(List.of(new CgFontSource(font)), rest, targetPx,
                                    styleOf(rule.capabilities()), fonts);
                        }));
                    }
                }
                return CgFontFamilyGroup.of(faces);
            }
            if (isResourcePath(entry)) {
                if (!isAPlace(entry) && loadResource(entry, targetPx, CgFontStyle.REGULAR) != null) return CgFontFamilyGroup.ofRegular(regular);
                continue;
            }
            if (fonts == null) continue;
            if (CgGenericFamily.fromCss(entry) != null) {
                return CgFontFamilyGroup.lazy(regular, style -> {
                    CgFontFamily styled = build(stack, targetPx, style);
                    // The same primary instance means the generic has no such face; synthesis answers then.
                    return styled.getPrimaryFont() != regular.getPrimaryFont() ? styled : null;
                });
            }
            List<CgSystemFontFace> installed = fonts.family(entry);
            if (!installed.isEmpty()) {
                List<CgFontFamilyGroup.Face> faces = new ArrayList<>();
                for (CgSystemFontFace face : installed) {
                    float slope = face.isItalic() ? CgFontCapabilities.ITALIC_SLOPE : 0f;
                    CgFontCapabilities can = new CgFontCapabilities(face.getMinWeight(), face.getMaxWeight(), slope, slope);
                    faces.add(CgFontFamilyGroup.Face.lazy(can, face.isItalic(), () -> {
                        CgFontStyle style = styleOf(can);
                        return behind(List.of(new CgFontSource(fonts.load(face, style, targetPx))), rest, targetPx, style, fonts);
                    }));
                }
                return CgFontFamilyGroup.of(faces);
            }
        }
        return CgFontFamilyGroup.ofRegular(regular);
    }

    /** {@code face}, then every entry of {@code rest} that loads at {@code style}, then the installed fonts. */
    @Nullable
    private static CgFontFamily behind(List<CgFontSource> face, List<String> rest, int targetPx, CgFontStyle style,
                                       @Nullable CgSystemFonts fonts) {
        List<CgFontSource> sources = new ArrayList<>(face);
        Set<CgFontKey> keys = new HashSet<>();
        for (CgFontSource source : face) {
            if (!source.isDeferred()) keys.add(source.getKey());
        }
        for (String entry : rest) add(sources, keys, entry, targetPx, style, fonts);
        if (!anyLoaded(sources)) return null;
        CgFontFamily family = CgFontFamily.ordered(sources);
        return fonts == null ? family : family.withFallback(fonts.fallback(locale));
    }

    private static boolean anyLoaded(List<CgFontSource> sources) {
        for (CgFontSource source : sources) {
            if (!source.isDeferred()) return true;
        }
        return false;
    }

    /** Whether any of a family's faces is limited by {@code unicode-range}. */
    private static boolean ranged(List<FontFaceRule> rules) {
        for (FontFaceRule rule : rules) {
            if (rule.range() != null) return true;
        }
        return false;
    }

    /**
     * The files of the face with {@code capabilities}, last declared first, as CSS tries them. The one drawing a space
     * is loaded now, for the line's metrics; the rest when a character of theirs is first asked for.
     */
    private static List<CgFontSource> segments(List<FontFaceRule> rules, CgFontCapabilities capabilities, int targetPx,
                                               @Nullable CgSystemFonts fonts) {
        List<CgFontSource> out = new ArrayList<>();
        boolean primary = false;
        for (int i = rules.size() - 1; i >= 0; i--) {
            FontFaceRule rule = rules.get(i);
            if (!rule.capabilities().equals(capabilities)) continue;
            CodePointCoverage range = rule.range() != null ? rule.range() : EVERY_CHARACTER;
            if (!primary && range.contains(' ')) {
                CgFont font = declaredFont(rule, targetPx, fonts);
                if (font != null) {
                    out.add(new CgFontSource(font).limitedTo(rule.range()));
                    primary = true;
                    continue;
                }
            }
            out.add(CgFontSource.deferred(range, rule.family(), px -> declaredFont(rule, px, fonts)));
        }
        return out;
    }

    private static final CodePointCoverage EVERY_CHARACTER =
            new CodePointCoverage.Builder().add(0, Character.MAX_CODE_POINT).build();

    /** What {@code entry} adds to a stack's faces: nothing, a font, or a ranged family's files. */
    private static void add(List<CgFontSource> sources, Set<CgFontKey> keys, String entry, int targetPx,
                            CgFontStyle style, @Nullable CgSystemFonts fonts) {
        List<FontFaceRule> declared = FontFaces.family(entry);
        if (ranged(declared)) {
            CgFontCapabilities best = bestOf(declared, style);
            if (best == null) return;
            for (CgFontSource source : segments(declared, best, targetPx, fonts)) {
                if (source.isDeferred() || keys.add(source.getKey())) sources.add(source);
            }
            return;
        }
        CgFont font = load(entry, targetPx, style, fonts);
        if (font == null) {
            // A missing asset has warned already; an absent installed family is ordinary.
            CrystalGuiCore.LOGGER.debug("FontFamilyCache: font-family entry did not load, trying the next: {}", entry);
        } else if (keys.add(font.getKey())) {
            sources.add(new CgFontSource(font));
        }
    }

    @Nullable
    private static CgFontCapabilities bestOf(List<FontFaceRule> rules, CgFontStyle style) {
        List<CgFontCapabilities> candidates = new ArrayList<>();
        for (FontFaceRule rule : rules) candidates.add(rule.capabilities());
        CgFontCapabilities wanted = CgFontCapabilities.of(style);
        int best = CgFontSelection.best(candidates, wanted.minWeight(), wanted.minSlope());
        return best < 0 ? null : candidates.get(best);
    }

    /** The style whose loaded instance stands for a face: bold from 600, italic from 14 degrees. */
    private static CgFontStyle styleOf(CgFontCapabilities can) {
        boolean bold = can.minWeight() >= CgFontFamilyGroup.BOLD_THRESHOLD;
        boolean italic = can.minSlope() >= CgFontCapabilities.ITALIC_SLOPE;
        return bold ? (italic ? CgFontStyle.BOLD_ITALIC : CgFontStyle.BOLD) : (italic ? CgFontStyle.ITALIC : CgFontStyle.REGULAR);
    }

    /** The face of a declared family that best draws {@code style}, loaded; null when none of its faces loads. */
    @Nullable
    private static CgFont declaredFont(List<FontFaceRule> rules, int targetPx, CgFontStyle style, @Nullable CgSystemFonts fonts) {
        List<CgFontCapabilities> candidates = new ArrayList<>();
        for (FontFaceRule rule : rules) candidates.add(rule.capabilities());
        CgFontCapabilities wanted = CgFontCapabilities.of(style);
        while (true) {
            int best = CgFontSelection.best(candidates, wanted.minWeight(), wanted.minSlope());
            if (best < 0) return null;
            CgFont font = declaredFont(rules.get(best), targetPx, fonts);
            if (font != null) return font;
            candidates.set(best, null);
        }
    }

    /** One {@code @font-face}'s font: the first of its sources that loads. */
    @Nullable
    private static CgFont declaredFont(FontFaceRule rule, int targetPx, @Nullable CgSystemFonts fonts) {
        // A web source on its way is waited for, as a browser waits: the sources after it are not tried meanwhile,
        // and nothing is kept
        for (FontFaceRule.Source source : rule.sources()) {
            if (source.local() || !CgWebUrl.is(source.name())) break;
            WebFonts.Entry web = WebFonts.of(source.name(), FontFamilyCache::arrived);
            if (web.pending()) return null;
            if (web.bytes() != null) break;
        }
        return DECLARED_FONTS.computeIfAbsent(new FaceKey(rule, targetPx), key -> {
            CgFontStyle style = styleOf(rule.capabilities());
            for (FontFaceRule.Source source : rule.sources()) {
                CgFont font = null;
                if (!source.local()) {
                    font = loadResource(source.name(), targetPx, style);
                } else if (fonts != null) {
                    CgSystemFontFace face = fonts.find(source.name(), style);
                    font = face == null ? null : fonts.load(face, style, targetPx);
                }
                if (font != null) return Optional.of(font);
            }
            CrystalGuiCore.LOGGER.warn("{}:{} No source of the @font-face for '{}' loads", rule.place().sheet(),
                    rule.place().line(), rule.family());
            return Optional.empty();
        }).orElse(null);
    }

    private static CgFontFamily build(List<String> stack, int targetPx, CgFontStyle style) {
        CgSystemFonts fonts = systemFonts;
        List<CgFontSource> sources = new ArrayList<>();
        Set<CgFontKey> keys = new HashSet<>();
        for (String entry : stack) add(sources, keys, entry, targetPx, style, fonts);
        if (!anyLoaded(sources) && fonts != null) {
            CgSystemFontFace sans = fonts.generic(CgGenericFamily.SANS_SERIF, style);
            if (sans != null) {
                sources.add(new CgFontSource(fonts.load(sans, style, targetPx)));
            }
        }
        if (!anyLoaded(sources) && stack.stream().anyMatch(entry -> !FontFaces.family(entry).isEmpty())) {
            // A web font on its way, with no installed font to stand in
            CgFont standIn = loadResource(STAND_IN, targetPx, style);
            if (standIn != null) sources.add(new CgFontSource(standIn));
        }
        if (!anyLoaded(sources)) {
            throw new IllegalStateException("FontFamilyCache: no font-family entry could be loaded: " + stack);
        }
        CgFontFamily family = CgFontFamily.ordered(sources);
        return fonts == null ? family : family.withFallback(fonts.fallback(locale));
    }

    private static CgFont load(String entry, int targetPx, CgFontStyle style, @Nullable CgSystemFonts fonts) {
        List<FontFaceRule> declared = FontFaces.family(entry);
        if (!declared.isEmpty()) {
            return declaredFont(declared, targetPx, style, fonts);
        }
        if (isResourcePath(entry)) {
            if (!isAPlace(entry)) return loadResource(entry, targetPx, style);
            CrystalGuiCore.LOGGER.warn("FontFamilyCache: font-family '{}' is not read: name a web address or a file on "
                    + "disk in an @font-face src url()", entry);
            return null;
        }
        if (fonts == null) {
            return null;
        }
        CgGenericFamily generic = CgGenericFamily.fromCss(entry);
        CgSystemFontFace face = generic != null ? fonts.generic(generic, style) : fonts.find(entry, style);
        if (face == null) {
            return null;
        }
        try {
            return fonts.load(face, style, targetPx);
        } catch (RuntimeException e) {
            CrystalGuiCore.LOGGER.warn("FontFamilyCache: installed font '{}' failed to load: {}", face, e.getMessage());
            return null;
        }
    }

    // A font-family value carries no origin (a server's sheet, var(), an inline style), so none of them may reach the
    // web or this machine's disk through one; @font-face src does, resolved where the sheet is read
    private static boolean isAPlace(String entry) {
        return CgWebUrl.is(entry) || entry.startsWith("//") || entry.startsWith("\\\\") || new File(entry).isAbsolute();
    }

    /** A path to a font file rather than a family name: {@code crystalgui:IBMPlexSans.ttf}, {@code C:/x.ttf}, {@code x.otf}. */
    public static boolean isResourcePath(String entry) {
        String lower = entry.toLowerCase(Locale.ROOT);
        return entry.indexOf(':') >= 0 || entry.indexOf('/') >= 0 || entry.indexOf('\\') >= 0
                || lower.endsWith(".ttf") || lower.endsWith(".otf") || lower.endsWith(".ttc") || lower.endsWith(".otc");
    }

    /**
     * A resource font at {@code targetPx}. A variable one is instanced at the style's weight (400, or 700 for bold), as an
     * installed variable face is, since its default instance may be its thinnest; a static one is its one face whatever
     * the style.
     */
    private static CgFont loadResource(String path, int targetPx, CgFontStyle style) {
        int weight = style == CgFontStyle.BOLD || style == CgFontStyle.BOLD_ITALIC ? 700 : 400;
        byte[] web = null;
        if (CgWebUrl.is(path)) {
            web = WebFonts.of(path, FontFamilyCache::arrived).bytes();
            if (web == null) return null;                 // on its way, or refused: not kept
        }
        byte[] fetched = web;
        return RESOURCE_FONTS.computeIfAbsent(weight + "@" + path,
                ignored -> Optional.ofNullable(fetched != null ? fromBytes(fetched, path, weight)
                        : readResource(path, weight)))
                .map(font -> font.atSize(targetPx)).orElse(null);
    }

    private static final String STAND_IN = "crystalgui:IBMPlexSans.ttf";

    private static CgFont fromBytes(byte[] bytes, String path, int weight) {
        try {
            if (CgFont.hasWeightAxis(bytes)) return CgFont.loadAtWeight(bytes, path, weight);
            return CgFont.load(bytes, path, CgFontStyle.REGULAR);
        } catch (RuntimeException broken) {
            CrystalGuiCore.LOGGER.warn("FontFamilyCache: font '{}' does not load: {}", path, broken.getMessage());
            return null;
        }
    }

    /**
     * The asset a {@code font-family} entry names: {@code mymod:Title.ttf} is {@code assets/mymod/ui/fonts/Title.ttf},
     * as a theme's id names a file under {@code ui/themes/} and a sheet's under {@code ui/styles/}. Anything else, such
     * as a path on disk, is itself.
     *
     * <pre>{@code
     * FontFamilyCache.assetPath("crystalgui:IBMPlexSans.ttf");        // "crystalgui:ui/fonts/IBMPlexSans.ttf"
     * FontFamilyCache.assetPath("mymod:brand/Title.otf");             // "mymod:ui/fonts/brand/Title.otf"
     * FontFamilyCache.assetPath("C:/Windows/Fonts/arial.ttf");        // unchanged: a drive letter is no namespace
     * }</pre>
     */
    public static String assetPath(String entry) {
        int colon = entry.indexOf(':');
        if (colon < 2 || !NAMESPACE.matcher(entry.substring(0, colon)).matches()) return entry;
        return entry.substring(0, colon) + ":ui/fonts/" + entry.substring(colon + 1);
    }

    /** A namespace as Minecraft spells one; two characters at least, so a Windows drive letter is not one. */
    private static final Pattern NAMESPACE = Pattern.compile("[a-z0-9_.-]{2,}");

    private static CgFont readResource(String path, int weight) {
        InputStream in = CgIO.openStream(assetPath(path));
        if (in == null) {
            CrystalGuiCore.LOGGER.warn("FontFamilyCache: font asset not found: {}", path);
            return null;
        }
        try {
            return fromBytes(readAllBytes(in), path, weight);
        } catch (IOException e) {
            CrystalGuiCore.LOGGER.warn("FontFamilyCache: failed to read font asset '{}': {}", path, e.getMessage());
            return null;
        } finally {
            try {
                in.close();
            } catch (IOException ignored) {
                // a read-only stream failing to close changes nothing about what was read
            }
        }
    }

    private static String key(List<String> stack, int targetPx) {
        return targetPx + "@" + String.join(",", stack);
    }

    private static byte[] readAllBytes(InputStream in) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) != -1) {
            bos.write(buf, 0, n);
        }
        return bos.toByteArray();
    }
}
