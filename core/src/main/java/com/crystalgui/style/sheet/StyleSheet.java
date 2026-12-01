package com.crystalgui.style.sheet;

import com.crystalgraphics.job.CgJob;
import com.crystalgraphics.job.CgJobLane;
import com.crystalgraphics.trace.CgTrace;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.core.trace.UiTrace;
import com.crystalgui.style.StyleEngine;
import com.crystalgui.style.StyleOrigin;
import com.crystalgui.style.invalidation.InvalidationSets;
import com.crystalgui.style.selector.Selector;
import com.crystalgui.style.selector.SelectorMatcher;
import com.crystalgui.style.selector.SharingTests;
import com.crystalgui.style.selector.SimpleSelector;
import com.crystalgui.style.Styleable;
import com.crystalgui.style.property.StyleValue;
import com.crystalgui.style.sheet.syntax.CssSyntax;
import com.crystalgui.style.variable.DeferredValue;
import com.crystalgui.style.variable.StyleEnvironment;
import javax.annotation.Nullable;

import lombok.Getter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.StringJoiner;
import java.util.TreeMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/**
 * A parsed LSS-subset stylesheet: an ordered list of {@link StyleRule}s, bucket-indexed by the
 * rightmost compound selector's id/class/type for fast per-element candidate lookup.
 *
 * <p>Supported syntax: {@code selector, selector { name: value; --name: value !important; }}, with id, class, type
 * and pseudo-class selectors, positions, {@code :is()}, {@code :where()}, {@code :not()}, {@code :state()},
 * {@code ::part()}, {@code ::highlight()}, and all four combinators. Not attribute selectors or at-rules.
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
 * {@code default.css} through {@code CgIO} — which means even {@link #parse(String)}, an API that
 * reads no file, throws {@code NoClassDefFoundError} on a dedicated server.</p>
 *
 * <p>Nothing server-side needs it: a networked UI ships stylesheets <em>by reference</em> and the
 * client — which always has CrystalGraphics — resolves and parses them. Code that only needs to turn
 * declaration text into values, such as an element's inline {@code style}, uses
 * {@link DeclarationParser} instead, which is free of both this class and CrystalGraphics.</p>
 */
public final class StyleSheet {

    /**
     * The engine's user-agent stylesheet: the {@code assets/crystalgui/ui/styles/ua/*.css} parts,
     * concatenated in {@link StyleSheetRegistry#DEFAULT_SHEET_PARTS} order.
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
    private final Map<String, List<StyleRule>> byId = new HashMap<>();
    private final Map<String, List<StyleRule>> byClass = new HashMap<>();
    private final Map<String, List<StyleRule>> byType = new HashMap<>();
    private final List<StyleRule> universal = new ArrayList<>();

    /** What a change reaches through this sheet's selectors. */
    private final InvalidationSets invalidation = new InvalidationSets();
    private final SharingTests sharingTests = new SharingTests();

    /** What each class and state in this sheet's selectors can reach below the element it changes on. */
    public InvalidationSets invalidation() {
        return invalidation;
    }

    /** What else has to agree for two elements to match this sheet's selectors alike. */
    public SharingTests sharingTests() {
        return sharingTests;
    }

    /** The text {@link #rules} were read from: what an editor's ranges are offsets into. */
    private Source source;

    /** Moves each time the rules change where the sheet stands. @see #revision */
    private volatile int revision;

    private StyleSheet(Source source, List<StyleRule> rules, StyleOrigin origin) {
        this.source = source;
        // A COPY the sheet owns: replaceRules has to be able to empty it.
        this.rules = new ArrayList<>(rules);
        this.origin = origin;
        for (var rule : this.rules) index(rule);
    }

    /**
     * A sheet's text, and which file each part of it came from.
     *
     * @param names the file that starts at each line, by that line, from 1
     */
    record Source(String text, NavigableMap<Integer, String> names) {

        static Source of(String text, String name) {
            TreeMap<Integer, String> names = new TreeMap<>();
            names.put(1, name);
            return new Source(text, names);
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
     * }</pre>
     */
    public static StyleSheet parse(String source) {
        return parse(source, "a stylesheet");
    }

    /** As {@link #parse(String)}, called {@code name} in a warning. */
    public static StyleSheet parse(String source, String name) {
        return parse(Source.of(source, name), StyleOrigin.STYLESHEET);
    }

    static StyleSheet parse(Source source, StyleOrigin origin) {
        return new StyleSheet(source, rulesOf(source, false), origin);
    }

