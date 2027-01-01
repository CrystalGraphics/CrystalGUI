package com.crystalgui.style;

import dev.vfyjxf.taffy.style.TaffyDirection;
import com.crystalgui.style.property.FontRelativeValue;
import com.crystalgui.style.property.visual.compat.WebCompat;
import com.crystalgui.style.property.visual.text.FontShorthand;
import com.crystalgui.style.property.layout.WritingMode;
import com.crystalgui.style.property.layout.WritingFlow;
import com.crystalgui.style.property.visual.text.LineHeightValue;
import com.crystalgui.style.selector.CompoundSelector;
import com.crystalgui.style.transition.TransitionSpec;
import com.crystalgui.style.variable.TypedValue;
import com.crystalgui.style.variable.VariableProperty;
import com.crystalgui.style.property.visual.inline.InlineDisplay;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.style.property.visual.color.ColorValue;
import com.crystalgui.style.property.visual.color.StyleColor;
import com.crystalgui.style.property.visual.color.CurrentColorValue;
import com.crystalgui.style.property.visual.text.FontWeight;
import com.crystalgui.style.property.visual.text.FontWeightValue;
import com.crystalgui.style.property.visual.scroll.ScrollTargetGroup;
import dev.vfyjxf.taffy.style.TaffyDisplay;
import java.util.StringJoiner;
import java.util.Arrays;
import java.util.Iterator;
import com.crystalgui.style.sheet.PageDeclarations;
import com.crystalgui.style.sheet.syntax.CssSyntax;
import java.util.Objects;
import java.util.Optional;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.text.GeneratedContent;
import com.crystalgui.style.property.ViewportValue;
import com.crystalgui.style.sheet.MediaQuery;
import com.crystalgui.style.sheet.NavigationQuery;
import com.crystalgui.style.sheet.NavigationState;
import com.crystalgui.style.sheet.PositionTryRule;
import com.crystalgui.style.sheet.PropertyRule;
import java.util.concurrent.ConcurrentHashMap;
import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.AnimationEngine;
import com.crystalgui.style.animation.AnimationTimeline;
import com.crystalgui.style.animation.DocumentTimeline;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.style.animation.Keyframes;
import com.crystalgui.style.sheet.ViewTransitionRule;
import com.crystalgui.style.property.CssWideValue;
import com.crystalgui.style.property.CssWide;
import com.crystalgui.core.async.Published;
import com.crystalgui.core.async.UiSequence;
import com.crystalgraphics.job.CgJob;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.style.invalidation.InvalidationReach;
import com.crystalgui.style.invalidation.InvalidationSet;
import com.crystalgui.style.invalidation.InvalidationSets;
import com.crystalgui.style.invalidation.SiblingChanges;
import com.crystalgui.style.invalidation.SiblingGroup;
import com.crystalgui.style.invalidation.UpReaches;
import com.crystalgui.style.selector.Selector;
import com.crystalgui.style.selector.SelectorMatcher;
import com.crystalgui.style.selector.SharingTests;
import com.crystalgui.style.selector.SimpleSelector;
import com.crystalgui.style.property.FontRelative;
import com.crystalgui.style.property.visual.text.FontSizeValue;
import com.crystalgui.style.property.visual.text.font.FontSizeAdjust;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StyleSlot;
import com.crystalgui.style.sheet.SourcePlace;
import com.crystalgui.style.sheet.StyleRule;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.style.sheet.StyleSheetRegistry;
import com.crystalgui.style.property.StyleValue;
import com.crystalgui.style.theme.ResolvedTheme;
import com.crystalgui.style.theme.ThemeSet;
import com.crystalgui.style.variable.Conditions;
import com.crystalgui.style.variable.DeferredValue;
import com.crystalgui.style.variable.StyleEnvironment;
import com.crystalgui.style.variable.VarText;
import com.crystalgraphics.trace.CgTrace;
import com.crystalgui.core.trace.UiTrace;
import lombok.Getter;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.Collection;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * One document's cascade: its stylesheets, the elements waiting to be restyled, and its transitions
 * ({@link AnimationEngine}). Driven once per frame from {@code UIDocument.frame}, before layout.
 *
 * <p>An element is restyled in three steps, parents first:</p>
 * <ol>
 *   <li><b>match</b>: which rules choose it. It reads selectors and nothing else, so it is shared by elements no
 *       selector can tell apart, and made on workers;</li>
 *   <li><b>inherit</b>: its {@link StyleEnvironment}, from its parent's, its own theme and the variables those rules
 *       define;</li>
 *   <li><b>resolve</b>: what each declaration comes to with those variables and its font size, and then into its
 *       {@link ElementStyle}.</li>
 * </ol>
 *
 * <p>Only a class, a state, an id or a sheet can change a match. A variable, a theme or a font size starts at the
 * second or third step, with the rules already matched: an element that uses no variable takes its parent's
 * environment and is done. Blink splits it the same way. A theme with rules of its own is a sheet, for the elements
 * in it: going in or out of one matches them again.</p>
 */
public final class StyleEngine {

    /**
     * The elements whose {@code ComputedStyle} may have changed since the box tree last took them: what a restyle
     * starts from, so a frame restyles what changed rather than walking the tree to find it.
     */
    private Set<Styleable> computedDropped = Collections.newSetFromMap(new IdentityHashMap<>());

    private float deviceScale = 1f, pageZoom = 1f;

    /**
     * The document's zoom, as Blink's frame zoom factors: {@code device} is device pixels per DIP (the screen's scale
     * times the desktop's), {@code page} the page's zoom. Every element restyles at the new effective zoom on the next
     * style pass. Document thread.
     *
     * <pre>{@code
     * engine.setZoom(1.5f, 1.25f);   // a 150 % screen, the app at 125 %: layoutZoom() is 1.875
     * }</pre>
     */
    public void setZoom(float device, float page) {
        if (!(device > 0f) || !(page > 0f)) throw new IllegalArgumentException("zoom must be positive: " + device + ", " + page);
        if (device == deviceScale && page == pageZoom) return;
        computedRevision++;
        deviceScale = device;
        pageZoom = page;
        // Every computed style moves with its base, though no candidate did: each restyles and relays out
        computedDropped.addAll(elements.get());
    }

    /** Device pixels per DIP: the screen's scale times the desktop's. */
    public float deviceScale() {
        return deviceScale;
    }

    /** The page's zoom. */
    public float pageZoom() {
        return pageZoom;
    }

    /** The root's effective zoom: {@link #deviceScale} times {@link #pageZoom}, as Blink's {@code LayoutZoomFactor}. */
    public float layoutZoom() {
        return deviceScale * pageZoom;
    }

    /** @see #computedRevision() */
    private long computedRevision;

    /**
     * Goes up with anything that can change some element's {@link ElementStyle#computed()}: a style, the zoom, or who
     * inherits from whom. An element that checked its answer at this revision has no need to ask its ancestors again.
     */
    long computedRevision() {
        return computedRevision;
    }

    /** The composed tree moved, so an element may inherit from another. */
    public void structureChanged() {
        computedRevision++;
    }

    /** {@code element} dropped its frozen answer. */
    public void computedChanged(Styleable element) {
        computedRevision++;
        if (computedDropped.add(element)) {
            CgTrace.add(UiTrace.FRAME, "style-computed-dropped", 1);
            // BLAMED: at rest this should be empty, and only the caller can say why it is not.
            if (CgTrace.isEnabled(UiTrace.BLAME)) {
                UiTrace.blame("restyle", "com.crystalgui.style", "com.crystalgui.ui.dom.UIElement", "com.crystalgui.ui.dom.UINode");
            }
        }
    }

    /** Hands over the elements dropped since the last call and starts a new set. */
    public Set<Styleable> takeComputedDropped() {
        Set<Styleable> taken = computedDropped;
        if (taken.isEmpty()) return taken;
        computedDropped = Collections.newSetFromMap(new IdentityHashMap<>());
        return taken;
    }
    /** Every styleable in the tree, for the whole-tree invalidation a sheet change is. */
    private final Supplier<? extends Collection<? extends Styleable>> elements;

    /**
     * A sheet, its {@code revision} as last matched, and the subtree it is installed for; a null root is the whole
     * tree. A slot of {@link ThemeSet} stands for the rules of each element's own theme.
     */
    private record Installed(StyleSheet sheet, int revision, @Nullable StyleScope root) {
    }

    /** The {@link ThemeSet} generation last adopted; null before the first. */
    @Nullable
    private ThemeSet themes;
    private long adopted = -1;
    private int seenStale;
    /** What an element that inherits from nothing starts from: the player's theme. */
    private StyleEnvironment top = StyleEnvironment.EMPTY;

    /** The elements with a theme set on them. */
    private final Set<Styleable> themeStarts = Collections.newSetFromMap(new IdentityHashMap<>());

    /** The rules of the themes elements here were matched in: what a state or a class change also has to ask. */
    private final List<StyleSheet> themeRules = new ArrayList<>();

    /** The document's time: what every transition and animation here is timed by. {@code UIDocument.timeline()}. */
    @Getter
    private final DocumentTimeline timeline = DocumentTimeline.forDocument();


    /**
     * Whether a sheet of an author's has a rule that can choose the new picture of the element named {@code name} with
     * {@code classes}: {@code ::view-transition-new()} of that name, of {@code *}, or of classes it has.
     */
    public boolean stylesViewTransitionNew(String name, List<String> classes) {
        for (StyleSheet sheet : getSheets()) {
            if (sheet.origin() == StyleOrigin.USER_AGENT) continue;
            for (StyleRule rule : sheet.getRules()) {
                if (choosesNewPicture(rule.selector().subject(), name, classes)) return true;
            }
        }
        return false;
    }

    private static boolean choosesNewPicture(CompoundSelector subject, String name, List<String> classes) {
        boolean picture = false;
        for (SimpleSelector each : subject.simple()) {
            if (each.kind() == SimpleSelector.Kind.TYPE) picture = each.name().endsWith("view-transition-new");
            if (each.kind() != SimpleSelector.Kind.CLASS) continue;
            String of = each.name();
            if (of.startsWith("_vt-") && !of.equals("_vt-" + name)) return false;
            if (of.startsWith("_vtc-") && !classes.contains(of.substring(5))) return false;
        }
        return picture;
    }

    /** What the sheets' {@code @view-transition} says: the last that has one decides. */
    public ViewTransitionRule navigationViewTransition() {
        List<StyleSheet> all = getSheets();
        for (int i = all.size() - 1; i >= 0; i--) {
            ViewTransitionRule rule = ViewTransitionRule.of(all.get(i));
            if (rule.auto() || !rule.types().isEmpty()) return rule;
        }
        return new ViewTransitionRule(false, List.of());
    }

    /** A sheet's {@code @keyframes} were edited from Java: the animations running them look their frames up again. */
    public void keyframesEdited() {
        readSheets();
        animationEngine.keyframesChanged();
    }

    private final AnimationEngine animationEngine =
            new AnimationEngine(this::keyframes, timeline::nanos).holdSlowStarts(timeline::followsHost);
    /** The element {@link #restyle} is on, which takes what an animation makes of its variables in the same go. */
    @Nullable
    private Styleable restyling;
    /** Whether any element has had a transition: until one has, an inherited change is nobody's to run. */
    boolean transitionsDeclared;
    /** An animation moved a variable since the last drain: what uses it is worked out before the frame goes on. */
    private boolean variablesMoved;

    {
        animationEngine.variables(name -> asked().registered().get(name), element -> {
            if (element == restyling) return;
            variablesMoved = true;
            markUnresolved(element);
        }, value -> ViewportValue.uses(value)
                ? ViewportValue.inPixels(value, this.viewportWidth, this.viewportHeight, this.rootFontSize) : value,
                (element, value) -> {
            // With no sibling function, `at` keeps the stand-in every element is given
            if (!value.ofSiblings() || !value.rawValue.contains("sibling-")) {
                return value.at(this.viewportWidth, this.viewportHeight, this.rootFontSize);
            }
            long place = siblingsOf(element);
            return value.at(this.viewportWidth, this.viewportHeight, this.rootFontSize, this.viewportWidth,
                    this.viewportHeight, (int) (place >>> 32), (int) place);
        });
        animationEngine.animationPlace(this::placeOfAnimation);
    }

    /** The {@code @keyframes} named {@code name}: the last sheet's that defines it, as CSS has it. */
    @Nullable
    public Keyframes keyframes(String name) {
        for (int i = reachingSheets() - 1; i >= 0; i--) {
            Keyframes found = reachingSheet(i).keyframes(name);
            if (found != null) return found;
        }
        return null;
    }

    /** @see AnimationEngine#animate */
    public Animation animate(Styleable element, KeyframeEffect effect) {
        return animationEngine.animate(element, effect);
    }

    /** @see AnimationEngine#animate(Styleable, KeyframeEffect, AnimationTimeline) */
    public Animation animate(Styleable element, KeyframeEffect effect, AnimationTimeline timeline) {
        return animationEngine.animate(element, effect, timeline);
    }

    /** The animations on {@code element} in the web's order: its transitions, its CSS animations, then Java's. */
    public List<Animation> animationsOf(Styleable element) {
        return animationEngine.animationsOf(element);
    }

    /** As {@link #animationsOf}, and the finished ones that show nothing. */
    public List<Animation> everyAnimationOf(Styleable element) {
        return animationEngine.everyAnimationOf(element);
    }

    /** The document's animation engine: every transition and animation of it. */
    public AnimationEngine animations() {
        return animationEngine;
    }

    private final List<Installed> sheets = new ArrayList<>();
    /** Waiting to be matched. */
    private Set<Styleable> dirtyMatch = new HashSet<>();
    /** Scopes a sheet came to or left since the last drain, whose elements are still to be marked. */
    private final Set<StyleScope> reachedScopes = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<ScopeGroup> reachedGroups = Collections.newSetFromMap(new IdentityHashMap<>());
    /** Waiting to be resolved again against the rules they already matched. */
    private Set<Styleable> dirtyResolve = new HashSet<>();
    /** Parents whose children have to be looked through, once each, when the next round starts. */
    private Map<SiblingGroup, SiblingChanges> siblingChanges = new IdentityHashMap<>();
    /** Parents whose children changed, for {@code :has()}, with the first and last position that did. */
    private Map<SiblingGroup, int[]> upFrom = new IdentityHashMap<>();

    /** What every sheet's rules ask beyond an element and what is above it. The lists leave out sheets that don't. */
    private record Asked(List<InvalidationSets> siblings, List<InvalidationSets> empty, SharingTests sharing,
                         boolean host, boolean slotted, @Nullable InvalidationSet belowHosts, @Nullable UpReaches up,
                         Map<String, Integer> layers, boolean containers, boolean starts, boolean leavesOut,
                         Map<String, PropertyRule> registered) {
    }

    /** Null until it is needed after a sheet changes. */
    @Nullable
    private Asked asked;

    public StyleEngine(Supplier<? extends Collection<? extends Styleable>> elements) {
        this.elements = elements;
    }

    /**
     * Re-reads every stylesheet from disk — <b>CSS hot reload</b>. The sheets are refilled where they stand and a
     * new {@link ThemeSet} generation is published, which every document adopts at its next frame.
     *
     * @return how many stylesheets were re-read successfully
     */
    public static int reloadStylesheets() {
        return StyleSheetRegistry.reloadAll();
    }

    public void addStylesheet(StyleSheet sheet) {
        addStylesheet(sheet, null);
    }

    /**
     * Installs for a SUBTREE — CSS {@code @scope}. Only elements at or under {@code root} can match
     * its rules, and among candidates of equal specificity a closer scope root wins (scoping
     * proximity, ranked between specificity and order of appearance). A shadow root as the scope is
     * how a composite's own sheet reaches its parts and nothing outside them; an unscoped sheet
     * reaches into no shadow tree at all, except through {@code ::part()}.
     */
    public void addStylesheet(StyleSheet sheet, @Nullable StyleScope root) {
        sheet.warmValues();
        adoptIfNew();
        sheet.attach(this);
        ofThisPage(sheet);
        Object before = declaredEverywhere();
        sheets.add(new Installed(sheet, sheet.revision(), root));
        sheetListChanged(declaredEverywhere().equals(before) ? reach(sheet, root) : null);
    }

    /** Removes EVERY installation of {@code sheet}, whatever it was scoped to. @see #removeStylesheet(StyleSheet, StyleScope) */
    public void removeStylesheet(StyleSheet sheet) {
        remove(installed -> installed.sheet() == sheet);
    }

    private int sheetsRevision;

    /**
     * Whether {@link StyleSheet#DEFAULT} styles this document. A widget's starting values count only then: without its
     * rules there, nothing says what they were written to.
     */
    private boolean builtInStyles;

    private void remove(Predicate<Installed> which) {
        List<StyleScope> reached = new ArrayList<>();
        int first = -1;
        for (int i = 0; i < sheets.size() && first < 0; i++) {
            if (which.test(sheets.get(i))) first = i;
        }
        if (first < 0) return;
        // The sheets after it move down a place, so what they style is re-matched too: a slot names its sheet by place
        for (int i = first; i < sheets.size() && reached != null; i++) {
            List<StyleScope> each = reach(sheets.get(i).sheet(), sheets.get(i).root());
            if (each == null) reached = null;
            else reached.addAll(each);
        }
        Object before = declaredEverywhere();
        sheets.removeIf(which);
        sheetListChanged(declaredEverywhere().equals(before) ? reached : null);
    }

    /** The scopes {@code sheet}'s rules can change anything under, or null for the whole document. */
    @Nullable
    private static List<StyleScope> reach(StyleSheet sheet, @Nullable StyleScope root) {
        boolean everywhere = root == null || sheet == ThemeSet.THEME || sheet == ThemeSet.SCHEME;
        return everywhere ? null : List.of(root);
    }

    /** What holds for the whole document however a sheet is scoped: the layers' order and the registered properties. */
    private Object declaredEverywhere() {
        Map<String, PropertyRule> registered = new HashMap<>();
        for (int i = 0; i < reachingSheets(); i++) registered.putAll(reachingSheet(i).properties());
        return List.of(layerRanks(), registered);
    }

    /** Whether a rule scoped to one of {@code scopes} can choose {@code element}, its {@code :host} and slotted ones too. */
    private boolean reachedBy(Styleable element) {
        // Out through each shadow host too: ::part() reaches into the trees below its scope
        for (Styleable from = element; from != null; from = from.shadowHost()) {
            for (StyleScope at = from; at != null; at = at.styleScopeParent()) {
                StyleScope own = at instanceof Styleable styleable ? styleable.ownShadow() : null;
                if (reachedScopes.contains(at) || own != null && reachedScopes.contains(own)) return true;
                for (ScopeGroup group : reachedGroups) {
                    if (group.scopes(at) || own != null && group.scopes(own)) return true;
                }
            }
        }
        return false;
    }

    /** What every change to which sheets are installed goes through. */
    private void sheetListChanged(@Nullable List<StyleScope> reached) {
        sheetsRevision++;
        asked = null;
        builtInStyles = false;
        for (Installed installed : sheets) {
            if (installed.sheet() == StyleSheet.DEFAULT && installed.root() == null) builtInStyles = true;
        }
        if (reached == null) {
            markAllDirty();
            return;
        }
        // Marked at the next drain, in one walk however many sheets came at once: a page adds one per player
        for (StyleScope scope : reached) {
            if (scope instanceof ScopeGroup group) reachedGroups.add(group);
            else reachedScopes.add(scope);
        }
        animationEngine.keyframesChanged();
    }

