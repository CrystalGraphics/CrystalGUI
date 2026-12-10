package com.crystalgui.style.property.visual;

import javax.annotation.Nullable;

import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StyleValue;

/** {@code border-shape}. Its shapes blend as {@code clip-path}'s do. */
public final class BorderShapeProperty extends StyleProperty<BorderShape> {

    public BorderShapeProperty(String name) {
        super(name, BorderShape.class, BorderShape.NONE, Value::new);
        setAllowTransition(true);
        setInterpolator(BorderShapeProperty::interpolate);
    }

    private static BorderShape interpolate(BorderShape from, BorderShape to, float t) {
        if (from.isNone() || to.isNone() || (from.inner() == null) != (to.inner() == null)) {
            return t < 0.5f ? from : to;
        }
        return new BorderShape(ClipPathProperty.interpolate(from.outer(), to.outer(), t),
                from.inner() == null ? null : ClipPathProperty.interpolate(from.inner(), to.inner(), t));
    }

    private static final class Value extends StyleValue<BorderShape> {
        Value(String raw) {
            super(raw);
        }

        @Override
        protected @Nullable BorderShape doCompute(String raw) {
            return BorderShape.parse(raw);
        }
    }
}
