package com.crystalgui.style;

import com.crystalgui.style.property.layout.WritingMode;
import com.crystalgui.style.property.visual.text.TextEmphasis;
import dev.vfyjxf.taffy.style.AlignItems;
import com.crystalgui.style.property.visual.Overflow;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.style.property.StyleSlot;
import com.crystalgui.style.property.CssWide;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.visual.compat.WebCompat;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.color.StyleColor;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import javax.annotation.Nullable;

/**
 * The cascade's answer for one element, frozen: every property has a value, and the value does not
 * move under a reader.
 *
 * <p>{@link ElementStyle#getComputed} answers {@code null} for a property nothing wrote, because the
 * initial value is not a candidate (audit §5 S6, row 84) — so an element nobody touched reports
 * neither {@code FLEX} nor {@code NONE}, and a reader that forgets the fallback is a null pointer in
 * the frame loop (the {@code OVERFLOW} listener row). Here a property that nothing wrote answers its
 * initial, an inheritable one that nothing wrote answers what its parent computed, and the map is
 * taken once and never mutated: what the box tree and the paint pass read is an immutable output of
 * the cascade, as Blink's {@code ComputedStyle} is, not a live view of a store that a transition tick
 * may be writing.</p>
 *
 * <p>Built on demand by {@link ElementStyle#computed()} and cached until the store changes, so the
 * cost is one map per element per change rather than per read.</p>
 */
public final class ComputedStyle {

    private static final StyleProperty<?>[] NONE_INHERITED = new StyleProperty<?>[0];
    private static final ComputedStyle INITIAL = new ComputedStyle(Collections.emptyMap(), NONE_INHERITED, 1f);

    private final Map<StyleProperty<?>, Object> values;
    /** The inheritable properties {@code values} holds: far fewer than there are, and all a child has to look at. */
    private final StyleProperty<?>[] inherited;
    private final float effectiveZoom;
    /** Whether what nothing set starts at a browser's value. */
    private boolean web, webInside;

    private ComputedStyle(Map<StyleProperty<?>, Object> values, StyleProperty<?>[] inherited, float effectiveZoom) {
        this.values = values;
        this.inherited = inherited;
        this.effectiveZoom = effectiveZoom;
    }

    /** A style with every property at its initial — what a detached, unstyled node computes. */
    public static ComputedStyle initial() {
        return INITIAL;
    }

    /** Only its {@code color-scheme}: what a page inside an app inherits. */
    private ComputedStyle schemeAlone() {
        Object scheme = values.get(WebCompat.COLOR_SCHEME);
        return scheme == null ? new ComputedStyle(Collections.emptyMap(), NONE_INHERITED, 1f)
                : new ComputedStyle(Collections.singletonMap(WebCompat.COLOR_SCHEME, scheme), new StyleProperty<?>[] {WebCompat.COLOR_SCHEME}, 1f);
    }

