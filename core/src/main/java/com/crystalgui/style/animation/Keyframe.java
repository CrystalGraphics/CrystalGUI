package com.crystalgui.style.animation;

import com.crystalgraphics.easing.CgEasing;
import com.crystalgui.style.property.StyleProperty;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;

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
}
