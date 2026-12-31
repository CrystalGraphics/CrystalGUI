package com.crystalgui.style;

import com.crystalgui.render.text.FontFamilyCache;
import com.crystalgui.style.sheet.FontFaceRule;
import com.crystalgui.style.sheet.FontFaces;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.style.sheet.StyleSheetRegistry;
import com.crystalgui.style.variable.VariableTable;
import com.crystalgui.style.sheet.syntax.CssSyntax;
import com.crystalgui.style.transition.TransitionSpec;
import com.crystalgui.text.lang.SymbolKind;
import com.crystalgui.ui.dom.UIElementRegistry;

import org.junit.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * The anti-rot machinery — the styling contracts that used to live
 * in comments, promoted to build failures. {@code dev-docs/CGUI_STYLESHEETS.md} says
 * how a sheet is written; what a test can check of it is here.
 *
 * <p>Plain text analysis over the shipped sheets (loaded from the classpath, so it runs wherever
 * the resources do). Deliberately no engine involvement: these are contracts about the FILES.</p>
 */
public class StyleGovernanceTest {

    private static final String STYLES = "/assets/crystalgui/ui/styles/";
    private static final String THEMES = "/assets/crystalgui/ui/themes/";
    private static final String SCHEMES = "/assets/crystalgui/ui/schemes/";

    /** What a SCHEME may define — the editor's tokens and nothing else. The split that makes
     * "Crystal Dark + a different scheme" a legal pair. */
    private static final List<String> SCHEME_TOKEN_PREFIXES =
            List.of("--editor-", "--syntax-", "--find-match-", "--search-excluded-");

    /**
     * <b>Palette tokens: defined by NO theme, on purpose.</b> A language's brand colour, a VCS
     * status — these mean the same thing in every theme, so pinning them in one
     * would force every other theme to restate them (and a light theme that forgot would silently
     * lose Java's orange). They live as their sheet's {@code var()} fallback and nowhere else.
     */
    private static final List<String> FALLBACK_ONLY_PREFIXES =
            // `--frame-stats-`: a debug readout drawn on its own dark plate, so green/amber/red and the
            // plate they sit on are palette constants rather than shades of any theme's surface -- a
            // light theme inheriting these is the correct outcome, not an oversight.
            List.of("--filetype-", "--frame-stats-");
    private static final Set<String> FALLBACK_ONLY_EXACT = Set.of(
            // An ALPHA rather than a colour: how strongly a radar chart washes its wedges, with the
            // hue coming from the data. It derives from no system role because it is not a role --
            // there is no surface or foreground it could be a shade of -- and the same wash suits a
            // light theme as a dark one, which is the test this set exists to express.
            "--radar-fill");

    /**
     * <b>Set by Java on one element as a motion starts</b>, never by a theme: where a minimising window flies (its
     * taskbar button's offset and scale), a taskbar button's place in its bar's stagger, how far an application's loading is.
     * Measured values, which no table could know.
     */
    private static final Set<String> SET_BY_JAVA = Set.of(
            "--window-minimise-x", "--window-minimise-y", "--window-minimise-sx", "--window-minimise-sy",
            "--taskbar-rise-index",
            "--loading-progress");

    private static boolean isFallbackOnly(String token) {
        if (SET_BY_JAVA.contains(token)) return true;
        if (FALLBACK_ONLY_EXACT.contains(token)) return true;
        return FALLBACK_ONLY_PREFIXES.stream().anyMatch(token::startsWith);
    }

    /** The engine's structure sheets — every colour in them must be a token reference. The
     * built-in files are the ones crystal.css imports,
     * so renaming one without updating it fails here rather than silently shrinking coverage.
     * Ore's are {@link #ORE_SHEETS}: a full sprite skin that an app asks for, whose colours are its own. */
    private static final List<String> STRUCTURE_SHEETS = partsOf(StyleSheet.DEFAULT);

    /** The files ore.css imports. */
    private static final List<String> ORE_SHEETS = partsOf(StyleSheetRegistry.of("crystalgui:ore"));

    private static final List<String> EVERY_SHEET =
            Stream.concat(STRUCTURE_SHEETS.stream(), ORE_SHEETS.stream()).toList();

    /** {@code "crystalgui:ui/styles/base/reset.css"} → {@code "base/reset.css"}, relative to {@link #STYLES}. */
    private static List<String> partsOf(StyleSheet index) {
        List<String> parts = new ArrayList<>();
        for (String file : index.importedFiles()) {
            parts.add(file.substring("crystalgui:ui/styles/".length()));
        }
        return parts;
    }

    /**
     * Raw hexes still permitted OUTSIDE a var() fallback, each one a named decision.
     * {@code #00000000} — the none-fill, a transparent constant rather than a colour — is exempted
     * in the test body; everything else goes through a token. <b>Empty, and it stays empty:</b>
     * the step-5 migration drained it, and adding an entry here is the five-mid-greys bug asking
     * to be reborn.
     */
    private static final Set<String> BARE_HEX_ALLOWLIST = Set.of();

    private static final Pattern HEX = Pattern.compile("#[0-9a-fA-F]{3,8}\\b");
    private static final Pattern VAR_WITH_FALLBACK = Pattern.compile("var\\(\\s*(--[\\w-]+)\\s*,[^)]*\\)");
    private static final Pattern VAR_ANY = Pattern.compile("var\\(\\s*(--[\\w-]+)");
    private static final Pattern VAR_DEF = Pattern.compile("(--[\\w-]+)\\s*:\\s*([^;}]+)");
    private static final Pattern TOKEN_NAME = Pattern.compile("--[a-z0-9]+(-[a-z0-9]+)*");

    // ── the index ───────────────────────────────────────────────────────────────────────────────