    /**
     * Puts {@code replacement} wherever {@code sheet} is installed here, each keeping its scope and its place in the
     * order, so it wins and loses the ties the old one did. False if {@code sheet} is installed nowhere.
     *
     * <pre>{@code
     * styles.replaceStylesheet(StyleSheetRegistry.of("mymod:quest"), StyleSheet.parse(css));  // this document only
     * }</pre>
     */
    public boolean replaceStylesheet(StyleSheet sheet, StyleSheet replacement) {
        replacement.warmValues();
        ofThisPage(replacement);
        boolean found = false;
        for (int i = 0; i < sheets.size(); i++) {
            Installed installed = sheets.get(i);
            if (installed.sheet() != sheet) continue;
            sheets.set(i, new Installed(replacement, replacement.revision(), installed.root()));
            found = true;
        }
        if (found) {
            sheetListChanged(null);
        }
        return found;
    }

    /** The built-in styles' names stay every document's: a document without them still draws in the shipped fonts. */
    private static void ofThisPage(StyleSheet sheet) {
        if (sheet.getOrigin() != StyleOrigin.USER_AGENT) PageDeclarations.added(sheet.declarationKey());
    }

    /** Whether a sheet of this document declares under {@code key}. @see PageDeclarations */
    public boolean declaresFrom(Object key) {
        for (int i = 0; i < sheets.size(); i++) {
            if (sheets.get(i).sheet().declarationKey().equals(key)) return true;
        }
        return false;
    }

    /** Changes whenever a sheet is installed or removed — so a mirror of the list can tell, per frame, that nothing did. */
    public int sheetsRevision() {
        return sheetsRevision;
    }

    /**
     * Removes ONE installation — the sheet as scoped to {@code root}, leaving its other scopes alone.
     *
     * <p>Needed the moment one parsed sheet is installed against several roots, which is what sharing
     * a parse between two windows of one type means. The unscoped overload would take them all off,
     * so closing either window would unstyle the other — silently, and only ever with two of them
     * open.</p>
     */
    public void removeStylesheet(StyleSheet sheet, @Nullable StyleScope root) {
        remove(installed -> installed.sheet() == sheet && installed.root() == root);
    }

    /**
     * Marks every element in this window for re-matching — what a stylesheet <b>hot-reload</b> needs.
     *
     * <p>The same thing {@link #addStylesheet} does inline, named so a caller that changed a sheet's
     * contents rather than the sheet list can ask for it. {@code StyleSheetRegistry.reloadAll()} refills
     * sheets in place precisely so existing registrations stay valid, which means nothing about the sheet
     * <em>list</em> changes and no existing hook fires.</p>
     *
     * <p>Re-matching is enough on its own: each element has what the engine last applied to it, and that is
     * replaced in one step, so a declaration deleted from the file is dropped rather than left behind as a
     * winning candidate nothing overwrites.</p>
     */
    public void invalidateAllMatches() {
        readSheets();
        markAllDirty();
    }

    /**
     * Marks the WHOLE WINDOW — the three bulk entries, so a profile can tell them from a targeted one.
     *
     * <p>Routed through one method purely so it can be blamed. A frame reported 243 elements re-matched
     * with <b>no</b> {@code markDirty} caller at all, which is only possible from here: an invalidation
     * that names one element and one that names every element are indistinguishable downstream, and the
     * second is the one that costs a frame. @see UiTrace#blame</p>
     */
    private void markAllDirty() {
        UiTrace.blame("markAllDirty", "com.crystalgui.style");
        CgTrace.add(UiTrace.FRAME, "whole-window-invalidations", 1);
        dirtyMatch.addAll(elements.get());
        reachedScopes.clear();
        reachedGroups.clear();
        // Re-matching says nothing of an element whose own values stay: edited frames reach it from here
        animationEngine.keyframesChanged();
    }

    /**
     * What {@code state} changing on {@code changed} can reach. Null is nothing, so there is nothing to walk: asked
     * before the walk starts, as a hover changes as fast as the mouse moves.
     */
    @Nullable
    public InvalidationReach reachOfState(PseudoClasses state, Styleable changed) {
        InvalidationReach out = null;
        for (int i = 0; i < reachingSheets(); i++) {
            out = InvalidationReach.join(out, reachingSheet(i).invalidation().ofState(state, changed));
        }
        return out;
    }

    /** As {@link #reachOfState}, for a state of the element's own. */
    @Nullable
    public InvalidationReach reachOfCustomState(String state, Styleable changed) {
        InvalidationReach out = null;
        for (int i = 0; i < reachingSheets(); i++) {
            out = InvalidationReach.join(out, reachingSheet(i).invalidation().ofCustomState(state, changed));
        }
        return out;
    }

    /** Whether any sheet selects on attribute {@code name}. */
    public boolean readsAttribute(String name) {
        for (int i = 0; i < reachingSheets(); i++) {
            if (reachingSheet(i).invalidation().readsAttribute(name)) return true;
        }
        return false;
    }

    /** As {@link #reachOfState}, for attribute {@code name}. */
    @Nullable
    public InvalidationReach reachOfAttribute(String name, Styleable changed) {
        InvalidationReach out = null;
        for (int i = 0; i < reachingSheets(); i++) {
            out = InvalidationReach.join(out, reachingSheet(i).invalidation().ofAttribute(name, changed));
        }
        return out;
    }

    /** As {@link #reachOfState}, for an element gaining or losing {@code cls}. */
    @Nullable
    public InvalidationReach reachOfClass(String cls) {
        InvalidationReach out = null;
        for (int i = 0; i < reachingSheets(); i++) {
            out = InvalidationReach.join(out, reachingSheet(i).invalidation().ofClass(cls));
        }
        return out;
    }

    /** As {@link #reachOfState}, for an element gaining or losing {@code id}. */
    @Nullable
    public InvalidationReach reachOfId(String id) {
        InvalidationReach out = null;
        for (int i = 0; i < reachingSheets(); i++) {
            out = InvalidationReach.join(out, reachingSheet(i).invalidation().ofId(id));
        }
        return out;
    }

    /** What a built-in state changing on {@code changed} can reach among its siblings, whichever state it was. */
    @Nullable
    public InvalidationReach reachBeside(Styleable changed) {
        InvalidationReach out = null;
        List<InvalidationSets> asking = asked().siblings();
        for (int i = 0; i < asking.size(); i++) {
            out = InvalidationReach.join(out, asking.get(i).besideState(changed));
        }
        return out;
    }

    /** As {@link #reachOfState}, for {@code changed} becoming {@code :empty}, or not. Ask {@link #readsEmpty} first. */
    @Nullable
    public InvalidationReach reachOfEmpty(Styleable changed) {
        InvalidationReach out = null;
        List<InvalidationSets> asking = asked().empty();
        for (int i = 0; i < asking.size(); i++) {
            out = InvalidationReach.join(out, asking.get(i).ofEmpty(changed));
        }
        return out;
    }

    /** Whether any rule here has {@code :empty}. If not, an element that gains its first child matches as it did. */
    public boolean readsEmpty() {
        return !asked().empty().isEmpty();
    }

    /**
     * What changes inside {@code :has()} arguments reach, going up from where they are; null when no rule has one, and
     * then nothing is walked.
     */
    @Nullable
    public UpReaches reachUp() {
        return asked().up();
    }

    /**
     * Called when a child of {@code parent} comes to {@code index}, or goes from it, while a rule has {@code :has()}.
     * The walk up from it waits for the next pass, and goes no further than one already walked then.
     */
    public void childrenChangedBelow(SiblingGroup parent, int index) {
        if (asked().up() == null) return;
        treeChanged = true;
        int[] changed = upFrom.get(parent);
        if (changed == null) {
            upFrom.put(parent, new int[]{index, index});
        } else {
            changed[0] = Math.min(changed[0], index);
            changed[1] = Math.max(changed[1], index);
        }
    }

    /** Whether any rule here has {@code ::slotted()}. If not, what a slot's place changes is only what it inherits. */
    public boolean readsSlotted() {
        return asked().slotted();
    }

    /** What a change to a host can reach in its own shadow tree, through {@code :host(...)}; null for nothing. */
    @Nullable
    public InvalidationSet reachBelowHost() {
        return asked().belowHosts();
    }

    /**
     * Called when a child of {@code parent} comes, goes or moves, with how many before it and after it are as they
     * were. Its children are looked through once, when the next pass starts, so a thousand added one at a time are one
     * walk. Nothing is kept when no rule reads positions or siblings.
     */
    public void childrenMoved(SiblingGroup parent, int before, int after) {
        // sibling-index() and sibling-count() move with the children, whatever the selectors read
        counted = null;
        Set<Styleable> counted = countingBelow.get(parent);
        if (counted != null) {
            for (Styleable element : counted) markUnresolved(element);
        }
        if (asked().siblings().isEmpty()) return;
        treeChanged = true;
        siblingChanges.computeIfAbsent(parent, k -> new SiblingChanges()).moved(before, after);
    }

    /** As {@link #childrenMoved}, for a change on one child that reaches every one of them from {@code index} on. */
    public void siblingsReached(SiblingGroup parent, int index, InvalidationReach reach) {
        treeChanged = true;
        siblingChanges.computeIfAbsent(parent, k -> new SiblingChanges()).reached(index, reach);
    }

    /** Whether {@code child}, at {@code index} of {@code count}, can match differently after {@code changes}. */
    public boolean reachesSibling(SiblingChanges changes, int index, int count, Styleable child) {
        InvalidationSet reached = changes.siblings(index);
        if (reached != null && reached.reaches(child)) return true;
        boolean start = changes.movedFromStart(index);
        long past = changes.past(index, count);
        if (!start && past >= 0) return false;
        List<InvalidationSets> asking = asked().siblings();
        for (int i = 0; i < asking.size(); i++) {
            if (asking.get(i).reachesMoved(child, start, past)) return true;
        }
        return false;
    }

    /** As {@link #reachesSibling}, for what is below {@code child}; null for nothing. */
    @Nullable
    public InvalidationSet reachBelowSibling(SiblingChanges changes, int index, int count, Styleable child) {
        InvalidationSet out = changes.belowSiblings(index);
        boolean start = changes.movedFromStart(index);
        long past = changes.past(index, count);
        if (!start && past >= 0) return out;
        List<InvalidationSets> asking = asked().siblings();
        for (int i = 0; i < asking.size(); i++) {
            out = InvalidationSet.join(out, asking.get(i).belowMoved(child, start, past));
        }
        return out;
    }

    /** How many sheets a change can reach an element through: the installed ones, then {@link #themeRules}. */
    private int reachingSheets() {
        return sheets.size() + themeRules.size();
    }

    private StyleSheet reachingSheet(int index) {
        return index < sheets.size() ? sheets.get(index).sheet() : themeRules.get(index - sheets.size());
    }

    /** Where the last rule that gives {@code element} the animation {@code name} was written, or null for none. For a warning. */
    @Nullable
    String placeOfAnimation(Styleable element, String name) {
        for (int i = reachingSheets() - 1; i >= 0; i--) {
            List<StyleRule> rules = reachingSheet(i).getRules();
            for (int r = rules.size() - 1; r >= 0; r--) {
                StyleRule rule = rules.get(r);
                for (StyleRule.Declaration each : rule.declarations()) {
                    if (each.property() == StylePropertyRegistry.ANIMATION_NAME && each.value().compute() instanceof List<?> names
                            && names.contains(name) && rule.selector().matches(element)) {
                        return rule.place().of("animation");
                    }
                }
            }
        }
        return null;
    }

    /** Called from {@link Styleable#invalidateStyleMatch()} — marks an element for re-matching. */
    public void markDirty(Styleable element) {
        treeChanged = true;
        // BLAMED WHILE PROFILING. A count says three hundred elements were re-matched; only the caller
        // says why, and "why" is the whole question when nothing on screen is moving. @see UiTrace#blame
        // UINode too: a subtree joining the document marks each node from there, and the caller worth naming is
        // whoever appended it.
        if (dirtyMatch.add(element) && CgTrace.isEnabled(UiTrace.BLAME)) {
            UiTrace.blame("markDirty", "com.crystalgui.style", "com.crystalgui.ui.dom.UIElement", "com.crystalgui.ui.dom.UINode");
        }
    }

    /** Called when an element joins the tree: it is matched, and its theme, if it has one, starts there. */
    public void onElementAttached(Styleable element) {
        if (element.themeId() != null) themeStarts.add(element);
        animationEngine.onElementAttached(element);
        markDirty(element);
    }

    /**
     * Called when the theme set on an element changes. It and what inherits from it are resolved again; none of them
     * is matched, unless the theme it left or the one it entered has rules.
     */
    public void onThemeSet(Styleable element) {
        if (element.themeId() == null) themeStarts.remove(element);
        else themeStarts.add(element);
        markUnresolved(element);
    }

    /**
     * Marks an element whose parent for inheritance changed, or whose font size did: what it inherits is worked out
     * again, and the rules it matched are resolved against that. Nothing is matched.
     */
    public void markUnresolved(Styleable element) {
        if (element.getStyle().applied != null) dirtyResolve.add(element);
    }

    /** As {@link #markUnresolved}, unless nothing it matched is {@code bolder} or {@code lighter}. */
    public void markWeightRelative(Styleable element) {
        Applied applied = element.getStyle().applied;
        if (applied != null && applied.resolved().inheritedWeight() != null) dirtyResolve.add(element);
    }

    /** {@code element}'s writing mode or direction, its own or inherited, moved: its logical names turn again. */
    public void markFlowRelative(Styleable element) {
        Applied applied = element.getStyle().applied;
        if (applied != null && applied.resolved().flow() != null) dirtyResolve.add(element);
    }

    /** As {@link #markUnresolved}, unless nothing it matched names {@code currentcolor}. */
    public void markColorRelative(Styleable element) {
        Applied applied = element.getStyle().applied;
        if (applied != null && applied.resolved().currentColor() != null) dirtyResolve.add(element);
    }

    /** Set once a value in {@code ex}, {@code ch} or {@code lh} has been resolved: until then a change of font moves nothing. */
    private boolean fontUnitsUsed;

    /** Whether anything in this document is sized in {@code ex}, {@code ch} or {@code lh}. */
    public boolean usesFontUnits() {
        return fontUnitsUsed;
    }

    /** Resolves {@code element} again if it holds an {@code ex}, a {@code ch} or an {@code lh}, after its font changed. */
    public void markFontUnits(Styleable element) {
        Applied applied = element.getStyle().applied;
        if (applied == null) return;
        Resolved resolved = applied.resolved();
        if (resolved.fontUnits() != 0 || resolved.parentUnits() != 0 || resolved.ownLine() != 0 || resolved.parentLine() != 0
                || resolved.fromFont() != null) {
            dirtyResolve.add(element);
        }
    }

    /** As {@link #markUnresolved}, unless nothing it matched is in {@code em}. */
    public void markFontRelative(Styleable element) {
        Applied applied = element.getStyle().applied;
        if (applied != null && applied.resolved().fontRelative()) dirtyResolve.add(element);
    }

    /**
     * Whether any element has a transition running, or waiting out its delay: what a capture waits for. The document's
     * own thread.
     * <pre>{@code
     * if (!document.styles().isTransitioning()) photograph();
     * }</pre>
     */
    public boolean isTransitioning() {
        return animationEngine.isAnimating();
    }

    /**
     * Called when an element leaves the tree — stops tracking it for matching and animation.
     *
     * <p>What it does <b>not</b> do is forget which slots it applied — see {@link ElementStyle#applied}.</p>
     */
    public void onElementDetached(Styleable element) {
        element.getStyle().unrendered = true;
        dirtyMatch.remove(element);
        dirtyResolve.remove(element);
        themeStarts.remove(element);
        measured.remove(element);
        uncounting(element);
        animationEngine.onElementDetached(element);
    }

    /** It moved to another place in the tree: as on the web, its transitions stop and its next style is a first one. */
    public void onElementMoved(Styleable element) {
        element.getStyle().unrendered = true;
        animationEngine.cancelTransitions(element);
    }

    /** Called from {@code UIDocument.frame}, before layout is recomputed — and again afterwards for
     * as long as {@link #hasPendingMatches()} reports work that layout itself created. */
    public void calculateStyle(float deltaSeconds) {
        adoptIfNew();
        try (Conditions.Scope ignored = Conditions.screen(screen())) {
            calculate(deltaSeconds);
        }
    }

    private void calculate(float deltaSeconds) {
        calculatePass(deltaSeconds);
        // A navigation under way has been styled once: it commits, and the rules of the committed state follow
        NavigationState next = settling;
        if (next != null) {
            settling = null;
            navigation(next);
            calculatePass(deltaSeconds);
        }
    }

    private final List<ElementStyle> arrivals = new ArrayList<>();

    /**
     * {@code root} and everything in it are coming back into the document after being out of it. Their next style pass
     * is a first one: nothing transitions from what they last held, and {@code @starting-style} applies.
     *
     * <pre>{@code
     * layer.append(keptPage);
     * document.styles().arriving(keptPage);
     * }</pre>
     */
    public void arriving(Styleable root) {
        for (Styleable each : root.composedSubtree()) {
            ElementStyle style = each.getStyle();
            style.cascaded = false;
            style.arriving = true;
            arrivals.add(style);
        }
    }

    private void calculatePass(float deltaSeconds) {
        // THE TWO HALVES REPORTED APART. They cost differently and for unrelated reasons -- the drain is
        // proportional to how many elements were invalidated, the tick to how many transitions are in
        // flight -- so one `style` bucket cannot say which of them a slow frame is.
        long timed = CgTrace.stamp(UiTrace.FRAME);
        drainDirtyMatch();
        if (!arrivals.isEmpty()) {
            for (ElementStyle style : arrivals) style.arriving = false;
            arrivals.clear();
        }
        CgTrace.zoneDone(UiTrace.FRAME, "style:drainDirtyMatch", timed);
        timed = CgTrace.stamp(UiTrace.FRAME);
        animationEngine.tick();
        CgTrace.zoneDone(UiTrace.FRAME, "style:animations", timed);
        // A moved variable, or a font size something is in ems of: this frame's, not the next's
        if (variablesMoved || !dirtyResolve.isEmpty()) {
            variablesMoved = false;
            timed = CgTrace.stamp(UiTrace.FRAME);
            drainDirtyMatch();
            CgTrace.zoneDone(UiTrace.FRAME, "style:animatedVariables", timed);
        }
    }

