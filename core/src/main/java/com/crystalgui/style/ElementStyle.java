package com.crystalgui.style;

import java.util.Objects;
import java.util.List;
import com.crystalgui.style.sheet.StyleRule;
import com.crystalgui.style.animation.AnimationEngine;
import com.crystalgui.style.property.visual.color.StyleColor;
import com.crystalgui.style.property.layout.PixelSnap;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.CssWide;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.visual.compat.WebCompat;
import com.crystalgui.style.property.StyleSlot;
import com.crystalgui.style.property.StyleValue;
import com.crystalgui.style.sheet.syntax.CssSyntax;
import com.crystalgui.style.theme.ResolvedTheme;
import com.crystalgui.style.theme.ThemeSet;
import com.crystalgui.style.variable.DeferredValue;
import com.crystalgui.style.variable.VariableProperty;
import com.crystalgui.style.variable.StyleEnvironment;
import com.crystalgui.style.variable.VarText;
import lombok.Getter;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Holds the styles for an element
 * Hands out the highest priority ones as values.
 */
public final class ElementStyle {
    /** What this store belongs to — an element on the old engine, a node on the new. */
    @Getter
    public final Styleable host;

    @Getter
    public final TaffyBridge taffyBridge;

    @Getter
    public final LayoutGroup layoutGroup;
    @Getter
    public final GeneralGroup generalGroup;

    public final Map<StyleProperty<?>, List<StyleSlot<?>>> candidates = new HashMap<>();

    /**
     * An inline declaration as it was WRITTEN, for the ones its parsed value cannot say: switched off entirely
     * ({@code /* #FFF *}{@code /}), or holding a switched-off layer. Kept with the inline value it was written
     * for, so a later write by anything else retires it rather than being overwritten by it on save.
     */
    private @Nullable Map<StyleProperty<?>, InlineText> inlineTexts;

    private record InlineText(String css, @Nullable Object value) {
    }
    /** The DISPLAYED winner per property — what {@link #getComputed} returns. Includes an
     * ANIMATION-origin candidate when one is active (so paint shows the interpolated value). */
    private final Map<StyleProperty<?>, StyleSlot<?>> computedSlots = new HashMap<>();
    /** The REAL underlying winner per property, ignoring any ANIMATION-origin candidate — i.e. what
     * the property should be settling toward. Diffed against on every {@link #resolveTouched} pass
     * instead of {@link #computedSlots}, because an ANIMATION candidate always wins the priority
     * comparison in {@link #computeCandidateSlot}: if the diff compared against the displayed value
     * while a transition was in flight, it would always see "no change" (the animation's own last
     * tick, unchanged), even when the STYLESHEET/INLINE/etc. target underneath had genuinely moved —
     * silently defeating both mid-flight retargeting and cleanup. */
    private final Map<StyleProperty<?>, StyleSlot<?>> realSlots = new HashMap<>();

    public ElementStyle layout(Consumer<LayoutGroup> configurator) {
        configurator.accept(this.getLayoutGroup());
        return this;
    }

    public ElementStyle general(Consumer<GeneralGroup> configurator) {
        configurator.accept(this.getGeneralGroup());
        return this;
    }

    public ElementStyle(Styleable host) {
        this.host = host;
        this.taffyBridge = new TaffyBridge(this);
        this.layoutGroup = new LayoutGroup(this);
        this.generalGroup = new GeneralGroup(this);
    }

    /**
     * @implNote Rejects a null-valued slot rather than storing it — every known producer (Java-code
     * {@code StyleGroup.set()}, stylesheet application, the transition engine) already avoids
     * producing one, so this is a backstop against a future producer doing so by accident, not the
     * primary null-prevention mechanism. Don't remove it as "dead code."
     */
    public <T> void putCandidate(StyleProperty<T> p, StyleSlot<T> slot) {
        if (slot.isEmpty()) {
            CrystalGuiCore.LOGGER.warn("Refusing to add a null-valued candidate for '{}' (origin={})", p.name, slot.origin());
            return;
        }
        candidates.computeIfAbsent(p, k -> new ArrayList<>()).add(slot);
        resolveTouched(Set.of(p));
    }

    public <T> void replaceOrPutCandidate(StyleProperty<T> p, StyleSlot<T> slot) {
        if (slot.origin() == StyleOrigin.INLINE && deferred != null) deferred.remove(p);
        replaceOrPut(p, slot);
    }

    /**
     * {@link #replaceOrPutCandidate} for a plain declaration of {@code value}, making nothing when that is already what
     * is held: a widget may write the same value every frame.
     */
    <T> void declare(StyleProperty<T> p, StyleOrigin origin, T value) {
        if (origin == StyleOrigin.INLINE && deferred != null) deferred.remove(p);
        var slots = candidates.get(p);
        if (slots != null) {
            for (int i = 0; i < slots.size(); i++) {
                StyleSlot<?> held = slots.get(i);
                if (held.origin() != origin || held.specificity() != 0 || held.sourceOrder() != 0) continue;
                if (held.context() == 0 && held.proximity() == StyleSlot.UNSCOPED && !held.unset() && held.wide() == null
                        && held.exact() == null && value.equals(held.value())) return;
                break;
            }
        }
        replaceOrPut(p, StyleSlot.of(p, origin, 0, 0, value));
    }

    private <T> void replaceOrPut(StyleProperty<T> p, StyleSlot<T> slot) {
        var slots = candidates.get(p);
        if (slots != null) {
            var iterator = slots.iterator();
            while (iterator.hasNext()) {
                var existSlot = iterator.next();
                if (existSlot.typeEquals(slot)) {
                    if (existSlot.equals(slot)) return;
                    iterator.remove();
                    break;
                }
            }
        }
        putCandidate(p, slot);
    }
    /**
     * Bulk-applies a heterogeneous batch of slots (each may carry its own origin/specificity/
     * sourceOrder) — the path stylesheet rule matching uses, since different matched rules
     * contribute different cascade metadata for the same element in one re-match pass.
     */
    public void putCandidates(List<StyleSlot<?>> slots) {
        if (slots.isEmpty()) return;
        var touched = new LinkedHashSet<StyleProperty<?>>();
        for (var slot : slots) {
            if (slot.isEmpty()) {
                // Backstop — see putCandidate()'s @implNote.
                CrystalGuiCore.LOGGER.warn("Refusing to add a null-valued candidate for '{}' (origin={})",
                        slot.property().name, slot.origin());
                continue;
            }
            candidates.computeIfAbsent(slot.property(), k -> new ArrayList<>()).add(slot);
            touched.add(slot.property());
        }
        resolveTouched(touched);
    }

