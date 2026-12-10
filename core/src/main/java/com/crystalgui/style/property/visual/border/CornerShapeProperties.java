package com.crystalgui.style.property.visual.border;

import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;

/** The four corners' {@code corner-shape} longhands. */
public final class CornerShapeProperties {

    public static final StyleProperty<CornerShape> TOP_LEFT = create("corner-top-left-shape");
    public static final StyleProperty<CornerShape> TOP_RIGHT = create("corner-top-right-shape");
    public static final StyleProperty<CornerShape> BOTTOM_RIGHT = create("corner-bottom-right-shape");
    public static final StyleProperty<CornerShape> BOTTOM_LEFT = create("corner-bottom-left-shape");

    private CornerShapeProperties() {
    }

    private static StyleProperty<CornerShape> create(String name) {
        StyleProperty<CornerShape> property = StylePropertyRegistry.create(
                StyleProperty.of(name, CornerShape.class, CornerShape.ROUND, CornerShapeValue::new));
        property.setAllowTransition(true);
        property.setInterpolator(CornerShape::lerp);
        return property;
    }
}