    /** A file nothing imports styles nothing, and one in another folder's layer wins or loses where nobody expects. */
    @Test
    public void everyFileIsImportedIntoItsFoldersLayer() throws IOException {
        Path root = schemesDir().resolveSibling("styles");
        Map<String, String> layers = new HashMap<>();
        Matcher line = Pattern.compile("@import \"([\\w/-]+\\.css)\" layer\\(([\\w.]+)\\);")
                .matcher(load(STYLES + "crystal.css") + load(STYLES + "ore.css"));
        while (line.find()) layers.put(line.group(1), line.group(2));
        Set<String> features = Set.of("editor", "graph", "game");

        List<String> offences = new ArrayList<>();
        try (Stream<Path> files = Files.walk(root)) {
            for (Path file : (Iterable<Path>) files.filter(f -> f.toString().endsWith(".css"))::iterator) {
                String name = root.relativize(file).toString().replace('\\', '/');
                if (!name.contains("/")) continue;
                // Ore has the same folders, and its layers are inside one named ore
                String prefix = name.startsWith("ore/") ? "ore/" : "";
                String folder = name.substring(prefix.length(), name.indexOf('/', prefix.length()));
                String layer = prefix.replace('/', '.') + (features.contains(folder) ? "features" : folder);
                if (!layer.equals(layers.get(name))) offences.add(name + " is in " + layers.get(name) + ", not " + layer);
            }
        }
        assertTrue(String.join(NL, offences), offences.isEmpty());
    }

    // ── how a file is written ───────────────────────────────────────────────────────────────────

    /** The header is the file's map: what it styles, its pieces and their states. A theme's is its {@code @theme} lines. */
    @Test
    public void everyFileStartsWithItsHeader() throws IOException {
        List<String> offences = new ArrayList<>();
        for (Map.Entry<String, String> file : everyFile().entrySet()) {
            if (!file.getValue().startsWith("/*")) offences.add(file.getKey());
        }
        assertTrue("no comment at the top:" + NL + String.join(NL, offences), offences.isEmpty());
    }

    /** The layers decide what wins, and an app has to be able to beat all of them with a plain rule. */
    @Test
    public void nothingIsImportant() throws IOException {
        List<String> offences = new ArrayList<>();
        for (Map.Entry<String, String> file : everyFile().entrySet()) {
            if (stripComments(file.getValue()).contains("!important")) offences.add(file.getKey());
        }
        assertTrue("!important in:" + NL + String.join(NL, offences), offences.isEmpty());
    }

    /** Every sheet, theme and scheme as it's written, by its path under {@code ui/}. */
    private static Map<String, String> everyFile() throws IOException {
        Path ui = schemesDir().getParent();
        Map<String, String> found = new TreeMap<>();
        try (Stream<Path> files = Files.walk(ui)) {
            for (Path file : (Iterable<Path>) files.filter(f -> f.toString().endsWith(".css"))::iterator) {
                found.put(ui.relativize(file).toString().replace('\\', '/'), Files.readString(file));
            }
        }
        assertTrue("found only " + found.size() + " sheets", found.size() > 60);
        return found;
    }

    // ── every name is one something has ─────────────────────────────────────────────────────────

    private static final Pattern STRING = Pattern.compile("\"((?:[^\"\\\\\\n]|\\\\.)*)\"");
    private static final Pattern CONSTANT = Pattern.compile("String (\\w+)\\s*=\\s*\"([\\w-]+)\"");
    private static final Pattern SHEET_NAME = Pattern.compile(
            "(?<class>\\.[a-zA-Z_][\\w-]*)|:state\\((?<state>[\\w-]+)\\)|::part\\((?<part>[\\w -]+)\\)|(?<![\\w.:#(-])(?<type>[a-z][\\w-]*)(?![\\w(-])");

    /**
     * Every type, class, state and part in the built-in sheets is one Java names. A rule for anything else matches
     * nothing and says nothing, which is how a rename leaves an element unstyled.
     */
    @Test
    public void everyNameInASheetIsOneJavaSets() throws IOException {
        Set<String> names = new HashSet<>();
        UIElementRegistry.names().forEach(kind -> names.add(kind.local()));
        names.addAll(List.of("polyline", "polygon"));      // read from an SVG file, with no kind of their own
        Set<String> prefixes = new HashSet<>(Set.of("decoration-"));      // a mod's decoration provider names its own
        Set<String> enums = new HashSet<>();
        Path repo = schemesDir().toAbsolutePath().normalize();
        while (!Files.isRegularFile(repo.resolve("settings.gradle.kts"))) repo = repo.getParent();
        for (String module : List.of("core", "language")) {
            try (Stream<Path> files = Files.walk(repo.resolve(module).resolve("src/main/java"))) {
                for (Path file : (Iterable<Path>) files.filter(f -> f.toString().endsWith(".java"))::iterator) {
                    String java = Files.readString(file);
                    Matcher string = STRING.matcher(java);
                    while (string.find()) {
                        for (String word : string.group(1).split("\\s+")) (word.endsWith("-") ? prefixes : names).add(word);
                    }
                    Matcher constant = CONSTANT.matcher(java);
                    while (constant.find()) {
                        if (constant.group(1).endsWith("_PREFIX")) prefixes.add(constant.group(2));
                        if (java.contains(constant.group(1) + " + \"-")) prefixes.add(constant.group(2) + "-");
                    }
                    Matcher upper = Pattern.compile("\\b[A-Z][A-Z0-9_]+\\b").matcher(java);
                    while (upper.find()) enums.add(upper.group());
                }
            }
        }
        // What a grammar captures is its token's class
        try (Stream<Path> files = Files.walk(repo.resolve("language/src/main/resources/assets/crystalgui/syntax"))) {
            for (Path file : (Iterable<Path>) files.filter(f -> f.toString().endsWith(".scm"))::iterator) {
                Matcher capture = Pattern.compile("@([\\w.-]+)").matcher(Files.readString(file));
                while (capture.find()) names.addAll(List.of(capture.group(1).split("\\.")));
            }
        }

        Set<String> offences = new TreeSet<>();
        for (String sheet : EVERY_SHEET) {
            for (CssSyntax.Rule rule : CssSyntax.rules(load(STYLES + sheet))) {
                for (CssSyntax.Selector selector : rule.selectors()) {
                    Matcher each = SHEET_NAME.matcher(selector.text().replaceAll(":(nth|dir|lang|active)[\\w-]*\\([^)]*\\)", ""));
                    while (each.find()) {
                        String found = each.group("class") != null ? each.group("class").substring(1)
                                : each.group("state") != null ? each.group("state")
                                : each.group("part") != null ? each.group("part") : each.group("type");
                        for (String name : found.trim().split(" +")) {
                            if (names.contains(name) || prefixes.stream().anyMatch(p -> p.length() > 1 && name.startsWith(p))
                                    || enums.contains(name.toUpperCase(Locale.ROOT).replace('-', '_'))) continue;
                            offences.add(sheet + ": " + name + " in " + selector.text());
                        }
                    }
                }
            }
        }
        assertTrue("no Java sets these, so their rules match nothing:" + NL + String.join(NL, offences),
                offences.isEmpty());
    }