    /**
     * Atomically replaces every candidate matching {@code toRemove} with {@code newSlots}, in a
     * single {@link #resolveTouched} pass — critical for stylesheet re-matching, where removing the
     * stale candidates and adding the fresh ones as two separate calls (two separate
     * {@code resolveTouched} passes) would transiently resolve every touched property to {@code null}
     * in between. That spurious null intermediate defeats transitions: the transition engine sees
     * {@code fromValue == null} (the real old value having already been diffed away against the
     * transient null) and correctly declines to animate through it, so the real old→new change never
     * gets a chance to transition — it snaps instead. Doing both halves as one batch means
     * {@code resolveOne} only ever sees the real old value and the real new value.
     */
    public void replaceCandidates(Predicate<StyleSlot<?>> toRemove, List<StyleSlot<?>> newSlots) {
        var touched = new LinkedHashSet<StyleProperty<?>>();
        for (var entry : candidates.entrySet()) {
            if (entry.getValue().removeIf(toRemove)) {
                touched.add(entry.getKey());
            }
        }
        candidates.values().removeIf(List::isEmpty);

        for (var slot : newSlots) {
            if (slot.isEmpty()) {
                CrystalGuiCore.LOGGER.warn("Refusing to add a null-valued candidate for '{}' (origin={})",
                        slot.property().name, slot.origin());
                continue;
            }
            candidates.computeIfAbsent(slot.property(), k -> new ArrayList<>()).add(slot);
            touched.add(slot.property());
        }

        resolveTouched(touched);
    }

    private static boolean isReset(StyleSlot<?> slot) {
        return slot.property().isResetElided() && slot.wide() == null && slot.property().initialValue.equals(slot.value());
    }

    /**
     * {@link #replaceCandidates} for the cascade's own slots, which it knows one by one: {@code old} is exactly what
     * it last put here. Where the two lists line up, as they do when the same rules are resolved again, only the
     * properties whose slot changed are touched.
     */
    void replaceApplied(List<StyleSlot<?>> old, List<StyleSlot<?>> fresh) {
        if (old == fresh) return;
        int size = fresh.size();
        boolean aligned = old.size() == size;
        for (int i = 0; aligned && i < size; i++) aligned = old.get(i).property() == fresh.get(i).property();

        Set<StyleProperty<?>> touched = null;
        for (int i = 0; i < old.size(); i++) {
            StyleSlot<?> was = old.get(i);
            if (aligned && was.equals(fresh.get(i)) && !isReset(was)) continue;
            List<StyleSlot<?>> slots = candidates.get(was.property());
            // Equal, not the same: the one put here may be an earlier pass's
            if (slots == null || !slots.remove(was)) continue;
            if (slots.isEmpty()) candidates.remove(was.property());
            if (touched == null) touched = new LinkedHashSet<>();
            touched.add(was.property());
        }
        boolean resets = false;
        for (int i = 0; i < size; i++) {
            StyleSlot<?> now = fresh.get(i);
            if (isReset(now)) {
                resets = true;
                continue;
            }
            if (aligned && now.equals(old.get(i))) continue;
            if (touched == null) touched = new LinkedHashSet<>();
            touched.add(now.property());
            candidates.computeIfAbsent(now.property(), k -> new ArrayList<>(2)).add(now);
        }
        // A reset is kept only where something else sets the property: alone it says what absence says
        for (int i = 0; resets && i < size; i++) {
            StyleSlot<?> now = fresh.get(i);
            if (!isReset(now)) continue;
            List<StyleSlot<?>> slots = candidates.get(now.property());
            if (slots == null) continue;
            slots.add(now);
            if (touched == null) touched = new LinkedHashSet<>();
            touched.add(now.property());
        }
        if (touched != null) resolveTouched(touched);
    }

    /**
     * Bulk-reclassifies every candidate currently at {@link StyleOrigin#INLINE} to
     * {@link StyleOrigin#DEFAULT}, in one atomic pass (via {@link #replaceCandidates}, so no
     * transient-null intermediate is ever visible). Meant for widget authors: write a widget's own
     * baseline styling with completely ordinary {@code .layout()}/{@code .generalStyle()} calls
     * (which default to INLINE, same as any other call site), then call this once at the end of
     * construction — e.g. {@code new UiButton().layout(l -> l.width(80)).moveInlineAsDefault()} — so
     * a stylesheet, or the widget's actual user calling {@code .layout()} again (INLINE, now
     * correctly outranking the demoted DEFAULT-origin baseline), can freely override it.
     */
    public void moveInlineAsDefault() {
        List<StyleSlot<?>> reclassified = new ArrayList<>();
        for (var slots : candidates.values()) {
            for (var slot : slots) {
                if (slot.origin() == StyleOrigin.INLINE && !slot.unset()) {
                    reclassified.add(reorigin(slot));
                }
            }
        }
        if (reclassified.isEmpty()) return;
        replaceCandidates(slot -> slot.origin() == StyleOrigin.INLINE, reclassified);
        dropDeferred();
    }

    @SuppressWarnings("unchecked")
    private static <T> StyleSlot<T> reorigin(StyleSlot<?> slot) {
        return StyleSlot.of((StyleProperty<T>) slot.property(), StyleOrigin.DEFAULT, slot.specificity(), slot.sourceOrder(), (T) slot.value());
    }

    // ── Inline variables, and inline values that use one ─────────────────────

    /** An inline value that names a variable, and how it is written, switched-off parts included. */
    private record Deferred(DeferredValue<?> value, String written) {
    }

