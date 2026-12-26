package com.crystalgui.style.theme;

import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.core.async.Published;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.style.sheet.StyleSheetRegistry;
import com.crystalgui.style.variable.StyleEnvironment;
import com.crystalgui.style.variable.VariableTable;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Every theme an element can be in, and the one the player chose: one immutable generation, which each document adopts
 * at its next frame.
 *
 * <pre>{@code
 * // Any thread: the player's theme now
 * String accent = ThemeSet.current().player().variables().get("--accent");
 *
 * // Told of each new generation
 * element.whileConnected(() -> ThemeSet.PUBLISHED.onChange(set -> showName(set.player().id())));
 *
 * // A document's stack: the two slots stand for the rules of the theme and the scheme each element is in
 * styles.addStylesheet(StyleSheet.DEFAULT);
 * styles.addStylesheet(ThemeSet.THEME);
 * styles.addStylesheet(ThemeSet.SCHEME);
 * }</pre>
 *
 * <ul>
 *   <li>{@link UiThemeManager} publishes it, and {@link UiThemeManager#installInto} adds that stack.</li>
 *   <li>A theme is built the first time it is asked for, and kept through every generation that does not change it.</li>
 *   <li>For the theme an element is in, read its own {@code StyleEnvironment.theme()}, not {@link #player()}.</li>
 * </ul>
 */
public final class ThemeSet {

    /** The stack's slot for the rules of each element's theme, between the user-agent sheet and {@link #SCHEME}. */
    public static final StyleSheet THEME = StyleSheet.parse("", "the theme's rules");

    /** The stack's slot for the rules of each element's editor scheme. */
    public static final StyleSheet SCHEME = StyleSheet.parse("", "the editor scheme's rules");

    /** The published generations. {@link UiThemeManager} updates it; any thread reads it. */
    public static final Published<ThemeSet> PUBLISHED = Published.of("themes", new ThemeSet(
            Collections.emptyMap(), Collections.emptyMap(), Collections.emptyMap(), null, null,
            Collections.emptyMap(), null));

    /** A theme and what it extends, root first, and what cut that short. */
    private record Chain(List<UiTheme> links, @Nullable String problem) {
    }

    /** What a theme is built from. A {@link UiTheme} is compared by identity: a file read again is another. */
    private record Inputs(Map<String, String> ground, List<UiTheme> crystal, Chain chain, @Nullable UiTheme scheme,
                          Map<String, String> overrides) {
    }

    private final Map<String, UiTheme> registered;
    private final Map<String, String> base;
    /** Under every theme: the user-agent sheet's {@code :root} variables, then the base table. */
    private final Map<String, String> ground;
    @Nullable
    private final UiTheme theme;
    @Nullable
    private final UiTheme scheme;
    private final Map<String, String> overrides;

    /** Null while nothing is chosen. */
    @Nullable
    private final ResolvedTheme player;
    /** The themes asked for by id. */
    private final Map<String, ResolvedTheme> byId = new ConcurrentHashMap<>();

    /**
     * Every theme built, and the rules of each chain and scheme. ONE MAP FOR EVERY GENERATION: a document still on the
     * last one may ask for a theme while the next is made, and both must answer with the same instance.
     */
    private final Map<Inputs, ResolvedTheme> built;
    private final Map<List<UiTheme>, StyleSheet> rules;

    private ThemeSet(Map<String, UiTheme> registered, Map<String, String> base, Map<String, String> ground,
                     @Nullable UiTheme theme, @Nullable UiTheme scheme, Map<String, String> overrides,
                     @Nullable ThemeSet before) {
        this.registered = registered;
        this.base = base;
        this.ground = ground;
        this.theme = theme;
        this.scheme = scheme;
        this.overrides = overrides;
        this.built = before == null ? new ConcurrentHashMap<>() : before.built;
        this.rules = before == null ? new ConcurrentHashMap<>() : before.rules;
        built.keySet().removeIf(each -> !isCurrent(each));
        rules.keySet().removeIf(each -> !isLive(each));
        boolean anything = theme != null || scheme != null || !overrides.isEmpty();
        this.player = anything ? resolve(theme, scheme) : null;
        // READY BEFORE IT IS PUBLISHED, so the documents that use them build nothing in a frame.
        if (before != null) before.byId.keySet().forEach(this::find);
    }

    private boolean isCurrent(Inputs inputs) {
        return inputs.ground().equals(ground) && inputs.overrides().equals(overrides)
                && isLive(inputs.crystal()) && isLive(inputs.chain().links())
                && (inputs.scheme() == null || isLive(Collections.singletonList(inputs.scheme())));
    }

    private boolean isLive(List<UiTheme> files) {
        for (UiTheme each : files) {
            if (each != theme && each != scheme && registered.get(each.id()) != each) return false;
        }
        return true;
    }

    /** The generation this thread reads: the one its frame pinned, else the latest. */
    public static ThemeSet current() {
        return PUBLISHED.current();
    }

    /**
     * The player's theme and scheme: what an element with no theme on it or above it is in. While nothing follows the
     * player's choice, as in a test, it has Crystal Dark's variables and no id.
     */
    public ResolvedTheme player() {
        return player == null ? Unthemed.THEME : player;
    }

    /** Read when a document first needs it, so a dedicated server never does. */
    private static final class Unthemed {
        static final ResolvedTheme THEME = new ResolvedTheme(null, null,
                VariableTable.of(UiThemeManager.unthemedVariables(), false), null, null);
    }

    /**
     * What an element with the theme {@code id} set on it is in, or null where that sets nothing: no theme has the id
     * yet, or the player's theme is a high-contrast one, which is used everywhere.
     *
     * <p>Its scheme is the {@code @editor-scheme} of the theme, or of the nearest one it extends that has one, if it
     * is registered; else the player's. The player's own theme never chooses a scheme.</p>
     */
    @Nullable
    public ResolvedTheme find(@Nullable String id) {
        if (id == null || player().isHighContrast()) return null;
        ResolvedTheme known = byId.get(id);
        if (known != null) return known;
        UiTheme wanted = registered.get(id);
        if (wanted == null || wanted.role() != UiTheme.Role.THEME) return null;
        UiTheme beside = suggestedScheme(wanted);
        ResolvedTheme made = resolve(wanted, beside == null ? scheme : beside);
        byId.put(id, made);
        return made;
    }

    @Nullable
    private UiTheme suggestedScheme(UiTheme theme) {
        List<UiTheme> links = chainOf(theme).links();
        for (int i = links.size() - 1; i >= 0; i--) {
            String suggested = links.get(i).editorScheme();
            if (suggested == null) continue;
            UiTheme found = registered.get(suggested);
            return found != null && found.role() == UiTheme.Role.SCHEME ? found : null;
        }
        return null;
    }

    /** This with other content, or this itself when all of it is the same. */
    ThemeSet with(Map<String, UiTheme> registered, Map<String, String> base, @Nullable UiTheme theme,
                  @Nullable UiTheme scheme, Map<String, String> overrides) {
        Map<String, String> ground = groundOf(registered, base);
        if (registered.equals(this.registered) && ground == this.ground && theme == this.theme
                && scheme == this.scheme && overrides.equals(this.overrides)) {
            return this;
        }
        return new ThemeSet(registered, base, ground, theme, scheme, overrides, this);
    }

    /** The next generation for stylesheets that were read again: every document looks at its own. */
    public ThemeSet renewed() {
        return new ThemeSet(registered, base, groundOf(registered, base), theme, scheme, overrides, this);
    }

    /** What is under every theme: this generation's own map when it is the same, so comparing the two is quick. */
    private Map<String, String> groundOf(Map<String, UiTheme> registered, Map<String, String> base) {
        if (registered.isEmpty()) return ground.isEmpty() ? ground : Collections.emptyMap();
        // Under the theme, and not left to the document's root: a theme inside another works out again, from its own,
        // any of the built-in styles' variables that are made from a theme's.
        Map<String, String> now = new HashMap<>(StyleSheet.DEFAULT.rootVariables());
        now.putAll(base);
        return now.equals(ground) ? ground : Collections.unmodifiableMap(now);
    }

    private ResolvedTheme resolve(@Nullable UiTheme theme, @Nullable UiTheme scheme) {
        return built.computeIfAbsent(new Inputs(ground, crystalUnder(theme, scheme), chainOf(theme), scheme, overrides),
                inputs -> build(theme, inputs));
    }

    /**
     * The Crystal theme and the Islands scheme of the same kind, which are under every other, so one that sets only an
     * accent is whole. VS Code has a default for each kind in the same way.
     */
    private List<UiTheme> crystalUnder(@Nullable UiTheme theme, @Nullable UiTheme scheme) {
        List<UiTheme> out = new ArrayList<>();
        for (String id : List.of(
                isLight(theme) ? UiThemeManager.LIGHT_THEME : UiThemeManager.DEFAULT_THEME,
                isLight(scheme) ? UiThemeManager.LIGHT_SCHEME : UiThemeManager.DEFAULT_SCHEME)) {
            UiTheme found = registered.get(id);
            if (found != null) out.add(found);
        }
        return out;
    }

    private static boolean isLight(@Nullable UiTheme theme) {
        return theme != null && theme.kind() == UiTheme.Kind.LIGHT;
    }

    private ResolvedTheme build(@Nullable UiTheme theme, Inputs inputs) {
        Chain chain = inputs.chain();
        UiTheme scheme = inputs.scheme();
        if (chain.problem() != null) CrystalGuiCore.LOGGER.warn("ThemeSet: {}", chain.problem());

        // Later wins: Crystal, the base tables, the chain from its root, the scheme, the player's own values. The tables
        // come after Crystal, so another theme takes its main colours and none of its exceptions.
        Map<String, String> merged = new LinkedHashMap<>();
        for (UiTheme each : inputs.crystal()) merged.putAll(each.variables());
        merged.putAll(inputs.ground());
        for (UiTheme link : chain.links()) merged.putAll(link.variables());
        if (scheme != null) merged.putAll(scheme.variables());
        merged.putAll(inputs.overrides());

        ResolvedTheme made = new ResolvedTheme(theme, scheme, VariableTable.of(merged, isLight(theme)),
                theme == null ? null : rulesOf(chain.links(), "the theme " + theme.id()),
                scheme == null ? null : rulesOf(Collections.singletonList(scheme), "the scheme " + scheme.id()));

        // Parsed ahead, on the job pool, for the sheets a document is likely to have
        StyleEnvironment environment = StyleEnvironment.of(made);
        StyleSheet.DEFAULT.warmValues(environment);
        for (StyleSheet sheet : StyleSheetRegistry.loaded()) sheet.warmValues(environment);

        // ONE LINE PER THEME: resolved to nothing, an empty table and no rules all look the same on screen.
        CrystalGuiCore.LOGGER.info("theme built: theme={} scheme={} vars={} themeRules={} schemeRules={}", made.id(),
                made.schemeId(), merged.size(), count(made.rules()), count(made.schemeRules()));
        return made;
    }

    private static int count(@Nullable StyleSheet sheet) {
        return sheet == null ? 0 : sheet.getRules().size();
    }

    /** The rules of {@code links}, or null when they have none. */
    @Nullable
    private StyleSheet rulesOf(List<UiTheme> links, String name) {
        StyleSheet sheet = rules.computeIfAbsent(links, each -> {
            // ONE PARSE, root first, so an extending theme's rules come after the ones they override.
            StringBuilder css = new StringBuilder();
            for (UiTheme link : each) css.append(link.source()).append('\n');
            return StyleSheet.parseTheme(css.toString(), name);
        });
        return sheet.isEmpty() ? null : sheet;
    }

    /**
     * {@code leaf} and what it extends, root first. A missing parent, one of the other role or a cycle stops the chain
     * there, and what is below still applies.
     */
    private Chain chainOf(@Nullable UiTheme leaf) {
        ArrayDeque<UiTheme> links = new ArrayDeque<>();
        Set<String> seen = new HashSet<>();
        UiTheme at = leaf;
        String problem = null;
        while (at != null) {
            if (!seen.add(at.id())) {
                problem = "'@extends' cycle at '" + at.id() + "' — stopping the chain there";
                break;
            }
            links.addFirst(at);
            String parentId = at.parentId();
            if (parentId == null) break;
            UiTheme parent = registered.get(parentId);
            if (parent == null) {
                problem = "'" + at.id() + "' extends unregistered '" + parentId + "' — treating it as a root";
                break;
            }
            if (parent.role() != leaf.role()) {
                problem = "'" + at.id() + "' extends '" + parentId + "' across roles (" + parent.role() + " vs "
                        + leaf.role() + ") — refusing the parent";
                break;
            }
            at = parent;
        }
        return new Chain(new ArrayList<>(links), problem);
    }
}