    /** A part belongs to one element, so {@code ::part(a)::part(b)} is no selector, and its rule is dropped. */
    @Test
    public void noSheetSpellsAPartInsideAPart() {
        List<String> offences = new ArrayList<>();
        for (String sheet : EVERY_SHEET) {
            Matcher nested = Pattern.compile("::part\\([^)]*\\)\\s*::part\\(").matcher(stripComments(load(STYLES + sheet)));
            while (nested.find()) offences.add(sheet + ": " + nested.group());
        }
        assertTrue(String.join(NL, offences), offences.isEmpty());
    }

    /**
     * A class with one word, such as {@code .problem}, would reach any app's element that has it too. The four in
     * base/layout.css are for apps to use.
     */
    @Test
    public void noRuleStartsFromAOneWordClass() {
        List<String> offences = new ArrayList<>();
        Pattern oneWord = Pattern.compile("(?m)^(?:[^{\\n ][^{\\n]*, *)?(\\.[a-z]+)(?=[\\s,:{])");
        for (String sheet : EVERY_SHEET) {
            // Both are classes for an app to use
            if (sheet.equals("base/layout.css") || sheet.equals("ore/widgets/panel.css")) continue;
            Matcher at = oneWord.matcher(stripComments(load(STYLES + sheet)));
            while (at.find()) offences.add(sheet + ": " + at.group(1));
        }
        assertTrue("name the component, then the piece:" + NL + String.join(NL, offences), offences.isEmpty());
    }

    // ── rule 1: no raw hex outside a var() fallback ─────────────────────────────────────────────

    /**
     * <b>Every colour in a structure sheet is a token reference.</b> A hex may appear only as a
     * {@code var(--token, #hex)} fallback (the themeless resting value — VS Code's
     * default-in-registry pattern) or on the shrinking allowlist above. This is the single
     * strongest anti-rot rule: the compile-time answer to "just this one grey".
     */
    @Test
    public void structureSheetsCarryNoBareHex() {
        List<String> offences = new ArrayList<>();
        for (String sheet : STRUCTURE_SHEETS) {
            String css = stripComments(load(STYLES + sheet));
            // remove every var(...) span (fallbacks are sanctioned), then look for what remains
            // A variable an app sets for itself is where its colours go
            String withoutVars = removeVarSpans(css).replaceAll("(?<![\\w-])--[\\w-]+\\s*:[^;}]*[;}]", "");
            Matcher hex = HEX.matcher(withoutVars);
            while (hex.find()) {
                String found = hex.group();
                if (found.equalsIgnoreCase("#00000000")) continue;      // the none-fill
                if (BARE_HEX_ALLOWLIST.contains(sheet + "|" + found)) continue;
                offences.add(sheet + ": bare " + found);
            }
        }
        assertTrue("Bare hex outside a var() fallback — route it through a token:\n" + String.join("\n", offences),
                offences.isEmpty());
    }

    // ── rule 2: every reference resolves ────────────────────────────────────────────────────────

    /**
     * Every {@code var(--name)} a shipped sheet uses is a theme's, or set by one of the sheets. Without either it is a
     * warning while the game runs; here a misspelt one fails.
     */
    @Test
    public void everyTokenReferenceIsDefined() {
        Set<String> defined = new HashSet<>(themed("crystal-dark.css", "islands-dark.css").keySet());
        for (String sheet : STRUCTURE_SHEETS) defined.addAll(definitionsOf(load(STYLES + sheet)).keySet());

        List<String> offences = new ArrayList<>();
        for (String sheet : STRUCTURE_SHEETS) {
            Matcher ref = VAR_ANY.matcher(stripComments(load(STYLES + sheet)));
            while (ref.find()) {
                String name = ref.group(1);
                if (!isFallbackOnly(name) && !defined.contains(name)) offences.add(sheet + ": " + name);
            }
        }
        assertTrue("no theme and no sheet sets these:" + NL + String.join(NL, offences), offences.isEmpty());
    }

    /** A theme's variable always has a value, so a fallback on one is a second copy of it that will drift. */
    @Test
    public void aThemesVariableHasNoFallback() {
        Set<String> themed = themed("crystal-dark.css", "islands-dark.css").keySet();
        List<String> offences = new ArrayList<>();
        for (String sheet : EVERY_SHEET) {
            Matcher use = VAR_WITH_FALLBACK.matcher(stripComments(load(STYLES + sheet)));
            while (use.find()) {
                if (themed.contains(use.group(1))) offences.add(sheet + ": " + use.group());
            }
        }
        assertTrue(String.join(NL, offences), offences.isEmpty());
    }


    /** A name that rests on its fallback is one value, so every use has to give the same one. */
    @Test
    public void aFallbackOnlyTokenHasOneFallback() {
        Map<String, Set<String>> fallbacks = new HashMap<>();
        for (String sheet : STRUCTURE_SHEETS) {
            for (CssSyntax.Rule rule : CssSyntax.rules(load(STYLES + sheet))) {
                for (CssSyntax.Declaration each : rule.declarations()) {
                    Matcher use = VAR_WITH_FALLBACK.matcher(each.value());
                    while (use.find()) {
                        if (!isFallbackOnly(use.group(1))) continue;
                        String written = use.group();
                        fallbacks.computeIfAbsent(use.group(1), k -> new HashSet<>())
                                .add(written.substring(written.indexOf(',') + 1, written.length() - 1).trim());
                    }
                }
            }
        }
        List<String> offences = new ArrayList<>();
        fallbacks.forEach((name, values) -> {
            if (values.size() > 1) offences.add(name + ": " + values);
        });
        assertTrue("one name for two values: give one of them its own name:" + NL + String.join(NL, offences),
                offences.isEmpty());
    }

    /** {@code * { --x }} sets it again on every element, so nothing above one can change it. {@code :root} inherits. */
    @Test
    public void noSheetDefinesAVariableOnEveryElement() {
        List<String> offences = new ArrayList<>();
        for (String sheet : STRUCTURE_SHEETS) {
            for (CssSyntax.Rule rule : CssSyntax.rules(load(STYLES + sheet))) {
                boolean universal = rule.selectors().stream().anyMatch(s -> s.text().equals("*"));
                if (universal && rule.declarations().stream().anyMatch(CssSyntax.Declaration::isCustom)) {
                    offences.add(sheet + " at " + rule.start());
                }
            }
        }
        assertTrue("variables on every element, where ':root' is meant:" + NL + String.join(NL, offences),
                offences.isEmpty());
    }