    /**
     * Adopts the newest {@link ThemeSet} generation if one was published since this engine last did. A theme switch
     * reaches a document only through this, at its own frame, so no document's cascade is ever half one theme.
     *
     * <p>Sheets that changed are matched again. A theme that changed starts where it is used: at the elements that
     * inherit from nothing for the player's, else at those it is set on. A generation that changes no theme used here
     * marks nothing.</p>
     */
    private void adoptIfNew() {
        // A sheet importing from the web has no rules until it lands, and nothing else says it has
        int stale = StyleSheet.goneStale();
        if (stale != seenStale) {
            seenStale = stale;
            if (readSheets()) markAllDirty();
        }
        Published.Generation<ThemeSet> latest = ThemeSet.PUBLISHED.generation();
        if (latest.number() == adopted) return;
        adopted = latest.number();
        ThemeSet before = themes;
        themes = latest.value();
        ResolvedTheme player = themes.player();
        boolean playerMoved = top.theme() != player;
        if (playerMoved) top = StyleEnvironment.of(player);
        // `prefers-color-scheme` may have another answer, which the sheets' rules were chosen by
        if (playerMoved && !reaskMedia().isEmpty()) {
            treeChanged = true;
            markAllDirty();
        }
        if (readSheets()) {
            markAllDirty();
        } else {
            if (playerMoved) {
                for (Styleable element : elements.get()) {
                    if (element.inheritsFrom() == null) markUnresolved(element);
                }
            }
            for (Styleable element : themeStarts) {
                String id = element.themeId();
                if (before == null || before.find(id) != themes.find(id)) markUnresolved(element);
            }
        }
        if (!themeRules.isEmpty()) {
            themeRules.clear();
            asked = null;
            keepThemeRules();
        }
    }

    /** Keeps the rules of every theme an element here can be in. */
    private void keepThemeRules() {
        keepRules(top.theme());
        for (Styleable element : themeStarts) keepRules(ownTheme(element));
    }

    private void keepRules(@Nullable ResolvedTheme theme) {
        if (theme == null) return;
        keepRules(theme.rules());
        keepRules(theme.schemeRules());
    }

    private void keepRules(@Nullable StyleSheet rules) {
        if (rules == null || themeRules.contains(rules)) return;
        themeRules.add(rules);
        asked = null;
        // Elements may have shared a match without being asked what these rules ask
        treeChanged = true;
    }

    private Asked asked() {
        if (asked != null) return asked;
        List<InvalidationSets> siblings = new ArrayList<>();
        List<InvalidationSets> empty = new ArrayList<>();
        SharingTests tests = new SharingTests();
        boolean host = false;
        boolean slotted = false;
        InvalidationSet belowHosts = null;
        UpReaches up = null;
        boolean containers = false, starts = false, leavesOut = false;
        Map<String, PropertyRule> registered = new HashMap<>();
        for (int i = 0; i < reachingSheets(); i++) {
            StyleSheet sheet = reachingSheet(i);
            registered.putAll(sheet.properties());
            for (StyleRule rule : sheet.getRules()) {
                containers |= rule.media() != null && rule.media().contains(CssSyntax.CONTAINER);
                starts |= rule.media() != null && rule.media().contains(CssSyntax.STARTING);
                for (int each = 0; each < rule.declarations().size() && !leavesOut; each++) {
                    leavesOut = rule.declarations().get(each).property() == WebCompat.CONTENT_VISIBILITY;
                }
            }
            if (sheet.invalidation().readsSiblings()) siblings.add(sheet.invalidation());
            if (sheet.invalidation().readsEmpty()) empty.add(sheet.invalidation());
            tests.addAll(sheet.sharingTests());
            host |= !sheet.hostRules().isEmpty() || sheet.invalidation().readsHost();
            slotted |= sheet.invalidation().readsSlotted();
            belowHosts = InvalidationSet.join(belowHosts, sheet.invalidation().belowHosts());
            if (!sheet.invalidation().up().isEmpty()) {
                if (up == null) up = new UpReaches();
                up.addAll(sheet.invalidation().up());
            }
        }
        asked = new Asked(siblings, empty, tests, host, slotted, belowHosts, up, layerRanks(), containers, starts, leavesOut, registered);
        return asked;
    }

    /** Takes each installed sheet as it is now, and answers whether any was read again. */
    private boolean readSheets() {
        boolean changed = false;
        for (int i = 0; i < sheets.size(); i++) {
            Installed had = sheets.get(i);
            int revision = had.sheet().revision();
            if (revision == had.revision()) continue;
            sheets.set(i, new Installed(had.sheet(), revision, had.root()));
            changed = true;
        }
        if (changed) asked = null;
        return changed;
    }

    /**
     * Whether any element is waiting to be restyled.
     *
     * <p>Exists so {@code UIDocument} can tell whether <em>layout</em> dirtied the cascade — a ticker or an
     * {@code onLayoutChanged} hook that sets a class runs after this frame's {@link #calculateStyle}, so
     * without a second pass the class is set and its computed style is a frame behind it. Reported rather
     * than acted on here because only the window knows that re-cascading means re-laying-out too.</p>
     */
    public boolean hasPendingMatches() {
        return !dirtyMatch.isEmpty() || !dirtyResolve.isEmpty() || !siblingChanges.isEmpty() || !upFrom.isEmpty()
                || !reachedScopes.isEmpty() || !reachedGroups.isEmpty();
    }

    /** Exactly what the last {@link #resetRematchCountForTesting} onwards re-matched. Tests only. */
    private final List<Styleable> rematchedForTesting = new ArrayList<>();

    /**
     * Whether to record at all — <b>off until a test asks</b>.
     *
     * <p>An always-on list of every element ever re-matched is an unbounded leak in a running
     * application, and one that would grow fastest in exactly the situation this class was just
     * optimised for. Recording starts when a test resets it and never starts otherwise.</p>
     */
    private boolean recordRematches;

    /** @see #rematchedForTesting */
    public void resetRematchCountForTesting() {
        recordRematches = true;
        rematchedForTesting.clear();
    }

    /** @see #rematchedForTesting */
    public int rematchCountForTesting() {
        return rematchedForTesting.size();
    }

    /**
     * Which elements were re-matched — the only way to assert that a narrowing SAVED anything.
     *
     * <p>Re-matching an element whose answer has not changed is by construction invisible from the
     * outside, so a test for "and it no longer does that" has nothing else to look at.</p>
     */
    public List<Styleable> rematchedForTesting() {
        return rematchedForTesting;
    }

    /** How many times one pass may re-drain before it gives up on settling. */
    private static final int MAX_SETTLE_ROUNDS = 8;

    /**
     * Restyles what is marked, without ticking transitions or animations: what a call that reads a computed value needs
     * first. Does nothing during a style pass.
     */
    public void flush() {
        if (draining) return;
        adoptIfNew();
        try (Conditions.Scope ignored = Conditions.screen(screen())) {
            drainDirtyMatch();
        }
    }

    private boolean draining;

    private void markReached() {
        if (reachedScopes.isEmpty() && reachedGroups.isEmpty()) return;
        for (Styleable element : elements.get()) {
            if (reachedBy(element)) dirtyMatch.add(element);
        }
        reachedScopes.clear();
        reachedGroups.clear();
    }

    private void drainDirtyMatch() {
        if (!hasPendingMatches()) return;
        markReached();
        draining = true;
        try {
            drain();
        } finally {
            draining = false;
        }
    }

    private void drain() {
        // PARENTS FIRST, AND UNTIL SETTLED. A variable and an `em` both come from the parent, so the parent has to be
        // done: parents as inheritance has them, through shadow roots and slots, not as a combinator walks them. And
        // a listener may dirty more on the way (a class it sets, a font size that moved), drained again in the same
        // pass, bounded, so one calculateStyle() answers for the whole tree. The sets are swapped out each round, so
        // those land in the next one's.
        long timed = CgTrace.stamp(UiTrace.FLOW);
        int total = 0;
        resolvedAgain = 0;
        matchedAgain = 0;
        // What a container rule answers depends on where an element is, which no sharing key holds
        sharing = shareStyles && !asked().containers() ? new HashMap<>() : null;
        chains = shareStyles ? new IdentityHashMap<>() : null;
        chainIds = shareStyles ? new HashMap<>() : null;
        sharedHits = 0;
        prematched = 0;
        matchNanos = 0L;
        applyNanos = 0L;
        for (int round = 0; round < MAX_SETTLE_ROUNDS && hasPendingMatches(); round++) {
            UiSequence.checkpoint();
            keepThemeRules();
            if (!upFrom.isEmpty()) {
                Map<SiblingGroup, int[]> from = upFrom;
                upFrom = new IdentityHashMap<>();
                Set<Object> walked = Collections.newSetFromMap(new IdentityHashMap<>());
                from.forEach((parent, changed) -> parent.childrenChangedUp(this, walked, changed[0], changed[1]));
            }
            if (!siblingChanges.isEmpty()) {
                Map<SiblingGroup, SiblingChanges> changes = siblingChanges;
                siblingChanges = new IdentityHashMap<>();
                changes.forEach((parent, each) -> parent.invalidateSiblings(this, each));
            }
            forgetMatches();
            Set<Styleable> matching = dirtyMatch;
            Set<Styleable> resolving = dirtyResolve;
            dirtyMatch = new HashSet<>();
            dirtyResolve = new HashSet<>();
            List<List<Styleable>> levels = new ArrayList<>();
            for (Styleable element : matching) level(levels, depthOf(element)).add(element);
            for (Styleable element : resolving) {
                if (!matching.contains(element)) level(levels, depthOf(element)).add(element);
            }
            // NAMES WHAT IS CHURNING, not merely how much. "Style is slow" is not actionable; "2,143
            // elements re-matched, 2,000 of them errorstripe" is a fix. On the blame channel: it asks
            // who is churning, and eight shifting counters a batch would bury the frame's own.
            if (CgTrace.isEnabled(UiTrace.BLAME)) profileBatch(matching);
            if (recordRematches) rematchedForTesting.addAll(matching);
            total += matching.size();
            boolean ahead = sharing != null && parallelMin > 0 && matching.size() >= parallelMin;
            // Level by level where a rule can leave contents out: which are is known once what holds them is styled
            boolean stepwise = ahead && asked().leavesOut();
            if (ahead && !stepwise) prematch(levels, matching);
            for (int depth = 0; depth < levels.size(); depth++) {
                if (stepwise) {
                    levels.get(depth).removeIf(element -> element.styleEngine() == this && leftOut(element, matching, resolving));
                    if (levels.get(depth).size() >= parallelMin) prematch(List.of(levels.get(depth)), matching);
                }
                // Restyling one adds only to the level below, so this list is whole.
                for (Styleable element : levels.get(depth)) {
                    UiSequence.checkpoint();
                    // One that a listener took out of the tree has nothing to inherit from any more.
                    if (element.styleEngine() != this || leftOut(element, matching, resolving)) continue;
                    boolean match = matching.remove(element);
                    boolean resolve = resolving.remove(element);
                    if (restyle(element, match, resolve)) {
                        List<Styleable> below = level(levels, depth + 1);
                        element.forEachInheritor(child -> {
                            if (!matching.contains(child)) below.add(child);
                        });
                    }
                }
            }
        }
        forgetMatches();
        total += matchedAgain;
        sharing = null;
        chains = null;
        chainIds = null;
        entered.clear();
        startings.clear();
        environments.clear();
        resolutions.clear();
        counted = null;
        places.clear();
        // A prematched element's lookup counts as a shared hit; its match was made once, on a worker.
        CgTrace.add(UiTrace.FRAME, "style-matched", total - sharedHits + prematched);
        CgTrace.add(UiTrace.FRAME, "style-shared", sharedHits - prematched);
        if (resolvedAgain > 0) CgTrace.add(UiTrace.FRAME, "style-unmatched", resolvedAgain);
        if (prematched > 0) CgTrace.add(UiTrace.FRAME, "style-prematched", prematched);
        if (matchNanos + applyNanos > 0L) {
            CgTrace.add(UiTrace.FRAME, "style-match-us", matchNanos / 1_000L);
            CgTrace.add(UiTrace.FRAME, "style-apply-us", applyNanos / 1_000L);
        }
        if (hasPendingMatches()) {
            CrystalGuiCore.LOGGER.warn("Style matching did not settle in {} rounds; {} element(s) carry to the next pass",
                    MAX_SETTLE_ROUNDS, dirtyMatch.size() + dirtyResolve.size());
        }
        // THE PER-ELEMENT COST, stated rather than assumed: what narrowing an invalidation is weighed against.
        CgTrace.spanDone(UiTrace.FLOW, "style:rematch x" + total, timed);
    }

    private static List<Styleable> level(List<List<Styleable>> levels, int depth) {
        while (levels.size() <= depth) levels.add(new ArrayList<>());
        return levels.get(depth);
    }

    /** How far down {@code element} is in the tree that inheritance follows. */
    private static int depthOf(Styleable element) {
        int depth = 0;
        for (Styleable at = element.inheritsFrom(); at != null; at = at.inheritsFrom()) depth++;
        return depth;
    }

    /** Counts the batch by the most specific class each element carries, for the frame report. */
    private static void profileBatch(Collection<Styleable> batch) {
        CgTrace.add(UiTrace.FRAME, "rematched", batch.size());
        Map<String, Integer> byName = new HashMap<>();
        for (Styleable element : batch) {
            String name = element.getClasses().isEmpty()
                    ? element.tagName() : element.getClasses().iterator().next();
            byName.merge(name, 1, Integer::sum);
        }
        byName.entrySet().stream()
                .sorted((a, b) -> Integer.compare(b.getValue(), a.getValue()))
                .limit(8)
                .forEach(entry -> CgTrace.add(UiTrace.FRAME, "~" + entry.getKey(), entry.getValue()));
    }

    /** Declarations within one rule share the rule's own {@code sourceOrder} — this multiplier
     * folds each declaration's position within the rule into that same int, so a later declaration
     * for the same target property (e.g. an explicit {@code margin-left:} after a {@code margin:}
     * shorthand expansion in the same rule) still correctly outranks the earlier one via ordinary
     * {@link StyleSlot#compare}, instead of tying and falling back to insertion order. No realistic
     * rule has anywhere near this many declarations. */
    private static final int DECLARATION_ORDER_MULTIPLIER = 100_000;

    /** Stride between registered stylesheets in the packed {@code sourceOrder}. Sized to clear any
     * realistic sheet (a sheet would need ~10 million rules to reach it) and comfortably within a
     * {@code long} — which is exactly why {@link StyleSlot#sourceOrder()} is a {@code long}: an
     * {@code int} would cap this at roughly twenty sheets before wrapping. */
    private static final long SHEET_ORDER_STRIDE = 1_000_000_000_000L;

    /**
     * Which registered sheet a slot's {@code sourceOrder} came from.
     *
     * <p>The packing is this class's, so the unpacking is too — an inspector that wanted to name the
     * sheet a rule came from would otherwise have to know the strides, and two copies of a bit layout is
     * one copy that goes stale.</p>
     *
     * @return an index into {@link #getSheets()}, or -1 for a slot no sheet produced (INLINE, IMPORTANT
     *         and ANIMATION are written by widgets and carry no sheet)
     */
    public static int sheetIndexOf(long sourceOrder) {
        if (sourceOrder < 0) return -1;
        return (int) (sourceOrder / SHEET_ORDER_STRIDE);
    }

    /** Which rule WITHIN that sheet — the number {@code StyleSheet.parse} gave it, and the number a
     * {@code CssSourceModel.Rule} carries. @see #sheetIndexOf */
    public static int ruleOrderOf(long sourceOrder) {
        if (sourceOrder < 0) return -1;
        return (int) ((sourceOrder % SHEET_ORDER_STRIDE) / DECLARATION_ORDER_MULTIPLIER);
    }

    /** Which declaration within that rule, so two declarations of one property keep their order. */
    public static int declarationIndexOf(long sourceOrder) {
        if (sourceOrder < 0) return -1;
        return (int) ((sourceOrder % SHEET_ORDER_STRIDE) % DECLARATION_ORDER_MULTIPLIER);
    }

    /**
     * The resolved style of {@code ::highlight(name)} on {@code element}, or
     * {@link HighlightStyle#EMPTY} when no rule matched.
     *
     * <p>Never null, because "no theme styles this highlight name" is an ordinary, expected state — a
     * highlighter emits names without knowing which of them a given theme cares about.</p>
     */
    public HighlightStyle highlightStyle(Styleable element, String name) {
        Applied applied = element.getStyle().applied;
        Map<String, HighlightStyle> highlights = applied == null ? null : applied.resolved().highlights();
        return highlights == null ? HighlightStyle.EMPTY : highlights.getOrDefault(name, HighlightStyle.EMPTY);
    }

    /** What the engine last did for an element: the rules it matched, and what they came to. */
    record Applied(Match match, Resolved resolved, List<StyleSlot<?>> put) {
    }

    /**
     * One declaration of a match. {@code slot} is ready when every element shares its value. Otherwise it is the same
     * place in the cascade, unset, and {@code value} is what is resolved into it: a {@code var()} or an {@code em}.
     */
    record Matched(StyleSlot<?> slot, @Nullable StyleValue<?> value, boolean logical, float keyword) {

        /** {@code keyword}: the size a {@code font-size} keyword was written as, which a ready slot no longer says. */
        Matched(StyleSlot<?> slot, @Nullable StyleValue<?> value) {
            this(slot, value, false, Float.NaN);
        }
    }

    /**
     * The rules an element matched, with its highlights' and its variables' winners chosen. Only selectors decide it,
     * so elements no selector can tell apart hold the same instance. Never mutated.
     *
     * @param ready     every declaration's slot, when they are all ready; else null
     * @param variables   each variable its rules define, as the winner writes it
     * @param userAgent   the ones the user-agent sheet's definition won: any theme beats it at the top
     * @param important   the ones an {@code !important} definition won: it beats an inline one
     * @param places      where in the cascade each variable's winner stands, for an inspector
     * @param themeRules  the theme's rules it was matched with, and {@code schemeRules} the scheme's; null for none
     */
    record Match(List<Matched> declarations, @Nullable List<StyleSlot<?>> ready,
                 @Nullable Map<String, Map<StyleProperty<?>, Matched>> highlights, boolean deferredHighlights,
                 Map<String, VarText> variables, Set<String> userAgent, Set<String> important,
                 Map<String, StyleSlot<Object>> places, @Nullable StyleSheet themeRules, @Nullable StyleSheet schemeRules) {

        /** As this with the declarations of a {@code style} attribute, which are above every rule's, or under them as {@code hints}. */
        Match with(List<StyleRule.Declaration> attribute, boolean hints) {
            List<Matched> all = new ArrayList<>(declarations);
            boolean allReady = ready != null;
            long order = 0;
            for (StyleRule.Declaration each : attribute) {
                Matched made = hints ? MatchBuilder.matched(each, StyleOrigin.STYLESHEET, 0, 0, StyleSlot.UNSCOPED, -1, SourcePlace.INLINE)
                        : MatchBuilder.matched(each, each.important() ? StyleOrigin.IMPORTANT : StyleOrigin.INLINE, 0,
                        each.important() ? Integer.MAX_VALUE : 0, StyleSlot.UNSCOPED, order++, SourcePlace.INLINE);
                if (made == null) continue;
                all.add(made);
                allReady &= made.value() == null;
            }
            List<StyleSlot<?>> slots = null;
            if (allReady) {
                slots = new ArrayList<>(all.size());
                for (Matched each : all) slots.add(each.slot());
            }
            return new Match(all, slots, highlights, deferredHighlights, variables, userAgent, important, places, themeRules, schemeRules);
        }

        /** Whether {@code theme}'s rules are the ones it was matched with. */
        boolean isFor(ResolvedTheme theme) {
            return themeRules == theme.rules() && schemeRules == theme.schemeRules();
        }

        /** Whether it comes to the same everywhere. */
        boolean isReady() {
            return ready != null && !deferredHighlights;
        }
    }