    @Nullable
    private Map<String, VarText> inlineVariables;
    @Nullable
    private Map<StyleProperty<?>, Deferred> deferred;

    /**
     * Defines a variable on this element, over its rules' but an {@code !important} one's; null takes it away.
     *
     * @throws IllegalArgumentException for a name that does not start with {@code --}, or a malformed {@code var()}
     */
    public void setInlineVariable(String name, @Nullable String value) {
        if (!CssSyntax.isCustomProperty(name)) {
            throw new IllegalArgumentException("a variable's name starts with --, then at least one character: " + name);
        }
        VarText text = value == null ? null : VarText.parse(value.trim());
        if (value != null && text == null) {
            throw new IllegalArgumentException("a malformed var() in " + name + ": " + value);
        }
        VarText had = inlineVariables == null ? null : inlineVariables.get(name);
        if (Objects.equals(text, had)) return;
        // A COPY: a pass may be reading the one it has.
        Map<String, VarText> next = inlineVariables == null ? new TreeMap<>() : new TreeMap<>(inlineVariables);
        if (text == null) next.remove(name);
        else next.put(name, text);
        inlineVariables = next.isEmpty() ? null : next;
        inlineChanged();
    }

    /** The variables defined on this element itself, as written, by name. */
    public Map<String, String> inlineVariables() {
        if (inlineVariables == null) return Collections.emptyMap();
        Map<String, String> out = new LinkedHashMap<>();
        inlineVariables.forEach((name, text) -> out.put(name, text.text()));
        return out;
    }

    @Nullable
    Map<String, VarText> inlineDefinitions() {
        return inlineVariables;
    }

    /**
     * Sets {@code property} inline to a value that names a variable. It is worked out with this element's variables
     * now if the element is styled, else when it is, and again whenever one it names changes. On an element that never
     * is, as on a server, it unsets the property.
     *
     * @param written how it is written, with any part that is switched off
     */
    public <T> void putInlineDeferred(StyleProperty<T> property, DeferredValue<T> value, String written) {
        setInlineText(property, null);
        if (deferred == null) deferred = new LinkedHashMap<>();
        Deferred held = new Deferred(value, written);
        deferred.put(property, held);
        if (environment == null) {
            // Never styled, as on a server, which has no theme to read.
            replaceOrPut(property, StyleSlot.unset(property, StyleOrigin.INLINE, 0, 0, StyleSlot.UNSCOPED, 0L));
        } else {
            // NOW, OR A TRANSITION WOULD START FROM UNSET: the next pass is too late to go straight to the new value.
            // With the inline variables it may not have been styled with yet, so nothing is reported until that pass.
            resolveInline(property, held, inlineVariables == null ? environment : environment.with(inlineVariables), false);
        }
        inlineChanged();
    }

    /** How an inline value that names a variable is written, or null where the inline value names none. */
    @Nullable
    public String inlineDeferredText(StyleProperty<?> property) {
        Deferred held = deferred == null ? null : deferred.get(property);
        return held == null ? null : held.written();
    }

    /** The shorthand an inline {@code var()} value was written as, which is what its text is then; null when none. */
    @Nullable
    public String inlineDeferredShorthand(StyleProperty<?> property) {
        Deferred held = deferred == null ? null : deferred.get(property);
        return held == null ? null : held.value().shorthand();
    }

    /** Every property whose inline value names a variable. */
    public Set<StyleProperty<?>> inlineDeferredProperties() {
        return deferred == null ? Collections.emptySet() : new LinkedHashSet<>(deferred.keySet());
    }

    List<DeferredValue<?>> inlineDeferredValues() {
        if (deferred == null) return Collections.emptyList();
        List<DeferredValue<?>> out = new ArrayList<>();
        for (Deferred each : deferred.values()) out.add(each.value());
        return out;
    }

    /** Takes away every inline value, variable and written text. */
    public void clearInline() {
        boolean changed = inlineVariables != null;
        inlineVariables = null;
        deferred = null;
        inlineTexts = null;
        removeCandidates(slot -> slot.origin() == StyleOrigin.INLINE);
        if (changed) inlineChanged();
    }

    @Nullable
    private List<StyleRule.Declaration> declared;

    /** The {@code style} attribute's declarations, null for none. They are in the cascade above every rule. */
    public void setDeclared(@Nullable List<StyleRule.Declaration> declarations) {
        List<StyleRule.Declaration> now = declarations == null || declarations.isEmpty() ? null : declarations;
        if (Objects.equals(declared, now)) return;
        declared = now;
        StyleEngine engine = host.styleEngine();
        if (engine != null) engine.markDirty(host);
    }

    /** As {@link #setDeclared} for one declaration, in the place of any for its property. */
    public void addDeclared(StyleRule.Declaration declaration) {
        setDeclared(replacing(declared, declaration.property(), declaration));
    }

    /** Takes back the declared declaration of {@code property}, where there is one. */
    public void removeDeclared(StyleProperty<?> property) {
        if (declared != null) setDeclared(replacing(declared, property, null));
    }

    private static List<StyleRule.Declaration> replacing(@Nullable List<StyleRule.Declaration> list, StyleProperty<?> property,
                                                         @Nullable StyleRule.Declaration with) {
        List<StyleRule.Declaration> now = new ArrayList<>();
        if (list != null) for (StyleRule.Declaration each : list) if (each.property() != property) now.add(each);
        if (with != null) now.add(with);
        return now;
    }

    /** What its other attributes say that depends on the element ({@code em}, {@code var()}): under every rule. */
    @Nullable
    private List<StyleRule.Declaration> hinted;

    /** {@link com.crystalgui.style.sheet.ElementDeclarations#hint} for declarations that are of the element's own font size. */
    public void setHinted(@Nullable List<StyleRule.Declaration> declarations) {
        List<StyleRule.Declaration> now = declarations == null || declarations.isEmpty() ? null : declarations;
        if (Objects.equals(hinted, now)) return;
        hinted = now;
        StyleEngine engine = host.styleEngine();
        if (engine != null) engine.markDirty(host);
    }

