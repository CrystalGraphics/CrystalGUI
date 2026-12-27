package com.crystalgui.style.property.visual;

import javax.annotation.Nullable;

import com.crystalgui.style.property.FontRelative;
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
        if (from.isNone() || to.isNone()) return t < 0.5f ? from : to;
        // One shape against two stands for both of them
        if (from.inner() == null && to.inner() != null) from = doubled(from);
        if (to.inner() == null && from.inner() != null) to = doubled(to);
        return new BorderShape(ClipPathProperty.interpolate(from.outer(), to.outer(), t),
                from.inner() == null ? null : ClipPathProperty.interpolate(from.inner(), to.inner(), t));
    }

    private static BorderShape doubled(BorderShape single) {
        ClipPath shape = single.outer().box() == null ? single.outer().in(ClipPath.GeometryBox.HALF_BORDER_BOX) : single.outer();
        return new BorderShape(shape, shape);
    }

    private static final class Value extends StyleValue<BorderShape> implements FontRelative<BorderShape> {
        private final String written;

        Value(String raw) {
            super(raw);
            written = raw;
        }

        @Override
        protected @Nullable BorderShape doCompute(String raw) {
            return BorderShape.parse(FontRelative.inPixels(raw, REFERENCE_FONT_SIZE));
        }

        @Override
        public boolean isFontRelative() {
            return FontRelative.mentionsEm(written);
        }

        @Override
        public BorderShape resolveAgainst(float fontSize) {
            return BorderShape.parse(FontRelative.inPixels(written, fontSize));
        }
    }
}