    // ── rule 3: naming lint ─────────────────────────────────────────────────────────────────────

    // ── motion: a theme decides how things move ─────────────────────────────────────────────────

    /** The motion roles: base.css may derive into these as into the system vocabulary, and holds their values. */
    private static final Set<String> MOTION_ROLES = Set.of(
            "motion-fade-fast", "motion-fade", "motion-fade-slow",
            "motion-move-fast", "motion-move", "motion-move-slow", "motion-leave");

    /** Rules that keep times of their own: sequences timed against themselves, loops, and what a role cannot say. */
    private static final Set<String> OWN_TIMES = Set.of(
            "view-transition-group",                                    // the page's to set, as on the web
            "window:state(restoring)",                                  // its fade lands before the window does
            "taskbar:state(auto-hide)", "taskbar:state(tucked)",         // springs, which no role can say
            "taskbar", "taskbar:state(leaving-screen)",
            ":is(taskbar:state(entering), taskbar:state(revealing)) .taskbar-highlight",
            ":is(taskbar:state(entering), taskbar:state(revealing)) :state(rising)",
            ".taskbar-entry:state(attention)",
            ".last-look", ".loading-face", ".loading-cover > .loading-face", ".loading-icon",   // after its window; a loop
            "taskbar > .window-preview", ".window-preview-row",        // WinUI's 83 ms flyout close
            ":is(taskbar > .window-preview, .window-preview-row):state(closing)",
            ".link-bubble", ".link-bubble:state(shown)",                // Chromium's status bubble
            "sceneview::part(cycle)", ".style-lab-shapes");

    private static final Pattern TIME = Pattern.compile("(?<![\\w.-])\\d*\\.?\\d+m?s\\b");

    @Test
    public void whatMovesTakesItsTimeFromTheTheme() {
        List<String> offences = new ArrayList<>();
        for (String sheet : STRUCTURE_SHEETS) {
            for (CssSyntax.Rule rule : CssSyntax.rules(load(STYLES + sheet))) {
                if (rule.selectors().stream().allMatch(s -> OWN_TIMES.contains(s.text()))) continue;
                for (CssSyntax.Declaration each : rule.declarations()) {
                    if (!each.name().startsWith("transition") && !each.name().startsWith("animation")) continue;
                    for (String item : CssParsingUtil.splitTopLevelCommas(each.value())) {
                        // Beside a motion variable, a time is its delay
                        if (!item.contains("var(--") && TIME.matcher(item).find()) {
                            offences.add(sheet + ": " + rule.selectors() + " " + each.name() + ": " + item.trim());
                        }
                    }
                }
            }
        }
        assertTrue("a time of a sheet's own: take a --motion-* role, or name the rule in OWN_TIMES:" + NL
                + String.join(NL, offences), offences.isEmpty());
    }

    /** Past its end a colour or an opacity clamps, which reads as a flicker. */
    @Test
    public void aFadeNeverOvershoots() {
        Map<String, String> base = definitionsOf(load(THEMES + "base.css"));
        for (String role : MOTION_ROLES) {
            String motion = base.get("--" + role);
            assertNotNull("base.css has no --" + role, motion);
            TransitionSpec read = TransitionSpec.parse(motion).get(0);
            assertTrue("--" + role + " has no time: " + motion, read.durationNanos() > 0);
            if (!role.startsWith("motion-fade")) continue;
            for (int i = 0; i <= 100; i++) {
                double at = read.easing().ease(i / 100.0);
                assertTrue("--" + role + " overshoots: " + motion, at >= -1e-6 && at <= 1 + 1e-6);
            }
        }
    }


    /** Token names are kebab-case, lower, no value words enforced socially — the shape at least
     * is mechanical: {@code --[a-z0-9]+(-[a-z0-9]+)*}. */
    @Test
    public void tokenNamesFollowTheConvention() {
        List<String> offences = new ArrayList<>();
        for (String file : List.of(THEMES + "base.css", THEMES + "crystal-dark.css")) {
            for (String name : definitionsOf(load(file)).keySet()) {
                if (!TOKEN_NAME.matcher(name).matches()) offences.add(file + ": " + name);
            }
        }
        assertTrue("Token names off-convention:\n" + String.join("\n", offences), offences.isEmpty());
    }

    // ── rules 4 and 5: every theme is whole ─────────────────────────────────────────────────────

    /** Every variable has a value in each shipped theme and scheme, so nothing in one of them names what isn't there. */
    @Test
    public void everyVariableHasAValueInEveryShippedThemeAndScheme() {
        List<String> offences = new ArrayList<>();
        Map<String, String> expected = themed("crystal-dark.css", "islands-dark.css");
        for (String theme : List.of("crystal-dark.css", "crystal-light.css")) {
            for (String scheme : shippedSchemes()) {
                Map<String, String> values = themed(theme, scheme);
                for (String name : expected.keySet()) {
                    if (!values.containsKey(name)) offences.add(theme + " with " + scheme + ": " + name);
                }
                for (String name : values.keySet()) {
                    if (!expected.containsKey(name)) offences.add(theme + " with " + scheme + " alone has " + name);
                }
            }
        }
        for (String file : List.of(THEMES + "base.css", THEMES + "crystal-dark.css", THEMES + "crystal-light.css",
                SCHEMES + "base.css", SCHEMES + "islands-dark.css")) {
            for (String name : definitionsOf(load(file)).keySet()) {
                if (!expected.containsKey(name)) offences.add(file + ": " + name + " comes to nothing");
            }
        }
        assertTrue(String.join(NL, offences), offences.isEmpty());
    }

    /** Crystal Dark is the list of what a theme sets, so Crystal Light leaves none of it to the dark one. */
    @Test
    public void crystalLightSetsEveryMainColour() {
        Set<String> missing = new TreeSet<>(definitionsOf(load(THEMES + "crystal-dark.css")).keySet());
        missing.removeAll(definitionsOf(load(THEMES + "crystal-light.css")).keySet());
        assertTrue("crystal-light.css doesn't set " + missing, missing.isEmpty());
    }

