package com.crystalgui.serialization.style;

import com.crystalgraphics.serialization.CgCodec;
import com.crystalgraphics.serialization.CgCodecException;
import com.crystalgraphics.serialization.CgDynamicOps;
import com.crystalgui.style.CssComments;
import com.crystalgui.style.CssMath;
import com.crystalgui.style.StyleOrigin;
import com.crystalgui.style.Styleable;
import com.crystalgui.style.property.PropertyAliases;
import com.crystalgui.style.property.Shorthand;
import com.crystalgui.style.property.Shorthands;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.StyleSlot;
import com.crystalgui.style.sheet.SourcePlace;
import com.crystalgui.style.sheet.StyleRule;
import com.crystalgui.style.variable.DeferredValue;
import com.crystalgui.style.variable.VarText;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import javax.annotation.Nullable;

/**
 * An element's <b>author-set</b> styles, as a {@code property-name → value} map.
 *
 * <h3>Only INLINE origin travels, and that is the whole design</h3>
 * <p>An element's cascade holds candidates at five origins, and only one of them is worth sending:</p>
 * <ul>
 *   <li>{@code DEFAULT} — written by a widget's own constructor ({@code Button}'s
 *       {@code flex-direction: row}). The client constructs the same widget, so it gets these for
 *       free. Sending them would be pure duplication.</li>
 *   <li>{@code USER_AGENT}/{@code STYLESHEET} — come from sheets, which travel by reference.</li>
 *   <li>{@code IMPORTANT} — runtime state a widget computes about itself ({@code Tab}'s pane
 *       {@code display}, {@code Slider}'s fill weight). The client recomputes them from restored
 *       widget state; sending them would fight the widget's own logic.</li>
 *   <li>{@code ANIMATION} — a transition mid-flight. Transient by definition.</li>
 *   <li><b>{@code INLINE}</b> — what the UI's author wrote. Nothing else can reproduce it, so this
 *       is exactly what has to be sent.</li>
 * </ul>
 *
 * <p>The upshot is that a typical widget serializes <em>no</em> styles at all, and only what an
 * author explicitly set on it travels.</p>
 *
 * <h3>A switched-off declaration travels as the comment it is</h3>
 * <p>{@code "color": "/* #FFF8CB *}{@code /"} is a declaration switched off where it stands, and
 * {@code "text-shadow": "#000 0 1px 2px /* , #F00 0 0 4px *}{@code /"} one holding a switched-off layer: the element's
 * {@link com.crystalgui.style.ElementStyle#inlineText written text} is sent in place of its value, and decoding
 * applies what is left once the comments are stripped.</p>
 *
 * <h3>Shorthands</h3>
 * <p>A description may name a shorthand, {@code "gap": "8px 4px"}, and each longhand it sets is set inline. A longhand
 * written beside it wins. It is written back as its longhands, or as itself where it names a variable.</p>
 *
 * <h3>Variables</h3>
 * <p>A name that starts with {@code --} is a variable, and any value may use one:</p>
 * <pre>{@code
 * "style": { "--gold": "#C9A15A", "color": "var(--gold)", "border-top-color": "var(--line, #444444)" }
 * }</pre>
 * <p>Both are written back as they were, not as what they came to. A server sends them without working them out, as it
 * has no theme.</p>
 */
public final class InlineStyleCodec {

    private InlineStyleCodec() {
    }

    /**
     * An element's inline style as a codec: encoded as the map {@link #encode} writes (empty when there is none), and
     * decoded <b>into</b> an element, every property added at {@code INLINE} origin and anything else left as it is.
     *
     * <pre>{@code
     * InlineStyleCodec.CODEC.decode(CgJsonOps.INSTANCE, description, node);   // merged into node's inline style
     * }</pre>
     *
     * <ul>
     *   <li>A plain {@code decode(ops, in)} throws: there is no element to make. Pass the target.</li>
     *   <li>To restore a remembered state rather than add to it, {@link #replace}.</li>
     * </ul>
     */
    public static final CgCodec<Styleable> CODEC = new CgCodec<Styleable>() {
        @Override
        public <T> T encode(CgDynamicOps<T> ops, Styleable element) {
            T encoded = InlineStyleCodec.encode(ops, element);
            return encoded != null ? encoded : ops.createMap(Collections.<T, T>emptyMap());
        }

        @Override
        public <T> Styleable decode(CgDynamicOps<T> ops, T input) {
            throw new CgCodecException("An inline style decodes into an element: decode(ops, in, element)");
        }

        @Override
        public <T> Styleable decode(CgDynamicOps<T> ops, T input, @Nullable Styleable element) {
            if (element == null) return decode(ops, input);
            merge(ops, input, element);
            return element;
        }
    };

