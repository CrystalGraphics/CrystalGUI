package com.crystalgui.style.variable;

import com.crystalgui.style.property.ViewportValue;
import com.crystalgui.style.CssMath;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.style.property.Shorthand;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StyleValue;
import com.crystalgui.style.sheet.SourcePlace;
import com.crystalgui.style.sheet.StyleRule;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * A declared value that names a {@code var()}, so it is a different value wherever its variables differ.
 *
 * <pre>{@code
 * StyleValue<Integer> value = DeferredValue.of(COLOR, VarText.parse("var(--gold, #FFF)"), place);
 * ((DeferredValue<Integer>) value).resolve(environment);   // the parsed colour there, or null when it is invalid
 * }</pre>
 *
 * <p>Null from {@link #resolve} is CSS's invalid at computed-value time: a variable with no value and no fallback, or
 * text its property does not take. Its declaration still wins the cascade and unsets the property. {@link #compute()},
 * for a caller with no element, is what its fallbacks come to.</p>
 *
 * <p>A shorthand that names a {@code var()} cannot be expanded until its text is known, so each of its longhands is one
 * of these over a shared expansion. That is ported from Blink's {@code CSSPendingSubstitutionValue} and
 * {@code StyleCascade::ResolvePendingSubstitution} ({@code style_cascade.cc}, BSD-3-Clause).</p>
 */
public abstract class DeferredValue<T> extends StyleValue<T> {

    private DeferredValue(String written) {
        super(written);
    }

    /** {@code text} as a value of {@code property}. */
    public static <T> DeferredValue<T> of(StyleProperty<T> property, VarText text, SourcePlace place) {
        return new Single<>(property, text, place);
    }

    /**
     * {@code css} as an inline value of {@code property}, or null when it names no variable.
     *
     * @param css the live part, with no comments
     * @throws IllegalArgumentException for a malformed {@code var()}
     */
    @Nullable
    public static <T> DeferredValue<T> inline(StyleProperty<T> property, String css) {
        if (!VarText.mayReference(css)) return null;
        VarText text = VarText.parse(css);
        if (text == null) throw new IllegalArgumentException("a malformed var() in " + property.name + ": " + css);
        return text.hasReferences() ? of(property, text, SourcePlace.INLINE) : null;
    }

    /** {@code text} as {@code shorthand}'s value: one declaration of every longhand it sets. */
    public static List<StyleRule.Declaration> expand(Shorthand shorthand, VarText text, boolean important,
                                                     SourcePlace place) {
        Expansion expansion = new Expansion(shorthand, text, place);
        List<StyleRule.Declaration> out = new ArrayList<>();
        for (StyleProperty<?> longhand : shorthand.longhands()) {
            out.add(new StyleRule.Declaration(longhand, new Longhand<>(longhand, expansion), important));
        }
        return out;
    }

    /** This value with {@code environment}'s variables, or null when it is invalid there. */
    @Nullable
    public abstract StyleValue<T> resolve(StyleEnvironment environment);

    /** The shorthand this is one longhand of, whose text it is; null when the text is the property's own. */
    @Nullable
    public String shorthand() {
        return null;
    }

    /** Every variable it names, its fallbacks' included. */
    public abstract List<String> names();

    /** Whether it can come out differently when the document's size does. */
    public abstract boolean readsScreen();

    /**
     * Says why this is invalid in {@code environment}, the first time it is asked. Apart from {@link #resolve}, which
     * is also used ahead of time, where no element has those variables yet.
     */
    public abstract void reportInvalid(StyleEnvironment environment);

    @Override
    @Nullable
    protected T doCompute(String written) {
        StyleValue<T> resolved = resolve(StyleEnvironment.EMPTY);
        return resolved == null ? null : resolved.compute();
    }

    private static final class Single<T> extends DeferredValue<T> {
        private final StyleProperty<T> property;
        private final VarText text;
        private final SourcePlace place;
        private final InputCache<StyleValue<T>> results;

        Single(StyleProperty<T> property, VarText text, SourcePlace place) {
            super(text.text());
            this.property = property;
            this.text = text;
            this.place = place;
            results = new InputCache<>(text, said -> {
                // Screen units and sibling-index() wait for the element, as written without var()
                StyleValue<T> value = place != SourcePlace.INLINE && ViewportValue.uses(said)
                        ? new ViewportValue<>(property, null, said) : property.valueParser.parse(CssMath.fold(said));
                return value.compute() == null ? null : value;
            });
        }

        @Override
        public List<String> names() {
            return text.names();
        }

        @Override
        public boolean readsScreen() {
            return text.readsScreen();
        }

        @Override
        public void reportInvalid(StyleEnvironment environment) {
            if (reportOnce()) report(place, property.name, text, environment);
        }

        @Override
        @Nullable
        public StyleValue<T> resolve(StyleEnvironment environment) {
            return results.get(environment);
        }
    }

    /** A shorthand's longhands for each set of variables, expanded once for all of them. */
    private static final class Expansion {
        final Shorthand shorthand;
        final VarText text;
        final SourcePlace place;
        final InputCache<Map<StyleProperty<?>, StyleValue<?>>> results;
        final AtomicBoolean reported = new AtomicBoolean();

        Expansion(Shorthand shorthand, VarText text, SourcePlace place) {
            this.shorthand = shorthand;
            this.text = text;
            this.place = place;
            results = new InputCache<>(text, said -> {
                Map<StyleProperty<?>, StyleValue<?>> out = new IdentityHashMap<>();
                // As a Single's: each longhand waits for the element, where the shorthand takes the text at all
                if (place != SourcePlace.INLINE && ViewportValue.uses(said)) {
                    for (StyleProperty<?> longhand : shorthand.longhands()) {
                        StyleValue<?> value = new ViewportValue<>(longhand, shorthand, said);
                        if (value.compute() == null) return null;
                        out.put(longhand, value);
                    }
                    return out;
                }
                List<StyleRule.Declaration> declared = new ArrayList<>();
                boolean valid = shorthand.expand(declared, CssMath.fold(said), false);
                for (StyleRule.Declaration each : declared) {
                    valid &= each.value().compute() != null;
                    out.put(each.property(), each.value());
                }
                return valid ? out : null;
            });
        }
    }

    private static final class Longhand<T> extends DeferredValue<T> {
        private final StyleProperty<T> property;
        private final Expansion expansion;

        Longhand(StyleProperty<T> property, Expansion expansion) {
            super(expansion.text.text());
            this.property = property;
            this.expansion = expansion;
        }

        @Override
        public String shorthand() {
            return expansion.shorthand.name();
        }

        @Override
        @Nullable
        @SuppressWarnings("unchecked")
        public StyleValue<T> resolve(StyleEnvironment environment) {
            Map<StyleProperty<?>, StyleValue<?>> all = expansion.results.get(environment);
            return all == null ? null : (StyleValue<T>) all.get(property);
        }

        @Override
        public List<String> names() {
            return expansion.text.names();
        }

        @Override
        public boolean readsScreen() {
            return expansion.text.readsScreen();
        }

        @Override
        public void reportInvalid(StyleEnvironment environment) {
            if (!expansion.reported.compareAndSet(false, true)) return;
            report(expansion.place, expansion.shorthand.name(), expansion.text, environment);
        }
    }

    private static void report(SourcePlace place, String property, VarText text, StyleEnvironment environment) {
        String said = text.substitute(environment::get);
        if (said != null) {
            CrystalGuiCore.LOGGER.warn("{} is '{}', which the property does not take", place.of(property), said);
            return;
        }
        List<String> missing = new ArrayList<>();
        for (String name : text.names()) {
            if (environment.get(name) == null) missing.add("'" + name + "'");
        }
        CrystalGuiCore.LOGGER.warn("{} uses {}, which nothing sets", place.of(property), String.join(" and ", missing));
    }
}