    /** What a match comes to in one environment, and at one font size when {@code fontRelative}. Never mutated. */
    record Resolved(StyleEnvironment environment, int fontBits, boolean fontRelative, List<StyleSlot<?>> slots,
                    @Nullable Map<String, HighlightStyle> highlights, @Nullable float[] container, boolean measured,
                    int inheritedBits, @Nullable FontWeight inheritedWeight, @Nullable Long currentColor,
                    boolean scrollButtons, long siblings, long fontUnits, long parentUnits, int ownLine, int parentLine,
                    @Nullable WritingFlow flow, @Nullable FontSizeAdjust fromFont, float ratio, float rem) {
    }

    /** One drain's environments and resolutions, shared by the elements that would work out the same. */
    private final Map<ResolvedTheme, Map<StyleEnvironment, StyleEnvironment>> entered = new IdentityHashMap<>();
    private final Map<Match, Map<StyleEnvironment, StyleEnvironment>> startings = new IdentityHashMap<>();
    private final Map<Match, Map<StyleEnvironment, StyleEnvironment>> environments = new IdentityHashMap<>();
    private final Map<Match, List<Resolved>> resolutions = new IdentityHashMap<>();

    /**
     * Restyles one element, whose parent is done.
     *
     * @param match   whether to match its rules; otherwise the ones it last matched stand
     * @param resolve whether to resolve them again even in the environment it had
     * @return whether its environment changed, so what inherits it is restyled too
     */
    private boolean restyle(Styleable element, boolean match, boolean resolve) {
        ElementStyle style = element.getStyle();
        Applied before = style.applied;
        if (!match && before == null) return false;
        boolean timed = CgTrace.isEnabled(UiTrace.FRAME);
        long began = timed ? System.nanoTime() : 0L;
        Styleable parent = element.inheritsFrom();
        StyleEnvironment above = parent == null ? top : parent.getStyle().environment();
        ResolvedTheme own = ownTheme(element);
        ResolvedTheme theme = own == null ? above.theme() : own;
        if (!match && !before.match().isFor(theme)) {
            match = true;
            matchedAgain++;
            if (recordRematches) rematchedForTesting.add(element);
        }
        if (!match) resolvedAgain++;
        else keepRules(theme);
        Match matched = match ? style.withDeclared(matchOf(element, theme)) : before.match();
        long done = timed ? System.nanoTime() : 0L;

        StyleEnvironment had = style.resolvedEnvironment();
        StyleEnvironment settled = environmentOf(above, own, parent == null, matched, style.inlineDefinitions());
        boolean starts = match && asked().starts() && appearing(element, before, matched, settled);
        Match starting = starts ? style.withDeclared(startingMatch(element, theme)) : null;
        if (!asked().registered().isEmpty() || transitionsDeclared) {
            StyleEnvironment from = starts ? environmentOf(above, own, parent == null, starting, style.inlineDefinitions())
                    : style.cascaded && !style.arriving ? style.settledEnvironment() : null;
            if (from != null) glide(element, from, settled, matched);
        }
        StyleEnvironment environment = style.shown(settled);
        boolean moved = !environment.equals(had);
        if (moved) {
            style.setEnvironment(environment);
            if (had != null && had.theme().isLight() != theme.isLight()) element.onThemeLightChanged();
        } else {
            environment = had;       // the same instance, so the same inputs are found by identity below
        }

        float pageSize = style.startsPage() ? style.getGeneralGroup().fontSize() : 0f;
        if (match || resolve || moved && !matched.isReady()) {
            // A starting style of `display: none` renders nothing to run from
            if (starts && displayIn(element, starting, environment) != TaffyDisplay.NONE) {
                start(element, starting, environment);
                style.overStarting = true;
            }
            style.unseen = transitionsDeclared && unseen(element, parent, matched, environment);
            apply(element, matched, environment);
            style.overStarting = style.unseen = false;
            noteRendered(element);
        }
        if (parent == null) {
            rootFontSized(style.getGeneralGroup().fontSize());
        } else if (style.startsPage() && style.getGeneralGroup().fontSize() != pageSize) {
            remeasure();
        }
        if (match || resolve || moved) style.resolveInline(environment);
        if (timed) {
            matchNanos += done - began;
            applyNanos += System.nanoTime() - done;
        }
        return moved;
    }

    /** Whether {@code element} is about to be shown for the first time, or again after {@code display: none}. */
    private boolean appearing(Styleable element, @Nullable Applied before, Match matched, StyleEnvironment environment) {
        if (before == null) return true;
        ElementStyle style = element.getStyle();
        // Java's own `display` is in the style before this pass, so what was not rendered is remembered
        if (!style.unrendered && style.computed().get(LayoutProperties.DISPLAY) != TaffyDisplay.NONE) return false;
        return displayIn(element, matched, environment) != TaffyDisplay.NONE;
    }

    /** Whether {@code element} will not be rendered once {@code match} is on it, with no transition on its way there. */
    private boolean unseen(Styleable element, @Nullable Styleable parent, Match match, StyleEnvironment environment) {
        if (parent != null && parent.getStyle().unrendered) return true;
        if (displayIn(element, match, environment) != TaffyDisplay.NONE) return false;
        for (TransitionSpec spec : transitionsOf(element, match, environment)) {
            String name = spec.propertyNameOrAll();
            if (name.equals("display") || name.equals("all")) return false;
        }
        return true;
    }

    /** The {@code display} {@code match} would give {@code element}. */
    @Nullable
    private TaffyDisplay displayIn(Styleable element, Match match, StyleEnvironment environment) {
        List<StyleSlot<?>> next = resolutionOf(match, environment, element.getStyle().getGeneralGroup().fontSize(),
                element).slots();
        return upcoming(element, next, LayoutProperties.DISPLAY);
    }

    /** After a restyle: notes what is not rendered, and where it is shown again, has what is inside start over too. */
    private void noteRendered(Styleable element) {
        ElementStyle style = element.getStyle();
        if (style.getComputed(LayoutProperties.DISPLAY) == TaffyDisplay.NONE) {
            style.unrendered = true;
        } else if (style.unrendered) {
            style.unrendered = false;
            if (!asked().starts()) return;
            for (Styleable each : element.composedSubtree()) {
                if (each == element) continue;
                each.getStyle().unrendered = true;
                markDirty(each);
            }
        }
    }

    /**
     * Puts {@code element}'s starting style on it: its rules with {@code @starting-style}'s among them, set without a
     * transition. The rules it matches then are applied over this, and transition from it.
     */
    private void start(Styleable element, Match from, StyleEnvironment environment) {
        ElementStyle style = element.getStyle();
        style.starting = true;
        try {
            apply(element, from, environment);
        } finally {
            style.starting = false;
        }
    }

    private Match startingMatch(Styleable element, ResolvedTheme theme) {
        matchingStart = true;
        try {
            return match(element, theme, matcher);
        } finally {
            matchingStart = false;
        }
    }

    /**
     * Offers each registered variable that {@code element}'s rules now give another value to its {@code transition}, as
     * they now have it, and each unregistered one {@code transition} names, which only {@code allow-discrete} moves. One that starts shows where it starts from at once.
     */
    private void glide(Styleable element, StyleEnvironment from, StyleEnvironment to, Match matched) {
        if (from.equals(to)) return;
        List<TransitionSpec> specs = null;
        restyling = element;
        try {
            for (PropertyRule rule : asked().registered().values()) {
                String was = from.get(rule.name()), now = to.get(rule.name());
                if (rule.syntax().equals("*") || Objects.equals(was, now)) continue;
                if (specs == null) specs = transitionsOf(element, matched, to);
                animationEngine.transition(element, VariableProperty.of(rule.name(), rule.syntax()),
                        typed(rule, was), typed(rule, now), specs);
            }
            if (transitionsDeclared) {
                if (specs == null) specs = transitionsOf(element, matched, to);
                for (TransitionSpec spec : specs) {
                    String name = spec.propertyNameOrAll();
                    if (!name.startsWith("--")) continue;
                    PropertyRule rule = asked().registered().get(name);
                    if (rule != null && !rule.syntax().equals("*")) continue;
                    String was = from.get(name), now = to.get(name);
                    if (Objects.equals(was, now)) continue;
                    // Empty for one with no value, which is what it shows as
                    animationEngine.transition(element, VariableProperty.of(name, "*"),
                            was == null ? "" : was, now == null ? "" : now, specs);
                }
            }
        } finally {
            restyling = null;
        }
    }

    /** What {@code transition} and its longhands come to on {@code element} once {@code match} is on it. */
    private List<TransitionSpec> transitionsOf(Styleable element, Match match, StyleEnvironment environment) {
        List<StyleSlot<?>> next = resolutionOf(match, environment, element.getStyle().getGeneralGroup().fontSize(),
                element).slots();
        return TransitionSpec.overlay(upcoming(element, next, StylePropertyRegistry.TRANSITION),
                upcoming(element, next, StylePropertyRegistry.TRANSITION_PROPERTY),
                upcoming(element, next, StylePropertyRegistry.TRANSITION_DURATION),
                upcoming(element, next, StylePropertyRegistry.TRANSITION_TIMING_FUNCTION),
                upcoming(element, next, StylePropertyRegistry.TRANSITION_DELAY),
                upcoming(element, next, StylePropertyRegistry.TRANSITION_BEHAVIOR));
    }

    /** {@code property} among the slots about to be put on {@code element}, or where Java set it, that. */
    @Nullable
    @SuppressWarnings("unchecked")
    private static <T> T upcoming(Styleable element, List<StyleSlot<?>> next, StyleProperty<T> property) {
        StyleSlot<?> found = null;
        for (StyleSlot<?> slot : next) {
            if (slot.property() == property && (found == null || slot.compareTo(found) > 0)) found = slot;
        }
        if (element.getStyle().isSetByJava(property)) return element.getStyle().getComputed(property);
        return found == null ? null : (T) found.value();
    }

    /** Set on the document's thread while {@link #start} matches, when no worker is matching. */
    private boolean matchingStart;

    /** The {@code @position-try} rule named {@code name}, the last sheet's, or null. */
    @Nullable
    public PositionTryRule positionTry(String name) {
        for (int i = reachingSheets() - 1; i >= 0; i--) {
            PositionTryRule rule = reachingSheet(i).positionTry(name);
            if (rule != null) return rule;
        }
        return null;
    }

    /** The theme set on {@code element} itself, or null where none is in force. */
    @Nullable
    private ResolvedTheme ownTheme(Styleable element) {
        return themeStarts.isEmpty() || themes == null ? null : themes.find(element.themeId());
    }

    private Match matchOf(Styleable element, ResolvedTheme theme) {
        if (treeChanged) forgetMatches();
        // A generated box matches by its owner's rules, which no two of them share by their own looks
        if (sharing == null || element.generatedFor() != null || element.backdropOf() != null
                || inShadowTree(element)) {
            return match(element, theme, matcher);
        }
        SharingKey key = sharingKey(element, theme);
        Match found = sharing.get(key);
        if (found != null) {
            sharedHits++;
            return found;
        }
        found = match(element, theme, matcher);
        sharing.put(key, found);
        return found;
    }

    /**
     * What an element has: what is {@code above} it, as its {@code own} theme leaves that, under what its rules define,
     * under what is defined {@code inline}.
     *
     * @param atTop whether it inherits from nothing, so its theme starts at it even when none is set there
     */
    private StyleEnvironment environmentOf(StyleEnvironment above, @Nullable ResolvedTheme own, boolean atTop,
                                           Match match, @Nullable Map<String, VarText> inline) {
        StyleEnvironment defined = definedIn(above, own, atTop, match, inline);
        return asked().registered().isEmpty() ? defined : registeredIn(defined, above, match, inline);
    }

    /** {@code @property}: its initial value where nothing here sets it and none is inherited, or it does not inherit. */
    private StyleEnvironment registeredIn(StyleEnvironment environment, StyleEnvironment above, Match match,
                                          @Nullable Map<String, VarText> inline) {
        Map<String, VarText> initial = new HashMap<>();
        for (PropertyRule each : asked().registered().values()) {
            if (match.variables().containsKey(each.name()) || inline != null && inline.containsKey(each.name())
                    || each.inherits() && environment.get(each.name()) != null) {
                if (isOf(each, environment.get(each.name()))) continue;
            }
            // One refused is as if it were not set, so an inherited one is what it is above
            String inherited = each.inherits() ? above.get(each.name()) : null;
            if (inherited != null && isOf(each, inherited)) {
                environment = environment.showing(Collections.singletonMap(each.name(), inherited));
            } else if (each.initial() != null) initial.put(each.name(), each.initial());
            else environment = environment.without(each.name());
        }
        return environment.with(initial);
    }

    /** Whether {@code value} is of the variable's syntax, as CSS checks it; one that is not is said once in the log. */
    private boolean isOf(PropertyRule rule, @Nullable String value) {
        if (value == null) return false;
        if (rule.syntax().equals("*")) return true;
        Map<String, Boolean> known = typedValues.computeIfAbsent(rule, r -> new HashMap<>());
        Boolean is = known.get(value);
        if (is == null) {
            // A function is worked out where it is used, a calc() among them
            is = value.indexOf('(') >= 0 || TypedValue.compute(rule.syntax(), value) != null;
            // A moving value is another each frame
            if (known.size() >= 256) known.clear();
            known.put(value, is);
            if (!is) {
                CrystalGuiCore.LOGGER.warn("{}: '{}' is no {}, so it is ignored", rule.name(), value, rule.syntax());
            }
        }
        return is;
    }

    /** A registered variable's value as it computes, to blend from or to: {@code rem} and {@code calc()} worked out. */
    private @Nullable String typed(PropertyRule rule, @Nullable String value) {
        if (value == null || VarText.mayReference(value)) return value;
        String computed = TypedValue.compute(rule.syntax(), ViewportValue.uses(value)
                ? ViewportValue.inPixels(value, viewportWidth, viewportHeight, rootFontSize) : value);
        return computed != null ? computed : value;
    }

    private final Map<PropertyRule, Map<String, Boolean>> typedValues = new HashMap<>();

    private StyleEnvironment definedIn(StyleEnvironment above, @Nullable ResolvedTheme own, boolean atTop,
                                       Match match, @Nullable Map<String, VarText> inline) {
        StyleEnvironment from = own == null ? above : entered.computeIfAbsent(own, k -> new IdentityHashMap<>(2))
                .computeIfAbsent(above, each -> each.enter(own));
        boolean starts = own != null || atTop;
        // This element's alone, so nothing would find it again.
        if (inline != null) return withInline(from, match, inline, starts, atTop);
        if (match.variables().isEmpty()) return from;
        return (starts ? startings : environments).computeIfAbsent(match, k -> new IdentityHashMap<>(2))
                .computeIfAbsent(from, each -> !starts ? each.with(match.variables())
                        // Below the top, a rule that chooses the element itself is nearer than its theme, whatever
                        // its sheet. At the top are the user-agent sheet's defaults, which any theme beats.
                        : each.atThemeRoot(match.variables(), atTop ? match.userAgent() : Collections.emptySet()));
    }

    private static StyleEnvironment withInline(StyleEnvironment from, Match match, Map<String, VarText> inline,
                                               boolean starts, boolean atTop) {
        Map<String, VarText> defined = new HashMap<>(match.variables());
        Set<String> userAgent = atTop ? new HashSet<>(match.userAgent()) : Collections.emptySet();
        for (Map.Entry<String, VarText> each : inline.entrySet()) {
            if (match.important().contains(each.getKey())) continue;
            defined.put(each.getKey(), each.getValue());
            if (atTop) userAgent.remove(each.getKey());
        }
        return starts ? from.atThemeRoot(defined, userAgent) : from.with(defined);
    }

    /**
     * Puts what {@code match} comes to on {@code element}, in place of what is there.
     *
     * <p><b>Twice, for an element that uses {@code em} and whose font size moved.</b> An {@code em} needs the
     * computed {@code font-size}, which is not known until the rules that might set it are applied; nor is the
     * winning declaration enough, as a widget's own size at INLINE or IMPORTANT beats every sheet. So it is resolved
     * against the size the element had, then against the settled one if that differs. Two at most: only a
     * {@code font-size} that is itself in {@code em} could differ a third time, and that might never settle.</p>
     */
    private void apply(Styleable element, Match match, StyleEnvironment environment) {
        GeneralGroup general = element.getStyle().getGeneralGroup();
        float fontSize = general.fontSize();
        Resolved resolved = towardSettled(element, match, environment,
                resolutionOf(match, environment, fontSize, element), fontSize);
        // `currentcolor` beside the `color` these rules set: resolved against it before either is put, or a transition
        // starts from the old colour's answer
        if (resolved.currentColor() != null) {
            Applied before = element.getStyle().applied;
            Integer coming = element.getStyle().colourComing(before == null ? Collections.emptyList() : before.put(),
                    resolved.slots());
            if (coming != null && coming != general.color()) {
                comingColourOf = element;
                comingColour = coming;
                resolved = towardSettled(element, match, environment,
                        resolutionOf(match, environment, fontSize, element), fontSize);
                comingColourOf = null;
            }
        }
        put(element, match, resolved);
        element.restyled();
        if (resolved.measured()) measured.add(element);
        if (resolved.siblings() >= 0) counting(element);
        // A list item counts itself
        if (!counts && element.getStyle().getComputed(StylePropertyRegistry.INLINE_DISPLAY) == InlineDisplay.LIST_ITEM) {
            counts = true;
        }
        if (!counts && resolved.highlights() != null) {
            counts = counts(resolved.highlights().get(GeneratedContent.BEFORE))
                    || counts(resolved.highlights().get(GeneratedContent.AFTER))
                    || counts(resolved.highlights().get("::scroll-marker"));
        }
        if (!resolved.fontRelative() && resolved.currentColor() == null) return;
        // The same twice-over for `currentcolor`, whose `color` these rules may have set
        float settled = general.fontSize();
        if (settled != fontSize || resolved.currentColor() != null && resolved.currentColor() != colours(element)) {
            put(element, match, towardSettled(element, match, environment,
                    resolutionOf(match, environment, settled, element), settled));
        }
    }

    /**
     * {@code shown}, with each property a transition runs measured against the font size being moved to and not the one
     * on screen: the web runs one transition to where an {@code em} ends up, however the font size gets there.
     */
    private Resolved towardSettled(Styleable element, Match match, StyleEnvironment environment, Resolved shown,
                                   float fontSize) {
        if (!transitionsDeclared || !shown.fontRelative()) return shown;
        float settled = element.getStyle().getSettled(StylePropertyRegistry.FONT_SIZE);
        if (settled == fontSize) return shown;
        List<StyleSlot<?>> ends = resolutionOf(match, environment, settled, element).slots();
        if (ends.size() != shown.slots().size()) return shown;
        List<StyleSlot<?>> slots = null;
        for (int i = 0; i < ends.size(); i++) {
            StyleProperty<?> property = shown.slots().get(i).property();
            if (property == StylePropertyRegistry.FONT_SIZE || ends.get(i).property() != property
                    || !AnimationEngine.transitions(element, property)) {
                continue;
            }
            if (slots == null) slots = new ArrayList<>(shown.slots());
            slots.set(i, ends.get(i));
        }
        if (slots == null) return shown;
        return new Resolved(shown.environment(), shown.fontBits(), true, slots, shown.highlights(), shown.container(),
                shown.measured(), shown.inheritedBits(), shown.inheritedWeight(), shown.currentColor(),
                shown.scrollButtons(), shown.siblings(), shown.fontUnits(), shown.parentUnits(), shown.ownLine(),
                shown.parentLine(), shown.flow(), shown.fromFont(), shown.ratio(), shown.rem());
    }