    /**
     * Parses a theme's or an editor scheme's rules. What {@link #themeVariables} reads is left out, as a theme's
     * variables are not a rule's: they go under every sheet, the user-agent's included.
     */
    public static StyleSheet parseTheme(String source, String name) {
        Source named = Source.of(source, name);
        return new StyleSheet(named, rulesOf(named, true), StyleOrigin.STYLESHEET);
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
        if (rule.selectors().isEmpty()) return false;
        for (CssSyntax.Selector selector : rule.selectors()) {
            String text = selector.text();
            if (!text.equals("theme") && !text.equals("scheme") && !text.equals(":root")) return false;
        }
        return true;
    }

    private static List<StyleRule> rulesOf(Source source, boolean theme) {
        List<StyleRule> out = new ArrayList<>();
        int line = 1;
        int counted = 0;
        for (CssSyntax.Rule rule : CssSyntax.rules(source.text())) {
            if (rule.order() < 0 && rule.atRule() == null) continue;
            for (; counted < rule.start(); counted++) {
                if (source.text().charAt(counted) == '\n') line++;
            }
            if (rule.atRule() != null) {
                SourcePlace at = source.place(line, rule.atRule());
                CrystalGuiCore.LOGGER.warn("{}:{} Skipping '{}' and everything inside it: at-rules are not supported",
                        at.sheet(), at.line(), rule.atRule());
                continue;
            }
            StringJoiner written = new StringJoiner(", ");
            for (CssSyntax.Selector selector : rule.selectors()) written.add(selector.text());
            SourcePlace place = source.place(line, written.toString());

            List<StyleRule.Declaration> declarations = new ArrayList<>();
            List<StyleRule.Variable> variables = new ArrayList<>();
            boolean themeVariables = theme && holdsThemeVariables(rule);
            for (CssSyntax.Declaration each : rule.declarations()) {
                if (!each.isCustom()) {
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
                    out.add(new StyleRule(Selector.parse(selector.text()), declarations, variables, rule.order(), place));
                } catch (IllegalArgumentException unparseable) {
                    CrystalGuiCore.LOGGER.warn("{}:{} Dropping the rule for '{}': {}", place.sheet(), place.line(),
                            selector.text(), unparseable.getMessage());
                }
            }
        }
        return out;
    }

    private void index(StyleRule rule) {
        String id = null;
        String cls = null;
        String type = null;
        // BEFORE THE PSEUDO-ELEMENT ONLY: a ::part() rule is looked up with its HOST's keys. In
        // `::part(pre-icon).__completion-icon__` the class is the part's, and a rule filed under it was never found, so
        // an icon was not drawn. Only a part rule with no host shows this, as a host's own class is a key of the host.
        for (SimpleSelector each : rule.selector().subject().simple()) {
            switch (each.kind()) {
                case ID -> id = each.name();
                case CLASS -> { if (cls == null) cls = each.name(); }
                case TYPE -> type = each.name();
                default -> { }
            }
        }
        // ONE BUCKET PER RULE, Blink's: an element the rule matches carries every key of its compound, so any one of
        // them finds it, and a rule in one bucket needs no de-duplication per lookup.
        if (id != null) byId.computeIfAbsent(id, k -> new ArrayList<>()).add(rule);
        else if (cls != null) byClass.computeIfAbsent(cls, k -> new ArrayList<>()).add(rule);
        else if (type != null) byType.computeIfAbsent(type, k -> new ArrayList<>()).add(rule);
        else universal.add(rule);
        invalidation.add(rule.selector());
        sharingTests.add(rule.selector());
    }

    /**
     * All rules whose bucket key could plausibly match {@code element} — a bucket hit only narrows
     * the candidate set, callers must still match each with a {@link SelectorMatcher}.
     */
    public List<StyleRule> candidatesFor(Styleable element) {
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

    /** Re-reads the {@code ua/} parts at {@link StyleOrigin#USER_AGENT}.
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
                    "StyleSheet.DEFAULT is EMPTY — every 'assets/crystalgui/ui/styles/ua/*.css' part is "
                            + "missing or failed to parse. Widgets have no default geometry and will lay "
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
        byId.clear();
        byClass.clear();
        byType.clear();
        universal.clear();
        // REBUILT WITH THE REST: a reload that added `:hover .__mark__` and not what it reaches would leave the mark stale.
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
            if (rule.variables().isEmpty() || !rule.place().selectors().equals(":root")) continue;
            for (StyleRule.Variable each : rule.variables()) out.put(each.name(), each.value().text());
        }
        return out;
    }

    /** Moves each time the rules change where the sheet stands: what tells a document that has it to match again. */
    public int revision() {
        return revision;
    }

    /** Whether it has no rule at all, so adding or removing it changes nothing. */
    public boolean isEmpty() {
        return rules.isEmpty();
    }

    /** Reads {@code next} in place of the text this was made from, for a hot reload: the file's text changed. */
    void refill(Source next) {
        source = next;
        replaceRules(rulesOf(next, false));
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
}