    /** As {@link #setHinted} for one declaration, in the place of any for its property. */
    public void addHinted(StyleRule.Declaration declaration) {
        setHinted(replacing(hinted, declaration.property(), declaration));
    }

    /** Takes back the hinted declaration of {@code property}, where there is one. */
    public void removeHinted(StyleProperty<?> property) {
        if (hinted != null) setHinted(replacing(hinted, property, null));
    }

    StyleEngine.Match withDeclared(StyleEngine.Match match) {
        if (hinted != null) match = match.with(hinted, true);
        return declared == null ? match : match.with(declared, false);
    }

    private void inlineChanged() {
        StyleEngine engine = host.styleEngine();
        if (engine != null) engine.markUnresolved(host);
    }

    /** Works out the inline values that name a variable. The engine's, once this element has {@code environment}. */
    void resolveInline(StyleEnvironment environment) {
        if (deferred == null) return;
        for (Map.Entry<StyleProperty<?>, Deferred> each : new ArrayList<>(deferred.entrySet())) {
            resolveInline(each.getKey(), each.getValue(), environment, environment.theme() != ResolvedTheme.NONE && !host.isTemplate());
        }
    }

    @SuppressWarnings("unchecked")
    private <T> void resolveInline(StyleProperty<T> property, Deferred held, StyleEnvironment environment,
                                   boolean report) {
        // A listener of one before it may have replaced this one.
        if (deferred == null || deferred.get(property) != held) return;
        StyleValue<T> value = ((DeferredValue<T>) held.value()).resolve(environment);
        T computed = value == null ? null : value.compute();
        if (computed == null && report) held.value().reportInvalid(environment);
        replaceOrPut(property, computed == null
                ? StyleSlot.unset(property, StyleOrigin.INLINE, 0, 0, StyleSlot.UNSCOPED, 0L)
                : StyleSlot.of(property, StyleOrigin.INLINE, 0, 0L, computed));
    }

    /** Forgets each deferred value whose inline slot went. */
    private void dropDeferred() {
        if (deferred == null) return;
        deferred.keySet().removeIf(property -> !hasInline(property));
        if (deferred.isEmpty()) deferred = null;
    }

    private boolean hasInline(StyleProperty<?> property) {
        List<StyleSlot<?>> slots = candidates.get(property);
        if (slots == null) return false;
        for (StyleSlot<?> slot : slots) {
            if (slot.origin() == StyleOrigin.INLINE) return true;
        }
        return false;
    }

    /**
     * Records {@code css} as how {@code property} is written inline, for the value the element holds inline now —
     * or forgets it, for null.
     *
     * <pre>{@code
     * style.replaceOrPutCandidate(SHADOW, inlineSlot(live));   // what the cascade uses: the layers still on
     * style.setInlineText(SHADOW, "#000 0 1px 2px /* , #F00 0 0 4px *}{@code /");   // what the file keeps
     * }</pre>
     */
    public void setInlineText(StyleProperty<?> property, @Nullable String css) {
        if (css == null) {
            if (inlineTexts != null) inlineTexts.remove(property);
            return;
        }
        if (inlineTexts == null) inlineTexts = new HashMap<>();
        inlineTexts.put(property, new InlineText(css, inlineValue(property)));
    }

    /** How {@code property} is written inline when its value cannot say it, or null. @see #setInlineText */
    @Nullable
    public String inlineText(StyleProperty<?> property) {
        InlineText text = inlineTexts == null ? null : inlineTexts.get(property);
        if (text == null) return null;
        if (!Objects.equals(text.value(), inlineValue(property))) {
            inlineTexts.remove(property);
            return null;
        }
        return text.css();
    }

    /** Every property with a written inline text still standing. @see #inlineText */
    public List<StyleProperty<?>> inlineTextProperties() {
        List<StyleProperty<?>> out = new ArrayList<>();
        if (inlineTexts == null) return out;
        for (StyleProperty<?> property : new ArrayList<>(inlineTexts.keySet())) {
            if (inlineText(property) != null) out.add(property);
        }
        return out;
    }

    /** Forgets every written inline text — with the inline candidates, when a style is replaced whole. */
    public void clearInlineTexts() {
        inlineTexts = null;
    }

    @Nullable
    private Object inlineValue(StyleProperty<?> property) {
        List<StyleSlot<?>> slots = candidates.get(property);
        if (slots == null) return null;
        for (StyleSlot<?> slot : slots) {
            if (slot.origin() == StyleOrigin.INLINE) return slot.value();
        }
        return null;
    }

    public boolean containsCandidate(StyleProperty<?> property, Predicate<StyleSlot<?>> predicate) {
        var slots = candidates.get(property);
        if (slots == null || slots.isEmpty()) return false;
        return slots.stream().anyMatch(predicate);
    }

    public void removeCandidates(Predicate<StyleSlot<?>> predicate) {
        var touched = new LinkedHashSet<StyleProperty<?>>();
        for (var entry : candidates.entrySet()) {
            if (entry.getValue().removeIf(predicate)) {
                touched.add(entry.getKey());
            }
        }
        if (!touched.isEmpty()) {
            candidates.values().removeIf(List::isEmpty);
            dropDeferred();
            resolveTouched(touched);
        }
    }

    public void removeCandidates(StyleProperty<?> property, Predicate<StyleSlot<?>> predicate) {
        var slots = candidates.get(property);
        if (slots == null || slots.isEmpty()) return;
        if (slots.removeIf(predicate)) {
            candidates.values().removeIf(List::isEmpty);
            dropDeferred();
            resolveTouched(Set.of(property));
        }
    }

    public void clearCandidates() {
        if (candidates.isEmpty()) return;
        var touched = new LinkedHashSet<StyleProperty<?>>(candidates.keySet());
        candidates.clear();
        deferred = null;
        resolveTouched(touched);
    }

    /** Whether {@code p} is showing a transition's value here this frame, rather than the cascade's. */
    public boolean isAnimated(StyleProperty<?> p) {
        StyleSlot<?> shown = computedSlots.get(p);
        return shown != null && shown.origin() == StyleOrigin.ANIMATION;
    }

