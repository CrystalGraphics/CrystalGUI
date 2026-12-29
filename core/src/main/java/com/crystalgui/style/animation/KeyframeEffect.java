package com.crystalgui.style.animation;

import java.util.Map;
import java.util.Locale;
import java.util.LinkedHashSet;
import java.util.HashMap;
import com.crystalgui.style.variable.StyleEnvironment;
import com.crystalgui.style.property.CssNumbers;
import com.crystalgui.style.property.ViewportValue;
import com.crystalgui.style.CssMath;
import com.crystalgui.style.property.PropertyAliases;
import com.crystalgui.style.variable.VariableProperty;
import com.crystalgui.style.variable.VarText;
import com.crystalgui.style.variable.DeferredValue;
import com.crystalgraphics.easing.CgEasing;
import com.crystalgraphics.easing.CgEasings;
import com.crystalgui.style.Styleable;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.style.property.Shorthand;
import com.crystalgui.style.property.Shorthands;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.StyleValue;
import com.crystalgui.style.sheet.DeclarationParser;
import com.crystalgui.style.sheet.StyleRule;
import com.crystalgui.style.sheet.SourcePlace;
import com.crystalgui.style.property.CssWide;
import com.crystalgui.style.property.CssWideValue;
import org.jetbrains.annotations.Nullable;

