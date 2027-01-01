package com.crystalgui.style.sheet;

import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.animation.AnimationGrammar;
import com.crystalgui.style.variable.VariableProperty;
import com.crystalgui.style.property.StyleProperty;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.Objects;
import java.util.HashSet;
import java.util.regex.Pattern;
import java.util.regex.Matcher;
import com.crystalgui.style.animation.AnimationRange;
import com.crystalgui.style.animation.Keyframes;
import com.crystalgraphics.storage.web.CgWebUrl;
import com.crystalgraphics.storage.web.CgDataUrl;
import com.crystalgraphics.job.CgJob;
import com.crystalgraphics.job.CgJobLane;
import com.crystalgraphics.trace.CgTrace;
import com.crystalgraphics.util.io.CgIO;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.core.trace.UiTrace;
import com.crystalgui.style.StyleEngine;
import com.crystalgui.style.StyleOrigin;
import com.crystalgui.style.invalidation.InvalidationSets;
import com.crystalgui.style.selector.CompoundSelector;
import com.crystalgui.style.selector.ScopeRule;
import com.crystalgui.style.selector.Selector;
import com.crystalgui.style.selector.SelectorList;
import com.crystalgui.style.selector.SelectorMatcher;
import com.crystalgui.style.selector.SharingTests;
import com.crystalgui.style.selector.SimpleSelector;
import com.crystalgui.style.Styleable;
import com.crystalgui.style.property.StyleValue;
import com.crystalgui.style.property.visual.text.CounterStyleRule;
import com.crystalgui.style.property.visual.text.CounterStyles;
import com.crystalgui.style.variable.CustomFunction;
import com.crystalgui.style.variable.CustomFunctions;
import com.crystalgui.style.sheet.syntax.CssSyntax;
import com.crystalgui.style.sheet.syntax.Mixins;
import com.crystalgui.style.sheet.syntax.CssTokenizer;
import com.crystalgui.style.sheet.syntax.CssToken;
import com.crystalgui.style.variable.DeferredValue;
import com.crystalgui.style.variable.StyleEnvironment;
import javax.annotation.Nullable;

import lombok.Getter;

