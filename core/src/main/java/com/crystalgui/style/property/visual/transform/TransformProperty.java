package com.crystalgui.style.property.visual.transform;

import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.visual.border.LengthPercent;

import java.util.ArrayList;
import java.util.List;

/**
 * The {@code transform} property. Transitionable, with CSS's list-matching interpolation rule.
 *
 * <h3>Interpolation</h3>
 * <p>CSS interpolates two transforms component-wise when their function lists line up, a shorter list (and
 * {@code none}) padded with the longer one's functions doing nothing, and otherwise falls back to decomposing both
 * into matrices and interpolating those. Only the first half is implemented: mismatched lists snap at the halfway
 * point.</p>
 *
 * <p>The fallback is the harder and rarer case — it needs a full matrix decomposition into
 * translate/rotate/scale/skew and a quaternion slerp — and the mismatch it covers (animating
 * {@code scale(1)} to {@code rotate(45deg) scale(2)}) is one an author can always avoid by writing both
 * ends with the same functions, which is the standard advice for CSS transform animations anyway.</p>
 */
public class TransformProperty extends StyleProperty<Transform> {

    public TransformProperty(String name, Transform initialValue) {
        super(name, Transform.class, initialValue, TransformValue::new);
        setAllowTransition(true);
        setInterpolator(TransformProperty::interpolate);
    }

    static Transform interpolate(Transform from, Transform to, float t) {
        // The ends as written: padding `none` would otherwise start a blend as `scale(1)`, which is not identity
        if (t == 0f) return from;
        if (t == 1f) return to;
        List<Transform.Op> a = from.ops();
        List<Transform.Op> b = to.ops();
        if (a.size() < b.size()) a = padded(a, b);
        else if (b.size() < a.size()) b = padded(b, a);

        List<Transform.Op> out = new ArrayList<>(a.size());
        for (int i = 0; i < a.size(); i++) {
            Transform.Op fromOp = a.get(i);
            Transform.Op toOp = b.get(i);
            if (fromOp.kind() != toOp.kind()) return snap(from, to, t);

            LengthPercent lx = lerp(fromOp.lx(), toOp.lx(), t);
            LengthPercent ly = lerp(fromOp.ly(), toOp.ly(), t);
            // About another axis, or sixteen numbers: nothing between them
            if (fromOp.kind() == Transform.Kind.MATRIX_3D && !fromOp.equals(toOp)) return snap(from, to, t);
            if (fromOp.kind() == Transform.Kind.ROTATE_AXIS && !(fromOp.lx().equals(toOp.lx())
                    && fromOp.ly().equals(toOp.ly()) && fromOp.fy() == toOp.fy())) return snap(from, to, t);
            // A perspective blends as its nearness, so `none` is infinitely far
            if (fromOp.kind() == Transform.Kind.PERSPECTIVE) {
                float near = lerp(nearness(fromOp.fx()), nearness(toOp.fx()), t);
                out.add(Transform.Op.perspective(near == 0f ? 0f : 1f / near));
                continue;
            }
            // A px<->% translation has no single well-defined intermediate (CSS would emit a calc()),
            // so one incommensurable pair snaps the whole transform rather than half of it.
            if (lx == null || ly == null) return snap(from, to, t);

            out.add(new Transform.Op(fromOp.kind(), lx, ly,
                    lerp(fromOp.fx(), toOp.fx(), t),
                    lerp(fromOp.fy(), toOp.fy(), t), fromOp.cells()));
        }
        return Transform.of(out);
    }

    private static float nearness(float distance) {
        return distance == 0f ? 0f : 1f / distance;
    }

    /** {@code shorter} with each function it lacks from {@code longer}, doing nothing. */
    private static List<Transform.Op> padded(List<Transform.Op> shorter, List<Transform.Op> longer) {
        List<Transform.Op> out = new ArrayList<>(shorter);
        for (int i = shorter.size(); i < longer.size(); i++) {
            Transform.Op op = longer.get(i);
            out.add(nothing(op));
        }
        return out;
    }

    /** {@code op}'s function doing nothing. */
    static Transform.Op nothing(Transform.Op op) {
        return switch (op.kind()) {
            case SCALE -> new Transform.Op(op.kind(), zero(op.lx()), zero(op.ly()), 1f, 1f);
            case SCALE_Z -> Transform.Op.scaleZ(1f);
            case ROTATE_AXIS -> new Transform.Op(op.kind(), op.lx(), op.ly(), 0f, op.fy());
            case MATRIX_3D -> op;
            default -> new Transform.Op(op.kind(), zero(op.lx()), zero(op.ly()), 0f, 0f);
        };
    }

    private static LengthPercent zero(LengthPercent like) {
        return like.percent ? LengthPercent.percent(0f) : LengthPercent.px(0f);
    }

    /** {@link com.crystalgui.style.property.IValueInterpolator#BINARY}'s rule, named for the reason. */
    private static Transform snap(Transform from, Transform to, float t) {
        return t < 0.5f ? from : to;
    }

    private static float lerp(float from, float to, float t) {
        return from + (to - from) * t;
    }

    /** @return {@code null} when the two differ in unit, which the caller turns into a snap. */
    private static LengthPercent lerp(LengthPercent from, LengthPercent to, float t) {
        if (from.percent != to.percent) return null;
        float value = from.value + (to.value - from.value) * t;
        return from.percent ? LengthPercent.percent(value) : LengthPercent.px(value);
    }
}