    /**
     * The single write path for every cascade mutation above. Phase 1 recomputes {@link #computedSlots}
     * for every touched property before anything is diffed, so a batch that sets both {@code transition}
     * and a transitionable property in the same call (e.g. one stylesheet rule) sees a fully-resolved
     * {@code transition} value regardless of {@code Map} iteration order. Phase 2 diffs old vs. new and
     * either notifies listeners directly or hands the change to the transition engine.
     */
    private void resolveTouched(Set<StyleProperty<?>> touched) {
        if (touched.isEmpty()) return;

        var oldRealValues = new HashMap<StyleProperty<?>, Object>();
        var wasResolved = new HashSet<StyleProperty<?>>();
        Set<StyleProperty<?>> wasInherit = null;
        Map<StyleProperty<?>, StyleColor> oldExact = null;
        boolean shownMoved = false, animates = false;
        for (var p : touched) {
            // One an animation shows is sampled again: a new !important takes it back
            animates |= AnimationEngine.reads(p) || animated(p);
            if (realSlots.containsKey(p)) wasResolved.add(p);
            var oldRealSlot = realSlots.get(p);
            oldRealValues.put(p, oldRealSlot == null ? null : oldRealSlot.value());
            if (oldRealSlot != null && oldRealSlot.exact() != null) {
                if (oldExact == null) oldExact = new HashMap<>(2);
                oldExact.put(p, oldRealSlot.exact());
            }
            if (oldRealSlot != null && oldRealSlot.wide() == CssWide.INHERIT) {
                if (wasInherit == null) wasInherit = new HashSet<>();
                wasInherit.add(p);
            }
            var oldShown = computedSlots.get(p);

            realSlots.put(p, computeCandidateSlot(p, true));
            var shown = computeCandidateSlot(p, false);
            computedSlots.put(p, shown);
            shownMoved |= !Objects.equals(oldShown == null ? null : oldShown.value(), shown == null ? null : shown.value())
                    || (oldShown == null ? null : oldShown.wide()) != (shown == null ? null : shown.wide());
        }

        for (var p : touched) {
            resolveOne(p, oldRealValues.get(p), wasResolved.contains(p), wasInherit != null && wasInherit.contains(p),
                    oldExact == null ? null : oldExact.get(p));
        }
        var styling = host.styleEngine();
        if (styling != null && animates) styling.animations().changed(host);
        // KEPT when no displayed value moved: a re-match landing on the same values (a live label's class
        // toggled back, :blank re-asked) must not hand the box tree a new style to apply and relayout.
        if (shownMoved) dropComputed();
        host.onStyleChanged();
    }

    /**
     * Diffs one already-resolved property against its REAL (non-animated) prior value. If it
     * actually changed and the property allows transitions and the element was styled before (by the
     * cascade, or this property by anything), the transition engine gets first refusal (it may shadow the value with an
     * ANIMATION-origin slot instead of applying it instantly, or retarget an in-flight one);
     * otherwise listeners are notified with the real old/new pair.
     */
    private <T> void resolveOne(StyleProperty<T> p, Object oldRealValueRaw, boolean wasResolved, boolean wasInherit,
                                @Nullable StyleColor oldExact) {
        T oldValue = cast(oldRealValueRaw);
        var newRealSlot = realSlots.get(p);
        T newValue = newRealSlot == null ? null : cast(newRealSlot.value());
        if (Objects.equals(oldValue, newValue)) return;

        var engine = host.styleEngine();
        if (engine != null && newValue != null && (p == StylePropertyRegistry.TRANSITION
                || p == StylePropertyRegistry.TRANSITION_DURATION || p == StylePropertyRegistry.TRANSITION_DELAY)) {
            engine.transitionsDeclared = true;
        }
        // `currentcolor` on both sides is one computed value, as on the web: the colour moving under it runs nothing
        boolean sameKeyword = p != StylePropertyRegistry.COLOR && oldExact == StyleColor.CURRENT
                && newRealSlot != null && newRealSlot.exact() == StyleColor.CURRENT;
        // A starting style is where a transition runs from, never the end of one
        if (!sameKeyword && (wasResolved && !arriving || cascaded) && !starting && (overStarting || !unrendered && !unseen) && engine != null) {
            // No candidate left (a :hover-only rule's removed, with none beneath it) displays what the element
            // inherits, else the initial value: the ends a transition runs between, never null
            T transitionFrom = oldValue != null ? oldValue : inheritedOrInitial(p, overStarting, wasInherit);
            T transitionTo = newValue != null ? newValue
                    : inheritedOrInitial(p, true, newRealSlot != null && newRealSlot.wide() == CssWide.INHERIT);
            StyleColor from = oldExact == null ? null : resolvedExact(p, oldExact);
            if (engine.animations().transition(host, p, transitionFrom, transitionTo, from)) {
                return;
            }
            if (engine.transitionsDeclared) passDown(engine, p, transitionFrom, transitionTo);
        }
        host.computedChanged(p, oldValue, newValue);
    }

    /**
     * A transition on each element below that takes {@code p} from this one, which no cascade of its own sees change.
     * One that starts shows its own value, so what is below it takes that and is left alone.
     */
    private <T> void passDown(StyleEngine engine, StyleProperty<T> p, @Nullable T from, @Nullable T to) {
        Set<Styleable> takers = null;
        for (Styleable each : host.composedSubtree()) {
            if (each == host) continue;
            Styleable above = each.inheritsFrom();
            if (above != host && (takers == null || !takers.contains(above))) continue;
            ElementStyle style = each.getStyle();
            StyleSlot<?> slot = style.realSlots.get(p);
            boolean takes = slot != null && slot.wide() == CssWide.INHERIT
                    || (slot == null || slot.unset()) && p.isInheritable();
            if (!takes) continue;
            if (style.cascaded && engine.animations().transition(each, p, from, to)) continue;
            if (takers == null) takers = Collections.newSetFromMap(new IdentityHashMap<>());
            takers.add(each);
        }
    }