    private boolean counts;

    /** While one element is resolved again against the {@code color} it is about to have. */
    @Nullable
    private Styleable comingColourOf;
    private int comingColour;

    private static boolean counts(@Nullable HighlightStyle pseudo) {
        return pseudo != null && pseudo.get(StylePropertyRegistry.CONTENT, GeneratedContent.NONE).counts();
    }

    /** Whether any element has had a {@code counter()} or a quote word to write. */
    public boolean counts() {
        return counts;
    }

    private static void put(Styleable element, Match match, Resolved resolved) {
        ElementStyle style = element.getStyle();
        Applied before = style.applied;
        // RECORDED FIRST: this runs listeners, and whatever one of them asks for has to start from what is being put
        // here, not from what was.
        List<StyleSlot<?>> slots = resolved.slots();
        slots = keywordSized(element, match, resolved, slots);
        slots = systemFont(slots);
        style.applied = new Applied(match, resolved, slots);
        // IN ONE STEP: taking the old away first would leave a moment with neither, and a transition would start
        // from that.
        style.replaceApplied(before == null ? Collections.emptyList() : before.put(), slots);
        style.cascaded = true;
        if (generated(before == null ? null : before.resolved(), GeneratedContent.BEFORE, resolved)
                || generated(before == null ? null : before.resolved(), GeneratedContent.AFTER, resolved)
                || generated(before == null ? null : before.resolved(), GeneratedContent.MARKER, resolved)) {
            element.generatedContentChanged();
        }
        if (controls(element, before == null ? null : before.resolved(), resolved)) element.scrollControlsChanged();
        Map<String, HighlightStyle> painted = before == null ? null : before.resolved().highlights();
        if (painted != resolved.highlights() && !Objects.equals(painted, resolved.highlights())) element.highlightStylesChanged();
        if (before != null && before.resolved().environment() != resolved.environment()) element.variablesChanged();
    }

    /** {@code slots} with a system font's family chosen for the element, see {@link FontShorthand#systemFamily}. */
    @SuppressWarnings("unchecked")
    private static List<StyleSlot<?>> systemFont(List<StyleSlot<?>> slots) {
        for (int i = 0; i < slots.size(); i++) {
            StyleSlot<?> slot = slots.get(i);
            if (slot.property() != StylePropertyRegistry.FONT_FAMILY || slot.unset() || !(slot.value() instanceof List)) continue;
            List<String> written = (List<String>) slot.value(), chosen = FontShorthand.systemFamily(written);
            if (chosen == written) continue;
            List<StyleSlot<?>> out = new ArrayList<>(slots);
            out.set(i, ((StyleSlot<List<String>>) slot).withValue(chosen));
            return out;
        }
        return slots;
    }

    /** CSS's {@code medium}. */
    private static final float MEDIUM = 16f;

    /**
     * {@code slots} with a keyword's {@code font-size}, or one no rule gives, from Chromium's table for the family: of
     * 13px where it is {@code monospace} alone. A length or a percentage stays, and so does what inherits one.
     */
    private static List<StyleSlot<?>> keywordSized(Styleable element, Match match, Resolved resolved,
                                                   List<StyleSlot<?>> slots) {
        ElementStyle style = element.getStyle();
        Styleable above = valuesFrom(element);
        StyleSlot<?> size = winning(style, slots, StylePropertyRegistry.FONT_SIZE);
        boolean inherited = size == null || size.unset() || size.wide() == CssWide.INHERIT || size.wide() == CssWide.UNSET;
        float around = above == null ? MEDIUM : above.getStyle().getGeneralGroup().fontSize();
        float keyword = Float.NaN;
        if (inherited) {
            float of = above == null ? Float.NaN : above.getStyle().keywordSize;
            // One no rule matched, and the top of a document, give `medium` or nothing to take for a keyword
            if (Float.isNaN(of) && above == null || of == 0f) {
                of = MEDIUM;
            }
            if (around == of || around == FontSizeValue.monospace(of)) keyword = of;
        } else if (size.wide() == CssWide.INITIAL) {
            keyword = MEDIUM;
        } else {
            for (Matched each : match.declarations()) {
                if (each.slot().property() != StylePropertyRegistry.FONT_SIZE || each.slot().origin() != size.origin()
                        || each.slot().context() != size.context() || each.slot().sourceOrder() != size.sourceOrder()) {
                    continue;
                }
                keyword = each.value() != null
                        && valueIn(element, each.value(), resolved.environment()) instanceof FontSizeValue written
                        ? written.keyword() : each.keyword();
            }
        }
        style.keywordSize = keyword;
        if (Float.isNaN(keyword)) return slots;
        StyleSlot<?> family = winning(style, slots, StylePropertyRegistry.FONT_FAMILY);
        Object families = family != null && !family.unset() ? family.value()
                : above != null ? above.getStyle().getGeneralGroup().fontFamily() : null;
        boolean monospace = families instanceof List<?> named && named.size() == 1 && "monospace".equals(named.get(0));
        float pixels = monospace ? FontSizeValue.monospace(keyword) : keyword;
        if (pixels == (inherited ? around : (Float) size.value())) return slots;
        List<StyleSlot<?>> out = new ArrayList<>(slots);
        if (size != null) out.remove(size);
        out.add(size == null || size.unset()
                ? StyleSlot.of(StylePropertyRegistry.FONT_SIZE, StyleOrigin.DEFAULT, 0, 0, pixels)
                : sized(size, pixels));
        return out;
    }

    @SuppressWarnings("unchecked")
    private static <T> StyleSlot<T> sized(StyleSlot<T> place, Float pixels) {
        return place.withValue((T) pixels);
    }

    /** The cascade's winner for {@code property}: of {@code slots}, or what Java or an inline style set over them. */
    @Nullable
    private static <T> StyleSlot<?> winning(ElementStyle style, List<StyleSlot<?>> slots, StyleProperty<T> property) {
        StyleSlot<T> set = style.computeCandidateSlot(property, true);
        if (set != null && set.origin().compareTo(StyleOrigin.INLINE) >= 0) return set;
        StyleSlot<?> best = null;
        for (int i = 0; i < slots.size(); i++) {
            StyleSlot<?> slot = slots.get(i);
            if (slot.property() == property && (best == null || compare(slot, best) >= 0)) best = slot;
        }
        return best;
    }

    @SuppressWarnings("unchecked")
    private static <T> int compare(StyleSlot<T> one, StyleSlot<?> other) {
        return one.compareTo((StyleSlot<T>) other);
    }

    private static boolean controls(Styleable element, @Nullable Resolved before, Resolved now) {
        // Read alone: computed() here would build every element's whole style inside the style pass
        var group = element.getStyle().getComputed(StylePropertyRegistry.SCROLL_MARKER_GROUP);
        var target = element.getStyle().getComputed(StylePropertyRegistry.SCROLL_TARGET_GROUP);
        if (group != null && group.generates() || target != null && target != ScrollTargetGroup.NONE) return true;
        return before != null && before.scrollButtons() || now.scrollButtons() || element.hasScrollControls();
    }

    private static boolean scrollButtons(@Nullable Map<String, HighlightStyle> highlights) {
        if (highlights == null) return false;
        for (String name : highlights.keySet()) {
            if (name.startsWith("::scroll-button(")) return true;
        }
        return false;
    }

    /** The {@code ::before} or {@code ::after} written after {@code ::part()}, or null. */
    @Nullable
    private static String generatedAfterPart(Selector selector) {
        for (SimpleSelector each : selector.subject().after()) {
            if (each.kind() == SimpleSelector.Kind.HIGHLIGHT) return each.name();
        }
        return null;
    }

    /** Whether {@code pseudo}'s style differs between the two resolutions. */
    private static boolean generated(@Nullable Resolved was, String pseudo, Resolved now) {
        HighlightStyle old = was == null || was.highlights() == null ? null : was.highlights().get(pseudo);
        HighlightStyle next = now.highlights() == null ? null : now.highlights().get(pseudo);
        return !Objects.equals(old, next);
    }

    private Resolved resolutionOf(Match match, StyleEnvironment environment, float fontSize, Styleable element) {
        int fontBits = Float.floatToIntBits(fontSize);
        List<Resolved> made = resolutions.computeIfAbsent(match, k -> new ArrayList<>(1));
        for (int i = 0; i < made.size(); i++) {
            Resolved each = made.get(i);
            if ((each.environment() == environment || match.isReady())
                    && (!each.fontRelative() || each.fontBits() == fontBits)
                    && (each.fontUnits() == 0 || each.fontUnits() == FontUnits.of(element))
                    && (each.parentUnits() == 0 || each.parentUnits() == FontUnits.of(element.inheritsFrom()))
                    && (each.fromFont() == null || Float.floatToIntBits(each.ratio())
                    == Float.floatToIntBits(FontUnits.ratio(element, each.fromFont().metric())))
                    && (each.ownLine() == 0 || each.ownLine() == Float.floatToIntBits(lineOf(element, fontSize)))
                    && (each.parentLine() == 0 || each.parentLine() == Float.floatToIntBits(parentLineOf(element)))
                    && (each.inheritedBits() == 0 || each.inheritedBits() == Float.floatToIntBits(inheritedSize(element)))
                    && (each.inheritedWeight() == null || each.inheritedWeight().equals(inheritedWeight(element)))
                    && (each.flow() == null || each.flow().equals(flowOf(match, element, environment)))
                    && (each.currentColor() == null || each.currentColor() == colours(element))
                    && (each.container() == null || Arrays.equals(each.container(), containerSize(element)))
                    && (!each.measured() || each.rem() == remOf(element))
                    && (each.siblings() < 0 || each.siblings() == siblingsOf(element))) {
                return each;
            }
        }
        Resolved resolved = resolve(match, environment, fontSize, element);
        made.add(resolved);
        return resolved;
    }

    /** What {@code element}'s values come from: its parent, or nothing at the root and where a page inside an app starts. */
    @Nullable
    private static Styleable valuesFrom(Styleable element) {
        return element.getStyle().startsPage() ? null : element.inheritsFrom();
    }

    private static float startSize(Styleable element) {
        return element.getStyle().startsPage() ? MEDIUM : FontRelative.REFERENCE_FONT_SIZE;
    }

    /** The font size {@code element} inherits: what a {@code font-size} in {@code em} or {@code %} is of. */
    private float inheritedSize(Styleable element) {
        Styleable from = valuesFrom(element);
        return from == null ? startSize(element) : from.getStyle().getGeneralGroup().fontSize();
    }

    /** The height of {@code element}'s line in CSS pixels at {@code fontSize}: an {@code lh}. */
    private static float lineOf(Styleable element, float fontSize) {
        float height = element.getStyle().getGeneralGroup().lineHeight();
        return LineHeightValue.isNormal(height) ? fontSize * 1.2f : LineHeightValue.pixels(height, fontSize);
    }

    /** The line {@code element} inherits: an {@code lh} in {@code font-size} or {@code line-height} is of it. */
    private float parentLineOf(Styleable element) {
        Styleable from = valuesFrom(element);
        return from == null ? startSize(element) * 1.2f : lineOf(from, inheritedSize(element));
    }

    /** The font weight {@code element} inherits: what {@code bolder} and {@code lighter} are of. */
    private static FontWeight inheritedWeight(Styleable element) {
        Styleable from = valuesFrom(element);
        return from == null ? FontWeight.NORMAL : from.getStyle().getGeneralGroup().fontWeight();
    }

    /** The element's colour and the one it inherits: what {@code currentcolor} is, on any property and on {@code color}. */
    private long colours(Styleable element) {
        Styleable from = valuesFrom(element);
        int inherited = from == null ? StylePropertyRegistry.COLOR.initialValue : from.getStyle().getGeneralGroup().color();
        int own = element == comingColourOf ? comingColour : element.getStyle().getGeneralGroup().color();
        return (long) own << 32 | inherited & 0xFFFFFFFFL;
    }

    /** The content size container units are measured against for {@code element}, NaN before any layout. */
    private float[] containerSize(Styleable element) {
        Styleable container = element.containerAbove("");
        // With no container above, the document is one
        return container == null ? new float[] {viewportWidth, viewportHeight}
                : containers.computeIfAbsent(container, Styleable::contentSize);
    }

    /** What a function's {@code @container} asks, pointed at the element being resolved: one per engine, on its thread. */
    private final class ContainerAsk implements Conditions.Container {
        Styleable element;

        @Override
        public boolean holds(String condition) {
            return element != null && containerHolds(condition, element);
        }

        @Override
        public String attribute(String name) {
            return element == null ? null : element.attributeText(name);
        }

        @Override
        public String key() {
            if (element == null) return "";
            StringBuilder key = new StringBuilder();
            for (String name : Conditions.attributesRead()) {
                String value = element.attributeText(name);
                key.append(name).append('=').append(value == null ? "" : value).append(';');
            }
            for (Styleable at = element.containerAbove(""); at != null; at = at.containerAbove("")) {
                float[] size = containers.computeIfAbsent(at, Styleable::contentSize);
                key.append(size[0]).append('x').append(size[1]).append(',');
            }
            return key.toString();
        }
    }

    private final ContainerAsk containerAsk = new ContainerAsk();

    private Resolved resolve(Match match, StyleEnvironment environment, float fontSize, Styleable element) {
        containerAsk.element = element;
        try (Conditions.Scope ignored = Conditions.container(containerAsk)) {
            return resolveIn(match, environment, fontSize, element);
        } finally {
            containerAsk.element = null;
        }
    }

    private Resolved resolveIn(Match match, StyleEnvironment environment, float fontSize, Styleable element) {
        boolean fontRelative = false;
        int inheritedBits = 0;
        FontWeight inheritedWeight = null;
        Long currentColor = null;
        float[] container = null;
        boolean sized = false;
        long siblings = -1L;
        long fontUnits = 0L, parentUnits = 0L;
        int ownLine = 0, parentLine = 0;
        WritingFlow flow = null;
        FontSizeAdjust fromFont = null;
        float ratio = 0f;
        List<StyleSlot<?>> slots = match.ready();
        if (slots == null) {
            slots = new ArrayList<>(match.declarations().size());
            for (Matched each : match.declarations()) {
                if (each.logical()) {
                    if (flow == null) flow = flowOf(match, element, environment);
                    each = new Matched(turned(each.slot(), flow), each.value());
                }
                if (each.value() == null) {
                    slots.add(each.slot());
                    continue;
                }
                StyleValue<?> value = valueIn(element, each.value(), environment);
                // An if(media()) or a function that may ask is worked out again when the document's size changes
                if (each.value() instanceof DeferredValue<?> asking && asking.readsScreen()) {
                    sized = true;
                    // A function may ask @container: this value is worked out again when its container's size moves
                    if (container == null) container = containerSize(element);
                }
                if (value instanceof ViewportValue<?> viewport && viewport.ofSiblings()) {
                    sized |= viewport.ofScreen();
                    // A rule from a tree further out counts nothing of this one (Chromium's tree-scoped sibling-index)
                    long place = each.slot().context() > 0 ? 1L << 32 | 1L : siblingsOf(element);
                    // random() alone is seeded from the element itself, not from where it stands
                    if (!viewport.rawValue.contains("sibling-")) place = (long) System.identityHashCode(element) << 32;
                    siblings = place;
                    container = viewport.ofContainer() ? containerSize(element) : container;
                    value = viewport.at(viewportWidth, viewportHeight, remOf(element),
                            container == null || Float.isNaN(container[0]) ? viewportWidth : container[0],
                            container == null || Float.isNaN(container[1]) ? viewportHeight : container[1],
                            (int) (place >>> 32), (int) place);
                } else if (value instanceof ViewportValue<?> viewport) {
                    sized = true;
                    if (viewport.ofContainer()) {
                        container = containerSize(element);
                        value = viewport.at(viewportWidth, viewportHeight, remOf(element),
                                Float.isNaN(container[0]) ? viewportWidth : container[0],
                                Float.isNaN(container[1]) ? viewportHeight : container[1]);
                    } else {
                        value = viewport.at(viewportWidth, viewportHeight, remOf(element));
                    }
                }
                if (value != null && value.compute() instanceof FontSizeAdjust adjust && adjust.fromFont()) {
                    fontUnitsUsed = true;
                    fromFont = adjust;
                    ratio = FontUnits.ratio(element, adjust.metric());
                    // With no font to measure, the keyword stays
                    slots.add(measured(each.slot(), Float.isNaN(ratio) ? adjust : adjust.measured(ratio)));
                    continue;
                }
                fontRelative |= isFontRelative(value);
                boolean glyphs = isFontRelative(value) && FontUnits.ofGlyphs(value.rawValue);
                boolean lines = isFontRelative(value) && FontUnits.ofLines(value.rawValue);
                if (glyphs || lines) {
                    fontUnitsUsed = true;
                    boolean sizing = ofFontAround(each.slot().property());
                    long units = 0L;
                    float line = 0f;
                    // `ex` and `ch` are of the element's font, and in a `font-*` property of the one around it
                    if (glyphs && sizing) units = parentUnits = FontUnits.of(element.inheritsFrom());
                    else if (glyphs) units = fontUnits = FontUnits.of(element);
                    // `lh` is of the element's line, and in `font-size` and `line-height` of the one around it
                    if (lines) {
                        float height;
                        if (sizing || each.slot().property() == StylePropertyRegistry.LINE_HEIGHT) {
                            height = parentLineOf(element);
                            parentLine = Float.floatToIntBits(height);
                        } else {
                            height = lineOf(element, fontSize);
                            ownLine = Float.floatToIntBits(height);
                        }
                        line = height / (sizing ? inheritedSize(element) : fontSize);
                    }
                    String inEm = CssMath.fold(FontUnits.inEm(value.rawValue, units, line));
                    value = value instanceof FontRelativeValue<?> text ? text.written(inEm)
                            : each.slot().property().valueParser.parse(inEm);
                }
                float against = fontSize;
                // A `font-*` property is of the size around the element, not of its own, as `font-size` is
                if (ofFontAround(each.slot().property()) && isFontRelative(value)) {
                    against = inheritedSize(element);
                    inheritedBits = Float.floatToIntBits(against);
                }
                if (value instanceof FontWeightValue weight && weight.isRelative()) {
                    inheritedWeight = inheritedWeight(element);
                    slots.add(weighted(each.slot(), weight.against(inheritedWeight)));
                    continue;
                }
                if (value instanceof CurrentColorValue colour) {
                    currentColor = colours(element);
                    // On `color` itself it is the inherited one
                    Object made = colour.against(each.slot().property() == StylePropertyRegistry.COLOR
                            ? currentColor.intValue() : (int) (currentColor >>> 32), environment.darkScheme());
                    if (made != null) slots.add(coloured(each.slot(), made).exactly(exactCurrent(colour, made)));
                    continue;
                }
                StyleSlot<?> slot = fill(each.slot(), value, against);
                if (slot != null) slots.add(slot);
            }
        }
        Map<String, HighlightStyle> highlights = null;
        if (match.highlights() != null) {
            highlights = new HashMap<>();
            for (Map.Entry<String, Map<StyleProperty<?>, Matched>> named : match.highlights().entrySet()) {
                Map<StyleProperty<?>, Object> values = new HashMap<>();
                for (Matched each : named.getValue().values()) {
                    // NaN: an `em` in a highlight stays at its reference size, as it has no element of its own.
                    StyleValue<?> value = each.value() == null ? null : valueIn(element, each.value(), environment);
                    StyleSlot<?> slot = each.value() == null ? each.slot() : fill(each.slot(), value, Float.NaN);
                    // `currentcolor` there is the element's own colour
                    if (value instanceof CurrentColorValue colour) {
                        currentColor = colours(element);
                        Object made = colour.against((int) (currentColor >>> 32), environment.darkScheme());
                        slot = made == null ? null : coloured(each.slot(), made).exactly(exactCurrent(colour, made));
                    }
                    if (slot != null && !slot.unset()) values.put(slot.property(), slot.value());
                }
                highlights.put(named.getKey(), new HighlightStyle(values));
            }
        }
        return new Resolved(environment, Float.floatToIntBits(fontSize), fontRelative, slots, highlights, container, sized,
                inheritedBits, inheritedWeight, currentColor, scrollButtons(highlights), siblings, fontUnits, parentUnits,
                ownLine, parentLine, flow, fromFont, ratio, sized ? remOf(element) : 0f);
    }