    /** What an element has in {@code theme} with {@code scheme}, worked out as {@code ThemeSet} does. */
    private static Map<String, String> themed(String theme, String scheme) {
        Map<String, String> all = new HashMap<>();
        for (String file : List.of(THEMES + "base.css", SCHEMES + "base.css", THEMES + theme, SCHEMES + scheme)) {
            all.putAll(StyleSheet.themeVariables(load(file)));
        }
        return VariableTable.of(all, theme.contains("light")).values();
    }

    /**
     * The schemes actually on disk — <b>discovered, never listed</b>, so adding one cannot skip these
     * checks by being forgotten in a constant.
     *
     * <p>A hardcoded list is exactly what {@code StylePropertyRegistry} demonstrates going stale
     * silently: the new entry is a one-line addition somewhere else and nothing links the two. Three of
     * its properties were missing for a full release cycle that way.</p>
     */
    private static List<String> shippedSchemes() {
        Path dir = schemesDir();
        try (Stream<Path> files = Files.list(dir)) {
            return files.map(path -> path.getFileName().toString())
                    .filter(name -> name.endsWith(".css") && !name.equals("base.css"))
                    .sorted()
                    .collect(Collectors.toList());
        } catch (IOException e) {
            throw new RuntimeException("cannot list " + dir, e);
        }
    }

    private static Path schemesDir() {
        String relative = "src/main/resources/assets/crystalgui/ui/schemes";
        Path fromModule = Path.of(relative);
        if (Files.isDirectory(fromModule)) return fromModule;
        Path fromRoot = Path.of("core").resolve(relative);
        assertTrue("cannot locate the schemes directory from " + Path.of("").toAbsolutePath(),
                Files.isDirectory(fromRoot));
        return fromRoot;
    }

    // ── rules 6+7: the two axes stay apart ──────────────────────────────────────────────────────

    /**
     * <b>A scheme defines editor tokens only; the theme defines everything but.</b> Both directions
     * enforced, because either drift breaks the axes' independence: a scheme carrying a chrome
     * token would restyle panels when the user only asked for different syntax colours, and a theme
     * carrying editor tokens would fight whichever scheme is active for them (the theme would lose
     * — schemes merge later — but silently, which reads as a broken theme).
     */
    @Test
    public void theSchemeAndThemeAxesStayApart() {
        List<String> offences = new ArrayList<>();
        for (String scheme : shippedSchemes()) {
            definitionsOf(load(SCHEMES + scheme)).forEach((name, value) -> {
                if (SCHEME_TOKEN_PREFIXES.stream().noneMatch(name::startsWith)) {
                    offences.add(scheme + " defines a non-scheme token: " + name);
                }
            });
        }
        definitionsOf(load(THEMES + "crystal-dark.css")).forEach((name, value) -> {
            if (SCHEME_TOKEN_PREFIXES.stream().anyMatch(name::startsWith)) {
                offences.add("crystal-dark.css defines a scheme-owned token: " + name);
            }
        });
        assertTrue(String.join("\n", offences), offences.isEmpty());
    }

    // ── rule 7b: every capture a grammar can emit has a colour ──────────────────────────────────

    /**
     * <b>Every {@code --syntax-*} token the UA sheet reads is defined by every scheme.</b>
     *
     * <p>This is the highest-value check here because the failure it catches is <em>invisible</em>. A
     * capture with no colour renders as body text, which looks exactly like a capture the grammar never
     * produced — so "my Java has no operators highlighted" and "the grammar does not capture operators"
     * are indistinguishable on screen, and only one of them is a bug.</p>
     *
     * <p>It caught six on the day it was written: {@code operator}, {@code attribute}, {@code variable},
     * {@code constant}, {@code property} and {@code tag}. Six rules had been thought sufficient because
     * {@code generalName()} folds a specialisation onto its stem — true, but only for names that HAVE a
     * stem, and none of those six do.</p>
     */
    @Test
    public void everySyntaxTokenTheSheetReadsIsDefinedByEveryScheme() {
        Set<String> read = new TreeSet<>();
        for (String part : partsOf(StyleSheet.DEFAULT)) {
            Matcher matcher = Pattern.compile("var\\((--syntax-[a-z-]+)")
                    .matcher(stripComments(load(STYLES + part)));
            while (matcher.find()) read.add(matcher.group(1));
        }
        assertFalse("the sheet reads no --syntax-* tokens at all; the query is wrong", read.isEmpty());

        List<String> offences = new ArrayList<>();
        for (String scheme : shippedSchemes()) {
            Set<String> defined = themed("crystal-dark.css", scheme).keySet();
            for (String token : read) {
                if (!defined.contains(token)) {
                    offences.add(scheme + " never defines " + token + ", which the UA sheet reads");
                }
            }
        }
        assertTrue(String.join("\n", offences), offences.isEmpty());
    }