    /**
     * {@code property}'s settled colour where it was written as a {@code color()} or {@code lab()} form, which its int
     * cannot say; else null. Inherited as the value is.
     */
    @Nullable
    public StyleColor exactColour(StyleProperty<?> property) {
        var slot = realSlots.get(property);
        if (slot != null && !slot.unset()) return slot.exact() == null ? null : resolvedExact(property, slot.exact());
        var parent = property.isInheritable() ? above(property) : null;
        return parent == null ? null : parent.getStyle().exactColour(property);
    }

    @Nullable
    private StyleColor resolvedExact(StyleProperty<?> property, StyleColor written) {
        if (written != StyleColor.CURRENT) return written;
        // On `color` itself it is the inherited one
        if (property != StylePropertyRegistry.COLOR) return exactColour(StylePropertyRegistry.COLOR);
        var parent = host.inheritsFrom();
        return parent == null ? null : parent.getStyle().exactColour(property);
    }

    /**
     * What {@code p} shows with no value here: the parent's for an inheritable property or one written
     * {@code inherit}, as displayed now or as it settles, else the initial value.
     */
    private <T> T inheritedOrInitial(StyleProperty<T> p, boolean settled, boolean inherit) {
        if (inherit || p.isInheritable()) {
            var parent = above(p);
            if (parent != null) {
                T v = settled ? parent.getStyle().settledSet(p) : parent.getStyle().getComputed(p);
                if (v != null) return v;
            }
        }
        return p.initialValue;
    }

    // ── Transition-engine-internal write path (style/transition/) ─────────────────────────────
    // Bypasses putCandidate()/resolveTouched() entirely: per-frame interpolation writes must not
    // report fake diffs or re-enter transition-eligibility checks on their own writes.

    public <T> void startAnimationSlot(StyleProperty<T> p, T startValue, int sourceOrder) {
        dropComputed();
        replaceAnimationSlot(p, startValue, sourceOrder);
        computedSlots.put(p, StyleSlot.of(p, StyleOrigin.ANIMATION, 0, sourceOrder, startValue));
    }

    public <T> void tickAnimationSlot(StyleProperty<T> p, T interpolatedValue, int sourceOrder) {
        dropComputed();
        computedSlots.put(p, replaceAnimationSlot(p, interpolatedValue, sourceOrder));
    }

    /** Removes the ANIMATION shadow and lets the real (non-animated) winner take back over. */
    public <T> void endAnimationSlot(StyleProperty<T> p) {
        var slots = candidates.get(p);
        if (slots != null) {
            slots.removeIf(s -> s.origin() == StyleOrigin.ANIMATION);
            if (slots.isEmpty()) candidates.remove(p);
        }
        computedSlots.put(p, computeCandidateSlot(p));
        dropComputed();
        host.onStyleChanged();
    }

    /** The slot put in, in the place of the last one: this runs every frame an animation does. */
    private <T> StyleSlot<T> replaceAnimationSlot(StyleProperty<T> p, T value, int sourceOrder) {
        var slots = candidates.computeIfAbsent(p, k -> new ArrayList<>());
        StyleSlot<T> made = StyleSlot.of(p, StyleOrigin.ANIMATION, 0, sourceOrder, value);
        for (int i = 0; i < slots.size(); i++) {
            if (slots.get(i).origin() == StyleOrigin.ANIMATION) {
                slots.set(i, made);
                return made;
            }
        }
        slots.add(made);
        return made;
    }
    /**
     * The {@code color} this element will have once {@code fresh} takes {@code old}'s place, where {@code fresh} names
     * one that wins; else null. What {@code currentcolor} is resolved against before they are put.
     */
    @Nullable
    Integer colourComing(List<StyleSlot<?>> old, List<StyleSlot<?>> fresh) {
        StyleSlot<?> best = null;
        for (StyleSlot<?> slot : fresh) {
            if (slot.property() == StylePropertyRegistry.COLOR
                    && (best == null || StyleSlot.compare(best, slot) < 0)) best = slot;
        }
        if (best == null || best.unset() || !(best.value() instanceof Integer argb)) return null;
        List<StyleSlot<?>> others = candidates.get(StylePropertyRegistry.COLOR);
        if (others != null) {
            for (StyleSlot<?> slot : others) {
                if (!old.contains(slot) && StyleSlot.compare(best, slot) < 0) return null;
            }
        }
        return argb;
    }

    public <T> StyleSlot<T> computeCandidateSlot(StyleProperty<T> p) {
        return computeCandidateSlot(p, false);
    }

    /** @param excludeAnimation when {@code true}, skips ANIMATION-origin candidates — used to find
     * the "real" target a transition should be heading toward, independent of its own current shadow. */
    <T> StyleSlot<T> computeCandidateSlot(StyleProperty<T> p, boolean excludeAnimation) {
        List<StyleSlot<?>> list = candidates.get(p);
        if (list == null || list.isEmpty()) return null;
        StyleSlot<?> best = null;
        for (var slot : list) {
            if (excludeAnimation && slot.origin() == StyleOrigin.ANIMATION) continue;
            if (best == null || StyleSlot.compare(best, slot) < 0) {
                best = slot;
            }
        }
        // `revert` rolls back to the origins under its own: an author's to the built-in styles, theirs to the defaults
        // `revert-layer` rolls back one cascade layer, and to the origins under only where there is no layer below
        while (best != null && (best.wide() == CssWide.REVERT || best.wide() == CssWide.REVERT_LAYER)) {
            boolean layer = best.wide() == CssWide.REVERT_LAYER;
            int floor = Math.min(best.origin().priority, StyleOrigin.STYLESHEET.priority);
            StyleSlot<?> under = null;
            for (var slot : list) {
                if (layer ? slot.origin().priority > best.origin().priority
                        || slot.origin() == best.origin() && slot.context() >= best.context()
                        : slot.origin().priority >= floor) continue;
                if (under == null || StyleSlot.compare(under, slot) < 0) under = slot;
            }
            best = under;
        }
        return cast(best);
    }

    /** What {@code p} is inherited from: nothing, for all but {@code color-scheme}, where a page {@link #startsPage starts}. */
    @Nullable
    private Styleable above(StyleProperty<?> p) {
        return startsPage() && p != WebCompat.COLOR_SCHEME ? null : host.inheritsFrom();
    }

