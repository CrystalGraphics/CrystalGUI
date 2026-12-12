package com.crystalgui.widget.svg;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import com.crystalgraphics.svg.anim.SvgAnimatedProperty;
import com.crystalgraphics.svg.SvgNode;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.border.LengthPercent;
import com.crystalgui.style.property.visual.transform.Transform;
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

    private static UIElement element(SvgNode node) {
        return (UIElement) node.host();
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
    @Nullable
    public Object add(Object a, Object b) {
        if (a instanceof Float x && b instanceof Float y) return x + y;
        if (a instanceof LengthPercent x && b instanceof LengthPercent y && x.percent == y.percent) {
            return x.percent ? LengthPercent.percent(x.value + y.value) : LengthPercent.px(x.value + y.value);
        }
        if (a instanceof Transform x && b instanceof Transform y) {
            List<Transform.Op> ops = new ArrayList<>(x.ops());
            ops.addAll(y.ops());
            return Transform.of(ops);
        }
        return null;
    }

    @Override
    @Nullable
    public Object zero() {
        Class<?> type = property.type;
        if (type == Float.class) return 0f;
        if (type == LengthPercent.class) return LengthPercent.ZERO;
        if (type == Transform.class) return Transform.IDENTITY;
        return null;
    }

    @Override
    public float distance(Object a, Object b) {
        if (a instanceof Float x && b instanceof Float y) return Math.abs(x - y);
        if (a instanceof LengthPercent x && b instanceof LengthPercent y && x.percent == y.percent) return Math.abs(x.value - y.value);
        return -1f;
    }

    @Override
    @Nullable
    public Object base(SvgNode target) {
        return element(target).getStyle().getSettled(property);
    }

    @Override
    public void start(SvgNode target, Object value) {
        element(target).getStyle().startAnimationSlot(property, value, SOURCE_ORDER);
    }

    @Override
    public void tick(SvgNode target, Object value) {
        element(target).getStyle().tickAnimationSlot(property, value, SOURCE_ORDER);
    }

    @Override
    public void end(SvgNode target) {
        element(target).getStyle().endAnimationSlot(property);
    }
}