    /**
     * <b>A capture drawn in the keyword colour is drawn at the keyword weight.</b>
     *
     * <p>A scheme bolds "the keyword family" as one gesture, not once per capture. Eclipse Dark paints
     * ten captures in its keyword orange and sets {@code --syntax-keyword-weight: bold}; only
     * {@code keyword} and {@code type.builtin} read that weight, so {@code console}, {@code null},
     * {@code true}, a GLSL {@code uniform} and an HTML tag came out orange and thin beside a bold
     * {@code var} on the same line — the palette looking half-applied rather than deliberate.</p>
     *
     * <p>That is the defect {@code type.builtin}'s own comment already records from the other direction
     * ("the whole line was bold except its return type, which reads as the one word having failed"). It
     * was fixed for the capture somebody noticed rather than for the channel, which is exactly the shape
     * that comes back. Stated as a rule over the shipped schemes so the eleventh capture cannot be added
     * without it: <b>orange and bold, or neither.</b></p>
     *
     * <p>Keyed on the resolved COLOUR rather than on a list of capture names, because the list is the
     * thing that goes stale — a scheme that gives {@code function.builtin} a green of its own (Eclipse
     * Dark does) is correctly silent here, and one that later repaints it keyword-orange is caught
     * without anybody remembering to add a row.</p>
     */
    @Test
    public void everyCaptureDrawnInTheKeywordColourAlsoReadsTheKeywordWeight() {
        Pattern rule = Pattern.compile("::highlight\\(([a-z][a-z.]*)\\)\\s*\\{([^}]*)}", Pattern.DOTALL);
        Pattern colour = Pattern.compile("color:\\s*var\\((--syntax-[a-z-]+)");

        // capture name -> (colour token, does the rule read the weight)
        Map<String, String> colourOf = new LinkedHashMap<>();
        Set<String> readsWeight = new LinkedHashSet<>();
        for (String part : partsOf(StyleSheet.DEFAULT)) {
            Matcher rules = rule.matcher(stripComments(load(STYLES + part)));
            while (rules.find()) {
                String name = rules.group(1);
                String body = rules.group(2);
                Matcher paint = colour.matcher(body);
                if (paint.find()) colourOf.putIfAbsent(name, paint.group(1));
                if (body.contains("--syntax-keyword-weight")) readsWeight.add(name);
            }
        }
        assertFalse("no ::highlight rules were parsed at all; the query is wrong", colourOf.isEmpty());
        assertTrue("the keyword rule itself must read the weight -- otherwise this test is vacuous",
                readsWeight.contains("keyword"));

        List<String> offences = new ArrayList<>();
        for (String scheme : shippedSchemes()) {
            Map<String, String> defined = themed("crystal-dark.css", scheme);
            String keywordColour = defined.get("--syntax-keyword");
            if (keywordColour == null) continue;
            // ONLY WHERE THE SCHEME ACTUALLY USES THE CHANNEL. A scheme that leaves the weight `normal`
            // has no inconsistency to see, and enforcing there would legislate palette COINCIDENCE as
            // family membership: Islands paints `string.escape` and `function.builtin` in the same warm
            // orange as its keywords, which is a palette with few hues rather than a claim that an escape
            // sequence is a keyword. Written the other way round this test demanded they bold together
            // the moment anyone set the key.
            String weight = defined.get("--syntax-keyword-weight");
            if (weight == null || "normal".equalsIgnoreCase(weight.trim())) continue;
            for (Map.Entry<String, String> entry : colourOf.entrySet()) {
                String value = defined.get(entry.getValue());
                if (value == null || !value.equalsIgnoreCase(keywordColour)) continue;
                if (!readsWeight.contains(entry.getKey())) {
                    offences.add(scheme + " draws ::highlight(" + entry.getKey() + ") in the keyword"
                            + " colour " + keywordColour + " via " + entry.getValue()
                            + ", but that rule does not read --syntax-keyword-weight");
                }
            }
        }
        assertTrue(String.join("\n", offences), offences.isEmpty());
    }