    /**
     * Whether it is the root of a page inside an app, which takes nothing of the app's, as a document in an {@code <iframe>}
     * does: only variables, and the {@code color-scheme} they were chosen for.
     */
    public boolean startsPage() {
        return host.isRoot() && host.inheritsFrom() != null;
    }

    /** Whether {@code slot} leaves {@code p} to the parent's value: it inherits, or it was written {@code inherit}. */
    private static boolean fromParent(StyleProperty<?> p, @Nullable StyleSlot<?> slot) {
        return slot != null && slot.wide() == CssWide.INHERIT || p.isInheritable();
    }
    /**
     * The value {@code p} settles to: the cascade's winner ignoring a transition in flight, else the parent's for an
     * inheritable property, else the initial value.
     *
     * <p>What an editor compares against, where {@link #getComputed} answers what is DISPLAYED: on the frame a value is
     * written, a transition has not started, so the displayed value is still the old one whatever was written.</p>
     */
    public <T> T getSettled(StyleProperty<T> p) {
        T set = settledSet(p);
        return set != null ? set : p.initialValue;
    }

    /** {@link #getSettled}, or null where nothing set it here or above. */
    @Nullable
    private <T> T settledSet(StyleProperty<T> p) {
        StyleSlot<T> slot = computeCandidateSlot(p, true);
        if (slot != null && !slot.unset()) return slot.value();
        if (fromParent(p, slot)) {
            var parent = above(p);
            if (parent != null) return parent.getStyle().settledSet(p);
        }
        return null;
    }

    /** The winning candidate at {@code origin} alone, or null when there is none there. */
    @Nullable
    public <T> StyleSlot<T> candidateAt(StyleProperty<T> p, StyleOrigin origin) {
        List<StyleSlot<?>> list = candidates.get(p);
        if (list == null) return null;
        StyleSlot<?> best = null;
        for (var slot : list) {
            if (slot.origin() != origin) continue;
            if (best == null || StyleSlot.compare(best, slot) < 0) best = slot;
        }
        return cast(best);
    }

    public <T> T computeCandidate(StyleProperty<T> p) {
        var slot = computeCandidateSlot(p);
        if (slot != null) return slot.value();
        return null;
    }
    /**
     * The effective value for {@code p}: this element's own cascade winner if it has one, otherwise
     * the parent's effective value if {@code p} is {@link StyleProperty#isInheritable()} (walking up
     * recursively — a grandparent with no local candidate either falls back further still), otherwise
     * {@code null} (callers needing a guaranteed non-null value use {@code StyleGroup.getValueSave},
     * which falls back to {@code p.initialValue} beyond this).
     *
     * <p>Deliberately lazy/pull-based, not push-invalidated: an inheriting descendant is simply
     * recomputed fresh on every read rather than being proactively notified when an ancestor's real
     * value changes. That's sufficient for every currently-inheritable property (just {@code color},
     * read fresh every paint via {@code getValueSave}) but means an inherited value change does NOT
     * fire this property's {@code StyleChangeListener}s on the inheriting element, and does NOT make
     * it transition-eligible — only an element's own real candidate changing does that. A property
     * that needed push-based side effects (the way layout properties push into TaffyBridge) while
     * also being inheritable would need real invalidation propagation, which this does not provide.
     */
    @SuppressWarnings("unchecked")
    @Nullable
    public <T> T getComputed(StyleProperty<T> p) {
        var computedSlot = computedSlots.get(p);
        if (computedSlot != null && !computedSlot.unset()) return (T) computedSlot.value();
        if (fromParent(p, computedSlot)) {
            var parent = above(p);
            if (parent != null) return parent.getStyle().getComputed(p);
        }
        return null;
    }



    @SuppressWarnings("unchecked")
    private static <T> T cast(Object o) { return (T) o; }

    public void markTaffyStyleDirty() {
        host.markTreeDirty();
    }

    // ── What the cascade last did here ───────────────────────────────────────

    /**
     * The rules the engine last matched and the slots it put here for them, so it can take back exactly those, or
     * resolve the same rules again. An {@code IMPORTANT} slot may as well be a widget's, so its origin cannot tell.
     *
     * <p>It survives a detach. An element moved without it would be matched as if for the first time: its new slots
     * would join its old ones, which would go on winning. Taking the slots back at the detach instead would resolve
     * layout properties on an element whose layout node is already gone. It is spent on the next match.</p>
     */
    @Nullable
    StyleEngine.Applied applied;

    /**
     * Whether the cascade has styled this element before: CSS's before-change style. Its first match applies at once;
     * after that, a property changing transitions even from its initial value, as a {@code :hover} rule setting
     * {@code backdrop-filter} for the first time does.
     */
    boolean cascaded;
    /**
     * The keyword's pixels, at {@code medium} 16, that {@code font-size} comes from, NaN for a length of its own, or 0
     * before any rule has matched.
     */
    float keywordSize;
    /** Set while {@code @starting-style}'s values are put on it, which nothing transitions to. */
    boolean starting;
    /** Set while it comes back into the document: its next style is a first one, whatever it held before. */
    boolean arriving;
    /** Set while it is not rendered, out of the document or under {@code display: none}: shown again, it starts over. */
    boolean unrendered;
    /** Set while the rules go on over a starting style: an {@code inherit} there is where the parent is going. */
    boolean overStarting;
    /** Set while the rules go on an element that will not be rendered: nothing transitions. */
    boolean unseen;

    @Nullable
    private StyleEnvironment environment;

    /** The theme this element is in, and its variables: its own rules', then those it inherits, then the theme's. */
    public StyleEnvironment environment() {
        if (environment != null) return environment;
        Styleable parent = host.inheritsFrom();
        return parent == null ? StyleEnvironment.of(ThemeSet.current().player()) : parent.getStyle().environment();
    }

