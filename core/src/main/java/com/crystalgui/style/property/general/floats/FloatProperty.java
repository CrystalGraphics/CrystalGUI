package com.crystalgui.style.property.general.floats;

import com.crystalgui.style.property.StyleProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class FloatProperty extends StyleProperty<Float> {
    /** Readable because an editor built from the property alone has no other way to know the range. */
    @Getter
    @Setter
    private float min = -Float.MAX_VALUE;
    @Getter
    @Setter
    private float max = Float.MAX_VALUE;
    @Getter
    @Setter
    private float step = 0.1f;

    public FloatProperty(String name, float initialValue) {
        this(name, initialValue, FloatValue::new);
    }

    private FloatProperty(String name, float initialValue, ValueParser<Float> parser) {
        super(name, Float.class, initialValue, parser);
        setAllowTransition(true);
        setInterpolator(this::interpolate);
    }

    /** A number of seconds written as CSS writes a time: {@code 2s}, {@code 500ms}. */
    public static FloatProperty time(String name, float seconds) {
        FloatProperty property = new FloatProperty(name, seconds, TimeValue::new);
        property.setWriter(value -> (value == Math.rint(value) ? String.valueOf(value.longValue()) : value.toString()) + "s");
        return property;
    }

    public FloatProperty setRange(float min, float max) {
        return setMin(min).setMax(max);
    }

    private float interpolate(float from, float to, float interpolation) {
        return from + (to - from) * interpolation;
    }
}