    /**
     * <b>Every capture name in a shipped {@code highlights.scm} is styled.</b>
     *
     * <p>The other half of the rule above, from the grammar's end rather than the sheet's: a new grammar
     * introducing a capture nobody has coloured is the same invisible failure, arriving from the opposite
     * direction. Satisfied either by a rule for the name itself or by one for its dotted general form,
     * which is what {@code SyntaxToken.generalName()} falls back to.</p>
     */
    @Test
    public void everyCaptureInAShippedGrammarHasAColour() {
        Path queries = syntaxQueriesDir();
        if (!Files.isDirectory(queries)) return;      // the grammar module is not in this build

        Set<String> styled = new TreeSet<>();
        for (String part : partsOf(StyleSheet.DEFAULT)) {
            Matcher matcher = Pattern.compile("::highlight\\(([a-z.]+)\\)")
                    .matcher(stripComments(load(STYLES + part)));
            while (matcher.find()) styled.add(matcher.group(1));
        }

        List<String> offences = new ArrayList<>();
        try (Stream<Path> files = Files.walk(queries)) {
            for (Path file : files.filter(p -> p.getFileName().toString().equals("highlights.scm")).toList()) {
                // QUOTED STRINGS STRIPPED FIRST. A query matches literal tokens by writing them out, and
                // CSS's at-rules are literally at-signs: `"@media" @keyword` names one capture and one
                // keyword of the language. Scanning the raw text reports @media, @charset, @import,
                // @keyframes, @namespace and @supports as captures nobody has coloured — six failures
                // that are all the same misreading.
                String scm = Files.readString(file, StandardCharsets.UTF_8)
                        .replaceAll("\"(?:[^\"\\\\]|\\\\.)*\"", "\"\"");
                Matcher matcher = Pattern.compile("@([a-z][a-z.]*)").matcher(scm);
                while (matcher.find()) {
                    String capture = CAPTURE_DIALECT.getOrDefault(matcher.group(1), matcher.group(1));
                    if (styled.contains(capture) || styled.contains(generalNameOf(capture))) continue;
                    offences.add(file.getFileName() + " emits @" + capture
                            + " (" + file.getParent().getFileName() + "), which nothing styles");
                }
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        assertTrue(String.join("\n", new TreeSet<>(offences)), offences.isEmpty());
    }

    /**
     * <b>Every {@link SymbolKind} an engine can report is a capture something colours.</b>
     *
     * <p>The third direction into the same rule, and the one that arrives without a grammar. A semantic
     * token provider names its colours through {@link SymbolKind#captureName()} rather than spelling them,
     * so that bridge is a capture producer exactly like a {@code highlights.scm} — and it is not covered by
     * the test above, because there is no file to scan. A kind whose capture nothing styles renders the
     * resolved symbol as body text: the engine ran, the answer was right, and the screen is unchanged.</p>
     *
     * <p>Runs with no engine and no grammar module present, because both sides of it are in {@code core/}.
     * {@code LanguageSpiTest} asserts the other half — that no kind answers with an empty or malformed
     * name — from {@code headlessTest}, where the schemes are unreachable.</p>
     */
    @Test
    public void everySymbolKindNamesACaptureTheSheetColours() {
        Set<String> styled = new TreeSet<>();
        for (String part : partsOf(StyleSheet.DEFAULT)) {
            Matcher matcher = Pattern.compile("::highlight\\(([a-z.]+)\\)")
                    .matcher(stripComments(load(STYLES + part)));
            while (matcher.find()) styled.add(matcher.group(1));
        }
        assertFalse("the sheet styles no highlights at all; the query is wrong", styled.isEmpty());

        List<String> offences = new ArrayList<>();
        for (SymbolKind kind : SymbolKind.values()) {
            String capture = kind.captureName();
            if (styled.contains(capture) || styled.contains(generalNameOf(capture))) continue;
            offences.add("SymbolKind." + kind + " colours as @" + capture + ", which nothing styles");
        }
        assertTrue(String.join("\n", offences), offences.isEmpty());
    }

    /**
     * Capture synonyms folded before the query reaches a scheme.
     *
     * <p><b>Mirrors {@code Queries.normalizeCaptureDialect} in the syntax module</b>, which is not on this
     * source set's classpath — `core/` must not depend on the grammar module, which is the same rule that
     * keeps natives out of a dedicated server. The duplication is two entries and is preferable to the
     * alternative: giving the synonym a `--syntax-*` token of its own, which every scheme would then have
     * to define and keep identical to the name it is a synonym for, forever.</p>
     *
     * <p>If this map and that method disagree, this test reports a capture as uncoloured that the engine
     * colours fine — a false alarm rather than a missed one, which is the right way round.</p>
     */
    private static final Map<String, String> CAPTURE_DIALECT =
            Map.of("delimiter", "punctuation.delimiter");

    /** Mirrors {@code SyntaxToken.generalName()} — the dotted fallback a theme relies on. */
    private static String generalNameOf(String capture) {
        int dot = capture.lastIndexOf('.');
        return dot <= 0 ? "" : capture.substring(0, dot);
    }

    private static Path syntaxQueriesDir() {
        String relative = "src/main/resources/assets/crystalgui/syntax";
        Path fromModule = Path.of("../language").resolve(relative);
        if (Files.isDirectory(fromModule)) return fromModule;
        return Path.of("language").resolve(relative);
    }

    // ── rule 8: the UA sheet's own three rules ──────────────────────────────────────────────────

    /** The user-agent sheet's opening contract, finally with teeth, over every part: no
     * {@code !important} (it escalates above every author sheet), no {@code asset()} (must stand
     * alone with no pack loaded). */
    @Test
    public void theUserAgentSheetKeepsItsContract() {
        for (String part : partsOf(StyleSheet.DEFAULT)) {
            String css = stripComments(load(STYLES + part));
            assertTrue(part + " must not use !important", !css.contains("!important"));
            assertTrue(part + " must not reference asset()", !css.contains("asset("));
        }
    }

    // ── rule 9: the doc cannot go stale ─────────────────────────────────────────────────────────

    /**
     * <b>The token table in {@code dev-docs/CGUI_THEMING.md} regenerates from the css and matches.</b>
     * The StylePropertyRegistry lesson, automated instead of remembered: a hand-maintained list
     * "goes stale silently", so this one is generated — and on failure the message IS the fresh
     * table, ready to paste between the markers.
     */
    @Test
    public void theDocumentedTokenTableIsCurrent() throws IOException {
        Map<String, String> rows = new TreeMap<>();
        for (String[] source : new String[][]{
                {THEMES + "base.css", "base.css"},
                {THEMES + "crystal-dark.css", "crystal-dark.css"},
                {SCHEMES + "base.css", "schemes/base.css"},
                {SCHEMES + "islands-dark.css", "islands-dark.css"}}) {
            definitionsOf(load(source[0])).forEach((name, value) ->
                    rows.putIfAbsent(name, "| `" + name + "` | `" + value.replaceAll("\\s+", " ") + "` | " + source[1] + " |"));
        }
        String expected = String.join("\n", rows.values());

        Path doc = docPath();
        String text = Files.readString(doc, StandardCharsets.UTF_8);
        int begin = text.indexOf("<!-- TOKENS:BEGIN -->");
        int end = text.indexOf("<!-- TOKENS:END -->");
        assertTrue("dev-docs/CGUI_THEMING.md is missing its TOKENS markers", begin >= 0 && end > begin);

        // drop the marker line and the table header, keep the data rows
        String documented = text.substring(begin, end).lines()
                .filter(line -> line.startsWith("| `"))
                .reduce((a, b) -> a + "\n" + b).orElse("");
        if (!documented.equals(expected)) {
            fail("The generated token table in dev-docs/CGUI_THEMING.md is stale. Paste this between the markers"
                    + " (keeping the header row):\n| Token | Value | Defined in |\n|---|---|---|\n" + expected);
        }
    }

    /** The doc, found from the test's working directory — Gradle runs tests from the module dir,
     * IDEs sometimes from the repo root; try both rather than encoding one runner's habit. */
    private static Path docPath() {
        Path fromModule = Path.of("../dev-docs/CGUI_THEMING.md");
        if (Files.exists(fromModule)) return fromModule;
        Path fromRoot = Path.of("dev-docs/CGUI_THEMING.md");
        assertTrue("cannot locate dev-docs/CGUI_THEMING.md from " + Path.of("").toAbsolutePath(),
                Files.exists(fromRoot));
        return fromRoot;
    }

    // ── helpers ─────────────────────────────────────────────────────────────────────────────────

    private static final Set<String> GENERIC_FAMILIES = Set.of("serif", "sans-serif", "monospace", "cursive", "fantasy");

    /**
     * <b>Every shipped {@code font-family} stack must end in a generic name or begin with a family that loads</b>: one a shipped sheet declares
     * with {@code @font-face}, every one of whose files loads, or {@code monospace} or {@code inherit}.
     *
     * <p>A stack where nothing loads makes {@code FontFamilyCache.build} throw the first time a widget with that rule
     * is measured, so the sheet parses, every test passes, and the application dies the first time somebody opens
     * that one panel. It shipped that way on the Run console's input row.</p>
     */
    @Test
    public void everyShippedFontFamilyResolves() {
        assertFalse(StyleSheet.DEFAULT.getRules().isEmpty());
        Pattern fontFace = Pattern.compile("@font-face\\s*\\{[^}]*}");
        Pattern declaration = Pattern.compile("font-family\\s*:\\s*([^;}]+)");
        List<String> broken = new ArrayList<>();
        for (String sheet : STRUCTURE_SHEETS) {
            String css = fontFace.matcher(stripComments(load(STYLES + sheet))).replaceAll("");
            Matcher declarations = declaration.matcher(css);
            while (declarations.find()) {
                String[] stack = declarations.group(1).split(",");
                // A stack ending in a generic name draws whatever is installed before it
                if (GENERIC_FAMILIES.contains(stack[stack.length - 1].trim())) continue;
                for (String entry : stack) {
                    String name = entry.trim().replaceAll("^[\"']|[\"']$", "").trim();
                    if (name.isEmpty() || name.startsWith("var(")) continue;
                    if (name.equals("monospace") || name.equals("inherit") || declaredAndLoads(name)) break;
                    // The rest of a stack that begins with a shipped family is fallbacks, installed or not
                    broken.add(sheet + ": " + name);
                    break;
                }
            }
        }
        assertTrue("font-family entries that load nothing — FontFamilyCache THROWS on these, so the first"
                + " widget to be measured with one takes the application down:\n" + String.join("\n", broken),
                broken.isEmpty());
    }

    /** A family a shipped {@code @font-face} declares, every one of whose files is there. */
    private static boolean declaredAndLoads(String family) {
        List<FontFaceRule> faces = FontFaces.family(family);
        for (FontFaceRule face : faces) {
            for (FontFaceRule.Source source : face.sources()) {
                if (!source.local() && !resolvesAsFont(source.name())) return false;
            }
        }
        return !faces.isEmpty();
    }

    /** A font's path, the way {@code FontFamilyCache} reads it. */
    private static boolean resolvesAsFont(String path) {
        String asset = path;
        int colon = asset.indexOf(':');
        if (colon <= 0) return false;
        String resource = "/assets/" + asset.substring(0, colon) + "/" + asset.substring(colon + 1);
        try (InputStream in = StyleGovernanceTest.class.getResourceAsStream(resource)) {
            return in != null;
        } catch (IOException unreadable) {
            return false;
        }
    }

    private static String load(String resource) {
        try (InputStream in = StyleGovernanceTest.class.getResourceAsStream(resource)) {
            if (in == null) fail("shipped resource missing: " + resource);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private static String stripComments(String css) {
        return css.replaceAll("(?s)/\\*.*?\\*/", "").replaceAll("//[^\\n]*", "");
    }

    // ── rule 12: a line is never the colour of what it is drawn on ──────────────────────────────

    /**
     * <b>Within one component's token group, nothing that MARKS may resolve to the value of what it is
     * marked on.</b>
     *
     * <p>This is the single most repeated defect in the styling work, and it never once looked like a
     * colour mistake. Four separate times a token was derived to a role whose value happened to equal the
     * surface it sits on, and each time the result was a control that resolved correctly, cascaded
     * correctly, painted correctly, and was invisible:</p>
     *
     * <ul>
     *   <li>{@code --menu-separator} came from {@code --divider}, which equals {@code --surface-overlay} —
     *       so every section break in every menu was drawn in the menu's own fill.</li>
     *   <li>{@code --find-bar-editor-bg} came from {@code --surface-panel}, which equals {@code --surface-editor}
     *       — a bar whose own comment says it "has to paint its own ground" painting it in the document's.</li>
     *   <li>{@code --find-bar-action-disabled-bg} was that same value, so disabled actions vanished into the
     *       bar and read as three grey words.</li>
     *   <li>{@code --status-bar-sep} came from {@code --divider}, ~5 points from {@code --surface-base} —
     *       painted, and effectively absent.</li>
     * </ul>
     *
     * <h3>Pairing by name prefix, which is what makes it checkable at all</h3>
     *
     * <p>The general question — "is this element's line the colour of its parent's fill?" — needs the DOM,
     * and a stylesheet has no DOM. But component tokens are already grouped by prefix ({@code --menu-*},
     * {@code --status-bar-*}, {@code --find-bar-*}), and a group's {@code -bg} IS the surface its own
     * {@code -fg}/{@code -sep}/{@code -border} are drawn on. That convention is not enforced anywhere and
     * does not need to be: where it holds, this catches the bug; where a group has no {@code -bg}, there
     * is simply nothing to compare and the test says nothing.</p>
     *
     * <p>Equality only, deliberately — no perceptual threshold. A near-miss is a judgement call about how
     * visible is visible enough, and a test that fails on a judgement call gets tuned until it stops
     * failing. Exact equality is never intentional, so it never needs arguing about.</p>
     */
    @Test
    public void nothingIsDrawnInTheColourOfWhatItSitsOn() {
        for (String theme : List.of("crystal-dark.css", "crystal-light.css")) {
            Map<String, String> defs = themed(theme, "islands-dark.css");

            List<String> clashes = new ArrayList<>();
            for (String name : defs.keySet()) {
                String suffix = markSuffixOf(name);
                if (suffix == null) continue;
                String background = name.substring(0, name.length() - suffix.length()) + "-bg";
                String mark = defs.get(name);
                String surface = defs.get(background);
                if (mark == null || surface == null) continue;
                // A deliberate no-fill is not a clash: it is the absence of a mark, not a mark that
                // happens to match. Same constant the derivation rule already exempts.
                if (mark.equalsIgnoreCase("#00000000")) continue;
                if (mark.equalsIgnoreCase(surface)) {
                    clashes.add(name + " resolves to " + mark + ", the same as " + background);
                }
            }
            assertTrue(theme + " draws something in the colour of what it sits on:" + NL
                    + String.join(NL, clashes), clashes.isEmpty());
        }
    }

    private static final String NL = System.lineSeparator();

    /** The part of a token name that says "this MARKS a surface", or null if it does not. */

    private static String markSuffixOf(String name) {
        for (String suffix : List.of("-fg", "-sep", "-separator", "-border")) {
            if (name.endsWith(suffix)) return suffix;
        }
        return null;
    }

    private static Map<String, String> definitionsOf(String css) {
        Map<String, String> defs = new HashMap<>();
        Matcher def = VAR_DEF.matcher(stripComments(css));
        while (def.find()) defs.put(def.group(1), def.group(2).trim());
        return defs;
    }

    /** Removes every {@code var(...)} span, nested parens handled, leaving the rest of the text. */
    private static String removeVarSpans(String css) {
        StringBuilder out = new StringBuilder(css.length());
        int i = 0;
        while (i < css.length()) {
            int start = css.indexOf("var(", i);
            if (start < 0) {
                out.append(css, i, css.length());
                break;
            }
            out.append(css, i, start);
            int depth = 0;
            int j = start + 3;
            for (; j < css.length(); j++) {
                char c = css.charAt(j);
                if (c == '(') depth++;
                else if (c == ')' && --depth == 0) break;
            }
            i = j + 1;
        }
        return out.toString();
    }
}
