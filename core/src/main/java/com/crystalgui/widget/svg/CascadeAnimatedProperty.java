package com.crystalgui.widget.svg;

import javax.annotation.Nullable;

import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.border.LengthPercent;
import com.crystalgui.ui.dom.UIElement;

/** {@link SvgAnimatedProperty} over a cascade property: written through the style's animation slot, which the cascade ends. */
final class CascadeAnimatedProperty implements SvgAnimatedProperty {

    /** What the style's animation slot orders an SMIL write by. */
    private static final int SOURCE_ORDER = 1_000_000;

    private final StyleProperty<Object> property;

    private CascadeAnimatedProperty(StyleProperty<Object> property) {
        this.property = property;
    }

    /** The property named {@code cssName}, or null where the engine has none. */
    @Nullable
    @SuppressWarnings("unchecked")
    static SvgAnimatedProperty named(String cssName) {
        try {
            StyleProperty<Object> found = (StyleProperty<Object>) StylePropertyRegistry.byName(cssName);
            return found == null ? null : new CascadeAnimatedProperty(found);
        } catch (RuntimeException unknown) {
            return null;
        }
    }

    @Override
    public String name() {
        return property.name;
    }

    @Override
    public boolean takesBarePixels() {
        return (Object) property.type == LengthPercent.class;
    }

    @Override
    @Nullable
    public Object parse(String css) {
        var value = property.valueParser.parse(css);
        return value == null ? null : value.compute();
    }

    @Override
    public Object interpolate(Object from, Object to, float t) {
        return property.getInterpolator().interpolate(from, to, t);
    }

    @Override
    public void start(UIElement target, Object value) {
        target.getStyle().startAnimationSlot(property, value, SOURCE_ORDER);
    }

    @Override
    public void tick(UIElement target, Object value) {
        target.getStyle().tickAnimationSlot(property, value, SOURCE_ORDER);
    }

    @Override
    public void end(UIElement target) {
        target.getStyle().endAnimationSlot(property);
    }
}
