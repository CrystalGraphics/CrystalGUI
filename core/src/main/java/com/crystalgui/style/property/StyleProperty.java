package com.crystalgui.style.property;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;
import java.util.regex.Pattern;

@SuppressWarnings("unchecked")
@Accessors(chain = true)
public class StyleProperty<VALUE> {
    private static final AtomicInteger ID_COUNTER = new AtomicInteger(0);
    
    public final int id;
    public final String name;
    public final Class<VALUE> type;
    public final VALUE initialValue;
    public final ValueParser<VALUE> valueParser;
    /** What {@link #valueParser} reads with: {@link #parsing} narrows it. */
    private ValueParser<VALUE> reading;
    /** @see #write(Object) */
    @Nullable
    private ValueWriter<VALUE> valueWriter;
    @Setter
    @Getter
    private IValueInterpolator<VALUE> interpolator = IValueInterpolator.BINARY;
    // config
    @Setter @Getter
    private boolean allowTransition = false;
    /** Whether the values cannot be blended, so a transition of it needs {@code transition-behavior: allow-discrete}. */
    @Setter @Getter
    private boolean discrete = false;
    /**
     * Whether a negative {@code Float} of this property is no number below zero but stands for something else, as
     * {@code line-height} keeps a height: an animation then leaves it alone, and the interpolator keeps the limits.
     */
    @Setter @Getter
    private boolean negativeCoded = false;
    /** Whether an element with no candidate at any origin for this property falls back to its
     * parent's computed value instead of {@link #initialValue} — e.g. {@code color} in real CSS.
     * Most properties (anything box-model/layout: width, margin, display, position, ...) do not
     * inherit and should leave this false. */
    @Setter @Getter
    private boolean inheritable = false;
    private boolean resetElided = false;
    /**
     * The shorthand an author writes instead of this property's own name, or null when the name is
     * writable directly in a stylesheet.
     *
     * <p>The property still cascades, inherits, interpolates and serialises under its real name —
     * only {@code DeclarationParser} refuses it, so a sheet has one spelling while the engine keeps
     * the two independent values a partial override needs. {@code stroke: red} in a hover rule
     * has to be able to leave the width alone, which a single combined value cannot express.</p>
     */
    @Setter @Getter
    @Nullable
    private String authoredThrough;

    public StyleProperty(String name, Class<VALUE> type, VALUE initialValue, ValueParser<VALUE> valueParser) {
        this.id = ID_COUNTER.getAndIncrement();
        this.name = name;
        this.type = type;
        this.initialValue = initialValue;
        this.reading = valueParser;
        this.valueParser = this::read;
    }

    /** {@code calc(10px + 0.5em)} comes to nothing until the font size is known: read then, by the same parser. */
    private static final Pattern MATH = Pattern.compile("(?i)(?<![\\w-])(calc|min|max|clamp)\\(");

    private StyleValue<VALUE> read(String raw) {
        StyleValue<VALUE> value = reading.parse(raw);
        if (!FontRelative.mentionsEm(raw) || !MATH.matcher(raw).find()) return value;
        if (value instanceof FontRelative<?> relative && relative.isFontRelative()) return value;
        return new FontRelativeValue<>(raw, text -> reading.parse(text).compute());
    }

    /**
     * For a longhand a shorthand resets on nearly every element, such as {@code background-size}: the cascade keeps its
     * initial value only where something else sets the property too.
     *
     * <ul>
     *   <li>Not for an inherited property, nor one whose absence means other than its initial value, as a layout
     *       property's can.</li>
     *   <li>Such a property then takes no Java default ({@code StyleOrigin.DEFAULT}) written after the cascade.</li>
     * </ul>
     */
    public StyleProperty<VALUE> elideReset() {
        resetElided = true;
        return this;
    }

    public boolean isResetElided() {
        return resetElided;
    }

    /** A browser's starting value, where it isn't {@link #initialValue}. */
    @Nullable
    private VALUE webInitial;
    private VALUE webKeywordInitial;

    /**
     * Says it starts somewhere else in a browser. Set where the property is declared.
     *
     * <pre>{@code
     * FLEX_SHRINK = create("flex-shrink", 0f).webInitial(1f);
     * }</pre>
     */
    public StyleProperty<VALUE> webInitial(VALUE value) {
        webInitial = value;
        return this;
    }

    /**
     * What a browser gives a written {@code initial} or {@code unset}, where that isn't what an element saying nothing
     * starts at: a {@code div} is a block, and {@code display: initial} is inline.
     *
     * <pre>{@code
     * INLINE_DISPLAY.webKeywordInitial(InlineDisplay.INLINE);
     * }</pre>
     */
    public StyleProperty<VALUE> webKeywordInitial(VALUE value) {
        webKeywordInitial = value;
        return this;
    }

    public boolean hasKeywordInitial() {
        return webKeywordInitial != null;
    }

    /** What a written {@code initial} is under a browser's values. */
    public VALUE writtenInitial() {
        return webKeywordInitial != null ? webKeywordInitial : initialValue(true);
    }