    /** Encodes {@code element}'s INLINE-origin candidates. Returns {@code null} when there are none,
     * so the caller can omit the field entirely rather than writing an empty map; {@link #CODEC} writes the empty map. */
    public static <T> T encode(CgDynamicOps<T> ops, Styleable element) {
        // Sorted by property name so the encoding is a function of the element alone. The cascade
        // stores candidates in a HashMap, whose iteration order varies between JVM runs — and these
        // descriptions are content-addressed, so an unstable order would produce an unstable hash
        // and silently defeat the client's cache.
        Map<String, T> byName = new TreeMap<>();
        for (var entry : element.getStyle().candidates.entrySet()) {
            for (StyleSlot<?> slot : entry.getValue()) {
                // One that is unset is written below, as the text it comes from
                if (slot.origin() == StyleOrigin.INLINE && !slot.unset()) {
                    byName.put(slot.property().name, encodeSlot(ops, slot));
                }
            }
        }
        for (StyleProperty<?> property : element.getStyle().inlineDeferredProperties()) {
            // A shorthand's var() is written as the shorthand: its text is no value of one longhand
            String shorthand = element.getStyle().inlineDeferredShorthand(property);
            byName.put(shorthand != null ? shorthand : property.name,
                    ops.createString(element.getStyle().inlineDeferredText(property)));
        }
        element.getStyle().inlineVariables().forEach((name, value) -> byName.put(name, ops.createString(value)));
        for (StyleProperty<?> property : element.getStyle().inlineTextProperties()) {
            byName.put(property.name, ops.createString(element.getStyle().inlineText(property)));
        }
        if (byName.isEmpty()) return null;

        Map<T, T> out = new LinkedHashMap<>();
        for (Map.Entry<String, T> entry : byName.entrySet()) out.put(ops.createString(entry.getKey()), entry.getValue());
        return ops.createMap(out);
    }

    @SuppressWarnings("unchecked")
    private static <T, V> T encodeSlot(CgDynamicOps<T> ops, StyleSlot<V> slot) {
        StyleProperty<V> property = slot.property();
        // EVERY property has one now: a codec is built from the property's own parser and writer, so
        // there is no longer a class of style that cannot be sent. @see StyleValueCodecs
        return StyleValueCodecs.forProperty(property).encode(ops, slot.value());
    }

    /**
     * Makes the element's inline style <b>exactly</b> the encoded map, dropping anything else it holds.
     *
     * <p>{@link #CODEC}'s decode merges, which is right for a description that adds to what is there and
     * wrong for anything that has to restore a remembered state: undoing an edit that ADDED a property
     * would write back the old values and leave the new property standing. In the builder that read as
     * "Ctrl+Z did nothing" on the first transform or the first resize of a node with no inline style —
     * the visible half of the edit was the added property, and it was the half undo could not reach.</p>
     *
     * <pre>{@code
     * InlineStyleCodec.replace(CgJsonOps.INSTANCE, remembered, node);   // exactly `remembered`
     * }</pre>
     */
    public static <T> void replace(CgDynamicOps<T> ops, T encoded, Styleable element) {
        element.getStyle().clearInline();
        merge(ops, encoded, element);
    }