import java.util.regex.Pattern;
import java.util.Set;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * What an animation does to an element: a list of keyframes over a timing, as the web's {@code KeyframeEffect}.
 *
 * <pre>{@code
 * KeyframeEffect effect = new KeyframeEffect(card, List.of(
 *         Keyframe.at(0).set("opacity", "0"), Keyframe.at(1).set("opacity", "1")), EffectTiming.of(300));
 * Animation fade = card.animate(effect);                   // or card.animate(keyframes, timing) for both at once
 * effect.updateTiming(effect.timing().iterations(2));      // changes the animation that is playing it
 * }</pre>
 *
 * <p>A keyframe that leaves a property out takes the element's own value at the ends. An animation's effect, for a CSS
 * animation or transition too, answers {@link #keyframes} and {@link #timing} for what is playing.</p>
 */
public final class KeyframeEffect extends AnimationEffect {

    /** The animation that plays it, which another taking it over leaves with nothing. */
    Animation player;
    private Styleable target;
    @Nullable
    private String pseudoElement;
    /** Its keyframes were set from Java: a transition playing it plays them, as the web's. */
    boolean edited;
    private List<Keyframe> keyframes;
    private Composite composite = Composite.REPLACE;
    private Keyframes compiled;

    public KeyframeEffect(Styleable target, List<Keyframe> keyframes, EffectTiming timing) {
        this(target, null, keyframes, timing);
    }

    /**
     * An effect on {@code target}'s {@code ::before}, {@code ::after} or {@code ::marker}: the web's
     * {@code pseudoElement} option.
     *
     * <pre>{@code
     * card.animate(new KeyframeEffect(card, "::after", List.of(Keyframe.at(1).set("opacity", "0")), EffectTiming.of(300)));
     * }</pre>
     *
     * The pseudo-element must exist when it plays: one with no {@code content} is never made, and playing an effect on
     * it throws, naming it.
     *
     * @throws IllegalArgumentException for a name that is not one of the three
     */
    public KeyframeEffect(Styleable target, @Nullable String pseudoElement, List<Keyframe> keyframes, EffectTiming timing) {
        super(timing);
        this.target = target;
        this.pseudoElement = checkPseudo(pseudoElement);
        this.keyframes = copies(keyframes);
        this.compiled = compile(this.keyframes, composite);
    }

    /** A copy of {@code source}, whose changes are its own: the web's {@code new KeyframeEffect(source)}. */
    public KeyframeEffect(KeyframeEffect source) {
        super(source.timing());
        this.target = source.target;
        this.pseudoElement = source.pseudoElement;
        this.composite = source.composite;
        this.iterationComposite = source.iterationComposite;
        this.keyframes = source.keyframes == null ? null : new ArrayList<>(source.keyframes);
        this.compiled = source.compiled;
    }

    /** An effect over frames already read from {@code @keyframes}: what a CSS animation has. */
    /** What a compiled frame without an easing of its own goes by: {@code animation-timing-function}. */
    private CgEasing unsaid = CgEasings.LINEAR;

    /** The frames and easing as the style now has them, which is nobody's change to hear of. */
    void follow(Keyframes frames, CgEasing easing) {
        if (keyframes != null) return;
        this.compiled = frames;
        this.unsaid = easing;
    }

    static KeyframeEffect over(Styleable target, Keyframes frames, EffectTiming timing) {
        KeyframeEffect out = new KeyframeEffect(target, List.of(), timing);
        out.compiled = frames;
        out.keyframes = null;
        return out.ofPseudo();
    }

    /** A transition's: it holds values, and {@code getKeyframes()} answers their CSS text. */
    private boolean transition;

    KeyframeEffect ofTransition() {
        transition = true;
        return ofPseudo();
    }

    /** One over a pseudo-element's own box, said as the web says it: its originating element and the pseudo. */
    KeyframeEffect ofPseudo() {
        Styleable origin = target.generatedFor();
        String name = origin == null ? null : target.generatedName();
        if (name != null && (name.equals("::before") || name.equals("::after") || name.equals("::marker"))) {
            target = origin;
            pseudoElement = name;
        }
        return this;
    }

    public Styleable target() {
        return target;
    }

    /** Animates another element: from its next play, or at once where {@code Animation.effect(this)} gives it to one. */
    public void target(Styleable value) {
        this.target = value;
        fireChanged();
    }

    /** What each new iteration starts from: the keyframes again, or the end of the one before. */
    private Composite iterationComposite = Composite.REPLACE;

    public Composite iterationComposite() {
        return iterationComposite;
    }

    /**
     * {@link Composite#ACCUMULATE} builds each iteration on the end of the one before, as the web's
     * {@code iterationComposite} does: three turns of 90 degrees come to 270.
     *
     * @throws IllegalArgumentException for {@link Composite#ADD}, which the web does not have here
     */
    public void iterationComposite(Composite value) {
        if (value == Composite.ADD) throw new IllegalArgumentException("iterationComposite is REPLACE or ACCUMULATE");
        this.iterationComposite = value;
        fireChanged();
    }

    /** The pseudo-element it animates, {@code "::before"}, {@code "::after"} or {@code "::marker"}, or null for the target. */
    @Nullable
    public String pseudoElement() {
        return pseudoElement;
    }

    /** Animates {@code target}'s {@code pseudo} from its next play, or the target itself for null. */
    public void pseudoElement(@Nullable String pseudo) {
        this.pseudoElement = checkPseudo(pseudo);
        fireChanged();
    }

    /**
     * What it animates: the target, or the target's pseudo-element.
     *
     * @throws IllegalStateException when the pseudo-element has not been made: it has no {@code content}
     */
    public Styleable effectTarget() {
        if (pseudoElement == null) return target;
        if (target instanceof UIElement element) {
            Styleable made = generated(element);
            // One whose content a rule has only just given it is made by the next style pass, so run it now
            UIDocument document = element.document();
            if (made == null && document != null && document.styles().hasPendingMatches()) {
                document.calculateStyle(0f);
                made = generated(element);
            }
            if (made != null) return made;
        }
        throw new IllegalStateException(target + " has no " + pseudoElement + " to animate: give it a content");
    }

    @Nullable
    private Styleable generated(UIElement element) {
        for (Object child : element.composedChildren()) {
            if (child instanceof Styleable made && pseudoElement.equals(made.generatedName()) && made.generatedFor() == target) {
                return made;
            }
        }
        return null;
    }

    /** The web's names, the legacy single colon as two. */
    @Nullable
    private static String checkPseudo(@Nullable String pseudo) {
        if (pseudo == null) return null;
        String name = pseudo.startsWith("::") ? pseudo.substring(2) : pseudo.startsWith(":") ? pseudo.substring(1) : null;
        if (!"before".equals(name) && !"after".equals(name) && !"marker".equals(name)) {
            throw new IllegalArgumentException("pseudoElement " + pseudo + ": ::before, ::after or ::marker");
        }
        return "::" + name;
    }

    public Composite composite() {
        return composite;
    }

    /** {@code animation-composition} as the style now has it, which is nobody's change to hear of. */
    void followComposite(Composite value) {
        if (value != composite) {
            composite = value;
            if (keyframes != null) compiled = compile(keyframes, value);
        }
    }

    public void composite(Composite value) {
        this.composite = value;
        if (keyframes != null) this.compiled = compile(keyframes, value);
        fireChanged();
    }

    /**
     * The keyframes as the web's {@code getKeyframes()} answers them: each with its {@link Keyframe#computedOffset()} and
     * easing. They are copies; {@link #keyframes(List)} changes the effect's.
     */
    public List<Keyframe> keyframes() {
        if (keyframes != null) {
            List<Keyframe> out = copies(keyframes);
            List<Keyframe> placed = new ArrayList<>(out);
            placed.removeIf(each -> each.phase != null);
            double[] offsets = spread(placed);
            for (int i = 0; i < offsets.length; i++) placed.get(i).computed = offsets[i];
            for (Keyframe each : out) if (each.easing() == null) each.easing(CgEasings.LINEAR);
            if (transition) out.forEach(each -> each.typed().forEach((property, value) -> write(each, property, value)));
            return out;
        }
        return computedKeyframes();
    }

    /**
     * A CSS animation's frames as the web's {@code getKeyframes()} has them: one for each offset, easing and composite,
     * with {@code var()} worked out, and a property a keyframes rule gives no start or end taking the element's own.
     */
    private boolean taken;

    /** No longer its CSS animation's: it answers the frames its rule wrote, with nothing filled in from the element. */
    void takenFromCss() {
        taken = true;
    }

    private List<Keyframe> computedKeyframes() {
        List<Keyframe> out = new ArrayList<>(compiled.frames().size());
        Set<StyleProperty<?>> named = new LinkedHashSet<>();
        for (Keyframes.Frame frame : compiled.frames()) {
            Keyframe each = Keyframe.at(frame.offset());
            each.computed = (double) frame.offset();
            each.phase = frame.phase();
            each.easing(frame.easing() != null ? frame.easing() : unsaid);
            if (frame.composition() != null) each.composite(Composite.valueOf(frame.composition().toUpperCase(Locale.ROOT)));
            for (StyleRule.Declaration declaration : frame.declarations()) {
                if (declaration.property() instanceof VariableProperty) continue;
                named.add(declaration.property());
                put(each, frame, declaration);
            }
            Keyframe alike = null;
            for (Keyframe had : out) {
                if (had.computed.equals(each.computed) && had.phase == each.phase && had.easing().equals(each.easing())
                        && had.composite() == each.composite()) alike = had;
            }
            if (alike == null) {
                out.add(each);
            } else {
                Keyframe into = alike;
                each.text().forEach(into::set);
                each.typed().forEach((property, value) -> set(into, property, value));
            }
        }
        if (!taken) {
            implicit(out, named, 0);
            implicit(out, named, 1);
        }
        return out;
    }

    private void put(Keyframe into, Keyframes.Frame frame, StyleRule.Declaration declaration) {
        StyleValue<?> value = declaration.value();
        if (value instanceof DeferredValue<?> deferred) {
            Map<String, String> own = new HashMap<>();
            for (StyleRule.Declaration each : frame.declarations()) {
                if (each.property() instanceof VariableProperty) own.put(each.property().name, each.value().rawValue);
            }
            StyleEnvironment environment = target.getStyle().environment();
            Object worked = deferred.resolve(own.isEmpty() ? environment : environment.showing(own)).compute();
            if (worked != null) set(into, declaration.property(), worked);
            return;
        }
        into.set(declaration.property().name, value.rawValue);
    }

    /** What no rule gives at {@code offset}, from the element's own style, in a frame of the animation's own easing. */
    private void implicit(List<Keyframe> frames, Set<StyleProperty<?>> named, int offset) {
        Set<StyleProperty<?>> missing = new LinkedHashSet<>(named);
        Keyframe own = null;
        int after = 0;
        for (Keyframe each : frames) {
            if (each.computed > offset || each.phase != null) continue;
            after++;
            if (each.computed != offset) continue;
            missing.removeIf(property -> each.text().containsKey(property.name) || each.typed().containsKey(property));
            if (each.composite() == null && each.easing().equals(unsaid)) own = each;
        }
        if (missing.isEmpty()) return;
        if (own == null) {
            own = Keyframe.at(offset).easing(unsaid).composite(Composite.REPLACE);
            own.computed = (double) offset;
            frames.add(after, own);
        }
        for (StyleProperty<?> property : missing) {
            Object value = target.getStyle().getSettled(property);
            set(own, property, value != null ? value : target.getStyle().startingValue(property));
        }
    }

    @SuppressWarnings("unchecked")
    private static <T> void write(Keyframe into, StyleProperty<T> property, Object value) {
        // A whole number of pixels is written without its ".0", as CSS writes it
        into.text().putIfAbsent(property.name, property.write((T) value).replaceAll("\\.0(?![0-9])", ""));
    }

    @SuppressWarnings("unchecked")
    private static <T> void set(Keyframe into, StyleProperty<T> property, Object value) {
        if (value != null) into.set(property, (T) value);
    }

    /** Replaces the keyframes; the animation playing this takes them from now on. */
    public void keyframes(List<Keyframe> value) {
        edited = true;
        this.keyframes = copies(value);
        this.compiled = compile(keyframes, composite);
        fireChanged();
    }

    Keyframes compiled() {
        return compiled;
    }

    @Override
    double intrinsicDuration() {
        return 0;
    }

    // ── compiling ───────────────────────────────────────────────────────────────────────────────────────────────

    private static List<Keyframe> copies(List<Keyframe> all) {
        List<Keyframe> out = new ArrayList<>(all.size());
        for (Keyframe each : all) out.add(each.copy());
        return out;
    }

    /** The engine's frames for {@code keyframes}: offsets spread, values parsed, in order. */
    private static Keyframes compile(List<Keyframe> all, Composite composite) {
        // One placed by a part of its timeline has no place among the others until the timeline has one
        List<Keyframe> keyframes = new ArrayList<>(all);
        keyframes.removeIf(each -> each.phase != null);
        int count = keyframes.size();
        double[] offsets = spread(keyframes);
        List<Keyframes.Frame> out = new ArrayList<>(count);
        for (Keyframe each : all) if (each.phase != null) out.add(frame(each, each.offset(), each.phase));
        for (int i = 0; i < count; i++) out.add(frame(keyframes.get(i), offsets[i], null));
        out.sort(Comparator.comparingDouble(Keyframes.Frame::offset));
        return new Keyframes("", List.copyOf(out));
    }

    /** Where each falls: those given, and the rest spread evenly between, the ends at 0 and 1. */
    private static double[] spread(List<Keyframe> keyframes) {
        int count = keyframes.size();
        double[] offsets = new double[count];
        Double[] given = new Double[count];
        double last = 0;
        for (int i = 0; i < count; i++) {
            given[i] = keyframes.get(i).offset();
            if (given[i] != null) {
                if (given[i] < last) throw new IllegalArgumentException("keyframe offsets must not go down: " + given[i] + " after " + last);
                last = given[i];
            }
        }
        // The first and last default to 0 and 1; the rest between spread evenly
        if (count > 0 && given[0] == null) given[0] = count == 1 ? 1d : 0d;
        if (count > 1 && given[count - 1] == null) given[count - 1] = 1d;
        for (int i = 0; i < count; i++) {
            if (given[i] != null) {
                offsets[i] = given[i];
                continue;
            }
            int from = i - 1, to = i + 1;
            while (given[to] == null) to++;
            offsets[i] = given[from] + (given[to] - given[from]) * (i - from) / (to - from);
            given[i] = offsets[i];
        }
        return offsets;
    }

    private static Keyframes.Frame frame(Keyframe each, double offset, @Nullable AnimationRange.Phase phase) {
        List<StyleRule.Declaration> declarations = new ArrayList<>();
        // As the web reads a keyframe: a longhand over a shorthand, and a narrower shorthand over a wider, however written
        each.text().entrySet().stream()
                .sorted(Comparator.comparingInt(entry -> -width(entry.getKey())))
                .forEach(entry -> declare(declarations, entry.getKey(), entry.getValue()));
        each.typed().forEach((property, value) -> declarations.add(typed(property, value)));
        String mode = each.composite() == null ? null : each.composite().name().toLowerCase(java.util.Locale.ROOT);
        CgEasing easing = each.easing() == null ? CgEasings.LINEAR : each.easing();
        return new Keyframes.Frame((float) offset, List.copyOf(declarations), easing, mode, phase);
    }

    private static int width(String name) {
        Shorthand shorthand = Shorthands.byName(name);
        return shorthand == null ? 0 : shorthand.longhands().size();
    }

    private static <T> StyleRule.Declaration waiting(StyleProperty<T> property, @Nullable Shorthand shorthand,
                                                     String value) {
        return new StyleRule.Declaration(property, new ViewportValue<>(property, shorthand, value), false);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static StyleRule.Declaration typed(StyleProperty property, Object value) {
        return new StyleRule.Declaration(property, StyleValue.of(property.write(value), value), false);
    }

    private static final Pattern NEEDS_SHEET = Pattern.compile("(?i)\\dem\\b|(?<![\\w-])(?:calc|min|max|clamp)\\(");

    private static final Set<String> ALPHAS = Set.of("opacity", "fill-opacity", "stroke-opacity");

    private static void declare(List<StyleRule.Declaration> into, String name, String value) {
        if (VariableProperty.isName(name)) {
            into.add(new StyleRule.Declaration(VariableProperty.of(name), StyleValue.of(value, value.trim()), false));
            return;
        }
        // CSS's own timing properties take no part in an animation
        if (name.startsWith("transition") || name.startsWith("animation")) return;
        // As a sheet's declaration is read: other spellings, and math that comes to one unit
        String written = value;
        value = PropertyAliases.value(name, CssMath.fold(value));
        Shorthand shorthand = Shorthands.byName(name);
        CssWide keyword = CssWide.of(value);
        if (keyword != null && name.equals("all")) {
            for (StyleProperty<?> each : StylePropertyRegistry.all()) declare(into, each.name, value);
            return;
        }
        // An alpha outside 0..1 is kept to be composed with, and clamped where it is shown
        if (ALPHAS.contains(name)) {
            boolean percent = value.endsWith("%");
            String digits = percent ? value.substring(0, value.length() - 1) : value;
            if (CssNumbers.number(digits)) {
                StyleProperty<?> alpha = StylePropertyRegistry.byName(name);
                float number = Float.parseFloat(digits) / (percent ? 100f : 1f);
                into.add(new StyleRule.Declaration(alpha, StyleValue.of(value, number), false));
                return;
            }
        }
        if (keyword != null) {
            StyleProperty<?> one = shorthand == null ? StylePropertyRegistry.byName(name) : null;
            if (one == null && shorthand == null) throw new IllegalArgumentException("no CSS property '" + name + "'");
            List<StyleProperty<?>> all = one == null ? shorthand.longhands() : List.<StyleProperty<?>>of(one);
            for (StyleProperty<?> each : all) {
                into.add(new StyleRule.Declaration(each, new CssWideValue<>(keyword), false));
            }
            return;
        }
        // A var() waits for the element, as in a sheet
        VarText text = VarText.mayReference(value) ? VarText.parse(value) : null;
        if (text != null && text.hasReferences()) {
            if (shorthand != null) {
                into.addAll(DeferredValue.expand(shorthand, text, false, SourcePlace.INLINE));
                return;
            }
            StyleProperty<?> one = StylePropertyRegistry.byName(name);
            if (one == null) throw new IllegalArgumentException("no CSS property '" + name + "'");
            into.add(deferred(one, text));
            return;
        }
        // em and math are read as a sheet reads them: deferred to the element's font, and held in range
        if (NEEDS_SHEET.matcher(written).find() && !ViewportValue.uses(value)) {
            List<StyleRule.Declaration> read = DeclarationParser.parseBlock(name + ": " + written);
            if (read.isEmpty()) throw new IllegalArgumentException("'" + written + "' is no " + name);
            into.addAll(read);
            return;
        }
        // rem and the viewport's units wait for the document's size, as in a sheet
        if (ViewportValue.uses(value)) {
            if (shorthand != null) {
                if (!shorthand.expand(new ArrayList<>(), ViewportValue.inPixels(value, 800f, 600f, 20f), false)) {
                    throw new IllegalArgumentException("'" + value + "' is no " + name);
                }
                for (StyleProperty<?> each : shorthand.longhands()) into.add(waiting(each, shorthand, value));
                return;
            }
            StyleProperty<?> one = StylePropertyRegistry.byName(name);
            if (one == null) throw new IllegalArgumentException("no CSS property '" + name + "'");
            StyleRule.Declaration waits = waiting(one, null, value);
            if (waits.value().compute() == null) throw new IllegalArgumentException("'" + value + "' is no " + name);
            into.add(waits);
            return;
        }
        if (shorthand != null) {
            if (!shorthand.expand(into, value, false)) throw new IllegalArgumentException("'" + value + "' is no " + name);
            return;
        }
        StyleProperty<?> property = StylePropertyRegistry.byName(name);
        if (property == null) throw new IllegalArgumentException("no CSS property '" + name + "'");
        StyleRule.Declaration made = Shorthand.declaration(property, value, false);
        if (made.value().compute() == null) throw new IllegalArgumentException("'" + value + "' is no " + name);
        into.add(made);
    }

    private static <T> StyleRule.Declaration deferred(StyleProperty<T> property, VarText text) {
        return new StyleRule.Declaration(property, DeferredValue.of(property, text, SourcePlace.INLINE), false);
    }
}