    /**
     * The writing mode and direction {@code element}'s logical declarations are turned by: what its own declarations come
     * to, else what it inherits.
     */
    private static WritingFlow flowOf(Match match, Styleable element, StyleEnvironment environment) {
        Styleable from = valuesFrom(element);
        WritingMode mode = own(match, element, environment, LayoutProperties.WRITING_MODE);
        if (mode == null) {
            mode = from == null ? WritingMode.HORIZONTAL_TB : from.getStyle().computed().get(LayoutProperties.WRITING_MODE);
        }
        TaffyDirection direction = own(match, element, environment, LayoutProperties.DIRECTION);
        if (direction == null || direction == TaffyDirection.INHERIT) {
            direction = null;
            for (Styleable at = from; at != null && direction == null; at = valuesFrom(at)) {
                TaffyDirection said = at.getStyle().computed().get(LayoutProperties.DIRECTION);
                if (said != TaffyDirection.INHERIT) direction = said;
            }
        }
        boolean rtl = direction != null && direction.isRtl();
        return mode == WritingMode.HORIZONTAL_TB && !rtl ? WritingFlow.HORIZONTAL : new WritingFlow(mode, rtl);
    }

    /** What {@code element}'s own declarations of {@code property} come to; null where it says nothing. */
    @Nullable
    private static <T> T own(Match match, Styleable element, StyleEnvironment environment, StyleProperty<T> property) {
        StyleSlot<?> best = null;
        StyleValue<?> waiting = null;
        for (Matched each : match.declarations()) {
            if (each.slot().property() == property && (best == null || StyleSlot.compare(best, each.slot()) < 0)) {
                best = each.slot();
                waiting = each.value();
            }
        }
        List<StyleSlot<?>> held = element.getStyle().candidates.get(property);
        for (int i = 0; held != null && i < held.size(); i++) {
            StyleSlot<?> slot = held.get(i);
            // A style set in Java or in the element's own attribute is not among the matches
            if (slot.origin() == StyleOrigin.INLINE && (best == null || StyleSlot.compare(best, slot) < 0)) {
                best = slot;
                waiting = null;
            }
        }
        if (best == null) return null;
        if (waiting == null) return best.unset() ? null : property.type.cast(best.value());
        StyleValue<?> value = valueIn(element, waiting, environment);
        return value == null ? null : property.type.cast(value.compute());
    }

    /** {@code slot} on the property its logical name sets in {@code flow}. */
    private static <T> StyleSlot<T> turned(StyleSlot<T> slot, WritingFlow flow) {
        StyleProperty<T> property = flow.turn(slot.property());
        return property == slot.property() ? slot : new StyleSlot<>(property, slot.origin(), slot.context(),
                slot.specificity(), slot.proximity(), slot.sourceOrder(), slot.value(), slot.unset(), slot.wide(), slot.exact());
    }

    /** The list {@link #siblingsOf} last counted, and each element's place in it. */
    @Nullable
    private List<? extends Styleable> counted;
    private final Map<Styleable, Integer> places = new IdentityHashMap<>();

    /**
     * {@code element}'s place among the elements beside it, from 1, and how many there are, as one number: the place in
     * the high half. Siblings resolve one after another, so the list is counted once for them all, as Chromium's
     * {@code NthIndexCache} does.
     */
    private long siblingsOf(Styleable element) {
        List<? extends Styleable> siblings = element.siblings();
        if (siblings != counted) {
            counted = siblings;
            places.clear();
            for (int i = 0; i < siblings.size(); i++) places.put(siblings.get(i), i + 1);
        }
        Integer place = places.get(element);
        return (long) (place == null ? 1 : place) << 32 | siblings.size();
    }

    @SuppressWarnings("unchecked")
    private static StyleSlot<?> coloured(StyleSlot<?> place, Object value) {
        return ((StyleSlot<Object>) place).withValue(value);
    }

    @SuppressWarnings("unchecked")
    private static StyleSlot<?> weighted(StyleSlot<?> place, FontWeight weight) {
        return ((StyleSlot<FontWeight>) place).withValue(weight);
    }

    /** {@code value} with {@code environment}'s variables; null, and said why, when that comes to nothing. */
    @Nullable
    @SuppressWarnings("unchecked")
    private static <T> StyleSlot<T> measured(StyleSlot<T> place, FontSizeAdjust adjust) {
        return place.withValue((T) adjust);
    }

    private static boolean ofFontAround(StyleProperty<?> property) {
        return property.name.startsWith("font-");
    }

    private static StyleValue<?> valueIn(Styleable element, StyleValue<?> value, StyleEnvironment environment) {
        if (!(value instanceof DeferredValue<?> deferred)) return value;
        StyleValue<?> resolved = deferred.resolve(environment);
        // Away from any document there are no variables to miss
        if (resolved == null && environment.theme() != ResolvedTheme.NONE && !element.isTemplate()) deferred.reportInvalid(environment);
        return resolved;
    }

    /** {@code place} with {@code value} in it; {@code place} itself, unset, for none; null for one that is malformed. */
    @Nullable
    @SuppressWarnings("unchecked")
    private static <T> StyleSlot<T> fill(StyleSlot<T> place, @Nullable StyleValue<?> value, float fontSize) {
        if (value == null) return place;
        // THE ONE PLACE AN `em` BECOMES A NUMBER. A StyleValue is parsed once and shared by every element
        // its rule matches, so it cannot hold the answer -- this is the first point where a declaration
        // and an element are both in hand. @see FontRelative
        T computed = (T) (isFontRelative(value) && Float.isFinite(fontSize)
                ? ((FontRelative<?>) value).resolveAgainst(fontSize) : value.compute());
        return computed == null ? null : place.withValue(computed).exactly(exact(value));
    }

    /**
     * The fewest distinct matches a round must need before they are matched on workers: below it a task costs more
     * than the match. 0 matches every round on the frame thread ({@code -Dcrystalgui.style.parallelMin=0}).
     */
    private static int parallelMin = Integer.getInteger("crystalgui.style.parallelMin", 64);

    /** For a test that compares the two paths. */
    static void setParallelMin(int min) {
        parallelMin = min;
    }

    /**
     * Matches a large round's distinct elements across {@link CgJob#forEach}'s workers before the round restyles them,
     * Stylo's split: matching reads the sheets and the tree and writes nothing, applying writes the cascade and runs
     * listeners, so only the first leaves this thread. Each result is filed under its {@link SharingKey}, where the
     * round finds it.
     *
     * <p>The worker also parses what the match's values come to with the top element's variables. That is what nearly
     * every element has; one that does not parses its own.</p>
     *
     * <p>This thread works too and waits only for what a worker has taken, so a pool busy with other work delays
     * nothing.</p>
     */
    private void prematch(List<List<Styleable>> levels, Set<Styleable> matching) {
        LinkedHashMap<SharingKey, Styleable> distinct = new LinkedHashMap<>();
        List<ResolvedTheme> in = new ArrayList<>();
        boolean themed = anyThemeHasRules();
        for (List<Styleable> level : levels) {
            for (Styleable element : level) {
                // A widget in a shadow tree is matched by what its starting values are, not chosen yet here
                if (!matching.contains(element) || element.generatedFor() != null || inShadowTree(element)) continue;
                ResolvedTheme theme = themed ? themeAbove(element) : top.theme();
                if (distinct.putIfAbsent(sharingKey(element, theme), element) == null) in.add(theme);
            }
        }
        int count = distinct.size();
        if (count < parallelMin) return;
        long timed = CgTrace.stamp(UiTrace.FRAME);
        SharingKey[] keys = distinct.keySet().toArray(new SharingKey[0]);
        Styleable[] elements = distinct.values().toArray(new Styleable[0]);
        Match[] matches = new Match[count];
        StyleEnvironment usual = topEnvironment(levels);
        // ONE FOR EACH WORKER, as each keeps the positions it counts
        Queue<SelectorMatcher> matchers = new ConcurrentLinkedQueue<>();
        CgJob.forEach(count, i -> {
            SelectorMatcher idle = matchers.poll();
            SelectorMatcher own = idle == null ? new SelectorMatcher() : idle;
            Match made = match(elements[i], in.get(i), own);
            matchers.add(own);
            for (Matched each : made.declarations()) {
                if (each.value() instanceof DeferredValue<?> deferred) deferred.resolve(usual);
            }
            matches[i] = made;
        });
        for (int i = 0; i < count; i++) sharing.put(keys[i], matches[i]);
        prematched += count;
        CgTrace.zoneDone(UiTrace.FRAME, "style:prematch", timed);
    }

    private static boolean leftOut(Styleable element, Set<Styleable> matching, Set<Styleable> resolving) {
        if (!element.leavesOutStyle()) return false;
        matching.remove(element);
        resolving.remove(element);
        return true;
    }

    /** The environment of the element that {@code levels} inherits from, worked out now when it is one of them. */
    private StyleEnvironment topEnvironment(List<List<Styleable>> levels) {
        for (List<Styleable> level : levels) {
            if (level.isEmpty()) continue;
            Styleable first = level.get(0);
            while (first.inheritsFrom() != null) first = first.inheritsFrom();
            StyleEnvironment known = first.getStyle().resolvedEnvironment();
            if (known != null) return known;
            ResolvedTheme own = ownTheme(first);
            return environmentOf(top, own, true, matchOf(first, own == null ? top.theme() : own),
                    first.getStyle().inlineDefinitions());
        }
        return top;
    }

    /** Whether an element's theme can change what it matches. The shipped themes have no rules. */
    private boolean anyThemeHasRules() {
        if (hasRules(top.theme())) return true;
        for (Styleable element : themeStarts) {
            ResolvedTheme own = ownTheme(element);
            if (own != null && hasRules(own)) return true;
        }
        return false;
    }

    private static boolean hasRules(ResolvedTheme theme) {
        return theme.rules() != null || theme.schemeRules() != null;
    }

    /** The theme {@code element} will be in, before what is above it is restyled. */
    private ResolvedTheme themeAbove(Styleable element) {
        for (Styleable at = element; at != null; at = at.inheritsFrom()) {
            ResolvedTheme own = ownTheme(at);
            if (own != null) return own;
        }
        return top.theme();
    }

    /** Distinct matches made on workers this drain; their uses are counted as shared, so this is subtracted back. */
    private int prematched;

    /** What a drain spent matching and applying, for the split T5 is decided on. Per drain. */
    private long matchNanos;
    private long applyNanos;

    /** Elements this drain restyled without matching, and those only its themes' rules made it match. */
    private int resolvedAgain, matchedAgain;

    /**
     * Whether a drain shares one element's matched rules with another that would match identically, Servo's style
     * sharing. {@code -Dcrystalgui.style.share=false} matches every element.
     */
    private static boolean shareStyles = !"false".equals(System.getProperty("crystalgui.style.share"));

    /** For a test that compares the two. */
    static void setSharing(boolean share) {
        shareStyles = share;
    }

    /** The current drain round's matches by {@link SharingKey}; null outside a drain. */
    @Nullable
    private Map<SharingKey, Match> sharing;
    private int sharedHits;

    /** Matches on this thread, and keeps the positions it counts. */
    private SelectorMatcher matcher = new SelectorMatcher();

    /**
     * Whether anything changed since the matches and positions here were kept. A listener can change the tree in the
     * middle of a round, and an element matched after that must not take a match, or a position, from before it.
     */
    private boolean treeChanged;

    private void forgetMatches() {
        treeChanged = false;
        matcher = new SelectorMatcher();
        if (sharing == null) return;
        sharing.clear();
        chains.clear();
        chainIds.clear();
    }

    /**
     * Everything a match reads of an element. Combinators walk {@link Styleable#getParent()}, comparing each ancestor's
     * type, id, classes and state, and whatever else the sheets ask of it: its position, or a sibling before it
     * ({@link SharingTests}). So two elements whose ancestor chains agree on those, level by level, match the same rules
     * whoever their parents are. A {@code ::part} rule reads the host's chain, and a scoped sheet the distance to its
     * root. With {@code :host} or {@code ::slotted()} in any sheet, {@code through} has what those read too
     * ({@link #throughOf}). A theme is in it only for its rules, so elements in two themes that have none share. A
     * variable and an {@code em} are read later, when the match is resolved.
     */
    private record SharingKey(int chain, int hostChain, @Nullable List<Integer> proximities,
                              @Nullable List<Integer> through,
                              @Nullable StyleSheet themeRules, @Nullable StyleSheet schemeRules) {
    }

    /** One level of an ancestor chain: the element's own matched fields and answers, over its parent's chain. */
    private record ChainKey(int parent, String tag, String id, Set<String> classes, @Nullable String part, int state,
                            Set<String> customStates, @Nullable BitSet answers) {
    }

    /** Each element's chain this round, and the chains interned so far; null outside a drain. */
    @Nullable
    private Map<Styleable, Integer> chains;
    @Nullable
    private Map<ChainKey, Integer> chainIds;

    private static final PseudoClasses[] PSEUDO = PseudoClasses.values();

    private SharingKey sharingKey(Styleable element, ResolvedTheme theme) {
        Styleable host = element.shadowHost();
        List<Integer> proximities = null;
        for (Installed installed : sheets) {
            if (installed.root() == null) continue;
            if (proximities == null) proximities = new ArrayList<>();
            proximities.add(proximityOf(element, installed.root()));
            if (host != null) proximities.add(proximityOf(host, installed.root()));
        }
        return new SharingKey(chainOf(element), chainOf(host), proximities, throughOf(element), theme.rules(),
                theme.schemeRules());
    }

    /**
     * What {@code :host} and {@code ::slotted()} rules read of {@code element}: the host of its host, which a rule for
     * a part of its host can be below; which sheets are on its own shadow tree; and each slot it is in, with how far
     * that is from each scope. A slot's host is the parent of what it holds, so a chain already has it.
     */
    @Nullable
    private List<Integer> throughOf(Styleable element) {
        if (!asked().host() && !asked().slotted()) return null;
        List<Integer> through = new ArrayList<>();
        Styleable host = element.shadowHost();
        through.add(chainOf(host == null ? null : host.shadowHost()));
        StyleScope own = asked().host() ? element.ownShadow() : null;
        for (Installed installed : sheets) {
            if (installed.root() != null) through.add(own != null && installed.root().scopes(own) ? 1 : 0);
        }
        for (Styleable slot = element.slottedInto(); asked().slotted() && slot != null; slot = slot.slottedInto()) {
            through.add(chainOf(slot));
            for (Installed installed : sheets) {
                if (installed.root() != null) through.add(proximityOf(slot, installed.root()));
            }
        }
        return through;
    }

    /** {@code element}'s interned ancestor chain, 0 for none. */
    private int chainOf(@Nullable Styleable element) {
        if (element == null) return 0;
        Integer known = chains.get(element);
        if (known != null) return known;
        int state = 0;
        for (int asked = asked().sharing().states(); asked != 0; asked &= asked - 1) {
            PseudoClasses pseudo = PSEUDO[Integer.numberOfTrailingZeros(asked)];
            if (pseudo.applies(element)) state |= 1 << pseudo.ordinal();
        }
        ChainKey key = new ChainKey(chainOf(element.getParent()), element.tagName(), element.getId(),
                new HashSet<>(element.getClasses()), element.partName(), state, element.customStates(),
                asked().sharing().answers(matcher, element));
        Integer id = chainIds.get(key);
        if (id == null) {
            id = chainIds.size() + 1;
            chainIds.put(key, id);
        }
        chains.put(element, id);
        return id;
    }

    /** How a rule gets to the element it is for. */
    private enum Via {
        /** It chooses it, or its text. */
        ITSELF,
        /** {@code ::part()}, from its host. */
        PART,
        /** {@code ::slotted()}, from the slot it is in. */
        SLOT,
        /** {@code ::before} or {@code ::after}, to the box made for it. */
        GENERATED,
        /** {@code ::part(x)::before}, to the box made for a part. */
        GENERATED_PART,
        /** {@code ::slotted(x)::before}, to the box made for what is in a slot. */
        GENERATED_SLOT,
        /** {@code ::backdrop}, to the element behind a modal. */
        BACKDROP
    }

    private static final String BACKDROP = "::backdrop";

    /** Whether {@code element}'s part names include every one of {@code wanted}, as {@code ::part(a b)} asks. */
    private static boolean hasParts(Styleable element, String wanted) {
        String parts = element.partName();
        if (parts == null) return false;
        if (parts.equals(wanted)) return true;
        // No split: this is asked of every part against every ::part rule
        for (int from = 0; from < wanted.length(); ) {
            int to = wanted.indexOf(' ', from);
            if (to < 0) to = wanted.length();
            if (!hasWord(parts, wanted, from, to - from)) return false;
            from = to + 1;
        }
        return true;
    }

    /** Whether the whitespace-separated {@code words} hold the {@code length} characters of {@code wanted} at {@code from}. */
    private static boolean hasWord(String words, String wanted, int from, int length) {
        for (int at = 0; at + length <= words.length(); at++) {
            if ((at == 0 || Character.isWhitespace(words.charAt(at - 1)))
                    && (at + length == words.length() || Character.isWhitespace(words.charAt(at + length)))
                    && words.regionMatches(at, wanted, from, length)) return true;
        }
        return false;
    }

