package com.crystalgui.render.text;

import com.crystalgraphics.storage.web.CgDataUrl;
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
import com.crystalgraphics.api.text.CgFontFeature;
import com.crystalgui.style.property.Shorthand;
import com.crystalgui.style.property.Shorthands;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.text.font.FontFeatures;
import com.crystalgui.style.property.visual.text.font.FontVariations;
import com.crystalgui.style.sheet.StyleRule;
import com.crystalgui.style.sheet.FontFaceRule;
import com.crystalgui.style.sheet.FontFaces;

import javax.annotation.Nullable;
import java.io.ByteArrayOutputStream;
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
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.LongSupplier;

/**
 * Resolves a {@code font-family} stack and a pixel size into a {@link CgFontFamily}, cached.
 *
 * <p>An entry is one of three things, as in a browser:</p>
 * <pre>{@code
 * font-family: "Quest Serif",      // a family a stylesheet declares with @font-face
 *              "Cascadia Code",    // an installed family, by name
 *              monospace;          // a generic family: what this platform means by it
 * }</pre>
 *
 * <p>Never a file: one comes in through {@code @font-face src}, which names it and can be held to where its sheet came
 * from. An entry that is a path is skipped with a warning.</p>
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
 * next entry; then the caches empty and it is laid out again.</p>
 *
 * <ul>
 *   <li>Cached by {@code (stack, targetPx)}; {@code UIText} relies on getting the same instance back.</li>
 *   <li>{@code -Dcrystalgui.font.systemFonts=false} turns off installed names, generic families and the implicit
 *       fallback, leaving declared families. The tests run that way, so no result depends on the machine.</li>
 *   <li>A stack where nothing loads draws in the platform's sans-serif, else the shipped IBM Plex Sans.</li>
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
    /** When a web face was first asked for while it was still on its way: what {@code font-display} counts from. */
    private static final Map<FontFaceRule, Long> FIRST_ASKED = new ConcurrentHashMap<>();
    /** Web faces whose {@code font-display} period ended before they arrived: text keeps its fallback for good. */
    private static final Set<FontFaceRule> ABANDONED = ConcurrentHashMap.newKeySet();
    /** How long {@code font-display: optional} waits for a face, and {@code fallback} for it to be swapped in. */
    private static final long OPTIONAL_NANOS = 100_000_000L, FALLBACK_NANOS = 3_000_000_000L;
    /** {@code font-display: block}'s period, in which text is drawn invisible, its room kept. */
    private static final long BLOCK_NANOS = 3_000_000_000L;
    /** When each {@code font-display: block} face's period ends, while its web font is still on its way. */
    private static final Map<FontFaceRule, Long> BLOCKED_UNTIL = new ConcurrentHashMap<>();
    // Threads: written by tests before any document runs, read by frames
    private static volatile LongSupplier clock = System::nanoTime;
    private static volatile boolean held;

    /** Test seam: the clock {@code font-display} counts on. */
    static void useClock(LongSupplier nanos) {
        clock = nanos;
    }

    /** Test seam: every web font is on its way for as long as this is set, however fast it would arrive. */
    static void holdWebFonts(boolean on) {
        held = on;
        BLOCKED_UNTIL.clear();
        FIRST_ASKED.clear();
        ABANDONED.clear();
        arrived();
    }

    /**
     * Whether a web font that some text has asked for is still on its way, a {@code data:} one included. Until it lands,
     * that text is drawn in its fallback. A font that can't be loaded stops counting.
     *
     * <pre>{@code
     * document.frame(delta, 800, 600);                  // text asks for its fonts
     * if (!FontFamilyCache.webFontsPending()) capture();
     * }</pre>
     *
     * <p>A font that has just landed is in the next frame's text, so draw one more before a picture is taken.</p>
     */
    public static boolean webFontsPending() {
        return held || WebFonts.pending();
    }

    /**
     * Whether text in {@code stack} is drawn invisible now: a {@code font-display: block} face of it is still on its
     * way and its first three seconds have not passed. The text keeps its room, in the fallback.
     */
    public static boolean blocksText(List<String> stack) {
        if (BLOCKED_UNTIL.isEmpty()) return false;
        long now = clock.getAsLong();
        for (String entry : stack) {
            for (FontFaceRule rule : FontFaces.family(entry)) {
                Long until = BLOCKED_UNTIL.get(rule);
                if (until != null && now < until) return true;
            }
        }
        return false;
    }

    /** One {@code @font-face} rule's font at a size. */
    private record FaceKey(FontFaceRule rule, float targetPx) {
    }

    /** {@link FontFaces#version()} last seen, and {@link FontFaces#replaced()} the caches were last emptied for. */
    private static volatile int facesVersion = FontFaces.version(), facesReplaced = FontFaces.replaced();
    /** A number for each set of faces a page has seen behind a name, for the cache's keys. */
    private static final Map<List<FontFaceRule>, Integer> FACE_SETS = new ConcurrentHashMap<>();
    private static final AtomicInteger NEXT_FACE_SET = new AtomicInteger();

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
        FIRST_ASKED.clear();
        ABANDONED.clear();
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
        if (!BLOCKED_UNTIL.isEmpty()) endBlockPeriods();
        return generation;
    }

    /** A block period that has passed shows its text: what was laid out and painted is made again. */
    private static synchronized void endBlockPeriods() {
        long now = clock.getAsLong();
        boolean ended = BLOCKED_UNTIL.values().removeIf(until -> now >= until);
        if (ended) generation++;
    }

    /** A web font landed: what was built while it was missing is built again. */
    private static synchronized void arrived() {
        BLOCKED_UNTIL.clear();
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
            // A sheet that only declares more changes no key already cached: the faces are part of it
            if (facesReplaced != FontFaces.replaced()) {
                facesReplaced = FontFaces.replaced();
                CACHE.clear();
                GROUP_CACHE.clear();
                DECLARED_FONTS.clear();
                FIRST_ASKED.clear();
                ABANDONED.clear();
                FACE_SETS.clear();
            }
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

    /**
     * {@code family} with its fallback fonts chosen for text in {@code language}, a BCP 47 tag: Japanese faces for Han
     * characters under {@code ja}, whatever the player reads. The family itself for an empty tag or the player's own.
     */
    public static CgFontFamily inLanguage(CgFontFamily family, String language) {
        CgSystemFonts fonts = systemFonts;
        if (fonts == null || language.isEmpty()) return family;
        Locale wanted = Locale.forLanguageTag(language);
        return wanted.equals(locale) ? family : family.withFallback(fonts.fallback(wanted));
    }

    /** The family for {@code stack} at {@code targetPx}; throws only when no font at all can be found. */
    public static CgFontFamily resolve(List<String> stack, float targetPx) {
        return resolve(stack, targetPx, 1f);
    }

    /** {@link #resolve(List, int)} for an element's {@code font-stretch}, as a fraction of normal. */
    static CgFontFamily resolve(List<String> stack, float targetPx, float width) {
        if (stack == null || stack.isEmpty()) {
            throw new IllegalArgumentException("stack must not be null/empty");
        }
        dropIfFacesChanged();
        return CACHE.computeIfAbsent(key(stack, targetPx, width), ignored -> {
            CgFontFamily built = build(stack, targetPx, CgFontStyle.REGULAR, width);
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
     * {@code stroke}.</p>
     *
     * <p>Cheap to call on every miss: a miss is once per {@code (stack, size)} for the life of the
     * process, and {@code warmAscii} is fire-and-forget. Re-warming a face already warmed at another
     * size collapses onto the same distance-field entries and is dropped by the executor's dedup —
     * which is only true since {@code CgGlyphGenerationJob} started keying on the atlas entry a job
     * writes rather than on which font instance asked for it.</p>
     */
    private static void warm(CgFontFamily family, float targetPx) {
        if (family == null) return;
        try {
            // One between whole sizes is a page's own, among many: its glyphs are made as they are drawn
            if (targetPx != (int) targetPx) return;
            CgFontRegistry.get().warmAscii(family.getPrimaryFont(), (int) targetPx);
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

    public static CgFontFamilyGroup resolveGroup(List<String> stack, float targetPx) {
        return resolveGroup(stack, targetPx, 1f);
    }

    static CgFontFamilyGroup resolveGroup(List<String> stack, float targetPx, float width) {
        dropIfFacesChanged();
        CgFontFamily regular = resolve(stack, targetPx, width);
        return GROUP_CACHE.computeIfAbsent(key(stack, targetPx, width), ignored -> group(stack, targetPx, width, regular));
    }

    /** The faces of the stack's first entry that draws, each with the rest of the stack behind it. */
    private static CgFontFamilyGroup group(List<String> stack, float targetPx, float width, CgFontFamily regular) {
        CgSystemFonts fonts = systemFonts;
        for (int i = 0; i < stack.size(); i++) {
            String entry = stack.get(i);
            List<String> rest = stack.subList(i + 1, stack.size());
            List<FontFaceRule> declared = declared(entry, width);
            if (!declared.isEmpty()) {
                // Nothing here will ever load: the stack goes on, so bold and italic are the next entry's
                if (absent(declared, fonts)) continue;
                List<CgFontFamilyGroup.Face> faces = new ArrayList<>();
                if (ranged(declared)) {
                    // Rules of one weight and style are one face between them
                    Set<CgFontCapabilities> seen = new HashSet<>();
                    for (FontFaceRule rule : declared) {
                        if (!seen.add(rule.capabilities())) continue;
                        faces.add(CgFontFamilyGroup.Face.lazy(rule.capabilities(), rule.italic(), () -> behind(
                                segments(declared, rule.capabilities(), targetPx, fonts), rest, targetPx,
                                styleOf(rule.capabilities()), width, fonts)));
                    }
                } else {
                    for (FontFaceRule rule : declared) {
                        faces.add(CgFontFamilyGroup.Face.lazy(rule.capabilities(), rule.italic(), () -> {
                            CgFont font = declaredFont(rule, targetPx, fonts);
                            return font == null ? null : behind(List.of(sourceOf(rule, font, targetPx)), rest, targetPx,
                                    styleOf(rule.capabilities()), width, fonts);
                        }));
                    }
                }
                // None of them may load: the rest of the stack answers then
                return CgFontFamilyGroup.of(faces).otherwise(() -> regular);
            }
            if (isAFile(entry)) continue;
            if (fonts == null) continue;
            if (CgGenericFamily.fromCss(entry) != null) {
                return CgFontFamilyGroup.lazy(regular, style -> {
                    CgFontFamily styled = build(stack, targetPx, style, width);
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
                        return behind(List.of(new CgFontSource(fonts.load(face, style, targetPx))), rest, targetPx, style, width, fonts);
                    }));
                }
                return CgFontFamilyGroup.of(faces);
            }
        }
        return CgFontFamilyGroup.ofRegular(regular);
    }

    /** Whether every source of every rule is a {@code local()} that is not installed. */
    private static boolean absent(List<FontFaceRule> rules, @Nullable CgSystemFonts fonts) {
        for (FontFaceRule rule : rules) {
            for (FontFaceRule.Source source : rule.sources()) {
                if (!source.local() || fonts != null && fonts.find(source.name(), styleOf(rule.capabilities())) != null) {
                    return false;
                }
            }
        }
        return true;
    }

    /** {@code face}, then every entry of {@code rest} that loads at {@code style}, then the installed fonts. */
    @Nullable
    private static CgFontFamily behind(List<CgFontSource> face, List<String> rest, float targetPx, CgFontStyle style,
                                       float width, @Nullable CgSystemFonts fonts) {
        List<CgFontSource> sources = new ArrayList<>(face);
        Set<CgFontKey> keys = new HashSet<>();
        for (CgFontSource source : face) {
            if (!source.isDeferred()) keys.add(source.getKey());
        }
        for (String entry : rest) add(sources, keys, entry, targetPx, style, width, fonts);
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

    /**
     * The faces of a declared family nearest {@code width}, which CSS matches before style and weight: Blink's
     * {@code StretchDistance}, narrower faces first up to normal and wider ones first past it.
     */
    private static List<FontFaceRule> declared(String entry, float width) {
        List<FontFaceRule> all = FontFaces.family(entry);
        if (all.size() < 2) return all;
        float low = width, high = width;
        for (FontFaceRule rule : all) {
            low = Math.min(low, rule.adjust().minWidth());
            high = Math.max(high, rule.adjust().maxWidth());
        }
        float best = Float.MAX_VALUE;
        List<FontFaceRule> nearest = new ArrayList<>();
        for (FontFaceRule rule : all) {
            float min = rule.adjust().minWidth(), max = rule.adjust().maxWidth(), distance;
            if (width >= min && width <= max) distance = 0f;
            else if (width > 1f) distance = min > width ? min - width : high - max;
            else distance = max < width ? width - max : min - low;
            if (distance > best) continue;
            if (distance < best) nearest.clear();
            best = distance;
            nearest.add(rule);
        }
        return nearest;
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
    private static List<CgFontSource> segments(List<FontFaceRule> rules, CgFontCapabilities capabilities, float targetPx,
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
                    out.add(sourceOf(rule, font, targetPx).limitedTo(rule.range()));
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
    private static void add(List<CgFontSource> sources, Set<CgFontKey> keys, String entry, float targetPx,
                            CgFontStyle style, float width, @Nullable CgSystemFonts fonts) {
        List<FontFaceRule> declared = declared(entry, width);
        if (ranged(declared)) {
            CgFontCapabilities best = bestOf(declared, style);
            if (best == null) return;
            for (CgFontSource source : segments(declared, best, targetPx, fonts)) {
                if (source.isDeferred() || keys.add(source.getKey())) sources.add(source);
            }
            return;
        }
        CgFontSource declaredSource = declared.isEmpty() ? null : declaredSource(declared, targetPx, style, fonts);
        if (declaredSource != null) {
            if (keys.add(declaredSource.getKey())) sources.add(declaredSource);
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
    private static CgFont declaredFont(List<FontFaceRule> rules, float targetPx, CgFontStyle style, @Nullable CgSystemFonts fonts) {
        CgFontSource source = declaredSource(rules, targetPx, style, fonts);
        return source == null ? null : source.getFont();
    }

    /** The best face of {@code rules} for {@code style} that loads, with its rule's line metrics. */
    @Nullable
    private static CgFontSource declaredSource(List<FontFaceRule> rules, float targetPx, CgFontStyle style,
                                               @Nullable CgSystemFonts fonts) {
        List<CgFontCapabilities> candidates = new ArrayList<>();
        for (FontFaceRule rule : rules) candidates.add(rule.capabilities());
        CgFontCapabilities wanted = CgFontCapabilities.of(style);
        while (true) {
            int best = CgFontSelection.best(candidates, wanted.minWeight(), wanted.minSlope());
            if (best < 0) return null;
            CgFont font = declaredFont(rules.get(best), targetPx, fonts);
            if (font != null) return sourceOf(rules.get(best), font, targetPx);
            candidates.set(best, null);
        }
    }

    /** One {@code @font-face}'s font: the first of its sources that loads. */
    @Nullable
    /** The size a face is loaded at: {@code size-adjust} times the size asked for, a whole pixel at least. */
    private static float adjustedPx(FontFaceRule rule, float targetPx) {
        float adjust = rule.adjust().sizeAdjust();
        return adjust == 1f ? targetPx : Math.max(1f, targetPx * adjust);
    }

    /**
     * {@code font} as a source with the rule's line metrics: {@code ascent-override}, {@code descent-override} and
     * {@code line-gap-override} are fractions of the used size, which {@code size-adjust} has already scaled.
     */
    private static CgFontSource sourceOf(FontFaceRule rule, CgFont font, float targetPx) {
        FontFaceRule.Adjustments a = rule.adjust();
        float used = targetPx * a.sizeAdjust();
        CgFontSource source = new CgFontSource(font).withLineMetrics(a.ascent() * used, a.descent() * used, a.lineGap() * used);
        // font-stretch: the face draws only these widths, and a request outside them is the nearest (percent of normal)
        if (a.minWidth() != 1f || a.maxWidth() != 1f) {
            source = source.withAxisLimit("wdth", a.minWidth() * 100f, a.maxWidth() * 100f);
        }
        // font-variation-settings, font-variant and font-feature-settings: what the face does until the text says otherwise
        if (a.variations() != null) {
            FontVariations variations = StylePropertyRegistry.FONT_VARIATION_SETTINGS.valueParser.parse(a.variations()).compute();
            if (variations != null && !variations.axes().isEmpty()) source = source.withAxisDefaults(variations.axes());
        }
        List<CgFontFeature> features = new ArrayList<>();
        if (a.variant() != null) {
            List<StyleRule.Declaration> expanded = new ArrayList<>();
            Shorthand variant = Shorthands.byName("font-variant");
            if (variant != null && variant.expand(expanded, a.variant(), false)) {
                for (StyleRule.Declaration each : expanded) {
                    if (each.value().compute() instanceof FontFeatures set) features.addAll(set.features());
                }
            }
        }
        if (a.features() != null) {
            FontFeatures settings = StylePropertyRegistry.FONT_FEATURE_SETTINGS.valueParser.parse(a.features()).compute();
            if (settings != null) features.addAll(settings.features());
        }
        return source.withDefaultFeatures(features);
    }

    private static CgFont declaredFont(FontFaceRule rule, float targetPx, @Nullable CgSystemFonts fonts) {
        // A web source on its way is waited for, as a browser waits: the sources after it are not tried meanwhile,
        // and nothing is kept
        for (FontFaceRule.Source source : rule.sources()) {
            if (source.local() || !CgWebUrl.is(source.name())) break;
            // A held font (a test's) is never asked for, so nothing can land
            WebFonts.Entry web = held ? null : WebFonts.of(source.name(), FontFamilyCache::arrived);
            if (web == null || web.pending()) {
                long first = FIRST_ASKED.computeIfAbsent(rule, r -> clock.getAsLong());
                if (rule.adjust().display().equals("block")) BLOCKED_UNTIL.putIfAbsent(rule, first + BLOCK_NANOS);
                return null;
            }
            if (web.bytes() != null) {
                // font-display: past its period, a face that arrives is not swapped in (block and swap always are)
                Long first = FIRST_ASKED.get(rule);
                String display = rule.adjust().display();
                if (first != null && (display.equals("optional") && clock.getAsLong() - first > OPTIONAL_NANOS
                        || display.equals("fallback") && clock.getAsLong() - first > FALLBACK_NANOS)) {
                    ABANDONED.add(rule);
                }
                if (ABANDONED.contains(rule)) return null;
                break;
            }
        }
        return DECLARED_FONTS.computeIfAbsent(new FaceKey(rule, targetPx), key -> {
            // size-adjust scales glyphs and advances: the file is drawn at that fraction of the size asked for
            float drawnPx = adjustedPx(rule, targetPx);
            CgFontStyle style = styleOf(rule.capabilities());
            for (FontFaceRule.Source source : rule.sources()) {
                CgFont font = null;
                if (!source.local()) {
                    font = loadResource(source.name(), drawnPx, style);
                } else if (fonts != null) {
                    CgSystemFontFace face = fonts.find(source.name(), style);
                    font = face == null ? null : fonts.load(face, style, drawnPx);
                }
                if (font != null) return Optional.of(font);
            }
            CrystalGuiCore.LOGGER.warn("{}:{} No source of the @font-face for '{}' loads", rule.place().sheet(),
                    rule.place().line(), rule.family());
            return Optional.empty();
        }).orElse(null);
    }

    private static CgFontFamily build(List<String> stack, float targetPx, CgFontStyle style, float width) {
        CgSystemFonts fonts = systemFonts;
        List<CgFontSource> sources = new ArrayList<>();
        Set<CgFontKey> keys = new HashSet<>();
        for (String entry : stack) add(sources, keys, entry, targetPx, style, width, fonts);
        if (!anyLoaded(sources) && fonts != null) {
            CgSystemFontFace sans = fonts.generic(CgGenericFamily.SANS_SERIF, style);
            if (sans != null) {
                sources.add(new CgFontSource(fonts.load(sans, style, targetPx)));
            }
        }
        if (!anyLoaded(sources)) {
            // Nothing of the stack loads, or a web font of it is on its way, with no installed font to stand in
            CgFont standIn = loadResource(STAND_IN, targetPx, style);
            if (standIn != null) sources.add(new CgFontSource(standIn));
        }
        if (!anyLoaded(sources)) {
            throw new IllegalStateException("FontFamilyCache: no font-family entry could be loaded: " + stack);
        }
        CgFontFamily family = CgFontFamily.ordered(sources);
        return fonts == null ? family : family.withFallback(fonts.fallback(locale));
    }

    private static CgFont load(String entry, float targetPx, CgFontStyle style, @Nullable CgSystemFonts fonts) {
        List<FontFaceRule> declared = FontFaces.family(entry);
        if (!declared.isEmpty()) {
            return declaredFont(declared, targetPx, style, fonts);
        }
        if (isAFile(entry)) {
            if (WARNED.add(entry)) {
                CrystalGuiCore.LOGGER.warn("font-family '{}' is a file, which font-family does not take: declare it with "
                        + "{} and name that family", entry,
                        "@font-face { font-family: Name; src: url(\"" + asUrl(entry) + "\"); }");
            }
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

    // Threads: any
    private static final Set<String> WARNED = ConcurrentHashMap.newKeySet();

    // A mymod:Title.ttf written here was assets/mymod/ui/fonts/Title.ttf; in a url() the folder is written
    private static String asUrl(String entry) {
        int colon = entry.indexOf(':');
        if (colon < 2 || entry.startsWith("ui/", colon + 1) || CgWebUrl.is(entry)) return entry;
        return entry.substring(0, colon) + ":ui/fonts/" + entry.substring(colon + 1);
    }

    /** Whether an entry names a file or an address rather than a family. */
    private static boolean isAFile(String entry) {
        String lower = entry.toLowerCase(Locale.ROOT);
        return entry.indexOf(':') >= 0 || entry.indexOf('/') >= 0 || entry.indexOf('\\') >= 0
                || lower.endsWith(".ttf") || lower.endsWith(".otf") || lower.endsWith(".ttc") || lower.endsWith(".otc")
                || lower.endsWith(".woff") || lower.endsWith(".woff2");
    }

    /**
     * A resource font at {@code targetPx}. A variable one is instanced at the style's weight (400, or 700 for bold), as an
     * installed variable face is, since its default instance may be its thinnest; a static one is its one face whatever
     * the style.
     */
    private static CgFont loadResource(String path, float targetPx, CgFontStyle style) {
        int weight = style == CgFontStyle.BOLD || style == CgFontStyle.BOLD_ITALIC ? 700 : 400;
        byte[] web = null;
        if (CgWebUrl.is(path)) {
            web = WebFonts.of(path, FontFamilyCache::arrived).bytes();
            if (web == null) return null;                 // on its way, or refused: not kept
        }
        byte[] fetched = web;
        return RESOURCE_FONTS.computeIfAbsent(weight + "@" + path,
                ignored -> Optional.ofNullable(fetched != null ? fromBytes(fetched, path, weight)
                        : CgDataUrl.is(path) ? fromAddress(path, weight) : readResource(path, weight)))
                .map(font -> font.atSize(targetPx)).orElse(null);
    }

    /** The largest font a {@code data:} address holds. */
    private static final int MAX_DATA_FONT = 16 << 20;

    @Nullable
    private static CgFont fromAddress(String address, int weight) {
        try {
            return fromBytes(CgDataUrl.parse(address, MAX_DATA_FONT).body(), address, weight);
        } catch (IOException e) {
            CrystalGuiCore.LOGGER.warn("FontFamilyCache: {}: {}", CgDataUrl.describe(address), e.getMessage());
            return null;
        }
    }

    private static final String STAND_IN = "crystalgui:ui/fonts/IBMPlexSans.ttf";

    private static CgFont fromBytes(byte[] bytes, String path, int weight) {
        try {
            if (CgFont.hasWeightAxis(bytes)) return CgFont.loadAtWeight(bytes, path, weight);
            return CgFont.load(bytes, path, CgFontStyle.REGULAR);
        } catch (RuntimeException broken) {
            CrystalGuiCore.LOGGER.warn("FontFamilyCache: font '{}' does not load: {}",
                    CgDataUrl.is(path) ? CgDataUrl.describe(path) : path, broken.getMessage());
            return null;
        }
    }

    private static CgFont readResource(String path, int weight) {
        InputStream in = CgIO.openStream(path);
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

    /**
     * What to file something measured from {@code stack}'s fonts under: the stack itself, or, where the page asking
     * declares faces for one of its names, a key of those faces too, since another page's may be other files.
     *
     * <pre>{@code measured.computeIfAbsent(FontFamilyCache.measureKey(stack), k -> measure(stack));}</pre>
     */
    public static Object measureKey(List<String> stack) {
        for (int i = 0; i < stack.size(); i++) {
            if (!FontFaces.family(stack.get(i)).isEmpty()) return key(stack, 0f, 1f);
        }
        return stack;
    }

    /** The stack and size, and which faces the page asking has for each name. */
    private static String key(List<String> stack, float targetPx, float width) {
        StringBuilder key = new StringBuilder().append(targetPx);
        if (width != 1f) key.append('x').append(width);
        key.append('@');
        for (String entry : stack) {
            key.append(entry);
            List<FontFaceRule> faces = FontFaces.family(entry);
            if (!faces.isEmpty()) {
                key.append('#').append(FACE_SETS.computeIfAbsent(faces, set -> NEXT_FACE_SET.incrementAndGet()));
            }
            key.append(',');
        }
        return key.toString();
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