    /**
     * Snapshots {@code style}: computed slots first, then inheritance for what has none. Walks what the element has
     * candidates for and what it can inherit, not every registered property: the same answer, built once per element
     * per change, and opening a large panel builds thousands.
     */
    static ComputedStyle of(ElementStyle style, @Nullable ComputedStyle inheritFrom, float zoomBase) {
        if (inheritFrom != null && style.startsPage()) inheritFrom = inheritFrom.schemeAlone();
        Map<StyleProperty<?>, Object> out = new HashMap<>();
        Set<StyleProperty<?>> registered = registered();
        List<StyleProperty<?>> asked = null;
        boolean explicit = false;
        // Those of its own among the inheritable, and whether they add to the parent's
        List<StyleProperty<?>> own = null;
        for (StyleProperty<?> property : style.candidates.keySet()) {
            if (!registered.contains(property)) continue;
            StyleSlot<?> slot = style.computeCandidateSlot(property);
            if (slot == null) continue;
            if (slot.value() != null) {
                out.put(property, slot.value());
                if (property.isInheritable()
                        && (inheritFrom == null || !inheritFrom.values.containsKey(property))) {
                    if (own == null) own = new ArrayList<>();
                    own.add(property);
                }
            } else if (slot.wide() == CssWide.INHERIT && !property.isInheritable()) {
                explicit = true;
                if (asked == null) asked = new ArrayList<>();
                asked.add(property);
            }
        }
        if (inheritFrom != null && asked != null) {
            for (StyleProperty<?> property : asked) {
                Object value = inheritFrom.values.get(property);
                if (value != null) out.put(property, value);
            }
        }
        if (inheritFrom != null) {
            for (StyleProperty<?> property : inheritFrom.inherited) {
                if (!out.containsKey(property)) out.put(property, inheritFrom.values.get(property));
            }
        }
        // CSS's `legacy`: a box with no `justify-items` of its own takes its parent's
        if (inheritFrom != null && inheritFrom.values.get(LayoutProperties.JUSTIFY_ITEMS) instanceof AlignItems above
                && (above == AlignItems.LEGACY_LEFT || above == AlignItems.LEGACY_RIGHT || above == AlignItems.LEGACY_CENTER)) {
            Object justify = out.get(LayoutProperties.JUSTIFY_ITEMS);
            if (justify == null || justify == AlignItems.AUTO) out.put(LayoutProperties.JUSTIFY_ITEMS, above);
        }
        // The web's pairing, so only where the web's values were chosen: it clips what an app lets stick out
        if (style.webDefaultsInside()) scrollBothAxes(out);
        sesameDownTheLine(out);
        Object zoom = out.get(StylePropertyRegistry.ZOOM);
        // The parent's array itself where this element adds no name to it: most elements
        StyleProperty<?>[] inherited = inheritFrom == null ? NONE_INHERITED : inheritFrom.inherited;
        if (own != null) {
            int from = inherited.length;
            inherited = Arrays.copyOf(inherited, from + own.size());
            for (int i = 0; i < own.size(); i++) inherited[from + i] = own.get(i);
        }
        ComputedStyle made = new ComputedStyle(Collections.unmodifiableMap(out), inherited,
                zoom == null ? zoomBase : zoomBase * (Float) zoom);
        made.inheritsExplicitly = explicit;
        made.web = style.webDefaults();
        made.webInside = style.webDefaultsInside();
        return made;
    }

    /**
     * Device pixels per CSS pixel for this element: the document's layout zoom (screen, desktop and page) times every
     * {@code zoom} from the root down, as Blink's {@code EffectiveZoom}. Its lengths lay out at this many device pixels
     * each.
     *
     * <pre>{@code
     * float device = style.effectiveZoom() * cssPixels;
     * }</pre>
     */
    /** A mark with no shape named is a sesame in vertical text, as CSS has it; a circle otherwise. */
    private static void sesameDownTheLine(Map<StyleProperty<?>, Object> out) {
        if (!(out.get(StylePropertyRegistry.TEXT_EMPHASIS_STYLE) instanceof TextEmphasis.Style marks)) return;
        boolean open = marks.css().equals("open");
        if (!open && !marks.css().equals("filled")) return;
        if (!(out.get(LayoutProperties.WRITING_MODE) instanceof WritingMode mode) || mode == WritingMode.HORIZONTAL_TB) return;
        out.put(StylePropertyRegistry.TEXT_EMPHASIS_STYLE, open ? OPEN_SESAME : FILLED_SESAME);
    }

    private static final TextEmphasis.Style OPEN_SESAME = TextEmphasis.Style.parse("open sesame");
    private static final TextEmphasis.Style FILLED_SESAME = TextEmphasis.Style.parse("filled sesame");

    /** Beside an axis that scrolls, {@code visible} computes to {@code auto}; {@code clip} stays, as in Chrome. */
    private static void scrollBothAxes(Map<StyleProperty<?>, Object> out) {
        Object x = out.get(StylePropertyRegistry.OVERFLOW_X), y = out.get(StylePropertyRegistry.OVERFLOW_Y);
        boolean across = x != null && ((Overflow) x).isScrollContainer(), down = y != null && ((Overflow) y).isScrollContainer();
        if (across == down || (across ? y : x) == Overflow.CLIP) return;
        out.put(across ? StylePropertyRegistry.OVERFLOW_Y : StylePropertyRegistry.OVERFLOW_X, Overflow.AUTO);
    }