    private static <T> void merge(CgDynamicOps<T> ops, T encoded, Styleable element) {
        // THE VARIABLES FIRST, in whatever order they are written: the values after them may use them.
        for (var entry : ops.getMapValue(encoded).entrySet()) {
            String name = ops.getStringValue(entry.getKey());
            if (!name.startsWith("--")) continue;
            try {
                element.getStyle().setInlineVariable(name, ops.getStringValue(entry.getValue()));
            } catch (IllegalArgumentException refused) {
                throw new CgCodecException("In an element description: " + refused.getMessage());
            }
        }
        // Shorthands next, so a longhand written beside one wins
        for (var entry : ops.getMapValue(encoded).entrySet()) {
            String name = ops.getStringValue(entry.getKey());
            Shorthand shorthand = name.startsWith("--") ? null : Shorthands.byName(name);
            if (shorthand != null) expand(shorthand, writtenText(ops, entry.getValue()), element);
        }
        for (var entry : ops.getMapValue(encoded).entrySet()) {
            String name = ops.getStringValue(entry.getKey());
            if (name.startsWith("--") || Shorthands.byName(name) != null) continue;
            StyleProperty<Object> property = StylePropertyRegistry.byName(name);
            if (property == null) {
                throw new CgCodecException("Unknown style property '" + name + "' in an element description");
            }
            CgCodec<Object> codec = StyleValueCodecs.forProperty(property);
            if (codec == null) {
                throw new CgCodecException("Style property '" + name + "' has no value codec — "
                        + "the sender should not have been able to encode it");
            }
            String written = writtenText(ops, entry.getValue());
            boolean off = written != null && CssComments.has(written);
            String live = off ? CssComments.strip(written).trim() : written;
            DeferredValue<Object> named;
            try {
                named = live == null ? null : DeferredValue.inline(property, live);
            } catch (IllegalArgumentException refused) {
                throw new CgCodecException("In an element description: " + refused.getMessage());
            }
            if (named != null) {
                element.getStyle().putInlineDeferred(property, named, written);
                continue;
            }
            if (off) {
                // SWITCHED OFF WHERE IT STANDS: what is left of it is applied, and the text is kept for the save.
                element.getStyle().removeCandidates(property, slot -> slot.origin() == StyleOrigin.INLINE);
                if (!live.isEmpty()) {
                    element.getStyle().replaceOrPutCandidate(property,
                            StyleSlot.of(property, StyleOrigin.INLINE, 0, 0L, codec.decode(ops, ops.createString(live))));
                }
                element.getStyle().setInlineText(property, written);
                continue;
            }
            element.getStyle().replaceOrPutCandidate(property,
                    StyleSlot.of(property, StyleOrigin.INLINE, 0, 0L, codec.decode(ops, entry.getValue())));
            // A PLAIN VALUE RETIRES THE WRITTEN TEXT: one equal to what the text was written for would keep it, and the
            // next save would put back a comment this description no longer holds.
            element.getStyle().setInlineText(property, null);
        }
    }

    /** A shorthand's longhands, each set inline, as a stylesheet expands one. */
    @SuppressWarnings("unchecked")
    private static void expand(Shorthand shorthand, @Nullable String written, Styleable element) {
        String live = written == null ? null : CssComments.strip(written).trim();
        if (live != null && live.isEmpty()) return;
        List<StyleRule.Declaration> declared = new ArrayList<>();
        VarText text = live != null && VarText.mayReference(live) ? VarText.parse(live) : null;
        if (text != null && text.hasReferences()) {
            declared = DeferredValue.expand(shorthand, text, false, SourcePlace.INLINE);
        } else if (live == null || !shorthand.expand(declared,
                PropertyAliases.value(shorthand.name(), CssMath.fold(live)), false)) {
            throw new CgCodecException("'" + shorthand.name() + "' does not take " + written + " in an element description");
        }
        for (StyleRule.Declaration each : declared) {
            StyleProperty<Object> property = (StyleProperty<Object>) each.property();
            if (each.value() instanceof DeferredValue<?> deferred) {
                element.getStyle().putInlineDeferred(property, (DeferredValue<Object>) deferred, live);
                continue;
            }
            Object value = each.value().compute();
            if (value == null) {
                throw new CgCodecException("'" + shorthand.name() + "' does not take " + written + " in an element description");
            }
            element.getStyle().replaceOrPutCandidate(property, StyleSlot.of(property, StyleOrigin.INLINE, 0, 0L, value));
            element.getStyle().setInlineText(property, null);
        }
    }

    /** The value as a string when it is one; a codec may write a value some other way. */
    @Nullable
    private static <T> String writtenText(CgDynamicOps<T> ops, T value) {
        try {
            return ops.getStringValue(value);
        } catch (RuntimeException notAString) {
            return null;
        }
    }
}