    /**
     * What it starts at on an element, by which values that element's unsaid properties take.
     *
     * <pre>{@code
     * float shrink = FLEX_SHRINK.initialValue(true);    // 1, as in a browser
     * }</pre>
     *
     * <p>For an element, ask {@code ElementStyle.startingValue}, which knows the values it takes.</p>
     */
    public VALUE initialValue(boolean web) {
        return web && webInitial != null ? webInitial : initialValue;
    }

    public static <T> StyleProperty<T> of(String name, Class<T> type, T initialValue, ValueParser<T> valueParser) {
        return new StyleProperty<>(name, type, initialValue, valueParser);
    }

    public static <T> StyleProperty<T> of(String name, @Nonnull T initialValue, ValueParser<T> valueParser) {
        return new StyleProperty<>(name, (Class<T>) initialValue.getClass(), initialValue, valueParser);
    }


    /**
     * Refuses what the grammar CSS gives this property has no place for, though the value type could hold it. Set where
     * the property is declared, before anything parses with it.
     *
     * <pre>{@code
     * PADDING_TOP.refusing(CssRefusals.NEGATIVE.or(CssRefusals.AUTO));   // padding: -2px, padding: auto
     * }</pre>
     */
    public StyleProperty<VALUE> refusing(Predicate<String> refused) {
        return parsing(parser -> raw -> refused.test(raw) ? StyleValue.of(raw, null) : parser.parse(raw));
    }

    /** Reads through {@code wrap}, given what it read with until now: a keyword of CSS's the value type spells otherwise. */
    public StyleProperty<VALUE> parsing(UnaryOperator<ValueParser<VALUE>> wrap) {
        reading = wrap.apply(reading);
        return this;
    }

    /**
     * <b>This value as CSS its own {@link #valueParser} reads back</b> — the half the engine was missing.
     *
     * <pre>{@code
     * String css = StylePropertyRegistry.COLOR.write(0xFF3574F0);   // "#3574F0FF"
     * }</pre>
     *
     * <p>A property has always known how to read its own CSS, because that is how a stylesheet becomes
     * anything. Nothing knew how to write it, so anything that had to MOVE a value — the wire, the
     * clipboard — needed a codec hand-written against the value's Java type, and fifteen properties
     * never got one. They failed at the moment of use, which is a strange way to learn that a border
     * cannot be copied.</p>
     *
     * <p><b>On the property and not on the type</b>, because the type is not enough to know: {@code color}
     * and {@code z-index} are both {@code Integer} and only one of them writes {@code #RRGGBBAA}. The
     * parser lives here for the same reason, and the two have to agree — so they sit together, and
     * {@code StyleValueRoundTripTest} holds every registered property to writing something its own parser
     * reads back as an equal value.</p>
     *
     * <p>The default is {@link String#valueOf}, which is already right for the numbers and booleans and
     * wrong for everything with a syntax. A subclass overrides it, or a property declared inline states
     * one with {@link #setWriter}.</p>
     */
    public String write(VALUE value) {
        return valueWriter != null ? valueWriter.write(value) : String.valueOf(value);
    }

    /** States how this property writes itself, for one declared without a subclass. @see #write */
    public StyleProperty<VALUE> setWriter(ValueWriter<VALUE> writer) {
        this.valueWriter = writer;
        return this;
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        StyleProperty<?> property = (StyleProperty<?>) o;
        return id == property.id;
    }

    private static final AtomicInteger MADE = new AtomicInteger();
    private final int spread = scattered(MADE.getAndIncrement());

    // Fibonacci hashing: properties made one after another are set together, and side by side they would fill a run
    private static int scattered(int made) {
        int times = made * 0x9E3779B9;
        return times ^ times >>> 15;
    }

    /** Scattered in every bit: where a table keyed by the property itself starts looking. */
    public final int spread() {
        return spread;
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }

    @Override
    public String toString() {
        return name;
    }


    // ── The property-listener API is GONE, with the engine it existed for ───────────────────────
    //
    // `notifyListeners(UIElement, ...)`, `addListener` and `StyleChangeListener`. Retyping them to
    // `Styleable` -- the interface both engines implement -- was tried and did not fit: every
    // listener registered against them called something only a `UIElement` has
    // (`onResizeModeChanged`, `invalidateFocusableChain`, `TaffyBridge::set*`). The mechanism WAS the
    // old cascade's bridge into Taffy, which is why nothing replaced it: `BoxStyle` reads
    // `ComputedStyle` directly, and the two changes that still need a hook go through
    // `UIElement.computedChanged`.
    //
    // Worth a note rather than a silent deletion because this sits in the SHARED `style/` package --
    // one of the few places where "shared" and "survives" came apart.

    @FunctionalInterface
    public interface ValueParser<T> {
        StyleValue<T> parse(String rawValue);
    }

    /** The other direction. @see StyleProperty#write(Object) */
    @FunctionalInterface
    public interface ValueWriter<T> {
        String write(T value);
    }

}
