package com.crystalgui.style.animation;

import com.crystalgui.style.variable.TypedValue;
import com.crystalgui.style.variable.VariableProperty;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.visual.border.LengthPercent;
import com.crystalgui.style.property.visual.color.ColorProperty;
import com.crystalgui.style.property.visual.filter.FilterList;
import com.crystalgui.style.property.visual.shadow.ShadowList;
import com.crystalgui.style.property.visual.transform.Transform;
import dev.vfyjxf.taffy.style.LengthPercentageAuto;
import dev.vfyjxf.taffy.style.TaffyDimension;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * {@code animation-composition}: how an animation's value combines with the one under it.
 *
 * <p>{@code add} puts the effect after the underlying value: numbers, lengths and colours sum, a list (transform,
 * filter, shadows) is joined. {@code accumulate} is the same for those, but two lists combine item by item where the
 * items are of one kind: {@code translate(10px)} under {@code translate(20px)} is {@code translate(30px)}, and
 * {@code scale(2)} under {@code scale(3)} is {@code scale(4)}. Anything else replaces.</p>
 */
final class Composition {

    enum Mode {
        REPLACE, ADD, ACCUMULATE;

        static Mode of(@Nullable String word) {
            if (word == null) return REPLACE;
            return switch (word.toLowerCase(Locale.ROOT)) {
                case "add" -> ADD;
                case "accumulate" -> ACCUMULATE;
                default -> REPLACE;
            };
        }
    }

    private Composition() {
    }

    static Object combine(Mode mode, StyleProperty<?> property, @Nullable Object under, Object over) {
        if (mode == Mode.REPLACE) return over;
        boolean accumulate = mode == Mode.ACCUMULATE;
        if (under == null) return over;
        if (over instanceof Float f && under instanceof Float u) return u + f;
        if (property instanceof VariableProperty variable) {
            String sum = accumulate ? TypedValue.accumulate(variable.syntax, (String) under, (String) over)
                    : TypedValue.add(variable.syntax, (String) under, (String) over);
            return sum != null ? sum : over;
        }
        if (property instanceof ColorProperty && over instanceof Integer c && under instanceof Integer u) {
            int sum = 0;
            for (int shift = 0; shift < 32; shift += 8) {
                sum |= Math.min(255, ((u >>> shift) & 0xFF) + ((c >>> shift) & 0xFF)) << shift;
            }
            return sum;
        }
        if (over instanceof Transform t && under instanceof Transform u) return accumulate ? accumulate(u, t) : add(u, t);
        if (over instanceof FilterList f && under instanceof FilterList u) {
            return accumulate ? FilterList.accumulate(u, f) : FilterList.concat(u, f);
        }
        if (over instanceof ShadowList f && under instanceof ShadowList u) {
            return accumulate ? ShadowList.accumulate(u, f) : ShadowList.concat(u, f);
        }
        if (over instanceof TaffyDimension d && under instanceof TaffyDimension u && d.isLength() && u.isLength()) {
            return TaffyDimension.length(u.getValue() + d.getValue());
        }
        if (over instanceof LengthPercentageAuto d && under instanceof LengthPercentageAuto u && d.isLength() && u.isLength()) {
            return LengthPercentageAuto.length(u.getValue() + d.getValue());
        }
        if (over instanceof LengthPercent d && under instanceof LengthPercent u && d.percent == u.percent) {
            return d.percent ? LengthPercent.percent(u.value + d.value) : LengthPercent.px(u.value + d.value);
        }
        return over;
    }

    private static Transform add(Transform under, Transform over) {
        Transform sum = under;
        for (Transform.Op op : over.ops()) sum = sum.then(op);
        return sum;
    }

    /** Items of one kind combine in place; where one does not pair, the lists are joined. */
    private static Transform accumulate(Transform under, Transform over) {
        List<Transform.Op> a = under.ops(), b = over.ops();
        List<Transform.Op> out = new ArrayList<>(Math.max(a.size(), b.size()));
        for (int i = 0; i < Math.max(a.size(), b.size()); i++) {
            if (i >= a.size()) {
                out.add(b.get(i));
            } else if (i >= b.size()) {
                out.add(a.get(i));
            } else {
                Transform.Op both = pair(a.get(i), b.get(i));
                if (both == null) return add(under, over);
                out.add(both);
            }
        }
        Transform sum = Transform.IDENTITY;
        for (Transform.Op op : out) sum = sum.then(op);
        return sum;
    }

    @Nullable
    private static Transform.Op pair(Transform.Op a, Transform.Op b) {
        if (a.kind() != b.kind()) return null;
        switch (a.kind()) {
            case TRANSLATE:
                if (a.lx().percent != b.lx().percent || a.ly().percent != b.ly().percent) return null;
                return Transform.Op.translate(sum(a.lx(), b.lx()), sum(a.ly(), b.ly()));
            case SCALE:
                return Transform.Op.scale(a.fx() + b.fx() - 1f, a.fy() + b.fy() - 1f);
            case SCALE_Z:
                return Transform.Op.scaleZ(a.fx() + b.fx() - 1f);
            case ROTATE:
                return Transform.Op.rotate(a.fx() + b.fx());
            case SKEW:
                return Transform.Op.skew(a.fx() + b.fx(), a.fy() + b.fy());
            case TRANSLATE_Z:
                return Transform.Op.translateZ(a.fx() + b.fx());
            case ROTATE_X:
                return Transform.Op.rotateX(a.fx() + b.fx());
            case ROTATE_Y:
                return Transform.Op.rotateY(a.fx() + b.fx());
            case ROTATE_AXIS:
                // The same axis turns further; another axis cannot be added without a matrix
                if (!a.lx().equals(b.lx()) || !a.ly().equals(b.ly()) || a.fy() != b.fy()) return null;
                return new Transform.Op(a.kind(), a.lx(), a.ly(), a.fx() + b.fx(), a.fy());
            default:
                return null;
        }
    }

    private static LengthPercent sum(LengthPercent a, LengthPercent b) {
        return a.percent ? LengthPercent.percent(a.value + b.value) : LengthPercent.px(a.value + b.value);
    }
}
