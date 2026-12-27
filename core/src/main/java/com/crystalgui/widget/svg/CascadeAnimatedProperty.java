package com.crystalgui.widget.svg;

import com.crystalgui.style.property.visual.svg.DashArray;
import com.crystalgui.style.property.visual.svg.SvgPath;
import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import com.crystalgraphics.svg.anim.SvgAnimatedProperty;
import com.crystalgraphics.svg.SvgNode;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.border.LengthPercent;
import com.crystalgui.style.property.visual.color.StyleColor;
import com.crystalgui.style.property.visual.paint.StrokeColorList;
import com.crystalgui.style.property.visual.paint.StrokeWidthList;
import com.crystalgui.style.property.visual.transform.Transform;
import com.crystalgui.ui.dom.UIElement;
import dev.vfyjxf.taffy.style.TaffyDimension;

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
    @Nullable
    public Object parse(String css) {
        // SVG's display values are HTML's; a node here is only shown or not
        if (property.name.equals("display") && !css.trim().equals("none")) css = "flex";
        // As an SVG attribute writes a length: 60, or 30 14
        if (CascadeDeclarations.takesBare(property.name)) css = CascadeDeclarations.bare(css);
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
        if (a instanceof TaffyDimension x && b instanceof TaffyDimension y) {
            if (x.isLength() && y.isLength()) return TaffyDimension.length(x.getValue() + y.getValue());
            return x.isPercent() && y.isPercent() ? TaffyDimension.percent(x.getValue() + y.getValue()) : null;
        }
        if (a instanceof StrokeWidthList x && b instanceof StrokeWidthList y) {
            LengthPercent sum = summed(x.at(0), y.at(0));
            return sum == null ? null : StrokeWidthList.of(sum);
        }
        if (a instanceof StrokeColorList x && b instanceof StrokeColorList y) {
            return StrokeColorList.of((StyleColor) add(x.colors().get(0), y.colors().get(0)));
        }
        // Channels summed, as SMIL adds colours. The painted colour clamps.
        if (a instanceof StyleColor x && b instanceof StyleColor y) {
            return new StyleColor(x.red() + y.red(), x.green() + y.green(), x.blue() + y.blue(), x.alpha() + y.alpha(),
                    x.currentColor() + y.currentColor());
        }
        if (a instanceof Integer x && b instanceof Integer y && isColor()) return added(x, y);
        return null;
    }

    private boolean isColor() {
        return property.name.equals("color") || property.name.endsWith("-color");
    }

    /** {@code a} with {@code b}'s channels on top, {@code b} weighed by its alpha, so a fading-in addend starts at none. */
    private static Integer added(int a, int b) {
        int weight = b >>> 24;
        int out = Math.min(255, (a >>> 24) + weight) << 24;
        for (int shift = 16; shift >= 0; shift -= 8) {
            out |= Math.min(255, ((a >>> shift) & 0xFF) + ((b >>> shift) & 0xFF) * weight / 255) << shift;
        }
        return out;
    }

    @Override
    @Nullable
    public Object zero() {
        Class<?> type = property.type;
        if (type == Float.class) return 0f;
        if (type == StrokeWidthList.class) return StrokeWidthList.of(LengthPercent.ZERO);
        if (type == TaffyDimension.class) return TaffyDimension.length(0f);
        if (type == LengthPercent.class) return LengthPercent.ZERO;
        if (type == Transform.class) return Transform.IDENTITY;
        if (type == StyleColor.class) return new StyleColor(0d, 0d, 0d, 0d, 0d);
        if (type == StrokeColorList.class) return StrokeColorList.of(new StyleColor(0d, 0d, 0d, 0d, 0d));
        if (type == Integer.class && isColor()) return 0;
        return null;
    }

    /** Function by function, as SMIL repeats a transform: two scales by 1 are a scale by 2, not by 1 twice over. */
    @Override
    @Nullable
    public Object accumulate(Object a, Object b) {
        if (a instanceof Transform x && b instanceof Transform y && x.ops().size() == 1 && y.ops().size() == 1
                && x.ops().get(0).kind() == y.ops().get(0).kind()) {
            Transform.Op one = x.ops().get(0), two = y.ops().get(0);
            LengthPercent lx = summed(one.lx(), two.lx()), ly = summed(one.ly(), two.ly());
            if (lx != null && ly != null) {
                return Transform.of(new Transform.Op(one.kind(), lx, ly, one.fx() + two.fx(), one.fy() + two.fy(),
                        null, one.skewAs()));
            }
        }
        return add(a, b);
    }

    @Nullable
    private static LengthPercent summed(LengthPercent a, LengthPercent b) {
        if (a.percent != b.percent) return a.value == 0f ? b : b.value == 0f ? a : null;
        return a.percent ? LengthPercent.percent(a.value + b.value) : LengthPercent.px(a.value + b.value);
    }

    @Override
    public boolean interpolates() {
        return supportsAddition() || (Object) property.type == SvgPath.class || (Object) property.type == DashArray.class;
    }

    @Override
    public float distance(Object a, Object b) {
        if (a instanceof Float x && b instanceof Float y) return Math.abs(x - y);
        if (a instanceof LengthPercent x && b instanceof LengthPercent y && x.percent == y.percent) return Math.abs(x.value - y.value);
        if (a instanceof StrokeWidthList x && b instanceof StrokeWidthList y) return distance(x.at(0), y.at(0));
        if (a instanceof TaffyDimension x && b instanceof TaffyDimension y && x.isLength() && y.isLength()) {
            return Math.abs(x.getValue() - y.getValue());
        }
        if (a instanceof StyleColor x && b instanceof StyleColor y) return between(x.literalArgb(), y.literalArgb());
        if (a instanceof StrokeColorList x && b instanceof StrokeColorList y) return distance(x.colors().get(0), y.colors().get(0));
        if (a instanceof Integer x && b instanceof Integer y && isColor()) return between(x, y);
        return -1f;
    }

    private static float between(int a, int b) {
        float r = ((a >> 16) & 0xFF) - ((b >> 16) & 0xFF), g = ((a >> 8) & 0xFF) - ((b >> 8) & 0xFF), bl = (a & 0xFF) - (b & 0xFF);
        return (float) Math.sqrt(r * r + g * g + bl * bl);
    }

    @Override
    @Nullable
    public Object base(SvgNode target) {
        return element(target).getStyle().getSettled(property);
    }

    /** An animation reaches the node's twin and every {@code use}'s copy of it. */
    @Override
    public void start(SvgNode target, Object value) {
        element(target).getStyle().startAnimationSlot(property, value, SOURCE_ORDER);
        for (SvgTwin copy : copies(target)) copy.getStyle().startAnimationSlot(property, value, SOURCE_ORDER);
    }

    @Override
    public void tick(SvgNode target, Object value) {
        element(target).getStyle().tickAnimationSlot(property, value, SOURCE_ORDER);
        for (SvgTwin copy : copies(target)) copy.getStyle().tickAnimationSlot(property, value, SOURCE_ORDER);
    }

    @Override
    public void end(SvgNode target) {
        element(target).getStyle().endAnimationSlot(property);
        for (SvgTwin copy : copies(target)) copy.getStyle().endAnimationSlot(property);
    }

    private static List<SvgTwin> copies(SvgNode node) {
        return node.host() instanceof SvgTwin twin && twin.copies != null ? twin.copies : List.of();
    }
}