    public float effectiveZoom() {
        return effectiveZoom;
    }

    /**
     * Whether a child computed under {@code a} computes the same under {@code b}: every inheritable property
     * equal. What lets a parent's restyle that touched nothing inherited leave its whole subtree's styles, and
     * so their boxes and layout, alone.
     */
    static boolean sameInherited(@Nullable ComputedStyle a, @Nullable ComputedStyle b) {
        if (a == b) return true;
        if (a == null || b == null || a.effectiveZoom != b.effectiveZoom) return false;
        // Equal counts and every one of a's equal in b: the two hold the same names
        if (a.inherited.length != b.inherited.length) return false;
        for (StyleProperty<?> property : a.inherited) {
            if (!Objects.equals(a.values.get(property), b.values.get(property))) return false;
        }
        return true;
    }

    @Nullable
    private static volatile Set<StyleProperty<?>> registered;

    /** Every registered property, by identity. Read after registration, which is done by the time anything computes. */
    private static Set<StyleProperty<?>> registered() {
        Set<StyleProperty<?>> known = registered;
        if (known == null) {
            Set<StyleProperty<?>> found = Collections.newSetFromMap(new IdentityHashMap<>());
            found.addAll(StylePropertyRegistry.all());
            registered = known = Collections.unmodifiableSet(found);
        }
        return known;
    }

    private boolean inheritsExplicitly;

    /**
     * Whether {@code a} and {@code b} hold the same values but for {@code except}: Blink's compositing-only style
     * difference, for a box whose transform and opacity only move its composite. Walks every value: ask only where the
     * answer saves a repaint.
     */
    public static boolean sameExcept(ComputedStyle a, ComputedStyle b, StyleProperty<?>[] except) {
        if (a.effectiveZoom != b.effectiveZoom || a.web != b.web || a.webInside != b.webInside) return false;
        int skippedA = 0, skippedB = 0;
        for (StyleProperty<?> each : except) {
            if (a.values.containsKey(each)) skippedA++;
            if (b.values.containsKey(each)) skippedB++;
        }
        if (a.values.size() - skippedA != b.values.size() - skippedB) return false;
        for (Map.Entry<StyleProperty<?>, Object> entry : a.values.entrySet()) {
            StyleProperty<?> property = entry.getKey();
            if (excepted(property, except)) continue;
            if (!Objects.equals(entry.getValue(), b.values.get(property))) return false;
        }
        return true;
    }

    private static boolean excepted(StyleProperty<?> property, StyleProperty<?>[] except) {
        for (StyleProperty<?> each : except) if (each == property) return true;
        return false;
    }

    /** Whether a property that does not inherit was written {@code inherit}, so any new parent style rebuilds this one. */
    boolean inheritsExplicitly() {
        return inheritsExplicitly;
    }

    /** The value — never null for a property whose initial is not. */
    @SuppressWarnings("unchecked")
    public <T> T get(StyleProperty<T> property) {
        Object value = values.get(property);
        return value != null ? (T) value : property.initialValue(property.isInheritable() ? webInside : web);
    }

    /** Whether its element takes a browser's starting values. @see CssDefaults */
    public boolean webDefaults() {
        return web;
    }

    /**
     * A colour that may be {@code currentcolor}, as the ARGB to paint: resolved against this element's
     * {@code color}. {@code int ring = style.argb(BORDER_TOP_COLOR);}
     */
    public int argb(StyleProperty<StyleColor> property) {
        return get(property).resolve(get(StylePropertyRegistry.COLOR));
    }

    /** Whether something (a rule, an inline write, inheritance) decided this, as opposed to the initial. */
    public boolean isSet(StyleProperty<?> property) {
        return values.containsKey(property);
    }

    public Set<StyleProperty<?>> setProperties() {
        return values.keySet();
    }

    @Override
    public String toString() {
        return "ComputedStyle" + values.keySet();
    }
}