    /** Whether Java has set {@code p} on it, which wins over the rules about to be put here. */
    boolean isSetByJava(StyleProperty<?> p) {
        List<StyleSlot<?>> given = candidates.get(p);
        if (given == null) return false;
        for (StyleSlot<?> slot : given) {
            if (slot.origin() == StyleOrigin.INLINE || slot.origin() == StyleOrigin.IMPORTANT) return true;
        }
        return false;
    }

    private boolean animated(StyleProperty<?> p) {
        StyleSlot<?> shown = computedSlots.get(p);
        return shown != null && shown.origin() == StyleOrigin.ANIMATION;
    }

    /**
     * Whether a rule or an inline style declares {@code p} {@code !important} here, which beats an animation. A widget's
     * own important write is no declaration.
     */
    public boolean declaredImportant(StyleProperty<?> p) {
        if (applied == null) return false;
        if (p instanceof VariableProperty) return applied.match().important().contains(p.name);
        List<StyleSlot<?>> put = applied.put();
        for (int i = 0; i < put.size(); i++) {
            StyleSlot<?> slot = put.get(i);
            if (slot.property() == p && slot.origin() == StyleOrigin.IMPORTANT) return true;
        }
        return false;
    }

    /** Whether a matched rule gives {@code p} through a {@code var()}. */
    public boolean declaredFromVariables(StyleProperty<?> p) {
        if (applied == null) return false;
        for (StyleEngine.Matched each : applied.match().declarations()) {
            if (each.slot().property() == p && each.value() instanceof DeferredValue) return true;
        }
        return false;
    }

    /** What {@code AnimationEngine} keeps for it while it's out of its document: its Java animations. */
    @Nullable
    public Object keptAnimations;

    /** The environment the engine last worked out, or null before it has. */
    @Nullable
    StyleEnvironment resolvedEnvironment() {
        return environment;
    }

    void setEnvironment(StyleEnvironment environment) {
        this.environment = environment;
    }

    /** What the cascade alone makes of its variables, while an animation shows others; null while none does. */
    @Nullable
    private StyleEnvironment settledEnvironment;
    /** The variables its animations show now, by name; null for the nearly all that animate none. */
    @Nullable
    private Map<String, String> animatedVariables;

    /** Its environment before what its animations show is put over it. */
    @Nullable
    public StyleEnvironment settledEnvironment() {
        return settledEnvironment != null ? settledEnvironment : environment;
    }

    /** {@code settled} as it is shown: its animated variables over it. */
    StyleEnvironment shown(StyleEnvironment settled) {
        settledEnvironment = animatedVariables == null ? null : settled;
        return animatedVariables == null ? settled : settled.showing(animatedVariables);
    }

    /** Shows {@code value} for {@code name} over its rules' own, or with null those again. Whether that changed it. */
    public boolean animateVariable(String name, @Nullable String value) {
        if (value == null) {
            if (animatedVariables == null || animatedVariables.remove(name) == null) return false;
            if (animatedVariables.isEmpty()) animatedVariables = null;
            return true;
        }
        if (animatedVariables == null) animatedVariables = new HashMap<>(4);
        return !value.equals(animatedVariables.put(name, value));
    }

    /** Whether its lines and boxes go to whole pixels: unless {@code pixel-snap: none}. */
    public boolean wholePixels() {
        return computed().get(LayoutProperties.PIXEL_SNAP) != PixelSnap.NONE;
    }

    /** Whether its icons and drawings go to whole pixels too: {@code pixel-snap: auto}. */
    public boolean wholeVectors() {
        return computed().get(LayoutProperties.PIXEL_SNAP) == PixelSnap.AUTO;
    }

    // ── The frozen answer ────────────────────────────────────────────────────

    @Nullable
    private ComputedStyle computedCache;
    @Nullable
    private ComputedStyle computedCacheParent;
    private float computedCacheZoomBase;
    /** The engine, and its {@link StyleEngine#computedRevision()}, that {@link #computedCache} was last checked at. */
    @Nullable
    private StyleEngine checkedBy;
    private long checkedAt;

    /**
     * The cascade's answer as an immutable value — see {@link ComputedStyle}. Cached until this store
     * or an ancestor's changes: the parent's own snapshot is part of the key, so an inherited value
     * that moved above is seen below without anything walking down to say so.
     */
    /** Drops the frozen answer, and tells the document something will read differently. */
    private void dropComputed() {
        computedCache = null;
        StyleEngine engine = host.styleEngine();
        if (engine != null) engine.computedChanged(host);
    }

    // What its own zoom multiplies: the parent's effective zoom; at a root the document's layout zoom; for the
    // document's chrome (a scrollbar) the device scale alone, as Blink's ScaleFromDIP
    private float zoomBase(@Nullable ComputedStyle parentNow) {
        StyleEngine engine = host.styleEngine();
        if (!host.followsPageZoom()) return engine == null ? 1f : engine.deviceScale();
        if (parentNow != null) return parentNow.effectiveZoom();
        return engine == null ? 1f : engine.layoutZoom();
    }

    public ComputedStyle computed() {
        // Read hundreds of times a frame for each element, and checking climbs to the root: once a change is enough
        StyleEngine engine = host.styleEngine();
        long revision = engine == null ? 0L : engine.computedRevision();
        if (engine != null && computedCache != null && checkedBy == engine && checkedAt == revision) return computedCache;
        var parent = host.inheritsFrom();
        ComputedStyle parentNow = parent == null ? null : parent.getStyle().computed();
        float zoomBase = zoomBase(parentNow);
        if (computedCache == null || computedCacheZoomBase != zoomBase) {
            computedCache = ComputedStyle.of(this, parentNow, zoomBase);
            computedCacheParent = parentNow;
            computedCacheZoomBase = zoomBase;
        } else if (computedCacheParent != parentNow) {
            // KEPT when nothing inherited moved: a new parent instance from a hover or a class change on a
            // container must not rebuild, reapply and relayout everything under it.
            if (computedCache.inheritsExplicitly() || !ComputedStyle.sameInherited(computedCacheParent, parentNow)) {
                computedCache = ComputedStyle.of(this, parentNow, zoomBase);
            }
            computedCacheParent = parentNow;
        }
        checkedBy = engine;
        checkedAt = revision;
        return computedCache;
    }
}