import java.util.Collection;
import java.util.Collections;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Set;
import java.util.LinkedHashSet;
import java.util.Deque;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Optional;
import java.util.StringJoiner;
import java.util.TreeMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * A parsed LSS-subset stylesheet: an ordered list of {@link StyleRule}s, bucket-indexed by the
 * rightmost compound selector's id/class/type for fast per-element candidate lookup.
 *
 * <p>Supported syntax: {@code selector, selector { name: value; --name: value !important; }}, with id, class, type
 * and pseudo-class selectors, positions, {@code :is()}, {@code :where()}, {@code :not()}, {@code :state()},
 * {@code :host}, {@code ::part()}, {@code ::slotted()}, {@code ::highlight()}, all four combinators, and {@code @scope}.
 * Not other at-rules.
 *
 * <p>A sheet is read once and shared by every document: what a {@code var()} in it comes to is each element's own
 * business ({@link DeferredValue}).
 *
 * <p>{@code sourceOrder} is local to one sheet — two different sheets that both match the same
 * element+property at identical specificity fall back to sheet registration order in
 * {@code StyleEngine}, not a single global counter. Acceptable v1 simplification: real-world
 * stylesheets rarely need cross-sheet tie-breaking at the same specificity.
 *
 * <h3>Client-side only</h3>
 * <p><b>This class cannot be loaded without CrystalGraphics</b>, and that is deliberate rather than
 * an oversight. {@link #DEFAULT} is a {@code static final}, so merely touching the class reads
 * the built-in stylesheet through {@code CgIO} — which means even {@link #parse(String)}, an API that
 * reads no file, throws {@code NoClassDefFoundError} on a dedicated server.</p>
 *
 * <p>Nothing server-side needs it: a networked UI ships stylesheets <em>by reference</em> and the
 * client — which always has CrystalGraphics — resolves and parses them. Code that only needs to turn
 * declaration text into values, such as an element's inline {@code style}, uses
 * {@link DeclarationParser} instead, which is free of both this class and CrystalGraphics.</p>
 */
public final class StyleSheet {

    // Above DEFAULT, whose reading uses it
    private static final Pattern IMPORT_LAYER =
            Pattern.compile("(?i)\\s+layer(?:\\(\\s*([\\w.-]+)\\s*\\))?\\s*;?\\s*$");

    /**
     * The built-in styles: {@code assets/crystalgui/ui/styles/crystal.css} and every file it imports, one for each
     * component. {@link #importedFiles} lists them.
     *
     * <p>Gives every widget functional (deliberately unthemed) geometry, plus a few generic layout
     * helpers. <b>Not applied automatically</b> — hand it to the engine like any other sheet:</p>
     * <pre>{@code window.getStyleEngine().addStylesheet(StyleSheet.DEFAULT);}</pre>
     *
     * <p>It carries {@link StyleOrigin#USER_AGENT}, so any author sheet added alongside it wins at
     * any specificity. Add it before or after a theme — the ordering genuinely doesn't matter.</p>
     */
    public static final StyleSheet DEFAULT = loadUserAgentSheet();

    private final List<StyleRule> rules;
    /** Cascade origin every declaration in this sheet is applied at — see {@link StyleEngine}. 
     * -- GETTER --
     * Cascade origin every non-
     *  declaration in this sheet is applied at. 
     */
    @Getter
    private final StyleOrigin origin;
    /** By what chooses the element they are for, or the host of the part they are for. */
    private final Buckets ordinary = new Buckets();
    /** By what is in {@code ::slotted()}: what is before it is the slot, and not the element. */
    private final Buckets slotted = new Buckets();
    /** Those that can be for a host, from a sheet on its shadow tree. One can be in {@link #ordinary} too. */
    private final List<StyleRule> ofHost = new ArrayList<>();

    /** Rules, by an id, class or type of the compound that chooses an element. */
    private static final class Buckets {
        private final Map<String, List<StyleRule>> byId = new HashMap<>();
        private final Map<String, List<StyleRule>> byClass = new HashMap<>();
        private final Map<String, List<StyleRule>> byType = new HashMap<>();
        private final List<StyleRule> universal = new ArrayList<>();
        private boolean empty = true;

        void add(StyleRule rule, List<SimpleSelector> tests) {
            empty = false;
            String id = null;
            String cls = null;
            String type = null;
            for (SimpleSelector each : tests) {
                switch (each.kind()) {
                    case ID -> id = each.name();
                    case CLASS -> { if (cls == null) cls = each.name(); }
                    case TYPE -> type = each.name();
                    default -> { }
                }
            }
            // ONE BUCKET PER RULE, Blink's: an element the rule matches carries every key of its compound, so any one
            // of them finds it, and a rule in one bucket needs no de-duplication per lookup.
            if (id != null) byId.computeIfAbsent(id, k -> new ArrayList<>()).add(rule);
            else if (cls != null) byClass.computeIfAbsent(cls, k -> new ArrayList<>()).add(rule);
            else if (type != null) byType.computeIfAbsent(type, k -> new ArrayList<>()).add(rule);
            else universal.add(rule);
        }

        List<StyleRule> candidatesFor(Styleable element) {
            // NO DE-DUPLICATION: a rule is in exactly one bucket, and an element asks each of its buckets once.
            List<StyleRule> candidates = new ArrayList<>(universal);
            if (!element.getId().isEmpty()) addAll(candidates, byId.get(element.getId()));
            for (String cls : element.getClasses()) addAll(candidates, byClass.get(cls));
            for (String type : element.typeKeys()) addAll(candidates, byType.get(type));
            return candidates;
        }

        private static void addAll(List<StyleRule> into, @Nullable List<StyleRule> bucket) {
            if (bucket != null) into.addAll(bucket);
        }

        void clear() {
            byId.clear();
            byClass.clear();
            byType.clear();
            universal.clear();
            empty = true;
        }
    }

    /** What a change reaches through this sheet's selectors. */
    private final InvalidationSets invalidation = new InvalidationSets();
    private final SharingTests sharingTests = new SharingTests();

    private volatile List<String> layers = List.of();
    private volatile Map<String, Keyframes> keyframes = Map.of();
    private volatile Map<String, PropertyRule> properties = Map.of();
    private volatile Map<String, PositionTryRule> positionTries = Map.of();

    /** Its {@code @position-try} rules named {@code name}, or null. */
    @Nullable
    public PositionTryRule positionTry(String name) {
        return positionTries.get(name);
    }

    /** Its {@code @property} rules by the name each registers. */
    public Map<String, PropertyRule> properties() {
        return properties;
    }

    /** Its {@code @keyframes} named {@code name}, or null. */
    @Nullable
    public Keyframes keyframes(String name) {
        return keyframes.get(name);
    }

    /** The engines this sheet is installed in, weakly: told when its {@code @keyframes} are edited. */
    private final java.util.Set<StyleEngine> engines =
            java.util.Collections.synchronizedSet(java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>()));

    /** {@code engine} holds this sheet from now on. */
    public void attach(StyleEngine engine) {
        engines.add(engine);
    }

    /** Its editable {@code @keyframes} by name, made when first asked for; a file read again puts the rules back. */
    private final Map<String, KeyframesRule> editable = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * Its {@code @keyframes} named {@code name}, to read and edit from Java, or null.
     *
     * <pre>{@code
     * sheet.keyframesRule("pulse").appendRule("50% { opacity: 0.5; }");   // running animations follow
     * }</pre>
     */
    @Nullable
    public KeyframesRule keyframesRule(String name) {
        KeyframesRule had = editable.get(name);
        if (had != null) return had;
        for (CssSyntax.Rule rule : CssSyntax.rules(source.text())) {
            if (rule.atRule() == null || !(rule.atRule().equalsIgnoreCase("@keyframes")
                    || rule.atRule().equalsIgnoreCase("@-webkit-keyframes"))) continue;
            String text = source.text().substring(rule.start(), rule.end());
            int head = text.indexOf("keyframes") + "keyframes".length();
            int open = text.indexOf('{');
            if (open < 0 || head > open) continue;
            String written = text.substring(head, open).trim();
            if (written.length() > 1 && (written.charAt(0) == '"' || written.charAt(0) == '\'')) {
                written = written.substring(1, written.length() - 1);
            }
            if (!written.equals(name)) continue;
            KeyframesRule parsed = KeyframesRule.parse(this, name, text);
            if (parsed != null) had = parsed;
        }
        if (had == null && keyframes.containsKey(name)) had = new KeyframesRule(this, name);
        if (had != null) editable.put(name, had);
        return had;
    }

    /**
     * Adds an {@code @keyframes} rule, replacing one of the name, and answers it.
     *
     * <pre>{@code
     * sheet.insertKeyframes("@keyframes pulse { from { opacity: 1 } to { opacity: 0.4 } }");
     * }</pre>
     *
     * @throws IllegalArgumentException when it is no {@code @keyframes} rule with a name and a block
     */
    public KeyframesRule insertKeyframes(String css) {
        Optional<Keyframes> read = keyframesOf(css, source.place(1, "@keyframes"));
        if (read.isEmpty()) throw new IllegalArgumentException("'" + css + "' is no @keyframes rule with a name and a block");
        String name = read.get().name();
        KeyframesRule rule = KeyframesRule.parse(this, name, css);
        if (rule == null) throw new IllegalArgumentException("'" + css + "' has no block");
        editable.put(name, rule);
        Map<String, Keyframes> next = new HashMap<>(keyframes);
        next.put(name, read.get());
        keyframes = Map.copyOf(next);
        revision++;
        engagedEngines();
        return rule;
    }

    /** Takes the {@code @keyframes} named {@code name} out; the animations that named it stop. */
    public void deleteKeyframes(String name) {
        editable.remove(name);
        if (!keyframes.containsKey(name)) return;
        Map<String, Keyframes> next = new HashMap<>(keyframes);
        next.remove(name);
        keyframes = Map.copyOf(next);
        revision++;
        engagedEngines();
    }

    private void engagedEngines() {
        StyleEngine[] each;
        synchronized (engines) {
            each = engines.toArray(new StyleEngine[0]);
        }
        for (StyleEngine engine : each) engine.keyframesEdited();
    }

    private static void add(List<Keyframes.Frame> frames, Keyframes.Frame next) {
        Set<StyleProperty<?>> named = new HashSet<>();
        for (StyleRule.Declaration each : next.declarations()) named.add(each.property());
        int alike = -1;
        for (int i = 0; i < frames.size(); i++) {
            Keyframes.Frame had = frames.get(i);
            if (had.offset() != next.offset() || had.phase() != next.phase()) continue;
            if (Objects.equals(had.easing(), next.easing()) && Objects.equals(had.composition(), next.composition())) alike = i;
            List<StyleRule.Declaration> kept = new ArrayList<>(had.declarations());
            if (kept.removeIf(each -> named.contains(each.property()))) {
                frames.set(i, new Keyframes.Frame(had.offset(), List.copyOf(kept), had.easing(), had.composition(), had.phase()));
            }
        }
        if (alike < 0) {
            frames.add(next);
            return;
        }
        Keyframes.Frame had = frames.get(alike);
        List<StyleRule.Declaration> both = new ArrayList<>(had.declarations());
        both.addAll(next.declarations());
        frames.set(alike, new Keyframes.Frame(had.offset(), List.copyOf(both), had.easing(), had.composition(), had.phase()));
    }

    /** {@code rule} was edited: its frames are made again, and every document with this sheet matches again. */
    void keyframesEdited(KeyframesRule rule) {
        Optional<Keyframes> read = rule.rules().isEmpty() ? Optional.of(new Keyframes(rule.name(), List.of()))
                : keyframesOf(rule.cssText(), source.place(1, "@keyframes"));
        if (read.isEmpty()) return;
        Map<String, Keyframes> next = new HashMap<>(keyframes);
        next.put(rule.name(), read.get());
        keyframes = Map.copyOf(next);
        revision++;
        engagedEngines();
    }

    private static void unnamedLayers(SourcePlace at) {
        CrystalGuiCore.LOGGER.warn("{}:{} Skipping '@layer': it takes names, as '@layer base, theme.dark;', or one name"
                + " before a block", at.sheet(), at.line());
    }

    /** The {@code @layer}s it names, in the order first named; a nested one as {@code outer.inner}. */
    public List<String> layers() {
        return layers;
    }

    /** What a change to anything in this sheet's selectors can reach. */
    public InvalidationSets invalidation() {
        return invalidation;
    }

    /** What else has to agree for two elements to match this sheet's selectors alike. */
    public SharingTests sharingTests() {
        return sharingTests;
    }

    /** The text {@link #rules} were read from: what an editor's ranges are offsets into. */
    private Source source;
    /** What {@link #parse(String, String, Map)} was given, kept for a re-read. */
    private Map<String, String> typeNames = Map.of();

    /** Moves each time the rules change where the sheet stands. @see #revision */
    private volatile int revision;

    /** The files {@code @import} read the rules from, for a reload of one of them. */
    private Set<String> imported;

    private final boolean theme;

    private Object declarationKey;

    private StyleSheet(Source source, List<StyleRule> rules, Set<String> imported, StyleOrigin origin, boolean theme) {
        this.theme = theme;
        this.source = source;
        this.declarationKey = declarationKey(source);
        this.imported = imported;
        // A COPY the sheet owns: replaceRules has to be able to empty it.
        this.rules = new ArrayList<>(rules);
        this.origin = origin;
        for (var rule : this.rules) index(rule);
    }

    /**
     * A sheet's text, and which file each part of it came from.
     *
     * @param names what a warning calls the part that starts at each line, by that line, from 1
     * @param files the asset each part was read from, by the same lines: what its relative {@code url()}s are read from;
     *              absent for a part with none
     */
    record Source(String text, NavigableMap<Integer, String> names, NavigableMap<Integer, String> files) {

        /** One part, whose file is {@code name} where it names a {@code .css} asset. */
        static Source of(String text, String name) {
            return of(text, name, name.indexOf(':') > 0 && name.endsWith(".css") ? name : null);
        }

        static Source of(String text, String name, @Nullable String file) {
            TreeMap<Integer, String> names = new TreeMap<>(), files = new TreeMap<>();
            names.put(1, name);
            if (file != null) files.put(1, file);
            return new Source(text, names, files);
        }

        /** The asset the part holding {@code line} came from, or null. */
        @Nullable
        String file(int line) {
            Map.Entry<Integer, String> part = names.floorEntry(line);
            return part == null ? null : files.get(part.getKey());
        }

        SourcePlace place(int line, String selectors) {
            Map.Entry<Integer, String> file = names.floorEntry(line);
            return new SourcePlace(file.getValue(), line - file.getKey() + 1, selectors);
        }
    }

    /**
     * Parses {@code source}. A warning calls it a stylesheet; give it a name where it has one:
     *
     * <pre>{@code
     * StyleSheet.parse(".price { color: var(--gold); }");
     * StyleSheet.parse(css, "mymod:prices");      // warnings start "mymod:prices:1"
     * // Named by its file: url(icons/coin.png) reads mymod:ui/styles/icons/coin.png
     * StyleSheet.parse(css, "mymod:ui/styles/prices.css");
     * }</pre>
     */
    public static StyleSheet parse(String source) {
        return parse(source, UNNAMED);
    }

    /** What a warning calls a sheet parsed with no name. */
    private static final String UNNAMED = "a stylesheet";

    /** As {@link #parse(String)}, called {@code name} in a warning. */
    public static StyleSheet parse(String source, String name) {
        return parse(Source.of(source, name), StyleOrigin.STYLESHEET);
    }

    /**
     * As {@link #parse(String, String)}, for a sheet whose types with no namespace are another's: the {@code <style>}
     * of an SVG drawing, where {@code text} is the drawing's and not the UI's.
     *
     * <pre>{@code
     * StyleSheet.parse("text { fill: gold }", "a drawing's style", Map.of("text", "svg:text"));
     * }</pre>
     *
     * <p>{@code @import}ed files are read the same way.</p>
     *
     * @param typeNames each type as written, to its {@code namespace:name}
     */
    public static StyleSheet parse(String source, String name, Map<String, String> typeNames) {
        return read(Source.of(source, name), false, StyleOrigin.STYLESHEET, typeNames);
    }

    /** The cascade origin its rules are at: {@code USER_AGENT} for the engine's own sheets. */
    public StyleOrigin origin() {
        return origin;
    }

    /**
     * A sheet the engine makes at the user agent's origin, below every author sheet, as Chromium's generated view
     * transition styles are: an author's rule for the same element always wins over it.
     *
     * <pre>{@code
     * StyleSheet moves = StyleSheet.userAgent("@keyframes -ua-slide { from { left: 0px } }", "view transition");
     * document.styles().addStylesheet(moves);
     * }</pre>
     */
    public static StyleSheet userAgent(String source, String name) {
        return parse(Source.of(source, name), StyleOrigin.USER_AGENT);
    }

    /** As {@link #userAgent(String, String)}, with types that are another's, as in {@link #parse(String, String, Map)}. */
    public static StyleSheet userAgent(String source, String name, Map<String, String> typeNames) {
        return read(Source.of(source, name), false, StyleOrigin.USER_AGENT, typeNames);
    }

    static StyleSheet parse(Source source, StyleOrigin origin) {
        return read(source, false, origin, Map.of());
    }

    private static StyleSheet read(Source source, boolean theme, StyleOrigin origin, Map<String, String> typeNames) {
        Imports imports = new Imports(typeNames);
        List<StyleRule> rules = rulesOf(source, theme, imports);
        StyleSheet sheet = new StyleSheet(source, imports.waiting ? List.of() : rules, imports.files, origin, theme);
        sheet.typeNames = typeNames;
        sheet.layers = List.copyOf(imports.layers);
        sheet.keyframes = Map.copyOf(imports.keyframes);
        sheet.properties = Map.copyOf(imports.properties);
        sheet.positionTries = Map.copyOf(imports.positionTries);
        sheet.followWeb(imports);
        return sheet;
    }

    /** What a parse's {@code @import}s read. */
    private static final class Imports {
        final Map<String, String> typeNames;

        Imports(Map<String, String> typeNames) {
            this.typeNames = typeNames;
        }

        /** Every file and address read, for a reload of one of them. */
        final Set<String> files = new LinkedHashSet<>();
        /** One from the web has not landed, so the sheet has no rules yet. */
        boolean waiting;
        /** Every {@code @layer} named, in the order first named. */
        Set<String> layers = new LinkedHashSet<>();
        /** Its {@code @keyframes} by name, a later one in place of an earlier. */
        final Map<String, Keyframes> keyframes = new HashMap<>();
        /** Its {@code @property} rules by name, a later one in place of an earlier. */
        final Map<String, PropertyRule> properties = new HashMap<>();
        final Map<String, PositionTryRule> positionTries = new HashMap<>();
    }

    /** What it imports from the web landed or changed: read again at its next use. */
    private volatile boolean stale;

    private static final AtomicInteger GONE_STALE = new AtomicInteger();

    /** Any thread. */
    void stale() {
        stale = true;
        GONE_STALE.incrementAndGet();
    }

    /** Moves when any sheet has to be read again: what tells a document to look at its own sheets' {@link #revision}. */
    public static int goneStale() {
        return GONE_STALE.get();
    }

    /** Reads it again where it is stale, on the thread that is using it. */
    private void current() {
        if (!stale) return;
        synchronized (this) {
            if (!stale) return;
            stale = false;
            reread();
        }
    }

    /** Reads this sheet again when what it imports from the web lands or changes. */
    private void followWeb(Imports imports) {
        boolean landedMeanwhile = imports.waiting;
        for (String file : imports.files) {
            if (!CgWebUrl.is(file)) continue;
            WebSheets.Entry entry = WebSheets.of(file);
            entry.readBy(this);
            landedMeanwhile &= !entry.pending();
        }
        // Landed between the parse and here, so nothing is left to say so
        if (landedMeanwhile) reread();
    }

    /** Parses its text again: what it imports changed. */
    void reread() {
        refill(source);
    }

    /**
     * Parses a theme's or an editor scheme's rules. What {@link #themeVariables} reads is left out, as a theme's
     * variables are not a rule's: they go under every sheet, the user-agent's included.
     */
    public static StyleSheet parseTheme(String source, String name) {
        return read(Source.of(source, name), true, StyleOrigin.STYLESHEET, Map.of());
    }

    /** The variables a theme or a scheme defines, as written: those of its {@code theme}, {@code scheme} and {@code :root} rules. */
    public static Map<String, String> themeVariables(String source) {
        Map<String, String> out = new LinkedHashMap<>();
        for (CssSyntax.Rule rule : CssSyntax.rules(source)) {
            if (!holdsThemeVariables(rule)) continue;
            for (CssSyntax.Declaration each : rule.declarations()) {
                if (each.isCustom()) out.put(each.name(), each.value());
            }
        }
        return out;
    }

    private static boolean holdsThemeVariables(CssSyntax.Rule rule) {
        // In an @scope, a rule for :root or anything else is an ordinary one
        if (rule.selectors().isEmpty() || rule.scope() != null) return false;
        for (CssSyntax.Selector selector : rule.selectors()) {
            String text = selector.text();
            if (!text.equals("theme") && !text.equals("scheme") && !text.equals(":root")) return false;
        }
        return true;
    }

    /** The rules of {@code source} after those of what it imports; {@code imports} gains every file read. */
    private static List<StyleRule> rulesOf(Source source, boolean theme, Imports imports) {
        return rulesOf(source, theme, imports, new ArrayDeque<>());
    }

    /** {@code @keyframes name { from { } 50% { } to { } }}, or empty, with a warning, when it has no name or frame. */
    private static Optional<Keyframes> keyframesOf(String written, SourcePlace place) {
        int open = written.indexOf('{'), close = written.lastIndexOf('}');
        // `@keyframes` or its prefixed alias `@-webkit-keyframes`
        int head = written.indexOf("keyframes") + "keyframes".length();
        String name = open < 0 || head > open ? "" : written.substring(head, open).trim();
        // A quoted name may be anything; an identifier may not be none or a CSS-wide keyword
        if (!name.isEmpty() && (!AnimationGrammar.NAME.test(name) || name.equalsIgnoreCase("none"))) {
            CrystalGuiCore.LOGGER.warn("{} can't be named '{}' — skipping", place.of("@keyframes"), name);
            return Optional.empty();
        }
        if (name.length() > 1 && (name.charAt(0) == '"' || name.charAt(0) == '\'')) {
            name = name.substring(1, name.length() - 1);
        }
        name = CssParsingUtil.unescape(name);
        if (name.isEmpty() || close <= open) {
            CrystalGuiCore.LOGGER.warn("{} needs a name and a block — skipping", place.of("@keyframes"));
            return Optional.empty();
        }
        // Blocks at one offset are one frame where they ease and compose alike; a later one takes a property from the others
        List<Keyframes.Frame> out = new ArrayList<>();
        for (CssSyntax.Rule frame : CssSyntax.rules(written.substring(open + 1, close))) {
            List<StyleRule.Declaration> declarations = new ArrayList<>();
            for (CssSyntax.Declaration declared : frame.declarations()) {
                // `!important` is ignored in a frame, as CSS has it
                if (declared.important()) continue;
                if (declared.isCustom()) {
                    declarations.add(new StyleRule.Declaration(VariableProperty.of(declared.name()),
                            StyleValue.of(declared.value(), declared.value().trim()), false));
                } else {
                    DeclarationParser.parse(declarations, declared, place);
                }
            }
            for (CssSyntax.Selector selector : frame.selectors()) {
                FrameKey key = keyOf(selector.text());
                if (key == null) {
                    CrystalGuiCore.LOGGER.warn("{}: '{}' is no keyframe: from, to, a percentage or a timeline range and a percentage",
                            place.of(name), selector.text());
                } else {
                    add(out, Keyframes.Frame.of(key.offset, key.phase, declarations));
                }
            }
        }
        // Plain frames by offset, then each phase's by its offset: the order a keyframes rule keeps them in
        out.sort(java.util.Comparator.<Keyframes.Frame>comparingInt(each -> each.phase() == null ? -1 : each.phase().ordinal())
                .thenComparingDouble(Keyframes.Frame::offset));
        return Optional.of(new Keyframes(name, List.copyOf(out)));
    }

    /** Where a keyframe sits: a share of the animation, or of one of a view timeline's ranges (`entry 25%`). */
    private record FrameKey(@Nullable AnimationRange.Phase phase, float offset) {
    }

    @Nullable
    static FrameKey keyOf(String selector) {
        String[] words = selector.trim().split("\\s+");
        if (words.length == 2) {
            AnimationRange.Phase phase = AnimationRange.phase(words[0].toLowerCase(java.util.Locale.ROOT));
            Float share = phase == null ? null : offsetOf(words[1]);
            return share == null || !words[1].endsWith("%") ? null : new FrameKey(phase, share);
        }
        Float offset = words.length == 1 ? offsetOf(words[0]) : null;
        return offset == null ? null : new FrameKey(null, offset);
    }

    @Nullable
    private static Float offsetOf(String selector) {
        if (selector.equalsIgnoreCase("from")) return 0f;
        if (selector.equalsIgnoreCase("to")) return 1f;
        if (!selector.endsWith("%")) return null;
        try {
            float percent = Float.parseFloat(selector.substring(0, selector.length() - 1).trim());
            return percent >= 0f && percent <= 100f ? percent / 100f : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Past this, an {@code @import} chain is not a design. */
    private static final int MAX_IMPORT_DEPTH = 16;

    private static List<StyleRule> rulesOf(Source source, boolean theme, Imports imports, Deque<String> importing) {
        List<StyleRule> out = new ArrayList<>();
        // @import applies only before every other rule
        boolean leading = true;
        // Where this sheet's own rules start in the order, after what it imports
        int base = 0;
        List<FontFaceRule> faces = new ArrayList<>();
        List<CounterStyleRule> counterStyles = new ArrayList<>();
        Map<String, String> customMedia = new LinkedHashMap<>();
        List<CustomFunction> functions = new ArrayList<>();
        Map<String, String> locations = new LinkedHashMap<>();
        List<FontPaletteRule> palettes = new ArrayList<>();
        List<FontFeatureValues.Rule> featureValues = new ArrayList<>();
        Map<CssSyntax.Scope, Optional<ScopeRule>> scopes = new HashMap<>();
        int line = 1;
        int counted = 0;
        // The mixins are declared first, so another sheet parsed after this one can apply them
        String sheetName = source.names().firstEntry().getValue();
        Mixins.declare(sheetName.equals(UNNAMED) ? source : sheetName, CssSyntax.mixinsOf(source.text()));
        if (source.text().contains("@apply") && source.text().contains("@import")) {
            declareImportedMixins(source, new ArrayDeque<>());
        }
        for (CssSyntax.Rule rule : CssSyntax.rules(source.text(), SupportsCondition::holds)) {
            if (rule.order() < 0 && rule.atRule() == null && !rule.isStray()) continue;
            for (; counted < rule.start(); counted++) {
                if (source.text().charAt(counted) == '\n') line++;
            }
            if (rule.atRule() != null && rule.atRule().equalsIgnoreCase("@charset")) continue;
            if (rule.atRule() != null && rule.atRule().equalsIgnoreCase("@import")) {
                if (!leading) {
                    SourcePlace at = source.place(line, "@import");
                    CrystalGuiCore.LOGGER.warn("{}:{} Skipping '@import': it applies only before every other rule",
                            at.sheet(), at.line());
                    continue;
                }
                String head = source.text().substring(rule.start() + rule.atRule().length(), rule.end());
                // `layer` or `layer(name)` after the address puts the whole file in that layer
                String layer = null;
                Matcher layered = IMPORT_LAYER.matcher(head);
                if (layered.find()) {
                    // No name is a layer of its own, which no sheet can name again
                    layer = layered.group(1) != null ? layered.group(1) : CssSyntax.unnamedLayer();
                    head = head.substring(0, layered.start());
                    imports.layers.add(layer);
                }
                Set<String> outer = imports.layers;
                if (layer != null) imports.layers = new LinkedHashSet<>();
                // Each import's rules number from zero: after the ones before them
                int offset = base;
                for (StyleRule each : imported(head, source, line, theme, imports, importing)) {
                    String in = layer == null ? each.layer()
                            : each.layer() == null ? layer : layer + "." + each.layer();
                    StyleRule moved = new StyleRule(each.selector(), each.declarations(), each.variables(),
                            offset + each.sourceOrder(), each.place(), each.scope(), in, each.media());
                    out.add(moved);
                    base = Math.max(base, moved.sourceOrder() + 1);
                }
                if (layer != null) {
                    for (String named : imports.layers) outer.add(layer + "." + named);
                    imports.layers = outer;
                }
                continue;
            }
            // `@layer a, b;` before the imports is allowed, and only declares
            if (rule.atRule() != null && rule.atRule().equalsIgnoreCase("@layer")) {
                if (rule.layer() != null) Collections.addAll(imports.layers, rule.layer().split(","));
                else unnamedLayers(source.place(line, "@layer"));
                continue;
            }
            leading = false;
            if (rule.atRule() != null && rule.atRule().equalsIgnoreCase("@counter-style")) {
                String written = source.text().substring(rule.start(), rule.bodyStart() > rule.start() ? rule.bodyStart() : rule.end());
                String counterName = written.substring("@counter-style".length()).replace("{", "").trim();
                List<String[]> descriptors = new ArrayList<>();
                for (CssSyntax.Declaration each : rule.declarations()) descriptors.add(new String[] {each.name(), each.value()});
                CounterStyleRule made;
                try {
                    made = CounterStyleRule.parse(counterName, descriptors);
                } catch (NumberFormatException wrong) {
                    made = null;
                }
                if (made == null) {
                    CrystalGuiCore.LOGGER.warn("{} is not a usable @counter-style — skipping it",
                            source.place(line, "@counter-style").of(counterName));
                } else {
                    counterStyles.add(made);
                }
                continue;
            }
            if (rule.atRule() != null && rule.atRule().equalsIgnoreCase("@location")) {
                String head = source.text().substring(rule.start() + "@location".length(), rule.bodyStart() - 1).trim();
                String pathname = null;
                for (CssSyntax.Declaration each : rule.declarations()) {
                    if (each.name().equalsIgnoreCase("pathname")) pathname = each.value().trim().replaceAll("^[\"']|[\"']$", "");
                    // The spec's descriptor: pattern: url-pattern("/offers/:index")
                    if (each.name().equalsIgnoreCase("pattern")) {
                        String value = each.value().trim();
                        if (value.regionMatches(true, 0, "url-pattern(", 0, 12) && value.endsWith(")")) {
                            pathname = value.substring(12, value.length() - 1).trim().replaceAll("^[\"']|[\"']$", "");
                        }
                    }
                }
                // A name with nothing to match is valid, and matches nothing
                boolean named = head.startsWith("--") && !head.matches("(?s).*[\\s,].*");
                if (named && pathname == null && rule.declarations().isEmpty()) continue;
                if (!named || pathname == null) {
                    SourcePlace at = source.place(line, "@location");
                    CrystalGuiCore.LOGGER.warn("{}:{} Skipping '@location {}': it needs a name written with two hyphens and a"
                            + " pathname: '@location --offers {{ pathname: \"/offers/:index\"; }}'", at.sheet(), at.line(), head);
                } else {
                    locations.put(head.toLowerCase(Locale.ROOT), pathname);
                }
                continue;
            }
            if (rule.atRule() != null && rule.atRule().equalsIgnoreCase("@mixin")) {
                String head = source.text().substring(rule.start() + "@mixin".length(), rule.bodyStart() - 1);
                if (Mixins.parse(head, source.text().substring(rule.bodyStart(), rule.bodyEnd())) == null) {
                    SourcePlace at = source.place(line, "@mixin");
                    CrystalGuiCore.LOGGER.warn("{}:{} Skipping '@mixin{}': it needs a name written with two hyphens, and"
                            + " parameters that are --names: '@mixin --badge(--fill: gold) {{ ... }}'", at.sheet(), at.line(), head);
                }
                continue;
            }
            if (rule.atRule() != null && rule.atRule().equalsIgnoreCase("@function")) {
                String head = source.text().substring(rule.start(), rule.bodyStart());
                FunctionRule.parse(head.substring("@function".length(), Math.max("@function".length(), head.lastIndexOf('{'))),
                        source.text().substring(rule.bodyStart(), rule.bodyEnd()), source.place(line, "@function"))
                        .ifPresent(functions::add);
                continue;
            }
            if (rule.atRule() != null && rule.atRule().equalsIgnoreCase("@custom-media")) {
                String[] read = CustomMedia.parse(source.text().substring(rule.start(), rule.end())
                        .substring("@custom-media".length()));
                if (read == null) {
                    SourcePlace at = source.place(line, "@custom-media");
                    CrystalGuiCore.LOGGER.warn("{}:{} '@custom-media' takes a name written with two hyphens and a query:"
                            + " '@custom-media --narrow (max-width: 600px);'", at.sheet(), at.line());
                } else {
                    customMedia.put(read[0].toLowerCase(Locale.ROOT), read[1]);
                }
                continue;
            }
            if (rule.atRule() != null && rule.atRule().equalsIgnoreCase("@font-face")) {
                FontFaceRule.parse(rule.declarations(), source.place(line, "@font-face"), source.file(line))
                        .ifPresent(faces::add);
                continue;
            }
            if (rule.atRule() != null && (rule.atRule().equalsIgnoreCase("@keyframes")
                    || rule.atRule().equalsIgnoreCase("@-webkit-keyframes"))) {
                keyframesOf(source.text().substring(rule.start(), rule.end()), source.place(line, "@keyframes"))
                        .ifPresent(read -> imports.keyframes.put(read.name(), read));
                continue;
            }
            if (rule.atRule() != null && rule.atRule().equalsIgnoreCase("@position-try")) {
                String head = source.text().substring(rule.start(), rule.bodyStart());
                String name = head.substring(rule.atRule().length(), Math.max(rule.atRule().length(), head.lastIndexOf('{')));
                PositionTryRule.parse(name.trim(), rule.declarations(), source.place(line, "@position-try"))
                        .ifPresent(read -> imports.positionTries.put(read.name(), read));
                continue;
            }
            if (rule.atRule() != null && rule.atRule().equalsIgnoreCase("@property")) {
                String head = source.text().substring(rule.start(), rule.bodyStart());
                String name = head.substring(rule.atRule().length(), Math.max(rule.atRule().length(), head.lastIndexOf('{')));
                PropertyRule.parse(name.trim(), rule.declarations(), source.place(line, "@property"))
                        .ifPresent(read -> imports.properties.put(read.name(), read));
                continue;
            }
            if (rule.atRule() != null && rule.atRule().equalsIgnoreCase("@font-palette-values")) {
                // The name sits between the keyword and the brace
                String head = source.text().substring(rule.start(), rule.bodyStart());
                String name = head.substring(rule.atRule().length(), Math.max(rule.atRule().length(), head.lastIndexOf('{')));
                FontPaletteRule.parse(name, rule.declarations(), source.place(line, "@font-palette-values"))
                        .ifPresent(palettes::add);
                continue;
            }
            if (rule.atRule() != null && rule.atRule().equalsIgnoreCase("@font-feature-values")) {
                FontFeatureValues.Rule read = FontFeatureValues.parse(source.text().substring(rule.start(), rule.end()),
                        source.place(line, "@font-feature-values"));
                if (read != null) featureValues.add(read);
                continue;
            }
            if (rule.atRule() != null && rule.atRule().equalsIgnoreCase("@page")) {
                String head = source.text().substring(rule.start() + "@page".length(), rule.end());
                int body = head.indexOf('{');
                head = body < 0 ? head : head.substring(0, body);
                if (!head.isBlank() && Arrays.stream(head.split(",", -1)).anyMatch(String::isBlank)) {
                    SourcePlace at = source.place(line, "@page");
                    CrystalGuiCore.LOGGER.warn("{}:{} Skipping '@page': its list of pages has an empty one", at.sheet(),
                            at.line());
                }
                continue;
            }
            // The web's printing and its cross-document navigations: read, and nothing here prints or navigates
            if (rule.atRule() != null && (rule.atRule().equalsIgnoreCase("@page")
                    || rule.atRule().equalsIgnoreCase("@view-transition"))) {
                continue;
            }
            if (rule.atRule() != null) {
                SourcePlace at = source.place(line, rule.atRule());
                CrystalGuiCore.LOGGER.warn("{}:{} Skipping '{}' and everything inside it: the at-rules that are"
                        + " supported are '@import', '@media', '@container', '@supports', '@starting-style', '@property', '@position-try', '@layer', '@scope', '@keyframes', '@font-face', '@counter-style' and"
                        + " '@font-palette-values', '@font-feature-values', '@custom-media', '@function', '@mixin', '@location', '@navigation', and '@page' and '@view-transition', which are read, '@page' doing nothing; inside '@scope', only '@scope', '@media', '@container', '@supports', '@navigation' and '@starting-style'", at.sheet(),
                        at.line(),
                        rule.atRule());
                continue;
            }
            if (rule.isStray()) {
                String text = source.text().substring(rule.start(), rule.end()).trim();
                SourcePlace at = source.place(line, text);
                CrystalGuiCore.LOGGER.warn("{}:{} Skipping '{}': it has no selector. For the scope's root, put it in"
                        + " ':scope { ... }'", at.sheet(), at.line(), text);
                continue;
            }
            StringJoiner written = new StringJoiner(", ");
            for (CssSyntax.Selector selector : rule.selectors()) written.add(selector.text());
            SourcePlace place = source.place(line, written.toString());
            ScopeRule scope = null;
            if (rule.scope() != null) {
                scope = scopeOf(rule.scope(), scopes, place, imports.typeNames).orElse(null);
                if (scope == null) continue;
            }

            List<StyleRule.Declaration> declarations = new ArrayList<>();
            List<StyleRule.Variable> variables = new ArrayList<>();
            boolean themeVariables = theme && holdsThemeVariables(rule);
            String file = source.file(line);
            for (CssSyntax.Declaration declared : rule.declarations()) {
                CssSyntax.Declaration each = withUrls(declared, file);
                if (each.name().equalsIgnoreCase(ColorSchemes.NAME)) {
                    // The variable is what light-dark() reads; the property is what a program reads
                    if (ColorSchemes.declare(each, place, variables)) DeclarationParser.parse(declarations, each, place);
                } else if (each.name().equalsIgnoreCase(AccentColor.NAME)) {
                    // The variables are what the controls paint with; the property is what a program reads
                    if (AccentColor.declare(each, place, variables)) DeclarationParser.parse(declarations, each, place);
                } else if (!each.isCustom()) {
                    DeclarationParser.parse(declarations, each, place);
                } else if (!themeVariables) {
                    StyleRule.Variable variable = DeclarationParser.variable(each, place);
                    if (variable != null) variables.add(variable);
                }
            }
            if (declarations.isEmpty() && variables.isEmpty()) continue;
            for (CssSyntax.Selector selector : rule.selectors()) {
                // A BAD SELECTOR INVALIDATES ITSELF, NEVER THE SHEET: one :focus-within used to take six
                // unrelated panels down with it.
                try {
                    Selector read = scope == null ? Selector.parse(selector.text(), imports.typeNames)
                            : Selector.parseScoped(selector.text(), imports.typeNames);
                    out.add(new StyleRule(read, declarations, variables, base + rule.order(), place, scope, rule.layer(),
                            rule.media()));
                } catch (IllegalArgumentException unparseable) {
                    CrystalGuiCore.LOGGER.warn("{}:{} Dropping the rule for '{}': {}", place.sheet(), place.line(),
                            selector.text(), unparseable.getMessage());
                }
            }
        }
        Object key = declarationKey(source);
        FontFaces.declare(key, faces);
        CounterStyles.declare(key, counterStyles);
        CustomMedia.declare(key, customMedia);
        CustomFunctions.declare(key, functions);
        Locations.declare(key, locations);
        FontPalettes.declare(key, palettes);
        FontFeatureValues.declare(key, featureValues);
        return out;
    }

    /** The rules of the file an {@code @import} names, none where it cannot be read. */
    /**
     * The mixins of the sheets {@code source} imports, declared before its rules are read, so an {@code @apply} finds
     * one a file it imports holds. Only the files that can be read now; a web one still on its way is not.
     */
    private static void declareImportedMixins(Source source, Deque<String> chain) {
        if (chain.size() >= MAX_IMPORT_DEPTH) return;
        Matcher imports = Pattern.compile("(?m)^\\s*@import\\s+(?:url\\(\\s*)?[\"']?([^\"')\\s;]+)").matcher(source.text());
        while (imports.find()) {
            String path = imports.group(1);
            String file = source.file(1);
            String id = file == null ? path : SheetUrls.against(path, file);
            if (chain.contains(id) || id.equals(file)) continue;
            String css;
            if (CgWebUrl.is(id)) {
                WebSheets.Entry entry = WebSheets.of(id);
                css = entry.text();
            } else if (id.indexOf(':') > 1 && !CgDataUrl.is(id)) {
                css = CgIO.loadSource(id);
            } else {
                css = null;
            }
            if (css == null) continue;
            Source imported = Source.of(css, id, id);
            if (css.contains("@mixin")) Mixins.declare("import:" + id, CssSyntax.mixinsOf(css));
            chain.push(id);
            try {
                declareImportedMixins(imported, chain);
            } finally {
                chain.pop();
            }
        }
    }

    private static List<StyleRule> imported(String head, Source source, int line, boolean theme, Imports imports,
                                            Deque<String> importing) {
        SourcePlace at = source.place(line, "@import");
        CssTokenizer tokens = new CssTokenizer(head, false);
        String path = null, rest = null;
        for (CssToken type = tokens.next(); type != CssToken.EOF; type = tokens.next()) {
            if (type == CssToken.WHITESPACE || type == CssToken.COMMENT || type == CssToken.SEMICOLON) continue;
            if (path != null) {
                rest = head.substring(tokens.start()).replace(";", "").trim();
                break;
            }
            String text = tokens.text();
            if (type == CssToken.URL) {
                path = text.substring(4, text.endsWith(")") ? text.length() - 1 : text.length()).trim();
            } else if (type == CssToken.STRING && text.length() >= 2) {
                path = text.substring(1, text.length() - 1);
            } else if (type == CssToken.FUNCTION && text.equalsIgnoreCase("url(")) {
                if (tokens.next() == CssToken.WHITESPACE) tokens.next();
                String quoted = tokens.text();
                if (quoted.length() >= 2) path = quoted.substring(1, quoted.length() - 1);
                // Its closing parenthesis
                if (tokens.next() == CssToken.WHITESPACE) tokens.next();
            } else {
                break;
            }
        }
        if (path == null || path.isEmpty() || rest != null && !rest.isEmpty()) {
            CrystalGuiCore.LOGGER.warn("{}:{} Skipping '@import{}': write a url() or a string, and "
                    + "after it only 'layer' or 'layer(name)'; conditions are not supported", at.sheet(), at.line(), head.stripTrailing());
            return List.of();
        }
        String file = source.file(line);
        String id = file == null ? path : SheetUrls.against(path, file);
        int colon = id.indexOf(':'), slash = id.indexOf('/');
        boolean web = CgWebUrl.is(id);
        if (!web && (colon <= 1 || slash >= 0 && slash < colon || CgDataUrl.is(id))) {
            CrystalGuiCore.LOGGER.warn("{}:{} Skipping '@import' of '{}': it reads an http(s) address, or a file of a mod "
                    + "or a resource pack, named 'namespace:path' or relative to a sheet that has a file", at.sheet(),
                    at.line(), path);
            return List.of();
        }
        if (importing.contains(id) || id.equals(file) || importing.size() >= MAX_IMPORT_DEPTH) {
            CrystalGuiCore.LOGGER.warn("{}:{} Skipping '@import' of '{}': it imports itself, or the chain is {} long",
                    at.sheet(), at.line(), id, MAX_IMPORT_DEPTH);
            return List.of();
        }
        imports.files.add(id);
        String css;
        if (web) {
            WebSheets.Entry entry = WebSheets.of(id);
            imports.waiting |= entry.pending();
            css = entry.text();
            // Pending, or failed and said so already
            if (css == null) return List.of();
        } else {
            css = CgIO.loadSource(id);
            if (css == null) {
                CrystalGuiCore.LOGGER.warn("{}:{} Skipping '@import' of '{}': no such file", at.sheet(), at.line(), id);
                return List.of();
            }
        }
        if (file != null) importing.push(file);
        try {
            return rulesOf(Source.of(css, id, id), theme, imports, importing);
        } finally {
            if (file != null) importing.pop();
        }
    }

    /** Whether {@code @import} read any of these rules from {@code file}. */
    boolean imports(String file) {
        return imported.contains(file);
    }

    /**
     * The files its {@code @import}s read, and those files' own, in order: {@code crystalgui:ui/styles/base/reset.css}.
     */
    public List<String> importedFiles() {
        return List.copyOf(imported);
    }

    private static CssSyntax.Declaration withUrls(CssSyntax.Declaration declared, @Nullable String file) {
        String value = SheetUrls.resolve(declared.value(), file);
        return value.equals(declared.value()) ? declared : new CssSyntax.Declaration(declared.name(), value,
                declared.important(), declared.start(), declared.end(), declared.nameStart(), declared.nameEnd(),
                declared.valueStart(), declared.valueEnd(), declared.valueLimit());
    }

    /** What {@code scope} says, or nothing when it or one around it can't be read, said once for each. */
    private static Optional<ScopeRule> scopeOf(CssSyntax.Scope scope, Map<CssSyntax.Scope, Optional<ScopeRule>> known,
                                               SourcePlace firstRule, Map<String, String> typeNames) {
        Optional<ScopeRule> read = known.get(scope);
        if (read != null) return read;
        read = Optional.empty();
        Optional<ScopeRule> outer = scope.outer() == null ? null : scopeOf(scope.outer(), known, firstRule, typeNames);
        if (outer == null || outer.isPresent()) {
            try {
                if (!scope.valid()) throw new IllegalArgumentException("only '(start)' and 'to (end)' can follow it");
                // Nothing that can't be read is left out of either: a scope with fewer limits would reach further
                read = Optional.of(new ScopeRule(outer == null ? null : outer.get(),
                        scope.start() == null ? null : SelectorList.parse(scope.start(), outer != null, typeNames),
                        scope.limits() == null ? null : SelectorList.parse(scope.limits(), true, typeNames)));
            } catch (IllegalArgumentException unreadable) {
                CrystalGuiCore.LOGGER.warn("{}:{} Dropping the '@scope' around '{}', and everything in it: {}",
                        firstRule.sheet(), firstRule.line(), firstRule.selectors(), unreadable.getMessage());
            }
        }
        known.put(scope, read);
        return read;
    }

    private void index(StyleRule rule) {
        CompoundSelector subject = rule.selector().subject();
        if (file(rule, ordinary, slotted) && subject.canBeHost()) ofHost.add(rule);
        invalidation.add(rule.selector(), rule.scope());
        sharingTests.add(rule.selector(), rule.scope());
    }

    /** Files {@code rule} by what chooses its element; whether it went under {@code ordinary}. */
    private static boolean file(StyleRule rule, Buckets ordinary, Buckets slotted) {
        CompoundSelector subject = rule.selector().subject();
        SimpleSelector pseudo = subject.pseudoElement();
        if (pseudo != null && pseudo.kind() == SimpleSelector.Kind.SLOTTED) {
            slotted.add(rule, pseudo.list().selectors().get(0).subject().simple());
            return false;
        }
        // BEFORE THE PSEUDO-ELEMENT ONLY: a ::part() rule is looked up with its HOST's keys. In
        // `::part(pre-icon).mine` the class is the part's, and a rule filed under it was never
        // found, so an icon was not drawn. Only a part rule with no host shows this, as a host's own class is a
        // key of the host.
        ordinary.add(rule, subject.simple());
        return true;
    }

    /**
     * Which elements a rule under any of these {@code @media} conditions could choose, or null where this sheet has
     * none. By the keys rules are found by alone: it may say yes to an element no rule goes on to match, and never no
     * to one a rule does.
     *
     * <pre>{@code
     * Predicate<Styleable> reached = sheet.underMedia(Set.of("(max-width: 800px)"));
     * if (reached != null && reached.test(element)) engine.markDirty(element);
     * }</pre>
     */
    @Nullable
    public Predicate<Styleable> underMedia(Collection<String> conditions) {
        current();
        Buckets own = new Buckets(), slot = new Buckets();
        boolean hosts = false;
        for (StyleRule rule : rules) {
            String media = rule.media();
            if (media == null || conditions.stream().noneMatch(media::contains)) continue;
            if (file(rule, own, slot)) hosts |= rule.selector().subject().canBeHost();
        }
        if (own.empty && slot.empty) return null;
        boolean forHosts = hosts;
        return element -> {
            Styleable of = element.generatedFor() != null ? element.generatedFor() : element;
            Styleable host = of.shadowHost(), behind = element.backdropOf();
            return !own.candidatesFor(of).isEmpty()
                    // A ::part() rule is filed under its host's keys
                    || host != null && !own.candidatesFor(host).isEmpty()
                    || behind != null && !own.candidatesFor(behind).isEmpty()
                    || of.slottedInto() != null && !slot.candidatesFor(of).isEmpty()
                    || forHosts && (host != null || element.ownShadow() != null);
        };
    }

    /**
     * All rules whose bucket key could plausibly match {@code element} — a bucket hit only narrows
     * the candidate set, callers must still match each with a {@link SelectorMatcher}.
     */
    public List<StyleRule> candidatesFor(Styleable element) {
        return ordinary.candidatesFor(element);
    }

    /** As {@link #candidatesFor}, for the {@code ::slotted()} rules that could be for {@code element}, in a slot. */
    public List<StyleRule> slottedCandidatesFor(Styleable element) {
        return slotted.empty ? List.of() : slotted.candidatesFor(element);
    }

    /** Every rule that could be for the host of the shadow tree this sheet is on, or for a part of that host. */
    public List<StyleRule> hostRules() {
        return ofHost;
    }

    /** Reads {@code crystal.css} at {@link StyleOrigin#USER_AGENT}.
     *
     * <p>Shouts if it comes back empty rather than failing quietly: {@code StyleSheetRegistry.of}
     * returns an empty sheet for a missing resource, and because {@link #DEFAULT} holds the result
     * forever, a packaging slip would otherwise surface only as every widget silently laying out at
     * 0x0 — which is precisely the failure this file exists to prevent. */
    private static StyleSheet loadUserAgentSheet() {
        Source css = StyleSheetRegistry.sourceOf(StyleSheetRegistry.DEFAULT_SHEET);
        StyleSheet sheet = parse(css == null ? Source.of("", StyleSheetRegistry.DEFAULT_SHEET) : css,
                StyleOrigin.USER_AGENT);
        if (sheet.rules.isEmpty()) {
            CrystalGuiCore.LOGGER.error(
                    "StyleSheet.DEFAULT is EMPTY — 'assets/crystalgui/ui/styles/crystal.css' or every file "
                            + "it imports is missing or failed to parse. Widgets have no default geometry and will lay "
                            + "out at zero size.");
        }
        return sheet;
    }

    /** Values a worker computes ahead of the first style pass, in chunks of this many. */
    private static final int WARM_CHUNK = 256;

    private final AtomicBoolean warming = new AtomicBoolean();

    /** {@code -Dcrystalgui.style.warm=false} leaves every value to be parsed by the first pass that needs it. */
    private static final boolean WARM = !"false".equals(System.getProperty("crystalgui.style.warm"));

    /**
     * Parses every declared value that names no {@code var()} on the job pool, once, so the first style pass to match
     * a rule finds its values ready: on a window's first frame half of matching was parsing values (a sprite decoded,
     * an icon read). Returns at once; a value a pass needs before its worker reaches it is computed by the pass, and
     * only once. The rest wait for {@link #warmValues(StyleEnvironment)}.
     */
    public void warmValues() {
        if (!WARM || !warming.compareAndSet(false, true)) return;
        List<StyleValue<?>> values = new ArrayList<>();
        for (StyleRule rule : rules) {
            for (StyleRule.Declaration declaration : rule.declarations()) {
                if (!(declaration.value() instanceof DeferredValue)) values.add(declaration.value());
            }
        }
        warm(values, StyleValue::compute);
    }

    /** As {@link #warmValues()}, for the values that name a {@code var()}: what each is with {@code environment}'s. */
    public void warmValues(StyleEnvironment environment) {
        if (!WARM) return;
        List<DeferredValue<?>> values = new ArrayList<>();
        for (StyleRule rule : rules) {
            for (StyleRule.Declaration declaration : rule.declarations()) {
                if (declaration.value() instanceof DeferredValue<?> deferred) values.add(deferred);
            }
        }
        warm(values, value -> value.resolve(environment));
    }

    private static <V> void warm(List<V> values, Consumer<V> each) {
        for (int from = 0; from < values.size(); from += WARM_CHUNK) {
            List<V> chunk = values.subList(from, Math.min(values.size(), from + WARM_CHUNK));
            CgJob.executor(CgJobLane.LATENCY).execute(() -> {
                try (CgTrace.Zone ignored = CgTrace.zone(UiTrace.FRAME, "style:warmValues")) {
                    for (V value : chunk) each.accept(value);
                }
            });
        }
    }

    public List<StyleRule> getRules() {
        current();
        return List.copyOf(rules);
    }

    /**
     * Swaps this sheet's rules for a freshly parsed set, <b>keeping the instance</b>.
     *
     * <p>Identity is the whole point. {@link StyleEngine} holds sheets in a list, {@link #DEFAULT} is a
     * {@code static final}, and every window that has ever called {@code addStylesheet} holds the same
     * reference — so a reload that produced a <em>new</em> sheet would update nothing that is already on
     * screen, and {@code DEFAULT} could not be replaced at all. Refilling in place means every existing
     * holder sees the new rules with no re-registration.</p>
     *
     * <p>The indices are rebuilt too, not merely appended to: {@link #candidatesFor} answers out of them,
     * so a rule deleted from the file has to leave the buckets or it keeps matching. Dropping a stale
     * <em>candidate</em> is {@link StyleEngine}'s job: it remembers what it last applied to each element and
     * replaces that in one step.</p>
     *
     */
    private void replaceRules(List<StyleRule> replacement) {
        rules.clear();
        rules.addAll(replacement);
        ordinary.clear();
        slotted.clear();
        ofHost.clear();
        // REBUILT WITH THE REST: a reload that added `:hover .mark` and not what it reaches would leave the mark stale.
        invalidation.clear();
        sharingTests.clear();
        for (var rule : rules) index(rule);
        warming.set(false);
        revision++;
    }

    /** The variables its {@code :root} rules define, as written: for the user-agent sheet, what is under every theme. */
    public Map<String, String> rootVariables() {
        Map<String, String> out = new HashMap<>();
        for (StyleRule rule : rules) {
            if (rule.scope() != null || rule.variables().isEmpty() || !rule.place().selectors().equals(":root")) continue;
            for (StyleRule.Variable each : rule.variables()) out.put(each.name(), each.value().text());
        }
        return out;
    }

    /** Moves each time the rules change where the sheet stands: what tells a document that has it to match again. */
    public int revision() {
        current();
        return revision;
    }

    /** Whether it has no rule at all, so adding or removing it changes nothing. */
    public boolean isEmpty() {
        current();
        return rules.isEmpty();
    }

    /** What this sheet's named at-rules are declared under. @see PageDeclarations */
    public Object declarationKey() {
        return declarationKey;
    }

    /** A sheet parsed again replaces what it declared; one with no name is known by its text. */
    private static Object declarationKey(Source source) {
        String name = source.names().firstEntry().getValue();
        return name.equals(UNNAMED) ? source : name;
    }

    /** Reads {@code next} in place of the text this was made from, for a hot reload: the file's text changed. */
    void refill(Source next) {
        Imports imports = new Imports(typeNames);
        List<StyleRule> rules = rulesOf(next, theme, imports);
        source = next;
        declarationKey = declarationKey(next);
        imported = imports.files;
        layers = List.copyOf(imports.layers);
        keyframes = Map.copyOf(imports.keyframes);
        editable.clear();
        properties = Map.copyOf(imports.properties);
        positionTries = Map.copyOf(imports.positionTries);
        replaceRules(imports.waiting ? List.of() : rules);
        followWeb(imports);
    }

    /**
     * The text this was parsed from.
     *
     * <p>What an editor measures against: {@code CssSourceModel.parse(sheet.source())} gives the rules with
     * their ranges, and every range is an offset into <em>this</em> string.</p>
     */
    public String source() {
        return source.text();
    }

    /**
     * What its text was read from: its own name, and that of each sheet it imports.
     *
     * <pre>{@code
     * StyleSheetRegistry.of("mymod:shop").names();   // [mymod:shop, mymod:theme]
     * }</pre>
     */
    public Collection<String> names() {
        return List.copyOf(source.names().values());
    }
}