    /**
     * {@code element}'s rules against every sheet, in {@code theme}. Any thread, while nothing changes the tree.
     *
     * <p>A sheet's rules are only about the tree it is on: the one its root is in, and the document for one with none.
     * They get into another through {@code ::part()}, {@code :host} and {@code ::slotted()} alone. Each way has its
     * {@link StyleSlot#context}: the trees that can reach one element are always in this order, outermost first.</p>
     */
    private Match match(Styleable element, ResolvedTheme theme, SelectorMatcher matcher) {
        if (element.generatedFor() != null) return matchGenerated(element, element.generatedFor(), theme, matcher);
        MatchBuilder matched = new MatchBuilder();
        if (element.isTextNode()) return matched.build(theme);
        Styleable host = element.shadowHost();
        StyleScope own = element.ownShadow();
        List<Styleable> slots = Collections.emptyList();
        if (asked().slotted() && element.slottedInto() != null) {
            slots = new ArrayList<>();
            for (Styleable slot = element.slottedInto(); slot != null; slot = slot.slottedInto()) slots.add(slot);
        }

        for (int index = 0; index < sheets.size(); index++) {
            StyleScope root = sheets.get(index).root();
            StyleSheet sheet = sheets.get(index).sheet();
            if (sheet == ThemeSet.THEME) sheet = theme.rules();
            else if (sheet == ThemeSet.SCHEME) sheet = theme.schemeRules();
            if (sheet == null) continue;
            if (host != null) {
                // Its candidates come from the HOST's keys: `button::part(label)` is in the `button` bucket. A sheet
                // with no root gets to the parts of every host, in any tree: that is how the user-agent sheet does.
                int fromHost = root == null ? StyleSlot.UNSCOPED : proximityOf(host, root);
                if (fromHost >= 0) {
                    collect(matched, matcher, sheet.candidatesFor(host), Via.PART, host, false, element, sheet, index,
                            fromHost, 1);
                }
                if (root != null && !sheet.hostRules().isEmpty() && root.scopes(host.ownShadow())) {
                    collect(matched, matcher, sheet.hostRules(), Via.PART, host, true, element, sheet, index, 0, 0);
                }
            }
            // ENCAPSULATION: a rule of a sheet with no root does not choose what is in a shadow tree.
            int proximity = root != null ? proximityOf(element, root)
                    : host == null || element.takesOuterRules() ? StyleSlot.UNSCOPED : -1;
            if (proximity >= 0) {
                collect(matched, matcher, sheet.candidatesFor(element), Via.ITSELF, element, false, element, sheet,
                        index, proximity, 0);
            } else if (root == null && sheet.getOrigin() == StyleOrigin.USER_AGENT && inShadowTree(element)) {
                collect(matched, matcher, naming(sheet.candidatesFor(element), element), Via.ITSELF, element, false,
                        element, sheet, index, StyleSlot.UNSCOPED, 0);
            }
            if (root == null) continue;
            for (int i = 0; i < slots.size() && sheet.invalidation().readsSlotted(); i++) {
                int fromSlot = proximityOf(slots.get(i), root);
                if (fromSlot >= 0) {
                    collect(matched, matcher, sheet.slottedCandidatesFor(element), Via.SLOT, slots.get(i), false,
                            element, sheet, index, fromSlot, -1 - i);
                }
            }
            if (own != null && !sheet.hostRules().isEmpty() && root.scopes(own)) {
                collect(matched, matcher, sheet.hostRules(), Via.ITSELF, element, true, element, sheet, index, 0,
                        -1 - slots.size());
            }
        }
        Styleable behind = element.backdropOf();
        if (behind != null) {
            for (int index = 0; index < sheets.size(); index++) {
                StyleScope root = sheets.get(index).root();
                StyleSheet sheet = sheets.get(index).sheet();
                if (sheet == ThemeSet.THEME) sheet = theme.rules();
                else if (sheet == ThemeSet.SCHEME) sheet = theme.schemeRules();
                if (sheet == null) continue;
                int proximity = root != null ? proximityOf(behind, root)
                        : behind.shadowHost() == null ? StyleSlot.UNSCOPED : -1;
                if (proximity >= 0) {
                    collect(matched, matcher, sheet.candidatesFor(behind), Via.BACKDROP, behind, false, element,
                            sheet, index, proximity, 0);
                }
            }
        }
        return matched.build(theme);
    }

    /** Whether {@code element} is in a shadow tree the built-in styles reach only by its type. */
    private boolean inShadowTree(Styleable element) {
        return builtInStyles && element.shadowHost() != null && !element.takesOuterRules();
    }

    /** Those of {@code rules} that name {@code element}'s type: all that reach it in a shadow tree. */
    private static List<StyleRule> naming(List<StyleRule> rules, Styleable element) {
        List<StyleRule> named = null;
        for (StyleRule rule : rules) {
            for (SimpleSelector simple : rule.selector().subject().simple()) {
                if (simple.kind() == SimpleSelector.Kind.TYPE && element.matchesType(simple.name())) {
                    if (named == null) named = new ArrayList<>();
                    named.add(rule);
                    break;
                }
            }
        }
        return named == null ? Collections.emptyList() : named;
    }

    /** A generated box's rules: those written for the pseudo-element on {@code origin}, and nothing else. */
    private Match matchGenerated(Styleable element, Styleable origin, ResolvedTheme theme, SelectorMatcher matcher) {
        MatchBuilder matched = new MatchBuilder();
        Styleable host = origin.shadowHost();
        for (int index = 0; index < sheets.size(); index++) {
            StyleScope root = sheets.get(index).root();
            StyleSheet sheet = sheets.get(index).sheet();
            if (sheet == ThemeSet.THEME) sheet = theme.rules();
            else if (sheet == ThemeSet.SCHEME) sheet = theme.schemeRules();
            if (sheet == null) continue;
            if (host != null) {
                int fromHost = root == null ? StyleSlot.UNSCOPED : proximityOf(host, root);
                if (fromHost >= 0) {
                    collect(matched, matcher, sheet.candidatesFor(host), Via.GENERATED_PART, host, false, element,
                            sheet, index, fromHost, 1);
                }
            }
            int proximity = root != null ? proximityOf(origin, root) : host == null ? StyleSlot.UNSCOPED : -1;
            if (proximity >= 0) {
                collect(matched, matcher, sheet.candidatesFor(origin), Via.GENERATED, origin, false, element, sheet,
                        index, proximity, 0);
            }
            if (root == null || !sheet.invalidation().readsSlotted()) continue;
            int depth = 0;
            for (Styleable slot = origin.slottedInto(); slot != null; slot = slot.slottedInto(), depth++) {
                int fromSlot = proximityOf(slot, root);
                if (fromSlot >= 0) {
                    collect(matched, matcher, sheet.slottedCandidatesFor(origin), Via.GENERATED_SLOT, slot, false,
                            element, sheet, index, fromSlot, -1 - depth);
                }
            }
        }
        return matched.build(theme);
    }

    /**
     * Adds those of {@code rules} that get to {@code element} from {@code from}: itself, its host or a slot.
     *
     * @param asHost whether {@code from} is a host, as its own shadow tree sees it
     */
    private void collect(MatchBuilder into, SelectorMatcher matcher, List<StyleRule> rules, Via via, Styleable from,
                         boolean asHost, Styleable element, StyleSheet sheet, int index, int proximity, int context) {
        for (int i = 0; i < rules.size(); i++) {
            StyleRule rule = rules.get(i);
            Selector selector = rule.selector();
            SimpleSelector pseudo = selector.pseudoElement();
            if (rule.media() != null && !conditionsHold(rule.media(), element)) continue;
            boolean gets = switch (via) {
                // A state after the pseudo-element is the generated element's, and is not its owner's to hold
                case ITSELF -> pseudo == null
                        || pseudo.kind() == SimpleSelector.Kind.HIGHLIGHT && !pseudo.name().equals(BACKDROP)
                        && selector.subject().after().isEmpty();
                // What follows `::part()` is about the part, and not its host
                case PART -> pseudo != null && pseudo.kind() == SimpleSelector.Kind.PART
                        && hasParts(element, pseudo.name()) && matcher.matchesAfterPart(selector, element);
                case BACKDROP -> pseudo != null && pseudo.name().equals(BACKDROP);
                case SLOT -> matcher.matchesSlotted(selector, element);
                case GENERATED_SLOT -> pseudo != null && pseudo.kind() == SimpleSelector.Kind.SLOTTED
                        && matcher.matchesSlotted(selector, element.generatedFor())
                        && element.generatedName().equals(generatedAfterPart(selector));
                case GENERATED -> pseudo != null && pseudo.kind() == SimpleSelector.Kind.HIGHLIGHT
                        && element.isPseudo(pseudo.name()) && matcher.matchesAfterPart(selector, element);
                case GENERATED_PART -> pseudo != null && pseudo.kind() == SimpleSelector.Kind.PART
                        && hasParts(element.generatedFor(), pseudo.name())
                        && matcher.matchesAfterPart(selector, element.generatedFor())
                        && element.generatedName().equals(generatedAfterPart(selector));
            };
            if (!gets) continue;
            int near = proximity;
            if (rule.scope() != null) {
                SelectorMatcher.Root implicit = implicitRoot(from, asHost, sheets.get(index).root());
                near = matcher.distance(rule.scope(), selector, from, asHost, outsideOf(implicit), implicit);
                if (near < 0) continue;
            } else if (selector.namesScope()) {
                SelectorMatcher.Root had = matcher.setScope(
                        outsideOf(implicitRoot(from, asHost, sheets.get(index).root())));
                boolean chosen = asHost ? matcher.matchesHost(selector, from) : matcher.matchesOriginating(selector, from);
                matcher.setScope(had);
                if (!chosen) continue;
            } else if (!(asHost ? matcher.matchesHost(selector, from) : matcher.matchesOriginating(selector, from))) {
                continue;
            }
            int ranked = context * LAYER_SPAN
                    + (rule.layer() == null ? 0 : asked().layers().getOrDefault(rule.layer(), 0));
            // ::highlight() is paint over the element's text, and no part of its own cascade; `::part(x)::before` is the
            // part's, and `::slotted(x)::before` the slotted element's
            String painted = via == Via.ITSELF && pseudo != null ? pseudo.name()
                    : via == Via.PART || via == Via.SLOT ? generatedAfterPart(selector) : null;
            if (painted != null) into.addHighlight(painted, rule, sheet, index, near, ranked, element.generatesBoxes());
            else into.add(rule, sheet, index, near, ranked);
        }
    }

    private float viewportWidth, viewportHeight;
    /** Whose values were resolved against that size or the root's font size: all a change of either resolves again. */
    private final Set<Styleable> measured = Collections.newSetFromMap(new IdentityHashMap<>());
    /**
     * Elements with a value that counts their siblings, by the parent whose children they are: resolved again when that
     * parent's children change, so a move reaches one list, not every counting element.
     */
    private final Map<Object, Set<Styleable>> countingBelow = new IdentityHashMap<>();
    /** The parent each counting element was filed under, which may have moved by the time it is detached. */
    private final Map<Styleable, Object> countedUnder = new IdentityHashMap<>();

    private void counting(Styleable element) {
        Object parent = element.getParent();
        Object was = countedUnder.put(element, parent);
        if (was == parent) return;
        if (was != null) unfile(element, was);
        countingBelow.computeIfAbsent(parent, k -> Collections.newSetFromMap(new IdentityHashMap<>())).add(element);
    }

    private void uncounting(Styleable element) {
        Object was = countedUnder.remove(element);
        if (was != null) unfile(element, was);
    }

    private void unfile(Styleable element, Object parent) {
        Set<Styleable> below = countingBelow.get(parent);
        if (below == null) return;
        below.remove(element);
        if (below.isEmpty()) countingBelow.remove(parent);
    }
    /** The font size of the document's root. */
    private float rootFontSize = FontRelative.REFERENCE_FONT_SIZE;

    /** What a {@code rem} is to {@code element}: the font size of its page's {@code html}, or of the document's root. */
    private float remOf(Styleable element) {
        // On the root itself it is the initial size, or `font-size: 2rem` there would never settle
        for (Styleable at = element; at != null; at = at.inheritsFrom()) {
            if (at.getStyle().startsPage()) return at == element ? MEDIUM : at.getStyle().getGeneralGroup().fontSize();
        }
        return element.getParent() == null ? FontRelative.REFERENCE_FONT_SIZE : rootFontSize;
    }

    /** Each {@code @media} condition asked since the size last changed, and its answer. */
    private final Map<String, Boolean> media = new ConcurrentHashMap<>();

    /**
     * The size {@code @media} is answered against: the document's in device pixels, given before its style pass, and
     * read in CSS pixels by the zoom. A change that moves an answer re-matches everything; one that moves none costs a
     * few comparisons.
     */
    public void viewport(float deviceWidth, float deviceHeight) {
        float width = deviceWidth / (deviceScale * pageZoom), height = deviceHeight / (deviceScale * pageZoom);
        if (width == viewportWidth && height == viewportHeight) return;
        viewportWidth = width;
        viewportHeight = height;
        Set<String> moved = reaskMedia();
        if (!moved.isEmpty()) markUnder(moved);
        remeasure();
    }

    /**
     * Marks what the rules under {@code conditions} could choose, as an answer to one changes. Not the whole window: a
     * resize across a breakpoint is a frame of a drag, and matching everything again was that frame's hitch.
     */
    private void markUnder(Set<String> conditions) {
        Map<StyleSheet, Optional<Predicate<Styleable>>> reached = new IdentityHashMap<>();
        boolean themed = anyThemeHasRules();
        treeChanged = true;
        for (Styleable element : elements.get()) {
            ResolvedTheme theme = themed ? themeAbove(element) : top.theme();
            for (Installed entry : sheets) {
                StyleSheet sheet = entry.sheet();
                if (sheet == ThemeSet.THEME) sheet = theme.rules();
                else if (sheet == ThemeSet.SCHEME) sheet = theme.schemeRules();
                if (sheet == null) continue;
                Predicate<Styleable> under = reached.computeIfAbsent(sheet,
                        each -> Optional.ofNullable(each.underMedia(conditions))).orElse(null);
                if (under != null && under.test(element)) {
                    markDirty(element);
                    break;
                }
            }
        }
    }

    /** Resolves again what was measured against the document, with nothing re-matched. */
    /** The root's font size is {@code size}, restyled or animated: what is measured in {@code rem} is worked out again. */
    public void rootFontSized(float size) {
        if (size == rootFontSize) return;
        rootFontSize = size;
        remeasure();
    }

    private void remeasure() {
        animationEngine.remeasured();
        if (measured.isEmpty()) return;
        resolutions.clear();
        for (Styleable element : measured) markUnresolved(element);
    }

    /** Answers every {@code @media} condition asked so far again; those whose answer changed. */
    private Set<String> reaskMedia() {
        Set<String> moved = new HashSet<>();
        MediaQuery.Screen screen = screen();
        for (Map.Entry<String, Boolean> each : media.entrySet()) {
            boolean now = MediaQuery.holds(each.getKey(), screen);
            if (now != each.getValue()) moved.add(each.getKey());
            each.setValue(now);
        }
        return moved;
    }

    private MediaQuery.Screen screen() {
        float scale = deviceScale * pageZoom;
        boolean dark = !top.theme().isLight();
        MediaQuery.Screen last = screen;
        // The same one while nothing of it changes: asked in every style pass
        if (last == null || last.width() != viewportWidth || last.height() != viewportHeight || last.resolution() != scale
                || last.dark() != dark) {
            screen = last = new MediaQuery.Screen(viewportWidth, viewportHeight, scale, dark);
        }
        return last;
    }

    @Nullable
    private MediaQuery.Screen screen;

    /** Each container a rule has asked about, and the width and height it was last given. */
    private final Map<Styleable, float[]> containers = new IdentityHashMap<>();

    /** A rule's conditions, one a line: the screen's, or a container's above {@code element}. */
    private boolean conditionsHold(String conditions, Styleable element) {
        if (conditions.contains(CssSyntax.STARTING)) {
            if (!matchingStart) return false;
            StringJoiner rest = new StringJoiner("\n");
            for (String line : conditions.split("\n")) {
                if (!line.equals(CssSyntax.STARTING)) rest.add(line);
            }
            return rest.length() == 0 || conditionsHold(rest.toString(), element);
        }
        if (!conditions.contains(CssSyntax.CONTAINER) && !conditions.contains(CssSyntax.NAVIGATION)) {
            return mediaHolds(conditions);
        }
        for (String line : conditions.split("\n")) {
            boolean holds = line.startsWith(CssSyntax.NAVIGATION)
                    ? navigationHolds(line.substring(CssSyntax.NAVIGATION.length()))
                    : !line.startsWith(CssSyntax.CONTAINER) ? mediaHolds(line)
                    : containerHolds(line.substring(CssSyntax.CONTAINER.length()).trim(), element);
            if (!holds) return false;
        }
        return true;
    }

    // Threads: the state is given on the document's thread before its style pass; answers are asked from workers too
    private volatile NavigationState navigation = NavigationState.NONE;
    private final Map<String, Boolean> navigationAnswers = new ConcurrentHashMap<>();

    /** What {@code @navigation} is answered against now. */
    public NavigationState navigation() {
        return navigation;
    }

    /** The committed state a navigation under way settles into once its style pass has run, or null. */
    private NavigationState settling;

    /**
     * Where the document's navigator is, which {@code @navigation} is answered against: given when it moves. A
     * navigation is given while under way ({@code from} and {@code to}, not yet committed): it holds for the next
     * style pass, and the state it settles into is given after that, so a rule for the page arriving can start a
     * transition the committed one ends. A change that moves an answer re-matches everything.
     */
    public void navigation(NavigationState state) {
        if (state.equals(navigation)) return;
        settling = state.to() != null && !state.committed()
                ? new NavigationState(state.to(), null, null, null, true, state.preview()) : null;
        navigation = state;
        boolean moved = false;
        for (Map.Entry<String, Boolean> each : navigationAnswers.entrySet()) {
            boolean now = NavigationQuery.holds(each.getKey(), state);
            moved |= now != each.getValue();
            each.setValue(now);
        }
        if (moved) {
            treeChanged = true;
            markAllDirty();
        }
    }

    private boolean navigationHolds(String query) {
        return navigationAnswers.computeIfAbsent(query, k -> NavigationQuery.holds(k, navigation));
    }

    /** {@code [<name>] <query>} against the nearest container above, by the size it was last laid out at. */
    private boolean containerHolds(String condition, Styleable element) {
        if (condition.contains("scroll-state(")) return scrollStateHolds(condition, element);
        int open = condition.indexOf('(');
        if (open < 0) return false;
        String name = condition.substring(0, open).trim(), query = condition.substring(open);
        if (name.equalsIgnoreCase("not")) {
            name = "";
            query = condition;
        }
        Styleable container = element.containerAbove(name);
        if (container == null) return false;
        float[] size = containers.computeIfAbsent(container, Styleable::contentSize);
        return !Float.isNaN(size[0]) && MediaQuery.holds(query,
                new MediaQuery.Screen(size[0], size[1], deviceScale * pageZoom, !top.theme().isLight()));
    }

    /** Each scroll-state container a rule has asked about, and its answers as they were. */
    private final Map<Styleable, Long> scrollContainers = new IdentityHashMap<>();

    /** {@code [<name>] [not] scroll-state(feature: value) [and|or ...]} against the nearest scroll-state container above. */
    private boolean scrollStateHolds(String condition, Styleable element) {
        List<String> words = CssParsingUtil.splitTopLevelSpaces(condition.trim());
        String name = "";
        int at = 0;
        if (!words.isEmpty() && !words.get(0).startsWith("scroll-state(") && !words.get(0).equalsIgnoreCase("not")) {
            name = words.get(0);
            at = 1;
        }
        Styleable container = element.scrollStateContainerAbove(name);
        if (container == null) return false;
        scrollContainers.computeIfAbsent(container, Styleable::scrollStateSignature);
        boolean negate = false;
        if (at < words.size() && words.get(at).equalsIgnoreCase("not")) {
            negate = true;
            at++;
        }
        Boolean answer = null;
        String joiner = null;
        for (boolean expected = true; at < words.size(); at++, expected = !expected) {
            String word = words.get(at);
            if (!expected) {
                String lower = word.toLowerCase(Locale.ROOT);
                if (!lower.equals("and") && !lower.equals("or") || joiner != null && !joiner.equals(lower)) return false;
                joiner = lower;
                continue;
            }
            if (!word.startsWith("scroll-state(") || !word.endsWith(")")) return false;
            String inside = word.substring("scroll-state(".length(), word.length() - 1);
            int colon = inside.indexOf(':');
            boolean next = colon > 0 && container.scrollStateHolds(inside.substring(0, colon), inside.substring(colon + 1));
            answer = answer == null ? next : "or".equals(joiner) ? Boolean.valueOf(answer | next) : Boolean.valueOf(answer & next);
        }
        return answer != null && negate != answer;
    }

