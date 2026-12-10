package com.crystalgui.style.property.visual.border;

import com.crystalgui.style.property.StyleValue;

/** One corner's {@code corner-shape}. */
public class CornerShapeValue extends StyleValue<CornerShape> {

    public CornerShapeValue(String rawValue) {
        super(rawValue);
    }

    @Override
    protected CornerShape doCompute(String raw) {
        CornerShape shape = CornerShape.parse(raw);
        if (shape == null) throw new IllegalArgumentException("not a corner shape: " + raw);
        return shape;
    }
}
