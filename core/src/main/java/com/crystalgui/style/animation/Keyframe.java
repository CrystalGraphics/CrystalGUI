package com.crystalgui.style.animation;

import com.crystalgraphics.easing.CgEasing;
import com.crystalgui.style.property.StyleProperty;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * One keyframe of a {@link KeyframeEffect}: an offset, the easing and composite that start there, and the values.
 *
 * <pre>{@code
 * Keyframe.at(0).set("opacity", "0").set("transform", "translateY(8px)");
 * Keyframe.at(1).set(StylePropertyRegistry.OPACITY, 1f).easing(CgEasings.cubicBezier(0.2, 0, 0, 1));
 * Keyframe.of().set("color", "gold");           // no offset: spaced evenly with the others that have none
 * }</pre>
 *
 * <p>A value is CSS text, a longhand or a shorthand, or typed for a longhand. Not a copy: each setter changes this keyframe.</p>
 */
public final class Keyframe {

    @Nullable
    private Double offset;
    @Nullable
    private CgEasing easing;
    @Nullable
    private Composite composite;
    private final Map<String, String> text = new LinkedHashMap<>();
    private final Map<StyleProperty<?>, Object> typed = new LinkedHashMap<>();

    private Keyframe(@Nullable Double offset) {
        this.offset = offset;
    }

    /** A keyframe with no offset yet. */
    public static Keyframe of() {
        return new Keyframe(null);
    }

    /** A keyframe at {@code offset}, 0 to 1. */
    public static Keyframe at(double offset) {
        if (!(offset >= 0 && offset <= 1)) throw new IllegalArgumentException("keyframe offset " + offset + " is not 0 to 1");
        return new Keyframe(offset);
    }

    @Nullable
    public Double offset() {
        return offset;
    }

    public Keyframe offset(@Nullable Double value) {
        if (value != null && !(value >= 0 && value <= 1)) throw new IllegalArgumentException("keyframe offset " + value + " is not 0 to 1");
        this.offset = value;
        return this;
    }

    /** The easing from this keyframe to the next, or null for the effect's own ({@code linear} for a script's). */
    @Nullable
    public CgEasing easing() {
        return easing;
    }

    public Keyframe easing(@Nullable CgEasing value) {
        this.easing = value;
        return this;
    }

    @Nullable
    public Composite composite() {
        return composite;
    }

    public Keyframe composite(@Nullable Composite value) {
        this.composite = value;
        return this;
    }

    /** {@code property} ({@code "opacity"}, {@code "margin"}) as CSS writes it. */
    public Keyframe set(String property, String value) {
        text.put(property, value);
        return this;
    }

    public <T> Keyframe set(StyleProperty<T> property, T value) {
        typed.put(property, value);
        return this;
    }

    /** The CSS text values, by property name. */
    public Map<String, String> text() {
        return text;
    }

    /** The typed values, by property. */
    public Map<StyleProperty<?>, Object> typed() {
        return typed;
    }

    /**
     * Keyframes written a property at a time, as the web's property-indexed form ({@code { opacity: [0, 1] }}): each
     * property's values spread evenly from start to end, those that land at the same point made one keyframe.
     *
     * <pre>{@code
     * List<Keyframe> fade = Keyframe.indexed().values("opacity", "0", "1").build();
     * List<Keyframe> path = Keyframe.indexed()
     *         .values("left", "10px", "20px", "30px")       // at 0, 0.5 and 1
     *         .values("top", "40px", "50px")               // at 0 and 1
     *         .easings(CgEasings.EASE_IN, CgEasings.EASE_OUT)   // repeated from the first when too few
     *         .build();
     * }</pre>
     *
     * <ul>
     *   <li>A property with one value has it at the end: {@code values("left", "10px")} moves from where it is.</li>
     *   <li>{@link Indexed#offsets} are given to the keyframes in order; a null, or a missing one, is spaced evenly.</li>
     *   <li>Easings and composites repeat from the first when there are fewer than keyframes; extras are dropped.</li>
     * </ul>
     */
    public static Indexed indexed() {
        return new Indexed();
    }

    /** The builder of {@link #indexed()}. */
    public static final class Indexed {

        private final Map<String, List<String>> values = new LinkedHashMap<>();
        private final List<Double> offsets = new ArrayList<>();
        private final List<CgEasing> easings = new ArrayList<>();
        private final List<Composite> composites = new ArrayList<>();

        private Indexed() {
        }

        /** {@code property}'s values, as CSS writes them, spread evenly from start to end. */
        public Indexed values(String property, String... list) {
            values.put(property, List.of(list));
            return this;
        }

        /** The keyframes' offsets, in order: a null leaves that one spaced evenly. */
        public Indexed offsets(Double... list) {
            offsets.clear();
            offsets.addAll(Arrays.asList(list));
            return this;
        }

        /** The easing from each keyframe to the next, in order, repeated when too few. */
        public Indexed easings(CgEasing... list) {
            easings.clear();
            easings.addAll(Arrays.asList(list));
            return this;
        }

        /** Each keyframe's composite, in order, repeated when too few. */
        public Indexed composites(Composite... list) {
            composites.clear();
            composites.addAll(Arrays.asList(list));
            return this;
        }

        /** The keyframes, in order of where they fall. */
        public List<Keyframe> build() {
            // Each property's values at the offsets they spread to; the same offset is one keyframe
            TreeMap<Double, Keyframe> at = new TreeMap<>();
            for (Map.Entry<String, List<String>> property : values.entrySet()) {
                List<String> list = property.getValue();
                for (int i = 0; i < list.size(); i++) {
                    double offset = list.size() == 1 ? 1 : i / (double) (list.size() - 1);
                    at.computeIfAbsent(offset, o -> Keyframe.of()).set(property.getKey(), list.get(i));
                }
            }
            List<Keyframe> out = new ArrayList<>(at.values());
            for (int i = 0; i < out.size(); i++) {
                Keyframe each = out.get(i);
                if (i < offsets.size()) each.offset(offsets.get(i));
                if (!easings.isEmpty()) each.easing(easings.get(i % easings.size()));
                if (!composites.isEmpty()) each.composite(composites.get(i % composites.size()));
            }
            return out;
        }
    }
}