    /**
     * After a layout: whether a container a rule asked about has another size, its contents marked to be matched again.
     * The document then restyles and lays out once more.
     */
    public boolean containersResized() {
        // Asked every frame, and an iterator over nothing is still made
        if (containers.isEmpty() && scrollContainers.isEmpty()) return false;
        boolean moved = false;
        for (Iterator<Map.Entry<Styleable, float[]>> each = containers.entrySet().iterator(); each.hasNext(); ) {
            Map.Entry<Styleable, float[]> entry = each.next();
            float[] now = entry.getKey().contentSize();
            if (Arrays.equals(now, entry.getValue())) continue;
            entry.setValue(now);
            if (entry.getKey().markContents(this)) moved = true;
            else each.remove();
        }
        // A scroll-state container whose answers moved: what is inside it is matched again
        for (Iterator<Map.Entry<Styleable, Long>> each = scrollContainers.entrySet().iterator(); each.hasNext(); ) {
            Map.Entry<Styleable, Long> entry = each.next();
            long now = entry.getKey().scrollStateSignature();
            if (now == entry.getValue()) continue;
            entry.setValue(now);
            if (entry.getKey().markContents(this)) moved = true;
            else each.remove();
        }
        return moved;
    }

    // Asked from workers too
    private boolean mediaHolds(String condition) {
        return media.computeIfAbsent(condition, k -> MediaQuery.holds(k, screen()));
    }

    /** Layers are this many apart inside one tree's context: more than any document names. */
    private static final int LAYER_SPAN = 4096;

    /**
     * Each {@code @layer}'s rank across the sheets, below 0: a later one over an earlier, and a layer's own rules over
     * those of the layers inside it. A rule in no layer is 0, over them all. Reversed by {@code !important}, with the
     * context it is added to.
     */
    private Map<String, Integer> layerRanks() {
        Map<String, Map<String, ?>> tree = new LinkedHashMap<>();
        for (int i = 0; i < reachingSheets(); i++) {
            for (String name : reachingSheet(i).layers()) {
                Map<String, Map<String, ?>> at = tree;
                for (String part : name.split("\\.")) {
                    @SuppressWarnings("unchecked")
                    Map<String, Map<String, ?>> under = (Map<String, Map<String, ?>>) at.computeIfAbsent(part,
                            k -> new LinkedHashMap<String, Map<String, ?>>());
                    at = under;
                }
            }
        }
        if (tree.isEmpty()) return Map.of();
        List<String> lowestFirst = new ArrayList<>();
        flatten(tree, "", lowestFirst);
        Map<String, Integer> ranks = new HashMap<>();
        for (int i = 0; i < lowestFirst.size(); i++) ranks.put(lowestFirst.get(i), i - lowestFirst.size());
        return ranks;
    }

    @SuppressWarnings("unchecked")
    private static void flatten(Map<String, Map<String, ?>> tree, String prefix, List<String> out) {
        tree.forEach((name, under) -> {
            flatten((Map<String, Map<String, ?>>) under, prefix + name + ".", out);
            out.add(prefix + name);
        });
    }

    /** The root of an {@code @scope} with no start, for {@code from}: what its sheet is installed for, {@code root}. */
    private static SelectorMatcher.Root implicitRoot(Styleable from, boolean asHost, @Nullable StyleScope root) {
        if (root == null) return SelectorMatcher.Root.TOP;
        if (asHost) return new SelectorMatcher.Root(from, true);
        for (StyleScope at = from; at != null; at = at.styleScopeParent()) {
            if (!root.scopes(at)) continue;
            // A shadow root is no element: its host stands for it
            return at instanceof Styleable element ? new SelectorMatcher.Root(element, false)
                    : new SelectorMatcher.Root(from.shadowHost(), true);
        }
        return SelectorMatcher.Root.NONE;
    }

    /** What {@code :scope} is outside {@code @scope}: the same, but nothing for a sheet on a shadow tree. */
    private static SelectorMatcher.Root outsideOf(SelectorMatcher.Root implicit) {
        return implicit.host() ? SelectorMatcher.Root.NONE : implicit;
    }

    /**
     * Where a declaration stands among the others of its origin, specificity and scope: its sheet's place among the
     * installed ones packed above its rule's, as every sheet numbers its own rules from 0. So a later sheet wins,
     * however few rules it has.
     */
    private static long orderOf(StyleRule rule, int sheetIndex, int declaration) {
        return (long) sheetIndex * SHEET_ORDER_STRIDE + (long) rule.sourceOrder() * DECLARATION_ORDER_MULTIPLIER
                + declaration;
    }

    /**
     * The sheet's own origin, so a user-agent rule never outranks an author's; {@code !important} goes to IMPORTANT
     * whatever its sheet, which is why the user-agent sheet must not use it.
     */
    private static StyleOrigin originOf(StyleSheet sheet, boolean important) {
        return important ? StyleOrigin.IMPORTANT : sheet.getOrigin();
    }

    /** Where its tree puts a declaration. {@code !important} turns the order of the trees around. */
    private static int contextOf(int context, boolean important) {
        return important ? -context : context;
    }

    /** Collects the rules one element matches. */
    private static final class MatchBuilder {
        private final List<Matched> declarations = new ArrayList<>();
        private boolean allReady = true;
        /** name → property → the winner, chosen beside the element's own rules so the two agree on what matched. */
        @Nullable
        private Map<String, Map<StyleProperty<?>, Matched>> highlights;
        /** Each variable's winner and, in a slot of no property, its place in the cascade. Null until there is one. */
        @Nullable
        private Map<String, VarText> variables;
        @Nullable
        private Map<String, StyleSlot<Object>> variablePlaces;

        void add(StyleRule rule, StyleSheet sheet, int sheetIndex, int proximity, int context) {
            int specificity = rule.selector().specificity();
            List<StyleRule.Declaration> declared = rule.declarations();
            for (int i = 0; i < declared.size(); i++) {
                Matched matched = matched(rule, declared.get(i), sheet, context, specificity, proximity,
                        orderOf(rule, sheetIndex, i));
                if (matched == null) continue;
                float keyword = declared.get(i).value() instanceof FontSizeValue written ? written.keyword() : Float.NaN;
                if (declared.get(i).logical() || !Float.isNaN(keyword)) {
                    matched = new Matched(matched.slot(), matched.value(), declared.get(i).logical(), keyword);
                }
                declarations.add(matched);
                allReady &= matched.value() == null && !matched.logical();
            }
            List<StyleRule.Variable> defined = rule.variables();
            for (int i = 0; i < defined.size(); i++) {
                StyleRule.Variable variable = defined.get(i);
                if (variables == null) {
                    variables = new HashMap<>();
                    variablePlaces = new HashMap<>();
                }
                StyleSlot<Object> place = StyleSlot.unset(null, originOf(sheet, variable.important()),
                        contextOf(context, variable.important()), specificity,
                        proximity, orderOf(rule, sheetIndex, i));
                StyleSlot<Object> had = variablePlaces.get(variable.name());
                if (had != null && StyleSlot.compare(had, place) >= 0) continue;
                variablePlaces.put(variable.name(), place);
                variables.put(variable.name(), variable.value());
            }
        }

        /**
         * Folds one matched {@code ::highlight(name)} rule into the per-name winners.
         *
         * <p>Resolves by ordinary {@link StyleSlot#compare} rather than by a bespoke rule, so a highlight
         * obeys origin, specificity and source order exactly as any other declaration does — a theme can
         * override the user-agent sheet's {@code ::highlight()} colours the same way it overrides anything
         * else.</p>
         *
         * <p><b>Declarations outside the allowed set are dropped with a warning.</b> CSS restricts highlight
         * pseudo-elements to properties that cannot affect layout, and the restriction is the feature: a
         * {@code font-size} here would reflow the text as you typed in a search box. Silently ignoring it
         * would leave an author with a rule that looks right and does nothing.</p>
         */
        void addHighlight(String name, StyleRule rule, StyleSheet sheet, int sheetIndex, int proximity, int context,
                          boolean boxed) {
            // An element that draws its own content, such as text, has no marker for the rule to style
            if (!boxed && name.equals(GeneratedContent.MARKER)) return;
            int specificity = rule.selector().specificity();
            List<StyleRule.Declaration> declared = rule.declarations();
            for (int i = 0; i < declared.size(); i++) {
                StyleRule.Declaration declaration = declared.get(i);
                boolean content = name.startsWith("::") && HighlightStyle.GENERATED.contains(declaration.property());
                // A carousel control is an element with a cascade of its own; its owner needs only its content
                if (!content && name.startsWith("::scroll-")) continue;
                // Nor is a property refused that a generated element takes in its own cascade
                if (boxed && name.startsWith("::") && !HighlightStyle.ALLOWED.contains(declaration.property())
                        && !content) continue;
                if (!content && !HighlightStyle.ALLOWED.contains(declaration.property())) {
                    if (declaration.value().reportOnce()) refuseInHighlight(name, rule, declaration.property());
                    continue;
                }
                Matched matched = matched(rule, declaration, sheet, context, specificity, proximity,
                        orderOf(rule, sheetIndex, i));
                if (matched == null) continue;
                if (name.startsWith("::scroll-button(")) {
                    for (String button : scrollButtonsNamed(name)) win(button, declaration.property(), matched);
                } else {
                    win(name, declaration.property(), matched);
                }
            }
        }

        private void win(String name, StyleProperty<?> property, Matched matched) {
            if (highlights == null) highlights = new HashMap<>();
            Map<StyleProperty<?>, Matched> winners = highlights.computeIfAbsent(name, k -> new HashMap<>());
            Matched had = winners.get(property);
            if (had == null || StyleSlot.compare(had.slot(), matched.slot()) < 0) winners.put(property, matched);
        }

        /**
         * The buttons a {@code ::scroll-button()} name chooses, each cascaded on its own so {@code (*)}, a side and
         * {@code prev} or {@code next} compete. {@code +along} is that side while it pages along the content.
         */
        private static List<String> scrollButtonsNamed(String name) {
            List<String> sides = switch (name) {
                case "::scroll-button(*)" -> List.of("up", "left", "right", "down");
                case "::scroll-button(prev)" -> List.of("up", "left");
                case "::scroll-button(next)" -> List.of("right", "down");
                default -> List.of(name.substring(16, name.length() - 1));
            };
            boolean pagingOnly = name.endsWith("(prev)") || name.endsWith("(next)");
            List<String> out = new ArrayList<>(sides.size() * 2);
            for (String side : sides) {
                if (!pagingOnly) out.add("::scroll-button(" + side + ")");
                out.add("::scroll-button(" + side + ")+along");
            }
            return out;
        }

        private static void refuseInHighlight(String name, StyleRule rule, StyleProperty<?> property) {
            // Two different failures, deliberately worded differently: one is the author asking for
            // something CSS itself forbids, the other is the author asking for something CSS allows
            // and we cannot draw yet. Collapsing them would tell the first author to go and check a
            // spec that agrees with them.
            if (HighlightStyle.NOT_YET_PAINTABLE.contains(property)) {
                CrystalGuiCore.LOGGER.warn(
                        "{} is valid on ::highlight({}) per CSS but is NOT IMPLEMENTED here yet, so it"
                                + " was ignored. It needs per-range geometry from the text layout, which"
                                + " CgStyleSpan cannot express. Recolor or underline the range instead.",
                        rule.place().of(property.name), name);
            } else {
                CrystalGuiCore.LOGGER.warn(
                        "{} is not allowed on ::highlight({}) and was ignored. Highlight"
                                + " pseudo-elements accept only properties that cannot affect layout —"
                                + " CSS Pseudo-Elements 4 — because a highlight must never reflow the text"
                                + " it highlights.",
                        rule.place().of(property.name), name);
            }
        }

        @Nullable
        private static Matched matched(StyleRule rule, StyleRule.Declaration declaration, StyleSheet sheet,
                                       int context, int specificity, int proximity, long order) {
            return matched(declaration, originOf(sheet, declaration.important()), contextOf(context, declaration.important()),
                    specificity, proximity, order, rule.place());
        }

        @Nullable
        private static Matched matched(StyleRule.Declaration declaration, StyleOrigin origin, int place, int specificity,
                                       int proximity, long order, SourcePlace from) {
            StyleValue<?> value = declaration.value();
            if (value instanceof CssWideValue<?> wide) {
                return new Matched(keywordSlot(declaration.property(), wide.keyword(), origin, place, specificity,
                        proximity, order), null);
            }
            if (value instanceof DeferredValue || value instanceof ViewportValue || isFontRelative(value)
                    || value instanceof FontWeightValue weight && weight.isRelative()
                    || value instanceof CurrentColorValue
                    || declaration.property() == StylePropertyRegistry.FONT_SIZE_ADJUST
                    && value.compute() instanceof FontSizeAdjust adjust && adjust.fromFont()) {
                return new Matched(StyleSlot.unset(declaration.property(), origin, place, specificity,
                        proximity, order), value);
            }
            StyleSlot<?> slot = toSlot(declaration, origin, place, specificity, proximity, order, from);
            return slot == null ? null : new Matched(slot, null);
        }

        Match build(ResolvedTheme theme) {
            List<StyleSlot<?>> ready = null;
            if (allReady) {
                ready = new ArrayList<>(declarations.size());
                for (Matched each : declarations) ready.add(each.slot());
            }
            boolean deferredHighlights = false;
            if (highlights != null) {
                for (Map<StyleProperty<?>, Matched> winners : highlights.values()) {
                    for (Matched each : winners.values()) deferredHighlights |= each.value() != null;
                }
            }
            if (variables == null) {
                return new Match(declarations, ready, highlights, deferredHighlights, Collections.emptyMap(),
                        Collections.emptySet(), Collections.emptySet(), Collections.emptyMap(), theme.rules(),
                        theme.schemeRules());
            }
            Set<String> userAgent = new HashSet<>();
            Set<String> important = new HashSet<>();
            for (Map.Entry<String, StyleSlot<Object>> each : variablePlaces.entrySet()) {
                if (each.getValue().origin() == StyleOrigin.USER_AGENT) userAgent.add(each.getKey());
                if (each.getValue().origin() == StyleOrigin.IMPORTANT) important.add(each.getKey());
            }
            return new Match(declarations, ready, highlights, deferredHighlights, variables, userAgent, important,
                    variablePlaces, theme.rules(), theme.schemeRules());
        }
    }

    /** The candidate a CSS-wide keyword makes: the initial value itself, or an unset one the cascade reads. */
    private static <T> StyleSlot<T> keywordSlot(StyleProperty<T> property, CssWide keyword, StyleOrigin origin,
                                                int context, int specificity, int proximity, long order) {
        // `unset` is `initial` on what isn't inherited, which shows where a written one differs from none at all
        boolean unsetAsInitial = keyword == CssWide.UNSET && property.hasKeywordInitial() && !property.isInheritable();
        if ((keyword == CssWide.INITIAL || unsetAsInitial) && property.initialValue != null) {
            StyleSlot<T> slot = StyleSlot.of(property, origin, context, specificity, proximity, order, property.initialValue);
            return property.hasKeywordInitial() ? slot.written(property.writtenInitial(), CssWide.INITIAL) : slot;
        }
        StyleSlot<T> unset = StyleSlot.unset(property, origin, context, specificity, proximity, order);
        return keyword == CssWide.UNSET || keyword == CssWide.INITIAL ? unset : unset.written(keyword);
    }

    /**
     * Builds a {@link StyleSlot} from a declaration whose value every element shares, or {@code null} if the value
     * failed to parse — a malformed value (e.g. {@code color: notacolor;}) must never become a cascade winner with a
     * bogus null value, silently overriding a real lower-priority one. Said once for each declaration.
     */
    @Nullable
    @SuppressWarnings("unchecked")
    static <T> StyleSlot<T> toSlot(StyleRule.Declaration declaration, StyleOrigin origin, int context,
                                   int specificity, int proximity, long order, SourcePlace place) {
        StyleProperty<T> property = (StyleProperty<T>) declaration.property();
        T value = (T) declaration.value().compute();
        if (value != null) {
            return StyleSlot.of(property, origin, context, specificity, proximity, order, value)
                    .exactly(exact(declaration.value()));
        }
        if (declaration.value().reportOnce()) {
            CrystalGuiCore.LOGGER.warn("{} is '{}', which the property does not take — skipping declaration",
                    place.of(property.name), declaration.value().rawValue);
        }
        return null;
    }

    @Nullable
    private static StyleColor exact(StyleValue<?> value) {
        return value instanceof ColorValue colour ? colour.modern() : null;
    }

    /**
     * {@code currentcolor} alone, which an animation resolves again, in the colour space it was written; a mix is its int,
     * blending in OKLab where the mix is a {@code color-mix()}.
     */
    @Nullable
    private static StyleColor exactCurrent(CurrentColorValue<?> value, Object made) {
        if (value.rawValue.trim().equalsIgnoreCase("currentcolor")) return StyleColor.CURRENT;
        if (!(made instanceof Integer argb)) return null;
        StyleColor written = StyleColor.written(value.rawValue, argb);
        return written.modern() ? written : null;
    }

    private static boolean isFontRelative(@Nullable StyleValue<?> value) {
        return value instanceof FontRelative<?> relative && relative.isFontRelative();
    }

    public List<StyleSheet> getSheets() {
        List<StyleSheet> out = new ArrayList<>(sheets.size());
        for (Installed installed : sheets) out.add(installed.sheet());
        return out;
    }

    /** The sheets installed against exactly {@code root} — null for the unscoped ones — in cascade order. */
    public List<StyleSheet> getSheets(@Nullable StyleScope root) {
        List<StyleSheet> out = new ArrayList<>();
        for (Installed installed : sheets) {
            if (installed.root() == root) out.add(installed.sheet());
        }
        return out;
    }

    /** Whether {@code sheet} is installed against exactly {@code root}. */
    public boolean hasStylesheet(StyleSheet sheet, @Nullable StyleScope root) {
        for (Installed installed : sheets) {
            if (installed.sheet() == sheet && installed.root() == root) return true;
        }
        return false;
    }

    /** Hops from {@code element} up to {@code root} inclusive, or -1 when {@code root} is not above it. */
    private static int proximityOf(StyleScope element, StyleScope root) {
        int hops = 0;
        // THE SCOPE CHAIN, not getParent(). They differ at exactly one place and it is the one that
        // matters here: getParent() answers null when the parent is a shadow root, so a sheet scoped
        // to a composite's own shadow root would be unreachable from every part inside it.
        for (StyleScope at = element; at != null; at = at.styleScopeParent(), hops++) {
            if (root.scopes(at)) return hops;
        }
        return -1;
    }
}
